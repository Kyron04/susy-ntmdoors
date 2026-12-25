// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.tile.TileEntityRazorWire;
import com.ntmdoors.util.Facings;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * Static fence-top razor wire block. The wire is passable: it has no collision box, living
 * entities inside it are caught like cobweb (25% horizontal speed, damped jumping), and touching
 * it deals the server-side {@link net.minecraft.block.BlockCactus} hit raised to 5.0 damage
 * (2.5 hearts). Its selection outline matches vanilla cactus; it has none of the cactus block's
 * growth, placement-support or neighbour-break rules.
 */
public class BlockRazorWire extends Block {

    public static final PropertyDirection FACING = Facings.horizontalProperty();

    /** Vanilla cactus selection outline: inset one pixel on the sides, full cell height. */
    private static final AxisAlignedBB CACTUS_AABB =
            new AxisAlignedBB(0.0625D, 0.0D, 0.0625D, 0.9375D, 1.0D, 0.9375D);
    /** 2.5 hearts in Minecraft health units (1 heart = 2 health). */
    private static final float TOUCH_DAMAGE = 5.0F;

    public BlockRazorWire() {
        super(Material.IRON);
        setRegistryName(NTMDoors.MODID, "razor_wire");
        setTranslationKey(NTMDoors.MODID + ".razor_wire");
        setCreativeTab(NTMDoors.TAB);
        setHardness(1.0F);
        setResistance(5.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
        setLightOpacity(0);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.byHorizontalIndex(meta & 3);
        if (facing == null) facing = EnumFacing.NORTH;
        return getDefaultState().withProperty(FACING, facing);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing face = placer == null ? EnumFacing.NORTH
                : placer.getHorizontalFacing().getOpposite();
        return getDefaultState().withProperty(FACING, face);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileEntityRazorWire();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return CACTUS_AABB;
    }

    /** Pass-through wire: no collision box, so entities can walk straight into the coil. */
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess worldIn, BlockPos pos) {
        return NULL_AABB;
    }

    /**
     * Cobweb-style catch for living entities (the 1.12.2 equivalent of Industrial Renewal's
     * stuck-in-block slowdown) plus the server-side cactus touch hit at 5.0 damage.
     */
    @Override
    public void onEntityCollision(World worldIn, BlockPos pos, IBlockState state, Entity entityIn) {
        if (entityIn instanceof EntityLivingBase) {
            entityIn.setInWeb();
        }
        if (!worldIn.isRemote) {
            entityIn.attackEntityFrom(DamageSource.CACTUS, TOUCH_DAMAGE);
        }
    }

    /**
     * Horizontal side this block's outgoing wire end leaves through. The NORTH-authored runtime
     * model leaves through local -X, which each facing turns one quarter turn.
     */
    public static EnumFacing outgoing(EnumFacing facing) {
        switch (facing) {
            case EAST: return EnumFacing.NORTH;
            case SOUTH: return EnumFacing.EAST;
            case WEST: return EnumFacing.SOUTH;
            default: return EnumFacing.WEST;
        }
    }

    /**
     * True when a same-facing Razor Wire sits on the outgoing side, so this block's wire runs
     * straight into it and the renderer omits the now-interior outgoing Y frame.
     */
    public static boolean hasNextWire(World world, BlockPos pos, EnumFacing facing) {
        BlockPos next = pos.offset(outgoing(facing));
        if (!world.isBlockLoaded(next)) return false;
        IBlockState state = world.getBlockState(next);
        return state.getBlock() instanceof BlockRazorWire && state.getValue(FACING) == facing;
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
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.INVISIBLE;
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }

    @Override
    public boolean rotateBlock(World world, BlockPos pos, EnumFacing axis) {
        return false;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        return new ItemStack(this);
    }
}
