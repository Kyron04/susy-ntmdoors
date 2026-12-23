// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.util;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Multiple biometric IDs carried by the Creative Relay Key.
 *
 * <p>The regular card and relay-key helpers hold at most one {@code Biometrics} owner. A device
 * can hold several assigned IDs, so the Creative Relay Key stores them as a list in its item NBT
 * under the same {@code {Id, Name}} entry shape the devices use:</p>
 *
 * <pre>
 * BiometricIds: [
 *     { Id: "4f2d...", Name: "Steve" }
 * ]
 * </pre>
 */
public final class BiometricIds {

    public static final String ROOT = "BiometricIds";
    private static final String ID = "Id";
    private static final String NAME = "Name";

    /** One assigned biometric identity. */
    public static final class Entry {

        public final String uuid;
        public final String name;

        public Entry(String uuid, String name) {
            this.uuid = uuid == null ? "" : uuid;
            this.name = name == null ? "" : name;
        }
    }

    /** Every well-formed ID stored on the stack, in the order they were added. */
    public static List<Entry> get(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTagCompound()) return Collections.emptyList();
        NBTTagCompound tag = stack.getTagCompound();
        if (!tag.hasKey(ROOT, Constants.NBT.TAG_LIST)) return Collections.emptyList();
        return fromList(tag.getTagList(ROOT, Constants.NBT.TAG_COMPOUND));
    }

    /** Parses the standard {@code {Id, Name}} list shape, skipping entries without an ID. */
    public static List<Entry> fromList(NBTTagList list) {
        List<Entry> ids = new ArrayList<>(list.tagCount());
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            String uuid = entry.getString(ID);
            if (uuid.isEmpty()) continue;
            ids.add(new Entry(uuid, entry.getString(NAME)));
        }
        return ids;
    }

    /** Writes IDs in the standard {@code {Id, Name}} list shape. */
    public static NBTTagList toList(List<Entry> ids) {
        NBTTagList list = new NBTTagList();
        for (Entry id : ids) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString(ID, id.uuid);
            entry.setString(NAME, id.name);
            list.appendTag(entry);
        }
        return list;
    }

    public static boolean hasUuid(ItemStack stack, String uuid) {
        if (uuid == null || uuid.isEmpty()) return false;
        for (Entry id : get(stack)) {
            if (id.uuid.equals(uuid)) return true;
        }
        return false;
    }

    /** Adds one ID; returns false when the stack already carries that UUID. */
    public static boolean add(ItemStack stack, String uuid, String name) {
        if (stack.isEmpty() || uuid == null || uuid.isEmpty() || hasUuid(stack, uuid)) {
            return false;
        }

        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        NBTTagList list = tag.getTagList(ROOT, Constants.NBT.TAG_COMPOUND);
        NBTTagCompound entry = new NBTTagCompound();
        entry.setString(ID, uuid);
        entry.setString(NAME, name == null ? "" : name);
        list.appendTag(entry);
        tag.setTag(ROOT, list);
        return true;
    }

    private BiometricIds() {
    }
}
