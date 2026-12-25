# NTM Doors 1.0.101 development snapshot (superseded)

> **Archived development note — not the official CurseForge jar.** This was a pre-launch
> development snapshot written before the Energy system and the 1.0.102-1.0.111 internal
> iterations. The snapshot SHA-256 listed below belongs to that old snapshot and does not match
> the official `ntmdoors-1.0.101.jar`. The current official CurseForge release note is
> [`CURSEFORGE-CHANGELOG-1.0.101.md`](../../CURSEFORGE-CHANGELOG-1.0.101.md) at the repository root;
> always verify the jar attached to the CurseForge release against the hash in that note.

Minecraft 1.12.2 / Forge 14.23.5.2847+ (tested on 14.23.5.2860)
Requires Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31

**Snapshot file (superseded):** `ntmdoors-1.0.101.jar`
**Snapshot SHA-256 (superseded):** `1229264E79E5E8EAE927267EF74F525193B7C0E3421B8D0713DA55CD58D287A6`

This pre-release collects every new addition and fix since the 1.0.83 CurseForge build
(releases 1.0.84 through 1.0.101). It adds Project Stasis and the Void Doors, the Shroud Tech
Artificial Gateway, the Black Mesa Approved Armor Cage set, the Barred and Chain Link fence and
gate sets, the Hidden Door, the Extraction Relay Key and Keycard Reverse Engineering Station, new
themed keycards, the Wraith armor set, the Compact Cognitive Dampener and a long list of fixes.
Existing 1.0.83 worlds load normally. Clients and servers must both update.

## New Additions

### Project Stasis and Void Doors

- Added Project Stasis: a shared pocket void dimension (ID 1000) with a custom black sky, drifting
  white streaks, no sky light, no weather and normal time. Each player owns a persistent 5x5-chunk
  (80x80 block) plot assigned at random from a bounded grid, with at least 1000 blocks of empty void
  between plot edges. Existing plots are never moved.
- Each plot has a 16x16 quartz arrival platform and a 2x2 Void Fabric centre pad. Void Fabric is a
  pure-black block; the generated locked pad is unbreakable even in creative and blast-resistant,
  while player-placed Void Fabric is a normal breakable block.
- Boundaries follow the current plot: crossing the 5x5-chunk edge or falling below y=0 returns the
  player to that plot's centre. A visitor stays in the owner's plot instead of being sent to their
  own, and visitors can build like the owner for now.
- Stasis player rules: health is preserved, active status effects are suspended on entry and
  restored on exit (persisted across server restarts), natural healing is cancelled, hunger still
  runs and can kill, and eating works. Mobs and dropped items behave normally. All fire and fluid
  placement is rejected (player items, dispensers, fluid flow and fluid sources), fire/fluid-capable
  dispenser items are voided, any stray fire/fluid block is removed and fire spread is disabled.
- Added the debug **Void Door** (pure black) and **Void Exit Door** (pure white), 1x2 panels using
  the vanilla door's three-pixel edge geometry and facing convention. Placement requires the top
  face of a solid block. Both render fullbright regardless of light level; only the white door emits
  light. Stand against either broad face and right-click the black door to enter your own plot;
  right-click the white door inside Stasis to return to where you entered. Arrivals face away from
  the door.
- The transition fades to black or white, stays covered while the destination loads instead of
  showing the vanilla terrain screen, and fades into the new dimension with no transition sounds.
  The timings are a one-second fade-out, a longer covered hold before teleport, a half-second hold
  after the destination loads and a 1.5-second fade-in. Return points survive server restarts.
- The white Void Exit Door is unbreakable in survival, and entering through the Shroud Gateway
  ensures one is placed near the plot's arrival platform.
- Added the admin `/stasis` and `/stasis visit <player>` commands, using the same transit path and
  persisted return points.
- Added `config/ntmdoors-void.cfg` for dimension-1000 overlays: F3 coordinates, JourneyMap minimap,
  waypoints and map screens, and InGameInfoXML date/light/experience/ore/weather lines (written to
  `config/ntmdoors/void-*.txt`). Overworld display is unchanged.

### Shroud Tech Artificial Gateway

- Added the **Shroud Tech Artificial Gateway**, a 3x3x1 multiblock door with an open central 1x2
  doorway and two injector assemblies that lower when right-clicked. It has normal, locked and
  security forms.
