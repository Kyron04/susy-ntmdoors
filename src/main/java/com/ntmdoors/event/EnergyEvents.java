// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.event;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.config.EnergyConfig;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Picks up live edits to the Energy config on both the logical server and the client. */
@Mod.EventBusSubscriber(modid = NTMDoors.MODID)
public final class EnergyEvents {

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.world != null && !event.world.isRemote) {
            EnergyConfig.reloadIfChanged();
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) EnergyConfig.reloadIfChanged();
    }

    private EnergyEvents() {
    }
}
