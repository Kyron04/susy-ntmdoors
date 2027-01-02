# Facility Door sources

`build_facility_door.ps1` generates the runtime model and texture assets for the Facility Door
family:

| Door | Runtime model | Texture | Footprint / forms |
|---|---|---|---|
| Facility Door (`facility_door`) | `models/doors/facility_door.obj` | `textures/models/doors/facility_door*.png` | 1x2 single leaf hinged on the right jamb |
| Facility Door (Double) (`facility_door_double`) | `models/doors/facility_door_double.obj` | same | 2x2 double door, two mirrored leaves with a centre meeting seal |
| Facility Door (Double 3 by 3) (`facility_door_double_3x3`) | `models/doors/facility_door_double_3x3.obj` | same | 3x3 double door, 1.5x office-door scale |

Every door has normal, locked and security forms appended after the Security Door family so every
earlier block and item numeric ID keeps its position. They reuse the standard office-door helpers
(`officeDoorSingle`, `officeDoorDouble`, `officeDoorScaled`) for footprint, frame collision,
30-tick swing timing, hinge pivots, clickable threshold selection and latch sounds (`door_latch`
on open start and close end). All three pass the six alternate atlases to those helpers'
texture-variant list, so the existing door skin code lets the Screwdriver (sneak + right click)
cycle eight finishes: the default warm off-white atlas plus seven alternates using the Roller
Curtin colours — grey-blue (`0x85949E`), red, yellow, blue, green, black and orange. Only the
painted leaf tile changes between finishes; the steel casing, kick plates, trim, rubber gasket
and glass are identical. They have no crafting recipes.

## Source files

| File | Purpose |
|---|---|
| `build_facility_door.ps1` | Regenerates the three runtime OBJs and the eight 64x32 runtime/source atlases |
| `facility_door*.png` | Source copies of the eight atlases (`facility_door.png` default off-white, then `_grey_blue`, `_red`, `_yellow`, `_blue`, `_green`, `_black`, `_orange`) |
| `preview_model.js` | Snapshot of the workshop template (`ntmdoors-preview/model.js`, `NTM.facilityDoor`); it shows the default off-white finish |
| `preview.png` | Workshop renderer capture of the finished single-leaf template |

Run from this folder:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build_facility_door.ps1
```

## Model construction

Model space matches the office doors: origin = bottom centre of the core cell, front faces NORTH
(-Z), +X right, +Y up, +Z behind the door. Leaf pivots and envelopes match the office helpers:

- single: `Door`, pivot x = +0.395, leaf x -0.395..+0.395, y 0.02..1.88, 0.79 wide;
- double: `DoorRight` pivot x = +0.90 and `DoorLeft` pivot x = -0.90, leaf x 0..+0.90 and
  -0.90..0, y 0.02..1.88;
- 3x3: `DoorRight` pivot x = +1.35 and `DoorLeft` pivot x = -1.35, leaf spans 1.35 and
  y 0.03..2.82 (the whole 2x2 double layout uniformly scaled 1.5x).

- `Frame` (39 quads / 78 triangles): brushed stainless casing jambs and head (0.075 casing width,
  0.085 head height, 0.085 half depth at 1x scale), a stepped satin inner lip proud 0.010 on both
  faces, and the dark rubber gasket lining the gap around the leaf. Flush-contact and hidden box
  faces are omitted.
- Leaves (67 quads / 134 triangles each): painted panel (default warm off-white) with a
  rectangular through-cut around the vision panel, painted outer rim, smooth-noise stainless kick
  plate on both faces (0.02 from the leaf bottom to 0.338 at 1x, with left/right/bottom returns),
  folded satin top lips, satin window trim on both faces with outer and inner step returns, dark
  rubber gasket ring inside the cut (front/back rings and inner returns), one clear glass quad and
  two thin top/bottom glass rim strips. Each strip is one-sixteenth of the glass pane width tall,
  the same world thickness as the opaque side columns, and samples the left opaque column of the
  glass tile (UV pinned to that texel). Only outward visible faces are built.
- Double leaves add a dark rubber meeting seal along the centre edge (10 extra quads per leaf):
  the latch rim is dark rubber and a 0.007-wide strip proud 0.004 on both faces runs the full
  leaf height, so the closed pair reads with a sealed dark seam.
- No handles, screws or fasteners are modelled, matching the reference doors.
- Triangle counts: single 212; double 2x2 and 3x3 double 386 each.

## Texture atlas

Each atlas is 64x32 with seven 16x16 tiles at fixed pixel rectangles (u right, v up in OBJ
space). The eight files (`facility_door.png`, `facility_door_grey_blue.png`, `_red`, `_yellow`,
`_blue`, `_green`, `_black`, `_orange`) are identical except for the painted leaf tile at
(0, 0). The generators use the same colours, seeds and noise formulas as the preview template:

| Tile | Pixel rect | Material / look |
|---|---|---|
| `HospDoorPaint` | (0, 0) | Painted steel leaf. Default atlas: warm off-white RGB 245/242/233 with subtle grain and faint vertical brush, seed `0x40a17e1`. Alternate atlases: Roller Curtin body saddle noise around the finish colour — `_grey_blue` 133/148/158 (`0x85949E`), `_red` 158/62/54, `_yellow` 217/166/43, `_blue` 63/110/150, `_green` 79/138/88, `_black` 51/56/61, `_orange` 210/118/42 — seed `0xC051`, +/-2; each alternate tile is pixel-identical to the matching `roller_curtin*_body.png` |
| `HospSteelFrame` | (16, 0) | Satined stainless, base 174, seed `0x57ee1 + 174` |
| `HospSteelLip` | (32, 0) | Brighter stainless, base 196, seed `0x57ee1 + 196` |
| `HospSteelKick` | (48, 0) | Smooth saddle-noise stainless, base 186/190/195, +/-3, seed `0x5ee1a11`; no row bands or overt lines |
| `HospSteelTrim` | (0, 16) | Satined steel for window trim and kick top lips, base 168, seed `0x57ee1 + 168` |
| `HospRubber` | (16, 16) | Dark rubber gasket, RGB 33/35/38, seed `0x2abbe12` |
| `HospGlass` | (32, 16) | Uniform clear cutout glass: transparent field (alpha 0) with opaque pale side columns only (RGB 182/208/222 at x = 0 and x = 15, all rows); the top and bottom rows are transparent because the model adds thin rim strips sampled from the side column |

The runtime door renderer uses binary cutout alpha with depth writes, so the glass tile keeps
the whole pane field (including its top and bottom rows) at alpha 0 and paints only the side
columns opaque; the two model rim strips sample the left column and are pane width / 16 tall, so
all four rims have the same world thickness. That lets the room show through the window, and
because the side columns and rim strips are mirrored left-to-right the mirrored `DoorLeft` leaf
renders an identical pane to `DoorRight`. The painted leaf front/back strips map their UVs
continuously across the whole leaf face (0..1 over the leaf width and height), so the panel reads
as one texture around the window cut; the other faces map each quad across its material tile.
The left `DoorLeft` leaf is a mirrored copy of the right leaf across x = 0.
