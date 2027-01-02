// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.door.DoorDecl;
import com.ntmdoors.door.DoorDecls;
import com.ntmdoors.tile.TileEntityDoorGeneric;
import com.ntmdoors.tile.TileEntityDoorPart;
import com.ntmdoors.util.Facings;
import com.ntmdoors.util.Names;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * One block instance per door variant. The door is a multiblock: one CORE cell (tile entity with the
 * logic) and any number of DUMMY cells (tile entity that points at the core). All cells share the same
 * block. Rendering is done by a TESR on the core, so the block itself is invisible.
 *
 * <p>Each {@link DoorDecl} is registered as the normal door, a {@code _locked} twin that is driven
 * by redstone, keypads and scanners, and a {@code _security} variant that only a bound Keycard
 * Scanner (or the Creative Keycard) opens. All variants share the same declaration; the variant
 * only affects the registry name and the access rules, so they can never drift out of sync with
 * the door definition.</p>
 */
public class BlockDoorGeneric extends Block {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;
    public static final PropertyEnum<Part> PART = PropertyEnum.create("part", Part.class);
    /**
     * True on the open centre cells of doors that become passable (the silo hatch). Changing the
     * reported material is the only way to make vanilla falling blocks treat an open hatch as air
     * while still keeping the door block itself in place.
     */
    public static final PropertyBool PASS = PropertyBool.create("pass");

    public enum Part implements IStringSerializable {
        CORE, DUMMY;

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    /** The registered forms of a door declaration. */
    public enum Variant {
        NORMAL("", ""),
        LOCKED("_locked", " (Locked)"),
        /** Bound scanners and the Creative Keycard open it; redstone, keypads and hand clicks are refused. */
        SECURITY("_security", " (Security)");

        /** Registry/translation key suffix appended to the declaration name. */
        public final String suffix;
        /** Suffix used for the fallback display name when the language file has no entry. */
        public final String displaySuffix;

        Variant(String suffix, String displaySuffix) {
            this.suffix = suffix;
            this.displaySuffix = displaySuffix;
        }
    }

    public final DoorDecl decl;
    public final Variant variant;
    /** Locked twins refuse hand clicks; keypads, scanners and redstone drive them. */
    public final boolean locked;

    /** Three real hours of continuous mining at 20 ticks per second, regardless of the tool. */
    private static final float SECURITY_BREAK_DAMAGE_PER_TICK = 1F / (3F * 60F * 60F * 20F);

    /** True for the {@code _security} form: scanners and the Creative Keycard, nothing else. */
    public boolean isSecurity() {
        return variant == Variant.SECURITY;
    }

