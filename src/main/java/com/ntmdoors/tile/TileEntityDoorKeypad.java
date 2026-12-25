// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.block.BlockArmorCage;
import com.ntmdoors.block.BlockDoorKeypad;
import com.ntmdoors.door.DoorState;
import com.ntmdoors.monitor.SecurityEvents;
import com.ntmdoors.util.Codes;
import com.ntmdoors.util.Facings;
import com.ntmdoors.util.ModSounds;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Server-authoritative keypad.
 *
 * <p>A keypad stores its own 1-6 digit code. The first code set on a door or armor cage binds
 * that code to its core, and every keypad linked to it must use the same code to open it. The
 * binding lives on the core, so destroying a keypad does not unlock it. A second security code
 * gates the Redstone Relay Key screen. A screwdriver starts a reset sequence that clears the code
 * from the core and from every keypad linked to it.</p>
 *
 * <p>A keypad only links to a door when it is placed directly next to one of the door's cells.
 * This keeps a keypad from binding or auto-syncing to a door elsewhere in the room.</p>
 *
 * <p>Doors can also be bound from a distance. Sneak + right click the keypad with a screwdriver to
 * cycle its binding mode: off, distance (one door) and multi (up to nine doors). Both range modes
 * use a single code. In either mode, sneak + right click closed doors to link them; the pad then
 * asks to confirm the links before accepting the code. Once the pad has a code or a linked door
 * the mode is fixed and the screwdriver can only reset it.</p>
 */
public class TileEntityDoorKeypad extends TileEntitySynced implements ITickable, RedstoneBindingHost {

    public static final int CODE_LENGTH = 6;
    /** Keypad event outputs: a refused code and an accepted code. */
    public static final int RS_FAIL = 0;
    public static final int RS_SUCCESS = 1;
    private static final int RS_EVENT_COUNT = 2;
    public static final int BUTTONS = 12;
    /** Ticks a key stays visually pressed, and the guard against a double click on the same key. */
    private static final int BUTTON_COOLDOWN_TICKS = 4;
    /** How far a door may be from the keypad to be bound and operated remotely. */
    public static final double MAX_BIND_DISTANCE = 32.0;
    /** Volume of the success and failure chimes, matching the scanner and programmer. */
    private static final float FEEDBACK_VOLUME = 0.8F;
    /** Maximum number of doors a multi-binding keypad can hold. */
    public static final int MULTI_SLOTS = 9;
    /** Bottom row of the keypad model: reset, zero, enter. */
    public static final int BUTTON_RESET = 9;
    public static final int BUTTON_ZERO = 10;
    public static final int BUTTON_ENTER = 11;

    /** How the keypad handles doors that are not the one it is mounted next to. */
    public enum BindMode {
        /** Adjacent door only, single code (the classic keypad). */
        NONE,
        /** One door anywhere within range, single code. */
        DISTANCE,
        /** Up to nine doors anywhere within range, one shared code. */
        MULTI;

        private static final BindMode[] VALUES = values();

        static BindMode byId(int id) {
            return VALUES[Math.floorMod(id, VALUES.length)];
        }

        BindMode next() {
            return VALUES[(ordinal() + 1) % VALUES.length];
        }
    }

    /** What the keypad is waiting for. Synced so the client renders the same prompt. */
    public enum Mode {
        /** No code stored yet: Enter stores the typed code. */
        SET_CODE,
        /** A code is stored: Enter validates it and toggles the door. */
        ENTER_CODE,
        /** Screwdriver pressed once: a second press confirms the reset. */
        RESET_CONFIRM,
        /** Waiting for the current code before clearing the door and all linked keypads. */
        RESET_ENTER;

        private static final Mode[] VALUES = values();

        static Mode byId(int id) {
            return VALUES[Math.floorMod(id, VALUES.length)];
        }
    }

    /** Transient message on the LCD. */
    public enum Feedback {
        NONE, CODE_SET, RESET_DONE, SUCCESS, DENIED, CODE_SYNCED,
        /** The adjoining door can never be driven by a keypad (security, or scanner-controlled). */
        UNABLE,
        /** Switched off from the Security net; key presses are ignored. */
        DISABLED;

        private static final Feedback[] VALUES = values();

        static Feedback byId(int id) {
            return VALUES[Math.floorMod(id, VALUES.length)];
        }
    }

    /** A key cap's centre in keypad model space. */
    public static final class Button {
        public final float x, y;

        private Button(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }

    /**
     * Centre of every button quad, in id order (0..8 are 9..1, 9..11 are R, 0, E). The renderer
     * draws its labels on the same grid, so the clickable area and the visible keys cannot drift
     * apart.
     */
    public static final Button[] BUTTON_LAYOUT = {
            new Button(0.234375F, 0.62890625F), new Button(0F, 0.62890625F), new Button(-0.234375F, 0.62890625F),
            new Button(0.234375F, 0.453125F), new Button(0F, 0.453125F), new Button(-0.234375F, 0.453125F),
            new Button(0.234375F, 0.27734375F), new Button(0F, 0.27734375F), new Button(-0.234375F, 0.27734375F),
            new Button(0.234375F, 0.1015625F), new Button(0F, 0.1015625F), new Button(-0.234375F, 0.1015625F)
    };
    public static final float BUTTON_HALF_WIDTH = 0.078125F;
    public static final float BUTTON_HALF_HEIGHT = 0.05859375F;

    /** Digits typed but not submitted. Also the reset-code buffer. Synced for the LCD. */
    private String entry = "";
    /** The keypad's own door code. Empty until one is set; never sent to clients. */
    private String storedCode = "";
    /** The separate code that opens this keypad's Redstone Relay Key screen. */
    private String securityCode = "";
    private boolean securityCodeSet;
    private Mode mode = Mode.SET_CODE;
    private Feedback feedback = Feedback.NONE;
    private int feedbackTicks;
    private int blackScreenTicks;
    private final byte[] cooldowns = new byte[BUTTONS];

    /** Binding behaviour chosen with the screwdriver before the pad is used. Synced for the LCD. */
    private BindMode bindMode = BindMode.NONE;
    /** True while the player is walking around linking doors. Synced so the client agrees. */
    private boolean linking;
    /** True after linking, until the player accepts the links with Enter. Synced for the LCD. */
    private boolean pendingConfirm;
    /** Doors linked in distance or multi mode. Server-only; validated when used. */
    private final List<BlockPos> boundDoors = new ArrayList<>();
    /** Armor cages linked in distance or multi mode. Server-only; validated when used. */
    private final List<BlockPos> boundCages = new ArrayList<>();
    /** Synced link count (doors and armor cages) so clients can draw the confirmation without receiving positions. */
    private int doorCount;
    /** Security-net switch. Off ignores every key press without firing the fail event. */
    private boolean enabled = true;

