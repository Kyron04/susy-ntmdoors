// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.item.ItemCreativeKeycard;
import com.ntmdoors.tile.TileEntityArmorCage;
import com.ntmdoors.tile.TileEntityArmorCagePart;
import com.ntmdoors.util.Facings;
import com.ntmdoors.util.ModSounds;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Decorative 3x3x5 Black Mesa Approved Armor Cage. The piece uses one CORE cell at the bottom
 * centre of the footprint and 44 DUMMY cells. The CORE owns the render-anchor
 * {@link TileEntityArmorCage} and the static OBJ is drawn from there; every other cell is a DUMMY
 * with a {@link TileEntityArmorCagePart} remembering the core position. The blockstate stores the
 * four-way FACING, the CORE/DUMMY part and an OPEN flag, keeping every state inside the four
 * metadata bits.
 *
 * <p>The cage is locked by default and no plain right-click toggles it. It opens and closes only
 * through a bound keypad code, a bound keycard scanner, or a Redstone Gate linked after the owner
 * enables its Redstone function with the Redstone Monocle. Each move plays the dedicated 3 s open
 * and close cues. Closing is refused while a living entity is inside the chamber. The cage
 * mechanism itself needs no energy; an Energy Gate can charge its buffer so it can charge
 * Security Shroud armor mounted on the stand or worn by an entity inside. There is no recipe
 * logic.</p>
 *
 * <p>Collision follows the round silhouette of the model instead of a full 3x3x5 cube. The closed
 * shell is described as horizontal circular bands (plinth and drum, band, platform, chamber,
 * upper tower) and each occupied cell contributes the axis-aligned slices of those circles that
 * fall inside its 1x1 column. When open, the front half of the chamber band opens up: only the
 * rear half stays solid, plus thin posts for the front stay rods, so the player can walk in
 * through the dropped-glass entrance. Selection uses the same per-cell bounds.</p>
 */
public class BlockArmorCage extends Block {

    public static final String REGISTRY_NAME = "black_mesa_approved_armor_cage";
    public static final String REGISTRY_NAME_WALL_MOUNT =
            "black_mesa_approved_armor_cage_wall_mount";

    /** Core render-anchor cell or a dummy partner cell. */
    public enum Part implements IStringSerializable {
        CORE,
        DUMMY;

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    public static final PropertyDirection FACING = Facings.horizontalProperty();
    public static final PropertyEnum<Part> PART = PropertyEnum.create("part", Part.class);
    public static final PropertyBool OPEN = PropertyBool.create("open");

    /** Horizontal half-width of the 3x3 footprint in cells. */
    public static final int RADIUS_XZ = 1;
    /** Footprint height in cells; the trimmed model is 5.00 blocks tall. */
    public static final int HEIGHT = 5;

    private static final ThreadLocal<Boolean> DISMANTLING = ThreadLocal.withInitial(() -> false);
    /** Non-null empty selection box; vanilla's Block.rayTrace dereferences getBoundingBox. */
    private static final AxisAlignedBB EMPTY_SELECTION =
            new AxisAlignedBB(0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D);

    private static final float SLIDING_VOLUME = 0.8F;

    /** Soft warm interior lamp light level: enough to show the stand and armor without glare. */
    public static final int INTERIOR_LIGHT = 9;
    /** The single ceiling lamp sits in the centre dummy cell three cells above the core. */
    private static final int LAMP_CELL_DY = 3;
    /** Armor stand placement on the floor pad, in core-local NORTH-authored coordinates. */
    public static final double STAND_FOOT_Y = 1.16275D;
    public static final double STAND_LOCAL_Z = -0.20D;
    public static final float STAND_SCALE = 0.92F;

    private static final double CHAMBER_MIN_Y = 1.1325D;
    private static final double CHAMBER_MAX_Y = 3.1875D;
    private static final double CHAMBER_RADIUS = 1.10D;
    private static final double TOP_BAND_MAX_Y = 5.0D;

    /**
     * Closed collision bands: { minY, maxY, circle radius } in core-local block coordinates.
     * Radii follow the outer silhouette of the model at each height (base plinth and drum, rim
     * band, platform, deck ring, glass chamber and stays, then the upper tower and vents).
     */
    private static final double[][] SHELL_BANDS = {
            {0.0D, 0.875D, 1.25D},
            {0.875D, 1.05D, 1.28D},
            {1.05D, 1.10D, 1.23D},
            {1.10D, CHAMBER_MIN_Y, 1.17D},
            {CHAMBER_MIN_Y, CHAMBER_MAX_Y, CHAMBER_RADIUS},
            {CHAMBER_MAX_Y, TOP_BAND_MAX_Y, 1.30D}
    };

