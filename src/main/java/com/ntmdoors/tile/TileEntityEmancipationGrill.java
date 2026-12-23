// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.armor.SecurityShroudLogic;
import com.ntmdoors.config.EnergyConfig;
import com.ntmdoors.energy.EnergyDevice;
import com.ntmdoors.item.ItemCreativeKeycard;
import com.ntmdoors.item.ItemEmancipationRelayKey;
import com.ntmdoors.item.ItemOperatorKeycard;
import com.ntmdoors.item.ItemRfidCard;
import com.ntmdoors.util.BiometricIds;
import com.ntmdoors.util.Biometrics;
import com.ntmdoors.util.BlockPositions;
import com.ntmdoors.util.ContrabandContainers;
import com.ntmdoors.util.EmancipationFieldGeometry;
import com.ntmdoors.util.HeldItems;
import com.ntmdoors.util.ModSounds;
import com.ntmdoors.util.PrivateKeys;
import com.ntmdoors.util.TimedSources;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.play.server.SPacketSoundEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The bottom cell of an Emancipation Grill. It owns the pair's security state, the thin field
 * cell, and the per-tick player barrier.
 *
 * <p>The first grill placed owns the pair. The second grill adopts that owner and keeps a copy for
 * display and breaker checks, but the GUI and field checks use the pair's security core. An enabled
 * field can be Solid (blocks unauthorized players and mobs), Neutral (visible but inert), Lethal
 * (kills unauthorized players and mobs, and erases other entities on contact), Wall (blocks everyone)
 * or Filter (lets everyone pass and scans player/mob inventories and equipment against the page-five
 * lists). Players pass with an identity on an RFID/Operator Keycard, or a Creative Keycard, subject
 * to the console's Match User, Ignore Private Key and Ignore Biometric ID toggles. The Detect
 * Players, Detect Hostile Mobs and Detect Neutral Mobs toggles decide which living entity categories
 * the field acts on. Ownership alone does not grant passage.</p>
 */
