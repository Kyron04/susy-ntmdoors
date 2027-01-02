# NTM Doors

Standalone Forge 1.12.2 port of the HBM's Nuclear Tech Mod multiblock door system, security
equipment and concrete building set.

| Component | Version |
|---|---|
| Minecraft | 1.12.2 |
| Forge | 14.23.5.2847+ (tested on 14.23.5.2860) |
| Chisel | 1.12.2-1.0.2.45 (required) |
| CTM | 1.12.2-1.0.2.31 (required by Chisel on the client) |
| JEI/HEI | Optional; enables the Grill filter overlay |
| Java (build) | JDK 8 |

## Official CurseForge release version

The official CurseForge release for this launch is **1.0.101 Pre Release** (`ntmdoors-1.0.101.jar`).
Higher version numbers seen in project material — including `1.0.102` through `1.0.111` in
`CHANGELOG.md`, development jars, build history and source-art notes — are from internal development
testing and iterations. They are **not** official CurseForge jars, and their changes are all included
in the official 1.0.101 build. Always identify the official CurseForge download by the jar attached
to the CurseForge release and the SHA-256 recorded in `CURSEFORGE-CHANGELOG-1.0.101.md`.

## Overview

NTM Doors adds 46 multiblock doors, keycard and biometric access control, keypads, safes, monitors,
motion sensors, speakers, the Emancipation Grill, the concrete and HL Blocks building sets and the
configurable Security Shroud armor set. It is a standalone port: no NTM installation is required, and
every model, texture and sound is bundled.

The project is a port of the door system, security equipment and concrete building set from
**HBM's Nuclear Tech Mod** by HBM (Bobcat) and contributors, with the concrete set sourced from
**HBM's Nuclear Tech Mod Community Edition (NTM CE)** by Warfactory-Official and contributors. HBM
and NTM CE both ship a GPL-3.0 `LICENSE`; NTM Doors therefore treats their material under GPL-3.0
and the project as a whole is licensed **GPL-3.0-only**. The HL Blocks assets remain available under
LGPL-3.0. The GPL-3.0-only grant covers the original code and original assets; the third-party asset
exceptions are listed in [NOTICE](NOTICE) and [docs/licensing.md](docs/licensing.md). See
[LICENSE](LICENSE) and [CREDITS.md](CREDITS.md) for the license text, attribution and the
ported/original breakdown.

The build version is in `gradle.properties` (`mod_version`); it is currently set to the official
CurseForge launch version, `1.0.101`. Higher version numbers in the changelog and development
history are internal test iterations, not official CurseForge releases. HBM source design
reference: https://github.com/HbmMods/Hbm-s-Nuclear-Tech-GIT

## Requirements

- Minecraft 1.12.2 with Forge 14.23.5.2847 or newer.
- Chisel 1.12.2-1.0.2.45. It is required at runtime, not only for building.
- CTM 1.12.2-1.0.2.31. Chisel requires it on the client at runtime.
- JEI or HEI is optional. The Emancipation Grill filter overlay loads only when one is present.
- Building from source requires JDK 8; ForgeGradle 2.3 and Gradle 4.x do not run on newer JDKs.

## Installation

1. Install Minecraft Forge 14.23.5.2847 or newer for Minecraft 1.12.2.
2. Put the Chisel 1.12.2-1.0.2.45 jar, the CTM 1.12.2-1.0.2.31 jar and
   `ntmdoors-<version>.jar` in the `mods` folder.
3. Launch the game. No NTM installation is required; CTM is Chisel's required companion.
4. Install the same jar on both client and server. The Grill console and device packets require both
   sides to run the same version.

## Contents

