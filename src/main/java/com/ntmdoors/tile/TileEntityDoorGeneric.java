// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.block.BlockDoorGeneric;
import com.ntmdoors.block.BlockThermiteCharge;
import com.ntmdoors.client.DoorLoopSound;
import com.ntmdoors.client.ShroudGatewayHumSound;
import com.ntmdoors.door.DoorDecl;
import com.ntmdoors.door.DoorDecls;
import com.ntmdoors.door.DoorState;
import com.ntmdoors.door.RollerCurtinGeometry;
import com.ntmdoors.item.ItemCreativeKeycard;
import com.ntmdoors.monitor.SecurityEvents;
import com.ntmdoors.util.BlockPositions;
import com.ntmdoors.util.Facings;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Core cell of a door. Owns the state machine, redstone handling, keypad binding and animation timing. */
public class TileEntityDoorGeneric extends TileEntitySynced implements ITickable {

    private static final AxisAlignedBB[] EMPTY_BOXES = new AxisAlignedBB[0];

    private DoorState state = DoorState.CLOSED;
    private int timer;
    private boolean powered;
    /** Opposite request received while moving; null when nothing is queued. */
    private Boolean queuedOpen;
    /** Swing direction queued with {@link #queuedOpen} for the next opening. */
    private boolean queuedReverseSwing;
    /** See {@link #isSwingReversed()}. Synced to clients and saved with the door. */
    private boolean reverseSwing;
    private int skinIndex;
    /**
     * Hidden Door front-panel camouflage: block registry name and item metadata for the top and
     * bottom halves of the front face. Empty means the default dark-grey panel texture. Synced to
     * clients for rendering and saved with the door.
     */
    private String hiddenTopBlock = "";
    private int hiddenTopMeta;
    private String hiddenBottomBlock = "";
    private int hiddenBottomMeta;
    /** Code a keypad has bound to this door; empty when no keypad controls it. Server-only. */
    private String keypadCode = "";
    /** Owner of the keypad that bound the code, so a replacement keypad inherits the same owner. */
    @Nullable
    private UUID keypadOwnerId;
    private String keypadOwnerName = "";
    /**
     * Security code the controlling scanner set, kept on the door so breaking and replacing the
     * scanner cannot reset it. Server-only.
     */
    private String scannerCode = "";
    /** Ownership, opt-in redstone access and wireless gate input for security doors. */
    private final DoorSecurityAccess security = new DoorSecurityAccess(this);
    /**
     * Scanners controlling this door. Server-only, and kept when a scanner is broken so a
     * replacement placed in the same spot adopts the door again.
     */
    private final List<BlockPos> boundScanners = new ArrayList<>();
    /** Safe that closes this door on lockout; null when unlinked. Server-only. */
    @Nullable
    private BlockPos boundSafe;
    /** Ticks until a scanner-opened door closes itself; 0 when no timer is running. */
    private int autoCloseTicks;

    /** Set while the structure is being torn down so parts don't recurse. */
    private boolean dismantling;

    /** Reconciles the silo hatch's pass-through cells on the first server tick after loading. */
    private boolean passUpdatePending;

    /** True until the first server tick after load, when copied part links are reconciled. */
    private boolean partsUpdatePending = true;

    /** True after a thermite charge destroyed the moving panel; the static frame remains. */
    private boolean breached;
    /** Charges currently burning on this door; server-only. */
    private final Set<BlockPos> thermiteCharges = new HashSet<>();

    /**
     * Roller Curtin tile-door size in blocks (width, height). The base door is 3x3 and the door
     * can grow by one column or row at a time; other doors ignore these and use their static decl.
     */
    private int curtainWidth = RollerCurtinGeometry.MIN_SIZE;
    private int curtainHeight = RollerCurtinGeometry.MIN_SIZE;

    /** Cached collision geometry for the current tick, in door-local space. */
    private int boxCacheTimer = Integer.MIN_VALUE;
    private DoorState boxCacheState;
    private EnumFacing boxCacheFacing;
    private boolean boxCacheBreached;
    private boolean boxCacheMirrored;
    private boolean boxCacheReversed;
    private AxisAlignedBB[] boxCache = EMPTY_BOXES;

    /*
     * Client-side movement loops. The server plays the one-shot start/end sounds and timed cues,
     * but a one-shot cannot be stretched to the animation length. These looping sounds start and
     * stop with the client's copy of the state machine, so they always match the animation even
     * when the Ogg file is shorter (or longer) than the door's movement.
     */
    @SideOnly(Side.CLIENT)
    private DoorLoopSound loopSound;
    @SideOnly(Side.CLIENT)
    private DoorLoopSound loopSound2;
    @SideOnly(Side.CLIENT)
    private ShroudGatewayHumSound humSound;
    @SideOnly(Side.CLIENT)
    private DoorState clientSoundState;

    @Nullable
    public DoorDecl getDecl() {
        Block b = getBlockType();
        if (!(b instanceof BlockDoorGeneric)) return null;
        DoorDecl base = ((BlockDoorGeneric) b).decl;
        if (base == DoorDecls.ROLLER_CURTIN) {
            return DoorDecls.rollerCurtin(curtainWidth, curtainHeight);
        }
        return base;
    }

    /** Roller Curtin width in blocks (3 for every other door). */
    public int getCurtainWidth() {
        return curtainWidth;
    }

    /** Roller Curtin height in blocks (3 for every other door). */
    public int getCurtainHeight() {
        return curtainHeight;
    }

