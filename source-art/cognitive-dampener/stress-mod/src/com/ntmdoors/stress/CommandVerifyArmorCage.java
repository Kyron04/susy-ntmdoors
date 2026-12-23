// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.stress;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Test-only verification for the decorative Armor Cage Ramp and Black Mesa Approved Armor Cage.
 * Compiled into the stress mod only; never shipped in NTM Doors. Runs synchronously on the server
 * thread against the real item placement, collision, selection, tile-entity sync and dismantle
 * code paths and reports PASS lines to the command sender.
 */
public class CommandVerifyArmorCage extends CommandBase {

    private static final String CAGE_ID = "black_mesa_approved_armor_cage";
    private static final String RAMP_ID = "armor_cage_ramp";
    private static final int BASE_X = 16;
    private static final int BASE_Y = 5;
    private static final int BASE_Z = 8;
    private static final int PAIR_SPACING = 8;
    private static final float[] YAWS = {0F, 90F, 180F, -90F};
    private static final EnumFacing[] FACINGS = {
            EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST
    };
    private static final int[][] CAGE_OFFSETS = buildCageOffsets();
    private static final int[][] WALL_CAGE_OFFSETS = buildWallCageOffsets();
    private static final int[][] RAMP_OFFSETS = {
            {0, 0, 0}, {0, 1, 0}, {0, 0, -1}, {0, 1, -1}
    };

    private final List<String> passed = new ArrayList<>();

    @Override
    public String getName() {
        return "verifyarmor";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/verifyarmor";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        WorldServer world = server.getWorld(0);
        if (world == null) throw new CommandException("The overworld is not loaded.");
        passed.clear();
        try {
            Block cage = requireBlock(CAGE_ID);
            Block ramp = requireBlock(RAMP_ID);
            runPhase("registry/tab", () -> checkRegistryAndTab(cage, ramp));
            runPhase("lang", this::checkLang);
            runPhase("clearArea", () -> clearArea(world));
            BlockPos[] cores = new BlockPos[YAWS.length];
            BlockPos[] rampCores = new BlockPos[YAWS.length];
            runPhase("placeAll", () -> placeAll(world, cage, ramp, cores, rampCores));
            runPhase("structures", () -> checkStructures(world, cage, ramp, cores, rampCores));
            runPhase("nbtSync", () -> checkNbtSync(world, cores, rampCores));
            runPhase("rayTrace", () -> checkRayTraceSafety(world, cage, ramp, cores, rampCores));
            runPhase("cageCollision", () -> checkCageCollision(world, cage, cores));
            runPhase("accessControl", () -> checkAccessControl(world, cage, cores));
            runPhase("stand", () -> checkStandAndLight(world, cage, cores[0], FACINGS[0],
                    FakePlayerFactory.getMinecraft(world)));
            runPhase("rampCollision", () -> checkRampCollision(world, ramp, cores, rampCores));
            runPhase("wallCage", () -> checkWallCage(world,
                    requireBlock("black_mesa_approved_armor_cage_wall_mount"),
                    FakePlayerFactory.getMinecraft(world), otherFake(world)));
            runPhase("placementRejected", () -> checkPlacementRejected(world, cage, ramp, cores, rampCores));
            runPhase("neighborUpdates", () -> checkNeighborUpdates(world, cage, ramp, cores, rampCores));
            runPhase("breaker", () -> checkBreaker(world, cage, ramp, cores[3], rampCores[3], FACINGS[3],
                    FakePlayerFactory.getMinecraft(world), otherFake(world)));
            runPhase("dismantleDrops", () -> checkDismantleAndDrops(world, cage, ramp, cores, rampCores));
        } catch (CommandException e) {
            throw e;
        } catch (Throwable t) {
            throw new CommandException("FAIL armor-cage verification: " + t);
        }
        for (String line : passed) {
            sender.sendMessage(new TextComponentString("PASS armor: " + line));
        }
        sender.sendMessage(new TextComponentString("verify: done"));
    }

    private interface Phase {
        void run() throws Exception;
    }

    private static void runPhase(String name, Phase phase) throws Exception {
        try {
            phase.run();
        } catch (Throwable t) {
            StackTraceElement[] trace = t.getStackTrace();
            String where = trace.length > 0 ? " at " + trace[0] : "";
            throw new AssertionError("[" + name + "] " + t + where, t);
        }
    }

    // ------------------------------------------------------------ registry, tab, lang

    private void checkRegistryAndTab(Block cage, Block ramp) throws Exception {
        Item cageItem = Item.getItemFromBlock(cage);
        Item rampItem = Item.getItemFromBlock(ramp);
        Block wallCage = requireBlock("black_mesa_approved_armor_cage_wall_mount");
        Item wallCageItem = Item.getItemFromBlock(wallCage);
        if (cageItem == null || rampItem == null || wallCageItem == null) {
            throw new AssertionError("missing cage/ramp/wall mount item");
        }
        if (!new ResourceLocation("ntmdoors", CAGE_ID).equals(cage.getRegistryName())
                || !new ResourceLocation("ntmdoors", CAGE_ID).equals(cageItem.getRegistryName())
                || !new ResourceLocation("ntmdoors", RAMP_ID).equals(ramp.getRegistryName())
                || !new ResourceLocation("ntmdoors", RAMP_ID).equals(rampItem.getRegistryName())
                || !new ResourceLocation("ntmdoors", "black_mesa_approved_armor_cage_wall_mount")
                        .equals(wallCage.getRegistryName())
                || !new ResourceLocation("ntmdoors", "black_mesa_approved_armor_cage_wall_mount")
                        .equals(wallCageItem.getRegistryName())) {
            throw new AssertionError("registry name mismatch");
        }
        int cageBlockId = Block.getIdFromBlock(cage);
        int rampBlockId = Block.getIdFromBlock(ramp);
        int wallBlockId = Block.getIdFromBlock(wallCage);
        int cageItemId = Item.getIdFromItem(cageItem);
        int rampItemId = Item.getIdFromItem(rampItem);
        int wallItemId = Item.getIdFromItem(wallCageItem);
        if (rampBlockId + 1 != cageBlockId || cageBlockId + 1 != wallBlockId
                || rampItemId + 1 != cageItemId || cageItemId + 1 != wallItemId) {
            throw new AssertionError("ramp, cage and wall mount must be appended in order: blocks "
                    + rampBlockId + "," + cageBlockId + "," + wallBlockId + " items "
                    + rampItemId + "," + cageItemId + "," + wallItemId);
        }
        int maxModBlock = -1;
        for (Block block : Block.REGISTRY) {
            ResourceLocation name = block.getRegistryName();
            if (name != null && "ntmdoors".equals(name.getNamespace())) {
                maxModBlock = Math.max(maxModBlock, Block.getIdFromBlock(block));
            }
        }
        int maxModItem = -1;
        for (Item item : Item.REGISTRY) {
            ResourceLocation name = item.getRegistryName();
            if (name != null && "ntmdoors".equals(name.getNamespace())) {
                maxModItem = Math.max(maxModItem, Item.getIdFromItem(item));
            }
        }
        if (maxModBlock != wallBlockId || maxModItem != wallItemId) {
            throw new AssertionError("wall mount cage must be the newest ntmdoors block/item; max block="
                    + maxModBlock + " wall=" + wallBlockId + " max item=" + maxModItem + " wall=" + wallItemId);
        }
        passed.add("registry appended ramp, cage then wall mount block=" + rampBlockId + ","
                + cageBlockId + "," + wallBlockId + " item=" + rampItemId + "," + cageItemId
                + "," + wallItemId);

        Class<?> main = Class.forName("com.ntmdoors.NTMDoors");
        CreativeTabs tab = (CreativeTabs) main.getField("TAB").get(null);
        NonNullList<ItemStack> stacks = NonNullList.create();
        Method display = tab.getClass().getMethod("displayAllRelevantItems", NonNullList.class);
        display.setAccessible(true);
        display.invoke(tab, stacks);
        int cageIndex = -1, rampIndex = -1, grillIndex = -1, wallIndex = -1;
        int cageCount = 0, rampCount = 0, wallCount = 0;
        Item grillItem = Item.getItemFromBlock(requireBlock("emancipation_grill_horizontal"));
        for (int i = 0; i < stacks.size(); i++) {
            Item item = stacks.get(i).getItem();
            if (item == cageItem) { cageIndex = i; cageCount++; }
            if (item == wallCageItem) { wallIndex = i; wallCount++; }
            if (item == rampItem) { rampIndex = i; rampCount++; }
            if (item == grillItem) grillIndex = i;
        }
        if (cageCount != 1 || rampCount != 1 || wallCount != 1) {
            throw new AssertionError("tab counts cage=" + cageCount + " wall=" + wallCount
                    + " ramp=" + rampCount);
        }
        if (grillIndex < 0 || cageIndex != grillIndex + 1 || wallIndex != cageIndex + 1) {
            throw new AssertionError("cage and wall mount should sit next to the grills: grillIndex="
                    + grillIndex + " cageIndex=" + cageIndex + " wallIndex=" + wallIndex);
        }
        if (rampIndex != stacks.size() - 1) {
            throw new AssertionError("ramp should be the last tab entry: rampIndex=" + rampIndex
                    + " size=" + stacks.size());
        }
        passed.add("creative tab cage then wall mount after horizontal grill at " + cageIndex
                + "," + wallIndex + ", ramp last at " + rampIndex);
    }

