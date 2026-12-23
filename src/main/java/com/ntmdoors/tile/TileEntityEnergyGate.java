// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.compat.GTEnergyCompat;
import com.ntmdoors.config.EnergyConfig;
import com.ntmdoors.energy.EnergyDevice;
import com.ntmdoors.energy.EnergyDevices;
import com.ntmdoors.util.BlockPositions;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Energy Gate tile entity. It accepts EU, FE and RF on every face into its internal buffer, never
 * allows conventional extraction, and sends energy wirelessly, round-robin, to linked powered
 * devices. Links belong to the gate and store the device core position; a gate can hold at most the
 * configured number of links (16 by default).
 *
 * <p>All energy mechanics are inert while the master energy config is disabled. The device list is
 * synced so the Energy Monocle can draw the links; the binding session is server-only and expires
 * after a minute like the Redstone Relay Key session.</p>
 */
public class TileEntityEnergyGate extends TileEntitySynced implements ITickable {

    private static final int BINDING_TICKS = 20 * 60;

    private final List<BlockPos> linkedDevices = new ArrayList<>();
    private int nextLinkIndex;
    private long energyStored;
    private int feRemainder;

    private long inputTick = Long.MIN_VALUE;
    /**
     * Input budget in quarter-EU (FE) units. It refills to one tick of the configured input rate
     * and can go negative while paying off a whole higher-voltage GT packet. This lets higher-voltage
     * GT amps charge the gate while keeping the average input at the configured EU/t.
     */
    private long inputCreditFe;

    @Nullable
    private UUID bindingPlayer;
    private int bindingTicks;

    @Nullable
    private IEnergyStorage forgeEnergy;
    @Nullable
    private Object gtContainer;

