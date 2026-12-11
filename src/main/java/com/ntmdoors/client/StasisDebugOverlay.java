// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.config.VoidConfig;
import com.ntmdoors.world.ModDimensions;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

/**
 * Masks the F3 location readout while the player is inside the Stasis dimension. The void has
 * no meaningful coordinates, so every position line reads "Unknown" instead of exposing the
 * plot's location.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = NTMDoors.MODID, value = Side.CLIENT)
public final class StasisDebugOverlay {

    private static final String UNKNOWN = "Unknown";

    private StasisDebugOverlay() {
    }

    @SubscribeEvent
    public static void onRenderText(RenderGameOverlayEvent.Text event) {
        if (!VoidConfig.hideCoordinates()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.player.dimension != ModDimensions.STASIS_ID) return;
        mask(event.getLeft());
        mask(event.getRight());
    }

    private static void mask(List<String> lines) {
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line == null) continue;
            if (line.startsWith("XYZ:")) {
                lines.set(i, "XYZ: " + UNKNOWN);
            } else if (line.startsWith("Block:")) {
                lines.set(i, "Block: " + UNKNOWN);
            } else if (line.startsWith("Chunk:")) {
                lines.set(i, "Chunk: " + UNKNOWN);
            } else if (line.startsWith("Chunk-relative:")) {
                lines.set(i, "Chunk-relative: " + UNKNOWN);
            } else if (line.startsWith("Biome:")) {
                lines.set(i, "Biome: " + UNKNOWN);
            } else if (line.startsWith("Looking at:")) {
                lines.set(i, "Looking at: " + UNKNOWN);
            } else if (line.startsWith("Targeted Block:")) {
                lines.set(i, "Targeted Block: " + UNKNOWN);
            } else if (line.startsWith("Targeted Fluid:")) {
                lines.set(i, "Targeted Fluid: " + UNKNOWN);
            }
        }
    }
}
