// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.tile.TileEntityChainLinkFence;
import com.ntmdoors.tile.TileEntityChainLinkFencePart;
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
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/**
 * Static tall chain-link fence piece: a 3-by-3 panel (three blocks across, three blocks tall), a
 * single-cell three-block-tall inner corner, outer corner, T junction or four-way junction, or a
 * 3-tall by 1-wide straight/beam column panel.
 *
 * <p>Each piece uses one CORE cell and DUMMY cells. The CORE is the lower-left cell of a panel or
 * the bottom cell of a corner or junction; it owns the render-anchor
 * {@link TileEntityChainLinkFence} and the static OBJ is drawn from there. Every other cell is a
 * DUMMY with a {@link TileEntityChainLinkFencePart} remembering the core position. The blockstate
 * stores only the four-way FACING and the CORE/DUMMY part, keeping every state inside the four
 * metadata bits. There is no connectivity, redstone or door logic.</p>
 *
 * <p>Collision and selection use the same thin per-cell boxes as the matching 1 by 2 pieces: a
 * full-width thin panel for straight and beam panels, the inner L arms / outer edge rims for
 * corners, or the arm runs for junctions, rotated by FACING. For FACING=north the T junction
 * joins the west, east and north face centres (stem toward the facing) and the four-way junction
 * joins all four face centres.</p>
 */
public class BlockChainLinkFence3x3 extends Block {

    /** Core render-anchor cell or a dummy partner cell. */
    public enum Part implements IStringSerializable {
        CORE,
        DUMMY;

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    /** Footprint family: 9-cell panel, single-cell corner or junction column, or 3-cell narrow column. */
    public enum Shape {
        PANEL,
        CORNER,
        JUNCTION,
        COLUMN
    }

    /** The ten 3-tall fence shapes, each with its own NORTH-authored runtime OBJ. */
    public enum Kind {
        STRAIGHT("chain_link_fence_3x3", "models/doors/chain_link_fence_3x3.obj", Shape.PANEL),
        LEFT_BEAM("chain_link_fence_3x3_left_beam",
                "models/doors/chain_link_fence_3x3_left_beam.obj", Shape.PANEL),
        RIGHT_BEAM("chain_link_fence_3x3_right_beam",
                "models/doors/chain_link_fence_3x3_right_beam.obj", Shape.PANEL),
        INNER_CORNER("chain_link_fence_3x3_inner_corner",
                "models/doors/chain_link_fence_3x3_inner_corner.obj", Shape.CORNER),
        OUTER_CORNER("chain_link_fence_3x3_outer_corner",
                "models/doors/chain_link_fence_3x3_outer_corner.obj", Shape.CORNER),
        THREE_BY_ONE_STRAIGHT("chain_link_fence_3x1",
                "models/doors/chain_link_fence_3x1.obj", Shape.COLUMN),
        THREE_BY_ONE_LEFT_BEAM("chain_link_fence_3x1_left_beam",
                "models/doors/chain_link_fence_3x1_left_beam.obj", Shape.COLUMN),
        THREE_BY_ONE_RIGHT_BEAM("chain_link_fence_3x1_right_beam",
                "models/doors/chain_link_fence_3x1_right_beam.obj", Shape.COLUMN),
        T_JUNCTION("chain_link_fence_3x3_t_junction",
                "models/doors/chain_link_fence_3x3_t_junction.obj", Shape.JUNCTION),
        FOUR_WAY_JUNCTION("chain_link_fence_3x3_four_way_junction",
                "models/doors/chain_link_fence_3x3_four_way_junction.obj", Shape.JUNCTION);

        public final String id;
        public final ResourceLocation model;
        private final Shape shape;

        Kind(String id, String modelPath, Shape shape) {
            this.id = id;
            this.model = new ResourceLocation(NTMDoors.MODID, modelPath);
            this.shape = shape;
        }

        /** True for every single-cell footprint: corners, junctions and 3-tall narrow columns. */
        public boolean isStacked() {
            return shape != Shape.PANEL;
        }

        public boolean isPanel() {
            return shape == Shape.PANEL;
        }
    }

    public static final PropertyDirection FACING = Facings.horizontalProperty();
    public static final PropertyEnum<Part> PART = PropertyEnum.create("part", Part.class);

    private static final ThreadLocal<Boolean> DISMANTLING = ThreadLocal.withInitial(() -> false);
    /** One pixel in blocks: frame/tension-bar/wall thickness. */
    private static final double PX = 1.0D / 16.0D;

