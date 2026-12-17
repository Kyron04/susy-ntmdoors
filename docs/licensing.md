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
| Portal 2 fizzler sounds | Third-party; not GPL-3.0 | `sourcesounds/portal2` | Included as separate third-party assets; not claimed under the project grant. See the third-party assets section below. |
| jeremayjimenez / 8footdino_on_scratch speaker alarms | Third-party; permission not recorded | Supplied to the project | Included as separate third-party assets; not claimed under the project grant. See the third-party assets section below. |
| Project-supplied art and audio | GPL-3.0-only to the extent of the owner's rights | This repository | Includes the Aperture Science Keycard, KYN's Keycard, Void Keycard, IDEA Keycard, Grill sprites, Security Shroud, Thermite Charge, monitor wallpapers, Cognitive Dampener impact, Chaos status icon, Amnestic Pills sprite, Amnestisised status icon and device models. |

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

The Test Door, Blast Shutter, Office Doors, Bank Vault Door and Shroud Tech
Artificial Gateway models and textures are original. Their shared door
movement sounds are HBM-derived; `door_latch.ogg` is project-supplied. The
keycard, biometric, scanner, keypad, safe, monitor, motion-sensor, Redstone
Gate, relay key, Emancipation Grill, Keycard Reverse Engineering Station,
Security Shroud, Thermite Charge, Documents Folder and Notepad systems are
original NTM Doors work, including their assets and logic. The keypad model is
original.

## Third-party assets

The GPL-3.0-only grant covers the project's original code and original assets.
The following files are separate third-party material. The CC0 alarm is
compatible with GPL-3.0. The Portal 2 sounds and the two credited speaker-alarm
sources are included in the repository and jar for compatibility, but they are
**not** claimed under the project's GPL-3.0-only grant.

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

### CC0 alarm

`src/main/resources/assets/ntmdoors/sounds/speaker/facility.ogg` is derived from
"Sirens and Alarm Noise" by aquinn, released under CC0 1.0. CC0 is compatible
with GPL-3.0. Attribution is retained.

### Project-supplied art and audio

The following are supplied by the project owner and are licensed under
GPL-3.0-only to the extent the owner holds the rights:

- Aperture Science Keycard sprite.
- Emancipation Grill warning label and mode sign sprites.
- Security Shroud Blockbench sources, textures and armor models.
- Thermite Charge model, texture and audio.
- Shroud Tech Artificial Gateway model, generated textures and the original
  portal hum and bass-drop clips.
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

The three unchecked items are the remaining work for a jar that is fully
GPL-3.0-only in every file. They do not affect the GPL-3.0-only grant for the
project's original code and original assets, but they are called out here so
the exception is explicit rather than implied.

## What downstream redistributors need

- Keep `LICENSE`, `NOTICE`, `CREDITS.md` and `LICENSES/LGPL-3.0.txt` with the
  source and the jar.
- Keep the SPDX headers and the attribution in `NOTICE`.
- Do not claim the Portal 2 sounds, the third-party Shroud Gateway sounds or the
  two credited speaker-alarm sources as GPL-3.0-only material.
- If you redistribute a modified jar, state the changes and preserve the
  notices.
- The mod's source is available at the project repository; GPL-3.0 requires
  that corresponding source be offered to recipients.

## No endorsement

NTM Doors is not affiliated with or endorsed by HBM, Warfactory-Official, Valve
Corporation, or the creators of Half-Life, Black Mesa, Portal 2, Windows or SCP.
All names and marks remain the property of their respective owners.