    /** Front stay rod centres in core-local coordinates (the rear stays sit in the solid half). */
    private static final double STAY_RADIUS = 1.0776D;
    private static final double STAY_DIAGONAL = STAY_RADIUS * 0.70710678D;
    private static final double STAY_HALF = 0.03D;
    /**
     * Thin front stay-rod collision posts left after removing the centre front beam. The front
     * diagonal and side stays remain; the wide centre glass panel is unobstructed.
     */
    private static final double[][] FRONT_STAYS = {
            {-STAY_DIAGONAL, -STAY_DIAGONAL},
            {STAY_DIAGONAL, -STAY_DIAGONAL},
            {-STAY_RADIUS, 0.0D},
            {STAY_RADIUS, 0.0D}
    };

    /** Number of strips used to approximate each quarter-circle inside a cell. */
    private static final int STRIPS = 4;
    private static final int SIDE = 2 * RADIUS_XZ + 1;
    private static final int COLUMNS = SIDE * SIDE;

    /** Per cell, per facing cell-local collision slices; built once for closed and open states. */
    private static final AxisAlignedBB[][][][] CLOSED_BOXES = new AxisAlignedBB[HEIGHT][COLUMNS][4][];
    private static final AxisAlignedBB[][][] CLOSED_BOUNDS = new AxisAlignedBB[HEIGHT][COLUMNS][4];
    private static final AxisAlignedBB[][][][] OPEN_BOXES = new AxisAlignedBB[HEIGHT][COLUMNS][4][];
    private static final AxisAlignedBB[][][] OPEN_BOUNDS = new AxisAlignedBB[HEIGHT][COLUMNS][4];

    static {
        buildCollision(CLOSED_BOXES, CLOSED_BOUNDS, false);
        buildCollision(OPEN_BOXES, OPEN_BOUNDS, true);
    }

    public BlockArmorCage() {
        this(REGISTRY_NAME);
    }

