// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.command;

import com.ntmdoors.world.ModDimensions;
import com.ntmdoors.world.StasisPlot;
import com.ntmdoors.world.StasisPlots;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ITeleporter;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Temporary admin command for inspecting Stasis before the door system exists. Running it in
 * the world enters the player's own plot; running it in Stasis returns them to where they came
 * from. {@code /stasis visit <player>} enters another player's plot, which is the tailgating
 * test: crossing that plot's boundary must return the visitor to the owner's center, not to
 * their own cell.
 */
public final class CommandStasis extends CommandBase {

    private static final Map<UUID, ReturnPoint> RETURNS = new HashMap<>();

    @Override
    public String getName() {
        return "stasis";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/stasis [visit <player>]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        boolean inStasis = player.dimension == ModDimensions.STASIS_ID;

        if (args.length > 0 && "visit".equalsIgnoreCase(args[0])) {
            if (args.length < 2) {
                throw new CommandException("Usage: /stasis visit <player>");
            }
            EntityPlayerMP target = getPlayer(server, sender, args[1]);
            enterPlot(player, target.getUniqueID(), sender, inStasis);
            return;
        }

        if (inStasis) {
            returnToWorld(server, player, sender);
        } else {
            enterPlot(player, player.getUniqueID(), sender, false);
        }
    }

    private static void enterPlot(EntityPlayerMP player, UUID owner, ICommandSender sender,
                                  boolean alreadyInside) throws CommandException {
        if (!alreadyInside) {
            RETURNS.put(player.getUniqueID(), new ReturnPoint(player.dimension,
                    player.posX, player.posY, player.posZ));
        }

        StasisPlot plot;
        try {
            plot = StasisPlots.getOrCreate(owner);
        } catch (IllegalStateException e) {
            throw new CommandException(e.getMessage());
        }

        StasisPlots.enter(player, plot);
        sender.sendMessage(new TextComponentString(
                alreadyInside ? "Moved to Stasis plot." : "Entered Stasis."));
    }

    private static void returnToWorld(MinecraftServer server, EntityPlayerMP player,
                                      ICommandSender sender) {
        StasisPlots.leave(player);

        ReturnPoint point = RETURNS.remove(player.getUniqueID());
        int dimension = point == null ? 0 : point.dimension;
        WorldServer target = server.getWorld(dimension);
        if (target == null) {
            dimension = 0;
            target = server.getWorld(0);
        }

        final int targetDimension = dimension;
        final double x;
        final double y;
        final double z;
        if (point == null) {
            BlockPos spawn = target.getSpawnPoint();
            x = spawn.getX() + 0.5D;
            y = spawn.getY();
            z = spawn.getZ() + 0.5D;
        } else {
            x = point.x;
            y = point.y;
            z = point.z;
        }

        player.changeDimension(targetDimension, new ITeleporter() {
            @Override
            public void placeEntity(World world, Entity entity, float yaw) {
                entity.setLocationAndAngles(x, y, z, yaw, entity.rotationPitch);
            }
        });
        sender.sendMessage(new TextComponentString("Returned from Stasis."));
    }

    private static final class ReturnPoint {
        final int dimension;
        final double x;
        final double y;
        final double z;

        ReturnPoint(int dimension, double x, double y, double z) {
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }
}
