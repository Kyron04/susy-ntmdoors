// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.util.Facings;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Reinforced Glass Slab: a full-height 16x16 vertical glass panel, half a block thick (8 px),
 * centered in the block footprint. The four-way FACING is the panel normal; it is stored in
 * metadata as the horizontal facing index.
 *
 * <p>Horizontally, slabs connect like fence pieces to any adjacent slab in the four horizontal
 * directions, regardless of that neighbour's facing. Slabs with the same thickness axis also
 * connect up/down when stacked, while full Reinforced Glass blocks never connect vertically.
 * Any slab directly above or below, whatever its facing, marks a vertical seam: the horizontal
 * rails, trimmed-corner caps and arm rails are hidden there and the glass extends to the seam,
 * so stacked corners and junctions (including one whose corner slab is rotated 90 degrees
 * relative to the layer below) never draw a black border band between the layers. Connections
 * and the four plane-diagonal cells around the slab's in-plane corners (occupied by any slab,
 * whatever its facing, which also closes concave corner fillers at rotated stacked corners) are
 * supplied to the client model through an unlisted extended-state mask, so the model can draw
 * fence-like connecting arms, hide internal posts/rails, and fill concave frame corners while
 * keeping the frame only around the outer perimeter of a connected slab network.</p>
 */
public class BlockReinforcedGlassSlab extends Block {

    public static final PropertyDirection FACING = Facings.horizontalProperty();

    /** Connection mask bits used by the unlisted model property. */
    public static final int HAS_NORTH = 1 << 0;
    public static final int HAS_EAST = 1 << 1;
    public static final int HAS_SOUTH = 1 << 2;
    public static final int HAS_WEST = 1 << 3;
    public static final int COPLANAR_NORTH = 1 << 4;
    public static final int COPLANAR_EAST = 1 << 5;
    public static final int COPLANAR_SOUTH = 1 << 6;
    public static final int COPLANAR_WEST = 1 << 7;
    public static final int COPLANAR_DOWN = 1 << 8;
    public static final int COPLANAR_UP = 1 << 9;
    /**
     * Plane-diagonal cells around the slab's in-plane corners (horizontal side x up/down):
     * set when the diagonal cell holds any slab, whatever its facing, so a perpendicular slab
     * at a stacked corner or junction also closes the concave filler corner.
     */
    public static final int DIAGONAL_NEG_UP = 1 << 10;
    public static final int DIAGONAL_POS_UP = 1 << 11;
    public static final int DIAGONAL_NEG_DOWN = 1 << 12;
    public static final int DIAGONAL_POS_DOWN = 1 << 13;
    /**
     * Any slab directly above/below, regardless of thickness axis. Used only to hide the
     * horizontal frame border at the seam between stacked layers and extend glass to that seam;
     * true same-axis vertical connections are still carried by COPLANAR_UP/DOWN.
     */
    public static final int VERTICAL_DOWN = 1 << 14;
    public static final int VERTICAL_UP = 1 << 15;

    public static final IUnlistedProperty<Integer> CONNECTIONS = new IUnlistedProperty<Integer>() {
        @Override
        public String getName() {
            return "connections";
        }

        @Override
        public boolean isValid(Integer value) {
            return value != null;
        }

        @Override
        public Class<Integer> getType() {
            return Integer.class;
        }

        @Override
        public String valueToString(Integer value) {
            return Integer.toHexString(value);
        }
    };

    /** Panel thickness occupies z 0.25..0.75 for FACING north/south (thickness axis Z). */
    private static final AxisAlignedBB BOUNDS_Z_PANEL =
            new AxisAlignedBB(0.0D, 0.0D, 0.25D, 1.0D, 1.0D, 0.75D);
    /** Panel thickness occupies x 0.25..0.75 for FACING east/west (thickness axis X). */
    private static final AxisAlignedBB BOUNDS_X_PANEL =
            new AxisAlignedBB(0.25D, 0.0D, 0.0D, 0.75D, 1.0D, 1.0D);

