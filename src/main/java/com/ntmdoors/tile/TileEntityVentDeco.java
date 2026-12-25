// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Render anchor for the static Deco Vent; it stores no state and does not tick. */
public class TileEntityVentDeco extends TileEntity {

    @SideOnly(Side.CLIENT)
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(pos).grow(0.25D);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public double getMaxRenderDistanceSquared() {
        return Double.MAX_VALUE;
    }
}
