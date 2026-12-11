// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import com.ntmdoors.NTMDoors;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Player-state rules for the void.
 *
 * <p>Active status effects are suspended on entry: their remaining durations are copied to the
 * Stasis world's saved data, the effects are cleared for the stay, new effects are cleared each
 * tick, and the saved effects are restored on exit. The saved list survives server restarts. A
 * login hook repopulates the in-memory marker so a player who was inside at shutdown restores
 * their effects correctly. Natural healing is cancelled while inside; hunger is untouched.</p>
 */
@Mod.EventBusSubscriber(modid = NTMDoors.MODID)
public final class StasisPlayerRules {

    /** Players whose effects are currently suspended in the saved data. */
    private static final Set<UUID> FROZEN = new HashSet<>();

    private StasisPlayerRules() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote) return;
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        UUID id = player.getUniqueID();

        if (player.dimension == ModDimensions.STASIS_ID) {
            if (!FROZEN.contains(id)) {
                World world = StasisPlots.stasisWorld();
                if (world == null) return;
                StasisPlayerData data = StasisPlayerData.get(world);
                if (!data.has(id)) {
                    List<PotionEffect> frozen = new ArrayList<>();
                    for (PotionEffect effect : player.getActivePotionEffects()) {
                        frozen.add(new PotionEffect(effect));
                    }
                    data.put(id, frozen);
                }
                FROZEN.add(id);
            }
            if (!player.getActivePotionEffects().isEmpty()) {
                player.clearActivePotions();
            }
        } else if (FROZEN.contains(id)) {
            World world = StasisPlots.stasisWorld();
            if (world == null) return;
            List<PotionEffect> frozen = StasisPlayerData.get(world).remove(id);
            if (frozen != null) {
                for (PotionEffect effect : frozen) player.addPotionEffect(effect);
            }
            FROZEN.remove(id);
        }
    }

    /**
     * Repopulates the in-memory marker from the Stasis world after a restart. If the player
     * logged in outside (for example, an admin moved them), the next tick restores the effects.
     */
    @SubscribeEvent
    public static void onLogin(PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        World world = StasisPlots.stasisWorld();
        if (world == null) return;
        if (StasisPlayerData.get(world).has(player.getUniqueID())) {
            FROZEN.add(player.getUniqueID());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
        UUID id = player.getUniqueID();
        if (player.dimension == ModDimensions.STASIS_ID || FROZEN.contains(id)) {
            World world = StasisPlots.stasisWorld();
            if (world != null) {
                StasisPlayerData.get(world).remove(id);
                // A death ends the transit session; do not restore a stale entry point.
                StasisReturnData.get(world).remove(id);
            }
            FROZEN.remove(id);
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
            if (player.dimension == ModDimensions.STASIS_ID) {
                event.setCanceled(true);
            }
        }
    }
}
