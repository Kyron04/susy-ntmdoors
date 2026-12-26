// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.tile.TileEntityChainLinkFence;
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
 * Static 1x2 chain-link fence piece: straight panel, inner corner, outer corner, a T junction,
 * a four-way junction, or a straight 1x2 panel with a diagonal left/right beam.
 *
 * <p>Each piece is one block wide, two blocks tall and one pixel thick, placed as a lower/upper
 * column like a vanilla door. The lower cell owns the render-anchor tile entity; the static OBJ
 * is drawn from there as one two-block-tall model. There is no connectivity, redstone or door
 * logic: the four horizontal facing values simply rotate the authored NORTH-facing model.</p>
 *
 * <p>Collision and selection match the thin panel arms in each cell, rotated by FACING. The
 * lower and upper cells each contribute their own one-block-tall boxes. For FACING=north the T
 * junction joins the west, east and north face centres (stem toward the facing) and the
 * four-way junction joins all four face centres.</p>
 */
public class BlockChainLinkFence extends Block {

    public enum Half implements IStringSerializable {
        LOWER,
        UPPER;

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    /** The seven static fence shapes, each with its own NORTH-authored runtime OBJ. */
    public enum Kind {
        STRAIGHT("chain_link_fence", "models/doors/chain_link_fence.obj"),
        INNER_CORNER("chain_link_fence_inner_corner", "models/doors/chain_link_fence_inner_corner.obj"),
        OUTER_CORNER("chain_link_fence_outer_corner", "models/doors/chain_link_fence_outer_corner.obj"),
        LEFT_BEAM("chain_link_fence_1_by_2_left_beam", "models/doors/chain_link_fence_1_by_2_left_beam.obj"),
        RIGHT_BEAM("chain_link_fence_1_by_2_right_beam", "models/doors/chain_link_fence_1_by_2_right_beam.obj"),
        T_JUNCTION("chain_link_fence_t_junction", "models/doors/chain_link_fence_t_junction.obj"),
        FOUR_WAY_JUNCTION("chain_link_fence_four_way_junction",
                "models/doors/chain_link_fence_four_way_junction.obj");

        public final String id;
        public final ResourceLocation model;

        Kind(String id, String modelPath) {
            this.id = id;
            this.model = new ResourceLocation(NTMDoors.MODID, modelPath);
        }

        /** Straight 1x2 panel variants share the same full-width thin panel footprint. */
        public boolean isStraight() {
            return this == STRAIGHT || this == LEFT_BEAM || this == RIGHT_BEAM;
        }
    }

    public static final PropertyDirection FACING = Facings.horizontalProperty();
    public static final PropertyEnum<Half> HALF = PropertyEnum.create("half", Half.class);

    private static final ThreadLocal<Boolean> DISMANTLING = ThreadLocal.withInitial(() -> false);
    /** One pixel in blocks: frame/tension-bar/wall thickness. */
    private static final double PX = 1.0D / 16.0D;

    // Per-cell model-space boxes around the cell centre (x/z -0.5..0.5, y 0..1).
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

    public BlockChainLinkFence(String name, Kind kind) {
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
                .withProperty(HALF, Half.LOWER));

        AxisAlignedBB[] base = kind.isStraight() ? STRAIGHT_BOXES
                : kind == Kind.INNER_CORNER ? INNER_BOXES
                : kind == Kind.OUTER_CORNER ? OUTER_BOXES
                : kind == Kind.T_JUNCTION ? T_BOXES : FOUR_WAY_BOXES;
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

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, HALF);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.byHorizontalIndex(meta & 3);
        if (facing == null) facing = EnumFacing.NORTH;
        return getDefaultState().withProperty(FACING, facing)
                .withProperty(HALF, (meta & 4) != 0 ? Half.UPPER : Half.LOWER);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
                | (state.getValue(HALF) == Half.UPPER ? 4 : 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing face = placer == null ? EnumFacing.NORTH
                : placer.getHorizontalFacing().getOpposite();
        return getDefaultState().withProperty(FACING, face).withProperty(HALF, Half.LOWER);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return state.getValue(HALF) == Half.LOWER;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return state.getValue(HALF) == Half.LOWER ? new TileEntityChainLinkFence() : null;
    }

    /** Breaking either cell removes the other without dropping a second item. */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && !DISMANTLING.get()) {
            BlockPos other = state.getValue(HALF) == Half.LOWER ? pos.up() : pos.down();
            if (world.getBlockState(other).getBlock() == this) {
                DISMANTLING.set(true);
                try {
                    // Notify neighbours so signs mounted on the partner cell drop with it.
                    world.setBlockState(other, Blocks.AIR.getDefaultState(), 3);
                } finally {
                    DISMANTLING.set(false);
                }
            }
        }
        super.breakBlock(world, pos, state);
    }

    /**
     * Defer partner validation to the next tick. WorldEdit-style pastes place the two cells one
     * after another with neighbour notifications enabled; destroying immediately here would remove
     * a half before its partner is pasted. A genuinely stray cell still breaks one tick later.
     */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (world.isRemote) return;
        world.scheduleUpdate(pos, this, 1);
    }

    /** A half without a matching partner breaks so a stray cell cannot remain on its own. */
    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand) {
        if (worldIn.isRemote) return;
        BlockPos other = state.getValue(HALF) == Half.LOWER ? pos.up() : pos.down();
        IBlockState otherState = worldIn.getBlockState(other);
        boolean valid = otherState.getBlock() == this
                && otherState.getValue(HALF) != state.getValue(HALF)
                && otherState.getValue(FACING) == state.getValue(FACING);
        if (!valid) worldIn.destroyBlock(pos, true);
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
