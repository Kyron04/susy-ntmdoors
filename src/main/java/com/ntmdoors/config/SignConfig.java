// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.config;

import com.ntmdoors.NTMDoors;

import net.minecraftforge.common.config.Configuration;

/**
 * Client-side rendering limits for placed safety signs.
 *
 * <p>The settings live in the {@code ntmdoors-signs} section of
 * {@code config/NTM Doors/ntmdoors.cfg}. The render distance only culls drawing: the tile entity,
 * its lines and its scale stay loaded and reappear when the player moves back within range.
 * Values are read once during pre-init; changing the file requires a game restart.</p>
 */
public final class SignConfig {

    private static final String CATEGORY = ModConfig.SIGNS_SECTION + ".render";

    public static final int DEFAULT_RENDER_DISTANCE = 48;
    public static final int MAX_RENDER_DISTANCE = 512;

    private static volatile boolean loaded;
    private static volatile int renderDistance = DEFAULT_RENDER_DISTANCE;

    /** Reads the {@code ntmdoors-signs} section from the shared combined config. */
    static synchronized void read(Configuration config) {
        if (loaded) return;

        try {
            config.setCategoryComment(CATEGORY,
                    "Client-side rendering limits for placed safety signs. Changes require a game "
                            + "restart.");
            renderDistance = config.getInt("RenderDistance", CATEGORY, DEFAULT_RENDER_DISTANCE, 0,
                    MAX_RENDER_DISTANCE,
                    "Maximum distance in blocks at which placed safety signs render (plate and "
                            + "player text). Farther signs are skipped by Forge's tile-entity "
                            + "dispatcher before any drawing state or geometry work; this is a "
                            + "render cutoff only, not a data unload, so their lines and scale "
                            + "stay stored and reappear when you move back within range. Set to 0 "
                            + "to render at any distance (the old behaviour). Default 48.");
        } catch (RuntimeException ex) {
            NTMDoors.LOGGER.error("Could not read safety sign config; using defaults", ex);
            renderDistance = DEFAULT_RENDER_DISTANCE;
        } finally {
            loaded = true;
        }
    }

    /** Configured safety sign render distance in blocks, or 0 for unlimited. */
    public static int renderDistance() {
        return renderDistance;
    }

    /**
     * Squared block distance passed to Forge's per-tile-entity render cull, or
     * {@link Double#MAX_VALUE} when the config requests unlimited distance.
     */
    public static double renderDistanceSquared() {
        int distance = renderDistance;
        if (distance <= 0) return Double.MAX_VALUE;
        double clamped = Math.min(distance, MAX_RENDER_DISTANCE);
        return clamped * clamped;
    }

    private SignConfig() {
    }
}
