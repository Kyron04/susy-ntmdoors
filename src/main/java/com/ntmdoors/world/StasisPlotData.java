// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Persistent UUID-to-plot registry for the Stasis dimension. New plots are random free slots in a
 * bounded grid, kept at least {@link StasisPlots#MIN_PLOT_DISTANCE_BLOCKS} blocks apart
 * edge-to-edge. Existing plots are never moved; the guard only rejects new allocations that would
 * come too close to them.
 */
public final class StasisPlotData extends WorldSavedData {

    public static final String DATA_NAME = "ntmdoors_stasis_plots";

    private final Map<UUID, StasisPlot> plots = new HashMap<>();
    private final Set<Long> usedSlots = new HashSet<>();

    public StasisPlotData() {
        super(DATA_NAME);
    }

    public StasisPlotData(String name) {
        super(name);
    }

    public static StasisPlotData get(World world) {
        MapStorage storage = world.getMapStorage();
        StasisPlotData data = (StasisPlotData) storage.getOrLoadData(
                StasisPlotData.class, DATA_NAME);
        if (data == null) {
            data = new StasisPlotData();
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    public StasisPlot get(UUID owner) {
        return plots.get(owner);
    }

    public Collection<StasisPlot> plots() {
        return Collections.unmodifiableCollection(plots.values());
    }

    public StasisPlot allocate(World world, UUID owner) {
        StasisPlot existing = plots.get(owner);
        if (existing != null) return existing;

        Random random = new Random(world.getSeed() ^ System.nanoTime());
        int range = StasisPlots.GRID_RADIUS * 2 + 1;
        for (int attempt = 0; attempt < 2048; attempt++) {
            int gridX = random.nextInt(range) - StasisPlots.GRID_RADIUS;
            int gridZ = random.nextInt(range) - StasisPlots.GRID_RADIUS;
            StasisPlot plot = tryCreate(owner, gridX, gridZ);
            if (plot != null) return plot;
        }

        // Extremely unlikely, but keep allocation deterministic rather than failing.
        for (int gridX = -StasisPlots.GRID_RADIUS; gridX <= StasisPlots.GRID_RADIUS; gridX++) {
            for (int gridZ = -StasisPlots.GRID_RADIUS; gridZ <= StasisPlots.GRID_RADIUS; gridZ++) {
                StasisPlot plot = tryCreate(owner, gridX, gridZ);
                if (plot != null) return plot;
            }
        }
        throw new IllegalStateException("No free Stasis plot slots");
    }

    private StasisPlot tryCreate(UUID owner, int gridX, int gridZ) {
        int originX = gridX * StasisPlots.STRIDE;
        int originZ = gridZ * StasisPlots.STRIDE;
        long slot = ChunkPos.asLong(originX, originZ);
        if (usedSlots.contains(slot)) return null;

        StasisPlot plot = new StasisPlot(owner, originX, originZ, StasisPlots.PLOT_CHUNKS);
        if (tooCloseToExisting(plot)) return null;

        usedSlots.add(slot);
        plots.put(owner, plot);
        markDirty();
        return plot;
    }

    /** True when the candidate's edge would come closer than the required void gap. */
    private boolean tooCloseToExisting(StasisPlot candidate) {
        long minDistanceSq = (long) StasisPlots.MIN_PLOT_DISTANCE_BLOCKS
                * StasisPlots.MIN_PLOT_DISTANCE_BLOCKS;
        for (StasisPlot other : plots.values()) {
            long gapX = Math.max(0, Math.max(candidate.minBlockX(), other.minBlockX())
                    - Math.min(candidate.maxBlockX(), other.maxBlockX()));
            long gapZ = Math.max(0, Math.max(candidate.minBlockZ(), other.minBlockZ())
                    - Math.min(candidate.maxBlockZ(), other.maxBlockZ()));
            if (gapX * gapX + gapZ * gapZ < minDistanceSq) return true;
        }
        return false;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        plots.clear();
        usedSlots.clear();
        NBTTagList list = nbt.getTagList("plots", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            UUID owner = tag.getUniqueId("owner");
            if (owner == null) continue;
            int originX = tag.getInteger("x");
            int originZ = tag.getInteger("z");
            int size = tag.hasKey("size") ? tag.getInteger("size") : StasisPlots.PLOT_CHUNKS;
            plots.put(owner, new StasisPlot(owner, originX, originZ, size));
            usedSlots.add(ChunkPos.asLong(originX, originZ));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        NBTTagList list = new NBTTagList();
        for (StasisPlot plot : plots.values()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setUniqueId("owner", plot.owner);
            tag.setInteger("x", plot.originChunkX);
            tag.setInteger("z", plot.originChunkZ);
            tag.setInteger("size", plot.sizeChunks);
            list.appendTag(tag);
        }
        compound.setTag("plots", list);
        return compound;
    }
}
