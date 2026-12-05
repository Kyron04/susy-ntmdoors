# NTM Doors 1.0.83 Pre Release

Minecraft 1.12.2 / Forge 14.23.5.2847+ (tested on 14.23.5.2860)
Requires Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31

**File:** `ntmdoors-1.0.83.jar`
**SHA-256:** `08674A2708E367F629F83D6AD9025689663481066EA2AC98715A62CE82CCABE8`

This pre-release collects the changes since the published 1.0.82 build. It adds advanced Grill
filter isolation, the Aperture Science Keycard and four Generic monitor wallpapers, labels the Grill
field modes, tightens grill pairing, and fixes the QE sliding door glass and interaction. Existing
1.0.82 worlds load normally.

## Emancipation Grill

### Filter Toggles

- Added a `Filter Toggles` button to page five of the Grill console. It opens an Advanced Filter
  submenu.
- **Isolate Whitelist** makes the whitelist the allowlist: anything not whitelisted is contained or
  voided.
- **Isolate Blacklist** removes only blacklisted items; everything else passes.
- The two modes are mutually exclusive. Turning one on turns the other off; turning the active mode
  off returns to the original blacklist-with-whitelist-exceptions rule.
- Isolate Whitelist cannot be enabled while the whitelist is empty. Clearing the last whitelist entry
  while it is active turns the mode off.
- Players carrying an assigned Grill private key or biometric ID, or a Creative Keycard, are skipped
  by Filter mode. `Ignore Private Key` and `Ignore Biometric ID` still disable those credentials.
- Mobs, players, dropped items and nested container contents use the selected rule. Existing
  contraband containment is reused.

### Labels and pairing

- The four field-mode warning signs (Neutral, Wall, Filter and Solid) now sit below the existing
  warning label, spaced evenly. Horizontal grill variants carry the same labels.
- Pairing now stops at the first grill along the facing line. The placement snap also refuses a
  candidate that is already paired or hidden behind a nearer grill, so a new unit placed behind an
  existing pair cannot create a field through the old grill or join its pair.

## Aperture Science Keycard

- Added the Aperture Science Keycard, a standard RFID card using the supplied orange and blue
  sprite. Its tooltip reads `We're making science!`.
- It behaves like the other colour cards: private-key storage, card viewer, holder and scanner
  support, and an entry in the 36-entry Keycard Programmer palette.
- The earlier test registry name `security_keycard` is remapped to the new card, so existing test
  items keep working.

## Relay and utility keys

- The Undefined Relay Key picker now includes the Emancipation Relay Key.
- The Keycard Holder accepts the Emancipation Relay Key as a relay/utility key.

## Monitor Display

- Added Generic 1-4 wallpapers, giving twelve built-in images plus the Terminal tile.
- The Display grid still uses five columns; it now grows to a third row and sizes its tiles to fit
  smaller windows.
- Only packaged images are offered, so the monitor never makes an outbound request.

## Fixes

- QE sliding door glass now uses cutout alpha, so a closed panel no longer writes depth over the
  room behind it.
- The 1x2 QE sliding panel's collision is clipped in raw model space before the model offset,
  giving the full panel a solid box instead of half. Clicks can no longer reach blocks or entities
  through the missing half.
- Closed doors now reject block and entity interactions that would reach through the panel. The
  check re-traces to the target block's centre on the server rather than trusting the client's hit
  vector.

## Compatibility

- Existing 1.0.82 worlds load normally. The Aperture Science Keycard and the four display images are
  appended registrations and assets, and the Filter Toggles setting is a new NBT byte with a safe
  default. No existing registry IDs or saved NBT formats moved.
- The `security_keycard` test name is remapped automatically; new worlds use
  `aperture_science_keycard`.
- Clients and servers must both update. Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31 are required;
  no NTM installation is required.

## Pre-release note

This build stays marked as a pre-release while the Grill filter modes, keycard and QE changes are
tested in packs. Please report issues with the mod version, a log and reproduction steps.
