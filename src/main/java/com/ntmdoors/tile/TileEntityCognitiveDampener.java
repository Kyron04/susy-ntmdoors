// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.armor.SecurityShroudLogic;
import com.ntmdoors.item.ItemCognitiveRelayKey;
import com.ntmdoors.item.ItemCreativeKeycard;
import com.ntmdoors.item.ItemOperatorKeycard;
import com.ntmdoors.item.ItemRfidCard;
import com.ntmdoors.network.MessageDampenerOpen;
import com.ntmdoors.network.ModNetwork;
import com.ntmdoors.potion.PotionAmnestisised;
import com.ntmdoors.potion.PotionChaos;
import com.ntmdoors.util.BiometricIds;
import com.ntmdoors.util.Biometrics;
import com.ntmdoors.util.HeldItems;
import com.ntmdoors.util.ModSounds;
import com.ntmdoors.util.PrivateKeys;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server-side controller for the Cognitive Dampener.
 *
 * <p>The dampener's area is the chunk column it occupies. Box-area variants override
 * {@link #isPlayerInArea(EntityPlayer)} to replace that with their selected volume. While a player
 * is inside, the enabled cognito-hazard effects are refreshed once per second with a ten-second
 * duration, so they fade after the player leaves. Chaos is different: it is a one-shot two-minute
 * countdown that kills the player when it reaches zero, resets when the player leaves the area, and
 * is cancelled by the full Security Shroud set. Creative and spectator players receive the warning
 * and sound but no effects. Assigned private keys and biometric IDs also bypass the effects.</p>
 *
 * <p>Only the lowest-position dampener that uses the chunk scan runs that scan, so several
 * dampeners in one chunk cannot stack the effects or repeat the entry feedback. The placer owns
 * the dampener and is the only player, besides the Creative Keycard, who can open its console.</p>
 */
public class TileEntityCognitiveDampener extends TileEntitySynced
        implements ITickable, AssignedKeyDevice {

    public static final int EFFECT_BLINDNESS = 0;
    public static final int EFFECT_SLOWNESS = 1;
    public static final int EFFECT_MINING_FATIGUE = 2;
    public static final int EFFECT_NAUSEA = 3;
    public static final int EFFECT_WEAKNESS = 4;
    public static final int EFFECT_HUNGER = 5;
    public static final int EFFECT_CHAOS = 6;
    public static final int EFFECT_COUNT = 7;

    /** Once per second is enough for a persistent effect and keeps the packet rate low. */
    private static final int SCAN_INTERVAL = 20;
    /** Ten seconds: the effects linger for this long after leaving the chunk. */
    private static final int EFFECT_DURATION = 20 * 10;
    /** Chaos is lethal after two minutes inside the dampener, with no lingering countdown. */
    private static final int CHAOS_DURATION = 20 * 120;
    private static final DamageSource CHAOS_DAMAGE =
            new DamageSource("ntmdoors.chaos").setDamageBypassesArmor().setDamageIsAbsolute();
    /**
     * Highest amplifier that survives the 1.12 effect NBT byte without becoming negative on load.
     * The displayed level is amplifier + 1.
     */
    private static final int MAX_EFFECT_AMPLIFIER = 127;
    /** One second after the impact before the Shroud confirmation chime. */
    private static final int GRANTED_SOUND_DELAY = 20;
    private static final float IMPACT_VOLUME = 1.0F;
    private static final float GRANTED_VOLUME = 0.8F;

    /** One enrolled identity: the UUID stored on a card plus the cached name to display. */
    public static final class BiometricId {

        public final String uuid;
        public final String name;

        public BiometricId(String uuid, String name) {
            this.uuid = uuid;
            this.name = name;
        }
    }

    @Nullable
    private UUID ownerId;
    private String ownerName = "";
    private boolean enabled = true;
    private boolean matchHolder = true;
    private boolean ignoreKeys;
    private boolean ignoreIds;
    private final boolean[] effects = new boolean[EFFECT_COUNT];
    private final List<PrivateKeys.Key> assignedKeys = new ArrayList<>();
    private final List<BiometricId> assignedIds = new ArrayList<>();

    private int scanTicks;
    /** Players currently inside the chunk, used for entry feedback only. */
    private final Set<UUID> playersInside = new HashSet<>();
    /** Players waiting for the delayed Shroud confirmation chime. */
    private final Map<UUID, Integer> pendingGrantedSounds = new HashMap<>();
    /** Active Chaos countdowns, in ticks. Leaving the chunk or equipping the Shroud clears one. */
    private final Map<UUID, Integer> chaosTicks = new HashMap<>();

    public TileEntityCognitiveDampener() {
        for (int i = 0; i < EFFECT_COUNT; i++) effects[i] = i != EFFECT_CHAOS;
    }

    // ------------------------------------------------------------ ownership / console

    @Nullable
    public UUID getOwnerId() {
        return ownerId;
    }

    /** True when this player owns the dampener, or when the dampener has no recorded owner. */
    public boolean isOwnedBy(@Nullable EntityPlayer player) {
        return player != null && (ownerId == null || ownerId.equals(player.getUniqueID()));
    }

    /** Server side: records the player who placed this dampener. */
    public void setOwner(@Nullable EntityPlayer player) {
        if (world == null || world.isRemote || player == null || ownerId != null) return;
        ownerId = player.getUniqueID();
        ownerName = player.getName();
        sync();
    }

    /** True when the player may configure this dampener's console. */
    public boolean hasConsoleAccess(@Nullable EntityPlayer player) {
        if (player == null) return false;
        if (ItemCreativeKeycard.isHeldBy(player)) return true;
        if (HeldItems.holds(player, ItemCognitiveRelayKey.class)) {
            return isOwnedBy(player);
        }
        return isOwnedBy(player) && hasOperatorCard(player);
    }

    /** True when an Operator Keycard, including the biometric variant, is anywhere in the inventory. */
    private static boolean hasOperatorCard(@Nullable EntityPlayer player) {
        return player != null
                && !HeldItems.findInInventory(player, ItemOperatorKeycard.class).isEmpty();
    }

    /**
     * Server side: opens the console if the player is the owner and carries an Operator Keycard,
     * or holds the Creative Keycard. Called from the block click and the card's sneak-right-click
     * path, so both routes share the same ownership and card checks.
     */
    public static void openConsole(@Nullable EntityPlayer player, @Nullable World world,
                                   @Nullable BlockPos pos) {
        if (world == null || world.isRemote || player == null || pos == null) return;
        if (ItemCreativeKeycard.isHeldBy(player)) {
            sendOpen(player, pos);
            return;
        }

        if (!(world.getTileEntity(pos) instanceof TileEntityCognitiveDampener)) return;
        TileEntityCognitiveDampener dampener =
                (TileEntityCognitiveDampener) world.getTileEntity(pos);
        if (!dampener.isOwnedBy(player)) {
            player.sendStatusMessage(new TextComponentTranslation(
                    "ntmdoors.msg.cognitive_dampener_owner"), true);
            return;
        }
        if (!hasOperatorCard(player)) {
            player.sendStatusMessage(new TextComponentTranslation(
                    "ntmdoors.msg.cognitive_dampener_keycard"), true);
            return;
        }
        sendOpen(player, pos);
    }

    private static void sendOpen(EntityPlayer player, BlockPos pos) {
        if (player instanceof EntityPlayerMP) {
            ModNetwork.INSTANCE.sendTo(new MessageDampenerOpen(pos), (EntityPlayerMP) player);
        }
    }

    /**
     * Server side: opens the console for the owner holding the Cognitive Relay Key. The dedicated
     * key replaces the Operator Keycard requirement, but ownership and Creative Keycard access
     * are still enforced. Works for compact and regular Cognitive Dampeners.
     */
    public static void openConsoleWithRelayKey(@Nullable EntityPlayer player, @Nullable World world,
                                               @Nullable BlockPos pos) {
        if (world == null || world.isRemote || player == null || pos == null) return;
        if (!HeldItems.holds(player, ItemCognitiveRelayKey.class)) return;
        if (ItemCreativeKeycard.isHeldBy(player)) {
            sendOpen(player, pos);
            return;
        }

        if (!(world.getTileEntity(pos) instanceof TileEntityCognitiveDampener)) return;
        TileEntityCognitiveDampener dampener =
                (TileEntityCognitiveDampener) world.getTileEntity(pos);
        if (!dampener.isOwnedBy(player)) {
            player.sendStatusMessage(new TextComponentTranslation(
                    "ntmdoors.msg.cognitive_dampener_owner"), true);
            return;
        }
        sendOpen(player, pos);
    }

    /**
     * Immediately removes every status effect the dampener can apply and clears any active Chaos
     * countdown. Called when an Amnestic Pill is consumed.
     */
    public static void clearEffects(@Nullable EntityPlayer player) {
        if (player == null) return;
        player.removePotionEffect(MobEffects.BLINDNESS);
        player.removePotionEffect(MobEffects.SLOWNESS);
        player.removePotionEffect(MobEffects.MINING_FATIGUE);
        player.removePotionEffect(MobEffects.NAUSEA);
        player.removePotionEffect(MobEffects.WEAKNESS);
        player.removePotionEffect(MobEffects.HUNGER);
        player.removePotionEffect(PotionChaos.INSTANCE);
        if (player.world == null) return;

        UUID id = player.getUniqueID();
        for (TileEntity tile : player.world.loadedTileEntityList) {
            if (tile instanceof TileEntityCognitiveDampener) {
                ((TileEntityCognitiveDampener) tile).chaosTicks.remove(id);
            }
        }
    }

    // ------------------------------------------------------------ key / identity assignment

    public List<PrivateKeys.Key> getAssignedKeys() {
        return Collections.unmodifiableList(assignedKeys);
    }

    public boolean hasAssignedKey(String serial) {
        for (PrivateKeys.Key key : assignedKeys) {
            if (key.serial.equals(serial)) return true;
        }
        return false;
    }

    /** Server side: adds a key copied from the operator's card. */
    public boolean assignKey(PrivateKeys.Key key) {
        if (world == null || world.isRemote || key == null || key.serial.isEmpty()) return false;
        if (hasAssignedKey(key.serial)) return false;
        assignedKeys.add(key);
        sync();
        return true;
    }

    /** Server side: removes a key by serial. */
    public boolean unassignKey(String serial) {
        if (world == null || world.isRemote || serial == null) return false;
        for (int i = 0; i < assignedKeys.size(); i++) {
            if (assignedKeys.get(i).serial.equals(serial)) {
                assignedKeys.remove(i);
                sync();
                return true;
            }
        }
        return false;
    }

    public List<BiometricId> getAssignedIds() {
        return Collections.unmodifiableList(assignedIds);
    }

    @Override
    public List<BiometricIds.Entry> getAssignedBiometricIds() {
        List<BiometricIds.Entry> ids = new ArrayList<>(assignedIds.size());
        for (BiometricId id : assignedIds) ids.add(new BiometricIds.Entry(id.uuid, id.name));
        return Collections.unmodifiableList(ids);
    }

    public boolean hasAssignedId(String uuid) {
        for (BiometricId id : assignedIds) {
            if (id.uuid.equals(uuid)) return true;
        }
        return false;
    }

    /** Server side: adds an identity copied from the operator's card. */
    public boolean assignId(BiometricId id) {
        if (world == null || world.isRemote || id == null || id.uuid.isEmpty()) return false;
        if (hasAssignedId(id.uuid)) return false;
        assignedIds.add(id);
        sync();
        return true;
    }

    /** Server side: removes an identity by UUID. */
    public boolean unassignId(String uuid) {
        if (world == null || world.isRemote || uuid == null) return false;
        for (int i = 0; i < assignedIds.size(); i++) {
            if (assignedIds.get(i).uuid.equals(uuid)) {
                assignedIds.remove(i);
                sync();
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------ options

    public boolean isEnabled() {
        return enabled;
    }

    /** Server side: master switch. Turning it on refreshes entry feedback for players inside. */
    public boolean setEnabled(boolean value) {
        if (world == null || world.isRemote || enabled == value) return false;
        enabled = value;
        playersInside.clear();
        pendingGrantedSounds.clear();
        if (!value) clearChaos();
        sync();
        return true;
    }

    public boolean isMatchHolder() {
        return matchHolder;
    }

    public boolean setMatchHolder(boolean value) {
        if (world == null || world.isRemote || matchHolder == value) return false;
        matchHolder = value;
        sync();
        return true;
    }

    public boolean isIgnoreKeys() {
        return ignoreKeys;
    }

    public boolean setIgnoreKeys(boolean value) {
        if (world == null || world.isRemote || ignoreKeys == value) return false;
        ignoreKeys = value;
        sync();
        return true;
    }

    public boolean isIgnoreIds() {
        return ignoreIds;
    }

    public boolean setIgnoreIds(boolean value) {
        if (world == null || world.isRemote || ignoreIds == value) return false;
        ignoreIds = value;
        sync();
        return true;
    }

    public boolean isEffectEnabled(int effect) {
        return effect >= 0 && effect < EFFECT_COUNT && effects[effect];
    }

    public boolean setEffectEnabled(int effect, boolean value) {
        if (world == null || world.isRemote || effect < 0 || effect >= EFFECT_COUNT
                || effects[effect] == value) {
            return false;
        }
        effects[effect] = value;
        if (effect == EFFECT_CHAOS && !value) clearChaos();
        sync();
        return true;
    }

    // ------------------------------------------------------------ ticking / area scan

    /** Requests a scan on the next tick, e.g. when a Redstone Gate link changes. */
    protected void requestScan() {
        scanTicks = SCAN_INTERVAL;
    }

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        tickPendingSounds();
        tickChaos();
        if (++scanTicks < SCAN_INTERVAL) return;
        scanTicks = 0;
        if (!isChunkController()) return;
        scanPlayers();
    }

    /** False for box-area variants that must not suppress a full dampener's chunk scan. */
    protected boolean usesChunkScan() {
        return true;
    }

    /** The lowest-position dampener that uses the chunk scan owns it for that chunk. */
    protected boolean isChunkController() {
        for (TileEntity tile : world.getChunk(pos).getTileEntityMap().values()) {
            if (!(tile instanceof TileEntityCognitiveDampener)) continue;
            if (!((TileEntityCognitiveDampener) tile).usesChunkScan()) continue;
            if (tile.getPos().toLong() < pos.toLong()) return false;
        }
        return true;
    }

    /** True when the player is inside this dampener's active area. */
    protected boolean isPlayerInArea(EntityPlayer player) {
        return player != null && isInChunk(player);
    }

    /** True when the scan and effects may run. Box/gate variants can add conditions. */
    protected boolean isFieldEnabled() {
        return enabled;
    }

    /** Applies or clears the field for the players currently inside. */
    protected void scanPlayers() {
        if (!isFieldEnabled()) {
            playersInside.clear();
            return;
        }

        Set<UUID> present = new HashSet<>();

        for (EntityPlayer player : world.playerEntities) {
            if (!player.isEntityAlive() || player.isDead) continue;
            if (!isPlayerInArea(player)) continue;

            UUID id = player.getUniqueID();
            present.add(id);
            if (playersInside.add(id)) onEnter(player);
            applyEffects(player);
        }

        playersInside.retainAll(present);
    }

    private void onEnter(EntityPlayer player) {
        boolean amnestic = player.isPotionActive(PotionAmnestisised.INSTANCE);
        if (SecurityShroudLogic.hasFullSet(player)) {
            sendMessage(player, "ntmdoors.msg.cognito_hazard_protected", TextFormatting.AQUA);
            playImpact(player);
            pendingGrantedSounds.put(player.getUniqueID(), GRANTED_SOUND_DELAY);
            return;
        }
        if (player.isCreative()) {
            sendHazardMessage(player, "ntmdoors.msg.cognito_hazard_creative",
                    TextFormatting.YELLOW, amnestic);
            playImpact(player);
            return;
        }
        if (player.isSpectator()) {
            sendHazardMessage(player, "ntmdoors.msg.cognito_hazard_spectator",
                    TextFormatting.GRAY, amnestic);
            playImpact(player);
            return;
        }
        sendHazardMessage(player, "ntmdoors.msg.cognito_hazard", TextFormatting.RED, amnestic);
        playImpact(player);
    }

    private void applyEffects(EntityPlayer player) {
        if (!isFieldEnabled() || player.isCreative() || player.isSpectator()) return;
        if (SecurityShroudLogic.hasFullSet(player)) return;
        if (player.isPotionActive(PotionAmnestisised.INSTANCE)) return;
        if (bypassesWithKey(player)) return;

        if (effects[EFFECT_BLINDNESS]) addEffect(player, MobEffects.BLINDNESS);
        if (effects[EFFECT_SLOWNESS]) addEffect(player, MobEffects.SLOWNESS);
        if (effects[EFFECT_MINING_FATIGUE]) addEffect(player, MobEffects.MINING_FATIGUE);
        if (effects[EFFECT_NAUSEA]) addEffect(player, MobEffects.NAUSEA);
        if (effects[EFFECT_WEAKNESS]) addEffect(player, MobEffects.WEAKNESS);
        if (effects[EFFECT_HUNGER]) addEffect(player, MobEffects.HUNGER);
        if (effects[EFFECT_CHAOS]) applyChaos(player);
    }

    /** Duration applied by the area scan. Contact-based variants shorten this. */
    protected int effectDuration() {
        return EFFECT_DURATION;
    }

    private void addEffect(EntityPlayer player, Potion potion) {
        player.addPotionEffect(new PotionEffect(potion, effectDuration(), MAX_EFFECT_AMPLIFIER,
                false, false));
    }

    /** Starts the one-shot two-minute countdown, but never refreshes an active one. */
    private void applyChaos(EntityPlayer player) {
        UUID id = player.getUniqueID();
        if (chaosTicks.containsKey(id)) return;
        chaosTicks.put(id, CHAOS_DURATION);
        player.addPotionEffect(new PotionEffect(PotionChaos.INSTANCE, CHAOS_DURATION, 0,
                false, false));
    }

    /** Runs every tick so the countdown is exact and leaving the chunk resets it. */
    private void tickChaos() {
        if (chaosTicks.isEmpty()) return;
        if (!isChunkController()) {
            clearChaos();
            return;
        }

        boolean active = isFieldEnabled() && effects[EFFECT_CHAOS];
        Iterator<Map.Entry<UUID, Integer>> iterator = chaosTicks.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            EntityPlayer player = world.getPlayerEntityByUUID(entry.getKey());

            if (!active || player == null || !player.isEntityAlive() || player.isDead
                    || !isPlayerInArea(player) || player.isCreative() || player.isSpectator()
                    || SecurityShroudLogic.hasFullSet(player)
                    || player.isPotionActive(PotionAmnestisised.INSTANCE)
                    || bypassesWithKey(player)) {
                if (player != null) player.removePotionEffect(PotionChaos.INSTANCE);
                iterator.remove();
                continue;
            }

            int ticks = entry.getValue() - 1;
            if (ticks > 0) {
                entry.setValue(ticks);
                continue;
            }

            iterator.remove();
            player.removePotionEffect(PotionChaos.INSTANCE);
            player.attackEntityFrom(CHAOS_DAMAGE, Float.MAX_VALUE);
        }
    }

    /** Cancels every active Chaos countdown and removes the visible effect. */
    private void clearChaos() {
        if (chaosTicks.isEmpty()) return;
        if (world != null) {
            for (UUID id : chaosTicks.keySet()) {
                EntityPlayer player = world.getPlayerEntityByUUID(id);
                if (player != null) player.removePotionEffect(PotionChaos.INSTANCE);
            }
        }
        chaosTicks.clear();
    }

    /** Standard card logic: assigned keys and IDs bypass the field unless their option is off. */
    private boolean bypassesWithKey(EntityPlayer player) {
        if (ItemCreativeKeycard.isHeldBy(player)) return true;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (grantsAccess(stack, player)) return true;
        }
        return grantsAccess(player.getHeldItemOffhand(), player);
    }

    private boolean grantsAccess(ItemStack stack, EntityPlayer player) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemRfidCard)) return false;
        if (matchHolder && !ignoreIds && Biometrics.isBound(stack)
                && !Biometrics.isOwnedBy(stack, player)) {
            return false;
        }
        if (!ignoreKeys) {
            for (PrivateKeys.Key key : PrivateKeys.get(stack)) {
                if (hasAssignedKey(key.serial)) return true;
            }
        }
        if (ignoreIds || !Biometrics.isBound(stack)) return false;
        if (!hasAssignedId(Biometrics.ownerUuid(stack))) return false;
        return !matchHolder || Biometrics.isOwnedBy(stack, player);
    }

    private void playImpact(EntityPlayer player) {
        world.playSound(null, player.posX, player.posY, player.posZ,
                ModSounds.COGNITIVE_DAMPENER_IMPACT, SoundCategory.BLOCKS, IMPACT_VOLUME, 1.0F);
    }

    private void tickPendingSounds() {
        if (pendingGrantedSounds.isEmpty()) return;
        Iterator<Map.Entry<UUID, Integer>> iterator = pendingGrantedSounds.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            int ticks = entry.getValue() - 1;
            if (ticks > 0) {
                entry.setValue(ticks);
                continue;
            }
            iterator.remove();
            EntityPlayer player = world.getPlayerEntityByUUID(entry.getKey());
            if (player == null || !isFieldEnabled() || !isPlayerInArea(player)) continue;
            world.playSound(null, player.posX, player.posY, player.posZ,
                    ModSounds.SCANNER_BUTTON3, SoundCategory.PLAYERS, GRANTED_VOLUME, 1.2F);
        }
    }

    private boolean isInChunk(EntityPlayer player) {
        return player.chunkCoordX == (pos.getX() >> 4) && player.chunkCoordZ == (pos.getZ() >> 4);
    }

    private static void sendMessage(EntityPlayer player, String key, TextFormatting color) {
        TextComponentTranslation message = new TextComponentTranslation(key);
        message.getStyle().setColor(color);
        player.sendStatusMessage(message, true);
    }

    /**
     * The normal entry message. The Amnestics note is appended on the same action-bar line because
     * dampener feedback must not spill into the chat log.
     */
    private static void sendHazardMessage(EntityPlayer player, String key, TextFormatting color,
                                          boolean amnestic) {
        TextComponentTranslation message = new TextComponentTranslation(key);
        message.getStyle().setColor(color);
        if (!amnestic) {
            player.sendStatusMessage(message, true);
            return;
        }

        TextComponentString separator = new TextComponentString(" - ");
        separator.getStyle().setColor(TextFormatting.GRAY);
        TextComponentTranslation present =
                new TextComponentTranslation("ntmdoors.msg.amnestics_present");
        present.getStyle().setColor(TextFormatting.GREEN);
        message.appendSibling(separator).appendSibling(present);
        player.sendStatusMessage(message, true);
    }

    @Override
    public void invalidate() {
        clearChaos();
        super.invalidate();
    }

    // ------------------------------------------------------------ persistence / sync

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setString("owner", ownerId == null ? "" : ownerId.toString());
        tag.setString("ownerName", ownerName);
        tag.setBoolean("enabled", enabled);
        tag.setBoolean("matchHolder", matchHolder);
        tag.setBoolean("ignoreKeys", ignoreKeys);
        tag.setBoolean("ignoreIds", ignoreIds);
        tag.setBoolean("effectBlindness", effects[EFFECT_BLINDNESS]);
        tag.setBoolean("effectSlowness", effects[EFFECT_SLOWNESS]);
        tag.setBoolean("effectMiningFatigue", effects[EFFECT_MINING_FATIGUE]);
        tag.setBoolean("effectNausea", effects[EFFECT_NAUSEA]);
        tag.setBoolean("effectWeakness", effects[EFFECT_WEAKNESS]);
        tag.setBoolean("effectHunger", effects[EFFECT_HUNGER]);
        tag.setBoolean("effectChaos", effects[EFFECT_CHAOS]);
        tag.setTag("assignedKeys", PrivateKeys.toList(assignedKeys));
        tag.setTag("assignedIds", encodeIds());
        return tag;
    }

    /** The owner stays server-side; clients only need the assignment lists and toggles. */
    @Override
    protected NBTTagCompound writeSyncTag(NBTTagCompound tag) {
        writeToNBT(tag);
        tag.removeTag("owner");
        tag.removeTag("ownerName");
        return tag;
    }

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

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        ownerId = null;
        String owner = tag.getString("owner");
        if (!owner.isEmpty()) {
            try {
                ownerId = UUID.fromString(owner);
            } catch (IllegalArgumentException ignored) {
                // Treat a malformed owner as ownerless instead of losing the whole device.
            }
        }
        ownerName = tag.getString("ownerName");
        enabled = !tag.hasKey("enabled") || tag.getBoolean("enabled");
        matchHolder = !tag.hasKey("matchHolder") || tag.getBoolean("matchHolder");
        ignoreKeys = tag.getBoolean("ignoreKeys");
        ignoreIds = tag.getBoolean("ignoreIds");
        effects[EFFECT_BLINDNESS] =
                !tag.hasKey("effectBlindness") || tag.getBoolean("effectBlindness");
        effects[EFFECT_SLOWNESS] =
                !tag.hasKey("effectSlowness") || tag.getBoolean("effectSlowness");
        effects[EFFECT_MINING_FATIGUE] =
                !tag.hasKey("effectMiningFatigue") || tag.getBoolean("effectMiningFatigue");
        effects[EFFECT_NAUSEA] =
                !tag.hasKey("effectNausea") || tag.getBoolean("effectNausea");
        effects[EFFECT_WEAKNESS] =
                !tag.hasKey("effectWeakness") || tag.getBoolean("effectWeakness");
        effects[EFFECT_HUNGER] =
                !tag.hasKey("effectHunger") || tag.getBoolean("effectHunger");
        effects[EFFECT_CHAOS] = tag.getBoolean("effectChaos");
        assignedKeys.clear();
        assignedKeys.addAll(PrivateKeys.fromList(
                tag.getTagList("assignedKeys", Constants.NBT.TAG_COMPOUND)));
        readIds(tag);
    }
}
