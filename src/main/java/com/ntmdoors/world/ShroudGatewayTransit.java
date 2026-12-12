// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockDoorGeneric;
import com.ntmdoors.door.DoorDecls;
import com.ntmdoors.door.DoorState;
import com.ntmdoors.tile.TileEntityDoorGeneric;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Walk-through transit for the Shroud Tech Artificial Gateway.
 *
 * <p>Once the gateway's portal is fully open, a player who enters the central 1x2 threshold is
 * sent to their Stasis plot with the same fade used by the Void Doors. The last position outside
 * the threshold becomes the return point, so the white Void Exit Door puts the player back outside
 * the open portal instead of inside it.</p>
 */
@Mod.EventBusSubscriber(modid = NTMDoors.MODID)
public final class ShroudGatewayTransit {

    /** Give the player a moment to step away from the return point after leaving Stasis. */
    private static final int RETURN_COOLDOWN_TICKS = 40;

    private static final Map<UUID, LastOutside> LAST_OUTSIDE = new HashMap<>();
    private static final Map<UUID, Integer> LAST_DIMENSION = new HashMap<>();
    private static final Set<UUID> IN_THRESHOLD = new HashSet<>();
    private static final Set<UUID> WAS_IN_STASIS = new HashSet<>();
    private static final Map<UUID, Integer> COOLDOWNS = new HashMap<>();

    private ShroudGatewayTransit() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        if (player.world == null || player.world.isRemote) return;

        UUID id = player.getUniqueID();
        Integer previousDimension = LAST_DIMENSION.get(id);
        if (previousDimension == null) {
            LAST_DIMENSION.put(id, player.dimension);
        } else if (previousDimension != player.dimension) {
            // Positions from another dimension are not a safe return point.
            LAST_DIMENSION.put(id, player.dimension);
            LAST_OUTSIDE.remove(id);
            IN_THRESHOLD.remove(id);
        }
        Integer cooldown = COOLDOWNS.get(id);
        if (cooldown != null) {
            if (cooldown > 1) COOLDOWNS.put(id, cooldown - 1);
            else COOLDOWNS.remove(id);
        }

        if (player.dimension == ModDimensions.STASIS_ID) {
            WAS_IN_STASIS.add(id);
            LAST_OUTSIDE.remove(id);
            IN_THRESHOLD.remove(id);
            return;
        }
        if (WAS_IN_STASIS.remove(id)) {
            // The white exit door just returned this player. Do not immediately re-enter the
            // gateway if the saved point happens to be close to the threshold.
            COOLDOWNS.put(id, RETURN_COOLDOWN_TICKS);
            LAST_OUTSIDE.put(id, new LastOutside(player));
        }
        if (player.isDead || player.isSpectator()) {
            LAST_OUTSIDE.remove(id);
            IN_THRESHOLD.remove(id);
            return;
        }

        TileEntityDoorGeneric core = gatewayColumnAt(player);
        if (core == null) {
            LAST_OUTSIDE.put(id, new LastOutside(player));
            IN_THRESHOLD.remove(id);
            return;
        }

        boolean wasInside = !IN_THRESHOLD.add(id);
        if (core.isBreached() || core.getState() != DoorState.OPEN) return;
        if (wasInside || COOLDOWNS.containsKey(id)) return;

        LastOutside last = LAST_OUTSIDE.remove(id);
        if (last == null) return;
        StasisDoorTransitions.begin(player, false, player.rotationYaw,
                last.toReturnPoint(player));
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
        UUID id = event.player.getUniqueID();
        LAST_OUTSIDE.remove(id);
        LAST_DIMENSION.remove(id);
        IN_THRESHOLD.remove(id);
        WAS_IN_STASIS.remove(id);
        COOLDOWNS.remove(id);
    }

    /** Returns the gateway core whose central column contains the player, or null. */
    @Nullable
    private static TileEntityDoorGeneric gatewayColumnAt(EntityPlayerMP player) {
        BlockPos feet = new BlockPos(player.posX, player.posY + 0.01D, player.posZ);
        TileEntityDoorGeneric core = gatewayCoreAt(player, feet);
        if (core != null) return core;
        BlockPos eye = new BlockPos(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        return gatewayCoreAt(player, eye);
    }

    @Nullable
    private static TileEntityDoorGeneric gatewayCoreAt(EntityPlayerMP player, BlockPos pos) {
        IBlockState state = player.world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockDoorGeneric)) return null;
        BlockDoorGeneric door = (BlockDoorGeneric) state.getBlock();
        if (door.decl != DoorDecls.SHROUD_GATEWAY) return null;
        TileEntityDoorGeneric core = door.getCore(player.world, pos, state);
        if (core == null) return null;
        BlockPos corePos = core.getPos();
        if (!pos.equals(corePos) && !pos.equals(corePos.up())) return null;
        return core;
    }

    /** The last position outside any gateway threshold, used as the Stasis return point. */
    private static final class LastOutside {
        final int dimension;
        final double x;
        final double y;
        final double z;

        LastOutside(EntityPlayerMP player) {
            dimension = player.dimension;
            x = player.posX;
            y = player.posY;
            z = player.posZ;
        }

        StasisReturnData.ReturnPoint toReturnPoint(EntityPlayerMP player) {
            // Face away from the portal so the player has to turn around to use it again.
            return new StasisReturnData.ReturnPoint(dimension, x, y, z,
                    player.rotationYaw + 180.0F, 0.0F);
        }
    }
}