    /** Two minutes to edit the keypad after entering its security code. */
    private static final int CODE_SESSION_TICKS = 20 * 120;
    /** Server only: the player who entered the security code. */
    @Nullable
    private UUID codeSessionPlayer;
    private int codeSessionTicks;

    /** Wireless gate link, shared with safes and scanners. */
    private final RedstoneBinding redstoneBinding = new RedstoneBinding(this);
    /** Event outputs for a refused or accepted keypad code. Off by default. */
    private final boolean[] redstoneEvents = new boolean[RS_EVENT_COUNT];

    /** Player who owns this keypad; null on legacy pads placed before ownership existed. */
    @Nullable
    private UUID ownerId;
    private String ownerName = "";

    // ------------------------------------------------------------ ownership

    /** True when this keypad has a recorded owner. Legacy keypads stay ownerless and unrestricted. */
    public boolean hasOwner() {
        return ownerId != null;
    }

    @Nullable
    public UUID getOwnerId() {
        return ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public boolean isOwnedBy(@Nullable EntityPlayer player) {
        return player != null && ownerId != null && ownerId.equals(player.getUniqueID());
    }

    private void setOwner(@Nullable UUID id, String name) {
        ownerId = id;
        ownerName = name == null ? "" : name;
    }

    private void setPlacerOwner(@Nullable EntityPlayer placer) {
        if (ownerId != null || placer == null) return;
        ownerId = placer.getUniqueID();
        ownerName = placer.getName();
    }

    public Mode getMode() {
        return mode;
    }

    /** The digits typed so far, for the LCD. Empty when nothing has been entered. */
    public String getEntry() {
        return entry;
    }

    /** Whether a code has been set. */
    public boolean hasStoredCode() {
        return mode != Mode.SET_CODE;
    }

    /** The current LCD message, or {@link Feedback#NONE} when nothing is being shown. */
    public Feedback getFeedback() {
        return feedbackTicks > 0 ? feedback : Feedback.NONE;
    }

    public int getCooldown(int id) {
        return id >= 0 && id < BUTTONS ? cooldowns[id] : 0;
    }

    public int getBlackScreenTicks() {
        return blackScreenTicks;
    }

    public BindMode getBindMode() {
        return bindMode;
    }

    /** True while doors may be linked: the pad is in a binding mode and the session is armed. */
    public boolean isLinking() {
        return linking;
    }

    /** True after linking, until Enter accepts the linked doors. */
    public boolean isPendingConfirm() {
        return pendingConfirm;
    }

    /** Number of doors and armor cages linked in distance or multi mode. */
    /** Number of doors and armor cages linked in distance or multi mode. */
    public int getDoorCount() {
        return doorCount;
    }

    private void refreshCount() {
        doorCount = boundDoors.size() + boundCages.size();
    }

    /** True once the pad has a code or at least one linked door or armor cage. Locks the binding mode. */
    public boolean isBound() {
        return hasStoredCode() || doorCount > 0;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Server side: switches the keypad on or off from the Security net. */
    public boolean setEnabled(boolean value) {
        if (world == null || world.isRemote || enabled == value) return false;
        enabled = value;
        if (!value) {
            entry = "";
            feedback = Feedback.DISABLED;
            feedbackTicks = 20;
            blackScreenTicks = 0;
        } else {
            feedback = Feedback.NONE;
            feedbackTicks = 0;
        }
        sync();
        return true;
    }

    // ------------------------------------------------------------ redstone events / gate links

    public boolean isRedstoneEvent(int event) {
        return event >= 0 && event < RS_EVENT_COUNT && redstoneEvents[event];
    }

    /** Server side: arms or disarms one event output. */
    public boolean setRedstoneEvent(int event, boolean value) {
        if (world == null || world.isRemote || event < 0 || event >= RS_EVENT_COUNT
                || redstoneEvents[event] == value) {
            return false;
        }
        redstoneEvents[event] = value;
        sync();
        return true;
    }

    public boolean isOnFail() {
        return redstoneEvents[RS_FAIL];
    }

    public boolean isOnSuccess() {
        return redstoneEvents[RS_SUCCESS];
    }

    /** Server side: pulses every bound gate when the matching event is enabled. */
    private void fireRedstoneEvent(boolean success) {
        if (isRedstoneEvent(success ? RS_SUCCESS : RS_FAIL)) redstoneBinding.fire();
    }

    @Override
    public RedstoneBinding getRedstoneBinding() {
        return redstoneBinding;
    }

    @Override
    public void syncRedstoneState() {
        sync();
    }

    @Override
    public void onRedstoneBindingChanged() {
        // The keypad has no separate binding-activities event.
    }

    @Override
    public void sendRedstoneMessage(EntityPlayer player, String key) {
        msg(player, key);
    }

    // ------------------------------------------------------------ security code / GUI session

    /** True once a security code has been set for the Redstone Relay Key screen. */
    public boolean hasSecurityCode() {
        return securityCodeSet;
    }

    /** Server side: sets the keypad's first GUI security code. */
    public boolean setSecurityCode(String raw) {
        if (world == null || world.isRemote || securityCodeSet) return false;
        String code = Codes.sanitise(raw, CODE_LENGTH);
        if (code.isEmpty()) return false;
        securityCode = code;
        securityCodeSet = true;
        sync();
        return true;
    }

    /** True when the supplied digits match the GUI security code. */
    public boolean checkSecurityCode(String raw) {
        return securityCodeSet && securityCode.equals(Codes.sanitise(raw, CODE_LENGTH));
    }

    /** Server side: opens the editing session after a successful security-code entry. */
    public void openCodeSession(EntityPlayer player) {
        if (player == null) return;
        codeSessionPlayer = player.getUniqueID();
        codeSessionTicks = CODE_SESSION_TICKS;
    }

    public boolean hasCodeSessionFor(@Nullable EntityPlayer player) {
        return player != null && codeSessionPlayer != null
                && codeSessionTicks > 0
                && codeSessionPlayer.equals(player.getUniqueID());
    }

    // ------------------------------------------------------------ GUI actions

    /**
     * Server side: sets the keypad's first door code from the Redstone Relay Key screen. Existing
     * codes are deliberately left alone; the GUI has a separate Reset Code action.
     */
    public boolean setFirstCode(String raw) {
        if (world == null || world.isRemote || hasStoredCode()) return false;
        String code = Codes.sanitise(raw, CODE_LENGTH);
        if (code.isEmpty()) return false;

        storedCode = code;
        entry = "";
        linking = false;
        mode = Mode.ENTER_CODE;
        pendingConfirm = false;
        for (TileEntityDoorGeneric door : controlDoors()) {
            if (!door.isKeypadBound()) {
                door.bindKeypadCode(code);
                door.setKeypadOwner(ownerId, ownerName);
            }
        }
        for (TileEntityArmorCage cage : controlCages()) {
            if (!cage.isKeypadBound()) {
                cage.bindKeypadCode(code);
                cage.setKeypadOwner(ownerId, ownerName);
            }
        }
        showFeedback(Feedback.CODE_SET);
        sync();
        return true;
    }

    /** Server side: clears this keypad's code and links without asking for the old code. */
    public boolean resetCodeFromGui() {
        if (world == null || world.isRemote) return false;
        if (!hasStoredCode() && doorCount == 0) return false;
        resetCodes(controlDoors(), controlCages());
        sync();
        return true;
    }

    /** Server side: opens every controlled door and armor cage through a scanner lockdown. */
    public void forceOpenDoors() {
        if (world == null || world.isRemote) return;
        if (!enabled) return;
        if (SecurityEvents.isShutdown(world, pos)
                || SecurityEvents.isKeypadDisabled(world, pos)) return;
        for (TileEntityDoorGeneric door : controlDoors()) {
            door.request(true, true);
            door.closeAfter(0);
        }
        for (TileEntityArmorCage cage : controlCages()) {
            cage.requestOpen(true);
        }
    }

    /** Server side: closes every controlled door and armor cage. */
    public void forceCloseDoors() {
        if (world == null || world.isRemote) return;
        for (TileEntityDoorGeneric door : controlDoors()) {
            door.request(false);
        }
        for (TileEntityArmorCage cage : controlCages()) {
            cage.requestClose();
        }
    }

    // ------------------------------------------------------------ ticking

    @Override
    public void update() {
        for (int i = 0; i < BUTTONS; i++) {
            if (cooldowns[i] > 0) cooldowns[i]--;
        }
        if (feedbackTicks > 0 && --feedbackTicks == 0) {
            // The screen blanks for a moment after a code is accepted, then returns to idle.
            if (feedback == Feedback.CODE_SET) blackScreenTicks = 20;
            feedback = Feedback.NONE;
        }
        if (blackScreenTicks > 0) blackScreenTicks--;
        if (codeSessionTicks > 0 && --codeSessionTicks == 0) codeSessionPlayer = null;
    }

    // ------------------------------------------------------------ button input

    /** Resolves a local hit to a button id, or -1 if the click missed the keys. Read-only. */
    public int buttonAt(float hitX, float hitY, float hitZ) {
        if (world == null) return -1;
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockDoorKeypad)) return -1;
        EnumFacing f = state.getValue(BlockDoorKeypad.FACING);

        // World hit -> keypad model space. The model is centred on the block and scaled by the
        // same transform the renderer uses, so both stay in sync.
        double cx = hitX - 0.5;
        double cz = hitZ - 0.5;
        double xModel = Facings.localX(cx, cz, f) / BlockDoorKeypad.MODEL_SCALE_X;
        double yModel = (hitY - BlockDoorKeypad.MODEL_OFFSET_Y) / BlockDoorKeypad.MODEL_SCALE_Y;

        for (int id = 0; id < BUTTONS; id++) {
            Button button = BUTTON_LAYOUT[id];
            if (Math.abs(xModel - button.x) <= BUTTON_HALF_WIDTH
                    && Math.abs(yModel - button.y) <= BUTTON_HALF_HEIGHT) {
                return id;
            }
        }
        return -1;
    }

