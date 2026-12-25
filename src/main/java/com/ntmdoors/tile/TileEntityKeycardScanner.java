// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.block.BlockArmorCage;
import com.ntmdoors.block.BlockDoorGeneric;
import com.ntmdoors.client.ScannerLoopSound;
import com.ntmdoors.door.DoorDecl;
import com.ntmdoors.door.DoorState;
import com.ntmdoors.item.ItemCreativeKeycard;
import com.ntmdoors.item.ItemRfidCard;
import com.ntmdoors.monitor.SecurityEvents;
import com.ntmdoors.util.BiometricIds;
import com.ntmdoors.util.Biometrics;
import com.ntmdoors.util.BlockPositions;
import com.ntmdoors.util.Codes;
import com.ntmdoors.util.ModSounds;
import com.ntmdoors.util.PrivateKeys;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Keycard reader tile entity. It owns the list of doors and armor cages bound to it and the
 * screen state.
 *
 * <p>Binding is a short session: a screwdriver sneak-click opens it, sneak-clicking closed doors
 * or armor cages selects them, and a screwdriver click on the scanner commits the selection. The
 * binding is also recorded on each target, so destroying the scanner leaves them bound; a
 * replacement scanner placed in the same spot adopts them again on its first tick.</p>
 */
public class TileEntityKeycardScanner extends TileEntitySynced
        implements ITickable, RedstoneBindingHost, AssignedKeyDevice {

    public enum State {
        IDLE, BINDING, SCANNING, GRANTED, DENIED, SYNCED
    }

    /** One enrolled identity: the UUID stored on a card plus the cached name to display. */
    public static final class BiometricId {

        public final String uuid;
        public final String name;

        public BiometricId(String uuid, String name) {
            this.uuid = uuid;
            this.name = name;
        }
    }

    private static final State[] STATES = State.values();

    /** Same cap as the keypad's multi binding. */
    public static final int MAX_DOORS = 9;
    public static final double MAX_BIND_DISTANCE = 32D;
    /** Digits allowed in the Operator Keycard security code, matching a keypad. */
    public static final int CODE_LENGTH = 6;
    /** How long a correct code leaves the assignment screen usable. */
    public static final int CODE_SESSION_TICKS = 20 * 120;
    /** Failed cards or codes tolerated by Lockout Mode before it locks the reader. */
    public static final int LOCKOUT_FAILURES = 3;
    /** Five minutes of lockout, in ticks. */
    public static final int LOCKOUT_TICKS = 20 * 60 * 5;

    public static final int RS_SCAN_FAIL = 0;
    public static final int RS_SCAN_SUCCESS = 1;
    public static final int RS_MATCH_FAIL = 2;
    public static final int RS_MATCH_SUCCESS = 3;
    public static final int RS_KEY_FAIL = 4;
    public static final int RS_KEY_SUCCESS = 5;
    public static final int RS_BIOMETRIC_FAIL = 6;
    public static final int RS_BIOMETRIC_SUCCESS = 7;
    public static final int RS_LOCKOUT = 8;
    public static final int RS_EVENT_COUNT = 9;

    private final boolean[] redstoneEvents = new boolean[RS_EVENT_COUNT];
    private final RedstoneBinding redstoneBinding = new RedstoneBinding(this);

    /** Ticks the "Scanning" text stays up before the result is shown. */
    private static final int SCAN_TICKS = 20;
    /** Ticks the granted / denied result stays up. */
    private static final int RESULT_TICKS = 40;
    /** A binding session the player walks away from expires after a minute. */
    private static final int BINDING_TICKS = 20 * 60;
    /** Scanner-opened doors close themselves again after ten seconds. */
    private static final int AUTO_CLOSE_TICKS = 20 * 10;
    /** Quieter than the door movement sounds: a scanner sits at head height next to the player. */
    private static final float SOUND_VOLUME = 0.8F;

    private final List<BlockPos> boundDoors = new ArrayList<>();
    /** Doors selected in the current session but not committed yet. */
    private final List<BlockPos> pendingDoors = new ArrayList<>();
    /** Armor cages controlled by this scanner. Server-only. */
    private final List<BlockPos> boundCages = new ArrayList<>();
    /** Armor cages selected in the current session but not committed yet. */
    private final List<BlockPos> pendingCages = new ArrayList<>();

    private State state = State.IDLE;
    private int ticks;
    /** Count shown by the screen: bound doors plus the pending selection. */
    private int visibleCount;
    /** Synced committed door count, so a client can tell the scanner is in use. */
    private int boundDoorCount;
    /** Synced mirror of {@link #securityCode}; the digits themselves never leave the server. */
    private boolean codeSet;

    /**
     * The 1-6 digit code an Operator Keycard sets on its first visit. Empty until then; it is never
     * sent to clients, only whether one exists.
     */
    private String securityCode = "";
    /** True after the settings page cleared the code; stops a door from donating the old one back. */
    private boolean codeCleared;

    /** Private keys that may open this scanner's doors. Synced so the assignment screen sees them. */
    private final List<PrivateKeys.Key> assignedKeys = new ArrayList<>();

    /** Biometric identities that may open this scanner's doors. Synced like the keys. */
    private final List<BiometricId> assignedIds = new ArrayList<>();

    /**
     * True when a biometric identity only works for the player it belongs to. A card can be handed
     * to someone else; with this on, the identity it carries stops working for them.
     */
    private boolean matchHolder = true;

    /** Manual emergency lock: the bound doors stay shut and no card opens them. */
    private boolean lockdown;
    /** Security-net switch. Off ignores card, key and biometric scans. */
    private boolean enabled = true;
    /** Automatic protection: repeated failures lock the reader for a few minutes. */
    private boolean lockoutMode;
    /** Access switches. Each one disables its own auth method, not the other. */
    private boolean ignoreKeys;
    private boolean ignoreIds;

    /** Synced mirror of {@link #lockoutTicks > 0}. */
    private boolean lockedOut;
    /** Synced mirror of whether a bound door is currently moving, so the GUI can lock its toggles. */
    private boolean doorsMoving;
    /** Server only: consecutive failures, reset by a successful code or scan. */
    private int failedAttempts;
    /** Server only: remaining lockout ticks; drives {@link #lockedOut}. */
    private int lockoutTicks;

    /** Server only. The player who just passed the code and may edit the assignment list. */
    @Nullable
    private UUID codeSessionPlayer;
    private int codeSessionTicks;

    /** Server only. The player currently binding this scanner, and the session clock. */
    @Nullable
    private UUID bindingPlayer;
    private int bindingTicks;

    /** Player who owns this scanner; null on legacy scanners placed before ownership existed. */
    @Nullable
    private UUID ownerId;
    private String ownerName = "";
    /** Server only: set on placement so the first restore passes ownership to the setup's owner. */
    private boolean pendingOwnerTransfer;
    /** Server only. The player whose card started the current scan. */
    @Nullable
    private UUID scanningPlayer;
    /**
     * Server only. Copies of the cards held when the scan started, so swapping cards during the
     * one-second read cannot change the result. Empty when no scan is running or the scan was
     * interrupted by a save.
     */
    private ItemStack scanMain = ItemStack.EMPTY;
    private ItemStack scanOff = ItemStack.EMPTY;
    /** Snapshot of the creative-card check at scan start, for the same reason. */
    private boolean scanCreative;

    private boolean restorePending;

    /** Client-side copy of the scanning loop; null while no scan is running. */
    @SideOnly(Side.CLIENT)
    private ScannerLoopSound scanSound;

    // ------------------------------------------------------------ state accessors

    public State getState() {
        return state;
    }

    public int getVisibleCount() {
        return visibleCount;
    }

    public boolean isBindingFor(@Nullable EntityPlayer player) {
        return player != null && bindingPlayer != null && bindingPlayer.equals(player.getUniqueID());
    }

    // ------------------------------------------------------------ ownership

    /** True when this scanner has a recorded owner. Legacy scanners stay ownerless. */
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

    /** Server side: records the placing player as owner when the scanner has none yet. */
    public void setOwner(@Nullable EntityPlayer player) {
        if (world == null || world.isRemote || player == null || ownerId != null) return;
        ownerId = player.getUniqueID();
        ownerName = player.getName();
        pendingOwnerTransfer = true;
        markDirty();
    }

    private void transferOwner(@Nullable UUID id, String name) {
        ownerId = id;
        ownerName = id == null ? "" : (name == null ? "" : name);
        markDirty();
    }

    /** True once at least one door or armor cage is committed; the Operator Keycard screen only applies then. */
    public boolean hasBoundDoors() {
        return boundDoorCount > 0;
    }

    /** True once an Operator Keycard has set the scanner's security code. */
    public boolean hasSecurityCode() {
        return codeSet;
    }

    /**
     * Server side: stores the code chosen on the first Operator Keycard visit. A scanner has one
     * code at a time; the settings page can clear it and start over.
     */
    public boolean setSecurityCode(String raw) {
        if (world == null || world.isRemote || hasSecurityCode()) return false;
        String code = sanitiseCode(raw);
        if (code.isEmpty()) return false;
        securityCode = code;
        codeSet = true;
        codeCleared = false;
        // The door or armor cage keeps a copy so breaking the scanner cannot reset the code.
        for (BlockPos doorPos : boundDoors) {
            TileEntity te = world.getTileEntity(doorPos);
            if (te instanceof TileEntityDoorGeneric) ((TileEntityDoorGeneric) te).setScannerCode(code);
        }
        for (BlockPos cagePos : boundCages) {
            TileEntity te = world.getTileEntity(cagePos);
            if (te instanceof TileEntityArmorCage) ((TileEntityArmorCage) te).setScannerCode(code);
        }
        sync();
        return true;
    }

    /**
     * Server side: keeps the scanner and its doors in step. A scanner with no code adopts the one
     * its doors remember - which is how a replacement after breaking the block keeps the old code -
     * then writes its code back onto every bound door. Returns true when a code was adopted.
     */
    private boolean syncSecurityCode() {
        if (world == null) return false;
        boolean adopted = false;
        if (!hasSecurityCode() && codeCleared) {
            // A reset must not be undone by an unloaded target still carrying the old digits.
            for (BlockPos doorPos : boundDoors) {
                TileEntity te = world.getTileEntity(doorPos);
                if (te instanceof TileEntityDoorGeneric) {
                    ((TileEntityDoorGeneric) te).clearScannerCode();
                }
            }
            for (BlockPos cagePos : boundCages) {
                TileEntity te = world.getTileEntity(cagePos);
                if (te instanceof TileEntityArmorCage) {
                    ((TileEntityArmorCage) te).clearScannerCode();
                }
            }
        } else if (!hasSecurityCode()) {
            for (BlockPos doorPos : boundDoors) {
                TileEntity te = world.getTileEntity(doorPos);
                if (!(te instanceof TileEntityDoorGeneric)) continue;
                String code = ((TileEntityDoorGeneric) te).getScannerCode();
                if (code == null || code.isEmpty()) continue;
                securityCode = code;
                codeSet = true;
                adopted = true;
                break;
            }
            if (!adopted) {
                for (BlockPos cagePos : boundCages) {
                    TileEntity te = world.getTileEntity(cagePos);
                    if (!(te instanceof TileEntityArmorCage)) continue;
                    String code = ((TileEntityArmorCage) te).getScannerCode();
                    if (code == null || code.isEmpty()) continue;
                    securityCode = code;
                    codeSet = true;
                    adopted = true;
                    break;
                }
            }
        }
        if (hasSecurityCode()) {
            for (BlockPos doorPos : boundDoors) {
                TileEntity te = world.getTileEntity(doorPos);
                if (te instanceof TileEntityDoorGeneric) {
                    ((TileEntityDoorGeneric) te).setScannerCode(securityCode);
                }
            }
            for (BlockPos cagePos : boundCages) {
                TileEntity te = world.getTileEntity(cagePos);
                if (te instanceof TileEntityArmorCage) {
                    ((TileEntityArmorCage) te).setScannerCode(securityCode);
                }
            }
        }
        return adopted;
    }

    /** True when the supplied digits match the stored code. */
    public boolean checkSecurityCode(String raw) {
        return hasSecurityCode() && securityCode.equals(sanitiseCode(raw));
    }

    /**
     * Server side: forgets the code on the scanner and on every bound door, so the next code entry
     * starts a fresh one. The caller's edit session is deliberately left open.
     */
    public boolean resetSecurityCode() {
        if (world == null || world.isRemote || !hasSecurityCode()) return false;
        securityCode = "";
        codeSet = false;
        codeCleared = true;
        failedAttempts = 0;
        clearLockout();
        for (BlockPos doorPos : boundDoors) {
            TileEntity te = world.getTileEntity(doorPos);
            if (te instanceof TileEntityDoorGeneric) {
                ((TileEntityDoorGeneric) te).clearScannerCode();
            }
        }
        for (BlockPos cagePos : boundCages) {
            TileEntity te = world.getTileEntity(cagePos);
            if (te instanceof TileEntityArmorCage) {
                ((TileEntityArmorCage) te).clearScannerCode();
            }
        }
        sync();
        return true;
    }

    /** Digits only, at most {@link #CODE_LENGTH} characters. */
    public static String sanitiseCode(String raw) {
        return Codes.sanitise(raw, CODE_LENGTH);
    }

    // ------------------------------------------------------------ key assignment

    /** The private keys currently allowed to open this scanner's doors. */
    public List<PrivateKeys.Key> getAssignedKeys() {
        return Collections.unmodifiableList(assignedKeys);
    }

    public boolean hasAssignedKey(String serial) {
        for (PrivateKeys.Key key : assignedKeys) {
            if (key.serial.equals(serial)) return true;
        }
        return false;
    }

    /** Server side: adds a key copied from the operator's card. */
    public boolean assignKey(PrivateKeys.Key key) {
        if (world == null || world.isRemote || key == null || key.serial.isEmpty()) return false;
        if (hasAssignedKey(key.serial)) return false;
        assignedKeys.add(key);
        sync();
        return true;
    }

    /** Server side: removes a key by serial. */
    public boolean unassignKey(String serial) {
        if (world == null || world.isRemote || serial == null) return false;
        for (int i = 0; i < assignedKeys.size(); i++) {
            if (assignedKeys.get(i).serial.equals(serial)) {
                assignedKeys.remove(i);
                sync();
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------ biometric assignment

    /** The identities currently allowed to open this scanner's doors. */
    public List<BiometricId> getAssignedIds() {
        return Collections.unmodifiableList(assignedIds);
    }

    @Override
    public List<BiometricIds.Entry> getAssignedBiometricIds() {
        List<BiometricIds.Entry> ids = new ArrayList<>(assignedIds.size());
        for (BiometricId id : assignedIds) ids.add(new BiometricIds.Entry(id.uuid, id.name));
        return Collections.unmodifiableList(ids);
    }

    public boolean hasAssignedId(String uuid) {
        for (BiometricId id : assignedIds) {
            if (id.uuid.equals(uuid)) return true;
        }
        return false;
    }

    /** Server side: adds an identity copied from the operator's card. */
    public boolean assignId(BiometricId id) {
        if (world == null || world.isRemote || id == null || id.uuid.isEmpty()) return false;
        if (hasAssignedId(id.uuid)) return false;
        assignedIds.add(id);
        sync();
        return true;
    }

    /** Server side: removes an identity by UUID. */
    public boolean unassignId(String uuid) {
        if (world == null || world.isRemote || uuid == null) return false;
        for (int i = 0; i < assignedIds.size(); i++) {
            if (assignedIds.get(i).uuid.equals(uuid)) {
                assignedIds.remove(i);
                sync();
                return true;
            }
        }
        return false;
    }

    /** True when a biometric identity only opens the door for the player it belongs to. */
    public boolean isMatchHolder() {
        return matchHolder;
    }

    /** Server side: toggles the holder check for this scanner. */
    public boolean setMatchHolder(boolean value) {
        if (world == null || world.isRemote || matchHolder == value) return false;
        matchHolder = value;
        sync();
        return true;
    }

    /** True while the manual emergency lock is holding the doors shut. */
    public boolean isLockdown() {
        return lockdown;
    }

    /** Server side: raises or lifts the emergency lock, closing every bound door when raised. */
    public boolean setLockdown(boolean value) {
        if (world == null || world.isRemote || lockdown == value) return false;
        lockdown = value;
        if (value) closeBoundDoors();
        sync();
        return true;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Server side: switches the scanner on or off from the Security net. */
    public boolean setEnabled(boolean value) {
        if (world == null || world.isRemote || enabled == value) return false;
        enabled = value;
        if (!value && state == State.SCANNING) {
            state = State.IDLE;
            ticks = 0;
            scanningPlayer = null;
            scanMain = ItemStack.EMPTY;
            scanOff = ItemStack.EMPTY;
            scanCreative = false;
        }
        sync();
        return true;
    }

    public boolean isLockoutMode() {
        return lockoutMode;
    }

    /** Server side: turning Lockout Mode off also clears a lockout that is already running. */
    public boolean setLockoutMode(boolean value) {
        if (world == null || world.isRemote || lockoutMode == value) return false;
        lockoutMode = value;
        if (!value) clearLockout();
        sync();
        return true;
    }

    public boolean isIgnoreKeys() {
        return ignoreKeys;
    }

    public boolean setIgnoreKeys(boolean value) {
        if (world == null || world.isRemote || ignoreKeys == value) return false;
        ignoreKeys = value;
        sync();
        return true;
    }

    public boolean isIgnoreIds() {
        return ignoreIds;
    }

    public boolean setIgnoreIds(boolean value) {
        if (world == null || world.isRemote || ignoreIds == value) return false;
        ignoreIds = value;
        sync();
        return true;
    }

    /** True while repeated failures are keeping the reader shut. */
    public boolean isLockedOut() {
        return lockedOut;
    }

    /** True while a bound door is opening or closing; the settings screen refuses changes then. */
    public boolean isDoorsMoving() {
        return doorsMoving;
    }

    /**
     * Server side: one failed code or card. Three in a row start a lockout when Lockout Mode is on.
     * Calls made during an active lockout are ignored, so denied scans cannot extend it forever.
     */
    public void recordFailure() {
        if (!lockoutMode || lockedOut) return;
        if (++failedAttempts < LOCKOUT_FAILURES) return;
        failedAttempts = 0;
        lockoutTicks = LOCKOUT_TICKS;
        lockedOut = true;
        if (world != null) {
            // The door alarm asset already ships with the mod; a low, flat pitch reads as a lockout.
            world.playSound(null, pos, DoorDecl.sound("door_alarm"),
                    SoundCategory.BLOCKS, 1F, 1F);
        }
        sync();
        fireRedstoneEvent(RS_LOCKOUT);
    }

    /** Server side: a good code or a granted scan clears the failure streak. */
    public void resetFailures() {
        failedAttempts = 0;
    }

    private void clearLockout() {
        lockoutTicks = 0;
        lockedOut = false;
        failedAttempts = 0;
    }

    /** Server side: closes the doors and armor cages without touching their state through lockdown. */
    private void closeBoundDoors() {
        if (world == null) return;
        for (BlockPos doorPos : boundDoors) {
            TileEntity te = world.getTileEntity(doorPos);
            if (te instanceof TileEntityDoorGeneric) ((TileEntityDoorGeneric) te).request(false);
        }
        for (BlockPos cagePos : boundCages) {
            TileEntity te = world.getTileEntity(cagePos);
            if (te instanceof TileEntityArmorCage) ((TileEntityArmorCage) te).requestClose();
        }
    }

    /**
     * Server side: manual override. Opens every bound door through any lock, keypad state or
     * lockdown, and clears the auto-close so it stays open until something closes it.
     */
    public void forceOpenDoors() {
        if (world == null || world.isRemote || !enabled) return;
        if (SecurityEvents.isShutdown(world, pos)
                || SecurityEvents.isLockdown(world, pos)
                || SecurityEvents.isScannerDisabled(world, pos)) return;
        for (BlockPos doorPos : boundDoors) {
            TileEntity te = world.getTileEntity(doorPos);
            if (!(te instanceof TileEntityDoorGeneric)) continue;
            TileEntityDoorGeneric door = (TileEntityDoorGeneric) te;
            door.request(true, true);
            door.closeAfter(0);
        }
        for (BlockPos cagePos : boundCages) {
            TileEntity te = world.getTileEntity(cagePos);
            if (te instanceof TileEntityArmorCage) ((TileEntityArmorCage) te).requestOpen(true);
        }
    }

    /** Server side: manual close. Closing never needs an override. */
    public void forceCloseDoors() {
        closeBoundDoors();
    }

    /**
     * Server side: forgets a door that was destroyed, so a door rebuilt in the same position starts
     * fresh instead of being silently controlled by this scanner again.
     */
    public void unbindDoor(BlockPos doorPos) {
        if (world == null || world.isRemote || doorPos == null) return;
        if (!boundDoors.remove(doorPos) && !pendingDoors.remove(doorPos)) return;
        refreshCount();
        sync();
    }

    /** Server side: forgets an armor cage that was destroyed or rebound. */
    public void unbindCage(BlockPos cagePos) {
        if (world == null || world.isRemote || cagePos == null) return;
        if (!boundCages.remove(cagePos) && !pendingCages.remove(cagePos)) return;
        refreshCount();
        sync();
    }

    /** Server side: true when any bound door is mid-move. */
    public boolean hasMovingDoor() {
        if (world == null) return false;
        for (BlockPos doorPos : boundDoors) {
            TileEntity te = world.getTileEntity(doorPos);
            if (te instanceof TileEntityDoorGeneric
                    && ((TileEntityDoorGeneric) te).getState().isMoving()) {
                return true;
            }
        }
        return false;
    }

    /** Server side: a correct code opens the assignment screen for this player. */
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

    /**
     * True when the player may change this scanner's settings. The Creative Keycard is the debug
     * exception: it opens the console directly, with or without bound doors. Everyone else needs a
     * code session on a scanner that already controls doors.
     */
    public boolean hasConsoleAccess(@Nullable EntityPlayer player) {
        return ItemCreativeKeycard.isHeldBy(player) || (hasBoundDoors() && hasCodeSessionFor(player));
    }

    /** True when either card frozen at the start of the scan carries an entry assigned here. */
    private boolean holdsAssignedKey(EntityPlayer player) {
        return grantsAccess(scanMain, player) || grantsAccess(scanOff, player);
    }

    /**
     * A private key on the card works unless keys are ignored. A biometric identity only works
     * when IDs are enabled, it is enrolled here, and - unless the scanner is configured otherwise -
     * only for the player the identity belongs to.
     *
     * <p>A card carrying a biometric identity is personal: with holder matching on, the whole card
     * is refused for anyone but the identity's owner, including the private keys stored on it. That
     * is what stops a stolen biometric card from being used through its keys.</p>
     */
    private boolean grantsAccess(ItemStack stack, EntityPlayer player) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemRfidCard)) return false;
        if (matchHolder && !ignoreIds && Biometrics.isBound(stack)
                && !Biometrics.isOwnedBy(stack, player)) {
            return false;
        }
        if (!ignoreKeys) {
            for (PrivateKeys.Key key : PrivateKeys.get(stack)) {
                if (hasAssignedKey(key.serial)) return true;
            }
        }
        if (ignoreIds || !Biometrics.isBound(stack)) return false;
        if (!hasAssignedId(Biometrics.ownerUuid(stack))) return false;
        return !matchHolder || Biometrics.isOwnedBy(stack, player);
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

    /** Server side: pulses every bound gate when this event is enabled. */
    public void fireRedstoneEvent(int event) {
        if (isRedstoneEvent(event)) redstoneBinding.fire();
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
        // Scanners do not have a Binding Activities event; the link itself is enough.
    }

    @Override
    public void sendRedstoneMessage(EntityPlayer player, String key) {
        msg(player, key);
    }

    // ------------------------------------------------------------ ticking

    @Override
    public void update() {
        if (world == null) return;
        if (world.isRemote) {
            updateClientSound();
            return;
        }

        if (restorePending) {
            restorePending = false;
            restoreBindings();
        }

        if (bindingPlayer != null) {
            boolean gone = world.getPlayerEntityByUUID(bindingPlayer) == null;
            if (gone || --bindingTicks <= 0) stopBinding(null);
        }

        if (codeSessionPlayer != null && --codeSessionTicks <= 0) {
            codeSessionPlayer = null;
            codeSessionTicks = 0;
        }

        switch (state) {
            case SCANNING:
                if (--ticks <= 0) resolveScan();
                break;
            case GRANTED:
            case DENIED:
            case SYNCED:
                if (--ticks <= 0) {
                    state = bindingPlayer != null ? State.BINDING : State.IDLE;
                    ticks = 0;
                    sync();
                }
                break;
            default:
                break;
        }

        if (lockoutTicks > 0 && --lockoutTicks == 0) {
            lockedOut = false;
            sync();
        }

        redstoneBinding.update();

        // The GUI only needs to know whether to lock its toggle rows; sync the edge, not the value.
        boolean moving = hasMovingDoor();
        if (moving != doorsMoving) {
            doorsMoving = moving;
            sync();
        }
    }

    /** Starts the card-read loop on the client when the synced state becomes SCANNING. */
    @SideOnly(Side.CLIENT)
    private void updateClientSound() {
        if (state == State.SCANNING) {
            if (scanSound == null) {
                scanSound = new ScannerLoopSound(this, ModSounds.SCANNER_BELL1, SOUND_VOLUME);
                Minecraft.getMinecraft().getSoundHandler().playSound(scanSound);
            }
        } else {
            stopClientSound();
        }
    }

    @SideOnly(Side.CLIENT)
    private void stopClientSound() {
        if (scanSound == null) return;
        SoundHandler handler = Minecraft.getMinecraft().getSoundHandler();
        if (handler != null) handler.stopSound(scanSound);
        scanSound = null;
    }

    @Override
    public void invalidate() {
        if (world != null && world.isRemote) stopClientSound();
        super.invalidate();
    }

    @Override
    public void onChunkUnload() {
        if (world != null && world.isRemote) stopClientSound();
        super.onChunkUnload();
    }

    // ------------------------------------------------------------ binding session

    /** Server side: opens or closes the binding session for this player. */
    public void toggleBinding(EntityPlayer player) {
        if (hasOwner() && !isOwnedBy(player)) {
            msg(player, "ntmdoors.msg.scanner_owner_only");
            return;
        }
        if (isBindingFor(player)) {
            stopBinding(player);
            return;
        }
        if (bindingPlayer != null) {
            msg(player, "ntmdoors.msg.scanner_busy");
            return;
        }
        pendingDoors.clear();
        pendingCages.clear();
        bindingPlayer = player.getUniqueID();
        bindingTicks = BINDING_TICKS;
        state = State.BINDING;
        ticks = 0;
        refreshCount();
        msg(player, "ntmdoors.msg.scanner_binding_on");
        sync();
    }

    /** Ends the session, dropping anything that was selected but not committed. */
    public void stopBinding(@Nullable EntityPlayer player) {
        pendingDoors.clear();
        pendingCages.clear();
        bindingPlayer = null;
        bindingTicks = 0;
        state = State.IDLE;
        ticks = 0;
        refreshCount();
        if (player != null) msg(player, "ntmdoors.msg.scanner_binding_off");
        sync();
    }

    /** Server side: adds a closed door to the pending selection. */
    public void selectDoor(TileEntityDoorGeneric door, EntityPlayer player) {
        if (!isBindingFor(player) || door == null) return;

        if (door.getState() != DoorState.CLOSED) {
            msg(player, "ntmdoors.msg.bind_open");
            return;
        }
        if (pos.distanceSq(door.getPos()) > MAX_BIND_DISTANCE * MAX_BIND_DISTANCE) {
            msg(player, "ntmdoors.msg.bind_far");
            return;
        }
        if (door.isKeypadBound()) {
            msg(player, "ntmdoors.msg.scanner_keypad");
            return;
        }
        if (door.getOwnerId() != null && !door.isOwnedBy(player)) {
            msg(player, "ntmdoors.msg.bind_not_owner");
            return;
        }
        if (pendingDoors.contains(door.getPos()) || boundDoors.contains(door.getPos())) {
            return;
        }
        if (boundDoors.size() + pendingDoors.size() + boundCages.size() + pendingCages.size()
                >= MAX_DOORS) {
            msg(player, "ntmdoors.msg.scanner_full");
            return;
        }

        pendingDoors.add(door.getPos().toImmutable());
        refreshCount();
        msg(player, "ntmdoors.msg.scanner_bound");
        sync();
    }

    /** Server side: adds a closed armor cage to the pending selection. */
    public void selectCage(TileEntityArmorCage cage, EntityPlayer player) {
        if (!isBindingFor(player) || cage == null) return;

        if (cage.isOpen()) {
            msg(player, "ntmdoors.msg.bind_cage_open");
            return;
        }
        if (pos.distanceSq(cage.getPos()) > MAX_BIND_DISTANCE * MAX_BIND_DISTANCE) {
            msg(player, "ntmdoors.msg.bind_far");
            return;
        }
        if (cage.isKeypadBound()) {
            msg(player, "ntmdoors.msg.scanner_cage_keypad");
            return;
        }
        if (cage.getOwnerId() != null && !cage.isOwnedBy(player)) {
            msg(player, "ntmdoors.msg.bind_not_owner");
            return;
        }
        if (pendingCages.contains(cage.getPos()) || boundCages.contains(cage.getPos())) {
            return;
        }
        if (boundDoors.size() + pendingDoors.size() + boundCages.size() + pendingCages.size()
                >= MAX_DOORS) {
            msg(player, "ntmdoors.msg.scanner_full");
            return;
        }

        pendingCages.add(cage.getPos().toImmutable());
        refreshCount();
        msg(player, "ntmdoors.msg.scanner_bound");
        sync();
    }

    /** Server side: commits the pending selection. Called by a screwdriver click. */
    public boolean confirm(EntityPlayer player) {
        if (!isBindingFor(player)) return false;
        if (hasOwner() && !isOwnedBy(player)) {
            msg(player, "ntmdoors.msg.scanner_owner_only");
            stopBinding(null);
            return false;
        }

        boolean denied = false;
        for (BlockPos doorPos : pendingDoors) {
            if (boundDoors.contains(doorPos)) continue;
            TileEntity te = world.getTileEntity(doorPos);
            if (!(te instanceof TileEntityDoorGeneric)) continue;
            TileEntityDoorGeneric door = (TileEntityDoorGeneric) te;
            if (door.getOwnerId() != null && !door.isOwnedBy(player)) {
                denied = true;
                continue;
            }
            door.bindToScanner(pos);
            boundDoors.add(doorPos);
        }
        for (BlockPos cagePos : pendingCages) {
            if (boundCages.contains(cagePos)) continue;
            TileEntity te = world.getTileEntity(cagePos);
            if (!(te instanceof TileEntityArmorCage)) continue;
            TileEntityArmorCage cage = (TileEntityArmorCage) te;
            if (!cage.isCageCore() || cage.isKeypadBound()) continue;
            if (cage.getOwnerId() != null && !cage.isOwnedBy(player)) {
                denied = true;
                continue;
            }
            cage.bindToScanner(pos);
            boundCages.add(cagePos);
        }
        if (denied) msg(player, "ntmdoors.msg.bind_not_owner");
        pendingDoors.clear();
        pendingCages.clear();

        syncSecurityCode();
        bindingPlayer = null;
        bindingTicks = 0;
        state = State.IDLE;
        ticks = 0;
        refreshCount();
        msg(player, "ntmdoors.msg.scanner_confirmed");
        sync();
        return true;
    }

    // ------------------------------------------------------------ scanning

    /** Server side: starts a scan for the cards the player is holding right now. */
    public void useCard(EntityPlayer player) {
        if (!enabled) {
            msg(player, "ntmdoors.msg.scanner_disabled");
            return;
        }
        if (SecurityEvents.isShutdown(world, pos)) {
            msg(player, "ntmdoors.msg.system_shutdown");
            return;
        }
        if (SecurityEvents.isLockdown(world, pos)) {
            msg(player, "ntmdoors.msg.system_lockdown");
            return;
        }
        if (SecurityEvents.isScannerDisabled(world, pos)) {
            msg(player, "ntmdoors.msg.scanner_disabled");
            return;
        }
        if (state == State.SCANNING) return;
        scanningPlayer = player.getUniqueID();
        // Freeze the cards: the one-second read must judge what was held when it started, not
        // whatever the player swaps into their hand before the result.
        scanMain = player.getHeldItemMainhand().copy();
        scanOff = player.getHeldItemOffhand().copy();
        scanCreative = ItemCreativeKeycard.isHeldBy(player);
        state = State.SCANNING;
        ticks = SCAN_TICKS;
        world.playSound(null, pos, ModSounds.SCANNER_BUTTON3, SoundCategory.BLOCKS, SOUND_VOLUME, 1F);
        sync();
    }

    private void resolveScan() {
        EntityPlayer player = scanningPlayer == null ? null : world.getPlayerEntityByUUID(scanningPlayer);
        boolean blocked = !enabled || lockdown || lockedOut || SecurityEvents.isShutdown(world, pos)
                || SecurityEvents.isLockdown(world, pos)
                || SecurityEvents.isScannerDisabled(world, pos);
        boolean granted = player != null && (scanCreative || (!blocked && holdsAssignedKey(player)));

        if (granted) {
            resetFailures();
            world.playSound(null, pos, ModSounds.SCANNER_BUTTON3, SoundCategory.BLOCKS, SOUND_VOLUME, 1F);
            openBoundDoors(scanCreative);
            state = State.GRANTED;
            fireRedstoneEvent(RS_SCAN_SUCCESS);
            if (player != null) msg(player, "ntmdoors.msg.scanner_granted");
        } else {
            // A lockdown or lockout is not an invalid card, so it must not extend the failure run.
            if (!blocked && player != null) recordFailure();
            world.playSound(null, pos, ModSounds.SCANNER_BUTTON8, SoundCategory.BLOCKS, SOUND_VOLUME, 1F);
            state = State.DENIED;
            fireRedstoneEvent(RS_SCAN_FAIL);
            if (player != null) msg(player, "ntmdoors.msg.scanner_denied");
        }
        if (!scanCreative) {
            fireMatchEvents(player);
            firePrivateKeyEvents();
            fireBiometricEvents();
        }
        ticks = RESULT_TICKS;
        scanningPlayer = null;
        scanMain = ItemStack.EMPTY;
        scanOff = ItemStack.EMPTY;
        scanCreative = false;
        sync();
    }

    private void fireMatchEvents(@Nullable EntityPlayer player) {
        if (!matchHolder || ignoreIds || player == null) return;
        boolean success = false;
        boolean fail = false;
        for (ItemStack card : new ItemStack[]{scanMain, scanOff}) {
            if (!Biometrics.isBound(card)) continue;
            if (Biometrics.isOwnedBy(card, player)) success = true;
            else fail = true;
        }
        if (success) fireRedstoneEvent(RS_MATCH_SUCCESS);
        if (fail) fireRedstoneEvent(RS_MATCH_FAIL);
    }

    private void firePrivateKeyEvents() {
        if (ignoreKeys) return;
        boolean success = cardHasAssignedKey(scanMain) || cardHasAssignedKey(scanOff);
        fireRedstoneEvent(success ? RS_KEY_SUCCESS : RS_KEY_FAIL);
    }

    private void fireBiometricEvents() {
        if (ignoreIds) return;
        boolean sawBiometric = false;
        boolean success = false;
        for (ItemStack card : new ItemStack[]{scanMain, scanOff}) {
            if (!Biometrics.isBound(card)) continue;
            sawBiometric = true;
            if (hasAssignedId(Biometrics.ownerUuid(card))) success = true;
        }
        if (sawBiometric) fireRedstoneEvent(success ? RS_BIOMETRIC_SUCCESS : RS_BIOMETRIC_FAIL);
    }

    private boolean cardHasAssignedKey(ItemStack stack) {
        for (PrivateKeys.Key key : PrivateKeys.get(stack)) {
            if (hasAssignedKey(key.serial)) return true;
        }
        return false;
    }

    private void openBoundDoors(boolean override) {
        for (int i = boundDoors.size() - 1; i >= 0; i--) {
            BlockPos doorPos = boundDoors.get(i);
            TileEntity te = world.getTileEntity(doorPos);
            if (te instanceof TileEntityDoorGeneric) {
                TileEntityDoorGeneric door = (TileEntityDoorGeneric) te;
                door.request(true, override);
                door.closeAfter(AUTO_CLOSE_TICKS);
            } else {
                boundDoors.remove(i);
            }
        }
        // Armor cages toggle on each granted scan and never auto-close; a second scan closes
        // an open cage through the same occupancy check as every other close path.
        for (int i = boundCages.size() - 1; i >= 0; i--) {
            BlockPos cagePos = boundCages.get(i);
            TileEntity te = world.getTileEntity(cagePos);
            if (te instanceof TileEntityArmorCage && ((TileEntityArmorCage) te).isCageCore()) {
                TileEntityArmorCage cage = (TileEntityArmorCage) te;
                cage.toggle(override);
            } else {
                boundCages.remove(i);
            }
        }
        refreshCount();
    }

    // ------------------------------------------------------------ restore / bookkeeping

    /**
     * A replacement scanner picks the doors back up, and a scanner mounted against a door that
     * another scanner already controls joins it too. Each door remembers the scanners that own it,
     * so no data has to survive on the scanner itself.
     */
    private void restoreBindings() {
        if (world == null) return;
        int before = boundDoors.size() + boundCages.size();
        pruneStaleDoors();
        pruneStaleCages();

        for (TileEntity te : world.loadedTileEntityList) {
            if (!(te instanceof TileEntityDoorGeneric)) continue;
            if (te.getPos().distanceSq(pos) > MAX_BIND_DISTANCE * MAX_BIND_DISTANCE) continue;
            TileEntityDoorGeneric door = (TileEntityDoorGeneric) te;
            if (door.isBoundToScanner(pos) && !boundDoors.contains(door.getPos())) {
                boundDoors.add(door.getPos().toImmutable());
            }
        }
        for (TileEntity te : world.loadedTileEntityList) {
            if (!(te instanceof TileEntityArmorCage)) continue;
            TileEntityArmorCage cage = (TileEntityArmorCage) te;
            if (!cage.isCageCore()) continue;
            if (te.getPos().distanceSq(pos) > MAX_BIND_DISTANCE * MAX_BIND_DISTANCE) continue;
            if (cage.isBoundToScanner(pos) && !boundCages.contains(cage.getPos())) {
                boundCages.add(cage.getPos().toImmutable());
            }
        }

        // Mounted against a door or armor cage that already belongs to another scanner: join it.
        // Ownership of the new scanner transfers to the original setup's owner so the placer
        // cannot take over someone else's protection by placing a scanner next to it. Legacy
        // ownerless scanners stay ownerless.
        boolean adoptedAdjacent = false;
        for (TileEntityDoorGeneric door : adjacentDoors()) {
            if (!door.isBoundToScanner() || boundDoors.contains(door.getPos())) continue;
            door.bindToScanner(pos);
            boundDoors.add(door.getPos().toImmutable());
            if (!adoptedAdjacent && hasOwner() && adoptOwnerFrom(door, null)) {
                adoptedAdjacent = true;
            }
        }
        for (TileEntityArmorCage cage : adjacentCages()) {
            if (!cage.isBoundToScanner() || boundCages.contains(cage.getPos())) continue;
            cage.bindToScanner(pos);
            boundCages.add(cage.getPos().toImmutable());
            if (!adoptedAdjacent && hasOwner() && adoptOwnerFrom(null, cage)) {
                adoptedAdjacent = true;
            }
        }

        // A replacement scanner placed where the old one stood is already remembered by the
        // door/cage, so it joins in the loop above rather than through adoption. Give it the
        // established setup's owner too when it was just placed.
        if (pendingOwnerTransfer) {
            pendingOwnerTransfer = false;
            boolean transferred = false;
            if (hasOwner()) {
                for (BlockPos doorPos : boundDoors) {
                    if (!world.isBlockLoaded(doorPos)) continue;
                    TileEntity te = world.getTileEntity(doorPos);
                    if (te instanceof TileEntityDoorGeneric
                            && adoptOwnerFrom((TileEntityDoorGeneric) te, null)) {
                        transferred = true;
                        break;
                    }
                }
                if (!transferred) {
                    for (BlockPos cagePos : boundCages) {
                        if (!world.isBlockLoaded(cagePos)) continue;
                        TileEntity te = world.getTileEntity(cagePos);
                        if (te instanceof TileEntityArmorCage
                                && adoptOwnerFrom(null, (TileEntityArmorCage) te)) {
                            break;
                        }
                    }
                }
            }
        }

        boolean adopted = syncSecurityCode();
        refreshCount();
        if (boundDoors.size() + boundCages.size() != before || adopted) {
            state = State.SYNCED;
            ticks = RESULT_TICKS;
            sync();
        }
    }

    /**
     * Original owner of an established scanner setup on this door: the door's own owner for a
     * security door, otherwise the owner of another scanner already bound to the door.
     */
    @Nullable
    private UUID originalOwnerOf(TileEntityDoorGeneric door) {
        if (door.getOwnerId() != null) return door.getOwnerId();
        return otherScannerOwner(door.getBoundScanners());
    }

    private String originalOwnerNameOf(TileEntityDoorGeneric door) {
        if (door.getOwnerId() != null) return door.getOwnerName();
        return otherScannerOwnerName(door.getBoundScanners());
    }

    @Nullable
    private UUID originalOwnerOf(TileEntityArmorCage cage) {
        if (cage.getOwnerId() != null) return cage.getOwnerId();
        return otherScannerOwner(cage.getBoundScanners());
    }

    private String originalOwnerNameOf(TileEntityArmorCage cage) {
        if (cage.getOwnerId() != null) return cage.getOwnerName();
        return otherScannerOwnerName(cage.getBoundScanners());
    }

    @Nullable
    private UUID otherScannerOwner(List<BlockPos> boundScanners) {
        for (BlockPos scannerPos : boundScanners) {
            if (scannerPos.equals(pos) || !world.isBlockLoaded(scannerPos)) continue;
            TileEntity te = world.getTileEntity(scannerPos);
            if (te instanceof TileEntityKeycardScanner
                    && ((TileEntityKeycardScanner) te).hasOwner()) {
                return ((TileEntityKeycardScanner) te).getOwnerId();
            }
        }
        return null;
    }

    private String otherScannerOwnerName(List<BlockPos> boundScanners) {
        for (BlockPos scannerPos : boundScanners) {
            if (scannerPos.equals(pos) || !world.isBlockLoaded(scannerPos)) continue;
            TileEntity te = world.getTileEntity(scannerPos);
            if (te instanceof TileEntityKeycardScanner
                    && ((TileEntityKeycardScanner) te).hasOwner()) {
                return ((TileEntityKeycardScanner) te).getOwnerName();
            }
        }
        return "";
    }

    /** Server side: takes the established setup's owner if this scanner belongs to one. */
    private boolean adoptOwnerFrom(@Nullable TileEntityDoorGeneric door,
                                   @Nullable TileEntityArmorCage cage) {
        UUID original = door != null ? originalOwnerOf(door) : originalOwnerOf(cage);
        if (original == null) return false;
        String name = door != null ? originalOwnerNameOf(door) : originalOwnerNameOf(cage);
        if (!original.equals(ownerId) || !name.equals(ownerName)) {
            transferOwner(original, name);
        }
        return true;
    }

    /**
     * Drops positions whose door no longer exists, and doors rebuilt in the same spot. A rebuilt
     * door has no record of this scanner, so keeping the position would let the scanner silently
     * control it again. Unloaded positions are left alone; they are checked on the next load.
     */
    private void pruneStaleDoors() {
        for (int i = boundDoors.size() - 1; i >= 0; i--) {
            BlockPos doorPos = boundDoors.get(i);
            if (!world.isBlockLoaded(doorPos)) continue;
            TileEntity te = world.getTileEntity(doorPos);
            if (te instanceof TileEntityDoorGeneric) {
                if (((TileEntityDoorGeneric) te).isBoundToScanner(pos)) continue;
            } else if (world.getBlockState(doorPos).getBlock() instanceof BlockDoorGeneric) {
                // The door cell exists but its tile has not been built yet; check it on the next load.
                continue;
            }
            boundDoors.remove(i);
        }
    }

    /** Drops stale armor cage links using the same rules as {@link #pruneStaleDoors()}. */
    private void pruneStaleCages() {
        for (int i = boundCages.size() - 1; i >= 0; i--) {
            BlockPos cagePos = boundCages.get(i);
            if (!world.isBlockLoaded(cagePos)) continue;
            TileEntity te = world.getTileEntity(cagePos);
            if (te instanceof TileEntityArmorCage) {
                TileEntityArmorCage cage = (TileEntityArmorCage) te;
                if (cage.isCageCore() && cage.isBoundToScanner(pos)) continue;
            } else if (world.getBlockState(cagePos).getBlock() instanceof BlockArmorCage) {
                // The cage cell exists but its tile has not been built yet; check on the next load.
                continue;
            }
            boundCages.remove(i);
        }
    }

    /** Armor cage cores touching this scanner (any of the 45 cells), the same rule as keypads. */
    private List<TileEntityArmorCage> adjacentCages() {
        List<TileEntityArmorCage> out = new ArrayList<>();
        if (world == null) return out;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockPos neighbour = pos.add(dx, dy, dz);
                    if (!world.isBlockLoaded(neighbour)) continue;
                    if (!(world.getBlockState(neighbour).getBlock() instanceof BlockArmorCage)) continue;
                    TileEntity te = world.getTileEntity(neighbour);
                    BlockPos corePos = null;
                    if (te instanceof TileEntityArmorCage) {
                        corePos = neighbour;
                    } else if (te instanceof TileEntityArmorCagePart) {
                        corePos = ((TileEntityArmorCagePart) te).getCorePos();
                    }
                    if (corePos == null) continue;
                    TileEntity coreTe = world.getTileEntity(corePos);
                    if (!(coreTe instanceof TileEntityArmorCage)) continue;
                    TileEntityArmorCage core = (TileEntityArmorCage) coreTe;
                    if (!core.isCageCore() || out.contains(core)) continue;
                    out.add(core);
                }
            }
        }
        return out;
    }

    /** Door cores in the 26 cells around this scanner, the same rule the keypad uses. */
    private List<TileEntityDoorGeneric> adjacentDoors() {
        List<TileEntityDoorGeneric> out = new ArrayList<>();
        if (world == null) return out;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockPos neighbour = pos.add(dx, dy, dz);
                    if (!world.isBlockLoaded(neighbour)) continue;
                    TileEntity te = world.getTileEntity(neighbour);
                    TileEntityDoorGeneric core = null;
                    if (te instanceof TileEntityDoorGeneric) {
                        core = (TileEntityDoorGeneric) te;
                    } else if (te instanceof TileEntityDoorPart) {
                        BlockPos corePos = ((TileEntityDoorPart) te).corePos;
                        TileEntity coreTe = corePos == null ? null : world.getTileEntity(corePos);
                        if (coreTe instanceof TileEntityDoorGeneric) core = (TileEntityDoorGeneric) coreTe;
                    }
                    if (core != null && !out.contains(core)) out.add(core);
                }
            }
        }
        return out;
    }

    private void refreshCount() {
        boundDoorCount = boundDoors.size() + boundCages.size();
        visibleCount = boundDoorCount + pendingDoors.size() + pendingCages.size();
    }

    private static void msg(EntityPlayer player, String key) {
        player.sendStatusMessage(new TextComponentTranslation(key), true);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        restorePending = world != null && !world.isRemote;
    }

    // ------------------------------------------------------------ persistence / sync

    /** Identities are a small list of { Id, Name } compounds, so names may contain any character. */
    private NBTTagList encodeIds() {
        NBTTagList list = new NBTTagList();
        for (BiometricId id : assignedIds) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString("Id", id.uuid);
            entry.setString("Name", id.name);
            list.appendTag(entry);
        }
        return list;
    }

    private void readIds(NBTTagCompound tag) {
        if (!tag.hasKey("assignedIds", Constants.NBT.TAG_LIST)) return;
        assignedIds.clear();
        NBTTagList list = tag.getTagList("assignedIds", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            String uuid = entry.getString("Id");
            if (uuid.isEmpty()) continue;
            assignedIds.add(new BiometricId(uuid, entry.getString("Name")));
        }
    }

    /** The option switches, shared by the save tag and the client sync tag. */
    private void writeOptions(NBTTagCompound tag) {
        tag.setBoolean("matchHolder", matchHolder);
        tag.setBoolean("enabled", enabled);
        tag.setBoolean("lockdown", lockdown);
        tag.setBoolean("lockoutMode", lockoutMode);
        tag.setBoolean("ignoreKeys", ignoreKeys);
        tag.setBoolean("ignoreIds", ignoreIds);
        tag.setBoolean("lockedOut", lockedOut);
        tag.setBoolean("doorsMoving", doorsMoving);
        tag.setByteArray("redstoneEvents", encodeEvents());
    }

    private void readOptions(NBTTagCompound tag) {
        // Holder matching defaults on, so a scanner saved before this option existed keeps it.
        matchHolder = !tag.hasKey("matchHolder") || tag.getBoolean("matchHolder");
        enabled = !tag.hasKey("enabled") || tag.getBoolean("enabled");
        lockdown = tag.getBoolean("lockdown");
        lockoutMode = tag.getBoolean("lockoutMode");
        ignoreKeys = tag.getBoolean("ignoreKeys");
        ignoreIds = tag.getBoolean("ignoreIds");
        lockedOut = tag.getBoolean("lockedOut");
        doorsMoving = tag.getBoolean("doorsMoving");
        readEvents(tag);
    }

    private byte[] encodeEvents() {
        byte[] out = new byte[RS_EVENT_COUNT];
        for (int i = 0; i < RS_EVENT_COUNT; i++) out[i] = (byte) (redstoneEvents[i] ? 1 : 0);
        return out;
    }

    private void readEvents(NBTTagCompound tag) {
        Arrays.fill(redstoneEvents, false);
        byte[] saved = tag.getByteArray("redstoneEvents");
        for (int i = 0; i < Math.min(saved.length, RS_EVENT_COUNT); i++) {
            redstoneEvents[i] = saved[i] != 0;
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setString("boundDoors", BlockPositions.encodeList(boundDoors));
        tag.setString("boundCages", BlockPositions.encodeList(boundCages));
        tag.setByte("scanState", (byte) state.ordinal());
        tag.setInteger("scanTicks", ticks);
        tag.setInteger("visibleCount", visibleCount);
        tag.setInteger("bindingTicks", bindingTicks);
        tag.setString("securityCode", securityCode);
        tag.setBoolean("codeSet", codeSet);
        tag.setBoolean("codeCleared", codeCleared);
        tag.setInteger("boundDoorCount", boundDoorCount);
        tag.setTag("assignedKeys", PrivateKeys.toList(assignedKeys));
        tag.setTag("assignedIds", encodeIds());
        redstoneBinding.writeToNBT(tag);
        writeOptions(tag);
        tag.setInteger("failedAttempts", failedAttempts);
        tag.setInteger("lockoutTicks", lockoutTicks);
        tag.setString("owner", ownerId == null ? "" : ownerId.toString());
        tag.setString("ownerName", ownerName);
        if (bindingPlayer != null) tag.setString("bindingPlayer", bindingPlayer.toString());
        if (scanningPlayer != null) tag.setString("scanningPlayer", scanningPlayer.toString());
        return tag;
    }

    /** Clients only need what the screen and the lenses show, plus the tile position. */
    @Override
    protected NBTTagCompound writeSyncTag(NBTTagCompound tag) {
        // TileEntity.readFromNBT rebuilds pos from x/y/z, so the sync tag must carry them.
        super.writeToNBT(tag);
        tag.setByte("scanState", (byte) state.ordinal());
        tag.setInteger("scanTicks", ticks);
        tag.setInteger("visibleCount", visibleCount);
        tag.setBoolean("codeSet", codeSet);
        tag.setInteger("boundDoorCount", boundDoorCount);
        tag.setTag("assignedKeys", PrivateKeys.toList(assignedKeys));
        tag.setTag("assignedIds", encodeIds());
        redstoneBinding.writeSyncTag(tag);
        writeOptions(tag);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);

        boundCages.clear();
        if (tag.hasKey("boundDoors")) {
            boundDoors.clear();
            boundDoors.addAll(BlockPositions.decodeList(tag.getString("boundDoors")));
            if (tag.hasKey("boundCages")) {
                boundCages.addAll(BlockPositions.decodeList(tag.getString("boundCages")));
            }
            boundDoorCount = boundDoors.size() + boundCages.size();
        } else if (tag.hasKey("boundDoorCount")) {
            // Client sync tag: only the number of committed doors and cages is sent.
            boundDoorCount = tag.getInteger("boundDoorCount");
        }
        if (tag.hasKey("securityCode")) {
            securityCode = sanitiseCode(tag.getString("securityCode"));
        }
        codeSet = tag.hasKey("codeSet") ? tag.getBoolean("codeSet") : !securityCode.isEmpty();
        codeCleared = tag.getBoolean("codeCleared");
        if (tag.hasKey("assignedKeys", Constants.NBT.TAG_LIST)) {
            assignedKeys.clear();
            assignedKeys.addAll(PrivateKeys.fromList(
                    tag.getTagList("assignedKeys", Constants.NBT.TAG_COMPOUND)));
        }
        readIds(tag);
        redstoneBinding.readFromNBT(tag);
        readOptions(tag);
        if (tag.hasKey("failedAttempts")) failedAttempts = tag.getInteger("failedAttempts");
        if (tag.hasKey("lockoutTicks")) {
            lockoutTicks = tag.getInteger("lockoutTicks");
            lockedOut = lockoutTicks > 0;
        }
        if (tag.hasKey("scanState")) {
            state = STATES[Math.floorMod(tag.getByte("scanState"), STATES.length)];
        }
        ticks = tag.getInteger("scanTicks");
        visibleCount = tag.getInteger("visibleCount");
        bindingTicks = tag.getInteger("bindingTicks");
        bindingPlayer = readUuid(tag, "bindingPlayer");
        scanningPlayer = readUuid(tag, "scanningPlayer");
        ownerId = readUuid(tag, "owner");
        ownerName = ownerId == null ? "" : tag.getString("ownerName");
    }

    @Nullable
    private static UUID readUuid(NBTTagCompound tag, String key) {
        if (!tag.hasKey(key)) return null;
        try {
            return UUID.fromString(tag.getString(key));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    /** Matches the keypad and the doors: the screen stays legible out to 128 blocks. */
    @Override
    public double getMaxRenderDistanceSquared() {
        return Double.MAX_VALUE;
    }
}
