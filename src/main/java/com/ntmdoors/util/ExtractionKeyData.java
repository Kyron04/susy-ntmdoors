// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.util;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.util.Constants;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Active Extraction Relay Key job stored in the player's persistent ForgeData. The key stack is
 * removed from the inventory while the job runs and kept here until it completes or is cancelled,
 * so a logout, server restart or dimension change cannot lose it.
 */
public final class ExtractionKeyData {

    public static final int DURATION_TICKS = 30 * 20;
    public static final double RANGE = 6.0D;

    private static final String ROOT = "ntmdoors:extraction";
    private static final String DIMENSION = "Dimension";
    private static final String CORE = "Core";
    private static final String ANCHOR = "Anchor";
    private static final String TICKS = "Ticks";
    private static final String KEY = "Key";
    private static final String KEYS = "Keys";

    /** One running extraction. The stored keys are a snapshot taken when the click started it. */
    public static final class Session {

        public final int dimension;
        public final BlockPos core;
        public final BlockPos anchor;
        public int ticksRemaining;
        public final ItemStack key;
        public final List<PrivateKeys.Key> extractedKeys;

        private Session(int dimension, BlockPos core, BlockPos anchor, int ticksRemaining,
                        ItemStack key, List<PrivateKeys.Key> extractedKeys) {
            this.dimension = dimension;
            this.core = core;
            this.anchor = anchor;
            this.ticksRemaining = ticksRemaining;
            this.key = key;
            this.extractedKeys = Collections.unmodifiableList(new ArrayList<>(extractedKeys));
        }
    }

    @Nullable
    public static Session get(@Nullable EntityPlayer player) {
        if (player == null) return null;
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(ROOT, Constants.NBT.TAG_COMPOUND)) return null;
        NBTTagCompound tag = data.getCompoundTag(ROOT);
        if (!tag.hasKey(KEY, Constants.NBT.TAG_COMPOUND) || !tag.hasKey(TICKS)) return null;

        ItemStack key = new ItemStack(tag.getCompoundTag(KEY));
        if (key.isEmpty()) return null;
        List<PrivateKeys.Key> keys = tag.hasKey(KEYS, Constants.NBT.TAG_LIST)
                ? PrivateKeys.fromList(tag.getTagList(KEYS, Constants.NBT.TAG_COMPOUND))
                : Collections.emptyList();
        return new Session(tag.getInteger(DIMENSION), BlockPos.fromLong(tag.getLong(CORE)),
                BlockPos.fromLong(tag.getLong(ANCHOR)), tag.getInteger(TICKS), key, keys);
    }

    public static void start(EntityPlayer player, int dimension, BlockPos core, BlockPos anchor,
                             ItemStack key, List<PrivateKeys.Key> keys) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger(DIMENSION, dimension);
        tag.setLong(CORE, core.toLong());
        tag.setLong(ANCHOR, anchor.toLong());
        tag.setInteger(TICKS, DURATION_TICKS);
        tag.setTag(KEY, key.writeToNBT(new NBTTagCompound()));
        tag.setTag(KEYS, PrivateKeys.toList(keys));
        player.getEntityData().setTag(ROOT, tag);
    }

    public static void setTicks(EntityPlayer player, int ticks) {
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(ROOT, Constants.NBT.TAG_COMPOUND)) return;
        data.getCompoundTag(ROOT).setInteger(TICKS, ticks);
    }

    public static void clear(@Nullable EntityPlayer player) {
        if (player == null) return;
        player.getEntityData().removeTag(ROOT);
    }

    private ExtractionKeyData() {
    }
}
