// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.armor.ShroudArmorEnergy;
import com.ntmdoors.block.BlockArmorCage;
import com.ntmdoors.block.BlockArmorCageRamp;
import com.ntmdoors.compat.GTEnergyCompat;
import com.ntmdoors.config.EnergyConfig;
import com.ntmdoors.energy.EnergyDevice;
import com.ntmdoors.monitor.SecurityEvents;
import com.ntmdoors.util.BlockPositions;
import com.ntmdoors.util.TimedSources;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Core tile entity of the armor cage and the armor cage ramp. For the cage it owns the placer
 * (used by the Redstone Monocle and the Breaker Relay Key), the keypad code, scanner links,
 * opt-in Redstone function and wireless gate input. The ramp core shares this class but stores no
 * access state.
 *
 * <p>The static OBJ is drawn from the core cell and spans the whole multiblock footprint. The
 * anchor stays alive when only the cage OPEN blockstate changes, so the client renderer's glass
 * animation state survives the toggle.</p>
 */
public class TileEntityArmorCage extends TileEntity implements ITickable, EnergyDevice {

    /** Player who placed the cage; gates the Monocle toggle, gate linking and Breaker breaks. */
    @Nullable
    private UUID ownerId;
    private String ownerName = "";

    /** Code a keypad has bound to this cage; empty when no keypad controls it. Server-only. */
    private String keypadCode = "";
    /** Owner of the keypad that bound the code, so a replacement keypad inherits the same owner. */
    @Nullable
    private UUID keypadOwnerId;
    private String keypadOwnerName = "";
    /** Scanner security code remembered on the cage so a replacement scanner keeps it. */
    private String scannerCode = "";
    /** Scanners controlling this cage. Server-only; survives a broken scanner like doors. */
    private final List<BlockPos> boundScanners = new ArrayList<>();

    /** The owner opted this cage in to wireless gate power with the Redstone Monocle. */
    private boolean redstoneEnabled;
    /** Linked gate sources currently powering this cage. */
    private final TimedSources linkedPower = new TimedSources();
    /** Gates that have linked this cage as an output target, for targeted unlinking. */
    private final Set<BlockPos> linkedGates = new LinkedHashSet<>();
    /** Last applied linked-power state, so refresh reports do not repeat open/close requests. */
    private boolean redstonePowered;
    /** Recheck saved power on the first server tick after loading. */
    private boolean redstoneCheckPending;

    /** EU stored for charging armor in the cage or wall mount. */
    private long energyStored;

    /** Armor mounted on the interior stand, indexed HEAD, CHEST, LEGS, FEET. Synced to clients. */
    private final ItemStack[] standArmor = {
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
    };
    /** Approximate armor slot centres above the stand feet, used to pick an empty-hand removal. */
    private static final double[] STAND_SLOT_HEIGHT = {1.55D, 1.00D, 0.45D, 0.15D};

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState,
                                 IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        IBlockState state = getWorld() == null ? null : getWorld().getBlockState(pos);
        double minX = pos.getX() - 1.1D;
        double minY = pos.getY() - 0.1D;
        double minZ = pos.getZ() - 1.1D;
        double maxX = pos.getX() + 2.1D;
        double maxY = pos.getY() + 2.0D;
        double maxZ = pos.getZ() + 2.1D;
        if (state != null && state.getBlock() instanceof BlockArmorCage) {
            maxY = pos.getY() + 5.15D;
        } else if (state == null || !(state.getBlock() instanceof BlockArmorCageRamp)) {
            return super.getRenderBoundingBox();
        }
        return new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /**
     * The default TESR limit is 64 blocks, which makes the cage, wall mount and ramp vanish long
     * before the terrain does. Let the normal chunk and frustum checks decide visibility instead.
     */
    @Override
    public double getMaxRenderDistanceSquared() {
        return Double.MAX_VALUE;
    }

    /** True when this tile entity is the core of an armor cage rather than the shared ramp core. */
    public boolean isCageCore() {
        return world != null && world.getBlockState(pos).getBlock() instanceof BlockArmorCage;
    }

    // ------------------------------------------------------------ ownership

