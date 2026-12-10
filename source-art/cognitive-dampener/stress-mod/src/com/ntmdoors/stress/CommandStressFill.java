// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.stress;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;

/**
 * Queues a server-thread fill so RCON never modifies the world while the
 * server tick is iterating loaded tile entities.
 */
public class CommandStressFill extends CommandBase {

    @Override
    public String getName() {
        return "stressfill";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/stressfill <x1> <y1> <z1> <x2> <y2> <z2> <block> | /stressfill status";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        if (args.length == 1 && "status".equals(args[0])) {
            sender.sendMessage(new TextComponentString(StressTestMod.getFillStatus()));
            return;
        }
        if (args.length != 7) {
            throw new CommandException(getUsage(sender));
        }
        int x1 = parseInt(args[0]);
        int y1 = parseInt(args[1]);
        int z1 = parseInt(args[2]);
        int x2 = parseInt(args[3]);
        int y2 = parseInt(args[4]);
        int z2 = parseInt(args[5]);
        WorldServer world = server.getWorld(0);
        if (world == null) {
            throw new CommandException("The overworld is not loaded.");
        }
        try {
            StressTestMod.queueFill(world, x1, y1, z1, x2, y2, z2, args[6]);
        } catch (IllegalArgumentException e) {
            throw new CommandException(e.getMessage());
        }
        sender.sendMessage(new TextComponentString("Queued fill."));
    }
}
