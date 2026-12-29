// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.door.DoorDecl;
import com.ntmdoors.tile.TileEntityDoorGeneric;
import com.ntmdoors.util.Facings;

import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;

import java.util.Locale;

/**
 * Wall, floor and ceiling variants for the 1x1x1 Vent door.
 *
 * <p>The original {@link BlockDoorGeneric} only carries a horizontal facing because every older
 * door is a vertical panel. The Vent is a surface hatch, so this subclass adds a persisted
 * {@link Mount} property. For wall mounts it behaves exactly like the generic door; for floor and
 * ceiling mounts the same model and collision boxes are tipped around the cell centre and yawed by
 * the horizontal facing.</p>
 */
public class BlockVentDoor extends BlockDoorGeneric {

    public enum Mount implements IStringSerializable {
        WALL, FLOOR, CEILING;

        @Override
        public String getName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final PropertyEnum<Mount> MOUNT = PropertyEnum.create("mount", Mount.class);

    public BlockVentDoor(DoorDecl decl, Variant variant) {
        super(decl, variant);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, PART, PASS, OCCLUDES_LIGHT, MOUNT);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        int mountIndex = (meta >> 2) & 3;
        Mount mount = mountIndex < Mount.values().length ? Mount.values()[mountIndex] : Mount.WALL;
        return getDefaultState()
                .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
                .withProperty(PART, Part.CORE)
                .withProperty(PASS, false)
                .withProperty(OCCLUDES_LIGHT, false)
                .withProperty(MOUNT, mount);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        // The Vent is a single-cell door, so PART is always CORE and its bit is reused for MOUNT.
        return state.getValue(FACING).getHorizontalIndex()
                | (state.getValue(MOUNT).ordinal() << 2);
    }

    @Override
    public AxisAlignedBB[] getMountedBoxes(IBlockState state, float open, boolean collision,
                                           boolean includeStatic, boolean includeMoving,
                                           boolean mirrored) {
        return orientBoxes(state, open, collision, includeStatic, includeMoving, mirrored);
    }

    @Override
    protected AxisAlignedBB[] getDoorCollisionBoxes(IBlockState state, TileEntityDoorGeneric core,
                                                     EnumFacing facing) {
        float open = core.isBreached() ? 1F : core.getOpenFraction(1F);
        return orientBoxes(state, open, true, true, !core.isBreached(), core.isMirroredLeaf());
    }

    @Override
    protected AxisAlignedBB[] getDoorSelectionBoxes(IBlockState state, TileEntityDoorGeneric core,
                                                     EnumFacing facing, float open, boolean includeMoving,
                                                     boolean mirrored) {
        return orientBoxes(state, open, false, true, includeMoving, mirrored);
    }

    private AxisAlignedBB[] orientBoxes(IBlockState state, float open, boolean collision,
                                        boolean includeStatic, boolean includeMoving,
                                        boolean mirrored) {
        Mount mount = state.getValue(MOUNT);
        EnumFacing facing = state.getValue(FACING);
        if (mount == Mount.WALL) {
            return decl.getBoxes(facing, open, collision, includeStatic, includeMoving, mirrored);
        }
        AxisAlignedBB[] base = decl.getBoxes(EnumFacing.NORTH, open, collision, includeStatic,
                includeMoving, mirrored);
        AxisAlignedBB[] out = new AxisAlignedBB[base.length];
        for (int i = 0; i < base.length; i++) {
            out[i] = rotateToMount(base[i], mount, facing);
        }
        return out;
    }

    private static AxisAlignedBB rotateToMount(AxisAlignedBB box, Mount mount, EnumFacing facing) {
        // Rotate around the cell centre on X, then apply the horizontal facing yaw.
        double y1 = box.minY - 0.5D;
        double y2 = box.maxY - 0.5D;
        double z1 = box.minZ;
        double z2 = box.maxZ;
        double ry1;
        double ry2;
        double rz1;
        double rz2;
        if (mount == Mount.FLOOR) {
            // Rx(+90): y' = -z, z' = y. The mounting plane moves to the cell bottom (y = 0).
            ry1 = -z2;
            ry2 = -z1;
            rz1 = y1;
            rz2 = y2;
        } else {
            // Rx(-90): y' = z, z' = -y. The mounting plane moves to the cell top (y = 1).
            ry1 = z1;
            ry2 = z2;
            rz1 = -y2;
            rz2 = -y1;
        }
        AxisAlignedBB rotated = new AxisAlignedBB(
                box.minX, ry1 + 0.5D, rz1, box.maxX, ry2 + 0.5D, rz2);
        return Facings.rotate(rotated, facing);
    }
}
