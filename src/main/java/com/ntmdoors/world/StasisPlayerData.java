// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Persistent per-player state for the Stasis dimension. Currently this is the list of status
 * effects suspended while the player is inside, so a server restart does not silently lose them.
 */
public final class StasisPlayerData extends WorldSavedData {

    public static final String DATA_NAME = "ntmdoors_stasis_players";

    private final Map<UUID, List<PotionEffect>> effects = new HashMap<>();

    public StasisPlayerData() {
        super(DATA_NAME);
    }

    public StasisPlayerData(String name) {
        super(name);
    }

    public static StasisPlayerData get(World world) {
        MapStorage storage = world.getMapStorage();
        StasisPlayerData data = (StasisPlayerData) storage.getOrLoadData(
                StasisPlayerData.class, DATA_NAME);
        if (data == null) {
            data = new StasisPlayerData();
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    public boolean has(UUID owner) {
        return effects.containsKey(owner);
    }

    public void put(UUID owner, List<PotionEffect> frozen) {
        effects.put(owner, frozen);
        markDirty();
    }

    public List<PotionEffect> remove(UUID owner) {
        List<PotionEffect> frozen = effects.remove(owner);
        if (frozen != null) markDirty();
        return frozen;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        effects.clear();
        NBTTagList players = nbt.getTagList("players", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < players.tagCount(); i++) {
            NBTTagCompound playerTag = players.getCompoundTagAt(i);
            UUID owner = playerTag.getUniqueId("owner");
            if (owner == null) continue;
            NBTTagList effectList = playerTag.getTagList("effects", Constants.NBT.TAG_COMPOUND);
            List<PotionEffect> frozen = new ArrayList<>();
            for (int j = 0; j < effectList.tagCount(); j++) {
                PotionEffect effect = PotionEffect.readCustomPotionEffectFromNBT(
                        effectList.getCompoundTagAt(j));
                if (effect != null) frozen.add(effect);
            }
            effects.put(owner, frozen);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        NBTTagList players = new NBTTagList();
        for (Map.Entry<UUID, List<PotionEffect>> entry : effects.entrySet()) {
            NBTTagCompound playerTag = new NBTTagCompound();
            playerTag.setUniqueId("owner", entry.getKey());
            NBTTagList effectList = new NBTTagList();
            for (PotionEffect effect : entry.getValue()) {
                effectList.appendTag(effect.writeCustomPotionEffectToNBT(new NBTTagCompound()));
            }
            playerTag.setTag("effects", effectList);
            players.appendTag(playerTag);
        }
        compound.setTag("players", players);
        return compound;
    }
}
