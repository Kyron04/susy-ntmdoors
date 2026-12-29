# Hangar Door sources

`build_hangar_door.ps1` generates the runtime model and seven per-group textures for the
Hangar Door (`ntmdoors:hangar_door` and its `_locked` / `_security` forms) from the approved
telescoping hangar template in the standalone preview workspace.

| Runtime asset | Path | Size / notes |
|---|---|---|
| Model | `models/doors/hangar_door.obj` | 27 groups, 1,476 triangles, 3,240 OBJ vertex entries |
| Frame texture | `textures/models/doors/hangar_frame.png` | 16x16, `#6E6359` steel noise |
| Frame trim texture | `textures/models/doors/hangar_frame_trim.png` | 16x16, darker warm grey noise |
| Leaf sheet texture | `textures/models/doors/hangar_leaf_sheet.png` | 64x64, ribbed light warm-grey sheet |
| Leaf frame texture | `textures/models/doors/hangar_leaf_frame.png` | 16x16, light warm-grey noise |
| Track texture | `textures/models/doors/hangar_track.png` | 16x16, dark grey noise |
| Roller / hanger texture | `textures/models/doors/hangar_roller.png` | 16x16, mid-grey metal noise |
| Axle / bolt texture | `textures/models/doors/hangar_bolt.png` | 16x16, dark axle metal noise |

The door uses normal, locked and security forms appended after the Porthole Window Doors (and
therefore after the safety signs) so every earlier block and item numeric ID keeps its position.
It has no crafting recipe, skins or dedicated audio yet. For now it reuses the shared
HBM-derived garage movement loop and stop cues (`door_garage_move`, `door_garage_stop`) and has no
extra hangar control logic beyond the standard door behaviour.

## Source files

| File | Purpose |
|---|---|
| `build_hangar_door.ps1` | Regenerates the runtime OBJ and the seven runtime/source textures |
| `textures/hangar_*.png` | Source copies of the seven generated textures |

