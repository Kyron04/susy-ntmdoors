// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.block.BlockCompactCognitiveDampener;
import com.ntmdoors.config.EnergyConfig;
import com.ntmdoors.energy.EnergyDevice;
import com.ntmdoors.util.BlockPositions;
import com.ntmdoors.util.TimedSources;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Compact Cognitive Dampener. Ownership, console access, assigned keys and IDs, effect toggles and
 * their persistence are inherited from the full dampener. Instead of the chunk column, its effects
 * apply to the 5x5x5 volume selected on the console's third page.
 *
 * <p>The editable volume is a 5x5 footprint projecting five blocks away from the mounting surface
 * along the plate's facing. Each footprint cell stores a depth (0-5): the number of selected
 * blocks from the surface outward. The centre cell contains the plate and always keeps at least
 * depth one when an area is bound. With Redstone Activities on, a powered linked Redstone Gate is
 * also required for the field to run.</p>
 */
public class TileEntityCompactCognitiveDampener extends TileEntityCognitiveDampener
        implements EnergyDevice {

    public static final int GRID_SIZE = 5;
    public static final int MAX_DEPTH = 5;
    public static final int CENTER = 2;
    /** Refresh every scan; a short fade absorbs the gap between scans after contact ends. */
    private static final int CONTACT_EFFECT_DURATION = 30;

    /** One depth 0-5 per grid cell, indexed u + v * 5. */
    private final byte[] areaDepths = new byte[GRID_SIZE * GRID_SIZE];
    private boolean areaBound;
    /** Cached culling box for the fixed 5x5x5 projection. */
    @Nullable
    private AxisAlignedBB projectionBounds;
    @Nullable
    private EnumFacing projectionFacing;

    /** Powered gate sources currently activating this plate. */
    private final TimedSources linkedPower = new TimedSources();
    private boolean redstoneActivities;
    private long energyStored;
    private boolean energyPowered = true;

    /** The compact plate never joins the full dampener's chunk controller. */
    @Override
    protected boolean usesChunkScan() {
        return false;
    }

    /** Each compact plate owns its own bounded scan, regardless of other dampeners in the chunk. */
    @Override
    protected boolean isChunkController() {
        return true;
    }

    @Override
    protected int effectDuration() {
        return CONTACT_EFFECT_DURATION;
    }

    @Override
    public void update() {
        if (world == null || world.isRemote) {
            super.update();
            return;
        }
        if (linkedPower.prune(world.getTotalWorldTime())) {
            requestScan();
            markDirty();
        }
        updateEnergy();
        super.update();
    }

    /** With Redstone Activities on, a powered linked gate must also be present. */
    @Override
    protected boolean isFieldEnabled() {
        if (!baseControlsActive()) return false;
        return !EnergyConfig.enabled() || energyPowered;
    }

    private boolean baseControlsActive() {
        if (!super.isFieldEnabled()) return false;
        if (!redstoneActivities) return true;
        return linkedPower.isActive(world == null ? 0L : world.getTotalWorldTime());
    }

    /** Server side: consumes power only while a player is in the selected area. */
    private void updateEnergy() {
        long capacity = EnergyConfig.compactDampenerBuffer();
        boolean dirty = false;
        if (energyStored > capacity) {
            energyStored = capacity;
            dirty = true;
        } else if (energyStored < 0L) {
            energyStored = 0L;
            dirty = true;
        }

        boolean powered;
        if (!EnergyConfig.enabled()) {
            powered = true;
        } else {
            long usage = EnergyConfig.compactDampenerUsage();
            boolean active = baseControlsActive() && isAnyPlayerInArea();
            if (active && energyStored > 0L) {
                energyStored -= Math.min(usage, energyStored);
                dirty = true;
                // Stay enabled for this tick; the next tick sees the drained buffer.
                powered = true;
            } else {
                powered = false;
            }
        }
        if (dirty) markDirty();
        if (energyPowered != powered) {
            energyPowered = powered;
            sync();
        }
    }

    private boolean isAnyPlayerInArea() {
        if (world == null || !areaBound) return false;
        for (EntityPlayer player : world.playerEntities) {
            if (player == null || !player.isEntityAlive() || player.isDead
                    || player.isSpectator()) {
                continue;
            }
            if (isPlayerInArea(player)) return true;
        }
        return false;
    }

    @Override
    public long receiveEnergyFromGate(long maxReceive, boolean simulate) {
        if (world == null || world.isRemote || !EnergyConfig.enabled() || maxReceive <= 0L) {
            return 0L;
        }
        long capacity = EnergyConfig.compactDampenerBuffer();
        long stored = Math.max(0L, Math.min(energyStored, capacity));
        long accepted = Math.min(maxReceive, capacity - stored);
        if (accepted <= 0L) return 0L;
        if (!simulate) {
            energyStored = stored + accepted;
            markDirty();
        }
        return accepted;
    }

    @Override
    public long getStoredEnergy() {
        return Math.max(0L, Math.min(energyStored, EnergyConfig.compactDampenerBuffer()));
    }

    @Override
    public long getEnergyCapacity() {
        return EnergyConfig.compactDampenerBuffer();
    }

    // ------------------------------------------------------------ redstone activities

    public boolean isRedstoneActivities() {
        return redstoneActivities;
    }

    /** Server side: allows or forbids Redstone Gate control of this plate. */
    public boolean setRedstoneActivities(boolean value) {
        if (world == null || world.isRemote || redstoneActivities == value) return false;
        redstoneActivities = value;
        if (!value) {
            linkedPower.clear();
            RedstoneBinding.removeDampenerLinks(world, pos);
        }
        requestScan();
        sync();
        return true;
    }

    /** Server side: one linked gate reports its output. */
    public void setLinkedPower(BlockPos source, boolean powered) {
        if (world == null || world.isRemote || source == null) return;
        TimedSources.Update change = linkedPower.apply(source, powered,
                world.getTotalWorldTime(), RedstoneBinding.LINK_TIMEOUT_TICKS);
        if (change == TimedSources.Update.NONE || change == TimedSources.Update.REFRESHED) return;
        // Apply a rising edge immediately so a short gate pulse is not missed by the 20-tick
        // scan. The falling edge can wait for the next scan and let the effects fade normally.
        if (change == TimedSources.Update.ADDED) scanPlayers();
        // The linked state is server-side field gating; a block update here would notify nearby
        // gates and can knock an inverted gate into a probe. Just save it and scan next tick.
        requestScan();
        markDirty();
    }

    @Override
    protected boolean isPlayerInArea(EntityPlayer player) {
        if (!areaBound || player == null) return false;

        AxisAlignedBB playerBox = player.getEntityBoundingBox();
        for (BlockPos cell : getSelectedCells()) {
            if (touches(playerBox, cell)) return true;
        }
        return false;
    }

    /** Inclusive intersection: touching a face or edge counts, not only a volume overlap. */
    private static boolean touches(AxisAlignedBB box, BlockPos cell) {
        double x = cell.getX();
        double y = cell.getY();
        double z = cell.getZ();
        return box.minX <= x + 1.0D && box.maxX >= x
                && box.minY <= y + 1.0D && box.maxY >= y
                && box.minZ <= z + 1.0D && box.maxZ >= z;
    }

    // ------------------------------------------------------------ bound area

    public boolean hasArea() {
        return areaBound;
    }

    /** Depth for one footprint cell, 0-5. */
    public int getAreaDepth(int u, int v) {
        if (u < 0 || u >= GRID_SIZE || v < 0 || v >= GRID_SIZE) return 0;
        return areaDepths[u + v * GRID_SIZE] & 0xFF;
    }

    /** Server side: replaces the footprint depths. The centre cell must keep the plate included. */
    public boolean setAreaDepths(byte[] depths) {
        if (world == null || world.isRemote || depths == null || depths.length != areaDepths.length) {
            return false;
        }
        for (byte depth : depths) {
            if (depth < 0 || depth > MAX_DEPTH) return false;
        }
        int centre = depths[CENTER + CENTER * GRID_SIZE];
        if (centre < 1) return false;

        System.arraycopy(depths, 0, areaDepths, 0, areaDepths.length);
        areaBound = true;
        sync();
        return true;
    }

    /** Server side: returns the plate to the unbound, inactive state. */
    public boolean clearArea() {
        if (world == null || world.isRemote || !areaBound) return false;
        Arrays.fill(areaDepths, (byte) 0);
        areaBound = false;
        sync();
        return true;
    }

    /** The world cells selected by the current footprint, in plate-local order. */
    public List<BlockPos> getSelectedCells() {
        if (!areaBound) return Collections.emptyList();

        List<BlockPos> cells = new ArrayList<>();
        for (int v = 0; v < GRID_SIZE; v++) {
            for (int u = 0; u < GRID_SIZE; u++) {
                int depth = getAreaDepth(u, v);
                for (int d = 0; d < depth; d++) cells.add(cellAt(u, v, d));
            }
        }
        return cells;
    }

    /** The complete 5x5x5 projection, used by the renderer's culling box. */
    public AxisAlignedBB getProjectionBounds() {
        EnumFacing facing = facing();
        if (projectionBounds != null && projectionFacing == facing) return projectionBounds;

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (int d = 0; d < MAX_DEPTH; d++) {
            for (int v = 0; v < GRID_SIZE; v++) {
                for (int u = 0; u < GRID_SIZE; u++) {
                    BlockPos cell = cellAt(u, v, d);
                    minX = Math.min(minX, cell.getX());
                    minY = Math.min(minY, cell.getY());
                    minZ = Math.min(minZ, cell.getZ());
                    maxX = Math.max(maxX, cell.getX());
                    maxY = Math.max(maxY, cell.getY());
                    maxZ = Math.max(maxZ, cell.getZ());
                }
            }
        }

        projectionFacing = facing;
        projectionBounds = new AxisAlignedBB(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
        return projectionBounds;
    }

    /** Local cell (u,v,d) to the world. d=0 is the plate's plane. */
    private BlockPos cellAt(int u, int v, int d) {
        return pos.offset(uAxis(), u - CENTER)
                .offset(vAxis(), v - CENTER)
                .offset(facing(), d);
    }

    private EnumFacing facing() {
        if (world == null) return EnumFacing.NORTH;
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof BlockCompactCognitiveDampener
                ? state.getValue(BlockCompactCognitiveDampener.FACING) : EnumFacing.NORTH;
    }

    /** Horizontal plates look across; vertical plates use world east/south for the grid. */
    private EnumFacing uAxis() {
        EnumFacing facing = facing();
        return facing.getAxis().isHorizontal() ? facing.rotateY() : EnumFacing.EAST;
    }

    private EnumFacing vAxis() {
        EnumFacing facing = facing();
        return facing.getAxis().isHorizontal() ? EnumFacing.UP : EnumFacing.SOUTH;
    }

    // ------------------------------------------------------------ persistence / sync

    private void writeArea(NBTTagCompound tag) {
        tag.setBoolean("areaBound", areaBound);
        tag.setByteArray("areaDepths", Arrays.copyOf(areaDepths, areaDepths.length));
    }

    private void readArea(NBTTagCompound tag) {
        areaBound = tag.getBoolean("areaBound");
        Arrays.fill(areaDepths, (byte) 0);
        byte[] saved = tag.getByteArray("areaDepths");
        if (saved.length == areaDepths.length) {
            for (int i = 0; i < saved.length; i++) {
                areaDepths[i] = (byte) Math.max(0, Math.min(MAX_DEPTH, saved[i] & 0xFF));
            }
        }
        int centre = areaDepths[CENTER + CENTER * GRID_SIZE];
        if (!areaBound || centre < 1) {
            areaBound = false;
            Arrays.fill(areaDepths, (byte) 0);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        writeArea(tag);
        tag.setBoolean("redstoneActivities", redstoneActivities);
        tag.setString("linkedPower", BlockPositions.encodeList(linkedPower.keys()));
        tag.setLong("energyStored", energyStored);
        tag.setBoolean("energyPowered", energyPowered);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        readArea(tag);
        redstoneActivities = tag.getBoolean("redstoneActivities");
        energyStored = Math.max(0L, tag.getLong("energyStored"));
        energyPowered = !tag.hasKey("energyPowered") || tag.getBoolean("energyPowered");
        linkedPower.clear();
        long now = world == null ? 0L : world.getTotalWorldTime();
        if (tag.hasKey("linkedPower") && world != null) {
            linkedPower.load(BlockPositions.decodeList(tag.getString("linkedPower")),
                    now + RedstoneBinding.LINK_TIMEOUT_TICKS);
        }
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return getProjectionBounds().grow(1.0D);
    }

    @Override
    public double getMaxRenderDistanceSquared() {
        return Double.MAX_VALUE;
    }
}
