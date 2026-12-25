// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.tile.TileEntityArmorCage;
import com.ntmdoors.tile.TileEntityArmorCagePart;
import com.ntmdoors.util.Facings;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.Material;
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
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Decorative Armor Cage Ramp: a 1 wide x 2 high x 2 deep multiblock with one CORE cell at the
 * bottom-back cell and three DUMMY cells. The CORE owns the render anchor
 * {@link TileEntityArmorCage} and the static OBJ is drawn from there; every other cell is a DUMMY
 * with a {@link TileEntityArmorCagePart} remembering the core position. The blockstate stores
 * only the four-way FACING and the CORE/DUMMY part, keeping every state inside the four metadata
 * bits. There is no functional logic, no tile entity tick and no recipe.
 *
 * <p>The ramp was authored for the front of the cage. Its foot ends at the front edge of the
 * second cell and its top docking lip overhangs about 0.33 blocks past the back edge of the core
 * cell so placing the ramp directly in front of the cage still meets the cage platform rim, as
 * in the original joined model.</p>
 *
 * <p>Collision follows the sloped deck as a staircase of boxes across the two bottom cells,
 * including the short top lip overhang; the two upper cells are open space above the 1.14-high
 * ramp and have no collision. Selection uses the same per-cell bounds.</p>
 */
public class BlockArmorCageRamp extends Block {

    public static final String REGISTRY_NAME = "armor_cage_ramp";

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

    /** Footprint height in cells; the ramp is one cell wide and two cells deep. */
    public static final int HEIGHT = 2;

    private static final ThreadLocal<Boolean> DISMANTLING = ThreadLocal.withInitial(() -> false);
    /** Non-null empty selection box for the open upper cells; Block.rayTrace needs a real AABB. */
    private static final AxisAlignedBB EMPTY_SELECTION =
            new AxisAlignedBB(0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D);

    /**
     * Core-local cell offsets { lx, dy, lz }, core first. Negative Z is the front of the model
     * (the foot of the ramp); the core is the bottom-back cell next to the cage.
     */
    private static final int[][] CELL_OFFSETS = {
            {0, 0, 0},
            {0, 1, 0},
            {0, 0, -1},
            {0, 1, -1}
    };
    private static final int CELL_COUNT = CELL_OFFSETS.length;

    /**
     * Walking surface of the aligned ramp in core-local model coordinates: the top of the deck
     * and docking lip line passes through (z = 0.80, y = 1.141) with a slope of 0.4836 blocks per
     * block along +Z. The lip overhangs to z = 0.8313; the foot sits at z = -1.5.
     */
    private static final double WALK_TOP_Y = 1.141D;
    private static final double WALK_TOP_Z = 0.800D;
    private static final double WALK_SLOPE = 0.4836D;
    private static final double LIP_END_Z = 0.8313D;
    /** Half-width of the collision deck; the visual deck is 0.85 wide with rails to 0.89. */
    private static final double HALF_WIDTH = 0.44D;
    /** Top of the raised foot lip at the bottom of the ramp. */
    private static final double FOOT_LIP_TOP = 0.186D;

    private static final AxisAlignedBB[][][] CELL_BOXES = new AxisAlignedBB[CELL_COUNT][4][];
    private static final AxisAlignedBB[][] CELL_BOUNDS = new AxisAlignedBB[CELL_COUNT][4];

