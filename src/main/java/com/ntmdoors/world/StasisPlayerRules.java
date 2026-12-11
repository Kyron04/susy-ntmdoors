// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import com.ntmdoors.NTMDoors;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Player-state rules for the void.
 *
 * <p>Active status effects are suspended on entry: their remaining durations are copied, the
 * effects are cleared for the stay, new effects are cleared each tick, and the saved effects are
 * restored on exit. Natural healing is cancelled while inside, so health is preserved; hunger is
 * untouched and can still kill the player, which is the intended escape from containment.</p>
 */
@Mod.EventBusSubscriber(modid = NTMDoors.MODID)
public final class StasisPlayerRules {

    private static final Map<UUID, List<PotionEffect>> FROZEN_EFFECTS = new HashMap<>();

    private StasisPlayerRules() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote) return;
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        UUID id = player.getUniqueID();

        if (player.dimension == ModDimensions.STASIS_ID) {
            if (!FROZEN_EFFECTS.containsKey(id)) {
                List<PotionEffect> frozen = new ArrayList<>();
                for (PotionEffect effect : player.getActivePotionEffects()) {
                    frozen.add(new PotionEffect(effect));
                }
                FROZEN_EFFECTS.put(id, frozen);
            }
            if (!player.getActivePotionEffects().isEmpty()) {
                player.clearActivePotions();
            }
        } else {
            List<PotionEffect> frozen = FROZEN_EFFECTS.remove(id);
            if (frozen != null) {
                for (PotionEffect effect : frozen) player.addPotionEffect(effect);
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
            if (player.dimension == ModDimensions.STASIS_ID) {
                // Death is an exit: do not restore the suspended effects on respawn.
                FROZEN_EFFECTS.remove(player.getUniqueID());
            }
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
