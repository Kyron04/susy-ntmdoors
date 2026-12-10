// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.stress;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;

import java.util.Arrays;
import java.util.Locale;

/**
 * Reports the maximum and 95th percentile server tick duration, including the
 * once-per-second dampener controller scan that the mean TPS value hides.
 */
public class CommandStressMax extends CommandBase {

    @Override
    public String getName() {
        return "stressmax";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/stressmax <reset|report>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        if (args.length > 0 && "reset".equals(args[0])) {
            StressTestMod.resetTickStats();
            sender.sendMessage(new TextComponentString("Tick stats reset."));
            return;
        }
        long[] ticks = StressTestMod.snapshotTickStats();
        if (ticks.length == 0) {
            sender.sendMessage(new TextComponentString("No tick samples."));
            return;
        }
        long[] sorted = ticks.clone();
        Arrays.sort(sorted);
        long total = 0L;
        for (long tick : sorted) {
            total += tick;
        }
        double average = total / 1_000_000.0D / sorted.length;
        double maximum = sorted[sorted.length - 1] / 1_000_000.0D;
        int p95Index = Math.min(sorted.length - 1, (int)Math.ceil(sorted.length * 0.95D) - 1);
        double p95 = sorted[p95Index] / 1_000_000.0D;
        sender.sendMessage(new TextComponentString(String.format(Locale.ROOT,
                "ticks=%d avg=%.3fms p95=%.3fms max=%.3fms",
                sorted.length, average, p95, maximum)));
    }
}