    /**
     * Server side: grows a Roller Curtin by one column or row. {@code dir} is 1 for the left edge
     * (local -X), 2 for the right edge (local +X) and 3 for the top edge. The new cells must be
     * replaceable and editable; the new size is capped at the supported maximum.
     */
    public boolean extendCurtain(int dir, @Nullable EntityPlayer player, @Nullable ItemStack stack) {
        if (world == null || world.isRemote || breached) return false;
        Block b = getBlockType();
        if (!(b instanceof BlockDoorGeneric) || ((BlockDoorGeneric) b).decl != DoorDecls.ROLLER_CURTIN) {
            return false;
        }
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != b || state.getValue(BlockDoorGeneric.PART) != BlockDoorGeneric.Part.CORE) {
            return false;
        }
        DoorDecl d = getDecl();
        if (d == null) return false;
        int newMinX = d.minX;
        int newMaxX = d.maxX;
        int newMaxY = d.maxY;
        if (dir == 1) newMinX--;
        else if (dir == 2) newMaxX++;
        else if (dir == 3) newMaxY++;
        else return false;
        int newWidth = newMaxX - newMinX + 1;
        int newHeight = newMaxY + 1;
        if (newWidth > DoorDecls.ROLLER_CURTIN_MAX_WIDTH
                || newHeight > DoorDecls.ROLLER_CURTIN_MAX_HEIGHT) {
            return false;
        }
        EnumFacing facing = state.getValue(BlockDoorGeneric.FACING);
        List<BlockPos> added = new ArrayList<>();
        for (int lx = newMinX; lx <= newMaxX; lx++) {
            for (int ly = 0; ly <= newMaxY; ly++) {
                if (lx >= d.minX && lx <= d.maxX && ly >= d.minY && ly <= d.maxY) continue;
                BlockPos p = pos.add(localOffset(lx, ly, facing));
                if (p.equals(pos) || !world.isBlockLoaded(p) || world.isOutsideBuildHeight(p)) return false;
                if (!world.getBlockState(p).getBlock().isReplaceable(world, p)) return false;
                if (player != null && !player.canPlayerEdit(p, EnumFacing.UP, stack)) return false;
                added.add(p);
            }
        }
        if (added.isEmpty()) return false;