- Added the client-side activation sequence: the ring energy fills, the injector cores glow as they
  seat, and a top-down doorway field materializes. Opening audio follows the same timeline (beep,
  ring power-up, bass drop, thunder, portal open, looping open hum); closing plays the portal close
  and power-down layers.
- The doorway field is a model plane at the frame threshold, rendered as an opaque, depth-writing
  black surface with a pure white outline; the temporary injector glow overlays were removed.
- Entering the fully open gateway sends the player to their Stasis plot with the same fade as the
  Void Doors. The last position outside the gateway is saved as the return point, so the white Void
  Exit Door brings the player back outside the open portal. The item tooltip describes its Stasis
  security role and closing message.

### Black Mesa Approved Armor Cages

- Added the **Black Mesa Approved Armor Cage** (`ntmdoors:black_mesa_approved_armor_cage`), a
  decorative 3x3x5 multiblock (45 cells: one CORE at the bottom centre and 44 DUMMY cells) with its
  top tower trimmed to exactly 5 blocks tall. Its collision and selection follow the round
  silhouette in horizontal circular bands, leaving footprint corners open.
- Added the **Black Mesa Approved Armor Cage (Wall Mount)**
  (`ntmdoors:black_mesa_approved_armor_cage_wall_mount`), a separate semicircle variant occupying
  3 wide x 5 high x 2 deep cells (30 cells: one CORE at the bottom-centre back row and 29 DUMMY
  cells). Its front geometry, stand, floor pad, front glass, lamp and core origin are unchanged so
  the Armor Cage Ramp docks identically. The rear closes into a flat green steel housing flush with
  the rear footprint face, keeping the dark-green inner liner back wall, fixed left and right side
  glass panels joining the front panels to the flat back, and no rear-facing lamps or ports. It can
  be placed anywhere with no backing-wall requirement and shares the full cage's tooltip and full
  behavior.
- Added the **Armor Cage Ramp** (`ntmdoors:armor_cage_ramp`), a separate decorative 1x2x2 multiblock
  (one CORE at the bottom-back cell and three DUMMY cells) with walkable staircase collision. Its
  top docking lip overhangs about 0.33 blocks into the cell behind the core so it meets the cage
  platform rim when placed directly in front of either cage.
