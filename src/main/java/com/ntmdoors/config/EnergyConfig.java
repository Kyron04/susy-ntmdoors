// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.config;

import com.ntmdoors.NTMDoors;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import javax.annotation.Nullable;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gameplay tuning for the Energy Gate, its wireless links, and the powered devices.
 *
 * <p>Energy is disabled by default so packs without GregTech keep the original redstone-only
 * device and armor behaviour. Values live in the {@code ntmdoors-energy} category of
 * {@code config/NTM Doors/ntmdoors.cfg}; they are read during pre-init and can be reloaded while
 * the game is running by editing that file. A changed file is picked up within about a second,
 * and {@link #reload()} can also be called directly.</p>
 *
 * <p>Device buffer and usage values have a master setting under {@code devices} and per-device
 * overrides. An override of {@code -1} inherits the master value.</p>
 */
public final class EnergyConfig {

    private static final String SECTION = ModConfig.ENERGY_SECTION + ".";
    private static final String ENERGY = SECTION + "energy";
    private static final String GATE = SECTION + "gate";
    private static final String DEVICES = SECTION + "devices";
    private static final String GRILL = SECTION + "device.grill";
    private static final String COMPACT_DAMPENER = SECTION + "device.compact_cognitive_dampener";
    private static final String ARMOR_CAGE = SECTION + "device.armor_cage";
    private static final String SHROUD_HELMET = SECTION + "device.shroud_helmet";
    private static final String SHROUD_CHESTPLATE = SECTION + "device.shroud_chestplate";
    private static final String SHROUD_LEGGINGS = SECTION + "device.shroud_leggings";
    private static final String SHROUD_BOOTS = SECTION + "device.shroud_boots";

    private static final String BUFFER = "buffer";
    private static final String USAGE = "usagePerTick";
    private static final int INHERIT = -1;

    private static final int DEFAULT_GATE_BUFFER = 32000;
    private static final int DEFAULT_GATE_INPUT = 32;
    private static final int DEFAULT_GATE_TRANSFER = 32;
    private static final int DEFAULT_LINK_RANGE = 64;
    private static final int DEFAULT_LINK_LIMIT = 16;
    private static final int DEFAULT_DEVICE_BUFFER = 8000;
    private static final int DEFAULT_DEVICE_USAGE = 8;
    private static final int DEFAULT_CAGE_USAGE = 16;
    private static final int DEFAULT_SHROUD_BUFFER = 2000;
    private static final int DEFAULT_SHROUD_USAGE = 1;

    private static final int MAX_ENERGY = 100000000;
    private static final int MAX_USAGE = 1000000;
    private static final int MAX_LINK_RANGE = 1024;
    private static final int MAX_LINK_LIMIT = 256;

    @Nullable
    private static File file;
    private static boolean loaded;
    private static long observedModified = Long.MIN_VALUE;
    private static long observedLength = -1L;

    private static volatile boolean enabled;
    private static volatile boolean showArmorHud = true;
    private static volatile boolean acceptThirdPartyArmors = true;
    private static volatile int gateBuffer = DEFAULT_GATE_BUFFER;
    private static volatile int gateInputPerTick = DEFAULT_GATE_INPUT;
    private static volatile int gateTransferPerTick = DEFAULT_GATE_TRANSFER;
    private static volatile int linkRange = DEFAULT_LINK_RANGE;
    private static volatile int linkLimit = DEFAULT_LINK_LIMIT;
    private static volatile int deviceBuffer = DEFAULT_DEVICE_BUFFER;
    private static volatile int deviceUsage = DEFAULT_DEVICE_USAGE;

    private static volatile int grillBufferOverride = INHERIT;
    private static volatile int grillUsageOverride = INHERIT;
    private static volatile int compactBufferOverride = INHERIT;
    private static volatile int compactUsageOverride = INHERIT;
    private static volatile int cageBufferOverride = INHERIT;
    private static volatile int cageUsageOverride = DEFAULT_CAGE_USAGE;
    private static volatile int helmetBufferOverride = DEFAULT_SHROUD_BUFFER;
    private static volatile int helmetUsageOverride = DEFAULT_SHROUD_USAGE;
    private static volatile int chestplateBufferOverride = DEFAULT_SHROUD_BUFFER;
    private static volatile int chestplateUsageOverride = DEFAULT_SHROUD_USAGE;
    private static volatile int leggingsBufferOverride = DEFAULT_SHROUD_BUFFER;
    private static volatile int leggingsUsageOverride = DEFAULT_SHROUD_USAGE;
    private static volatile int bootsBufferOverride = DEFAULT_SHROUD_BUFFER;
    private static volatile int bootsUsageOverride = DEFAULT_SHROUD_USAGE;

    /** Property keys seen in the last successful load, used to reject partial config rewrites. */
    private static final Map<String, Property.Type> knownProperties = new LinkedHashMap<>();

    /** Initial load through the shared combined config. Unreadable values leave defaults active. */
    static synchronized void read(Configuration config, File masterFile) {
        if (loaded) return;
        file = masterFile;
        Snapshot snapshot = new Snapshot();
        try {
            read(config, snapshot);
        } catch (RuntimeException ex) {
            NTMDoors.LOGGER.error("Could not read Energy config; using defaults", ex);
            snapshot = new Snapshot();
        }
        apply(snapshot);
        observedModified = masterFile.lastModified();
        observedLength = masterFile.length();
        loaded = true;
    }

    /** Re-reads the config file immediately. On failure the previous values stay active. */
    public static synchronized void reload() {
        if (file == null) return;
        reloadInternal();
    }

    /**
     * Server/client tick hook: reloads once the file's timestamp or size changes. A failed read
     * is logged and retried after the next file change instead of spamming the log every tick.
     */
    public static synchronized void reloadIfChanged() {
        if (file == null) return;
        long modified = file.lastModified();
        long length = file.length();
        if (modified == observedModified && length == observedLength) return;
        reloadInternal();
    }

    private static void reloadInternal() {
        if (file == null) return;
        Snapshot snapshot = new Snapshot();
        try {
            Configuration config = new Configuration(file);
            config.load();
            if (!knownProperties.isEmpty() && !hasAllKnownProperties(config)) {
                throw new IllegalArgumentException(
                        "Energy config is incomplete or contains invalid property values");
            }
            read(config, snapshot);
        } catch (RuntimeException ex) {
            NTMDoors.LOGGER.error("Could not read Energy config; keeping the previous values", ex);
            observedModified = file.lastModified();
            observedLength = file.length();
            return;
        }
        observedModified = file.lastModified();
        observedLength = file.length();
        apply(snapshot);
    }

    private static void read(Configuration config, Snapshot out) {
        config.setCategoryComment(ENERGY,
                "Master switch for all NTM Doors energy mechanics. When false, the Energy Gate and "
                        + "Energy Relay Key are inert, Energy Monocles show nothing, device buffers "
                        + "are ignored, and existing Security Shroud and device behavior is unchanged.");

        out.enabled = getBoolean(config, ENERGY, "enabled", false,
                "Enable the Energy Gate, wireless energy links and powered devices. Default false "
                        + "so packs without GregTech are unaffected.");
        out.showArmorHud = getBoolean(config, ENERGY, "ShowArmorHud", true,
                "Show the worn Security Shroud armor energy bars and amounts on the HUD while "
                        + "energy is enabled.");
        out.acceptThirdPartyArmors = getBoolean(config, ENERGY, "AcceptThirdPartyArmors", true,
                "Allow Armor Cages and Wall Mounts to charge non-Shroud armor that exposes a "
                        + "Forge Energy or GregTech CEu electric-item capability. Set false to "
                        + "charge only configured Security Shroud pieces.");

        config.setCategoryComment(GATE,
                "Energy Gate buffer and transfer limits, in EU. FE and RF are converted at 4 FE/RF "
                        + "per 1 EU. The gate accepts EU, FE and RF on every face and never outputs "
                        + "energy by cables or pipes; it only sends energy wirelessly to linked devices.");
        out.gateBuffer = getInt(config, GATE, BUFFER, DEFAULT_GATE_BUFFER, 1, MAX_ENERGY,
                "Internal Energy Gate buffer in EU. 32 EU/t is GT LV scale.");
        out.gateInputPerTick = getInt(config, GATE, "inputPerTick", DEFAULT_GATE_INPUT, 1, MAX_USAGE,
                "Maximum EU accepted per tick from GT cables and FE/RF sources. 32 EU/t = LV.");
        out.gateTransferPerTick = getInt(config, GATE, "transferPerTick", DEFAULT_GATE_TRANSFER, 1,
                MAX_USAGE, "Maximum EU sent wirelessly per tick across all linked devices. 32 EU/t = LV.");
        out.linkRange = getInt(config, GATE, "linkRange", DEFAULT_LINK_RANGE, 1, MAX_LINK_RANGE,
                "Maximum distance in blocks between an Energy Gate and a linked device. Enforced "
                        + "when linking and on every wireless transfer.");
        out.linkLimit = getInt(config, GATE, "linkLimit", DEFAULT_LINK_LIMIT, 1, MAX_LINK_LIMIT,
                "Maximum number of devices one Energy Gate may link. Linking a further device is "
                        + "rejected; the default is 16.");

        config.setCategoryComment(DEVICES,
                "Master energy buffer and usage values for powered devices. Per-device categories "
                        + "override these; keep an override at -1 to inherit the master value.");
        out.deviceBuffer = getInt(config, DEVICES, BUFFER, DEFAULT_DEVICE_BUFFER, 1, MAX_ENERGY,
                "Default internal energy buffer in EU for each powered device.");
        out.deviceUsage = getInt(config, DEVICES, USAGE, DEFAULT_DEVICE_USAGE, 1, MAX_USAGE,
                "Default energy use in EU per tick for each powered device.");

        out.grillBuffer = getOverride(config, GRILL, BUFFER, INHERIT,
                "Emancipation Grill buffer override; -1 inherits devices.buffer.");
        out.grillUsage = getOverride(config, GRILL, USAGE, INHERIT,
                "Emancipation Grill use while its field is active; -1 inherits devices.usagePerTick.");
        out.compactBuffer = getOverride(config, COMPACT_DAMPENER, BUFFER, INHERIT,
                "Compact Cognitive Dampener buffer override; -1 inherits devices.buffer.");
        out.compactUsage = getOverride(config, COMPACT_DAMPENER, USAGE, INHERIT,
                "Compact Cognitive Dampener use while a player is in its area; -1 inherits "
                        + "devices.usagePerTick.");
        out.cageBuffer = getOverride(config, ARMOR_CAGE, BUFFER, INHERIT,
                "Armor Cage buffer override; -1 inherits devices.buffer.");
        out.cageUsage = getOverride(config, ARMOR_CAGE, USAGE, DEFAULT_CAGE_USAGE,
                "Armor Cage armor-charging rate in EU per tick; -1 inherits devices.usagePerTick.");
        out.helmetBuffer = getOverride(config, SHROUD_HELMET, BUFFER, DEFAULT_SHROUD_BUFFER,
                "Security Shroud helmet buffer override; -1 inherits devices.buffer.");
        out.helmetUsage = getOverride(config, SHROUD_HELMET, USAGE, DEFAULT_SHROUD_USAGE,
                "Helmet drain while hiding name tags (and Unity drain); -1 inherits devices.usagePerTick.");
        out.chestplateBuffer = getOverride(config, SHROUD_CHESTPLATE, BUFFER, DEFAULT_SHROUD_BUFFER,
                "Security Shroud chestplate buffer override; -1 inherits devices.buffer.");
        out.chestplateUsage = getOverride(config, SHROUD_CHESTPLATE, USAGE, DEFAULT_SHROUD_USAGE,
                "Chestplate drain while Unity is active (it does not drain for its own effect); "
                        + "-1 inherits devices.usagePerTick.");
        out.leggingsBuffer = getOverride(config, SHROUD_LEGGINGS, BUFFER, DEFAULT_SHROUD_BUFFER,
                "Security Shroud leggings buffer override; -1 inherits devices.buffer.");
        out.leggingsUsage = getOverride(config, SHROUD_LEGGINGS, USAGE, DEFAULT_SHROUD_USAGE,
                "Leggings drain while granting speed (and Unity drain); -1 inherits devices.usagePerTick.");
        out.bootsBuffer = getOverride(config, SHROUD_BOOTS, BUFFER, DEFAULT_SHROUD_BUFFER,
                "Security Shroud boots buffer override; -1 inherits devices.buffer.");
        out.bootsUsage = getOverride(config, SHROUD_BOOTS, USAGE, DEFAULT_SHROUD_USAGE,
                "Boots drain when they save the wearer from a lethal fall (and Unity drain); -1 "
                        + "inherits devices.usagePerTick.");
    }

    private static boolean getBoolean(Configuration config, String category, String key,
                                      boolean defaultValue, String comment) {
        boolean value = config.getBoolean(key, category, defaultValue, comment);
        knownProperties.put(category + "\u0000" + key, Property.Type.BOOLEAN);
        return value;
    }

    private static int getInt(Configuration config, String category, String key, int defaultValue,
                              int min, int max, String comment) {
        // Configuration.get takes category first, then key (unlike getInt/getBoolean).
        Property property = config.get(category, key, defaultValue, comment, min, max);
        knownProperties.put(category + "\u0000" + key, Property.Type.INTEGER);
        return property.getInt(defaultValue);
    }

    private static int getOverride(Configuration config, String category, String key,
                                   int defaultValue, String comment) {
        Property property = config.get(category, key, defaultValue, comment, INHERIT, MAX_ENERGY);
        knownProperties.put(category + "\u0000" + key, Property.Type.INTEGER);
        return property.getInt(defaultValue);
    }

    /** Rejects truncated/partial rewrites and invalid raw values before any field is updated. */
    private static boolean hasAllKnownProperties(Configuration config) {
        for (Map.Entry<String, Property.Type> entry : knownProperties.entrySet()) {
            String qualified = entry.getKey();
            int split = qualified.indexOf('\u0000');
            if (split < 0) return false;
            String category = qualified.substring(0, split);
            String key = qualified.substring(split + 1);
            if (!config.hasCategory(category) || !config.hasKey(category, key)) return false;
            Property property = config.getCategory(category).get(key);
            if (property == null) return false;
            if (entry.getValue() == Property.Type.INTEGER && !property.isIntValue()) return false;
            if (entry.getValue() == Property.Type.BOOLEAN && !property.isBooleanValue()) return false;
        }
        return true;
    }

    private static void apply(Snapshot out) {
        enabled = out.enabled;
        showArmorHud = out.showArmorHud;
        acceptThirdPartyArmors = out.acceptThirdPartyArmors;
        gateBuffer = clamp(out.gateBuffer, 1, MAX_ENERGY);
        gateInputPerTick = clamp(out.gateInputPerTick, 1, MAX_USAGE);
        gateTransferPerTick = clamp(out.gateTransferPerTick, 1, MAX_USAGE);
        linkRange = clamp(out.linkRange, 1, MAX_LINK_RANGE);
        linkLimit = clamp(out.linkLimit, 1, MAX_LINK_LIMIT);
        deviceBuffer = clamp(out.deviceBuffer, 1, MAX_ENERGY);
        deviceUsage = clamp(out.deviceUsage, 1, MAX_USAGE);
        grillBufferOverride = clampOverride(out.grillBuffer);
        grillUsageOverride = clampUsageOverride(out.grillUsage);
        compactBufferOverride = clampOverride(out.compactBuffer);
        compactUsageOverride = clampUsageOverride(out.compactUsage);
        cageBufferOverride = clampOverride(out.cageBuffer);
        cageUsageOverride = clampUsageOverride(out.cageUsage);
        helmetBufferOverride = clampOverride(out.helmetBuffer);
        helmetUsageOverride = clampUsageOverride(out.helmetUsage);
        chestplateBufferOverride = clampOverride(out.chestplateBuffer);
        chestplateUsageOverride = clampUsageOverride(out.chestplateUsage);
        leggingsBufferOverride = clampOverride(out.leggingsBuffer);
        leggingsUsageOverride = clampUsageOverride(out.leggingsUsage);
        bootsBufferOverride = clampOverride(out.bootsBuffer);
        bootsUsageOverride = clampUsageOverride(out.bootsUsage);
    }

    private static int resolve(int override, int master) {
        return override == INHERIT ? master : override;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int clampOverride(int value) {
        return value == INHERIT ? INHERIT : clamp(value, 1, MAX_ENERGY);
    }

    private static int clampUsageOverride(int value) {
        return value == INHERIT ? INHERIT : clamp(value, 1, MAX_USAGE);
    }

    public static boolean enabled() {
        return enabled;
    }

    public static boolean showArmorHud() {
        return showArmorHud;
    }

    public static boolean acceptThirdPartyArmors() {
        return acceptThirdPartyArmors;
    }

    public static int gateBuffer() {
        return gateBuffer;
    }

    public static int gateInputPerTick() {
        return gateInputPerTick;
    }

    public static int gateTransferPerTick() {
        return gateTransferPerTick;
    }

    public static int linkRange() {
        return linkRange;
    }

    public static int linkLimit() {
        return linkLimit;
    }

    public static int deviceBuffer() {
        return deviceBuffer;
    }

    public static int deviceUsage() {
        return deviceUsage;
    }

    public static int grillBuffer() {
        return resolve(grillBufferOverride, deviceBuffer);
    }

    public static int grillUsage() {
        return resolve(grillUsageOverride, deviceUsage);
    }

    public static int compactDampenerBuffer() {
        return resolve(compactBufferOverride, deviceBuffer);
    }

    public static int compactDampenerUsage() {
        return resolve(compactUsageOverride, deviceUsage);
    }

    public static int armorCageBuffer() {
        return resolve(cageBufferOverride, deviceBuffer);
    }

    public static int armorCageUsage() {
        return resolve(cageUsageOverride, deviceUsage);
    }

    public static int shroudHelmetBuffer() {
        return resolve(helmetBufferOverride, deviceBuffer);
    }

    public static int shroudHelmetUsage() {
        return resolve(helmetUsageOverride, deviceUsage);
    }

    public static int shroudChestplateBuffer() {
        return resolve(chestplateBufferOverride, deviceBuffer);
    }

    public static int shroudChestplateUsage() {
        return resolve(chestplateUsageOverride, deviceUsage);
    }

    public static int shroudLeggingsBuffer() {
        return resolve(leggingsBufferOverride, deviceBuffer);
    }

    public static int shroudLeggingsUsage() {
        return resolve(leggingsUsageOverride, deviceUsage);
    }

    public static int shroudBootsBuffer() {
        return resolve(bootsBufferOverride, deviceBuffer);
    }

    public static int shroudBootsUsage() {
        return resolve(bootsUsageOverride, deviceUsage);
    }

    private static final class Snapshot {
        boolean enabled;
        boolean showArmorHud;
        boolean acceptThirdPartyArmors;
        int gateBuffer;
        int gateInputPerTick;
        int gateTransferPerTick;
        int linkRange;
        int linkLimit;
        int deviceBuffer;
        int deviceUsage;
        int grillBuffer;
        int grillUsage;
        int compactBuffer;
        int compactUsage;
        int cageBuffer;
        int cageUsage;
        int helmetBuffer;
        int helmetUsage;
        int chestplateBuffer;
        int chestplateUsage;
        int leggingsBuffer;
        int leggingsUsage;
        int bootsBuffer;
        int bootsUsage;

        Snapshot() {
            enabled = false;
            showArmorHud = true;
            acceptThirdPartyArmors = true;
            gateBuffer = DEFAULT_GATE_BUFFER;
            gateInputPerTick = DEFAULT_GATE_INPUT;
            gateTransferPerTick = DEFAULT_GATE_TRANSFER;
            linkRange = DEFAULT_LINK_RANGE;
            linkLimit = DEFAULT_LINK_LIMIT;
            deviceBuffer = DEFAULT_DEVICE_BUFFER;
            deviceUsage = DEFAULT_DEVICE_USAGE;
            grillBuffer = INHERIT;
            grillUsage = INHERIT;
            compactBuffer = INHERIT;
            compactUsage = INHERIT;
            cageBuffer = INHERIT;
            cageUsage = DEFAULT_CAGE_USAGE;
            helmetBuffer = DEFAULT_SHROUD_BUFFER;
            helmetUsage = DEFAULT_SHROUD_USAGE;
            chestplateBuffer = DEFAULT_SHROUD_BUFFER;
            chestplateUsage = DEFAULT_SHROUD_USAGE;
            leggingsBuffer = DEFAULT_SHROUD_BUFFER;
            leggingsUsage = DEFAULT_SHROUD_USAGE;
            bootsBuffer = DEFAULT_SHROUD_BUFFER;
            bootsUsage = DEFAULT_SHROUD_USAGE;
        }
    }

    private EnergyConfig() {
    }
}
