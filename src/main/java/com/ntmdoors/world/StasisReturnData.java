// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Persistent return points for players who entered Stasis through a debug door or the command.
 * The data lives in the Stasis world so a server restart while a player is inside does not lose
 * the place they came from.
 */
public final class StasisReturnData extends WorldSavedData {

    public static final String DATA_NAME = "ntmdoors_stasis_returns";

    private final Map<UUID, ReturnPoint> returns = new HashMap<>();

    public StasisReturnData() {
        super(DATA_NAME);
    }

    public StasisReturnData(String name) {
        super(name);
    }

    public static StasisReturnData get(World world) {
        MapStorage storage = world.getMapStorage();
        StasisReturnData data = (StasisReturnData) storage.getOrLoadData(
                StasisReturnData.class, DATA_NAME);
        if (data == null) {
            data = new StasisReturnData();
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    public void put(UUID owner, ReturnPoint point) {
        returns.put(owner, point);
        markDirty();
    }

    @Nullable
    public ReturnPoint get(UUID owner) {
        return returns.get(owner);
    }

    @Nullable
    public ReturnPoint remove(UUID owner) {
        ReturnPoint point = returns.remove(owner);
        if (point != null) markDirty();
        return point;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        returns.clear();
        NBTTagList players = nbt.getTagList("players", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < players.tagCount(); i++) {
            NBTTagCompound tag = players.getCompoundTagAt(i);
            UUID owner = tag.getUniqueId("owner");
            if (owner == null) continue;
            returns.put(owner, new ReturnPoint(
                    tag.getInteger("dimension"),
                    tag.getDouble("x"),
                    tag.getDouble("y"),
                    tag.getDouble("z"),
                    tag.getFloat("yaw"),
                    tag.getFloat("pitch")));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        NBTTagList players = new NBTTagList();
        for (Map.Entry<UUID, ReturnPoint> entry : returns.entrySet()) {
            ReturnPoint point = entry.getValue();
            NBTTagCompound tag = new NBTTagCompound();
            tag.setUniqueId("owner", entry.getKey());
            tag.setInteger("dimension", point.dimension);
            tag.setDouble("x", point.x);
            tag.setDouble("y", point.y);
            tag.setDouble("z", point.z);
            tag.setFloat("yaw", point.yaw);
            tag.setFloat("pitch", point.pitch);
            players.appendTag(tag);
        }
        compound.setTag("players", players);
        return compound;
    }

    /** A recorded position and look direction in the dimension the player came from. */
    public static final class ReturnPoint {
        public final int dimension;
        public final double x;
        public final double y;
        public final double z;
        public final float yaw;
        public final float pitch;

        public ReturnPoint(int dimension, double x, double y, double z, float yaw, float pitch) {
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }
}
