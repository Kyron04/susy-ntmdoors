# Armor Cage, Armor Cage (Wall Mount) and Armor Cage Ramp

Mod-side source and conversion for the multiblock blocks:

- **Black Mesa Approved Armor Cage** (`ntmdoors:black_mesa_approved_armor_cage`)
- **Black Mesa Approved Armor Cage (Wall Mount)** (`ntmdoors:black_mesa_approved_armor_cage_wall_mount`)
- **Armor Cage Ramp** (`ntmdoors:armor_cage_ramp`)

All three blocks are converted from the Blockbench armour cage project and workshop export in the
preview workspace (`ntmdoors-preview/model.js` and `ntmdoors-preview/armor-cage-blockbench/`).
The wall-mounted variant is generated from the same source as the full cage.

## Files

| File | Purpose |
|---|---|
| `armor_cage.bbmodel` | Blockbench 5 project copy of the 208-element armour cage (44 native cubes + 164 smooth meshes, 14 groups, 13 embedded 16x16 textures) from `ntmdoors-preview/armor-cage-blockbench/` |
| `armor_cage.obj` | Raw workshop OBJ export (208 objects, 16,026 triangles, `usemtl` per object; four side/extra ceiling lamps removed, the single centre lamp moved directly above the stand, the centre front stay removed and the two inner front glass panels merged into one wide 90-degree centre panel) |
| `hierarchy.json` | Scene-graph group hierarchy with the `ArmorCage_Ramp` subtree used to split cage and ramp |
| `build_armor_cage_objs.ps1` | Generates the runtime OBJ models and the 13 runtime textures into `src/main/resources`, keeping the three front glass panels in separate groups for the open/close animation, then runs the optimizer on the cage and ramp unless `-NoOptimize` is passed |
| `build_armor_cage_wall_obj.ps1` | Generates the wall-mounted cage runtime OBJ `armor_cage_wall_mount.obj` from the raw workshop export and the full runtime cage OBJ: clips geometry behind `z = +0.48`, clips the rear glass arc into fixed left/right side glass panels, drops the rear liner/back shell/rims, shifts `Rear_*` fittings forward and adds a flat green back plate with an inner dark-green liner face at `z = +0.46`/`+0.50` following the full cage silhouette, then runs the optimizer on the wall model unless `-NoOptimize` is passed |
| `ArmorCageOptimizer.java` | Software visibility-culling and coplanar-retriangulation tool for the three runtime OBJs: removes opaque triangles that are never the frontmost surface from 4,600+ exterior, close-up and chamber-interior camera views, then retriangulates flat coplanar regions with the same boundary vertices, UVs and normals. Glass groups are never removed or occluded. |
| `optimize_armor_cage_objs.ps1` | Compiles and runs `ArmorCageOptimizer.java` on the runtime cage, ramp and wall OBJs (`-Only cage,ramp,wall` selects targets); both build scripts call it automatically unless `-NoOptimize` is passed |
| `verify_armor_cage.ps1` | Optional disposable-server verification script (uses the test-only stress mod) |
| `verify_last.txt` | Last verification transcript (`ALL CHECKS PASSED`) |
| `audio/build_armor_cage_audio.ps1` | Builds the two 3.0 s armor cage sound cues from the existing Sliding Blast Door clips (`door_sliding_opening` slowed with ffmpeg `atempo` plus the matching `door_sliding_opened` / `door_sliding_shut` end cue), written to `assets/ntmdoors/sounds/doors/door_armor_cage_open.ogg` and `door_armor_cage_close.ogg` |

Runtime outputs (generated, shipped in the jar):

