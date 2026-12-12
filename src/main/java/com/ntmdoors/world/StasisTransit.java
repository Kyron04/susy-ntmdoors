// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import com.ntmdoors.NTMDoors;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ITeleporter;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Shared Stasis transit for the debug doors and the admin command.
 *
 * <p>Entering records the player's current position outside Stasis, then moves them into the
 * requested plot. Leaving restores that persisted return point, falling back to the overworld
 * spawn if no point was recorded. The current-plot map in {@link StasisPlots} remains transient;
 * only the place the player came from is saved.</p>
 */
public final class StasisTransit {

    private StasisTransit() {
    }

    /**
     * Enters the plot owned by {@code plotOwner}. A player already inside Stasis only changes
     * plots and keeps the original return point.
     */
    public static void enter(EntityPlayerMP player, UUID plotOwner) {
        enter(player, plotOwner, player.rotationYaw);
    }

    public static void enter(EntityPlayerMP player, UUID plotOwner, float arrivalYaw) {
        enter(player, plotOwner, arrivalYaw, null);
    }

    /**
     * Enters the plot owned by {@code plotOwner}. {@code returnPoint} overrides the saved return
     * position; the Shroud Gateway uses the last position outside its threshold so the player
     * does not step back into the open portal when returning.
     */
    public static void enter(EntityPlayerMP player, UUID plotOwner, float arrivalYaw,
                             @Nullable StasisReturnData.ReturnPoint returnPoint) {
        StasisPlot plot = StasisPlots.getOrCreate(plotOwner);
        if (player.dimension != ModDimensions.STASIS_ID) {
            StasisReturnData data = returnData();
            if (data != null) {
                StasisReturnData.ReturnPoint point = returnPoint;
                if (point == null) {
                    point = new StasisReturnData.ReturnPoint(player.dimension, player.posX,
                            player.posY, player.posZ, arrivalYaw, 0.0F);
                }
                data.put(player.getUniqueID(), point);
            }
        }
        StasisPlots.enter(player, plot, arrivalYaw);
    }

    /**
     * Leaves Stasis and restores the saved return point, or the overworld spawn if none exists.
     * Returns false without consuming the point when no target world is available.
     */
    public static boolean leave(EntityPlayerMP player) {
        if (player.dimension != ModDimensions.STASIS_ID) return false;

        MinecraftServer server = player.getServer();
        if (server == null) return false;

        StasisReturnData data = returnData();
        StasisReturnData.ReturnPoint point = data == null ? null : data.get(player.getUniqueID());
        int dimension = point == null ? 0 : point.dimension;
        if (dimension == ModDimensions.STASIS_ID) dimension = 0;
        WorldServer target = server.getWorld(dimension);
        if (target == null) {
            dimension = 0;
            target = server.getWorld(0);
        }
        if (target == null) {
            NTMDoors.LOGGER.warn("Cannot return {} from Stasis: no target world",
                    player.getName());
            return false;
        }

        if (data != null) data.remove(player.getUniqueID());
        StasisPlots.leave(player);
        if (player.getRidingEntity() != null) player.dismountRidingEntity();

        final int targetDimension = dimension;
        final double x;
        final double y;
        final double z;
        final float returnYaw;
        final float returnPitch;
        if (point == null) {
            BlockPos spawn = target.getSpawnPoint();
            x = spawn.getX() + 0.5D;
            y = spawn.getY();
            z = spawn.getZ() + 0.5D;
            returnYaw = player.rotationYaw;
            returnPitch = player.rotationPitch;
        } else {
            x = point.x;
            y = point.y;
            z = point.z;
            returnYaw = point.yaw;
            returnPitch = point.pitch;
        }

        player.changeDimension(targetDimension, new ITeleporter() {
            @Override
            public void placeEntity(World world, Entity entity, float yawFromTeleporter) {
                entity.setLocationAndAngles(x, y, z, returnYaw, returnPitch);
            }
        });
        return true;
    }

    @Nullable
    private static StasisReturnData returnData() {
        WorldServer world = StasisPlots.stasisWorld();
        return world == null ? null : StasisReturnData.get(world);
    }
}
