// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent.ClientDisconnectionFromServerEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Keeps the door fade screen in front of the vanilla terrain-loading screen and suppresses sound
 * while the transition is running.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = NTMDoors.MODID, value = Side.CLIENT)
public final class StasisFadeClient {

    private static int transitionDimension = Integer.MIN_VALUE;

    private StasisFadeClient() {
    }

    @SubscribeEvent
    public static void onGuiOpen(GuiOpenEvent event) {
        if (!GuiStasisFade.isActiveOrPending() || !(event.getGui() instanceof GuiDownloadTerrain)) {
            return;
        }
        GuiScreen screen = GuiStasisFade.activeScreen();
        if (screen != null) {
            event.setGui(screen);
        } else {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!GuiStasisFade.isActive()) {
            transitionDimension = Integer.MIN_VALUE;
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return;

        if (transitionDimension == Integer.MIN_VALUE) {
            transitionDimension = mc.player.dimension;
        } else if (transitionDimension != mc.player.dimension) {
            GuiStasisFade.forceOpaque();
        }

        GuiScreen screen = GuiStasisFade.activeScreen();
        if (screen != null && mc.currentScreen != screen) {
            mc.displayGuiScreen(screen);
        }
    }

    @SubscribeEvent
    public static void onDisconnect(ClientDisconnectionFromServerEvent event) {
        GuiStasisFade.abort();
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        if (GuiStasisFade.isActiveOrPending()) event.setResultSound(null);
    }
}
