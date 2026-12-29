// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.door;

import com.ntmdoors.util.Facings;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import java.util.HashSet;
import java.util.Set;

/**
 * Corrective local relight for doors whose large moving panels toggle many light cells in one
 * tick. Vanilla's light-removal wave only searches 17 blocks around each seed and can leave a
 * uniform skylight/block-light plateau ("ghost light") trapped in a room when a whole wall of
 * cells closes at once. This helper zeroes and rebuilds both light channels inside a bounded
 * volume around the door's opening using only loaded chunks and existing light outside the
 * volume, so real light sources inside the room and on either side are preserved.
 */
public final class DoorLightRelighter {

    private DoorLightRelighter() {
    }

    /**
     * Rebuilds skylight and block light in the box covering the opening (local X/Y cell range at
     * Z=0) plus {@code margin} blocks in every world direction. Returns false without touching
     * the world if any chunk in that box is not loaded (callers retry later).
     */
    public static boolean relightOpening(World world, BlockPos core, EnumFacing facing,
                                         int minLocalX, int maxLocalX, int minLocalY, int maxLocalY,
                                         int margin) {
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (int lx = minLocalX; lx <= maxLocalX; lx += Math.max(1, maxLocalX - minLocalX)) {
            for (int lz : new int[]{0}) {
                int wx = (int) Math.round(Facings.worldX(lx, lz, facing));
                int wz = (int) Math.round(Facings.worldZ(lx, lz, facing));
                minX = Math.min(minX, wx);
                maxX = Math.max(maxX, wx);
                minZ = Math.min(minZ, wz);
                maxZ = Math.max(maxZ, wz);
            }
        }
        int y0 = Math.max(0, core.getY() + minLocalY - margin);
        int y1 = Math.min(255, core.getY() + maxLocalY + margin);
        int x0 = core.getX() + minX - margin;
        int x1 = core.getX() + maxX + margin;
        int z0 = core.getZ() + minZ - margin;
        int z1 = core.getZ() + maxZ + margin;
        if (!regionLoaded(world, x0, x1, z0, z1)) return false;

        int nx = x1 - x0 + 1;
        int ny = y1 - y0 + 1;
        int nz = z1 - z0 + 1;
        int n = nx * ny * nz;
        int yStride = 1;
        int zStride = ny;
        int xStride = nz * ny;

        byte[] sky = new byte[n];
        byte[] block = new byte[n];
        byte[] opacity = new byte[n];
        byte[] oldSky = new byte[n];
        byte[] oldBlock = new byte[n];
        Chunk[] columnChunks = new Chunk[nx * nz];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int xi = 0; xi < nx; xi++) {
            int wx = x0 + xi;
            for (int zi = 0; zi < nz; zi++) {
                int wz = z0 + zi;
                Chunk chunk = world.getChunk(wx >> 4, wz >> 4);
                columnChunks[xi * nz + zi] = chunk;
                int base = xi * xStride + zi * zStride;
                for (int yi = 0; yi < ny; yi++) {
                    int wy = y0 + yi;
                    int idx = base + yi * yStride;
                    pos.setPos(wx, wy, wz);
                    IBlockState state = chunk.getBlockState(pos);
                    int op = state.getLightOpacity(world, pos);
                    if (op < 1) op = 1;
                    else if (op > 15) op = 15;
                    opacity[idx] = (byte) op;

                    int oldS = chunk.getLightFor(EnumSkyBlock.SKY, pos);
                    int oldB = chunk.getLightFor(EnumSkyBlock.BLOCK, pos);
                    oldSky[idx] = (byte) oldS;
                    oldBlock[idx] = (byte) oldB;

                    int skySeed = world.canSeeSky(pos) ? 15 : 0;
                    int blockSeed = state.getLightValue(world, pos);
                    if (blockSeed < 0) blockSeed = 0;
                    else if (blockSeed > 15) blockSeed = 15;
                    sky[idx] = (byte) skySeed;
                    block[idx] = (byte) blockSeed;
                }
            }
        }

        // Seed from valid light just outside the volume so light from other sources flows back in
        // after the rebuild.
        for (int xi = 0; xi < nx; xi++) {
            int wx = x0 + xi;
            boolean edgeX = xi == 0 || xi == nx - 1;
            for (int zi = 0; zi < nz; zi++) {
                int wz = z0 + zi;
                boolean edgeZ = zi == 0 || zi == nz - 1;
                if (!edgeX && !edgeZ) continue;
                int base = xi * xStride + zi * zStride;
                for (int yi = 0; yi < ny; yi++) {
                    int wy = y0 + yi;
                    int idx = base + yi * yStride;
                    int op = opacity[idx] & 0xFF;
                    if (xi == 0) seedBoundary(world, pos.setPos(wx - 1, wy, wz), sky, block, idx, op);
                    if (xi == nx - 1) seedBoundary(world, pos.setPos(wx + 1, wy, wz), sky, block, idx, op);
                    if (zi == 0) seedBoundary(world, pos.setPos(wx, wy, wz - 1), sky, block, idx, op);
                    if (zi == nz - 1) seedBoundary(world, pos.setPos(wx, wy, wz + 1), sky, block, idx, op);
                    if (yi == 0 && y0 > 0) seedBoundary(world, pos.setPos(wx, wy - 1, wz), sky, block, idx, op);
                    if (yi == ny - 1 && y1 < 255) {
                        seedBoundary(world, pos.setPos(wx, wy + 1, wz), sky, block, idx, op);
                    }
                }
            }
        }

