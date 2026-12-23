// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.stress;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Test-only verification for the chain-link fence T/four-way junctions and the linked double
 * chain-link gates. Compiled into the stress mod only; never shipped in NTM Doors.
 */
public class CommandStressVerify extends CommandBase {

    private static final int GATE_Y = 5;
    private static final int FENCE_Y = 5;
    private static final int FENCE_Z = 34;
    private static final int START_X = 8;

    private static final String[] JUNCTION_BLOCKS = {
            "chain_link_fence_wide_t_junction",
            "chain_link_fence_wide_four_way_junction",
            "chain_link_fence_t_junction",
            "chain_link_fence_four_way_junction",
            "chain_link_fence_3x3_t_junction",
            "chain_link_fence_3x3_four_way_junction"
    };
    /** Every chain-link fence block that must be listed in the NTM Doors creative tab. */
    private static final String[] FENCE_BLOCKS = {
            "chain_link_fence", "chain_link_fence_inner_corner", "chain_link_fence_outer_corner",
            "chain_link_fence_1_by_2_left_beam", "chain_link_fence_1_by_2_right_beam",
            "chain_link_fence_wide", "chain_link_fence_wide_left_beam",
            "chain_link_fence_wide_right_beam", "chain_link_fence_2x2",
            "chain_link_fence_2x2_left_beam", "chain_link_fence_2x2_right_beam",
            "chain_link_fence_wide_inner_corner", "chain_link_fence_wide_outer_corner",
            "chain_link_fence_3x3", "chain_link_fence_3x3_left_beam",
            "chain_link_fence_3x3_right_beam", "chain_link_fence_3x3_inner_corner",
            "chain_link_fence_3x3_outer_corner", "chain_link_fence_3x1",
            "chain_link_fence_3x1_left_beam", "chain_link_fence_3x1_right_beam",
            "chain_link_fence_wide_t_junction", "chain_link_fence_wide_four_way_junction",
            "chain_link_fence_t_junction", "chain_link_fence_four_way_junction",
            "chain_link_fence_3x3_t_junction", "chain_link_fence_3x3_four_way_junction"
    };
    /** Footprint height in cells for each block in {@link #JUNCTION_BLOCKS}. */
    private static final int[] JUNCTION_HEIGHTS = {1, 1, 2, 2, 3, 3};

    private static final Queue<Task> QUEUE = new ConcurrentLinkedQueue<>();
    private static final List<String> LOG = new ArrayList<>();
    private static volatile String status = "idle";
    private static volatile String failure = "";

    private interface StepAction {
        String run() throws Exception;
    }

    private static final class Step {
        final int delay;
        final String name;
        final StepAction action;

        Step(int delay, String name, StepAction action) {
            this.delay = delay;
            this.name = name;
            this.action = action;
        }
    }

    private static final class Task {
        final WorldServer world;
        final Deque<Step> steps = new ArrayDeque<>();
        int wait;
        String current = "";

        Task(WorldServer world) {
            this.world = world;
        }

        void add(int delay, String name, StepAction action) {
            steps.add(new Step(delay, name, action));
        }

        boolean tick() {
            if (wait > 0) {
                wait--;
                return false;
            }
            Step step = steps.peek();
            if (step == null) return true;
            current = step.name;
            try {
                String line = step.action.run();
                if (line == null || line.isEmpty()) LOG.add("PASS " + step.name);
                else LOG.add("PASS " + step.name + ": " + line);
                steps.poll();
                if (!steps.isEmpty()) wait = steps.peek().delay;
            } catch (Throwable t) {
                failure = step.name + ": " + t;
                LOG.add("FAIL " + failure);
                steps.clear();
            }
            return steps.isEmpty();
        }
    }

    private static final class GateRow {
        final String label;
        final int z;
        final String[] blocks;
        final boolean[] mirrored;

        GateRow(String label, int z, String[] blocks, boolean[] mirrored) {
            this.label = label;
            this.z = z;
            this.blocks = blocks;
            this.mirrored = mirrored;
        }

        int size() {
            return blocks.length;
        }
    }

