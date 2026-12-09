// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.potion.PotionChaos;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Subtle red HUD wash while the Cognitive Dampener's Chaos effect is active. The tint is drawn
 * after the vanilla HUD so it covers the hotbar and status bars as well as the world view.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = NTMDoors.MODID, value = Side.CLIENT)
public final class ChaosOverlay {

    /** Roughly 15% red-orange; enough to read as a hue without hiding the HUD. */
    private static final int TINT = 0x26FF1A00;

    @SubscribeEvent
    public static void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || !mc.player.isPotionActive(PotionChaos.INSTANCE)) return;

        ScaledResolution resolution = event.getResolution();
        Gui.drawRect(0, 0, resolution.getScaledWidth(), resolution.getScaledHeight(), TINT);
    }

    private ChaosOverlay() {
    }
}
