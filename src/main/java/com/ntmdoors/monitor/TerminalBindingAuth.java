// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.monitor;

import com.ntmdoors.network.NetworkUtil;
import com.ntmdoors.tile.TileEntityMonitorDesk;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side password authorization for Terminal Relay Key binding sessions.
 *
 * <p>A non-owner starting or confirming a binding session on a password-protected monitor desk
 * must first pass the password prompt. That grants a short-lived authorization tied to the player,
 * desk, dimension and the desk's current password fingerprint, so changing the password or leaving
 * the desk revokes it. Desk owners and passwordless desks never need an entry here.</p>
 */
public final class TerminalBindingAuth {

    private static final long TTL_MS = 10L * 60L * 1000L;
    private static final Map<UUID, Auth> AUTH = new HashMap<>();

    private static final class Auth {
        private final BlockPos desk;
        private final int dimension;
        private final String fingerprint;
        private long lastUse;

        private Auth(BlockPos desk, int dimension, String fingerprint) {
            this.desk = desk;
            this.dimension = dimension;
            this.fingerprint = fingerprint;
            this.lastUse = System.currentTimeMillis();
        }
    }

    /** Records a successful password check for this player and desk. */
    public static void authorize(EntityPlayer player, BlockPos desk, TileEntityMonitorDesk monitor) {
        if (player == null || player.world == null || player.world.isRemote
                || desk == null || monitor == null) {
            return;
        }
        AUTH.put(player.getUniqueID(), new Auth(desk.toImmutable(),
                player.world.provider.getDimension(), monitor.getPasswordFingerprint()));
    }

    /** True while the player holds a valid password authorization for this desk. */
    public static boolean isAuthorized(EntityPlayer player, BlockPos desk,
                                       TileEntityMonitorDesk monitor) {
        if (player == null || player.world == null || player.world.isRemote
                || desk == null || monitor == null) {
            return false;
        }
        UUID id = player.getUniqueID();
        Auth auth = AUTH.get(id);
        if (auth == null) return false;
        long now = System.currentTimeMillis();
        if (now - auth.lastUse > TTL_MS
                || auth.dimension != player.world.provider.getDimension()
                || !auth.desk.equals(desk)
                || !NetworkUtil.isWithinReach(player, desk)
                || !auth.fingerprint.equals(monitor.getPasswordFingerprint())) {
            AUTH.remove(id);
            return false;
        }
        auth.lastUse = now;
        return true;
    }

    public static void clear(EntityPlayer player) {
        if (player != null) AUTH.remove(player.getUniqueID());
    }

    private TerminalBindingAuth() {
    }
}