    /** Shared constructor for the full-round cage and the 2-deep wall-mounted variant. */
    protected BlockArmorCage(String registryName) {
        super(Material.IRON);
        setRegistryName(NTMDoors.MODID, registryName);
        setTranslationKey(NTMDoors.MODID + "." + registryName);
        setCreativeTab(NTMDoors.TAB);
        setHardness(5.0F);
        setResistance(10.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
        setLightOpacity(0);
        setDefaultState(blockState.getBaseState()
                .withProperty(FACING, EnumFacing.NORTH)
                .withProperty(PART, Part.CORE)
                .withProperty(OPEN, false));
    }

    /** Minimum local z row included in the footprint (front row at -1 for both variants). */
    protected int minLocalZ() {
        return -RADIUS_XZ;
    }

    /** Maximum local z row included in the footprint (rear row at +1 for the full cage only). */
    protected int maxLocalZ() {
        return RADIUS_XZ;
    }

    /** Cell positions of this cage variant whose core is at {@code corePos}, core first. */
    public BlockPos[] cellsFor(BlockPos corePos, EnumFacing facing) {
        return cellsInRows(corePos, facing, minLocalZ(), maxLocalZ());
    }

    /** Cell positions of the full 3x3x5 cage, core first. */
    public static BlockPos[] allCells(BlockPos corePos, EnumFacing facing) {
        return cellsInRows(corePos, facing, -RADIUS_XZ, RADIUS_XZ);
    }

    protected static BlockPos[] cellsInRows(BlockPos corePos, EnumFacing facing, int minLz,
                                            int maxLz) {
        int rows = maxLz - minLz + 1;
        BlockPos[] cells = new BlockPos[HEIGHT * (2 * RADIUS_XZ + 1) * rows];
        int index = 0;
        cells[index++] = corePos;
        for (int dy = 0; dy < HEIGHT; dy++) {
            for (int lz = minLz; lz <= maxLz; lz++) {
                for (int lx = -RADIUS_XZ; lx <= RADIUS_XZ; lx++) {
                    if (dy == 0 && lx == 0 && lz == 0) continue;
                    int dx = (int) Math.round(Facings.worldX(lx, lz, facing));
                    int dz = (int) Math.round(Facings.worldZ(lx, lz, facing));
                    cells[index++] = corePos.add(dx, dy, dz);
                }
            }
        }
        return cells;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, PART, OPEN);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.byHorizontalIndex(meta & 3);
        if (facing == null) facing = EnumFacing.NORTH;
        return getDefaultState().withProperty(FACING, facing)
                .withProperty(PART, (meta & 4) != 0 ? Part.DUMMY : Part.CORE)
                .withProperty(OPEN, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
                | (state.getValue(PART) == Part.DUMMY ? 4 : 0)
                | (state.getValue(OPEN) ? 8 : 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing face = placer == null ? EnumFacing.NORTH
                : placer.getHorizontalFacing().getOpposite();
        return getDefaultState().withProperty(FACING, face)
                .withProperty(PART, Part.CORE)
                .withProperty(OPEN, false);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return state.getValue(PART) == Part.CORE
                ? new TileEntityArmorCage() : new TileEntityArmorCagePart();
    }

    /**
     * Only the centre dummy cell directly above the floor pad emits light, matching the single
     * ceiling lamp above the stand. Every other cage cell stays dark so the cage glows softly
     * inside instead of lighting the surroundings like a full block lamp.
     */
    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (state.getBlock() != this || state.getValue(PART) != Part.DUMMY) return 0;
        BlockPos corePos = pos.down(LAMP_CELL_DY);
        IBlockState core = world.getBlockState(corePos);
        if (core.getBlock() == this && core.getValue(PART) == Part.CORE
                && core.getValue(FACING) == state.getValue(FACING)) {
            return INTERIOR_LIGHT;
        }
        return 0;
    }

    /**
     * A closed cage consumes plain right-clicks and does nothing. With the cage open, right-clicking
     * operates the armor stand on the floor pad: holding an armor piece mounts or swaps it, and an
     * empty hand removes the mounted piece nearest the clicked height. Sneaking bypasses the
     * interaction so items and block placement keep their normal gestures.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                    float hitZ) {
        if (player.isSneaking()) return false;
        BlockPos corePos = findOwningCore(world, pos, state);
        if (corePos == null) return true;
        IBlockState coreState = world.getBlockState(corePos);
        if (!(coreState.getBlock() instanceof BlockArmorCage)
                || coreState.getValue(PART) != Part.CORE) {
            return true;
        }
        if (!world.isRemote && ItemCreativeKeycard.isHeldBy(player)) {
            TileEntity te = world.getTileEntity(corePos);
            if (te instanceof TileEntityArmorCage) {
                ((TileEntityArmorCage) te).toggleCreative(player);
            }
            return true;
        }
        if (!coreState.getValue(OPEN) || world.isRemote) return true;
        TileEntity te = world.getTileEntity(corePos);
        if (te instanceof TileEntityArmorCage) {
            double relativeHitY = pos.getY() + hitY - (corePos.getY() + STAND_FOOT_Y);
            ((TileEntityArmorCage) te).interactStand(player, hand, relativeHitY);
        }
        return true;
    }

    /**
     * Server side: opens or closes the cage and plays the matching 3 s cue. Closing is refused
     * while a living entity stands in the chamber. Returns true when the state changed.
     */
    public static boolean setCageOpen(World world, BlockPos corePos, boolean open) {
        if (world == null || world.isRemote || corePos == null) return false;
        IBlockState coreState = world.getBlockState(corePos);
        if (!(coreState.getBlock() instanceof BlockArmorCage)
                || coreState.getValue(PART) != Part.CORE) {
            return false;
        }
        if (coreState.getValue(OPEN) == open) return false;
        if (!open && hasOccupant(world, corePos)) return false;
        ((BlockArmorCage) coreState.getBlock()).setOpen(world, corePos, coreState, open);
        world.playSound(null, corePos,
                open ? ModSounds.DOOR_ARMOR_CAGE_OPEN : ModSounds.DOOR_ARMOR_CAGE_CLOSE,
                SoundCategory.BLOCKS, SLIDING_VOLUME, 1F);
        return true;
    }

    /** Flips OPEN on every cell of the cage without disturbing tile entities or neighbours. */
    private void setOpen(World world, BlockPos corePos, IBlockState coreState, boolean open) {
        EnumFacing facing = coreState.getValue(FACING);
        DISMANTLING.set(true);
        try {
            for (BlockPos cell : cellsFor(corePos, facing)) {
                IBlockState cellState = world.getBlockState(cell);
                if (cellState.getBlock() instanceof BlockArmorCage
                        && cellState.getValue(OPEN) != open) {
                    world.setBlockState(cell, cellState.withProperty(OPEN, open), 2);
                }
            }
        } finally {
            DISMANTLING.set(false);
        }
    }

    /** True when a living non-spectator entity is standing inside the chamber interior. */
    public static boolean hasOccupant(World world, BlockPos corePos) {
        return !getChamberOccupants(world, corePos).isEmpty();
    }

    /** Living non-spectator entities inside the chamber interior. */
    public static List<EntityLivingBase> getChamberOccupants(World world, BlockPos corePos) {
        List<EntityLivingBase> occupants = new ArrayList<>();
        if (world == null || corePos == null) return occupants;
        double cx = corePos.getX() + 0.5D;
        double cz = corePos.getZ() + 0.5D;
        AxisAlignedBB search = new AxisAlignedBB(
                cx - 1.0D, corePos.getY() + 1.0D, cz - 1.0D,
                cx + 1.0D, corePos.getY() + CHAMBER_MAX_Y, cz + 1.0D);
        for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class, search)) {
            if (entity == null || !entity.isEntityAlive()) continue;
            if (entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator()) continue;
            double dx = entity.posX - cx;
            double dz = entity.posZ - cz;
            if (dx * dx + dz * dz <= 1.0D) occupants.add(entity);
        }
        return occupants;
    }

