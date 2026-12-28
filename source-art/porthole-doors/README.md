# Porthole Window Door sources

`build_porthole_doors.ps1` generates the runtime model and texture assets for the Porthole
Window Door family:

| Door | Runtime model | Texture | Footprint / forms |
|---|---|---|---|
| Porthole Window Door (`porthole_window_door`) | `models/doors/porthole_window_door.obj` | `textures/models/doors/porthole_window_door.png` | 1x2 single leaf hinged on the right jamb |
| Porthole Window Door (Double) (`porthole_window_door_double`) | `models/doors/porthole_window_door_double.obj` | same | 2x2 double door, two mirrored leaves |
| Porthole Window Door (Double 3 by 3) (`porthole_window_door_double_3x3`) | `models/doors/porthole_window_door_double_3x3.obj` | same | 3x3 double door, 1.5x office-door scale |

Every door has normal, locked and security forms appended after the safety signs so earlier
block and item numeric IDs keep their positions. They reuse the office-door helpers
(`officeDoorSingle`, `officeDoorDouble`, `officeDoorScaled`) for the frame collision, 30-tick
swing timing, movement footprint, latch sounds (`door_latch` on open start and close end) and
hinge pivots, and have no crafting recipes or colour skins.

## Source files

| File | Purpose |
|---|---|
| `build_porthole_doors.ps1` | Regenerates the three runtime OBJs and the 64x128 runtime/source texture |
| `porthole_window_door.png` | Source copy of the 64x128 atlas written by the generator |
| `kitchen_doors.bbmodel` | Blockbench 5 review conversion of the workshop kitchen-door template (`ntmdoors-preview/kitchen-doors-blockbench/`) |
| `preview.png` | Workshop renderer capture of the double doors |

Run from this folder:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build_porthole_doors.ps1
```

## Model construction

Model space matches the office doors: origin = bottom centre of the core cell, front faces
NORTH (-Z), +X right, +Y up, +Z behind the door.

- `Frame` is copied verbatim (vertices, UVs and faces) from `office_door_1.obj`,
  `office_door_1_double.obj` and `office_door_1_double_3x3.obj` so the doorway and UV islands
  line up with the office doors.
- Leaf groups are generated from the workshop kitchen-door template:
  - single: `Door`, pivot x = +0.395, x -0.395..0.4193 (hinge barrel), y 0.02..1.88, panel
    half-depth 0.035;
  - double: `DoorRight` pivot x = +0.90, `DoorLeft` pivot x = -0.90, leaf edges to x 0 with
    0.90 pivot spans, y 0.02..1.88;
  - 3x3: `DoorRight` pivot x = +1.35, `DoorLeft` pivot x = -1.35, y 0.03..2.82, panel
    half-depth 0.0525, rings scaled with the leaf.
- Each leaf carries a dark grey painted panel, two light grey steel kick plates (front and
  back), one circular porthole per leaf with a steel ring flange and raised inner lip on both
  faces, dark glass over a black backing disc, six hex bolts around each ring, and two simple
  outer-edge hinges (front/back plates and barrel at the pivot). No handles.
- The window layers are separated in Z: panel face at 1.0 px (scaled by the panel half-depth),
  backing ending at 1.10 px, glass 1.17..1.21 px, ring flange 0.95..1.75 px and lip
  1.75..1.91 px, mirrored on the back, so no faces are coplanar (no z-fighting).

## Texture atlas

`porthole_window_door.png` is 64x128. The Frame UV regions are the old 32x64
`office_door_1.png` upscaled 2x (right column x 48..64, y 0..80 and bottom strip x 0..48,
y 120..128). The free area holds material swatches generated with the same colours and noise
seeds as the previewer template:

| Swatch | Pixel tile | Colour / seed |
|---|---|---|
| `KitchenPanel` | `kitchen_panel` 32x32 at (0, 0) | RGB 68/74/77, +/-1 noise, seed `0x51a7` |
| `KitchenKickPlate` | 16x16 at (32, 0) | RGB 180/185/188, +/-2 noise, seed `0x9c31` |
| `KitchenWindowRing` | 16x16 at (32, 16) | RGB 200/205/208, +/-1 noise, seed `0x77c1` |
| `KitchenWindowLip` | 16x16 at (0, 32) | RGB 137/146/152 |
| `KitchenWindowBolt` | 16x16 at (16, 32) | RGB 85/92/97 |
| `KitchenHingeSteel` | 16x16 at (32, 32) | RGB 146/154/160 |
| `KitchenWindowBacking` | 16x16 at (0, 48) | RGB 6/9/11 |
| `KitchenWindowGlass` | 16x16 at (16, 48) | RGB 28/38/44 (opaque composite matching the preview glass over its backing) |

The runtime door renderer uses cutout alpha with depth writes, so the glass tile is kept
opaque dark blue-grey rather than translucent.