    private static final AxisAlignedBB[] STRAIGHT_BOXES = {
            new AxisAlignedBB(-0.5D, 0.0D, -0.5D * PX, 0.5D, 1.0D, 0.5D * PX)
    };
    // Inner corner: bend at the block centre, arms to the WEST and NORTH face centres.
    private static final AxisAlignedBB[] INNER_BOXES = {
            new AxisAlignedBB(-0.5D, 0.0D, -0.5D * PX, 0.5D * PX, 1.0D, 0.5D * PX),
            new AxisAlignedBB(-0.5D * PX, 0.0D, -0.5D, 0.5D * PX, 1.0D, 0.5D * PX)
    };
    // Outer corner: bend wraps the NORTH-WEST block corner along the west and north edges.
    private static final AxisAlignedBB[] OUTER_BOXES = {
            new AxisAlignedBB(-0.5D, 0.0D, -0.5D, -0.5D + PX, 1.0D, 0.5D * PX),
            new AxisAlignedBB(-0.5D, 0.0D, -0.5D, 0.5D * PX, 1.0D, -0.5D + PX)
    };
    // T junction: full west-east run plus the north stem toward the facing direction.
    private static final AxisAlignedBB[] T_BOXES = {
            new AxisAlignedBB(-0.5D, 0.0D, -0.5D * PX, 0.5D, 1.0D, 0.5D * PX),
            new AxisAlignedBB(-0.5D * PX, 0.0D, -0.5D, 0.5D * PX, 1.0D, 0.5D * PX)
    };
    // Four-way junction: crossing west-east and north-south runs through the cell centre.
    private static final AxisAlignedBB[] FOUR_WAY_BOXES = {
            new AxisAlignedBB(-0.5D, 0.0D, -0.5D * PX, 0.5D, 1.0D, 0.5D * PX),
            new AxisAlignedBB(-0.5D * PX, 0.0D, -0.5D, 0.5D * PX, 1.0D, 0.5D)
    };

    private final Kind kind;
    /** Block-local collision/selection boxes indexed by facing horizontal index. */
    private final AxisAlignedBB[][] boxesByFacing = new AxisAlignedBB[4][];
    /** Union outline box per facing, block-local. */
    private final AxisAlignedBB[] boundsByFacing = new AxisAlignedBB[4];

    public BlockChainLinkFence3x3(String name, Kind kind) {
        super(Material.IRON);
        this.kind = kind;
        setRegistryName(NTMDoors.MODID, name);
        setTranslationKey(NTMDoors.MODID + "." + name);
        setCreativeTab(NTMDoors.TAB);
        setHardness(5.0F);
        setResistance(10.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
        setLightOpacity(0);
        setDefaultState(blockState.getBaseState()
                .withProperty(FACING, EnumFacing.NORTH)
                .withProperty(PART, Part.CORE));

        AxisAlignedBB[] base = kind == Kind.INNER_CORNER ? INNER_BOXES
                : kind == Kind.OUTER_CORNER ? OUTER_BOXES
                : kind == Kind.T_JUNCTION ? T_BOXES
                : kind == Kind.FOUR_WAY_JUNCTION ? FOUR_WAY_BOXES : STRAIGHT_BOXES;
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            int index = facing.getHorizontalIndex();
            AxisAlignedBB[] rotated = new AxisAlignedBB[base.length];
            double minX = Double.POSITIVE_INFINITY;
            double minZ = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY;
            double maxZ = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < base.length; i++) {
                AxisAlignedBB r = Facings.rotate(base[i], facing);
                AxisAlignedBB local = new AxisAlignedBB(
                        r.minX + 0.5D, 0.0D, r.minZ + 0.5D,
                        r.maxX + 0.5D, 1.0D, r.maxZ + 0.5D);
                rotated[i] = local;
                minX = Math.min(minX, local.minX);
                minZ = Math.min(minZ, local.minZ);
                maxX = Math.max(maxX, local.maxX);
                maxZ = Math.max(maxZ, local.maxZ);
            }
            boxesByFacing[index] = rotated;
            boundsByFacing[index] = new AxisAlignedBB(minX, 0.0D, minZ, maxX, 1.0D, maxZ);
        }
    }

    public Kind kind() {
        return kind;
    }

