// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.item.ItemCognitiveRelayKey;
import com.ntmdoors.tile.TileEntityCognitiveDampener;
import com.ntmdoors.util.HeldItems;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * 1x1x1 light-grey speaker cabinet. Its tile entity applies the cognito-hazard effects to players
 * in the chunk it occupies; shape, placement and support behavior match the Speaker.
 */
public class BlockCognitiveDampener extends Block {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    public BlockCognitiveDampener() {
        super(Material.WOOD);
        setRegistryName(NTMDoors.MODID, "cognitive_dampener");
        setTranslationKey(NTMDoors.MODID + ".cognitive_dampener");
        setCreativeTab(NTMDoors.TAB);
        // Survival mining cannot remove it; the Breaker Relay Key and regular explosions can.
        setBlockUnbreakable();
        setResistance(6F);
        setSoundType(SoundType.WOOD);
        // Match the Speaker: the recessed front and shallow details must not occlude neighbours.
        setLightOpacity(255);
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
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileEntityCognitiveDampener();
    }

    /** Adds the controller to a block placed before the tile entity existed. */
    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        ensureTileEntity(world, pos, state);
    }

    /** Records the player who placed the dampener as its console owner. */
    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        if (world.isRemote) return;
        ensureTileEntity(world, pos, state);
        if (!(placer instanceof EntityPlayer)) return;
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntityCognitiveDampener) {
            ((TileEntityCognitiveDampener) te).setOwner((EntityPlayer) placer);
        }
    }

    private void ensureTileEntity(World world, BlockPos pos, IBlockState state) {
        if (world.isRemote || world.getTileEntity(pos) instanceof TileEntityCognitiveDampener) return;
        TileEntity tile = createTileEntity(world, state);
        if (tile != null) world.setTileEntity(pos, tile);
    }

    /** Owner and card checks happen on the server; the client only waits for the open packet. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing side,
                                    float hitX, float hitY, float hitZ) {
        if (HeldItems.holds(player, ItemCognitiveRelayKey.class)) {
            if (!world.isRemote) {
                TileEntityCognitiveDampener.openConsoleWithRelayKey(player, world, pos);
            }
            return true;
        }
        if (!world.isRemote) TileEntityCognitiveDampener.openConsole(player, world, pos);
        return true;
    }

    /** Face the player, matching the Speaker and the supplied north-facing model. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing face = placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing().getOpposite();
        return getDefaultState().withProperty(FACING, face);
    }

    /**
     * The front is recessed and the driver/trim details sit just proud of it, so the block is not
     * opaque or a full cube for rendering. Collision remains the default full block.
     */
    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    /** Keep the full-block support behaviour despite the non-opaque render shape. */
    @Override
    public boolean isTopSolid(IBlockState state) {
        return true;
    }

    @Override
    public boolean isSideSolid(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return true;
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }
}