- [Overview](#overview)
- [Requirements](#requirements)
- [Installation](#installation)
- [Configuration](#configuration)
- [Features](#features)
- [Energy system](#energy-system)
- [Security Shroud](#security-shroud)
- [Emancipation Grill](#emancipation-grill)
- [Project Stasis](#project-stasis)
- [Crafting](#crafting)
- [Recipe configuration](#recipe-configuration)
- [Motion Sensor appearance](#motion-sensor-appearance)
- [Included door assets](#included-door-assets)
- [Tuning to match the real models](#tuning-to-match-the-real-models)
- [Not included](#not-included)
- [Concrete and HL Blocks](#concrete-and-hl-blocks)
- [Compatibility](#compatibility)
- [Building from source](#building-from-source)
- [Contributing](#contributing)
- [License and credits](#license-and-credits)
- [AI assistance](#ai-assistance)

## Configuration

All settings live in one combined file, `config/NTM Doors/ntmdoors.cfg`, grouped under
top-level sections:

- `ntmdoors` — Security Shroud armor tuning and accepted armor item lists.
- `ntmdoors-recipes` — recipe category switches.
- `ntmdoors-void` — Project Stasis overlay and HUD toggles.
- `ntmdoors-energy` — optional Energy system settings (disabled by default).
- `ntmdoors-uhpc` — developer tuning for Ultra High Performance Concrete and its decorative panel.
- `ntmdoors-signs` — safety sign client render distance (default 48 blocks; 0 = unlimited).

Existing root-level `config/ntmdoors.cfg`, `config/ntmdoors-recipes.cfg`,
`config/ntmdoors-void.cfg` and `config/ntmdoors-energy.cfg` files are migrated into the combined
file on first launch and removed; their values are preserved. The derived
`config/ntmdoors/void-*.txt` toggles read by InGameInfoXML stay in their existing folder.

## Features
* Energy system (disabled by default): the Energy Gate accepts GTCEu EU, Forge Energy FE/RF and
  distributes it wirelessly to linked Emancipation Grills, Compact Cognitive Dampeners and Armor
  Cages/Wall Mounts. The Energy Relay Key manages links and the Energy Monocle displays them in
  blue. Security Shroud armor has per-piece energy buffers and drains while its abilities run. All
  tuning lives in the `ntmdoors-energy` section of `config/NTM Doors/ntmdoors.cfg`; see
  [Energy system](#energy-system).
* Security Shroud armor set: helmet, chestplate, leggings and boots rendered from custom OBJ models
  with their own layer textures. By default the pieces have 2500 durability and 20 total armor
  points; the full set makes Motion Sensors and Emancipation Grills ignore the wearer. Every effect
  and the list of accepted armor items are tunable in the `ntmdoors` section of
  `config/NTM Doors/ntmdoors.cfg`.
* Wraith Helmet (`ntmdoors:wraith_helmet`): a creative-only helmet rendered from its own blocky
  OBJ model with a supplied orange-and-dark 16x16 item icon and placeholder layer textures using the
  Blockbench model's near-black grey, vibrant orange and charcoal maps. The model has orange side
  columns joining the stepped face fills to the wrap ring, an orange top front bar and a stepped
  orange top crest connected to the ring's rear bar. It shares the Security Shroud material's
  configured durability and helmet protection but has no Security Shroud tooltips, item-list
  enrollment, or effects yet, and has no crafting recipe. All four Wraith armor pieces use orange
  (gold) item names and tooltip titles matching their orange-and-dark sprites.
* Wraith Chestplate (`ntmdoors:wraith_chestplate`): a creative-only chestplate rendered from its own
  blocky OBJ model with a supplied orange-and-dark 16x16 item icon and a baked armor-layer atlas.
  The model is a 1 px charcoal/orange shell with raised black torso panels (including a front
  staircase flanking the flush amber/gold chest core), a fully raised black back, raised
  shoulder-front caps, charcoal belt tabs and burnt-orange arm panels. It shares the Security
  Shroud material's configured durability and chestplate protection but has no Security Shroud
  tooltips, item-list enrollment, or effects yet, and has no crafting recipe.
* Wraith Leggings (`ntmdoors:wraith_leggings`): creative-only leggings using the supplied
  orange-and-dark 16x16 item icon. They share the Security Shroud material's configured durability
  and leggings protection but have no Security Shroud tooltips, item-list enrollment, effects, or
  movement speed bonus yet, and wear the default vanilla armor model with a placeholder layer
  texture until a custom leggings model is made. They have no crafting recipe.
* Wraith Boots (`ntmdoors:wraith_boots`): creative-only boots using the supplied orange-and-dark
  16x16 item icon, completing the four-piece Wraith armor item set. They share the Security Shroud
  material's configured durability and boots protection but have no Security Shroud tooltips,
  item-list enrollment, effects, or lethal-fall protection yet, and wear the default vanilla armor
  model with a placeholder layer texture until a custom boots model is made. They have no crafting
  recipe.
* Multiblock doors of any footprint, placed in one click, rotate with the player, removed as one piece
* Core tile entity with state machine CLOSED / OPENING / OPEN / CLOSING, synced to clients
* Redstone from any cell of the door (edge triggered), right click toggle
* Swing-away office, Porthole Window and Facility doors: a hand open (including the Creative
  Keycard) swings the leaf away from the player's side, so a player on the front opens toward the
  back and a player on the back opens toward the front. Redstone, keypad, scanner, system and
  terminal opens keep the default front swing. Single and 2x2 leaves pivot inside their doorway
  cells; the 3x3 versions reserve one extra back clearance cell in their footprint for the away
  swing.
* Every door is also registered as a locked copy named `<door>_locked`, and as a `<door>_security`
  copy that opens only to a keycard scanner, the Creative Keycard directly, a Security terminal's
  linked door controls, or an owner-enabled redstone/gate link. Normal and locked doors respond to
  redstone; security doors refuse it by default, as they do hand clicks. A
  security door records the player who placed it as its owner; that owner can sneak + right-click
  it with the Redstone Monocle to opt it in to redstone and Redstone Gate links. Security doors
  placed before this owner tracking was added have no recorded owner and cannot be enabled until
  they are replaced. All 46 doors, including both silo hatches, the office-door family, the
  Porthole Window Door family, the Hangar Door, the Roller Curtin, the Security Door family
  (single, double and 3 by 3), the Facility Door family (single, double and 3 by 3; see below),
  the Test Door, the Hidden Door, the Barred Gate, the Chain Link Fence Gates, the Vent and the
  3x3 QE Sliding Door, now have normal, locked and security forms.
  Security doors take three real hours to mine with any tool, and keypads may bind and drive locked
  doors exactly like normal ones; security doors are off limits to keypads.
* Hidden Door (`ntmdoors:hidden_door`): a 1x2x1 hinged door with a thin, 1-block-deep brown frame,
  dark-grey subtle-noise front faces and door leaf, and silver rear hinges. The leaf swings 90
  degrees inward around its left-side hinge axis into the frame. Sneak + right-clicking the closed
  door's front face with a block item assigns that block's texture to the clicked top or bottom
  half of the full 1x1 front tile (frame strips plus door leaf); the block registry name and
  metadata are saved in the door's NBT and synced to clients, and the front halves use the world
  lightmap and block-style shading/AO of their adjacent air cells. It is registered in normal,
  locked and security forms; a crafting recipe is not implemented yet.
* Barred Gate (`ntmdoors:barred_gate`): a 1x2x1 swinging barred door with a thin near-black leaf:
  a 1 px perimeter frame around a 4x4 lattice of intersecting bars, a solid right-side plate with
  four bolts and a small recessed keyhole, and two left-side hinge barrels. The closed leaf is
  centred in its cell like the Barred Fence panels, so adjacent gates and fences share one depth
  plane. Its hinge barrels and rotation axis lie in the leaf panel plane, so the whole leaf swings
  90 degrees inward on its axis without shifting ahead of the bars or fence plane, with a dedicated
 open/close audio cue. It is registered in normal, locked and security forms after the Hidden Door, so
  every existing numeric block and item ID stays unchanged; a crafting recipe is not implemented
  yet.
* Chain Link Fence Gate (`ntmdoors:chain_link_fence_gate`): a 1x2x1 swinging gate with a round
  tubular silver steel frame, round middle crossbar, flat inner tension bars, fine woven diamond
  chain-link lattice with knuckle loops, and two left-side hinge barrels. The closed panel is
  centred in its cell; the whole leaf spins 90 degrees inward on its panel-plane hinge axis with
  the same 30-tick timing as the Barred Gate, with a dedicated short chain-link rattle cue
  (`door_chain_link_gate`) at the start of both opening and closing. Adjacent gates of the same
  facing and form (normal, locked or security) link into one row and open and close together, and
  pair from the end of the row into mirrored double doors: each pair hinges on its outer edges and
  the leaves meet and swing inward from the middle, with an odd leftover gate keeping its normal
  hinge. It is registered in normal, locked and security forms after the barred fence blocks so
  every existing numeric block and item ID (including the fences) stays unchanged; a crafting
  recipe is not implemented yet.
* Vent (`ntmdoors:vent`): a 1x1x1 grey metal vent hatch placeable on walls, floors and ceilings,
  with a flat-grey seven-louver grille and a dark matte coated-metal housing frame.
  Clicking a vertical wall face mounts it flush against that wall facing outward, clicking a block's
  top face mounts it on the floor, and clicking a block's underside mounts it on the ceiling; floor
  and ceiling mounts follow the placing player's horizontal facing. Its hinged seven-louver grille
  swings outward 90 degrees around its hinge axis in the mounted plane, staying inside its own cell
  so it does not clip into neighbouring blocks, with collision, selection and the placement guard
  following the mount. Opening plays the short non-motor lever/unlock startup cue from the Water
  Door before that door's panel moves, and closing plays the same cue through the appended
  `door_vent` sound event. It has normal, locked and security forms, a `Pretty sus` tooltip, and no
  crafting recipe yet. Existing wall-mounted Vents load as wall mounts, and the door is registered
  after every existing block and item so saved numeric IDs keep their positions.
* Deco Vent (`ntmdoors:vent_deco`): a separate static, hinge-free version of the Vent hatch with the
  same flat-grey louvred grille and dark matte housing but no hinge knuckles or hinge barrels. It is
  a single decorative block with no moving parts, opening state, sounds or crafting recipe, mounts on
  walls, floors and ceilings using the same click rules as the Vent (with matching oriented
  collision), is registered after the Vent door forms and sits at the very bottom of the creative
  tab.
* QE Sliding Door (3x3) (`ntmdoors:qe_sliding_door_3x3`): the 2x2 QE sliding door scaled 1.5x on
  width and height to a 3x3 footprint, keeping the same frame, sliding glass panels, 10-tick slide,
  sounds and default grey-green plus white screwdriver skins. It has normal, locked and security
  forms, is registered after the Deco Vent so every existing block and item ID keeps its position,
  and has no crafting recipe yet.
* Porthole Window Doors (`ntmdoors:porthole_window_door`, `porthole_window_door_double`,
  `porthole_window_door_double_3x3`): the Porthole Window Door (1x2 single), Porthole Window Door
  (Double) (2x2 double) and Porthole Window Door (Double 3 by 3) (3x3 double) are new doors that
  reuse the office-door frame geometry, collision, 30-tick swing animation and `door_latch` opening
  and closing sounds; hand opens swing away from the player's side (the 3x3 reserves one back
  clearance cell for that swing). Each dark grey leaf has a circular steel-ring porthole with six hex bolts
  around the ring, dark glass over a black backing disc, a light grey steel kick plate near the
  base and two simple outer-edge hinges, with no handle. The single is hinged on the right jamb,
  the double pair hinges on the two outer jambs, and the 3x3 is the 2x2 double scaled 1.5x. Models
  and the shared 64x128 atlas are generated procedurally by `source-art/porthole-doors/`; all
  three have normal, locked and security forms appended after the Safety Signs so every earlier
  block and item ID keeps its position, and have no crafting recipes yet.
* Hangar Door (`ntmdoors:hangar_door`): a 27-wide by 14-tall telescoping hangar door with a grey
  steel portal frame (1-block border around a 25x12 opening), raised darker trim along the top and
  sides only (no bottom trim), and fixed overhead and floor tracks on three depth layers. Six
  light warm-grey ribbed leaves (three per side, each with a 2x2 leaf grid, matching inner frames,
  top hangers, rollers and axles) sit on the three tracks. The outer pair stays fixed at the ends;
  the middle pair slides one leaf width outward behind the outer pair, and the centre pair slides
  two leaf widths outward behind the middle pair. Opening moves the centre pair first and the
  middle pair second over 120 ticks, closing reverses the same timeline, and every parked leaf
  stays inside the frame on its own depth layer. Collision and selection keep the frame and outer
  leaves static while four boxes follow the moving leaves. The normal, locked and security forms
  are appended after the Porthole Window Doors so every earlier block and item ID keeps its
  position. For now the door reuses the shared garage movement loop and stop cues; dedicated
  hangar control logic, custom audio and a crafting recipe are not added yet. The runtime OBJ and
  seven per-group textures are generated by `source-art/hangar-door/`.
* Roller Curtin (`ntmdoors:roller_curtin`): a 3x3 tile door (0x85949E grey-blue painted metal)
  built from two-sided slats with rolled top lips, a dark gap core, a slim top header with an
  inset front trim panel, a bent bottom rail with a centred pull handle and 1 px side guide
  channels with dark inner seals. It extends by one block across (4x3, 5x3 ...) and above
  (3x4, 4x4 ...) up to 12x12: using another Roller Curtin item on the outer half-block band of
  the door's left, right or top edge grows the door by one column or row. The frame extends
  modularly, the pull handle re-centres on the whole door (on the middle block for odd widths,
  across the seam between the two middle blocks for even widths) and the slats rescale to fill
  the new height at a uniform pitch (14 slats at 3 high, 19 at 4, 24 at 5, 30 at 6 ...). The
  curtain rolls up into the header over 70 ticks and is clipped at its underside; the travel is
  the curtain opening height, so the bottom rail with the pull handle comes to rest directly
  under the header at the top of the frame instead of vanishing, while the header and guides
  stay in place. Collision and selection follow the rising curtain. The mesh
  is generated per footprint at runtime (`RollerCurtinGeometry`) instead of an OBJ file, and the
  saddle-noise textures are generated by `source-art/roller-curtin/build_roller_curtin.ps1`.
  The screwdriver cycles seven finishes: default grey-blue (`0x85949E`), red, yellow, blue,
  green, black and orange (the painted slats, lips, frame/rail and fascia swap; the dark gasket
  and bare metal handle stay the same).
  Normal, locked and security forms are appended after the Hangar Door so every earlier block and
  item ID keeps its position. It reuses the shared garage movement loop and stop cues and has no
  crafting recipe yet.
* Security Door family (`ntmdoors:security_door`, `security_door_double`,
  `security_door_double_3x3`): sliding doors styled after the Black Mesa SECURITY door, with flat
  black steel casings, thin inner lips and dark reveal strips around leaves whose 256x512 SECURITY
  faces (keypad, flat bolts, flat bottom louver) are decoded Black Mesa textures (third-party; see
  [NOTICE](NOTICE)). There are no hinges and no modelled relief. The 1x2 single leaf slides 0.83
  blocks to the viewer's right (local -X) over 30 ticks and is clipped at the inner right casing
  edge; its footprint is only the 1x2 doorway, so blocks can be placed directly on the right. The
  2x2 double has two mirrored leaves that meet at the centre and slide apart 0.915 blocks each
  into the outer casings, and the 3x3 double is the same layout scaled 1.5x with 1.3725-block
  travel; neither double has pocket cells either. Only the viewer's left leaf carries a keypad,
  on its left edge from the front and its right edge from behind, so each face has a single
  keypad; the right leaf uses plain no-keypad faces. The single and double doors are offset 0.288
  blocks toward the player (0.182 for the 3x3) so the front of the casing sits on the side of the
  block nearest the player like a vanilla door; static casing, moving-leaf collision and selection
  boxes follow the same offset. Their double face copies paint out the bolts
  along the inner edges where the leaves meet, and the mirrored left-leaf back keeps the SECURITY
  wordmark readable. Opening swaps the keypad leaf from the red-LED closed face to the green-LED
  open face; the plain right-leaf faces do not change. The OBJs (12 groups / 60 quads single, 15
  groups / 66 quads per double), four generated 16x16 noise tiles and six seam-cleaned double face
  derivations (four keypad copies plus two plain copies) are produced by
  `source-art/security-door/build_security_door.ps1`;
  the single template and Blockbench review project live in `ntmdoors-preview/`. Normal, locked
  and security forms are appended after Roller Curtin (single, double, 3x3 order) so every earlier
  block and item ID keeps its position; they reuse the shared sliding-door sound cues and have no
  crafting recipe yet.
* Facility Door family (`ntmdoors:facility_door`, `facility_door_double`,
  `facility_door_double_3x3`): painted single-leaf swing doors in a brushed stainless steel casing,
  styled after corridor double doors. The painted leaf panel keeps its default warm off-white
  finish; the Screwdriver (sneak + right click) cycles it through seven alternate Roller Curtin
  finishes — grey-blue (`0x85949E`), red, yellow, blue, green, black and orange — using the same
  saddle-noise texture as the Roller Curtin body. The stainless casing, kick plates, trim, gasket
  and glass stay the same on every finish. Each leaf also has a smooth-noise
  stainless kick plate with folded top lip on both faces and a narrow vertical clear glass vision
  panel with satin steel trim and a dark rubber gasket beside the latch edge; there are no handles
  or screws. The stainless casing carries a stepped inner lip and dark rubber gasket lining the
  leaf gap. The 1x2 single, 2x2 double and 3x3 double use the standard office-door swing helpers
  (`officeDoorSingle`, `officeDoorDouble`, `officeDoorScaled`) for footprint, collision, 30-tick
  swing timing, hinge pivots and `door_latch` sounds; hand opens swing away from the player's side
  (the 3x3 reserves one back clearance cell for that swing), while other controls keep the default
  front swing. The double leaves are mirrored with their
  vision panels near the centre meeting edge and a narrow dark rubber meeting seal along the seam;
  the 3x3 double is the 2x2 layout scaled 1.5x. The three runtime OBJs (2 groups / 106 faces / 212
  triangles single; 3 groups / 193 faces / 386 triangles per double) and the eight shared 64x32
  atlases (seven 16x16 material tiles each; the default atlas keeps the off-white leaf tile and
  the seven alternate atlases recolour only that tile) are generated by
  `source-art/facility-door/build_facility_door.ps1`. The window glass tile is a clear cutout with
  opaque pale side columns only; thin top and bottom rim strips in the model sample that column and
  are one-sixteenth of the pane width tall, the same world thickness as the side rims, so all four
  rims match and both mirrored leaves read the same through the runtime door renderer's binary
  cutout alpha. Normal, locked and
  security forms are appended after the Security Door family so every earlier block and item ID
  keeps its position; no crafting recipe yet.
* Reinforced Glass (legacy registry name `ntmdoors:bulletproof_glass`): a basic static 1x1x1
  decorative security-glass block. Its 64x64 RGBA glass texture has a clean cool blue-green tint with only fine per-pixel
  grain (no baked blotches or glare that repeat per block) and a uniform 8x8 grid of opaque 1 px
  metallic wire lines (`rgb(128, 158, 168)`) with no node squares; the grid line positions tile
  seamlessly across block boundaries. The 1 px black frame
  uses a 16x16 dark-grain texture and is drawn with six thin glass faces and 12 full-length frame
  beams by a dynamic baked model (`BulletproofGlassModel`). The block passes face-neighbour and
  edge-diagonal occupancy to the model through an unlisted extended-state property, so metadata
  stays 0. Glass faces toward adjacent glass blocks are omitted, so connected glass is one
  continuous sheet and a 3x3 wall keeps its black border only around the outer perimeter. Each
  glass face is cropped 1 px inside every edge whose outer beam is present, so translucent glass
  never sits over a black frame face in the same plane and the border stays visible regardless of
  quad draw order. Frame
  beams appear along outer creases, and concave vertical corners (two horizontal glass neighbours
  with an open diagonal air cell, such as an L-shaped wall or the inside corner of a glass
  enclosure) get one full-height inner post placed in that open diagonal cell so it is visible at
  the corner and meets neighbouring outer rails; horizontal concave creases get no inner beam, so
  stepped/offset corners do not sprout short stubs, and solid glass interiors stay beam-free. It
  renders in the translucent layer with neighbour-brightness sampling like vanilla
  glass, blocks no light and drops itself. `shouldSideBeRendered` always returns true so
  neighbour-based face-list culling in renderers such as Celeritas cannot drop inset beam faces
  whose quad direction points at an opaque neighbour. The held-item model draws the glass before the frame
  beams and uses the same nominal `CUTOUT` / translucent `canRenderInLayer` setup as GregTech's
  tempered glass, so the frame stays visible on the item in first person. Hardness
  5.0 and base explosion resistance 30.0 (Forge resistance 18.0, enough to survive ordinary TNT)
  are provisional defaults until the planned UHPC-style config section is added. Registered after
  the newest door forms so every earlier block and item ID keeps its position, sits at the bottom
  of the creative tab after the safety signs and has no crafting recipe yet. Black Mesa's
  `glass/unbreakable` wire-mesh security window was checked as a visual reference only; no Black
  Mesa files are included.
* Reinforced Glass Slab (`ntmdoors:reinforced_glass_slab`): the fence/wall variant of Reinforced
  Glass, a full-height 16x16 panel half a block thick (8 px) centered in the block footprint. It
  has a four-way horizontal `facing` stored in metadata (0-3; faces the player when placed) and
  collision/selection bounds matching the 8 px panel. The same wire-grid glass and dark-grain
  frame textures are wrapped into an 8 px-thick edge frame by the dynamic
  `ReinforcedGlassSlabModel`: two broad glass faces are always drawn; slab neighbours on the
  panel's in-plane ends hide internal end posts and any slab directly above/below hides internal
  top/bottom rails, so straight runs and stacked slabs form one continuous wall. Horizontally,
  slabs also connect like fences to adjacent slabs in all four directions regardless of the
  neighbour's facing: a slab on either thickness-axis side adds a full-height 8 px glass arm to
  the panel and the receiving perpendicular slab hides its end post at the joint, so 90 degree
  corners join without a junction post cutting across the glass. At an L corner the open end of
  the panel is trimmed back to the arm's outer face; its trimmed corner face stays glass-only
  (a full-height glass end face aligned with the arm's broad glass face plus top/bottom frame
  caps, with no end post) so the corner side shows glass instead of a black post rim, the main
  broad glass face is cut where a perpendicular
  arm attaches so the two glass sheets meet cleanly at 90 degrees, and face UVs are derived from
  model-space bounds so the wire grid stays aligned across trimmed panels, arms and joints. Broad
  glass faces are cropped to the opening inside the frame border (1 px at end posts and
  top/bottom rails, 4 px at a trimmed corner), leave concave-corner notches open for the filler
  caps, and the trimmed corner end face and arm faces stop at their rails and caps, so
  translucent glass never covers a frame border or cap in the same plane. A slab directly above
  or below, whatever its thickness axis, marks a vertical seam: top/bottom rails,
  trimmed-corner rail caps and arm rails are hidden there and the glass extends to the seam, so
  stacked corners and junctions — including one where the corner slab is rotated 90 degrees
  relative to the layer below — render as one continuous glass wall with borders only at the
  exposed top and bottom. A diagonal cell occupied by any slab, whatever its facing, closes the
  concave corner filler and its glass notch so rotated stacked corners sprout no seam caps.
  Concave coplanar corners get thin 1 px frame caps on both broad faces and two full-depth reveal
  faces toward the glass opening. Frame boxes
  and corner reveal faces keep their faces toward the glass opening so the 8 px frame depth and
  back stay visible through the translucent panel and continue around concave corners, while the
  corner broad-face caps avoid a full solid filler box. `shouldSideBeRendered` always
  returns true so renderers that cull a whole face direction against an opaque neighbour (such as
  Celeritas) cannot drop the inner rail, post and corner faces. Full Reinforced Glass blocks
  never connect to slabs. Same translucent layer, neighbour-brightness
  sampling, provisional hardness 5.0 /
  resistance 30.0 and no-recipe setup as Reinforced Glass; registered and appended to the creative
  tab immediately after Reinforced Glass so earlier IDs keep their positions.
* Razor Wire (`ntmdoors:razor_wire`): a static, fence-top razor wire coil block built as a
  continuous four-turn octagonal dark wire helix wound with bright silver two-sided razor clips
  and held by Y-shaped end supports. Adjacent same-facing blocks join into one continuous coil and
  hide the earlier block's outgoing end frame at the shared face. It rotates four ways horizontally
  with the player and has no collision box, so players can walk through it, but living entities
  inside are caught like cobweb (25% walking speed and damped jumping). Its selection outline
  matches vanilla cactus, and touching it deals 2.5 hearts (5.0 damage) with the cactus damage
  source, without the cactus block's growth, placement-support or neighbour-break rules. It is
  registered after the QE Sliding Door (3x3) so every existing block and item ID keeps its position,
  sits at the bottom of the creative tab after the Deco Vent, and has no crafting recipe. Its model
  and two 16x16 textures are original procedural NTM Doors assets; Industrial Renewal was visual
  reference only and no Industrial Renewal files, geometry or textures are included.
* Safety Signs (`ntmdoors:safety_sign`): a flat, ultra-thin wall-mounted safety face with a live
  player-written body, using ISO 3864-2/3864-4 and ANSI Z535 danger-level colour conventions. One
  block id carries fifteen templates, listed as separate named item subtypes in the creative tab:
  WARNING (bright yellow rounded plate, black keyline/header band, heavy yellow WARNING word,
  dark body text), CAUTION (yellow body, black text), DANGER (white rounded card, thin black
  outline, black frame/header, white-outlined red oval with a bold white DANGER word, dark body
  text), NOTICE (white framed card with thin black outer outline, white rim and black inner frame,
  MANDATORY-blue (`#215E8F`) inset header band with a heavy white NOTICE word, dark body text),
  MANDATORY (white
  header and blue body, white text), EMERGENCY (red plate with a thin black outline, white rim,
  diagonal red/white caution-stripe border, heavy white EMERGENCY word and white body text) and
  PROHIBITED (white body with a red header, black text). Seven headerless colour signs complete
  the set, appended after
  PROHIBITED as item metadata 7-13: BLUE (blue plate, white border), YELLOW (yellow plate, black
  border), ORANGE (caution yellow-orange plate, black border), GREEN (green plate, white border),
  BLACK (black plate, white border), RED (red plate, white border) and WHITE (white plate, black
  border), then the Room Identification Plaque at item metadata 14: a small two-line slim plaque
  with a white rounded frame, `#0A0A0A` black interior and `#FFFFFF` text, its 260x112 plate
  centered in the transparent face, defaulting to 150% text. The plaque has seven headerless-palette
  colour skins — BLACK (default), BLUE, YELLOW, ORANGE, GREEN, RED and WHITE — cycled with sneak +
  right click of the Screwdriver and stored as `skin` on the tile entity; broken or pick-blocked
  signs drop the plain default plaque item with no NBT skin. The white-bordered signs use matching
  `#FFFFFF` body text; YELLOW, ORANGE and WHITE use dark text. Headerless signs have no header
  band, icon or word; they reuse the same rounded rim/keyline frame, and their whole inner plate
  holds up to six body lines. There are no header icons and no separate 3D frame. CAUTION, MANDATORY and PROHIBITED use rounded corners, a colored
  outer rim, a dark keyline/header strip and a bold smooth sans-serif word over a plain body;
  WARNING, DANGER, NOTICE and EMERGENCY follow their dedicated reference designs. A single printed
  face quad sits 0.0005 block off
  the wall, effectively flush, with a renderer depth offset to prevent z-fighting; the live text
  uses a stronger polygon offset so it remains visible in front of the face at long range instead
  of disappearing after a few metres. On the mod's static chain-link fences the sign stays in the
  adjacent air cell while its plate slides back flush against the panel, arm or rim (edge clicks
  stay at the cell boundary). Header signs hold four lines, headerless signs six and the room
  plaque two, each up to 16 printable ASCII characters, drawn in a larger bold smooth Open Sans
  Bold glyph atlas sized to fill the body panel rather than Minecraft's pixel font. Right-clicking
  opens a simple vanilla-style editor for any player: flat sign preview on the left (using the same
  body font and layout as the world sign), two plain text fields on the right for the room plaque,
  four for header signs or six for headerless signs, Clear, Shift and Size buttons, and Cancel and
  Done at the bottom. Size cycles each sign's saved text scale (100%, 115%, 130% or 150%; the room
  plaque defaults to 150%) and shows the fitted percentage
  when the body panel clamps it; used lines are centred as a group and the scale auto-fits inside
  the template's body panel so text never overflows. There is no ownership or locking. Signs mount
  wall-style on horizontal faces of solid blocks or any static chain-link fence cell (all 1x2,
  wide, 2x2 and 3x3 chain-link sets, at any height; fence gates are excluded) and rotate four ways
  horizontally. Clicking the top face of a solid block (or a horizontal side that cannot support a
  wall/fence sign) places a standing sign on a small wooden post in the cell above, facing the
  player; the post rises a little way up behind the plate, selection covers the plate and post and
  collision uses the thin plate plus wooden post. Seen from behind, every sign shows only a plain
  back face in its primary body colour, never mirrored text, header words or header bands.
  They break into one blank sign of the same template with their text and scale destroyed; losing
  the supporting wall, fence or floor pops the sign off with the same blank drop. Appended after Razor Wire (block 752 after 751, item 4662 after
  4661, tile entity and network messages 56/57 appended) so every saved ID stays put; no crafting
  recipe. The flat face OBJ, fifteen 260x200 template face textures plus six room-plaque colour
  skin faces, the 16x16 oak wooden standing post texture, two 260x200 white-alpha back-face
  silhouette masks, body font atlas/metrics and fifteen 64x64
  item icons are original procedural assets
  built by `source-art/signage/`; header words,
  body glyphs and preview captions are rasterized from Open Sans Bold (and ExtraBold for WARNING,
  DANGER, NOTICE and EMERGENCY) under SIL OFL 1.1, with the font files and license kept only in
  `source-art/signage/fonts/`. World text quads carry per-vertex normals matching the printed face
  so shader packs light the glyphs like the face and border, while fixed-function lighting, colour
  material and fog are disabled, so the white text on the white-bordered dark signs renders pure
  `#FFFFFF`. Placed signs render within a configurable client distance (default 48 blocks; set
  `render.RenderDistance` to 0 for unlimited) and beyond it are skipped before any sign draw work
  without losing their stored text; see [Safety sign configuration](docs/sign-config.md).
* 3 by 1 Chain Link Fence Gate (`ntmdoors:chain_link_fence_gate_3x1`): a 1-wide, 3-tall swinging
  gate for the big fence sets, using the Chain Link Fence Gate's round tubular dark silver frame,
  flat inner tension bars, fine woven diamond lattice with knuckle loops and three left-side hinge
  barrels, with two round middle crossbars at the one-third and two-thirds heights bracing the
  taller leaf. The closed panel is centred in its cell; the whole leaf spins 90 degrees inward on
  its panel-plane hinge axis with the same 30-tick timing and the same dedicated short chain-link
  rattle cue as the 1x2 gate. Adjacent 3 by 1 gates follow the same rule: same-facing gates of the
  same form link into one row, open and close together, and pair into mirrored double doors with an
  odd leftover keeping the normal hinge. It is registered in normal, locked and security forms
  after the 3 by 3 fences so every existing numeric block and item ID stays unchanged; a crafting
  recipe is not implemented yet.
* Barred Fence set (`ntmdoors:barred_fence`, `ntmdoors:barred_fence_inner_corner`,
  `ntmdoors:barred_fence_outer_corner`): three static 1x2 barred fence blocks sharing the Barred
  Gate's near-black 1 px frame and 4x4 lattice with the hinges and plate removed. Barred Fence is a
  full-width straight panel, Barred Fence Inner Corner bends at the block centre, and Barred Fence
  Outer Corner wraps around a block corner; both corners join straight panels at the face centres.
  All three place as a single 1x2 column, rotate four ways horizontally with the placing player,
  and have thin collision and selection matching the bars. They are registered after every existing
  block and item, add no connectivity, redstone or door logic, and have no crafting recipes yet.
* Chain Link Fence set (`ntmdoors:chain_link_fence`, `ntmdoors:chain_link_fence_inner_corner`,
  `ntmdoors:chain_link_fence_outer_corner`): three static 1x2 chain-link fence blocks matching the
  gate's round tubular dark silver steel frame, flat inner tension bars and woven diamond lattice
  with knuckle loops, with the middle crossbar and hinge barrels removed. Chain Link Fence is the
  straight panel, Chain Link Fence Inner Corner bends at the block centre, and Chain Link Fence
  Outer Corner wraps around a block corner, following the Barred Fence corner layout. All three
  place as a single 1x2 column, rotate four ways horizontally with the placing player, and have
  thin collision and selection matching the arms. They are registered after every existing block
  and item, add no connectivity, redstone, door or crafting logic, and reuse the gate's dark silver
  texture.
* Chain Link Fence diagonal-beam panels (`ntmdoors:chain_link_fence_1_by_2_left_beam`,
  `ntmdoors:chain_link_fence_1_by_2_right_beam`): straight 1x2 chain-link fence panels with a
  round 1 px diagonal beam spanning corner to corner across the panel face. Left Beam has its
  upper end at the top-left corner (top-left to bottom-right); Right Beam has its upper end at the
  top-right corner (bottom-left to top-right). Same placement, four-way facing, thin collision and
  shared dark silver texture as Chain Link Fence; registered after the other chain-link fences so
  existing IDs stay put; no crafting recipes.
* 1 by 2 Chain Link Fence set (`ntmdoors:chain_link_fence_wide` — 1 by 2 Chain Link Fence;
  `ntmdoors:chain_link_fence_wide_left_beam` — 1 by 2 Chain Link Fence (Left Beam);
  `ntmdoors:chain_link_fence_wide_right_beam` — 1 by 2 Chain Link Fence (Right Beam)): three
  static wide chain-link fence panels with a 1-block-deep, 2-blocks-across, 1-block-tall
  footprint. They use the same round tubular dark silver frame, flat inner tension bars and woven
  diamond lattice with knuckle loops as Chain Link Fence. The beam variants add a round 1 px
  diagonal beam across the face: Left Beam has its upper end at the top-left corner (top-left to
  bottom-right), and Right Beam has its upper end at the top-right corner (bottom-left to
  top-right). Each item places both side-by-side cells in one click, with four-way horizontal
  facing, thin per-cell collision/selection matching the panel and the shared dark silver texture.
  They register after the other chain-link fences so existing IDs stay put, and have no
  connectivity, redstone, door or crafting logic.
* 1 by 2 Chain Link Fence corners (`ntmdoors:chain_link_fence_wide_inner_corner` — 1 by 2 Chain
  Link Fence Inner Corner; `ntmdoors:chain_link_fence_wide_outer_corner` — 1 by 2 Chain Link Fence
  Outer Corner): static one-block-tall corner pieces matching the 1-block-tall wide panels. The
  inner corner bends at the block centre, and the outer corner wraps a block corner around a round
  corner post; both join the 1 by 2 panels at the face centres. Each occupies one cell, rotates
  four ways horizontally with the placing player, and has thin collision/selection matching its
  arms. They register after every older block and item so existing IDs stay put, and have no
  connectivity, redstone, door or crafting logic.
* 2 by 2 Chain Link Fence set (`ntmdoors:chain_link_fence_2x2` — 2 by 2 Chain Link Fence;
  `ntmdoors:chain_link_fence_2x2_left_beam` — 2 by 2 Chain Link Fence (Left Beam);
  `ntmdoors:chain_link_fence_2x2_right_beam` — 2 by 2 Chain Link Fence (Right Beam)): three
  static chain-link fence panels two blocks across and two blocks tall with a 1-block-deep
  footprint. They use the same round tubular dark silver frame, flat inner tension bars and woven
  diamond lattice with knuckle loops as Chain Link Fence. The beam variants add a round 1 px
  diagonal beam across the face: Left Beam has its upper end at the top-left corner (top-left to
  bottom-right), and Right Beam has its upper end at the top-right corner (bottom-left to
  top-right). Each item places all four cells in one click, with four-way horizontal facing, thin
  per-cell collision/selection matching the panel and the shared dark silver texture. They register
  after the wide chain-link fences so existing IDs stay put, and have no connectivity, redstone,
  door or crafting logic.
* 3 by 3 Chain Link Fence set (`ntmdoors:chain_link_fence_3x3` — 3 by 3 Chain Link Fence;
  `ntmdoors:chain_link_fence_3x3_left_beam` — 3 by 3 Chain Link Fence (Left Beam);
  `ntmdoors:chain_link_fence_3x3_right_beam` — 3 by 3 Chain Link Fence (Right Beam);
  `ntmdoors:chain_link_fence_3x3_inner_corner` — 3 by 3 Chain Link Fence Inner Corner;
  `ntmdoors:chain_link_fence_3x3_outer_corner` — 3 by 3 Chain Link Fence Outer Corner): five
  static chain-link fence pieces using the same round tubular dark silver frame, flat inner
  tension bars and woven diamond lattice with knuckle loops. The panel forms are three blocks
  across and three blocks tall with a 1-block-deep footprint; the beam forms add a round 1 px
  diagonal beam across the face (Left Beam: top-left to bottom-right; Right Beam: bottom-left to
  top-right). The inner corner bends at the block centre and the outer corner wraps a block corner
  around a round corner post; both occupy one cell footprint and are three blocks tall. One click
  places the whole nine-cell panel or three-cell corner column with the same per-cell thin
  collision and selection. They register after the older chain-link fences so existing IDs stay
  put, and have no connectivity, redstone, door or crafting logic.
* 3 by 1 Chain Link Fence set (`ntmdoors:chain_link_fence_3x1` — 3 by 1 Chain Link Fence;
  `ntmdoors:chain_link_fence_3x1_left_beam` — 3 by 1 Chain Link Fence (Left Beam);
  `ntmdoors:chain_link_fence_3x1_right_beam` — 3 by 1 Chain Link Fence (Right Beam)): three
  static narrow chain-link fence panels three blocks tall and one block wide with a 1-block-deep
  footprint, matching the 3 by 1 Chain Link Fence Gate. They use the same round tubular dark silver
  frame, flat inner tension bars and woven diamond lattice with knuckle loops; the beam variants
  add a round 1 px diagonal beam across the face (Left Beam: top-left to bottom-right; Right Beam:
  bottom-left to top-right). Each item places its three stacked cells in one click, with four-way
  horizontal facing, thin per-cell collision/selection matching the panel and the shared dark
  silver texture. They register after every older block and item so existing IDs stay put, and
  have no connectivity, redstone, door or crafting logic.
* Chain Link Fence T and Four Way Junctions (`ntmdoors:chain_link_fence_wide_t_junction` —
  1 by 2 Chain Link Fence T Junction; `ntmdoors:chain_link_fence_wide_four_way_junction` —
  1 by 2 Chain Link Fence Four Way Junction; `ntmdoors:chain_link_fence_t_junction` —
  Chain Link Fence T Junction; `ntmdoors:chain_link_fence_four_way_junction` — Chain Link Fence
  Four Way Junction; `ntmdoors:chain_link_fence_3x3_t_junction` — 3 by 3 Chain Link Fence T
  Junction; `ntmdoors:chain_link_fence_3x3_four_way_junction` — 3 by 3 Chain Link Fence Four Way
  Junction): six static single-cell chain-link fence pieces adding T junctions and four-way
  junctions at all three fence heights. The 1-tall pair match the 1 by 2 wide panels and corners,
  the 2-tall pair match the 1x2 Chain Link Fence columns and corners, and the 3-tall pair match the
  3 by 3 corners and 3 by 1 columns. Each T joins three face centres (west, east and the facing
  side, stem toward the facing) and each four-way junction joins all four face centres, so they
  slot between the existing straight and corner pieces at the face centres. They use the same round
  tubular dark silver frame, flat inner tension bars and woven diamond lattice with knuckle loops,
  rotate four ways horizontally with the placing player, and have thin collision/selection
  following their arms. Each item places its whole 1, 2 or 3-cell column in one click. They
  register after every older block and item so existing IDs stay put, and have no connectivity,
  redstone, door or crafting logic.
* State dependent collision and selection boxes that follow the door animation continuously
  (walk through when open, click-through gaps)
* OBJ renderer (TESR) with per-group translate/rotate animations, X/Y/Z clipping and sounds
* 3D door item rendering (inventory, hand, ground) from the same OBJ model, matching HBM's door item renderer
* 46 multiblock OBJ doors: 16 HBM-ported classic doors, the 3x3 scaled QE Sliding Door, the
  original `test_door` 3x3 containment door, the original Blast Shutter, Bank Vault Door, Shroud
  Tech Artificial Gateway, Hidden Door, Barred Gate, Chain Link Fence Gate, 3 by 1 Chain Link
  Fence Gate, Vent, Porthole Window Doors (single, 2x2 double and 3x3 double), Hangar Door,
  Security Door, Facility Door and the
  runtime-generated Roller Curtin tile door, and
  Office Doors 1-3 in single, 2x2 double and 3x3 double forms. Every door also has a `_locked` and `_security` copy. See
  [Included door assets](#included-door-assets) for the full door list, the ported/original split
  and animated groups.
* Screwdriver: sneak + right click on a door with alternate skins cycles through them, and sneak +
  right click a Room Identification Plaque cycles its seven headerless colour skins; right click
  a keypad to start its code-reset sequence; sneak + right click an unused keypad cycles its
  binding mode. Every interaction the tool handles plays `button9`, so nearby players hear the
  tool being used
* Keypad: wall-mounted code panel that locks/unlocks the door it is placed
  next to. Set a 1-6 digit code and enter it to toggle the door; `R` closes an open door. The first
  code set is bound to the door, and every keypad on that door must use the same code to open it.
  A keypad only binds or auto-syncs when it touches one of the door's cells; placing it next to an
  already-bound door copies the code automatically and shows `Code synced`. The binding stays on
  the door when a keypad is broken, until the door itself is destroyed. Every key press clicks, and
  each result chimes at the pad: the scanner's granted sound for an accepted code, a set or reset
  code, or an auto-synced code, and the denied sound for a wrong code or an impossible binding.
  With a screwdriver: first
  click shows `Reset code?`, second click confirms, then entering the current code clears the
  binding from the door, every keypad linked to it, and any further doors those keypads controlled
* Keypad binding modes (sneak + right click with the screwdriver, only while the pad is unused):
  off → **Distance** → **Multi** → off. In either mode, sneak + right click each **closed** door
  within 32 blocks to link it. Distance binds one door; Multi holds up to nine, next to the pad or
  away from it. Both modes share one code, and the pad shows `Confirm Door Binding?` (with
  `X Doors` under Multi) until `E` accepts the links; other keys are ignored while the prompt is
  up. The LCD then shows `Input code` / `Input multi code`, and the code typed there toggles every
  linked door. Pressing any key otherwise ends linking. Once a code or link exists the mode is
  fixed and the screwdriver can only reset the pad, which clears every link and code. A keypad
  placed next to an already-bound door auto-syncs its code and skips the confirmation. A keypad
  never binds or drives a security door: placing one against a security door shows `Unable to
  bound` in red on the LCD. A door is also driven by keypads or keycard scanners, never both, so a
  pad refuses a door a scanner already controls.
  Keypads have two codes: the normal door code above, and a separate security code that gates the
  Redstone Relay Key screen. Sneak + right click a keypad with that key to enter (or first set) the
  security code; the screen then sets the first door code, toggles `On fail` / `On success`
  Redstone Gate outputs, resets the door code, overrides door locks, or force-closes its doors.
  A normal click with the Redstone Relay Key starts/finishes its wireless gate binding session.
  Keypads record the placing player as owner: only the owner can open that security-code screen,
  start or finish the pad's gate binding, or use the screwdriver to reset or rebind it, while
  anyone may still type door codes on the pad. A keypad placed next to an already-bound door or
  armor cage inherits the original keypad's owner, and the door or cage stores that owner so a
  replacement pad inherits it after the original is broken. Legacy ownerless pads stay unrestricted.
  Remote terminal access to the keypad screen is unchanged.
* Keycard Scanner (`ntmdoors:keycard_scanner`): wall-mounted card reader with a black display, a
  blue security stripe and green / yellow / red indicator lenses. Sneak + right click it with the
  screwdriver to start a binding session, sneak + right click up to nine closed doors within 32
  blocks, then right click the scanner with the screwdriver again to confirm. Normal, locked and
  security doors can all be bound. Scanning a card shows `Scanning`; the Creative Keycard grants
  access to every door, and any other card opens the bound doors when one of its private keys or its
  assigned biometric identity is present on the scanner; with `Match biometric holder` on and
  `Ignore biometric IDs` off, a biometric card is refused for anyone but its owner. The doors close
  themselves again after ten seconds. The LCD shows `Please insert key` while idle, and the matching
  lens lights yellow while scanning/binding, green on access and red on denial. A card insert and a
  successful scan play `button3`, a denied scan plays `button8`, and `bell1` loops while the scan
  runs. Once at least one door is bound, sneak + right clicking the scanner while holding an Operator
  Keycard opens its security code screen: the first visit sets a 1-6 digit code with a single entry,
  and later visits must repeat it. The screen is a black panel in a light metal case with a green
  readout and twelve green keycaps, including `CLR` and `ENTER`; a correct code plays the granted
  chime, a wrong one plays the denied chime and clears the entry. The code lives only on the server
  and is never sent to clients. A correct code (or a newly set one) shows a glowing green
  `SUCCESS!!!` card, a wrong one a glowing red `FAILED!!!` card. Success then opens the
  `KEYCARD SCANNER` assignment screen: `ASSIGNED KEYS/IDS`
  on the left, `AVAILABLE KEYS/IDS` from the held Operator Keycard on the right, with click-to-move
  rows and wheel scrolling. Assigned keys and biometric IDs are stored on the scanner and copied
  from the card, so any card carrying one can open its doors; the screen stays usable for two
  minutes after the code. Placement and facing match the keypad; the item uses a flat 16x16 icon
  while the placed block uses its matching 3D model. The placing player is recorded as the
  scanner's owner: only the owner can start, collect or confirm a screwdriver binding session, and
  binding a security door or armor cage owned by another player is refused. A new scanner placed
  next to an already scanner-bound door or armor cage joins that setup and takes its original owner
  (the security door's or cage's owner, or the owner of another scanner bound to the door). Door
  and cage ownership checks use the target's owner; normal and locked doors have no owners. Scanner
  admin screen access stays open to Operator Keycards (with holder matching when enabled), remote
  terminal access is unchanged, and legacy ownerless scanners or targets keep the old behaviour.
* Scanner options: the assignment screen also carries the switches `Match biometric holder`,
  `Lockdown mode`, `Lockout mode`, `Ignore private keys`, `Ignore biometric IDs`, `Override door
  locks`, `Force close` and `Reset security code`. Lockdown is an emergency lock: raising it closes
  every bound door and keeps them shut, refusing cards, codes, keypads and redstone until it is
  lifted. Lockout mode locks the reader itself for five minutes after three bad cards or codes, and
  turning the mode off clears a running lockout. A lockout only shuts the reader; the Biometric
  Operator Keycard can still reach the code screen during one, and the `Override door locks` and
  `Force close` actions move the doors regardless of a lockdown. `Reset security code` clears the
  code on the scanner and its bound doors, so the next Operator Keycard visit sets a new one.
* Keycard Programmer (`ntmdoors:keycard_programmer`): a low desk console that sits inside one block
  and rotates to face the player, with a flat OBJ body, a sloped screen recess and no card reader
  tower. The front carries a card slit with an `Insert here` label and two buttons on the player's
  left, plus a green indicator and a small USB port on the right; the vent slots are on the back.
  The screen shows `Keycard Programmer N4` over `Insert keycard`, drawn live with the font renderer
  like the scanner's. Right clicking opens a three-page GUI: page one has the `Relay Key` /
  `Operator Keycard` and `Relay Key` / `RFID Card` binding rows, where Bind instantly copies the
  Relay Key's private key onto the card and keeps any keys the card already holds, page two has the
  RFID card slot plus a six-column, four-row card-style palette of every non-privileged,
  non-biometric card style (the remaining styles scroll as before), and page three is the
  `Legacy Backup Programmer` with a used source slot on the left, a fresh target slot on the right,
  a `Backup` button and a five-frame ten-second progress bar. A backup copies the source item's NBT
  to the target: Relay → Relay, Relay → Operator and Operator → Operator are allowed, Operator →
  Relay is not. The source needs NBT and the target must have none. Changing either slot cancels the
  backup, and the scanner loop plays during the fill at half the chime volume, with the scanner
  denied/granted sounds on cancellation/success. Empty named slots on pages one and two show a
  dimmed, desaturated copy of
  the item they expect, and every machine slot only accepts its allowed item type or types. Shift
  clicking moves items between the player inventory and the slots of the page on screen, so nothing
  is dropped into a hidden page. The GUI darkens the world like a normal container GUI and draws
  item tooltips above JEI/HEI. It is craftable and sits in the Closedsecurity creative tab with a flat
  16x16 icon derived from the model.
* Keycard Reverse Engineering Station (`ntmdoors:keycard_reverse_engineering_station`): a desk
  console that reuses the Keycard Programmer model and collision box in black, without the
  programmer's two front buttons, front label or lit indicator. Its recessed screen shows a
  glowing green Closedsecurity public relations message on black, and it carries the tooltip
  `The main counter security option for bypassing security`. Right-clicking opens a two-panel
  console: put an Extraction Relay Key in the top slot and press `Upload` to copy its stored
  private keys into the station's persistent list; pick an extracted key from the scrolling
  right-hand list (name above, serial below; use the mouse wheel or the scroll arrows), put a
  blank plain Relay Key in the lower slot and press `Bind` to write that key onto it as
  `Engineered <name>` with the same serial. The original Extraction Relay Key keeps its keys; a
  bound Relay Key is no longer blank and must be removed before another key is bound. It has no
  crafting recipe yet.
* KYN's Keycard (`ntmdoors:kyn_keycard`): a purple-named themed Creative Keycard with the tooltip
  `Your favorite security propagandist`. It uses the Creative Keycard's bypass, console and viewer
  logic one-to-one.
* Safe (`ntmdoors:safe`): a 1x1x1 steel safe with a keypad front and two small USB ports under
  the pad. Right clicking opens the same keypad screen as the scanner. The first accepted code
  becomes the safe's code; later entries must match. The code safe has no owner restriction on
  opening, so anyone who knows the code can open it; the placer is recorded for the Breaker Relay
  Key and the Safe Binding Key's owner check. A correct code shows the `SUCCESS!!!` card and then
  opens a 27-slot container. Page two of the container has `Binding Activities`, `Lockout mode`,
  `Reset code` and `Void on destroy`; `Binding Activities` enables door linking and the
  lockout-door response, `Lockout mode` locks the keypad for five minutes after three bad codes,
  `Reset code` clears the code so the next entry sets a new one, and `Void on destroy` makes the
  broken safe and everything inside it vanish instead of dropping. The inventory, the code and the
  option are saved with the block; `Void on destroy` starts on, and switching it off makes the
  broken safe drop its contents again. A safe takes three real hours of continuous mining with any
  tool.
  Neither safe exposes its slots to hoppers or logistics automation; only the opened container can
  access them. The Creative Keycard bypasses the keypad and opens the container immediately.
* Biometric Safe (`ntmdoors:biometric_safe`): the same shell and inventory, with a similar options
  page, but its reader accepts the Biometric Operator Keycard, or the Creative Keycard. Right
  clicking with a bound biometric card shows a short `SCANNING...` screen, then the same
  `SUCCESS!!!` / `FAILED!!!` card before opening the container. A newly placed safe records the
  placer's biometric ID, and only a card carrying that ID can open it; safes placed before this
  change stay unowned and accept any valid biometric card as before. `Match user` limits the card to
  the identity it carries; with it off, any bound Biometric Operator Keycard carrying the safe
  owner's ID opens the safe.
  `Lockout mode` works like the scanner's, and the card's owner can still bypass a lockout to turn
  it off. The normal Biometric Keycard and the plain Operator Keycard are refused; the Creative
  Keycard opens it directly.
* Safe Binding Key (`ntmdoors:safe_binding_key`): a small green USB key with a green name. Sneak
  right-click a safe to start or finish a binding session, then sneak right-click closed doors to
  link or unlink them. An owned safe only accepts its owner or a player who has already unlocked
  it; legacy ownerless safes stay public. A door can belong to one safe, but a door already
  controlled by a keypad or scanner keeps that binding and can still be linked to a safe. With
  `Binding Activities` on, the safe's lockout closes every linked door once. Breaking the safe
  clears the links.
* Speaker (`ntmdoors:speaker`): a 1x1x1 black-ash cabinet with a woofer, tweeter and bass reflex
  port. Shift-right-click (with any item other than the Redstone Relay Key, or an empty hand) opens
  a safe-style toggle screen with `Enabled`, four selectable sounds (`Air Raid`, `Facility`,
  `Industrial`, `EAS`), a 1-64 block range slider and a 0-100% volume slider; anyone may use it.
  While enabled and receiving redstone power, it loops the selected alarm until the signal or
  `Enabled` is removed. The alarm is mixed at
  the listener, so looking toward or away from the speaker does not change its loudness; only
  distance inside the configured range fades it. The sound, range, volume and enabled state are
  saved with the block. A normal right-click with the Redstone Relay
  Key starts/finishes the speaker's own wireless binding session, and starting the alarm pulses
  every linked Redstone Gate. A Redstone Gate or Motion Sensor can also drive the speaker directly:
  sneak + right-click it while that source's session is active. The screen has `SETTINGS` and
  `REDSTONE` tabs. The redstone tab has `Remain active`, which latches the alarm until `Enabled`
  is switched off, and an `ACTIVATION DURATION` timer from 1 second to 5 minutes. The timer starts
  when the wireless signal ends and is used while `Remain active` is off. `Remain active` starts
  off, matching the old signal-following behavior.
* Cognitive Dampener (`ntmdoors:cognitive_dampener`): a light-grey speaker cabinet with the same
  shape and facing as the Speaker. While a player is in its chunk, it refreshes Blindness,
  Slowness, Mining Fatigue, Nausea, Weakness and Hunger at the maximum safe amplifier for ten
  seconds, so the effects fade after leaving. Creative and spectator players are unaffected but
  still see the warning and hear the impact. A full Security Shroud set bypasses the effects and
  plays the neural-protection message and confirmation chime instead. The warning and impact play
  once per entry; several dampeners in one chunk do not stack. The placer owns the dampener; only
  the owner carrying an Operator or Biometric Operator Keycard, or a Creative Keycard, can open
  its console. The console assigns private keys and biometric IDs from that card and carries the
  Enabled, Match user, Ignore private keys, Ignore biometric IDs and seven status-effect toggles:
  the six standard effects plus **Chaos**. Chaos starts off. While it is on and a player stays in
  the chunk, it starts a one-shot 2-minute countdown; at zero the player dies with
  `was driven mad` unless the full Security Shroud is worn. Leaving the chunk resets the countdown,
  and turning the dampener or Chaos off cancels it. A subtle red HUD tint shows while Chaos is
  active. Assigned keys and IDs bypass the effects, including Chaos, under the same holder rules as
  the Keycard Scanner. Survival mining cannot remove the dampener; the Breaker Relay Key can break
  an owned dampener, and regular explosives still destroy it.
* Compact Cognitive Dampener (`ntmdoors:compact_cognitive_dampener`): the regular Dampener's
  14x14 front plate as a 2-pixel-deep surface-mounted block. It can be placed on walls, floors
  and ceilings; the clicked face becomes the plate direction. It breaks normally. Its console,
  owner, assigned keys and IDs, and effect toggles match the full Dampener. Page three of its
  console selects a 5x5 footprint projecting up to five blocks away from the mounting surface;
  its effects apply only inside that selected volume instead of the whole chunk, and a new plate
  starts unbound. The player's model must touch a selected box; face and edge contact both count.
  Compact effects fade within roughly 1.5 seconds after contact ends. The owner can configure the
  console and bound area with the Cognitive Relay Key (shift + right-click) or with an Operator
  Keycard; Creative Keycard access also works. Right-clicking the plate with the Cognitive Relay
  Key toggles the reddish-orange area projection. `Redstone Activities` is a compact-only toggle
  at the top of the settings page and starts off; when on, a Redstone Gate session can link the
  plate, and the CCD field runs only while a linked gate is powered. The Enabled toggle remains the
  master switch.
* Motion Sensor (`ntmdoors:motion_sensor`): a compact 8x8x1.375 surface-mounted PIR housing with an
  off-white body, charcoal bezel, ringed concentric Fresnel lens and one status LED with four
  colours. It can be placed on floors, walls and ceilings; the clicked face becomes the lens
  direction. It passively scans the cells selected inside a 5x5 footprint that projects five
  blocks away from the mounting surface along the sensor's facing, and checks every RFID card in
  a player's main inventory or offhand against the private keys and biometric IDs assigned through
  its console. A normal right-click with the Motion Relay Key opens the console, and a Security
  terminal can open it remotely once the sensor is linked to one of its nets. Detection goes
  through walls. An unbound sensor does not scan and shows yellow. Non-player living entities that
  are detected are always unauthorized intruders, while players use the assigned key and ID
  rules; armor stands are never detected.
  - **Page one - access:** `ASSIGNED KEYS/IDS` lists the private keys and biometric IDs the sensor
    checks. `AVAILABLE KEYS/IDS` lists the entries on the Operator Keycard or Biometric Operator
    Keycard you carry; click an available row to assign it and an assigned row to remove it. The
    page shows `carry an Operator Keycard` when no compatible card is in the inventory.
  - **Page two - options:** nine toggles. `Detect players` (spectators ignored),
    `Detect hostile mobs` and `Detect neutral mobs` decide which living entities are scanned;
    all three start on. `Match user` starts on and makes biometric identities work only for their
    owner. `Ignore private keys` and `Ignore biometric IDs` start off and remove those credentials
    from the clearance check. `Enabled` starts on and turns detection off; a newly confirmed
    Security net device starts OFF. `Persist within bounds` starts off and holds a linked gate
    while any entity matching an enabled entry event remains inside; it releases when the area is
    empty. `Persist out of bounds` is the inverse and mutually exclusive with it: the gate is
    powered while the area is empty and the hold drops as soon as any detected entity enters.
    When several out-of-bounds sensors share one gate, every one of them must be empty.
  - **Page three - area:** a 5x5 depth grid. Left-click adds one block of depth to a column,
    right-click removes one, and opacity shows the selected depth. The centre cell keeps the green
    sensor dot. When an area is bound, the centre column always keeps at least depth one.
    `Full 5x5x5` sets every column to depth five.
    `Clear` unbinds the area and returns the sensor to the yellow unbound state. Sneak +
    right-click the sensor with the Motion Relay Key toggles a client-side transparent blue
    projection of the selected cells; sneak + right-click again hides it.
  - **Page four - redstone:** the red `REDSTONE` page has `Authorized entry`, `Unauthorized entry`,
    `Sensor disabled` and `Sensor enabled` switches, all off by default. With both persistence
    modes off, each enabled entry event pulses every linked gate and every directly linked door,
    grill or speaker on the matching entry edge. `Persist within bounds` holds those targets using
    the same entry events; `Persist out of bounds` holds while the area is empty. The `PULSE` pill
    in the page header sets the event pulse from 1 second to 5 minutes; left-click steps up and
    right-click steps down. The `Sensor disabled` and `Sensor enabled` switches fire from the
    sensor's own `Enabled` toggle, including the terminal ON/OFF switch, not from Security net
    events, regardless of the persistence mode. Sneak + right-click the sensor with the Redstone
    Relay Key to start a binding session, then sneak + right-click a gate, door, grill or speaker
    to link it. Each successful link ends the session.
  - **Status LED:** green when idle, blue when authorized players are inside, and red when any
    unauthorized player or mob is inside. Yellow normally means no area is bound or the sensor's
    own `Enabled` toggle is off. A Security net's `System Shutdown` or `Disable Sensors` stops a
    bound sensor detecting without changing its local `Enabled` setting; the LED can therefore
    stay green while the net event idles the sensor. The console's `Enabled` toggle and a Security
    net device row's ON/OFF switch change the same setting. A Creative Keycard in the main
    inventory or offhand counts as clearance, but it does not open the console.
* Concrete and HL Blocks: the NTM CE concrete building set and decorative HL Blocks. See
  [Concrete and HL Blocks](#concrete-and-hl-blocks) for the families, Chisel groups, ore dictionary
  entries and recipes.
* Ultra High Performance Concrete: six hard shades and a matching decorative panel set. See
  [Ultra High Performance Concrete](#ultra-high-performance-concrete) for mining, blast and ICBM
  behaviour.
* 6 Monitor Setup (`ntmdoors:monitor_setup`): a decorative 3x3x1 desk with six monitors, a
  keyboard, mouse and mousepad. It places as one item, faces the player, and reserves its full
  3x3x1 footprint; breaking any part removes the whole desk. The bottom row is solid, while the
  two upper rows use a half-depth collision wall over the monitors so the player can stand and jump
  on the front half of the desk but cannot walk through the screens. Right-clicking any monitor
  cell opens the black-and-orange terminal: the first open offers to set a per-desk password or skip
  it; if a password is set, later opens require it, while skipping leaves the terminal open on later
  visits. The unlocked screen lists Security, Display, Notepad and Terminal Backup, plus reserved
  Opencomputers and Factory entries that do not open a page yet. Passwords are stored as SHA-256
  hashes on a tile entity on the desk
  core and are checked server-side; a successful check creates a short-lived session, and terminal
  actions sent without that session are ignored. Most pages carry an `EXIT` button in the footer;
  the Notepad's `EXIT` is in its title bar. Each desk records its placing player as owner: opening
  the normal terminal still requires the password for everyone, including the owner, while starting
  or confirming a Terminal Relay Key binding session on a password-protected desk prompts anyone
  other than the owner for the password and starts no session without it; the owner skips that
  prompt only for binding. Passwordless and legacy ownerless desks bind as before, and restoring a
  terminal backup never changes who owns the desk.
  The desk/keyboard row stays inert, and sneak-right-click still lets blocks be placed against the
  monitors. Security-net events provide the redstone side of the terminal, including shutdown,
  lockdown, alarms, and per-family device disables.
  The desk is split into nine cell models so every element stays inside the 1.12 model limits;
  the supplied 15-degree side-monitor yaw is rounded to 22.5 degrees, the closest legal JSON
  angle. Three block types (bottom/middle/top) each carry three columns, so the part and facing
  fit in the four metadata bits; the bottom core carries the terminal tile entity.
* Display (`Display` in the terminal task list): a cosmetic wallpaper chooser for each physical
  monitor panel. It offers thirteen packaged images plus a `Terminal` tile that restores the normal
  terminal page. Selecting a tile applies it immediately to the screen that was clicked. Only
  packaged images are offered; custom URLs are not supported, so a monitor never makes an outbound
  network request. The choice is stored on the desk and survives restarts. Built-in source images
  live in `source-art/display/` and are packaged under `assets/ntmdoors/textures/display/` by the
  build.
* Notepad (`Notepad` in the terminal task list): a shared multi-document editor stored on the
  desk. The sliding left sidebar lists documents, creates new ones, and renames or deletes the
  selected document. Notes open as a blank paper page with keyboard editing, wrapped lines and
  scrolling; `Save` is at the bottom right and `EXIT` is in the title bar. Closing or switching
  documents with unsaved changes offers `Save`, `Discard` and `Cancel`. Leaving the terminal with
  `EXIT` keeps the current document and the document list displayed on the physical monitor
  screen; a saved wallpaper steps aside while the notebook is shown and returns on the task
  menu. Up to 16 documents of 8192 characters each are stored in the desk's world NBT and
  shared by everyone using that terminal. All Notepad text is drawn without the vanilla font drop
  shadow. The title bar has a `DARK` / `LIGHT` toggle; the theme is stored on the desk, shared by
  everyone using that terminal, and mirrored on the physical monitor screen. The toggle applies
  immediately and the desk sync confirms it. Only the paper page
  changes: the dark field is `#3E434B` with white text, while the casing, sidebar and buttons keep
  their existing colours.
* Terminal Backup: opens a task page with `Initiate backup` and `Restore backup`. `Initiate backup`
  opens a programmer-style console: put a Terminal Backup Key in the left slot, press `Upload` to
  write every Security net and its event state, device binding, notepad document and next ID,
  wallpaper, saved screen page, notepad theme and the terminal password hash onto that key. Put a
  blank Terminal Backup Key in the right slot and press `Backup`. The copy takes ten seconds and
  uses the same progress bar, loop and completion chime as the keycard programmer's legacy backup. `Restore backup` opens the same console with a
  single key slot; press `Restore` to overwrite the current terminal with the key's saved data. The
  backup key is not consumed.
* Smaller monitor desks use the same sliced-cell approach and behaviour: `3 Monitor Setup`
  (`ntmdoors:triple_monitor_setup`, 3x2x1), `Dual Monitor Setup` (`ntmdoors:dual_monitor_setup`,
  3x2x1 with the open right-middle cell left free), `Dual Monitor Setup (short table)`
  (`ntmdoors:dual_monitor_setup_2x2`, 2x2x1), and `Monitor` (`ntmdoors:single_monitor_setup`,
  2x2x1). They place as one item, face the player, use the same half-depth monitor hitbox and
  break-any-cell dismantle. Every monitor cell opens the same password-gated terminal and task
  list; each desk keeps its own password hash. The desk row stays inert, and sneak-right-click
  remains available for placing blocks. Security-net events are shared with the larger desk.
* Single Desk (`ntmdoors:single_desk`, 1x1), 1x2 Desk (`ntmdoors:desk_1x2`, 1x2) and 1x3 Desk
  (`ntmdoors:desk_1x3`, 1x3): decorative desk-only blocks made from the monitor desk's bottom row.
  They have no monitors, terminal, password or tile entity. The 1x2 and 1x3 versions place as one
  item and break as one desk.
* Single Monitor (`ntmdoors:single_monitor`, 1x1), 1x2 Monitor (`ntmdoors:monitor_1x2`, 1x2) and
  1x3 Monitor (`ntmdoors:monitor_1x3`, 1x3): decorative monitor-only blocks made from the monitor
  desk's monitor layer. They have no desk, terminal or tile entity, use the same half-depth monitor
  collision as the desks, and the multi-block versions place and break as one structure. A Single
  Monitor is crafted from a Monitor Screen, a Circuit Board and an iron ingot; the 1x2 and 1x3
  versions combine two or three Single Monitors.
* ID Chip (`ntmdoors:id_chip`), Monitor Screen (`ntmdoors:monitor_screen`), Uncased USB
  (`ntmdoors:uncased_usb`), Circuit Board (`ntmdoors:circuit_board`), Card Reader
  (`ntmdoors:card_reader`) and RFID Chip (`ntmdoors:rfid_chip`): plain crafting components.
* Emancipation Grill (`ntmdoors:emancipation_grill`) and Emancipation Relay Key
  (`ntmdoors:emancipation_relay_key`): paired field emitters with five modes, a six-page console,
  field colour, redstone event outputs, an inventory filter and optional contraband containment.
  See [Emancipation Grill](#emancipation-grill).
* Black Mesa Approved Armor Cage (`ntmdoors:black_mesa_approved_armor_cage`), Black Mesa Approved
  Armor Cage (Wall Mount) (`ntmdoors:black_mesa_approved_armor_cage_wall_mount`) and Armor Cage
  Ramp (`ntmdoors:armor_cage_ramp`): three multiblock pieces converted from the Blockbench armour
  cage source in `source-art/armor-cage/`. Each is one CORE + DUMMY structure placed by one item
  click, facing the placing player and rotating four ways horizontally; breaking any cell
  removes the whole structure and drops one item (plus any armor mounted on the interior stand).
  The full cage is 3x3x5 cells (45 cells, 44 DUMMY) with its CORE at the bottom centre and its top
  tower trimmed so the model is exactly 5 blocks tall. The wall-mounted cage is a separate
  semicircle variant occupying 3 wide x 5 high x 2 deep cells (30 cells, 29 DUMMY) with its CORE
  at the bottom-centre back row; its front geometry, stand, floor pad, front glass, lamp and core
  origin are unchanged so the ramp docks identically, while the rear closes into a flat green
  steel housing flush with the back face of the footprint, keeping the dark-green inner liner and
  no rear-facing lamps or ports; the chamber keeps fixed left and right side glass panels joining
  the front panels to the flat back. It can be placed anywhere like the full cage (no backing wall is
  required, so it also works as a freestanding flat-backed semicircle), and it shares the full
  cage's tooltip, access control, lamp,
  stand, glass animation, audio and breaker behavior. The full cage's collision and selection
  follow the round silhouette of the model as horizontal
  circular bands (base plinth and drum radius 1.25, rim band 1.28, platform 1.23, deck ring 1.17,
  glass chamber 1.10, upper tower 1.30) sliced inside the 3x3 grid, so the footprint corners stay
  open instead of forming a full cube (the wall mount reuses the same per-cell bands inside its
  3x5x2 footprint, with the back flat at the rear face). The cage is locked by default and plain right-clicks do
  nothing. It opens and closes only through a screwdriver-bound keypad (the door keypad flow:
  armed binding modes, closed-cage requirement, 1-6 digit code, shared 9-target limit, multiple
  adjacent pads sharing a code), a screwdriver-bound keycard scanner (the door scanner flow:
  shared 9-target limit, assigned keys/private keys/biometric IDs, creative card, lockdown and
  lockout rules; a valid scan toggles the cage, which never auto-closes), or a Redstone Gate
  linked after its owner enables the cage's Redstone function with a sneak + right-click Redstone
  Monocle (owner-only Monocle toggle and gate link; a powered gate holds the cage open and an
  unpowered gate closes it; direct redstone power at the cage is not yet supported). Keypad and
  scanner bindings are mutually exclusive per cage until the keypad is reset/unbound. The placing
  player is recorded as owner, and the Breaker Relay Key breaks an owned cage for its owner (or an
  ownerless cage). A Creative Keycard in either hand (including themed creative cards such as
  KYN's Keycard) overrides the cage lock on right-click, toggling the cage directly like it does
  for doors; net-wide system shutdown/lockdown still refuse, matching doors. The centre front
  stay rod is removed and the two old inner glass panels are
  merged into one wide 90-degree centre panel, giving a clear view of the mounted armor. The three
  front glass panels move uniformly together, sliding down into the base
  on a slow 3 s ease-in-out move and rising back on the next authorized toggle, cut off with a
  clip plane at the top of the base deck so the retracting glass is never visible below the cage
  or through the base or ground. Each move plays one continuous 3 s cue edited from the existing
  Sliding Blast Door audio (`door_armor_cage_open` / `door_armor_cage_close`, built from the
  slowed `door_sliding_opening` movement clip plus the matching `door_sliding_opened` or
  `door_sliding_shut` end cue), so it lasts exactly as long as the animation instead of looping.
  Both sound events are appended after every existing sound so saved numeric IDs keep their
  positions. While open, the chamber collision keeps the rear half and thin front stay posts
  solid so the entrance is walkable, and closing is refused while a living entity stands inside.
  A single recessed ceiling lamp is centred directly above the dark wooden stand on the floor pad
  and adds soft block light level 9 only at that centre cell, with a lightly warm-tinted
  fullbright lens, so the cage is lit from above without glaring or lighting the surroundings
  like a full block lamp. With the cage open, the stand works like a typical armor stand for
  armor mounting: right-clicking any cage cell with an armor piece mounts or swaps it into its
  slot (taking one item from a stack, or none in creative), an empty hand takes the mounted piece
  nearest the clicked height, and non-armor items are ignored. Mounted armor is saved and synced
  on the cage core, rendered through the vanilla armor-stand armor layers, and drops when the cage
  is broken; closed cages refuse the interaction and sneaking keeps normal item/block gestures.
  The cage has 13 generated 16x16 noise textures, translucent glass, a soft fullbright ceiling
  lamp and the grey tooltip "Secure your armor in a glorified armor stand inspired by the BMRF". The ramp
  is a separate 1x2x2 piece (CORE at the bottom-back cell) with a staircase collision matching its
  sloped deck and raised foot lip; its top docking lip overhangs about 0.33 blocks into the cell
  behind the core so it still meets the cage platform rim when placed directly in front of the
  cage. All three are appended after every existing block and item so saved numeric IDs keep their
  positions (ramp, full cage, then wall mount); in the creative tab the full cage is listed next to
  the Emancipation Grills, the wall mount directly after it, and the ramp is listed last after the
  fences. With the energy system enabled, an Energy Gate can charge the cage's buffer and the cage
  charges configured Security Shroud armor mounted on its stand or worn by a living entity inside,
  regardless of the cage's open/closed state and even when unlinked. Opening, closing and access
  control need no energy. The Armor Cage Ramp remains decorative and has no energy logic; none of
  the three has a recipe or GUI.

## Energy system

Energy mechanics are off by default in the `ntmdoors-energy` section of
`config/NTM Doors/ntmdoors.cfg`; the Energy Gate, Energy Relay Key and Energy Monocle still exist
but are inert, and existing device and armor behavior is unchanged. Turning `energy.enabled` on
enforces the mechanics. The config supports live reload, and
every device buffer and usage has a master value plus a per-device override (`-1` inherits the
master). Full defaults and the config table are in [Energy system configuration](docs/energy.md).

* **Energy Gate (`ntmdoors:energy_gate`)** - accepts GregTech EU through an optional
  `IEnergyContainer` capability when GregTech CEu is installed, and Forge Energy (FE/RF) on any
  face; 4 FE/RF convert to 1 EU. Higher-voltage GT packets (MV/HV/EV and multi-amp) are accepted
  whole when the buffer has room, with `gate.inputPerTick` acting as an average EU/t throttle.
  It never outputs energy through cables, pipes or capabilities and
  cannot be drawn from conventionally. It wirelessly sends energy round-robin to linked powered
  devices in the same dimension and within `gate.linkRange` (64 blocks by default). Full device
  buffers are skipped and the gate holds its own charge until a device has room; out-of-range or
  unloaded devices pause transfer without losing their links. It ignores GT voltage tiers and does
  not explode on overvoltage. Defaults are LV scale: 32 EU/t input and transfer, 32,000 EU buffer.
* **Energy Relay Key (`ntmdoors:energy_relay_key`)** - sneak + right-click an Energy Gate to start
  or end a binding session, then sneak + right-click eligible devices to toggle their links. Links
  already on the gate are present in the session, so linked devices can be clicked off. Outside a
  session, sneak + right-clicking a linked device removes its link directly when exactly one loaded
  gate links it. Gates cannot link to gates. Each gate accepts at most `gate.linkLimit` devices
  (16 by default) and rejects a further device; links are same-dimension and new links must be
  within range. Any player may link or unlink, and sessions expire after a minute.
* **Energy Monocle (`ntmdoors:energy_monocle`)** - while held, draws only Energy Gate-to-device
  links in blue, through walls, when both endpoints are within four chunks. It does not show
  Redstone links or energy levels; the Redstone Monocle is unchanged.
* **Energy readouts** - with The One Probe installed, looking at the gate, grill, compact dampener,
  armor cage or wall mount shows its buffer amount and bar; armor cages also list bars for mounted
  Shroud armor. While energy is enabled, each Shroud item tooltip shows the numeric
  `Energy: stored / capacity EU` line.
* **Emancipation Grills** consume their configured usage each tick while the field is up. At zero
  EU the field shuts off without changing the configured on/off switch and resumes once charged.
* **Compact Cognitive Dampeners only** consume usage while their field controls are active and a
  player is inside the bound area; zero EU disables the field and cancels an active Chaos countdown.
  Regular Cognitive Dampeners are not powered devices.
* **Armor Cages and Wall Mounts** keep working at zero energy but only charge armor while their
  buffer has energy. They charge the interior stand and worn armor of living entities in the
  chamber, open or closed, and can use their buffer even if no longer linked to a gate. With
  `energy.AcceptThirdPartyArmors` enabled (default true), non-Shroud armor with Forge Energy or
  GTCEu electric storage is charged too; disable it to charge only configured Shroud pieces. The
  Armor Cage Ramp is excluded.
* **Security Shroud armor** has per-piece buffers. The helmet drains while hiding name tags, the
  leggings drain while granting speed, the chestplate does not drain for its own effect, and the
  boots drain only when they prevent a lethal fall. The full-set Unity effect drains all four pieces
  every tick. Abilities stop at zero. Wraith armor is not enrolled and is unaffected. The standard
  durability bar remains, and while energy is enabled each Shroud tooltip shows
  `Energy: stored / capacity EU`.

## Security Shroud

The Security Shroud is a four-piece utility armor set. Each piece has 2500 durability by default;
protection, enchantability, toughness and every effect are controlled by the `ntmdoors` section of
`config/NTM Doors/ntmdoors.cfg`.
The default protection values are helmet 3, chestplate 8, leggings 6 and boots 3, for 20 total
armor points, the vanilla armor cap. Item names use rare (aqua) rarity. The tooltips show current/max
durability and the damage resistance values. The set is creative-only and has no recipes.

* **Helmet** - hides the wearer's name tag on clients running the mod with name-tag concealment
  enabled. Name-tagged mobs and armor stands wearing a configured helmet are also concealed.
* **Chestplate** - ignores Dead Man's Hand weapons-relay bindings when the wearer interacts with a
  bound explosive or a block next to one, so the trap can be disarmed without the matching
  Weapons Relay Key.
* **Leggings** - grant 1.5x normal movement speed by default to any living entity wearing them.
* **Boots** - prevent a lethal fall from taking the wearer below one heart by default, with a
  per-entity one-minute cooldown before they can save the same entity again.

When all four configured pieces are worn (or carried by a player, if `RequireWorn` is false), the
Unity effect makes Motion Sensors and Emancipation Grills ignore the armored living entity,
including players and mobs/enemies. Non-player entities must wear the set. The sensor skips
detection and Match User checks; the grill skips clearance, blocking, lethal damage, inventory
filtering and Match User signals.

Other armor sets can use the same behavior. Add their registry names to the matching item list in
the config, for example `examplemod:kevlar_helmet`. The full-set check reads the same four lists, so
pieces from different mods can be mixed. `modid:*` accepts every item from a mod. See
[Security Shroud configuration](docs/security-shroud.md) for the full key list and an example.

When the energy system is enabled, each configured piece also needs charge in its own buffer for
its ability to work. Helmet and leggings drain continuously while their effects are active,
chestplate only drains under Unity, boots drain when they prevent a lethal fall, and Unity drains
all four pieces every tick. Buffers are charged in an Armor Cage or Wall Mount and shown as an
energy bar in the built-in tooltips alongside the durability line. See
[Energy system configuration](docs/energy.md) for buffer and usage values.

The Wraith Helmet is a separate creative-only helmet that is not part of the Security Shroud set.
It uses the Security Shroud material's configured durability and helmet protection values and rare
rarity, but it has no Shroud tooltips, is not listed in `HelmetItems`, and has no unique behavior
yet. Its blocky OBJ model uses placeholder armor-layer textures derived from the Blockbench model's
near-black grey, vibrant orange and charcoal maps, and its 16x16 item icon is the supplied
orange-and-dark Shroud-style sprite; source art and conversion scripts are in
`source-art/wraith-helmet/`.

The Wraith Chestplate is a separate creative-only chestplate that is not part of the Security Shroud
set. It uses the Security Shroud material's configured durability and chestplate protection values
and rare rarity, but has no Shroud tooltips, is not listed in `ChestplateItems`, and has no unique
behavior yet. Its worn model is its own blocky OBJ (body plus both arm shells) with a 512x256
armor-layer atlas baked from the Blockbench source textures; its 16x16 item icon is the supplied
orange-and-dark sprite. Source art and conversion scripts are in `source-art/wraith-chestplate/`.

The Wraith Leggings are a separate creative-only leg piece that is not part of the Security Shroud
set. They use the Security Shroud material's configured durability and leggings protection values
and rare rarity, but have no Shroud tooltips, are not listed in `LeggingsItems`, and have no unique
behavior or movement speed bonus yet. Their 16x16 item icon is the supplied orange-and-dark sprite;
wearing them currently renders the default vanilla leggings model with a tiled placeholder layer
texture until a custom leggings model is made. Source art is in `source-art/wraith-leggings/`.

The Wraith Boots are a separate creative-only feet piece that is not part of the Security Shroud
set. They use the Security Shroud material's configured durability and boots protection values and
rare rarity, but have no Shroud tooltips, are not listed in `BootsItems`, and have no unique
behavior or lethal-fall protection yet. Their 16x16 item icon is the supplied orange-and-dark
sprite; wearing them currently renders the default vanilla boots model with a tiled placeholder
layer texture until a custom boots model is made. Source art is in `source-art/wraith-boots/`. With
the Wraith Helmet, Wraith Chestplate and Wraith Leggings, this completes the four Wraith armor item
icons and items; the helmet and chestplate have their custom OBJ models so far, while the leggings
and boots still use the default vanilla armor models with placeholder layer textures.

## Emancipation Grill

The Emancipation Grill is a paired security field based on the Portal 2 fizzler. The vertical item
places a 1x3x1 column; the horizontal item places a 3x1x1 bar. Two units pair across an opening up
to 10 blocks apart; the second snaps to the first's bottom Y and wall line, faces it, and mirrors
its emitter strip. Pairing stops at the first grill along the facing line, so a unit placed behind an
existing pair cannot link through it to the far grill; an already paired grill is not offered as a
snap target. The first unit placed owns the pair; the second adopts that owner. Breaking any cell
dismantles the whole grill and returns one core item.

### Field modes

* **Solid** blocks unauthorized players and mobs, and stops non-living entities and projectiles at
  the plane. Players pass with a private key or biometric identity on an RFID/Operator Keycard, or
  with a Creative Keycard. Ownership controls the console and Breaker permissions, not passage.
* **Neutral** renders the field but has no effect.
* **Lethal** kills unauthorized players and mobs, and erases non-living entities that touch the
  plane, including dropped items, projectiles, minecarts, boats, item frames, XP orbs and armor
  stands. `Ignore Items` stops dropped items at the plane instead of erasing them; `Ignore
  Inventory` leaves a killed player's inventory and armor to the normal death drop instead of
  clearing them first. Creative players are unaffected.
* **Wall** blocks every detected player and mob with no clearance checks, no killing and no item
  erasure; it also stops all non-living entities and projectiles.
* **Filter** lets everyone and every entity pass, and applies the page-five whitelist and blacklist
  to carried, worn, dropped and mob-held items. The `Filter Toggles` submenu can switch between the
  normal blacklist rule and the two isolation modes.
* `Detect Players`, `Detect Hostile Mobs` and `Detect Neutral Mobs` decide which living categories
  Solid, Lethal and Wall act on. Filter mode applies to all living mobs and to players without
  Grill clearance; those toggles do not gate it.
* The field can be enabled or disabled from page two. Solid, Lethal and Wall reserve the doorway
  against block placement; Neutral and Filter are pass-through and leave it buildable.
* The field visual uses three scrolling wisp layers, edge lines and drifting sparks. The renderer
  is deliberately cheap: no shaders or per-frame texture uploads.

### Console

Sneak + right-click a grill you own with the Emancipation Relay Key or an Operator Keycard to open
the console. A Creative Keycard also opens it, without an ownership check. It has six pages:

1. **Keys and IDs.** Assign or remove private keys and biometric identities from an Operator
   Keycard carried in the player's inventory.
2. **Modes and toggles.** Solid, Neutral, Lethal, Wall and Filter, plus `Match User`,
   `Ignore Private Key`, `Ignore Biometric ID`, `Enable Field`, `Disable Field`,
   `Ignore Inventory`, `Ignore Items`, `Audio`, `Detect Players`, `Detect Hostile Mobs` and
   `Detect Neutral Mobs`.
3. **Field colour.** Red, green or blue. The palette is stored on the pair's security core and
   blue is the original default.
4. **Redstone events.** Five independent one-tick outputs: Solid pass (Y), Solid block (N),
   Lethal kill, Match User match (Y) and Match User mismatch (N). All default to off and persist.
   The header also has `REMAIN` and `TIME` pills. `REMAIN` latches the field after a gate or
   sensor signal ends; it starts off. With it off, `TIME` sets how long the field stays raised
   after the signal, from 1 second to 5 minutes. Click a pill to step forward; right-click `TIME`
   to step back.
5. **Filter lists.** Two 9x6 grids of ghost patterns, one whitelist and one blacklist. A
   `Filter Toggles` button opens the Advanced Filter submenu for whitelist/blacklist isolation.
6. **Contraband containment.** Optional storage for removed Filter Mode items, with the
   container-binding session started from this page.

### Filter mode

Page two's `Filter Mode` lets everyone pass regardless of clearance. The page-five grids hold 54
ghost patterns each; they are matching patterns, not item storage.

* Drag an item from JEI/HEI onto a slot to set its pattern. Right-click a slot to clear it. Clicking
  a slot does not take the held hotbar item.
* Matching uses the registered item and subtype metadata; stack size and NBT are ignored, except
  spawn eggs match their entity type so the ghost icon keeps its colours. Whole stacks are stored
  in the page-six container when possible, otherwise voided.
* By default the whitelist wins. An item on both lists is preserved. A blacklisted stack is stored
  in the bound contraband container when containment is enabled and the container can accept it;
  otherwise it is voided.
* Page five's `Filter Toggles` button opens the Advanced Filter submenu:
  - **Isolate Whitelist:** only whitelisted items pass. Everything else is stored or voided.
  - **Isolate Blacklist:** only blacklisted items are removed. Everything else passes.
  - The two modes are mutually exclusive. Turning one on turns the other off; turning the active
    one off returns to the default blacklist rule.
  - `Isolate Whitelist` is refused while the whitelist is empty. If the last whitelist entry is
    cleared while it is active, the mode turns itself off.
* A player carrying an assigned private key, an assigned biometric ID or a Creative Keycard is
  skipped by Filter Mode entirely. `Ignore Private Key` and `Ignore Biometric ID` still decide
  which credentials count; the Creative Keycard always bypasses.
* Main inventory, armor and offhand are scanned; creative and spectator players are skipped.
* Dropped item entities are checked too. Mob equipment, villager inventories,
  horse/donkey/llama item handlers and standard mob `IInventory`/`IItemHandler` inventories are
  scanned as well.
* Container items are checked recursively through Forge's item-handler capability and the standard
  `Items` NBT layout, covering modded backpacks, toolbelts, vanilla shulker boxes and root-list
  backpack inventories. Whitelisting a container protects the container itself, not its contents;
  a removed container is stored or voided whole. Recursion is bounded by depth and slot count.
* Inventories that do not expose `IItemHandler` or the standard `Items` layout are not scanned.
  Worn backpacks in custom slots are outside the main/armor/offhand scan.
* A player or mob is checked once per contact; crossing the field again rechecks it. An item picked
  up while standing inside the field is rechecked after leaving and re-entering or crossing.
* Stored items play a short click. Voided items play the same disintegration one-shot as Lethal
  mode, rate-limited by the grill and respecting the `Audio` toggle. `Ignore Items` remains
  Lethal-only and does not disable Filter mode.
* When a player's contraband items are removed, that player sees `Contraband confiscated` if the
  bound container accepted every removed stack, or `Contraband eliminated` if any part was voided
  because no container was bound, the container was full, or part of the stack was rejected.
* Page five warns when the field is disabled, Filter Mode is off, or the player is creative or a
  spectator. The JEI/HEI overlay is positioned beside the console on page five only.

### Contraband containment

Page six configures an optional storage container for removed Filter Mode items. The feature only
runs while Filter Mode is active.

* Enable `Contraband Containment`, then press `Begin Binding Session`. The server moves the
  Emancipation Relay Key to the main hand, swapping the displaced stack into the key's old slot so
  nothing is dropped.
* Sneak + right-click a compatible container within 8 chunks of the Grill in the same dimension.
  The key stores the pending selection; return to the original Grill and sneak + right-click it to
  confirm. The final binding is stored on the Grill's security core, not on the key.
* Containers must expose Forge's `IItemHandler` capability. Vanilla chests, hoppers and furnaces
  work. Automation-blocked containers such as the mod's safes, and locked containers, are rejected.
* Removed stacks from the player's main inventory, armor, offhand, nested container items and
  mob equipment/inventories are inserted into the bound container. Whatever the container cannot
  accept is voided.
* When no container is bound, or the bound container is full, looted, unloaded, out of range, in
  another dimension or has lost its item handler, removed items are voided instead.
* Loose dropped items keep the normal Filter Mode void behavior; they are not routed into the
  container.
* The key carries only the pending session, which expires after five minutes. The Grill's binding
  survives world saves and reloads.

### Redstone, terminals and audio

* Bind gates to the grill with the Redstone Relay Key to receive its event pulses. A Security
  terminal can list a grill as a device, toggle its field, open its full console from the Devices
  tab, and run net-wide Drop all fields / Raise all fields actions. The terminal session authorizes
  the remote console without holding a Relay Key; Escape returns to the same net.
* Linking a grill to an off gate drops the field once so the console can be configured. Afterwards
  gate activation can raise the field, but gate deactivation and the grill's own pulses leave the
  configured field alone.
* The field uses the Portal 2 fizzler start, loop and shutdown sounds, with the material
  emancipation one-shot for lethal and filter disintegration. Sounds have a three-block audible
  radius and can be muted from the console. The loop follows each active field; start/shutdown play
  when the field becomes active or stops.

### Ownership and placement

* The first grill placed owns the pair. The second adopts that owner. The owner can open the
  console directly or through a Security terminal, and use Breaker keys on it; ownership alone does
  not grant field passage.
* Solid, Lethal and Wall reserve the one-block doorway slice at the field line. Neutral and Filter
  do not, so the doorway can be built through while those modes are active.
* The horizontal variant shares the console, ownership, Redstone, terminal device type and
  detection toggles. Its paired field is a horizontal sheet at the emitter line.

## Project Stasis

Project Stasis is a shared pocket void dimension (ID `1000`) for storage and containment. It is
one dimension with one private plot per player, not a separate world per player.

* **The void** is permanently dark: no sky light, no weather and no visible day/night cycle. A
  custom client sky draws a black field with drifting white streaks, and only block light
  (torches, lamps, glowstone) illuminates the plot. Time itself is not frozen.
* **Plots** are 5x5 chunks (80x80 blocks), assigned at random from a bounded grid with at least
  1000 blocks of empty void between plot edges. The guard applies to new allocations; existing
  plots are never moved. The UUID-to-plot registry persists across restarts. Each plot has a 16x16
  quartz arrival platform and a 2x2 **Void Fabric** centre pad.
* **Void Fabric** is a pure-black block. The generated `locked=true` pad is unbreakable, even in
  creative, and blast-resistant; the item form places a normal breakable block.
* **Boundaries** are enforced by the current plot, not by the player's own plot. Crossing the
  5x5-chunk edge, or falling below y=0, returns the player to the current plot's centre. A visitor
  who follows someone through a threshold therefore stays in the owner's plot.
* **Threshold placeholders** are the **Void Door** (pure black) and **Void Exit Door** (pure
  white), two 1x2 panels. They use the vanilla door's three-pixel edge geometry and facing
  convention, so the panel sits flush with the side the placing player was on; placement requires
  the top face of a solid block. Both render fullbright regardless of the world light level; only
  the white door emits light. Stand against
  either broad face and right-click the black door to enter your own plot; right-click the white
  door inside Stasis to return to where you entered. Arrivals face away from the door. The screen
  fades to black or white, stays covered while the destination loads, and fades into the new
  dimension; the vanilla loading screen is hidden and no transition sounds are played. Return
  points survive server restarts. The white exit door is unbreakable in survival, and entering
  through the gateway ensures one is placed near the plot's arrival platform. These are
  debug/creative doors with no opening animation yet.
* **Players** keep their health; active status effects are suspended on entry and restored on
  exit, and the suspended list is saved in Stasis world data so it survives server restarts.
  Natural healing is cancelled, hunger still runs and can kill, and eating works. Mobs and
  dropped items behave normally. Any form of fire or fluid placement is rejected: player items,
  dispensers, fluid flow and fluid sources are covered, fire/fluid-capable dispenser items are
  voided, and any fire/fluid block that still appears is removed. Fire spread is disabled.
  Visitors can build and interact like the owner for now; owner-only permissions are a later
  feature.
* **Entry** can be tested with the two debug doors or the admin command: `/stasis` enters your own
  plot and returns you; `/stasis visit <player>` enters another player's plot. The doors are the
  first threshold implementation; containment release and owner/visitor permissions are not part
  of this build yet.

The `ntmdoors-void` section of `config/NTM Doors/ntmdoors.cfg` controls the void's overlays:

* `HideCoordinates` masks the F3 location lines.
* `HideMinimap`, `HideWaypoints` and `BlockMapScreens` control JourneyMap.
* `HideDate`, `HideLight`, `HideExperience`, `HideOreInfo` and `HideWeather` control the
  InGameInfoXML text HUD. Those toggles are written to `config/ntmdoors/void-*.txt`, which the HUD
  reads; edit the cfg, not the derived files.

All HUD and minimap changes are gated on dimension `1000`, so the overworld display is unchanged.

## Crafting

Most content has a crafting recipe, registered in `ModRecipes`: the six components, craftable
keycards, craftable utility keys, Keycard Holder, Documents Folder, security machines, monitor
desks, decorative desks, monitor-only blocks and 29 of the 46 doors. Office doors use framed vanilla
doors; the other doors use iron doors, iron bars, ingots, glass, iron blocks and pistons. Both
Silo Hatches replace the iron-door core with iron blocks and an empty center (the smaller hatch
also uses iron bars), and the Fire Door uses iron ingots instead of glass.
Locked and security door variants are upgrades from the normal door using two redstone or two
ID Chips; office-door variants use full shaped recipes, while industrial and large-door upgrades
are shapeless. The Hidden Door, Barred Gate, Chain Link Fence Gate, 3 by 1 Chain Link Fence Gate,
Vent, Deco Vent, QE Sliding Door (3x3), Porthole Window Doors (single, double and 3x3 double),
Hangar Door, Roller Curtin, Security Door, Facility Door, Reinforced Glass, Reinforced Glass Slab, Razor Wire and Safety Signs have no crafting or upgrade recipes yet, and the three
Barred Fence blocks and twenty-seven Chain Link Fence blocks (including the junction pieces) also
have no crafting recipes yet.
The Relay, Biometric Relay, Redstone, Energy, Motion, Terminal, Weapons, Breaker and Emancipation
Relay Keys, programmer-made RFID card colours, the Creative Keycard, Developer Keycard, Energy
Monocle and Energy Gate, and Spatial Disrupter are recipe-free. The Emancipation Grill and its
horizontal variant are also creative-only, as are the four Security Shroud pieces, the Wraith
Helmet, Wraith Chestplate, Wraith Leggings and Wraith Boots, the Deco Vent, Razor Wire and Safety
Signs, and have no crafting recipes.
* Energy Gate (`ntmdoors:energy_gate`): a blue-named full-cube block using the Redstone Gate shape
  with blue panels. It accepts EU, FE and RF on every face into its internal buffer and sends energy
  wirelessly to devices linked with an Energy Relay Key. It never outputs energy through cables or
  pipes, and is inert while `energy.enabled` is false in the `ntmdoors-energy` section of
  `config/NTM Doors/ntmdoors.cfg`. The block,
  item and tile entity are appended after every existing registration.
* Energy Relay Key (`ntmdoors:energy_relay_key`): a blue key with the standard relay key shape.
  Sneak + right-click an Energy Gate to start or end a link session, then sneak + right-click an
  Emancipation Grill, Compact Cognitive Dampener, Armor Cage or Wall Mount to toggle its link.
  Entirely server-validated: gates cannot link to gates, devices must be in the same dimension and
  within range, each gate accepts up to 16 devices by default, and any player may link or unlink.
  The key is appended after every existing item.
* Redstone Gate (`ntmdoors:redstone_gate`): a full-cube redstone component with separate off and on
  textures. It starts off, turns on while it receives redstone power or a wireless pulse, and emits
  a full-strength signal while on. Redstone dust sitting on top is refreshed when the gate switches,
  so it cannot stay latched after the signal or a hold is removed. Every adjacent block is notified
  explicitly on each output change, and the gate waits two ticks after dropping its output before
  reading input again, so attached redstone or red alloy wire cannot feed the gate back on. A gate
  linked to another gate follows both edges and passes the off edge to its own linked devices. A
  wireless event keeps it powered
  for its configured duration;
  another event extends the pulse. Sneak + right-click it with an Operator Keycard, Biometric
  Operator Keycard, or the Creative Keycard to open its settings screen. The screen has `Stay
  active after signal` (keep the gate on after it receives a signal until switched off there),
  `Invert operation` (powered when there is no input), and activation duration controls from
  1 second up to 5 minutes using
  +1/+5/+10/+20 second and matching subtract buttons. It has a red menu name and the tooltip
  `Bound activities from Keypads, Keycard Scanners, and Safes will emit a redstone signal` plus the
  Redstone Relay Key instructions. A gate can also be the start of a relay-key session: link other
  gates, doors, grills and speakers to its output, and they follow it on and off. Each successful
  link ends the session; start it again at the source gate to add another target. Links are
  directional, work in the same dimension, and a gate-to-gate link that would close a feedback loop
  is refused.
* Redstone Relay Key (`ntmdoors:redstone_relay_key`): a red-named creative key with the tooltip
  `Links keypads, scanners, safes, speakers, sensors and compact dampeners to a Redstone Gate`.
  Sneak + right-click a safe, scanner or motion sensor to start a wireless binding session, then
  sneak + right-click a gate to link or unlink it. A successful link ends the session silently, so
  the next click starts fresh. On a keypad, a normal right-click starts/finishes the binding
  session; sneak + right-click opens its configuration screen. On a speaker, a normal right-click
  starts/finishes the binding session, and its shift-right-click screen is unavailable while the
  key is held. A Motion Sensor session can link a gate, door, grill or speaker directly; a gate
  session can link another gate, door, grill, speaker or compact dampener. Start a gate session,
  then sneak + right-click a compact dampener with Redstone Activities on. A powered linked gate
  activates the CCD field; an unpowered gate turns it off. Sneak + right-click the target after
  starting the session.
  Each successful link ends the session; start at the source again to add another target. Devices
  and gates can be linked many-to-many in the same dimension. Breached doors refuse the link, and
  security doors accept it only after their owner enables Redstone access with the Monocle.
* Redstone Monocle (`ntmdoors:redstone_monocle`): a red-named diagnostic item with a
  16x16 red monocle sprite. While held in either hand it draws the loaded wireless links through
  walls: red for gate-to-gate, amber for door targets, cyan for grill targets, green for speaker
  targets, orange for compact dampener targets, and blue for device-to-gate. Only links
  whose two endpoints are within four chunks of the player are drawn; this is a visual limit and
  does not change link behaviour or range. Sneak +
  right-click a security door as its owner to toggle whether that door accepts redstone and gate
  links; other players are refused. Turning access off also clears the door's linked gate power and
  can close it if it was being driven.
* Energy Monocle (`ntmdoors:energy_monocle`): a blue-named diagnostic item using the Redstone
  Monocle shape with its shades recoloured blue. While held in either hand it draws only Energy
  Gate-to-device links in blue through walls, when both endpoints are within four chunks. It does
  not show energy levels; One Probe reports those. The Redstone Monocle overlay is unaffected.
* Breaker Relay Key (`ntmdoors:breaker_relay_key`): an orange relay key. Sneak + right-click a
  security door or safe opens a confirmation screen; confirming breaks it instantly. Ownerless
  security doors can be broken by anyone with the key; an owned security door or a safe is
  restricted to its recorded owner, and the server rechecks reach and ownership. Security doors
  drop their door item; safes drop their safe item and every stored stack even when Void on
  Destroy is enabled. Code and biometric safes record their placer as owner, and legacy ownerless
  safes refuse the key.
* Weapons Relay Key (`ntmdoors:weapons_relay_key`): a red-named creative key with the tooltip
  `Hard lock weapons so enemies can't disarm them`. Sneak + Right Click opens a screen that selects
  `Regular Bounding` or `Dead Man's Hand`. Regular binds explosives to Redstone Gates: sneak +
  Right Click an explosive to start, then gates to link; a powered gate triggers the explosive.
  Dead Man's Hand hard-locks the explosive: a player without the matching key in their inventory
  sets it off by right-clicking, left-clicking, breaking it, or placing/breaking a block next to
  it, while the key holder can mine it safely. Works on any explosive block, not only ICBM.
* Spatial Disrupter (`ntmdoors:spatial_disrupter`): a decorative machine block with a blue/red
  emblem on the sides and a grey plate on the top and bottom. The tooltip reads `Weakens the
  structural integrity of UHPC`. Right-click opens a single-action screen with the warning
  `WARNING THIS OPERATION CANNOT BE REVERSED`; activating it scans the loaded chunks in a 16x16
  chunk area and turns every hard UHPC block there into the soft UHPC Panel of the same shade, then
  consumes itself with particles and a sound. The machine is bedrock-hard in survival and cannot be
  blown up or pushed; creative players can break it, and its own completed operation also removes
  it.
* Thermite Charge (`ntmdoors:thermite_charge`): a framed breaching charge that mounts flush
  against the block or door face it is clicked on, in any of the six directions, and points away
  from that surface. On supported doors it sits on the door's hitbox surface and breaks if the
  door moves. Right-clicking the charge lights a five-second fuse with the supplied beep countdown,
  smoke and flame particles; flint and steel still takes durability when used. The door ignores
  hand clicks, redstone, keypads, scanners, safes, security nets and the screwdriver while it burns,
  and breaking the charge defuses it. Thermite Charges can only be placed on closed doors; office
  doors and blast shutters are supported when closed, and both broad faces of a door panel accept
  the charge. The detonation uses the supplied explosion sound and removes the door's moving panel
  and its collision while the static frame stays; the breached door is permanently unusable. A
  charge on a normal block destroys that block. Silo hatches, the transition seal, the roller blast
  door and the Vault-Tec door refuse placement. The placed block uses the supplied 3D model, while
  the item form uses its flat 16x16 sprite.
* Undefined Relay Key (`ntmdoors:undefined_relay_key`): a grey programming key. Sneak + right-click
  opens an eleven-entry picker for the Relay, Biometric, Redstone, Motion, Terminal, Weapons,
  Emancipation and Cognitive Relay Keys plus the Safe Binding, Terminal Backup and Breaker Relay
  Keys. Choosing a row replaces the held key with a fresh blank key of that type. It is crafted
  shapeless from a Circuit Board, an Uncased USB and an ID Chip.
* Cognitive Relay Key (`ntmdoors:cognitive_relay_key`): an orange relay key available from the
  Undefined Relay Key picker. Right-click a Compact Cognitive Dampener with it to toggle the
  reddish-orange bound-area projection. Right-click a regular Cognitive Dampener, or shift +
  right-click a compact one, to configure its console and bound area for its owner.
* Extraction Relay Key (`ntmdoors:extraction_relay_key`): a purple relay key with the tooltip
  `Extracts the private key data of devices with assigned keys. Will not work on empty devices.`
  It is not offered by the Undefined Relay Key picker and cannot create its own key.
  Sneak + right-click a device with assigned private keys (Keycard Scanner, Motion Sensor,
  Cognitive Dampener including the compact plate, or Emancipation Grill) to start a 30-second
  extraction. The key leaves the inventory for the duration, the action bar counts down the
  remaining seconds, and the player must stay within 6 blocks of the device. A button click plays
  on start, the Keycard Programmer backup loop plays throughout the countdown, and the success
  chime plays on completion (the cancel chime plays if interrupted). When the timer finishes the
  key returns with a copy of every private key assigned to the device. Moving out of
  range, losing the device, dying or logging out cancels the extraction and returns the key
  unchanged. Extracted keys can be copied onto cards with the Keycard Programmer and stored in a
  Keycard Holder.
* Creative Relay Key (`ntmdoors:creative_relay_key`): a light-purple debug key using the standard
  relay key shape with the Creative Keycard's gold border and flat pink fill, and the tooltip
  `Right Click any security device with assigned keys to acquire keys`. Right-click a Keycard
  Scanner, Motion Sensor, Cognitive Dampener (including the compact plate) or Emancipation Grill
  to copy all of its assigned private keys and biometric IDs onto the key without removing them
  from the device. Copies are stored in the standard `PrivateKeys` NBT list and a `BiometricIds`
  list. Sneak + right-click away from an interactive block opens the keycard viewer showing every
  copied key and ID.
* Motion Relay Key (`ntmdoors:motion_relay_key`) and Terminal Relay Key
  (`ntmdoors:terminal_relay_key`): blue and orange/grey relay keys. The Motion Relay Key opens a
  Motion Sensor's console, where page three defines the 5x5x5 area it watches; sneak +
  right-clicking the sensor toggles the blue area projection. The Terminal Relay Key starts a
  binding session with a sneak + right click on a monitor desk, adds doors, keypads, keycard
  scanners, motion sensors, Redstone Gates and speakers with further sneak + right clicks, asks
  for a name for each device, and confirms the whole list by sneak + right clicking the same desk
  again. On a password-protected desk, a non-owner is prompted for the desk password before the
  binding session starts or confirms, and the session is refused without it; the owner skips that
  prompt for binding, not for the normal terminal screen. Security opens on a landing page that lists each named security net with its device count;
  an `Add security net` row sits beneath them. Adding a net prompts for a name, uses
  `Security net N` when the name is left blank, and opens that net's empty device list. Each net
  page has a Terminal Relay Key slot: hold a key, click the slot, then press `Bind` to link the key
  to that net; `Rename` changes the linked key's display name and `Unlink` clears the link.
  `Delete net` asks for confirmation, then removes the net and its device list and unlinks its key.
  A `Devices` / `Events` tab row switches between the device list and per-net event controls.
  Door rows carry `Open` and `Close` buttons that control that door directly, including doors with no
  scanner or keypad binding; the terminal bypasses those local locks. Every other device row has an
  `ON` / `OFF` switch: off makes a keypad or scanner ignore input, stops a motion sensor detecting,
  forces a Redstone Gate output low, and mutes a speaker. The switch state is saved on the device.
  Non-door devices newly confirmed into a net start OFF unless they are already listed in another
  net on the same desk, in which case they keep their current state; turn the switch ON when you are
  ready to enable them.
  `System Shutdown` idles every device in the net; `System Lockdown` closes all net doors and keeps
  them shut; `Trigger Alarms` sounds every speaker; and `Disable Keypads`, `Disable Scanners`,
  `Disable Sensors` and `Disable Redstone Gates` switch off those device families. `Close all
  doors` and `Open all doors` are one-shot actions. Event state is stored in the world save and
  stays enforced while the desk chunk is unloaded; toggling never changes device bindings. Each
  physical screen mirrors its saved terminal page or wallpaper; the Security page shows net and
  device counts, and the Events tab shows the active event state. Clicking any screen opens the
  normal terminal GUI.
  A key links to one net at a time and a net accepts one key; starting a linked key at another desk
  reports `Key is already linked`. Clicking a linked device opens its screen remotely while the
  player remains at the terminal; the session expires after ten minutes without an authorized
  action. Keypads and scanners still ask for their security codes. A linked door opens the first
  loaded scanner controlling it, or reports `No scanner` or `Not loaded`. Escape in a device screen
  returns to that net's linked-device list. The terminal uses the supplied
  mouse-click sound for its buttons and rows. Starting at a different desk discards an unconfirmed
  session.
* Terminal Backup Key (`ntmdoors:terminal_backup_key`): a black and red USB key for the terminal
  backup system. A blank key shows no data; an uploaded key lists its saved net and document counts
  in the tooltip.
* Both safes and the keycard scanner have a third `Redstone` page with a red panel tint. The
  scanner page scrolls; the safe pages fit without scrolling. Its event toggles start off; enabling
  one pulses every linked gate for that gate's configured activation duration.
  - Code Safe: Code fail, Code success, Binding activities, Lockout.
  - Biometric Safe: Scan fail, Scan success, Match holder fail, Match holder success, Lockout.
  - Keycard Scanner: Scan fail, Scan success, Match holder fail, Match holder success, Private key
    fail, Private key success, Biometric fail, Biometric success, Lockout.
  - Keypad (Redstone Relay Key screen): On fail, On success.
  The safe's Redstone page does not show the player inventory. Breaking a safe, scanner, keypad or
  gate clears the reciprocal wireless links. A broken safe also clears its own safe-to-door links;
  keypad and scanner door bindings are untouched.
* RFID cards: one blank card plus red, violet, green, blue, black, orange and yellow variants.
  Each colour is a separate item (`ntmdoors:red_rfid_card` and so on) sharing a single item class
  and one hand-display model, so they all sit in the hand identically. The scanner recognises them
  and opens its bound doors when one of the card's private keys or its assigned biometric identity
  is present on that scanner. Sneak
  right-clicking a coloured card opens the read-only card viewer, which lists every private key
  stored on it; the blank card has no viewer.
* UAC cards (`ntmdoors:yellow_uac_keycard`, `ntmdoors:blue_uac_keycard`,
  `ntmdoors:red_uac_keycard`): three ordinary RFID cards using the supplied yellow, blue and red
  sprites. They have the same private-key storage, viewer, scanner, holder and programmer-palette
  behaviour as the colour cards, with no special logic.
* Themed keycards (`ntmdoors:keycard_blue_marking`, `ntmdoors:labyrinth_keycard`,
  `ntmdoors:engine_room_keycard`, `ntmdoors:terminal_keycard`,
  `ntmdoors:terragroup_labs_access_keycard`): five fixed-name cards, each with its own 16x16 sprite
  and a line of flavour text. They behave exactly like the colour cards - the programmer copies
  private keys onto them and the scanner reads them - and they are selectable from the programmer's
  second-page card palette.
* SCP access cards (`ntmdoors:scp_level_0_keycard` through `ntmdoors:scp_level_5_keycard`): six
  fixed-clearance cards in grey, yellow, amber, orange, dark orange and red, with `Level 0` to
  `Level 5 clearance` tooltips. Also included is `ntmdoors:googa_security_keycard`, whose tooltip
  reads `Security is goog` and whose name is gold. They use the same private-key storage, programmer
  binding, holder and scanner behaviour as the other cards, and are selectable from the programmer's
  second-page card palette.
* O5 Keycard (`ntmdoors:o5_keycard`): a black card using the supplied sprite, with the tooltip
  `For the 13 most powerful beings in the Foundation`. It has the same private-key storage, card
  viewer, holder, scanner and programmer-palette behaviour as the other RFID cards.
* Aperture Science Keycard (`ntmdoors:aperture_science_keycard`): an orange and blue card using the
  supplied sprite, with the tooltip `We're making science!`. It has the same private-key storage,
  card viewer, holder, scanner and programmer-palette behaviour as the other RFID cards.
* Void Keycard (`ntmdoors:void_keycard`) and IDEA Keycard (`ntmdoors:idea_keycard`): two themed
  cards using the supplied black/white and blue/yellow sprites. They have the same private-key
  storage, card viewer, holder, scanner and programmer-palette behaviour as the other RFID cards.
* Level access keycards (`ntmdoors:level_1_access_keycard` through
  `ntmdoors:level_12_access_keycard`): twelve fixed-name cards with `Level 1 access` through
  `Level 12 access` tooltips. They use the same private-key storage, card viewer, holder, scanner
  and programmer-palette behaviour as the other RFID cards.
* Operator Keycard (`ntmdoors:operator_keycard`): a dark card with an orange stripe and three
  orange dots. It shares the RFID hand-display model; sneak + right-click a bound scanner opens
  that scanner's security code screen, while sneak + right-click anywhere else opens the same
  private-key viewer as a colour card. Its tooltip lists the private keys it carries.
* Biometric items (`ntmdoors:biometric_keycard`, `ntmdoors:biometric_operator_keycard`,
  `ntmdoors:biometric_relay_key`): a Biometric Relay Key collects your identity on sneak right-click
  instead of creating a private key, and the programmer binds that identity onto a card. Biometric
  cards keep it next to any private keys, show the owner in the tooltip, turn the name yellow (aqua
  for the Operator version) and can be restricted to their owner with the scanner's
  `Match biometric holder` option. The Biometric Operator Keycard also lists its private keys in
  the tooltip. The relay key's right-click check uses server-safe geometry, so collecting an
  identity also works on a dedicated server.
* Relay Key and Creative Keycard (`ntmdoors:relay_key`, `ntmdoors:creative_keycard`): the Relay Key
  creates the private keys that scanners check. The Creative Keycard is the debug item for testing:
  its name is purple, its tooltip reads `Override EVERYTHING`, and right clicking any door opens or
  closes it regardless of locked/security
  variants, keypad codes or redstone; opening a door shows the purple `Door overridden` status
  message. It also
  bypasses both safes, every scanner, Motion Sensor clearance and Emancipation Grill ownership;
  sneak + right-clicking a scanner opens its full console without a code or bound doors, and
  sneak + right-clicking a grill opens its console. Sneak + right-clicking a Redstone Gate opens
  the gate screen. A blank Relay Key creates one private key when the player
  sneak right-clicks it away from any machine: a naming screen takes up to 32 characters, and
  confirming it generates a ten digit serial on the server and stores both in the key's NBT. A named
  key cannot be renamed or reset. Its name is yellow, and its tooltip carries a grey
  description above the white name and serial of its private key. Page one of the programmer copies
  that private key onto Operator Keycards and coloured RFID cards, while page three can back the
  whole key up onto another Relay Key. Sneak right-clicking the Creative Keycard opens the same
  viewer with the joke entry `THE ENTIRE LIBRARY OF BABEL` under `You have access to EVERYTHING!!!!!`.
  Most tools, machines and cards carry a short grey description tooltip; the Operator Keycard's
  name is orange.
* Keycard Holder (`ntmdoors:keycard_holder`): a carried case with two 4x4 grids — 16 keycards and
  16 relay/utility keys — opened with a right click. Stored items live in the holder's own NBT, so
  they survive inventory moves, death drops and world saves. Each section only accepts its own item
  type, each slot holds one, and shift-click moves items between the holder and the player inventory.
* Documents Folder (`ntmdoors:documents_folder`): carried folder item drawn as three stacked sheet
  layers, 3 px deep in total, with only the middle layer's page edge protruding. Right-clicking opens
  a twenty-page editor styled as an open manila folder in the item's own tan, grey and dark red
  palette, with the writing sheet in white behind a thin ink border. The right page edge runs the
  full height of the folder, and the 3D front face is fully opaque. The top-right `DARK` / `LIGHT`
  button switches the writing field to `#3E434B` with white text and recolours the folder body,
  tabs and accents to a complementary dark palette; the choice is stored in the item's NBT and
  reopens with the folder. There is no signing step: Escape or the Close button both save, the pages
  live in the stack's NBT, and Enter starts a new line (press it twice for a paragraph gap). Long
  lines word-wrap inside the sheet, the bottom index tabs jump straight to any page, the top-right
  folder name can be clicked and renamed, reopening returns to the page you closed on when the
  folder has written pages (an empty folder reopens at page one), and the tooltip counts the pages
  written. All editor text is drawn without the vanilla font drop shadow.
* Amnestic Pills (`ntmdoors:amnestic_pills`): a 16x16 pill-bottle consumable, stackable to 16.
  Right-click consumes one pill instantly, with no eating animation. It grants the beneficial
  **Amnestisised** effect for two minutes; while active the player is immune to every Cognitive
  Dampener effect, including Chaos. Consuming a pill also removes any active dampener effects
  immediately. Entering a dampener with Amnestisised shows the normal warning plus a green
  `Amnestics present` line; a full Security Shroud takes precedence and shows no amnestic line.
  The effect uses the supplied green status icon.

## Recipe configuration

Pack authors can enable or disable the mod's recipes by category in the `ntmdoors-recipes` section
of `config/NTM Doors/ntmdoors.cfg`. `All` is a master switch; `Doors`, `DoorUpgrades`, `Devices`,
`Monitors`, `Components`, `CardsAndKeys`, `Tools` and `Concrete` control the individual families.
Every key defaults to `true`, and changes require a game restart. Set the same values on the client
and server so the recipe book and JEI match what the server accepts. See
[Recipe configuration](docs/recipe-config.md) for the key list and examples.

## Motion Sensor appearance

The housing is a thin surface-mounted slab: an 8x8 mounting plate sits flush against the clicked
surface, and the off-white body, charcoal bezel and raised concentric Fresnel lens bring the total
depth to only 1.375 pixels. The item uses a centred copy of the same model. The full source
materials and texture generator live in `source-art/motion-sensor/`.

## Included door assets
Models live under `src/main/resources/assets/ntmdoors/models/doors/`, textures under
`textures/models/doors/`, and sounds under `sounds/doors/`. Door items do **not** need flat
`textures/items/<door>.png` icons: the inventory/hand item is rendered from the same OBJ model
and texture as the placed door. The screwdriver, keypad, cards, Keycard Holder, relay/utility keys
and crafting components use flat 16x16 icons under `textures/items/` (`screwdriver.png`,
`sliding_blast_door_keypad.png`, `blank_rfid_card.png`, `operator_keycard.png`,
`<colour>_rfid_card.png`, plus the themed, biometric, UAC, key and component sprites beside them).
The Documents Folder uses a compact 3D item model, the keycard programmer has a flat 16x16 icon
derived from its model, the Keycard Reverse Engineering Station reuses the programmer model with a
black buttonless 16x16 icon showing a green code screen, and the keycard scanner uses a flat 16x16
icon while its placed block is a 3D model.

| door | animated OBJ groups | notes |
|---|---|---|
| `vault_door` | `Door`, `Label` | rolls sideways along its extended track |
| `sliding_blast_door` | `LeftDoor`, `RightDoor`, `LeftLock`, `RightLock` | 7x4 two-panel blast door; skins: default, black, grey |
| `qe_sliding_door` | `Left`, `Right` | 2x2 QE sliding door; skins: default, white |
| `qe_sliding_door_3x3` | `Left`, `Right` | 3x3 QE sliding door scaled 1.5x from the 2x2 model (same depth, 3x3 footprint and 1.425 slide travel); skins: default, white |
| `qe_sliding_panel` | `Right` | 1x2 single-column QE sliding door (frame clipped to one cell); skins: default, white |
| `fire_door` | `Door` | roller/fire door |
| `secure_access_door` | `Door` | vertical security door; skins: red, yellow, green, blue, grey, black (white writing), HBM yellow, white (black writing), orange (white writing) |
| `sliding_seal_door` | `Door` | retracts into a wall pocket; skins: default, clean, nuclear trefoil, plain white, plain red, plain grey |
| `round_airlock_door` | `Left`, `Right` | split iris airlock; skins: worn, clean, green, space (black/white) |
| `silo_hatch` | `Hatch` | tilting horizontal hatch |
| `silo_hatch_large` | `Hatch` | 7x7 large tilting horizontal hatch |
| `cargo_door` | `DoorBot`, `DoorTop` | 3x3 lifting cargo door |
| `large_vehicle_door` | `Left`, `Right` | 7x6 vehicle door |
| `qe_containment` | `Door` | 3x3 containment shield |
| `test_door` | `Door` | 3x3 red/white containment door |
| `blast_shutter` | `plate` | 3x3 flush-mounted blast shutter; moving plate with static jambs and header |
| `blast_door` | `Tooth`, `Slider1`-`Slider4` | 1x7 roller shutter (Roller Blast Door) |
| `water_door` | `Door_Cube.003`, `Bolts`, `Top`, `Bottom` | 3x3 swinging water-tight door |
| `circular_vault_door` | `Frame`, `Door`, `Wheel`, `RailOuter`, `RailInner` | 5x5 Bank Vault Door with a 4.5-wide leaf; normal, locked and security forms; leaf, hinge and hinge pillar scaled 0.75 against the fixed 3x3 passage; door panel and backplate share a medium steel-grey bank-vault finish with very faint grain; parking backplate and top cell row removed; wheel spins 360 degrees, then the leaf and wheel swing 180 degrees into open space; three rails with medium-grey outer beds/flanges, darker inner heads and opaque noise; only the 5x5 doorway is claimed, leaving the former backplate/top-row areas and rail floor buildable |
| `transition_seal` | 20 rigid keyframed groups | converted from HBM `seal.dae`; full Collada action replayed as per-group matrices |
| `office_door_1` | `Door`, `Handle` | 1x2 office door with straight front/back levers, dark frame and static hinges |
| `office_door_2` | `Door` | 1x2 red office door with a wire-glass window, panic bar and vertical latch rod |
| `office_door_3` | `Door` | 1x2 brown wood office door with straight levers |
| `office_door_1_double` | `DoorLeft`, `DoorRight`, `HandleLeft`, `HandleRight` | 2x2 double office door with mirrored leaves and front/back handles |
| `office_door_2_double` | `DoorLeft`, `DoorRight` | 2x2 red double office door with mirrored leaves |
| `office_door_3_double` | `DoorLeft`, `DoorRight` | 2x2 brown double office door with mirrored leaves |
| `office_door_1_double_3x3` | `DoorLeft`, `DoorRight`, `HandleLeft`, `HandleRight` | 3x3 scaled white double office door; two-cell front footprint for the open leaves plus one back clearance cell for the away-from-player hand swing |
| `office_door_2_double_3x3` | `DoorLeft`, `DoorRight` | 3x3 scaled red double office door; two-cell front footprint for the open leaves plus one back clearance cell for the away-from-player hand swing |
| `office_door_3_double_3x3` | `DoorLeft`, `DoorRight` | 3x3 scaled brown double office door; two-cell front footprint for the open leaves plus one back clearance cell for the away-from-player hand swing |
| `porthole_window_door` | `Door` | 1x2 Porthole Window Door: dark grey panel, circular steel-ring porthole with six hex bolts and dark glass, light grey lower kick plate, two outer-edge hinges, no handle; office-door frame, swing (hand opens swing away from the player's side), collision and latch cues; normal/locked/security forms appended after the safety signs; no crafting recipe |
| `porthole_window_door_double` | `DoorLeft`, `DoorRight` | 2x2 Porthole Window Door (Double): two mirrored handleless porthole leaves in the office-door frame, one circular window and kick plate per leaf; office-door swing (hand opens swing away from the player's side), collision and latch cues; normal/locked/security forms appended after the safety signs; no crafting recipe |
| `porthole_window_door_double_3x3` | `DoorLeft`, `DoorRight` | 3x3 Porthole Window Door (Double 3 by 3): the 2x2 porthole double scaled 1.5x with a two-cell front footprint for the open leaves plus one back clearance cell for the away-from-player hand swing; normal/locked/security forms appended after the safety signs; no crafting recipe |
| `hangar_door` | `Leaf_L_Center_*`, `Leaf_R_Center_*`, `Leaf_L_Mid_*`, `Leaf_R_Mid_*` (16 groups: `Sheet`, `Frame`, `Hardware`, `Axles` per moving leaf) | 27x14x1 telescoping Hangar Door: grey steel portal frame with raised darker top/side trim (no bottom trim) around a 25x12 opening, fixed overhead and floor tracks, and six light warm-grey ribbed leaves with 2x2 grids (three per side on three depth tracks); outer pair stationary, middle pair slides one leaf width and centre pair two leaf widths, centre pair opening first then middle pair (reversed on close) over 120 ticks with every parked leaf inside the frame; static frame/outer-leaf boxes plus four moving-leaf boxes, per-group textures from `source-art/hangar-door/build_hangar_door.ps1`, placeholder shared garage move/stop cues; normal/locked/security forms appended after the Porthole Window Doors; no extra hangar control logic, custom audio or crafting recipe yet |
| `roller_curtin` | `Frame`, `Fascia`, `Seal`, `Curtain_Core`, `Curtain_Slats`, `Curtain_Lips`, `Curtain_Rail`, `Curtain_Handle` | 3x3 Roller Curtin tile door (0x85949E grey-blue): slim header with inset trim, two-sided slats with rolled lips, dark gap core, bent bottom rail with a centred pull handle and 1 px guide channels with dark seals; extends by one block across and above up to 12x12 by using another Roller Curtin on the outer half-block band of the left, right or top edge, with a modular frame, re-centred handle (middle block for odd widths, block seam for even widths) and uniform rescaled slats (model generated per footprint by `RollerCurtinGeometry`); the curtain rolls up into the header over 70 ticks and stops with the bottom rail and pull handle directly under the header (clipped at the header underside); static frame boxes plus one moving curtain box; generated 16x16 saddle-noise textures from `source-art/roller-curtin/build_roller_curtin.ps1` with screwdriver skins default grey-blue, red, yellow, blue, green, black and orange, placeholder shared garage move/stop cues; normal/locked/security forms appended after the Hangar Door; no crafting recipe yet |
| `security_door` | `Leaf_Core`, `Leaf_Front`, `Leaf_Back` | 1x2 single-leaf sliding Security Door: flat black steel casing with thin inner lips and dark reveal strips around a leaf carrying the 256x512 Black Mesa SECURITY face (flat keypad on the viewer's left, flat bolts, flat bottom louver; no hinges or modelled relief); the leaf slides 0.83 blocks to the viewer's right (local -X) over 30 ticks, clipped at the inner right casing edge, with three static casing boxes and one moving clipped leaf box; the footprint is only the 1x2 doorway (no pocket cells), so blocks can be placed directly on the right; generated 16x16 casing, lip, reveal and leaf-rim noise tiles plus decoded Black Mesa closed/open door-face textures (`partTextures` per group; the green-LED open face swaps in through `openPartTextures` once opening); placeholder shared sliding-door cues; normal/locked/security forms appended after Roller Curtin so earlier IDs stay put; no crafting recipe yet |
| `security_door_double` | `Leaf_Left_Core`, `Leaf_Left_Front`, `Leaf_Left_Back`, `Leaf_Right_Core`, `Leaf_Right_Front`, `Leaf_Right_Back` | 2x2 double sliding Security Door: the same flat black steel casing with outer lips and reveals around two mirrored leaves that meet at the centre and slide apart 0.915 blocks each into the outer casings over 30 ticks (clipped at both outer casing inner edges), with three static casing boxes and one moving clipped box per leaf; no pocket cells, so blocks can be placed beside both jambs; only the viewer's left leaf carries a keypad, on its outer left edge from the front and outer right edge from behind, so each face has a single keypad, while the right leaf uses plain no-keypad copies; the inner-edge bolts along the centre seam are painted out and the mirrored copies keep the SECURITY wordmark readable; shared generated noise tiles plus decoded Black Mesa closed/open faces and their seam-cleaned keypad/plain/mirror derivatives, with red-to-green LED swaps on the keypad leaf through `openPartTextures`; placeholder shared sliding-door cues; normal/locked/security forms appended after the single door; no crafting recipe yet |
| `security_door_double_3x3` | `Leaf_Left_Core`, `Leaf_Left_Front`, `Leaf_Left_Back`, `Leaf_Right_Core`, `Leaf_Right_Front`, `Leaf_Right_Back` | 3x3 double sliding Security Door: the 2x2 double layout scaled 1.5x to a three-wide, three-high footprint, with 1.3725-block outward leaf travel over 30 ticks, scaled outer casing boxes and clipping, one moving clipped box per leaf, the left-leaf-only keypad and the same seam-cleaned closed/open double face pairs with plain no-keypad right-leaf copies; no pocket cells; normal/locked/security forms appended after the 2x2 double; no crafting recipe yet |
| `facility_door` | `Door` | 1x2 single-leaf swing Facility Door: default warm off-white painted leaf in a brushed stainless casing with stepped inner lip and dark rubber gasket, smooth-noise stainless kick plate with folded top lip on both faces, and a narrow vertical clear cutout-glass vision panel with satin trim and rubber gasket beside the latch edge; the Screwdriver cycles eight finishes — default off-white plus seven alternate atlases using the Roller Curtin leaf colours and saddle noise (`_grey_blue` `0x85949E`, `_red`, `_yellow`, `_blue`, `_green`, `_black`, `_orange`; steel, gasket and glass are shared); the glass tile has opaque pale side columns only and thin model rim strips (one-sixteenth of the pane width) sampled from that column so all four rims have the same world thickness and mirrored panes read the same; standard office-door footprint/collision, hand opens swing away from the player's side, 30-tick swing around the right hinge pivot and `door_latch` cues; 2 groups / 106 visible faces / 212 triangles with eight 64x32 atlases (seven 16x16 material tiles each, paint tile recoloured on the seven alternates) generated by `source-art/facility-door/build_facility_door.ps1`; normal/locked/security forms appended after the Security Door family; no crafting recipe yet |
| `facility_door_double` | `DoorRight`, `DoorLeft` | 2x2 double swing Facility Door: two mirrored painted leaves with vision panels near the centre meeting edge, dark rubber meeting seals, matching smooth-noise kick plates and the same stainless frame around the full opening; the Screwdriver cycles eight finishes — default off-white plus the seven Roller Curtin leaf colours (grey-blue, red, yellow, blue, green, black and orange); glass with side-column tile and thin equal-thickness top/bottom rim strips; standard double office-door footprint/collision, hand opens swing away from the player's side, 30-tick outward swings around the outer hinges and `door_latch` cues; 3 groups / 193 visible faces / 386 triangles with the same eight shared atlases; normal/locked/security forms appended after the single door; no crafting recipe yet |
| `facility_door_double_3x3` | `DoorRight`, `DoorLeft` | 3x3 double swing Facility Door: the 2x2 double layout scaled 1.5x to a three-wide, three-high footprint with matching scaled frame, leaves, vision panels, smooth-noise kick plates, collision, pivots and 30-tick swings, plus one extra back clearance cell for the away-from-player hand swing; the Screwdriver cycles eight finishes — default off-white plus the seven Roller Curtin leaf colours (grey-blue, red, yellow, blue, green, black and orange); glass with side-column tile and thin equal-thickness top/bottom rim strips; 3 groups / 193 visible faces / 386 triangles with the same eight shared atlases; normal/locked/security forms appended after the 2x2 double; no crafting recipe yet |
| `shroud_gateway` | `Frame`, `Hazard`, `Steel`, `SteelDark`, `Glass`, `InjectorLeftBody/Panel/Core/Cap`, `InjectorRightBody/Panel/Core/Cap`, `EnergyRight/Left0…23`, `Field` | 3x3 Shroud Tech artificial gateway with a clear 1x2 centre; normal, locked and security forms; right-click runs the ring energy fill, injector seat, top-down doorway field and the beep/charge/bass-drop/portal/hum audio sequence; stepping into the fully open portal sends the player to their Stasis plot with the Void Door fade, and the white Void Exit Door returns them outside the gateway; ring energy is segmented model geometry behind the glass and the portal is an opaque black plane with a pure white outline |
| `hidden_door` | `Door`, `DoorHinges`, `DoorFrontTop`, `DoorFrontBottom` | 1x2x1 hinged door with a thin 1-block-deep brown frame, dark-grey subtle-noise front faces and flush door leaf, and silver rear hinges; normal, locked and security forms; leaf, hinges and front overlay swing 90 degrees inward around the left-side hinge axis; sneak + right-clicking the closed front face with a block item camouflages the clicked top/bottom half with that block's texture (saved in NBT and synced); frame front strips stay static and the moving leaf front rotates with the leaf; no crafting recipe yet |
| `barred_gate` | `Leaf`, `Keyhole` | 1x2x1 swinging barred gate with a thin near-black leaf: 1 px perimeter frame, 4x4 lattice of intersecting bars, solid right-side plate with four bolts and a small recessed keyhole, and two left-side hinge barrels; normal, locked and security forms registered after the Hidden Door so existing numeric IDs stay put; the whole leaf swings 90 degrees inward around the left hinge axis with its dedicated `door_barred_gate` open/close cue; the recessed keyhole uses its own solid near-black texture via `partTexture`; no crafting recipe yet |
| `chain_link_fence_gate` | `Leaf` | 1x2x1 swinging chain-link gate with a round tubular silver steel frame, round middle crossbar, flat inner tension bars, fine woven diamond chain-link lattice with knuckle loops, and two left-side hinge barrels; normal, locked and security forms registered after the barred fence blocks so existing numeric IDs stay put; the whole leaf spins 90 degrees inward on its panel-plane hinge axis with the same 30-tick animation as the Barred Gate and the dedicated short `door_chain_link_gate` rattle cue on open/close; no crafting recipe yet |
| `chain_link_fence_gate_3x1` | `Leaf` | 3x1x1 (3 blocks tall, 1 wide, 1 deep) swinging chain-link gate for the big fence sets: the same round tubular silver steel frame, flat inner tension bars, fine woven diamond lattice with knuckle loops and left-side hinge barrels as the 1x2 gate, extended to three blocks tall with upper and lower round middle crossbars and three hinge barrels; normal, locked and security forms appended after every earlier block and item so existing numeric IDs stay put; the whole leaf spins 90 degrees inward on the same panel-plane hinge axis with the same 30-tick animation and the dedicated short `door_chain_link_gate` rattle cue; no crafting recipe yet |
| `vent` | `Vent_Frame`, `Vent_Grille` | 1x1x1 grey surface vent hatch with a dark matte coated-metal housing frame, static hinge/latch hardware and flat-grey uniform-textured hinged seven-louver grille; placeable on walls, floors and ceilings (click a wall face, a block's top face or its underside; wall facing follows the clicked face, floor/ceiling facing follows the placing player); normal, locked and security forms appended after every existing block and item; grille swings 90 degrees outward around its hinge pivot in the mounted plane without leaving its cell, and collision, selection and the placement guard follow the mount; opening and closing play the appended `door_vent` cue, a 0.9 s non-motor lever/unlock startup clip derived from the Water Door sound before its panel moves; existing wall Vents load as wall mounts; tooltip `Pretty sus`; no crafting recipe yet |

**Ported from HBM:** `vault_door`, `sliding_blast_door`, `qe_sliding_door`, `qe_sliding_panel`,
`fire_door`, `secure_access_door`, `sliding_seal_door`, `round_airlock_door`, `silo_hatch`,
`silo_hatch_large`, `cargo_door`, `large_vehicle_door`, `qe_containment`, `blast_door`, `water_door`
and `transition_seal`. Their OBJ models, model textures, door movement sounds, geometry, animation
dimensions, timings, clipping and behaviour are HBM-derived. The shared door movement sounds are
used by every door, including the original doors; `door_latch.ogg` is project-supplied.

**Original to NTM Doors:** `test_door`, `blast_shutter`, `office_door_1/2/3` and their double and
3x3 variants, `porthole_window_door`, `porthole_window_door_double`,
`porthole_window_door_double_3x3`, `hangar_door`, `roller_curtin` (the Roller Curtin tile door),
`security_door`, `security_door_double`, `security_door_double_3x3` (the Security Door family:
original models and generated noise tiles; their decoded Black Mesa door-face textures and the
six seam-cleaned double/mirror/plain derivations are listed under third-party exceptions below),
`facility_door`, `facility_door_double`, `facility_door_double_3x3` (the Facility Door family:
original swing-door models, eight 64x32 tile atlases and template; no third-party assets),
`shroud_gateway`, `circular_vault_door`
(the Bank Vault Door), `hidden_door`
(the Hidden Door), `barred_gate` (the Barred Gate), `chain_link_fence_gate` (the Chain Link Fence
Gate), `chain_link_fence_gate_3x1` (the 3 by 1 Chain Link Fence Gate) and `vent` (the Vent). Apart
from the Security Door's decoded Black Mesa face textures, their models and textures are original
recreations. The keycard, scanner, keypad,
safe, monitor, motion-sensor, Emancipation Grill and Security Shroud systems are also original NTM
Doors work.

**Barred fence pieces (not doors):** `barred_fence`, `barred_fence_inner_corner` and
`barred_fence_outer_corner` are static 1x2 blocks, each drawn from a single `Fence` OBJ group by the
fence renderer. Their runtime models are `models/doors/barred_fence.obj`,
`barred_fence_inner_corner.obj` and `barred_fence_outer_corner.obj`, and all three share
`textures/models/doors/barred_gate.png`. `barred_fence` is the straight 16x32 px centre panel;
`barred_fence_inner_corner` bends at the block centre; `barred_fence_outer_corner` wraps the
outside of a block corner. Both corners join adjacent straight panels at their face centres, and all
three rotate four ways horizontally. Their blocks and items register after every existing block and
item, preserving saved numeric IDs; no crafting recipes yet.

**Chain-link fence gate:** `chain_link_fence_gate` uses one `Leaf` OBJ group (runtime model
`models/doors/chain_link_fence_gate.obj`, runtime texture `textures/models/doors/chain_link_fence_gate.png`).
Its Blockbench source (`chain_link_gate.bbmodel`), workshop export, dark silver 16x16 noise map and
converter are in `source-art/chain-link-fence-gate/`. Its open/close cue is the shared short
`door_chain_link_gate` cue built from `source-art/chain-link-gate-audio/` (a trim of the Portal 2
public sound library recording `ol12chainlinkopen.wav`). Its normal, locked and
security forms register after the barred fence blocks, keeping every earlier numeric ID; no
crafting recipe yet.

**3 by 1 chain-link fence gate:** `chain_link_fence_gate_3x1` is the three-block-tall version of
the gate for the big fence sets, using one `Leaf` OBJ group (runtime model
`models/doors/chain_link_fence_gate_3x1.obj`, shared texture `textures/models/doors/chain_link_fence_gate.png`).
It extends the round tubular frame, flat inner tension bars, diamond lattice with knuckle loops and
left-side hinge barrels to 48 px tall, with two round middle crossbars at the one-third and
two-thirds heights and three hinge barrels. The whole leaf still swings 90 degrees inward around
the same panel-plane hinge axis with the same 30-tick timing and the same short `door_chain_link_gate`
rattle cue as the 1x2 gate. Its workshop source, export, converter and README are in
`source-art/chain-link-fence-gate-3x1/`; the shared cue is built from
`source-art/chain-link-gate-audio/`. Its normal, locked and security forms register after every
earlier block and item, keeping every previously saved numeric ID; no crafting recipe yet.

**Linked double gates:** both gate declarations opt into `.linkAdjacent()` and
`.mirrorLinkedHinges()`. Contiguous same-facing gates of the same block (normal, locked and security
forms never mix) form one linked row along the width axis, so a hand click, redstone or system
request moves the whole row. `TileEntityDoorGeneric.isMirroredLeaf()` orders the row along the
model +X width axis and pairs leaves from the negative end: the first leaf of each pair is the
mirrored right-hand leaf, hinged on its negative-X edge, and the second keeps the normal positive-X
hinge, so pairs meet and swing inward in the middle; an odd leftover at the positive end keeps its
normal hinge. Mirrored leaves draw through the same `Leaf` model reflected across the model YZ
plane before their animation (`RenderDoor.drawParts`), and collision, selection and the placement
guard mirror through `DoorDecl.getBoxes` / `DoorGeometry.transform` so boxes follow the reflected
swing.

**Chain-link fence pieces (not doors):** `chain_link_fence`, `chain_link_fence_inner_corner` and
`chain_link_fence_outer_corner` are static 1x2 blocks drawn from single `Fence` OBJ groups by the
chain-link fence renderer. Their runtime models are `models/doors/chain_link_fence.obj`,
`chain_link_fence_inner_corner.obj` and `chain_link_fence_outer_corner.obj`; all three share the
gate's `textures/models/doors/chain_link_fence_gate.png` dark silver texture. `chain_link_fence`
is the straight round-tube panel without the middle bar/hinges, `chain_link_fence_inner_corner`
bends at the block centre, and `chain_link_fence_outer_corner` wraps the outside of a block corner.
`chain_link_fence_1_by_2_left_beam` and `chain_link_fence_1_by_2_right_beam` are straight 1x2
panels with a round 1 px diagonal beam across the face (Left Beam: top-left to bottom-right;
Right Beam: bottom-left to top-right; runtime models `chain_link_fence_1_by_2_left_beam.obj` and
`chain_link_fence_1_by_2_right_beam.obj`).

The wide 1 by 2 pieces `chain_link_fence_wide`, `chain_link_fence_wide_left_beam` and
`chain_link_fence_wide_right_beam` are static panels two blocks across and one block tall, one
block deep, with runtime models `models/doors/chain_link_fence_wide.obj`,
`chain_link_fence_wide_left_beam.obj` and `chain_link_fence_wide_right_beam.obj`. Each is drawn
from the left cell's `TileEntityChainLinkFence` as a single `Fence` group centred between the two
cells (the renderer offsets the model half a block toward the right-hand partner). The straight
panel has the same dark silver frame, tension bars and lattice as Chain Link Fence; `_left_beam`
and `_right_beam` add the round 1 px diagonal beam (Left Beam: top-left to bottom-right; Right
Beam: bottom-left to top-right). These wide chain-link fence blocks and their items register after the older chain-link sets, preserving all saved numeric IDs, and have no crafting recipes yet.

The 1 by 2 corner pieces `chain_link_fence_wide_inner_corner` and
`chain_link_fence_wide_outer_corner` are single-cell, one-block-tall corners with runtime models
`models/doors/chain_link_fence_wide_inner_corner.obj` and
`chain_link_fence_wide_outer_corner.obj`. The inner corner bends at the block centre; the outer
corner wraps the NORTH-WEST block corner around a round corner post. Both join the 1-tall wide
panels at the WEST and NORTH face centres in their default NORTH facing, rotate with the four
horizontal facing values, and are drawn centred on their own cell from `TileEntityChainLinkFence`
as a single `Fence` group.

The 2 by 2 pieces `chain_link_fence_2x2`, `chain_link_fence_2x2_left_beam` and
`chain_link_fence_2x2_right_beam` are static panels two blocks across and two blocks tall, one
block deep, with runtime models `models/doors/chain_link_fence_2x2.obj`,
`chain_link_fence_2x2_left_beam.obj` and `chain_link_fence_2x2_right_beam.obj`. Each occupies
four cells and is drawn from the lower-left cell's `TileEntityChainLinkFence` as a single `Fence`
group centred between the two columns (the renderer offsets the model half a block toward the
right-hand partner). The straight panel uses the same dark silver frame, tension bars and lattice;
`_left_beam` and `_right_beam` add the round 1 px diagonal beam (Left Beam: top-left to
bottom-right; Right Beam: bottom-left to top-right). The 2 by 2 chain-link fence blocks and their
items register after the wide sets, preserving all saved numeric IDs, and have no crafting recipes
yet.

The 3 by 3 pieces `chain_link_fence_3x3`, `chain_link_fence_3x3_left_beam`,
`chain_link_fence_3x3_right_beam`, `chain_link_fence_3x3_inner_corner` and
`chain_link_fence_3x3_outer_corner` use runtime models of the same names under
`models/doors/`: the three panel forms span 3 blocks across and 3 blocks tall (1 block deep), and
the inner/outer corner forms occupy one cell and are 3 blocks tall. Each piece has one CORE cell
(lower-left for panels, bottom for corners) owning `TileEntityChainLinkFence`; the other cells are
DUMMY cells with `TileEntityChainLinkFencePart` remembering the core. The blockstate stores only
`facing` and `part` (`core`/`dummy`), keeping all states in the four metadata bits. The renderer
draws the full OBJ from the core, offset one block toward the middle/right columns for 3x3 panels
and centred on the core cell for corners.

The 3 by 1 pieces `chain_link_fence_3x1`, `chain_link_fence_3x1_left_beam` and
`chain_link_fence_3x1_right_beam` use runtime models `models/doors/chain_link_fence_3x1.obj`,
`chain_link_fence_3x1_left_beam.obj` and `chain_link_fence_3x1_right_beam.obj`. They reuse the
`BlockChainLinkFence3x3` / `ItemChainLinkFence3x3` column shape: one block wide, three blocks tall,
1 block deep, placed as a three-cell CORE/DUMMY column from the bottom core cell and drawn centred
on that cell. The straight panel has the same dark silver frame, tension bars and lattice; the
`_left_beam` and `_right_beam` forms add the round 1 px diagonal beam (Left Beam: top-left to
bottom-right; Right Beam: bottom-left to top-right). The 3 by 1 blocks follow the 3 by 1 gate in
registration order and have no crafting recipes yet.

The T junctions and four-way junctions reuse the three single-cell fence families:
`chain_link_fence_wide_t_junction` and `chain_link_fence_wide_four_way_junction` are extra
`BlockChainLinkFenceWideCorner` kinds one block tall; `chain_link_fence_t_junction` and
`chain_link_fence_four_way_junction` are extra `BlockChainLinkFence` kinds placed as a lower/upper
column like the other 1x2 pieces; and `chain_link_fence_3x3_t_junction` and
`chain_link_fence_3x3_four_way_junction` are extra `BlockChainLinkFence3x3` kinds with
`Shape.JUNCTION`, using three stacked CORE/DUMMY cells. Each runtime model has the same name as its
registry ID under `models/doors/` and is a single `Fence` group drawn centred on the cell. For
default NORTH facing the T joins the WEST, EAST and NORTH face centres (stem toward the facing) and
the four-way junction joins all four face centres. All twenty-seven chain-link fence blocks and
their items register after every older block and item, preserving all saved numeric IDs (including
the gates), and have no crafting recipes yet. Their preview source, workshop OBJ exports, texture,
converter and verification scripts are in `source-art/chain-link-fence/`.

Skin variants recolour only the red warning paint on the secure access door; all other pixels are
unchanged. Its base colours are green `#2b401a`, blue `#162138` and yellow `#4a3f1a` (dark muted
industrial yellow). The plain sliding-seal skins carry no letters, numbers, trefoil or hazard
stripes.

`sounds.json` and `lang/en_us.lang` are included.

## Tuning to match the real models
Everything per door lives in one entry of `door/DoorDecls.java`: footprint, collision boxes,
open/close time, hardness, animated group names and motion; security variants always use their
fixed three-hour hardness. Use `.modelOffset(x,y,z)` if a model's origin is
not at the core cell's bottom centre, `.modelYaw(...)` for models authored in another direction, and
`.modelPath(...)` to point at different file names. Clipping is configured with `.clipX(...)`, `.clipY(...)`
and `.clipZ(...)` where the original HBM renderer used a clip plane. Moving parts use
`.movingGroup("Group")` (the box is read from the OBJ group bounds) or `.movingBox("Group", box(...))`
for explicit model-space bounds; `.collisionSplits(n)` tightens rotating parts by slicing their AABB.

## Not included

HBM/NTM configs and other NTM items are not included. NTM Doors generates its own
`config/NTM Doors/ntmdoors.cfg` (with the Security Shroud in the `ntmdoors` section).
JEI/HEI is optional: without it the Grill console
still opens, but filter patterns can only be cleared, not set, because setting them uses JEI/HEI
dragging. See [Crafting](#crafting) for which items are recipe-free or creative-only.

## Concrete and HL Blocks

The mod includes the NTM CE concrete building set and the included HL Blocks. The concrete set is
derived from NTM CE under GPL-3.0. Builder's Choice is the HBM/NTM `concrete_colored_ext` family, not
a separate mod; Neorussia ported it. The HL Blocks assets are used under LGPL-3.0. Both sets are
listed in the Closedsecurity creative tab; the HL Blocks are creative-only, and the sections below cover
the block layout, behaviour, UHPC and the slab model note. Concrete has its own recipes; most
non-door mod items also have recipes in `ModRecipes`, while the screwdriver recipe is registered in
`ModContent`.

### Block layout

Cubes are one block id per family; metadata selects the texture. Stairs stay one block id per
texture because `BlockStairs` already uses its metadata bits for facing and half. Slabs use one
block id per family with the `variant` and `half` properties, plus a technical `_double_slab`
block for the double form.

| Family | Block id | Variants |
|---|---|---|
| Plain concrete | `ntmdoors:concrete` | 0 tile, 1 smooth |
| Dyed concrete | `ntmdoors:concrete_colored` | 16 dyes |
| Builder's Choice | `ntmdoors:concrete_colored_ext` | 13 variants: machine, machine stripe, indigo, purple, pink, sand, bronze, and six hazard colours (plain, red, green, blue, white, purple) |
| Concrete bricks | `ntmdoors:concrete_bricks` | brick, mossy, cracked, broken |
| Special cubes | `ntmdoors:concrete_pillar`, `ntmdoors:concrete_rebar`, `ntmdoors:concrete_asbestos` | 1 each |
| Über Concrete | `ntmdoors:concrete_super` | 16 decay stages |
| Moldy Debris | `ntmdoors:concrete_super_broken` | 1 |
| Stairs | 36 ids such as `concrete_stairs`, `concrete_smooth_stairs`, `concrete_colored_stairs_white`, `concrete_colored_ext_stairs_hazard`, `brick_concrete_stairs` | one id per texture |
| Slabs | `concrete_slabs` (2), `concrete_colored_slabs` (8), `concrete_colored_slabs_2` (8), `concrete_colored_ext_slabs` (6 hazard), `concrete_bricks_slabs` (4), `concrete_asbestos_slab` (1) | `variant` + `half`; each has a `_double_slab` technical block |
| HL simple blocks | `ntmdoors:hlblocks_ca1x_con2`, `hlblocks_drkmtlt_flr01`, `hlblocks_crate09` | 1 each |
| HL metadata groups | `hlblocks_freezer` (2), `hlblocks_fifties` (3), `hlblocks_crete` (3), `hlblocks_duct` (1), `hlblocks_lab` (3), `hlblocks_tunnel` (4), `hlblocks_generic` (3) | metadata |

That is 61 placeable block ids, plus the 6 technical double slabs, covering 142 texture/metadata
variants. Creative and HEI list 127 of them; Über Concrete stages 1-15 are deliberately hidden and
remain reachable by metadata.

### In-game behaviour

- **Creative tabs.** The concrete and HL families are listed in the `Closedsecurity` creative tab.
- **Shift-scroll cycling.** Hold a concrete or HL stack and scroll with the cycle modifier
  (left shift by default, rebindable under Controls → HL Blocks). It cycles every texture in the
  family in both hands, and the server applies the change.
- **Chisel.** Chisel is a required dependency. The families are registered as flat carving groups:
  `concrete`, `concrete_stairs`, `concrete_slabs`, `concrete_colored`,
  `concrete_colored_stairs`, `concrete_colored_slabs`, `concrete_bricks`,
  `concrete_bricks_stairs` and `concrete_bricks_slabs`. Pillar, rebar, asbestos and Über Concrete
  are not registered. Chisel groups are flat, so the shared `concrete_` prefix is the only
  hierarchy the mod can expose.
- **Ore dictionary.** Every concrete cube, stair and single slab is registered under `concrete`;
  full cubes are also under `blockConcrete`. Every included HL block is under `blockhl`. Über
  Concrete, Moldy Debris and the technical double slabs are excluded. No Groovy script is
  involved.
- **Recipes.** Blocks make slabs and stairs, never the reverse. Smooth, asbestos and rebar concrete
  use half-scale crafting-table recipes: clay stands in for cement powder, string for asbestos and
  iron bars for rebar. Über Concrete and Moldy Debris have no CE recipe and stay creative-only.
  The recipes follow NTM CE's tile, pillar, bricks, dyed and Builder's Choice layouts.
- **Blast resistance.** Every ordinary concrete block, stair and slab (plain, dyed, Builder's
  Choice, bricks, pillar, rebar, asbestos, Über Concrete and Moldy Debris) uses vanilla concrete's
  explosion resistance, so TNT and other normal explosions break it. Only the hard Ultra High
  Performance Concrete set resists explosions; UHPC Panels stay soft.
- **Über Concrete.** It decays through sixteen stages on random ticks; the last stage crumbles into
  Moldy Debris that falls like sand or gravel.
- **Hazard variants.** The hazard cubes, stairs and the six hazard slabs are part of the same
  families and stay in the Chisel groups.
- **World migration.** The grouped metadata ids are new in 1.0.46. If you used a pre-release fork
  build with per-variant concrete ids, those old ids are not migrated; new worlds get the grouped
  ids.

### Ultra High Performance Concrete

The UHPC family shares six 16x16 textures: the original plus five black overlays at 10-50%
opacity. Both blocks are creative-only (no recipes) and are not registered in a Chisel group.

| Block id | Variants | Behaviour |
|---|---|---|
| `ntmdoors:ultra_high_performance_concrete` | 6 (original, light gray, gray, dark gray, charcoal, black) | Three-hour mining time by default; only ICBM nuclear, antimatter and red matter blasts damage it |
| `ntmdoors:ultra_high_performance_concrete_panel` | 6 (same textures) | Vanilla-concrete hardness (1.8) by default; breaks and blasts apart normally |

Both sets register under the `concrete` and `blockConcrete` ore dictionary entries. The hard set
carries the `GBU-57 not included` tooltip; the soft panels do not. The hard set reports iron as its
material so ICBM's exothermic/endothermic terrain beams skip it; add it to ICBM's flying-block ban
list to stop the beam's flying-block phase as well. Developers can tune mining time, hardness,
explosion resistance, breach resistance, harvest level and panel hardness/resistance in the
`ntmdoors-uhpc` section of `config/NTM Doors/ntmdoors.cfg`; see
[UHPC configuration](docs/uhpc-config.md).

### Slab model note

Forge builds the blockstate lookup key from a sorted property map, so a slab key must be written
`half=bottom,variant=1`. The generated blockstates originally used `variant=1,half=bottom`, which
made every single slab fall back to the missing model even though the model files were present. The
committed blockstates use the sorted order.

## Compatibility

- Existing worlds load normally. New blocks, items, tile entities and network messages are
  appended, and new NBT fields default safely when absent.
- Clients and servers must run the same NTM Doors version for Grill console and device packet
  changes.

## Building from source

Needs JDK 8 (ForgeGradle 2.3 and Gradle 4.x do not run on newer JDKs). The Gradle wrapper is
included, so:

```bash
export JAVA_HOME=/path/to/jdk8
./gradlew setupDecompWorkspace              # one-time: downloads + decompiles Minecraft
./gradlew build -PnoVersionBump             # jar in build/libs
./gradlew runClient
```

The jar version lives in `gradle.properties` (`mod_version`). Every successful `build` writes its
jar with that version and then bumps the patch number, so the next jar is never the same version.
Pass `-PnoVersionBump` to rebuild the current version without advancing it. Use
`-PnoVersionBump` when rebuilding the official CurseForge `1.0.101` jar; higher numbers produced by
development builds are internal iterations and must not be published as official CurseForge jars.
The build strips insignificant whitespace from packaged model and blockstate JSON; the source files
stay formatted for editing.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for the contribution workflow and [docs/standards/](docs/standards/)
for repository layout, Java style, documentation, assets and release rules. Run
`./gradlew build -PnoVersionBump` before opening a pull request and include the regression checks
relevant to the changed area.

## License and credits

Copyright (C) 2026 Kyron04 and the NTM Doors contributors.

NTM Doors is licensed under the **GNU General Public License, version 3 only (GPL-3.0-only)**. See
[LICENSE](LICENSE) for the full text, [NOTICE](NOTICE) for the legal attribution, and
[CREDITS.md](CREDITS.md) for the readable credit roll and the ported/original breakdown. The
[licensing audit](docs/licensing.md) records the license matrix and the remaining third-party asset
exceptions.

Project credits:
- **Kyron04** — lead developer and project owner
- **Neorussia** — HL Blocks project, Builder's Choice Concrete Deco Block port and HL1 Blacks
- **Yordi111** — initial port of NTM Doors

**HBM's Nuclear Tech Mod** by HBM (Bobcat) and contributors is the source of the ported door
systems, door assets, door movement sounds, transition seal, screwdriver texture-swapping behaviour
and the HBM-style door item renderer. HBM's `LICENSE` is GPL-3.0. **HBM's Nuclear Tech Mod Community
Edition (NTM CE)** by Warfactory-Official and contributors is the source of the concrete building
set; its `LICENSE` is also GPL-3.0. Builder's Choice is part of the HBM/NTM concrete family, not a
separate mod. The HL Blocks assets and original block definitions come from Neorussia's HL Blocks
project and are used under LGPL-3.0.

The Test Door, Blast Shutter, Office Doors, Porthole Window Doors, Hangar Door, Roller Curtin,
Security Door (single, double and double 3 by 3), Bank Vault Door,
Shroud Tech Artificial Gateway, Hidden
Door, Barred Gate, Chain Link Fence Gate, Barred Fence set, Chain Link Fence set, Razor Wire,
Safety Signs, keycards, scanners, keypads and keypad
model, safes, monitors, motion sensors, Emancipation Grill and Security Shroud are original NTM
Doors work. The Security Door family's models and four generated 16x16 noise tiles are original;
its two door-face textures are decoded from Black Mesa (`metal/metal_security_doorb.vtf` and
`metal_security_doorb_open.vtf`) and the six seam-cleaned double/mirror/plain face textures are
derived from them (Crowbar Collective / Valve Corporation; third-party assets, not GPL-3.0). Razor Wire's
model and textures and the Safety Sign generator, flat face OBJ, face
textures, body glyph atlas/metrics and icons are original procedural assets; Industrial Renewal,
the ISO/ANSI safety colour standards and the supplied CAUTION, WARNING, DANGER, NOTICE and
EMERGENCY references were visual and palette references only. Safety sign header words, body glyphs
and preview captions are rasterized from Open Sans Bold and ExtraBold (Copyright 2020 The Open
Sans Project Authors, SIL OFL 1.1); the font files and license are kept in `source-art/signage/fonts/`
and are not packaged in the jar. The
shared chain-link gate cue (`sounds/doors/door_chain_link_gate.ogg`) is a trim of
`sound/ambient/levels/outland/ol12chainlinkopen.wav` from the Portal 2 public sound library
(`sourcesounds/portal2`, Valve Corporation; third-party asset, not GPL-3.0).
See [CREDITS.md](CREDITS.md) for the exact split.

Portal 2, Half-Life, Black Mesa and Aperture Science are properties of Valve Corporation and their
respective owners. HBM's Nuclear Tech Mod and NTM CE are properties of their respective authors.
NTM Doors is not affiliated with or endorsed by any of them.

## AI assistance

AI assistance was used for the new, non-ported doors, signage and other original assets and the
native security logic, plus release documentation and housekeeping. The HBM-ported doors, NTM CE
concrete set and HL Blocks/HL1 assets were not made with AI. See
[`AI_DISCLOSURE.md`](AI_DISCLOSURE.md) for the tool, the extent of use and the human review.