        propagate(sky, opacity, nx, ny, nz, xStride, zStride);
        propagate(block, opacity, nx, ny, nz, xStride, zStride);

        // Write only changed cells and queue one render refresh per changed 16x16x16 section.
        Set<ChunkPos> dirtyChunks = new HashSet<>();
        Set<Long> notifiedSections = new HashSet<>();
        for (int xi = 0; xi < nx; xi++) {
            int wx = x0 + xi;
            for (int zi = 0; zi < nz; zi++) {
                int wz = z0 + zi;
                Chunk chunk = columnChunks[xi * nz + zi];
                int base = xi * xStride + zi * zStride;
                for (int yi = 0; yi < ny; yi++) {
                    int idx = base + yi * yStride;
                    int newS = sky[idx] & 0xFF;
                    int newB = block[idx] & 0xFF;
                    int os = oldSky[idx] & 0xFF;
                    int ob = oldBlock[idx] & 0xFF;
                    if (newS == os && newB == ob) continue;
                    int wy = y0 + yi;
                    pos.setPos(wx, wy, wz);
                    if (newS != os) chunk.setLightFor(EnumSkyBlock.SKY, pos, newS);
                    if (newB != ob) chunk.setLightFor(EnumSkyBlock.BLOCK, pos, newB);
                    dirtyChunks.add(chunk.getPos());
                    long sectionKey = (((long) (wx >> 4) & 0x3FFFFFFL) << 38)
                            | (((long) (wz >> 4) & 0x3FFFFFFL) << 12)
                            | (wy >> 4);
                    if (notifiedSections.add(sectionKey)) {
                        world.notifyLightSet(new BlockPos((wx >> 4) << 4 | 8,
                                Math.max(0, Math.min(240, (wy >> 4) << 4 | 8)),
                                (wz >> 4) << 4 | 8));
                    }
                }
            }
        }
        for (ChunkPos cp : dirtyChunks) {
            Chunk chunk = world.getChunkProvider().getLoadedChunk(cp.x, cp.z);
            if (chunk != null) chunk.markDirty();
        }
        return true;
    }

    private static boolean regionLoaded(World world, int x0, int x1, int z0, int z1) {
        int cx0 = x0 >> 4, cx1 = x1 >> 4;
        int cz0 = z0 >> 4, cz1 = z1 >> 4;
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                if (!world.isBlockLoaded(new BlockPos(cx << 4, 0, cz << 4))) return false;
            }
        }
        return true;
    }

    private static void seedBoundary(World world, BlockPos neighbor, byte[] sky, byte[] block,
                                     int idx, int opacity) {
        if (!world.isBlockLoaded(neighbor)) return;
        int s = world.getLightFor(EnumSkyBlock.SKY, neighbor) - opacity;
        if (s > (sky[idx] & 0xFF)) sky[idx] = (byte) Math.min(15, s);
        int b = world.getLightFor(EnumSkyBlock.BLOCK, neighbor) - opacity;
        if (b > (block[idx] & 0xFF)) block[idx] = (byte) Math.min(15, b);
    }

    /** Bucketed 15-level flood fill; each step drops by at least the target cell's opacity. */
    private static void propagate(byte[] light, byte[] opacity, int nx, int ny, int nz,
                                  int xStride, int zStride) {
        int n = light.length;
        int[][] buckets = new int[16][];
        int[] sizes = new int[16];
        for (int i = 0; i < n; i++) {
            int level = light[i] & 0xFF;
            if (level > 0) push(buckets, sizes, level, i);
        }
        for (int level = 15; level >= 1; level--) {
            while (sizes[level] > 0) {
                int[] bucket = buckets[level];
                int idx = bucket[--sizes[level]];
                if ((light[idx] & 0xFF) != level) continue;
                int y = idx % ny;
                int t = idx / ny;
                int z = t % nz;
                int x = t / nz;
                if (x > 0) relax(light, opacity, buckets, sizes, idx - xStride, level);
                if (x + 1 < nx) relax(light, opacity, buckets, sizes, idx + xStride, level);
                if (z > 0) relax(light, opacity, buckets, sizes, idx - zStride, level);
                if (z + 1 < nz) relax(light, opacity, buckets, sizes, idx + zStride, level);
                if (y > 0) relax(light, opacity, buckets, sizes, idx - 1, level);
                if (y + 1 < ny) relax(light, opacity, buckets, sizes, idx + 1, level);
            }
        }
    }

    private static void relax(byte[] light, byte[] opacity, int[][] buckets, int[] sizes,
                              int neighbor, int level) {
        int next = level - (opacity[neighbor] & 0xFF);
        if (next <= 0 || next <= (light[neighbor] & 0xFF)) return;
        light[neighbor] = (byte) next;
        push(buckets, sizes, next, neighbor);
    }

    private static void push(int[][] buckets, int[] sizes, int level, int value) {
        int[] bucket = buckets[level];
        int size = sizes[level];
        if (bucket == null) {
            bucket = new int[64];
            buckets[level] = bucket;
        } else if (size == bucket.length) {
            int[] grown = new int[size + (size >> 1) + 16];
            System.arraycopy(bucket, 0, grown, 0, size);
            buckets[level] = bucket = grown;
        }
        bucket[size] = value;
        sizes[level] = size + 1;
    }
}
