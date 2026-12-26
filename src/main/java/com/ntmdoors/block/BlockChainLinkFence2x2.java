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
 * Static 2x2 chain-link fence panel: two blocks across, two blocks tall and one pixel thick.
 *
 * <p>Each panel occupies four cells. The lower-left cell when viewed from the front anchors the
 * render tile entity; the other three cells have none. The static OBJ is centred on the seam
 * between the two columns with its bottom at the lower row, and drawn from the anchor with a
 * half-block local-X offset, rotated by the four horizontal FACING values. There is no
 * connectivity, redstone or door logic.</p>
 *
 * <p>Each cell contributes the same thin full-cell collision box as a straight Chain Link Fence,
 * rotated by FACING.</p>
 */
public class BlockChainLinkFence2x2 extends Block {

    /** The four cells of a 2x2 panel. */
    public enum Cell implements IStringSerializable {
        LOWER_LEFT,
        LOWER_RIGHT,
        UPPER_LEFT,
        UPPER_RIGHT;

        public boolean isRight() {
            return this == LOWER_RIGHT || this == UPPER_RIGHT;
        }

        public boolean isUpper() {
            return this == UPPER_LEFT || this == UPPER_RIGHT;
        }

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    /** The three 2x2 fence shapes, each with its own NORTH-authored runtime OBJ. */
    public enum Kind {
        STRAIGHT("chain_link_fence_2x2", "models/doors/chain_link_fence_2x2.obj"),
        LEFT_BEAM("chain_link_fence_2x2_left_beam",
                "models/doors/chain_link_fence_2x2_left_beam.obj"),
        RIGHT_BEAM("chain_link_fence_2x2_right_beam",
                "models/doors/chain_link_fence_2x2_right_beam.obj");

        public final String id;
        public final ResourceLocation model;

        Kind(String id, String modelPath) {
            this.id = id;
            this.model = new ResourceLocation(NTMDoors.MODID, modelPath);
        }
    }

    public static final PropertyDirection FACING = Facings.horizontalProperty();
    public static final PropertyEnum<Cell> CELL = PropertyEnum.create("cell", Cell.class);

    private static final ThreadLocal<Boolean> DISMANTLING = ThreadLocal.withInitial(() -> false);
    /** One pixel in blocks: frame/tension-bar/wall thickness. */
    private static final double PX = 1.0D / 16.0D;

    // Each cell is one block wide and one pixel thick around its centre (y 0..1).
    private static final AxisAlignedBB[] STRAIGHT_BOXES = {
            new AxisAlignedBB(-0.5D, 0.0D, -0.5D * PX, 0.5D, 1.0D, 0.5D * PX)
    };

    private final Kind kind;
    /** Block-local collision/selection boxes indexed by facing horizontal index. */
    private final AxisAlignedBB[][] boxesByFacing = new AxisAlignedBB[4][];
    /** Union outline box per facing, block-local. */
    private final AxisAlignedBB[] boundsByFacing = new AxisAlignedBB[4];

    public BlockChainLinkFence2x2(String name, Kind kind) {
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
                .withProperty(CELL, Cell.LOWER_LEFT));

        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            int index = facing.getHorizontalIndex();
            AxisAlignedBB[] rotated = new AxisAlignedBB[STRAIGHT_BOXES.length];
            double minX = Double.POSITIVE_INFINITY;
            double minZ = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY;
            double maxZ = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < STRAIGHT_BOXES.length; i++) {
                AxisAlignedBB r = Facings.rotate(STRAIGHT_BOXES[i], facing);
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

    /** Lower-left anchor cell of the 2x2 panel containing {@code pos} in {@code state}. */
    public static BlockPos anchorPos(BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        Cell cell = state.getValue(CELL);
        BlockPos anchor = pos;
        if (cell.isRight()) {
            anchor = BlockChainLinkFenceWide.partnerPos(anchor, facing,
                    BlockChainLinkFenceWide.Side.RIGHT);
        }
        if (cell.isUpper()) {
            anchor = anchor.down();
        }
        return anchor;
    }

    /** The four cell positions of the 2x2 panel containing {@code pos}, anchor first. */
    public static BlockPos[] allCells(BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        BlockPos anchor = anchorPos(pos, state);
        BlockPos lowerRight = BlockChainLinkFenceWide.partnerPos(anchor, facing,
                BlockChainLinkFenceWide.Side.LEFT);
        return new BlockPos[] {anchor, lowerRight, anchor.up(), lowerRight.up()};
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, CELL);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.byHorizontalIndex(meta & 3);
        if (facing == null) facing = EnumFacing.NORTH;
        return getDefaultState().withProperty(FACING, facing)
                .withProperty(CELL, Cell.values()[(meta >> 2) & 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
                | (state.getValue(CELL).ordinal() << 2);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing face = placer == null ? EnumFacing.NORTH
                : placer.getHorizontalFacing().getOpposite();
        return getDefaultState().withProperty(FACING, face).withProperty(CELL, Cell.LOWER_LEFT);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return state.getValue(CELL) == Cell.LOWER_LEFT;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return state.getValue(CELL) == Cell.LOWER_LEFT ? new TileEntityChainLinkFence() : null;
    }

    /** Breaking any cell removes the other three without dropping extra items. */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && !DISMANTLING.get()) {
            DISMANTLING.set(true);
            try {
                for (BlockPos other : allCells(pos, state)) {
                    if (!other.equals(pos) && world.getBlockState(other).getBlock() == this) {
                        // Notify neighbours so signs mounted on partner cells drop with them.
                        world.setBlockState(other, Blocks.AIR.getDefaultState(), 3);
                    }
                }
            } finally {
                DISMANTLING.set(false);
            }
        }
        super.breakBlock(world, pos, state);
    }

    /**
     * Defer cell validation to the next tick. WorldEdit-style pastes place the four cells one
     * after another with neighbour notifications enabled; destroying immediately here would remove
     * a cell before the rest of the panel is pasted. A genuinely stray cell still breaks one tick
     * later.
     */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) return;
        world.scheduleUpdate(pos, this, 1);
    }

    /** Any cell without the other three matching cells breaks so a stray piece cannot remain. */
    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand) {
        if (worldIn.isRemote) return;
        EnumFacing facing = state.getValue(FACING);
        BlockPos[] cells = allCells(pos, state);
        Cell[] expected = Cell.values();
        for (int i = 0; i < cells.length; i++) {
            IBlockState cellState = worldIn.getBlockState(cells[i]);
            if (cellState.getBlock() != this || cellState.getValue(FACING) != facing
                    || cellState.getValue(CELL) != expected[i]) {
                worldIn.destroyBlock(pos, true);
                return;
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
