// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.item.ItemSafetySign;
import com.ntmdoors.network.MessageSafetySignOpen;
import com.ntmdoors.network.ModNetwork;
import com.ntmdoors.sign.SafetySignLayout;
import com.ntmdoors.sign.SafetySignTemplate;
import com.ntmdoors.tile.TileEntitySafetySign;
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
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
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
 * Wall-mounted ISO/ANSI-style safety sign. One block id holds all fifteen templates (seven
 * signal-word signs, seven headerless colour signs and the two-line room plaque) through the
 * {@link #TEMPLATE} property. The
 * horizontal facing is persisted in metadata (two bits) while the
 * template is stored on {@link TileEntitySafetySign} and applied by {@link #getActualState}, so
 * every template survives chunk save/load without consuming extra metadata bits.
 *
 * <p>The sign is a single flat printed face with no separate frame mesh, mounted 0.0005 block off
 * the wall so it sits effectively flush. It can also mount wall-style on any static chain-link
 * fence cell: the sign block stays in the adjacent air cell, metadata bit 2 marks the fence mount
 * and the plate slides back by the fence piece's per-cell inset so it sits flush on the panel, arm
 * or rim. Anyone can right-click to edit the body text. Breaking the sign, or losing its supporting
 * wall or fence, destroys the text and drops one blank sign of the same template.</p>
 */
public class BlockSafetySign extends Block {

    /** Attachment style: a solid wall behind the sign, or a static chain-link fence panel. */
    public enum Mount implements IStringSerializable {
        WALL,
        FENCE;

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    public static final PropertyDirection FACING = Facings.horizontalProperty();
    public static final PropertyEnum<SafetySignTemplate> TEMPLATE =
            PropertyEnum.create("template", SafetySignTemplate.class);
    public static final PropertyEnum<Mount> MOUNT = PropertyEnum.create("mount", Mount.class);

    /** Ultra-thin flat face in cell-centred model space, NORTH-authored, flush against the wall. */
    private static final AxisAlignedBB LOCAL_BOX = new AxisAlignedBB(
            -SafetySignLayout.PANEL_WIDTH * 0.5F, SafetySignLayout.PLATE_BOTTOM,
            SafetySignLayout.FACE_Z,
            SafetySignLayout.PANEL_WIDTH * 0.5F, SafetySignLayout.PLATE_TOP,
            SafetySignLayout.WALL_Z);

    /** World-space collision and selection box indexed by horizontal facing index. */
    private final AxisAlignedBB[] boxes = new AxisAlignedBB[4];

    public BlockSafetySign() {
        super(Material.IRON);
        setRegistryName(NTMDoors.MODID, "safety_sign");
        setTranslationKey(NTMDoors.MODID + ".safety_sign");
        setCreativeTab(NTMDoors.TAB);
        setHardness(1.5F);
        setResistance(6.0F);
        setSoundType(SoundType.METAL);
        // No harvest-tool requirement: any break destroys the text and drops the blank template.
        // A thin wall plate must not block light or cull neighbouring faces.
        setLightOpacity(0);
        setDefaultState(blockState.getBaseState()
                .withProperty(FACING, EnumFacing.NORTH)
                .withProperty(TEMPLATE, SafetySignTemplate.WARNING)
                .withProperty(MOUNT, Mount.WALL));
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            boxes[facing.getHorizontalIndex()] =
                    Facings.rotate(LOCAL_BOX, facing).offset(0.5D, 0.0D, 0.5D);
        }
    }

    /**
     * Block-local collision/selection box. Wall-mounted signs sit at the cell boundary against
     * their support block; fence-mounted signs slide back toward the fence by the fence piece's
     * per-cell mount inset so the plate sits flush on the panel, arm or rim.
     */
    private AxisAlignedBB stateBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        EnumFacing facing = state.getValue(FACING);
        AxisAlignedBB box = boxes[facing.getHorizontalIndex()];
        if (state.getValue(MOUNT) != Mount.FENCE || world == null || pos == null) {
            return box;
        }
        BlockPos supportPos = pos.offset(facing.getOpposite());
        double inset = ChainLinkFenceSupport.mountInset(world, supportPos,
                world.getBlockState(supportPos), facing);
        if (inset == 0D) return box;
        EnumFacing towardFence = facing.getOpposite();
        return box.offset(towardFence.getXOffset() * inset, 0D,
                towardFence.getZOffset() * inset);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, TEMPLATE, MOUNT);
    }

    /**
     * Only the facing and mount style are persisted in metadata (bits 0-1 and bit 2); the
     * template is restored from the tile entity.
     */
    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.byHorizontalIndex(meta & 3);
        if (facing == null) facing = EnumFacing.NORTH;
        Mount mount = (meta & 4) != 0 ? Mount.FENCE : Mount.WALL;
        return getDefaultState()
                .withProperty(FACING, facing)
                .withProperty(TEMPLATE, SafetySignTemplate.WARNING)
                .withProperty(MOUNT, mount);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
                | (state.getValue(MOUNT) == Mount.FENCE ? 4 : 0);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntitySafetySign) {
            return state.withProperty(TEMPLATE, ((TileEntitySafetySign) te).getTemplate());
        }
        return state;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing face;
        if (facing != null && facing.getAxis().isHorizontal()) {
            face = facing;
        } else {
            face = placer == null ? EnumFacing.NORTH
                    : placer.getHorizontalFacing().getOpposite();
        }
        boolean fence = ChainLinkFenceSupport.isChainLinkFence(
                world.getBlockState(pos.offset(face.getOpposite())));
        return getDefaultState()
                .withProperty(FACING, face)
                .withProperty(TEMPLATE, SafetySignTemplate.byMeta(meta))
                .withProperty(MOUNT, fence ? Mount.FENCE : Mount.WALL);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileEntitySafetySign(state.getValue(TEMPLATE));
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return stateBox(state, source, pos);
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess worldIn,
                                                 BlockPos pos) {
        return stateBox(state, worldIn, pos);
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

    /** Opens the editor for any player; there is no owner or lock check. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing side,
                                    float hitX, float hitY, float hitZ) {
        if (player.isSpectator()) return false;
        if (world.isRemote) return true;
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof TileEntitySafetySign)) return false;
        if (player instanceof EntityPlayerMP) {
            TileEntitySafetySign sign = (TileEntitySafetySign) te;
            ModNetwork.INSTANCE.sendTo(
                    new MessageSafetySignOpen(pos, sign.getTemplate(), sign.getLines(),
                            sign.getTextScale(), sign.getSkinIndex()),
                    (EntityPlayerMP) player);
        }
        return true;
    }

    /** A sign pops off when its wall or static chain-link fence support disappears. */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) return;
        if (world.getBlockState(pos).getBlock() != this) return;
        EnumFacing facing = state.getValue(FACING);
        BlockPos supportPos = pos.offset(facing.getOpposite());
        IBlockState support = world.getBlockState(supportPos);
        boolean supported = state.getValue(MOUNT) == Mount.FENCE
                ? ChainLinkFenceSupport.isChainLinkFence(support)
                : support.getBlock().isSideSolid(support, world, supportPos, facing);
        if (!supported) {
            world.destroyBlock(pos, true);
        }
    }

    /**
     * Always drops exactly one blank sign of the stored template. Reading the tile entity here
     * avoids relying on the raw metadata-only blockstate, which does not carry the template after
     * a chunk reload.
     */
    @Override
    public List<ItemStack> getDrops(IBlockAccess world, BlockPos pos, IBlockState state,
                                    int fortune) {
        SafetySignTemplate template = state.getValue(TEMPLATE);
        if (world != null) {
            TileEntity te = world.getTileEntity(pos);
            if (te instanceof TileEntitySafetySign) {
                template = ((TileEntitySafetySign) te).getTemplate();
            }
        }
        List<ItemStack> drops = new ArrayList<>(1);
        drops.add(ItemSafetySign.stackFor(template));
        return drops;
    }

    @Override
    public int damageDropped(IBlockState state) {
        return state.getValue(TEMPLATE).ordinal();
    }

    /** Pick-block gives a blank sign of the sign's current template, never its written text. */
    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        SafetySignTemplate template = state.getValue(TEMPLATE);
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntitySafetySign) {
            template = ((TileEntitySafetySign) te).getTemplate();
        }
        return ItemSafetySign.stackFor(template);
    }

    @Override
    public int quantityDropped(Random random) {
        return 1;
    }
}
