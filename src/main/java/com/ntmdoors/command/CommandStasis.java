// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.command;

import com.ntmdoors.world.ModDimensions;
import com.ntmdoors.world.StasisTransit;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;

import java.util.UUID;

/**
 * Debug command for entering and leaving Stasis. The placeholder doors use the same transit path,
 * so return points recorded by either entry method survive a server restart.
 */
public final class CommandStasis extends CommandBase {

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
            returnToWorld(player, sender);
        } else {
            enterPlot(player, player.getUniqueID(), sender, false);
        }
    }

    private static void enterPlot(EntityPlayerMP player, UUID owner, ICommandSender sender,
                                  boolean alreadyInside) throws CommandException {
        try {
            StasisTransit.enter(player, owner);
        } catch (IllegalStateException e) {
            throw new CommandException(e.getMessage());
        }
        sender.sendMessage(new TextComponentString(
                alreadyInside ? "Moved to Stasis plot." : "Entered Stasis."));
    }

    private static void returnToWorld(EntityPlayerMP player, ICommandSender sender)
            throws CommandException {
        if (!StasisTransit.leave(player)) {
            throw new CommandException("Could not return from Stasis.");
        }
        sender.sendMessage(new TextComponentString("Returned from Stasis."));
    }
}