    /** Cell positions of a piece whose core is at {@code corePos}, core first. */
    public static BlockPos[] allCells(BlockPos corePos, EnumFacing facing, Kind kind) {
        if (kind.isStacked()) {
            return new BlockPos[] {corePos, corePos.up(), corePos.up(2)};
        }
        BlockPos[] cells = new BlockPos[9];
        int index = 0;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int dx = (int) Math.round(Facings.worldX(-col, 0.0D, facing));
                int dz = (int) Math.round(Facings.worldZ(-col, 0.0D, facing));
                cells[index++] = corePos.add(dx, row, dz);
            }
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
                ? new TileEntityChainLinkFence() : new TileEntityChainLinkFencePart();
    }

    /** Core cell saved by a dummy part, or the cell itself for a core. */
    @Nullable
    public BlockPos getCorePos(IBlockAccess world, BlockPos pos, IBlockState state) {
        if (state.getValue(PART) == Part.CORE) return pos;
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof TileEntityChainLinkFencePart)) return null;
        return ((TileEntityChainLinkFencePart) te).getCorePos();
    }

    /** True when {@code corePos} is this piece's core and claims {@code cellPos}. */
    private boolean isCoreFor(World world, @Nullable BlockPos corePos, BlockPos cellPos,
                              IBlockState cellState) {
        if (corePos == null || !world.isBlockLoaded(corePos)) return false;
        IBlockState coreState = world.getBlockState(corePos);
        if (coreState.getBlock() != this || coreState.getValue(PART) != Part.CORE) return false;
        EnumFacing facing = coreState.getValue(FACING);
        if (facing != cellState.getValue(FACING)) return false;
        for (BlockPos cell : allCells(corePos, facing, kind)) {
            if (cell.equals(cellPos)) return true;
        }
        return false;
    }

    /**
     * Finds the core by checking the possible offsets of a cell from its core. Used when a dummy's
     * saved core link is missing or when block removal has already detached its tile entity.
     */
    @Nullable
    private BlockPos findCoreByScan(World world, BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        if (kind.isStacked()) {
            for (int up = 0; up <= 2; up++) {
                BlockPos candidate = pos.down(up);
                if (isCoreFor(world, candidate, pos, state)) return candidate;
            }
            return null;
        }
        for (int up = 0; up <= 2; up++) {
            for (int left = 0; left <= 2; left++) {
                int dx = (int) Math.round(Facings.worldX(left, 0.0D, facing));
                int dz = (int) Math.round(Facings.worldZ(left, 0.0D, facing));
                BlockPos candidate = pos.add(dx, -up, dz);
                if (isCoreFor(world, candidate, pos, state)) return candidate;
            }
        }
        return null;
    }

    @Nullable
    private BlockPos findOwningCore(World world, BlockPos pos, IBlockState state) {
        if (state.getValue(PART) == Part.CORE) return pos;
        BlockPos corePos = getCorePos(world, pos, state);
        if (isCoreFor(world, corePos, pos, state)) return corePos;
        return findCoreByScan(world, pos, state);
    }

    /** Breaking any cell removes the rest of the piece; only the broken cell drops the item. */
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
                    for (BlockPos cell : allCells(corePos, facing, kind)) {
                        if (!cell.equals(pos) && world.getBlockState(cell).getBlock() == this) {
                            // Notify neighbours so signs mounted on partner cells drop with them.
                            world.setBlockState(cell, Blocks.AIR.getDefaultState(), 3);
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
     * Defer cell validation to the next tick. WorldEdit-style pastes place the cells one after
     * another with neighbour notifications enabled; destroying immediately here would remove a
     * cell before the rest of the piece is pasted. A genuinely stray cell still breaks one tick
     * later.
     */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) return;
        world.scheduleUpdate(pos, this, 1);
    }

    /**
     * Validates the whole piece once edits have settled and repairs a dummy cell's saved core link
     * after a copy/paste moved the structure. A missing or mismatched cell breaks as a stray.
     */
    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand) {
        if (worldIn.isRemote) return;
        BlockPos corePos = findOwningCore(worldIn, pos, state);
        if (corePos == null) {
            worldIn.destroyBlock(pos, true);
            return;
        }
        EnumFacing facing = state.getValue(FACING);
        for (BlockPos cell : allCells(corePos, facing, kind)) {
            IBlockState cellState = worldIn.getBlockState(cell);
            Part expected = cell.equals(corePos) ? Part.CORE : Part.DUMMY;
            if (cellState.getBlock() != this || cellState.getValue(FACING) != facing
                    || cellState.getValue(PART) != expected) {
                worldIn.destroyBlock(pos, true);
                return;
            }
        }
        if (state.getValue(PART) == Part.DUMMY) {
            TileEntity te = worldIn.getTileEntity(pos);
            if (te instanceof TileEntityChainLinkFencePart) {
                TileEntityChainLinkFencePart part = (TileEntityChainLinkFencePart) te;
                if (!corePos.equals(part.getCorePos())) part.setCorePos(corePos);
            }
        }
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return boundsByFacing[state.getValue(FACING).getHorizontalIndex()];
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess worldIn, BlockPos pos) {
        return boundsByFacing[state.getValue(FACING).getHorizontalIndex()];
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World worldIn, BlockPos pos,
                                      AxisAlignedBB entityBox, List<AxisAlignedBB> collidingBoxes,
                                      @Nullable Entity entityIn, boolean isActualState) {
        for (AxisAlignedBB box : boxesByFacing[state.getValue(FACING).getHorizontalIndex()]) {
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
}
