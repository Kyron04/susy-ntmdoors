// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.config;

import com.ntmdoors.NTMDoors;

import net.minecraftforge.common.config.Configuration;

/**
 * Developer tuning for Ultra High Performance Concrete and its decorative panel set.
 *
 * <p>The settings live in the {@code ntmdoors-uhpc} section of
 * {@code config/NTM Doors/ntmdoors.cfg}. Changes require a game restart because block hardness,
 * resistance and harvest level are applied when the blocks are constructed.</p>
 */
public final class UHPCConfig {

    private static final String SECTION = ModConfig.UHPC_SECTION + ".";
    private static final String HARD = SECTION + "hard";
    private static final String PANEL = SECTION + "panel";

    private static final float DEFAULT_HARD_HARDNESS = 216000F;
    private static final float DEFAULT_HARD_RESISTANCE = 20F;
    private static final float DEFAULT_BREACH_RESISTANCE = 12F;
    private static final int DEFAULT_HARVEST_LEVEL = 2;
    private static final int DEFAULT_BREAK_TIME_TICKS = 3 * 60 * 60 * 20;
    private static final float DEFAULT_PANEL_HARDNESS = 1.8F;
    private static final float DEFAULT_PANEL_RESISTANCE = 9F;

    private static volatile boolean loaded;
    private static volatile float hardHardness = DEFAULT_HARD_HARDNESS;
    private static volatile float hardResistance = DEFAULT_HARD_RESISTANCE;
    private static volatile float breachResistance = DEFAULT_BREACH_RESISTANCE;
    private static volatile int harvestLevel = DEFAULT_HARVEST_LEVEL;
    private static volatile int breakTimeTicks = DEFAULT_BREAK_TIME_TICKS;
    private static volatile float panelHardness = DEFAULT_PANEL_HARDNESS;
    private static volatile float panelResistance = DEFAULT_PANEL_RESISTANCE;

    /** Ensures the shared config has been read before UHPC blocks are constructed. */
    public static synchronized void loadIfNeeded() {
        if (loaded) return;
        try {
            ModConfig.loadAllFromLoader();
        } catch (RuntimeException ignored) {
            // Loader may not be ready yet; pre-init will load the file before registration.
        }
    }

    /** Reads the {@code ntmdoors-uhpc} section from the shared combined config. */
    static synchronized void read(Configuration config) {
        if (loaded) return;
        try {
            config.setCategoryComment(HARD,
                    "Ultra High Performance Concrete block tuning. Changes require a game restart.");
            hardHardness = config.getFloat("hardness", HARD, DEFAULT_HARD_HARDNESS, 0F, 10000000F,
                    "Block hardness reported to Forge and other mods. The actual player mining time "
                            + "is controlled by breakTimeTicks.");
            hardResistance = config.getFloat("resistance", HARD, DEFAULT_HARD_RESISTANCE, 0F,
                    10000000F, "Base explosion resistance. Non-nuclear and non-antimatter "
                            + "explosions are fully resisted regardless of this value.");
            breachResistance = config.getFloat("breachResistance", HARD, DEFAULT_BREACH_RESISTANCE,
                    0F, 10000000F, "Resistance offered to allowed ICBM nuclear and antimatter blasts. "
                            + "Lower values let those blasts breach more blocks.");
            harvestLevel = config.getInt("harvestLevel", HARD, DEFAULT_HARVEST_LEVEL, 0, 10,
                    "Pickaxe harvest level required to harvest the block.");
            breakTimeTicks = config.getInt("breakTimeTicks", HARD, DEFAULT_BREAK_TIME_TICKS, 1,
                    20000000, "Ticks of continuous mining needed to break the block with any tool. "
                            + "216000 = 3 real hours at 20 ticks per second.");

            config.setCategoryComment(PANEL,
                    "Decorative UHPC Panel tuning. Changes require a game restart.");
            panelHardness = config.getFloat("hardness", PANEL, DEFAULT_PANEL_HARDNESS, 0F,
                    10000000F, "Decorative UHPC Panel block hardness. Default 1.8 matches vanilla "
                            + "concrete.");
            panelResistance = config.getFloat("resistance", PANEL, DEFAULT_PANEL_RESISTANCE, 0F,
                    10000000F, "Decorative UHPC Panel explosion resistance. Default 9 is still soft "
                            + "enough for TNT to destroy panels; set to 3 to match vanilla concrete "
                            + "exactly.");
        } catch (RuntimeException ex) {
            NTMDoors.LOGGER.error("Could not read UHPC config; using defaults", ex);
            resetToDefaults();
        } finally {
            loaded = true;
        }
    }

    private static void resetToDefaults() {
        hardHardness = DEFAULT_HARD_HARDNESS;
        hardResistance = DEFAULT_HARD_RESISTANCE;
        breachResistance = DEFAULT_BREACH_RESISTANCE;
        harvestLevel = DEFAULT_HARVEST_LEVEL;
        breakTimeTicks = DEFAULT_BREAK_TIME_TICKS;
        panelHardness = DEFAULT_PANEL_HARDNESS;
        panelResistance = DEFAULT_PANEL_RESISTANCE;
    }

    public static float hardness() {
        return hardHardness;
    }

    public static float resistance() {
        return hardResistance;
    }

    public static float breachResistance() {
        return breachResistance;
    }

    public static int harvestLevel() {
        return harvestLevel;
    }

    /** Per-tick mining damage for the configured three-hour-style break duration. */
    public static float breakDamagePerTick() {
        return 1F / Math.max(1, breakTimeTicks);
    }

    public static float panelHardness() {
        return panelHardness;
    }

    public static float panelResistance() {
        return panelResistance;
    }

    private UHPCConfig() {
    }
}
