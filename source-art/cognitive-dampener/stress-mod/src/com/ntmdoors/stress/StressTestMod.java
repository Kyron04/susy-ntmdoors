// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.stress;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeChunkManager.Ticket;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Arrays;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Test-only mod for the Cognitive Dampener benchmark. It is not part of the
 * NTM Doors jar; the stress script compiles it into run/mods.
 */
@Mod(modid = StressTestMod.MODID, name = "NTM Doors Stress", version = "1.0",
        acceptableRemoteVersions = "*")
public class StressTestMod {

    public static final String MODID = "ntmdoorsstress";

    private static final long[] TICK_NANOS = new long[200];
    private static final Queue<FillTask> FILL_QUEUE = new ConcurrentLinkedQueue<>();
    private static int tickIndex;
    private static int tickCount;
    private static long tickStartNanos;
    private static volatile String fillStatus = "idle";
    private static volatile String fillMessage = "";

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ForgeChunkManager.setForcedChunkLoadingCallback(this, (tickets, world) -> {
            for (Ticket ticket : tickets) {
                ForgeChunkManager.releaseTicket(ticket);
            }
        });
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandStressChunk());
        event.registerServerCommand(new CommandStressFill());
        event.registerServerCommand(new CommandStressMax());
        event.registerServerCommand(new CommandStressFences());
        event.registerServerCommand(new CommandStressVerify());
        event.registerServerCommand(new CommandVerifyArmorCage());
    }

    public static void queueFill(World world, int x1, int y1, int z1, int x2, int y2, int z2,
                                 String blockName) {
        Block block = Block.getBlockFromName(blockName);
        if (block == null) {
            throw new IllegalArgumentException("Unknown block: " + blockName);
        }
        FILL_QUEUE.add(new FillTask(world, x1, y1, z1, x2, y2, z2, block.getDefaultState()));
        fillStatus = "queued";
        fillMessage = "";
    }

    public static String getFillStatus() {
        return fillMessage.isEmpty() ? fillStatus : fillStatus + " " + fillMessage;
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            tickStartNanos = System.nanoTime();
            FillTask task = FILL_QUEUE.peek();
            if (task != null) {
                try {
                    if (task.step()) {
                        FILL_QUEUE.poll();
                        fillStatus = "done";
                    } else {
                        fillStatus = "running";
                    }
                } catch (Throwable t) {
                    FILL_QUEUE.poll();
                    fillStatus = "error";
                    fillMessage = String.valueOf(t);
                }
            }
            CommandStressFences.tick();
            CommandStressVerify.tick();
            return;
        }
        if (tickStartNanos == 0L) {
            return;
        }
        long duration = System.nanoTime() - tickStartNanos;
        synchronized (TICK_NANOS) {
            TICK_NANOS[tickIndex] = duration;
            tickIndex = (tickIndex + 1) % TICK_NANOS.length;
            if (tickCount < TICK_NANOS.length) {
                tickCount++;
            }
        }
    }

    public static void resetTickStats() {
        synchronized (TICK_NANOS) {
            Arrays.fill(TICK_NANOS, 0L);
            tickIndex = 0;
            tickCount = 0;
        }
    }

    public static long[] snapshotTickStats() {
        synchronized (TICK_NANOS) {
            long[] result = new long[tickCount];
            for (int i = 0; i < tickCount; i++) {
                int index = (tickIndex - tickCount + i + TICK_NANOS.length) % TICK_NANOS.length;
                result[i] = TICK_NANOS[index];
            }
            return result;
        }
    }

    private static final class FillTask {

        private final World world;
        private final int x1;
        private final int y1;
        private final int z1;
        private final int x2;
        private final int y2;
        private final int z2;
        private final IBlockState state;
        private int nextY;

        private FillTask(World world, int x1, int y1, int z1, int x2, int y2, int z2,
                         IBlockState state) {
            this.world = world;
            this.x1 = Math.min(x1, x2);
            this.y1 = Math.min(y1, y2);
            this.z1 = Math.min(z1, z2);
            this.x2 = Math.max(x1, x2);
            this.y2 = Math.max(y1, y2);
            this.z2 = Math.max(z1, z2);
            this.state = state;
            this.nextY = this.y1;
        }

        private boolean step() {
            int yEnd = Math.min(nextY + 127, y2);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int y = nextY; y <= yEnd; y++) {
                for (int x = x1; x <= x2; x++) {
                    for (int z = z1; z <= z2; z++) {
                        pos.setPos(x, y, z);
                        world.setBlockState(pos, state, 2);
                    }
                }
            }
            nextY = yEnd + 1;
            return nextY > y2;
        }
    }
}
