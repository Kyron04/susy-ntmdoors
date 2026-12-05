# NTM Doors 1.0.83 Pre Release

Minecraft 1.12.2 / Forge 14.23.5.2847+ (tested on 14.23.5.2860)
Requires Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31

**File:** `ntmdoors-1.0.83.jar`
**SHA-256:** `60E1BE949972379FFAA954F1E35F9896D32534BCFCDC7A96A8EF213570AC45AE`

This pre-release collects the changes since the published 1.0.82 build. It adds the Aperture Science
Keycard and four Generic monitor wallpapers, labels the Emancipation Grill field modes, adds
advanced Grill filter isolation modes, tightens grill pairing, and fixes the QE sliding door glass
and interaction. Existing 1.0.82 worlds load normally.

## Emancipation Grill

- The four field-mode warning signs (Neutral, Wall, Filter and Solid) now sit below the existing
  warning label, spaced evenly. The horizontal grill variants carry the same labels.
- Pairing now stops at the first grill along the facing line. The placement snap also refuses a
  candidate that is already paired or hidden behind a nearer grill, so a new unit placed behind an
  existing pair cannot create a field through the old grill or join its pair.

## Aperture Science Keycard

- Added the Aperture Science Keycard, a standard RFID card using the supplied orange and blue
  sprite. Its tooltip reads `We're making science!`.
- It behaves like the other colour cards: private-key storage, card viewer, holder and scanner
  support, and an entry in the Keycard Programmer palette.
- The earlier test registry name `security_keycard` is remapped to the new card, so existing test
  items keep working.

## Filter Toggles

- Added a `Filter Toggles` submenu to page five of the Grill console. **Isolate Whitelist** makes the
  whitelist the allowlist; **Isolate Blacklist** removes only blacklisted items. The two modes are
  mutually exclusive, and Isolate Whitelist is refused while the whitelist is empty.
- Players carrying an assigned Grill key, an assigned biometric ID or a Creative Keycard are skipped
  by Filter mode. `Ignore Private Key` and `Ignore Biometric ID` still disable those credentials.
- The Undefined Relay Key picker now includes the Emancipation Relay Key, and the Keycard Holder
  accepts it as a relay/utility key.

## Monitor Display

- Added Generic 1-4 wallpapers to the terminal Display task, for twelve built-in images plus the
  Terminal tile.
- The Display grid still uses five columns; it now grows to a third row and sizes its tiles to fit.
  Only packaged images are offered, so the monitor never makes an outbound request.

## Fixes

- QE sliding door glass now uses cutout alpha, so a closed panel no longer writes depth over the
  room behind it.
- The 1x2 QE sliding panel's collision is now clipped in raw model space before the model offset,
  giving the full panel a solid box instead of half. Clicks can no longer reach blocks or entities
  through the missing half.
- Closed doors now reject block and entity interactions that would reach through the panel.

## Compatibility

- Existing 1.0.82 worlds load normally. The Aperture Science Keycard and the four display images
  are appended registrations and assets; no existing registry IDs or saved NBT formats moved.
- The `security_keycard` test name is remapped automatically; new worlds use
  `aperture_science_keycard`.
- Clients and servers must both update. Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31 remain
  required and no NTM installation is required.

## Pre-release note

This build stays marked as a pre-release while the recent Emancipation Grill, keycard and monitor
changes are tested in packs. Please report issues with the mod version, a log and reproduction
steps.