    private void checkLang() throws Exception {
        InputStream in = CommandVerifyArmorCage.class.getClassLoader()
                .getResourceAsStream("assets/ntmdoors/lang/en_us.lang");
        if (in == null) throw new AssertionError("en_us.lang is not on the runtime classpath");
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) text.append(line).append('\n');
        }
        String lang = text.toString();
        String[] required = {
                "tile.ntmdoors.armor_cage_ramp.name=Armor Cage Ramp",
                "tile.ntmdoors.black_mesa_approved_armor_cage.name=Black Mesa Approved Armor Cage",
                "tile.ntmdoors.black_mesa_approved_armor_cage_wall_mount.name="
                        + "Black Mesa Approved Armor Cage (Wall Mount)",
                "tile.ntmdoors.black_mesa_approved_armor_cage.tooltip="
                        + "Secure your armor in a glorified armor stand inspired by the BMRF",
                "ntmdoors.msg.armor_cage_redstone_enabled=Armor cage: Redstone function enabled",
                "ntmdoors.msg.bind_cage_open=The armor cage must be closed to bind it"
        };
        for (String line : required) {
            if (!lang.contains(line)) throw new AssertionError("lang line missing: " + line);
        }
        passed.add("lang names and cage tooltip present and exact");
    }

    // ------------------------------------------------------------ placement

    private void clearArea(WorldServer world) {
        for (int x = 8; x <= 24; x++) {
            for (int y = 4; y <= 11; y++) {
                for (int z = 2; z <= 56; z++) {
                    world.setBlockState(new BlockPos(x, y, z), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
    }

    private void placeAll(WorldServer world, Block cage, Block ramp, BlockPos[] cores,
                          BlockPos[] rampCores) throws Exception {
        for (int i = 0; i < YAWS.length; i++) {
            BlockPos core = new BlockPos(BASE_X, BASE_Y, BASE_Z + i * PAIR_SPACING);
            EnumFacing facing = FACINGS[i];
            cores[i] = core;
            rampCores[i] = core.offset(facing, 2);
            world.setBlockState(core.down(), Blocks.STONE.getDefaultState(), 2);
            world.setBlockState(rampCores[i].down(), Blocks.STONE.getDefaultState(), 2);
            if (!placeItem(world, cage, core, YAWS[i])) {
                throw new AssertionError("cage placement failed for facing " + facing);
            }
            if (!placeItem(world, ramp, rampCores[i], YAWS[i])) {
                throw new AssertionError("ramp placement failed for facing " + facing);
            }
        }
        passed.add("placed 4 rotated cage+ramp pairs in one click each (item consumed)");
    }

    private static boolean placeItem(WorldServer world, Block block, BlockPos core, float yaw) {
        Item item = Item.getItemFromBlock(block);
        EntityPlayer fake = FakePlayerFactory.getMinecraft(world);
        fake.rotationYaw = yaw;
        fake.rotationPitch = 0F;
        fake.capabilities.allowEdit = true;
        fake.capabilities.isCreativeMode = false;
        ItemStack stack = new ItemStack(item);
        fake.setHeldItem(EnumHand.MAIN_HAND, stack);
        EnumActionResult result = item.onItemUse(fake, world, core.down(), EnumHand.MAIN_HAND,
                EnumFacing.UP, 0.5F, 1.0F, 0.5F);
        return result == EnumActionResult.SUCCESS && fake.getHeldItem(EnumHand.MAIN_HAND).isEmpty();
    }

    private void checkStructures(WorldServer world, Block cage, Block ramp, BlockPos[] cores,
                                 BlockPos[] rampCores) throws Exception {
        for (int i = 0; i < cores.length; i++) {
            EnumFacing facing = FACINGS[i];
            BlockPos core = cores[i];
            for (int[] o : CAGE_OFFSETS) {
                boolean isCore = o[0] == 0 && o[1] == 0 && o[2] == 0;
                BlockPos pos = cellPos(core, facing, o[0], o[1], o[2]);
                checkCell(world, cage, pos, facing, isCore, core);
            }
            BlockPos rampCore = rampCores[i];
            for (int c = 0; c < RAMP_OFFSETS.length; c++) {
                int[] o = RAMP_OFFSETS[c];
                BlockPos pos = cellPos(rampCore, facing, o[0], o[1], o[2]);
                checkCell(world, ramp, pos, facing, c == 0, rampCore);
            }
        }
        passed.add("all 4x45 cage cells and 4x4 ramp cells have correct CORE/DUMMY states, facing, TEs and core links");
    }

    private static void checkCell(WorldServer world, Block block, BlockPos pos, EnumFacing facing,
                                  boolean expectCore, BlockPos core) throws Exception {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != block) {
            throw new AssertionError("missing " + block.getRegistryName() + " at " + pos + ": " + state);
        }
        int meta = block.getMetaFromState(state);
        if ((meta & 3) != facing.getHorizontalIndex()) {
            throw new AssertionError("wrong facing meta at " + pos + ": " + meta + " expected " + facing);
        }
        boolean dummy = (meta & 4) != 0;
        if (dummy == expectCore) {
            throw new AssertionError("wrong CORE/DUMMY at " + pos + ": meta=" + meta);
        }
        TileEntity te = world.getTileEntity(pos);
        if (expectCore) {
            if (te == null || !"TileEntityArmorCage".equals(te.getClass().getSimpleName())) {
                throw new AssertionError("core TE at " + pos + " is " + te);
            }
        } else {
            if (te == null || !"TileEntityArmorCagePart".equals(te.getClass().getSimpleName())) {
                throw new AssertionError("dummy TE at " + pos + " is " + te);
            }
            Object linked = te.getClass().getMethod("getCorePos").invoke(te);
            if (!(linked instanceof BlockPos) || !linked.equals(core)) {
                throw new AssertionError("dummy at " + pos + " links " + linked + " expected " + core);
            }
        }
    }

    private void checkNbtSync(WorldServer world, BlockPos[] cores, BlockPos[] rampCores) throws Exception {
        BlockPos cageCore = cores[0];
        BlockPos dummy = cellPos(cageCore, FACINGS[0], 1, 2, -1);
        TileEntity part = world.getTileEntity(dummy);
        if (part == null) throw new AssertionError("missing dummy TE for NBT check");
        NBTTagCompound tag = part.writeToNBT(new NBTTagCompound());
        if (!tag.hasKey("core")) throw new AssertionError("dummy NBT missing core link");
        NBTTagCompound update = part.getUpdateTag();
        if (update == null || !update.hasKey("core")) throw new AssertionError("dummy update tag missing core");
        SPacketUpdateTileEntity packet = part.getUpdatePacket();
        if (packet == null) throw new AssertionError("dummy update packet missing");
        java.lang.reflect.Field nbtField = SPacketUpdateTileEntity.class.getDeclaredField("nbt");
        nbtField.setAccessible(true);
        NBTTagCompound packetTag = (NBTTagCompound) nbtField.get(packet);
        if (packetTag == null || !packetTag.hasKey("core")) {
            throw new AssertionError("dummy update packet missing core");
        }
        Class<?> partClass = Class.forName("com.ntmdoors.tile.TileEntityArmorCagePart");
        TileEntity copy = (TileEntity) partClass.getDeclaredConstructor().newInstance();
        copy.readFromNBT(tag);
        Object linked = copy.getClass().getMethod("getCorePos").invoke(copy);
        if (!cageCore.equals(linked)) throw new AssertionError("NBT round trip lost core link: " + linked);
        // Ramp part cell link as well.
        TileEntity rampPart = world.getTileEntity(cellPos(rampCores[0], FACINGS[0], 0, 1, 0));
        if (rampPart == null || !rampCores[0].equals(
                rampPart.getClass().getMethod("getCorePos").invoke(rampPart))) {
            throw new AssertionError("ramp part TE core link missing");
        }
        passed.add("dummy core link saves to NBT, syncs via update tag/packet, and round-trips");
    }

    // ------------------------------------------------------------ collision

    private void checkRayTraceSafety(WorldServer world, Block cage, Block ramp, BlockPos[] cores,
                                     BlockPos[] rampCores) {
        for (int i = 0; i < cores.length; i++) {
            EnumFacing facing = FACINGS[i];
            for (int[] o : CAGE_OFFSETS) {
                BlockPos pos = cellPos(cores[i], facing, o[0], o[1], o[2]);
                if (cage.getBoundingBox(world.getBlockState(pos), world, pos) == null) {
                    throw new AssertionError("cage getBoundingBox returned null at " + pos);
                }
            }
            for (int[] o : RAMP_OFFSETS) {
                BlockPos pos = cellPos(rampCores[i], facing, o[0], o[1], o[2]);
                if (ramp.getBoundingBox(world.getBlockState(pos), world, pos) == null) {
                    throw new AssertionError("ramp getBoundingBox returned null at " + pos);
                }
            }
            BlockPos rampCore = rampCores[i];
            double rx = rampCore.getX() + 0.5D;
            double rz = rampCore.getZ() + 0.5D;
            for (double yOff : new double[]{1.05D, 1.3D, 1.8D}) {
                world.rayTraceBlocks(new Vec3d(rx + 4.0D, rampCore.getY() + yOff, rz + 4.0D),
                        new Vec3d(rx - 4.0D, rampCore.getY() + yOff, rz - 4.0D));
            }
            BlockPos cageCore = cores[i];
            double gx = cageCore.getX() + 0.5D;
            double gz = cageCore.getZ() + 0.5D;
            for (double yOff : new double[]{0.5D, 2.0D, 4.0D}) {
                for (double sx : new double[]{-1.42D, 1.42D}) {
                    for (double sz : new double[]{-1.42D, 1.42D}) {
                        world.rayTraceBlocks(
                                new Vec3d(gx + sx, cageCore.getY() + yOff, gz + sz + 3.0D),
                                new Vec3d(gx + sx, cageCore.getY() + yOff, gz + sz - 3.0D));
                    }
                }
            }
            BlockPos upper = cellPos(rampCore, facing, 0, 1, 0);
            ramp.collisionRayTrace(world.getBlockState(upper), world, upper,
                    new Vec3d(upper.getX() + 0.5D, upper.getY() + 0.5D, upper.getZ() + 2.0D),
                    new Vec3d(upper.getX() + 0.5D, upper.getY() + 0.5D, upper.getZ() - 1.0D));
        }
        passed.add("ray trace/mouse-over over every cage and ramp cell never dereferences a null bounding box");
    }

    private static List<AxisAlignedBB> boxesFor(WorldServer world, Block block, BlockPos cell) {
        List<AxisAlignedBB> out = new ArrayList<>();
        IBlockState state = world.getBlockState(cell);
        AxisAlignedBB query = new AxisAlignedBB(cell).grow(8.0D);
        block.addCollisionBoxToList(state, world, cell, query, out, null, false);
        return out;
    }

    private static List<AxisAlignedBB> structureBoxes(WorldServer world, Block block, BlockPos core,
                                                      EnumFacing facing, int[][] offsets) {
        List<AxisAlignedBB> out = new ArrayList<>();
        for (int[] o : offsets) {
            out.addAll(boxesFor(world, block, cellPos(core, facing, o[0], o[1], o[2])));
        }
        return out;
    }

    private void checkCageCollision(WorldServer world, Block cage, BlockPos[] cores) {
        double[][] bands = {
                {0.5D, 0.85D, 1.45D},   // base drum: inside covered, outside empty
                {2.0D, 0.80D, 1.30D},   // glass chamber
                {4.0D, 1.00D, 1.47D}    // upper tower
        };
        for (int i = 0; i < cores.length; i++) {
            BlockPos core = cores[i];
            EnumFacing facing = FACINGS[i];
            List<AxisAlignedBB> boxes = structureBoxes(world, cage, core, facing, CAGE_OFFSETS);
            if (boxes.isEmpty()) throw new AssertionError("no cage collision boxes at " + core);
            double cx = core.getX() + 0.5D;
            double cz = core.getZ() + 0.5D;
            for (AxisAlignedBB box : boxes) {
                if (box.minX < core.getX() - 1.5D - 1e-6 || box.maxX > core.getX() + 2.5D + 1e-6
                        || box.minZ < core.getZ() - 1.5D - 1e-6 || box.maxZ > core.getZ() + 2.5D + 1e-6
                        || box.minY < core.getY() - 1e-6 || box.maxY > core.getY() + 5.001D) {
                    throw new AssertionError("cage box outside 3x3x5 envelope: " + box);
                }
            }
            for (double[] band : bands) {
                double y = core.getY() + band[0];
                double inner = band[1];
                double outer = band[2];
                for (int a = 0; a < 8; a++) {
                    double ang = Math.PI * a / 4.0D;
                    double ix = cx + Math.cos(ang) * inner;
                    double iz = cz + Math.sin(ang) * inner;
                    if (!covered(boxes, ix, y, iz)) {
                        throw new AssertionError("cage " + facing + " missing collision inside r=" + inner
                                + " at angle " + (a * 45) + " y=" + band[0]);
                    }
                    double ox = cx + Math.cos(ang) * outer;
                    double oz = cz + Math.sin(ang) * outer;
                    if (covered(boxes, ox, y, oz)) {
                        throw new AssertionError("cage " + facing + " collision reaches outside r=" + outer
                                + " at angle " + (a * 45) + " y=" + band[0]);
                    }
                }
            }
            // Footprint corners outside the round silhouette stay open at every height.
            double[][] cornerChecks = {{0.5D, 1.4D, 1.4D}, {2.0D, 1.25D, 1.25D}, {4.0D, 1.42D, 1.42D}};
            for (double[] c : cornerChecks) {
                if (covered(boxes, cx + c[1], core.getY() + c[0], cz + c[2])) {
                    throw new AssertionError("cage corner collision filled at y=" + c[0]);
                }
            }
            // Centre column is solid all the way up.
            for (double yOff : new double[]{0.2D, 0.9D, 1.5D, 2.5D, 3.5D, 4.9D}) {
                if (!covered(boxes, cx + 0.2D, core.getY() + yOff, cz - 0.2D)) {
                    throw new AssertionError("cage centre column missing collision at y=" + yOff);
                }
            }
        }
        // Selection outlines follow the same slices: front-centre bottom cell is not a full cube.
        BlockPos core = cores[0];
        EnumFacing facing = FACINGS[0];
        BlockPos frontCentre = cellPos(core, facing, 0, 0, 1);
        AxisAlignedBB outline = cage.getBoundingBox(world.getBlockState(frontCentre), world, frontCentre);
        if (outline.maxZ - outline.minZ > 0.80D + 1e-6 || outline.maxX - outline.minX < 0.99D) {
            throw new AssertionError("cage front bottom outline is not the round slice: " + outline);
        }
        BlockPos corner = cellPos(core, facing, 1, 0, 1);
        AxisAlignedBB cornerOutline = cage.getBoundingBox(world.getBlockState(corner), world, corner);
        if (cornerOutline.maxX - cornerOutline.minX > 0.70D + 1e-6
                || cornerOutline.maxZ - cornerOutline.minZ > 0.70D + 1e-6) {
            throw new AssertionError("cage corner outline is too large: " + cornerOutline);
        }
        passed.add("cage collision follows round bands to 5.0 high at 4 facings (1.25/1.28 base, 1.10 chamber, 1.30 top); corners open");
    }

    private void checkAccessControl(WorldServer world, Block cage, BlockPos[] cores) throws Exception {
        EntityPlayer owner = FakePlayerFactory.getMinecraft(world);
        EntityPlayer other = otherFake(world);
        BlockPos core = cores[0];
        EnumFacing facing = FACINGS[0];
        TileEntity cageTe = world.getTileEntity(core);
        if (cageTe == null) throw new AssertionError("missing core TE");
        if (!owner.getUniqueID().equals(call(cageTe, "getOwnerId"))) {
            throw new AssertionError("placing player was not recorded as cage owner");
        }
        if (callBoolean(cageTe, "isOpen") || callBoolean(cageTe, "isKeypadBound")
                || callBoolean(cageTe, "isBoundToScanner")
                || callBoolean(cageTe, "isRedstoneEnabled")
                || callBoolean(cageTe, "acceptsRedstone")) {
            throw new AssertionError("cage should start closed, locked, unbound and redstone-off");
        }
        BlockPos dummy = cellPos(core, facing, 1, 1, 0);
        boolean handled = cage.onBlockActivated(world, dummy, world.getBlockState(dummy), owner,
                EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        cage.onBlockActivated(world, core, world.getBlockState(core), owner,
                EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        expectOpenState(world, cage, core, facing, false);
        if (!handled) throw new AssertionError("locked cage did not consume a plain right-click");
        // Creative cards (including themed cards such as KYN's Keycard) override the cage lock.
        Item creativeCard = requireItem("creative_keycard");
        Item kynCard = requireItem("kyn_keycard");
        for (Item card : new Item[]{creativeCard, kynCard}) {
            owner.setSneaking(false);
            owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(card));
            cage.onBlockActivated(world, core, world.getBlockState(core), owner,
                    EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
            expectOpenState(world, cage, core, facing, true);
            cage.onBlockActivated(world, dummy, world.getBlockState(dummy), owner,
                    EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
            expectOpenState(world, cage, core, facing, false);
        }
        owner.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        passed.add("cage starts locked and owned by its placer; plain right-clicks neither open nor toggle it; creative cards override the lock");
        checkKeypadAccess(world, cage, cores[0], FACINGS[0], owner, other);
        checkScannerAccess(world, cage, cores[1], FACINGS[1], owner, other);
        checkRedstoneAccess(world, cage, cores[2], FACINGS[2], owner, other);
    }

    private void checkKeypadAccess(WorldServer world, Block cage, BlockPos core, EnumFacing facing,
                                   EntityPlayer owner, EntityPlayer other) throws Exception {
        String[] soundIds = {"door_armor_cage_open", "door_armor_cage_close"};
        for (String id : soundIds) {
            if (net.minecraft.util.SoundEvent.REGISTRY.getObject(
                    new ResourceLocation("ntmdoors", id)) == null) {
                throw new AssertionError("missing audio event " + id);
            }
        }
        TileEntity coreTe = world.getTileEntity(core);
        BlockPos keypadPos = core.add(2, 0, 0);
        Block keypadBlock = requireBlock("sliding_blast_door_keypad");
        world.setBlockState(keypadPos, keypadBlock.getDefaultState(), 3);
        TileEntity keypad = world.getTileEntity(keypadPos);
        if (keypad == null) throw new AssertionError("keypad TE missing");
        Item screwdriver = requireItem("screwdriver");
        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(screwdriver));
        owner.setSneaking(true);
        screwdriver.onItemUseFirst(owner, world, keypadPos, EnumFacing.UP, 0.5F, 0.5F, 0.5F,
                EnumHand.MAIN_HAND);
        if ("NONE".equals(String.valueOf(call(keypad, "getBindMode")))) {
            throw new AssertionError("screwdriver sneak-click did not arm keypad binding");
        }
        BlockPos dummyClick = cellPos(core, facing, -1, 2, 0);
        screwdriver.onItemUseFirst(owner, world, dummyClick, EnumFacing.UP, 0.5F, 0.5F, 0.5F,
                EnumHand.MAIN_HAND);
        if (((Number) call(keypad, "getDoorCount")).intValue() != 1) {
            throw new AssertionError("keypad did not bind the armor cage");
        }
        call(keypad, "pressButton", 11);
        if (callBoolean(keypad, "isPendingConfirm")) {
            throw new AssertionError("keypad link was not confirmed");
        }
        tickTile(world, keypadPos, 6);
        if (!callBoolean(keypad, "setFirstCode", "1234")) {
            throw new AssertionError("keypad refused its first code");
        }
        if (!callBoolean(coreTe, "isKeypadBound") || !"1234".equals(call(coreTe, "getKeypadCode"))) {
            throw new AssertionError("cage did not adopt the keypad code");
        }
        NBTTagCompound coreTag = coreTe.writeToNBT(new NBTTagCompound());
        if (!"1234".equals(coreTag.getString("keypadCode")) || coreTag.getString("owner").isEmpty()) {
            throw new AssertionError("cage access state did not save to NBT");
        }
        TileEntity coreBefore = coreTe;
        TileEntity dummyBefore = world.getTileEntity(dummyClick);
        enterCode(world, keypadPos, keypad, "1234");
        expectOpenState(world, cage, core, facing, true);
        if (world.getTileEntity(core) != coreBefore || world.getTileEntity(dummyClick) != dummyBefore) {
            throw new AssertionError("opening replaced the cage tile entities");
        }
        double cx = core.getX() + 0.5D;
        double cz = core.getZ() + 0.5D;
        double yMid = core.getY() + 1.6D;
        List<AxisAlignedBB> openBoxes = structureBoxes(world, cage, core, facing, CAGE_OFFSETS);
        if (covered(openBoxes, cx + 0.38D, yMid, cz - 0.85D)
                || covered(openBoxes, cx + 0.40D, yMid, cz - 0.60D)
                || !covered(openBoxes, cx, yMid, cz + 0.8D)
                || !covered(openBoxes, cx + 0.762D, yMid, cz - 0.762D)
                || covered(openBoxes, cx, yMid, cz - 1.0776D)
                || !covered(openBoxes, cx, core.getY() + 0.5D, cz + 1.2D)
                || !covered(openBoxes, cx + 0.2D, core.getY() + 4.0D, cz - 0.2D)) {
            throw new AssertionError("open cage collision does not match the dropped entrance");
        }
        net.minecraft.entity.item.EntityArmorStand stand = new net.minecraft.entity.item.EntityArmorStand(
                world, cx, core.getY() + 1.4D, cz);
        world.spawnEntity(stand);
        try {
            enterCode(world, keypadPos, keypad, "1234");
            expectOpenState(world, cage, core, facing, true);
        } finally {
            stand.setDead();
            world.removeEntity(stand);
        }
        enterCode(world, keypadPos, keypad, "1234");
        expectOpenState(world, cage, core, facing, false);
        List<AxisAlignedBB> closedBoxes = structureBoxes(world, cage, core, facing, CAGE_OFFSETS);
        if (!covered(closedBoxes, cx + 0.40D, yMid, cz - 0.60D)) {
            throw new AssertionError("closed cage front glass is not solid");
        }
        // A pad-bound cage cannot be bound by a scanner until the pad is unbound.
        BlockPos scanner0Pos = core.add(2, 0, 2);
        Block scannerBlock = requireBlock("keycard_scanner");
        world.setBlockState(scanner0Pos, scannerBlock.getDefaultState(), 3);
        TileEntity scanner0 = world.getTileEntity(scanner0Pos);
        if (scanner0 == null) throw new AssertionError("scanner TE missing");
        tickTile(world, scanner0Pos, 2);
        call(scanner0, "toggleBinding", owner);
        call(scanner0, "selectCage", coreTe, owner);
        if (((Number) call(scanner0, "getVisibleCount")).intValue() != 0) {
            throw new AssertionError("scanner accepted a keypad-bound cage");
        }
        callBoolean(scanner0, "confirm", owner);
        if (callBoolean(coreTe, "isBoundToScanner")) {
            throw new AssertionError("scanner bound a keypad-bound cage");
        }
        if (!callBoolean(keypad, "resetCodeFromGui")) {
            throw new AssertionError("keypad reset did not clear the bound cage");
        }
        if (callBoolean(coreTe, "isKeypadBound")
                || ((Number) call(keypad, "getDoorCount")).intValue() != 0) {
            throw new AssertionError("keypad reset left the cage bound");
        }
        // With the pad unbound the same cage can now be bound by a scanner.
        call(scanner0, "toggleBinding", owner);
        call(scanner0, "selectCage", coreTe, owner);
        callBoolean(scanner0, "confirm", owner);
        if (!callBoolean(coreTe, "isBoundToScanner")
                || !((List<?>) call(coreTe, "getBoundScanners")).contains(scanner0Pos)) {
            throw new AssertionError("scanner could not bind the cage after keypad reset");
        }
        owner.setSneaking(false);
        owner.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        passed.add("keypad: screwdriver binds closed cage; code toggles all 45 cells, preserves TEs, refuses close while occupied, updates collision; scanner waits for pad reset");
    }

    private void checkScannerAccess(WorldServer world, Block cage, BlockPos core, EnumFacing facing,
                                    EntityPlayer owner, EntityPlayer other) throws Exception {
        TileEntity coreTe = world.getTileEntity(core);
        BlockPos scannerPos = core.add(0, 0, 2);
        Block scannerBlock = requireBlock("keycard_scanner");
        world.setBlockState(scannerPos, scannerBlock.getDefaultState(), 3);
        TileEntity scanner = world.getTileEntity(scannerPos);
        if (scanner == null) throw new AssertionError("scanner TE missing");
        tickTile(world, scannerPos, 2);

        Item screwdriver = requireItem("screwdriver");
        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(screwdriver));
        owner.setSneaking(true);
        screwdriver.onItemUseFirst(owner, world, scannerPos, EnumFacing.UP, 0.5F, 0.5F, 0.5F,
                EnumHand.MAIN_HAND);
        if (!callBoolean(scanner, "isBindingFor", owner)) {
            throw new AssertionError("screwdriver sneak-click did not start scanner binding");
        }
        BlockPos dummy = cellPos(core, facing, 1, 1, 0);
        screwdriver.onItemUseFirst(owner, world, dummy, EnumFacing.UP, 0.5F, 0.5F, 0.5F,
                EnumHand.MAIN_HAND);
        if (((Number) call(scanner, "getVisibleCount")).intValue() != 1) {
            throw new AssertionError("scanner did not select the armor cage");
        }
        owner.setSneaking(false);
        screwdriver.onItemUseFirst(owner, world, scannerPos, EnumFacing.UP, 0.5F, 0.5F, 0.5F,
                EnumHand.MAIN_HAND);
        if (!callBoolean(coreTe, "isBoundToScanner")
                || !((List<?>) call(coreTe, "getBoundScanners")).contains(scannerPos)) {
            throw new AssertionError("scanner did not commit the armor cage link");
        }

        // A keypad cannot bind a scanner-bound cage.
        BlockPos keypadPos = core.add(-2, 0, 0);
        Block keypadBlock = requireBlock("sliding_blast_door_keypad");
        world.setBlockState(keypadPos, keypadBlock.getDefaultState(), 3);
        TileEntity keypad = world.getTileEntity(keypadPos);
        if (keypad == null) throw new AssertionError("keypad TE missing");
        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(screwdriver));
        owner.setSneaking(true);
        screwdriver.onItemUseFirst(owner, world, keypadPos, EnumFacing.UP, 0.5F, 0.5F, 0.5F,
                EnumHand.MAIN_HAND);
        screwdriver.onItemUseFirst(owner, world, dummy, EnumFacing.UP, 0.5F, 0.5F, 0.5F,
                EnumHand.MAIN_HAND);
        if (((Number) call(keypad, "getDoorCount")).intValue() != 0) {
            throw new AssertionError("keypad bound a scanner-bound cage");
        }
        owner.setSneaking(false);

        // A granted scan toggles the cage; there is no 10 s auto-close for cages.
        Item creative = requireItem("creative_keycard");
        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(creative));
        boolean added = world.playerEntities.add(owner);
        try {
            call(scanner, "useCard", owner);
            tickTile(world, scannerPos, 25);
            if (!callBoolean(coreTe, "isOpen")) {
                throw new AssertionError("first scan did not open cage: state="
                        + call(scanner, "getState")
                        + " added=" + added
                        + " playerFound=" + (world.getPlayerEntityByUUID(owner.getUniqueID()) != null)
                        + " scanningPlayer=" + field(scanner, "scanningPlayer")
                        + " scanCreative=" + field(scanner, "scanCreative")
                        + " ticks=" + field(scanner, "ticks")
                        + " players=" + world.playerEntities.size()
                        + " held=" + owner.getHeldItemMainhand());
            }
            expectOpenState(world, cage, core, facing, true);
            tickTile(world, scannerPos, 220);
            expectOpenState(world, cage, core, facing, true);
            call(scanner, "useCard", owner);
            tickTile(world, scannerPos, 25);
            expectOpenState(world, cage, core, facing, false);
        } finally {
            if (added) world.playerEntities.remove(owner);
        }
        owner.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        passed.add("scanner: screwdriver binds, card scan opens and stays open past 10 s, scanning again closes; keypad cannot bind scanner-bound cage");
    }

    private void checkRedstoneAccess(WorldServer world, Block cage, BlockPos core, EnumFacing facing,
                                     EntityPlayer owner, EntityPlayer other) throws Exception {
        TileEntity cageTe = world.getTileEntity(core);
        BlockPos dummy = cellPos(core, facing, 0, 1, 0);
        Item monocle = requireItem("redstone_monocle");
        Item relay = requireItem("redstone_relay_key");

        other.setSneaking(true);
        other.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(monocle));
        monocle.onItemUse(other, world, dummy, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        if (callBoolean(cageTe, "isRedstoneEnabled")) {
            throw new AssertionError("non-owner toggled the cage redstone function");
        }
        owner.setSneaking(true);
        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(monocle));
        monocle.onItemUse(owner, world, dummy, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        if (!callBoolean(cageTe, "isRedstoneEnabled") || !callBoolean(cageTe, "acceptsRedstone")) {
            throw new AssertionError("owner could not enable the cage redstone function");
        }

        BlockPos gatePos = core.add(-4, 0, 0);
        Block gateBlock = requireBlock("redstone_gate");
        world.setBlockState(gatePos, gateBlock.getDefaultState(), 3);
        TileEntity gate = world.getTileEntity(gatePos);
        if (gate == null || !"TileEntityRedstoneGate".equals(gate.getClass().getSimpleName())) {
            throw new AssertionError("redstone gate TE missing: " + gate);
        }
        Object binding = call(gate, "getRedstoneBinding");

        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(relay));
        EnumActionResult relayResult = relay.onItemUse(owner, world, gatePos, EnumHand.MAIN_HAND,
                EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        if (!callBoolean(binding, "isBindingFor", owner)) {
            throw new AssertionError("relay key did not start a gate session: result=" + relayResult
                    + " sneaking=" + owner.isSneaking() + " held=" + owner.getHeldItemMainhand()
                    + " item=" + owner.getHeldItemMainhand().getItem()
                    + " gateWorld=" + (gate.getWorld() == world)
                    + " bindingPlayer=" + field(binding, "bindingPlayer")
                    + " sameGate=" + (world.getTileEntity(gatePos) == gate)
                    + " owner=" + owner.getUniqueID());
        }
        other.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(relay));
        relay.onItemUse(other, world, dummy, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        if (!((List<?>) call(binding, "getCages")).isEmpty()) {
            throw new AssertionError("non-owner linked the cage to the gate");
        }
        relay.onItemUse(owner, world, dummy, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        List<?> linked = (List<?>) call(binding, "getCages");
        if (linked.size() != 1 || !linked.contains(core)) {
            throw new AssertionError("owner relay link failed: " + linked);
        }

        // Even with a session on the gate, another player cannot link the owner's cage.
        call(binding, "toggle", other);
        if (callBoolean(binding, "linkCage", other, cageTe)) {
            throw new AssertionError("non-owner linked the cage through a gate session");
        }
        call(binding, "stop", other);

        call(gate, "pulseFor", 40);
        expectOpenState(world, cage, core, facing, true);
        call(binding, "applyOutput", false);
        expectOpenState(world, cage, core, facing, false);

        // Disabling the Redstone function with the Monocle closes the cage and unlinks gates.
        call(binding, "applyOutput", true);
        expectOpenState(world, cage, core, facing, true);
        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(monocle));
        owner.setSneaking(true);
        monocle.onItemUse(owner, world, dummy, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        if (callBoolean(cageTe, "isRedstoneEnabled") || callBoolean(cageTe, "acceptsRedstone")) {
            throw new AssertionError("owner could not disable the cage redstone function");
        }
        expectOpenState(world, cage, core, facing, false);
        if (!((List<?>) call(binding, "getCages")).isEmpty()) {
            throw new AssertionError("disabling redstone left the cage linked to the gate");
        }
        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(relay));
        owner.setSneaking(true);
        relay.onItemUse(owner, world, gatePos, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        relay.onItemUse(owner, world, dummy, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        if (!((List<?>) call(binding, "getCages")).isEmpty()) {
            throw new AssertionError("gate linked while the cage redstone function was off");
        }
        call(binding, "stop", owner);
        owner.setSneaking(false);
        owner.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        other.setSneaking(false);
        other.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        passed.add("redstone: Monocle toggle and gate link are owner-only; powered gate opens, unpowered closes; disabling closes and unlinks");
    }

    private void checkStandAndLight(WorldServer world, Block cage, BlockPos core, EnumFacing facing,
                                    EntityPlayer owner) throws Exception {
        TileEntity coreTe = world.getTileEntity(core);
        BlockPos lampCell = core.up(3);
        int emitted = cage.getLightValue(world.getBlockState(lampCell), world, lampCell);
        if (emitted != 9) throw new AssertionError("interior lamp light value is " + emitted);
        if (cage.getLightValue(world.getBlockState(core.up(2)), world, core.up(2)) != 0) {
            throw new AssertionError("non-lamp cage cell emits light");
        }
        int blockLight = world.getChunk(lampCell).getLightFor(EnumSkyBlock.BLOCK, lampCell);
        if (blockLight != 9) {
            throw new AssertionError("lamp cell world block light is " + blockLight + " expected 9");
        }
        int belowLight = world.getChunk(core.up(2)).getLightFor(EnumSkyBlock.BLOCK, core.up(2));
        if (belowLight < 7 || belowLight > 8) {
            throw new AssertionError("interior light below lamp is " + belowLight + " expected 7..8");
        }
        BlockPos dummy = cellPos(core, facing, 0, 1, 0);
        owner.setSneaking(false);
        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.IRON_CHESTPLATE));
        cage.onBlockActivated(world, dummy, world.getBlockState(dummy), owner, EnumHand.MAIN_HAND,
                EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        if (!((ItemStack) call(coreTe, "getStandArmor", EntityEquipmentSlot.CHEST)).isEmpty()
                || owner.getHeldItemMainhand().isEmpty()) {
            throw new AssertionError("closed cage allowed armor mounting");
        }
        if (!callBoolean(coreTe, "requestOpen", false)) {
            throw new AssertionError("could not open cage for stand test");
        }
        expectOpenState(world, cage, core, facing, true);
        cage.onBlockActivated(world, dummy, world.getBlockState(dummy), owner, EnumHand.MAIN_HAND,
                EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        ItemStack mounted = (ItemStack) call(coreTe, "getStandArmor", EntityEquipmentSlot.CHEST);
        if (mounted.isEmpty() || mounted.getItem() != Items.IRON_CHESTPLATE
                || !owner.getHeldItemMainhand().isEmpty()) {
            throw new AssertionError("open cage did not mount the chestplate on the stand");
        }
        NBTTagCompound update = coreTe.getUpdateTag();
        if (!update.hasKey("standArmor", 9) || update.getTagList("standArmor", 10).tagCount() != 1
                || coreTe.getUpdatePacket() == null) {
            throw new AssertionError("mounted armor missing from the tile entity sync tag");
        }
        NBTTagCompound saved = coreTe.writeToNBT(new NBTTagCompound());
        if (saved.getTagList("standArmor", 10).tagCount() != 1) {
            throw new AssertionError("mounted armor missing from saved NBT");
        }
        owner.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        cage.onBlockActivated(world, dummy, world.getBlockState(dummy), owner, EnumHand.MAIN_HAND,
                EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        if (!((ItemStack) call(coreTe, "getStandArmor", EntityEquipmentSlot.CHEST)).isEmpty()
                || owner.getHeldItemMainhand().getItem() != Items.IRON_CHESTPLATE) {
            throw new AssertionError("empty hand did not take the chestplate off the stand");
        }
        // Mount helmet and boots, then remove the closest slot by click height.
        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.IRON_HELMET));
        cage.onBlockActivated(world, dummy, world.getBlockState(dummy), owner, EnumHand.MAIN_HAND,
                EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.IRON_BOOTS));
        cage.onBlockActivated(world, dummy, world.getBlockState(dummy), owner, EnumHand.MAIN_HAND,
                EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        if (((ItemStack) call(coreTe, "getStandArmor", EntityEquipmentSlot.HEAD)).isEmpty()
                || ((ItemStack) call(coreTe, "getStandArmor", EntityEquipmentSlot.FEET)).isEmpty()) {
            throw new AssertionError("helmet/boots did not mount on the stand");
        }
        // Non-armor item is ignored.
        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.STICK));
        cage.onBlockActivated(world, dummy, world.getBlockState(dummy), owner, EnumHand.MAIN_HAND,
                EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        if (!owner.getHeldItemMainhand().isItemEqual(new ItemStack(Items.STICK))) {
            throw new AssertionError("non-armor item was mounted on the stand");
        }
        owner.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        BlockPos upperCell = cellPos(core, facing, 0, 2, 0);
        cage.onBlockActivated(world, upperCell, world.getBlockState(upperCell), owner,
                EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.6F, 0.5F);
        if (!((ItemStack) call(coreTe, "getStandArmor", EntityEquipmentSlot.HEAD)).isEmpty()
                || owner.getHeldItemMainhand().getItem() != Items.IRON_HELMET) {
            throw new AssertionError("upper empty-hand click did not remove the helmet");
        }
        owner.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        BlockPos lowerCell = cellPos(core, facing, 0, 0, 0);
        cage.onBlockActivated(world, lowerCell, world.getBlockState(lowerCell), owner,
                EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        if (!((ItemStack) call(coreTe, "getStandArmor", EntityEquipmentSlot.FEET)).isEmpty()
                || owner.getHeldItemMainhand().getItem() != Items.IRON_BOOTS) {
            throw new AssertionError("lower empty-hand click did not remove the boots");
        }
        if (callBoolean(coreTe, "hasStandArmor")) throw new AssertionError("stand should be empty");
        if (!callBoolean(coreTe, "requestClose")) throw new AssertionError("could not close stand test cage");
        expectOpenState(world, cage, core, facing, false);
        owner.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        passed.add("single interior lamp emits light 9 (softly lights the cage); open cage stand mounts/swaps/removes armor like an armor stand and syncs NBT");
    }

    private void checkWallCage(WorldServer world, Block wallBlock, EntityPlayer owner, EntityPlayer other) throws Exception {
        EnumFacing facing = EnumFacing.NORTH;
        float yaw = 0F;
        BlockPos core = new BlockPos(16, 5, 48);
        world.setBlockState(core.down(), Blocks.STONE.getDefaultState(), 2);
        // The wall mount must be placeable in open air with no backing wall behind it.
        for (int dy = 0; dy < 5; dy++) {
            for (int lx = -1; lx <= 1; lx++) {
                BlockPos behind = cellPos(core, facing, lx, dy, 1);
                if (world.getBlockState(behind).getBlock() != Blocks.AIR) {
                    throw new AssertionError("wall mount test area is not open air at " + behind);
                }
            }
        }
        if (!placeItem(world, wallBlock, core, yaw)) {
            throw new AssertionError("wall mount placement failed in open air without a wall");
        }
        for (int[] o : WALL_CAGE_OFFSETS) {
            boolean isCore = o[0] == 0 && o[1] == 0 && o[2] == 0;
            checkCell(world, wallBlock, cellPos(core, facing, o[0], o[1], o[2]), facing, isCore, core);
        }
        for (int dy = 0; dy < 5; dy++) {
            for (int lx = -1; lx <= 1; lx++) {
                BlockPos behind = cellPos(core, facing, lx, dy, 1);
                if (world.getBlockState(behind).getBlock() != Blocks.AIR) {
                    throw new AssertionError("wall mount placement filled the cell behind it at " + behind);
                }
            }
        }
        TileEntity coreTe = world.getTileEntity(core);
        if (coreTe == null || !Boolean.TRUE.equals(call(coreTe, "isCageCore"))
                || !owner.getUniqueID().equals(call(coreTe, "getOwnerId"))) {
            throw new AssertionError("wall mount core TE/owner missing");
        }
        BlockPos lampCell = core.up(3);
        if (wallBlock.getLightValue(world.getBlockState(lampCell), world, lampCell) != 9) {
            throw new AssertionError("wall mount lamp light value is not 9");
        }
        int blockLight = world.getChunk(lampCell).getLightFor(EnumSkyBlock.BLOCK, lampCell);
        if (blockLight != 9) throw new AssertionError("wall mount lamp world light is " + blockLight);
        double cx = core.getX() + 0.5D;
        double cz = core.getZ() + 0.5D;
        double yMid = core.getY() + 1.6D;
        List<AxisAlignedBB> closedBoxes = structureBoxes(world, wallBlock, core, facing, WALL_CAGE_OFFSETS);
        if (closedBoxes.isEmpty()) throw new AssertionError("no wall mount collision boxes");
        for (AxisAlignedBB box : closedBoxes) {
            if (box.minX < cx - 1.5D - 1e-6 || box.maxX > cx + 1.5D + 1e-6
                    || box.minZ < cz - 1.5D - 1e-6 || box.maxZ > cz + 0.5D + 1e-6
                    || box.minY < core.getY() - 1e-6 || box.maxY > core.getY() + 5.001D) {
                throw new AssertionError("wall mount collision outside 3x5x2 envelope: " + box);
            }
        }
        if (!covered(closedBoxes, cx + 0.40D, yMid, cz - 0.60D)
                || !covered(closedBoxes, cx, yMid, cz + 0.30D)) {
            throw new AssertionError("wall mount closed collision missing front glass or flat back");
        }
        Item creative = requireItem("creative_keycard");
        owner.setSneaking(false);
        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(creative));
        BlockPos clickCell = cellPos(core, facing, 0, 1, 0);
        wallBlock.onBlockActivated(world, clickCell, world.getBlockState(clickCell), owner,
                EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        expectWallOpenState(world, wallBlock, core, facing, true);
        List<AxisAlignedBB> openBoxes = structureBoxes(world, wallBlock, core, facing, WALL_CAGE_OFFSETS);
        if (covered(openBoxes, cx + 0.40D, yMid, cz - 0.60D)
                || !covered(openBoxes, cx, yMid, cz + 0.30D)) {
            throw new AssertionError("wall mount open collision does not clear the front or keep the flat back");
        }
        wallBlock.onBlockActivated(world, clickCell, world.getBlockState(clickCell), owner,
                EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        expectWallOpenState(world, wallBlock, core, facing, false);
        owner.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        Class<?> breakerClass = Class.forName("com.ntmdoors.item.ItemBreakerRelayKey");
        Method breakTarget = breakerClass.getMethod("breakTarget", EntityPlayer.class,
                net.minecraft.world.World.class, BlockPos.class);
        BlockPos breakCell = cellPos(core, facing, -1, 4, -1);
        if (!Boolean.TRUE.equals(breakTarget.invoke(null, owner, world, breakCell))) {
            throw new AssertionError("wall mount breaker break failed");
        }
        expectGone(world, wallBlock, core, facing, WALL_CAGE_OFFSETS);
        expectItemDrop(world, core, wallBlock, 1);
        removeDrops(world, core, 8.0D);
        for (int dy = 0; dy < 5; dy++) {
            for (int lx = -1; lx <= 1; lx++) {
                BlockPos behind = cellPos(core, facing, lx, dy, 1);
                if (world.getBlockState(behind).getBlock() != Blocks.AIR) {
                    throw new AssertionError("wall mount break changed the cell behind it at " + behind);
                }
            }
        }
        if (world.getChunk(lampCell).getLightFor(EnumSkyBlock.BLOCK, lampCell) != 0) {
            throw new AssertionError("wall mount dismantle left block light");
        }
        passed.add("wall mount: places in open air without a backing wall, fits 30 cells in a 3x5x2 footprint, clips collision flat at the back, lights level 9, toggles via creative card and breaks cleanly");
    }

    private static void expectWallOpenState(WorldServer world, Block block, BlockPos core,
                                            EnumFacing facing, boolean open) {
        for (int[] o : WALL_CAGE_OFFSETS) {
            BlockPos pos = cellPos(core, facing, o[0], o[1], o[2]);
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() != block) {
                throw new AssertionError("wall toggle removed cell " + pos);
            }
            boolean isOpen = (block.getMetaFromState(state) & 8) != 0;
            if (isOpen != open) {
                throw new AssertionError("wall cell " + pos + " open=" + isOpen + " expected " + open);
            }
        }
    }

    private void checkBreaker(WorldServer world, Block cage, Block ramp, BlockPos core, BlockPos rampCore,
                              EnumFacing facing, EntityPlayer owner, EntityPlayer other) throws Exception {
        Item breaker = requireItem("breaker_relay_key");
        Class<?> breakerClass = Class.forName("com.ntmdoors.item.ItemBreakerRelayKey");
        Method breakTarget = breakerClass.getMethod("breakTarget", EntityPlayer.class,
                net.minecraft.world.World.class, BlockPos.class);
        BlockPos dummy = cellPos(core, facing, -1, 4, -1);
        // Mount a chestplate on the cage's stand first so the break must drop it too.
        TileEntity cageTe = world.getTileEntity(core);
        if (!callBoolean(cageTe, "requestOpen", false)) {
            throw new AssertionError("could not open breaker cage for stand drop test");
        }
        owner.setSneaking(false);
        owner.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.IRON_CHESTPLATE));
        cage.onBlockActivated(world, dummy, world.getBlockState(dummy), owner, EnumHand.MAIN_HAND,
                EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        owner.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        if (!Boolean.TRUE.equals(call(cageTe, "hasStandArmor"))) {
            throw new AssertionError("breaker cage stand did not mount the chestplate");
        }
        other.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(breaker));
        other.setSneaking(true);
        EnumActionResult otherResult = breaker.onItemUseFirst(other, world, dummy, EnumFacing.UP,
                0.5F, 0.5F, 0.5F, EnumHand.MAIN_HAND);
        if (otherResult != EnumActionResult.SUCCESS) {
            throw new AssertionError("breaker key ignored the cage click");
        }
        if (Boolean.TRUE.equals(breakTarget.invoke(null, other, world, dummy))) {
            throw new AssertionError("non-owner broke the cage through the breaker path");
        }
        expectOpenState(world, cage, core, facing, true);
        removeDrops(world, core, 8.0D);
        if (!Boolean.TRUE.equals(breakTarget.invoke(null, owner, world, dummy))) {
            throw new AssertionError("owner breaker break failed");
        }
        expectGone(world, cage, core, facing, CAGE_OFFSETS);
        int leftoverLight = world.getChunk(core.up(3)).getLightFor(EnumSkyBlock.BLOCK, core.up(3));
        // The next cage pair is 8 blocks away, so at most its level-9 lamp reaches this cell at 1.
        if (leftoverLight > 1) {
            throw new AssertionError("dismantled cage left block light " + leftoverLight);
        }
        List<EntityItem> drops = nearbyDrops(world, core, 8.0D);
        if (drops.size() != 2) {
            throw new AssertionError("expected cage + mounted chestplate drops, found " + drops.size());
        }
        boolean sawCage = false;
        boolean sawChestplate = false;
        for (EntityItem drop : drops) {
            ItemStack stack = drop.getItem();
            if (stack.getItem() == Item.getItemFromBlock(cage) && stack.getCount() == 1) sawCage = true;
            if (stack.getItem() == Items.IRON_CHESTPLATE && stack.getCount() == 1) sawChestplate = true;
        }
        if (!sawCage || !sawChestplate) {
            throw new AssertionError("breaker cage drops missing cage item or mounted armor");
        }
        removeDrops(world, core, 8.0D);
        for (int[] o : RAMP_OFFSETS) {
            BlockPos pos = cellPos(rampCore, facing, o[0], o[1], o[2]);
            if (world.getBlockState(pos).getBlock() != ramp) {
                throw new AssertionError("breaker cage break removed ramp cell " + pos);
            }
        }
        other.setSneaking(false);
        other.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        passed.add("breaker relay key breaks the whole cage for its owner, refuses other players, drops one cage item plus mounted armor and leaves the ramp");
    }

    private static void expectOpenState(WorldServer world, Block cage, BlockPos core, EnumFacing facing,
                                        boolean open) {
        for (int[] o : CAGE_OFFSETS) {
            BlockPos pos = cellPos(core, facing, o[0], o[1], o[2]);
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() != cage) {
                throw new AssertionError("toggle removed cage cell " + pos);
            }
            boolean isOpen = (cage.getMetaFromState(state) & 8) != 0;
            if (isOpen != open) {
                throw new AssertionError("cell " + pos + " open=" + isOpen + " expected " + open);
            }
        }
    }

    private void checkRampCollision(WorldServer world, Block ramp, BlockPos[] cores, BlockPos[] rampCores) {
        for (int i = 0; i < rampCores.length; i++) {
            BlockPos rampCore = rampCores[i];
            EnumFacing facing = FACINGS[i];
            double cx = rampCore.getX() + 0.5D;
            double cz = rampCore.getZ() + 0.5D;
            List<AxisAlignedBB> boxes = structureBoxes(world, ramp, rampCore, facing, RAMP_OFFSETS);
            if (boxes.isEmpty()) throw new AssertionError("no ramp collision boxes at " + rampCore);
            // Envelope in ramp-local coordinates: x +-0.44, z -1.5..0.831, y 0..1.141.
            for (AxisAlignedBB box : boxes) {
                double[] lo = localBounds(facing, box, cx, cz, true);
                double[] hi = localBounds(facing, box, cx, cz, false);
                if (lo[0] < -0.4401D || hi[0] > 0.4401D || lo[1] < -1.5D - 1e-6D
                        || hi[1] > 0.8313D + 1e-3D || box.minY < rampCore.getY() - 1e-6D
                        || box.maxY > rampCore.getY() + 1.1415D) {
                    throw new AssertionError("ramp " + facing + " box outside 1x2x2 + lip envelope: "
                            + box + " local x " + lo[0] + ".." + hi[0] + " z " + lo[1] + ".." + hi[1]);
                }
            }
            // The two upper cells are open space above the 1.14-high ramp.
            for (int[] o : new int[][]{{0, 1, 0}, {0, 1, -1}}) {
                BlockPos upper = cellPos(rampCore, facing, o[0], o[1], o[2]);
                if (!boxesFor(world, ramp, upper).isEmpty()) {
                    throw new AssertionError("ramp upper cell has collision at " + upper);
                }
                AxisAlignedBB empty = ramp.getBoundingBox(world.getBlockState(upper), world, upper);
                if (empty == null || empty.maxX - empty.minX > 1e-6
                        || empty.maxY - empty.minY > 1e-6 || empty.maxZ - empty.minZ > 1e-6) {
                    throw new AssertionError("ramp upper cell has a selection box: " + empty);
                }
            }
            // Staircase walking surface rises monotonically from the foot to the top lip.
            double prev = -1.0D;
            double maxStep = 0.0D;
            for (double z = -1.45D; z <= 0.7501D; z += 0.05D) {
                double top = topAtLocal(boxes, cx, cz, facing, 0.2D, z);
                if (Double.isInfinite(top)) {
                    throw new AssertionError("ramp " + facing + " collision hole at local z=" + z);
                }
                if (top + 1e-4D < prev) {
                    throw new AssertionError("ramp " + facing + " surface drops at z=" + z
                            + ": " + prev + " -> " + top);
                }
                if (prev >= 0.0D) maxStep = Math.max(maxStep, top - prev);
                prev = top;
            }
            double footTop = topAtLocal(boxes, cx, cz, facing, 0.2D, -1.45D) - rampCore.getY();
            double lipTop = topAtLocal(boxes, cx, cz, facing, 0.2D, 0.82D) - rampCore.getY();
            if (footTop > 0.12D || Math.abs(lipTop - 1.141D) > 0.002D) {
                throw new AssertionError("ramp " + facing + " foot/top heights wrong: foot=" + footTop
                        + " lip=" + lipTop);
            }
            if (maxStep > 0.22D) {
                throw new AssertionError("ramp " + facing + " staircase step too tall: " + maxStep);
            }
            if (!Double.isInfinite(topAtLocal(boxes, cx, cz, facing, 0.2D, 0.90D))
                    || !Double.isInfinite(topAtLocal(boxes, cx, cz, facing, 0.2D, -1.60D))) {
                throw new AssertionError("ramp " + facing + " collision extends past the ramp ends");
            }
        }
        passed.add("ramp collision is a walkable staircase 0.07->1.141 on all 4 facings; upper cells open; footprint exact");
    }

    private static AxisAlignedBB[] worldToLocal(EnumFacing facing, AxisAlignedBB box, double cx, double cz) {
        AxisAlignedBB[] cornerBoxes = new AxisAlignedBB[4];
        double[] xs = {box.minX - cx, box.maxX - cx};
        double[] zs = {box.minZ - cz, box.maxZ - cz};
        double minLX = Double.POSITIVE_INFINITY, maxLX = Double.NEGATIVE_INFINITY;
        double minLZ = Double.POSITIVE_INFINITY, maxLZ = Double.NEGATIVE_INFINITY;
        for (double x : xs) {
            for (double z : zs) {
                double lx, lz;
                switch (facing) {
                    case EAST: lx = z; lz = -x; break;
                    case SOUTH: lx = -x; lz = -z; break;
                    case WEST: lx = -z; lz = x; break;
                    default: lx = x; lz = z; break;
                }
                minLX = Math.min(minLX, lx); maxLX = Math.max(maxLX, lx);
                minLZ = Math.min(minLZ, lz); maxLZ = Math.max(maxLZ, lz);
            }
        }
        return new AxisAlignedBB[]{new AxisAlignedBB(minLX, box.minY, minLZ, maxLX, box.maxY, maxLZ)};
    }

    private static double[] localBounds(EnumFacing facing, AxisAlignedBB box, double cx, double cz,
                                        boolean min) {
        AxisAlignedBB local = worldToLocal(facing, box, cx, cz)[0];
        return min ? new double[]{local.minX, local.minZ} : new double[]{local.maxX, local.maxZ};
    }

    private static double topAtLocal(List<AxisAlignedBB> boxes, double cx, double cz, EnumFacing facing,
                                     double lx, double lz) {
        double top = Double.NEGATIVE_INFINITY;
        for (AxisAlignedBB box : boxes) {
            AxisAlignedBB local = worldToLocal(facing, box, cx, cz)[0];
            if (lx >= local.minX - 1e-6D && lx <= local.maxX + 1e-6D
                    && lz >= local.minZ - 1e-6D && lz <= local.maxZ + 1e-6D) {
                top = Math.max(top, box.maxY);
            }
        }
        return top;
    }

    private static boolean covered(List<AxisAlignedBB> boxes, double x, double y, double z) {
        for (AxisAlignedBB box : boxes) {
            if (x >= box.minX - 1e-6D && x <= box.maxX + 1e-6D
                    && y >= box.minY - 1e-6D && y <= box.maxY + 1e-6D
                    && z >= box.minZ - 1e-6D && z <= box.maxZ + 1e-6D) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------ placement guard, neighbors

    private void checkPlacementRejected(WorldServer world, Block cage, Block ramp, BlockPos[] cores,
                                        BlockPos[] rampCores) {
        BlockPos core = cores[1];
        EnumFacing facing = FACINGS[1];
        EntityPlayer fake = FakePlayerFactory.getMinecraft(world);
        fake.rotationYaw = YAWS[1];
        fake.rotationPitch = 0F;
        fake.capabilities.allowEdit = true;
        fake.capabilities.isCreativeMode = false;
        // Cage item clicked on the occupied cage core block: target cell above is occupied.
        ItemStack stack = new ItemStack(Item.getItemFromBlock(cage));
        fake.setHeldItem(EnumHand.MAIN_HAND, stack);
        EnumActionResult result = Item.getItemFromBlock(cage).onItemUse(fake, world, core,
                EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1.0F, 0.5F);
        if (result == EnumActionResult.SUCCESS || stack.getCount() != 1) {
            throw new AssertionError("cage item placed into an occupied footprint: " + result);
        }
        // Ramp item clicked on a stone block below the cage front row cell: cell is occupied.
        BlockPos blockedCore = cellPos(core, facing, 0, 0, 1);
        world.setBlockState(blockedCore.down(), Blocks.STONE.getDefaultState(), 2);
        ItemStack rampStack = new ItemStack(Item.getItemFromBlock(ramp));
        fake.setHeldItem(EnumHand.MAIN_HAND, rampStack);
        EnumActionResult rampResult = Item.getItemFromBlock(ramp).onItemUse(fake, world, blockedCore.down(),
                EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1.0F, 0.5F);
        if (rampResult == EnumActionResult.SUCCESS || rampStack.getCount() != 1) {
            throw new AssertionError("ramp item placed into an occupied footprint: " + rampResult);
        }
        passed.add("occupied-footprint placement rejected without consuming the item");
    }

    private void checkNeighborUpdates(WorldServer world, Block cage, Block ramp, BlockPos[] cores,
                                      BlockPos[] rampCores) {
        for (int i = 0; i < cores.length; i++) {
            EnumFacing facing = FACINGS[i];
            world.notifyNeighborsOfStateChange(cores[i], cage, true);
            world.notifyNeighborsOfStateChange(rampCores[i], ramp, true);
        }
        for (int i = 0; i < cores.length; i++) {
            for (int[] o : CAGE_OFFSETS) {
                BlockPos pos = cellPos(cores[i], FACINGS[i], o[0], o[1], o[2]);
                if (world.getBlockState(pos).getBlock() != cage) {
                    throw new AssertionError("neighbor update removed cage cell " + pos);
                }
            }
            for (int[] o : RAMP_OFFSETS) {
                BlockPos pos = cellPos(rampCores[i], FACINGS[i], o[0], o[1], o[2]);
                if (world.getBlockState(pos).getBlock() != ramp) {
                    throw new AssertionError("neighbor update removed ramp cell " + pos);
                }
            }
        }
        passed.add("neighbor updates keep all 4 cage+ramp pairs intact");
    }

    // ------------------------------------------------------------ dismantle and drops

    private void checkDismantleAndDrops(WorldServer world, Block cage, Block ramp, BlockPos[] cores,
                                        BlockPos[] rampCores) {
        // Pair 3: the breaker check already removed the cage and its drop; the ramp stays.
        int i = 3;
        EnumFacing facing = FACINGS[i];
        BlockPos cageCore = cores[i];
        BlockPos rampCore = rampCores[i];
        expectGone(world, cage, cageCore, facing, CAGE_OFFSETS);
        for (int[] o : RAMP_OFFSETS) {
            BlockPos pos = cellPos(rampCore, facing, o[0], o[1], o[2]);
            if (world.getBlockState(pos).getBlock() != ramp) {
                throw new AssertionError("breaker cage break removed ramp cell " + pos);
            }
        }
        removeDrops(world, cageCore, 8.0D);
        // Same pair: break a ramp DUMMY (front-bottom) cell; whole ramp goes, one ramp item drops.
        BlockPos rampDummy = cellPos(rampCore, facing, 0, 0, -1);
        if (!world.destroyBlock(rampDummy, true)) throw new AssertionError("ramp dummy break returned false");
        expectGone(world, ramp, rampCore, facing, RAMP_OFFSETS);
        expectItemDrop(world, rampCore, ramp, 1);
        removeDrops(world, rampCore, 8.0D);

        // Pair 2: break the cage CORE and the ramp CORE.
        i = 2;
        facing = FACINGS[i];
        cageCore = cores[i];
        rampCore = rampCores[i];
        removeDrops(world, cageCore, 8.0D);
        if (!world.destroyBlock(cageCore, true)) throw new AssertionError("cage core break returned false");
        expectGone(world, cage, cageCore, facing, CAGE_OFFSETS);
        expectItemDrop(world, cageCore, cage, 1);
        removeDrops(world, cageCore, 8.0D);
        if (!world.destroyBlock(rampCore, true)) throw new AssertionError("ramp core break returned false");
        expectGone(world, ramp, rampCore, facing, RAMP_OFFSETS);
        expectItemDrop(world, rampCore, ramp, 1);
        removeDrops(world, rampCore, 8.0D);
        passed.add("breaking any cell dismantles the whole structure (dummy or core) and drops exactly one item");
    }

    private static void expectGone(WorldServer world, Block block, BlockPos core, EnumFacing facing,
                                   int[][] offsets) {
        for (int[] o : offsets) {
            BlockPos pos = cellPos(core, facing, o[0], o[1], o[2]);
            if (world.getBlockState(pos).getBlock() != Blocks.AIR) {
                throw new AssertionError(block.getRegistryName() + " left "
                        + world.getBlockState(pos) + " at " + pos);
            }
            if (world.getTileEntity(pos) != null) {
                throw new AssertionError(block.getRegistryName() + " left a TE at " + pos);
            }
        }
    }

    private static List<EntityItem> nearbyDrops(WorldServer world, BlockPos core, double radius) {
        List<EntityItem> out = new ArrayList<>();
        for (EntityItem item : world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(core).grow(radius))) {
            if (!item.isDead) out.add(item);
        }
        return out;
    }

    private static void removeDrops(WorldServer world, BlockPos core, double radius) {
        for (EntityItem item : nearbyDrops(world, core, radius)) {
            item.setDead();
            world.removeEntity(item);
        }
    }

    private static void expectItemDrop(WorldServer world, BlockPos core, Block block, int count) {
        List<EntityItem> drops = nearbyDrops(world, core, 8.0D);
        if (drops.size() != count) {
            throw new AssertionError("expected " + count + " drop(s) of " + block.getRegistryName()
                    + " but found " + drops.size());
        }
        Item expected = Item.getItemFromBlock(block);
        for (EntityItem drop : drops) {
            ItemStack stack = drop.getItem();
            if (stack.getItem() != expected || stack.getCount() != 1) {
                throw new AssertionError("wrong drop " + stack + " expected " + block.getRegistryName());
            }
        }
    }

    // ------------------------------------------------------------ helpers

    private static Item requireItem(String id) throws CommandException {
        Item item = Item.getByNameOrId("ntmdoors:" + id);
        if (item == null) throw new CommandException("Unknown item: ntmdoors:" + id);
        return item;
    }

    private static Block requireBlock(String id) throws CommandException {
        Block block = Block.getBlockFromName("ntmdoors:" + id);
        if (block == null) throw new CommandException("Unknown block: ntmdoors:" + id);
        return block;
    }

    private static EntityPlayer otherFake(WorldServer world) throws Exception {
        Class<?> profileClass = Class.forName("com.mojang.authlib.GameProfile");
        Object profile = profileClass.getConstructor(UUID.class, String.class)
                .newInstance(UUID.randomUUID(), "ArmorCageOther");
        Method get = FakePlayerFactory.class.getMethod("get", WorldServer.class, profileClass);
        return (EntityPlayer) get.invoke(null, world, profile);
    }

    private static void tickTile(WorldServer world, BlockPos pos, int ticks) throws Exception {
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof ITickable)) throw new AssertionError("not tickable: " + te);
        for (int i = 0; i < ticks; i++) ((ITickable) te).update();
    }

    private static void enterCode(WorldServer world, BlockPos keypadPos, TileEntity keypad, String code)
            throws Exception {
        tickTile(world, keypadPos, 6);
        for (char c : code.toCharArray()) {
            int digit = c - '0';
            int id = digit == 0 ? 10 : 9 - digit;
            call(keypad, "pressButton", id);
        }
        call(keypad, "pressButton", 11);
    }

    private static Object field(Object target, String name) throws Exception {
        java.lang.reflect.Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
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

    private static boolean callBoolean(Object target, String method, Object... args) throws Exception {
        return Boolean.TRUE.equals(call(target, method, args));
    }

    private static Class<?> wrap(Class<?> type) {
        if (!type.isPrimitive()) return type;
        if (type == boolean.class) return Boolean.class;
        if (type == int.class) return Integer.class;
        if (type == long.class) return Long.class;
        if (type == float.class) return Float.class;
        if (type == double.class) return Double.class;
        if (type == byte.class) return Byte.class;
        if (type == short.class) return Short.class;
        if (type == char.class) return Character.class;
        return type;
    }

    private static int[][] buildWallCageOffsets() {
        int[][] out = new int[30][3];
        int index = 0;
        out[index++] = new int[]{0, 0, 0};
        for (int dy = 0; dy < 5; dy++) {
            for (int lz = -1; lz <= 0; lz++) {
                for (int lx = -1; lx <= 1; lx++) {
                    if (dy == 0 && lx == 0 && lz == 0) continue;
                    out[index++] = new int[]{lx, dy, lz};
                }
            }
        }
        return out;
    }

    private static int[][] buildCageOffsets() {
        int[][] out = new int[45][3];
        int index = 0;
        for (int dy = 0; dy < 5; dy++) {
            for (int lz = -1; lz <= 1; lz++) {
                for (int lx = -1; lx <= 1; lx++) {
                    out[index++] = new int[]{lx, dy, lz};
                }
            }
        }
        return out;
    }

    private static BlockPos cellPos(BlockPos core, EnumFacing facing, int lx, int dy, int lz) {
        int dx, dz;
        switch (facing) {
            case EAST: dx = -lz; dz = lx; break;
            case SOUTH: dx = -lx; dz = -lz; break;
            case WEST: dx = lz; dz = -lx; break;
            default: dx = lx; dz = lz; break;
        }
        return core.add(dx, dy, dz);
    }
}
