// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockVoidDoor;
import com.ntmdoors.block.BlockVoidFabric;
import com.ntmdoors.registry.ModContent;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ITeleporter;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Allocation and transit rules for the shared Stasis dimension.
 *
 * <p>Each player owns one persistent 5x5-chunk plot, chosen from a random free slot in a bounded
 * grid with at least {@link #MIN_PLOT_DISTANCE_BLOCKS} blocks of empty void between plot edges. The
 * "current plot" is tracked separately from ownership: a visitor who follows someone through a
 * threshold stays in the owner's plot, and crossing that plot's boundary returns them to the
 * owner's center pad, not to their own plot.</p>
 */
public final class StasisPlots {

    public static final int PLOT_CHUNKS = 5;
    /** Minimum empty void between two plot edges, in blocks. */
    public static final int MIN_PLOT_DISTANCE_BLOCKS = 1000;
    /**
     * Grid spacing between plot origins. 68 chunks = 1088 blocks, leaving 1008 blocks between the
     * edges of adjacent 5-chunk plots.
     */
    public static final int STRIDE = (MIN_PLOT_DISTANCE_BLOCKS + PLOT_CHUNKS * 16 + 15) / 16;
    public static final int GAP_CHUNKS = STRIDE - PLOT_CHUNKS;
    public static final int GRID_RADIUS = 256;
    public static final int PLOT_FLOOR_Y = 63;
    public static final int PLOT_SPAWN_Y = 64;

    private static final Map<UUID, StasisPlot> CURRENT = new HashMap<>();

    private StasisPlots() {
    }

    public static WorldServer stasisWorld() {
        WorldServer world = DimensionManager.getWorld(ModDimensions.STASIS_ID);
        if (world == null) {
            DimensionManager.initDimension(ModDimensions.STASIS_ID);
            world = DimensionManager.getWorld(ModDimensions.STASIS_ID);
        }
        return world;
    }

    public static StasisPlot getOrCreate(UUID owner) {
        WorldServer world = stasisWorld();
        if (world == null) {
            throw new IllegalStateException("The Stasis dimension is not available.");
        }
        StasisPlotData data = StasisPlotData.get(world);
        StasisPlot plot = data.get(owner);
        if (plot == null) {
            plot = data.allocate(world, owner);
            ensurePlatform(world, plot);
        }
        return plot;
    }

    public static void enter(EntityPlayerMP player, StasisPlot plot, float arrivalYaw) {
        WorldServer world = stasisWorld();
        if (world == null) {
            NTMDoors.LOGGER.warn("Cannot enter Stasis: dimension is unavailable");
            return;
        }

        ensurePlatform(world, plot);
        final BlockPos spawn = safeSpawn(world, plot);
        CURRENT.put(player.getUniqueID(), plot);

        if (player.getRidingEntity() != null) player.dismountRidingEntity();
        if (player.dimension == ModDimensions.STASIS_ID) {
            place(player, spawn);
            player.rotationYaw = arrivalYaw;
            player.rotationPitch = 0.0F;
        } else {
            player.changeDimension(ModDimensions.STASIS_ID, new ITeleporter() {
                @Override
                public void placeEntity(World targetWorld, Entity entity, float yaw) {
                    entity.setLocationAndAngles(spawn.getX() + 0.5D, spawn.getY(),
                            spawn.getZ() + 0.5D, arrivalYaw, 0.0F);
                }
            });
        }
    }

    public static void leave(EntityPlayerMP player) {
        CURRENT.remove(player.getUniqueID());
    }

    /** Server tick hook: clears stale entries and enforces the current plot's boundary. */
    public static void tick(EntityPlayerMP player) {
        if (player.dimension != ModDimensions.STASIS_ID) {
            CURRENT.remove(player.getUniqueID());
            return;
        }
        if (player.isDead) return;

        WorldServer world = stasisWorld();
        if (world == null) return;

        UUID id = player.getUniqueID();
        StasisPlot plot = CURRENT.get(id);
        if (plot == null) {
            plot = findPlotAt(world, player.chunkCoordX, player.chunkCoordZ);
            if (plot == null) plot = getOrCreate(id);
            CURRENT.put(id, plot);
        }

        if (!plot.containsChunk(player.chunkCoordX, player.chunkCoordZ) || player.posY < 0.0D) {
            teleportToCenter(player, world, plot);
        }
    }

    public static StasisPlot currentPlot(EntityPlayerMP player) {
        StasisPlot plot = CURRENT.get(player.getUniqueID());
        if (plot != null) return plot;
        WorldServer world = stasisWorld();
        if (world == null) return null;
        return findPlotAt(world, player.chunkCoordX, player.chunkCoordZ);
    }

    private static StasisPlot findPlotAt(World world, int chunkX, int chunkZ) {
        for (StasisPlot plot : StasisPlotData.get(world).plots()) {
            if (plot.containsChunk(chunkX, chunkZ)) return plot;
        }
        return null;
    }

    private static void teleportToCenter(EntityPlayerMP player, World world, StasisPlot plot) {
        ensurePlatform(world, plot);
        BlockPos spawn = safeSpawn(world, plot);

        Entity mount = player.getRidingEntity();
        if (mount != null) {
            player.dismountRidingEntity();
            mount.setPositionAndUpdate(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D);
        }
        place(player, spawn);

        player.sendStatusMessage(new TextComponentString("The void folds you back."), true);
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.BLOCK_PORTAL_TRAVEL, SoundCategory.PLAYERS, 0.35F, 1.4F);
    }

    private static void place(EntityPlayerMP player, BlockPos spawn) {
        player.setPositionAndUpdate(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D);
        player.motionX = 0.0D;
        player.motionY = 0.0D;
        player.motionZ = 0.0D;
        player.fallDistance = 0.0F;
    }

    private static BlockPos safeSpawn(World world, StasisPlot plot) {
        BlockPos column = new BlockPos(plot.centerBlockX(), PLOT_FLOOR_Y, plot.centerBlockZ());
        // Returns the air block directly above the highest solid block in that column.
        int y = world.getTopSolidOrLiquidBlock(column).getY();
        if (y < 1) y = PLOT_SPAWN_Y;
        return new BlockPos(plot.centerBlockX(), y, plot.centerBlockZ());
    }

    private static void ensurePlatform(World world, StasisPlot plot) {
        BlockPos floor = new BlockPos(plot.centerBlockX(), PLOT_FLOOR_Y, plot.centerBlockZ());

        // One full chunk of walking space, centred on the plot's centre chunk. Only air is
        // filled, so player-built blocks inside the footprint are left alone.
        for (int x = -8; x <= 7; x++) {
            for (int z = -8; z <= 7; z++) {
                BlockPos pos = floor.add(x, 0, z);
                if (world.isAirBlock(pos)) {
                    world.setBlockState(pos, Blocks.QUARTZ_BLOCK.getDefaultState(), 2);
                }
            }
        }

        IBlockState locked = ModContent.VOID_FABRIC.getDefaultState()
                .withProperty(BlockVoidFabric.LOCKED, Boolean.TRUE);
        for (int x = -1; x <= 0; x++) {
            for (int z = -1; z <= 0; z++) {
                world.setBlockState(floor.add(x, 0, z), locked, 2);
            }
        }

        ensureExitDoor(world, plot);
    }

    /**
     * Places a white Void Exit Door near the platform centre so every arrival has a way back.
     * Existing player blocks are never overwritten; the four candidate spots are checked first.
     */
    private static void ensureExitDoor(World world, StasisPlot plot) {
        EnumFacing[] facings = {
                EnumFacing.EAST, EnumFacing.WEST, EnumFacing.SOUTH, EnumFacing.NORTH
        };
        for (EnumFacing facing : facings) {
            if (isExitDoor(world, exitDoorPos(plot, facing))) return;
        }
        for (EnumFacing facing : facings) {
            BlockPos lower = exitDoorPos(plot, facing);
            if (tryPlaceExitDoor(world, lower, facing)) return;
        }
    }

    private static BlockPos exitDoorPos(StasisPlot plot, EnumFacing facing) {
        return new BlockPos(plot.centerBlockX() + facing.getXOffset() * 6,
                PLOT_FLOOR_Y + 1,
                plot.centerBlockZ() + facing.getZOffset() * 6);
    }

    private static boolean isExitDoor(World world, BlockPos lower) {
        IBlockState lowerState = world.getBlockState(lower);
        IBlockState upperState = world.getBlockState(lower.up());
        return lowerState.getBlock() == ModContent.VOID_EXIT_DOOR
                && lowerState.getValue(BlockVoidDoor.HALF) == BlockVoidDoor.Half.LOWER
                && upperState.getBlock() == ModContent.VOID_EXIT_DOOR
                && upperState.getValue(BlockVoidDoor.HALF) == BlockVoidDoor.Half.UPPER;
    }

    private static boolean tryPlaceExitDoor(World world, BlockPos lower, EnumFacing facing) {
        IBlockState lowerState = world.getBlockState(lower);
        IBlockState upperState = world.getBlockState(lower.up());
        if (!lowerState.getBlock().isReplaceable(world, lower)
                || !upperState.getBlock().isReplaceable(world, lower.up())) {
            return false;
        }

        BlockPos floor = lower.down();
        IBlockState floorState = world.getBlockState(floor);
        if (!floorState.isSideSolid(world, floor, EnumFacing.UP)) {
            if (!floorState.getBlock().isReplaceable(world, floor)) return false;
            world.setBlockState(floor, Blocks.QUARTZ_BLOCK.getDefaultState(), 2);
        }

        IBlockState door = ModContent.VOID_EXIT_DOOR.getDefaultState()
                .withProperty(BlockVoidDoor.FACING, facing)
                .withProperty(BlockVoidDoor.HALF, BlockVoidDoor.Half.LOWER);
        // Flag 2 sends the blocks to clients without neighbour updates. Both halves must exist
        // before the pair check in BlockVoidDoor runs, or the first half would remove itself.
        world.setBlockState(lower, door, 2);
        world.setBlockState(lower.up(), door.withProperty(BlockVoidDoor.HALF,
                BlockVoidDoor.Half.UPPER), 2);
        return true;
    }
}
