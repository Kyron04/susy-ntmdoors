// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.util;

import com.ntmdoors.NTMDoors;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Sound events outside DoorDecl's shared door sound cache. The keycard scanner owns its own set
 * and the Vent and armor cage one-shots live here so new registrations append after every existing
 * DoorDecl sound without moving their numeric IDs.
 */
public final class ModSounds {

    public static final SoundEvent SCANNER_BUTTON3 = create("scanner_button3");
    public static final SoundEvent SCANNER_BUTTON8 = create("scanner_button8");
    public static final SoundEvent SCANNER_BELL1 = create("scanner_bell1");
    /** Screwdriver click, played once for every interaction the tool handles. */
    public static final SoundEvent BUTTON9 = create("button9");
    /** Monitor terminal UI click. */
    public static final SoundEvent GUI_CLICK = create("gui_click");
    /** Thermite Charge countdown beeps and detonation. */
    public static final SoundEvent THERMITE_BEEP = create("thermite_beep");
    public static final SoundEvent THERMITE_EXPLOSION = create("thermite_explosion");

    /** Emancipation Grill field start, loop, shutdown and contact disintegration. */
    public static final SoundEvent EMANCIPATION_START = create("emancipation_start");
    public static final SoundEvent EMANCIPATION_LOOP = create("emancipation_loop");
    public static final SoundEvent EMANCIPATION_SHUTDOWN = create("emancipation_shutdown");
    public static final SoundEvent EMANCIPATION_DISINTEGRATE = create("emancipation_disintegrate");

    public static final SoundEvent SPEAKER_AIR_RAID = create("speaker_air_raid");
    public static final SoundEvent SPEAKER_FACILITY = create("speaker_facility");
    public static final SoundEvent SPEAKER_INDUSTRIAL = create("speaker_industrial");
    public static final SoundEvent SPEAKER_EAS = create("speaker_eas");
    /** Cognitive Dampener entry impact. */
    public static final SoundEvent COGNITIVE_DAMPENER_IMPACT = create("cognitive_dampener_impact");
    /** Armor cage glass slide open/close, 3 s each, built from the sliding door audio. */
    public static final SoundEvent DOOR_ARMOR_CAGE_OPEN = create("door_armor_cage_open");
    public static final SoundEvent DOOR_ARMOR_CAGE_CLOSE = create("door_armor_cage_close");
    /** Vent short pre-move lever cue, derived from the Water Door opening lever sound. */
    public static final SoundEvent DOOR_VENT = create("door_vent");
    /** Speaker sound choices, in the order shown by the screen. */
    public static final List<SoundEvent> SPEAKER_SOUNDS = Collections.unmodifiableList(Arrays.asList(
            SPEAKER_AIR_RAID, SPEAKER_FACILITY, SPEAKER_INDUSTRIAL, SPEAKER_EAS));

    /** Everything that has to be registered with Forge during sound registration. */
    public static final List<SoundEvent> ALL = Collections.unmodifiableList(Arrays.asList(
            SCANNER_BUTTON3, SCANNER_BUTTON8, SCANNER_BELL1, BUTTON9, GUI_CLICK,
            THERMITE_BEEP, THERMITE_EXPLOSION,
            EMANCIPATION_START, EMANCIPATION_LOOP, EMANCIPATION_SHUTDOWN, EMANCIPATION_DISINTEGRATE,
            SPEAKER_AIR_RAID, SPEAKER_FACILITY, SPEAKER_INDUSTRIAL, SPEAKER_EAS,
            COGNITIVE_DAMPENER_IMPACT,
            DOOR_ARMOR_CAGE_OPEN, DOOR_ARMOR_CAGE_CLOSE, DOOR_VENT));

    private ModSounds() {
    }

    private static SoundEvent create(String name) {
        ResourceLocation location = new ResourceLocation(NTMDoors.MODID, name);
        SoundEvent event = new SoundEvent(location);
        event.setRegistryName(location);
        return event;
    }
}
