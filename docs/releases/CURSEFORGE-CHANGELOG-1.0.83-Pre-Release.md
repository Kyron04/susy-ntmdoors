# NTM Doors 1.0.83 Pre Release

Minecraft 1.12.2 / Forge 14.23.5.2847+ (tested on 14.23.5.2860)
Requires Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31

**File:** `ntmdoors-1.0.83.jar`
**SHA-256:** `6245E1D2F2EB7E801C870AE284E52E3A1E15688FBB9B9CC7603D772CACC8C8FE`

This pre-release adds new Grill filter controls, the Aperture Science Keycard, four Generic
monitor wallpapers and the Bank Vault Door's normal and locked forms, with fixes for the QE sliding
doors and Grill pairing. Existing 1.0.82 worlds load normally.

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
- Mobs, dropped items and items inside containers use the same filter rule as players.
- Added the Aperture Science Keycard with the supplied orange and blue sprite. Its tooltip reads
  `We're making science!`, and it behaves like the other colour cards.
- The Bank Vault Door now has normal and locked forms alongside its security form, with the same
  crafting upgrades as the other doors.
- Added `config/ntmdoors-recipes.cfg` with an `All` master switch and category switches for doors,
  nested door upgrades, devices, monitors, components, cards/keys, tools and concrete.
- Added the Cognitive Dampener, a light-grey speaker-cabinet block. It applies Blindness,
  Slowness, Mining Fatigue, Nausea, Weakness and Hunger to players in its chunk, with entry
  feedback and a Security Shroud bypass; creative and spectator players are unaffected. The placer
  owns it; its console assigns private keys and biometric IDs and exposes Enabled, Match user,
  Ignore private keys, Ignore biometric IDs and seven status-effect toggles: the six standard
  effects plus Chaos. Assigned keys and IDs bypass the field. Survival mining cannot remove it;
  the Breaker Relay Key and regular explosives can.
- Added Chaos, the Cognitive Dampener's seventh effect. It starts off. While enabled and a player
  stays in the chunk, it starts a one-shot 2-minute countdown; at zero the player dies with
  `was driven mad` unless the full Security Shroud is worn. Leaving the chunk resets the countdown,
  and turning the dampener or Chaos off cancels it. A subtle red HUD tint shows while Chaos is
  active. Milk does not cure it.
- Added Amnestic Pills (`ntmdoors:amnestic_pills`), a 16x16 pill-bottle consumable with the grey
  tooltip `Temporarily negates the effects of cognito hazards`. It stacks to 16 and is consumed
  instantly on right-click with no eating animation. It grants the beneficial Amnestisised effect
  for two minutes, which makes the player immune to every Cognitive Dampener effect including
  Chaos. Consuming a pill also removes active dampener effects immediately. Entering a dampener
  with Amnestisised shows the normal warning plus a green `Amnestics present` line; a full
  Security Shroud takes precedence and shows no amnestic line. The effect uses the supplied green
  status icon.
- Added KYN's Keycard (`ntmdoors:kyn_keycard`), a purple-named themed Creative Keycard with the
  tooltip `Your favorite security propagandist`. It inherits the Creative Keycard's bypass, console
  and viewer logic one-to-one.
- Added Generic 1-4 wallpapers and the supplied Blob wallpaper to the monitor Display task, giving
  thirteen built-in images plus the Terminal tile. The grid uses three rows and fits smaller
  windows.
- The Emancipation Grill now shows the four field-mode warning signs below the existing warning
  label, including on the horizontal variants.
- The Undefined Relay Key picker now includes the Emancipation Relay Key, and the Keycard Holder
  accepts it.

## Fixes

- QE sliding door glass now renders the room behind it correctly when closed.
- The 1x2 QE sliding panel is now solid across its full width, so you can no longer interact with
  blocks or entities through the missing half.
- Closed doors now block interactions that would reach through them.
- Resource locations are read through their canonical string form, so the mod loads under
  Cleanroom's remapped runtime as well as the standard Forge development environment.
- The Cognitive Dampener console no longer reopens when the server resends its open packet while
  the player holds right-click, fixing the cursor recentering while the screen is open.
- The Keycard Scanner and Cognitive Dampener option lists now scroll all the way to the last row;
  the scroll clamp uses each page's own row height instead of the key-list row height.
- Grill pairing now stops at the first grill along the facing line. A grill placed behind an existing
  pair no longer creates a field through the old grill or joins the pair.

## Changes

- Existing 1.0.82 worlds load normally.
- Clients and servers must both update.
- Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31 are required; no NTM installation is required.
- Relicensed the project to **GPL-3.0-only** to match HBM's Nuclear Tech Mod and NTM CE. See
  `LICENSE`, `NOTICE`, `CREDITS.md` and `docs/licensing.md`. HBM's Nuclear Tech Mod by HBM
  (Bobcat) and contributors, NTM CE by Warfactory-Official and contributors, Neorussia's HL
  Blocks project, and Yordi111 are credited explicitly. Builder's Choice is the
  HBM/NTM `concrete_colored_ext` family, not a separate mod.
- The Portal 2 fizzler sounds and the jeremayjimenez / 8footdino_on_scratch speaker-alarm sources
  are documented third-party assets outside the project's GPL-3.0-only grant. They need replacement
  or separate permission for a fully GPL-3.0-only jar.
- Corrected `AI_DISCLOSURE.md`: the new, non-ported doors and the native security logic are
  AI-assisted; the HBM-ported doors, NTM CE concrete set and HL Blocks/HL1 assets are not.
