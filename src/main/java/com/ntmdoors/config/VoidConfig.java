// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.config;

import com.ntmdoors.NTMDoors;

import net.minecraftforge.common.config.Configuration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;

/**
 * Pack-author switches for what the void shows.
 *
 * <p>The settings live in the {@code ntmdoors-void} category of
 * {@code config/NTM Doors/ntmdoors.cfg}. The InGameInfoXML text HUD is configured in
 * {@code config/InGameInfo.xml}. Its void conditions read derived toggle files from
 * {@code config/ntmdoors/}; those files are written from this config on startup, so pack authors
 * only edit the combined config. The mod-side overlays (F3, JourneyMap) are read directly.
 * Changes require a game restart.</p>
 */
public final class VoidConfig {

    private static final String CATEGORY = ModConfig.VOID_SECTION + ".hud";

    private static boolean loaded;
    private static boolean hideCoordinates = true;
    private static boolean hideMinimap = true;
    private static boolean hideWaypoints = true;
    private static boolean blockMapScreens = true;
    private static boolean hideDate = true;
    private static boolean hideLight = true;
    private static boolean hideExperience = true;
    private static boolean hideOreInfo = true;
    private static boolean hideWeather = true;

    /** Reads the {@code ntmdoors-void} section from the shared combined config. */
    static synchronized void read(Configuration config, File configDirectory) {
        if (loaded) return;

        try {
            config.setCategoryComment(CATEGORY,
                    "Void display switches. HUD text toggles are written to config/ntmdoors/ "
                            + "and read by config/InGameInfo.xml; edit this file rather than "
                            + "those derived files. Changes require a game restart.");

            hideCoordinates = config.getBoolean("HideCoordinates", CATEGORY, true,
                    "Mask the F3 location lines with Unknown while inside the void.");
            hideMinimap = config.getBoolean("HideMinimap", CATEGORY, true,
                    "Hide the JourneyMap minimap while inside the void.");
            hideWaypoints = config.getBoolean("HideWaypoints", CATEGORY, true,
                    "Suppress JourneyMap waypoints for the void dimension.");
            blockMapScreens = config.getBoolean("BlockMapScreens", CATEGORY, true,
                    "Refuse JourneyMap fullscreen, options and waypoint screens while inside "
                            + "the void.");
            hideDate = config.getBoolean("HideDate", CATEGORY, true,
                    "Hide the Serene Seasons date/time line in the void.");
            hideLight = config.getBoolean("HideLight", CATEGORY, true,
                    "Hide the light-level line in the void.");
            hideExperience = config.getBoolean("HideExperience", CATEGORY, true,
                    "Hide the experience line in the void.");
            hideOreInfo = config.getBoolean("HideOreInfo", CATEGORY, true,
                    "Hide the ore-chunk and chunk-centre lines in the void.");
            hideWeather = config.getBoolean("HideWeather", CATEGORY, true,
                    "Replace the weather line with ??????? in the void.");

            writeHudToggles(configDirectory);
        } catch (Throwable t) {
            NTMDoors.LOGGER.warn("Could not read Void config", t);
        } finally {
            loaded = true;
        }
    }

    private static void writeHudToggles(File configDirectory) {
        if (configDirectory == null) return;
        File directory = new File(configDirectory, "ntmdoors");
        if (!directory.exists() && !directory.mkdirs() && !directory.exists()) {
            NTMDoors.LOGGER.warn("Could not create {}", directory);
            return;
        }
        writeToggle(directory, "void-show-date.txt", !hideDate);
        writeToggle(directory, "void-show-light.txt", !hideLight);
        writeToggle(directory, "void-show-experience.txt", !hideExperience);
        writeToggle(directory, "void-show-ore.txt", !hideOreInfo);
        writeToggle(directory, "void-hide-weather.txt", hideWeather);
    }

    private static void writeToggle(File directory, String name, boolean value) {
        try {
            Files.write(new File(directory, name).toPath(),
                    Collections.singletonList(Boolean.toString(value)), StandardCharsets.UTF_8);
        } catch (IOException e) {
            NTMDoors.LOGGER.warn("Could not write " + name, e);
        }
    }

    public static boolean hideCoordinates() {
        return hideCoordinates;
    }

    public static boolean hideMinimap() {
        return hideMinimap;
    }

    public static boolean hideWaypoints() {
        return hideWaypoints;
    }

    public static boolean blockMapScreens() {
        return blockMapScreens;
    }
}
