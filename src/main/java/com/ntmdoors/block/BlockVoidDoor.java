// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.util.Facings;
import com.ntmdoors.world.ModDimensions;
import com.ntmdoors.world.StasisTransit;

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
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/**
 * Placeholder 1x2 Stasis threshold panel.
 *
 * <p>The block is a thin, full-height panel split over a lower and an upper cell. It uses the
 * vanilla door's three-pixel geometry and facing convention: the panel is flush with the edge
 * opposite {@code FACING}, which is the side the placing player was on. Placing the item creates
 * both cells, and breaking either cell removes the pair.</p>
 *
 * <p>Both variants render fullbright regardless of the world light level, so the black panel is
 * visible in the unlit Stasis void. Only the white exit variant emits light into the world.</p>
 */
public class BlockVoidDoor extends Block {

    public enum Half implements IStringSerializable {
        LOWER,
        UPPER;

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    public static final PropertyDirection FACING = Facings.horizontalProperty();
    public static final PropertyEnum<Half> HALF = PropertyEnum.create("half", Half.class);

    private static final ThreadLocal<Boolean> DISMANTLING = ThreadLocal.withInitial(() -> false);
    /** Vanilla door panel thickness. */
    private static final double PANEL = 3.0D / 16.0D;

    private final boolean exitDoor;

    public BlockVoidDoor(String name, boolean exitDoor) {
        super(Material.IRON);
        this.exitDoor = exitDoor;
        setRegistryName(NTMDoors.MODID, name);
        setTranslationKey(NTMDoors.MODID + "." + name);
        setCreativeTab(NTMDoors.TAB);
        setHardness(3.0F);
        setResistance(6.0F);
        setSoundType(SoundType.METAL);
        setLightOpacity(0);
        if (exitDoor) setLightLevel(1.0F);
        setDefaultState(blockState.getBaseState()
                .withProperty(FACING, EnumFacing.NORTH)
                .withProperty(HALF, Half.LOWER));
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
        EnumFacing face = placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing();
        return getDefaultState().withProperty(FACING, face).withProperty(HALF, Half.LOWER);
    }

    /** Requires a solid floor and a free cell above, so the pair is always complete. */
    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        if (pos.getY() >= world.getHeight() - 1) return false;
        if (!world.getBlockState(pos).getBlock().isReplaceable(world, pos)) return false;
        if (!world.getBlockState(pos.up()).getBlock().isReplaceable(world, pos.up())) return false;
        return world.getBlockState(pos.down()).isSideSolid(world, pos.down(), EnumFacing.UP);
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer,
                                ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        if (world.isRemote || state.getValue(HALF) != Half.LOWER) return;
        BlockPos above = pos.up();
        if (!world.getBlockState(above).getBlock().isReplaceable(world, above)) {
            world.destroyBlock(pos, true);
            return;
        }
        world.setBlockState(above, state.withProperty(HALF, Half.UPPER), 3);
    }