    /** Server side: processes a button press. */
    public void pressButton(int id) {
        if (world == null || world.isRemote) return;
        if (id < 0 || id >= BUTTONS) return;
        if (cooldowns[id] > 0) return;
        cooldowns[id] = BUTTON_COOLDOWN_TICKS;

        if (!enabled) {
            showFeedback(Feedback.DISABLED);
            sync();
            return;
        }

        world.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK,
                SoundCategory.BLOCKS, 0.5F, 0.9F + world.rand.nextFloat() * 0.2F);

        if (SecurityEvents.isShutdown(world, pos)
                || SecurityEvents.isLockdown(world, pos)
                || SecurityEvents.isKeypadDisabled(world, pos)) {
            showFeedback(Feedback.DENIED);
            sync();
            return;
        }

        // Any key dismisses the "Reset code?" prompt; the key then acts normally.
        if (mode == Mode.RESET_CONFIRM) {
            mode = storedCode.isEmpty() ? Mode.SET_CODE : Mode.ENTER_CODE;
            entry = "";
            showFeedback(Feedback.NONE);
        }

        // Linked doors must be accepted with Enter before the pad asks for their code. Other keys
        // are ignored so the player can still walk away and link more doors.
        if (pendingConfirm) {
            if (id == BUTTON_ENTER) {
                linking = false;
                pendingConfirm = false;
                entry = "";
                showFeedback(Feedback.NONE);
            }
            sync();
            return;
        }

        // Any other key ends the linking session: from here on the player is entering codes.
        linking = false;

        switch (id) {
            case BUTTON_RESET:
                pressReset();
                break;
            case BUTTON_ZERO:
                enterDigit(0);
                break;
            case BUTTON_ENTER:
                pressEnter();
                break;
            default: // digits 1-9: id 0 -> 9, id 8 -> 1
                enterDigit(9 - id);
        }
        sync();
    }

    /** R closes an open door or armor cage when this keypad is authorised, otherwise it clears the entry. */
    private void pressReset() {
        if (mode == Mode.RESET_ENTER) {
            mode = storedCode.isEmpty() ? Mode.SET_CODE : Mode.ENTER_CODE;
            entry = "";
            showFeedback(Feedback.NONE);
            return;
        }
        for (TileEntityDoorGeneric door : controlDoors()) {
            if (door.getState() != DoorState.CLOSED && isAuthorized(door)) {
                door.request(false);
            }
        }
        for (TileEntityArmorCage cage : controlCages()) {
            if (cage.isOpen() && isAuthorized(cage)) {
                cage.requestClose();
            }
        }
        entry = "";
        showFeedback(Feedback.NONE);
    }

    /** Enter stores a new code, validates an existing one, or completes a reset. */
    private void pressEnter() {
        if (entry.isEmpty()) return;
        String entered = entry;
        entry = "";
        if (mode == Mode.RESET_ENTER) {
            resetCode(entered);
            return;
        }
        List<TileEntityDoorGeneric> doors = controlDoors();
        List<TileEntityArmorCage> cages = controlCages();
        if (mode == Mode.SET_CODE) {
            setCode(entered, doors, cages);
        } else {
            openWithCode(entered, doors, cages);
        }
    }

    /**
     * Stores the keypad's first code. Any code can be set; a keypad whose code differs from the
     * door's or cage's binding simply cannot open it (it keeps the first code it was given).
     */
    private void setCode(String entered, List<TileEntityDoorGeneric> doors,
                         List<TileEntityArmorCage> cages) {
        storedCode = entered;
        mode = Mode.ENTER_CODE;
        pendingConfirm = false;
        for (TileEntityDoorGeneric door : doors) {
            if (!door.isKeypadBound()) {
                door.bindKeypadCode(entered);
                door.setKeypadOwner(ownerId, ownerName);
            }
        }
        for (TileEntityArmorCage cage : cages) {
            if (!cage.isKeypadBound()) {
                cage.bindKeypadCode(entered);
                cage.setKeypadOwner(ownerId, ownerName);
            }
        }
        showFeedback(Feedback.CODE_SET);
    }

