# Credits

NTM Doors is a standalone Minecraft 1.12.2 Forge port of the door system,
security equipment and concrete building set from HBM's Nuclear Tech Mod, plus
original NTM Doors security devices and the HL Blocks set.

This file is the readable credit roll. `NOTICE` is the legal attribution file
with paths and license terms; `docs/licensing.md` records the audit and the
remaining third-party asset exceptions.

## Project team

| Name | Contribution |
|---|---|
| **Kyron04** | Lead developer and project owner. Original NTM Doors code and assets, security equipment, concrete integration, models, release work. |
| **Neorussia** | HL Blocks project, Builder's Choice Concrete Deco Block port and HL1 Blacks. |
| **Yordi111** | Initial port of NTM Doors. |

## Upstream projects and material

| Project or creator | License | Used for |
|---|---|---|
| **HBM's Nuclear Tech Mod** — HBM (Bobcat) and contributors | GPL-3.0 | The 16 ported multiblock doors, their models, textures, door movement sounds, geometry, animation dimensions and behaviour; the transition seal from `seal.dae`; the screwdriver tool and texture-swapping behaviour; the HBM-style door item renderer. |
| **HBM's Nuclear Tech Mod Community Edition (NTM CE)** — Warfactory-Official and contributors | GPL-3.0 (README also says GPL-3.0 / LGPL-3.0) | Concrete textures, block names, metadata order, material values, recipe layout and Über Concrete decay. |
| **HL Blocks** — Neorussia | LGPL-3.0 | HL block textures, models, block definitions, crate stacking and shift-scroll cycling. |
| **aquinn** | CC0 1.0 | `sounds/speaker/facility.ogg`, derived from "Sirens and Alarm Noise". |
| **Valve Corporation / Portal 2** | Third-party; see `NOTICE` | `sounds/emancipation/fizzler_*.ogg`, `disintegrate.ogg` and `sounds/doors/door_chain_link_gate.ogg`, converted from Portal 2 assets obtained from the public `sourcesounds/portal2` library. |
| **Valve Corporation / Crowbar Collective** | Third-party; see `NOTICE` | Shroud Gateway charge, thunder and portal cues, converted from Black Mesa and Portal 2 sources under `sounds/doors/door_shroud_*.ogg` (the portal hum and bass drop are original project audio); Security Door closed/open face textures decoded from Black Mesa `metal/metal_security_doorb.vtf` and `metal/metal_security_doorb_open.vtf` (`textures/models/doors/security_door_face.png`, `security_door_face_open.png`) and their six double-door derivations (`security_door_face_double.png`, `security_door_face_double_open.png`, `security_door_face_double_mirror.png`, `security_door_face_double_mirror_open.png`, `security_door_face_double_plain.png`, `security_door_face_double_mirror_plain.png`), which paint out the inner-seam bolts, remove the keypad on the plain right-leaf copies and mirror the left-leaf back. |
| **jeremayjimenez** and **8footdino_on_scratch** | Third-party; see `NOTICE` | Speaker alarm source audio supplied to the project (`air_raid.ogg`, `industrial.ogg`, `eas.ogg`). |
| **Supplied Barred Gate audio** (`steal-bar-door-close.mp3`) | Third-party; see `NOTICE` | Barred Gate open/close cue supplied to the project, converted to `sounds/doors/door_barred_gate.ogg`; no separate license or creator credit recorded. |

## Ported and original content

### Ported from HBM's Nuclear Tech Mod

The following doors are HBM-derived:

`vault_door`, `sliding_blast_door`, `qe_sliding_door`, `qe_sliding_panel`,
`fire_door`, `secure_access_door`, `sliding_seal_door`, `round_airlock_door`,
`silo_hatch`, `silo_hatch_large`, `cargo_door`, `large_vehicle_door`,
`qe_containment`, `blast_door`, `water_door`, `transition_seal`.

Their OBJ models, model textures, door movement sounds, geometry, animation
dimensions, timings, clipping and behaviour are ported from HBM. The shared door
movement sounds are used by every door, including the original NTM Doors doors.
`door_latch.ogg` is project-supplied. `door_vent.ogg` is a 0.9 s edited derivative
of the HBM-derived `door_lever.ogg`, built by `source-art/vent/audio/build_vent_audio.ps1`.

The screwdriver tool and its texture-swapping behaviour are HBM-derived. The
door-binding logic around the screwdriver is original NTM Doors work. The
HBM-style door item renderer is the reference behaviour; the 1.12.2
implementation is original code.

### Ported from NTM CE

The concrete building set: plain, smooth, 16 dyed, Builder's Choice, concrete
bricks, pillar, rebar, asbestos, Über Concrete and Moldy Debris. The port uses
NTM CE's textures, block names, metadata order, material values, recipe layout
and Über Concrete decay behaviour.

