// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.door;

import com.ntmdoors.util.ModSounds;

import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * All door types. Adding a door = adding one more entry here (plus a lang line and assets).
 * Every entry is exposed as several blocks by ModContent: the normal door, a {@code <name>_locked}
 * twin that refuses hand clicks, and (for most doors) a scanner-only {@code <name>_security} twin.
 *
 * Footprints, collision boxes, animations and sounds follow the original HBM definitions. The OBJ
 * models and textures in assets/ntmdoors are the HBM assets, used under the GPL-3.0 licence
 * included in the project root.
 *
 * Local space (door facing NORTH):
 *   origin = bottom centre of the CORE cell, +X = right, +Y = up, +Z = behind the door.
 */
public final class DoorDecls {

    private static final List<DoorDecl> LIST = new ArrayList<>();
    public static final List<DoorDecl> ALL = Collections.unmodifiableList(LIST);

    /**
     * Doors registered after every pre-existing block and item. Their numeric IDs therefore sit
     * at the end of the registry, leaving existing world saves untouched.
     */
    private static final List<DoorDecl> LATE_LIST = new ArrayList<>();
    public static final List<DoorDecl> LATE = Collections.unmodifiableList(LATE_LIST);

    /**
     * Newest doors, in registration order. ModContent expands each declaration into its normal,
     * locked and security forms consecutively, so a later door appends after earlier newest doors
     * while every previously registered block and item keeps its numeric ID.
     */
    private static final List<DoorDecl> NEWEST_LIST = new ArrayList<>();
    public static final List<DoorDecl> NEWEST = Collections.unmodifiableList(NEWEST_LIST);

    /**
     * Latest doors, appended after both the older newest doors and the barred fence blocks.
     * ModContent expands each declaration into normal, locked and security forms consecutively,
     * so every previously registered block and item (including the fences) keeps its numeric ID.
     */
    private static final List<DoorDecl> LATEST_LIST = new ArrayList<>();
    public static final List<DoorDecl> LATEST = Collections.unmodifiableList(LATEST_LIST);

    /**
     * Fence gate doors appended after every chain-link fence block. ModContent expands each
     * declaration into normal, locked and security forms consecutively, so every previously
     * saved block and item numeric ID keeps its position.
     */
    private static final List<DoorDecl> AFTER_FENCES_LIST = new ArrayList<>();
    public static final List<DoorDecl> AFTER_FENCES = Collections.unmodifiableList(AFTER_FENCES_LIST);

    /** Final newest doors, registered after every previously existing block and item. */
    private static final List<DoorDecl> FINAL_LIST = new ArrayList<>();
    public static final List<DoorDecl> FINAL = Collections.unmodifiableList(FINAL_LIST);

    /** Doors appended after the static Deco Vent; registered last so every existing ID stays put. */
    private static final List<DoorDecl> AFTER_DECO_LIST = new ArrayList<>();
    public static final List<DoorDecl> AFTER_DECO = Collections.unmodifiableList(AFTER_DECO_LIST);

    /**
     * Porthole Window Doors appended after the safety signs, the latest blocks/items registered,
     * so every previously saved numeric block and item ID keeps its position.
     */
    private static final List<DoorDecl> AFTER_SIGNS_LIST = new ArrayList<>();
    public static final List<DoorDecl> AFTER_SIGNS = Collections.unmodifiableList(AFTER_SIGNS_LIST);

    /*
     * Shroud Gateway activation phases, expressed as the generic door's open fraction. The client
     * renderer and the injector PartAnim steps share these values so the mechanical and energy
     * parts of the sequence stay in sync.
     */
    public static final float SHROUD_RING_START = 0.08F;
    public static final float SHROUD_RING_END = 0.48F;
    public static final float SHROUD_INJECTOR_START = 0.50F;
    public static final float SHROUD_INJECTOR_END = 0.70F;
    public static final float SHROUD_FIELD_START = 0.73F;
    public static final float SHROUD_FIELD_END = 0.95F;

    private static DoorDecl regLate(DoorDecl d) {
        LATE_LIST.add(d);
        return d;
    }

    private static DoorDecl regNewest(DoorDecl d) {
        LIST.add(d);
        LATE_LIST.add(d);
        NEWEST_LIST.add(d);
        return d;
    }

    private static DoorDecl regLatest(DoorDecl d) {
        LIST.add(d);
        LATE_LIST.add(d);
        LATEST_LIST.add(d);
        return d;
    }

    private static DoorDecl regAfterFences(DoorDecl d) {
        LIST.add(d);
        LATE_LIST.add(d);
        AFTER_FENCES_LIST.add(d);
        return d;
    }

    private static DoorDecl regFinal(DoorDecl d) {
        LIST.add(d);
        FINAL_LIST.add(d);
        return d;
    }

    private static DoorDecl regAfterDeco(DoorDecl d) {
        LIST.add(d);
        AFTER_DECO_LIST.add(d);
        return d;
    }

    /** Registers a door in the appended-after-signs list (office helpers may already have added it to LIST). */
    private static DoorDecl regAfterSigns(DoorDecl d) {
        if (!LIST.contains(d)) LIST.add(d);
        LATE_LIST.add(d);
        AFTER_SIGNS_LIST.add(d);
        return d;
    }

    /*
     * The shared HBM audio library. Several doors use the same recording, so these events are
     * resolved through DoorDecl.sound() and registered only once.
     */
    private static final SoundEvent SND_VAULT_SCRAPE = DoorDecl.sound("door_vault_scrape");
    private static final SoundEvent SND_VAULT_THUD = DoorDecl.sound("door_vault_thud");
    private static final SoundEvent SND_SLIDING_OPENING = DoorDecl.sound("door_sliding_opening");
    private static final SoundEvent SND_SLIDING_OPENED = DoorDecl.sound("door_sliding_opened");
    private static final SoundEvent SND_SLIDING_SHUT = DoorDecl.sound("door_sliding_shut");
    private static final SoundEvent SND_WGH_START = DoorDecl.sound("door_wgh_start");
    private static final SoundEvent SND_WGH_STOP = DoorDecl.sound("door_wgh_stop");
    private static final SoundEvent SND_WGH_BIG_START = DoorDecl.sound("door_wgh_big_start");
    private static final SoundEvent SND_WGH_BIG_STOP = DoorDecl.sound("door_wgh_big_stop");
    private static final SoundEvent SND_GARAGE_MOVE = DoorDecl.sound("door_garage_move");
    private static final SoundEvent SND_GARAGE_STOP = DoorDecl.sound("door_garage_stop");
    private static final SoundEvent SND_SEAL_OPEN = DoorDecl.sound("door_seal_open");
    private static final SoundEvent SND_SEAL_STOP = DoorDecl.sound("door_seal_stop");
    private static final SoundEvent SND_TRANSITION_SEAL = DoorDecl.sound("door_transition_seal");
    private static final SoundEvent SND_ALARM = DoorDecl.sound("door_alarm");
    private static final SoundEvent SND_LEVER = DoorDecl.sound("door_lever");
    private static final SoundEvent SND_LATCH = DoorDecl.sound("door_latch");
    private static final SoundEvent SND_SHROUD_CHARGE = DoorDecl.sound("door_shroud_charge");
    private static final SoundEvent SND_SHROUD_CHARGE_DOWN = DoorDecl.sound("door_shroud_charge_down");
    private static final SoundEvent SND_SHROUD_THUNDER = DoorDecl.sound("door_shroud_thunder");
    private static final SoundEvent SND_SHROUD_PORTAL = DoorDecl.sound("door_shroud_portal");
    private static final SoundEvent SND_SHROUD_PORTAL_CLOSE = DoorDecl.sound("door_shroud_portal_close");
    private static final SoundEvent SND_SHROUD_BASS_DROP = DoorDecl.sound("door_shroud_bass_drop");
    /** Looping portal hum started by the client while the gateway is fully open. */
    public static final SoundEvent SND_SHROUD_HUM = DoorDecl.sound("door_shroud_hum");
    /** Barred Gate open/close cue, appended last so existing sound registry IDs stay put. */
    private static final SoundEvent SND_BARRED_GATE = DoorDecl.sound("door_barred_gate");
    /** Shared Chain Link Fence Gate open/close rattle, appended after every older cue. */
    private static final SoundEvent SND_CHAIN_LINK_GATE = DoorDecl.sound("door_chain_link_gate");

    private static DoorDecl reg(DoorDecl d) {
        LIST.add(d);
        return d;
    }