    /** Clears every linked door and armor cage once the current code has been confirmed. */
    private void resetCode(String entered) {
        List<TileEntityDoorGeneric> doors = controlDoors();
        List<TileEntityArmorCage> cages = controlCages();
        if (isResetCode(entered, doors, cages)) {
            resetCodes(doors, cages);
            showFeedback(Feedback.RESET_DONE);
        } else {
            showFeedback(Feedback.DENIED);
        }
    }

    /** The reset accepts the pad's code or any code one of its doors or armor cages still carries. */
    private boolean isResetCode(String entered, List<TileEntityDoorGeneric> doors,
                                List<TileEntityArmorCage> cages) {
        if (!storedCode.isEmpty() && storedCode.equals(entered)) return true;
        for (TileEntityDoorGeneric door : doors) {
            if (door.isKeypadBound() && door.getKeypadCode().equals(entered)) return true;
        }
        for (TileEntityArmorCage cage : cages) {
            if (cage.isKeypadBound() && cage.getKeypadCode().equals(entered)) return true;
        }
        return false;
    }

    /** Opens (or closes) every controlled door and armor cage when the codes match. */
    private void openWithCode(String entered, List<TileEntityDoorGeneric> doors,
                              List<TileEntityArmorCage> cages) {
        if (!entered.equals(storedCode)) {
            showFeedback(Feedback.DENIED);
            return;
        }
        boolean toggled = false;
        for (TileEntityDoorGeneric door : doors) {
            // A keypad that was configured before its door existed adopts the door on first use.
            if (!door.isKeypadBound()) {
                door.bindKeypadCode(storedCode);
                door.setKeypadOwner(ownerId, ownerName);
            }
            if (!entered.equals(door.getKeypadCode())) continue;
            // A scanner or net-wide lockdown outranks the keypad; report a denial rather than a
            // silent success.
            if (door.isLockedDown()
                    || SecurityEvents.isLockdown(world, door.getPos())
                    || SecurityEvents.isShutdown(world, door.getPos())) {
                continue;
            }
            door.toggle();
            toggled = true;
        }
        for (TileEntityArmorCage cage : cages) {
            // A keypad that was configured before its cage existed adopts the cage on first use.
            if (!cage.isKeypadBound()) {
                cage.bindKeypadCode(storedCode);
                cage.setKeypadOwner(ownerId, ownerName);
            }
            if (!entered.equals(cage.getKeypadCode())) continue;
            if (cage.isLockedDown()
                    || SecurityEvents.isLockdown(world, cage.getPos())
                    || SecurityEvents.isShutdown(world, cage.getPos())) {
                continue;
            }
            if (cage.toggle()) toggled = true;
        }
        showFeedback(toggled ? Feedback.SUCCESS : Feedback.DENIED);
    }

    private boolean isAuthorized(TileEntityDoorGeneric door) {
        return !storedCode.isEmpty() && storedCode.equals(door.getKeypadCode());
    }

    private boolean isAuthorized(TileEntityArmorCage cage) {
        return !storedCode.isEmpty() && storedCode.equals(cage.getKeypadCode());
    }

    /** Server side: advances the screwdriver reset sequence. */
    public void onScrewdriverUse(EntityPlayer player) {
        if (world == null || world.isRemote || !hasStoredCode()) return;
        if (hasOwner() && !isOwnedBy(player)) {
            msg(player, "ntmdoors.msg.keypad_owner_only");
            return;
        }
        entry = "";
        linking = false;
        advanceReset();
        showFeedback(Feedback.NONE);
        sync();
    }

    /**
     * Server side: sneak + right click with the screwdriver. Cycles the binding mode while the pad
     * is unused; once it is bound, the only screwdriver action is the reset sequence.
     */
    public void onScrewdriverSneak(EntityPlayer player) {
        if (world == null || world.isRemote) return;
        if (hasOwner() && !isOwnedBy(player)) {
            msg(player, "ntmdoors.msg.keypad_owner_only");
            return;
        }
        entry = "";
        showFeedback(Feedback.NONE);
        if (isBound()) {
            linking = false;
            if (!hasStoredCode()) {
                // Links without a code were never usable: the screwdriver clears them.
                clearBindings();
                msg(player, "ntmdoors.msg.bind_cleared");
            } else {
                advanceReset();
            }
            sync();
            return;
        }
        bindMode = bindMode.next();
        linking = bindMode != BindMode.NONE;
        pendingConfirm = false;
        msg(player, modeMessage(bindMode));
        sync();
    }

    /** Walks the reset prompt: confirm, then current code, then cancel. */
    private void advanceReset() {
        switch (mode) {
            case RESET_CONFIRM:
                mode = Mode.RESET_ENTER;
                break;
            case RESET_ENTER:
                mode = storedCode.isEmpty() ? Mode.SET_CODE : Mode.ENTER_CODE; // cancel
                break;
            default:
                mode = Mode.RESET_CONFIRM;
        }
    }

    /**
     * Server side: links a door while the player is linking. The door must be closed, within range
     * and not already locked to another keypad's code.
     */
    public boolean bindDoor(TileEntityDoorGeneric door, EntityPlayer player) {
        if (world == null || world.isRemote || door == null) return false;
        if (hasOwner() && !isOwnedBy(player)) {
            msg(player, "ntmdoors.msg.keypad_owner_only");
            return false;
        }
        if (!linking || bindMode == BindMode.NONE) return false;
        if (mode == Mode.RESET_CONFIRM || mode == Mode.RESET_ENTER) return false;
        if (!door.acceptsKeypad()) {
            // Security doors never take a keypad code. Locked doors do, like normal ones.
            showFeedback(Feedback.UNABLE);
            sync();
            msg(player, "ntmdoors.msg.bind_no_keypad");
            return false;
        }
        if (door.getState() != DoorState.CLOSED) {
            msg(player, "ntmdoors.msg.bind_open");
            return false;
        }
        if (door.isBoundToScanner()) {
            // A door is either keypad-driven or scanner-driven, never both.
            showFeedback(Feedback.UNABLE);
            sync();
            msg(player, "ntmdoors.msg.bind_scanner");
            return false;
        }
        if (pos.distanceSq(door.getPos()) > MAX_BIND_DISTANCE * MAX_BIND_DISTANCE) {
            msg(player, "ntmdoors.msg.bind_far");
            return false;
        }

        int existing = boundDoors.indexOf(door.getPos());
        if (existing >= 0) {
            pendingConfirm = true;
            sync();
            if (bindMode == BindMode.MULTI) {
                msgMultiBound(player, doorCount);
            } else {
                msg(player, "ntmdoors.msg.bind_success");
            }
            return true;
        }

        if (door.isKeypadBound()) {
            msg(player, "ntmdoors.msg.bind_code");
            return false;
        }

        if (bindMode == BindMode.DISTANCE) {
            if (!boundDoors.isEmpty() || !boundCages.isEmpty()) {
                msg(player, "ntmdoors.msg.bind_one");
                return false;
            }
        } else if (boundDoors.size() + boundCages.size() >= MULTI_SLOTS) {
            msg(player, "ntmdoors.msg.bind_full");
            return false;
        }

        boundDoors.add(door.getPos().toImmutable());
        refreshCount();
        pendingConfirm = true;
        sync();
        if (bindMode == BindMode.MULTI) {
            msgMultiBound(player, doorCount);
        } else {
            msg(player, "ntmdoors.msg.bind_success");
        }
        return true;
    }

