// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.item.ItemCognitiveRelayKey;
import com.ntmdoors.tile.RedstoneBinding;
import com.ntmdoors.tile.TileEntityCognitiveDampener;
import com.ntmdoors.tile.TileEntityCompactCognitiveDampener;
import com.ntmdoors.util.Facings;
import com.ntmdoors.util.HeldItems;

import net.minecraft.block.Block;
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
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * Surface-mounted 14x14 front plate of the Cognitive Dampener.
 *
 * <p>The plate is 2 pixels deep and mounts on the face that was clicked, so it can sit on a
 * wall, a floor or a ceiling. Its tile entity shares the full dampener's console, ownership,
 * assigned keys/IDs and toggles, but uses the selected 5x5x5 box instead of the chunk effect.</p>
 */
public class BlockCompactCognitiveDampener extends Block {

    public static final PropertyDirection FACING = Facings.allFacingProperty();

    private static final double P = 1.0 / 16.0;
    private static final AxisAlignedBB BOX_NORTH =
            new AxisAlignedBB(1 * P, 1 * P, 14 * P, 15 * P, 15 * P, 16 * P);
    private static final AxisAlignedBB BOX_SOUTH =
            new AxisAlignedBB(1 * P, 1 * P, 0 * P, 15 * P, 15 * P, 2 * P);
    private static final AxisAlignedBB BOX_EAST =
            new AxisAlignedBB(0 * P, 1 * P, 1 * P, 2 * P, 15 * P, 15 * P);
    private static final AxisAlignedBB BOX_WEST =
            new AxisAlignedBB(14 * P, 1 * P, 1 * P, 16 * P, 15 * P, 15 * P);
    private static final AxisAlignedBB BOX_UP =
            new AxisAlignedBB(1 * P, 0 * P, 1 * P, 15 * P, 2 * P, 15 * P);
    private static final AxisAlignedBB BOX_DOWN =
            new AxisAlignedBB(1 * P, 14 * P, 1 * P, 15 * P, 16 * P, 15 * P);

    public BlockCompactCognitiveDampener() {
        super(Material.WOOD);
        setRegistryName(NTMDoors.MODID, "compact_cognitive_dampener");
        setTranslationKey(NTMDoors.MODID + ".compact_cognitive_dampener");
        setCreativeTab(NTMDoors.TAB);
        setHardness(1.5F);
        setResistance(6F);
        setSoundType(SoundType.WOOD);
        // The plate is shallow and must not occlude the block face behind it.
        setLightOpacity(0);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.byIndex(meta & 7);
        if (facing == null) facing = EnumFacing.NORTH;
        return getDefaultState().withProperty(FACING, facing);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }

    /** The clicked face becomes the front, so floors, walls and ceilings all work. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing front = facing == null ? EnumFacing.NORTH : facing;
        return getDefaultState().withProperty(FACING, front);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        switch (state.getValue(FACING)) {
            case SOUTH:
                return BOX_SOUTH;
            case EAST:
                return BOX_EAST;
            case WEST:
                return BOX_WEST;
            case UP:
                return BOX_UP;
            case DOWN:
                return BOX_DOWN;
            case NORTH:
            default:
                return BOX_NORTH;
        }
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world,
                                                 BlockPos pos) {
        return getBoundingBox(state, world, pos);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileEntityCompactCognitiveDampener();
    }

    /** Adds the console tile entity to a plate placed before the tile entity existed. */
    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        ensureTileEntity(world, pos, state);
    }

    /** Records the player who placed the plate as its console owner. */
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
        if (tile != null) {
            world.setTileEntity(pos, tile);
            // Push the new controller to clients so a legacy plate's console and area page work.
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    /** Ownership, card checks and the console itself are shared with the full dampener. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing side,
                                    float hitX, float hitY, float hitZ) {
        // The item-use path handles the key, but some right-click orders reach the block first.
        // Accepting the key here as well makes the interaction work from either hand.
        if (HeldItems.holds(player, ItemCognitiveRelayKey.class)) {
            if (player.isSneaking()) {
                if (!world.isRemote) {
                    ensureTileEntity(world, pos, state);
                    TileEntityCognitiveDampener.openConsoleWithRelayKey(player, world, pos);
                }
            } else if (world.isRemote) {
                NTMDoors.proxy.toggleCompactDampenerOverlay(pos);
            } else {
                // Legacy plates placed before the tile entity existed still need one for the
                // projection data on the next sync.
                ensureTileEntity(world, pos, state);
            }
            return true;
        }

        if (!world.isRemote) {
            ensureTileEntity(world, pos, state);
            TileEntityCognitiveDampener.openConsole(player, world, pos);
        }
        return true;
    }

    /** Drops every reciprocal redstone link before the plate is removed. */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        RedstoneBinding.removeDampenerLinks(world, pos);
        super.breakBlock(world, pos, state);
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
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }
}
