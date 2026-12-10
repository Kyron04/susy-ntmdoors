// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.tile.TileEntityCompactCognitiveDampener;

import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

/**
 * Draws the selected Compact Cognitive Dampener cells as translucent reddish-orange boxes. The
 * projection is toggled client-side with the Cognitive Relay Key; it is not part of the server
 * state.
 */
@SideOnly(Side.CLIENT)
public class RenderCompactCognitiveDampenerArea
        extends DeviceRenderer<TileEntityCompactCognitiveDampener> {

    @Override
    protected void renderDevice(TileEntityCompactCognitiveDampener te, double x, double y, double z,
                                float partialTicks, int destroyStage, float alpha) {
        if (!CompactDampenerOverlay.isVisible(te.getPos())) return;

        List<BlockPos> cells = te.getSelectedCells();
        DeviceAreaBoxes.render(te.getPos(), cells, x, y, z,
                0.95F, 0.30F, 0.08F, 0.16F,
                1.0F, 0.45F, 0.12F, 0.80F);
    }
}
