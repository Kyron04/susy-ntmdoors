# Energy system

The Energy Gate, Energy Relay Key, Energy Monocle and powered devices are controlled by the
`ntmdoors-energy` section of `config/NTM Doors/ntmdoors.cfg`. The master switch defaults to `false`,
so the items and blocks exist but are inert and all existing device and Security Shroud behavior is
unchanged until energy is enabled. The file is re-read while the game is running when it changes.
Older root-level `config/ntmdoors-energy.cfg` files are migrated into the combined file on first
launch.

## Defaults

Forge writes category names in lowercase. The dotted paths below are relative to the top-level
`ntmdoors-energy` section of the combined config file.

| Category / key | Default | Meaning |
|---|---:|---|
| `energy.enabled` | `false` | Master switch for all energy mechanics. |
| `energy.ShowArmorHud` | `true` | Show the compact worn Security Shroud energy bars panel above the armor bar. |
| `energy.AcceptThirdPartyArmors` | `true` | Let Armor Cages/Wall Mounts charge non-Shroud armor with Forge Energy or GTCEu electric storage. |
| `gate.buffer` | `32000` | Internal Energy Gate buffer in EU. |
| `gate.inputPerTick` | `32` | Average EU/t input budget from GT cables and FE/RF sources (GT LV scale). Whole higher-voltage GT packets are accepted and paid back as short input debt. |
| `gate.transferPerTick` | `32` | Maximum EU sent wirelessly per tick across all linked devices. |
| `gate.linkRange` | `64` | Maximum distance in blocks between a gate and a linked device. |
| `gate.linkLimit` | `16` | Maximum number of linked devices per gate. |
| `devices.buffer` | `8000` | Master device buffer in EU. |
| `devices.usagePerTick` | `8` | Master device use in EU per tick. |
| `device.grill.buffer` | `-1` | Emancipation Grill buffer override; `-1` inherits `devices.buffer`. |
| `device.grill.usagePerTick` | `-1` | Grill use while its field is active; `-1` inherits `devices.usagePerTick`. |
| `device.compact_cognitive_dampener.buffer` | `-1` | Compact Cognitive Dampener buffer override. |
| `device.compact_cognitive_dampener.usagePerTick` | `-1` | Dampener use while a player is in its bound area. |
| `device.armor_cage.buffer` | `-1` | Armor Cage and Wall Mount buffer override. |
| `device.armor_cage.usagePerTick` | `16` | Armor Cage charging rate in EU per tick. |
| `device.shroud_helmet.buffer` | `2000` | Security Shroud helmet buffer. |
| `device.shroud_helmet.usagePerTick` | `1` | Helmet drain while hiding name tags, and Unity drain. |
| `device.shroud_chestplate.buffer` | `2000` | Security Shroud chestplate buffer. |
| `device.shroud_chestplate.usagePerTick` | `1` | Chestplate Unity drain; it does not drain for its own effect. |
| `device.shroud_leggings.buffer` | `2000` | Security Shroud leggings buffer. |
| `device.shroud_leggings.usagePerTick` | `1` | Leggings drain while granting speed, and Unity drain. |
| `device.shroud_boots.buffer` | `2000` | Security Shroud boots buffer. |
| `device.shroud_boots.usagePerTick` | `1` | Boots drain when saving the wearer from a lethal fall, and Unity drain. |

Every per-device value is an override of the `devices` master; `-1` means inherit. Buffer and usage
values must otherwise be at least 1.

## Energy Gate

* Accepts GregTech EU through an optional `IEnergyContainer` capability when GregTech CEu is
  installed, and Forge Energy (FE/RF) on any face. Four FE/RF convert to one EU; input is limited by
  `gate.inputPerTick` and stored in the gate buffer.
* Never outputs energy through cables, pipes or capabilities. `outputsEnergy` and extraction are
  always false/zero. Energy can leave only through wireless transfer to linked devices.
* Sends up to `gate.transferPerTick` EU per tick round-robin across linked powered devices in the
  same dimension and within `gate.linkRange`. Full device buffers are skipped, and the gate keeps
  its charge until a device has room. Loaded devices outside range pause transfer without losing
  their link; unloaded devices also pause without losing their link.
* Does not use GregTech voltage tiers or overvoltage explosions. GT cables see the configured input
  rate as the input voltage with one amp, and all faces accept input. Higher-voltage GT packets
  (for example MV/HV/EV amps) and multi-amp packets are accepted whole whenever the gate buffer has
  room; `gate.inputPerTick` remains an average EU/t budget, so a large packet is paid back as a
  short input debt before the next packet is accepted. Raise `gate.inputPerTick` to let high-tier
  sources charge faster.
