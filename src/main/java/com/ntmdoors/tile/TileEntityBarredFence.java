// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;

/**
 * Render anchor for the lower cell of a 1x2 barred fence column. It stores no state and does no
 * ticking; the static two-block-tall OBJ is drawn from this position.
 */
public class TileEntityBarredFence extends TileEntity {

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1, pos.getY() + 2, pos.getZ() + 1);
    }
}