- Both cages are locked by default and plain right-clicks do nothing. They open and close through a
  screwdriver-bound keypad code (shared 9-target limit, multiple adjacent pads sharing a code), a
  screwdriver-bound keycard scanner (valid scan toggles the cage and it never auto-closes; keypad
  and scanner bindings are mutually exclusive until the keypad is reset), or a Redstone Gate linked
  after the owner enables the cage's Redstone function with the Redstone Monocle (owner-only toggle
  and link; powered gate opens, unpowered closes; direct redstone power at the cage is not
  supported). Creative Keycards (including themed creative cards such as KYN's Keycard) override the
  cage lock on right-click. The placing player is recorded as owner, and the Breaker Relay Key
  breaks an owned cage for its owner (or an ownerless cage).
- A single recessed ceiling lamp centred above the stand adds block light level 9 only at that
  centre cell, with a warm-tinted fullbright lens. The glass panels slide down into the base on a
  slow uniform 3 s ease-in-out move and rise back on the next authorized toggle, clipped at the top
  of the base deck. Each move plays one continuous 3 s cue (`door_armor_cage_open` /
  `door_armor_cage_close`, edited from the Sliding Blast Door audio).
- While a cage is open, the baked dark wooden stand works like an armor stand: armor in hand mounts
  or swaps into its slot, an empty hand removes the mounted piece nearest the clicked height,
  non-armor items are ignored, mounted armor renders through the vanilla armor-stand armor layers,
  syncs to clients and drops on dismantle. Closed cages refuse the interaction, and closing is
  refused while a living entity stands inside.
- All three pieces are appended registrations (ramp, full cage, then wall mount); in the creative
  tab the full cage sits next to the Emancipation Grills, the wall mount directly after it, and the
  ramp stays last. None have a recipe or GUI.

### Fences and Gates

- Added the **Barred Gate** (`ntmdoors:barred_gate`), a 1x2x1 swinging barred door with a thin
  near-black leaf, 1 px perimeter frame, 4x4 intersecting bar lattice, solid right-side plate with
  four bolts and a recessed keyhole, and two left-side hinge barrels. The leaf swings 90 degrees
  inward on its left hinge axis with the shared `door_barred_gate` cue at the start of opening and
  closing. Normal, locked and security forms are registered; no crafting recipe yet.
- Added the **Barred Fence set** (`ntmdoors:barred_fence`,
  `ntmdoors:barred_fence_inner_corner`, `ntmdoors:barred_fence_outer_corner`): three static 1x2
  barred fence blocks sharing the Barred Gate's frame and 4x4 lattice with hinges and plate removed.
  They place as one column, rotate four ways and have thin collision matching the bars. Creative
  only; no recipes yet.
- Added the **Chain Link Fence Gate** (`ntmdoors:chain_link_fence_gate`), a 1x2x1 swinging gate with
  a round tubular dark silver steel frame, round middle crossbar, flat inner tension bars, fine
  woven diamond chain-link lattice with knuckle loops and two left-side hinge barrels. The leaf
  spins 90 degrees inward with the same 30-tick timing as the Barred Gate. It has normal, locked and
  security forms; no crafting recipe yet.
- Added the **3 by 1 Chain Link Fence Gate** (`ntmdoors:chain_link_fence_gate_3x1`), a 1-wide,
  3-tall swinging gate using the same frame and lattice, with two round middle crossbars and three
  left-side hinge barrels. It has normal, locked and security forms; no crafting recipe yet.
- Adjacent Chain Link Fence Gates and 3 by 1 Chain Link Fence Gates of the same facing and form now
  link into one row and open and close together. Rows pair from one end into mirrored double doors:
  the first leaf of each pair mirrors its model and hinge to its outer edge and the second keeps the
  normal hinge, so each pair meets and swings inward from the middle; an odd leftover gate keeps its
  normal hinge. Hand clicks, redstone and system requests move the whole linked row.
- Both Chain Link Fence Gates play the shared short chain-link rattle cue `door_chain_link_gate`
  (1.20 s) at the start of both opening and closing, in place of the shared latch clicks. The cue
  is trimmed from `ol12chainlinkopen.wav` in the Portal 2 public sound library
  (`https://github.com/sourcesounds/portal2`), a third-party Valve Corporation audio asset.
- Added the **Chain Link Fence set**: 27 static pieces matching the gate's round tubular dark silver
  frame, flat inner tension bars and woven diamond lattice with knuckle loops:
  - Base 1x2 columns: `chain_link_fence`, `chain_link_fence_inner_corner`,
    `chain_link_fence_outer_corner`.
  - Diagonal-beam columns: `chain_link_fence_1_by_2_left_beam`,
    `chain_link_fence_1_by_2_right_beam`.
  - 1 by 2 wide panels: `chain_link_fence_wide`, `chain_link_fence_wide_left_beam`,
    `chain_link_fence_wide_right_beam`, plus `chain_link_fence_wide_inner_corner` and
    `chain_link_fence_wide_outer_corner`.
  - 2x2 panels: `chain_link_fence_2x2`, `chain_link_fence_2x2_left_beam`,
    `chain_link_fence_2x2_right_beam`.
  - 3x3 panels: `chain_link_fence_3x3`, `chain_link_fence_3x3_left_beam`,
    `chain_link_fence_3x3_right_beam`, plus `chain_link_fence_3x3_inner_corner` and
    `chain_link_fence_3x3_outer_corner`.
  - 3 by 1 panels: `chain_link_fence_3x1`, `chain_link_fence_3x1_left_beam`,
    `chain_link_fence_3x1_right_beam`.
  - T and four-way junctions at all three fence heights:
    `chain_link_fence_wide_t_junction`, `chain_link_fence_wide_four_way_junction`,
    `chain_link_fence_t_junction`, `chain_link_fence_four_way_junction`,
    `chain_link_fence_3x3_t_junction`, `chain_link_fence_3x3_four_way_junction`.
  Each piece places its full panel or column in one click, rotates four ways horizontally with the
  player, and has thin per-cell collision and selection. All register after every older block and
  item so saved numeric IDs keep their positions. No connectivity, redstone, door or crafting logic
  is added; the static fences have no recipes yet.

### Hidden Door

- Added the **Hidden Door** (`ntmdoors:hidden_door`), a 1x2x1 hinged door with a thin 1-block-deep
  brown frame, dark-grey subtle-noise front faces and flush door leaf, and silver rear hinges. The
  leaf swings 90 degrees inward around its left-side hinge axis into the frame. It has normal,
  locked and security forms; no crafting recipe yet.
- Sneak + right-clicking the closed front face with a block item assigns that block's texture to the
  clicked top or bottom half of the full 1x1 front tile (frame strips plus door leaf). The block
  registry name and metadata are saved in the door's NBT and synced to clients, and the front halves
  use the world lightmap and block-style shading/AO sampled from the air cells in front of them.

### Security Devices and Items

- Added the **Compact Cognitive Dampener** (`ntmdoors:compact_cognitive_dampener`): the regular
  Dampener's 14x14 front plate as a 2-pixel-deep surface-mounted block on walls, floors and
  ceilings. It breaks normally. Its console, owner, assigned keys and IDs, and effect toggles match
  the full Dampener, with page three selecting a 5x5 footprint projecting up to five blocks from
  the mounting surface. Effects apply only while the player's model touches a selected box and fade
  within roughly 1.5 seconds after contact ends. A new plate starts unbound and records its placer
  as owner. It has a compact-only **Redstone Activities** toggle (off by default, at the top of the
  settings page) allowing a Redstone Gate session to link the plate; a powered linked gate runs the
  field and an unpowered gate turns it off.
- Added the **Cognitive Relay Key** and its sprite: it appears in the Undefined Relay Key picker;
  right-clicking a Compact Cognitive Dampener toggles the reddish-orange bound-area projection;
  right-clicking a regular Cognitive Dampener, or shift + right-clicking a compact one, opens the
  console for its owner.
- Cognitive Dampener hazard and Amnestics feedback now stays on the action bar instead of spilling
  into the chat log.
- Added the **Keycard Reverse Engineering Station**
  (`ntmdoors:keycard_reverse_engineering_station`): a placeable console using the Keycard Programmer
  model and collision box in black, without the front buttons, label or lit indicator, with a black
  screen showing a green Closedsecurity public relations message and the tooltip
  `The main counter security option for bypassing security`. Its right-click console takes an
  Extraction Relay Key in the top slot: Upload copies its stored private keys into a persistent
  scrolling list, and selecting a key and pressing Bind writes it onto a blank plain Relay Key in
  the lower slot as `Engineered <name>` with the original serial. The original key keeps its keys;
  a bound key is no longer blank. No crafting recipe yet.
- Added the **Extraction Relay Key** (`ntmdoors:extraction_relay_key`) using a 16x16 purple sprite.
  It is not listed by the Undefined Relay Key picker. Sneak right-clicking a Keycard Scanner,
  Motion Sensor, Cognitive Dampener or Emancipation Grill with assigned private keys removes the key
  for a 30-second countdown; the player must stay within 6 blocks, after which the key returns
  carrying the device's private-key NBT. Empty devices refuse, and leaving range or losing the
  device returns the key unchanged. Logging out, death and duplicate active jobs are handled
  safely. It plays the button click on start, the Keycard Programmer backup bell loop throughout
  the countdown, the success chime on completion and the cancel chime when interrupted.
- Added the **Void Keycard** and **IDEA Keycard** as themed RFID cards using supplied 16x16 sprites.
- Added the creative-only **Wraith armor set**: `ntmdoors:wraith_helmet` (rendered from its own
  blocky OBJ model with its supplied orange-and-dark icon and placeholder layer textures),
  `ntmdoors:wraith_chestplate`, `ntmdoors:wraith_leggings` and `ntmdoors:wraith_boots` (vanilla
  armor models with placeholder layer textures). The pieces share the Security Shroud material's
  configured durability and protection (2500 durability and 3/8/6/3 armor points by default) and
  rare rarity, but have no Security Shroud tooltips, item-list enrollment or unique effects yet,
  and no crafting recipes. The helmet model uses orange side columns joining the stepped face fills
  to the wrap ring, an orange top front bar and a stepped orange top crest connected to the ring's
  rear bar.
- **Thermite Charge** changes: charges can now be lit by right-clicking them with any item or an
  empty hand (flint and steel still takes durability when used); charges are restricted to closed
  doors, including office doors and blast shutters when closed (open or moving doors refuse
  placement); and they can be attached from both broad faces of a door panel. The invisible
  clearance dummy cells in front of office doors no longer block the front side.

## Fixes

- Keypads now record the placing player as owner. Only the owner can open the Redstone Relay Key
  security-code screen, start or finish the pad's wireless gate binding, or use the screwdriver to
  reset or rebind it; anyone can still type door codes on the pad. A keypad placed next to an
  already-bound door or armor cage inherits the original keypad's owner, and the door or cage
  stores that owner so a replacement keypad inherits it after the original is broken. Legacy
  ownerless keypads keep their old unrestricted behaviour, and remote terminal access is unchanged.
- Keycard scanners now record the placing player as owner. Only the owner can start, collect or
  confirm a scanner binding session with the screwdriver, and binding a security door or armor
  cage owned by another player is refused. A new scanner placed next to an already scanner-bound
  door or cage joins that setup and takes its original owner (the security door's or cage's owner,
  or the owner of another scanner bound to the door). Operator Keycard scanner screens, remote
  terminal access and legacy ownerless scanners, doors and cages are unchanged.
- Monitor desks now record the placing player as owner. Starting or confirming a Terminal Relay
  Key binding session on a password-protected desk now shows a password prompt to anyone other
  than the owner, and the session does not start without the correct password; the owner skips
  that prompt only for binding. The normal terminal password screen still applies to everyone,
  including the owner, legacy ownerless or passwordless desks bind as before, and restoring
  terminal data never changes the desk owner. New network messages for the prompt were appended
  after every existing message ID.
- Removed the UTF-8 byte order marks from the Cognitive Dampener and Compact Cognitive Dampener
  blockstates and models, and the build now strips a leading BOM from packaged JSON, so strict
  model readers no longer log parse failures for those files.
- Fixed the six chain-link fence T/four-way junctions being absent from the NTM Doors creative tab.
  The tab now lists all 27 chain-link fence items exactly once.
- Redstone Gates now drop their output before re-reading input, wait two ticks for attached redstone
  or red alloy wire to settle, and explicitly refresh every adjacent block. A wire powered by the
  gate can no longer latch it back on, and a gate turned off by a linked gate now turns off its own
  downstream devices.
- Redstone Gate links to Compact Cognitive Dampeners now apply immediately on a rising gate edge
  instead of waiting for the plate's one-second scan, and the plate no longer emits a block update
  when a linked gate changes.
- Redstone Gates now ignore the neighbor updates raised by their own linked devices while applying
  an output edge, so `Invert operation` keeps working with gates, doors, grills, speakers and
  compact dampeners bound. Turning `Invert operation` off while `Stay active after signal` is on no
  longer leaves the gate powered by the old inverted state; it drops the output and only re-latches
  on a real input.
- Fixed dedicated-server startup: weather clearing no longer calls client-only
  `World.setRainStrength`/`setThunderStrength` methods and updates `WorldInfo` instead.
- Fixed Cleanroom compatibility for block facing properties by using the Collection overload of
  `PropertyDirection.create` across affected blocks.
- Fixed the 1.0.93 launch failure: `StasisDoorTransitions` no longer registers the
  `FMLServerStoppingEvent` lifecycle event on the Forge event bus; pending door transitions are
  cleared on player logout instead.
- Reworked Void Door and Void Exit Door placement, texture and facing: they now use the vanilla
  door's three-pixel edge geometry and facing convention, have flat pure black/white textures, sit
  in the door section of the creative tab, and use explicit per-facing blockstate models so the
  rendered panel and collision box cannot drift apart. Only the white exit door emits light.
- Void Door transitions now use longer timings and arrivals face away from the door; return points
  are persisted in the Stasis world.

## Compatibility

- Existing 1.0.83 worlds load normally. New blocks, items, tile entities and network messages are
  appended and new NBT fields default safely; saved numeric registry IDs did not move.
- Debug Void Doors placed in earlier 1.0.89-1.0.90 development builds may need to be broken and
  replaced because of the vanilla-door facing rework.
- Clients and servers must both update to 1.0.101.
- Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31 are required; no NTM installation is required.
  JEI or HEI remains optional for the Grill filter overlay.
- Project Stasis adds `config/ntmdoors-void.cfg`; existing `config/ntmdoors.cfg` and
  `config/ntmdoors-recipes.cfg` continue to work.
