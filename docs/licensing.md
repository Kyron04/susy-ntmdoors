# Licensing audit

This document records the repository's licensing position, the ported and
original content, and the third-party assets that are not covered by the
project's GPL-3.0-only grant.

Audit date: 2026-12-17.

## Project license

NTM Doors is licensed under the **GNU General Public License, version 3 only**
(`GPL-3.0-only`). The full text is in [`LICENSE`](../LICENSE). New Java files
carry the SPDX header:

```java
// SPDX-License-Identifier: GPL-3.0-only
```

The project was previously distributed under `LGPL-3.0-only`. That change was
made because the project contains material derived from HBM's Nuclear Tech Mod
and NTM CE, whose `LICENSE` files are GPL-3.0. A combined work containing
GPL-3.0 material must be distributed under GPL-3.0 terms. GPL-3.0 is compatible
with the LGPL-3.0 HL Blocks assets, which remain available under LGPL-3.0.

### Relicensing and contributor rights

The project owner relicensed the code and assets he controls to
`GPL-3.0-only` for the combined work. Yordi111 and Neorussia are credited for
their contributions. The GPL-3.0-only distribution does not revoke any rights
those contributors granted to recipients under the previous LGPL-3.0 terms; if
a contribution was submitted under LGPL-3.0, recipients may continue to rely on
that grant for that contribution. Anyone who believes their contribution was
relicensed without permission should contact the project owner so the file can
be identified and the license clarified.

## License matrix

| Component | License | Source | Notes |
|---|---|---|---|
| NTM Doors original code and original assets | GPL-3.0-only | This repository | Includes the keycard, scanner, biometric, keypad, safe, monitor, motion-sensor, Emancipation Grill, Keycard Reverse Engineering Station and Security Shroud systems. |
| HBM's Nuclear Tech Mod material | GPL-3.0 | https://github.com/HbmMods/Hbm-s-Nuclear-Tech-GIT | HBM's `LICENSE` file is GPL-3.0; its README says LGPL-3.0. The stricter GPL-3.0 is applied here. |
| NTM CE material | GPL-3.0 | https://github.com/Warfactory-Official/Hbm-s-Nuclear-Tech-CE | NTM CE's `LICENSE` file is GPL-3.0; its README says GPL-3.0 / LGPL-3.0. The stricter GPL-3.0 is applied here. |
| HL Blocks assets | LGPL-3.0 | Neorussia's HL Blocks project | Compatible with the GPL-3.0 combined work. Text in `LICENSES/LGPL-3.0.txt`. |
| aquinn, "Sirens and Alarm Noise" | CC0 1.0 | OpenGameArt | `sounds/speaker/facility.ogg`. |
| Open Sans Bold and ExtraBold (safety sign header/body fonts) | SIL OFL 1.1 | https://github.com/googlefonts/opensans | Copyright 2020 The Open Sans Project Authors. Source-art only in `source-art/signage/fonts/`; the font files are not packaged in the jar. Bold rasterizes the runtime body glyph atlas, the CAUTION/MANDATORY/PROHIBITED headers and preview captions; ExtraBold rasterizes the WARNING, DANGER, NOTICE and EMERGENCY words. The rasterized body atlas and metrics (`body_font.png`, `body_font.txt`) are shipped. See the font section below. |
| Portal 2 chain-link gate sound (`door_chain_link_gate.ogg`) | Third-party; not GPL-3.0 | `sourcesounds/portal2` | Shared short open/close cue for both Chain Link Fence Gates; included as a separate third-party asset, not claimed under the project grant. See the third-party assets section below. |
| Portal 2 fizzler sounds | Third-party; not GPL-3.0 | `sourcesounds/portal2` | Included as separate third-party assets; not claimed under the project grant. See the third-party assets section below. |
| Black Mesa Security Door face textures (`security_door_face.png`, `security_door_face_open.png`) and double-door derivations (`security_door_face_double.png`, `security_door_face_double_open.png`, `security_door_face_double_mirror.png`, `security_door_face_double_mirror_open.png`, `security_door_face_double_plain.png`, `security_door_face_double_mirror_plain.png`) | Third-party; not GPL-3.0 | Decoded from an installed Black Mesa VPK (`metal/metal_security_doorb.vtf`, `metal/metal_security_doorb_open.vtf`); double/mirror/plain copies derived by `source-art/security-door/build_security_door.ps1` | Closed red-LED and open green-LED 256x512 leaf faces for the Security Door family. The `_double` copies paint out the inner-seam bolts; `_double_plain` also removes the keypad for the no-keypad right leaf; the `_double_mirror` copies flip the cleaned images so the left leaf's back has its keypad and bolts on the outer edge while the wordmark stays readable, and `_double_mirror_plain` is the flipped plain copy. Each double-door face therefore has one keypad. In runtime textures and `source-art/security-door/textures/`; included as third-party assets, not claimed under the project grant. See the third-party assets section below. |
| jeremayjimenez / 8footdino_on_scratch speaker alarms | Third-party; permission not recorded | Supplied to the project | Included as separate third-party assets; not claimed under the project grant. See the third-party assets section below. |
| Barred Gate open/close cue (`door_barred_gate.ogg`) | Third-party; permission not recorded | Supplied to the project (`source-art/barred-gate/audio/steal-bar-door-close.mp3`) | Trimmed, faded mono Ogg conversion; excluded from the project's GPL-3.0-only grant to the extent of third-party rights. See the third-party assets section below. |
| Project-supplied art and audio | GPL-3.0-only to the extent of the owner's rights | This repository | Includes the Aperture Science Keycard, KYN's Keycard, Void Keycard, IDEA Keycard, Grill sprites, Security Shroud, Wraith Helmet, Wraith Chestplate, Wraith Leggings and Wraith Boots item icons, Thermite Charge, monitor wallpapers, Cognitive Dampener impact, Chaos status icon, Amnestic Pills sprite, Amnestisised status icon and device models. |

