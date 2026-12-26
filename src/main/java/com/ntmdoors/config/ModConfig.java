// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.config;

import com.ntmdoors.NTMDoors;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Resolves the mod's single combined configuration file, {@code config/NTM Doors/ntmdoors.cfg}.
 *
 * <p>The four former root-level files are preserved as top-level categories named after the old
 * files: {@code ntmdoors}, {@code ntmdoors-recipes}, {@code ntmdoors-void} and
 * {@code ntmdoors-energy}; developer tuning for Ultra High Performance Concrete lives in
 * {@code ntmdoors-uhpc}, and client safety sign rendering lives in {@code ntmdoors-signs}. On
 * first launch after the change, any legacy files still present are migrated into the combined
 * file and removed; existing values are kept intact.</p>
 */
public final class ModConfig {

    public static final String FOLDER_NAME = "NTM Doors";
    public static final String FILE_NAME = NTMDoors.MODID + ".cfg";

    public static final String SHROUD_SECTION = NTMDoors.MODID;
    public static final String RECIPES_SECTION = NTMDoors.MODID + "-recipes";
    public static final String VOID_SECTION = NTMDoors.MODID + "-void";
    public static final String ENERGY_SECTION = NTMDoors.MODID + "-energy";
    public static final String UHPC_SECTION = NTMDoors.MODID + "-uhpc";
    public static final String SIGNS_SECTION = NTMDoors.MODID + "-signs";

    private static final String[] LEGACY_FILES = {
            NTMDoors.MODID + ".cfg",
            NTMDoors.MODID + "-recipes.cfg",
            NTMDoors.MODID + "-void.cfg",
            NTMDoors.MODID + "-energy.cfg"
    };
    private static final String[] LEGACY_SECTIONS = {
            SHROUD_SECTION,
            RECIPES_SECTION,
            VOID_SECTION,
            ENERGY_SECTION
    };

    private static boolean loadedAll;

    /** Loads every config group through one Configuration instance, then saves once. */
    public static synchronized void loadAll(@Nullable File configDirectory) {
        if (loadedAll) return;
        if (configDirectory == null) {
            throw new IllegalArgumentException("config directory is null");
        }
        File master = resolve(configDirectory);
        Configuration config = new Configuration(master);
        try {
            config.load();
            SecurityShroudConfig.read(config);
            RecipeConfig.read(config);
            VoidConfig.read(config, configDirectory);
            EnergyConfig.read(config, master);
            UHPCConfig.read(config);
            SignConfig.read(config);
            if (config.hasChanged()) config.save();
        } catch (RuntimeException ex) {
            NTMDoors.LOGGER.error("Could not read combined NTM Doors config; using defaults", ex);
            loadedAll = true;
            return;
        }
        loadedAll = true;
    }

    /** Loads the combined config from Forge's active config directory. */
    public static void loadAllFromLoader() {
        File directory = Loader.instance().getConfigDir();
        if (directory == null) throw new IllegalStateException("Forge config directory is unavailable");
        loadAll(directory);
    }

    /** Returns the combined config file, creating the folder and migrating legacy files if needed. */
    public static synchronized File resolve(@Nullable File configDirectory) {
        if (configDirectory == null) {
            throw new IllegalArgumentException("config directory is null");
        }
        File folder = new File(configDirectory, FOLDER_NAME);
        File master = new File(folder, FILE_NAME);
        if (!folder.exists() && !folder.mkdirs() && !folder.exists()) {
            throw new IllegalStateException("Could not create config folder " + folder);
        }
        if (!master.exists()) {
            migrateLegacy(configDirectory, folder, master);
        }
        return master;
    }

    private static void migrateLegacy(File configDirectory, File folder, File master) {
        StringBuilder combined = new StringBuilder("# NTM Doors combined configuration file\n");
        List<File> migrated = new ArrayList<>();
        for (int i = 0; i < LEGACY_FILES.length; i++) {
            File legacy = new File(configDirectory, LEGACY_FILES[i]);
            if (!legacy.isFile()) continue;
            try {
                String content = new String(Files.readAllBytes(legacy.toPath()), StandardCharsets.UTF_8);
                if (content.startsWith("\uFEFF")) content = content.substring(1);
                String wrapped = wrapSection(content, LEGACY_SECTIONS[i]);
                if (!validates(folder, wrapped)) {
                    NTMDoors.LOGGER.warn("Could not migrate legacy config {}; leaving it in place",
                            legacy.getName());
                    continue;
                }
                combined.append('\n').append(wrapped);
                migrated.add(legacy);
            } catch (IOException | RuntimeException ex) {
                NTMDoors.LOGGER.warn("Could not migrate legacy config {}; leaving it in place",
                        legacy.getName(), ex);
            }
        }
        if (migrated.isEmpty()) return;

        File temp = new File(folder, FILE_NAME + ".migration.tmp");
        try {
            Files.write(temp.toPath(), combined.toString().getBytes(StandardCharsets.UTF_8));
            if (!validates(folder, temp)) {
                Files.deleteIfExists(temp.toPath());
                NTMDoors.LOGGER.warn("Combined config migration did not validate; legacy files kept");
                return;
            }
            try {
                Files.move(temp.toPath(), master.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ex) {
                Files.copy(temp.toPath(), master.toPath(), StandardCopyOption.REPLACE_EXISTING);
                Files.deleteIfExists(temp.toPath());
            }
        } catch (IOException | RuntimeException ex) {
            NTMDoors.LOGGER.warn("Could not write migrated config {}", master, ex);
            try {
                Files.deleteIfExists(temp.toPath());
            } catch (IOException ignored) {
                // Best-effort cleanup of the temporary migration file.
            }
            return;
        }

        for (File legacy : migrated) {
            try {
                Files.deleteIfExists(legacy.toPath());
            } catch (IOException ex) {
                NTMDoors.LOGGER.warn("Migrated {} but could not remove the legacy file",
                        legacy.getName(), ex);
            }
        }
        NTMDoors.LOGGER.info("Migrated {} legacy NTM Doors config file(s) into {}",
                migrated.size(), master);
    }

    private static String wrapSection(String content, String section) {
        StringBuilder out = new StringBuilder();
        out.append(section).append(" {\n");
        String[] lines = content.split("\\r?\\n", -1);
        for (String line : lines) {
            if ("# Configuration file".equals(line.trim())) continue;
            out.append("    ").append(line).append('\n');
        }
        out.append("}\n");
        return out.toString();
    }

    private static boolean validates(File folder, String text) {
        File probe = new File(folder, ".config-migration-check.tmp");
        try {
            Files.write(probe.toPath(), text.getBytes(StandardCharsets.UTF_8));
            return validates(folder, probe);
        } catch (IOException | RuntimeException ex) {
            return false;
        } finally {
            try {
                Files.deleteIfExists(probe.toPath());
            } catch (IOException ignored) {
                // Best-effort cleanup of the validation probe.
            }
        }
    }

    private static boolean validates(File folder, File file) {
        try {
            Configuration config = new Configuration(file);
            config.load();
            return true;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private ModConfig() {
    }
}