    @Override
    public String getName() {
        return "stressverify";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/stressverify <registry|creative|fences|gates|status>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length != 1) throw new CommandException(getUsage(sender));
        String mode = args[0];
        if ("status".equals(mode)) {
            sender.sendMessage(new TextComponentString("verify: " + getStatus()));
            synchronized (LOG) {
                for (String line : LOG) sender.sendMessage(new TextComponentString(line));
            }
            return;
        }
        if ("registry".equals(mode)) {
            for (String line : checkRegistry()) {
                sender.sendMessage(new TextComponentString("PASS registry: " + line));
            }
            return;
        }
        if ("creative".equals(mode)) {
            try {
                sender.sendMessage(new TextComponentString("PASS creative: " + checkCreativeTab()));
            } catch (CommandException e) {
                throw e;
            } catch (Exception e) {
                throw new CommandException("Creative tab check failed: " + e);
            }
            return;
        }
        if (!"fences".equals(mode) && !"gates".equals(mode)) {
            throw new CommandException(getUsage(sender));
        }
        WorldServer world = server.getWorld(0);
        if (world == null) throw new CommandException("The overworld is not loaded.");
        if (!QUEUE.isEmpty()) throw new CommandException("A verification task is already queued.");
        synchronized (LOG) {
            LOG.clear();
        }
        failure = "";
        Task task = new Task(world);
        if ("fences".equals(mode)) buildFenceSteps(task);
        else buildGateSteps(task);
        task.wait = task.steps.isEmpty() ? 0 : task.steps.peek().delay;
        QUEUE.add(task);
        status = "queued";
        sender.sendMessage(new TextComponentString("Queued verification: " + mode));
    }

    public static String getStatus() {
        return status + (failure.isEmpty() ? "" : " " + failure);
    }

    public static void tick() {
        Task task = QUEUE.peek();
        if (task == null) return;
        status = "running";
        if (task.tick()) {
            QUEUE.poll();
            status = failure.isEmpty() ? "done" : "error";
        }
    }

    // ------------------------------------------------------------ registry

    private static List<String> checkRegistry() throws CommandException {
        List<String> out = new ArrayList<>();
        String[] anchors = {
                "chain_link_fence",
                "chain_link_fence_3x1_right_beam",
                "chain_link_fence_gate",
                "chain_link_fence_gate_3x1_security"
        };
        int maxBlock = -1;
        int maxItem = -1;
        for (String id : anchors) {
            Block block = requireBlock(id);
            Item item = Item.getItemFromBlock(block);
            if (item == null) throw new CommandException("Missing item for " + id);
            int blockId = Block.getIdFromBlock(block);
            int itemId = Item.getIdFromItem(item);
            maxBlock = Math.max(maxBlock, blockId);
            maxItem = Math.max(maxItem, itemId);
            out.add(id + " block=" + blockId + " item=" + itemId);
        }
        int prevBlock = maxBlock;
        int prevItem = maxItem;
        for (String id : JUNCTION_BLOCKS) {
            Block block = requireBlock(id);
            Item item = Item.getItemFromBlock(block);
            if (item == null || item.getRegistryName() == null
                    || !item.getRegistryName().equals(block.getRegistryName())) {
                throw new CommandException("Missing or mismatched item for " + id);
            }
            int blockId = Block.getIdFromBlock(block);
            int itemId = Item.getIdFromItem(item);
            if (blockId <= prevBlock) {
                throw new CommandException("Block ID order broken at " + id + ": " + blockId + " <= " + prevBlock);
            }
            if (itemId <= prevItem) {
                throw new CommandException("Item ID order broken at " + id + ": " + itemId + " <= " + prevItem);
            }
            prevBlock = blockId;
            prevItem = itemId;
            out.add(id + " block=" + blockId + " item=" + itemId);
        }
        out.add("latest block=" + prevBlock + " item=" + prevItem);
        return out;
    }

    /** Every chain-link fence item must be listed exactly once in the NTM Doors creative tab. */
    private static String checkCreativeTab() throws Exception {
        Class<?> main = Class.forName("com.ntmdoors.NTMDoors");
        CreativeTabs tab = (CreativeTabs) main.getField("TAB").get(null);
        NonNullList<ItemStack> stacks = NonNullList.create();
        // Call the override through the anonymous tab class: dedicated-server runtimes strip the
        // client-only superclass method, but the mod's own override keeps the full fixed-order list.
        Method display = tab.getClass().getMethod("displayAllRelevantItems", NonNullList.class);
        display.setAccessible(true);
        display.invoke(tab, stacks);
        List<Item> present = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) present.add(stack.getItem());
        }
        List<String> missing = new ArrayList<>();
        List<String> duplicated = new ArrayList<>();
        int fenceCount = 0;
        Set<Item> checked = new HashSet<>();
        for (String id : FENCE_BLOCKS) {
            Block block = requireBlock(id);
            Item item = Item.getItemFromBlock(block);
            if (item == null) {
                missing.add(id + " (no item)");
                continue;
            }
            if (!checked.add(item)) continue;
            fenceCount++;
            int count = 0;
            for (Item entry : present) {
                if (entry == item) count++;
            }
            if (count == 0) missing.add(id);
            else if (count > 1) duplicated.add(id + " x" + count);
        }
        if (!missing.isEmpty()) {
            throw new CommandException("Creative tab is missing chain-link fences: " + missing);
        }
        if (!duplicated.isEmpty()) {
            throw new CommandException("Creative tab lists chain-link fences twice: " + duplicated);
        }
        return "all " + fenceCount + " chain-link fence items listed once in tab (" + stacks.size()
                + " stacks total)";
    }

    // ------------------------------------------------------------ fences

    private static void buildFenceSteps(final Task task) {
        final WorldServer world = task.world;
        final EntityPlayer fake = FakePlayerFactory.getMinecraft(world);

        task.add(0, "place six junction fences with their items", () -> {
            for (int i = 0; i < JUNCTION_BLOCKS.length; i++) {
                Block block = requireBlock(JUNCTION_BLOCKS[i]);
                BlockPos core = new BlockPos(START_X + i * 2, FENCE_Y, FENCE_Z);
                int height = JUNCTION_HEIGHTS[i];
                for (int dy = -1; dy <= height; dy++) {
                    world.setBlockState(core.up(dy), dy == -1 ? Blocks.STONE.getDefaultState()
                            : Blocks.AIR.getDefaultState(), 2);
                }
                Item item = Item.getItemFromBlock(block);
                if (!(item instanceof net.minecraft.item.ItemBlock)) {
                    throw new AssertionError(JUNCTION_BLOCKS[i] + " has no ItemBlock");
                }
                fake.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(item));
                EnumActionResult result = item.onItemUse(fake, world, core.down(), EnumHand.MAIN_HAND,
                        EnumFacing.UP, 0.5F, 1.0F, 0.5F);
                if (result != EnumActionResult.SUCCESS) {
                    throw new AssertionError("item placement failed for " + JUNCTION_BLOCKS[i] + ": " + result);
                }
                for (int dy = 0; dy < height; dy++) {
                    BlockPos cell = core.up(dy);
                    if (world.getBlockState(cell).getBlock() != block) {
                        throw new AssertionError(JUNCTION_BLOCKS[i] + " missing cell " + cell);
                    }
                }
                TileEntity coreTe = world.getTileEntity(core);
                if (coreTe == null || !"TileEntityChainLinkFence".equals(coreTe.getClass().getSimpleName())) {
                    throw new AssertionError(JUNCTION_BLOCKS[i] + " core TE is " + coreTe);
                }
                boolean partCells = "BlockChainLinkFence3x3".equals(block.getClass().getSimpleName());
                for (int dy = 1; dy < height; dy++) {
                    TileEntity part = world.getTileEntity(core.up(dy));
                    if (partCells) {
                        if (part == null || !"TileEntityChainLinkFencePart".equals(part.getClass().getSimpleName())) {
                            throw new AssertionError(JUNCTION_BLOCKS[i] + " cell " + dy + " TE is " + part);
                        }
                    } else if (part != null) {
                        throw new AssertionError(JUNCTION_BLOCKS[i] + " upper cell should have no TE: " + part);
                    }
                }
            }
            return JUNCTION_BLOCKS.length + " pieces";
        });

        task.add(0, "junction selection and collision shapes", () -> {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < JUNCTION_BLOCKS.length; i++) {
                Block block = requireBlock(JUNCTION_BLOCKS[i]);
                BlockPos core = new BlockPos(START_X + i * 2, FENCE_Y, FENCE_Z);
                int height = JUNCTION_HEIGHTS[i];
                boolean fourWay = JUNCTION_BLOCKS[i].contains("four_way");
                IBlockState coreState = world.getBlockState(core);
                AxisAlignedBB outline = block.getBoundingBox(coreState, world, core);
                double xExtent = outline.maxX - outline.minX;
                if (Math.abs(xExtent - 1.0D) > 1e-6 || Math.abs(outline.minX) > 1e-6
                        || Math.abs(outline.minY) > 1e-6 || Math.abs(outline.maxY - 1.0D) > 1e-6
                        || Math.abs(outline.minZ) > 1e-6) {
                    throw new AssertionError(JUNCTION_BLOCKS[i] + " outline X/Y " + outline);
                }
                double expectedMaxZ = fourWay ? 1.0D : 0.53125D;
                if (Math.abs(outline.maxZ - expectedMaxZ) > 1e-6) {
                    throw new AssertionError(JUNCTION_BLOCKS[i] + " outline Z " + outline
                            + " (stem must face north)");
                }
                double zExtent = outline.maxZ - outline.minZ;
                for (int dy = 0; dy < height; dy++) {
                    BlockPos cell = core.up(dy);
                    IBlockState state = world.getBlockState(cell);
                    List<AxisAlignedBB> boxes = new ArrayList<>();
                    block.addCollisionBoxToList(state, world, cell,
                            new AxisAlignedBB(cell).grow(2.0D), boxes, null, false);
                    if (boxes.isEmpty()) {
                        throw new AssertionError(JUNCTION_BLOCKS[i] + " has no collision boxes at " + cell);
                    }
                    for (AxisAlignedBB box : boxes) {
                        AxisAlignedBB local = box.offset(-cell.getX(), -cell.getY(), -cell.getZ());
                        if (local.minX < -1e-6 || local.maxX > 1.0D + 1e-6
                                || local.minY < -1e-6 || local.maxY > 1.0D + 1e-6
                                || local.minZ < -1e-6 || local.maxZ > 1.0D + 1e-6) {
                            throw new AssertionError(JUNCTION_BLOCKS[i] + " box outside cell: " + local);
                        }
                    }
                }
                sb.append(JUNCTION_BLOCKS[i]).append(" z=").append(String.format("%.5f", zExtent)).append(' ');
            }
            return sb.toString().trim();
        });

        task.add(0, "neighbor updates keep intact junctions", () -> {
            for (int i = 0; i < JUNCTION_BLOCKS.length; i++) {
                Block block = requireBlock(JUNCTION_BLOCKS[i]);
                BlockPos core = new BlockPos(START_X + i * 2, FENCE_Y, FENCE_Z);
                for (int dy = 0; dy < JUNCTION_HEIGHTS[i]; dy++) {
                    world.notifyNeighborsOfStateChange(core.up(dy), block, true);
                }
                for (int dy = 0; dy < JUNCTION_HEIGHTS[i]; dy++) {
                    if (world.getBlockState(core.up(dy)).getBlock() != block) {
                        throw new AssertionError(JUNCTION_BLOCKS[i] + " lost cell " + dy + " on neighbor update");
                    }
                }
            }
            return "all six survived";
        });

        task.add(0, "breaking one cell removes the whole junction", () -> {
            for (int i = 0; i < JUNCTION_BLOCKS.length; i++) {
                Block block = requireBlock(JUNCTION_BLOCKS[i]);
                BlockPos core = new BlockPos(START_X + i * 2, FENCE_Y, FENCE_Z);
                int height = JUNCTION_HEIGHTS[i];
                BlockPos breakPos = height == 1 ? core : height == 2 ? core.up() : core.up(1);
                world.destroyBlock(breakPos, false);
                for (int dy = 0; dy < height; dy++) {
                    BlockPos cell = core.up(dy);
                    if (world.getBlockState(cell).getBlock() != Blocks.AIR) {
                        throw new AssertionError(JUNCTION_BLOCKS[i] + " left " + world.getBlockState(cell)
                                + " at " + cell);
                    }
                }
            }
            return "all six dismantled cleanly";
        });
    }

    // ------------------------------------------------------------ gates

    private static GateRow[] gateRows() {
        String normal = "chain_link_fence_gate";
        String tall = "chain_link_fence_gate_3x1";
        return new GateRow[] {
                new GateRow("single", 8, new String[] {normal},
                        new boolean[] {false}),
                new GateRow("pair", 12, new String[] {normal, normal},
                        new boolean[] {true, false}),
                new GateRow("triple", 16, new String[] {normal, normal, normal},
                        new boolean[] {true, false, false}),
                new GateRow("quad", 20, new String[] {normal, normal, normal, normal},
                        new boolean[] {true, false, true, false}),
                new GateRow("3x1-pair", 24, new String[] {tall, tall},
                        new boolean[] {true, false}),
                new GateRow("mixed-normal-security", 28,
                        new String[] {normal, "chain_link_fence_gate_security"},
                        new boolean[] {false, false})
        };
    }

    private static void buildGateSteps(final Task task) {
        final WorldServer world = task.world;
        final EntityPlayer fake = FakePlayerFactory.getMinecraft(world);
        final GateRow[] rows = gateRows();

        task.add(0, "place gate rows with their items", () -> {
            for (GateRow row : rows) {
                for (int i = 0; i < row.size(); i++) {
                    Block block = requireBlock(row.blocks[i]);
                    BlockPos core = gatePos(row, i);
                    for (int dy = -1; dy <= 2; dy++) {
                        world.setBlockState(core.up(dy), dy == -1 ? Blocks.STONE.getDefaultState()
                                : Blocks.AIR.getDefaultState(), 2);
                    }
                    Item item = Item.getItemFromBlock(block);
                    fake.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(item));
                    EnumActionResult result = item.onItemUse(fake, world, core.down(), EnumHand.MAIN_HAND,
                            EnumFacing.UP, 0.5F, 1.0F, 0.5F);
                    if (result != EnumActionResult.SUCCESS) {
                        throw new AssertionError("place failed for " + row.blocks[i] + " at " + core + ": " + result);
                    }
                    if (world.getBlockState(core).getBlock() != block) {
                        throw new AssertionError("missing core for " + row.blocks[i] + " at " + core);
                    }
                }
            }
            return rows.length + " rows placed";
        });

        task.add(0, "hinge mirroring flags follow pair order", () -> {
            StringBuilder sb = new StringBuilder();
            for (GateRow row : rows) {
                boolean[] actual = mirroredLeaves(world, row);
                if (!Arrays.equals(actual, row.mirrored)) {
                    throw new AssertionError(row.label + " expected " + Arrays.toString(row.mirrored)
                            + " got " + Arrays.toString(actual));
                }
                sb.append(row.label).append('=').append(Arrays.toString(actual)).append(' ');
            }
            return sb.toString().trim();
        });

        // Single gate opens and closes on its own.
        addOpen(task, rows[0], 0, new String[] {"OPENING"});
        task.add(35, "single gate open", () -> {
            expectStates(world, rows[0], "OPEN");
            expectOpenLeaves(world, rows[0]);
            return "state OPEN, hinge side normal";
        });
        task.add(0, "toggle single gate closed", () -> {
            call(gateCore(world, gatePos(rows[0], 0)), "toggle");
            return null;
        });
        task.add(35, "single gate closed", () -> {
            expectStates(world, rows[0], "CLOSED");
            return "state CLOSED";
        });

        // Pair: toggling either leaf moves both, mirrored about the shared seam.
        addOpen(task, rows[1], 1, new String[] {"OPENING", "OPENING"});
        task.add(35, "pair opens from either leaf", () -> {
            expectStates(world, rows[1], "OPEN", "OPEN");
            expectOpenLeaves(world, rows[1]);
            return describeOpenBoxes(world, rows[1]);
        });
        task.add(0, "toggle pair closed from the mirrored leaf", () -> {
            call(gateCore(world, gatePos(rows[1], 0)), "toggle");
            return null;
        });
        task.add(35, "pair closes together", () -> {
            expectStates(world, rows[1], "CLOSED", "CLOSED");
            return "both CLOSED";
        });

        // Triple: all three move, leftover at the +X end keeps the normal hinge.
        addOpen(task, rows[2], 1, null);
        task.add(35, "triple row opens together", () -> {
            expectStates(world, rows[2], "OPEN", "OPEN", "OPEN");
            boolean[] actual = mirroredLeaves(world, rows[2]);
            if (!Arrays.equals(actual, rows[2].mirrored)) {
                throw new AssertionError("triple mirror flags changed while open: " + Arrays.toString(actual));
            }
            expectOpenLeaves(world, rows[2]);
            return describeOpenBoxes(world, rows[2]);
        });
        task.add(0, "toggle triple closed", () -> {
            call(gateCore(world, gatePos(rows[2], 0)), "toggle");
            return null;
        });
        task.add(35, "triple row closes together", () -> {
            expectStates(world, rows[2], "CLOSED", "CLOSED", "CLOSED");
            return "all CLOSED";
        });

        // Quad: two mirrored pairs, all four linked.
        addOpen(task, rows[3], 0, null);
        task.add(35, "quad row opens together", () -> {
            expectStates(world, rows[3], "OPEN", "OPEN", "OPEN", "OPEN");
            expectOpenLeaves(world, rows[3]);
            return describeOpenBoxes(world, rows[3]);
        });
        task.add(0, "toggle quad closed from the other end", () -> {
            call(gateCore(world, gatePos(rows[3], 3)), "toggle");
            return null;
        });
        task.add(35, "quad row closes together", () -> {
            expectStates(world, rows[3], "CLOSED", "CLOSED", "CLOSED", "CLOSED");
            return "all CLOSED";
        });

        // 3x1 gates share the same double-door rule.
        addOpen(task, rows[4], 1, null);
        task.add(35, "3x1 pair opens together", () -> {
            expectStates(world, rows[4], "OPEN", "OPEN");
            expectOpenLeaves(world, rows[4]);
            return describeOpenBoxes(world, rows[4]);
        });
        task.add(0, "toggle 3x1 pair closed", () -> {
            call(gateCore(world, gatePos(rows[4], 0)), "toggle");
            return null;
        });
        task.add(35, "3x1 pair closes together", () -> {
            expectStates(world, rows[4], "CLOSED", "CLOSED");
            return "both CLOSED";
        });

        // Normal and security variants never pair, so the security gate stays shut.
        addOpen(task, rows[5], 0, null);
        task.add(35, "normal gate does not drag the security gate", () -> {
            expectStates(world, rows[5], "OPEN", "CLOSED");
            boolean[] actual = mirroredLeaves(world, rows[5]);
            if (!Arrays.equals(actual, rows[5].mirrored)) {
                throw new AssertionError("mixed mirror flags: " + Arrays.toString(actual));
            }
            return "normal OPEN, security CLOSED";
        });
        task.add(0, "toggle normal gate closed", () -> {
            call(gateCore(world, gatePos(rows[5], 0)), "toggle");
            return null;
        });
        task.add(35, "mixed row settled", () -> {
            expectStates(world, rows[5], "CLOSED", "CLOSED");
            return "both CLOSED";
        });
    }

    private static void addOpen(Task task, final GateRow row, final int index, final String[] immediate) {
        task.add(0, row.label + " toggle leaf " + index, () -> {
            call(gateCore(task.world, gatePos(row, index)), "toggle");
            if (immediate != null) expectStates(task.world, row, immediate);
            return immediate == null ? null : Arrays.toString(immediate);
        });
    }

    private static BlockPos gatePos(GateRow row, int index) {
        return new BlockPos(START_X + index, GATE_Y, row.z);
    }

    private static TileEntity gateCore(WorldServer world, BlockPos pos) {
        TileEntity te = world.getTileEntity(pos);
        if (te == null || !"TileEntityDoorGeneric".equals(te.getClass().getSimpleName())) {
            throw new AssertionError("Missing gate core at " + pos + ": " + te);
        }
        return te;
    }

    private static boolean[] mirroredLeaves(WorldServer world, GateRow row) throws Exception {
        boolean[] actual = new boolean[row.size()];
        for (int i = 0; i < row.size(); i++) {
            actual[i] = Boolean.TRUE.equals(call(gateCore(world, gatePos(row, i)), "isMirroredLeaf"));
        }
        return actual;
    }

    private static void expectStates(WorldServer world, GateRow row, String... expected) throws Exception {
        for (int i = 0; i < row.size(); i++) {
            Object state = call(gateCore(world, gatePos(row, i)), "getState");
            if (!expected[i].equals(String.valueOf(state))) {
                throw new AssertionError(row.label + " gate " + i + " expected " + expected[i] + " got " + state);
            }
        }
    }

    private static void expectOpenLeaves(WorldServer world, GateRow row) throws Exception {
        for (int i = 0; i < row.size(); i++) {
            BlockPos pos = gatePos(row, i);
            AxisAlignedBB box = openLeafBox(world, pos);
            // getCollisionBoxes returns door-local boxes relative to the core's bottom centre.
            double minX = box.minX;
            double maxX = box.maxX;
            double maxZ = box.maxZ;
            if (maxZ < 0.9D) {
                throw new AssertionError(row.label + " gate " + i + " did not swing inward: maxZ=" + maxZ);
            }
            if (row.mirrored[i]) {
                if (maxX > -0.3D) {
                    throw new AssertionError(row.label + " gate " + i + " mirrored leaf is on the wrong side: x "
                            + minX + ".." + maxX);
                }
            } else if (minX < 0.3D) {
                throw new AssertionError(row.label + " gate " + i + " normal leaf is on the wrong side: x "
                        + minX + ".." + maxX);
            }
        }
    }

    private static String describeOpenBoxes(WorldServer world, GateRow row) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < row.size(); i++) {
            BlockPos pos = gatePos(row, i);
            AxisAlignedBB box = openLeafBox(world, pos);
            sb.append(i).append(row.mirrored[i] ? "M" : "N").append("(x ")
                    .append(String.format("%.2f..%.2f", box.minX, box.maxX))
                    .append(", z ").append(String.format("%.2f..%.2f", box.minZ,
                            box.maxZ)).append(") ");
        }
        return sb.toString().trim();
    }

    private static AxisAlignedBB openLeafBox(WorldServer world, BlockPos pos) throws Exception {
        Object result = call(gateCore(world, pos), "getCollisionBoxes", EnumFacing.NORTH);
        if (!(result instanceof AxisAlignedBB[])) {
            throw new AssertionError("getCollisionBoxes returned " + result);
        }
        AxisAlignedBB[] boxes = (AxisAlignedBB[]) result;
        if (boxes.length == 0) throw new AssertionError("No open collision boxes at " + pos);
        double minX = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (AxisAlignedBB box : boxes) {
            minX = Math.min(minX, box.minX);
            minZ = Math.min(minZ, box.minZ);
            maxX = Math.max(maxX, box.maxX);
            maxZ = Math.max(maxZ, box.maxZ);
        }
        return new AxisAlignedBB(minX, 0.0D, minZ, maxX, 1.0D, maxZ);
    }

    // ------------------------------------------------------------ helpers

    private static Block requireBlock(String id) throws CommandException {
        Block block = Block.getBlockFromName("ntmdoors:" + id);
        if (block == null) throw new CommandException("Unknown block: ntmdoors:" + id);
        return block;
    }

    private static Object call(Object target, String method, Object... args) throws Exception {
        for (Method m : target.getClass().getMethods()) {
            if (!m.getName().equals(method) || m.getParameterCount() != args.length) continue;
            Class<?>[] types = m.getParameterTypes();
            boolean matches = true;
            for (int i = 0; i < args.length; i++) {
                if (args[i] == null) {
                    if (types[i].isPrimitive()) matches = false;
                } else if (!wrap(types[i]).isInstance(args[i])) {
                    matches = false;
                }
            }
            if (matches) return m.invoke(target, args);
        }
        throw new NoSuchMethodException(target.getClass().getName() + "." + method + "/" + args.length);
    }

    private static Class<?> wrap(Class<?> type) {
        if (!type.isPrimitive()) return type;
        if (type == boolean.class) return Boolean.class;
        if (type == int.class) return Integer.class;
        if (type == float.class) return Float.class;
        if (type == double.class) return Double.class;
        return type;
    }
}
