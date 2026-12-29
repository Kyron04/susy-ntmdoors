# NTM Doors 1.0.101 Pre Release

Minecraft 1.12.2 / Forge 14.23.5.2847+ (tested on 14.23.5.2864)
Requires Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31

**File:** `ntmdoors-1.0.101.jar`
**SHA-256:** `EB39ED35EAAAF717FE8BA7164663A0A65210E24B2087DEBF3969A055B9265C89`

> **Official CurseForge release note:** `1.0.101 Pre Release` is the official CurseForge release
> label for this launch. Higher version numbers found in project material (for example
> `1.0.102` through `1.0.111` in `CHANGELOG.md`, development jars, and source-art notes) are from
> internal development testing and iterations. They are not official CurseForge jars; all of their
> changes are included in this official `ntmdoors-1.0.101.jar`. Always identify the official
> download by the file attached to the CurseForge release and its SHA-256 above.

This pre-release collects every new addition and fix since the 1.0.83 CurseForge build,
including the 1.0.84-1.0.101 development work and the later 1.0.102-1.0.111 internal iterations.
It adds the optional Energy system (Energy Gate, Energy Relay Key, Energy Monocle, powered
Emancipation Grills, Compact Cognitive Dampeners, Armor Cages and Security Shroud buffers),
Project Stasis and the Void Doors, the Shroud Tech Artificial Gateway, the Black Mesa Approved
Armor Cage set, the Barred and Chain Link fence and gate sets, the Hidden Door, the Creative Relay
Key, Extraction Relay Key and Keycard Reverse Engineering Station, new themed keycards, the Wraith
armor set, the Compact Cognitive Dampener, the Vent and Deco Vent, the 3x3 QE Sliding Door,
Razor Wire, personalized Safety Signs and a long list of fixes. Existing 1.0.83 worlds load
normally. Clients and servers must both update.

## Configuration layout

All settings now live in one combined file, `config/NTM Doors/ntmdoors.cfg`, with four top-level
sections named after the old files: `ntmdoors` (Security Shroud tuning and armor lists),
`ntmdoors-recipes` (recipe switches), `ntmdoors-void` (Stasis overlays) and `ntmdoors-energy`
(Energy system settings), plus `ntmdoors-uhpc` for developer UHPC block and panel tuning (mining
time, hardness, explosion/breach resistance, harvest level and panel values) and `ntmdoors-signs`
for the client safety sign render distance (`render.RenderDistance`, default 48 blocks, 0 =
unlimited). Existing root-level
`config/ntmdoors*.cfg` files are migrated into the combined file on first launch and removed,
preserving their values. The derived `config/ntmdoors/void-*.txt` toggles read by InGameInfoXML
remain in their existing folder.

## Energy system

Energy is disabled by default in the `ntmdoors-energy` section of `config/NTM Doors/ntmdoors.cfg`;
the new items and blocks remain visible but inert, and existing device/armor behavior is unchanged
until enabled. The config supports live reload and validates partial or malformed edits without
losing the previous values.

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
- Item tooltips show the numeric `Energy: stored / capacity EU` line while keeping the standard
  durability bar.

## New Additions

- The creative tab is now named `Closedsecurity` (previously `NTM Doors`); the tab id `ntmdoors`
  is unchanged.
- Added the **Porthole Window Door** family: Porthole Window Door (1x2 single), Porthole Window
  Door (Double) (2x2 double) and Porthole Window Door (Double 3 by 3) (3x3 double). They reuse the
  office-door frame, collision, 30-tick swing animations and opening/closing latch sounds, with a
  dark grey handleless leaf, one circular steel-ring porthole per leaf (six hex bolts per ring,
  dark glass), a light grey lower kick plate and two outer-edge hinges. Normal, locked and security
  forms are appended after the Safety Signs so existing block and item IDs keep their positions;
  no crafting recipe.