- `assets/ntmdoors/models/doors/armor_cage.obj` — cage only, 16,190 vertices / 12,402 triangles
  after optimization (raw conversion: 29,622 vertices / 14,238 triangles), grouped by material (`CageSteelDark`, `CagePlate`, `CageSteel`, `Hazard`, `CageStandBlack`,
  `CageDarkWood`, `CagePortOrange`, `CageGlass`, `CageLiner`, `CageGreen`, `CageLamp`,
  `CageBlack`, `CageLampAmber`) plus three separate front-panel groups
  (`Chamber_GlassPanel_LeftOuter`, `_Center` wide centre panel, `_RightOuter`) that share the
  glass tile
- `assets/ntmdoors/models/doors/armor_cage_wall_mount.obj` — wall-mounted semicircle cage only,
  15,240 vertices / 11,187 triangles after optimization (raw conversion: 18,306 vertices /
  14,234 triangles), bounds `x -1.4760..1.4760`, `y 0.0000..5.0000`,
  `z -1.2997..0.5000` (flat back flush with `z = +0.50`), with the same material groups plus a
  static `CageGlass` group (the clipped rear glass arc forming fixed left and right side glass
  panels), the same three separate front-panel groups (`Chamber_GlassPanel_LeftOuter`, `_Center`,
  `_RightOuter`) and the single `CageLamp` group, with the rear liner/back shell/rims removed
- `assets/ntmdoors/models/doors/armor_cage_ramp.obj` — ramp only, 1,632 vertices / 1,440 triangles after optimization (raw conversion: 2,856
  vertices / 1,788 triangles),
  3 material groups (`CageSteelDark`, `Hazard`, `CageSteel`)
- `assets/ntmdoors/textures/models/doors/armor_cage/armor_cage_*.png` — 13 generated 16x16 tiles
  (the same filenames, RGB bases, noise variance and seeds as `ntmdoors-preview/armor-cage-blockbench/obj_to_bbmodel.ps1`)

Run the converter from this folder (Windows PowerShell):

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File build_armor_cage_objs.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File build_armor_cage_wall_obj.ps1
```

Run the second script after the first: it reads the full runtime cage OBJ to compute the flat back
silhouette. The raw `armor_cage.obj` remains the unchanged workshop export used by both converters.
Both scripts run `optimize_armor_cage_objs.ps1` automatically at the end, which needs a JDK
(`JAVA_HOME` or `javac`/`java` on `PATH`); pass `-NoOptimize` to either build script to skip that
step. To optimize the three runtime OBJs without regenerating them, run:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File optimize_armor_cage_objs.ps1
```

## Optimization

`ArmorCageOptimizer.java` removes opaque triangles that are never the frontmost surface from any
sampled exterior orbit, close-up or chamber-interior camera (4,679 views per model at 512 and 768
pixel resolution), then retriangulates flat coplanar regions as simple polygons using the same
boundary vertices, UVs and normals. Glass groups are never removed and never hide opaque geometry.
The models stay at 100% of their original visual surface: a separate 720-view 512px paint check
(depth, group/material, interpolated UV and normal per pixel) found zero mismatched opaque pixels
for all three models, and the glass triangle sets are unchanged.

| Runtime OBJ | Before | After | Removed | Reduction |
|---|---:|---:|---:|---:|
| `armor_cage.obj` | 14,238 | 12,402 | 1,836 (1,699 hidden + 137 coplanar) | 12.9% |
| `armor_cage_wall_mount.obj` | 14,234 | 11,187 | 3,047 (1,631 hidden + 1,416 coplanar) | 21.4% |
| `armor_cage_ramp.obj` | 1,788 | 1,440 | 348 (300 hidden + 48 coplanar) | 19.5% |
| **Total** | **30,260** | **25,029** | **5,231** | **17.3%** |

## Conversion details

The raw export has the cage axis at `(0, 0, 0)`, the floor at `y = 0` and the front (ramp side)
toward `+Z`, with the preview `MODEL_SCALE 1.25` already baked in (1 OBJ unit = 1 block). Both
runtime models are **NORTH-authored** (front = `-Z`) for the mod's `Facings.yaw()` block rotation;
the preview's 180-degree turn around Y also maps the ramp's top (`+Z` side of the cage) to local
`-Z` front.

