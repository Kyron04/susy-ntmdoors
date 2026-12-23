// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.stress;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Test-only fence placement command. Places valid multi-cell NTM Doors fence
 * pieces (including CORE/DUMMY states and part core links) in small batches on
 * the server thread so a mass placement never trips the watchdog.
 *
 * <p>Pieces are placed facing NORTH on a fixed 39-column by 60-row grid with
 * 3-block X spacing and 2-block Z spacing, which fits the 225 force-loaded
 * chunks of the stress script. Placements mirror the real item states:
 * 1x2 vertical columns, 1x2 wide panels, 1x2 wide corners, 2x2 panels, 3x3
 * panels/corners and 3x1 columns.</p>
 */
public class CommandStressFences extends CommandBase {

    private static final int NORTH_META = 2;
    private static final int COLUMNS = 39;
    private static final int MAX_ROWS = 60;
    private static final int SPACING_X = 3;
    private static final int SPACING_Z = 2;
    private static final int PIECES_PER_TICK = 8;

    private static final String[] ALL_PIECES = {
            "chain_link_fence",
            "chain_link_fence_inner_corner",
            "chain_link_fence_outer_corner",
            "chain_link_fence_1_by_2_left_beam",
            "chain_link_fence_1_by_2_right_beam",
            "chain_link_fence_wide",
            "chain_link_fence_wide_left_beam",
            "chain_link_fence_wide_right_beam",
            "chain_link_fence_wide_inner_corner",
            "chain_link_fence_wide_outer_corner",
            "chain_link_fence_2x2",
            "chain_link_fence_2x2_left_beam",
            "chain_link_fence_2x2_right_beam",
            "chain_link_fence_3x3",
            "chain_link_fence_3x3_left_beam",
            "chain_link_fence_3x3_right_beam",
            "chain_link_fence_3x3_inner_corner",
            "chain_link_fence_3x3_outer_corner",
            "chain_link_fence_3x1",
            "chain_link_fence_3x1_left_beam",
            "chain_link_fence_3x1_right_beam"
    };

    private static final Queue<PlacementTask> QUEUE = new ConcurrentLinkedQueue<>();
    private static final Map<Class<?>, Method> LINK_METHODS = new HashMap<>();
    private static volatile String status = "idle";
    private static volatile String message = "";

