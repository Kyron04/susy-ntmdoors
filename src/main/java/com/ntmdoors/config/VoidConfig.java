// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.config;

import com.ntmdoors.NTMDoors;

import net.minecraftforge.common.config.Configuration;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;

/**
 * Pack-author switches for what the void shows.
 *
 * <p>The InGameInfoXML text HUD is configured in {@code config/InGameInfo.xml}. Its void
 * conditions read derived toggle files from {@code config/ntmdoors/}; those files are written
 * from this config on startup, so pack authors only edit this file. The mod-side overlays (F3,
 * JourneyMap) are read directly. Changes require a game restart.</p>
 */
public final class VoidConfig {

    public static final String FILE_NAME = NTMDoors.MODID + "-void.cfg";

    private static final String CATEGORY = "hud";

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

    /** Loads {@code file}, falling back to every overlay and HUD line hidden when unreadable. */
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

            if (config.hasChanged()) config.save();
            writeHudToggles(file.getParentFile());
        } catch (Throwable t) {
            NTMDoors.LOGGER.warn("Could not read " + FILE_NAME, t);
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

    public static boolean hideDate() {
        return hideDate;
    }

    public static boolean hideLight() {
        return hideLight;
    }

    public static boolean hideExperience() {
        return hideExperience;
    }

    public static boolean hideOreInfo() {
        return hideOreInfo;
    }

    public static boolean hideWeather() {
        return hideWeather;
    }
}