Builder's Choice is the HBM/NTM `concrete_colored_ext` family, not a separate
mod. Neorussia ported that family into NTM Doors. See `docs/licensing.md` for
the audit note.

### Original to NTM Doors

- The Test Door, Blast Shutter, Office Doors (including the double and 3x3
  variants), Porthole Window Doors (single, double and 3x3 double), Hangar Door, Roller Curtin,
  Security Door, Facility Door, Bank Vault Door,
  Hidden Door, Barred Gate, Chain Link Fence Gate, 3 by 1 Chain Link
  Fence Gate, Barred Fence set, Chain Link Fence set (including the T junctions and four-way
  junctions), Razor Wire, Safety Signs and Shroud Tech Artificial Gateway models and
  textures. The Porthole Window Door leaf models and shared 64x128 atlas are generated by
  `source-art/porthole-doors/build_porthole_doors.ps1`; their Frame groups reuse the matching
  Office Door models. The Hangar Door 27-group OBJ model and seven per-group textures are
  generated by `source-art/hangar-door/build_hangar_door.ps1`. Their shared door movement sounds
  are HBM-derived; `door_latch.ogg` is project-supplied.
  The Barred Gate Blockbench source, conversion script and two 16x16 textures in
  `source-art/barred-gate/` are original NTM Doors work as well, as are the Barred Fence set's
  Blockbench source, conversion script and runtime models in `source-art/barred-fence/`, the
  Chain Link Fence Gate Blockbench source, conversion script and 16x16 dark silver texture in
  `source-art/chain-link-fence-gate/`, the 3 by 1 Chain Link Fence Gate workshop source, converter
  and runtime model in `source-art/chain-link-fence-gate-3x1/`, and the Chain Link Fence set's
  preview source, conversion script and runtime models in `source-art/chain-link-fence/`.
  The Black Mesa Approved Armor Cage and Armor Cage Ramp models and 13 generated 16x16 textures
  are original NTM Doors work as well, along with their Blockbench source, workshop export,
  preview source, conversion script and verification script in `source-art/armor-cage/`.
  `door_armor_cage_open.ogg` and `door_armor_cage_close.ogg` are edited 3.0 s derivatives of the
  HBM-derived sliding door movement sounds, built by `source-art/armor-cage/audio/`.
  The Roller Curtin tile-door runtime mesh and generated saddle-noise textures are original NTM
  Doors work (`source-art/roller-curtin/`). The Security Door family's single, double 2x2 and
  double 3x3 models, preview template, Blockbench review source, conversion script and four
  generated 16x16 noise tiles are original NTM Doors work (`source-art/security-door/`); its two
  decoded Black Mesa door-face textures and the six double-door derivations of them are
  third-party and documented below. The Facility Door family's single 1x2, double 2x2 and double
  3x3 swing-door models, preview-workshop template, conversion script and eight shared 64x32
  atlases of seven generated 16x16 tiles each (default off-white plus seven paint-tile recolours
  matching the Roller Curtin finishes) are original NTM Doors work (`source-art/facility-door/`);
  the corridor photo used as a visual reference is not included. The Reinforced Glass (legacy registry name
  `bulletproof_glass`) and Reinforced Glass Slab block models, runtime dynamic
  `BulletproofGlassModel` / `ReinforcedGlassSlabModel`, blockstates and item models, generated
  64x64 wire-grid glass and 16x16 frame textures are original NTM Doors work
  (`source-art/bulletproof-glass/`); GregTech's tempered-glass culling/CTM
  approach and Black Mesa's `glass/unbreakable` security-window texture were visual and
  implementation references only, and no GregTech or Black Mesa files are included.
  The Razor Wire model, Blockbench project, two 16x16 textures, preview image and conversion
  script in `source-art/razor-wire/` are original procedural NTM Doors work; Industrial Renewal
  was visual reference only and no Industrial Renewal files, geometry or textures are included.
  The Safety Sign procedural generator, preview sheet, runtime single-quad flat face OBJ, fourteen
  260x200 face textures (rounded-keyline faces plus the WARNING yellow/black face, DANGER
  white-card/black-header red-oval face, NOTICE framed-white-card/blue-header face, EMERGENCY red
  caution-stripe plate and the seven headerless BLUE/YELLOW/ORANGE/GREEN/BLACK/RED/WHITE colour
  plates), the runtime Open Sans Bold body glyph atlas and metrics
  (`body_font.png`/`body_font.txt`) and fourteen 64x64 flat item icons in `source-art/signage/`
  are original NTM Doors work; ISO 3864-2/3864-4, ANSI Z535 and the project-supplied CAUTION,
  WARNING, DANGER, NOTICE and EMERGENCY references were colour, layout and proportion references
  only. Header words, body glyphs and preview captions are rasterized from Open Sans Bold and
  Open Sans ExtraBold for WARNING, DANGER, NOTICE and EMERGENCY (Copyright
  2020 The Open Sans Project Authors, SIL OFL 1.1, https://github.com/googlefonts/opensans); the
  font files and `OFL.txt` live only in `source-art/signage/fonts/` and are not packaged in the
  jar.
- The Shroud Gateway's generated portal hum and bass-drop clips.
- The supplied Void Keycard, IDEA Keycard, Cognitive Relay Key, Extraction
  Relay Key, Wraith Helmet, Wraith Chestplate, Wraith Leggings and Wraith Boots sprites.
- Keycards, biometric identity cards, keycard scanners, keycard programmers,
  the Keycard Reverse Engineering Station, keypads and the keypad model,
  safes, monitors and terminals, motion sensors, Redstone Gates, relay keys,
  the Emancipation Grill, the Security Shroud, the Thermite Charge, the
  Documents Folder and the Notepad. The Wraith Helmet model, Blockbench source,
  conversion scripts and generated placeholder armor-layer atlas, the Wraith
  Chestplate model, Blockbench source, conversion script and baked armor-layer
  atlas, plus the Wraith Leggings and Wraith Boots items and their generated
  placeholder armor layers, are original NTM Doors work as well.
- The keycard, scanner, biometric, keypad, safe, monitor and security logic.
- The screwdriver's door-binding logic and keypad integration.
- The concrete integration code, HL Blocks integration code and all other code
  not listed as third-party above.

### Third-party art and audio

The Emancipation Grill, Aperture Science Keycard and monitor wallpapers are
original project assets inspired by Portal, Half-Life and Black Mesa. They are
not extracted game assets. Portal 2, Half-Life, Black Mesa and Aperture Science
are properties of Valve Corporation and their respective owners; no
endorsement is implied.

The Security Door's two 256x512 face textures (`security_door_face.png` and
`security_door_face_open.png`) are decoded Black Mesa game textures from
`metal/metal_security_doorb.vtf` and `metal/metal_security_doorb_open.vtf`
(Crowbar Collective / Valve Corporation). The six double-door copies
(`security_door_face_double.png`, `security_door_face_double_open.png`,
`security_door_face_double_mirror.png`, `security_door_face_double_mirror_open.png`,
`security_door_face_double_plain.png` and `security_door_face_double_mirror_plain.png`)
are derived from those decoded textures by the build script: the `_double` copies
paint metal over the bolts along the inner meeting edge, the `_plain` copies also
paint out the keypad for the no-keypad right leaf, and the `_double_mirror` copies
flip the cleaned images horizontally (keeping the wordmark readable) so the left
leaf's keypad and bolts sit on its outer edges. They are not original project
assets and are excluded from the GPL-3.0-only grant; the door models and their
four generated 16x16 noise tiles are original. See `NOTICE`.