public class TileEntityEmancipationGrill extends TileEntitySynced
        implements ITickable, RedstoneBindingHost, AssignedKeyDevice, EnergyDevice {

    /** How an enabled field treats players and their inventories. */
    public enum FieldMode {
        SOLID,
        NEUTRAL,
        LETHAL,
        WALL,
        FILTER;

        public static FieldMode byId(int id) {
            FieldMode[] values = values();
            return id >= 0 && id < values.length ? values[id] : SOLID;
        }
    }

    /** How Filter mode treats unlisted items. The two isolation modes are mutually exclusive. */
    public enum FilterIsolation {
        NONE,
        WHITELIST,
        BLACKLIST;

        public static FilterIsolation byId(int id) {
            FilterIsolation[] values = values();
            return id >= 0 && id < values.length ? values[id] : NONE;
        }
    }

    /** Palette applied to the energy field. Blue preserves the original look. */
    public enum FieldColour {
        RED,
        GREEN,
        BLUE;

        public static FieldColour byId(int id) {
            FieldColour[] values = values();
            return id >= 0 && id < values.length ? values[id] : BLUE;
        }
    }

    private static final DamageSource DISINTEGRATION =
            new DamageSource("emancipation_grill").setDamageBypassesArmor().setDamageIsAbsolute();

    /** One enrolled identity: the UUID stored on a card plus the cached name to display. */
    public static final class BiometricId {

        public final String uuid;
        public final String name;

        public BiometricId(String uuid, String name) {
            this.uuid = uuid;
            this.name = name;
        }
    }

    private final List<PrivateKeys.Key> assignedKeys = new ArrayList<>();
    private final List<BiometricId> assignedIds = new ArrayList<>();
    /** Players already told they are denied, so the message/sound fires once per entry. */
    private final Set<UUID> deniedInside = new HashSet<>();
    /** Players already scanned by Filter mode while they remain in contact with the field. */
    private final Set<UUID> filteredInside = new HashSet<>();
    /** Dropped item entities already scanned for nested contents during this contact. */
    private final Set<UUID> filteredItemsInside = new HashSet<>();
    /** Living mobs already scanned by Filter mode while they remain in contact. */
    private final Set<UUID> filteredMobsInside = new HashSet<>();
    private final RedstoneBinding redstoneBinding = new RedstoneBinding(this);
    /** Gate outputs currently controlling the field, including explicit off sources. */
    private final Map<BlockPos, Boolean> linkedGates = new HashMap<>();
    /** Direct Motion Sensor outputs; both edges apply so a sensor pulse can raise and drop. */
    private final TimedSources directSources = new TimedSources();
    /** Receiver latch and post-signal timer for gate and sensor links. */
    private final WirelessHoldState wirelessHold = new WirelessHoldState();
    /** True when the current field was raised by the wireless hold rather than manually. */
    private boolean wirelessFieldOwned;
    /** Last tick this grill pulsed its linked gates; their own output edges are ignored briefly. */
    private long lastSignalPulseTick = -1000L;
    private long lastDisintegrateSoundTick = -1000L;

    @Nullable
    private UUID ownerId;
    private String ownerName = "";
    /** True on the first grill placed in the pair; the second grill adopts this one's owner. */
    private boolean pairOwner = true;

    // ------------------------------------------------------------ field settings
    public static final int FILTER_COLUMNS = 9;
    public static final int FILTER_ROWS = 6;
    public static final int FILTER_SLOTS = FILTER_COLUMNS * FILTER_ROWS;
    private static final double FILTER_SCAN_RADIUS = 2.0D;
    private static final double FILTER_DROP_SCAN_RADIUS = 8.0D;
    /** Wide enough to catch fast projectiles before they tunnel through the thin field. */
    private static final double NON_LIVING_SCAN_RADIUS = 8.0D;
    private static final int FILTER_MAX_CONTAINER_DEPTH = 8;
    private static final int FILTER_MAX_NESTED_SLOTS = 2048;
    private static final String NBT_ITEMS = "Items";
    private static final String NBT_BLOCK_ENTITY = "BlockEntityTag";
    private static final String NBT_SLOT = "Slot";

    private boolean fieldEnabled = true;
    private FieldMode fieldMode = FieldMode.SOLID;
    private FieldColour fieldColour = FieldColour.BLUE;
    /** EU cached in the security core for the field; synced only with normal state updates. */
    private long energyStored;
    /** False while energy is required but the core buffer is empty; synced with the field state. */
    private boolean energyPowered = true;
    private FilterIsolation filterIsolation = FilterIsolation.NONE;
    private final List<ItemStack> filterWhitelist =
            new ArrayList<>(Collections.nCopies(FILTER_SLOTS, ItemStack.EMPTY));
    private final List<ItemStack> filterBlacklist =
            new ArrayList<>(Collections.nCopies(FILTER_SLOTS, ItemStack.EMPTY));
    private boolean matchUser = true;
    private boolean ignorePrivateKey;
    private boolean ignoreBiometricId;
    private boolean ignoreInventory;
    private boolean ignoreItems;
    private boolean audioEnabled = true;
    private boolean detectPlayers = true;
    private boolean detectHostile = true;
    private boolean detectNeutral = true;

    /** Filter-mode contraband storage. The final binding lives on the security core. */
    private boolean contrabandEnabled;
    @Nullable
    private BlockPos contrabandPos;
    private int contrabandDim = Integer.MIN_VALUE;
    private int contrabandSide = -1;
    private String contrabandName = "";
    private boolean contrabandVoidedThisScan;

    /** Redstone event outputs, in the order shown on the grill's Redstone page. */
    public static final int RS_SOLID_PASS = 0;
    public static final int RS_SOLID_BLOCK = 1;
    public static final int RS_LETHAL_KILL = 2;
    public static final int RS_MATCH_USER_PASS = 3;
    public static final int RS_MATCH_USER_FAIL = 4;
    public static final int RS_EVENT_COUNT = 5;
    private final boolean[] redstoneEvents = new boolean[RS_EVENT_COUNT];

    // ------------------------------------------------------------ field geometry

    /**
     * The thin energy cell between this grill and its partner, or null while unpaired.
     * Both grills in a pair compute the same box.
     */
    @Nullable
    public AxisAlignedBB getFieldBox() {
        if (world == null || !isFieldEnabled()) return null;
        return EmancipationFieldGeometry.getFieldBox(world, pos);
    }

    /** The matching grill on the opposite wall, or null while unpaired. */
    @Nullable
    public BlockPos getPartner() {
        if (world == null) return null;
        return EmancipationFieldGeometry.findPartner(world, pos);
    }

    public boolean isPairOwner() {
        return pairOwner;
    }

    /** Server side: marks the first grill in a pair as the security owner. */
    public boolean setPairOwner(boolean value) {
        if (world == null || world.isRemote || pairOwner == value) return false;
        pairOwner = value;
        sync();
        return true;
    }

    /**
     * The grill that holds the pair's owner and assigned credentials. New pairs mark the first
     * grill explicitly; old pairs fall back to the lower block position.
     */
    public TileEntityEmancipationGrill getSecurityCore() {
        if (world == null) return this;
        BlockPos partnerPos = EmancipationFieldGeometry.findPartner(world, pos);
        if (partnerPos == null) return this;

        TileEntity te = world.getTileEntity(partnerPos);
        if (!(te instanceof TileEntityEmancipationGrill)) return this;
        TileEntityEmancipationGrill partner = (TileEntityEmancipationGrill) te;

        if (pairOwner && !partner.pairOwner) return this;
        if (partner.pairOwner && !pairOwner) return partner;
        return pos.toLong() <= partnerPos.toLong() ? this : partner;
    }

    // ------------------------------------------------------------ ownership

    @Nullable
    public UUID getOwnerId() {
        return ownerId;
    }

    public boolean isOwnedBy(EntityPlayer player) {
        return player != null && ownerId != null && ownerId.equals(player.getUniqueID());
    }

    /** Server side: records the placer as owner if the grill has no owner yet. */
    public boolean setOwner(EntityPlayer player) {
        if (world == null || world.isRemote || player == null || ownerId != null) return false;
        ownerId = player.getUniqueID();
        ownerName = player.getName();
        sync();
        return true;
    }

    /** Server side: the second grill of a pair adopts the first grill's owner. */
    public void copyOwnerFrom(TileEntityEmancipationGrill other) {
        if (world == null || world.isRemote || other == null) return;
        ownerId = other.ownerId;
        ownerName = other.ownerName;
        sync();
    }

    /** The pair's owner can open the console with a Relay Key or Operator Keycard. */
    public boolean hasConsoleAccess(EntityPlayer player) {
        if (player == null) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.hasConsoleAccess(player);

        if (HeldItems.holds(player, ItemCreativeKeycard.class)) return true;
        if (!HeldItems.holds(player, ItemEmancipationRelayKey.class)
                && !HeldItems.holds(player, ItemOperatorKeycard.class)) {
            return false;
        }
        return ownerId == null || isOwnedBy(player);
    }

    // ------------------------------------------------------------ redstone binding

    @Override
    public RedstoneBinding getRedstoneBinding() {
        return redstoneBinding;
    }

    @Override
    public void syncRedstoneState() {
        sync();
    }

    @Override
    public void onRedstoneBindingChanged() {
        markDirty();
    }

    @Override
    public void sendRedstoneMessage(EntityPlayer player, String key) {
        if (player != null) {
            player.sendStatusMessage(new TextComponentTranslation(key), true);
        }
    }

    /** Called by a gate host when it starts a link. */
    public void onGateLinked(BlockPos source, boolean powered) {
        applyGateLink(source, powered, true);
    }

    /** Called on load: restore the saved power state without forcing a configured field off. */
    public void restoreGateLink(BlockPos source, boolean powered) {
        applyGateLink(source, powered, false);
    }

    private void applyGateLink(BlockPos source, boolean powered, boolean initialLink) {
        if (source == null || world == null || world.isRemote) return;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) {
            if (initialLink) core.onGateLinked(source, powered);
            else core.restoreGateLink(source, powered);
            return;
        }
        linkedGates.put(source.toImmutable(), powered);
        // A real link starts from a known off state so the incoming signal owns the field. A reload
        // only restores the link and leaves the configured field alone.
        if (initialLink) {
            fieldEnabled = false;
            wirelessFieldOwned = false;
            if (hasWirelessInput()) refreshWirelessField();
            else forceWirelessOff();
        } else {
            refreshWirelessField();
        }
    }

    /** Called by a gate host when the link is removed or the gate is broken. */
    public void onGateUnlinked(BlockPos source) {
        if (source == null || world == null || world.isRemote) return;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) {
            core.onGateUnlinked(source);
            return;
        }
        linkedGates.remove(source);
        refreshWirelessField();
    }

    /** Called by a linked gate whenever its output changes. */
    public void setLinkedPower(BlockPos source, boolean powered) {
        if (source == null || world == null || world.isRemote) return;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) {
            core.setLinkedPower(source, powered);
            return;
        }
        BlockPos key = source.toImmutable();
        // Track the gate state, but do not let a signal pulse this grill just sent to that gate
        // feed back into its own field.
        long sincePulse = world.getTotalWorldTime() - lastSignalPulseTick;
        if (sincePulse >= 0 && sincePulse <= 1
                && (linkedGates.containsKey(key) || redstoneBinding.getGates().contains(key))) {
            linkedGates.put(key, powered);
            return;
        }
        Boolean current = linkedGates.get(key);
        if (current != null && current == powered) return;
        linkedGates.put(key, powered);
        refreshWirelessField();
    }

    /**
     * Called by a directly linked Motion Sensor. Unlike gate control, both edges apply, so a
     * sensor pulse can raise the field and drop it again when the pulse ends.
     */
    public void setDirectPower(BlockPos source, boolean powered) {
        if (source == null || world == null || world.isRemote) return;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) {
            core.setDirectPower(source, powered);
            return;
        }
        TimedSources.Update change = directSources.apply(source, powered,
                world.getTotalWorldTime(), RedstoneBinding.LINK_TIMEOUT_TICKS);
        if (change == TimedSources.Update.NONE || change == TimedSources.Update.REFRESHED) return;
        refreshWirelessField();
    }

    /** A sensor link starts from its current hold state; an off link drops the field once. */
    public void onDirectLinked(BlockPos source, boolean powered) {
        if (source == null || world == null || world.isRemote) return;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) {
            core.onDirectLinked(source, powered);
            return;
        }
        if (powered) {
            fieldEnabled = false;
            wirelessFieldOwned = false;
            setDirectPower(source, true);
            return;
        }
        directSources.remove(source);
        if (hasWirelessInput()) {
            refreshWirelessField();
        } else {
            forceWirelessOff();
        }
    }

    private boolean hasWirelessInput() {
        if (world == null) return false;
        for (Boolean value : linkedGates.values()) {
            if (value) return true;
        }
        return directSources.isActive(world.getTotalWorldTime());
    }

    private void refreshWirelessField() {
        if (world == null || world.isRemote) return;
        long now = world.getTotalWorldTime();
        wirelessHold.setInput(hasWirelessInput(), now);
        applyWirelessField(now);
    }

    private void applyWirelessField(long now) {
        boolean active = wirelessHold.isActive(now);
        if (active) {
            if (!fieldEnabled) {
                fieldEnabled = true;
                wirelessFieldOwned = true;
                deniedInside.clear();
                sync();
            }
        } else if (wirelessFieldOwned) {
            fieldEnabled = false;
            wirelessFieldOwned = false;
            deniedInside.clear();
            sync();
        }
    }

    private void forceWirelessOff() {
        wirelessHold.manualOff();
        wirelessFieldOwned = false;
        if (fieldEnabled) {
            fieldEnabled = false;
            deniedInside.clear();
            sync();
        }
    }

    // ------------------------------------------------------------ field settings

    public boolean isFieldEnabled() {
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.isFieldEnabled();
        return fieldEnabled && (!EnergyConfig.enabled() || energyPowered);
    }

    /** The console's on/off switch state, independent of whether energy currently allows the field. */
    public boolean isFieldConfiguredEnabled() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? fieldEnabled : core.isFieldConfiguredEnabled();
    }

    // ------------------------------------------------------------ device energy

    @Override
    public long receiveEnergyFromGate(long maxReceive, boolean simulate) {
        if (world == null || world.isRemote || !EnergyConfig.enabled() || maxReceive <= 0L) {
            return 0L;
        }
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.receiveEnergyFromGate(maxReceive, simulate);
        long capacity = EnergyConfig.grillBuffer();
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
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.getStoredEnergy();
        return Math.max(0L, Math.min(energyStored, EnergyConfig.grillBuffer()));
    }

    @Override
    public long getEnergyCapacity() {
        return EnergyConfig.grillBuffer();
    }

    /**
     * Server side: consumes the field's per-tick energy while the field is up and updates the
     * synced powered flag. At zero EU the field turns off without changing the configured toggle;
     * it resumes once recharged.
     */
    private void updateFieldEnergy() {
        if (world == null || world.isRemote) return;
        long capacity = EnergyConfig.grillBuffer();
        boolean dirty = false;
        if (energyStored > capacity) {
            energyStored = capacity;
            dirty = true;
        } else if (energyStored < 0L) {
            energyStored = 0L;
            dirty = true;
        }
        boolean powered;
        if (!EnergyConfig.enabled()) {
            powered = true;
        } else if (fieldEnabled) {
            powered = energyStored > 0L;
            if (powered) {
                long usage = EnergyConfig.grillUsage();
                energyStored -= Math.min(usage, energyStored);
                dirty = true;
                // Stay active for this tick; the next tick sees the drained buffer.
            }
        } else {
            powered = energyStored > 0L;
        }
        if (dirty) markDirty();
        if (energyPowered != powered) {
            energyPowered = powered;
            sync();
        }
    }

    /** Server side: turns the whole field and its barrier on or off. */
    public boolean setFieldEnabled(boolean value) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setFieldEnabled(value);
        if (fieldEnabled == value) return false;
        fieldEnabled = value;
        wirelessFieldOwned = false;
        if (value) wirelessHold.clearManualOff();
        else wirelessHold.manualOff();
        deniedInside.clear();
        clearFilterTracking();
        sync();
        return true;
    }

    public boolean isRemainActive() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? wirelessHold.isRemainActive() : core.isRemainActive();
    }

    public int getActiveSeconds() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? wirelessHold.getActiveSeconds() : core.getActiveSeconds();
    }

    /** Server side: enables the indefinite wireless latch. */
    public boolean setRemainActive(boolean value) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setRemainActive(value);
        if (!wirelessHold.setRemainActive(value, world.getTotalWorldTime())) return false;
        applyWirelessField(world.getTotalWorldTime());
        sync();
        return true;
    }

    /** Server side: steps through the post-signal timer presets. */
    public boolean cycleActiveTicks(int direction) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.cycleActiveTicks(direction);
        if (!wirelessHold.cycleActiveTicks(direction, world.getTotalWorldTime())) return false;
        sync();
        return true;
    }

    public FieldMode getFieldMode() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? fieldMode : core.getFieldMode();
    }

    /** Server side: selects Solid, Neutral, Lethal, Wall or Filter field behavior. */
    public boolean setFieldMode(FieldMode value) {
        if (world == null || world.isRemote || value == null) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setFieldMode(value);
        if (fieldMode == value) return false;
        fieldMode = value;
        deniedInside.clear();
        clearFilterTracking();
        sync();
        return true;
    }

    public FieldColour getFieldColour() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? fieldColour : core.getFieldColour();
    }

    /** Server side: selects the red, green or blue field palette. */
    public boolean setFieldColour(FieldColour value) {
        if (world == null || world.isRemote || value == null) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setFieldColour(value);
        if (fieldColour == value) return false;
        fieldColour = value;
        sync();
        return true;
    }

    public List<ItemStack> getFilterStacks(boolean whitelist) {
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.getFilterStacks(whitelist);
        return Collections.unmodifiableList(whitelist ? filterWhitelist : filterBlacklist);
    }

    /** Server side: sets or clears one filter pattern. Count and NBT are discarded. */
    public boolean setFilterStack(boolean whitelist, int slot, ItemStack stack) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setFilterStack(whitelist, slot, stack);
        if (slot < 0 || slot >= FILTER_SLOTS) return false;

        ItemStack pattern = ItemStack.EMPTY;
        if (stack != null && !stack.isEmpty()) {
            Item item = stack.getItem();
            if (item == null || item.getRegistryName() == null) return false;
            pattern = new ItemStack(item, 1, stack.getMetadata());
            // Spawn eggs keep their entity type in NBT. Copy only EntityTag so the ghost icon
            // shows the right colours and the filter stays specific to that mob.
            if (item instanceof ItemMonsterPlacer && stack.hasTagCompound()) {
                NBTTagCompound tag = stack.getTagCompound();
                if (tag.hasKey("EntityTag", Constants.NBT.TAG_COMPOUND)) {
                    NBTTagCompound patternTag = new NBTTagCompound();
                    patternTag.setTag("EntityTag", tag.getCompoundTag("EntityTag").copy());
                    pattern.setTagCompound(patternTag);
                }
            }
        }

        List<ItemStack> list = whitelist ? filterWhitelist : filterBlacklist;
        if (ItemStack.areItemStacksEqual(list.get(slot), pattern)) return false;
        list.set(slot, pattern);
        // An empty whitelist must never be able to isolate (and therefore void) everything.
        if (whitelist && filterIsolation == FilterIsolation.WHITELIST
                && !hasFilterEntries(filterWhitelist)) {
            filterIsolation = FilterIsolation.NONE;
        }
        clearFilterTracking();
        sync();
        return true;
    }

    public FilterIsolation getFilterIsolation() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? filterIsolation : core.getFilterIsolation();
    }

    public boolean isIsolateWhitelist() {
        return getFilterIsolation() == FilterIsolation.WHITELIST;
    }

    public boolean isIsolateBlacklist() {
        return getFilterIsolation() == FilterIsolation.BLACKLIST;
    }

    /** Server side: selects one isolation mode, or NONE for the original filter behavior. */
    public boolean setFilterIsolation(FilterIsolation value) {
        if (world == null || world.isRemote || value == null) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setFilterIsolation(value);
        if (value == FilterIsolation.WHITELIST && !hasFilterEntries(filterWhitelist)) return false;
        if (filterIsolation == value) return false;
        filterIsolation = value;
        clearFilterTracking();
        sync();
        return true;
    }

    public boolean isContrabandEnabled() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? contrabandEnabled : core.isContrabandEnabled();
    }

    public boolean setContrabandEnabled(boolean value) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setContrabandEnabled(value);
        if (contrabandEnabled == value) return false;
        contrabandEnabled = value;
        clearFilterTracking();
        sync();
        return true;
    }

    public boolean hasContrabandBinding() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? contrabandPos != null : core.hasContrabandBinding();
    }

    @Nullable
    public BlockPos getContrabandPos() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? contrabandPos : core.getContrabandPos();
    }

    public int getContrabandDim() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? contrabandDim : core.getContrabandDim();
    }

    public int getContrabandSide() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? contrabandSide : core.getContrabandSide();
    }

    public String getContrabandName() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? contrabandName : core.getContrabandName();
    }

    public boolean setContrabandBinding(BlockPos pos, int dimension, int side, String name) {
        if (world == null || world.isRemote || pos == null) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setContrabandBinding(pos, dimension, side, name);
        String safeName = name == null ? "" : name;
        if (pos.equals(contrabandPos) && dimension == contrabandDim
                && side == contrabandSide && safeName.equals(contrabandName)) {
            return false;
        }
        contrabandPos = pos;
        contrabandDim = dimension;
        contrabandSide = side;
        contrabandName = safeName;
        clearFilterTracking();
        sync();
        return true;
    }

    public boolean clearContrabandBinding() {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.clearContrabandBinding();
        if (contrabandPos == null && contrabandName.isEmpty()) return false;
        contrabandPos = null;
        contrabandDim = Integer.MIN_VALUE;
        contrabandSide = -1;
        contrabandName = "";
        clearFilterTracking();
        sync();
        return true;
    }

    /** True when a biometric identity only works for the player it belongs to. */
    public boolean isMatchUser() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? matchUser : core.isMatchUser();
    }

    public boolean setMatchUser(boolean value) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setMatchUser(value);
        if (matchUser == value) return false;
        matchUser = value;
        sync();
        return true;
    }

    public boolean isIgnorePrivateKey() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? ignorePrivateKey : core.isIgnorePrivateKey();
    }

    public boolean setIgnorePrivateKey(boolean value) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setIgnorePrivateKey(value);
        if (ignorePrivateKey == value) return false;
        ignorePrivateKey = value;
        sync();
        return true;
    }

    public boolean isIgnoreBiometricId() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? ignoreBiometricId : core.isIgnoreBiometricId();
    }

    public boolean setIgnoreBiometricId(boolean value) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setIgnoreBiometricId(value);
        if (ignoreBiometricId == value) return false;
        ignoreBiometricId = value;
        sync();
        return true;
    }

    public boolean isIgnoreInventory() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? ignoreInventory : core.isIgnoreInventory();
    }

    public boolean setIgnoreInventory(boolean value) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setIgnoreInventory(value);
        if (ignoreInventory == value) return false;
        ignoreInventory = value;
        sync();
        return true;
    }

    public boolean isIgnoreItems() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? ignoreItems : core.isIgnoreItems();
    }

    public boolean setIgnoreItems(boolean value) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setIgnoreItems(value);
        if (ignoreItems == value) return false;
        ignoreItems = value;
        sync();
        return true;
    }

    public boolean isAudioEnabled() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? audioEnabled : core.isAudioEnabled();
    }

    public boolean setAudioEnabled(boolean value) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setAudioEnabled(value);
        if (audioEnabled == value) return false;
        audioEnabled = value;
        sync();
        return true;
    }

    public boolean isDetectPlayers() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? detectPlayers : core.isDetectPlayers();
    }

    public boolean setDetectPlayers(boolean value) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setDetectPlayers(value);
        if (detectPlayers == value) return false;
        detectPlayers = value;
        sync();
        return true;
    }

    public boolean isDetectHostile() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? detectHostile : core.isDetectHostile();
    }

    public boolean setDetectHostile(boolean value) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setDetectHostile(value);
        if (detectHostile == value) return false;
        detectHostile = value;
        sync();
        return true;
    }

    public boolean isDetectNeutral() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? detectNeutral : core.isDetectNeutral();
    }

    public boolean setDetectNeutral(boolean value) {
        if (world == null || world.isRemote) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setDetectNeutral(value);
        if (detectNeutral == value) return false;
        detectNeutral = value;
        sync();
        return true;
    }

    public boolean isRedstoneEvent(int event) {
        if (event < 0 || event >= RS_EVENT_COUNT) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? redstoneEvents[event] : core.isRedstoneEvent(event);
    }

    public boolean setRedstoneEvent(int event, boolean value) {
        if (world == null || world.isRemote || event < 0 || event >= RS_EVENT_COUNT) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.setRedstoneEvent(event, value);
        if (redstoneEvents[event] == value) return false;
        redstoneEvents[event] = value;
        sync();
        return true;
    }

    private void pulseRedstone(int event) {
        if (event >= 0 && event < RS_EVENT_COUNT && redstoneEvents[event]) {
            // Grill events are edge notifications, so keep the gate on for a single tick.
            lastSignalPulseTick = world == null ? lastSignalPulseTick : world.getTotalWorldTime();
            redstoneBinding.fireOneTick();
        }
    }

    // ------------------------------------------------------------ credential assignment

    public List<PrivateKeys.Key> getAssignedKeys() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? Collections.unmodifiableList(assignedKeys) : core.getAssignedKeys();
    }

    public List<BiometricId> getAssignedIds() {
        TileEntityEmancipationGrill core = getSecurityCore();
        return core == this ? Collections.unmodifiableList(assignedIds) : core.getAssignedIds();
    }

    @Override
    public List<BiometricIds.Entry> getAssignedBiometricIds() {
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.getAssignedBiometricIds();
        List<BiometricIds.Entry> ids = new ArrayList<>(assignedIds.size());
        for (BiometricId id : assignedIds) ids.add(new BiometricIds.Entry(id.uuid, id.name));
        return Collections.unmodifiableList(ids);
    }

    private boolean hasLocalKey(String serial) {
        for (PrivateKeys.Key key : assignedKeys) {
            if (key.serial.equals(serial)) return true;
        }
        return false;
    }

    private boolean hasLocalId(String uuid) {
        for (BiometricId id : assignedIds) {
            if (id.uuid.equals(uuid)) return true;
        }
        return false;
    }

    /** Server side: adds a key copied from the operator's card. */
    public boolean assignKey(PrivateKeys.Key key) {
        if (world == null || world.isRemote || key == null || key.serial.isEmpty()) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.assignKey(key);
        if (hasLocalKey(key.serial)) return false;
        assignedKeys.add(key);
        sync();
        return true;
    }

    /** Server side: removes a key by serial. */
    public boolean unassignKey(String serial) {
        if (world == null || world.isRemote || serial == null) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.unassignKey(serial);
        for (int i = 0; i < assignedKeys.size(); i++) {
            if (assignedKeys.get(i).serial.equals(serial)) {
                assignedKeys.remove(i);
                sync();
                return true;
            }
        }
        return false;
    }

    /** Server side: adds an identity copied from the operator's card. */
    public boolean assignId(BiometricId id) {
        if (world == null || world.isRemote || id == null || id.uuid.isEmpty()) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.assignId(id);
        if (hasLocalId(id.uuid)) return false;
        assignedIds.add(id);
        sync();
        return true;
    }

    /** Server side: removes an identity by UUID. */
    public boolean unassignId(String uuid) {
        if (world == null || world.isRemote || uuid == null) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.unassignId(uuid);
        for (int i = 0; i < assignedIds.size(); i++) {
            if (assignedIds.get(i).uuid.equals(uuid)) {
                assignedIds.remove(i);
                sync();
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------ field clearance

    /**
     * True when any card in the player's main inventory or offhand grants access. The field is a
     * solid wall by default; a player carrying an assigned key, an assigned biometric identity, or
     * a Creative Keycard passes. Ownership only controls the console and the Breaker key.
     */
    public boolean hasClearance(EntityPlayer player) {
        if (player == null) return false;
        TileEntityEmancipationGrill core = getSecurityCore();
        if (core != this) return core.hasClearance(player);

        for (ItemStack stack : player.inventory.mainInventory) {
            if (grantsAccess(stack, player)) return true;
        }
        return grantsAccess(player.getHeldItemOffhand(), player);
    }

    /**
     * Matches the scanner/sensor credential rules. Private keys and biometric IDs can each be
     * ignored independently. With Match User on, a bound biometric card is personal and its whole
     * card is refused when carried by someone else, including any private keys stored on it.
     */
    private boolean grantsAccess(ItemStack stack, EntityPlayer player) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof ItemCreativeKeycard) return true;
        if (!(stack.getItem() instanceof ItemRfidCard)) return false;

        if (matchUser && !ignoreBiometricId && Biometrics.isBound(stack)
                && !Biometrics.isOwnedBy(stack, player)) {
            return false;
        }
        if (!ignorePrivateKey) {
            for (PrivateKeys.Key key : PrivateKeys.get(stack)) {
                if (hasLocalKey(key.serial)) return true;
            }
        }
        if (ignoreBiometricId || !Biometrics.isBound(stack)) return false;
        if (!hasLocalId(Biometrics.ownerUuid(stack))) return false;
        return !matchUser || Biometrics.isOwnedBy(stack, player);
    }

    /** 1 = matching biometric holder, -1 = mismatched assigned holder, 0 = no match signal. */
    private int matchUserSignal(EntityPlayer player) {
        if (!matchUser || ignoreBiometricId || player == null) return 0;
        boolean mismatch = false;
        for (ItemStack stack : player.inventory.mainInventory) {
            int signal = matchUserSignal(stack, player);
            if (signal > 0) return 1;
            if (signal < 0) mismatch = true;
        }
        int held = matchUserSignal(player.getHeldItemOffhand(), player);
        if (held > 0) return 1;
        if (held < 0) mismatch = true;
        return mismatch ? -1 : 0;
    }

    private int matchUserSignal(ItemStack stack, EntityPlayer player) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemRfidCard)) return 0;
        if (!Biometrics.isBound(stack) || !hasLocalId(Biometrics.ownerUuid(stack))) return 0;
        return Biometrics.isOwnedBy(stack, player) ? 1 : -1;
    }

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        long now = world.getTotalWorldTime();
        directSources.prune(now);
        wirelessHold.tick(now);
        refreshWirelessField();
        redstoneBinding.update();

        // A leftover second grill becomes a standalone first grill again once its partner is gone.
        if (!pairOwner && getPartner() == null) {
            pairOwner = true;
            sync();
        }
        if (!pairOwner) {
            clearFilterTracking();
            return;
        }
        if (getSecurityCore() != this) {
            clearFilterTracking();
            return;
        }
        updateFieldEnergy();

        AxisAlignedBB box = getFieldBox();
        if (box == null) {
            deniedInside.clear();
            clearFilterTracking();
            return;
        }

        FieldMode mode = getFieldMode();
        if (mode == FieldMode.FILTER) {
            // Filter mode lets everyone pass and only voids/protects inventory items.
            filterContactPlayers(box);
            filterContactMobs(box);
            filterDroppedItems(box);
            deniedInside.clear();
            return;
        }
        clearFilterTracking();
        if (mode == FieldMode.NEUTRAL) {
            deniedInside.clear();
            return;
        }

        AxisAlignedBB scan = box.grow(2.0D);
        AxisAlignedBB near = box.grow(0.5D);
        Set<UUID> present = new HashSet<>();
        for (EntityLivingBase entity : world.getEntitiesWithinAABB(
                EntityLivingBase.class, scan)) {
            if (entity == null || !entity.isEntityAlive() || entity instanceof EntityArmorStand) {
                continue;
            }

            // A full Security Shroud set is ignored by every field mode, including Match User
            // signals, blocking, filtering and lethal damage, for players and armored mobs.
            if (SecurityShroudLogic.ignoresEmancipationGrills(entity)) continue;

            if (entity instanceof EntityPlayer) {
                EntityPlayer player = (EntityPlayer) entity;
                if (!detectPlayers || player.isSpectator()) continue;
            } else {
                boolean hostile = entity instanceof IMob;
                if (hostile ? !detectHostile : !detectNeutral) continue;
            }

            boolean inside = entity.getEntityBoundingBox().intersects(box);
            boolean crossing = crossesField(entity, box);
            boolean nearby = mode == FieldMode.SOLID
                    && entity.getEntityBoundingBox().intersects(near);
            if (!inside && !crossing && !nearby) continue;

            UUID id = entity.getUniqueID();
            int matchSignal = entity instanceof EntityPlayer
                    ? matchUserSignal((EntityPlayer) entity) : 0;
            present.add(id);
            if (mode == FieldMode.WALL) {
                // No clearance checks, no messages and no lethal effects: just push everyone back.
                if (inside || crossing) clampEntity(entity, box);
                continue;
            }
            if (entity instanceof EntityPlayer && hasClearance((EntityPlayer) entity)) {
                if (crossing) {
                    if (mode == FieldMode.SOLID) pulseRedstone(RS_SOLID_PASS);
                    if (matchSignal > 0) pulseRedstone(RS_MATCH_USER_PASS);
                }
                deniedInside.remove(id);
                continue;
            }
            if (!inside && !crossing) continue;

            if (mode == FieldMode.LETHAL) {
                if (entity instanceof EntityPlayer
                        && ((EntityPlayer) entity).isCreative()) {
                    continue;
                }
                if (matchSignal < 0) pulseRedstone(RS_MATCH_USER_FAIL);
                disintegrate(entity);
                continue;
            }

            boolean firstDenial = deniedInside.add(id);
            if (firstDenial) {
                pulseRedstone(RS_SOLID_BLOCK);
                if (matchSignal < 0) pulseRedstone(RS_MATCH_USER_FAIL);
            }
            clampEntity(entity, box);
            if (entity instanceof EntityPlayer && firstDenial) {
                EntityPlayer player = (EntityPlayer) entity;
                player.sendStatusMessage(new TextComponentTranslation(
                        "ntmdoors.msg.emancipation_denied"), true);
                world.playSound(null, player.posX, player.posY, player.posZ,
                        ModSounds.SCANNER_BUTTON8, SoundCategory.PLAYERS, 0.7F, 0.9F);
            }
        }
        if (mode == FieldMode.SOLID || mode == FieldMode.WALL) {
            blockNonLiving(box);
        }
        if (mode == FieldMode.LETHAL) {
            eradicateNonLiving(box);
        }
        deniedInside.retainAll(present);
    }

    /**
     * Solid and Wall fields stop every non-living entity and projectile at the plane. The wider
     * scan catches fast projectiles that would otherwise tunnel through a one-pixel-thick field
     * between ticks. Living entities are handled by the mode's normal clearance/detection pass.
     */
    private void blockNonLiving(AxisAlignedBB box) {
        AxisAlignedBB scan = box.grow(NON_LIVING_SCAN_RADIUS);
        for (Entity entity : world.getEntitiesWithinAABB(Entity.class, scan)) {
            if (entity == null || !entity.isEntityAlive()) continue;
            if (entity instanceof EntityLivingBase && !(entity instanceof EntityArmorStand)) {
                continue;
            }
            if (entity.getEntityBoundingBox().intersects(box) || crossesField(entity, box)) {
                clampEntity(entity, box);
            }
        }
    }

    /**
     * Lethal fields erase non-living entities that touch or cross the plane. The wider scan catches
     * fast projectiles that would otherwise tunnel through a one-pixel-thick field between ticks.
     * Dropped items are kept and stopped at the plane while Ignore Items is enabled.
     */
    private void eradicateNonLiving(AxisAlignedBB box) {
        AxisAlignedBB scan = box.grow(NON_LIVING_SCAN_RADIUS);
        for (Entity entity : world.getEntitiesWithinAABB(Entity.class, scan)) {
            if (entity == null || !entity.isEntityAlive()) continue;
            if (entity instanceof EntityLivingBase && !(entity instanceof EntityArmorStand)) {
                continue;
            }
            boolean contact = entity.getEntityBoundingBox().intersects(box)
                    || crossesField(entity, box);
            if (!contact) continue;
            if (ignoreItems && entity instanceof EntityItem) {
                clampEntity(entity, box);
                continue;
            }
            entity.setDead();
            playDisintegrateSound(entity, true);
        }
    }

    private void playDisintegrateSound(Entity entity, boolean rateLimit) {
        if (world == null || entity == null || !audioEnabled) return;
        long now = world.getTotalWorldTime();
        if (rateLimit) {
            if (now - lastDisintegrateSoundTick < 8L) return;
            lastDisintegrateSoundTick = now;
        }
        playSoundNear(entity.posX, entity.posY + entity.height * 0.5D, entity.posZ,
                ModSounds.EMANCIPATION_DISINTEGRATE);
    }

    /** A quieter click when every blacklisted stack was stored instead of voided. */
    private void playStoredSound(Entity entity) {
        if (world == null || entity == null || !audioEnabled) return;
        playSoundNear(entity.posX, entity.posY + entity.height * 0.5D, entity.posZ,
                ModSounds.BUTTON9);
    }

    /** Sends a one-shot only to players within the grill's three-block sound radius. */
    private void playSoundNear(double x, double y, double z, SoundEvent sound) {
        if (world == null) return;
        double range = 3.0D;
        for (EntityPlayer player : world.playerEntities) {
            if (!(player instanceof EntityPlayerMP)) continue;
            if (player.getDistanceSq(x, y, z) > range * range) continue;
            ((EntityPlayerMP) player).connection.sendPacket(new SPacketSoundEffect(
                    sound, SoundCategory.BLOCKS, x, y, z, 0.5F, 1.0F));
        }
    }

    /**
     * Lethal field contact. Creative players are left alone; otherwise items and armor are cleared
     * first unless Ignore Inventory is on, so the normal death drop cannot scatter them.
     */
    private void disintegrate(EntityLivingBase entity) {
        if (entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) entity;
            if (player.isCreative()) return;
            if (!ignoreInventory) destroyPlayerInventory(player);
        } else if (!ignoreInventory) {
            destroyMobEquipment(entity);
        }
        entity.attackEntityFrom(DISINTEGRATION, Float.MAX_VALUE);
        if (!entity.isEntityAlive()) {
            playDisintegrateSound(entity, false);
            pulseRedstone(RS_LETHAL_KILL);
        }
    }

    private static void destroyPlayerInventory(EntityPlayer player) {
        for (int i = 0; i < player.inventory.mainInventory.size(); i++) {
            player.inventory.mainInventory.set(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < player.inventory.armorInventory.size(); i++) {
            player.inventory.armorInventory.set(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < player.inventory.offHandInventory.size(); i++) {
            player.inventory.offHandInventory.set(i, ItemStack.EMPTY);
        }
        player.inventory.markDirty();
        if (player instanceof EntityPlayerMP) {
            ((EntityPlayerMP) player).inventoryContainer.detectAndSendChanges();
        }
    }

    /**
     * Filter mode only: scans players once per contact with the field. A player who leaves contact
     * and comes back is scanned again, even while still inside the wider detection radius.
     */
    private void filterContactPlayers(AxisAlignedBB box) {
        if (!hasFilterEntries(filterWhitelist) && !hasFilterEntries(filterBlacklist)) {
            clearFilterTracking();
            return;
        }

        AxisAlignedBB scan = box.grow(FILTER_SCAN_RADIUS);
        Set<UUID> contacting = new HashSet<>();
        for (EntityPlayer player : world.getEntitiesWithinAABB(EntityPlayer.class, scan)) {
            if (player == null || !player.isEntityAlive()
                    || player.isCreative() || player.isSpectator()) {
                continue;
            }
            if (SecurityShroudLogic.ignoresEmancipationGrills(player)) continue;

            boolean crossing = crossesField(player, box);
            boolean contact = crossing || player.getEntityBoundingBox().intersects(box);
            if (!contact) continue;
            // A player carrying a valid assigned key, assigned ID or Creative Keycard is outside
            // the filter entirely. The existing Ignore Private Key / Ignore Biometric ID toggles
            // still decide which credentials count.
            if (hasClearance(player)) continue;

            UUID id = player.getUniqueID();
            contacting.add(id);
            // Always recheck an actual crossing, even if the player was already touching the
            // field while configuring the console.
            if (crossing || filteredInside.add(id)) {
                filterPlayerInventory(player);
            }
        }
        filteredInside.retainAll(contacting);
    }

    /**
     * Filter mode only: scans living mobs once per contact. Equipment, villager/horse inventories
     * and standard item-handler capabilities are checked, regardless of the detection toggles.
     */
    private void filterContactMobs(AxisAlignedBB box) {
        if (!hasFilterEntries(filterWhitelist) && !hasFilterEntries(filterBlacklist)) {
            filteredMobsInside.clear();
            return;
        }

        AxisAlignedBB scan = box.grow(FILTER_SCAN_RADIUS);
        Set<UUID> contacting = new HashSet<>();
        for (EntityLivingBase mob : world.getEntitiesWithinAABB(EntityLivingBase.class, scan)) {
            if (mob == null || !mob.isEntityAlive() || mob instanceof EntityPlayer) {
                continue;
            }
            if (SecurityShroudLogic.ignoresEmancipationGrills(mob)) continue;

            boolean crossing = crossesField(mob, box);
            boolean contact = crossing || mob.getEntityBoundingBox().intersects(box);
            if (!contact) continue;

            UUID id = mob.getUniqueID();
            contacting.add(id);
            if (crossing || filteredMobsInside.add(id)) {
                if (filterMobInventory(mob)) {
                    if (contrabandEnabled && !contrabandVoidedThisScan) {
                        playStoredSound(mob);
                    } else {
                        playDisintegrateSound(mob, true);
                    }
                }
            }
        }
        filteredMobsInside.retainAll(contacting);
    }

    private static boolean hasFilterEntries(List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) return true;
        }
        return false;
    }

    private void clearFilterTracking() {
        filteredInside.clear();
        filteredItemsInside.clear();
        filteredMobsInside.clear();
    }

    /**
     * Sends a blacklisted stack to the bound contraband container. The caller has already removed
     * it from its source; whatever the container does not accept is voided.
     */
    private void containOrVoid(ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!contrabandEnabled || contrabandPos == null) {
            contrabandVoidedThisScan = true;
            return;
        }

        int inserted = ContrabandContainers.insert(world, contrabandDim, contrabandPos,
                contrabandSide, pos, stack);
        if (inserted < stack.getCount()) contrabandVoidedThisScan = true;
    }

    private void filterPlayerInventory(EntityPlayer player) {
        contrabandVoidedThisScan = false;
        boolean changed = filterStacks(player.inventory.mainInventory,
                new int[]{FILTER_MAX_NESTED_SLOTS});
        changed |= filterStacks(player.inventory.armorInventory,
                new int[]{FILTER_MAX_NESTED_SLOTS});
        changed |= filterStacks(player.inventory.offHandInventory,
                new int[]{FILTER_MAX_NESTED_SLOTS});
        if (!changed) return;

        if (contrabandEnabled && !contrabandVoidedThisScan) {
            playStoredSound(player);
            sendContrabandMessage(player, "ntmdoors.msg.grill_contraband_confiscated");
        } else {
            playDisintegrateSound(player, true);
            sendContrabandMessage(player, "ntmdoors.msg.grill_contraband_eliminated");
        }
        player.inventory.markDirty();
        if (player instanceof EntityPlayerMP) {
            ((EntityPlayerMP) player).inventoryContainer.detectAndSendChanges();
        }
    }

    private static void sendContrabandMessage(EntityPlayer player, String key) {
        if (player != null) {
            player.sendStatusMessage(new TextComponentTranslation(key), true);
        }
    }

    /** Checks a mob's equipment, villager/horse inventory and any item-handler capability. */
    private boolean filterMobInventory(EntityLivingBase mob) {
        contrabandVoidedThisScan = false;
        int[] budget = {FILTER_MAX_NESTED_SLOTS};
        boolean changed = false;
        for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
            ItemStack stack = mob.getItemStackFromSlot(slot);
            if (stack.isEmpty()) continue;

            boolean contraband = isContraband(stack);
            if (contraband) {
                containOrVoid(stack);
                mob.setItemStackToSlot(slot, ItemStack.EMPTY);
                changed = true;
                continue;
            }

            if (filterContainerContents(stack, 0, budget)) {
                mob.setItemStackToSlot(slot, stack);
                changed = true;
            }
        }

        if (mob instanceof EntityVillager) {
            changed |= filterInventory(((EntityVillager) mob).getVillagerInventory(), budget);
        } else if (mob instanceof IInventory) {
            changed |= filterInventory((IInventory) mob, budget);
        }

        IItemHandler handler = mob.getCapability(
                CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        if (handler != null) {
            changed |= filterHandlerContents(handler, 0, budget);
        }
        return changed;
    }

    private boolean filterInventory(IInventory inventory, int[] budget) {
        boolean changed = false;
        for (int slot = 0; slot < inventory.getSizeInventory() && budget[0] > 0; slot++) {
            budget[0]--;
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) continue;

            boolean contraband = isContraband(stack);
            if (contraband) {
                containOrVoid(stack);
                inventory.setInventorySlotContents(slot, ItemStack.EMPTY);
                changed = true;
                continue;
            }

            if (filterContainerContents(stack, 0, budget)) {
                inventory.setInventorySlotContents(slot, stack);
                changed = true;
            }
        }
        if (changed) inventory.markDirty();
        return changed;
    }

    /**
     * Filter mode also applies to dropped item entities: blacklisted stacks are voided and play the
     * disintegration one-shot, while whitelisted and unlisted stacks pass through. Container
     * contents are checked recursively. The wider scan catches items thrown or pushed through the
     * thin plane between ticks.
     */
    private void filterDroppedItems(AxisAlignedBB box) {
        if (!hasFilterEntries(filterWhitelist) && !hasFilterEntries(filterBlacklist)) {
            clearFilterTracking();
            return;
        }

        AxisAlignedBB scan = box.grow(FILTER_DROP_SCAN_RADIUS);
        Set<UUID> contacting = new HashSet<>();
        for (EntityItem entity : world.getEntitiesWithinAABB(EntityItem.class, scan)) {
            if (entity == null || !entity.isEntityAlive()) continue;

            boolean crossing = crossesField(entity, box);
            boolean contact = crossing || entity.getEntityBoundingBox().intersects(box);
            if (!contact) continue;

            ItemStack stack = entity.getItem();
            if (stack.isEmpty()) continue;

            boolean contraband = isContraband(stack);
            if (contraband) {
                entity.setDead();
                filteredItemsInside.remove(entity.getUniqueID());
                playDisintegrateSound(entity, true);
                continue;
            }

            UUID id = entity.getUniqueID();
            contacting.add(id);
            if (crossing || filteredItemsInside.add(id)) {
                if (filterContainerContents(stack, 0, new int[]{FILTER_MAX_NESTED_SLOTS})) {
                    entity.setItem(stack);
                    playDisintegrateSound(entity, true);
                }
            }
        }
        filteredItemsInside.retainAll(contacting);
    }

    private boolean filterStacks(List<ItemStack> stacks, int[] budget) {
        boolean changed = false;
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (stack.isEmpty()) continue;

            boolean contraband = isContraband(stack);
            if (contraband) {
                containOrVoid(stack);
                stacks.set(i, ItemStack.EMPTY);
                changed = true;
                continue;
            }

            if (filterContainerContents(stack, 0, budget)) {
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Recursively checks a container item's contents. Forge item handlers cover modded backpacks
     * and toolbelts; the standard Items NBT layout covers vanilla shulker boxes and root-level
     * backpack lists. Whitelisting a container protects the container itself, not its contents.
     */
    private boolean filterContainerContents(ItemStack container, int depth, int[] budget) {
        if (container.isEmpty() || depth >= FILTER_MAX_CONTAINER_DEPTH || budget[0] <= 0) {
            return false;
        }

        boolean changed = false;
        IItemHandler handler = container.getCapability(
                CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        boolean hasHandler = handler != null && handler.getSlots() > 0;
        if (hasHandler) {
            changed = filterHandlerContents(handler, depth, budget);
        }
        // When a usable containment target exists, trust a real handler over its NBT mirror so
        // the same stack cannot be inserted twice. Otherwise keep the old double-pass.
        boolean containmentActive = contrabandEnabled && contrabandPos != null
                && ContrabandContainers.isStillValid(world, contrabandDim, contrabandPos,
                contrabandSide, pos);
        if ((!hasHandler || !containmentActive)
                && filterNbtContents(container, depth, budget)) {
            changed = true;
        }
        return changed;
    }

    private boolean filterHandlerContents(IItemHandler handler, int depth, int[] budget) {
        boolean changed = false;
        for (int slot = 0; slot < handler.getSlots() && budget[0] > 0; slot++) {
            budget[0]--;
            ItemStack stack = handler.getStackInSlot(slot);
            if (stack.isEmpty()) continue;

            boolean contraband = isContraband(stack);
            if (contraband && removeFromHandler(handler, slot, stack)) {
                containOrVoid(stack);
                changed = true;
                continue;
            }

            if (filterContainerContents(stack, depth + 1, budget)
                    && writeBackToHandler(handler, slot, stack)) {
                changed = true;
            }
        }
        return changed;
    }

    private boolean filterNbtContents(ItemStack container, int depth, int[] budget) {
        NBTTagCompound root = container.getTagCompound();
        if (root == null) return false;

        boolean changed = false;
        if (root.hasKey(NBT_BLOCK_ENTITY, Constants.NBT.TAG_COMPOUND)) {
            changed = filterNbtItems(root.getCompoundTag(NBT_BLOCK_ENTITY), depth, budget);
        }
        if (root.hasKey(NBT_ITEMS, Constants.NBT.TAG_LIST)) {
            changed |= filterNbtItems(root, depth, budget);
        }
        return changed;
    }

    private boolean filterNbtItems(NBTTagCompound holder, int depth, int[] budget) {
        NBTTagList items = holder.getTagList(NBT_ITEMS, Constants.NBT.TAG_COMPOUND);
        if (items.tagCount() == 0) return false;

        NBTTagCompound first = items.getCompoundTagAt(0);
        if (!first.hasKey("id", Constants.NBT.TAG_STRING)
                || !first.hasKey("Count") || !first.hasKey(NBT_SLOT)) {
            return false;
        }

        boolean changed = false;
        for (int i = items.tagCount() - 1; i >= 0 && budget[0] > 0; i--) {
            budget[0]--;
            NBTTagCompound entry = items.getCompoundTagAt(i);
            ItemStack stack = new ItemStack(entry);
            if (stack.isEmpty()) continue;

            boolean contraband = isContraband(stack);
            if (contraband) {
                items.removeTag(i);
                containOrVoid(stack);
                changed = true;
                continue;
            }

            if (filterContainerContents(stack, depth + 1, budget)) {
                byte slot = entry.getByte(NBT_SLOT);
                NBTTagCompound updated = new NBTTagCompound();
                stack.writeToNBT(updated);
                updated.setByte(NBT_SLOT, slot);
                items.set(i, updated);
                changed = true;
            }
        }
        return changed;
    }

    private static boolean removeFromHandler(IItemHandler handler, int slot, ItemStack stack) {
        try {
            if (handler instanceof IItemHandlerModifiable) {
                ((IItemHandlerModifiable) handler).setStackInSlot(slot, ItemStack.EMPTY);
                if (handler.getStackInSlot(slot).isEmpty()) return true;
            }
        } catch (RuntimeException ignored) {
            // Fall through to extraction when the modifiable view rejects the empty stack.
        }
        try {
            return !handler.extractItem(slot, stack.getCount(), false).isEmpty();
        } catch (RuntimeException ignored) {
            // A read-only or misbehaving container cannot be edited; leave the stack in place.
            return false;
        }
    }

    private static boolean writeBackToHandler(IItemHandler handler, int slot, ItemStack stack) {
        try {
            if (handler instanceof IItemHandlerModifiable) {
                ((IItemHandlerModifiable) handler).setStackInSlot(slot, stack);
                return true;
            }
            // Some handlers return their live stack from getStackInSlot; in-place NBT changes
            // are already stored in that case.
            return handler.getStackInSlot(slot) == stack;
        } catch (RuntimeException ignored) {
            // A handler that rejects the updated stack cannot be written back.
            return false;
        }
    }

    private boolean isWhitelisted(ItemStack stack) {
        for (ItemStack filter : filterWhitelist) {
            if (matchesFilter(filter, stack)) return true;
        }
        return false;
    }

    /**
     * True when Filter mode should remove this stack. NONE keeps the original behavior: the
     * blacklist removes entries unless the whitelist also matches. WHITELIST allows only
     * whitelisted stacks; BLACKLIST removes only blacklisted stacks.
     */
    private boolean isContraband(ItemStack stack) {
        switch (filterIsolation) {
            case WHITELIST:
                return !isWhitelisted(stack);
            case BLACKLIST:
                return isBlacklisted(stack);
            default:
                return isBlacklisted(stack) && !isWhitelisted(stack);
        }
    }

    private boolean isBlacklisted(ItemStack stack) {
        for (ItemStack filter : filterBlacklist) {
            if (matchesFilter(filter, stack)) return true;
        }
        return false;
    }

    /** Stack size and NBT are ignored; subtype metadata is matched when the item has subtypes. */
    private static boolean matchesFilter(ItemStack filter, ItemStack stack) {
        if (filter.isEmpty() || stack.isEmpty()) return false;
        if (filter.getItem() != stack.getItem()) return false;
        // Spawn eggs all share one item id; their entity type lives in EntityTag. Match the
        // entity so a ghost egg keeps its colours and the pattern stays specific.
        if (filter.getItem() instanceof ItemMonsterPlacer) {
            return filter.getMetadata() == stack.getMetadata()
                    && spawnEggId(filter).equals(spawnEggId(stack));
        }
        return !filter.getItem().getHasSubtypes() || filter.getMetadata() == stack.getMetadata();
    }

    private static String spawnEggId(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey("EntityTag", Constants.NBT.TAG_COMPOUND)) return "";
        return tag.getCompoundTag("EntityTag").getString("id");
    }

    /** Mobs do not have an InventoryPlayer, so strip their equipment slots instead. */
    private static void destroyMobEquipment(EntityLivingBase entity) {
        for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
            entity.setItemStackToSlot(slot, ItemStack.EMPTY);
        }
    }

    /** True when the entity's last movement segment crossed the field plane inside the opening. */
    private static boolean crossesField(Entity entity, AxisAlignedBB box) {
        boolean horizontal = (box.maxY - box.minY)
                <= EmancipationFieldGeometry.THICKNESS * 1.5D;
        if (horizontal) {
            double plane = (box.minY + box.maxY) * 0.5D;
            double previous = entity.prevPosY + entity.height * 0.5D;
            double current = entity.posY + entity.height * 0.5D;
            if (!((previous < plane && current >= plane)
                    || (previous > plane && current <= plane))) {
                return false;
            }
            double half = entity.width * 0.5D;
            return entity.posX + half >= box.minX && entity.posX - half <= box.maxX
                    && entity.posZ + half >= box.minZ && entity.posZ - half <= box.maxZ;
        }

        boolean spansX = (box.maxX - box.minX) > (box.maxZ - box.minZ);
        double plane = spansX
                ? (box.minZ + box.maxZ) * 0.5D
                : (box.minX + box.maxX) * 0.5D;
        double previous = spansX ? entity.prevPosZ : entity.prevPosX;
        double current = spansX ? entity.posZ : entity.posX;
        if (!((previous < plane && current >= plane)
                || (previous > plane && current <= plane))) {
            return false;
        }

        double along = spansX ? entity.posX : entity.posZ;
        double half = entity.width * 0.5D;
        double alongMin = spansX ? box.minX : box.minZ;
        double alongMax = spansX ? box.maxX : box.maxZ;
        if (along + half < alongMin || along - half > alongMax) return false;
        return entity.posY + entity.height >= box.minY && entity.posY <= box.maxY;
    }

    /**
     * Forces an unauthorized entity back to the side of the field it approached from. The teleport
     * is server-authoritative, so a client that keeps holding forward cannot walk through.
     */
    private static void clampEntity(Entity entity, AxisAlignedBB box) {
        boolean horizontal = (box.maxY - box.minY)
                <= EmancipationFieldGeometry.THICKNESS * 1.5D;
        if (horizontal) {
            double plane = (box.minY + box.maxY) * 0.5D;
            double previous = entity.prevPosY + entity.height * 0.5D;
            double current = entity.posY + entity.height * 0.5D;
            boolean positive = previous > plane;
            if (Math.abs(previous - plane) < 1.0E-4D || previous == current) {
                positive = current >= plane;
            }
            double target = positive
                    ? plane + 0.05D
                    : plane - entity.height - 0.05D;
            if (!positive || entity.posY < target) {
                teleport(entity, entity.posX, target, entity.posZ);
            }
            entity.motionY = 0.0D;
            if (positive) {
                // Standing on the sheet: keep the client's feet planted instead of letting
                // gravity pull through and trigger a correction every tick.
                entity.onGround = true;
                entity.fallDistance = 0.0F;
            }
            entity.velocityChanged = true;
            return;
        }

        boolean spansX = (box.maxX - box.minX) > (box.maxZ - box.minZ);
        double plane = spansX
                ? (box.minZ + box.maxZ) * 0.5D
                : (box.minX + box.maxX) * 0.5D;
        double previous = spansX ? entity.prevPosZ : entity.prevPosX;
        double current = spansX ? entity.posZ : entity.posX;

        boolean positive = previous > plane;
        if (Math.abs(previous - plane) < 1.0E-4D || previous == current) {
            positive = current >= plane;
        }

        double margin = Math.max(0.35D, entity.width * 0.5D + 0.05D);
        double target = plane + (positive ? margin : -margin);
        if (spansX) {
            teleport(entity, entity.posX, entity.posY, target);
            entity.motionZ = 0.0D;
        } else {
            teleport(entity, target, entity.posY, entity.posZ);
            entity.motionX = 0.0D;
        }
        entity.velocityChanged = true;
    }

    private static void teleport(Entity entity, double x, double y, double z) {
        entity.setPositionAndUpdate(x, y, z);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (world != null && !world.isRemote) {
            RedstoneBinding.restoreGrillLinks(world, pos);
        }
    }

    @Override
    public void invalidate() {
        deniedInside.clear();
        clearFilterTracking();
        super.invalidate();
    }

    // ------------------------------------------------------------ render bounds

    /**
     * The field can extend up to ten blocks away and three blocks up, far outside this tile
     * entity's own block. Without this box the whole field is culled as soon as the bottom grill
     * leaves the camera frustum, which makes it vanish at some viewing angles and at range.
     */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        AxisAlignedBB field = getFieldBox();
        if (field != null) return field.grow(1.0D);
        return new AxisAlignedBB(pos).grow(1.0D);
    }

    /**
     * The default is 64 blocks, which cuts the field off long before the terrain does at high
     * render distances. Let the normal chunk/frustum checks decide visibility instead.
     */
    @Override
    public double getMaxRenderDistanceSquared() {
        return Double.MAX_VALUE;
    }

    // ------------------------------------------------------------ persistence/sync

    /** Identities are a small list of { Id, Name } compounds, so names may contain any character. */
    private NBTTagList encodeIds() {
        NBTTagList list = new NBTTagList();
        for (BiometricId id : assignedIds) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString("Id", id.uuid);
            entry.setString("Name", id.name);
            list.appendTag(entry);
        }
        return list;
    }

    private void readIds(NBTTagCompound tag) {
        assignedIds.clear();
        if (!tag.hasKey("assignedIds", Constants.NBT.TAG_LIST)) return;
        NBTTagList list = tag.getTagList("assignedIds", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            String uuid = entry.getString("Id");
            if (uuid.isEmpty()) continue;
            assignedIds.add(new BiometricId(uuid, entry.getString("Name")));
        }
    }

    private static NBTTagList writeFilterList(List<ItemStack> stacks) {
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem().getRegistryName() == null) continue;
            NBTTagCompound entry = new NBTTagCompound();
            entry.setByte("slot", (byte) i);
            entry.setString("item", stack.getItem().getRegistryName().toString());
            entry.setInteger("meta", stack.getMetadata());
            if (stack.hasTagCompound()) entry.setTag("nbt", stack.getTagCompound().copy());
            list.appendTag(entry);
        }
        return list;
    }

    private static void readFilterList(NBTTagCompound tag, String key, List<ItemStack> out) {
        for (int i = 0; i < out.size(); i++) out.set(i, ItemStack.EMPTY);
        if (!tag.hasKey(key, Constants.NBT.TAG_LIST)) return;
        NBTTagList list = tag.getTagList(key, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int slot = entry.getByte("slot") & 0xFF;
            if (slot >= out.size()) continue;
            Item item = Item.getByNameOrId(entry.getString("item"));
            if (item == null) continue;
            ItemStack stack = new ItemStack(item, 1, entry.getInteger("meta"));
            if (entry.hasKey("nbt", Constants.NBT.TAG_COMPOUND)) {
                stack.setTagCompound(entry.getCompoundTag("nbt").copy());
            }
            out.set(slot, stack);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        redstoneBinding.readFromNBT(tag);
        directSources.clear();
        long wirelessNow = world == null ? 0L : world.getTotalWorldTime();
        if (tag.hasKey("directSources") && world != null) {
            directSources.load(BlockPositions.decodeList(tag.getString("directSources")),
                    wirelessNow + RedstoneBinding.LINK_TIMEOUT_TICKS);
        }
        wirelessHold.readFromNBT(tag, "wireless", wirelessNow);
        wirelessFieldOwned = tag.getBoolean("wirelessFieldOwned");
        energyStored = Math.max(0L, tag.getLong("energyStored"));
        energyPowered = !tag.hasKey("energyPowered") || tag.getBoolean("energyPowered");

        ownerId = null;
        String owner = tag.getString("owner");
        if (!owner.isEmpty()) {
            try {
                ownerId = UUID.fromString(owner);
            } catch (IllegalArgumentException ignored) {
                // Treat a malformed owner as ownerless instead of losing the whole grill.
            }
        }
        ownerName = tag.getString("ownerName");
        pairOwner = !tag.hasKey("pairOwner") || tag.getBoolean("pairOwner");

        fieldEnabled = !tag.hasKey("fieldEnabled") || tag.getBoolean("fieldEnabled");
        fieldMode = FieldMode.byId(tag.hasKey("fieldMode") ? tag.getByte("fieldMode") : 0);
        fieldColour = tag.hasKey("fieldColour", Constants.NBT.TAG_BYTE)
                ? FieldColour.byId(tag.getByte("fieldColour")) : FieldColour.BLUE;
        filterIsolation = tag.hasKey("filterIsolation", Constants.NBT.TAG_BYTE)
                ? FilterIsolation.byId(tag.getByte("filterIsolation")) : FilterIsolation.NONE;
        readFilterList(tag, "filterWhitelist", filterWhitelist);
        readFilterList(tag, "filterBlacklist", filterBlacklist);
        if (filterIsolation == FilterIsolation.WHITELIST
                && !hasFilterEntries(filterWhitelist)) {
            filterIsolation = FilterIsolation.NONE;
        }

        contrabandEnabled = tag.getBoolean("contrabandEnabled");
        if (tag.hasKey("contrabandPos", Constants.NBT.TAG_LONG)) {
            contrabandPos = BlockPos.fromLong(tag.getLong("contrabandPos"));
            contrabandDim = tag.getInteger("contrabandDim");
            contrabandSide = tag.hasKey("contrabandSide") ? tag.getByte("contrabandSide") : -1;
            contrabandName = tag.getString("contrabandName");
        } else {
            contrabandPos = null;
            contrabandDim = Integer.MIN_VALUE;
            contrabandSide = -1;
            contrabandName = "";
        }
        contrabandVoidedThisScan = false;
        matchUser = !tag.hasKey("matchUser") || tag.getBoolean("matchUser");
        ignorePrivateKey = tag.getBoolean("ignorePrivateKey");
        ignoreBiometricId = tag.getBoolean("ignoreBiometricId");
        ignoreInventory = tag.getBoolean("ignoreInventory");
        ignoreItems = tag.getBoolean("ignoreItems");
        audioEnabled = !tag.hasKey("audioEnabled") || tag.getBoolean("audioEnabled");
        detectPlayers = !tag.hasKey("detectPlayers") || tag.getBoolean("detectPlayers");
        detectHostile = !tag.hasKey("detectHostile") || tag.getBoolean("detectHostile");
        detectNeutral = !tag.hasKey("detectNeutral") || tag.getBoolean("detectNeutral");
        for (int i = 0; i < RS_EVENT_COUNT; i++) {
            redstoneEvents[i] = tag.getBoolean("redstoneEvent" + i);
        }

        assignedKeys.clear();
        if (tag.hasKey("assignedKeys", Constants.NBT.TAG_LIST)) {
            assignedKeys.addAll(PrivateKeys.fromList(
                    tag.getTagList("assignedKeys", Constants.NBT.TAG_COMPOUND)));
        }
        readIds(tag);
        deniedInside.clear();
        clearFilterTracking();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        redstoneBinding.writeToNBT(tag);
        tag.setString("directSources", BlockPositions.encodeList(directSources.keys()));
        wirelessHold.writeToNBT(tag, "wireless");
        tag.setBoolean("wirelessFieldOwned", wirelessFieldOwned);
        tag.setLong("energyStored", energyStored);
        tag.setBoolean("energyPowered", energyPowered);

        tag.setString("owner", ownerId == null ? "" : ownerId.toString());
        tag.setString("ownerName", ownerName);
        tag.setBoolean("pairOwner", pairOwner);
        tag.setBoolean("fieldEnabled", fieldEnabled);
        tag.setByte("fieldMode", (byte) fieldMode.ordinal());
        tag.setByte("fieldColour", (byte) fieldColour.ordinal());
        tag.setByte("filterIsolation", (byte) filterIsolation.ordinal());
        tag.setTag("filterWhitelist", writeFilterList(filterWhitelist));
        tag.setTag("filterBlacklist", writeFilterList(filterBlacklist));

        tag.setBoolean("contrabandEnabled", contrabandEnabled);
        if (contrabandPos != null) {
            tag.setLong("contrabandPos", contrabandPos.toLong());
            tag.setInteger("contrabandDim", contrabandDim);
            tag.setByte("contrabandSide", (byte) contrabandSide);
            tag.setString("contrabandName", contrabandName);
        } else {
            tag.removeTag("contrabandPos");
            tag.removeTag("contrabandDim");
            tag.removeTag("contrabandSide");
            tag.removeTag("contrabandName");
        }
        tag.setBoolean("matchUser", matchUser);
        tag.setBoolean("ignorePrivateKey", ignorePrivateKey);
        tag.setBoolean("ignoreBiometricId", ignoreBiometricId);
        tag.setBoolean("ignoreInventory", ignoreInventory);
        tag.setBoolean("ignoreItems", ignoreItems);
        tag.setBoolean("audioEnabled", audioEnabled);
        tag.setBoolean("detectPlayers", detectPlayers);
        tag.setBoolean("detectHostile", detectHostile);
        tag.setBoolean("detectNeutral", detectNeutral);
        for (int i = 0; i < RS_EVENT_COUNT; i++) {
            tag.setBoolean("redstoneEvent" + i, redstoneEvents[i]);
        }
        tag.setTag("assignedKeys", PrivateKeys.toList(assignedKeys));
        tag.setTag("assignedIds", encodeIds());
        return tag;
    }
}
