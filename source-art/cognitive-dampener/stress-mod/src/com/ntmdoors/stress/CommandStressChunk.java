// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.stress;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeChunkManager.Ticket;
import net.minecraftforge.common.ForgeChunkManager.Type;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

import java.util.ArrayList;
import java.util.List;

/**
 * Test-only chunk ticket command. Forge's chunk manager keeps the requested
 * chunks in the ticking set even with no players online.
 */
public class CommandStressChunk extends CommandBase {

    private static final List<Ticket> TICKETS = new ArrayList<>();

    @Override
    public String getName() {
        return "stresschunk";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/stresschunk <force|release> <chunkX> <chunkZ> [radius]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        if (args.length < 3) {
            throw new CommandException(getUsage(sender));
        }
        String action = args[0];
        int chunkX = parseInt(args[1]);
        int chunkZ = parseInt(args[2]);
        int radius = args.length >= 4 ? parseInt(args[3]) : 0;
        WorldServer world = server.getWorld(0);
        if (world == null) {
            throw new CommandException("The overworld is not loaded.");
        }

        if ("force".equals(action)) {
            releaseTickets();
            int forced = 0;
            for (int x = chunkX - radius; x <= chunkX + radius; x++) {
                for (int z = chunkZ - radius; z <= chunkZ + radius; z++) {
                    Ticket ticket = lastTicketWithRoom();
                    if (ticket == null) {
                        ModContainer container = Loader.instance().getIndexedModList()
                                .get(StressTestMod.MODID);
                        if (container == null) {
                            throw new CommandException("Stress test mod container not found.");
                        }
                        ticket = ForgeChunkManager.requestTicket(container.getMod(), world,
                                Type.NORMAL);
                        if (ticket == null) {
                            throw new CommandException("Could not request a chunk ticket.");
                        }
                        TICKETS.add(ticket);
                    }
                    ForgeChunkManager.forceChunk(ticket, new ChunkPos(x, z));
                    forced++;
                }
            }
            sender.sendMessage(new TextComponentString(
                    "Forced " + forced + " chunk(s) in " + TICKETS.size() + " ticket(s)."));
        } else if ("release".equals(action)) {
            releaseTickets();
            sender.sendMessage(new TextComponentString("Released stress chunk tickets."));
        } else {
            throw new CommandException(getUsage(sender));
        }
    }

    private static Ticket lastTicketWithRoom() {
        if (TICKETS.isEmpty()) {
            return null;
        }
        Ticket ticket = TICKETS.get(TICKETS.size() - 1);
        return ticket.getChunkList().size() < ticket.getMaxChunkListDepth() ? ticket : null;
    }

    private static void releaseTickets() {
        for (Ticket ticket : TICKETS) {
            ForgeChunkManager.releaseTicket(ticket);
        }
        TICKETS.clear();
    }
}