* Appended after every existing block and tile entity so saved numeric IDs are unchanged. Existing
  placeholder Energy Gate blocks are upgraded to a tile entity when used.

## Energy Relay Key

Sneak + right-click an Energy Gate to start or end a binding session. While the session is active,
sneak + right-click an eligible device to toggle its link to that gate. Links already on the gate
are present in the session, so clicking a linked device removes its link. Sneak + right-click a
linked device outside a session removes that link directly when exactly one loaded gate links it.

* Eligible devices are the Emancipation Grill security core, Compact Cognitive Dampener, and the
  Armor Cage or Wall Mount core. The decorative Armor Cage Ramp is excluded.
* Gates cannot link to other gates; a click on a gate always starts or ends that gate's session.
* Each gate accepts at most `gate.linkLimit` devices (16 by default); adding a further device is
  rejected with a status message. Links are same-dimension only, and new links must be within
  `gate.linkRange`. Removing a link does not require the device to still be in range.
* Any player may link or unlink devices. Sessions expire after one minute without use.

## Energy Monocle

While held in either hand, the Energy Monocle draws only Energy Gate-to-device links in blue. Both
ends of a link must be within four chunks of the player, and links draw through walls. It does not
show Redstone links or energy levels. The Redstone Monocle overlay is unchanged.

## Powered devices

* **Emancipation Grill:** consumes its configured usage each tick while its field is enabled and
  powered. At zero EU the field turns off without changing the configured on/off switch and resumes
  once recharged.
* **Compact Cognitive Dampener (only):** consumes usage while its field controls are active and a
  non-spectator player is inside the bound area. At zero EU the plate stops applying effects and
  clears an active Chaos countdown. Regular Cognitive Dampeners are unaffected.
* **Armor Cage and Wall Mount:** opening, closing, locking and access control continue to work at
  zero energy. While the core has buffer energy it charges configured Security Shroud armor mounted
  on its stand and worn by living entities inside the chamber, regardless of the open/closed state
  and even with no Energy Gate link. It charges up to `device.armor_cage.usagePerTick` EU per tick.
  With `energy.AcceptThirdPartyArmors` enabled (default true), it also charges non-Shroud armor
  pieces that expose a Forge Energy item capability (4 FE per EU) or GregTech CEu `IElectricItem`
  storage (1 EU per charge); this includes GregTech armor items, which extend `MetaItem` rather
  than vanilla `ItemArmor`. Set it to false to charge only configured Shroud pieces. The Armor
  Cage Ramp has no energy logic.
* **Security Shroud armor:** each configured piece has its own NBT energy buffer. Helmet drains
  while hiding name tags, leggings drain while granting speed, chestplate does not drain for its own
  effect, and boots drain only when they prevent a lethal fall. The full-set Unity effect drains all
  four pieces every tick. Abilities stop when a piece reaches zero EU. Wraith armor is not enrolled
  and is unaffected. While energy is enabled, the standard durability bar remains, each Shroud
  tooltip shows the current/max EU, and a compact HUD panel above the vanilla armor bar shows a
  labelled energy bar and `stored/max EU` for every worn configured Shroud piece
  (`energy.ShowArmorHud=false` hides that panel).

## HUD and The One Probe

With The One Probe installed, looking at an Energy Gate, Emancipation Grill, Compact Cognitive
Dampener, Armor Cage or Wall Mount shows its current/max EU buffer and a progress bar. Armor Cages
also list a bar for each Security Shroud piece mounted on their interior stand. The Energy Gate's
gate bar comes from GregTech's own EU provider when GregTech is installed; the mod's provider is
used otherwise, and TOP's generic RF line is suppressed on the gate to avoid a duplicate readout.
The vanilla-style armor HUD bar panel is drawn only while energy is enabled, at least one
configured Shroud piece is worn, and `energy.ShowArmorHud` is true.

## Compatibility notes

* NBT keys added for energy are read with defaults, so existing worlds load with empty buffers and
  links. Gate links are saved as positions in the gate tile entity; device buffers are saved in
  their tile entities or item stacks.
* Live config reload validates that the rewritten file still contains all previously loaded keys
  with valid value types. A malformed, truncated or partial edit is logged and the previous values
  stay active until the file is valid again.
* No new network messages were added. Existing redstone, registry and tile entity IDs did not move;
  the new Energy Gate tile entity and Energy Relay Key item were appended at the end.
* Packages without GregTech still load normally; the GregTech capability is created reflectively
  only when the GregTech classes are present. Keep the `ntmdoors-energy` section identical on
  client and server so tooltip bars and client-side ability checks match the server.
