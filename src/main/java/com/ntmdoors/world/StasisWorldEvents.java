// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import com.ntmdoors.NTMDoors;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * World-level rules for the Stasis dimension.
 *
 * <p>Weather is suppressed and the void stays dark because the provider has no sky light.
 * Time, random ticks and mob spawning are deliberately normal; the world clock is not frozen.
 * Fire spread is disabled, and {@link StasisBuildGuard} rejects fire and fluid placement. Plot
 * boundary enforcement lives in {@link StasisPlots}; player state rules live in
 * {@link StasisPlayerRules}.</p>
 */
@Mod.EventBusSubscriber(modid = NTMDoors.MODID)
public final class StasisWorldEvents {

    private StasisWorldEvents() {
    }

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote || world.provider.getDimension() != ModDimensions.STASIS_ID) return;
        GameRules rules = world.getGameRules();
        // Undo the old frozen-time rules on worlds created before this change.
        rules.setOrCreateGameRule("doDaylightCycle", "true");
        rules.setOrCreateGameRule("doWeatherCycle", "false");
        rules.setOrCreateGameRule("doMobSpawning", "true");
        rules.setOrCreateGameRule("randomTickSpeed", "3");
        rules.setOrCreateGameRule("doFireTick", "false");
        clearWeather(world);
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        if (event.world.provider.getDimension() != ModDimensions.STASIS_ID) return;
        if (event.world.getWorldInfo().isRaining() || event.world.getWorldInfo().isThundering()) {
            clearWeather(event.world);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote) return;
        if (event.player instanceof EntityPlayerMP) {
            StasisPlots.tick((EntityPlayerMP) event.player);
        }
    }

    /** Stasis has no weather at all; clear anything inherited from the world save. */
    private static void clearWeather(World world) {
        // World.setRainStrength/setThunderStrength are client-only in the dedicated-server
        // runtime; WorldInfo is common and is what the server uses for weather state.
        world.getWorldInfo().setRaining(false);
        world.getWorldInfo().setThundering(false);
        world.getWorldInfo().setRainTime(0);
        world.getWorldInfo().setThunderTime(0);
    }
}