    static {
        List<List<AxisAlignedBB>> perCell = new ArrayList<>(CELL_COUNT);
        for (int i = 0; i < CELL_COUNT; i++) perCell.add(new ArrayList<>());
        double x0 = 0.5D - HALF_WIDTH;
        double x1 = 0.5D + HALF_WIDTH;

        // Front-bottom cell: local z -1.5..-0.5, stored at cell-local z 0..1. The first run is
        // the low foot plate, followed by the raised foot lip, then the sloped deck steps.
        double footTop = walkSurfaceY((-1.5D - 1.37D) * 0.5D);
        perCell.get(2).add(new AxisAlignedBB(x0, 0.0D, 0.0D, x1, footTop, 0.13D));
        perCell.get(2).add(new AxisAlignedBB(x0, 0.0D, 0.13D, x1, FOOT_LIP_TOP, 0.31D));
        perCell.get(2).add(new AxisAlignedBB(x0, 0.0D, 0.31D, x1,
                walkSurfaceY((-1.19D - 1.0D) * 0.5D), 0.50D));
        perCell.get(2).add(new AxisAlignedBB(x0, 0.0D, 0.50D, x1,
                walkSurfaceY((-1.0D - 0.75D) * 0.5D), 0.75D));
        perCell.get(2).add(new AxisAlignedBB(x0, 0.0D, 0.75D, x1,
                walkSurfaceY((-0.75D - 0.5D) * 0.5D), 1.0D));

        // Core bottom-back cell: local z -0.5..0.5, stored at cell-local z 0..1, plus the short
        // top lip overhang that reaches into the neighbouring cell (cell-local z 1.0..1.3313).
        for (int i = 0; i < 4; i++) {
            double z0 = -0.5D + i * 0.25D;
            double z1 = z0 + 0.25D;
            double top = walkSurfaceY((z0 + z1) * 0.5D);
            perCell.get(0).add(new AxisAlignedBB(x0, 0.0D, z0 + 0.5D, x1, top, z1 + 0.5D));
        }
        perCell.get(0).add(new AxisAlignedBB(x0, 0.0D, 1.0D, x1, 1.032D, 1.15D));
        perCell.get(0).add(new AxisAlignedBB(x0, 0.0D, 1.15D, x1, 1.105D, 1.30D));
        perCell.get(0).add(new AxisAlignedBB(x0, 0.0D, 1.30D, x1, WALK_TOP_Y, 0.5D + LIP_END_Z));

        for (int cell = 0; cell < CELL_COUNT; cell++) {
            AxisAlignedBB[] north = perCell.get(cell).toArray(new AxisAlignedBB[0]);
            AxisAlignedBB northBound = union(north);
            for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
                int fi = facing.getHorizontalIndex();
                AxisAlignedBB[] rotated = new AxisAlignedBB[north.length];
                for (int i = 0; i < north.length; i++) {
                    rotated[i] = rotateCellBox(north[i], facing);
                }
                CELL_BOXES[cell][fi] = rotated;
                CELL_BOUNDS[cell][fi] =
                        northBound == null ? null : rotateCellBox(northBound, facing);
            }
        }
    }

    public BlockArmorCageRamp() {
        super(Material.IRON);
        setRegistryName(NTMDoors.MODID, REGISTRY_NAME);
        setTranslationKey(NTMDoors.MODID + "." + REGISTRY_NAME);
        setCreativeTab(NTMDoors.TAB);
        setHardness(5.0F);
        setResistance(10.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
        setLightOpacity(0);
        setDefaultState(blockState.getBaseState()
                .withProperty(FACING, EnumFacing.NORTH)
                .withProperty(PART, Part.CORE));
    }

    /** Cell positions of a ramp whose core is at {@code corePos}, core first. */
    public static BlockPos[] allCells(BlockPos corePos, EnumFacing facing) {
        BlockPos[] cells = new BlockPos[CELL_COUNT];
        for (int i = 0; i < CELL_COUNT; i++) {
            int lx = CELL_OFFSETS[i][0];
            int dy = CELL_OFFSETS[i][1];
            int lz = CELL_OFFSETS[i][2];
            int dx = (int) Math.round(Facings.worldX(lx, lz, facing));
            int dz = (int) Math.round(Facings.worldZ(lx, lz, facing));
            cells[i] = corePos.add(dx, dy, dz);
        }
        return cells;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, PART);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.byHorizontalIndex(meta & 3);
        if (facing == null) facing = EnumFacing.NORTH;
        return getDefaultState().withProperty(FACING, facing)
                .withProperty(PART, (meta & 4) != 0 ? Part.DUMMY : Part.CORE);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
                | (state.getValue(PART) == Part.DUMMY ? 4 : 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing face = placer == null ? EnumFacing.NORTH
                : placer.getHorizontalFacing().getOpposite();
        return getDefaultState().withProperty(FACING, face).withProperty(PART, Part.CORE);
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

    /** Core cell saved by a dummy part, or the cell itself for a core. */
    @Nullable
    private BlockPos getCorePos(IBlockAccess world, BlockPos pos, IBlockState state) {
        if (state.getValue(PART) == Part.CORE) return pos;
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof TileEntityArmorCagePart)) return null;
        return ((TileEntityArmorCagePart) te).getCorePos();
    }

    /** Cell index of a local offset, or -1 when the offset is not part of the ramp. */
    private static int cellIndex(int lx, int dy, int lz) {
        if (lx != 0) return -1;
        if (dy == 0 && lz == 0) return 0;
        if (dy == 1 && lz == 0) return 1;
        if (dy == 0 && lz == -1) return 2;
        if (dy == 1 && lz == -1) return 3;
        return -1;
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
        int index = cellIndex(lx, dy, lz);
        if (index < 0) return false;
        int wx = (int) Math.round(Facings.worldX(lx, lz, facing));
        int wz = (int) Math.round(Facings.worldZ(lx, lz, facing));
        if (wx != dx || wz != dz) return false;
        if (index == 0) {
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

    /** Scans the three possible core offsets of a dummy cell without checking chunk loading. */
    @Nullable
    private BlockPos findCoreByScan(IBlockAccess world, BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        for (int i = 1; i < CELL_COUNT; i++) {
            int lx = CELL_OFFSETS[i][0];
            int dy = CELL_OFFSETS[i][1];
            int lz = CELL_OFFSETS[i][2];
            int wx = (int) Math.round(Facings.worldX(lx, lz, facing));
            int wz = (int) Math.round(Facings.worldZ(lx, lz, facing));
            BlockPos candidate = pos.add(-wx, -dy, -wz);
            if (isCoreFor(world, candidate, pos, state)) return candidate;
        }
        return null;
    }

    /** Breaking any cell removes the rest of the ramp; only the broken cell drops the item. */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && !DISMANTLING.get()) {
            BlockPos corePos = findOwningCore(world, pos, state);
            if (corePos != null) {
                // Do not read the core's block state here: during block removal the broken cell's
                // chunk state may already have been replaced by air. The broken cell's own state
                // still carries the shared facing.
                EnumFacing facing = state.getValue(FACING);
                DISMANTLING.set(true);
                try {
                    for (BlockPos cell : allCells(corePos, facing)) {
                        if (!cell.equals(pos) && world.getBlockState(cell).getBlock() == this) {
                            world.setBlockState(cell, Blocks.AIR.getDefaultState(), 2);
                        }
                    }
                } finally {
                    DISMANTLING.set(false);
                }
            }
        }
        super.breakBlock(world, pos, state);
    }

    /**
     * Defer cell validation to the next tick so WorldEdit-style pastes can place all four cells
     * before a neighbour notification on the first cell tears it down. A genuinely stray cell
     * still breaks one tick later.
     */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote || DISMANTLING.get()) return;
        world.scheduleUpdate(pos, this, 1);
    }

    /**
     * Validates the ramp once edits have settled and repairs a dummy cell's saved core link after
     * a copy/paste moved the structure. A missing or mismatched cell breaks as a stray.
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
        BlockPos[] cells = allCells(corePos, facing);
        for (int i = 0; i < cells.length; i++) {
            IBlockState cellState = worldIn.getBlockState(cells[i]);
            if (cellState.getBlock() != this) {
                worldIn.destroyBlock(pos, true);
                return;
            }
            Part expected = i == 0 ? Part.CORE : Part.DUMMY;
            if (cellState.getValue(PART) != expected || cellState.getValue(FACING) != facing) {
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
        int index = cellOffset(world, pos, state);
        if (index < 0) return null;
        return CELL_BOXES[index][state.getValue(FACING).getHorizontalIndex()];
    }

    @Nullable
    private AxisAlignedBB boundFor(IBlockAccess world, @Nullable BlockPos pos, IBlockState state) {
        if (world == null || pos == null) return null;
        int index = cellOffset(world, pos, state);
        if (index < 0) return null;
        return CELL_BOUNDS[index][state.getValue(FACING).getHorizontalIndex()];
    }

    /** Cell index from the core, or -1 when the cell does not belong to a valid ramp. */
    private int cellOffset(IBlockAccess world, BlockPos pos, IBlockState state) {
        if (state.getValue(PART) == Part.CORE) return 0;
        BlockPos corePos = getCorePos(world, pos, state);
        if (!isCoreFor(world, corePos, pos, state)) corePos = findCoreByScan(world, pos, state);
        if (corePos == null) return -1;
        EnumFacing facing = state.getValue(FACING);
        int dx = pos.getX() - corePos.getX();
        int dy = pos.getY() - corePos.getY();
        int dz = pos.getZ() - corePos.getZ();
        int lx = (int) Math.round(Facings.worldX(dx, dz, Facings.inverse(facing)));
        int lz = (int) Math.round(Facings.worldZ(dx, dz, Facings.inverse(facing)));
        return cellIndex(lx, dy, lz);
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

    private static double walkSurfaceY(double zLocal) {
        return WALK_TOP_Y - WALK_SLOPE * (WALK_TOP_Z - zLocal);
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
}