**Cage (3x3x5 cells):** CORE is the bottom-centre cell, so the model origin is the centre of the
core cell at floor height. Positions are rotated 180 degrees around Y (`x' = -x`, `z' = -z`) and
lifted by `0.004` (`y' = y + 0.004`) so the thin orange port marking under the base sits flush
with `y = 0` instead of dipping below it. The top tower is compressed vertically above the
ceiling-ring pivot in the preview (`TOP_PIVOT_Y = 2.58`, scale `0.932105`) so the raw export stops
at `y = 4.996` and the lifted runtime model stops at exactly `5.000`; the base, chamber and ramp
join are untouched. Bounds: `x -1.4760..1.4760`, `y 0.0003..5.0000`, `z -1.2997..1.2811` blocks,
inside the 3x3x5 footprint (`x/z -1.5..1.5`, `y 0..5`).

**Wall mount (3x5x2 cells):** CORE is the bottom-centre cell of the rear row (local `z` row `0`),
so the local footprint uses only `z` rows `-1` (front) and `0` (core/back): `x/z` spans
`-1.5..+1.5` left-right, `-1.5..+0.5` front-back, `y 0..5`. The converter starts from the same
coordinate mapping as the full cage (`x' = -x`, `y' = y + 0.004`, `z' = -z`) so the front geometry,
floor pad, dark wooden stand, front glass panels, ceiling lamp and CORE origin are identical and
an existing Armor Cage Ramp docks exactly as it does with the full cage. Geometry is clipped at
runtime `z = +0.48` (992 triangles are clipped and 1,600 fully dropped); all `z` rows behind
the clip are removed, including the static `Chamber_Liner`, `Chamber_BackShell` and
`Chamber_Rim_*` objects, and the `Rear_*` interior fittings are shifted forward by a common
`-0.096` so their maximum runtime `z` is `0.445`. The raw `Chamber_GlassBack` arc is clipped at
the same plane, so only its left and right side sections remain as fixed `CageGlass` geometry
(14 triangles, `x -1.0638..1.0638`, `y 1.1365..3.2290`, `z 0.0000..0.4800`): each side panel joins
the outer front panel at `z = 0` and runs back into the flat wall at `z = +0.46`/`+0.48`, closing
the formerly open chamber sides while the three front panels still animate and the side glass
stays fixed like the full cage's rear glass. The clipped opening is closed by a flat back
plate following the full cage's front silhouette (sampled in 240 height bands): `CageGreen`
outside at `z = +0.50` (flush with the rear footprint face) with side/step/top/bottom edges, and a
`CageLiner` inner face at `z = +0.46`, so the closed housing is a flat green steel back with a
dark-green inner liner wall and no rear lamps or ports. The three front panel groups keep their
names (`Chamber_GlassPanel_LeftOuter`, `Chamber_GlassPanel_Center`, `Chamber_GlassPanel_RightOuter`)
and the single `CageLamp` group so the renderer treats both cages identically.

**Ramp (1x2x2 cells):** CORE is the bottom-back cell nearest the cage; the second cell extends
toward the facing player. In preview coordinates the run is compressed around the unchanged top
docking lip (`minZ = 1.1688`, `maxZ = 3.5338`, `zScale = 0.985729`) so the foot ends exactly at
preview `z = 3.5` (front edge of the second cell); the top lip stays at `z = 1.1688`. The ramp is
then rotated 180 degrees around Y and centred on the core cell (`x' = -x`, `z' = 2.0 - zAligned`).
Resulting local bounds: `x -0.4533..0.4533`, `y 0..1.1813`, `z -1.5000..0.8313`. The structural
2-deep footprint is local `z -1.5..0.5`; the remaining `0.331` is the top docking lip overhanging
into the cell behind the core so placing the ramp directly in front of the cage still meets the
cage platform rim, matching the original joined model.

