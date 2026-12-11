// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import com.ntmdoors.NTMDoors;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DimensionType;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldProvider.WorldSleepResult;
import net.minecraft.world.biome.BiomeProviderSingle;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.client.IRenderHandler;

/**
 * The black pocket void behind Project Stasis.
 *
 * <p>It is one shared dimension; the door system allocates a private plot per player. The
 * provider supplies the empty chunk generator, disables respawns and sleeping, removes weather,
 * and hands the client the custom black-and-white-streak sky. Time itself is frozen by
 * {@link StasisWorldEvents}.</p>
 */
public final class WorldProviderStasis extends WorldProvider {

    @Override
    public void init() {
        this.biomeProvider = new BiomeProviderSingle(Biomes.VOID);
        // The void has no daylight and no sky light. Only block light from torches, lamps,
        // glowstone and similar sources is used, so players must bring their own light.
        this.hasSkyLight = false;
        this.nether = false;
        this.doesWaterVaporize = false;
    }

    @Override
    public DimensionType getDimensionType() {
        return ModDimensions.STASIS_TYPE;
    }

    @Override
    public IChunkGenerator createChunkGenerator() {
        return new ChunkGeneratorStasis(this.world);
    }

    @Override
    public boolean canRespawnHere() {
        return false;
    }

    @Override
    public boolean isSurfaceWorld() {
        return false;
    }

    @Override
    public boolean isSkyColored() {
        return false;
    }

    @Override
    public Vec3d getFogColor(float celestialAngle, float partialTicks) {
        return new Vec3d(0.0D, 0.0D, 0.0D);
    }

    @Override
    public float[] calcSunriseSunsetColors(float celestialAngle, float partialTicks) {
        return null;
    }

    @Override
    public float getStarBrightness(float partialTicks) {
        return 0.0F;
    }

    @Override
    public boolean canCoordinateBeSpawn(int x, int z) {
        return false;
    }

    @Override
    public BlockPos getSpawnCoordinate() {
        return new BlockPos(0, 64, 0);
    }

    @Override
    public int getAverageGroundLevel() {
        return 64;
    }

    @Override
    public boolean doesXZShowFog(int x, int z) {
        return false;
    }

    @Override
    public boolean canDoRainSnowIce(Chunk chunk) {
        return false;
    }

    @Override
    public boolean canDoLightning(Chunk chunk) {
        return false;
    }

    @Override
    public WorldSleepResult canSleepAt(EntityPlayer player, BlockPos pos) {
        return WorldSleepResult.DENY;
    }

    @Override
    public IRenderHandler getSkyRenderer() {
        return NTMDoors.proxy.getStasisSkyRenderer();
    }
}
