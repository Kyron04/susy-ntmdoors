// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.config.VoidConfig;
import com.ntmdoors.world.ModDimensions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Refuses JourneyMap screens while the player is inside Stasis. The minimap itself is hidden by
 * {@link JourneyMapIntegration}; this guard stops the fullscreen map and the other JourneyMap
 * dialogs from opening at all, regardless of which keybind was pressed. The tick backstop also
 * closes a JourneyMap screen that was already open when the player entered the void.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = NTMDoors.MODID, value = Side.CLIENT)
public final class StasisGuiGuard {

    private StasisGuiGuard() {
    }

    @SubscribeEvent
    public static void onGuiOpen(GuiOpenEvent event) {
        if (!VoidConfig.blockMapScreens()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.player.dimension != ModDimensions.STASIS_ID) return;
        if (isJourneyMap(event.getGui())) {
            event.setGui(null);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !VoidConfig.blockMapScreens()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.player.dimension != ModDimensions.STASIS_ID) return;
        if (isJourneyMap(mc.currentScreen)) {
            mc.displayGuiScreen(null);
        }
    }

    private static boolean isJourneyMap(GuiScreen screen) {
        return screen != null && screen.getClass().getName().startsWith("journeymap.");
    }
}