    private static AxisAlignedBB box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return new AxisAlignedBB(x1, y1, z1, x2, y2, z2);
    }

    /**
     * Collision boxes for a vertical arc band in the door's X/Y plane. Used by the gateway's ring:
     * a stack of short AABBs follows the 270-degree band without leaving the open lower gap solid.
     */
    private static AxisAlignedBB[] arcBoxes(double innerRadius, double outerRadius, double centerY,
                                            double zMin, double zMax, int segments,
                                            double startAngle, double sweepAngle) {
        AxisAlignedBB[] boxes = new AxisAlignedBB[segments];
        for (int i = 0; i < segments; i++) {
            double a0 = startAngle + sweepAngle * i / segments;
            double a1 = startAngle + sweepAngle * (i + 1) / segments;
            double minX = Double.POSITIVE_INFINITY;
            double minY = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY;
            double maxY = Double.NEGATIVE_INFINITY;
            for (double angle : new double[]{a0, a1}) {
                double c = Math.cos(angle);
                double s = Math.sin(angle);
                double xInner = innerRadius * c;
                double xOuter = outerRadius * c;
                double yInner = centerY + innerRadius * s;
                double yOuter = centerY + outerRadius * s;
                minX = Math.min(minX, Math.min(xInner, xOuter));
                maxX = Math.max(maxX, Math.max(xInner, xOuter));
                minY = Math.min(minY, Math.min(yInner, yOuter));
                maxY = Math.max(maxY, Math.max(yInner, yOuter));
            }
            boxes[i] = box(minX, minY, zMin, maxX, maxY, zMax);
        }
        return boxes;
    }

    /** The gateway's two injector assemblies share one downward slide when the door opens. */
    private static DoorDecl gatewayInjectorAnims(DoorDecl door) {
        PartAnim slide = PartAnim.translate(0, -0.36, 0,
                SHROUD_INJECTOR_START, SHROUD_INJECTOR_END);
        for (String side : new String[]{"Left", "Right"}) {
            for (String part : new String[]{"Body", "Panel", "Core", "Cap"}) {
                door.anim("Injector" + side + part, slide);
            }
        }
        return door;
    }

    /** 5x5 roll-up vault door. The frame track deliberately extends to one side, just like HBM. */
    public static final DoorDecl VAULT_DOOR = reg(new DoorDecl("vault_door")
            .footprint(-2, 2, 0, 4, 0, 0).times(120, 120).strength(30F, 5000F)
            // The panel is a round gear plate. A single rotated AABB balloons into a diamond, so the
            // collision follows the disc's silhouette as horizontal bands. The rotation is about the
            // disc's centre, which does not change that silhouette, so the collision only needs the
            // pull-out and the sideways roll. "VaultPanel" is an animation key only; the box bounds
            // are read from the model's Door group.
            .anim("VaultPanel",
                    PartAnim.translate(-1.0, 0, 0, 0F, 1F / 3F),
                    PartAnim.translate(0, 0, 5.0, 1F / 3F, 1F))
            .movingDisc("Door", "VaultPanel", -0.5, 0.4375, 0.396711,
                    0.728, 0.50,
                    1.20, 0.91,
                    1.40, 1.21,
                    2.60, 1.70,
                    3.15, 2.08,
                    4.05, 1.41,
                    4.35, 1.20,
                    4.64728, 0.26)
            // The frame is a 5x5 slab with a gear-shaped opening. Its track is a low rail: two
            // cells deep under the frame, then one cell deep as it runs 4.5 blocks to the right
            // (door-local +X). The front row past the frame is open air, so it gets no collision.
            .open(box(-2.5, 0, -0.5, 2.5, 0.728, 1.5))
            .open(box(2.5, 0, 0.5, 6.5, 0.728, 1.5))
            // The frame stays solid while the panel rolls away. Each band follows the opening's
            // silhouette (measured from the OBJ), so the thick upper corners are not left hollow.
            .open(box(-2.5, 0.728, -0.5, -0.91, 1.20, 0.5), box(0.91, 0.728, -0.5, 2.5, 1.20, 0.5))
            .open(box(-2.5, 1.20, -0.5, -1.21, 1.40, 0.5), box(1.21, 1.20, -0.5, 2.5, 1.40, 0.5))
            .open(box(-2.5, 1.40, -0.5, -1.70, 2.60, 0.5), box(1.70, 1.40, -0.5, 2.5, 2.60, 0.5))
            .open(box(-2.5, 2.60, -0.5, -2.08, 3.15, 0.5), box(2.08, 2.60, -0.5, 2.5, 3.15, 0.5))
            .open(box(-2.5, 3.15, -0.5, -1.41, 4.05, 0.5), box(1.41, 3.15, -0.5, 2.5, 4.05, 0.5))
            .open(box(-2.5, 4.05, -0.5, -1.20, 4.35, 0.5), box(1.20, 4.05, -0.5, 2.5, 4.35, 0.5))
            .open(box(-2.5, 4.35, -0.5, -0.26, 4.65, 0.5), box(0.26, 4.35, -0.5, 2.5, 4.65, 0.5))
            // The lintel closes the top of the frame above the opening.
            .open(box(-2.5, 4.65, -0.5, 2.5, 5, 0.5))
            // The rear rail needs its own cells so blocks cannot be placed inside it and the whole
            // structure is removed together. The front row only exists under the frame, so it stays
            // part of the normal footprint.
            //
            // The opened panel stands on that rail one cell behind the frame and five blocks to the
            // right (X 2.92..7.08, Y 0.40..4.65), so its parking bay needs cells for the full height.
            // The single bottom row only made its lower edge solid.
            .extraCellsRow(-2, 2, 0, 1)
            .extraCellsRow(3, 7, 0, 1)
            .extraCellsRow(3, 7, 1, 1)
            .extraCellsRow(3, 7, 2, 1)
            .extraCellsRow(3, 7, 3, 1)
            .extraCellsRow(3, 7, 4, 1)
            .modelPath("models/doors/vault_door.obj", "textures/models/doors/vault_door.png")
            .modelYaw(90F)
            // HBM's seven Vault-Tec skins: three door plates and four label variants. The label
            // group has its own list so the plate and label can change independently.
            .skins("textures/models/doors/vault_door.png",
                    "textures/models/doors/vault_door.png",
                    "textures/models/doors/vault_door.png",
                    "textures/models/doors/vault_door_4.png",
                    "textures/models/doors/vault_door_4.png",
                    "textures/models/doors/vault_door_s.png",
                    "textures/models/doors/vault_door_s.png")
            .partSkin("Label",
                    "textures/models/doors/vault_door_label.png",
                    "textures/models/doors/vault_door_label_87.png",
                    "textures/models/doors/vault_door_label_106.png",
                    "textures/models/doors/vault_door_label_81.png",
                    "textures/models/doors/vault_door_label_111.png",
                    "textures/models/doors/vault_door_label_2.png",
                    "textures/models/doors/vault_door_label_99.png")
            .itemGroups("Door", "Label")
            // HBM pulls the door one block out of its seat, rolls it five blocks sideways
            // along the extended track, and spins it by 360 * 5 / (4.25 * pi) degrees.
            .anim("Door",
                    PartAnim.translate(-1.0, 0, 0, 0F, 1F / 3F),
                    PartAnim.translate(0, 0, 5.0, 1F / 3F, 1F),
                    PartAnim.rotate(134.8, 1, 0, 0, 0, 2.5, 0, 1F / 3F, 1F))
            .anim("Label",
                    PartAnim.translate(-1.0, 0, 0, 0F, 1F / 3F),
                    PartAnim.translate(0, 0, 5.0, 1F / 3F, 1F),
                    PartAnim.rotate(134.8, 1, 0, 0, 0, 2.5, 0, 1F / 3F, 1F))
            // A scrape starts each movement and a thud plays every ten ticks while the panel is
            // rolling (opening and closing alike). There is no loop or end sound. The closing
            // scrape belongs on the first tick, not 30 ticks in, or the start of the close is silent.
            .soundCue(0, SND_VAULT_SCRAPE, true, true)
            .soundCue(45, SND_VAULT_THUD, true, true)
            .soundCue(55, SND_VAULT_THUD, true, true)
            .soundCue(65, SND_VAULT_THUD, true, true)
            .soundCue(75, SND_VAULT_THUD, true, true)
            .soundCue(85, SND_VAULT_THUD, true, true)
            .soundCue(95, SND_VAULT_THUD, true, true)
            .soundCue(105, SND_VAULT_THUD, true, true)
            .soundCue(115, SND_VAULT_THUD, true, true));

    /** 7x4 double blast door; two panels slide apart into the side frames. */
    public static final DoorDecl SLIDING_BLAST_DOOR = reg(new DoorDecl("sliding_blast_door")
            .footprint(-3, 3, 0, 3, 0, 0).times(24, 24).strength(25F, 4000F)
            // Both panels follow their model translations; the frame boxes stay static.
            .movingGroup("LeftDoor")
            .movingGroup("RightDoor")
            .open(box(-3.5, 0, -0.5, -2.5, 4, 0.5), box(2.5, 0, -0.5, 3.5, 4, 0.5),
                    box(-2.5, 3, -0.5, 2.5, 4, 0.5))
            .openSelectionOnly(box(-3.5, 0, -0.5, 3.5, 0.08, 0.5))
            .modelPath("models/doors/sliding_blast_door.obj", "textures/models/doors/sliding_blast_door.png")
            .modelYaw(90F)
            .clipZ(-2.5, 2.5)
            // Default light-grey paint plus black and dark-grey repaints. The hazard squares and
            // small cyan indicator keep their colour in every scheme.
            .skins("textures/models/doors/sliding_blast_door.png",
                    "textures/models/doors/sliding_blast_door_black.png",
                    "textures/models/doors/sliding_blast_door_grey.png")
            // HBM loops the opening sound for both directions and plays a different stop sound
            // once the panels have fully opened or shut. It also layers the opening recording a
            // second time (getSoundLoop2), which is why it is registered twice here.
            .soundsOpen(null, SND_SLIDING_OPENING, SND_SLIDING_OPENED)
            .soundsClose(null, SND_SLIDING_OPENING, SND_SLIDING_SHUT)
            .secondaryLoop(SND_SLIDING_OPENING)
            // HBM nests the right lock under the left panel and vice versa. The locks turn in
            // the first 200 ms of the 1.2 s cycle; the panels wait 350 ms before sliding.
            .anim("LeftDoor", PartAnim.translate(0, 0, 2.125, 7F / 24F, 1F))
            .anim("RightDoor", PartAnim.translate(0, 0, -2.125, 7F / 24F, 1F))
            .anim("RightLock",
                    PartAnim.translate(0, 0, 2.125, 7F / 24F, 1F),
                    PartAnim.constantRotate(90, 1, 0, 0, 0, 1.8125, 0),
                    PartAnim.rotate(90, 1, 0, 0, 0, 1.8125, 0, 0F, 1F / 6F))
            .anim("LeftLock",
                    PartAnim.translate(0, 0, -2.125, 7F / 24F, 1F),
                    PartAnim.constantRotate(90, 1, 0, 0, 0, 1.8125, 0),
                    PartAnim.rotate(90, 1, 0, 0, 0, 1.8125, 0, 0F, 1F / 6F)));

    /** 2x2 single-panel sliding door (HBM QE sliding door). */
    public static final DoorDecl QE_SLIDING_DOOR = reg(new DoorDecl("qe_sliding_door")
            .footprint(0, 1, 0, 1, 0, 0).times(10, 10).strength(25F, 4000F)
            // Both panels follow their model translations. The thin jambs stay as static collision.
            .movingGroup("Left")
            .movingGroup("Right")
            // Leave only thin jambs. A full-width header would sit at player height and block the
            // open doorway, while these strips keep the frame clickable and still leave a 1.75-wide gap.
            .open(box(-0.5, 0, -0.5, -0.375, 2, 0.5), box(1.375, 0, -0.5, 1.5, 2, 0.5))
            .openSelectionOnly(box(-0.5, 0, -0.5, 1.5, 0.0625, -0.25))
            .modelPath("models/doors/qe_sliding_door.obj", "textures/models/doors/qe_sliding_door.png")
            .modelYaw(90F)
            .modelOffset(0.53125, 0.001, 0.5)
            // Default grey-green paint plus a white repaint.
            .skins("textures/models/doors/qe_sliding_door.png",
                    "textures/models/doors/qe_sliding_door_white.png")
            // HBM's separate qe_sliding_* assets are byte-identical to the sliding_door_* files,
            // so the QE door shares those events instead of shipping duplicate audio.
            .soundsOpen(null, SND_SLIDING_OPENING, SND_SLIDING_OPENED)
            .soundsClose(null, SND_SLIDING_OPENING, SND_SLIDING_SHUT)
            .anim("Left", PartAnim.translate(0, 0, 0.95, 0F, 1F))
            .anim("Right", PartAnim.translate(0, 0, -0.95, 0F, 1F)));

    /**
     * 1x2 single-column QE sliding door. It is the core cell of the normal QE door: only the frame
     * section and the right-hand panel are drawn, clipped to the one-block footprint, and that panel
     * retracts into the wall on the left like the original's right half.
     */
    public static final DoorDecl QE_SLIDING_PANEL = reg(new DoorDecl("qe_sliding_panel")
            .footprint(0, 0, 0, 1, 0, 0).times(10, 10).strength(25F, 4000F)
            // The right panel follows its model translation; the visible jamb stays static.
            .movingGroup("Right")
            // The visible frame is the original's left jamb; the right edge is the open doorway.
            .open(box(-0.5, 0, -0.5, -0.375, 2, 0.5))
            .openSelectionOnly(box(-0.5, 0, -0.5, 0.5, 0.0625, -0.25))
            .modelPath("models/doors/qe_sliding_door.obj", "textures/models/doors/qe_sliding_door.png")
            .modelYaw(90F)
            .modelOffset(0.53125, 0.001, 0.5)
            // Same two skins as the full QE door.
            .skins("textures/models/doors/qe_sliding_door.png",
                    "textures/models/doors/qe_sliding_door_white.png")
            // The normal model is two cells wide; model Z -1..0 is exactly the core cell column.
            .clipZ(-1.0, 0.0)
            // The frame is static, so it needs clipping too or it would span both cells.
            .clipAllGroups()
            .renderGroups("Frame", "Right")
            .itemGroups("Right")
            .soundsOpen(null, SND_SLIDING_OPENING, SND_SLIDING_OPENED)
            .soundsClose(null, SND_SLIDING_OPENING, SND_SLIDING_SHUT)
            .anim("Right", PartAnim.translate(0, 0, -0.95, 0F, 1F)));

    /** 4x3 roller / fire door, lifts into the lintel. */
    public static final DoorDecl FIRE_DOOR = reg(new DoorDecl("fire_door")
            .footprint(-1, 2, 0, 2, 0, 0).times(160, 160).strength(10F, 600F)
            // The panel's collision follows its vertical model transform. When fully raised only
            // the two side returns, the 0.25-high lintel lip and a thin clickable floor remain.
            .movingGroup("Door")
            .open(box(-1.5, 0, -0.5, -1.0, 3, 0.5), box(2.0, 0, -0.5, 2.5, 3, 0.5),
                    box(-1.0, 2.75, -0.5, 2.0, 3, 0.5))
            .openSelectionOnly(box(-1.5, 0, -0.5, 2.5, 0.1, 0.5))
            .modelPath("models/doors/fire_door.obj", "textures/models/doors/fire_door.png")
            .modelYaw(180F)
            .modelOffset(-0.5, 0, 0)
            // HBM's five fire-door looks: default, black, orange, yellow and trefoil.
            .skins("textures/models/doors/fire_door.png",
                    "textures/models/doors/fire_door_black.png",
                    "textures/models/doors/fire_door_orange.png",
                    "textures/models/doors/fire_door_yellow.png",
                    "textures/models/doors/fire_door_trefoil.png")
            // Hide the raised panel above the lintel so it disappears into the wall.
            .clipY(Double.NEGATIVE_INFINITY, 3)
            // HBM loops the motor and a fire alarm for the whole movement.
            .sounds(null, SND_WGH_START, SND_WGH_STOP)
            .secondaryLoop(SND_ALARM)
            .anim("Door", PartAnim.translate(0, 2.75, 0, 0F, 1F)));

    /** 5x5 vertical sliding security door. */
    public static final DoorDecl SECURE_ACCESS_DOOR = reg(new DoorDecl("secure_access_door")
            .footprint(-2, 2, 0, 4, 0, 0).times(120, 120).strength(20F, 3000F)
            // The panel's collision follows its vertical model transform. HBM keeps the full
            // bottom row and only a small header lip when the panel is raised.
            .movingGroup("Door")
            .open(box(-2.5, 0, -0.5, 2.5, 1, 0.5),
                    box(-2.5, 4.5, -0.35, 2.5, 5, 0.35))
            .openSelectionOnly(box(-2.5, 1, -0.5, 2.5, 1.0625, 0.5))
            .modelPath("models/doors/secure_access_door.obj", "textures/models/doors/secure_access_door.png")
            .modelYaw(90F)
            .modelOffset(0, 1, 0)
            // HBM's secure-door looks: default red warning paint plus recoloured yellow, green, blue,
            // grey and black variants. The black skin uses white lettering so the sign stays
            // readable; white paint uses black lettering and orange paint uses white lettering.
            .skins("textures/models/doors/secure_access_door.png",
                    "textures/models/doors/secure_access_door_yellow.png",
                    "textures/models/doors/secure_access_door_green.png",
                    "textures/models/doors/secure_access_door_blue.png",
                    "textures/models/doors/secure_access_door_grey.png",
                    "textures/models/doors/secure_access_door_black.png",
                    "textures/models/doors/secure_access_door_hbm_yellow.png",
                    "textures/models/doors/secure_access_door_white.png",
                    "textures/models/doors/secure_access_door_orange.png")
            // The frame reaches world y=5 after the model offset; clip the raised panel there.
            .clipY(Double.NEGATIVE_INFINITY, 5)
            .sounds(null, SND_GARAGE_MOVE, SND_GARAGE_STOP)
            .anim("Door", PartAnim.translate(0, 3.5, 0, 0F, 1F)));

    /** 1x2 sliding seal door. The panel retracts into the wall pocket, as in HBM. */
    public static final DoorDecl SLIDING_SEAL_DOOR = reg(new DoorDecl("sliding_seal_door")
            .footprint(0, 0, 0, 1, 0, 0).times(20, 20).strength(15F, 2000F)
            // The seal follows its model translation. When open it has slid into the wall pocket,
            // so the per-cell clipping removes its collision entirely.
            .movingGroup("Door")
            // HBM removes the seal's collision entirely when open. BlockDoorGeneric falls back to
            // the closed shape for ray tracing, so the open panel can still be clicked shut.
            .open()
            // The moving panel leaves only a sliver in the cell when it is fully open, so keep a
            // static click target at the closed position.
            .openSelectionOnly(box(-0.438, 0.063, -0.5, 0.438, 1.938, -0.25))
            .modelPath("models/doors/sliding_seal_door.obj", "textures/models/doors/sliding_seal_door.png")
            .modelYaw(90F)
            .modelOffset(0.5, 0, 0)
            .clipZ(Double.NEGATIVE_INFINITY, 0.5001)
            // HBM's three seal skins (default, clean, nuclear trefoil) plus plain white, red and
            // grey repaints. The repaints have no letters, numbers, trefoil or hazard stripes.
            .skins("textures/models/doors/sliding_seal_door.png",
                    "textures/models/doors/sliding_seal_door_clean.png",
                    "textures/models/doors/sliding_seal_door_trefoil.png",
                    "textures/models/doors/sliding_seal_door_white.png",
                    "textures/models/doors/sliding_seal_door_red.png",
                    "textures/models/doors/sliding_seal_door_grey.png")
            // One-shot start and stop; the movement itself has no loop in HBM.
            .sounds(SND_SEAL_OPEN, null, SND_SEAL_STOP)
            .anim("Door", PartAnim.translate(0, 0, 0.9, 0F, 1F)));

    /** 4x4 split round airlock door. Panels slide apart into the frame. */
    public static final DoorDecl ROUND_AIRLOCK_DOOR = reg(new DoorDecl("round_airlock_door")
            .footprint(-1, 2, 0, 3, 0, 0).times(60, 60).strength(20F, 3000F)
            // Both panels follow their model translations into the frame.
            .movingGroup("Left")
            .movingGroup("Right")
            .open(box(-1.5, 0, -0.5, -1.0, 4, 0.5), box(2.0, 0, -0.5, 2.5, 4, 0.5),
                    box(-1.0, 3, -0.5, 2.0, 4, 0.5))
            .openSelectionOnly(box(-1.5, 0, -0.5, 2.5, 0.0625, 0.5))
            .modelPath("models/doors/round_airlock_door.obj", "textures/models/doors/round_airlock_door.png")
            .modelYaw(90F)
            .modelOffset(0, 0, 0.5)
            .clipZ(-1.999, 1.999)
            // HBM's three airlock looks (worn, clean, green) plus the space repaint.
            .skins("textures/models/doors/round_airlock_door.png",
                    "textures/models/doors/round_airlock_door_clean.png",
                    "textures/models/doors/round_airlock_door_green.png",
                    "textures/models/doors/round_airlock_door_space.png")
            .sounds(null, SND_GARAGE_MOVE, SND_GARAGE_STOP)
            .anim("Left", PartAnim.translate(0, 0, 1.5, 0F, 1F))
            .anim("Right", PartAnim.translate(0, 0, -1.5, 0F, 1F)));

    /** 5x5 horizontal silo hatch, lid tilts up around its rear hinge. */
    public static final DoorDecl SILO_HATCH = reg(new DoorDecl("silo_hatch")
            .footprint(-2, 2, 0, 0, -2, 2).times(60, 60).strength(30F, 5000F)
            .passFallingWhenOpen()
            // The lid's collision follows the hinge rotation. Slices keep the AABB of the tilted
            // plate close to the real lid; the surrounding frame stays solid.
            .collisionSplits(8)
            .movingGroup("Hatch")
            .open(box(-2.5, 0, -2.5, -1.5, 1, 2.5), box(1.5, 0, -2.5, 2.5, 1, 2.5),
                    box(-1.5, 0, -2.5, 1.5, 1, -1.5), box(-1.5, 0, 1.5, 1.5, 1, 2.5))
            .openSelectionOnly(box(-2.5, 0, -2.5, 2.5, 0.0625, 2.5))
            .modelPath("models/doors/silo_hatch.obj", "textures/models/doors/silo_hatch.png")
            .itemGroups("Hatch")
            .modelYaw(90F)
            .sounds(null, SND_WGH_BIG_START, SND_WGH_BIG_STOP)
            // Match HBM's transform order T(origin) * R * T(-origin + translation). The old
            // translate-then-rotate order pulled the lid away from its hinge.
            .anim("Hatch",
                    PartAnim.constantTranslate(0, 0.875, -1.875),
                    PartAnim.rotate(-240, 1, 0, 0, 0, 0, 0, 20F / 60F, 100F / 60F),
                    PartAnim.constantTranslate(0, -0.875, 1.875),
                    PartAnim.translate(0, 0.25, 0, 0F, 10F / 60F)));

    /** 7x7 large horizontal silo hatch, same hinge mechanism as the smaller silo hatch. */
    public static final DoorDecl SILO_HATCH_LARGE = reg(new DoorDecl("silo_hatch_large")
            .footprint(-3, 3, 0, 0, -3, 3).times(60, 60).strength(30F, 5000F)
            .passFallingWhenOpen()
            // The lid covers a 5x5 opening inside a one-block frame.
            .passRadius(2)
            .collisionSplits(8)
            .movingGroup("Hatch")
            .open(box(-3.5, 0, -3.5, -2.5, 1, 3.5), box(2.5, 0, -3.5, 3.5, 1, 3.5),
                    box(-2.5, 0, -3.5, 2.5, 1, -2.5), box(-2.5, 0, 2.5, 2.5, 1, 3.5))
            .openSelectionOnly(box(-3.5, 0, -3.5, 3.5, 0.0625, 3.5))
            .modelPath("models/doors/silo_hatch_large.obj", "textures/models/doors/silo_hatch_large.png")
            .itemGroups("Hatch")
            .displayName("Large Silo Hatch")
            .modelYaw(90F)
            .sounds(null, SND_WGH_BIG_START, SND_WGH_BIG_STOP)
            // Same timing and easing as the small hatch, with the hinge moved one block back.
            .anim("Hatch",
                    PartAnim.constantTranslate(0, 0.875, -2.875),
                    PartAnim.rotate(-240, 1, 0, 0, 0, 0, 0, 20F / 60F, 100F / 60F),
                    PartAnim.constantTranslate(0, -0.875, 2.875),
                    PartAnim.translate(0, 0.25, 0, 0F, 10F / 60F)));

    /**
     * 3x3 cargo door. The lower half lifts two blocks over the full cycle while the upper half
     * waits for the midpoint and lifts one block, exactly like HBM's cargo door.
     */
    public static final DoorDecl CARGO_DOOR = reg(new DoorDecl("cargo_door")
            .footprint(-1, 1, 0, 2, 0, 0).times(60, 60).strength(5F, 50F)
            // Both halves follow their own model transform. The upper panel leaves a shallow
            // lintel when open, and the floor keeps a click target for closing the door.
            .movingGroup("DoorBot")
            .movingGroup("DoorTop")
            .open(box(-1.5, 2.25, -0.125, 1.5, 3, 0.125))
            .openSelectionOnly(box(-1.5, 0, -0.125, 1.5, 0.125, 0.125))
            .modelPath("models/doors/cargo_door.obj", "textures/models/doors/cargo_door.png")
            .displayName("Cargo Door")
            // HBM authors the cargo model with its width along Z, like the other pheo doors.
            .modelYaw(90F)
            .sounds(null, SND_GARAGE_MOVE, SND_GARAGE_STOP)
            .anim("DoorBot", PartAnim.translate(0, 2, 0, 0F, 1F))
            .anim("DoorTop", PartAnim.translate(0, 1, 0, 0.5F, 1F)));

    /** 7x6 large vehicle door. The two halves slide into the side pillars. */
    public static final DoorDecl LARGE_VEHICLE_DOOR = reg(new DoorDecl("large_vehicle_door")
            .footprint(-3, 3, 0, 5, 0, 0).times(60, 60).strength(30F, 5000F)
            // Both halves follow their model translations into the side pillars.
            .movingGroup("Left")
            .movingGroup("Right")
            // HBM leaves only the two side pillars standing when the door is open.
            .open(box(-3.5, 0, -0.6, -2.8, 6, 0.6), box(2.8, 0, -0.6, 3.5, 6, 0.6))
            .openSelectionOnly(box(-3.5, 0, -0.6, 3.5, 0.0625, 0.6))
            .modelPath("models/doors/large_vehicle_door.obj", "textures/models/doors/large_vehicle_door.png")
            .modelYaw(180F)
            .clipX(-3.4375, 3.4375)
            .sounds(null, SND_GARAGE_MOVE, SND_GARAGE_STOP)
            .anim("Left", PartAnim.translate(-3, 0, 0, 0F, 1F))
            .anim("Right", PartAnim.translate(3, 0, 0, 0F, 1F)));

    /** 3x3 QE containment door. The shield rises into the frame. */
    public static final DoorDecl QE_CONTAINMENT = reg(new DoorDecl("qe_containment")
            .footprint(-1, 1, 0, 2, 0, 0).times(160, 160).strength(25F, 4000F)
            // The shield follows its vertical model transform.
            .movingGroup("Door")
            // HBM leaves the open doorway clear at floor level (only a thin click target) and
            // keeps the side jamb strips plus the lintel as collision.
            .open(box(-1.5, 0, -0.5, -1.25, 3, 0.0),
                    box(1.25, 0, -0.5, 1.5, 3, 0.0),
                    box(-1.25, 2.25, -0.5, 1.25, 3, 0.0))
            .openSelectionOnly(box(-1.5, 0, -0.5, 1.5, 0.125, 0.0))
            .modelPath("models/doors/qe_containment.obj", "textures/models/doors/qe_containment.png")
            .modelYaw(90F)
            .modelOffset(0.25, 0, 0)
            .clipY(Double.NEGATIVE_INFINITY, 3)
            // HBM's three containment markings: plain, trefoil and yellow trefoil.
            .skins("textures/models/doors/qe_containment.png",
                    "textures/models/doors/qe_containment_trefoil.png",
                    "textures/models/doors/qe_containment_trefoil_yellow.png")
            .sounds(null, SND_WGH_START, SND_WGH_STOP)
            .anim("Door", PartAnim.translate(0, 2.25, 0, 0F, 1F)));

    /** 1x7 roller shutter (HBM's standalone roller blast door). */
    public static final DoorDecl BLAST_DOOR = reg(new DoorDecl("blast_door")
            .footprint(0, 0, 0, 6, 0, 0).times(100, 100).strength(30F, 5000F)
            .linkAdjacent()
            // The shutter is one rigid box that follows the Tooth group's vertical transform.
            .movingBox("Tooth", box(-0.3, 0.75, -0.5, 0.3, 6.0, 0.5))
            // The base and the fixed header housing remain in place when the shutter is rolled up.
            .open(box(-0.5, 0, -0.5, 0.5, 1, 0.5), box(-0.5, 6, -0.5, 0.5, 7, 0.5))
            .modelPath("models/doors/blast_door.obj", "textures/models/doors/blast_door.png")
            .modelYaw(90F)
            .partTexture("Base", "textures/models/doors/blast_door_base.png")
            .partTexture("Block", "textures/models/doors/blast_door_block.png")
            .partTexture("Tooth", "textures/models/doors/blast_door_tooth.png")
            .itemGroups("Base", "Tooth", "Slider1", "Slider2", "Slider3", "Slider4", "Block")
            // The moving sections retract upwards behind the header. The Y clip hides the
            // portions above the frame instead of drawing them over the wall.
            .clipY(Double.NEGATIVE_INFINITY, 6)
            .sounds(null, SND_WGH_BIG_START, SND_WGH_BIG_STOP)
            .anim("Tooth", PartAnim.translate(0, 5, 0, 0F, 1F))
            .anim("Slider1", PartAnim.translate(0, 5, 0, 0F, 1F))
            .anim("Slider2", PartAnim.translate(0, 5, 0, 0F, 1F))
            .anim("Slider3", PartAnim.translate(0, 5, 0, 0F, 1F))
            .anim("Slider4", PartAnim.translate(0, 5, 0, 0F, 1F)));

    /** 3x3 swinging water-tight door (forgotten in the original port). */
    public static final DoorDecl WATER_DOOR = reg(new DoorDecl("water_door")
            .footprint(-1, 1, 0, 2, 0, 0).times(60, 60).strength(30F, 5000F)
            // The panel follows the hinge rotation. Slices keep the swinging plate's AABB tight;
            // the jambs and header stay solid in every state.
            .collisionSplits(8)
            .movingBox("Door_Cube.003", box(-1.25, 0.0625, -0.5, 1.25, 2.9375, 0.5))
            .open(box(-1.5, 0, -0.5, -1.25, 3, 0.5), box(1.25, 0, -0.5, 1.5, 3, 0.5),
                    box(-1.25, 2.9375, -0.5, 1.25, 3, 0.5))
            .openSelectionOnly(box(-1.5, 0, -0.5, 1.5, 0.0625, 0.5))
            .modelPath("models/doors/water_door.obj", "textures/models/doors/water_door.png")
            // HBM authors this model facing north and rotates it 90 degrees explicitly. The
            // port frame is rotated another 90, hence 180 plus the transformed offset.
            .modelYaw(180F)
            .modelOffset(0, 0, 0.375)
            // HBM's two water-door looks: the original and a clean version.
            .skins("textures/models/doors/water_door.png",
                    "textures/models/doors/water_door_clean.png")
            // Lever on opening, motor loop during the swing, stop thud at the end. Closing has
            // no separate start sound and finishes with the lever again, exactly like HBM.
            .soundsOpen(SND_LEVER, SND_WGH_BIG_START, SND_WGH_BIG_STOP)
            .soundsClose(null, SND_WGH_BIG_START, SND_LEVER)
            // The bolts unlock during the first half; the door swings during the second half.
            // Reversing the open fraction automatically gives HBM's closing timings. The valve
            // groups are children of the swinging panel in HBM, so they must inherit the hinge
            // rotation as the outermost transform.
            .anim("Door_Cube.003", PartAnim.rotate(-120, 0, 1, 0, -1.1875, 0, 0, 0.5F, 1F))
            .anim("Bolts",
                    PartAnim.rotate(-120, 0, 1, 0, -1.1875, 0, 0, 0.5F, 1F),
                    PartAnim.translate(-0.4, 0, 0, 0F, 0.5F))
            .anim("Top",
                    PartAnim.rotate(-120, 0, 1, 0, -1.1875, 0, 0, 0.5F, 1F),
                    PartAnim.rotate(360, 0, 0, 1, 0.40625, 2.28125, 0, 0F, 0.5F))
            .anim("Bottom",
                    PartAnim.rotate(-120, 0, 1, 0, -1.1875, 0, 0, 0.5F, 1F),
                    PartAnim.rotate(360, 0, 0, 1, 0.40625, 0.71875, 0, 0F, 0.5F)));

    /**
     * 27x24 transition seal. The model is baked in the closed Collada frame and its original
     * 24-second action is replayed as per-group rigid matrices (translations and rotations).
     */
    public static final DoorDecl TRANSITION_SEAL = reg(new DoorDecl("transition_seal")
            // HBM's north-facing dimensions are 12 blocks west and 13 east of the core; the
            // converted DAE frame is centred 0.5 blocks east of the core for the same reason.
            .footprint(-12, 13, 0, 23, 0, 0).times(480, 480).strength(50F, 10000F)
            // The huge seal is pass-through when open. Its motion is a client-side keyframe
            // animation, so the collision keeps the row-by-row removal instead of following the
            // model matrices; every row is still cleared continuously while the mechanism lifts.
            .liftRows(-12.5, 13.5, 0, 23, -0.5, 0.5, 18)
            .open()
            .modelPath("models/doors/transition_seal.obj", "textures/models/doors/transition_seal.png")
            .modelYaw(90F)
            .modelOffset(0, 0, 0.5)
            .keyframeAnim("models/doors/transition_seal.anim")
            .soundVolume(6F)
            // HBM plays the 24-second mechanism recording once at the start of both opening and
            // closing, with no loop or end sound.
            .sounds(SND_TRANSITION_SEAL, null, null)
            // The closed model includes the arm above y=30 and the animation raises it another
            // 18 blocks. A small render box made those parts disappear from some camera angles.
            .renderRadius(64));

    /**
     * Test door: 3x3 containment door with a red/white texture. Registered last so adding this
     * example does not shift the numeric block/item IDs of any existing door.
     */
    public static final DoorDecl TEST_DOOR = reg(new DoorDecl("test_door")
            .footprint(-1, 1, 0, 2, 0, 0).times(40, 40).strength(25F, 4000F)
            .movingGroup("Door")
            .open(box(-1.5, 0, -0.5, -1.25, 3, 0.0),
                    box(1.25, 0, -0.5, 1.5, 3, 0.0),
                    box(-1.25, 2.25, -0.5, 1.25, 3, 0.0))
            .openSelectionOnly(box(-1.5, 0, -0.5, 1.5, 0.125, 0.0))
            .modelPath("models/doors/qe_containment.obj", "textures/models/doors/test_door.png")
            .modelYaw(90F)
            .modelOffset(0.25, 0, 0)
            .clipY(Double.NEGATIVE_INFINITY, 3)
            .sounds(null, SND_WGH_START, SND_WGH_STOP)
            .anim("Door", PartAnim.translate(0, 2.25, 0, 0F, 1F)));

    public static final DoorDecl BLAST_SHUTTER = reg(new DoorDecl("blast_shutter")
            .footprint(-1, 1, 0, 2, 0, 0).times(40, 40).strength(25F, 4000F)
            .modelPath("models/doors/blast_shutter.obj",
                    "textures/models/doors/blast_shutter.png")
            // Flush-mounted: the 5/16-thick frame sits against the back face of the cell
            // instead of floating in the middle of it.
            .modelOffset(0, 0, 0.34375)
            .movingBox("plate", box(-1.5, 0, -0.15625, 1.5, 2.75, 0.15625))
            .open(box(-1.5, 0, 0.1875, -1.25, 3, 0.5),
             box(1.25, 0, 0.1875, 1.5, 3, 0.5),
             box(-1.25, 2.75, 0.1875, 1.25, 3, 0.5))
            .openSelectionOnly(box(-1.5, 0, 0.1875, 1.5, 0.125, 0.5))
            .clipY(Double.NEGATIVE_INFINITY, 3)
            .sounds(null, SND_GARAGE_MOVE, SND_GARAGE_STOP)
            .anim("plate", PartAnim.translate(0, 3, 0, 0F, 1F)));

    // ------------------------------------------------------------ office door family
    //
    // The office doors share the same frame, swing behaviour and latch sounds.
    // New variants only need id, display name, model/texture paths, and whether the metal
    // threshold is a clickable selection box (older office doors have it; thresholdless
    // variants do not).

    /**
     * Adds colour variants after the normal texture. The first entry is always the door's
     * default texture, so the screwdriver cycles back to the original look.
     */
    private static void applySkins(DoorDecl d, String baseTexture, String... variants) {
        if (variants.length == 0) return;
        String[] all = new String[variants.length + 1];
        all[0] = baseTexture;
        System.arraycopy(variants, 0, all, 1, variants.length);
        d.skins(all);
    }

    /** Common base for a 1x2 single office door (leaf hinged on the right jamb, swings ~90°). */
    private static DoorDecl officeDoorSingle(String id, String displayName, String modelPath,
                                             String texturePath, boolean thresholdSelection,
                                             String... textureVariants) {
        DoorDecl d = new DoorDecl(id)
                // Front clearance cell as before; when a front-side player opens the door it
                // swings toward +Z and stays inside the doorway cells, so no back cell is needed.
                .footprint(0, 0, 0, 1, -1, 0).times(30, 30).strength(8F, 1200F)
                .swingAwayFromOpener()
                .displayName(displayName)
                // The leaf follows its hinge rotation. Eight slices keep the moving AABB close to
                // the panel as it sweeps through the front clearance cell or the doorway.
                .movingBox("Door", box(-0.40, 0.02, -0.04, 0.40, 1.88, 0.04), 8)
                // Fixed jambs, head and rear stops, flush against the front edge of the cell.
                .open(box(-0.50, 0.00, -0.50, -0.40, 2.00, -0.30),
                        box(0.40, 0.00, -0.50, 0.50, 2.00, -0.30),
                        box(-0.50, 1.90, -0.50, 0.50, 2.00, -0.30),
                        box(-0.40, 0.02, -0.36, -0.36, 1.90, -0.30),
                        box(0.36, 0.02, -0.36, 0.40, 1.90, -0.30),
                        box(-0.36, 1.86, -0.36, 0.36, 1.90, -0.30))
                .modelPath(modelPath, texturePath)
                .modelYaw(0F)
                .modelOffset(0, 0, -0.4)
                // The open leaf reaches about 0.8 blocks in front of the frame.
                .renderRadius(2.0)
                .soundVolume(1.0F)
                // The latch clicks as the door releases; closing clicks again when it seats.
                .soundsOpen(SND_LATCH, null, null)
                .soundsClose(null, null, SND_LATCH)
                .anim("Door", PartAnim.rotate(-90, 0, 1, 0, 0.395, 0, 0, 0F, 1F));
        applySkins(d, texturePath, textureVariants);
        if (thresholdSelection) {
            // Clickable threshold at the base of the frame; the clearance cell stays unselectable.
            d.openSelectionOnly(box(-0.40, 0.00, -0.50, 0.40, 0.02, -0.30));
        }
        return reg(d);
    }

    /**
     * Common base for an office double door spanning {@code cellsX x cellsY} cells. The model is
     * authored for the 2x2 door; {@code scale} enlarges it for the 3x3 version. {@code frontDepth}
     * is the number of cells reserved in front for the default front swing. The 3x3 leaves are
     * long enough to poke one cell past the doorway when opened away from a front-side player, so
     * larger doors also reserve one back clearance cell; the 2x2 leaves stay inside the doorway.
     */
    private static DoorDecl officeDoorScaled(String id, String displayName, String modelPath,
                                             String texturePath, boolean thresholdSelection,
                                             int cellsX, int cellsY, int frontDepth, double scale,
                                             String... textureVariants) {
        double jamb = 0.1 * scale;
        double trim = 0.14 * scale;
        double thickness = 0.2 * scale;
        double headTrim = 0.04 * scale;
        double leaf = 0.9 * scale;
        double leafBottom = 0.02 * scale;
        double leafTop = 1.88 * scale;
        double leafHalfDepth = 0.04 * scale;
        double rightEdge = cellsX - 0.5;
        double topEdge = cellsY;
        int backDepth = frontDepth > 1 ? frontDepth - 1 : 0;
        DoorDecl d = new DoorDecl(id)
                .footprint(0, cellsX - 1, 0, cellsY - 1, -frontDepth, backDepth)
                .times(30, 30).strength(8F, 1200F)
                .swingAwayFromOpener()
                .displayName(displayName)
                // The leaves meet at the centre of the opening and are hinged at the outer edges.
                .movingBox("DoorRight", box(0.00, leafBottom, -leafHalfDepth,
                        leaf, leafTop, leafHalfDepth), 8)
                .movingBox("DoorLeft", box(-leaf, leafBottom, -leafHalfDepth,
                        0.00, leafTop, leafHalfDepth), 8)
                // Fixed frame, sitting flush against the front edge of the door cells.
                .open(box(-0.50, 0.00, -0.50, -0.50 + jamb, topEdge, -0.50 + thickness),
                        box(rightEdge - jamb, 0.00, -0.50, rightEdge, topEdge, -0.50 + thickness),
                        box(-0.50, topEdge - jamb, -0.50, rightEdge, topEdge, -0.50 + thickness),
                        box(-0.50 + jamb, leafBottom, -0.50 + trim, -0.50 + trim,
                                topEdge - jamb, -0.50 + thickness),
                        box(rightEdge - trim, leafBottom, -0.50 + trim, rightEdge - jamb,
                                topEdge - jamb, -0.50 + thickness),
                        box(-0.50 + trim, topEdge - jamb - headTrim, -0.50 + trim,
                                rightEdge - trim, topEdge - jamb, -0.50 + thickness))
                .modelPath(modelPath, texturePath)
                .modelYaw(0F)
                // Centre the model on the opening and keep its front face flush with the cell edge.
                .modelOffset((cellsX - 1) / 2.0, 0, -0.5 + 0.1 * scale)
                .renderRadius(3.0 * scale)
                .soundVolume(1.0F)
                .soundsOpen(SND_LATCH, null, null)
                .soundsClose(null, null, SND_LATCH)
                .anim("DoorRight", PartAnim.rotate(-90, 0, 1, 0, leaf, 0, 0, 0F, 1F))
                .anim("DoorLeft", PartAnim.rotate(90, 0, 1, 0, -leaf, 0, 0, 0F, 1F));
        applySkins(d, texturePath, textureVariants);
        if (thresholdSelection) {
            d.openSelectionOnly(box(-0.50 + jamb, 0.00, -0.50,
                    rightEdge - jamb, leafBottom, -0.50 + thickness));
        }
        return reg(d);
    }

    /** Common base for a 2x2 double office door (mirrored leaves hinged at the outer jambs). */
    private static DoorDecl officeDoorDouble(String id, String displayName, String modelPath,
                                             String texturePath, boolean thresholdSelection,
                                             String... textureVariants) {
        return officeDoorScaled(id, displayName, modelPath, texturePath, thresholdSelection,
                2, 2, 1, 1.0, textureVariants);
    }

    /**
     * 1x2 office door. The leaf is hinged on the left and swings away from the player's side
     * when opened by hand (toward the model back from the front, toward the front from the
     * back). The footprint reserves one front clearance cell for the default swing, like the
     * other office doors; a reversed swing stays inside the doorway cells.
     */
    public static final DoorDecl OFFICE_DOOR_1 = officeDoorSingle(
            "office_door_1", "Office door 1",
            "models/doors/office_door_1.obj", "textures/models/doors/office_door_1.png",
            true,
            // White leaf panel variants: dark blue, olive, taupe, black.
            "textures/models/doors/office_door_1_2d4a73.png",
            "textures/models/doors/office_door_1_a39c48.png",
            "textures/models/doors/office_door_1_785e5c.png",
            "textures/models/doors/office_door_1_212121.png")
            // The handle rotates with the leaf but keeps its original metal texture; the
            // leaf's coloured edge is painted in the main variant texture.
            .anim("Handle", PartAnim.rotate(-90, 0, 1, 0, 0.395, 0, 0, 0F, 1F))
            .partSkin("Handle", "textures/models/doors/office_door_1.png");

    /**
     * 2x2 double office door. Two mirrored leaves meet in the middle; the right leaf is hinged
     * on the right jamb and the left leaf on the left jamb, so both swing toward the player.
     * The footprint is two cells wide and one cell deep for the open leaves.
     */
    public static final DoorDecl OFFICE_DOOR_1_DOUBLE = officeDoorDouble(
            "office_door_1_double", "Office door 1 (Double)",
            "models/doors/office_door_1_double.obj", "textures/models/doors/office_door_1.png",
            true,
            // The double uses the same white-panel variants as the single.
            "textures/models/doors/office_door_1_2d4a73.png",
            "textures/models/doors/office_door_1_a39c48.png",
            "textures/models/doors/office_door_1_785e5c.png",
            "textures/models/doors/office_door_1_212121.png")
            .anim("HandleRight", PartAnim.rotate(-90, 0, 1, 0, 0.90, 0, 0, 0F, 1F))
            .anim("HandleLeft", PartAnim.rotate(90, 0, 1, 0, -0.90, 0, 0, 0F, 1F))
            .partSkin("HandleRight", "textures/models/doors/office_door_1.png")
            .partSkin("HandleLeft", "textures/models/doors/office_door_1.png");

    /**
     * Red single office door. It reuses the office frame and swing behaviour, with a wire-glass
     * window, panic bar and vertical latch rod.
     */
    public static final DoorDecl OFFICE_DOOR_2 = officeDoorSingle(
            "office_door_2", "Office door 2",
            "models/doors/office_door_2.obj", "textures/models/doors/office_door_2.png",
            false,
            // Red leaf variants: dark red, charcoal, green, yellow, light grey, black.
            "textures/models/doors/office_door_2_8c332e.png",
            "textures/models/doors/office_door_2_41474f.png",
            "textures/models/doors/office_door_2_5b8255.png",
            "textures/models/doors/office_door_2_ebb010.png",
            "textures/models/doors/office_door_2_d4d2cf.png",
            "textures/models/doors/office_door_2_212121.png");

    /**
     * Two mirrored red office leaves, matching the office double layout. The leaves meet in the
     * middle and swing outward; the hinges are part of the static frame.
     */
    public static final DoorDecl OFFICE_DOOR_2_DOUBLE = officeDoorDouble(
            "office_door_2_double", "Office door 2 (Double)",
            "models/doors/office_door_2_double.obj", "textures/models/doors/office_door_2.png",
            false,
            // The double uses the same red-leaf variants as the single.
            "textures/models/doors/office_door_2_8c332e.png",
            "textures/models/doors/office_door_2_41474f.png",
            "textures/models/doors/office_door_2_5b8255.png",
            "textures/models/doors/office_door_2_ebb010.png",
            "textures/models/doors/office_door_2_d4d2cf.png",
            "textures/models/doors/office_door_2_212121.png");

    /**
     * Brown single office door. Plain wood leaf, square rosette and a straight lever on each face.
     */
    public static final DoorDecl OFFICE_DOOR_3 = officeDoorSingle(
            "office_door_3", "Office door 3",
            "models/doors/office_door_3.obj", "textures/models/doors/office_door_3.png",
            false,
            // Wood leaf variants: light grey, red, blue, black.
            "textures/models/doors/office_door_3_babfba.png",
            "textures/models/doors/office_door_3_b8382c.png",
            "textures/models/doors/office_door_3_4b6982.png",
            "textures/models/doors/office_door_3_212121.png");

    /**
     * Two mirrored brown office leaves, matching the office double layout. The straight levers
     * sit near the meeting edge on both faces.
     */
    public static final DoorDecl OFFICE_DOOR_3_DOUBLE = officeDoorDouble(
            "office_door_3_double", "Office door 3 (Double)",
            "models/doors/office_door_3_double.obj", "textures/models/doors/office_door_3.png",
            false,
            // The double uses the same wood-leaf variants as the single.
            "textures/models/doors/office_door_3_babfba.png",
            "textures/models/doors/office_door_3_b8382c.png",
            "textures/models/doors/office_door_3_4b6982.png",
            "textures/models/doors/office_door_3_212121.png");

    /**
     * 3x3 double office door. The 2x2 model is scaled by 1.5; the extra front cell keeps the
     * longer leaves inside the door's footprint when open.
     */
    public static final DoorDecl OFFICE_DOOR_1_DOUBLE_3X3 = regLate(officeDoorScaled(
            "office_door_1_double_3x3", "Office door 1 (3x3)",
            "models/doors/office_door_1_double_3x3.obj",
            "textures/models/doors/office_door_1.png",
            true, 3, 3, 2, 1.5,
            // The 3x3 double uses the same white-panel variants as the single.
            "textures/models/doors/office_door_1_2d4a73.png",
            "textures/models/doors/office_door_1_a39c48.png",
            "textures/models/doors/office_door_1_785e5c.png",
            "textures/models/doors/office_door_1_212121.png")
            .anim("HandleRight", PartAnim.rotate(-90, 0, 1, 0, 1.35, 0, 0, 0F, 1F))
            .anim("HandleLeft", PartAnim.rotate(90, 0, 1, 0, -1.35, 0, 0, 0F, 1F))
            .partSkin("HandleRight", "textures/models/doors/office_door_1.png")
            .partSkin("HandleLeft", "textures/models/doors/office_door_1.png"));

    /** 3x3 red double office door. */
    public static final DoorDecl OFFICE_DOOR_2_DOUBLE_3X3 = regLate(officeDoorScaled(
            "office_door_2_double_3x3", "Office door 2 (3x3)",
            "models/doors/office_door_2_double_3x3.obj",
            "textures/models/doors/office_door_2.png",
            false, 3, 3, 2, 1.5,
            // The 3x3 double uses the same red-leaf variants as the single.
            "textures/models/doors/office_door_2_8c332e.png",
            "textures/models/doors/office_door_2_41474f.png",
            "textures/models/doors/office_door_2_5b8255.png",
            "textures/models/doors/office_door_2_ebb010.png",
            "textures/models/doors/office_door_2_d4d2cf.png",
            "textures/models/doors/office_door_2_212121.png"));

    /** 3x3 brown double office door. */
    public static final DoorDecl OFFICE_DOOR_3_DOUBLE_3X3 = regLate(officeDoorScaled(
            "office_door_3_double_3x3", "Office door 3 (3x3)",
            "models/doors/office_door_3_double_3x3.obj",
            "textures/models/doors/office_door_3.png",
            false, 3, 3, 2, 1.5,
            // The 3x3 double uses the same wood-leaf variants as the single.
            "textures/models/doors/office_door_3_babfba.png",
            "textures/models/doors/office_door_3_b8382c.png",
            "textures/models/doors/office_door_3_4b6982.png",
            "textures/models/doors/office_door_3_212121.png"));

    /**
     * 5x5 Bank Vault Door. The wheel unlocks first, then the leaf and wheel swing 180 degrees
     * around the right-hand hinge and park in open space; the parking-side backplate is deliberately
     * not part of the model. The remaining doorway bulkhead has a flat back at z=0.5 so blocks can be
     * placed directly behind it. The moving hardware is scaled 0.75 against the fixed 3x3 doorway:
     * a 4.5-wide leaf over a 5x5 wall. The door is registered in normal, locked and security
     * forms like the other doors; the security form opens only to a bound Keycard Scanner, the
     * Creative Keycard, or an owner-enabled redstone/gate link.
     */
    public static final DoorDecl CIRCULAR_VAULT_DOOR = regLate(reg(new DoorDecl("circular_vault_door")
            .displayName("Bank Vault Door")
            .footprint(-2, 2, 0, 4, 0, 0).times(200, 200).strength(20F, 3000F)
            // Same movement audio as the existing security doors.
            .sounds(null, SND_GARAGE_MOVE, SND_GARAGE_STOP)
            // The wheel spins first; the hinge swing is the outermost transform for both the
            // leaf and the wheel, so the wheel rides the door to the parked position.
            .anim("Door", PartAnim.rotate(180, 0, 1, 0, -2.5125, 1.7875, -1.05, 0.3F, 1F))
            .anim("Wheel",
                    PartAnim.rotate(180, 0, 1, 0, -2.5125, 1.7875, -1.05, 0.3F, 1F),
                    PartAnim.rotate(360, 0, 0, 1, 0, 1.7875, -1.84, 0F, 0.3F))
            // The leaf follows the hinge rotation. The explicit box is the scaled 4.5-wide disc
            // plus its face hardware; eight slices keep the sweeping AABB close to the door.
            .collisionSplits(8)
            .movingBox("Door", box(-2.27, 0.10, -1.95, 2.27, 4.06, 0.05), 8)
            // Fixed 5x5 doorway bulkhead with a straight 3x3 opening and sharp top corners. The
            // opening ceiling is flush with the block line at y=3.0.
            // The parking-side backplate is gone, so the parked leaf sits in open space behind the hinge.
            .open(box(-2.5, 0, -0.5, -1.5, 5.0, 0.5),
                    box(1.5, 0, -0.5, 2.5, 5.0, 0.5),
                    box(-1.5, 3.0, -0.5, 1.5, 5.0, 0.5),
                    box(-1.5, 0, -0.5, 1.5, 0.10, 0.5))
            // The scaled static hinge column sits in front of the wall, outside the leaf box.
            .open(box(-2.88, 0, -1.38, -2.16, 4.17, -0.72))
            // The 5x5 footprint is the doorway wall only. The former backplate/top-row areas and
            // the park/rail floor are left free for normal block placement. The moving leaf still
            // guards its own sweep while open or moving.
            .modelPath("models/doors/circular_vault_door.obj",
                    "textures/models/doors/circular_vault_door_steel.png")
            .modelOffset(0, 0, 0)
            .modelYaw(0F)
            .renderRadius(11.0)
            .itemGroups("Door", "Wheel")
            .partTexture("Frame", "textures/models/doors/circular_vault_door_steel.png")
            .partTexture("Door", "textures/models/doors/circular_vault_door_steel.png")
            .partTexture("Wheel", "textures/models/doors/circular_vault_door_wheel.png")
            .partTexture("RailOuter", "textures/models/doors/circular_vault_door_rail_outer.png")
            .partTexture("RailInner", "textures/models/doors/circular_vault_door_rail_inner.png")));

    /**
     * 3x3 Shroud Tech artificial gateway. The central 1x2 doorway stays open; a hand click runs the
     * full activation sequence: warning beep, ring power-up, bass drop and thunder, portal open and
     * the open hum. Closing reverses the portal and ring layers.
     */
    public static final DoorDecl SHROUD_GATEWAY = regLate(reg(gatewayInjectorAnims(new DoorDecl("shroud_gateway")
            .displayName("Shroud Tech Artificial Gateway")
            .footprint(-1, 1, 0, 2, 0, 0).times(160, 140).strength(15F, 2000F)
            .modelPath("models/doors/shroud_gateway.obj",
                    "textures/models/doors/shroud_gateway_energy_field.png")
            // The OBJ is mirrored to face -Z; shift it forward so the 1-deep model is centred in
            // the footprint cell. Collision boxes below use the same door-local coordinates.
            .modelOffset(0, 0, -0.183)
            .renderRadius(4.0)
            .partTexture("Frame", "textures/models/doors/shroud_gateway_frame.png")
            .partTexture("Hazard", "textures/models/doors/shroud_gateway_hazard.png")
            .partTexture("Steel", "textures/models/doors/shroud_gateway_steel.png")
            .partTexture("SteelDark", "textures/models/doors/shroud_gateway_steel_dark.png")
            .partTexture("Glass", "textures/models/doors/shroud_gateway_glass.png")
            .partTexture("InjectorLeftBody", "textures/models/doors/shroud_gateway_steel_dark.png")
            .partTexture("InjectorLeftPanel", "textures/models/doors/shroud_gateway_steel.png")
            .partTexture("InjectorLeftCore", "textures/models/doors/shroud_gateway_energy.png")
            .partTexture("InjectorLeftCap", "textures/models/doors/shroud_gateway_steel.png")
            .partTexture("InjectorRightBody", "textures/models/doors/shroud_gateway_steel_dark.png")
            .partTexture("InjectorRightPanel", "textures/models/doors/shroud_gateway_steel.png")
            .partTexture("InjectorRightCore", "textures/models/doors/shroud_gateway_energy.png")
            .partTexture("InjectorRightCap", "textures/models/doors/shroud_gateway_steel.png")
            // Energy and Field groups are generated by the OBJ converter and use the default
            // energy texture above. The item renderer shows only the structural groups.
            .itemGroups("Frame", "Hazard", "Steel", "SteelDark", "Glass",
                    "InjectorLeftBody", "InjectorLeftPanel", "InjectorLeftCore", "InjectorLeftCap",
                    "InjectorRightBody", "InjectorRightPanel", "InjectorRightCore",
                    "InjectorRightCap")
            // Central 1x2 frame, lower feet and the ring support posts.
            .open(box(-0.5, 0, -0.29, -0.4, 2.1, -0.075),
                    box(0.4, 0, -0.29, 0.5, 2.1, -0.075),
                    box(-0.5, 2.0, -0.29, 0.5, 2.1, -0.075),
                    box(-0.4, 0, -0.29, 0.4, 0.03, -0.075),
                    box(-0.9946, 0, -0.29, -0.48, 0.52, -0.075),
                    box(0.48, 0, -0.29, 0.9946, 0.52, -0.075),
                    box(-1.019, 0.52, -0.283, -0.5, 0.793, -0.083),
                    box(0.5, 0.52, -0.283, 1.019, 0.793, -0.083),
                    box(-0.9946, 0, -0.258, -0.9146, 0.58, -0.108),
                    box(0.9146, 0, -0.258, 0.9946, 0.58, -0.108),
                    box(-0.49, 0, -0.083, -0.41, 0.8, 0.317),
                    box(0.41, 0, -0.083, 0.49, 0.8, 0.317),
                    box(-0.46, 2.1, -0.258, 0.46, 2.70, -0.108))
            // The ring's 270-degree outer band. Its lower 90-degree gap stays walkable.
            .open(arcBoxes(1.31, 1.39, 1.5, -0.258, -0.108, 18,
                    -Math.PI / 4, Math.PI * 3 / 2))
            // Opening: beep, ring power-up, bass drop and thunder as the ring completes, then the
            // portal. The client adds the looping hum once the door reaches OPEN.
            // Closing: the portal collapses first, then the ring powers down.
            .soundCue(0, ModSounds.THERMITE_BEEP, true, false)
            .soundCue(13, SND_SHROUD_CHARGE, true, false)
            .soundCue(77, SND_SHROUD_BASS_DROP, true, false)
            .soundCue(77, SND_SHROUD_THUNDER, true, false)
            .soundCue(117, SND_SHROUD_PORTAL, true, false)
            .soundCue(7, SND_SHROUD_PORTAL_CLOSE, false, true)
            .soundCue(73, SND_SHROUD_CHARGE_DOWN, false, true))));

    /**
     * 1x2x1 hinged door. A thin frame wraps a flush 1 px-thick door leaf with silver rear hinges;
     * the leaf swings 90 degrees inward around its left-side hinge axis into the 1-block-deep
     * frame. Sneak + right-clicking the closed front with a block item camouflages the clicked
     * top/bottom half with that block's texture (see HiddenDoorEvents). ModContent registers the
     * three forms after every existing block and item so saved numeric IDs stay put.
     */
    public static final DoorDecl HIDDEN_DOOR = regNewest(new DoorDecl("hidden_door")
            .displayName("Hidden Door")
            .footprint(0, 0, 0, 1, 0, 0).times(30, 30).strength(8F, 1200F)
            // Door leaf follows the hinge rotation; eight slices keep its moving box tight.
            .collisionSplits(8)
            .movingBox("Door", box(-0.4375, 0.0625, -0.5, 0.4375, 1.9375, -0.4375), 8)
            // Fixed frame rails and the left jamb stop stay solid in every state.
            .open(box(-0.5, 0, -0.5, -0.4375, 2, 0.5),
                    box(0.4375, 0, -0.5, 0.5, 2, 0.5),
                    box(-0.4375, 1.9375, -0.5, 0.4375, 2, 0.5),
                    box(-0.4375, 0, -0.5, 0.4375, 0.0625, 0.5),
                    box(0.375, 0.0625, -0.375, 0.4375, 1.9375, 0.5))
            .anim("Door", PartAnim.rotate(90, 0, 1, 0, 0.4375, 0, -0.375, 0F, 1F))
            .anim("DoorHinges", PartAnim.rotate(90, 0, 1, 0, 0.4375, 0, -0.375, 0F, 1F))
            .anim("DoorFrontTop", PartAnim.rotate(90, 0, 1, 0, 0.4375, 0, -0.375, 0F, 1F))
            .anim("DoorFrontBottom", PartAnim.rotate(90, 0, 1, 0, 0.4375, 0, -0.375, 0F, 1F))
            .modelPath("models/doors/hidden_door.obj", "textures/models/doors/hidden_door.png")
            .partTexture("Frame", "textures/models/doors/hidden_door.png")
            .partTexture("FrameFrontTop", "textures/models/doors/hidden_door_dark.png")
            .partTexture("FrameFrontBottom", "textures/models/doors/hidden_door_dark.png")
            .partTexture("DoorFrontTop", "textures/models/doors/hidden_door_dark.png")
            .partTexture("DoorFrontBottom", "textures/models/doors/hidden_door_dark.png")
            .partTexture("Door", "textures/models/doors/hidden_door_dark.png")
            .partTexture("DoorHinges", "textures/models/doors/hidden_door_silver.png"));

    /**
     * 1x2x1 barred gate. A thin near-black leaf carries a 4x4 lattice of intersecting bars inside
     * a 1 px perimeter frame, a solid right-side plate with four bolts and a small recessed
     * keyhole, and two left-side hinge barrels. The whole leaf (frame, bars, plate, keyhole and
     * hinges) swings 90 degrees inward around the left hinge axis. ModContent registers its
     * normal, locked and security forms in DoorDecls.NEWEST order after every existing block and
     * item, so the Hidden Door and all older numeric IDs stay put.
     */
    public static final DoorDecl BARRED_GATE = regNewest(new DoorDecl("barred_gate")
            .displayName("Barred Gate")
            .footprint(0, 0, 0, 1, 0, 0).times(30, 30).strength(8F, 1200F)
            // The whole thin leaf moves; eight slices keep its rotated box tight.
            .collisionSplits(8)
            // Raw OBJ bounds of the Leaf group (frame, bars, plate, bolts and hinge barrels).
            .movingBox("Leaf", box(-0.5, 0, -0.046875, 0.5, 2, 0.046875), 8)
            // The hinge barrels and pivot lie in the leaf panel plane (z = 0), so the gate spins
            // in place on its axis instead of sliding ahead of the fence/bars plane.
            .anim("Leaf", PartAnim.rotate(90, 0, 1, 0, 0.453125, 0, 0, 0F, 1F))
            .anim("Keyhole", PartAnim.rotate(90, 0, 1, 0, 0.453125, 0, 0, 0F, 1F))
            // The raw OBJ is centred on the cell like the Barred Fence pieces, so no model offset
            // is applied; closed gates and adjacent fence panels share the same depth plane.
            .modelPath("models/doors/barred_gate.obj", "textures/models/doors/barred_gate.png")
            .partTexture("Keyhole", "textures/models/doors/barred_gate_keyhole.png")
            // Dedicated cue starts with both opening and closing; its peak lands near the end
            // of the 30-tick swing.
            .sounds(SND_BARRED_GATE, null, null));

    /**
     * 1x2x1 chain-link fence gate. A round tubular steel frame with welded square corners wraps
     * flat inner tension bars, a round middle crossbar, a fine woven diamond chain-link lattice
     * with knuckle loops, and two left-side hinge barrels centred on the panel plane. The whole
     * leaf spins 90 degrees inward around its left hinge axis with the same 30-tick timing and
     * centred placement as the Barred Gate. Adjacent gates of the same facing and variant link into
     * one row and pair into mirrored double doors: each pair hinges on its outer edges and swings
     * inward together when either leaf is clicked, and an odd leftover gate keeps the normal hinge.
     * ModContent registers its normal, locked and security forms in DoorDecls.LATEST order after
     * the barred fence blocks, so every previously saved block and item numeric ID keeps its
     * position.
     */
    public static final DoorDecl CHAIN_LINK_FENCE_GATE = regLatest(new DoorDecl("chain_link_fence_gate")
            .displayName("Chain Link Fence Gate")
            .footprint(0, 0, 0, 1, 0, 0).times(30, 30).strength(8F, 1200F)
            .linkAdjacent().mirrorLinkedHinges()
            // The whole thin panel moves; eight slices keep its rotated box tight.
            .collisionSplits(8)
            // Raw OBJ bounds of the Leaf group (frame, bars, lattice, knuckles and hinge barrels).
            .movingBox("Leaf", box(-0.5, 0, -0.046875, 0.5, 2, 0.046875), 8)
            // Same hinge axis and inward 90-degree swing as the Barred Gate; the hinge barrels
            // and pivot lie in the panel plane (z = 0) so the gate spins in place on its axis.
            .anim("Leaf", PartAnim.rotate(90, 0, 1, 0, 0.453125, 0, 0, 0F, 1F))
            // Raw OBJ is centred on the cell like the Barred Gate and fence panels: no model offset.
            .modelPath("models/doors/chain_link_fence_gate.obj",
                    "textures/models/doors/chain_link_fence_gate.png")
            // Dedicated short chain-link rattle starts with both opening and closing.
            .sounds(SND_CHAIN_LINK_GATE, null, null));

    /**
     * 3x1x1 chain-link fence gate: the Chain Link Fence Gate's round tubular steel frame, flat
     * inner tension bars, fine woven diamond lattice with knuckle loops and left-side hinge
     * barrels extended to three blocks tall for the big fence sets. Two round middle crossbars at
     * the one-third and two-thirds heights brace the taller leaf, with three hinge barrels on the
     * left rail. The whole leaf spins 90 degrees inward around the same panel-plane hinge axis
     * with the same 30-tick timing and centred placement as the other gates. Like the 1x2 gate,
     * adjacent 3 by 1 gates of the same facing and variant open together and pair into mirrored
     * double doors with an odd leftover keeping the normal hinge. ModContent registers its normal,
     * locked and security forms after every chain-link fence block and item, so all previously
     * saved numeric IDs keep their positions.
     */
    public static final DoorDecl CHAIN_LINK_FENCE_GATE_3X1 =
            regAfterFences(new DoorDecl("chain_link_fence_gate_3x1")
                    .displayName("3 by 1 Chain Link Fence Gate")
                    .footprint(0, 0, 0, 2, 0, 0).times(30, 30).strength(8F, 1200F)
                    .linkAdjacent().mirrorLinkedHinges()
                    // The whole thin panel moves; twelve slices keep its rotated box tight.
                    .collisionSplits(12)
                    // Raw OBJ bounds of the Leaf group (frame, bars, lattice, knuckles and hinges).
                    .movingBox("Leaf", box(-0.5, 0, -0.046875, 0.5, 3, 0.046875), 12)
                    // Hinge barrels and pivot lie in the panel plane (z = 0), matching the 1x2 gate.
                    .anim("Leaf", PartAnim.rotate(90, 0, 1, 0, 0.453125, 0, 0, 0F, 1F))
                    // Raw OBJ is centred on the cell like the other gates and fence panels.
                    .modelPath("models/doors/chain_link_fence_gate_3x1.obj",
                            "textures/models/doors/chain_link_fence_gate.png")
                    // Shared short chain-link rattle starts with both opening and closing.
                    .sounds(SND_CHAIN_LINK_GATE, null, null));

    /**
     * 1x1x1 surface vent hatch. A mounted dusty-grey vent frame with a hinged seven-louver grille
     * that swings outward 90 degrees around its vertical hinge axis, staying inside its own cell so
     * it does not clip into neighbouring blocks. Registered after every existing block and item so
     * saved numeric IDs keep their positions. Tooltip: "Pretty sus".
     */
    public static final DoorDecl VENT = regFinal(new DoorDecl("vent")
            .displayName("Vent")
            .footprint(0, 0, 0, 0, 0, 0).times(20, 20).strength(8F, 1200F)
            .collisionSplits(8)
            .movingGroup("Vent_Grille", 8)
            .open(box(-0.5, 0.0, 0.371, -0.445, 1.0, 0.5),
                    box(0.445, 0.0, 0.371, 0.5, 1.0, 0.5),
                    box(-0.445, 0.945, 0.371, 0.445, 1.0, 0.5),
                    box(-0.445, 0.0, 0.371, 0.445, 0.055, 0.5))
            .modelPath("models/doors/vent.obj", "textures/models/doors/vent.png")
            .partTexture("Vent_Frame", "textures/models/doors/vent_frame.png")
            .renderRadius(2.0)
            .soundVolume(1.0F)
            // Water Door's pre-move lever/unlock cue only (no motor loop): open start, close end.
            .soundsOpen(ModSounds.DOOR_VENT, null, null)
            .soundsClose(null, null, ModSounds.DOOR_VENT)
            .anim("Vent_Grille", PartAnim.rotate(-90, 0, 1, 0, 0.435, 0.5, 0.39, 0F, 1F)));

    /**
     * 3x3 QE sliding glass door: the 2x2 QE sliding door model, frame, panels, animation and
     * sounds scaled 1.5x to a 3x3 footprint. It keeps the same default grey-green paint and white
     * repaint skins so the screwdriver cycles between them. Registered after the static Deco Vent
     * so every existing block and item ID keeps its position.
     */
    public static final DoorDecl QE_SLIDING_DOOR_3X3 = regAfterDeco(new DoorDecl("qe_sliding_door_3x3")
            .displayName("QE Sliding Door (3x3)")
            .footprint(0, 2, 0, 2, 0, 0).times(10, 10).strength(25F, 4000F)
            // Both panels follow their scaled model translations. The thin jambs stay static.
            .movingGroup("Left")
            .movingGroup("Right")
            // Scaled 3x3 jambs: 1.5x the 2x2 opening, leaving the centre clear when open.
            .open(box(-0.5, 0, -0.5, -0.3125, 3, 0.5),
                    box(2.3125, 0, -0.5, 2.5, 3, 0.5))
            .openSelectionOnly(box(-0.5, 0, -0.5, 2.5, 0.09375, -0.25))
            .modelPath("models/doors/qe_sliding_door_3x3.obj",
                    "textures/models/doors/qe_sliding_door.png")
            .modelYaw(90F)
            // Scaled geometry: width centre moves to 1.0 (3-cell footprint); depth stays flush.
            .modelOffset(0.53125, 0.001, 1.0)
            // Same grey-green default and white repaint skins as the 2x2 QE sliding door.
            .skins("textures/models/doors/qe_sliding_door.png",
                    "textures/models/doors/qe_sliding_door_white.png")
            // Same shared QE sliding door sounds as the 2x2 door.
            .soundsOpen(null, SND_SLIDING_OPENING, SND_SLIDING_OPENED)
            .soundsClose(null, SND_SLIDING_OPENING, SND_SLIDING_SHUT)
            // 1.5x slide travel of the 2x2 panels.
            .anim("Left", PartAnim.translate(0, 0, 1.425, 0F, 1F))
            .anim("Right", PartAnim.translate(0, 0, -1.425, 0F, 1F)));

    /**
     * 1x2 Porthole Window Door. A new door built on the office-door frame, swing, collision and
     * latch-cue behaviour, carrying the kitchen-door porthole leaf: dark grey panel, one circular
     * steel-ring window with six hex bolts, a light grey kick plate and two outer-edge hinges, with
     * no handle.
     */
    public static final DoorDecl PORTHOLE_WINDOW_DOOR = regAfterSigns(officeDoorSingle(
            "porthole_window_door", "Porthole Window Door",
            "models/doors/porthole_window_door.obj",
            "textures/models/doors/porthole_window_door.png", true));

    /**
     * 2x2 Porthole Window Door (Double). Two mirrored porthole leaves meet in the middle, each
     * with its own ring window, kick plate and outer-edge hinges; same frame, swing and sounds as
     * the double office doors.
     */
    public static final DoorDecl PORTHOLE_WINDOW_DOOR_DOUBLE = regAfterSigns(officeDoorDouble(
            "porthole_window_door_double", "Porthole Window Door (Double)",
            "models/doors/porthole_window_door_double.obj",
            "textures/models/doors/porthole_window_door.png", true));

    /**
     * 3x3 Porthole Window Door (Double 3 by 3). The 2x2 double layout scaled 1.5x to a 3x3
     * footprint, matching the 3x3 office door frame, swing timing and latch sounds.
     */
    public static final DoorDecl PORTHOLE_WINDOW_DOOR_DOUBLE_3X3 = regAfterSigns(officeDoorScaled(
            "porthole_window_door_double_3x3", "Porthole Window Door (Double 3 by 3)",
            "models/doors/porthole_window_door_double_3x3.obj",
            "textures/models/doors/porthole_window_door.png",
            true, 3, 3, 2, 1.5));

    /**
     * 27x14 military telescoping hangar door. A grey portal frame with a 25x12 opening surrounds
     * six leaves (three per side); the outer pair stays fixed at the ends, the middle pair slides
     * one leaf width outward behind it, and the centre pair slides two leaf widths outward behind
     * the others. Each side's three leaves stack inside the frame on staggered depth tracks, so
     * nothing clips through or slides out of the frame. The door uses the existing garage movement
     * loop and stop cues for now; dedicated control logic and sounds can follow separately.
     */
    public static final DoorDecl HANGAR_DOOR = regAfterSigns(hangarDoor());

    private static DoorDecl hangarDoor() {
        final double leafW = 25.0 / 6.0;
        DoorDecl d = new DoorDecl("hangar_door")
                .displayName("Hangar Door")
                .footprint(-13, 13, 0, 13, 0, 0).times(120, 120).strength(15F, 3000F)
                // Static portal frame: two jambs, header and sill, 1 block deep.
                .open(box(-13.5, 0, -0.5, -12.5, 14, 0.5),
                        box(12.5, 0, -0.5, 13.5, 14, 0.5),
                        box(-12.5, 13, -0.5, 12.5, 14, 0.5),
                        box(-12.5, 0, -0.5, 12.5, 1, 0.5),
                        // Outer pair stays fixed at both ends on the front depth layer.
                        box(-12.5, 1.05, -0.31, -2.5 * leafW, 12.75, -0.09),
                        box(2.5 * leafW, 1.05, -0.31, 12.5, 12.75, -0.09))
                // Moving leaves (centre pair deepest, middle pair between the outer pair and centre).
                .movingBox("Leaf_L_Center_Sheet", box(-leafW, 1.05, 0.21, 0.0, 12.75, 0.43))
                .movingBox("Leaf_R_Center_Sheet", box(0.0, 1.05, 0.21, leafW, 12.75, 0.43))
                .movingBox("Leaf_L_Mid_Sheet", box(-2 * leafW, 1.05, -0.05, -leafW, 12.75, 0.17))
                .movingBox("Leaf_R_Mid_Sheet", box(leafW, 1.05, -0.05, 2 * leafW, 12.75, 0.17))
                .modelPath("models/doors/hangar_door.obj", "textures/models/doors/hangar_frame.png")
                .modelOffset(0, 0, 0)
                .modelYaw(0F)
                .renderRadius(24.0)
                .soundVolume(1.0F)
                .sounds(null, SND_GARAGE_MOVE, SND_GARAGE_STOP);
        configureHangarLeaf(d, "L_Outer", 0.0, 0F, 0F);
        configureHangarLeaf(d, "L_Mid", -leafW, 0.5F, 1F);
        configureHangarLeaf(d, "L_Center", -2 * leafW, 0F, 0.5F);
        configureHangarLeaf(d, "R_Center", 2 * leafW, 0F, 0.5F);
        configureHangarLeaf(d, "R_Mid", leafW, 0.5F, 1F);
        configureHangarLeaf(d, "R_Outer", 0.0, 0F, 0F);
        d.partTexture("FrameTrim", "textures/models/doors/hangar_frame_trim.png");
        d.partTexture("Track", "textures/models/doors/hangar_track.png");
        return d;
    }

    private static void configureHangarLeaf(DoorDecl d, String leaf, double dx, float start, float end) {
        d.partTexture("Leaf_" + leaf + "_Sheet", "textures/models/doors/hangar_leaf_sheet.png");
        d.partTexture("Leaf_" + leaf + "_Frame", "textures/models/doors/hangar_leaf_frame.png");
        d.partTexture("Leaf_" + leaf + "_Hardware", "textures/models/doors/hangar_roller.png");
        d.partTexture("Leaf_" + leaf + "_Axles", "textures/models/doors/hangar_bolt.png");
        if (dx == 0.0) return;
        for (String part : new String[]{"Sheet", "Frame", "Hardware", "Axles"}) {
            d.anim("Leaf_" + leaf + "_" + part, PartAnim.translate(dx, 0, 0, start, end));
        }
    }

    private static final Map<Integer, DoorDecl> ROLLER_CURTIN_SIZES = new HashMap<>();

    /**
     * Roller Curtin tile door: a 3x3 roller curtain that extends by one block across and above
     * (up to 12x12). The model is generated for the current footprint by
     * {@link RollerCurtinGeometry}; the pull handle stays centred on the door and the curtain rolls
     * up into the header.
     */
    public static final DoorDecl ROLLER_CURTIN = regAfterSigns(rollerCurtin(3, 3));

    /**
     * 1x2 single-leaf sliding Security Door. A black steel casing with dark reveal strips frames a
     * leaf carrying the Black Mesa SECURITY face (keypad on the viewer's left, flat bolts, flat
     * bottom louver). The leaf slides one block towards local -X (the viewer's right when facing
     * the front) and is clipped at the inner right casing edge; the keypad LED texture swaps from
     * red to green once the door starts opening. The footprint is only the 1x2 doorway, so blocks
     * can be placed directly beside the jamb the leaf retracts behind. Registered after Roller
     * Curtin so every earlier block and item ID keeps its position.
     */
    public static final DoorDecl SECURITY_DOOR = regAfterSigns(new DoorDecl("security_door")
            .displayName("Security Door")
            // Just the 1x2 doorway: the retraction pocket is visual clipping, not a dummy cell.
            .footprint(0, 0, 0, 1, 0, 0).times(30, 30).strength(8F, 1200F)
            // Static casing jambs and head. The leaf itself follows its model translation.
            // Front of the casing (model -Z) sits flush with the cell boundary nearest the player
            // like a vanilla door via modelOffset below; static boxes are shifted by -0.288.
            .open(box(-0.5, 0, -0.5, -0.395, 2, -0.188),
                    box(0.395, 0, -0.5, 0.5, 2, -0.188),
                    box(-0.395, 1.89, -0.5, 0.395, 2, -0.188))
            // Model-space leaf bounds; the outline follows the leaf as it retracts and is clipped.
            .movingBox("Leaf_Front", box(-0.395, 0.01, -0.102, 0.395, 1.89, -0.028))
            .modelPath("models/doors/security_door.obj",
                    "textures/models/doors/security_door_face.png")
            .modelOffset(0, 0, -0.288)
            // Leaf slides 0.83 blocks to local -X and disappears behind the right casing.
            .clipX(-0.415, Double.POSITIVE_INFINITY)
            .partTexture("Casing_Left", "textures/models/doors/security_door_casing.png")
            .partTexture("Casing_Right", "textures/models/doors/security_door_casing.png")
            .partTexture("Casing_Head", "textures/models/doors/security_door_casing.png")
            .partTexture("Casing_Lip_Left", "textures/models/doors/security_door_casing_edge.png")
            .partTexture("Casing_Lip_Right", "textures/models/doors/security_door_casing_edge.png")
            .partTexture("Casing_Lip_Head", "textures/models/doors/security_door_casing_edge.png")
            .partTexture("Reveal_Left", "textures/models/doors/security_door_reveal.png")
            .partTexture("Reveal_Right", "textures/models/doors/security_door_reveal.png")
            .partTexture("Reveal_Head", "textures/models/doors/security_door_reveal.png")
            .partTexture("Leaf_Core", "textures/models/doors/security_door_leaf_edge.png")
            .partTexture("Leaf_Front", "textures/models/doors/security_door_face.png")
            .partTexture("Leaf_Back", "textures/models/doors/security_door_face.png")
            // Keypad LED: red while closed, green while the door is open.
            .partTextureOpen("Leaf_Front", "textures/models/doors/security_door_face_open.png")
            .partTextureOpen("Leaf_Back", "textures/models/doors/security_door_face_open.png")
            // Shared sliding-door sounds as a placeholder until dedicated cues exist.
            .soundsOpen(null, SND_SLIDING_OPENING, SND_SLIDING_OPENED)
            .soundsClose(null, SND_SLIDING_OPENING, SND_SLIDING_SHUT)
            .anim("Leaf_Core", PartAnim.translate(-0.83, 0, 0, 0F, 1F))
            .anim("Leaf_Front", PartAnim.translate(-0.83, 0, 0, 0F, 1F))
            .anim("Leaf_Back", PartAnim.translate(-0.83, 0, 0, 0F, 1F)));

    /**
     * 2x2 double sliding Security Door with two mirrored leaves that meet in the middle and slide
     * apart into the outer casings. The viewer's left leaf slides towards local +X and the viewer's
     * right leaf towards local -X, each 0.915 blocks (half the inner casing opening), clipped at the
     * outer casing inner edges. Only the viewer's left leaf carries a keypad (on its left edge from
     * the front and its right edge from behind); the right leaf uses plain no-keypad face copies,
     * so each face has a single keypad. The double faces paint out the bolts along the central
     * meeting edges, keep the wordmark readable on the mirrored copies, and swap the keypad leaf
     * from red to green LEDs when opening. No dummy pocket cells are part of the footprint.
     * Registered after the single door so every earlier block and item ID keeps its position.
     */
    public static final DoorDecl SECURITY_DOOR_DOUBLE = regAfterSigns(new DoorDecl("security_door_double")
            .displayName("Security Door (Double)")
            // 2x2 doorway: core cell is the viewer's right column, the second column is +X.
            .footprint(0, 1, 0, 1, 0, 0).times(30, 30).strength(8F, 1200F)
            // Static outer casing jambs and head; there is no centre mullion. Shifted with the
            // model offset below so the front of the casing sits on the side of the block nearest
            // the player, like a vanilla door.
            .open(box(-0.5, 0, -0.5, -0.395, 2, -0.188),
                    box(1.395, 0, -0.5, 1.5, 2, -0.188),
                    box(-0.395, 1.89, -0.5, 1.395, 2, -0.188))
            // One collision box per leaf; each follows its own outward slide and clip.
            .movingBox("Leaf_Right_Front", box(-0.395, 0.01, -0.102, 0.5, 1.89, -0.028))
            .movingBox("Leaf_Left_Front", box(0.5, 0.01, -0.102, 1.395, 1.89, -0.028))
            .modelPath("models/doors/security_door_double.obj",
                    "textures/models/doors/security_door_face.png")
            .modelOffset(0, 0, -0.288)
            // Leaves slide outwards and disappear behind both outer casings.
            .clipX(-0.415, 1.415)
            .partTexture("Casing_Left", "textures/models/doors/security_door_casing.png")
            .partTexture("Casing_Right", "textures/models/doors/security_door_casing.png")
            .partTexture("Casing_Head", "textures/models/doors/security_door_casing.png")
            .partTexture("Casing_Lip_Left", "textures/models/doors/security_door_casing_edge.png")
            .partTexture("Casing_Lip_Right", "textures/models/doors/security_door_casing_edge.png")
            .partTexture("Casing_Lip_Head", "textures/models/doors/security_door_casing_edge.png")
            .partTexture("Reveal_Left", "textures/models/doors/security_door_reveal.png")
            .partTexture("Reveal_Right", "textures/models/doors/security_door_reveal.png")
            .partTexture("Reveal_Head", "textures/models/doors/security_door_reveal.png")
            .partTexture("Leaf_Left_Core", "textures/models/doors/security_door_leaf_edge.png")
            .partTexture("Leaf_Right_Core", "textures/models/doors/security_door_leaf_edge.png")
            // Only the viewer's left leaf keeps a keypad, on both its front (left edge) and back
            // (right edge from behind). The right leaf uses plain no-keypad copies. All double
            // faces have the inner-edge bolts painted out along the centre seam.
            .partTexture("Leaf_Left_Front", "textures/models/doors/security_door_face_double.png")
            .partTexture("Leaf_Left_Back", "textures/models/doors/security_door_face_double_mirror.png")
            .partTexture("Leaf_Right_Front", "textures/models/doors/security_door_face_double_mirror_plain.png")
            .partTexture("Leaf_Right_Back", "textures/models/doors/security_door_face_double_plain.png")
            // Keypad LED: red while closed, green while the door is open. The right leaf has no
            // keypad, so its plain face stays the same in both states.
            .partTextureOpen("Leaf_Left_Front", "textures/models/doors/security_door_face_double_open.png")
            .partTextureOpen("Leaf_Left_Back", "textures/models/doors/security_door_face_double_mirror_open.png")
            // Shared sliding-door sounds as a placeholder until dedicated cues exist.
            .soundsOpen(null, SND_SLIDING_OPENING, SND_SLIDING_OPENED)
            .soundsClose(null, SND_SLIDING_OPENING, SND_SLIDING_SHUT)
            .anim("Leaf_Left_Core", PartAnim.translate(0.915, 0, 0, 0F, 1F))
            .anim("Leaf_Left_Front", PartAnim.translate(0.915, 0, 0, 0F, 1F))
            .anim("Leaf_Left_Back", PartAnim.translate(0.915, 0, 0, 0F, 1F))
            .anim("Leaf_Right_Core", PartAnim.translate(-0.915, 0, 0, 0F, 1F))
            .anim("Leaf_Right_Front", PartAnim.translate(-0.915, 0, 0, 0F, 1F))
            .anim("Leaf_Right_Back", PartAnim.translate(-0.915, 0, 0, 0F, 1F)));

    /**
     * 3x3 double sliding Security Door: the 2x2 double layout scaled 1.5x to a three-wide,
     * three-high footprint with matching casing, leaves, 1.3725-block outward travel, clipping
     * and collision. Only the viewer's left leaf keeps the keypad, using the same seam-cleaned
     * double faces with plain no-keypad copies on the right leaf and the red/green LED swap on the
     * keypad leaf. Registered after the 2x2 double so every earlier block and item ID keeps its
     * position.
     */
    public static final DoorDecl SECURITY_DOOR_DOUBLE_3X3 = regAfterSigns(new DoorDecl("security_door_double_3x3")
            .displayName("Security Door (Double 3 by 3)")
            // 3x3 doorway: core cell is the viewer's right column, columns +1 and +2 continue left.
            .footprint(0, 2, 0, 2, 0, 0).times(30, 30).strength(8F, 1200F)
            // Scaled outer casing jambs and head; there is no centre mullion. Shifted with the
            // model offset below so the front of the casing sits on the side of the block nearest
            // the player, like a vanilla door.
            .open(box(-0.5, 0, -0.5, -0.3425, 3, -0.032),
                    box(2.3425, 0, -0.5, 2.5, 3, -0.032),
                    box(-0.3425, 2.835, -0.5, 2.3425, 3, -0.032))
            // Scaled one-box-per-leaf collision; each follows its own slide and outward clip.
            .movingBox("Leaf_Right_Front", box(-0.3425, 0.015, -0.153, 1.0, 2.835, -0.042))
            .movingBox("Leaf_Left_Front", box(1.0, 0.015, -0.153, 2.3425, 2.835, -0.042))
            .modelPath("models/doors/security_door_double_3x3.obj",
                    "textures/models/doors/security_door_face.png")
            .modelOffset(0, 0, -0.182)
            // Leaves slide 1.3725 blocks outwards and disappear behind both outer casings.
            .clipX(-0.3725, 2.3725)
            .partTexture("Casing_Left", "textures/models/doors/security_door_casing.png")
            .partTexture("Casing_Right", "textures/models/doors/security_door_casing.png")
            .partTexture("Casing_Head", "textures/models/doors/security_door_casing.png")
            .partTexture("Casing_Lip_Left", "textures/models/doors/security_door_casing_edge.png")
            .partTexture("Casing_Lip_Right", "textures/models/doors/security_door_casing_edge.png")
            .partTexture("Casing_Lip_Head", "textures/models/doors/security_door_casing_edge.png")
            .partTexture("Reveal_Left", "textures/models/doors/security_door_reveal.png")
            .partTexture("Reveal_Right", "textures/models/doors/security_door_reveal.png")
            .partTexture("Reveal_Head", "textures/models/doors/security_door_reveal.png")
            .partTexture("Leaf_Left_Core", "textures/models/doors/security_door_leaf_edge.png")
            .partTexture("Leaf_Right_Core", "textures/models/doors/security_door_leaf_edge.png")
            // Seam-cleaned double faces: keypad on the left leaf only, plain copies on the right.
            .partTexture("Leaf_Left_Front", "textures/models/doors/security_door_face_double.png")
            .partTexture("Leaf_Left_Back", "textures/models/doors/security_door_face_double_mirror.png")
            .partTexture("Leaf_Right_Front", "textures/models/doors/security_door_face_double_mirror_plain.png")
            .partTexture("Leaf_Right_Back", "textures/models/doors/security_door_face_double_plain.png")
            // Keypad LED: red while closed, green while the door is open (left leaf only).
            .partTextureOpen("Leaf_Left_Front", "textures/models/doors/security_door_face_double_open.png")
            .partTextureOpen("Leaf_Left_Back", "textures/models/doors/security_door_face_double_mirror_open.png")
            // Shared sliding-door sounds as a placeholder until dedicated cues exist.
            .soundsOpen(null, SND_SLIDING_OPENING, SND_SLIDING_OPENED)
            .soundsClose(null, SND_SLIDING_OPENING, SND_SLIDING_SHUT)
            .anim("Leaf_Left_Core", PartAnim.translate(1.3725, 0, 0, 0F, 1F))
            .anim("Leaf_Left_Front", PartAnim.translate(1.3725, 0, 0, 0F, 1F))
            .anim("Leaf_Left_Back", PartAnim.translate(1.3725, 0, 0, 0F, 1F))
            .anim("Leaf_Right_Core", PartAnim.translate(-1.3725, 0, 0, 0F, 1F))
            .anim("Leaf_Right_Front", PartAnim.translate(-1.3725, 0, 0, 0F, 1F))
            .anim("Leaf_Right_Back", PartAnim.translate(-1.3725, 0, 0, 0F, 1F)));

    /**
     * Screwdriver skin variants shared by the Facility Door family. The default
     * facility_door.png keeps the warm off-white painted leaf; each alternate atlas recolours
     * only that tile to a Roller Curtin finish, in the Roller Curtin order: grey-blue (0x85949E),
     * red, yellow, blue, green, black and orange. The steel casing, kick plates, trim, rubber
     * gasket and glass stay the same on every finish.
     */
    private static final String[] FACILITY_DOOR_SKIN_VARIANTS = {
            "textures/models/doors/facility_door_grey_blue.png",
            "textures/models/doors/facility_door_red.png",
            "textures/models/doors/facility_door_yellow.png",
            "textures/models/doors/facility_door_blue.png",
            "textures/models/doors/facility_door_green.png",
            "textures/models/doors/facility_door_black.png",
            "textures/models/doors/facility_door_orange.png"
    };

    /**
     * 1x2 Facility Door. A painted single-leaf swing door in the default warm off-white finish,
     * in a brushed stainless frame with a stepped inner lip and dark gasket, a smooth-noise steel
     * kick plate with folded top lip on both faces, and a narrow vertical clear glass vision panel
     * beside the latch edge. Built on the standard office-door helper: right-jamb hinge, 30-tick
     * swing toward the front, latch sounds, normal/locked/security forms and clickable threshold
     * selection. The screwdriver cycles eight finishes: default off-white plus the seven Roller
     * Curtin paint colours (grey-blue, red, yellow, blue, green, black and orange).
     */
    public static final DoorDecl FACILITY_DOOR = regAfterSigns(officeDoorSingle(
            "facility_door", "Facility Door",
            "models/doors/facility_door.obj",
            "textures/models/doors/facility_door.png", true,
            FACILITY_DOOR_SKIN_VARIANTS));

    /**
     * 2x2 Facility Door (Double). Two mirrored painted leaves with their vision panels near the
     * centre meeting edge, meeting dark rubber seals, matching kick plates and the same stainless
     * frame around the full opening; uses the standard double office-door swing and collision.
     * The screwdriver cycles eight finishes: default off-white plus the seven Roller Curtin paint
     * colours (grey-blue, red, yellow, blue, green, black and orange).
     */
    public static final DoorDecl FACILITY_DOOR_DOUBLE = regAfterSigns(officeDoorDouble(
            "facility_door_double", "Facility Door (Double)",
            "models/doors/facility_door_double.obj",
            "textures/models/doors/facility_door.png", true,
            FACILITY_DOOR_SKIN_VARIANTS));

    /**
     * 3x3 Facility Door (Double 3 by 3). The 2x2 double layout scaled 1.5x to a three-wide,
     * three-high footprint, matching the 3x3 office-door frame, swing timing and latch sounds.
     * The screwdriver cycles eight finishes: default off-white plus the seven Roller Curtin paint
     * colours (grey-blue, red, yellow, blue, green, black and orange).
     */
    public static final DoorDecl FACILITY_DOOR_DOUBLE_3X3 = regAfterSigns(officeDoorScaled(
            "facility_door_double_3x3", "Facility Door (Double 3 by 3)",
            "models/doors/facility_door_double_3x3.obj",
            "textures/models/doors/facility_door.png",
            true, 3, 3, 2, 1.5,
            FACILITY_DOOR_SKIN_VARIANTS));

    /** Largest supported Roller Curtin width and height in blocks. */
    public static final int ROLLER_CURTIN_MAX_WIDTH = RollerCurtinGeometry.MAX_WIDTH;
    public static final int ROLLER_CURTIN_MAX_HEIGHT = RollerCurtinGeometry.MAX_HEIGHT;

    /**
     * The Roller Curtin declaration for a width and height in blocks. Sizes are clamped to 3..12
     * and cached, so the base 3x3 entry and every grown door share the same instances.
     */
    public static DoorDecl rollerCurtin(int width, int height) {
        int w = RollerCurtinGeometry.clampWidth(width);
        int h = RollerCurtinGeometry.clampHeight(height);
        int key = (w << 8) | h;
        synchronized (ROLLER_CURTIN_SIZES) {
            DoorDecl d = ROLLER_CURTIN_SIZES.get(key);
            if (d == null) {
                d = buildRollerCurtin(w, h);
                ROLLER_CURTIN_SIZES.put(key, d);
            }
            return d;
        }
    }

    private static DoorDecl buildRollerCurtin(int width, int height) {
        int minX = RollerCurtinGeometry.minX(width);
        int maxX = RollerCurtinGeometry.maxX(width);
        double halfW = width / 2.0;
        double cx = (minX + maxX) / 2.0;
        double top = height;
        DoorDecl d = new DoorDecl("roller_curtin")
                .displayName("Roller Curtin")
                .footprint(minX, maxX, 0, height - 1, 0, 0)
                .times(70, 70)
                .strength(10F, 600F)
                // Residual frame: slim header bar and the two 1 px guide channels.
                .open(box(cx - halfW, top - 0.16, -0.36, cx + halfW, top, -0.15),
                        box(cx - halfW, 0, -0.345, cx - halfW + 0.0625, top - 0.16, -0.15),
                        box(cx + halfW - 0.0625, 0, -0.345, cx + halfW, top - 0.16, -0.15))
                // The whole curtain recedes upward; clipping at the door top shortens the box as it rises.
                .movingBox("Curtain_Slats", box(cx - halfW, 0, -0.405, cx + halfW, top, -0.12))
                .modelPath("models/doors/roller_curtin.obj", "textures/models/doors/roller_curtin_frame.png")
                // Clip at the header underside: slats roll up behind the header and the rail rests there.
                .clipY(Double.NEGATIVE_INFINITY, RollerCurtinGeometry.clipTop(height))
                .soundVolume(1.0F)
                .sounds(null, SND_GARAGE_MOVE, SND_GARAGE_STOP);
        // The mesh is generated per footprint (RollerCurtinGeometry) rather than read from an OBJ file.
        d.model = null;
        d.runtimeModel = true;
        PartAnim rollUp = PartAnim.translate(0, RollerCurtinGeometry.travel(height), 0, 0F, 1F);
        for (String group : RollerCurtinGeometry.MOVING_GROUPS) d.anim(group, rollUp);
        // Screwdriver skins: default grey-blue plus red, yellow, blue, green, black and orange.
        // The painted parts (slats, lips, frame/rail and fascia) swap texture; the dark gasket and
        // the bare metal handle stay the same on every skin.
        String[] skinSuffix = {"", "_red", "_yellow", "_blue", "_green", "_black", "_orange"};
        String[] bodies = new String[skinSuffix.length];
        String[] lips = new String[skinSuffix.length];
        String[] frames = new String[skinSuffix.length];
        String[] fascias = new String[skinSuffix.length];
        for (int i = 0; i < skinSuffix.length; i++) {
            String base = "textures/models/doors/roller_curtin" + skinSuffix[i];
            bodies[i] = base + "_body.png";
            lips[i] = base + "_lip.png";
            frames[i] = base + "_frame.png";
            fascias[i] = base + "_fascia.png";
        }
        d.partSkin("Curtain_Slats", bodies);
        d.partSkin("Curtain_Lips", lips);
        d.partSkin("Frame", frames);
        d.partSkin("Curtain_Rail", frames);
        d.partSkin("Fascia", fascias);
        d.partTexture("Seal", "textures/models/doors/roller_curtin_gasket.png");
        d.partTexture("Curtain_Core", "textures/models/doors/roller_curtin_gasket.png");
        d.partTexture("Curtain_Handle", "textures/models/doors/roller_curtin_handle.png");
        return d;
    }

    private DoorDecls() {
    }
}