Run from this folder:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build_hangar_door.ps1
```

Optional parameters `-RepoRoot`, `-ModelOut` and `-TextureDir` redirect the output locations.
The generated runtime assets are copied into `src/main/resources/assets/ntmdoors/`; this source
folder is not packaged in the jar.

## Model construction

Model space matches every other OBJ door: origin = bottom centre of the core cell, front faces
NORTH (-Z), +X right, +Y up, +Z behind the door. 1 block = 1 unit. The per-group model textures
are assigned in `DoorDecls.hangarDoor()` via `partTexture()`.

- **Portal frame (`Frame`, `FrameTrim`)**: 27 wide x 14 tall x 1 deep
  (x -13.5..13.5, y 0..14, z -0.5..0.5), a 1-block border around a 25 x 12 opening
  (x -12.5..12.5, y 1..13). Raised darker trim sits on the front face (`z -0.545..-0.5`) along
  the header and both jambs only; there is no bottom/ground trim. End stops on the top rails use
  the same trim texture.
- **Tracks (`Track`)**: fixed overhead rails at y 12.855..12.995 and floor guide strips at
  y 1.0..1.045 on three depth layers, with z centres -0.20 (outer), +0.06 (middle) and +0.32
  (centre).
- **Leaves**: six leaves, three per side, each `25/6` (4.166667) wide and 11.70 tall
  (y 1.05..12.75), 0.22 thick overall. Closed home centres are -2.5W, -1.5W, -0.5W, +0.5W, +1.5W
  and +2.5W for L_Outer, L_Mid, L_Center, R_Center, R_Mid and R_Outer. Outer leaves sit on the
  front layer (z -0.20), middle leaves on the middle layer (z +0.06) and centre leaves on the
  deepest layer (z +0.32).
- Each leaf is split into four groups:
  - `Leaf_<id>_Sheet`: two-quad ribbed sheet core (front and back faces only, 0..1 UVs,
    4 triangles). The old box's four side faces were hidden against the perimeter frame and were
    removed to cut triangle bloat.
  - `Leaf_<id>_Frame`: perimeter stiles and rails, one intermediate cross rail and the split
    centre mullion forming a 2x2 grid (7 boxes, 84 triangles).
  - `Leaf_<id>_Hardware`: two top hanger brackets and two 8-segment roller wheels (88 triangles).
  - `Leaf_<id>_Axles`: two 4-segment roller axle pins (32 triangles).
- Static groups total 228 triangles (Frame 48, FrameTrim 108, Track 72); each leaf contributes
  208 triangles, giving 1,476 triangles across all six leaves.

## Animation and collision

- Opening (120 ticks): the centre pair translates 2 leaf widths outward during open fraction
  0.0-0.5; the middle pair translates 1 leaf width outward during 0.5-1.0. Closing reverses the
  same timeline because the renderer evaluates the open fraction backwards. The outer pair never
  moves.
- At full open each side's middle and centre leaves are parked directly behind the stationary
  outer leaf at x -12.5..-8.333 (left) or 8.333..12.5 (right), so the 25 x 12 opening is clear and
  no leaf leaves the 27 x 14 frame envelope.
- All four sub-groups of each moving leaf receive the same horizontal `PartAnim.translate`
  step; `PartAnim.progress` uses the same smoothstep easing as the previewer.
- Collision and selection use six static boxes (four frame pieces plus the two stationary outer
  leaves) and four moving boxes following the `Leaf_L_Center_Sheet`, `Leaf_R_Center_Sheet`,
  `Leaf_L_Mid_Sheet` and `Leaf_R_Mid_Sheet` translations, for ten boxes at every open fraction.

## Dynamic lighting

The Hangar Door is the only door family that opts into per-cell world light occlusion. Its
`DoorLightMap` (configured in `DoorDecls.hangarDoor()`) marks the 78 frame-border cells and the
96 stationary outer-leaf cells (174 total) as always opaque. The remaining 17 x 12 opening cells
(204 total) follow the four moving leaves: a cell blocks skylight and block light while more than
half of its width is covered and clears once at least half is uncovered. `TileEntityDoorGeneric`
reconciles the `BlockDoorGeneric.OCCLUDES_LIGHT` block state (metadata bit 8) as the leaves slide
through the block grid and `DoorLightRelighter` performs a bounded local relight around the
opening whenever closing leaves cover a new block column (and when a door loads closed), removing
vanilla ghost-light plateaus while keeping real light sources inside the rooms. This makes the
room dim column by column while closing instead of snapping dark only at the end.

In the client renderer (`HangarDoorRenderer`), the Hangar faces are subdivided onto the block grid
and emitted with per-vertex world lightmap values and per-group textures: front faces sample the
air cell in front of the door, back faces sample the air cell behind it, and thin edge faces
sample the adjacent cell in their normal direction (for the three stacked leaves parked at each
open end, the exposed edge looks into the open doorway and takes that cell's light). Edge faces
fall back to the brighter front/back side only when buried against another opaque door cell. This
keeps a bright room from washing over the dark face and lets light vary across the full 27 x 14
plane as opening columns pass light. The Hardcore Darkness mod only transforms the client
lightmap luminance table and fog colour; the renderer feeds standard world lightmap coordinates
through it, so its darker low-light ramp is respected automatically.

## Textures and UVs

All seven textures are generated procedurally with an LCG noise pass (seed, RGB base and
variation per texture). The leaf sheet adds a horizontal four-pixel rib pattern (`+4, +7, -3, -6`)
to the noise.

| Texture | Size | Base RGB | Variation / pattern | Seed |
|---|---|---|---|---|
| `hangar_frame.png` | 16x16 | 110, 99, 89 (`#6E6359`) | +/-2 noise | `0x7a11` |
| `hangar_frame_trim.png` | 16x16 | 82, 75, 68 | +/-2 noise | `0x7a12` |
| `hangar_leaf_sheet.png` | 64x64 | 166, 163, 144 | +/-2 noise + 4 px rib pattern | `0x7a13` |
| `hangar_leaf_frame.png` | 16x16 | 154, 151, 133 | +/-2 noise | `0x7a14` |
| `hangar_track.png` | 16x16 | 58, 64, 68 | +/-2 noise | `0x7a15` |
| `hangar_roller.png` | 16x16 | 126, 132, 136 | +/-2 noise | `0x7a16` |
| `hangar_bolt.png` | 16x16 | 76, 83, 88 | +/-1 noise | `0x7a19` |

The runtime frame, trim, track, leaf frame and hardware boxes use world-space planar UVs at one
16x16 tile per block so long beams and rails tile instead of stretching. The ribbed leaf sheet
uses its explicit 0..1 UVs so one 64x64 ribbed tile covers the leaf face, matching the previewer.
Model groups share textures where noted: all six leaves reuse the same four leaf textures, and
every static group and leaf sub-group resolves its own texture through `partTextures` with no
shared atlas.
