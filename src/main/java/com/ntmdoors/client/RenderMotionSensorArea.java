// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.tile.TileEntityMotionSensor;

import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

/**
 * Draws the selected Motion Sensor cells as translucent blue boxes. The projection is purely a
 * client-side aid toggled with the Motion Relay Key; it is not part of the server state.
 */
@SideOnly(Side.CLIENT)
public class RenderMotionSensorArea extends DeviceRenderer<TileEntityMotionSensor> {

    @Override
    protected void renderDevice(TileEntityMotionSensor te, double x, double y, double z,
                                float partialTicks, int destroyStage, float alpha) {
        if (!MotionSensorOverlay.isVisible(te.getPos())) return;

        List<BlockPos> cells = te.getSelectedCells();
        DeviceAreaBoxes.render(te.getPos(), cells, x, y, z,
                0.22F, 0.52F, 1.0F, 0.16F,
                0.35F, 0.70F, 1.0F, 0.80F);
    }
}
