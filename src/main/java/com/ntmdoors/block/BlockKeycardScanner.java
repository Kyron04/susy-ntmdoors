// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.item.ItemRfidCard;
import com.ntmdoors.tile.TileEntityKeycardScanner;
import com.ntmdoors.util.Facings;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/**
 * Wall-mounted keycard reader. The tile entity owns the binding session and the access state; this
 * block supplies the placement, the plate collision box and the click routing for an RFID card.
 * Binding is driven entirely by the screwdriver.
 */
public class BlockKeycardScanner extends Block {

    public static final PropertyDirection FACING = Facings.horizontalProperty();

    /**
     * Model-to-block transform of the scanner. The renderer applies the same offset and scale, and
     * the bounding box is derived from it, so these are the single source of truth for where the
     * scanner sits on the block.
     */
    public static final double MODEL_OFFSET_Y = 0.22;
    public static final double MODEL_OFFSET_Z = -0.5;
    public static final double MODEL_SCALE_X = 0.36;
    public static final double MODEL_SCALE_Y = 0.55;
    public static final double MODEL_SCALE_Z = 0.30;
    /** The scanner OBJ spans x -0.375..0.375 and z 0..0.30, back plate first. */
    private static final double MODEL_HALF_WIDTH = 0.375;
    private static final double MODEL_MAX_Z = 0.30;

    public BlockKeycardScanner() {
        super(Material.IRON);
        setRegistryName(NTMDoors.MODID, "keycard_scanner");
        setTranslationKey(NTMDoors.MODID + ".keycard_scanner");
        setCreativeTab(NTMDoors.TAB);
        setHardness(2F);
        setResistance(10F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer,
                                            EnumHand hand) {
        EnumFacing face = facing;
        if (face.getAxis().isHorizontal()) {
            // Mount on the clicked wall side with the screen facing back toward the player.
            face = face.getOpposite();
        } else {
            face = placer != null ? placer.getHorizontalFacing().getOpposite() : EnumFacing.NORTH;
        }
        return getDefaultState().withProperty(FACING, face);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileEntityKeycardScanner();
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        if (!world.isRemote && placer instanceof EntityPlayer) {
            TileEntity te = world.getTileEntity(pos);
            if (te instanceof TileEntityKeycardScanner) {
                ((TileEntityKeycardScanner) te).setOwner((EntityPlayer) placer);
            }
        }
    }

    /**
     * The scanner's world-space box for the given facing. The body sits against the wall on the
     * block's low-Z side for NORTH and is rotated with the same helper the renderer uses.
     */
    public static AxisAlignedBB plate(EnumFacing f) {
        double halfWidth = MODEL_HALF_WIDTH * MODEL_SCALE_X;
        double depth = MODEL_MAX_Z * MODEL_SCALE_Z;
        AxisAlignedBB local = new AxisAlignedBB(
                -halfWidth, MODEL_OFFSET_Y, MODEL_OFFSET_Z,
                halfWidth, MODEL_OFFSET_Y + MODEL_SCALE_Y, MODEL_OFFSET_Z + depth);
        return Facings.rotate(local, f).offset(0.5, 0, 0.5);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return plate(state.getValue(FACING));
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return plate(state.getValue(FACING));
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
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.INVISIBLE;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @SuppressWarnings("deprecation")
    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }

    /** Fixed at placement; see the right-click guard that stops foreign wrenches. */
    @Override
    public boolean rotateBlock(World world, BlockPos pos, EnumFacing axis) {
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        if (world.isRemote) return true;
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof TileEntityKeycardScanner)) return false;

        TileEntityKeycardScanner scanner = (TileEntityKeycardScanner) te;
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() instanceof ItemRfidCard) {
            scanner.useCard(player);
            return true;
        }
        return false;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntityKeycardScanner) {
            ((TileEntityKeycardScanner) te).getRedstoneBinding().clearGates();
        }
        super.breakBlock(world, pos, state);
    }
}