## Ported and original content

### HBM's Nuclear Tech Mod

Ported doors:

`vault_door`, `sliding_blast_door`, `qe_sliding_door`, `qe_sliding_panel`,
`fire_door`, `secure_access_door`, `sliding_seal_door`, `round_airlock_door`,
`silo_hatch`, `silo_hatch_large`, `cargo_door`, `large_vehicle_door`,
`qe_containment`, `blast_door`, `water_door`, `transition_seal`.

Ported material also includes the door OBJ models, model textures, shared door
movement sounds (except `door_latch.ogg`), geometry, animation dimensions,
timings, clipping, the transition seal from `seal.dae`, the screwdriver tool
and its texture-swapping behaviour, and the HBM-style door item-renderer
behaviour.

The screwdriver's door-binding logic and keypad integration are original NTM
Doors work. The 1.12.2 door renderer implementation is original code.

### NTM CE

The concrete building set uses NTM CE textures, block names, metadata order,
material values, recipe layout and Über Concrete decay behaviour. Builder's
Choice is the HBM/NTM `concrete_colored_ext` family, not a separate mod;
Neorussia ported that family into NTM Doors.

### Original NTM Doors

The Test Door, Blast Shutter, Office Doors, Porthole Window Doors, Hangar Door, Roller Curtin,
Security Door family (single 1x2, double 2x2 and double 3x3), Facility Door family (single 1x2,
double 2x2 and double 3x3), Bank Vault Door,
Hidden Door, Barred Gate, Chain Link Fence Gate, 3 by 1 Chain Link Fence Gate, Barred Fence set,
Chain Link Fence set and Shroud Tech Artificial Gateway models and textures are original, except
for the Security Door's two decoded Black Mesa door-face textures and their six double/mirror/plain
derivations (documented under third-party assets below). The Security Door family's three runtime OBJs
(12-group single, 15-group doubles) and four generated 16x16 noise tiles are produced by
`source-art/security-door/build_security_door.ps1` from the approved preview-workshop single
template and the generated 2x2 double layout; its Blockbench review project is in
`ntmdoors-preview/security-door-blockbench/`. The
Porthole Window Door leaf models and shared 64x128 atlas are generated by
`source-art/porthole-doors/build_porthole_doors.ps1` (with the Blockbench review source), reusing
the Frame groups of the matching Office Door models. The Hangar Door 27-group OBJ model and seven
per-group textures are generated by `source-art/hangar-door/build_hangar_door.ps1` from the
approved preview-workshop template. The Facility Door family's three runtime OBJ models and eight
shared 64x32 atlases (default off-white plus seven paint-tile recolours matching the Roller Curtin
finishes; seven generated 16x16 material tiles each) are produced by
`source-art/facility-door/build_facility_door.ps1` from the preview-workshop template
(`source-art/facility-door/preview_model.js`); they are original NTM Doors work with no third-party
assets. The Roller Curtin tile-door mesh is generated at runtime per
footprint by `RollerCurtinGeometry` from the approved preview-workshop layout, and its 16x16
saddle-noise textures (default grey-blue plus the red, yellow, blue, green, black and orange
screwdriver skins) are generated by `source-art/roller-curtin/build_roller_curtin.ps1`. Their shared door
movement sounds are HBM-derived; `door_latch.ogg` is project-supplied. The
keycard, biometric, scanner, keypad, safe, monitor, motion-sensor, Redstone
Gate, relay key, Emancipation Grill, Keycard Reverse Engineering Station,
Security Shroud, Thermite Charge, Documents Folder and Notepad systems are
original NTM Doors work, including their assets and logic. The Wraith Helmet
model, Blockbench source, conversion scripts and generated placeholder
armor-layer atlas, the Wraith Chestplate model, Blockbench source, conversion
script and baked armor-layer atlas, plus the Wraith Leggings and Wraith Boots
items and their generated placeholder armor layers, are original NTM Doors work
as well. The Barred Gate Blockbench source, closed-pose workshop export, conversion
script, runtime model and two 16x16 textures (`source-art/barred-gate/`) are
original NTM Doors work as well. The Barred Fence set's Blockbench source, closed-pose
workshop exports, conversion script and runtime models (`source-art/barred-fence/`)
are original NTM Doors work as well, reusing the Barred Gate's noise texture. The
Chain Link Fence Gate Blockbench source, workshop OBJ export, conversion script,
runtime model and 16x16 dark silver noise texture (`source-art/chain-link-fence-gate/`)
are original NTM Doors work as well. The 3 by 1 Chain Link Fence Gate workshop source,
workshop export, conversion script and runtime model (`source-art/chain-link-fence-gate-3x1/`)
are original NTM Doors work as well, reusing the Chain Link Fence Gate texture. The Chain Link
Fence set's preview-workshop
source, closed-pose workshop exports, conversion script and runtime models
(`source-art/chain-link-fence/`) are original NTM Doors work as well, reusing the
Chain Link Fence Gate texture. The Black Mesa Approved Armor Cage and Armor Cage Ramp Blockbench
source, workshop export, conversion script, runtime models and 13 generated 16x16 textures
(`source-art/armor-cage/`) are original NTM Doors work as well. Its two 3.0 s cage glass cues
(`door_armor_cage_open.ogg`, `door_armor_cage_close.ogg`) are edited derivatives of the
HBM-derived sliding door movement sounds, built by `source-art/armor-cage/audio/`. The Vent's
`door_vent.ogg` cue is a 0.9 s edited derivative of the HBM-derived `door_lever.ogg` (the Water
Door's pre-move lever sound, without the motor loop), built by `source-art/vent/audio/`. The Razor
Wire model, Blockbench project, two generated 16x16 textures, preview image and conversion script
(`source-art/razor-wire/`) are original NTM Doors work; Industrial Renewal was visual reference
only and no Industrial Renewal files, geometry or textures are included. The Reinforced Glass
(legacy registry name `bulletproof_glass`) and Reinforced Glass Slab block models, runtime dynamic
`BulletproofGlassModel` / `ReinforcedGlassSlabModel`, blockstates/item models, 64x64 RGBA
wire-grid glass texture, 16x16 frame texture and preview source
(`source-art/bulletproof-glass/`) are original NTM Doors work; GregTech's tempered-glass
culling/CTM approach and Black Mesa's `glass/unbreakable` security-window texture were visual and
implementation references only, and no GregTech or Black Mesa files, geometry or textures are
included. The Safety Sign procedural
generator, preview sheet, runtime single-quad flat face OBJ, twenty-one 260x200 face textures
(rounded keyline faces plus the WARNING yellow/black face, DANGER white-card/black-header red-oval
face, NOTICE framed-white-card/blue-header face, EMERGENCY red caution-stripe plate, the seven
headerless BLUE/YELLOW/ORANGE/GREEN/BLACK/RED/WHITE colour plates, the slim ROOM_PLAQUE black
plate with white frame and its six headerless-palette alternate colour skin faces), the 16x16
oak wooden standing-sign post texture (`post.png`), the two 260x200 white alpha back-face
silhouette masks (`back_full.png`, `back_plaque.png`), the runtime Open Sans Bold body glyph atlas and
metrics (`body_font.png`/`body_font.txt`) and fifteen 64x64 flat item icons
(`source-art/signage/`) are original NTM Doors work; ISO 3864-2/3864-4, ANSI Z535 and the
project-supplied CAUTION, WARNING, DANGER, NOTICE and EMERGENCY references were colour, layout and
proportion references only. Header words, body glyphs and preview captions are rasterized from Open
Sans Bold and ExtraBold (WARNING, DANGER, NOTICE, EMERGENCY), SIL OFL 1.1, source-art only,
documented below; no other third-party images, fonts, geometry or textures are included. The keypad
model is original.

## Third-party assets

The GPL-3.0-only grant covers the project's original code and original assets.
The CC0 alarm and the SIL OFL 1.1 Open Sans Bold/ExtraBold fonts (kept source-
art only) are compatible with GPL-3.0. The Portal 2 sounds (including the
chain-link gate cue), the two credited speaker-alarm sources and the Security
Door's two decoded Black Mesa face textures plus their six double/mirror/plain
derivations are included in the repository and jar for compatibility, but they
are **not** claimed under the project's GPL-3.0-only grant.

### Portal 2 fizzler sounds

Files:

- `src/main/resources/assets/ntmdoors/sounds/emancipation/fizzler_start.ogg`
- `src/main/resources/assets/ntmdoors/sounds/emancipation/fizzler_loop.ogg`
- `src/main/resources/assets/ntmdoors/sounds/emancipation/fizzler_shutdown.ogg`
- `src/main/resources/assets/ntmdoors/sounds/emancipation/disintegrate.ogg`

Source: `https://github.com/sourcesounds/portal2`

These are Valve Corporation sound assets. The repository obtained them from a
public sound library, but public availability is not by itself a license for
GPL-3.0 redistribution. They are treated as third-party assets and are excluded
from the project's GPL-3.0-only grant.

**Action for a fully GPL-3.0-only jar:** replace these four sounds with original
recordings or obtain a written license from Valve that permits redistribution
under GPL-3.0. Until then, the jar is GPL-3.0-only for the project's original
code and assets, with these four files as documented third-party exceptions.

### Shroud Gateway sounds

Files:

- `src/main/resources/assets/ntmdoors/sounds/doors/door_shroud_charge.ogg`
- `src/main/resources/assets/ntmdoors/sounds/doors/door_shroud_charge_down.ogg`
- `src/main/resources/assets/ntmdoors/sounds/doors/door_shroud_thunder.ogg`
- `src/main/resources/assets/ntmdoors/sounds/doors/door_shroud_portal.ogg`
- `src/main/resources/assets/ntmdoors/sounds/doors/door_shroud_portal_close.ogg`
- `src/main/resources/assets/ntmdoors/sounds/doors/door_shroud_hum.ogg`
- `src/main/resources/assets/ntmdoors/sounds/doors/door_shroud_bass_drop.ogg`

Sources: the charge and thunder clips were extracted from an installed Black
Mesa VPK (Crowbar Collective / Valve Corporation). The portal clip is a
Portal 2/Valve sound. `door_shroud_charge_down.ogg` and
`door_shroud_portal_close.ogg` are reversed derivatives of the charge and portal
clips. Source files and the conversion script are in
`source-art/shroud-gateway/audio/`.

The charge, charge-down, thunder, portal and portal-close files are third-party
game audio. They are not claimed under the project's GPL-3.0-only grant.

`door_shroud_hum.ogg` and `door_shroud_bass_drop.ogg` are original project audio
synthesised by `source-art/shroud-gateway/audio/convert_audio.ps1`, and are
licensed under GPL-3.0-only to the extent the project owner holds the rights.
The opening beep reuses the existing Thermite Charge beep, which is listed under
project-supplied audio.

**Action for a fully GPL-3.0-only jar:** replace the third-party sounds with
original recordings or obtain permission from the rights holders.

### Speaker alarms

Files:

- `src/main/resources/assets/ntmdoors/sounds/speaker/air_raid.ogg`
- `src/main/resources/assets/ntmdoors/sounds/speaker/industrial.ogg`
- `src/main/resources/assets/ntmdoors/sounds/speaker/eas.ogg`

The supplied filenames credit `jeremayjimenez` and
`8footdino_on_scratch`. The project owner supplied the audio, but no separate
license text or written permission is recorded in the repository. They are
excluded from the project's GPL-3.0-only grant.

**Action for a fully GPL-3.0-only jar:** record the creators' permission, or
replace these three files with original alarm recordings.

### Barred Gate audio

File:

- `src/main/resources/assets/ntmdoors/sounds/doors/door_barred_gate.ogg`

Source: `source-art/barred-gate/audio/steal-bar-door-close.mp3`, supplied to the
project by the project owner. `source-art/barred-gate/audio/convert_audio.ps1`
trims the 5.73 s mp3 (2.125 s leading silence, 1.10 s trailing silence) to the
active 2.64 s cue, applies a 10 ms fade-in and 60 ms fade-out, and writes mono
44.1 kHz Ogg Vorbis (`-q:a 4`). No separate license text or creator credit is
recorded in the repository. It is excluded from the project's GPL-3.0-only grant
to the extent any third-party rights exist; the project owner licenses his
contribution under GPL-3.0-only to the extent he holds the rights.

**Action for a fully GPL-3.0-only jar:** record the creator and permission, or
replace the clip with an original recording.

### CC0 alarm

`src/main/resources/assets/ntmdoors/sounds/speaker/facility.ogg` is derived from
"Sirens and Alarm Noise" by aquinn, released under CC0 1.0. CC0 is compatible
with GPL-3.0. Attribution is retained.

### Portal 2 chain-link gate sound

`src/main/resources/assets/ntmdoors/sounds/doors/door_chain_link_gate.ogg` is the
shared open/close cue for both Chain Link Fence Gates. It is a 1.20 s mono
44.1 kHz Ogg Vorbis trim (0.00-1.20 s, 20 ms fade-in, 200 ms fade-out, +3.0 dB)
of `source-art/chain-link-gate-audio/ol12chainlinkopen.wav`, obtained from the
Portal 2 public sound library `https://github.com/sourcesounds/portal2`
(`sound/ambient/levels/outland/ol12chainlinkopen.wav`). Portal 2 is a property of
Valve Corporation; the repository obtained the file from a public sound library,
but public availability is not by itself a license for GPL-3.0 redistribution.
The cue is treated as a third-party asset, excluded from the project's
GPL-3.0-only grant, and credited in `NOTICE` and `CREDITS.md`. The sound event
`door_chain_link_gate` is appended after `door_barred_gate` in
`DoorDecl.ALL_SOUNDS`, so every existing sound registry ID keeps its position.

**Action for a fully GPL-3.0-only jar:** replace this sound with an original
recording or obtain permission from Valve that permits redistribution under
GPL-3.0.

### Security Door face textures

Files:

- `src/main/resources/assets/ntmdoors/textures/models/doors/security_door_face.png`
- `src/main/resources/assets/ntmdoors/textures/models/doors/security_door_face_open.png`
- `src/main/resources/assets/ntmdoors/textures/models/doors/security_door_face_double.png`
- `src/main/resources/assets/ntmdoors/textures/models/doors/security_door_face_double_open.png`
- `src/main/resources/assets/ntmdoors/textures/models/doors/security_door_face_double_mirror.png`
- `src/main/resources/assets/ntmdoors/textures/models/doors/security_door_face_double_mirror_open.png`
- `src/main/resources/assets/ntmdoors/textures/models/doors/security_door_face_double_plain.png`
- `src/main/resources/assets/ntmdoors/textures/models/doors/security_door_face_double_mirror_plain.png`

Source copies: the same eight file names under
`source-art/security-door/textures/` (the preview workspace holds the two
original images as `ntmdoors-preview/textures/black_mesa_security/metal_security_doorb.png`
and `metal_security_doorb_open.png`).

Source: the two original faces were decoded from the VTF files
`metal/metal_security_doorb.vtf` (closed, red keypad LED) and
`metal/metal_security_doorb_open.vtf` (open, green keypad LED) from an installed
Black Mesa VPK (Crowbar Collective / Valve Corporation). The six double-door
files are generated from those decoded textures by
`source-art/security-door/build_security_door.ps1`. The `_double` copies paint
clean metal patches over the six bolts along the right edge (the inner meeting
edge when used on the double doors' viewer-left leaf front and the right leaf
back), leaving the left-edge bolts intact. `security_door_face_double_plain.png`
is the same copy with the keypad recess at x 28..69, y 248..329 painted over
with clean metal from the same rows 100 px to the right; it is used on the
right leaf back, which has no keypad. `security_door_face_double_mirror.png` and
`security_door_face_double_mirror_open.png` flip the keypad-bearing cleaned
images horizontally and keep rows 150..202 (the SECURITY wordmark band on the
plain metal stripe) from the cleaned original, so the left leaf back shows its
keypad and remaining bolts on the outer right edge with readable text.
`security_door_face_double_mirror_plain.png` is the flipped plain copy for the
right leaf front, with no keypad and only the outer-edge bolts. The plain
closed/open copies are identical because the only state-dependent part of the
face was the keypad LED, so one plain file per orientation covers both states.
The Security Door family's three models, its four generated 16x16 noise tiles
and the `openPartTextures` state swap are original NTM Doors work; the two
decoded faces and their six double/mirror/plain derivations are third-party-
derived images. They are not claimed under the project's GPL-3.0-only grant;
the open twins are drawn for the keypad-bearing left leaf faces once the doors
start opening, while the plain right-leaf faces stay the same.

**Action for a fully GPL-3.0-only jar:** replace these eight textures with
original recreations or obtain permission from the rights holders.

### Open Sans Bold and ExtraBold (safety sign header/body fonts)

Files (source-art only, not packaged in the mod jar):

- `source-art/signage/fonts/OpenSans-Bold.ttf`
- `source-art/signage/fonts/OpenSans-ExtraBold.ttf`
- `source-art/signage/fonts/OFL.txt`

Source: https://github.com/googlefonts/opensans
Copyright 2020 The Open Sans Project Authors.
License: SIL Open Font License, Version 1.1. OFL 1.1 is compatible with
GPL-3.0-only for the combined work; the font files themselves remain under OFL
1.1 and are not distributed in the jar. `source-art/signage/build_signage.ps1`
uses Open Sans Bold for the runtime body glyph atlas, the CAUTION, MANDATORY and
PROHIBITED header words and preview captions, and Open Sans ExtraBold for
the WARNING, DANGER, NOTICE and EMERGENCY words, rasterizing them into
`assets/ntmdoors/textures/models/doors/safety_sign/*.png` (including
`body_font.png` with `body_font.txt` metrics),
`assets/ntmdoors/textures/items/safety_sign_*.png`, and captions in
`source-art/signage/preview_signage.png`. Open Sans is a trademark of its
authors; no endorsement is implied.

### Project-supplied art and audio

The following are supplied by the project owner and are licensed under
GPL-3.0-only to the extent the owner holds the rights:

- Aperture Science Keycard sprite.
- Emancipation Grill warning label and mode sign sprites.
- Security Shroud Blockbench sources, textures and armor models.
- Wraith Helmet 16x16 item icon (a Pixilart edit of the supplied Security
  Shroud Helmet sprite).
- Wraith Chestplate 16x16 item icon.
- Wraith Leggings 16x16 item icon.
- Wraith Boots 16x16 item icon.
- Thermite Charge model, texture and audio.
- Shroud Tech Artificial Gateway model, generated textures and the original
  portal hum and bass-drop clips.
- Hidden Door Blockbench source, runtime model and three generated group
  textures (`source-art/hidden-door/`).
- Barred Gate Blockbench source, closed-pose workshop export, runtime model and
  two original 16x16 textures (`source-art/barred-gate/`).
- Barred Gate open/close audio clip supplied by the project owner
  (`source-art/barred-gate/audio/steal-bar-door-close.mp3`, converted to
  `sounds/doors/door_barred_gate.ogg`; attribution status above).
- Barred Fence set (Barred Fence, Barred Fence Inner Corner, Barred Fence Outer
  Corner) Blockbench source, closed-pose workshop exports and runtime models
  (`source-art/barred-fence/`), reusing the Barred Gate's noise texture.
- Chain Link Fence Gate Blockbench source, workshop OBJ export and runtime model
  (`source-art/chain-link-fence-gate/`), plus its 16x16 dark silver noise texture
  (base RGB 112/120/130 with +/-5 grain).
- 3 by 1 Chain Link Fence Gate workshop source, closed-pose workshop export, converter
  and runtime model (`source-art/chain-link-fence-gate-3x1/`), reusing the Chain Link
  Fence Gate texture.
- Chain Link Fence set (Chain Link Fence, Chain Link Fence Inner Corner, Chain Link
  Fence Outer Corner, Chain Link Fence Left Beam, Chain Link Fence Right Beam, 1 by 2
  Chain Link Fence, 1 by 2 Chain Link Fence (Left Beam), 1 by 2 Chain Link Fence
  (Right Beam), 1 by 2 Chain Link Fence Inner Corner, 1 by 2 Chain Link Fence Outer
  Corner, 2 by 2 Chain Link Fence, 2 by 2 Chain Link Fence (Left Beam), 2 by 2 Chain
  Link Fence (Right Beam), 3 by 3 Chain Link Fence, 3 by 3 Chain Link Fence (Left
  Beam), 3 by 3 Chain Link Fence (Right Beam), 3 by 3 Chain Link Fence Inner Corner,
  3 by 3 Chain Link Fence Outer Corner, 3 by 1 Chain Link Fence, 3 by 1 Chain Link
  Fence (Left Beam) and 3 by 1 Chain Link Fence (Right Beam)) preview-workshop source,
  closed-pose workshop exports and runtime models (`source-art/chain-link-fence/`),
  reusing the Chain Link Fence Gate texture.
- Redstone Monocle and Terminal Backup Key sprites.
- Cognitive Dampener impact source and runtime sound.
- Cognitive Dampener Chaos status icon.
- Amnestic Pills sprite.
- Amnestisised status icon.
- KYN's Keycard sprite.
- Void Keycard sprite.
- IDEA Keycard sprite.
- Cognitive Relay Key sprite.
- Extraction Relay Key sprite.
- `door_latch.ogg`.
- Monitor wallpapers.
- Office-door models and textures (original recreations, not extracted game
  assets).

The monitor wallpapers contain third-party marks (Black Mesa, Half-Life,
Windows, SCP and others). The project claims no rights in those marks; they are
used for identification and homage only. They are not extracted game assets.

## GPL-3.0 compliance checklist

- [x] `LICENSE` contains the full GPL-3.0 text.
- [x] The project declares `GPL-3.0-only` in the README, `NOTICE`, `CREDITS.md`,
      `mcmod.info` and Java/OBJ SPDX headers.
- [x] `NOTICE` lists the HBM, NTM CE, HL Blocks and third-party material with
      source paths and license terms.
- [x] `CREDITS.md` gives the readable credits and the ported/original split.
- [x] The HL Blocks LGPL-3.0 text is retained in `LICENSES/LGPL-3.0.txt`.
- [x] The build packages `LICENSE`, `NOTICE`, `CREDITS.md` and
      `LICENSES/LGPL-3.0.txt` into `META-INF`.
- [x] The source is available in this repository, and the source jar is built
      from the same tree.
- [x] The project does not add restrictions beyond GPL-3.0 for the original
      code and original assets.
- [ ] The Portal 2 fizzler sounds are replaced or separately licensed.
- [ ] The third-party Shroud Gateway charge, thunder and portal sounds are
      replaced or separately licensed.
- [ ] The jeremayjimenez / 8footdino_on_scratch speaker alarms are replaced or
      separately licensed.
- [ ] The Barred Gate open/close clip (`door_barred_gate.ogg`) is replaced or
      separately licensed.
- [ ] The Security Door decoded Black Mesa face textures and their double/mirror/plain
      derivations (`security_door_face.png`, `security_door_face_open.png`,
      `security_door_face_double.png`, `security_door_face_double_open.png`,
      `security_door_face_double_mirror.png`, `security_door_face_double_mirror_open.png`,
      `security_door_face_double_plain.png`, `security_door_face_double_mirror_plain.png`)
      are replaced or separately licensed.

The five unchecked items are the remaining work for a jar that is fully
GPL-3.0-only in every file. They do not affect the GPL-3.0-only grant for the
project's original code and original assets, but they are called out here so
the exception is explicit rather than implied.

## What downstream redistributors need

- Keep `LICENSE`, `NOTICE`, `CREDITS.md` and `LICENSES/LGPL-3.0.txt` with the
  source and the jar.
- Keep the SPDX headers and the attribution in `NOTICE`.
- Do not claim the Portal 2 sounds, the third-party Shroud Gateway sounds, the
  two credited speaker-alarm sources, the supplied Barred Gate clip or the
  Security Door's decoded Black Mesa face textures and double/mirror/plain
  derivations as GPL-3.0-only material.
- If you redistribute a modified jar, state the changes and preserve the
  notices.
- The mod's source is available at the project repository; GPL-3.0 requires
  that corresponding source be offered to recipients.

## No endorsement

NTM Doors is not affiliated with or endorsed by HBM, Warfactory-Official, Valve
Corporation, or the creators of Half-Life, Black Mesa, Portal 2, Windows or SCP.
All names and marks remain the property of their respective owners.
