// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import com.ntmdoors.NTMDoors;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Keeps normal building inside the five-by-five-chunk plot the player is currently in. Visitors
 * are allowed to build just like the owner for now; the owner/visitor permission split is a
 * later feature. Breaking and placing outside the current plot is rejected.
 */
@Mod.EventBusSubscriber(modid = NTMDoors.MODID)
public final class StasisBuildGuard {

    private StasisBuildGuard() {
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.PlaceEvent event) {
        guard(event, event.getPlayer());
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        guard(event, event.getPlayer());
    }

    private static void guard(BlockEvent event, EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP)) return;
        if (event.getWorld().provider.getDimension() != ModDimensions.STASIS_ID) return;
        StasisPlot plot = StasisPlots.currentPlot((EntityPlayerMP) player);
        if (plot == null) return;
        BlockPos pos = event.getPos();
        if (!plot.containsChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
            event.setCanceled(true);
        }
    }
}