    /** Server side: records the player who placed the cage. */
    public void setOwner(EntityPlayer player) {
        if (world == null || world.isRemote || player == null || ownerId != null) return;
        ownerId = player.getUniqueID();
        ownerName = player.getName();
        markDirty();
    }

    @Nullable
    public UUID getOwnerId() {
        return ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public boolean isOwnedBy(EntityPlayer player) {
        return player != null && ownerId != null && ownerId.equals(player.getUniqueID());
    }

    // ------------------------------------------------------------ keypad binding

    /** True while a keypad code controls this cage. The binding survives that keypad breaking. */
    public boolean isKeypadBound() {
        return !keypadCode.isEmpty();
    }

    public String getKeypadCode() {
        return keypadCode;
    }

    /** Binds the first keypad code to this cage. Later codes never replace it. */
    public void bindKeypadCode(String code) {
        if (code == null || code.isEmpty() || isKeypadBound()) return;
        keypadCode = code;
        markDirty();
    }

    /** Remembers the keypad owner on the binding so a replacement keypad can inherit it. */
    public void setKeypadOwner(@Nullable UUID ownerId, String ownerName) {
        if (keypadOwnerId != null && ownerId == null) return;
        keypadOwnerId = ownerId;
        keypadOwnerName = ownerName == null ? "" : ownerName;
        markDirty();
    }

    public boolean hasKeypadOwner() {
        return keypadOwnerId != null;
    }

    @Nullable
    public UUID getKeypadOwner() {
        return keypadOwnerId;
    }

    public String getKeypadOwnerName() {
        return keypadOwnerName;
    }

    /** Called by a confirmed keypad reset; the cage can then be bound again. */
    public void clearKeypadCode() {
        if (keypadCode.isEmpty() && keypadOwnerId == null) return;
        keypadCode = "";
        keypadOwnerId = null;
        keypadOwnerName = "";
        markDirty();
    }

    // ------------------------------------------------------------ scanner binding

    /** The scanner security code remembered by this cage, or an empty string. */
    public String getScannerCode() {
        return scannerCode;
    }

    /** Remembers a scanner's code so a replacement scanner adopts it instead of resetting. */
    public void setScannerCode(String code) {
        if (code == null || code.isEmpty() || code.equals(scannerCode)) return;
        scannerCode = code;
        markDirty();
    }

    /** Called by a confirmed scanner reset; a new code can then be set. */
    public void clearScannerCode() {
        if (scannerCode.isEmpty()) return;
        scannerCode = "";
        markDirty();
    }

    /** True when at least one scanner controls this cage. */
    public boolean isBoundToScanner() {
        return !boundScanners.isEmpty();
    }

    /** True when the scanner at {@code scannerPos} controls this cage. */
    public boolean isBoundToScanner(BlockPos scannerPos) {
        return scannerPos != null && boundScanners.contains(scannerPos);
    }

    /** Scanners controlling this cage, in binding order. Server-side data. */
    public List<BlockPos> getBoundScanners() {
        return new ArrayList<>(boundScanners);
    }

    /** Adds a scanner to this cage. A cage may be controlled by several scanners. */
    public void bindToScanner(BlockPos scannerPos) {
        if (scannerPos == null) return;
        BlockPos scanner = scannerPos.toImmutable();
        if (boundScanners.contains(scanner)) return;
        boundScanners.add(scanner);
        markDirty();
    }

    // ------------------------------------------------------------ access control

    /** True when the cage is open (the shared OPEN blockstate on every cell). */
    public boolean isOpen() {
        if (world == null) return false;
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof BlockArmorCage && state.getValue(BlockArmorCage.OPEN);
    }

    /** True while any bound scanner is in Lockdown Mode. */
    public boolean isLockedDown() {
        if (world == null) return false;
        for (BlockPos scannerPos : boundScanners) {
            TileEntity te = world.getTileEntity(scannerPos);
            if (te instanceof TileEntityKeycardScanner
                    && ((TileEntityKeycardScanner) te).isLockdown()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Server side: opens the cage. Scanner lockdown refuses unless {@code override} is set;
     * net-wide shutdown/lockdown always refuse and try to close it.
     */
    public boolean requestOpen(boolean override) {
        if (world == null || world.isRemote) return false;
        if (SecurityEvents.isShutdown(world, pos) || SecurityEvents.isLockdown(world, pos)) {
            requestClose();
            return false;
        }
        if (!override && isLockedDown()) return false;
        return BlockArmorCage.setCageOpen(world, pos, true);
    }

    /** Server side: closes the cage unless a living entity is inside. */
    public boolean requestClose() {
        if (world == null || world.isRemote) return false;
        return BlockArmorCage.setCageOpen(world, pos, false);
    }

    /**
     * Server side: a Creative Keycard (including themed creative cards) toggles the cage directly,
     * bypassing the lock, keypad/scanner bindings and scanner lockdown like it does for doors.
     * Net-wide shutdown/lockdown still outrank the card, as they do for doors.
     */
    public boolean toggleCreative(EntityPlayer player) {
        if (world == null || world.isRemote || player == null) return false;
        if (SecurityEvents.isShutdown(world, pos)) {
            requestClose();
            player.sendStatusMessage(new TextComponentTranslation(
                    "ntmdoors.msg.system_shutdown"), true);
            return false;
        }
        if (SecurityEvents.isLockdown(world, pos)) {
            requestClose();
            player.sendStatusMessage(new TextComponentTranslation(
                    "ntmdoors.msg.system_lockdown"), true);
            return false;
        }
        boolean opening = !isOpen();
        boolean changed = toggle(true);
        if (opening && changed) {
            TextComponentTranslation text = new TextComponentTranslation(
                    "ntmdoors.msg.cage_overridden");
            text.getStyle().setColor(net.minecraft.util.text.TextFormatting.LIGHT_PURPLE);
            player.sendStatusMessage(text, true);
        }
        return changed;
    }

    /** Server side: toggles the cage when a keypad code or card is accepted. */
    public boolean toggle(boolean override) {
        return isOpen() ? requestClose() : requestOpen(override);
    }

    public boolean toggle() {
        return toggle(false);
    }

    // ------------------------------------------------------------ redstone access

    public boolean isRedstoneEnabled() {
        return redstoneEnabled;
    }

    /** Wireless gate links only reach a cage that its owner enabled with the Redstone Monocle. */
    public boolean acceptsRedstone() {
        return ownerId != null && redstoneEnabled;
    }

    /**
     * Server side: the owner toggles whether this cage accepts wireless Redstone Gate power.
     * Other players are refused. Disabling clears the gate links and closes an open cage.
     */
    public boolean toggleRedstoneAccess(EntityPlayer player) {
        if (world == null || world.isRemote || player == null) return false;
        if (ownerId == null) {
            reject(player, new TextComponentTranslation(
                    "ntmdoors.msg.armor_cage_redstone_no_owner"));
            return false;
        }
        if (!ownerId.equals(player.getUniqueID())) {
            String owner = ownerName.isEmpty() ? "the owner" : ownerName;
            reject(player, new TextComponentTranslation(
                    "ntmdoors.msg.armor_cage_redstone_owner_only", owner));
            return false;
        }
        ownerName = player.getName();
        setRedstoneEnabled(!redstoneEnabled);
        player.sendStatusMessage(new TextComponentTranslation(redstoneEnabled
                ? "ntmdoors.msg.armor_cage_redstone_enabled"
                : "ntmdoors.msg.armor_cage_redstone_disabled"), true);
        return true;
    }

    private void setRedstoneEnabled(boolean value) {
        if (redstoneEnabled == value) return;
        redstoneEnabled = value;
        if (!value) {
            if (redstonePowered) {
                redstonePowered = false;
            }
            linkedPower.clear();
            unlinkAllLoadedGates();
            // Switching the Redstone function off closes an open cage, like a disabled door.
            requestClose();
        }
        markDirty();
    }

    private void reject(EntityPlayer player, TextComponentTranslation text) {
        world.playSound(null, pos, SoundEvents.BLOCK_METAL_PRESSPLATE_CLICK_ON,
                SoundCategory.BLOCKS, 1F, 0.6F);
        player.sendStatusMessage(text, true);
    }

    /** Server side: a linked Redstone Gate reports its output. */
    public void setLinkedPower(BlockPos gatePos, boolean powered) {
        if (world == null || world.isRemote || gatePos == null) return;
        if (!acceptsRedstone()) return;
        TimedSources.Update change = linkedPower.apply(gatePos, powered,
                world.getTotalWorldTime(), RedstoneBinding.LINK_TIMEOUT_TICKS);
        if (change == TimedSources.Update.NONE || change == TimedSources.Update.REFRESHED) return;
        checkLinkedPower();
    }

    private void checkLinkedPower() {
        if (world == null || world.isRemote) return;
        boolean active = linkedPower.isActive(world.getTotalWorldTime());
        if (active == redstonePowered) return;
        redstonePowered = active;
        markDirty();
        if (active) {
            requestOpen(false);
        } else {
            requestClose();
        }
    }

    public void onGateLinked(BlockPos gatePos) {
        if (gatePos == null) return;
        if (linkedGates.add(gatePos.toImmutable())) markDirty();
    }

    public void onGateUnlinked(BlockPos gatePos) {
        if (gatePos == null) return;
        if (linkedGates.remove(gatePos)) markDirty();
    }

    /** Server side: drops this cage from every loaded gate's receiver list. */
    private void unlinkAllLoadedGates() {
        if (world == null || world.isRemote) return;
        BlockPos self = pos.toImmutable();
        linkedGates.clear();
        for (TileEntity te : new ArrayList<>(world.loadedTileEntityList)) {
            if (te instanceof RedstoneBindingHost) {
                ((RedstoneBindingHost) te).getRedstoneBinding().onCageRemoved(self);
            }
        }
    }

    // ------------------------------------------------------------ interior armor stand

    /** Armor mounted in {@code slot} (HEAD, CHEST, LEGS or FEET), or an empty stack. */
    public ItemStack getStandArmor(EntityEquipmentSlot slot) {
        int index = standSlotIndex(slot);
        return index < 0 ? ItemStack.EMPTY : standArmor[index];
    }

    public boolean hasStandArmor() {
        for (ItemStack stack : standArmor) {
            if (!stack.isEmpty()) return true;
        }
        return false;
    }

    private static int standSlotIndex(EntityEquipmentSlot slot) {
        if (slot == EntityEquipmentSlot.HEAD) return 0;
        if (slot == EntityEquipmentSlot.CHEST) return 1;
        if (slot == EntityEquipmentSlot.LEGS) return 2;
        if (slot == EntityEquipmentSlot.FEET) return 3;
        return -1;
    }

    private void setStandArmor(int index, ItemStack stack) {
        if (index < 0 || index >= standArmor.length) return;
        standArmor[index] = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    /**
     * Server side: typical armor stand mounting on the open cage's stand. Holding an armor piece
     * mounts or swaps it into its slot (taking one item from a stack, or none in creative); an
     * empty hand removes the mounted piece nearest the clicked height into the hand.
     */
    public boolean interactStand(EntityPlayer player, EnumHand hand, double relativeHitY) {
        if (world == null || world.isRemote || player == null || player.isSpectator()) return false;
        if (!isCageCore() || !isOpen()) return false;
        ItemStack held = player.getHeldItem(hand);
        if (!held.isEmpty()) {
            EntityEquipmentSlot slot = EntityLiving.getSlotForItemStack(held);
            int index = standSlotIndex(slot);
            if (index < 0) return false;
            ItemStack current = standArmor[index];
            if (player.capabilities.isCreativeMode && current.isEmpty()) {
                ItemStack placed = held.copy();
                placed.setCount(1);
                setStandArmor(index, placed);
                playArmorSound();
            } else if (held.getCount() > 1 && current.isEmpty()) {
                ItemStack placed = held.copy();
                placed.setCount(1);
                setStandArmor(index, placed);
                held.shrink(1);
                playArmorSound();
            } else {
                ItemStack placed = held.isEmpty() ? ItemStack.EMPTY : held.copy();
                setStandArmor(index, placed);
                player.setHeldItem(hand, current);
                if (!placed.isEmpty()) playArmorSound();
            }
            syncStand();
            return true;
        }
        int best = -1;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < standArmor.length; i++) {
            if (standArmor[i].isEmpty()) continue;
            double dist = Math.abs(relativeHitY - STAND_SLOT_HEIGHT[i]);
            if (dist < bestDist) {
                bestDist = dist;
                best = i;
            }
        }
        if (best < 0) return false;
        ItemStack removed = standArmor[best];
        setStandArmor(best, ItemStack.EMPTY);
        player.setHeldItem(hand, removed);
        playArmorSound();
        syncStand();
        return true;
    }

    private void playArmorSound() {
        world.playSound(null, pos, SoundEvents.ITEM_ARMOR_EQUIP_GENERIC,
                SoundCategory.BLOCKS, 1F, 1F);
    }

    private void syncStand() {
        markDirty();
        if (world != null && !world.isRemote) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    /** Server side: drops the mounted armor pieces when the cage is dismantled. */
    private void dropStandArmor() {
        if (world == null || world.isRemote) return;
        boolean any = false;
        for (int i = 0; i < standArmor.length; i++) {
            ItemStack stack = standArmor[i];
            if (stack.isEmpty()) continue;
            any = true;
            EntityItem drop = new EntityItem(world, pos.getX() + 0.5D, pos.getY() + 2.25D,
                    pos.getZ() + 0.5D, stack.copy());
            drop.motionX = (world.rand.nextDouble() - 0.5D) * 0.1D;
            drop.motionY = 0.2D;
            drop.motionZ = (world.rand.nextDouble() - 0.5D) * 0.1D;
            world.spawnEntity(drop);
            standArmor[i] = ItemStack.EMPTY;
        }
        if (any) markDirty();
    }

    /** Server side: drops this cage from every scanner and keypad that lists it and from every
     * loaded gate link, and drops the armor mounted on its stand. A cage rebuilt in the same
     * position starts fresh.
     */
    public void unbindFromControllers() {
        if (world == null || world.isRemote) return;
        BlockPos self = pos.toImmutable();
        for (TileEntity te : new ArrayList<>(world.loadedTileEntityList)) {
            if (te instanceof TileEntityKeycardScanner) {
                ((TileEntityKeycardScanner) te).unbindCage(self);
            } else if (te instanceof TileEntityDoorKeypad) {
                ((TileEntityDoorKeypad) te).unbindCage(self);
            }
        }
        unlinkAllLoadedGates();
        linkedPower.clear();
        boundScanners.clear();
        linkedGates.clear();
        keypadCode = "";
        keypadOwnerId = null;
        keypadOwnerName = "";
        scannerCode = "";
        redstoneEnabled = false;
        redstonePowered = false;
        energyStored = 0L;
        dropStandArmor();
    }

    // ------------------------------------------------------------ energy / armor charging

    @Override
    public long receiveEnergyFromGate(long maxReceive, boolean simulate) {
        if (world == null || world.isRemote || !EnergyConfig.enabled() || !isCageCore()
                || maxReceive <= 0L) {
            return 0L;
        }
        long capacity = EnergyConfig.armorCageBuffer();
        long stored = Math.max(0L, Math.min(energyStored, capacity));
        long accepted = Math.min(maxReceive, capacity - stored);
        if (accepted <= 0L) return 0L;
        if (!simulate) {
            energyStored = stored + accepted;
            markDirty();
        }
        return accepted;
    }

    @Override
    public long getStoredEnergy() {
        return Math.max(0L, Math.min(energyStored, EnergyConfig.armorCageBuffer()));
    }

    @Override
    public long getEnergyCapacity() {
        return EnergyConfig.armorCageBuffer();
    }

    /**
     * Server side: charges the internal stand armor and any configured Shroud armor worn by a
     * living entity inside the chamber, whether the cage is open or closed. Only the cage/wall
     * mount core runs this; the decorative ramp is excluded. Existing cage buffer energy is used
     * even when the cage is not linked to an Energy Gate.
     */
    private void tickArmorCharging() {
        if (!EnergyConfig.enabled()) return;
        long capacity = EnergyConfig.armorCageBuffer();
        if (energyStored > capacity) {
            energyStored = capacity;
            markDirty();
        }
        if (energyStored < 0L) {
            energyStored = 0L;
            markDirty();
        }
        if (energyStored <= 0L) return;

        boolean allowThirdParty = EnergyConfig.acceptThirdPartyArmors();
        List<ChargeTarget> targets = new ArrayList<>();
        int standTargets = 0;
        for (ItemStack stack : standArmor) {
            ChargeTarget target = targetFor(stack, allowThirdParty);
            if (target != null) {
                targets.add(target);
                standTargets++;
            }
        }
        for (EntityLivingBase occupant : BlockArmorCage.getChamberOccupants(world, pos)) {
            for (EntityEquipmentSlot slot : new EntityEquipmentSlot[]{
                    EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST,
                    EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET}) {
                ChargeTarget target = targetFor(occupant.getItemStackFromSlot(slot),
                        allowThirdParty);
                if (target != null) targets.add(target);
            }
        }
        if (targets.isEmpty()) return;

        long remaining = Math.max(1L, EnergyConfig.armorCageUsage());
        long startingEnergy = energyStored;
        boolean standChanged = false;
        int remainingTargets = targets.size();
        for (int i = 0; i < targets.size() && remaining > 0L; i++) {
            long share = Math.max(1L, remaining / Math.max(1, remainingTargets));
            long accepted = targets.get(i).receive(Math.min(share, remaining));
            if (accepted > 0L) {
                accepted = Math.min(accepted, remaining);
                energyStored -= accepted;
                remaining -= accepted;
                if (i < standTargets) standChanged = true;
            }
            remainingTargets--;
        }
        if (energyStored != startingEnergy) markDirty();
        if (standChanged) syncStand();
    }

    /**
     * One armor piece that can absorb cage energy this tick. Configured Security Shroud pieces
     * use the built-in NBT buffer; other armor crafts are included only when
     * {@code energy.AcceptThirdPartyArmors} is true and they expose Forge Energy or GregTech
     * electric-item storage.
     */
    private static final class ChargeTarget {
        private enum Kind { SHROUD, FORGE, GT }

        private final ItemStack stack;
        private final Kind kind;
        @Nullable
        private final IEnergyStorage forge;

        private ChargeTarget(ItemStack stack, Kind kind, @Nullable IEnergyStorage forge) {
            this.stack = stack;
            this.kind = kind;
            this.forge = forge;
        }

        static ChargeTarget shroud(ItemStack stack) {
            return new ChargeTarget(stack, Kind.SHROUD, null);
        }

        static ChargeTarget forge(ItemStack stack, IEnergyStorage forge) {
            return new ChargeTarget(stack, Kind.FORGE, forge);
        }

        static ChargeTarget gt(ItemStack stack) {
            return new ChargeTarget(stack, Kind.GT, null);
        }

        long receive(long maxEu) {
            if (maxEu <= 0L) return 0L;
            switch (kind) {
                case SHROUD:
                    return ShroudArmorEnergy.receive(stack, maxEu, false);
                case FORGE:
                    if (forge == null) return 0L;
                    long maxFe = Math.min(Integer.MAX_VALUE, maxEu * 4L);
                    int acceptedFe = forge.receiveEnergy((int) maxFe, false);
                    if (acceptedFe <= 0) return 0L;
                    return Math.min(maxEu, (acceptedFe + 3L) / 4L);
                case GT:
                    return GTEnergyCompat.chargeElectricItem(stack, maxEu, false);
                default:
                    return 0L;
            }
        }
    }

    @Nullable
    private static ChargeTarget targetFor(@Nullable ItemStack stack, boolean allowThirdParty) {
        // The caller only passes items from the stand or an entity's armor slots. Do not restrict
        // this to ItemArmor: GregTech armor extends MetaItem rather than vanilla ItemArmor.
        if (stack == null || stack.isEmpty()) return null;
        if (ShroudArmorEnergy.isShroudPiece(stack)) {
            if (ShroudArmorEnergy.getStored(stack) >= ShroudArmorEnergy.getCapacity(stack)) {
                return null;
            }
            return ChargeTarget.shroud(stack);
        }
        if (!allowThirdParty) return null;
        IEnergyStorage forge = stack.getCapability(CapabilityEnergy.ENERGY, null);
        if (forge != null && forge.canReceive()
                && forge.getEnergyStored() < forge.getMaxEnergyStored()) {
            return ChargeTarget.forge(stack, forge);
        }
        if (GTEnergyCompat.getElectricItemCapacity(stack) > 0L
                && GTEnergyCompat.electricItemNeedsCharge(stack)) {
            return ChargeTarget.gt(stack);
        }
        return null;
    }

    // ------------------------------------------------------------ ticking

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        if (!isCageCore()) return;
        if (redstoneCheckPending) {
            redstoneCheckPending = false;
            checkLinkedPower();
        }
        if (linkedPower.prune(world.getTotalWorldTime())) {
            checkLinkedPower();
        }
        tickArmorCharging();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        redstoneCheckPending = world != null && !world.isRemote;
    }

    // ------------------------------------------------------------ persistence

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeSyncTag(new NBTTagCompound());
    }

    private NBTTagCompound writeSyncTag(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("standArmor", writeStandArmor());
        return tag;
    }

    @Nullable
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 1, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        readStandArmor(pkt.getNbtCompound());
    }

    private NBTTagList writeStandArmor() {
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < standArmor.length; i++) {
            if (standArmor[i].isEmpty()) continue;
            NBTTagCompound entry = new NBTTagCompound();
            entry.setByte("Slot", (byte) i);
            standArmor[i].writeToNBT(entry);
            list.appendTag(entry);
        }
        return list;
    }

    private void readStandArmor(NBTTagCompound tag) {
        for (int i = 0; i < standArmor.length; i++) standArmor[i] = ItemStack.EMPTY;
        if (!tag.hasKey("standArmor", Constants.NBT.TAG_LIST)) return;
        NBTTagList list = tag.getTagList("standArmor", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot < 0 || slot >= standArmor.length) continue;
            ItemStack stack = new ItemStack(entry);
            if (!stack.isEmpty()) standArmor[slot] = stack;
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setString("owner", ownerId == null ? "" : ownerId.toString());
        tag.setString("ownerName", ownerName);
        tag.setString("keypadCode", keypadCode);
        tag.setString("keypadOwner", keypadOwnerId == null ? "" : keypadOwnerId.toString());
        tag.setString("keypadOwnerName", keypadOwnerName);
        tag.setString("scannerCode", scannerCode);
        tag.setString("boundScanners", BlockPositions.encodeList(boundScanners));
        tag.setBoolean("redstoneEnabled", redstoneEnabled);
        tag.setBoolean("redstonePowered", redstonePowered);
        tag.setString("linkedPower", BlockPositions.encodeList(linkedPower.keys()));
        tag.setString("linkedGates", BlockPositions.encodeList(linkedGates));
        tag.setLong("energyStored", energyStored);
        tag.setTag("standArmor", writeStandArmor());
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        ownerId = null;
        String owner = tag.getString("owner");
        if (!owner.isEmpty()) {
            try {
                ownerId = UUID.fromString(owner);
            } catch (IllegalArgumentException ignored) {
                // Treat a malformed owner as ownerless instead of losing the whole cage.
            }
        }
        ownerName = tag.getString("ownerName");
        keypadCode = tag.getString("keypadCode");
        keypadOwnerId = null;
        String keypadOwnerTag = tag.getString("keypadOwner");
        if (!keypadOwnerTag.isEmpty() && !keypadCode.isEmpty()) {
            try {
                keypadOwnerId = UUID.fromString(keypadOwnerTag);
            } catch (IllegalArgumentException ignored) {
                // Malformed owner data leaves the binding legacy/ownerless.
            }
        }
        keypadOwnerName = keypadOwnerId == null ? "" : tag.getString("keypadOwnerName");
        scannerCode = tag.getString("scannerCode");
        boundScanners.clear();
        boundScanners.addAll(BlockPositions.decodeList(tag.getString("boundScanners")));
        redstoneEnabled = tag.getBoolean("redstoneEnabled");
        redstonePowered = tag.getBoolean("redstonePowered");
        linkedPower.clear();
        if (tag.hasKey("linkedPower") && world != null) {
            linkedPower.load(BlockPositions.decodeList(tag.getString("linkedPower")),
                    world.getTotalWorldTime() + RedstoneBinding.LINK_TIMEOUT_TICKS);
        }
        linkedGates.clear();
        linkedGates.addAll(BlockPositions.decodeList(tag.getString("linkedGates")));
        energyStored = Math.max(0L, tag.getLong("energyStored"));
        readStandArmor(tag);
    }
}
