# NTM Doors 1.0.111 Pre Release

Minecraft 1.12.2 / Forge 14.23.5.2847+ (tested on 14.23.5.2864)
Requires Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31

**File:** `ntmdoors-1.0.111.jar`
**SHA-256:** `190C3D2CE135C5F177FD848FFA7018044AEF8531B3E18238644DB14038C19738`

This pre-release collects the Project Stasis, armor cage, fence, Hidden Door, Wraith armor and
Creative Relay Key work since 1.0.101 together with the new optional Energy system (Energy Gate,
Energy Relay Key, Energy Monocle, powered Grills/Compact Cognitive Dampeners/Armor Cages and
Security Shroud energy buffers). Existing worlds and security devices load normally. Clients and
servers must run the same version.

## Energy system

Energy is disabled by default in `config/ntmdoors-energy.cfg`; the new items and blocks remain
visible but inert, and existing device/armor behavior is unchanged until enabled. The config
supports live reload and validates partial or malformed edits without losing the previous values.

### Energy Gate and input

- **Energy Gate** (`ntmdoors:energy_gate`) — blue full-cube block with an internal EU buffer,
  configurable input/transfer rates and no conventional output or extraction.
- Accepts GregTech CEu EU through an optional `IEnergyContainer` capability when GT is installed,
  and Forge Energy (FE/RF) on every face at **4 FE/RF = 1 EU**.
- Accepts whole higher-voltage and multi-amp GT packets (MV/HV/EV and above) when the buffer has
  room. `gate.inputPerTick` acts as an average EU/t budget, with excess carried as a short input
  debt. Default LV-scale values are 32,000 EU buffer, 32 EU/t input and 32 EU/t transfer.
- Does not explode on overvoltage. Forge Energy extraction and GT `changeEnergy`/`removeEnergy`
  extraction always return zero.

### Linking and wireless transfer

- **Energy Relay Key** (`ntmdoors:energy_relay_key`) — blue relay key. Sneak + right-click an
  Energy Gate to start or end a session; sneak + right-click an Emancipation Grill, Compact
  Cognitive Dampener, Armor Cage or Wall Mount to toggle its link. Existing links can be clicked
  off, and a linked device can be unlinked directly outside a session when one loaded gate links it.
- Gates cannot link to gates; same-dimension only; new links enforce `gate.linkRange` (64 blocks
  by default). Each gate accepts at most `gate.linkLimit` devices (16 by default) and rejects a
  17th. Any player may link or unlink; sessions expire after one minute.
- Wireless transfer is round-robin across linked devices up to `gate.transferPerTick`. Full device
  buffers are skipped and the gate holds its charge until needed. Out-of-range or unloaded devices
  pause without losing their link.
- **Energy Monocle** (`ntmdoors:energy_monocle`) — blue diagnostic item showing only Energy
  Gate-to-device links through walls when both endpoints are within four chunks. It does not show
  energy levels; the Redstone Monocle is unchanged.
- Optional **The One Probe** integration shows EU buffer bars on the gate, grill, compact dampener,
  armor cage and wall mount, plus bars for Security Shroud pieces mounted on the cage stand.

### Powered devices

- **Emancipation Grill** — consumes configured usage while the field is active; at zero EU the field
  shuts off while the configured on/off switch stays on, and resumes when recharged.
- **Compact Cognitive Dampener (only)** — consumes usage while its controls are active and a player
  is in the bound area; spectators do not trigger it, and zero EU disables it. Regular Cognitive
  Dampeners are not powered devices.
- **Armor Cages and Wall Mounts** — opening, closing, keypad, scanner and Redstone behavior still
  work at zero energy. While the buffer has energy they charge Security Shroud armor on the stand
  or worn inside (open or closed), even without a gate link. With
  `energy.AcceptThirdPartyArmors=true` (default), they also charge non-Shroud armor exposing Forge
  Energy storage or GregTech CEu `IElectricItem` capability, including GregTech `MetaItem` armor
  such as the electric helmet. The Armor Cage Ramp is excluded.
- **Security Shroud armor** — per-piece NBT buffers. The helmet drains while hiding name tags, the
  leggings drain while granting speed, the chestplate does not drain for its own effect, and the
  boots drain only when they prevent a lethal fall. Full-set Unity drains all four pieces every
  tick. Abilities stop at zero EU. Wraith armor is unaffected.
- Armor HUD panel above the vanilla armor bar shows worn configured Shroud piece bars and
  `stored/max EU` (`energy.ShowArmorHud`, default true). Item tooltips show the numeric
  `Energy: stored / capacity EU` line while keeping the standard durability bar.

## Other additions since 1.0.101

- Project Stasis pocket dimension, Void Doors and `/stasis` commands.
- Shroud Tech Artificial Gateway, Hidden Door, Barred Gate, both Chain Link Fence Gate forms,
  Barred Fence set and the full Chain Link Fence set including wide, 2x2, 3x3, 3x1 and junction
  pieces.
- Black Mesa Approved Armor Cage, Wall Mount and decorative Armor Cage Ramp with stand, lamp,
  sliding glass, keypad/scanner/Redstone/breaker behavior and ramp docking.
- Wraith Helmet, Chestplate, Leggings and Boots creative set (no unique abilities yet).
- Creative Relay Key (`ntmdoors:creative_relay_key`) to copy assigned keys and biometric IDs from
  security devices, Energy Monocle and Energy Relay Key placeholder/item registration updates.
- Keypad, scanner and monitor terminal ownership/password fixes, trim fixes for the Breaker and
  Emancipation Relay Key sprites, and documentation/credits updates.

## Fixes in 1.0.102-1.0.111

- Fixed keypad, keycard scanner and monitor desk ownership checks.
- Fixed the Energy Gate Forge Energy readout recursion (`StackOverflowError`) that caused
  `theoneprobe:default` on the gate HUD.
- Fixed third-party GT electric armor charging for `ArmorMetaItem` pieces.
- Removed the text progress bar from the armor tooltip in favor of the numeric energy line.
- Malformed or partial energy config reloads now keep the previous valid values instead of
  resetting to defaults.
