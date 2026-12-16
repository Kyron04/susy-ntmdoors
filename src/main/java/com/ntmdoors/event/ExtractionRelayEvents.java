// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.event;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.item.ItemExtractionRelayKey;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;

/**
 * Claims sneak right-clicks with the Extraction Relay Key before a device's own screen can open,
 * and drives the server-side thirty-second extraction timer.
 */
@Mod.EventBusSubscriber(modid = NTMDoors.MODID)
public final class ExtractionRelayEvents {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled()) return;
        EntityPlayer player = event.getEntityPlayer();
        if (player == null || !player.isSneaking()) return;

        EnumHand hand = extractionKeyHand(player);
        if (hand == null) return;

        EnumActionResult result = ItemExtractionRelayKey.useExtractionKey(
                player, event.getWorld(), event.getPos(), hand);
        if (result == EnumActionResult.PASS) return;

        event.setUseBlock(Event.Result.DENY);
        event.setUseItem(Event.Result.DENY);
        event.setCancellationResult(result);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof EntityPlayerMP)) return;
        ItemExtractionRelayKey.tickExtraction(event.player);
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world == null || player.world.isRemote) return;
        ItemExtractionRelayKey.cancelExtraction(player, null);
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
        if (event.player == null || event.player.world == null
                || event.player.world.isRemote) {
            return;
        }
        ItemExtractionRelayKey.cancelOnLogout(event.player);
    }

    @Nullable
    private static EnumHand extractionKeyHand(EntityPlayer player) {
        ItemStack main = player.getHeldItemMainhand();
        if (main.getItem() instanceof ItemExtractionRelayKey) return EnumHand.MAIN_HAND;

        ItemStack off = player.getHeldItemOffhand();
        return off.getItem() instanceof ItemExtractionRelayKey ? EnumHand.OFF_HAND : null;
    }

    private ExtractionRelayEvents() {
    }
}