- Added the **Hangar Door** (`ntmdoors:hangar_door`): a 27-wide by 14-tall grey portal-frame
  telescoping hangar door with a 25x12 opening, raised darker top/side trim, fixed overhead and
  floor tracks, and six light warm-grey ribbed leaves (three per side, each with a 2x2 grid and
  matching inner frame). The outer pair is stationary, the middle pair slides one leaf width and
  the centre pair two leaf widths, with the centre pair moving first and the middle pair second
  over 120 ticks (reversed on close); every parked leaf stays inside the frame on its own depth
  track. World light is blocked per block cell: the frame and stationary outer leaves stay opaque,
  while the 204 moving opening cells block skylight and block light while covered and clear at
  half-cell coverage as the leaves slide through the grid. A bounded relight runs whenever closing
  covers a new column, removing ghost light column by column while preserving real room light
  sources. The Hangar renderer lights faces per block cell and per vertex, sampling the air on each
  face's own side (and the adjacent opening cell for exposed edges of the stacked end leaves) so
  front and back keep independent light levels and gradients across the 27x14 plane. The runtime 27-group OBJ and seven per-group
  textures are generated by `source-art/hangar-door/build_hangar_door.ps1`. Normal, locked and
  security forms are appended after the Porthole Window Doors so existing block and item IDs keep
  their positions. Shared garage movement and stop cues are used for now; dedicated control logic,
  custom audio and a crafting recipe are not added yet.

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
- Added dimension-1000 overlay controls in the `ntmdoors-void` section of
  `config/NTM Doors/ntmdoors.cfg`: F3 coordinates, JourneyMap minimap, waypoints and map screens,
  and InGameInfoXML date/light/experience/ore/weather lines (derived toggles written to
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

### Vent Door

- Added the **Vent** (`ntmdoors:vent`), a 1x1x1 grey metal vent hatch that can be mounted on
  walls, floors and ceilings:
  - Clicking a vertical wall face mounts it flush against that wall, facing outward from the
    clicked face.
  - Clicking a block's top face mounts it on the floor, and clicking a block's underside mounts it
    on the ceiling; floor and ceiling mounts follow the placing player's horizontal facing.
  - The hinged seven-louver grille swings outward 90 degrees around its hinge axis in the mounted
    plane, staying inside its own cell so it cannot clip into neighbouring blocks. The grille uses
    a flat uniform grey finish and the housing frame a dark matte coated-metal texture. Collision,
    selection and the placement guard follow the mount.
  - Opening and closing play the appended `door_vent` sound event, a short non-motor startup cue
    cut from the Water Door's lever/unlock sound before the Water Door's panel begins moving.
- The Vent is registered in normal, locked and security forms, carries the tooltip `Pretty sus`,
  and has no crafting recipe yet. It is appended after every existing block and item so saved
  numeric IDs keep their positions. Existing wall-mounted Vents load unchanged as wall mounts.
- Also added the **Deco Vent** (`ntmdoors:vent_deco`), a separate static, hinge-free single-block
  version of the Vent without hinge knuckles or hinge barrels. It keeps the flat-grey louvred
  grille and dark matte housing, mounts on walls, floors and ceilings with the same click rules and
  oriented collision, has no moving parts, opening state, sounds or crafting recipe, and is
  appended after the Vent door forms and placed at the very bottom of the creative tab.

### QE Sliding Door (3x3)

- Added the **QE Sliding Door (3x3)** (`ntmdoors:qe_sliding_door_3x3`), a 3x3 scaled version of the
  existing 2x2 QE sliding door. Its model, frame, sliding panels, collision and 1.425-block panel
  travel are scaled 1.5x while keeping the original one-block wall depth; sounds and timing match
  the 2x2 door.
- It includes the same default grey-green paint and white repaint skins, so the screwdriver cycles
  between them. Normal, locked and security forms are appended after the Vent and Deco Vent so
  existing block and item IDs stay put; it has no crafting recipe yet.

### Razor Wire

- Added the **Razor Wire** (`ntmdoors:razor_wire`), a static, fence-top razor wire coil block
  built as a continuous four-turn octagonal dark wire helix wound with bright silver two-sided
  razor clips and held by two Y-shaped end supports. Adjacent same-facing blocks join into one
  continuous coil and hide the earlier block's outgoing end frame at the shared face. It rotates
  four ways horizontally with the player and renders as a 3D block and item.
- The wire has no collision box, so players can walk through it, but living entities inside are
  caught like cobweb (25% walking speed and damped jumping). Its selection outline matches vanilla
  cactus and touching it deals 2.5 hearts (5.0 damage) with the cactus damage source; it has none
  of the cactus block's growth, placement-support or neighbour-break rules.
- It is appended after the QE Sliding Door (3x3) so every existing block and item ID keeps its
  position, placed at the bottom of the creative tab after the Deco Vent, and has no crafting
  recipe. Its model and two 16x16 textures are original procedural NTM Doors assets; Industrial
  Renewal was visual reference only and no Industrial Renewal files, geometry or textures are
  included.

### Safety Signs

- Added **Safety Signs** (`ntmdoors:safety_sign`): flat, ultra-thin wall-mounted personalized
  ISO/ANSI-style safety signs with no header icons and a blank body box the player fills in: seven
  header signs with a fixed bold signal word and four lines, seven headerless colour signs with six
  lines, plus the two-line Room Identification Plaque with a 150% default text scale. There is no
  separate 3D frame; a single printed face quad sits just 0.0005 block off
  the wall (effectively flush, with a renderer depth offset). CAUTION, MANDATORY and PROHIBITED use
  the printed-label layout: rounded corners, a colored outer rim, a dark keyline and header strip,
  and a bold smooth sans-serif word over a plain body. WARNING uses its dedicated high-visibility
  reference: a bright yellow rounded plate with a black keyline/header band, heavy yellow WARNING
  word and yellow body. DANGER uses its reference design: a white rounded card with a thin black
  outer outline, white rim, black inner frame/header and a white-outlined red oval carrying a heavy
  white DANGER word, with a light body and dark player text. NOTICE uses its reference design with
  the same framed-card border treatment as the other signs: a white rounded card with a thin black
  outer outline, white rim and black inner frame, a MANDATORY-blue (#215E8F) rectangular header
  band inset inside the card with a heavy white NOTICE word, and a near-white body with dark
  player text.
  EMERGENCY uses its new red reference: a red plate with a thin black outer outline, white rim,
  diagonal red/white caution-stripe border, heavy white EMERGENCY header word and white player text
  underneath. Seven headerless colour signs complete the colour set, appended
  after PROHIBITED: BLUE (blue plate, white border), YELLOW (yellow plate, black border), ORANGE
  (caution yellow-orange plate, black border), GREEN (green plate, white border), BLACK (black
  plate, white border), RED (red plate, white border) and WHITE (white plate, black border). They
  reuse the same rounded rim/keyline frame with no header band, word or icon, use `#FFFFFF` text on
  the white-bordered BLUE/GREEN/BLACK/RED plates to match their borders, use dark text on
  YELLOW/ORANGE/WHITE, and reserve the whole inner plate for six body lines. The Room
  Identification Plaque finishes the set at item metadata 14: a small two-line slim plaque with a
  white rounded frame, #0A0A0A black interior and #FFFFFF text, its 260x112 plate centered in the
  transparent face, defaulting to 150% text. It has seven headerless-palette colour skins — BLACK
  (default), BLUE, YELLOW, ORANGE, GREEN, RED and WHITE — cycled with sneak + right click of the
  Screwdriver, stored as `skin` on the sign and shown in the editor preview; broken signs drop the
  plain default item without NBT skin. One block id carries
  fifteen templates, listed as separate named items in the creative tab: WARNING (bright yellow
  plate/rim/word, black keyline/header, dark text), CAUTION (yellow body/rim, dark header and
  keyline, yellow word), DANGER (white card, black frame/header, red oval with white word, dark
  text), NOTICE (white framed card, black inner border, MANDATORY-blue #215E8F inset header with
  white word, dark text), MANDATORY (white header/keyline, blue body), EMERGENCY (red plate, thin black
  outline, white rim, red/white caution-stripe border, heavy white word, white text), PROHIBITED
  (white body/rim, red header/keyline), then headerless BLUE, YELLOW, ORANGE, GREEN, BLACK, RED and
  WHITE (item metadata 7-13) and ROOM_PLAQUE (item metadata 14). Each header template has its own
  ISO 3864-2/3864-4 and ANSI Z535 colour scheme with a readable player text colour.
- Right-clicking a sign opens a simple vanilla-style editor for any player: dimmed world, title
  `Edit sign message`, flat live sign preview on the left, two plain text fields on the right for
  the room plaque, four for header signs or six for headerless signs, small Clear and Shift
  buttons under the preview, a `Size: 100%` button below them, and Cancel / Done at the bottom.
  Clear empties every line, Shift cycles the active line, and Size cycles the saved text scale
  (100% -> 115% -> 130% -> 150%; the room plaque starts at 150%) with
  an immediate preview update; when the body panel clamps the selected size for the current lines,
  the button shows the fitted percentage (for example `Size: 150% (fit 106%)`). There is no
  ownership, keycard or lock behaviour. Header signs hold four lines, headerless colour signs hold
  six and the room plaque holds two, each up to 16 printable ASCII characters (blank lines and a blank body are allowed);
  formatting codes, control characters and non-ASCII characters are stripped, and lines wider than
  the body panel are condensed. Body text is drawn in a smooth, bold Open Sans Bold glyph atlas
  instead of Minecraft's pixel font, with the same atlas and layout in the world renderer and the
  editor preview. World text uses explicit per-vertex colours and per-vertex normals matching the
  printed face (so shader packs light the glyphs like the face and its border instead of shading
  them as a back face) while raw lighting, colour-material, fog, blend and texture-environment
  state are reset/disabled, so light text keeps its exact colour (pure `#FFFFFF` on the
  white-bordered signs) instead of being shaded or dimmed grey. Placed signs render within the
  configurable `ntmdoors-signs.render.RenderDistance` (default 48 blocks, 0 = unlimited); farther
  signs are skipped before any sign draw work while their stored lines and scale stay intact.
  A stronger polygon offset keeps body text in front of the sign face at long range so it no
  longer disappears beyond a few metres. Body text is sized slightly larger to use the body panel
  better: Open Sans Bold at em 23 logical pixels, 26 px line pitch, a 102 px four-line block
  (154 px for six lines), still capped at 226 px maximum line width with horizontal condensing.
  The text scale is stored per sign (`textScale` in NBT, default 100 for older signs and 150 for
  the room plaque), synced by the server, and auto-fits inside the template's body panel with the used lines centred
  as a group: one-to-three-line header signs and up-to-four-line headerless signs can grow up to
  150%; four-line header bodies cap near 106% on WARNING/DANGER, 112% on NOTICE/EMERGENCY and 118%
  on CAUTION/MANDATORY/PROHIBITED; six-line headerless plates cap near 117% and five lines near
  141%, so nothing clips. Changes are validated and synced by the server; packets 56/57 carry six
  line slots and the server keeps the template's two, four or six lines.
- Signs mount wall-style on horizontal faces of solid blocks or any static chain-link fence cell
  (all 1x2, wide, 2x2 and 3x3 chain-link sets, at any height; fence gates are excluded). On fences
  the plate sits flush against the panel, arm or rim while the sign stays in the adjacent air cell.
  Clicking the top face of a solid block (or a horizontal side that cannot host a wall/fence sign)
  places a standing sign on a small wooden post (1x1 model pixel) in the cell above, facing the
  player four ways; the post top reaches 10 model pixels (0.625) so it rises a little way up
  behind the plate, with selection over the plate and post and collision on the thin plate plus
  wooden post. Seen from behind, every sign shows only a plain back face in its primary body
  colour (no mirrored face, header words, header bands or player text). Standing signs keep the
  same templates, skins, editor and render distance.
  Signs rotate four ways. Breaking a written sign destroys its text and scale and drops one blank
  sign of the same template; losing the supporting wall, fence or floor pops the sign off with the
  same blank drop. Pick-block also returns a blank sign of that template.
- Appended after Razor Wire so every saved block, item and tile-entity ID keeps its position (block
  752 after Razor Wire 751; item 4662 after Razor Wire 4661; network messages 56 and 57 appended).
  It sits at the bottom of the creative tab after Razor Wire and has no crafting recipe. The flat
  face OBJ, fifteen 260x200 template face textures plus six room-plaque colour skin faces, the
  16x16 oak wooden standing post texture, two 260x200 white-alpha back-face silhouette masks,
  body glyph atlas/metrics, fifteen 64x64 flat item icons
  and preview sheet are original procedural
  assets generated by
  `source-art/signage/build_signage.ps1`; header words, body glyphs and preview captions are
  rasterized from Open Sans Bold and ExtraBold for WARNING, DANGER, NOTICE and EMERGENCY (SIL OFL
  1.1), with the fonts and license kept source-art-only in `source-art/signage/fonts/`.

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
- The **Creative Keycard** tooltip now reads `Override EVERYTHING`.
- Added the **Creative Relay Key** (`ntmdoors:creative_relay_key`), a light-purple creative/debug
  key. Right-click a Keycard Scanner, Motion Sensor, Cognitive Dampener (including the compact
  plate) or Emancipation Grill to copy all of its assigned private keys and biometric IDs onto the
  key; sneak + right-click away from an interactive block opens the keycard viewer with every
  copied key and ID.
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

- Removed the worn Security Shroud armor HUD panel and the now-unused `energy.ShowArmorHud` config
  option; the standard durability bar, numeric tooltip energy line and The One Probe armor-cage
  readouts remain.
- Fixed Safety Signs switching to their plain back face when a player pressed against them from
  the front: the renderer now compares the camera against the actual printed face plane (including
  the fence mount inset) instead of the block cell centre, so wall and fence faces near the cell
  boundary keep showing the printed side unless the camera is truly behind the sign.
- Optimized the Armor Cage, Armor Cage (Wall Mount) and Armor Cage Ramp models: 5,231 hidden or
  coplanar triangles were removed (30,260 -> 25,029, 17.3% fewer) while keeping the rendered
  surface, bounds and glass panels unchanged.
- Ordinary concrete no longer has elevated blast resistance: plain, dyed, Builder's Choice, brick,
  pillar, rebar, asbestos, Aober Concrete, Moldy Debris, stairs and slabs now use vanilla concrete's
  explosion resistance, so TNT and normal explosions break them. Only the hard UHPC set is
  explosion-resistant; UHPC Panels remain soft (their default resistance is unchanged).
- WorldEdit copy/paste now preserves Barred Fences, Chain Link Fences (all sizes), Armor Cages,
  Armor Cage Wall Mounts and Armor Cage Ramps. Multi-cell structures defer their missing-part
  validation by one tick, so pasted cells are no longer destroyed when a neighbour update arrives
  before the rest of the piece is placed; dummy cells also repair their saved core link after a
  move. Genuinely stray cells are still removed one tick later, and breaking any cell still
  dismantles the whole piece.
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

### Additional fixes included from internal development iterations (1.0.102-1.0.111)

- Fixed the Energy Gate Forge Energy `getEnergyStored` readout recursing into itself and throwing a
  `StackOverflowError`, which could show `theoneprobe:default` on the gate HUD and break FE/RF
  readers.
- Trimmed one pixel from the bottom of the Breaker Relay Key and Emancipation Relay Key sprites so
  they match the height of the other relay keys.
- Third-party GT electric armor charging now works for GregTech CEu `ArmorMetaItem` pieces such as
  the electric helmet, not only vanilla `ItemArmor` subclasses.
- Removed the text progress bar from the Security Shroud tooltip; the numeric
  `Energy: stored / capacity EU` line remains (the worn-armor HUD panel has since been removed).
- Malformed or partial energy config rewrites are rejected during live reload, keeping the previous
  valid values instead of falling back to defaults.
- Fixed custom-rendered blocks disappearing at distance due to Minecraft's tile-entity
  render-distance cap. Chain Link Fences, Barred Fences, Armor Cages, Wall Mounts, Armor Cage
  Ramps, monitor desks, the Keycard Reverse Engineering Station and the mod's other custom-rendered
  devices now stay visible as far as the terrain render distance allows.

## Compatibility

- **Official CurseForge jar:** `ntmdoors-1.0.101.jar` with the SHA-256 recorded at the top of this
  note. Higher version numbers in project material (such as `1.0.102` through `1.0.111`) are
  internal development/testing iterations, not official CurseForge jars, and their changes are all
  included here.
- Existing 1.0.83 worlds load normally. Development worlds from the 1.0.84-1.0.111 iterations also
  load normally. New blocks, items, tile entities and network messages are appended and new NBT
  fields default safely; saved numeric registry IDs did not move.
- Debug Void Doors placed in earlier 1.0.89-1.0.90 development builds may need to be broken and
  replaced because of the vanilla-door facing rework.
- Clients and servers must both update to 1.0.101.
- Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31 are required; no NTM installation is required.
  JEI or HEI remains optional for the Grill filter overlay.
- All settings live in `config/NTM Doors/ntmdoors.cfg` under the `ntmdoors`, `ntmdoors-recipes`,
  `ntmdoors-void` and `ntmdoors-energy` sections. Existing root-level `config/ntmdoors*.cfg` files
  are migrated automatically on first launch with their values preserved; the Energy system remains
  disabled by default.
- Optional GregTech CEu, The One Probe and Forge Energy (FE/RF) integration is loaded only when
  those mods are present; no GregTech installation is required.
