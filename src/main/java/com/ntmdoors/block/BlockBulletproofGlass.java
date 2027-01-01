// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;

/**
 * Bulletproof Glass: a decorative 1x1x1 security-glass block with a black steel frame around the
 * borders and translucent wire-grid glass. Static block only: no tile entity, GUI, recipe or
 * door-system integration.
 *
 * <p>Neighbour and diagonal connections are supplied to the client model through an unlisted
 * extended-state property, so metadata stays 0 and the blockstate container has a single listed
 * state. The model hides glass faces and frame beams toward connected glass, keeps beams only on
 * real surface creases, and adds inward corner beams where two glass neighbours meet an empty
 * diagonal cell (inner corners of a glass enclosure or L-shaped wall).</p>
 *
 * <p>Hardness and blast resistance use provisional defaults until the planned UHPC-style config
 * section is added.</p>
 */
public class BlockBulletproofGlass extends Block {

    /** Mask bit offset of the 12 edge-diagonal occupancy flags; bits 0..5 are face neighbours. */
    public static final int DIAGONAL_SHIFT = 6;

    /** The 12 cube edges as pairs of adjacent side directions, in stable order. */
    public static final EnumFacing[][] EDGE_SIDES = buildEdgeSides();

    /** Unlisted property carrying the 18-bit face/diagonal connection mask to the baked model. */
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

    /** Provisional mining hardness; planned to move into the block's config section. */
    public static final float DEFAULT_HARDNESS = 5.0F;

    /**
     * Provisional explosion resistance. 1.12 stores three times this value and reports it divided
     * by five, so 30.0 gives a Forge resistance of 18.0, enough for ordinary TNT/creeper blasts to
     * leave the block alone.
     */
    public static final float DEFAULT_RESISTANCE = 30.0F;

    public BlockBulletproofGlass() {
        super(Material.GLASS);
        setRegistryName(NTMDoors.MODID, "bulletproof_glass");
        setTranslationKey(NTMDoors.MODID + ".bulletproof_glass");
        setCreativeTab(NTMDoors.TAB);
        setHardness(DEFAULT_HARDNESS);
        setResistance(DEFAULT_RESISTANCE);
        setSoundType(SoundType.GLASS);
        setLightOpacity(0);
        // Vanilla sets this automatically for opacity-0 blocks during Block.registerBlocks; Forge
        // mods do not. Sample the brightest neighbour like vanilla/GT glass so faces are not
        // rendered darker than the surrounding air.
        useNeighborBrightness = true;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new ExtendedBlockState(this, new IProperty<?>[0],
                new IUnlistedProperty<?>[] { CONNECTIONS });
    }

    /** All connection information is derived for rendering; metadata is always 0. */
    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState();
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    /**
     * Supplies face-neighbour bits 0..5 and edge-diagonal bits 6..17 to the dynamic baked model.
     * The model uses the diagonals to tell an inner corner (two glass neighbours, empty diagonal)
     * from a solid glass interior (two glass neighbours, glass diagonal).
     */
    @Override
    public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (!(state instanceof IExtendedBlockState)) {
            return state;
        }
        int mask = 0;
        for (EnumFacing side : EnumFacing.values()) {
            if (isGlass(world, pos.offset(side))) {
                mask |= 1 << side.getIndex();
            }
        }
        for (int edge = 0; edge < EDGE_SIDES.length; edge++) {
            EnumFacing first = EDGE_SIDES[edge][0];
            EnumFacing second = EDGE_SIDES[edge][1];
            // Any non-air diagonal cell blocks the inner-corner beam, so beams never protrude
            // into a solid neighbour or into more glass (solid glass interiors stay seamless).
            if (!world.isAirBlock(pos.offset(first).offset(second))) {
                mask |= 1 << (DIAGONAL_SHIFT + edge);
            }
        }
        return ((IExtendedBlockState) state).withProperty(CONNECTIONS, mask);
    }

    private static boolean isGlass(IBlockAccess world, BlockPos pos) {
        return world.getBlockState(pos).getBlock() instanceof BlockBulletproofGlass;
    }

    private static EnumFacing[][] buildEdgeSides() {
        EnumFacing[] facings = EnumFacing.values();
        List<EnumFacing[]> edges = new ArrayList<EnumFacing[]>();
        for (int i = 0; i < facings.length; i++) {
            for (int j = i + 1; j < facings.length; j++) {
                if (facings[i].getAxis() != facings[j].getAxis()) {
                    edges.add(new EnumFacing[] { facings[i], facings[j] });
                }
            }
        }
        return edges.toArray(new EnumFacing[edges.size()][]);
    }

    /**
     * The dynamic model already decides which faces exist, including inset frame reveals that
     * face toward the glass opening while the block on that side may be opaque (a rail inner
     * face whose direction points into the floor, for example). Forcing every side rendered
     * stops neighbour-based face-list culling (Celeritas/Sodium-style renderers) from dropping
     * those inner faces.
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
     * Reports CUTOUT as the block's nominal layer so first-person item rendering keeps depth
     * writes enabled; a TRANSLUCENT block layer there makes vanilla's ItemRenderer disable them,
     * letting the translucent glass cube draw over and hide the opaque frame beams. World
     * rendering still uses {@link #canRenderInLayer} and draws this block only in TRANSLUCENT.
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