        IBlockState dummy = state.withProperty(BlockDoorGeneric.PART, BlockDoorGeneric.Part.DUMMY)
                .withProperty(BlockDoorGeneric.PASS, false);
        for (BlockPos p : added) {
            world.setBlockState(p, dummy, 2);
            TileEntity te = world.getTileEntity(p);
            if (te instanceof TileEntityDoorPart) ((TileEntityDoorPart) te).setCorePos(pos.toImmutable());
        }
        curtainWidth = newWidth;
        curtainHeight = newHeight;
        boxCacheTimer = Integer.MIN_VALUE;
        sync();
        for (BlockPos p : added) world.notifyNeighborsOfStateChange(p, b, true);
        return true;
    }

    private static BlockPos localOffset(int localX, int localY, EnumFacing facing) {
        return new BlockPos((int) Math.round(Facings.worldX(localX, 0, facing)), localY,
                (int) Math.round(Facings.worldZ(localX, 0, facing)));
    }

    public DoorState getState() {
        return state;
    }

    /** Marks the door as being torn down. Returns false when the teardown is already running. */
    public boolean beginDismantle() {
        if (dismantling) return false;
        dismantling = true;
        return true;
    }

    public int getSkinIndex() {
        return skinIndex;
    }

    /** Registry name stored for a Hidden Door front half, or empty for the default texture. */
    public String getHiddenFrontBlock(boolean top) {
        return top ? hiddenTopBlock : hiddenBottomBlock;
    }

    /** Block item metadata stored for a Hidden Door front half. */
    public int getHiddenFrontMeta(boolean top) {
        return top ? hiddenTopMeta : hiddenBottomMeta;
    }

    /**
     * Server side: assigns a block's texture to the top or bottom half of a Hidden Door's front
     * face. The block registry name and metadata are saved in NBT and synced to clients; the
     * renderer resolves the block's atlas sprite. Only valid while the door is closed and intact.
     */
    public boolean setHiddenFrontBlock(boolean top, @Nullable Block block, int meta) {
        if (world == null || world.isRemote || breached || isThermiteFused()) return false;
        if (state != DoorState.CLOSED || getDecl() != DoorDecls.HIDDEN_DOOR) return false;
        ResourceLocation id = block == null ? null : block.getRegistryName();
        if (id == null) return false;
        String blockId = id.toString();
        if (top) {
            if (blockId.equals(hiddenTopBlock) && meta == hiddenTopMeta) return false;
            hiddenTopBlock = blockId;
            hiddenTopMeta = meta;
        } else {
            if (blockId.equals(hiddenBottomBlock) && meta == hiddenBottomMeta) return false;
            hiddenBottomBlock = blockId;
            hiddenBottomMeta = meta;
        }
        sync();
        return true;
    }

    public boolean isBreached() {
        return breached;
    }

    /**
     * Server side: removes the door's animated panel and its collision while keeping every static
     * frame cell and frame box. The door is permanently unusable afterwards.
     */
    public void breach() {
        if (world == null || world.isRemote || breached) return;
        breached = true;
        state = DoorState.CLOSED;
        timer = 0;
        queuedOpen = null;
        queuedReverseSwing = false;
        reverseSwing = false;
        powered = false;
        autoCloseTicks = 0;
        security.clear();
        thermiteCharges.clear();
        boxCacheTimer = Integer.MIN_VALUE;
        sync();
    }

    /** Server side: marks a burning charge on this door. */
    public void addThermiteCharge(BlockPos chargePos) {
        if (world == null || world.isRemote || breached) return;
        thermiteCharges.add(chargePos.toImmutable());
        markDirty();
    }

    /** Server side: clears a charge that was defused or detonated. */
    public void removeThermiteCharge(BlockPos chargePos) {
        if (world == null || world.isRemote) return;
        if (thermiteCharges.remove(chargePos)) markDirty();
    }

    /** True while at least one validated charge is burning on this door. */
    public boolean isThermiteFused() {
        if (world == null || world.isRemote || thermiteCharges.isEmpty()) return false;
        boolean changed = false;
        Iterator<BlockPos> it = thermiteCharges.iterator();
        while (it.hasNext()) {
            BlockPos p = it.next();
            if (!world.isBlockLoaded(p)) continue;
            if (!(world.getBlockState(p).getBlock() instanceof BlockThermiteCharge)) {
                it.remove();
                changed = true;
                continue;
            }
            TileEntity te = world.getTileEntity(p);
            // A charge whose tile entity has not loaded yet keeps the lock.
            if (te instanceof TileEntityThermiteCharge
                    && !((TileEntityThermiteCharge) te).isLit()) {
                it.remove();
                changed = true;
            }
        }
        if (changed) markDirty();
        return !thermiteCharges.isEmpty();
    }

    /** 0 = closed, 1 = open, smoothly interpolated while moving. */
    public float getOpenFraction(float partialTicks) {
        DoorDecl d = getDecl();
        if (d == null) return state == DoorState.OPEN ? 1F : 0F;
        switch (state) {
            case OPEN: return 1F;
            case OPENING: return Math.min(1F, (timer + partialTicks) / Math.max(1, d.openTicks));
            case CLOSING: return 1F - Math.min(1F, (timer + partialTicks) / Math.max(1, d.closeTicks));
            default: return 0F;
        }
    }

    /**
     * Collision boxes for the current tick, relative to the core cell's bottom centre. The boxes
     * are rebuilt once per tick (and per facing) and reused for every cell and entity query, so
     * following the animation does not put the model transform on the collision hot path.
     */
    public AxisAlignedBB[] getCollisionBoxes(EnumFacing facing) {
        boolean mirrored = isMirroredLeaf();
        boolean reversed = isSwingReversed();
        if (boxCacheTimer == timer && boxCacheState == state && boxCacheFacing == facing
                && boxCacheBreached == breached && boxCacheMirrored == mirrored
                && boxCacheReversed == reversed) {
            return boxCache;
        }
        DoorDecl d = getDecl();
        if (d == null) return EMPTY_BOXES;
        // A breached door keeps the open-state residual frame boxes. The closed-only boxes are
        // the removed panel, and the moving boxes are already excluded.
        boxCache = d.getBoxes(facing, breached ? 1F : getOpenFraction(1F), true, true, !breached,
                mirrored, reversed);
        boxCacheTimer = timer;
        boxCacheState = state;
        boxCacheFacing = facing;
        boxCacheBreached = breached;
        boxCacheMirrored = mirrored;
        boxCacheReversed = reversed;
        return boxCache;
    }

    /**
     * True while the current stroke swings the leaf toward model-local +Z instead of the default
     * front (-Z): set when a player on the front side hand-opens a decl with
     * {@code swingAwayFromOpener}. Synced to clients for rendering and used by collision.
     */
    public boolean isSwingReversed() {
        return reverseSwing;
    }

    /**
     * True when this door is the mirrored-hinge leaf of a linked double-door pair. Doors that opt
     * in through {@code DoorDecl.mirrorLinkedHinges} pair their contiguous same-facing row along
     * the model width axis from the negative end: the first leaf of each pair is mirrored, the
     * second keeps the normal hinge, and an odd leftover leaf at the positive end also keeps the
     * normal hinge. Both sides derive the same answer from the loaded neighbour blocks.
     */
    public boolean isMirroredLeaf() {
        DoorDecl d = getDecl();
        if (world == null || d == null || !d.mirrorLinkedHinges) return false;
        List<TileEntityDoorGeneric> group = linkedGroup();
        if (group.size() < 2) return false;
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockDoorGeneric)) return false;
        EnumFacing width = state.getValue(BlockDoorGeneric.FACING).rotateY();
        group.sort(Comparator.comparingInt(door -> {
            BlockPos p = door.getPos();
            return p.getX() * width.getXOffset() + p.getZ() * width.getZOffset();
        }));
        int paired = group.size() - (group.size() & 1);
        for (int i = 0; i < paired; i++) {
            if (group.get(i) == this) return (i & 1) == 0;
        }
        return false;
    }

    // ------------------------------------------------------------ ticking / state machine

    @Override
    public void update() {
        boolean client = world != null && world.isRemote;
        if (partsUpdatePending) {
            if (client) {
                partsUpdatePending = false;
            } else {
                partsUpdatePending = false;
                rebindParts();
            }
        }
        if (breached) {
            if (client) stopClientSounds();
            return;
        }
        if (!client) security.tick(world);
        if (!client) tickAutoClose();
        if (!client && state != DoorState.CLOSED
                && (world.getTotalWorldTime() & 15L) == 0
                && (SecurityEvents.isLockdown(world, pos)
                || SecurityEvents.isShutdown(world, pos))) {
            closeForSystem();
        }
        if (passUpdatePending && !client) {
            passUpdatePending = false;
            updatePassState(state == DoorState.OPEN);
        }
        if (!state.isMoving()) {
            // The loop may still be running on the first tick after the server reports the final
            // state, so stop it here rather than waiting for the next movement.
            if (client) {
                updateClientSounds();
                updateClientHum();
            }
            return;
        }
        DoorDecl d = getDecl();
        if (d == null) return;
        timer++;
        if (!client) playCues(d, state == DoorState.OPENING, timer);
        int dur = state == DoorState.OPENING ? d.openTicks : d.closeTicks;
        if (timer >= dur) finishMove(d);
        // Run after the movement so a loop starts on the first moving tick and stops on the same
        // tick that the animation finishes, keeping the audio exactly as long as the door travel.
        if (client) {
            updateClientSounds();
            updateClientHum();
        }
    }

    /**
     * Runs the scanner's auto-close timer. It only counts while the door is fully open, so a door
     * somebody closed by hand simply drops the timer instead of being forced shut later.
     */
    private void tickAutoClose() {
        if (autoCloseTicks <= 0) return;
        if (state == DoorState.CLOSED) {
            autoCloseTicks = 0;
            return;
        }
        if (state != DoorState.OPEN) return;
        if (--autoCloseTicks <= 0) {
            autoCloseTicks = 0;
            request(false);
        }
    }

    private void finishMove(DoorDecl d) {
        boolean opening = state == DoorState.OPENING;
        state = opening ? DoorState.OPEN : DoorState.CLOSED;
        timer = 0;
        if (world.isRemote) return;
        // The hatch only becomes passable once it is fully open, so ordinary falling blocks
        // still land on the closed lid while it is moving.
        updatePassState(opening);
        SoundEvent end = d.soundSet(opening).end;
        if (end != null) world.playSound(null, pos, end, SoundCategory.BLOCKS, d.soundVolume, 1F);
        sync();
        Boolean queued = queuedOpen;
        queuedOpen = null;
        boolean queuedReverse = queuedReverseSwing;
        queuedReverseSwing = false;
        if (queued != null) requestSelf(queued, queuedReverse);
    }

    private void startMove(DoorState moving) {
        DoorDecl d = getDecl();
        boolean opening = moving == DoorState.OPENING;
        state = moving;
        timer = 0;
        if (!world.isRemote) updatePassState(false);
        if (d != null) {
            SoundEvent start = d.soundSet(opening).start;
            if (start != null) world.playSound(null, pos, start, SoundCategory.BLOCKS, d.soundVolume, 1F);
            // HBM's vault door fires a cue on the very first tick of the movement.
            playCues(d, opening, 0);
        }
        sync();
    }

    /** Server side: plays the per-door timed one-shots (vault scrapes and thuds). */
    private void playCues(DoorDecl d, boolean opening, int tick) {
        for (DoorDecl.SoundCue cue : d.soundCues) {
            if (cue.tick != tick) continue;
            if (opening ? !cue.opening : !cue.closing) continue;
            world.playSound(null, pos, cue.sound, SoundCategory.BLOCKS, 1F, 1F);
        }
    }

    // ------------------------------------------------------------ client sounds

    @SideOnly(Side.CLIENT)
    private void updateClientSounds() {
        DoorState now = state;
        if (now == clientSoundState) return;
        clientSoundState = now;

        stopClientSounds();
        if (!now.isMoving()) return;
        DoorDecl d = getDecl();
        if (d == null) return;

        boolean opening = now == DoorState.OPENING;
        SoundHandler handler = Minecraft.getMinecraft().getSoundHandler();
        DoorDecl.Sounds sounds = d.soundSet(opening);
        if (sounds.loop != null) {
            loopSound = new DoorLoopSound(this, sounds.loop, d.soundVolume);
            handler.playSound(loopSound);
        }
        if (sounds.loop2 != null) {
            loopSound2 = new DoorLoopSound(this, sounds.loop2, d.soundVolume);
            handler.playSound(loopSound2);
        }
    }

    @SideOnly(Side.CLIENT)
    private void updateClientHum() {
        boolean open = state == DoorState.OPEN && getDecl() == DoorDecls.SHROUD_GATEWAY;
        if (open) {
            if (humSound == null) {
                humSound = new ShroudGatewayHumSound(this, DoorDecls.SND_SHROUD_HUM, 1F);
                Minecraft.getMinecraft().getSoundHandler().playSound(humSound);
            }
        } else if (humSound != null) {
            Minecraft.getMinecraft().getSoundHandler().stopSound(humSound);
            humSound = null;
        }
    }

    @SideOnly(Side.CLIENT)
    private void stopClientSounds() {
        SoundHandler handler = Minecraft.getMinecraft().getSoundHandler();
        if (loopSound != null) {
            handler.stopSound(loopSound);
            loopSound = null;
        }
        if (loopSound2 != null) {
            handler.stopSound(loopSound2);
            loopSound2 = null;
        }
        if (humSound != null) {
            handler.stopSound(humSound);
            humSound = null;
        }
    }

    @Override
    public void invalidate() {
        if (world != null && world.isRemote) stopClientSounds();
        super.invalidate();
    }

    @Override
    public void onChunkUnload() {
        if (world != null && world.isRemote) stopClientSounds();
        super.onChunkUnload();
    }

    /** Server side: ask the door to open (true) or close (false). Safe to call in any state. */
    public void request(boolean wantOpen) {
        request(wantOpen, false);
    }

    /**
     * Server side: removes this door from every scanner and keypad that lists it. A door rebuilt in
     * the same position is a new door, so the old bindings must not follow it.
     */
    public void unbindFromControllers() {
        if (world == null || world.isRemote) return;
        BlockPos self = pos.toImmutable();
        for (TileEntity te : new ArrayList<>(world.loadedTileEntityList)) {
            if (te instanceof TileEntityKeycardScanner) {
                ((TileEntityKeycardScanner) te).unbindDoor(self);
            } else if (te instanceof TileEntityDoorKeypad) {
                ((TileEntityDoorKeypad) te).unbindDoor(self);
            }
        }
        security.unlinkAllLoadedGates(world, pos);
        if (boundSafe != null) {
            TileEntity te = world.getTileEntity(boundSafe);
            if (te instanceof TileEntitySafe) ((TileEntitySafe) te).unbindDoor(self);
            boundSafe = null;
        }
        security.clear();
    }

    /**
     * The same request, with the option to ignore a scanner lockdown. Only the Creative Keycard
     * and a scanner with Override Door Locks use the override path; closing always works.
     */
    public void request(boolean wantOpen, boolean override) {
        request(wantOpen, override, false);
    }

    /**
     * Full request. {@code reverse} asks a {@code swingAwayFromOpener} door to open toward
     * model-local +Z, away from a player standing on the front side; it is only passed for hand
     * opens and is ignored by other doors and by closing requests.
     */
    private void request(boolean wantOpen, boolean override, boolean reverse) {
        if (world == null || world.isRemote) return;
        if (breached || isThermiteFused()) return;
        // Net-wide events outrank every local control, including a scanner's override.
        if (wantOpen && (SecurityEvents.isShutdown(world, pos)
                || SecurityEvents.isLockdown(world, pos))) {
            closeForSystem();
            return;
        }
        if (wantOpen && !override && isLockedDown()) return;
        DoorDecl d = getDecl();
        if (d == null || !d.linkAdjacent) {
            requestSelf(wantOpen, reverse);
            return;
        }
        for (TileEntityDoorGeneric door : linkedGroup()) door.requestSelf(wantOpen, reverse);
    }

    /**
     * Applies a redstone or linked-gate request. Unlike a normal request, group segments that
     * have not opted in to redstone are left alone, so one enabled security segment cannot open a
     * disabled neighbour.
     */
    private void requestRedstone(boolean wantOpen) {
        if (world == null || world.isRemote) return;
        if (breached || isThermiteFused()) return;
        if (wantOpen && (SecurityEvents.isShutdown(world, pos)
                || SecurityEvents.isLockdown(world, pos))) {
            closeForSystem();
            return;
        }
        if (wantOpen && isLockedDown()) return;
        DoorDecl d = getDecl();
        if (d == null || !d.linkAdjacent) {
            requestSelf(wantOpen, false);
            return;
        }
        for (TileEntityDoorGeneric door : linkedGroup()) {
            if (door.acceptsRedstone()) door.requestSelf(wantOpen, false);
        }
    }

    /**
     * Server side: enforces a Security net shutdown/lockdown. Unlike a normal close request this
     * cancels an in-progress opening immediately instead of waiting for the door to finish opening.
     */
    public void closeForSystem() {
        if (world == null || world.isRemote) return;
        if (breached || isThermiteFused()) return;
        DoorDecl d = getDecl();
        if (d == null || !d.linkAdjacent) {
            closeNow();
            return;
        }
        for (TileEntityDoorGeneric door : linkedGroup()) door.closeNow();
    }

    /** Server side: opens the door regardless of locks, keypads or scanner state. */
    public void openForSystem() {
        if (world == null || world.isRemote) return;
        if (breached || isThermiteFused()) return;
        if (SecurityEvents.isShutdown(world, pos) || SecurityEvents.isLockdown(world, pos)) return;
        DoorDecl d = getDecl();
        if (d == null || !d.linkAdjacent) {
            openNow();
            return;
        }
        for (TileEntityDoorGeneric door : linkedGroup()) door.openNow();
    }

    private void closeNow() {
        queuedOpen = null;
        queuedReverseSwing = false;
        if (state == DoorState.OPEN || state == DoorState.OPENING) {
            startMove(DoorState.CLOSING);
        }
    }

    private void openNow() {
        queuedOpen = null;
        queuedReverseSwing = false;
        autoCloseTicks = 0;
        if (state == DoorState.CLOSED || state == DoorState.CLOSING) {
            reverseSwing = false;
            startMove(DoorState.OPENING);
        }
    }

    /**
     * Applies the request to one door. A movement in the opposite direction is queued so a
     * redstone pulse in the middle of a stroke reverses cleanly instead of being dropped.
     */
    private void requestSelf(boolean wantOpen, boolean reverse) {
        DoorDecl d = getDecl();
        boolean away = reverse && d != null && d.swingAwayFromOpener;
        if (state == DoorState.CLOSED && wantOpen) {
            reverseSwing = away;
            startMove(DoorState.OPENING);
        } else if (state == DoorState.OPEN && !wantOpen) {
            startMove(DoorState.CLOSING);
        } else if (state.isMoving() && (state == DoorState.OPENING) != wantOpen) {
            queuedOpen = wantOpen;
            queuedReverseSwing = away;
        }
    }

    public void toggle() {
        toggle(false);
    }

    /** Toggles a settled door; {@code reverse} swings a swing-away door toward local +Z. */
    private void toggle(boolean reverse) {
        if (state == DoorState.CLOSED) request(true, false, reverse);
        else if (state == DoorState.OPEN) request(false);
    }

    /** The Creative Keycard's toggle: ignores a scanner lockdown. */
    public void toggleOverride() {
        toggleOverride(false);
    }

    private void toggleOverride(boolean reverse) {
        if (state == DoorState.CLOSED) request(true, true, reverse);
        else if (state == DoorState.OPEN) request(false, true);
    }

    /** Switches to the next skin texture. Does nothing if this door has no alternates. */
    public boolean cycleSkin() {
        if (breached || isThermiteFused()) return false;
        DoorDecl d = getDecl();
        if (d == null || !d.hasSkinVariants()) return false;
        skinIndex = (skinIndex + 1) % d.skinCount();
        sync();
        return true;
    }

    /** True while a keypad code controls this door. The door stays bound after a keypad is broken. */
    public boolean isKeypadBound() {
        return !keypadCode.isEmpty();
    }

    public String getKeypadCode() {
        return keypadCode;
    }

    /** Binds the first keypad code to this door. Later codes never replace it. */
    public void bindKeypadCode(String code) {
        if (code.isEmpty() || isKeypadBound()) return;
        keypadCode = code;
        sync();
    }

    /** Remembers the keypad owner on the binding so a replacement keypad can inherit it. */
    public void setKeypadOwner(@Nullable UUID ownerId, String ownerName) {
        if (keypadOwnerId != null && ownerId == null) return;
        keypadOwnerId = ownerId;
        keypadOwnerName = ownerName == null ? "" : ownerName;
        markDirty();
    }

    public boolean hasKeypadOwner() {
        return keypadOwnerId != null;
    }

    @Nullable
    public UUID getKeypadOwner() {
        return keypadOwnerId;
    }

    public String getKeypadOwnerName() {
        return keypadOwnerName;
    }

    /** Called by a confirmed keypad reset; the door can then be bound again. */
    public void clearKeypadCode() {
        if (keypadCode.isEmpty() && keypadOwnerId == null) return;
        keypadCode = "";
        keypadOwnerId = null;
        keypadOwnerName = "";
        sync();
    }

    /** The scanner security code remembered by this door, or an empty string. */
    public String getScannerCode() {
        return scannerCode;
    }

    /** Remembers a scanner's code so a replacement scanner at this door adopts it instead of resetting. */
    public void setScannerCode(String code) {
        if (code == null || code.isEmpty() || code.equals(scannerCode)) return;
        scannerCode = code;
        markDirty();
    }

    /** Called by a confirmed scanner reset; a new code can then be set. */
    public void clearScannerCode() {
        if (scannerCode.isEmpty()) return;
        scannerCode = "";
        sync();
    }

    /** True when at least one scanner controls this door. The binding survives that scanner breaking. */
    public boolean isBoundToScanner() {
        return !boundScanners.isEmpty();
    }

    /** True when the scanner at {@code scannerPos} controls this door. */
    public boolean isBoundToScanner(BlockPos scannerPos) {
        return scannerPos != null && boundScanners.contains(scannerPos);
    }

    /** Scanners controlling this door, in binding order. Server-side data. */
    public List<BlockPos> getBoundScanners() {
        return new ArrayList<>(boundScanners);
    }

    /** Adds a scanner to this door. A door may be controlled by several scanners. */
    public void bindToScanner(BlockPos scannerPos) {
        if (scannerPos == null) return;
        BlockPos scanner = scannerPos.toImmutable();
        if (boundScanners.contains(scanner)) return;
        boundScanners.add(scanner);
        sync();
    }

    /** The safe that closes this door on lockout, or null when unlinked. */
    @Nullable
    public BlockPos getBoundSafe() {
        return boundSafe;
    }

    /** True when {@code safePos} is the safe linked to this door. */
    public boolean isBoundToSafe(BlockPos safePos) {
        return safePos != null && safePos.equals(boundSafe);
    }

    /** Links this door to one safe. A door can only belong to one safe at a time. */
    public boolean bindToSafe(BlockPos safePos) {
        if (safePos == null || boundSafe != null) return false;
        boundSafe = safePos.toImmutable();
        markDirty();
        return true;
    }

    /** Clears the link if it still points at {@code safePos}; null clears any link. */
    public void unbindFromSafe(@Nullable BlockPos safePos) {
        if (boundSafe == null || (safePos != null && !boundSafe.equals(safePos))) return;
        boundSafe = null;
        markDirty();
    }

    /**
     * True while any scanner bound to this door is in Lockdown Mode. The lock is derived from the
     * scanners rather than stored here, so disabling lockdown, breaking the scanner or unloading
     * its chunk releases the door without leaving a stale flag behind.
     */
    public boolean isLockedDown() {
        if (world == null || world.isRemote) return false;
        for (BlockPos scannerPos : boundScanners) {
            TileEntity te = world.getTileEntity(scannerPos);
            if (te instanceof TileEntityKeycardScanner
                    && ((TileEntityKeycardScanner) te).isLockdown()) {
                return true;
            }
        }
        return false;
    }

    /** Makes this door close itself after {@code ticks}, used for scanner-opened doors. */
    public void closeAfter(int ticks) {
        autoCloseTicks = Math.max(0, ticks);
    }

    /**
     * Collects this core and its neighbours along the door's width axis. Roller shutters are
     * built as a row of independent 1x7 blocks; HBM treats touching ones as a single door, so a
     * click or redstone pulse must start every segment on the same tick or they visibly tear.
     */
    private List<TileEntityDoorGeneric> linkedGroup() {
        List<TileEntityDoorGeneric> group = new ArrayList<>();
        DoorDecl d = getDecl();
        if (world == null || d == null || !d.linkAdjacent) {
            group.add(this);
            return group;
        }
        Block block = getBlockType();
        EnumFacing facing = world.getBlockState(pos).getValue(BlockDoorGeneric.FACING);
        EnumFacing width = facing.rotateY();
        EnumFacing[] sides = {width, width.getOpposite()};
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> pending = new ArrayDeque<>();
        seen.add(pos);
        pending.add(pos);
        while (!pending.isEmpty() && group.size() < 128) {
            BlockPos p = pending.poll();
            TileEntity te = world.getTileEntity(p);
            if (!(te instanceof TileEntityDoorGeneric)) continue;
            IBlockState s = world.getBlockState(p);
            if (s.getBlock() != block || s.getValue(BlockDoorGeneric.FACING) != facing) continue;
            group.add((TileEntityDoorGeneric) te);
            for (EnumFacing side : sides) {
                BlockPos next = p.offset(side);
                if (seen.add(next)) pending.add(next);
            }
        }
        if (group.isEmpty()) group.add(this);
        return group;
    }

    /**
     * Server side: makes the central cells of a pass-through door report air while it is fully
     * open. The radius is configurable per door so the large silo hatch can clear a 5x5 centre.
     */
    private void updatePassState(boolean pass) {
        DoorDecl d = getDecl();
        if (world == null || world.isRemote || d == null || !d.passFallingWhenOpen) return;
        Block block = getBlockType();
        int r = d.passRadius;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                BlockPos cell = pos.add(dx, 0, dz);
                IBlockState s = world.getBlockState(cell);
                if (s.getBlock() != block || s.getValue(BlockDoorGeneric.PASS) == pass) continue;
                world.setBlockState(cell, s.withProperty(BlockDoorGeneric.PASS, pass), 2);
            }
        }
    }

    // ------------------------------------------------------------ redstone

    /**
     * Server side: a linked Redstone Gate reports its output. The source is removed on the falling
     * edge; the expiry lets the door recover if a source unloads without sending one.
     */
    public void setLinkedPower(BlockPos gatePos, boolean powered) {
        security.setLinkedPower(world, gatePos, powered, isSecurityDoor(), breached);
    }

    private boolean isReceivingPower() {
        if (!acceptsRedstone()) return false;
        if (security.isWirelessPowered(world)) return true;
        DoorDecl d = getDecl();
        if (d == null) return false;
        EnumFacing f = world.getBlockState(pos).getValue(BlockDoorGeneric.FACING);
        for (BlockPos off : d.getCells(f)) {
            if (world.isBlockPowered(pos.add(off))) return true;
        }
        return false;
    }

    /** True if any segment of the linked group is powered, so a row of shutters reacts as one. */
    private boolean isGroupReceivingPower() {
        DoorDecl d = getDecl();
        if (d == null || !d.linkAdjacent) return isReceivingPower();
        for (TileEntityDoorGeneric door : linkedGroup()) {
            if (door.isReceivingPower()) return true;
        }
        return false;
    }

    /** Called when any part of the door gets a neighbour update. Reacts to redstone edges only. */
    public void checkRedstone() {
        if (world == null || world.isRemote) return;
        if (breached || isThermiteFused()) return;
        // A lockdown is meant to stay shut, so redstone edges are ignored until it is lifted.
        if (isLockedDown()) return;
        // Normal and locked doors are redstone-driven. Security doors stay redstone-blind until
        // their owner enables access with the Redstone Monocle.
        if (!acceptsRedstone()) return;
        boolean p = isGroupReceivingPower();
        if (p == powered) return;
        powered = p;
        markDirty();
        requestRedstone(p);
    }

    // ------------------------------------------------------------ player interaction

    /**
     * True when a hand open should swing a {@code swingAwayFromOpener} door toward local +Z:
     * the player stands on the door's front side (local -Z). A player on the back side opens
     * toward the front (the default direction), so the leaf always swings away from the opener.
     */
    private boolean shouldSwingAway(EntityPlayer player) {
        DoorDecl d = getDecl();
        if (d == null || !d.swingAwayFromOpener || world == null || player == null) return false;
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockDoorGeneric)) return false;
        EnumFacing facing = state.getValue(BlockDoorGeneric.FACING);
        double rx = player.posX - (pos.getX() + 0.5D);
        double rz = player.posZ - (pos.getZ() + 0.5D);
        return Facings.localZ(rx, rz, facing) < 0.0D;
    }

    public void onPlayerUse(EntityPlayer player) {
        if (getDecl() == null) return;
        if (breached) {
            msg(player, "ntmdoors.msg.door_breached");
            return;
        }
        if (isThermiteFused()) {
            msg(player, "ntmdoors.msg.door_thermite_fused");
            return;
        }

        if (SecurityEvents.isShutdown(world, pos)) {
            if (state != DoorState.CLOSED) closeForSystem();
            reject(player, "ntmdoors.msg.system_shutdown");
            return;
        }
        if (SecurityEvents.isLockdown(world, pos)) {
            if (state != DoorState.CLOSED) closeForSystem();
            reject(player, "ntmdoors.msg.system_lockdown");
            return;
        }

        // Debug card: bypasses ordinary locks, security, keypad bindings and redstone alike.
        if (ItemCreativeKeycard.isHeldBy(player)) {
            boolean opening = state == DoorState.CLOSED;
            toggleOverride(shouldSwingAway(player));
            if (opening) {
                TextComponentTranslation text = new TextComponentTranslation("ntmdoors.msg.door_overridden");
                text.getStyle().setColor(TextFormatting.LIGHT_PURPLE);
                player.sendStatusMessage(text, true);
            }
            return;
        }

        if (isLockedDown()) {
            reject(player, "ntmdoors.msg.locked_down");
            return;
        }

        if (isSecurityDoor()) {
            reject(player, "ntmdoors.msg.security");
            return;
        }

        if (isLockedDoor()) {
            reject(player, "ntmdoors.msg.locked");
            return;
        }

        // Skin changes never reach here: vanilla skips block activation for a sneaking player,
        // so ItemScrewdriver.onItemUseFirst owns that interaction.
        if (isKeypadBound()) {
            reject(player, "ntmdoors.msg.locked");
            return;
        }

        toggle(shouldSwingAway(player));
    }

    /**
     * True for the {@code _locked} twins: hand clicks are refused, while keypads, scanners and
     * redstone open them.
     */
    public boolean isLockedDoor() {
        Block block = getBlockType();
        return block instanceof BlockDoorGeneric && ((BlockDoorGeneric) block).locked;
    }

    /** True for the {@code _security} twins: scanners, the Creative Keycard and owner-enabled Redstone. */
    public boolean isSecurityDoor() {
        Block block = getBlockType();
        return block instanceof BlockDoorGeneric && ((BlockDoorGeneric) block).isSecurity();
    }

    /** True when a keypad may bind and drive this door: normal and locked doors, never security. */
    public boolean acceptsKeypad() {
        Block block = getBlockType();
        return block instanceof BlockDoorGeneric && !((BlockDoorGeneric) block).isSecurity();
    }

    /** True when redstone and wireless gate links may drive this door. */
    public boolean acceptsRedstone() {
        return security.acceptsRedstone(isSecurityDoor());
    }

    @Nullable
    public UUID getOwnerId() {
        return security.getOwnerId();
    }

    public String getOwnerName() {
        return security.getOwnerName();
    }

    /** True when {@code player} is the recorded owner of this security door. */
    public boolean isOwnedBy(EntityPlayer player) {
        return security.isOwnedBy(player);
    }

    /** Server side: records the player who placed this security door. */
    public void setOwner(EntityPlayer player) {
        security.setOwner(world, player, isSecurityDoor());
    }

    /**
     * Server side: the owner toggles whether this security door accepts redstone and gate links.
     * Other players are refused so they cannot silently open a path through a protected door.
     */
    public boolean toggleRedstoneAccess(EntityPlayer player) {
        return security.toggleRedstoneAccess(world, pos, player, isSecurityDoor());
    }

    void onGateLinked(BlockPos gatePos) {
        security.onGateLinked(gatePos);
        markDirty();
    }

    void onGateUnlinked(BlockPos gatePos) {
        security.onGateUnlinked(gatePos);
        markDirty();
    }

    boolean isRedstoneDrivenForSecurityToggle() {
        return powered;
    }

    void clearPoweredState() {
        powered = false;
    }

    void requestCloseIfMovable() {
        if (!breached && !isThermiteFused() && state != DoorState.CLOSED) {
            requestSelf(false, false);
        }
    }

    private void reject(EntityPlayer player, String key) {
        world.playSound(null, pos, SoundEvents.BLOCK_METAL_PRESSPLATE_CLICK_ON, SoundCategory.BLOCKS, 1F, 0.6F);
        msg(player, key);
    }

    private static void msg(EntityPlayer player, String key) {
        player.sendStatusMessage(new TextComponentTranslation(key), true);
    }

    // ------------------------------------------------------------ persistence / sync

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("state", state.ordinal());
        tag.setInteger("timer", timer);
        tag.setBoolean("powered", powered);
        tag.setInteger("queued", queuedOpen == null ? -1 : queuedOpen ? 1 : 0);
        tag.setBoolean("queuedReverseSwing", queuedReverseSwing);
        tag.setBoolean("reverseSwing", reverseSwing);
        tag.setInteger("skin", skinIndex);
        tag.setString("hiddenTopBlock", hiddenTopBlock);
        tag.setInteger("hiddenTopMeta", hiddenTopMeta);
        tag.setString("hiddenBottomBlock", hiddenBottomBlock);
        tag.setInteger("hiddenBottomMeta", hiddenBottomMeta);
        tag.setString("keypadCode", keypadCode);
        tag.setString("keypadOwner", keypadOwnerId == null ? "" : keypadOwnerId.toString());
        tag.setString("keypadOwnerName", keypadOwnerName);
        tag.setString("scannerCode", scannerCode);
        tag.setString("boundScanners", BlockPositions.encodeList(boundScanners));
        tag.setString("boundSafe", BlockPositions.encode(boundSafe));
        tag.setInteger("autoClose", autoCloseTicks);
        tag.setBoolean("breached", breached);
        tag.setString("thermiteCharges", BlockPositions.encodeList(thermiteCharges));
        tag.setInteger("curtainW", curtainWidth);
        tag.setInteger("curtainH", curtainHeight);
        security.writeToNBT(tag, isSecurityDoor());
        return tag;
    }

    /** Keypad codes, scanner links and the security owner stay on the server; clients need the visual state. */
    @Override
    protected NBTTagCompound writeSyncTag(NBTTagCompound tag) {
        writeToNBT(tag);
        tag.removeTag("keypadCode");
        tag.removeTag("keypadOwner");
        tag.removeTag("keypadOwnerName");
        tag.removeTag("scannerCode");
        tag.removeTag("boundScanners");
        tag.removeTag("boundSafe");
        tag.removeTag("autoClose");
        tag.removeTag("thermiteCharges");
        security.stripSyncTag(tag);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        state = DoorState.byId(tag.getInteger("state"));
        timer = tag.getInteger("timer");
        powered = tag.getBoolean("powered");
        int queued = tag.hasKey("queued") ? tag.getInteger("queued") : -1;
        queuedOpen = queued < 0 ? null : queued == 1;
        queuedReverseSwing = tag.getBoolean("queuedReverseSwing");
        reverseSwing = tag.getBoolean("reverseSwing");
        skinIndex = tag.hasKey("skin") ? tag.getInteger("skin") : 0;
        hiddenTopBlock = tag.getString("hiddenTopBlock");
        hiddenTopMeta = tag.getInteger("hiddenTopMeta");
        hiddenBottomBlock = tag.getString("hiddenBottomBlock");
        hiddenBottomMeta = tag.getInteger("hiddenBottomMeta");
        keypadCode = tag.getString("keypadCode");
        keypadOwnerId = null;
        String keypadOwnerTag = tag.getString("keypadOwner");
        if (!keypadOwnerTag.isEmpty() && !keypadCode.isEmpty()) {
            try {
                keypadOwnerId = UUID.fromString(keypadOwnerTag);
            } catch (IllegalArgumentException ignored) {
                // Malformed owner data leaves the binding legacy/ownerless.
            }
        }
        keypadOwnerName = keypadOwnerId == null ? "" : tag.getString("keypadOwnerName");
        scannerCode = tag.getString("scannerCode");
        autoCloseTicks = tag.getInteger("autoClose");
        boundScanners.clear();
        boundScanners.addAll(BlockPositions.decodeList(tag.getString("boundScanners")));
        boundSafe = BlockPositions.decode(tag.getString("boundSafe"));
        breached = tag.getBoolean("breached");
        thermiteCharges.clear();
        thermiteCharges.addAll(BlockPositions.decodeList(tag.getString("thermiteCharges")));
        curtainWidth = tag.hasKey("curtainW")
                ? RollerCurtinGeometry.clampWidth(tag.getInteger("curtainW"))
                : RollerCurtinGeometry.MIN_SIZE;
        curtainHeight = tag.hasKey("curtainH")
                ? RollerCurtinGeometry.clampHeight(tag.getInteger("curtainH"))
                : RollerCurtinGeometry.MIN_SIZE;
        boxCacheTimer = Integer.MIN_VALUE;
        security.readFromNBT(tag, world, breached);
    }

    /**
     * Schedules the pass-through cell check for the next server tick. Doing it here (instead of
     * directly in onLoad) avoids modifying block states while the chunk is still being loaded.
     */
    @Override
    public void onLoad() {
        super.onLoad();
        passUpdatePending = world != null && !world.isRemote;
        partsUpdatePending = world != null && !world.isRemote;
        security.onLoad(world);
    }

    /** Server side: re-scan the footprint on the next tick, e.g. after a copied part loads. */
    void schedulePartRebind() {
        if (world != null && !world.isRemote) partsUpdatePending = true;
    }

    /**
     * Re-points every dummy in the current footprint at this core. Copy/paste and WorldEdit moves
     * leave the copied cells pointing at the original door's core; without this, breaking a pasted
     * cell would dismantle the original.
     */
    private void rebindParts() {
        DoorDecl d = getDecl();
        if (world == null || d == null) return;
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockDoorGeneric)) return;
        BlockDoorGeneric door = (BlockDoorGeneric) state.getBlock();
        if (state.getValue(BlockDoorGeneric.PART) != BlockDoorGeneric.Part.CORE) return;
        EnumFacing facing = state.getValue(BlockDoorGeneric.FACING);
        for (BlockPos off : d.getCells(facing)) {
            BlockPos p = pos.add(off);
            if (p.equals(pos) || !world.isBlockLoaded(p)) continue;
            IBlockState partState = world.getBlockState(p);
            if (!(partState.getBlock() instanceof BlockDoorGeneric)) {
                // Legacy saves and partial copies of swing-away doors predate the symmetric
                // clearance cells. Fill only empty footprint cells; never overwrite a block.
                if (d.swingAwayFromOpener && partState.getBlock().isAir(partState, world, p)) {
                    IBlockState dummy = door.getDefaultState()
                            .withProperty(BlockDoorGeneric.FACING, facing)
                            .withProperty(BlockDoorGeneric.PART, BlockDoorGeneric.Part.DUMMY);
                    world.setBlockState(p, dummy, 2);
                    TileEntity partTe = world.getTileEntity(p);
                    if (partTe instanceof TileEntityDoorPart) {
                        ((TileEntityDoorPart) partTe).setCorePos(pos.toImmutable());
                    }
                }
                continue;
            }
            BlockDoorGeneric partBlock = (BlockDoorGeneric) partState.getBlock();
            // sameFamily also matches the grown Roller Curtin sizes, whose decl is derived per footprint.
            if (!partBlock.decl.sameFamily(d)
                    || partState.getValue(BlockDoorGeneric.PART) != BlockDoorGeneric.Part.DUMMY) {
                continue;
            }
            TileEntity te = world.getTileEntity(p);
            if (!(te instanceof TileEntityDoorPart)) continue;
            TileEntityDoorPart part = (TileEntityDoorPart) te;
            if (pos.equals(part.corePos)) continue;
            // Never steal a cell that another live core still claims (overlapping footprint edge).
            if (part.corePos != null && world.isBlockLoaded(part.corePos)
                    && door.claimsCell(world, part.corePos, p)) {
                continue;
            }
            part.setCorePos(pos.toImmutable());
        }
    }

    // ------------------------------------------------------------ rendering hints

    @SideOnly(Side.CLIENT)
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        DoorDecl d = getDecl();
        if (d == null) return super.getRenderBoundingBox();
        // The vault track extends 6.5 blocks from the core and the transition seal's arm rises far
        // above its footprint, so keep a generous margin or TESR culling can make parts vanish.
        double r = Math.max(d.renderRadius,
                3 + Math.max(Math.max(d.maxX - d.minX, d.maxY - d.minY), d.maxZ - d.minZ));
        return new AxisAlignedBB(pos.getX() - r, pos.getY() - r, pos.getZ() - r,
                pos.getX() + r + 1, pos.getY() + r + 1, pos.getZ() + r + 1);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public double getMaxRenderDistanceSquared() {
        return Double.MAX_VALUE;
    }
}
