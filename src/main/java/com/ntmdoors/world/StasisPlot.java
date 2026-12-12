// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import java.util.UUID;

/**
 * One player's cell in the shared Stasis dimension. The cell is a square of chunks with an odd
 * number of chunks per side, so it has a true center chunk for the return pad.
 */
public final class StasisPlot {

    public final UUID owner;
    public final int originChunkX;
    public final int originChunkZ;
    public final int sizeChunks;

    public StasisPlot(UUID owner, int originChunkX, int originChunkZ, int sizeChunks) {
        this.owner = owner;
        this.originChunkX = originChunkX;
        this.originChunkZ = originChunkZ;
        this.sizeChunks = sizeChunks;
    }

    public int minChunkX() {
        return originChunkX;
    }

    public int maxChunkX() {
        return originChunkX + sizeChunks - 1;
    }

    public int minChunkZ() {
        return originChunkZ;
    }

    public int maxChunkZ() {
        return originChunkZ + sizeChunks - 1;
    }

    /** Block bounds are half-open: min inclusive, max exclusive. */
    public int minBlockX() {
        return minChunkX() * 16;
    }

    public int maxBlockX() {
        return (maxChunkX() + 1) * 16;
    }

    public int minBlockZ() {
        return minChunkZ() * 16;
    }

    public int maxBlockZ() {
        return (maxChunkZ() + 1) * 16;
    }

    public int centerChunkX() {
        return originChunkX + sizeChunks / 2;
    }

    public int centerChunkZ() {
        return originChunkZ + sizeChunks / 2;
    }

    public int centerBlockX() {
        return centerChunkX() * 16 + 8;
    }

    public int centerBlockZ() {
        return centerChunkZ() * 16 + 8;
    }

    public boolean containsChunk(int chunkX, int chunkZ) {
        return chunkX >= minChunkX() && chunkX <= maxChunkX()
                && chunkZ >= minChunkZ() && chunkZ <= maxChunkZ();
    }
}