    public BlockReinforcedGlassSlab() {
        super(Material.GLASS);
        setRegistryName(NTMDoors.MODID, "reinforced_glass_slab");
        setTranslationKey(NTMDoors.MODID + ".reinforced_glass_slab");
        setCreativeTab(NTMDoors.TAB);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
        setHardness(BlockBulletproofGlass.DEFAULT_HARDNESS);
        setResistance(BlockBulletproofGlass.DEFAULT_RESISTANCE);
        setSoundType(SoundType.GLASS);
        setLightOpacity(0);
        // Match vanilla glass / Reinforced Glass so faces sample the brightest neighbour light.
        useNeighborBrightness = true;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new ExtendedBlockState(this, new IProperty<?>[] { FACING },
                new IUnlistedProperty<?>[] { CONNECTIONS });
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.byHorizontalIndex(meta & 3);
        return getDefaultState().withProperty(FACING, facing == null ? EnumFacing.NORTH : facing);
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

    /** Mask bit for a horizontal slab neighbour in {@code side}; 0 for vertical sides. */
    public static int hasBit(EnumFacing side) {
        switch (side) {
            case NORTH: return HAS_NORTH;
            case EAST: return HAS_EAST;
            case SOUTH: return HAS_SOUTH;
            case WEST: return HAS_WEST;
            default: return 0;
        }
    }

    /** Mask bit for a coplanar slab neighbour in {@code side}. */
    public static int coplanarBit(EnumFacing side) {
        switch (side) {
            case NORTH: return COPLANAR_NORTH;
            case EAST: return COPLANAR_EAST;
            case SOUTH: return COPLANAR_SOUTH;
            case WEST: return COPLANAR_WEST;
            case DOWN: return COPLANAR_DOWN;
            case UP: return COPLANAR_UP;
            default: return 0;
        }
    }

    /**
     * Computes fence-like horizontal slab neighbours (any facing), coplanar vertical neighbours,
     * and the four coplanar plane-diagonal cells used to fill concave frame corners. Full
     * Reinforced Glass blocks are ignored because they are a different block class.
     */
    @Override
    public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (!(state instanceof IExtendedBlockState)) {
            return state;
        }
        EnumFacing.Axis axis = state.getValue(FACING).getAxis();
        int mask = 0;
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            IBlockState neighbor = world.getBlockState(pos.offset(side));
            if (isSlab(neighbor)) {
                mask |= hasBit(side);
                if (neighbor.getValue(FACING).getAxis() == axis) {
                    mask |= coplanarBit(side);
                }
            }
        }
        if (isSlab(world.getBlockState(pos.down()))) {
            mask |= VERTICAL_DOWN;
        }
        if (isSlab(world.getBlockState(pos.up()))) {
            mask |= VERTICAL_UP;
        }
        if (isCoplanarSlab(world, pos.down(), axis)) {
            mask |= COPLANAR_DOWN;
        }
        if (isCoplanarSlab(world, pos.up(), axis)) {
            mask |= COPLANAR_UP;
        }
        // In-plane horizontal axis is X for a Z-thickness panel and Z for an X-thickness panel.
        // A diagonal occupied by any slab (even one facing the other way at a stacked corner or
        // junction) closes the corner: no concave filler cap or glass notch is cut there.
        EnumFacing negative = axis == EnumFacing.Axis.Z ? EnumFacing.WEST : EnumFacing.NORTH;
        EnumFacing positive = axis == EnumFacing.Axis.Z ? EnumFacing.EAST : EnumFacing.SOUTH;
        if (isSlab(world.getBlockState(pos.offset(negative).up()))) {
            mask |= DIAGONAL_NEG_UP;
        }
        if (isSlab(world.getBlockState(pos.offset(positive).up()))) {
            mask |= DIAGONAL_POS_UP;
        }
        if (isSlab(world.getBlockState(pos.offset(negative).down()))) {
            mask |= DIAGONAL_NEG_DOWN;
        }
        if (isSlab(world.getBlockState(pos.offset(positive).down()))) {
            mask |= DIAGONAL_POS_DOWN;
        }
        return ((IExtendedBlockState) state).withProperty(CONNECTIONS, mask);
    }

    private static boolean isSlab(IBlockState state) {
        return state.getBlock() instanceof BlockReinforcedGlassSlab;
    }

    private static boolean isCoplanarSlab(IBlockAccess world, BlockPos pos, EnumFacing.Axis axis) {
        IBlockState neighbor = world.getBlockState(pos);
        return isSlab(neighbor) && neighbor.getValue(FACING).getAxis() == axis;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return state.getValue(FACING).getAxis() == EnumFacing.Axis.Z
                ? BOUNDS_Z_PANEL : BOUNDS_X_PANEL;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world,
                                                 BlockPos pos) {
        return getBoundingBox(state, world, pos);
    }

    /**
     * The dynamic model already decides which faces exist, including inset frame reveals that
     * face toward the glass opening while the block on that side may be opaque (a rail inner
     * face whose direction points into an opaque wall base or trim, for example). Forcing every
     * side rendered stops neighbour-based face-list culling (Celeritas/Sodium-style renderers)
     * from dropping those inner faces.
     */
    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos,
                                        EnumFacing side) {
        return true;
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
    public int getLightOpacity(IBlockState state) {
        return 0;
    }

    /**
     * Same GregTech-style nominal layer setup as Reinforced Glass: world rendering uses
     * TRANSLUCENT through canRenderInLayer, while CUTOUT as the nominal layer keeps first-person
     * held-item depth writes enabled so the frame is not hidden behind the glass in hand.
     */
    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean canRenderInLayer(IBlockState state, BlockRenderLayer layer) {
        return layer == BlockRenderLayer.TRANSLUCENT;
    }
}