    // ------------------------------------------------------------ capability bridges

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityEnergy.ENERGY) return true;
        if (GTEnergyCompat.isEnergyCapability(capability)) return true;
        return super.hasCapability(capability, facing);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityEnergy.ENERGY) {
            return CapabilityEnergy.ENERGY.cast(forgeEnergy());
        }
        if (GTEnergyCompat.isEnergyCapability(capability)) {
            Object container = gtContainer();
            return container == null ? null : (T) container;
        }
        return super.getCapability(capability, facing);
    }

    private IEnergyStorage forgeEnergy() {
        if (forgeEnergy == null) forgeEnergy = new ForgeEnergyStorage();
        return forgeEnergy;
    }

    @Nullable
    private Object gtContainer() {
        if (gtContainer == null) gtContainer = GTEnergyCompat.createContainer(this);
        return gtContainer;
    }

    // ------------------------------------------------------------ GT energy container bridge

    public boolean gtInputsEnergy() {
        return EnergyConfig.enabled();
    }

    public long gtAcceptEnergyFromNetwork(long voltage, long amperage) {
        if (!EnergyConfig.enabled() || world == null || voltage <= 0L || amperage <= 0L) return 0L;
        accrueInputCredit();
        if (inputCreditFe <= 0L) return 0L;
        long capacity = getEnergyCapacity();
        long stored = getEnergyStored();
        long roomEu = Math.max(0L, capacity - stored);
        if (voltage > roomEu) return 0L;
        long maxByRoom = roomEu / voltage;
        long costPerAmpFe = voltage * 4L;
        long maxByCredit = Math.max(1L, inputCreditFe / costPerAmpFe);
        long acceptedAmps = Math.min(amperage, Math.min(maxByRoom, maxByCredit));
        if (acceptedAmps <= 0L) return 0L;
        long addedEu = voltage * acceptedAmps;
        energyStored = stored + addedEu;
        if (energyStored >= capacity) {
            energyStored = capacity;
            feRemainder = 0;
        }
        inputCreditFe -= addedEu * 4L;
        markDirty();
        return acceptedAmps;
    }

    public long gtAddEnergy(long amountEu) {
        if (!EnergyConfig.enabled() || world == null || amountEu <= 0L) return 0L;
        accrueInputCredit();
        if (inputCreditFe <= 0L) return 0L;
        long capacity = getEnergyCapacity();
        long stored = getEnergyStored();
        long roomEu = Math.max(0L, capacity - stored);
        long maxByCredit = Math.max(1L, inputCreditFe / 4L);
        long accepted = Math.min(amountEu, Math.min(roomEu, maxByCredit));
        if (accepted <= 0L) return 0L;
        energyStored = stored + accepted;
        if (energyStored >= capacity) {
            energyStored = capacity;
            feRemainder = 0;
        }
        inputCreditFe -= accepted * 4L;
        markDirty();
        return accepted;
    }

    public long getGtInputVoltage() {
        return EnergyConfig.gateInputPerTick();
    }

    public long getEnergyInsertable() {
        if (!EnergyConfig.enabled() || world == null) return 0L;
        accrueInputCredit();
        if (inputCreditFe <= 0L) return 0L;
        return Math.max(0L, getEnergyCapacity() - getEnergyStored());
    }

    public long getEnergyStored() {
        long capacity = getEnergyCapacity();
        if (energyStored < 0L) return 0L;
        return Math.min(energyStored, capacity);
    }

    public long getEnergyCapacity() {
        return EnergyConfig.gateBuffer();
    }

    /** FE/RF input: 4 FE/RF become 1 EU, including fractional packets retained in the remainder. */
    private int receiveFe(int maxReceive, boolean simulate) {
        if (!EnergyConfig.enabled() || world == null || maxReceive <= 0) return 0;
        accrueInputCredit();
        long capacity = getEnergyCapacity();
        long stored = getEnergyStored();
        long roomFe = Math.max(0L, (capacity - stored) * 4L - feRemainder);
        long budgetFe = Math.max(0L, inputCreditFe);
        long accepted = Math.min(Math.min((long) maxReceive, budgetFe), roomFe);
        if (accepted <= 0L) return 0;
        if (!simulate) {
            long totalFe = feRemainder + accepted;
            energyStored = stored + totalFe / 4L;
            feRemainder = (int) (totalFe % 4L);
            if (energyStored >= capacity) {
                energyStored = capacity;
                feRemainder = 0;
            }
            inputCreditFe -= accepted;
            markDirty();
        }
        return (int) accepted;
    }

    /**
     * Refills the input budget to one tick's configured rate. The budget may sit below zero while
     * paying off a whole high-voltage GT packet, which then throttles later input until recovered.
     */
    private void accrueInputCredit() {
        if (world == null) return;
        long rateFe = (long) EnergyConfig.gateInputPerTick() * 4L;
        long now = world.getTotalWorldTime();
        if (inputTick == Long.MIN_VALUE || now < inputTick) {
            inputTick = now;
            inputCreditFe = Math.max(inputCreditFe, rateFe);
            return;
        }
        if (now == inputTick) {
            if (inputCreditFe > rateFe) inputCreditFe = rateFe;
            return;
        }
        long elapsed = Math.min(now - inputTick, 1000000L);
        inputTick = now;
        if (inputCreditFe < rateFe) {
            long room = rateFe - inputCreditFe;
            long add = elapsed > Long.MAX_VALUE / Math.max(1L, rateFe)
                    ? Long.MAX_VALUE : elapsed * rateFe;
            inputCreditFe += Math.min(room, add);
        } else if (inputCreditFe > rateFe) {
            inputCreditFe = rateFe;
        }
    }

    private final class ForgeEnergyStorage implements IEnergyStorage {

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            return receiveFe(maxReceive, simulate);
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            long fe = TileEntityEnergyGate.this.getEnergyStored() * 4L + feRemainder;
            return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, fe));
        }

        @Override
        public int getMaxEnergyStored() {
            long fe = TileEntityEnergyGate.this.getEnergyCapacity() * 4L;
            return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, fe));
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            // Keep the capability open so pipes reconnect cleanly after a config reload; the
            // receive method still rejects everything while energy is disabled.
            return true;
        }
    }

    // ------------------------------------------------------------ link ownership

    /** Read-only view of linked device core positions, used by the Energy Monocle. */
    public List<BlockPos> getLinkedDevices() {
        return Collections.unmodifiableList(linkedDevices);
    }

    public boolean isLinkedTo(BlockPos devicePos) {
        return devicePos != null && linkedDevices.contains(devicePos);
    }

    public int getLinkedDeviceCount() {
        return linkedDevices.size();
    }

    /** Server side: toggles a device in the active binding session. */
    public boolean toggleDevice(EntityPlayer player, TileEntity device) {
        if (world == null || world.isRemote || player == null || device == null) return false;
        if (!EnergyConfig.enabled()) {
            sendMessage(player, "ntmdoors.msg.energy_disabled");
            return false;
        }
        if (!isBindingFor(player)) {
            sendMessage(player, "ntmdoors.msg.energy_binding_required");
            return false;
        }
        if (device instanceof TileEntityEnergyGate) {
            sendMessage(player, "ntmdoors.msg.energy_gate_no_gate");
            return false;
        }
        if (device.getWorld() != world) return false;

        TileEntity core = EnergyDevices.findCore(world, device.getPos());
        if (!(core instanceof EnergyDevice)) {
            sendMessage(player, "ntmdoors.msg.energy_device_invalid");
            return false;
        }
        BlockPos corePos = core.getPos().toImmutable();
        if (linkedDevices.contains(corePos)) {
            linkedDevices.remove(corePos);
            nextLinkIndex = 0;
            sync();
            sendMessage(player, "ntmdoors.msg.energy_device_unlinked");
            return true;
        }
        if (!inLinkRange(corePos, EnergyConfig.linkRange())) {
            sendMessage(player, "ntmdoors.msg.energy_link_out_of_range");
            return false;
        }
        if (linkedDevices.size() >= EnergyConfig.linkLimit()) {
            sendMessage(player, "ntmdoors.msg.energy_link_limit", EnergyConfig.linkLimit());
            return false;
        }
        linkedDevices.add(corePos);
        nextLinkIndex = 0;
        sync();
        sendMessage(player, "ntmdoors.msg.energy_device_linked");
        return true;
    }

    /** Server side: removes one existing link regardless of range, for easy unlinking. */
    public boolean unlinkDevice(EntityPlayer player, BlockPos devicePos) {
        if (world == null || world.isRemote || player == null || devicePos == null) return false;
        if (!EnergyConfig.enabled()) {
            sendMessage(player, "ntmdoors.msg.energy_disabled");
            return false;
        }
        if (!linkedDevices.remove(devicePos)) return false;
        nextLinkIndex = 0;
        sync();
        sendMessage(player, "ntmdoors.msg.energy_device_unlinked");
        return true;
    }

    private boolean inLinkRange(BlockPos devicePos, int range) {
        long dx = (long) devicePos.getX() - pos.getX();
        long dy = (long) devicePos.getY() - pos.getY();
        long dz = (long) devicePos.getZ() - pos.getZ();
        return dx * dx + dy * dy + dz * dz <= (long) range * range;
    }

    /** Server side: removes links to broken or replaced devices; unloaded/out-of-range links stay. */
    private void pruneInvalidLinks() {
        boolean changed = false;
        Iterator<BlockPos> iterator = linkedDevices.iterator();
        while (iterator.hasNext()) {
            BlockPos devicePos = iterator.next();
            if (!world.isBlockLoaded(devicePos)) continue;
            TileEntity core = EnergyDevices.findCore(world, devicePos);
            if (!(core instanceof EnergyDevice) || !core.getPos().equals(devicePos)) {
                iterator.remove();
                changed = true;
            }
        }
        if (changed) {
            nextLinkIndex = 0;
            sync();
        }
    }

    // ------------------------------------------------------------ binding session

    public boolean isBindingFor(@Nullable EntityPlayer player) {
        return player != null && bindingPlayer != null && bindingPlayer.equals(player.getUniqueID());
    }

    /** Server side: right-clicking the gate with an Energy Relay Key starts or ends its session. */
    public void toggleBinding(EntityPlayer player) {
        if (world == null || world.isRemote || player == null) return;
        if (!EnergyConfig.enabled()) {
            sendMessage(player, "ntmdoors.msg.energy_disabled");
            return;
        }
        if (isBindingFor(player)) {
            stopBinding(player, "ntmdoors.msg.energy_binding_off");
            return;
        }
        if (bindingPlayer != null) {
            sendMessage(player, "ntmdoors.msg.energy_binding_busy");
            return;
        }
        cancelOtherSessions(world, player, this);
        bindingPlayer = player.getUniqueID();
        bindingTicks = BINDING_TICKS;
        sendMessage(player, "ntmdoors.msg.energy_binding_on");
    }

    private void stopBinding(@Nullable EntityPlayer player, @Nullable String messageKey) {
        if (bindingPlayer == null) return;
        bindingPlayer = null;
        bindingTicks = 0;
        if (player != null && messageKey != null) sendMessage(player, messageKey);
    }

    private void cancelBindingIf(EntityPlayer player) {
        if (isBindingFor(player)) {
            bindingPlayer = null;
            bindingTicks = 0;
        }
    }

    private static void cancelOtherSessions(World world, EntityPlayer player, TileEntity except) {
        for (TileEntity te : world.loadedTileEntityList) {
            if (te == except || !(te instanceof TileEntityEnergyGate)) continue;
            ((TileEntityEnergyGate) te).cancelBindingIf(player);
        }
    }

    /** The gate whose binding session belongs to this player, or null. */
    @Nullable
    public static TileEntityEnergyGate findSession(World world, EntityPlayer player) {
        if (world == null || player == null) return null;
        for (TileEntity te : world.loadedTileEntityList) {
            if (!(te instanceof TileEntityEnergyGate)) continue;
            TileEntityEnergyGate gate = (TileEntityEnergyGate) te;
            if (gate.isBindingFor(player)) return gate;
        }
        return null;
    }

    /** Loaded gates that currently link {@code devicePos}, used for direct key unlinking. */
    public static List<TileEntityEnergyGate> findLinkedGates(World world, BlockPos devicePos) {
        List<TileEntityEnergyGate> result = new ArrayList<>();
        if (world == null || devicePos == null) return result;
        for (TileEntity te : world.loadedTileEntityList) {
            if (!(te instanceof TileEntityEnergyGate)) continue;
            TileEntityEnergyGate gate = (TileEntityEnergyGate) te;
            if (gate.isLinkedTo(devicePos)) result.add(gate);
        }
        return result;
    }

    public void sendMessage(EntityPlayer player, String key, Object... args) {
        if (player != null) {
            player.sendStatusMessage(new TextComponentTranslation(key, args), true);
        }
    }

    // ------------------------------------------------------------ ticking / wireless transfer

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        tickBinding();
        if (!EnergyConfig.enabled()) return;
        clampStoredEnergy();
        if (linkedDevices.isEmpty()) return;
        pruneInvalidLinks();
        if (linkedDevices.isEmpty() || energyStored <= 0L) return;
        distributeEnergy();
    }

    private void tickBinding() {
        if (bindingPlayer == null) return;
        EntityPlayer player = world.getPlayerEntityByUUID(bindingPlayer);
        if (player == null || player.dimension != world.provider.getDimension()
                || --bindingTicks <= 0) {
            bindingPlayer = null;
            bindingTicks = 0;
        }
    }

    private void clampStoredEnergy() {
        long capacity = getEnergyCapacity();
        if (energyStored > capacity) {
            energyStored = capacity;
            feRemainder = 0;
            markDirty();
        } else if (energyStored < 0L) {
            energyStored = 0L;
            feRemainder = 0;
            markDirty();
        }
        if (feRemainder < 0 || feRemainder > 3) {
            feRemainder = Math.max(0, Math.min(3, feRemainder));
            markDirty();
        }
    }

    private void distributeEnergy() {
        long remaining = EnergyConfig.gateTransferPerTick();
        if (remaining <= 0L) return;
        long rangeSq = (long) EnergyConfig.linkRange() * EnergyConfig.linkRange();
        int size = linkedDevices.size();
        int start = Math.floorMod(nextLinkIndex, size);
        int next = start;
        boolean changed = false;

        for (int step = 0; step < size && remaining > 0L; step++) {
            int index = (start + step) % size;
            next = (index + 1) % size;
            BlockPos devicePos = linkedDevices.get(index);
            if (!inRangeSquared(devicePos, rangeSq)) continue;
            TileEntity te = EnergyDevices.findCore(world, devicePos);
            if (!(te instanceof EnergyDevice)) continue;
            long accepted = ((EnergyDevice) te).receiveEnergyFromGate(remaining, false);
            if (accepted <= 0L) continue;
            accepted = Math.min(accepted, remaining);
            energyStored -= accepted;
            remaining -= accepted;
            changed = true;
        }
        nextLinkIndex = next;
        if (changed) markDirty();
    }

    private boolean inRangeSquared(BlockPos target, long rangeSq) {
        long dx = (long) target.getX() - pos.getX();
        long dy = (long) target.getY() - pos.getY();
        long dz = (long) target.getZ() - pos.getZ();
        return dx * dx + dy * dy + dz * dz <= rangeSq;
    }

    // ------------------------------------------------------------ persistence

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setLong("energyStored", energyStored);
        tag.setInteger("feRemainder", feRemainder);
        tag.setString("linkedDevices", BlockPositions.encodeList(linkedDevices));
        tag.setInteger("nextLinkIndex", nextLinkIndex);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        energyStored = Math.max(0L, tag.getLong("energyStored"));
        feRemainder = tag.getInteger("feRemainder") & 3;
        linkedDevices.clear();
        linkedDevices.addAll(BlockPositions.decodeList(tag.getString("linkedDevices")));
        nextLinkIndex = Math.max(0, tag.getInteger("nextLinkIndex"));
        inputTick = Long.MIN_VALUE;
        inputCreditFe = 0L;
        if (world != null) clampStoredEnergy();
    }
}