    /** Breaking either cell removes the other without dropping a second item. */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && !DISMANTLING.get()) {
            BlockPos other = state.getValue(HALF) == Half.LOWER ? pos.up() : pos.down();
            if (world.getBlockState(other).getBlock() == this) {
                DISMANTLING.set(true);
                try {
                    world.setBlockState(other, Blocks.AIR.getDefaultState(), 2);
                } finally {
                    DISMANTLING.set(false);
                }
            }
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (world.isRemote) return;
        if (state.getValue(HALF) == Half.LOWER
                && !world.getBlockState(pos.down()).isSideSolid(world, pos.down(), EnumFacing.UP)) {
            world.destroyBlock(pos, true);
            return;
        }
        BlockPos other = state.getValue(HALF) == Half.LOWER ? pos.up() : pos.down();
        if (world.getBlockState(other).getBlock() != this) {
            world.destroyBlock(pos, true);
        }
    }

    /** Only the white exit variant is a light source; the black entrance stays unlit. */
    @Override
    public int getLightValue(IBlockState state) {
        return exitDoor ? 15 : 0;
    }

    /**
     * Forces full block and sky lightmap coordinates for both panels. The model also disables
     * ambient occlusion and diffuse shading, so the panels render at their texture brightness even
     * in the completely unlit void.
     */
    @Override
    public int getPackedLightmapCoords(IBlockState state, IBlockAccess source, BlockPos pos) {
        return 0xF000F0;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return panelBox(state.getValue(FACING));
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return panelBox(state.getValue(FACING));
    }

    /**
     * The vanilla door model is a three-pixel slab on the west edge, rotated by the blockstate.
     * These boxes are the same slab after the blockstate's facing rotation.
     */
    private static AxisAlignedBB panelBox(EnumFacing facing) {
        switch (facing) {
            case SOUTH:
                return new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, PANEL);
            case WEST:
                return new AxisAlignedBB(1.0D - PANEL, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D);
            case NORTH:
                return new AxisAlignedBB(0.0D, 0.0D, 1.0D - PANEL, 1.0D, 1.0D, 1.0D);
            case EAST:
            default:
                return new AxisAlignedBB(0.0D, 0.0D, 0.0D, PANEL, 1.0D, 1.0D);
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
    public boolean rotateBlock(World world, BlockPos pos, EnumFacing axis) {
        return false;
    }

    /**
     * Debug transit. The player must be in one of the two blocks touching a broad face of the
     * panel; clicking an edge from the side does nothing. The black door enters the player's own
     * plot, while the white door only works inside Stasis and restores the saved return point.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        if (world.isRemote) return true;
        if (!(player instanceof EntityPlayerMP)) return true;
        EntityPlayerMP serverPlayer = (EntityPlayerMP) player;

        BlockPos lowerPos = state.getValue(HALF) == Half.LOWER ? pos : pos.down();
        IBlockState lowerState = world.getBlockState(lowerPos);
        if (lowerState.getBlock() != this || lowerState.getValue(HALF) != Half.LOWER) {
            return true;
        }

        EnumFacing facing = lowerState.getValue(FACING);
        if (!isAgainstBroadFace(serverPlayer, lowerPos, facing)) {
            serverPlayer.sendStatusMessage(
                    new TextComponentString("Stand against the door to use it."), true);
            return true;
        }

        if (exitDoor) {
            if (serverPlayer.dimension != ModDimensions.STASIS_ID) {
                serverPlayer.sendStatusMessage(new TextComponentString(
                        "The Void Exit Door only leads out of Stasis."), true);
                return true;
            }
            if (StasisTransit.leave(serverPlayer)) {
                serverPlayer.sendStatusMessage(new TextComponentString("Returned from Stasis."), true);
            } else {
                serverPlayer.sendStatusMessage(
                        new TextComponentString("Could not return from Stasis."), true);
            }
            return true;
        }

        if (serverPlayer.dimension == ModDimensions.STASIS_ID) {
            serverPlayer.sendStatusMessage(new TextComponentString("You are already in Stasis."), true);
            return true;
        }
        try {
            StasisTransit.enter(serverPlayer, serverPlayer.getUniqueID());
            serverPlayer.sendStatusMessage(new TextComponentString("Entered Stasis."), true);
        } catch (IllegalStateException e) {
            NTMDoors.LOGGER.warn("Cannot enter Stasis through the Void Door: {}", e.getMessage());
            serverPlayer.sendStatusMessage(new TextComponentString("Stasis is unavailable."), true);
        }
        return true;
    }

    /** True when the player's feet are in the door block or either block on its broad-face axis. */
    private static boolean isAgainstBroadFace(EntityPlayerMP player, BlockPos lowerPos,
                                              EnumFacing facing) {
        BlockPos feet = player.getPosition();
        if (feet.getY() < lowerPos.getY() || feet.getY() > lowerPos.getY() + 1) return false;

        boolean inside = feet.getX() == lowerPos.getX() && feet.getZ() == lowerPos.getZ();
        BlockPos front = lowerPos.offset(facing);
        BlockPos back = lowerPos.offset(facing.getOpposite());
        boolean onFront = feet.getX() == front.getX() && feet.getZ() == front.getZ();
        boolean onBack = feet.getX() == back.getX() && feet.getZ() == back.getZ();
        return inside || onFront || onBack;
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