    public BlockDoorGeneric(DoorDecl decl, Variant variant) {
        super(Material.IRON);
        this.decl = decl;
        this.variant = variant;
        this.locked = variant == Variant.LOCKED;
        String name = decl.name + variant.suffix;
        setRegistryName(NTMDoors.MODID, name);
        setTranslationKey(NTMDoors.MODID + "." + name);
        setCreativeTab(NTMDoors.TAB);
        setHardness(isSecurity() ? 216000F : decl.hardness);
        setResistance(isSecurity() ? 6000000F : decl.resistance);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH)
                .withProperty(PART, Part.CORE).withProperty(PASS, false));
    }

    /** Security doors take three real hours to break; normal and locked doors keep their old speed. */
    @Override
    public float getPlayerRelativeBlockHardness(IBlockState state, EntityPlayer player, World world, BlockPos pos) {
        if (isSecurity()) return SECURITY_BREAK_DAMAGE_PER_TICK;
        return super.getPlayerRelativeBlockHardness(state, player, world, pos);
    }

    // ------------------------------------------------------------ block state

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, PART, PASS);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState()
                .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
                .withProperty(PART, (meta & 4) != 0 ? Part.DUMMY : Part.CORE)
                .withProperty(PASS, false);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(PART) == Part.DUMMY ? 4 : 0);
    }

    // ------------------------------------------------------------ tile entities

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return state.getValue(PART) == Part.CORE ? new TileEntityDoorGeneric() : new TileEntityDoorPart();
    }

    /** Records the placer as the owner of a security door when a normal block placement path is used. */
    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer,
                                ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        if (world.isRemote || !isSecurity() || !(placer instanceof EntityPlayer)) return;
        TileEntityDoorGeneric core = getCore(world, pos, state);
        if (core != null) core.setOwner((EntityPlayer) placer);
    }

    /**
     * Re-links the dummies of a newly added core. WorldEdit and schematic tools copy the source
     * core position into every dummy's NBT, so a pasted dummy would otherwise drive the original
     * door; the dummy-side repair happens lazily in {@link #getCorePos}.
     */
    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (world.isRemote || state.getValue(PART) != Part.CORE) return;
        EnumFacing facing = state.getValue(FACING);
        for (BlockPos off : activeCells(world, pos)) {
            if (off.equals(BlockPos.ORIGIN)) continue;
            BlockPos cell = pos.add(off);
            IBlockState cellState = world.getBlockState(cell);
            if (cellState.getBlock() != this || cellState.getValue(PART) != Part.DUMMY) continue;
            TileEntity te = world.getTileEntity(cell);
            if (te instanceof TileEntityDoorPart) {
                TileEntityDoorPart part = (TileEntityDoorPart) te;
                if (!pos.equals(part.corePos)) part.setCorePos(pos);
            }
        }
    }

    @Nullable
    public BlockPos getCorePos(IBlockAccess world, BlockPos pos, IBlockState state) {
        if (state.getValue(PART) == Part.CORE) return pos;
        TileEntity te = world.getTileEntity(pos);
        return te instanceof TileEntityDoorPart ? ((TileEntityDoorPart) te).corePos : null;
    }

    @Nullable
    public TileEntityDoorGeneric getCore(IBlockAccess world, BlockPos pos, IBlockState state) {
        BlockPos corePos = getCorePos(world, pos, state);
        if (corePos == null) return null;
        TileEntity te = world.getTileEntity(corePos);
        return te instanceof TileEntityDoorGeneric ? (TileEntityDoorGeneric) te : null;
    }

    /**
     * True when {@code corePos} is a CORE of the same door declaration whose current footprint
     * contains {@code cellPos}. Copied or moved parts can keep an absolute core link from the
     * original door; this check rejects that stale link before it can break the original.
     */
    public boolean claimsCell(IBlockAccess world, BlockPos corePos, BlockPos cellPos) {
        if (world instanceof World && !((World) world).isBlockLoaded(corePos)) return false;
        IBlockState coreState = world.getBlockState(corePos);
        Block block = coreState.getBlock();
        if (!(block instanceof BlockDoorGeneric)) return false;
        BlockDoorGeneric core = (BlockDoorGeneric) block;
        if (core.decl != decl || coreState.getValue(PART) != Part.CORE) return false;
        EnumFacing inverse = Facings.inverse(coreState.getValue(FACING));
        int relX = cellPos.getX() - corePos.getX();
        int relY = cellPos.getY() - corePos.getY();
        int relZ = cellPos.getZ() - corePos.getZ();
        int localX = (int) Math.round(Facings.worldX(relX, relZ, inverse));
        int localZ = (int) Math.round(Facings.worldZ(relX, relZ, inverse));
        // A grown Roller Curtin owns more cells than the base 3x3 declaration; ask the core's
        // tile entity for the size it currently has.
        return decl.containsCell(localX, relY, localZ)
                || (decl == DoorDecls.ROLLER_CURTIN && activeDecl(world, corePos).containsCell(localX, relY, localZ));
    }

    /** The declaration of the core at {@code corePos}: its current Roller Curtin size, or this block's decl. */
    private DoorDecl activeDecl(IBlockAccess world, BlockPos corePos) {
        if (decl == DoorDecls.ROLLER_CURTIN) {
            TileEntity te = world.getTileEntity(corePos);
            if (te instanceof TileEntityDoorGeneric) {
                DoorDecl d = ((TileEntityDoorGeneric) te).getDecl();
                if (d != null) return d;
            }
        }
        return decl;
    }

    /** Cell offsets of the core at {@code corePos}, including grown Roller Curtin sizes. */
    private BlockPos[] activeCells(IBlockAccess world, BlockPos corePos) {
        EnumFacing facing = world.getBlockState(corePos).getValue(FACING);
        return activeDecl(world, corePos).getCells(facing);
    }

    /**
     * Finds the live core whose footprint contains this dummy cell. Used when a copied cell's
     * stored core still points at the original door.
     */
    @Nullable
    public BlockPos findCore(IBlockAccess world, BlockPos pos, IBlockState state) {
        if (state.getValue(PART) != Part.DUMMY) return pos;
        EnumFacing facing = state.getValue(FACING);
        for (BlockPos off : decl.getCells(facing)) {
            BlockPos candidate = pos.subtract(off);
            if (world instanceof World && !((World) world).isBlockLoaded(candidate)) continue;
            if (claimsCell(world, candidate, pos)) return candidate;
        }
        if (decl != DoorDecls.ROLLER_CURTIN) return null;
        // A grown Roller Curtin's core may sit up to the maximum size away along the width axis
        // and below this cell; check those possible core cells when the stored link is stale.
        for (int lx = -(DoorDecls.ROLLER_CURTIN_MAX_WIDTH - 1); lx <= DoorDecls.ROLLER_CURTIN_MAX_WIDTH - 1; lx++) {
            for (int ly = 0; ly < DoorDecls.ROLLER_CURTIN_MAX_HEIGHT; ly++) {
                int dx = (int) Math.round(Facings.worldX(lx, 0, facing));
                int dz = (int) Math.round(Facings.worldZ(lx, 0, facing));
                BlockPos candidate = pos.add(dx, -ly, dz);
                if (candidate.equals(pos)) continue;
                if (world instanceof World && !((World) world).isBlockLoaded(candidate)) continue;
                if (claimsCell(world, candidate, pos)) return candidate;
            }
        }
        return null;
    }

    /**
     * The core that currently owns this cell. A copied part can keep the original core position,
     * so validate the stored link before using it and fall back to a local search.
     */
    @Nullable
    public TileEntityDoorGeneric getOwningCore(IBlockAccess world, BlockPos pos, IBlockState state) {
        return getOwningCore(world, pos, state, true);
    }

    @Nullable
    private TileEntityDoorGeneric getOwningCore(IBlockAccess world, BlockPos pos, IBlockState state,
                                                boolean repair) {
        TileEntityDoorGeneric core = getCore(world, pos, state);
        if (core != null && claimsCell(world, core.getPos(), pos)) return core;
        BlockPos owner = findCore(world, pos, state);
        if (owner == null) return null;
        // Repair the stored link as soon as an interaction finds the real core.
        if (repair && state.getValue(PART) == Part.DUMMY) {
            TileEntity partTe = world.getTileEntity(pos);
            if (partTe instanceof TileEntityDoorPart) {
                ((TileEntityDoorPart) partTe).setCorePos(owner);
            }
        }
        TileEntity te = world.getTileEntity(owner);
        return te instanceof TileEntityDoorGeneric ? (TileEntityDoorGeneric) te : null;
    }

    // ------------------------------------------------------------ shape / collision

    /**
     * Collision boxes of the CURRENT animation state, clipped to this cell and expressed relative
     * to this cell. When {@code forSelection} is true, the closed shape is used as a fallback for
     * open doors that have no boxes at all (the transition seal is pass-through when open), so they
     * can still be clicked shut.
     */
    private List<AxisAlignedBB> getLocalBoxes(IBlockState state, IBlockAccess world, BlockPos pos,
                                              boolean forSelection, float partialTicks) {
        List<AxisAlignedBB> out = new ArrayList<>(4);
        BlockPos corePos = getCorePos(world, pos, state);
        TileEntity te = corePos == null ? null : world.getTileEntity(corePos);
        if (!(te instanceof TileEntityDoorGeneric)) {
            out.add(FULL_BLOCK_AABB);
            return out;
        }
        TileEntityDoorGeneric core = (TileEntityDoorGeneric) te;
        EnumFacing facing = state.getValue(FACING);
        float open = core.getOpenFraction(partialTicks);
        // Collision follows the animation: the boxes are generated from the same state and timer as
        // the renderer, cached once per tick by the core. Selection uses partial ticks so the
        // outline hugs the panel between ticks.
        float boxOpen = core.isBreached() ? 1F : open;
        boolean mirrored = core.isMirroredLeaf();
        AxisAlignedBB[] boxes = forSelection
                ? getDoorSelectionBoxes(state, core, facing, boxOpen, !core.isBreached(), mirrored)
                : getDoorCollisionBoxes(state, core, facing);
        if (forSelection && boxOpen >= 0.9999F && boxes.length == 0) {
            // Pass-through doors (for example the transition seal) still need a click target when open.
            boxes = getDoorSelectionBoxes(state, core, facing, core.isBreached() ? 1F : 0F,
                    !core.isBreached(), mirrored);
        }
        double ox = corePos.getX() + 0.5 - pos.getX();
        double oy = corePos.getY() - pos.getY();
        double oz = corePos.getZ() + 0.5 - pos.getZ();
        for (AxisAlignedBB b : boxes) {
            double x1 = Math.max(b.minX + ox, 0), y1 = Math.max(b.minY + oy, 0), z1 = Math.max(b.minZ + oz, 0);
            double x2 = Math.min(b.maxX + ox, 1), y2 = Math.min(b.maxY + oy, 1), z2 = Math.min(b.maxZ + oz, 1);
            if (x2 > x1 && y2 > y1 && z2 > z1) out.add(new AxisAlignedBB(x1, y1, z1, x2, y2, z2));
        }
        return out;
    }

    /**
     * Boxes for the current block state, relative to the core cell's bottom centre. Doors with a
     * persisted mount orientation override this so shape queries follow the placed orientation.
     */
    public AxisAlignedBB[] getMountedBoxes(IBlockState state, float open, boolean collision,
                                           boolean includeStatic, boolean includeMoving,
                                           boolean mirrored) {
        return decl.getBoxes(state.getValue(FACING), open, collision, includeStatic, includeMoving,
                mirrored);
    }

    /**
     * Mount-aware boxes for the given core, using its current Roller Curtin size when it has
     * grown and the core's current swing direction for swing-away doors.
     */
    public AxisAlignedBB[] getMountedBoxes(IBlockState state, @Nullable TileEntityDoorGeneric core,
                                           float open, boolean collision, boolean includeStatic,
                                           boolean includeMoving, boolean mirrored) {
        if (core != null && decl == DoorDecls.ROLLER_CURTIN) {
            DoorDecl active = core.getDecl();
            if (active != null) {
                return active.getBoxes(state.getValue(FACING), open, collision, includeStatic,
                        includeMoving, mirrored);
            }
        }
        if (core != null && core.isSwingReversed()) {
            DoorDecl active = core.getDecl();
            if (active != null) {
                return active.getBoxes(state.getValue(FACING), open, collision, includeStatic,
                        includeMoving, mirrored, true);
            }
        }
        return getMountedBoxes(state, open, collision, includeStatic, includeMoving, mirrored);
    }

    /** Collision boxes in core-cell local space for the current state. Overridden by surface-mounted doors. */
    protected AxisAlignedBB[] getDoorCollisionBoxes(IBlockState state, TileEntityDoorGeneric core,
                                                     EnumFacing facing) {
        return core.getCollisionBoxes(facing);
    }

    /** Selection boxes in core-cell local space for the current state. Overridden by surface-mounted doors. */
    protected AxisAlignedBB[] getDoorSelectionBoxes(IBlockState state, TileEntityDoorGeneric core,
                                                     EnumFacing facing, float open, boolean includeMoving,
                                                     boolean mirrored) {
        DoorDecl active = core == null ? null : core.getDecl();
        boolean reversed = core != null && core.isSwingReversed();
        return (active == null ? decl : active).getBoxes(facing, open, false, true, includeMoving,
                mirrored, reversed);
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox,
                                      List<AxisAlignedBB> collidingBoxes, @Nullable Entity entity, boolean isActualState) {
        // A fully open pass-through cell has no collision at all, including its frame cells.
        if (decl.passFallingWhenOpen && state.getValue(PASS)) return;
        // Open doors should never catch mobs on their frame/leaf edges. Players still collide with
        // the open frame, but the doorway itself is already clear.
        if (entity instanceof EntityLiving && !(entity instanceof EntityPlayer)
                && isPassableNow(state, world, pos)) {
            return;
        }
        for (AxisAlignedBB b : getLocalBoxes(state, world, pos, false, 1F)) {
            addCollisionBoxToList(pos, entityBox, collidingBoxes, b);
        }
    }

    @Nullable
    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start, Vec3d end) {
        // Open pass-through cells must not catch projectiles (for example ICBM missiles). The
        // surrounding frame cells are still clickable, so the hatch can be closed by hand.
        if (decl.passFallingWhenOpen && state.getValue(PASS)) return null;
        RayTraceResult best = null;
        double bestDist = Double.MAX_VALUE;
        for (AxisAlignedBB b : getLocalBoxes(state, world, pos, true, 1F)) {
            RayTraceResult r = rayTrace(pos, start, end, b);
            if (r != null) {
                double d = r.hitVec.squareDistanceTo(start);
                if (d < bestDist) {
                    best = r;
                    bestDist = d;
                }
            }
        }
        return best;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public AxisAlignedBB getSelectedBoundingBox(IBlockState state, World world, BlockPos pos) {
        List<AxisAlignedBB> boxes = getLocalBoxes(state, world, pos, true, Minecraft.getMinecraft().getRenderPartialTicks());
        if (boxes.isEmpty()) {
            TileEntityDoorGeneric core = getCore(world, pos, state);
            // Empty dummy cells (for example the clearance cell in front of an open-swing door)
            // must not fall back to a full-block outline. A breached panel cell also has no
            // click target; only intact cells with actual geometry are selectable.
            BlockPos corePos = core == null ? null : core.getPos();
            if (core != null && (corePos == null || !corePos.equals(pos) || core.isBreached())) {
                // Block.NULL_AABB is null (it means "no collision"), so it cannot be offset.
                // Use an actual zero-volume box for the client's selection renderer instead.
                return new AxisAlignedBB(pos.getX(), pos.getY(), pos.getZ(),
                        pos.getX(), pos.getY(), pos.getZ());
            }
            return FULL_BLOCK_AABB.offset(pos);
        }
        AxisAlignedBB u = boxes.get(0);
        for (int i = 1; i < boxes.size(); i++) u = u.union(boxes.get(i));
        return u.offset(pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return FULL_BLOCK_AABB;
    }

    /**
     * The union of the current animation boxes, so other mods that ask for a single collision box
     * see the moving panel instead of a full cube. A fully open pass-through cell reports no box.
     */
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        // An open door cell must not advertise the union of its frame boxes to pathfinders.
        // The union spans the whole doorway even when the middle is clear, which makes mobs
        // treat the open doorway as a solid wall. Physical collision still uses the individual
        // boxes from addCollisionBoxToList.
        if (isPassableNow(state, world, pos)) return NULL_AABB;
        List<AxisAlignedBB> boxes = getLocalBoxes(state, world, pos, false, 1F);
        if (boxes.isEmpty()) return NULL_AABB;
        AxisAlignedBB u = boxes.get(0);
        for (int i = 1; i < boxes.size(); i++) u = u.union(boxes.get(i));
        return u;
    }

    /** True when the door is open/breached enough to be walked and pathed through. */
    private boolean isPassableNow(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (decl.passFallingWhenOpen && state.getValue(PASS)) return true;
        TileEntityDoorGeneric core = getCore(world, pos, state);
        return core != null && (core.isBreached() || core.getOpenFraction(1F) > 0.5F);
    }

    @Override
    public boolean isPassable(IBlockAccess world, BlockPos pos) {
        return isPassableNow(world.getBlockState(pos), world, pos);
    }

    /** Skip open pass-through cells entirely when tracing blocks or collecting entity collision. */
    @Override
    public boolean canCollideCheck(IBlockState state, boolean hitIfLiquid) {
        if (decl.passFallingWhenOpen && state.getValue(PASS)) return false;
        return super.canCollideCheck(state, hitIfLiquid);
    }

    /** Prefer the language file, but never show a raw translation key if a line is missing. */
    @Override
    public String getLocalizedName() {
        String fallback = decl.displayName + variant.displaySuffix;
        return Names.translationOr(getTranslationKey() + ".name", fallback);
    }

    /**
     * Open pass-through cells report air so {@code BlockFalling.canFallThrough} (and therefore
     * falling sand/gravel entities) treats the open hatch as an empty block. The block itself
     * stays in the world as the door's dummy cell.
     */
    @Override
    public Material getMaterial(IBlockState state) {
        if (decl.passFallingWhenOpen && state.getValue(PASS)) return Material.AIR;
        return super.getMaterial(state);
    }

    /** Never let players replace a live door cell while it is reporting air. */
    @Override
    public boolean isReplaceable(IBlockAccess worldIn, BlockPos pos) {
        IBlockState state = worldIn.getBlockState(pos);
        return state.getBlock() == this && isStalePart(worldIn, pos, state);
    }

    /**
     * True for a dummy cell that no longer belongs to its door: its core is gone, or the cell is
     * outside the current footprint (a leftover from an older, larger declaration). These cells
     * are invisible and would otherwise block normal block placement indefinitely.
     */
    private boolean isStalePart(IBlockAccess world, BlockPos pos, IBlockState state) {
        if (state.getValue(PART) != Part.DUMMY) return false;
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof TileEntityDoorPart)) return true;
        BlockPos corePos = ((TileEntityDoorPart) te).corePos;
        if (corePos == null) return true;
        // Do not force-load the core chunk just to validate a cell on a chunk boundary.
        if (world instanceof World && !((World) world).isBlockLoaded(corePos)) return false;
        return !claimsCell(world, corePos, pos);
    }

    /**
     * Lets vanilla mobs path through open multiblock doors. Without this, WalkNodeProcessor treats
     * the block as an unknown solid and returns BLOCKED even when the door is fully open.
     */
    @Override
    public PathNodeType getAiPathNodeType(IBlockState state, IBlockAccess world, BlockPos pos, @Nullable EntityLiving entity) {
        // WALKABLE rather than DOOR_OPEN: some navigators disable door entry, and the cell is
        // physically passable once the panel has cleared the middle. Closed doors stay iron.
        return isPassableNow(state, world, pos) ? PathNodeType.WALKABLE : PathNodeType.DOOR_IRON_CLOSED;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.INVISIBLE;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @SuppressWarnings("deprecation")
    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }

    // ------------------------------------------------------------ interaction

    /**
     * The facing is set at placement and must stay put. Wrenches from other mods have no business
     * re-orienting a door; the right-click guard also refuses the interaction before it gets here.
     */
    @Override
    public boolean rotateBlock(World world, BlockPos pos, EnumFacing axis) {
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            TileEntityDoorGeneric core = getOwningCore(world, pos, state);
            if (core != null) core.onPlayerUse(player);
        }
        return true;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (world.isRemote) return;
        TileEntityDoorGeneric core = getOwningCore(world, pos, state);
        if (core != null) core.checkRedstone();
    }

    /** Removing any cell removes the whole structure; only the block that was actually broken drops the item. */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            TileEntityDoorGeneric core = getOwningCore(world, pos, state, false);
            if (core != null && core.beginDismantle()) {
                core.unbindFromControllers();
                BlockPos corePos = core.getPos();
                DoorDecl active = core.getDecl();
                for (BlockPos off : (active == null ? decl : active).getCells(state.getValue(FACING))) {
                    BlockPos p = corePos.add(off);
                    if (!p.equals(pos) && world.getBlockState(p).getBlock() == this) {
                        world.setBlockState(p, Blocks.AIR.getDefaultState(), 2);
                    }
                }
                // A footprint change can leave dummy cells outside the current declaration. They
                // still point at this core, so remove them as well instead of orphaning them.
                for (TileEntity te : new ArrayList<>(world.loadedTileEntityList)) {
                    if (!(te instanceof TileEntityDoorPart)) continue;
                    TileEntityDoorPart part = (TileEntityDoorPart) te;
                    if (!corePos.equals(part.corePos)) continue;
                    BlockPos p = part.getPos();
                    if (p.equals(pos) || !world.isBlockLoaded(p)) continue;
                    if (world.getBlockState(p).getBlock() == this) {
                        world.setBlockState(p, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }
        super.breakBlock(world, pos, state);
    }
}