    /**
     * Server side: links an armor cage while the player is linking. The cage must be closed,
     * within range and not already locked to a keypad code or a keycard scanner.
     */
    public boolean bindCage(TileEntityArmorCage cage, EntityPlayer player) {
        if (world == null || world.isRemote || cage == null) return false;
        if (hasOwner() && !isOwnedBy(player)) {
            msg(player, "ntmdoors.msg.keypad_owner_only");
            return false;
        }
        if (!linking || bindMode == BindMode.NONE) return false;
        if (mode == Mode.RESET_CONFIRM || mode == Mode.RESET_ENTER) return false;
        if (cage.isOpen()) {
            msg(player, "ntmdoors.msg.bind_cage_open");
            return false;
        }
        if (cage.isBoundToScanner()) {
            showFeedback(Feedback.UNABLE);
            sync();
            msg(player, "ntmdoors.msg.bind_cage_scanner");
            return false;
        }
        if (pos.distanceSq(cage.getPos()) > MAX_BIND_DISTANCE * MAX_BIND_DISTANCE) {
            msg(player, "ntmdoors.msg.bind_far");
            return false;
        }

        int existing = boundCages.indexOf(cage.getPos());
        if (existing >= 0) {
            pendingConfirm = true;
            sync();
            if (bindMode == BindMode.MULTI) {
                msgMultiBound(player, doorCount);
            } else {
                msg(player, "ntmdoors.msg.bind_success");
            }
            return true;
        }

        if (cage.isKeypadBound()) {
            msg(player, "ntmdoors.msg.bind_cage_code");
            return false;
        }

        if (bindMode == BindMode.DISTANCE) {
            if (!boundDoors.isEmpty() || !boundCages.isEmpty()) {
                msg(player, "ntmdoors.msg.bind_one");
                return false;
            }
        } else if (boundDoors.size() + boundCages.size() >= MULTI_SLOTS) {
            msg(player, "ntmdoors.msg.bind_full");
            return false;
        }

        boundCages.add(cage.getPos().toImmutable());
        refreshCount();
        pendingConfirm = true;
        sync();
        if (bindMode == BindMode.MULTI) {
            msgMultiBound(player, doorCount);
        } else {
            msg(player, "ntmdoors.msg.bind_success");
        }
        return true;
    }

    private void enterDigit(int digit) {
        if (entry.length() >= CODE_LENGTH) return;
        showFeedback(Feedback.NONE);
        entry += digit;
    }

    private void showFeedback(Feedback value) {
        feedback = value;
        // "Unable to bound" is a placement warning, so keep it up longer than a result flash.
        feedbackTicks = value == Feedback.NONE ? 0 : value == Feedback.UNABLE ? 60 : 20;
        blackScreenTicks = 0;
        playFeedbackSound(value);
        if (value == Feedback.SUCCESS) fireRedstoneEvent(true);
        else if (value == Feedback.DENIED) fireRedstoneEvent(false);
    }

    /**
     * Success and failure chime for a keypad result. The scanner's granted/denied sounds keep the
     * two access machines consistent, and every result is heard at the pad even if the door is
     * driven from a distance.
     */
    private void playFeedbackSound(Feedback value) {
        if (world == null || world.isRemote) return;
        switch (value) {
            case SUCCESS:
            case CODE_SET:
            case RESET_DONE:
            case CODE_SYNCED:
                world.playSound(null, pos, ModSounds.SCANNER_BUTTON3,
                        SoundCategory.BLOCKS, FEEDBACK_VOLUME, 1F);
                break;
            case DENIED:
            case UNABLE:
            case DISABLED:
                world.playSound(null, pos, ModSounds.SCANNER_BUTTON8,
                        SoundCategory.BLOCKS, FEEDBACK_VOLUME, 1F);
                break;
            default:
                break;
        }
    }

    /** Drops the keypad back to "unconfigured", without touching any door or armor cage. */
    private void clearBindings() {
        storedCode = "";
        entry = "";
        mode = Mode.SET_CODE;
        showFeedback(Feedback.NONE);
        linking = false;
        pendingConfirm = false;
        bindMode = BindMode.NONE;
        boundDoors.clear();
        boundCages.clear();
        doorCount = 0;
    }

    // ------------------------------------------------------------ door and armor cage linking

    /**
     * The door this keypad is attached to, or null when no door cell touches the keypad. Only the
     * 26 neighbouring cells are considered: a keypad must sit next to the door to bind, auto-sync
     * or operate it.
     */
    @Nullable
    public TileEntityDoorGeneric findDoor() {
        return findAdjacentDoor(false);
    }

    /** The armor cage core touching this keypad, or null when no cage cell is adjacent. */
    @Nullable
    public TileEntityArmorCage findCage() {
        return findAdjacentCage();
    }