    @Override
    public String getName() {
        return "stressfences";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/stressfences <place all|heavy|3x3> <count> [x y z] | /stressfences status";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        if (args.length == 1 && "status".equals(args[0])) {
            sender.sendMessage(new TextComponentString(getStatus()));
            return;
        }
        if (args.length != 3 && args.length != 6) {
            throw new CommandException(getUsage(sender));
        }
        if (!"place".equals(args[0])) {
            throw new CommandException(getUsage(sender));
        }
        String profile = args[1];
        if (!"all".equals(profile) && !"heavy".equals(profile) && !"3x3".equals(profile)) {
            throw new CommandException("Unknown profile: " + profile);
        }
        int count = parseInt(args[2]);
        if (count <= 0 || count > COLUMNS * MAX_ROWS) {
            throw new CommandException("Count must be between 1 and " + (COLUMNS * MAX_ROWS));
        }
        int x0 = args.length == 6 ? parseInt(args[3]) : 8;
        int y0 = args.length == 6 ? parseInt(args[4]) : 4;
        int z0 = args.length == 6 ? parseInt(args[5]) : 8;
        WorldServer world = server.getWorld(0);
        if (world == null) {
            throw new CommandException("The overworld is not loaded.");
        }
        QUEUE.add(new PlacementTask(world, profile, count, x0, y0, z0));
        status = "queued";
        message = "";
        sender.sendMessage(new TextComponentString("Queued " + count + " fence pieces (" + profile + ")."));
    }

    public static String getStatus() {
        return message.isEmpty() ? status : status + " " + message;
    }

    /** Called at the start of each server tick by {@link StressTestMod}. */
    public static void tick() {
        PlacementTask task = QUEUE.peek();
        if (task == null) return;
        try {
            if (task.step()) {
                QUEUE.poll();
                status = "done placed=" + task.count;
                message = "";
            } else {
                status = "running placed=" + task.index;
                message = "";
            }
        } catch (Throwable t) {
            QUEUE.poll();
            status = "error";
            message = String.valueOf(t);
        }
    }

    private static Block block(String id) {
        Block b = Block.getBlockFromName("ntmdoors:" + id);
        if (b == null) throw new IllegalArgumentException("Unknown block: ntmdoors:" + id);
        return b;
    }

    private static void set(World world, BlockPos pos, Block block, int meta) {
        IBlockState state = block.getStateFromMeta(meta);
        world.setBlockState(pos, state, 2);
    }

    private static void notifyCell(World world, BlockPos pos, Block block) {
        world.notifyNeighborsOfStateChange(pos, block, true);
    }

    private static void linkPart(World world, BlockPos pos, BlockPos corePos) {
        TileEntity te = world.getTileEntity(pos);
        if (te == null) return;
        Method method = LINK_METHODS.get(te.getClass());
        if (method == null) {
            try {
                method = te.getClass().getMethod("setCorePos", BlockPos.class);
            } catch (NoSuchMethodException e) {
                return;
            }
            LINK_METHODS.put(te.getClass(), method);
        }
        try {
            method.invoke(te, corePos.toImmutable());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not link fence part at " + pos, e);
        }
    }

    private static void placeVertical(World world, BlockPos pos, String id) {
        Block b = block(id);
        BlockPos upper = pos.up();
        set(world, pos, b, NORTH_META);
        set(world, upper, b, NORTH_META | 4);
        notifyCell(world, pos, b);
        notifyCell(world, upper, b);
    }

    private static void placeWide(World world, BlockPos pos, String id) {
        Block b = block(id);
        BlockPos right = pos.west();
        set(world, pos, b, NORTH_META);
        set(world, right, b, NORTH_META | 4);
        notifyCell(world, pos, b);
        notifyCell(world, right, b);
    }

    private static void placeWideCorner(World world, BlockPos pos, String id) {
        Block b = block(id);
        set(world, pos, b, NORTH_META);
        notifyCell(world, pos, b);
    }

    private static void place2x2(World world, BlockPos pos, String id) {
        Block b = block(id);
        BlockPos[] cells = {pos, pos.west(), pos.up(), pos.west().up()};
        int[] metas = {NORTH_META, NORTH_META | 4, NORTH_META | 8, NORTH_META | 12};
        for (int i = 0; i < cells.length; i++) set(world, cells[i], b, metas[i]);
        for (BlockPos cell : cells) notifyCell(world, cell, b);
    }

    private static void place3x3Panel(World world, BlockPos pos, String id) {
        Block b = block(id);
        BlockPos[] cells = new BlockPos[9];
        int index = 0;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                cells[index++] = pos.add(-col, row, 0);
            }
        }
        set(world, pos, b, NORTH_META);
        for (int i = 1; i < cells.length; i++) set(world, cells[i], b, NORTH_META | 4);
        for (int i = 1; i < cells.length; i++) linkPart(world, cells[i], pos);
        for (BlockPos cell : cells) notifyCell(world, cell, b);
    }

    private static void place3TallColumn(World world, BlockPos pos, String id) {
        Block b = block(id);
        BlockPos[] cells = {pos, pos.up(), pos.up(2)};
        set(world, cells[0], b, NORTH_META);
        set(world, cells[1], b, NORTH_META | 4);
        set(world, cells[2], b, NORTH_META | 4);
        linkPart(world, cells[1], pos);
        linkPart(world, cells[2], pos);
        for (BlockPos cell : cells) notifyCell(world, cell, b);
    }

    private static void placePiece(World world, String profile, int index, BlockPos pos) {
        int choice;
        if ("heavy".equals(profile)) {
            choice = 13; // 3x3 straight panel
        } else if ("3x3".equals(profile)) {
            choice = 13 + (index % 5);
        } else {
            choice = index % ALL_PIECES.length;
        }
        String id = ALL_PIECES[choice];
        if (choice <= 4) {
            placeVertical(world, pos, id);
        } else if (choice <= 7) {
            placeWide(world, pos, id);
        } else if (choice <= 9) {
            placeWideCorner(world, pos, id);
        } else if (choice <= 12) {
            place2x2(world, pos, id);
        } else if (choice <= 15) {
            place3x3Panel(world, pos, id);
        } else {
            place3TallColumn(world, pos, id);
        }
    }

    private static final class PlacementTask {
        private final World world;
        private final String profile;
        private final int count;
        private final int x0;
        private final int y0;
        private final int z0;
        private int index;

        private PlacementTask(World world, String profile, int count, int x0, int y0, int z0) {
            this.world = world;
            this.profile = profile;
            this.count = count;
            this.x0 = x0;
            this.y0 = y0;
            this.z0 = z0;
        }

        private boolean step() {
            int end = Math.min(count, index + PIECES_PER_TICK);
            for (; index < end; index++) {
                int col = index % COLUMNS;
                int row = index / COLUMNS;
                BlockPos pos = new BlockPos(
                        x0 + col * SPACING_X,
                        y0,
                        z0 + row * SPACING_Z);
                placePiece(world, profile, index, pos);
            }
            return index >= count;
        }
    }
}
