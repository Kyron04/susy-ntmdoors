// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.network.MessageStasisFade;
import com.ntmdoors.network.ModNetwork;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Delays the actual teleport until the client has faded out. The client keeps the fade screen
 * opaque while the destination world loads, then the reveal packet starts the fade-in.
 */
@Mod.EventBusSubscriber(modid = NTMDoors.MODID)
public final class StasisDoorTransitions {

    /** The client fade-out is 10 ticks; leave a margin for network latency before teleporting. */
    private static final int DELAY_TICKS = 20;

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private StasisDoorTransitions() {
    }

    /**
     * Starts a door transition for the player. Returns false if one is already pending.
     *
     * @param exit true for the white exit door, false for the black entrance
     */
    public static boolean begin(EntityPlayerMP player, boolean exit) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        UUID id = player.getUniqueID();
        if (PENDING.containsKey(id)) return false;
        PENDING.put(id, new Pending(server, id, exit));
        ModNetwork.INSTANCE.sendTo(new MessageStasisFade(true, exit), player);
        return true;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;

        Iterator<Map.Entry<UUID, Pending>> iterator = PENDING.entrySet().iterator();
        while (iterator.hasNext()) {
            Pending pending = iterator.next().getValue();
            if (--pending.ticks > 0) continue;
            iterator.remove();

            EntityPlayerMP player = pending.server.getPlayerList().getPlayerByUUID(pending.playerId);
            if (player == null) continue;

            boolean success;
            if (pending.exit) {
                success = player.dimension == ModDimensions.STASIS_ID
                        && StasisTransit.leave(player);
            } else {
                success = player.dimension != ModDimensions.STASIS_ID && enter(player);
            }
            ModNetwork.INSTANCE.sendTo(new MessageStasisFade(false, false), player);
            if (!success) {
                player.sendStatusMessage(
                        new TextComponentString("The Stasis door failed to open."), true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
        PENDING.remove(event.player.getUniqueID());
    }

    private static boolean enter(EntityPlayerMP player) {
        try {
            StasisTransit.enter(player, player.getUniqueID());
            return true;
        } catch (IllegalStateException e) {
            NTMDoors.LOGGER.warn("Cannot enter Stasis through the Void Door: {}", e.getMessage());
            return false;
        }
    }

    private static final class Pending {
        final MinecraftServer server;
        final UUID playerId;
        final boolean exit;
        int ticks = DELAY_TICKS;

        Pending(MinecraftServer server, UUID playerId, boolean exit) {
            this.server = server;
            this.playerId = playerId;
            this.exit = exit;
        }
    }
}
