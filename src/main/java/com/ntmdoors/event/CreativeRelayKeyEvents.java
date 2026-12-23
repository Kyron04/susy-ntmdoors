// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.event;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.item.ItemCreativeRelayKey;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

/**
 * Gives a held Creative Relay Key priority over device activation. Right-clicking a scanner,
 * sensor, dampener or grill with the key copies its assigned keys and biometric IDs without
 * opening the device's own screen.
 */
@Mod.EventBusSubscriber(modid = NTMDoors.MODID)
public final class CreativeRelayKeyEvents {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled()) return;
        EntityPlayer player = event.getEntityPlayer();
        if (player == null) return;
        EnumHand hand = creativeKeyHand(player);
        if (hand == null) return;

        EnumActionResult result = ItemCreativeRelayKey.useCreativeKey(
                player, event.getWorld(), event.getPos(), hand);
        if (result == EnumActionResult.PASS) return;

        event.setUseBlock(Event.Result.DENY);
        event.setUseItem(Event.Result.DENY);
        event.setCancellationResult(result);
        event.setCanceled(true);
    }

    @Nullable
    private static EnumHand creativeKeyHand(EntityPlayer player) {
        ItemStack main = player.getHeldItemMainhand();
        if (main.getItem() instanceof ItemCreativeRelayKey) return EnumHand.MAIN_HAND;

        ItemStack off = player.getHeldItemOffhand();
        return off.getItem() instanceof ItemCreativeRelayKey ? EnumHand.OFF_HAND : null;
    }

    private CreativeRelayKeyEvents() {
    }
}
