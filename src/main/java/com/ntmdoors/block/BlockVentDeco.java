// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.tile.TileEntityVentDeco;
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
import net.minecraft.item.Item;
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
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Static decorative vent hatch without hinge knuckles or hinge barrels. It reuses the Vent door's
 * mesh and textures minus the hinge geometry, and has no opening state, redstone, sounds or
 * multiblock parts. Like the Vent door it can be mounted on walls, floors and ceilings through a
 * persisted {@link Mount} property; the renderer and collision box are tipped around the cell
 * centre for floor and ceiling mounts and yawed by the horizontal facing.
 */
public class BlockVentDeco extends Block {

    public enum Mount implements IStringSerializable {
        WALL, FLOOR, CEILING;

        @Override
        public String getName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final PropertyDirection FACING = Facings.horizontalProperty();
    public static final PropertyEnum<Mount> MOUNT = PropertyEnum.create("mount", Mount.class);

    /**
     * Closed static vent silhouette in core-local space: frame plus louvred grille, with the
     * hinge geometry removed. Matches the generated vent_deco.obj bounds.
     */
    private static final AxisAlignedBB LOCAL_BOX =
            new AxisAlignedBB(-0.5D, 0.0D, 0.3692D, 0.5D, 1.0D, 0.5D);
    private static final int STATE_COUNT = 4 * 3;
    private final AxisAlignedBB[] boxes = new AxisAlignedBB[STATE_COUNT];

    public BlockVentDeco() {
        super(Material.IRON);
        setRegistryName(NTMDoors.MODID, "vent_deco");
        setTranslationKey(NTMDoors.MODID + ".vent_deco");
        setCreativeTab(NTMDoors.TAB);
        setHardness(5F);
        setResistance(10F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
        setLightOpacity(0);
        setDefaultState(blockState.getBaseState()
                .withProperty(FACING, EnumFacing.NORTH)
                .withProperty(MOUNT, Mount.WALL));
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            for (Mount mount : Mount.values()) {
                boxes[index(facing, mount)] = orientBox(LOCAL_BOX, mount, facing);
            }
        }
    }

    private static int index(EnumFacing facing, Mount mount) {
        return facing.getHorizontalIndex() * Mount.values().length + mount.ordinal();
    }

    private AxisAlignedBB stateBox(IBlockState state) {
        return boxes[index(state.getValue(FACING), state.getValue(MOUNT))];
    }

    private static AxisAlignedBB orientBox(AxisAlignedBB box, Mount mount, EnumFacing facing) {
        AxisAlignedBB rotated;
        if (mount == Mount.WALL) {
            rotated = Facings.rotate(box, facing);
        } else {
            double y1 = box.minY - 0.5D;
            double y2 = box.maxY - 0.5D;
            double ry1;
            double ry2;
            double rz1;
            double rz2;
            if (mount == Mount.FLOOR) {
                // Rx(+90): y' = -z, z' = y. The mounting plane moves to the cell bottom (y = 0).
                ry1 = -box.maxZ;
                ry2 = -box.minZ;
                rz1 = y1;
                rz2 = y2;
            } else {
                // Rx(-90): y' = z, z' = -y. The mounting plane moves to the cell top (y = 1).
                ry1 = box.minZ;
                ry2 = box.maxZ;
                rz1 = -y2;
                rz2 = -y1;
            }
            rotated = Facings.rotate(new AxisAlignedBB(
                    box.minX, ry1 + 0.5D, rz1, box.maxX, ry2 + 0.5D, rz2), facing);
        }
        return rotated.offset(0.5D, 0.0D, 0.5D);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, MOUNT);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.byHorizontalIndex(meta & 3);
        if (facing == null) facing = EnumFacing.NORTH;
        int mountIndex = (meta >> 2) & 3;
        Mount mount = mountIndex < Mount.values().length ? Mount.values()[mountIndex] : Mount.WALL;
        return getDefaultState().withProperty(FACING, facing).withProperty(MOUNT, mount);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
                | (state.getValue(MOUNT).ordinal() << 2);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing face = placer == null ? EnumFacing.NORTH
                : placer.getHorizontalFacing().getOpposite();
        Mount mount;
        if (facing.getAxis().isHorizontal()) {
            // A wall vent faces away from the clicked wall face so its back stays flush.
            mount = Mount.WALL;
            face = facing;
        } else if (facing == EnumFacing.DOWN) {
            mount = Mount.CEILING;
        } else {
            mount = Mount.FLOOR;
        }
        return getDefaultState().withProperty(FACING, face).withProperty(MOUNT, mount);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileEntityVentDeco();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return stateBox(state);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess worldIn, BlockPos pos) {
        return stateBox(state);
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World worldIn, BlockPos pos,
                                      AxisAlignedBB entityBox, List<AxisAlignedBB> collidingBoxes,
                                      @Nullable Entity entityIn, boolean isActualState) {
        AxisAlignedBB worldBox = stateBox(state).offset(pos);
        if (entityBox.intersects(worldBox)) collidingBoxes.add(worldBox);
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

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Item.getItemFromBlock(this);
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        return new ItemStack(this);
    }
}
