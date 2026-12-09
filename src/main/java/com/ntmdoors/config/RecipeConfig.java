// SPDX-License-Identifier: LGPL-3.0-only
package com.ntmdoors.config;

import com.ntmdoors.NTMDoors;

import net.minecraftforge.common.config.Configuration;

import javax.annotation.Nullable;
import java.io.File;

/**
 * Pack-author switches for the mod's crafting recipes.
 *
 * <p>Every category defaults to enabled, so an untouched config preserves the normal recipes.
 * {@code All} is a master switch: when it is false no NTM Doors recipe is registered. The
 * category switches only apply while {@code All} is true.</p>
 *
 * <p>The file is {@code config/ntmdoors-recipes.cfg}. Values are read once during pre-init;
 * changing the file requires a game restart.</p>
 */
public final class RecipeConfig {

    public static final String FILE_NAME = NTMDoors.MODID + "-recipes.cfg";

    private static final String CATEGORY = "recipes";

    private static boolean loaded;
    private static boolean all = true;
    private static boolean doors = true;
    private static boolean doorUpgrades = true;
    private static boolean devices = true;
    private static boolean monitors = true;
    private static boolean components = true;
    private static boolean cardsAndKeys = true;
    private static boolean tools = true;
    private static boolean concrete = true;

    /** Loads {@code file}, falling back to every category enabled when it cannot be read. */
    public static synchronized void load(@Nullable File file) {
        if (loaded) return;
        if (file == null) {
            loaded = true;
            return;
        }

        try {
            Configuration config = new Configuration(file);
            config.load();

            config.setCategoryComment(CATEGORY,
                    "Pack-author recipe switches. Every key defaults to true. All is a master "
                            + "switch: when it is false no NTM Doors recipe is registered. The "
                            + "category switches only apply while All is true. Changes require a "
                            + "game restart.");

            all = config.getBoolean("All", CATEGORY, true,
                    "Master switch for every NTM Doors recipe. When false, no recipe is registered.");
            doors = config.getBoolean("Doors", CATEGORY, true,
                    "Base normal door recipes. When false, no door recipes are registered, "
                            + "including the locked and security upgrades.");
            doorUpgrades = config.getBoolean("DoorUpgrades", CATEGORY, true,
                    "Nested locked and security door recipes. When false, only the normal door "
                            + "recipes are registered. Requires Doors=true.");
            devices = config.getBoolean("Devices", CATEGORY, true,
                    "Keypads, keycard scanners, keycard programmers, safes, Redstone Gates, "
                            + "speakers and motion sensors.");
            monitors = config.getBoolean("Monitors", CATEGORY, true,
                    "Monitor desks, decorative desks and monitor-only blocks.");
            components = config.getBoolean("Components", CATEGORY, true,
                    "ID Chips, Monitor Screens, Uncased USBs, Circuit Boards, Card Readers and "
                            + "RFID Chips.");
            cardsAndKeys = config.getBoolean("CardsAndKeys", CATEGORY, true,
                    "RFID cards, operator and biometric cards, relay keys, the Keycard Holder, "
                            + "the Documents Folder, the Safe Binding Key and the Terminal Backup "
                            + "Key.");
            tools = config.getBoolean("Tools", CATEGORY, true,
                    "The Screwdriver, Thermite Charge and Redstone Monocle.");
            concrete = config.getBoolean("Concrete", CATEGORY, true,
                    "Concrete cubes, slabs and stairs.");

            if (!all || !doors || !doorUpgrades || !devices || !monitors || !components
                    || !cardsAndKeys || !tools || !concrete) {
                NTMDoors.LOGGER.info("Recipe config: All={}, Doors={}, DoorUpgrades={}, "
                                + "Devices={}, Monitors={}, Components={}, CardsAndKeys={}, "
                                + "Tools={}, Concrete={}",
                        all, doors, doorUpgrades, devices, monitors, components, cardsAndKeys,
                        tools, concrete);
            }

            config.save();
        } catch (RuntimeException ex) {
            NTMDoors.LOGGER.error("Could not read recipe config; enabling every category", ex);
            resetToDefaults();
        } finally {
            loaded = true;
        }
    }

    /** Restores every category to enabled after a failed config read. */
    private static void resetToDefaults() {
        all = true;
        doors = true;
        doorUpgrades = true;
        devices = true;
        monitors = true;
        components = true;
        cardsAndKeys = true;
        tools = true;
        concrete = true;
    }

    public static boolean areComponentRecipesEnabled() {
        return all && components;
    }

    public static boolean areCardAndKeyRecipesEnabled() {
        return all && cardsAndKeys;
    }

    public static boolean areDeviceRecipesEnabled() {
        return all && devices;
    }

    public static boolean areMonitorRecipesEnabled() {
        return all && monitors;
    }

    public static boolean areToolRecipesEnabled() {
        return all && tools;
    }

    public static boolean areDoorRecipesEnabled() {
        return all && doors;
    }

    public static boolean areDoorUpgradeRecipesEnabled() {
        return all && doors && doorUpgrades;
    }

    public static boolean areConcreteRecipesEnabled() {
        return all && concrete;
    }

    private RecipeConfig() {
    }
}