The Portal 2 sounds (fizzlers, disintegration and the chain-link gate cue) and the two credited
speaker-alarm sources are third-party material and are not claimed under the project's
GPL-3.0-only grant. See `NOTICE` for the exact files and `docs/licensing.md` for the
remaining work needed for a fully GPL-3.0-only jar.

Safety sign header words, the runtime body glyph atlas and preview captions are rasterized from
**Open Sans Bold**, and **Open Sans ExtraBold** for the WARNING, DANGER, NOTICE and EMERGENCY words
(Copyright
2020 The Open Sans Project Authors), under the SIL Open Font License 1.1. The font files and
license are kept source-art-only in `source-art/signage/fonts/`; the fonts themselves are not in the
jar, only the rasterized textures and body glyph atlas/metrics. Open Sans is not affiliated with
NTM Doors; no endorsement is implied.

## License

Copyright (C) 2026 Kyron04 and the NTM Doors contributors.

NTM Doors is licensed under the GNU General Public License, version 3 only
(GPL-3.0-only). See [`LICENSE`](LICENSE).

The HL Blocks assets are used under the GNU Lesser General Public License,
version 3 (LGPL-3.0). See [`LICENSES/LGPL-3.0.txt`](LICENSES/LGPL-3.0.txt).

Third-party assets remain under their own terms. See [`NOTICE`](NOTICE).

## No endorsement

NTM Doors is not affiliated with or endorsed by HBM, Warfactory-Official, Valve
Corporation, or the creators of Half-Life, Black Mesa, Portal 2, Windows or
SCP. All names and marks remain the property of their respective owners.