    /** Core tile entity owning {@code pos}, or null when the cage is incomplete or moved. */
    @Nullable
    public TileEntityArmorCage getCoreTile(World world, BlockPos pos, IBlockState state) {
        if (world == null || pos == null || state == null) return null;
        BlockPos corePos = findOwningCore(world, pos, state);
        if (corePos == null) return null;
        TileEntity te = world.getTileEntity(corePos);
        return te instanceof TileEntityArmorCage ? (TileEntityArmorCage) te : null;
    }

    /** Core cell saved by a dummy part, or the cell itself for a core. */
    @Nullable
    private BlockPos getCorePos(IBlockAccess world, BlockPos pos, IBlockState state) {
        if (state.getValue(PART) == Part.CORE) return pos;
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof TileEntityArmorCagePart)) return null;
        return ((TileEntityArmorCagePart) te).getCorePos();
    }

    /** True when {@code corePos} is this piece's core and claims {@code cellPos}. */
    private boolean isCoreFor(IBlockAccess world, @Nullable BlockPos corePos, BlockPos cellPos,
                              IBlockState cellState) {
        if (corePos == null) return false;
        IBlockState coreState = world.getBlockState(corePos);
        if (coreState.getBlock() != this || coreState.getValue(PART) != Part.CORE) return false;
        EnumFacing facing = cellState.getValue(FACING);
        if (coreState.getValue(FACING) != facing) return false;
        int dx = cellPos.getX() - corePos.getX();
        int dy = cellPos.getY() - corePos.getY();
        int dz = cellPos.getZ() - corePos.getZ();
        if (dy < 0 || dy >= HEIGHT) return false;
        int lx = (int) Math.round(Facings.worldX(dx, dz, Facings.inverse(facing)));
        int lz = (int) Math.round(Facings.worldZ(dx, dz, Facings.inverse(facing)));
        if (Math.abs(lx) > RADIUS_XZ || lz < minLocalZ() || lz > maxLocalZ()) return false;
        int wx = (int) Math.round(Facings.worldX(lx, lz, facing));
        int wz = (int) Math.round(Facings.worldZ(lx, lz, facing));
        if (wx != dx || wz != dz) return false;
        if (dy == 0 && lx == 0 && lz == 0) {
            return cellPos.equals(corePos) && cellState.getValue(PART) == Part.CORE;
        }
        return cellState.getValue(PART) == Part.DUMMY;
    }

    /**
     * Finds the owning core from a dummy's saved link, falling back to checking the possible core
     * offsets when the link is missing or the core has already been detached.
     */
    @Nullable
    private BlockPos findOwningCore(World world, BlockPos pos, IBlockState state) {
        if (state.getValue(PART) == Part.CORE) return pos;
        BlockPos corePos = getCorePos(world, pos, state);
        if (corePos != null && world.isBlockLoaded(corePos)
                && isCoreFor(world, corePos, pos, state)) {
            return corePos;
        }
        return findCoreByScan(world, pos, state);
    }

    /** Scans the possible core offsets of a dummy cell without checking chunk loading. */
    @Nullable
    private BlockPos findCoreByScan(IBlockAccess world, BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        for (int dy = 0; dy < HEIGHT; dy++) {
            for (int lx = -RADIUS_XZ; lx <= RADIUS_XZ; lx++) {
                for (int lz = minLocalZ(); lz <= maxLocalZ(); lz++) {
                    if (dy == 0 && lx == 0 && lz == 0) continue;
                    int wx = (int) Math.round(Facings.worldX(lx, lz, facing));
                    int wz = (int) Math.round(Facings.worldZ(lx, lz, facing));
                    BlockPos candidate = pos.add(-wx, -dy, -wz);
                    if (isCoreFor(world, candidate, pos, state)) return candidate;
                }
            }
        }
        return null;
    }

    /** Breaking any cell removes the rest of the cage; only the broken cell drops the item. */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && !DISMANTLING.get()) {
            BlockPos corePos = findOwningCore(world, pos, state);
            if (corePos != null) {
                TileEntity coreTe = world.getTileEntity(corePos);
                if (coreTe instanceof TileEntityArmorCage) {
                    ((TileEntityArmorCage) coreTe).unbindFromControllers();
                }
                // Do not read the core's block state here: during block removal the broken cell's
                // chunk state may already have been replaced by air. The broken cell's own state
                // still carries the shared facing.
                EnumFacing facing = state.getValue(FACING);
                DISMANTLING.set(true);
                try {
                    // Remove the light-emitting lamp cell first: it is sent to clients before the
                    // core disappears, so the client light engine sees the lamp's 9 -> 0 change
                    // instead of skipping the recalculation and keeping ghost block light.
                    BlockPos lampCell = corePos.up(LAMP_CELL_DY);
                    if (!lampCell.equals(pos) && world.getBlockState(lampCell).getBlock() == this) {
                        world.setBlockState(lampCell, Blocks.AIR.getDefaultState(), 2);
                    }
                    for (BlockPos cell : cellsFor(corePos, facing)) {
                        if (!cell.equals(pos) && world.getBlockState(cell).getBlock() == this) {
                            world.setBlockState(cell, Blocks.AIR.getDefaultState(), 2);
                        }
                    }
                } finally {
                    DISMANTLING.set(false);
                }
                // The core cell is already air when the core itself is broken, so the server-side
                // light engine has to be told explicitly that the lamp source is gone.
                world.checkLightFor(EnumSkyBlock.BLOCK, corePos.up(LAMP_CELL_DY));
            }
        }
        super.breakBlock(world, pos, state);
    }

    /**
     * Defer cell validation to the next tick. WorldEdit-style pastes place the 30 or 45 cells one
     * after another with neighbour notifications enabled; destroying immediately here would remove
     * a cell before the rest of the cage is pasted. A genuinely stray cell still breaks one tick
     * later.
     */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote || DISMANTLING.get()) return;
        world.scheduleUpdate(pos, this, 1);
    }

    /**
     * Validates the whole cage once edits have settled and repairs a dummy cell's saved core link
     * after a copy/paste moved the structure. A missing or mismatched cell breaks as a stray.
     */
    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand) {
        if (worldIn.isRemote || DISMANTLING.get()) return;
        BlockPos corePos = findOwningCore(worldIn, pos, state);
        if (corePos == null) {
            worldIn.destroyBlock(pos, true);
            return;
        }
        EnumFacing facing = state.getValue(FACING);
        IBlockState coreState = worldIn.getBlockState(corePos);
        if (coreState.getBlock() != this || coreState.getValue(PART) != Part.CORE
                || coreState.getValue(FACING) != facing) {
            worldIn.destroyBlock(pos, true);
            return;
        }
        boolean open = coreState.getValue(OPEN);
        BlockPos[] cells = cellsFor(corePos, facing);
        for (int i = 0; i < cells.length; i++) {
            IBlockState cellState = worldIn.getBlockState(cells[i]);
            if (cellState.getBlock() != this) {
                worldIn.destroyBlock(pos, true);
                return;
            }
            Part expected = i == 0 ? Part.CORE : Part.DUMMY;
            if (cellState.getValue(PART) != expected || cellState.getValue(FACING) != facing
                    || cellState.getValue(OPEN) != open) {
                worldIn.destroyBlock(pos, true);
                return;
            }
        }
        if (state.getValue(PART) == Part.DUMMY) {
            TileEntity te = worldIn.getTileEntity(pos);
            if (te instanceof TileEntityArmorCagePart) {
                TileEntityArmorCagePart part = (TileEntityArmorCagePart) te;
                if (!corePos.equals(part.getCorePos())) part.setCorePos(corePos);
            }
        }
    }

    @Nullable
    private AxisAlignedBB[] boxesFor(IBlockAccess world, @Nullable BlockPos pos, IBlockState state) {
        if (world == null || pos == null) return null;
        int[] cell = cellOffset(world, pos, state);
        if (cell == null) return null;
        int dy = cell[1];
        if (dy < 0 || dy >= HEIGHT) return null;
        int lx = cell[0];
        int lz = cell[2];
        if (Math.abs(lx) > RADIUS_XZ || Math.abs(lz) > RADIUS_XZ) return null;
        int fi = state.getValue(FACING).getHorizontalIndex();
        int col = colIndex(lx, lz);
        return state.getValue(OPEN) ? OPEN_BOXES[dy][col][fi] : CLOSED_BOXES[dy][col][fi];
    }

    @Nullable
    private AxisAlignedBB boundFor(IBlockAccess world, @Nullable BlockPos pos, IBlockState state) {
        if (world == null || pos == null) return null;
        int[] cell = cellOffset(world, pos, state);
        if (cell == null) return null;
        int dy = cell[1];
        if (dy < 0 || dy >= HEIGHT) return null;
        int lx = cell[0];
        int lz = cell[2];
        if (Math.abs(lx) > RADIUS_XZ || Math.abs(lz) > RADIUS_XZ) return null;
        int fi = state.getValue(FACING).getHorizontalIndex();
        int col = colIndex(lx, lz);
        return state.getValue(OPEN) ? OPEN_BOUNDS[dy][col][fi] : CLOSED_BOUNDS[dy][col][fi];
    }

    /** Local cell offset (lx, dy, lz) from the core, or null when the link is invalid. */
    @Nullable
    private int[] cellOffset(IBlockAccess world, BlockPos pos, IBlockState state) {
        if (state.getValue(PART) == Part.CORE) return new int[]{0, 0, 0};
        BlockPos corePos = getCorePos(world, pos, state);
        if (!isCoreFor(world, corePos, pos, state)) corePos = findCoreByScan(world, pos, state);
        if (corePos == null) return null;
        EnumFacing facing = state.getValue(FACING);
        int dx = pos.getX() - corePos.getX();
        int dy = pos.getY() - corePos.getY();
        int dz = pos.getZ() - corePos.getZ();
        int lx = (int) Math.round(Facings.worldX(dx, dz, Facings.inverse(facing)));
        int lz = (int) Math.round(Facings.worldZ(dx, dz, Facings.inverse(facing)));
        return new int[]{lx, dy, lz};
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        if (source == null || pos == null) return FULL_BLOCK_AABB;
        AxisAlignedBB bound = boundFor(source, pos, state);
        return bound == null ? EMPTY_SELECTION : bound;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess source,
                                                 BlockPos pos) {
        if (source == null || pos == null) return FULL_BLOCK_AABB;
        AxisAlignedBB bound = boundFor(source, pos, state);
        return bound == null ? NULL_AABB : bound;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World worldIn, BlockPos pos,
                                      AxisAlignedBB entityBox, List<AxisAlignedBB> collidingBoxes,
                                      @Nullable Entity entityIn, boolean isActualState) {
        AxisAlignedBB[] boxes = boxesFor(worldIn, pos, state);
        if (boxes == null) return;
        for (AxisAlignedBB box : boxes) {
            AxisAlignedBB worldBox = box.offset(pos);
            if (entityBox.intersects(worldBox)) collidingBoxes.add(worldBox);
        }
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos,
                                            EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public boolean isTopSolid(IBlockState state) {
        return false;
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Item.getItemFromBlock(this);
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        return new ItemStack(this);
    }

    private static int colIndex(int lx, int lz) {
        return (lx + RADIUS_XZ) * SIDE + (lz + RADIUS_XZ);
    }

    private static AxisAlignedBB rotateCellBox(AxisAlignedBB box, EnumFacing facing) {
        if (facing == EnumFacing.NORTH) return box;
        return Facings.rotate(box.offset(-0.5D, 0.0D, -0.5D), facing)
                .offset(0.5D, 0.0D, 0.5D);
    }

    @Nullable
    private static AxisAlignedBB union(AxisAlignedBB[] boxes) {
        if (boxes.length == 0) return null;
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (AxisAlignedBB box : boxes) {
            minX = Math.min(minX, box.minX);
            minY = Math.min(minY, box.minY);
            minZ = Math.min(minZ, box.minZ);
            maxX = Math.max(maxX, box.maxX);
            maxY = Math.max(maxY, box.maxY);
            maxZ = Math.max(maxZ, box.maxZ);
        }
        return new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /** Builds one complete per-cell collision table, either closed or with the front opened. */
    private static void buildCollision(AxisAlignedBB[][][][] boxes, AxisAlignedBB[][][] bounds,
                                       boolean open) {
        List<List<AxisAlignedBB>> buckets = new ArrayList<>(HEIGHT * COLUMNS);
        for (int i = 0; i < HEIGHT * COLUMNS; i++) buckets.add(new ArrayList<>());
        for (double[] band : SHELL_BANDS) {
            boolean chamberBand = band[0] >= CHAMBER_MIN_Y - 1.0E-9D
                    && band[1] <= CHAMBER_MAX_Y + 1.0E-9D;
            if (open && chamberBand) continue;
            double bandMinY = band[0];
            double bandMaxY = band[1];
            double radius = band[2];
            for (int dy = 0; dy < HEIGHT; dy++) {
                double y0 = Math.max(bandMinY, dy) - dy;
                double y1 = Math.min(bandMaxY, dy + 1) - dy;
                if (y1 - y0 <= 1.0E-4D) continue;
                for (int lx = -RADIUS_XZ; lx <= RADIUS_XZ; lx++) {
                    for (int lz = -RADIUS_XZ; lz <= RADIUS_XZ; lz++) {
                        for (double[] rect : circleCellRects(lx, lz, radius)) {
                            addCellRect(buckets, dy, lx, lz, rect[0], rect[1], rect[2], rect[3],
                                    y0, y1);
                        }
                    }
                }
            }
        }
        if (open) {
            for (int dy = 0; dy < HEIGHT; dy++) {
                double y0 = Math.max(CHAMBER_MIN_Y, dy) - dy;
                double y1 = Math.min(CHAMBER_MAX_Y, dy + 1) - dy;
                if (y1 - y0 <= 1.0E-4D) continue;
                for (int lx = -RADIUS_XZ; lx <= RADIUS_XZ; lx++) {
                    for (int lz = -RADIUS_XZ; lz <= RADIUS_XZ; lz++) {
                        // Rear half of the chamber stays solid (rear glass arc, liner, back shell).
                        for (double[] rect : circleCellRects(lx, lz, CHAMBER_RADIUS)) {
                            double z0 = Math.max(rect[2], 0.0D);
                            if (rect[3] > z0 + 1.0E-4D) {
                                addCellRect(buckets, dy, lx, lz, rect[0], rect[1], z0, rect[3],
                                        y0, y1);
                            }
                        }
                        // Thin collision posts for the front stay rods.
                        double cellMinX = lx - 0.5D;
                        double cellMaxX = lx + 0.5D;
                        double cellMinZ = lz - 0.5D;
                        double cellMaxZ = lz + 0.5D;
                        for (double[] stay : FRONT_STAYS) {
                            double x0 = Math.max(stay[0] - STAY_HALF, cellMinX);
                            double x1 = Math.min(stay[0] + STAY_HALF, cellMaxX);
                            double z0 = Math.max(stay[1] - STAY_HALF, cellMinZ);
                            double z1 = Math.min(stay[1] + STAY_HALF, cellMaxZ);
                            if (x1 > x0 + 1.0E-4D && z1 > z0 + 1.0E-4D) {
                                addCellRect(buckets, dy, lx, lz, x0, x1, z0, z1, y0, y1);
                            }
                        }
                    }
                }
            }
        }
        for (int dy = 0; dy < HEIGHT; dy++) {
            for (int col = 0; col < COLUMNS; col++) {
                AxisAlignedBB[] north = buckets.get(dy * COLUMNS + col)
                        .toArray(new AxisAlignedBB[0]);
                AxisAlignedBB northBound = union(north);
                for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
                    int fi = facing.getHorizontalIndex();
                    AxisAlignedBB[] rotated = new AxisAlignedBB[north.length];
                    for (int i = 0; i < north.length; i++) {
                        rotated[i] = rotateCellBox(north[i], facing);
                    }
                    boxes[dy][col][fi] = rotated;
                    bounds[dy][col][fi] =
                            northBound == null ? null : rotateCellBox(northBound, facing);
                }
            }
        }
    }

    private static void addCellRect(List<List<AxisAlignedBB>> buckets, int dy, int lx, int lz,
                                    double x1, double x2, double z1, double z2,
                                    double y0, double y1) {
        double originX = lx - 0.5D;
        double originZ = lz - 0.5D;
        buckets.get(dy * COLUMNS + colIndex(lx, lz)).add(new AxisAlignedBB(
                x1 - originX, y0, z1 - originZ, x2 - originX, y1, z2 - originZ));
    }

    /**
     * Axis-aligned slices of a circle of {@code radius} centred on the core cell centre that fall
     * inside the cell at local offset (lx, lz), in core-centred coordinates. The cell square is
     * split into strips along its tangential axis and each strip reaches the circle at the strip
     * midpoint, giving a symmetric staircase approximation of the round silhouette.
     */
    private static List<double[]> circleCellRects(int lx, int lz, double radius) {
        List<double[]> rects = new ArrayList<>();
        if (lx == 0 && lz == 0) {
            rects.add(new double[]{-0.5D, 0.5D, -0.5D, 0.5D});
            return rects;
        }
        double radiusSq = radius * radius;
        if (lz == 0) {
            for (int i = 0; i < STRIPS; i++) {
                double z0 = -0.5D + i / (double) STRIPS;
                double z1 = -0.5D + (i + 1) / (double) STRIPS;
                double zMid = (z0 + z1) * 0.5D;
                double r2 = radiusSq - zMid * zMid;
                if (r2 <= 0.25D) continue;
                double xMax = Math.min(1.5D, Math.sqrt(r2));
                if (xMax <= 0.5D + 1.0E-4D) continue;
                if (lx > 0) rects.add(new double[]{0.5D, xMax, z0, z1});
                else rects.add(new double[]{-xMax, -0.5D, z0, z1});
            }
            return rects;
        }
        if (lx == 0) {
            for (int i = 0; i < STRIPS; i++) {
                double x0 = -0.5D + i / (double) STRIPS;
                double x1 = -0.5D + (i + 1) / (double) STRIPS;
                double xMid = (x0 + x1) * 0.5D;
                double r2 = radiusSq - xMid * xMid;
                if (r2 <= 0.25D) continue;
                double zMax = Math.min(1.5D, Math.sqrt(r2));
                if (zMax <= 0.5D + 1.0E-4D) continue;
                if (lz > 0) rects.add(new double[]{x0, x1, 0.5D, zMax});
                else rects.add(new double[]{x0, x1, -zMax, -0.5D});
            }
            return rects;
        }
        double reach = radiusSq - 0.25D;
        if (reach <= 0.25D) return rects;
        double zMax = Math.min(1.5D, Math.sqrt(reach));
        if (zMax <= 0.5D + 1.0E-4D) return rects;
        double strip = (zMax - 0.5D) / STRIPS;
        int sx = lx > 0 ? 1 : -1;
        int sz = lz > 0 ? 1 : -1;
        for (int i = 0; i < STRIPS; i++) {
            double z0 = 0.5D + i * strip;
            double z1 = i == STRIPS - 1 ? zMax : z0 + strip;
            double zMid = (z0 + z1) * 0.5D;
            double r2 = radiusSq - zMid * zMid;
            if (r2 <= 0.25D) continue;
            double xMax = Math.min(1.5D, Math.sqrt(r2));
            if (xMax <= 0.5D + 1.0E-4D) continue;
            double xa = 0.5D * sx;
            double xb = xMax * sx;
            double za = z0 * sz;
            double zb = z1 * sz;
            rects.add(new double[]{
                    Math.min(xa, xb), Math.max(xa, xb),
                    Math.min(za, zb), Math.max(za, zb)});
        }
        return rects;
    }
}
