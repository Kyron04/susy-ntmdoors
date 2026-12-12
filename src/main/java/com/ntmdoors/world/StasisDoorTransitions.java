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

import javax.annotation.Nullable;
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

    /** The client fade-out is 20 ticks; leave a longer margin for network latency. */
    private static final int DELAY_TICKS = 40;

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private StasisDoorTransitions() {
    }

    /**
     * Starts a door transition for the player. Returns false if one is already pending.
     *
     * @param exit true for the white exit door, false for the black entrance
     * @param arrivalYaw yaw the player should face after arriving in Stasis
     */
    public static boolean begin(EntityPlayerMP player, boolean exit, float arrivalYaw) {
        return begin(player, exit, arrivalYaw, null);
    }

    /**
     * Starts a transition with an explicit return position. The Shroud Gateway supplies the last
     * position outside its threshold so returning does not put the player back in the portal.
     */
    public static boolean begin(EntityPlayerMP player, boolean exit, float arrivalYaw,
                                @Nullable StasisReturnData.ReturnPoint returnPoint) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        UUID id = player.getUniqueID();
        if (PENDING.containsKey(id)) return false;
        PENDING.put(id, new Pending(server, id, exit, arrivalYaw, returnPoint));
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
                success = player.dimension != ModDimensions.STASIS_ID
                        && enter(player, pending.arrivalYaw, pending.returnPoint);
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

    private static boolean enter(EntityPlayerMP player, float arrivalYaw,
                                 @Nullable StasisReturnData.ReturnPoint returnPoint) {
        try {
            StasisTransit.enter(player, player.getUniqueID(), arrivalYaw, returnPoint);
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
        final float arrivalYaw;
        @Nullable
        final StasisReturnData.ReturnPoint returnPoint;
        int ticks = DELAY_TICKS;

        Pending(MinecraftServer server, UUID playerId, boolean exit, float arrivalYaw,
                @Nullable StasisReturnData.ReturnPoint returnPoint) {
            this.server = server;
            this.playerId = playerId;
            this.exit = exit;
            this.arrivalYaw = arrivalYaw;
            this.returnPoint = returnPoint;
        }
    }
}