**UVs and grouping:** opaque faces are merged into `g <material>` groups so `ObjModel` draws one
display list per material texture; the three front glass panel objects keep their own groups
(`Chamber_GlassPanel_LeftOuter`, `Chamber_GlassPanel_Center`, `Chamber_GlassPanel_RightOuter`) so the renderer can translate and clip each panel independently. UVs are
regenerated per vertex with world-space planar projection along the dominant normal axis: 1
texture repeat per block for the noise tiles and 4 repeats per block for `Hazard` (hazard stripes
at the workshop 4-tiles-per-block pitch), matching the Blockbench conversion. `ObjModel` flips V
to Minecraft's texture orientation. The glass tile has alpha 128; the renderer multiplies it by
0.5 (about 0.25 effective opacity) and clips the dropping front panels at the top of the base
deck (`y = 1.136` core-local), so they retract into the base and are never visible below the
cage or through the base or ground.

**Textures (16x16 ARGB, seeded noise):**

| Material | File | Base colour | Variance / notes |
|---|---|---|---|
| `CageSteel` | `armor_cage_steel.png` | RGB 86/101/109 (`#56656d`) | ±3 |
| `CageSteelDark` | `armor_cage_steel_dark.png` | RGB 32/39/44 (`#20272c`) | ±3, edited dark grey |
| `CagePlate` | `armor_cage_plate.png` | RGB 123/138/147 (`#7b8a93`) | ±4, edited light grey |
| `CageGreen` | `armor_cage_green.png` | RGB 44/74/59 (`#2c4a3b`) | ±3 |
| `CageLiner` | `armor_cage_liner.png` | RGB 28/50/40 (`#1c3228`) | ±2 |
| `CageGlass` / `CageGlassPanel` | `armor_cage_glass.png` | RGB 169/220/203 (`#a9dccb`) | ±3, alpha 128 |
| `CageLamp` | `armor_cage_lamp.png` | RGB 255/243/210 (`#fff3d2`) | ±2 |
| `CageLampAmber` | `armor_cage_lamp_amber.png` | RGB 255/182/72 (`#ffb648`) | ±3 |
| `CagePortOrange` | `armor_cage_port_orange.png` | RGB 255/122/26 (`#ff7a1a`) | ±3 |
| `Hazard` | `armor_cage_hazard.png` | yellow 224/188/44, dark 20/20/20 | `(x + y) % 8 < 4` stripes, ±3 |
| `CageStandBlack` | `armor_cage_stand_black.png` | RGB 13/16/20 (`#0d1014`) | ±2 |
| `CageDarkWood` | `armor_cage_dark_wood.png` | RGB 42/32/24 (`#2a2018`) | ±3 |
| `CageBlack` | `armor_cage_black.png` | RGB 9/11/13 (`#090b0d`) | ±2 |

## Block behaviour summary

- Each block is one CORE + DUMMY multiblock placed by one item click, facing the placing player,
  and rotatable four ways horizontally. Breaking any cell removes every cell; only the broken cell
  drops one item. None has a recipe or GUI and the ramp stays independent with no access logic.
