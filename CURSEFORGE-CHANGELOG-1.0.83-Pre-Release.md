# NTM Doors 1.0.83 Pre Release

Minecraft 1.12.2 / Forge 14.23.5.2847+ (tested on 14.23.5.2860)
Requires Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31

**File:** `ntmdoors-1.0.83.jar`
**SHA-256:** `08674A2708E367F629F83D6AD9025689663481066EA2AC98715A62CE82CCABE8`

This pre-release adds new Grill filter controls, the Aperture Science Keycard and four Generic
monitor wallpapers, with fixes for the QE sliding doors and Grill pairing. Existing 1.0.82 worlds
load normally.

## Features

- Added a `Filter Toggles` button to page five of the Grill console.
- **Isolate Whitelist** makes the whitelist the allowlist: anything not whitelisted is contained or
  voided.
- **Isolate Blacklist** removes only blacklisted items; everything else passes.
- The two modes are mutually exclusive. Turning one on turns the other off.
- Isolate Whitelist cannot be enabled while the whitelist is empty. Clearing the last whitelist entry
  while it is active turns the mode off.
- Players carrying an assigned Grill key or biometric ID, or a Creative Keycard, are skipped by
  Filter mode. `Ignore Private Key` and `Ignore Biometric ID` still disable those credentials.
- Mobs, dropped items and nested container contents use the same filter rule as players.
- Added the Aperture Science Keycard with the supplied orange and blue sprite. Its tooltip reads
  `We're making science!`, and it behaves like the other colour cards.
- Added Generic 1-4 wallpapers to the monitor Display task, giving twelve built-in images plus the
  Terminal tile. The grid now uses three rows and fits smaller windows.
- The Emancipation Grill now shows the four field-mode warning signs below the existing warning
  label, including on the horizontal variants.
- The Undefined Relay Key picker now includes the Emancipation Relay Key, and the Keycard Holder
  accepts it.

## Fixes

- QE sliding door glass now renders the room behind it correctly when closed.
- The 1x2 QE sliding panel now has a full-width solid collision box, so you can no longer interact
  with blocks or entities through the missing half.
- Closed doors now block interactions that would reach through them.
- Grill pairing now stops at the first grill along the facing line. A grill placed behind an existing
  pair no longer creates a field through the old grill or joins the pair.

## Changes

- Existing 1.0.82 worlds load normally.
- Clients and servers must both update.
- Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31 are required; no NTM installation is required.