    /** Closest armor cage core touching this keypad (any of the 45 cage cells). */
    @Nullable
    private TileEntityArmorCage findAdjacentCage() {
        if (world == null) return null;
        TileEntityArmorCage best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockPos p = pos.add(dx, dy, dz);
                    if (!world.isBlockLoaded(p)) continue;
                    if (!(world.getBlockState(p).getBlock() instanceof BlockArmorCage)) continue;
                    TileEntity te = world.getTileEntity(p);
                    BlockPos corePos;
                    if (te instanceof TileEntityArmorCage) {
                        corePos = p;
                    } else if (te instanceof TileEntityArmorCagePart) {
                        corePos = ((TileEntityArmorCagePart) te).getCorePos();
                    } else {
                        continue;
                    }
                    if (corePos == null) continue;
                    TileEntity coreTe = world.getTileEntity(corePos);
                    if (!(coreTe instanceof TileEntityArmorCage)) continue;
                    TileEntityArmorCage core = (TileEntityArmorCage) coreTe;
                    if (!core.isCageCore()) continue;
                    double d2 = p.distanceSq(pos);
                    if (d2 < bestDist) {
                        bestDist = d2;
                        best = core;
                    }
                }
            }
        }
        return best;
    }

    /**
     * Every armor cage this keypad can operate. Unconfigured pads use an adjacent cage only when
     * no bindable door touches the pad; distance and multi pads use their linked cages. Stale
     * links are dropped as they are found.
     */
    public List<TileEntityArmorCage> controlCages() {
        List<TileEntityArmorCage> cages = new ArrayList<>();
        if (world == null) return cages;

        if (bindMode == BindMode.NONE) {
            if (findDoor() == null) {
                TileEntityArmorCage adjacent = findAdjacentCage();
                if (adjacent != null && !adjacent.isBoundToScanner()) cages.add(adjacent);
            }
            return cages;
        }

        boolean dropped = false;
        for (Iterator<BlockPos> it = boundCages.iterator(); it.hasNext(); ) {
            BlockPos p = it.next();
            if (!world.isBlockLoaded(p)) continue;
            TileEntity te = world.getTileEntity(p);
            if (te instanceof TileEntityArmorCage && ((TileEntityArmorCage) te).isCageCore()) {
                TileEntityArmorCage cage = (TileEntityArmorCage) te;
                if (cage.isBoundToScanner()) {
                    it.remove();
                    dropped = true;
                    continue;
                }
                if (!containsCage(cages, cage.getPos())) cages.add(cage);
            } else {
                it.remove();
                dropped = true;
            }
        }
        if (dropped) {
            refreshCount();
            markDirty();
            sync();
        }
        return cages;
    }

    private static boolean containsCage(List<TileEntityArmorCage> cages, BlockPos pos) {
        for (TileEntityArmorCage cage : cages) {
            if (cage.getPos().equals(pos)) return true;
        }
        return false;
    }

    /**
     * The closest door core touching this keypad. Security doors are skipped unless
     * {@code includeSecurity} is set, which placement uses to report that the pad cannot bind.
     */
    @Nullable
    private TileEntityDoorGeneric findAdjacentDoor(boolean includeSecurity) {
        if (world == null) return null;

        TileEntityDoorGeneric best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockPos p = pos.add(dx, dy, dz);
                    if (!world.isBlockLoaded(p)) continue;
                    TileEntity te = world.getTileEntity(p);
                    TileEntityDoorGeneric core;
                    if (te instanceof TileEntityDoorGeneric) {
                        core = (TileEntityDoorGeneric) te;
                    } else if (te instanceof TileEntityDoorPart) {
                        // Large doors put the core far from the keypad, so link through the
                        // adjacent door cell instead of requiring the core itself to touch.
                        BlockPos corePos = ((TileEntityDoorPart) te).corePos;
                        TileEntity coreTe = corePos == null ? null : world.getTileEntity(corePos);
                        if (!(coreTe instanceof TileEntityDoorGeneric)) continue;
                        core = (TileEntityDoorGeneric) coreTe;
                    } else {
                        continue;
                    }
                    double d2 = p.distanceSq(pos);
                    if (!includeSecurity && !core.acceptsKeypad()) continue;
                    if (d2 < bestDist) {
                        bestDist = d2;
                        best = core;
                    }
                }
            }
        }
        return best;
    }

    /**
     * Every door this keypad can operate. Unconfigured pads use the adjacent door; distance and
     * multi pads use their linked doors. Stale links are dropped as they are found.
     */
    public List<TileEntityDoorGeneric> controlDoors() {
        List<TileEntityDoorGeneric> doors = new ArrayList<>();
        if (world == null) return doors;

        if (bindMode == BindMode.NONE) {
            TileEntityDoorGeneric adjacent = findDoor();
            // Scanner-controlled doors are off limits, the same way keypad-bound doors are off
            // limits to scanners: a door is driven by one system or the other, never both.
            if (adjacent != null && !adjacent.isBoundToScanner()) doors.add(adjacent);
            return doors;
        }

        boolean dropped = false;
        for (Iterator<BlockPos> it = boundDoors.iterator(); it.hasNext(); ) {
            BlockPos p = it.next();
            if (!world.isBlockLoaded(p)) continue;
            TileEntity te = world.getTileEntity(p);
            if (te instanceof TileEntityDoorGeneric) {
                TileEntityDoorGeneric door = (TileEntityDoorGeneric) te;
                if (!door.acceptsKeypad() || door.isBoundToScanner()) {
                    // Security doors are never keypad-driven, and scanner-controlled doors are
                    // off limits; drop any stale link.
                    it.remove();
                    dropped = true;
                    continue;
                }
                if (!containsDoor(doors, door.getPos())) doors.add(door);
            } else {
                it.remove();
                dropped = true;
            }
        }
        if (dropped) {
            refreshCount();
            markDirty();
            sync();
        }
        return doors;
    }

    private static boolean containsDoor(List<TileEntityDoorGeneric> doors, BlockPos pos) {
        for (TileEntityDoorGeneric door : doors) {
            if (door.getPos().equals(pos)) return true;
        }
        return false;
    }

    /**
     * Server side: forgets a door that was destroyed. A replacement placed in the same position is
     * a new door and must be linked again instead of inheriting the old link.
     */
    public void unbindDoor(BlockPos doorPos) {
        if (world == null || world.isRemote || doorPos == null) return;
        if (!boundDoors.remove(doorPos)) return;
        refreshCount();
        if (boundDoors.isEmpty() && boundCages.isEmpty()) pendingConfirm = false;
        sync();
    }

    /** Server side: forgets an armor cage that was destroyed or rebound. */
    public void unbindCage(BlockPos cagePos) {
        if (world == null || world.isRemote || cagePos == null) return;
        if (!boundCages.remove(cagePos)) return;
        refreshCount();
        if (boundDoors.isEmpty() && boundCages.isEmpty()) pendingConfirm = false;
        sync();
    }

    /**
     * Called when a keypad is placed. If the adjacent door or cage is already bound to a code, the
     * new keypad adopts it so both sides work without re-entering the code. Ownership of the new
     * pad transfers to the owner of the existing keypad protecting that target (or the owner
     * remembered on the target when the original keypad was broken); legacy ownerless setups stay
     * ownerless.
     */
    public void syncWithDoor(@Nullable EntityPlayer placer) {
        if (world == null || world.isRemote) return;
        setPlacerOwner(placer);
        if (placer != null) {
            // The owner is server-only at placement time; let nearby clients see it.
            sync();
        }

        // Prefer a door a keypad is allowed to drive. Security doors are deliberately skipped by
        // findDoor(), so they are only consulted when there is nothing bindable next to the pad.
        TileEntityDoorGeneric door = findDoor();
        if (door != null) {
            if (door.isBoundToScanner()) {
                showFeedback(Feedback.UNABLE);
                sync();
                return;
            }
            if (!door.isKeypadBound() || placer == null) return;
            inheritOwner(door, null);
            storedCode = door.getKeypadCode();
            mode = Mode.ENTER_CODE;
            entry = "";
            pendingConfirm = false;
            showFeedback(Feedback.CODE_SYNCED);
            sync();
            return;
        }

        // An armor cage touching the pad adopts its saved code the same way.
        TileEntityArmorCage cage = findAdjacentCage();
        if (cage != null) {
            if (cage.isBoundToScanner()) {
                showFeedback(Feedback.UNABLE);
                sync();
                return;
            }
            if (!cage.isKeypadBound() || placer == null) return;
            inheritOwner(null, cage);
            storedCode = cage.getKeypadCode();
            mode = Mode.ENTER_CODE;
            entry = "";
            pendingConfirm = false;
            showFeedback(Feedback.CODE_SYNCED);
            sync();
            return;
        }

        // Only a security door touches this pad: say why it cannot be bound, whatever the door's
        // own binding state is.
        TileEntityDoorGeneric security = findAdjacentDoor(true);
        if (security != null && !security.acceptsKeypad()) {
            showFeedback(Feedback.UNABLE);
            sync();
        }
    }

    /**
     * Takes ownership from the keypad(s) already controlling the target, or from the owner
     * remembered on the target's binding when the old keypad was broken. When neither exists the
     * pad becomes ownerless, matching legacy behaviour.
     */
    private void inheritOwner(@Nullable TileEntityDoorGeneric door, @Nullable TileEntityArmorCage cage) {
        // Scan every loaded keypad: remote keypad bindings can sit up to 32 blocks from the door,
        // which may be slightly beyond 32 blocks from this new pad next to the door.
        for (TileEntity te : new ArrayList<>(world.loadedTileEntityList)) {
            if (!(te instanceof TileEntityDoorKeypad)) continue;
            TileEntityDoorKeypad other = (TileEntityDoorKeypad) te;
            if (other == this || !other.hasOwner()) continue;
            if (door != null && other.controls(door)) {
                setOwner(other.getOwnerId(), other.getOwnerName());
                return;
            }
            if (cage != null && other.controls(cage)) {
                setOwner(other.getOwnerId(), other.getOwnerName());
                return;
            }
        }
        if (door != null && door.hasKeypadOwner()) {
            setOwner(door.getKeypadOwner(), door.getKeypadOwnerName());
        } else if (cage != null && cage.hasKeypadOwner()) {
            setOwner(cage.getKeypadOwner(), cage.getKeypadOwnerName());
        } else {
            setOwner(null, "");
        }
    }

    /** Other keypads within binding range that are linked to the same door. */
    private List<TileEntityDoorKeypad> keypadsSharing(TileEntityDoorGeneric door) {
        List<TileEntityDoorKeypad> keypads = new ArrayList<>();
        if (world == null) return keypads;
        // A pad can be linked from anywhere within MAX_BIND_DISTANCE, so scan the loaded tile
        // entities instead of a small cube around this pad; a fixed 8-block scan used to miss
        // remote links and leave them alive after a reset.
        double max = MAX_BIND_DISTANCE * MAX_BIND_DISTANCE;
        for (TileEntity te : new ArrayList<>(world.loadedTileEntityList)) {
            if (!(te instanceof TileEntityDoorKeypad)) continue;
            TileEntityDoorKeypad other = (TileEntityDoorKeypad) te;
            if (other == this || other.getPos().distanceSq(pos) > max) continue;
            if (other.controls(door)) keypads.add(other);
        }
        return keypads;
    }

    /** Other keypads within binding range that are linked to the same armor cage. */
    private List<TileEntityDoorKeypad> keypadsSharing(TileEntityArmorCage cage) {
        List<TileEntityDoorKeypad> keypads = new ArrayList<>();
        if (world == null) return keypads;
        double max = MAX_BIND_DISTANCE * MAX_BIND_DISTANCE;
        for (TileEntity te : new ArrayList<>(world.loadedTileEntityList)) {
            if (!(te instanceof TileEntityDoorKeypad)) continue;
            TileEntityDoorKeypad other = (TileEntityDoorKeypad) te;
            if (other == this || other.getPos().distanceSq(pos) > max) continue;
            if (other.controls(cage)) keypads.add(other);
        }
        return keypads;
    }

    /** True when this keypad can operate the door in its current configuration. */
    private boolean controls(TileEntityDoorGeneric door) {
        if (bindMode == BindMode.NONE) {
            TileEntityDoorGeneric adjacent = findDoor();
            return adjacent != null && adjacent.getPos().equals(door.getPos());
        }
        for (BlockPos p : boundDoors) {
            if (p.equals(door.getPos())) return true;
        }
        return false;
    }

    /** True when this keypad can operate the armor cage in its current configuration. */
    private boolean controls(TileEntityArmorCage cage) {
        if (bindMode == BindMode.NONE) {
            if (findDoor() != null) return false;
            TileEntityArmorCage adjacent = findAdjacentCage();
            return adjacent != null && adjacent.getPos().equals(cage.getPos());
        }
        for (BlockPos p : boundCages) {
            if (p.equals(cage.getPos())) return true;
        }
        return false;
    }

    /**
     * Unbinds every controlled door and armor cage and clears the code from this keypad and its
     * neighbours. The reset follows the whole cluster: a keypad that shares one of these targets
     * may also control further targets, and those must be cleared too or they stay bound with no
     * usable pad.
     */
    private void resetCodes(List<TileEntityDoorGeneric> doors, List<TileEntityArmorCage> cages) {
        List<TileEntityDoorGeneric> allDoors = new ArrayList<>(doors);
        List<TileEntityArmorCage> allCages = new ArrayList<>(cages);
        List<TileEntityDoorKeypad> pads = new ArrayList<>();
        for (int i = 0; i < allDoors.size(); i++) {
            for (TileEntityDoorKeypad other : keypadsSharing(allDoors.get(i))) {
                if (!pads.contains(other)) pads.add(other);
                for (TileEntityDoorGeneric otherDoor : other.controlDoors()) {
                    if (!containsDoor(allDoors, otherDoor.getPos())) allDoors.add(otherDoor);
                }
                for (TileEntityArmorCage otherCage : other.controlCages()) {
                    if (!containsCage(allCages, otherCage.getPos())) allCages.add(otherCage);
                }
            }
        }
        for (int i = 0; i < allCages.size(); i++) {
            for (TileEntityDoorKeypad other : keypadsSharing(allCages.get(i))) {
                if (!pads.contains(other)) pads.add(other);
                for (TileEntityDoorGeneric otherDoor : other.controlDoors()) {
                    if (!containsDoor(allDoors, otherDoor.getPos())) allDoors.add(otherDoor);
                }
                for (TileEntityArmorCage otherCage : other.controlCages()) {
                    if (!containsCage(allCages, otherCage.getPos())) allCages.add(otherCage);
                }
            }
        }
        for (TileEntityDoorKeypad pad : pads) {
            pad.clearBindings();
            pad.sync();
        }
        for (TileEntityDoorGeneric door : allDoors) door.clearKeypadCode();
        for (TileEntityArmorCage cage : allCages) cage.clearKeypadCode();
        clearBindings();
    }

    private static String modeMessage(BindMode mode) {
        switch (mode) {
            case DISTANCE:
                return "ntmdoors.msg.mode_distance";
            case MULTI:
                return "ntmdoors.msg.mode_multi";
            default:
                return "ntmdoors.msg.mode_off";
        }
    }

    /** Chat feedback for a multi link, worded for the number of doors now on the pad. */
    private static void msgMultiBound(EntityPlayer player, int count) {
        if (count == 1) {
            msg(player, "ntmdoors.msg.bind_multi_success_one");
        } else {
            msg(player, "ntmdoors.msg.bind_multi_success", count);
        }
    }

    private static void msg(EntityPlayer player, String key, Object... args) {
        player.sendStatusMessage(new TextComponentTranslation(key, args), true);
    }

    // ------------------------------------------------------------ persistence / sync

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setString("stored", storedCode);
        tag.setString("securityCode", securityCode);
        tag.setBoolean("securityCodeSet", securityCodeSet);
        tag.setString("entry", entry);
        tag.setInteger("mode", mode.ordinal());
        tag.setInteger("feedback", feedback.ordinal());
        tag.setInteger("feedbackTicks", feedbackTicks);
        tag.setInteger("blackScreen", blackScreenTicks);
        tag.setByteArray("cooldowns", cooldowns.clone());
        tag.setInteger("bindMode", bindMode.ordinal());
        tag.setBoolean("linking", linking);
        tag.setBoolean("pendingConfirm", pendingConfirm);
        tag.setInteger("doorCount", doorCount);
        tag.setBoolean("enabled", enabled);
        tag.setBoolean("onFail", redstoneEvents[RS_FAIL]);
        tag.setBoolean("onSuccess", redstoneEvents[RS_SUCCESS]);
        tag.setString("owner", ownerId == null ? "" : ownerId.toString());
        tag.setString("ownerName", ownerName);
        redstoneBinding.writeToNBT(tag);

        NBTTagList links = new NBTTagList();
        for (BlockPos p : boundDoors) {
            NBTTagCompound link = new NBTTagCompound();
            link.setInteger("x", p.getX());
            link.setInteger("y", p.getY());
            link.setInteger("z", p.getZ());
            links.appendTag(link);
        }
        tag.setTag("boundDoors", links);
        NBTTagList cageLinks = new NBTTagList();
        for (BlockPos p : boundCages) {
            NBTTagCompound link = new NBTTagCompound();
            link.setInteger("x", p.getX());
            link.setInteger("y", p.getY());
            link.setInteger("z", p.getZ());
            cageLinks.appendTag(link);
        }
        tag.setTag("boundCages", cageLinks);
        return tag;
    }

    /** Update packets need the LCD state but never the code or the target positions. */
    @Override
    protected NBTTagCompound writeSyncTag(NBTTagCompound tag) {
        writeToNBT(tag);
        tag.removeTag("stored");
        tag.removeTag("securityCode");
        tag.removeTag("boundDoors");
        tag.removeTag("boundCages");
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("mode")) {
            storedCode = tag.getString("stored");
            mode = Mode.byId(tag.getInteger("mode"));
        } else if (tag.hasKey("stored")) {
            // Pre-reset saves stored the code as an int (negative = none) and had no mode.
            int old = tag.getInteger("stored");
            storedCode = old < 0 ? "" : Integer.toString(old);
            mode = storedCode.isEmpty() ? Mode.SET_CODE : Mode.ENTER_CODE;
        } else {
            storedCode = "";
            mode = Mode.SET_CODE;
        }
        securityCode = tag.getString("securityCode");
        securityCodeSet = tag.hasKey("securityCodeSet")
                ? tag.getBoolean("securityCodeSet") : !securityCode.isEmpty();
        entry = tag.getString("entry");
        feedback = Feedback.byId(tag.getInteger("feedback"));
        feedbackTicks = tag.getInteger("feedbackTicks");
        blackScreenTicks = tag.getInteger("blackScreen");

        NBTTagList links = tag.getTagList("boundDoors", 10);
        if (tag.hasKey("bindMode")) {
            bindMode = BindMode.byId(tag.getInteger("bindMode"));
        } else if (tag.getBoolean("distance") || links.tagCount() > 0) {
            // 1.0.20 saves only had the distance toggle.
            bindMode = BindMode.DISTANCE;
        } else {
            bindMode = BindMode.NONE;
        }
        linking = tag.getBoolean("linking");
        pendingConfirm = tag.getBoolean("pendingConfirm");

        boundDoors.clear();
        for (int i = 0; i < links.tagCount(); i++) {
            NBTTagCompound link = links.getCompoundTagAt(i);
            boundDoors.add(new BlockPos(link.getInteger("x"), link.getInteger("y"), link.getInteger("z")));
        }
        boundCages.clear();
        NBTTagList cageLinks = tag.getTagList("boundCages", 10);
        for (int i = 0; i < cageLinks.tagCount(); i++) {
            NBTTagCompound link = cageLinks.getCompoundTagAt(i);
            boundCages.add(new BlockPos(link.getInteger("x"), link.getInteger("y"), link.getInteger("z")));
        }
        if (tag.hasKey("boundDoors")) {
            refreshCount();
        } else {
            doorCount = tag.hasKey("doorCount") ? tag.getInteger("doorCount") : (boundDoors.size() + boundCages.size());
        }
        enabled = !tag.hasKey("enabled") || tag.getBoolean("enabled");
        redstoneEvents[RS_FAIL] = tag.getBoolean("onFail");
        redstoneEvents[RS_SUCCESS] = tag.getBoolean("onSuccess");
        ownerId = null;
        String ownerTag = tag.getString("owner");
        if (!ownerTag.isEmpty()) {
            try {
                ownerId = UUID.fromString(ownerTag);
            } catch (IllegalArgumentException ignored) {
                // Malformed owner data is treated as a legacy ownerless keypad.
            }
        }
        ownerName = ownerId == null ? "" : tag.getString("ownerName");
        redstoneBinding.readFromNBT(tag);

        byte[] cd = tag.getByteArray("cooldowns");
        if (cd.length == BUTTONS) {
            System.arraycopy(cd, 0, cooldowns, 0, BUTTONS);
        } else {
            Arrays.fill(cooldowns, (byte) 0);
        }
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
    }

    @Override
    public double getMaxRenderDistanceSquared() {
        return Double.MAX_VALUE;
    }
}