- Wall mount (`black_mesa_approved_armor_cage_wall_mount`, "Black Mesa Approved Armor Cage
  (Wall Mount)"): `BlockArmorCageWall extends BlockArmorCage`, overriding `maxLocalZ()` to `0` so
  the footprint is 3 wide x 5 high x 2 deep (local `z` rows `-1` and `0`; 30 cells, 29 DUMMY) with
  the CORE at the bottom-centre back row. Its item uses the shared `ItemArmorCage` placement and
  can be placed anywhere with no backing-wall requirement, so it also works as a freestanding
  flat-backed semicircle. The shared
  `TileEntityArmorCage` / `TileEntityArmorCagePart` and all access, lamp, stand, glass and breaker
  logic are reused unchanged (the Breaker prompt labels it "Armor Cage (Wall Mount)"). The wall
  runtime OBJ keeps the front geometry, stand, pad, front glass, lamp and core origin so an
  Armor Cage Ramp docks identically, keeps fixed left and right side glass panels joining the
  front panels to the flat back, and closes the back with a flat green plate at `z = +0.50`
  flush with the rear footprint face (inner `CageLiner` face at `z = +0.46`); there are no
  rear-facing lamps or ports. `RenderArmorCage` / `RenderArmorCageItem` select the wall model for
  the wall block and its item preview.
- Cage access control: locked by default; plain right-clicks are consumed and do nothing. The
  placing player is recorded as the cage owner. The cage opens/closes only through:
  1. a screwdriver-bound keypad (the same binding modes, closed-target check, 1-6 digit code,
     shared 9-target limit and code reset flow as doors; keypads placed beside the cage can
     auto-adopt its saved code);
  2. a screwdriver-bound keycard scanner (same binding flow, shared 9-target limit, assigned
     keys/private keys/biometric IDs, creative card and lockdown/lockout/disable checks as doors;
     a valid scan toggles the cage, and cages never auto-close after 10 s like doors do);
  3. a Redstone Gate linked with the Redstone Relay Key after the owner toggles the cage's Redstone
     function on with a sneak + right-click Redstone Monocle (owner-only toggle and gate link;
     gate output on opens the cage, output off closes it; disabling the function closes the cage
     and unlinks loaded gates). Motion Sensor sessions and direct redstone power are not accepted.
  Keypad and scanner bindings are mutually exclusive per cage until the keypad is reset/unbound; a
  cage counts toward the same 9-target limit as doors. The Breaker Relay Key can break the whole
  cage for its owner (or an ownerless cage), dropping one item and leaving the ramp. A Creative
  Keycard in either hand (including themed creative cards such as KYN's Keycard) overrides the
  cage lock on right-click and toggles the cage directly, bypassing bindings and scanner
  lockdown like it does for doors (net-wide shutdown/lockdown still refuse). New
  `TileEntityArmorCage` NBT fields default safely for old saves; `RedstoneBinding` adds a
  `redstoneCages` list while preserving existing keys.
- Interior light: a single recessed ceiling lamp (`Top_LampBezel_Center` + `Top_LampLens_Center`,
  the only `CageLamp` object) sits on the ceiling directly above the stand at design (0, 2.545,
  0.16), matching the preview's `SUIT_Z` pad centre. `BlockArmorCage.getLightValue` returns block
  light level 9 only for the centre dummy cell three cells above the core, so the cage is lit
  softly from above without glowing like a full block lamp; the lens is drawn fullbright with a
  soft warm tint (0.85/0.81/0.70) rather than pure white. Core-first placement and lamp-first
  removal keep server and client light updates clean with no ghost light.
- Interior armor stand: the dark wooden stand baked into the cage OBJ is functional when the cage
  is open. Right-clicking any cage cell with an armor piece in hand mounts or swaps it into the
  matching armor slot (taking one item from a stack, or none in creative); right-clicking with an
  empty hand takes the mounted piece nearest the clicked height; non-armor items are ignored.
  Closed cages refuse the interaction and sneaking keeps normal item/block gestures. The four
  mounted stacks (HEAD, CHEST, LEGS, FEET) are saved as `standArmor` on the core tile entity,
  synced through the tile entity update tag, rendered inside the chamber with the vanilla
  armor-stand armor layers on a render-only dummy stand at the pad foot position scaled to match
  the baked wooden stand, and dropped alongside the cage item when the cage is dismantled.
- Cage open/close: authorized toggles flip the `OPEN` blockstate bit across all cells of the cage
  (45 for the full cage, 30 for the wall mount). The three front glass panels (LeftOuter, the wide 90-degree Center panel that replaced the
  removed centre front stay, and RightOuter) move uniformly together into the base (no stagger)
  with a 3 s ease-in-out
  move sliding 2.1675 blocks down, and rise back uniformly on the next toggle. A GL clip plane at
  the top of the base deck (`y = 1.136` core-local) cuts the panels off as they enter the base, so
  the glass is never visible below the cage, through the base or through the ground. Each move
  plays one new 3.0 s sound event built by `audio/build_armor_cage_audio.ps1` from the existing
  Sliding Blast Door audio: `door_armor_cage_open` (slowed `door_sliding_opening` +
  `door_sliding_opened`) and `door_armor_cage_close` (slowed `door_sliding_opening` +
  `door_sliding_shut`). The two sound events are appended to `ModSounds.ALL` after every existing
  sound so older sound IDs keep their positions, and each cue lasts exactly as long as the
  animation with no looping. Closing is refused while a living entity stands inside the chamber.
- Cage cells: 45 (3x3x5), CORE at bottom-centre; the wall mount has 30 (3x5x2), CORE at
  bottom-centre back row. Both use the shared horizontal circular bands
  (base plinth/drum r 1.25, rim band r 1.28, platform r 1.23, deck ring r 1.17, glass chamber
  r 1.10, upper tower r 1.30) sliced per cell into axis-aligned strips (4 strips per quarter arc),
  so the round silhouette is solid while the footprint corners stay open; the wall mount looks up
  only its existing local `z` rows `-1` and `0`, so its closed collision ends flat at the rear
  footprint face (`z = +0.5`). When open, the chamber
  band keeps the rear half solid plus thin stay-rod posts on the front, leaving the dropped-glass
  entrance walkable. Selection outlines use the same per-cell slices.
- Ramp cells: 4 (1 wide x 2 high x 2 deep), CORE at bottom-back. Collision is a staircase of
  boxes across the two bottom cells (foot plate 0.06, raised foot lip 0.186, deck steps rising to
  0.936, top lip 1.032 / 1.105 / 1.141) and the short top lip overhang; the two upper cells are
  open air with no collision.
- Registration order: the ramp block/item is appended immediately before the cage block/item, and
  the wall mount block/item is appended last after the cage, so every earlier numeric ID keeps its
  position (ramp, full cage, wall mount). In the creative tab the full cage sits directly after the
  horizontal Emancipation Grill, the wall mount comes next, and the ramp is the last entry after
  all fences. Tile entities `armor_cage` (render anchor) and `armor_cage_part` (core link) are
  appended after `chain_link_fence_part` and are shared by both cage variants.

## Verification

`verify_armor_cage.ps1` starts a disposable flat dev server with the test-only stress mod
(`source-art/cognitive-dampener/stress-mod/`), runs `/verifyarmor` over RCON, and checks registry
and creative-tab order, language keys, placement of four rotated cage+ramp pairs through the real
item path, all cell states and tile-entity links, NBT and update-packet sync, ray-trace safety,
round cage collision and selection, locked-by-default and no plain right-click behavior, the wall
mount (placed in open air with no backing wall, 30 placed cells inside the 3x5x2 envelope,
flat-backed closed collision leaving the front clear when open, cells behind left untouched by
placement/break, block light level 9 with clean removal, Creative Keycard toggle and Breaker Relay
Key break/drop), the
screwdriver-bound keypad and keycard scanner flows (including scanner toggle without auto-close
and keypad/scanner exclusivity), owner-only Monocle Redstone toggle and Redstone Gate link
(powered open, unpowered close, disable closes and unlinks), occupied-close refusal and sliding
audio, the single interior lamp block light level 9 and clean light removal, the open-cage armor
stand mount/swap/remove/sync/drop behavior, the Breaker Relay Key ownership path, the ramp
staircase and top lip, rejected placement into occupied footprints, neighbour updates, and
whole-structure dismantling with single-item drops. Set `JAVA_HOME` to a JDK 8 installation
before running it. The last run passed all 19 checks (`verify_last.txt`).
