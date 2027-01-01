# Security Door sources

Source folder for the **Security Door** family:

| Door | Registry | Display name | Footprint |
|---|---|---|---|
| Single | `security_door` | Security Door | 1x2 |
| Double | `security_door_double` | Security Door (Double) | 2x2 |
| Double 3 by 3 | `security_door_double_3x3` | Security Door (Double 3 by 3) | 3x3 |

Each has normal, `_locked` and `_security` forms. The single 1x2 layout comes from the approved
standalone preview-workshop template (`ntmdoors-preview/model.js`) and its Blockbench review
project (`ntmdoors-preview/security-door-blockbench/`). The double and 3x3 variants are generated
by the same script from the 2x2 double layout; the preview workspace only contains the single door.

## What the doors are

- **Flat detail only:** the keypad, bottom louver shutter and bolts are painted into the 256x512
  Black Mesa SECURITY door face. There are no hinges (sliding doors) and no modelled relief.
- **Single (1x2):** a flat black steel casing with thin inner lips and dark reveal strips around
  one sliding leaf. The leaf slides 0.83 blocks to the viewer's right (model local -X) over 30
  ticks and is clipped at x = -0.415 (the inner right casing edge) so it disappears behind the
  right jamb. The footprint is only the 1x2 doorway (`footprint(0, 0, 0, 1, 0, 0)`); the pocket
  is pure visual clipping, so blocks can be placed directly on the right of the door.
- **Double (2x2):** two mirrored leaves meet at the centre and slide apart into the outer
  casings. The viewer's left leaf (local +X) slides +0.915 blocks; the viewer's right leaf slides
  -0.915 blocks. `.clipX(-0.415, 1.415)` hides the leaves at the outer casing inner edges. The
  footprint is `footprint(0, 1, 0, 1, 0, 0)` (no pocket cells). Only the viewer's left leaf
  carries a keypad, on its outer left edge from the front and outer right edge from behind, so
  each face has one keypad. The double face copies paint out the six bolts along the inner
  meeting edges so the centre seam has no bolts, while the SECURITY wordmark stays readable on
  the mirrored copies; the right leaf uses plain no-keypad faces.
- **Double 3 by 3:** the 2x2 double layout scaled 1.5x to a 3x3 footprint
  (`footprint(0, 2, 0, 2, 0, 0)`). Each leaf slides 1.3725 blocks outwards; `.clipX(-0.3725,
  2.3725)` clips at the scaled outer casing edges. Timing, strength, sounds and texture mapping
  match the 2x2 double.
- **Keypad LED:** the single uses the original full-bolt closed/open pair and swaps its leaf
  texture once opening starts. The doubles put closed/open keypad pairs on the left leaf only:
  `Leaf_Left_Front` uses the `_double` pair and `Leaf_Left_Back` the `_double_mirror` pair, so
  the keypad sits on the outer left edge from the front and outer right edge from behind. The
  right leaf uses `security_door_face_double_plain.png` (back) and
  `security_door_face_double_mirror_plain.png` (front) with no keypad in both states, so the
  plain faces have no LED and need no open twin. `DoorDecl.partTextureOpen(...)` /
  `openPartTextures` only swap the left-leaf front/back faces; no inner-edge bolts appear at the
  centre seam.
- **Sounds:** placeholder shared sliding-door cues (`door_sliding_opening` /
  `door_sliding_opened` / `door_sliding_shut`) for all three variants. No dedicated audio and no
  crafting recipe yet.

## Model

`build_security_door.ps1` generates three runtime OBJs in
`src/main/resources/assets/ntmdoors/models/doors/`:

| Runtime OBJ | Groups | Quads / triangles | Bounds (blocks) |
|---|---|---|---|
| `security_door.obj` | 12 | 60 / 120 | x -0.5..0.5, y 0..2, z -0.212..0.10 |
| `security_door_double.obj` | 15 | 66 / 132 | x -0.5..1.5, y 0..2, z -0.212..0.10 |
| `security_door_double_3x3.obj` | 15 | 66 / 132 | x -0.5..2.5, y 0..3, z -0.318..0.15 |

Model space: origin = bottom centre of the core cell (cell 0), front = -Z, viewer's left = +X,
+Y = up, +Z = behind the door. The single template is the preview layout rotated 180 degrees about
Y (`x_mod = -x_preview`, `z_mod = -z_preview`). The double layouts span core-relative columns 0
and +1 (plus +2 for the 3x3); the core cell is the viewer's right column.

### Single groups

| Group | Moving | Texture | Contents |
|---|---|---|---|
| `Casing_Left`, `Casing_Right`, `Casing_Head` | no | `security_door_casing.png` | outer steel casing: jambs x 0.415..0.5 / -0.5..-0.415, y 0..2; head y 1.915..2.0; z -0.20..0.10 |
| `Casing_Lip_Left`, `Casing_Lip_Right`, `Casing_Lip_Head` | no | `security_door_casing_edge.png` | inner front lips: 0.02 wide around the opening (x +-0.395..+-0.415, head y 1.895..1.915), z -0.212..-0.20 |
| `Reveal_Left`, `Reveal_Right`, `Reveal_Head` | no | `security_door_reveal.png` | dark reveal strips behind the lips: z -0.165..-0.05 |
| `Leaf_Core` | yes | `security_door_leaf_edge.png` | four rim quads of the leaf slab (x +-0.395, y 0.01..1.89, z -0.10..-0.03) |
| `Leaf_Front` | yes | `security_door_face.png` / `_open.png` | front face at z = -0.102, facing -Z; u = 0 at x = +0.395 so the text and left-hand keypad read from the front |
| `Leaf_Back` | yes | `security_door_face.png` / `_open.png` | back face at z = -0.028, facing +Z, readable from behind |

### Double groups (2x2 base; 3x3 is scaled 1.5x and x-shifted +0.25)

| Group | Moving | Texture | Contents |
|---|---|---|---|
| `Casing_Left`, `Casing_Right`, `Casing_Head` | no | `security_door_casing.png` | outer casing: left jamb 1.415..1.5, right jamb -0.5..-0.415, head y 1.915..2.0, z -0.20..0.10 |
| `Casing_Lip_Left`, `Casing_Lip_Right`, `Casing_Lip_Head` | no | `security_door_casing_edge.png` | outer front lips at x 1.395..1.415 / -0.415..-0.395 and head y 1.895..1.915, z -0.212..-0.20 |
| `Reveal_Left`, `Reveal_Right`, `Reveal_Head` | no | `security_door_reveal.png` | dark reveal strips behind the outer lips, z -0.165..-0.05 |
| `Leaf_Left_Core`, `Leaf_Right_Core` | yes | `security_door_leaf_edge.png` | rim quads of the left (x 0.5..1.395) and right (x -0.395..0.5) leaf slabs, y 0.01..1.89, z -0.10..-0.03 |
| `Leaf_Left_Front` | yes | `security_door_face_double.png` / `_double_open.png` | left leaf front face; original orientation, keypad at the outer left edge, right-edge (inner) bolts painted out |
| `Leaf_Left_Back` | yes | `security_door_face_double_mirror.png` / `_double_mirror_open.png` | left leaf back face; mirror orientation, keypad on the same outer edge from behind, left-edge (inner) bolts painted out |
| `Leaf_Right_Front` | yes | `security_door_face_double_mirror_plain.png` | right leaf front face; mirror orientation, no keypad, remaining bolts on the outer right edge, left-edge (inner) bolts painted out |
| `Leaf_Right_Back` | yes | `security_door_face_double_plain.png` | right leaf back face; original orientation, no keypad, remaining bolts on the outer left edge from behind, right-edge (inner) bolts painted out |

Winding was checked against every vertex normal: 60 quads on the single, 66 on each double, all
outward-facing.

### Placement against the clicked face

The raw OBJ bounds above are model space. All three security doors use `DoorDecl.modelOffset(0, 0, z)`
so the front of the casing (raw `minZ`) sits on the `-0.5` cell boundary, the side of the block
nearest the player, like a vanilla door: z = -0.288 for the single and 2x2 double (raw min -0.212
to -0.500) and z = -0.182 for the 3x3 (raw min -0.318 to -0.500). The static casing `.open(...)`
boxes in `DoorDecls` are authored shifted by the same amount; the moving-leaf boxes stay in raw
model space and follow `modelOffset` when `DoorGeometry` transforms them, so rendering, collision
and selection all sit on the player's side of the block.

## Textures

All runtime textures live in
`src/main/resources/assets/ntmdoors/textures/models/doors/`. `build_security_door.ps1` regenerates
the four 16x16 tiles and writes the six double/mirror/plain face copies from the two source face PNGs.

| Runtime texture | Size | Base RGB / source | Notes |
|---|---|---|---|
| `security_door_casing.png` | 16x16 | 101 / 104 / 108, +-3, seed `0x5EC1` | casing steel, repeat |
| `security_door_casing_edge.png` | 16x16 | 80 / 83 / 87, +-2, seed `0x5EC2` | casing lips, repeat |
| `security_door_reveal.png` | 16x16 | 28 / 31 / 35, +-2, seed `0x5EC3` | dark reveal strips, repeat |
| `security_door_leaf_edge.png` | 16x16 | 112 / 117 / 123, +-2, seed `0x5EC5` | leaf rim, repeat |
| `security_door_face.png` | 256x512 | decoded Black Mesa `metal_security_doorb.vtf` | closed, red keypad LED, keypad left, all six bolts each side (single door) |
| `security_door_face_open.png` | 256x512 | decoded Black Mesa `metal_security_doorb_open.vtf` | open, green keypad LED, keypad left, all six bolts each side (single door) |
| `security_door_face_double.png` | 256x512 | derived from `security_door_face.png` | closed, red keypad LED, keypad left, right-edge (inner seam) bolts painted out |
| `security_door_face_double_open.png` | 256x512 | derived from `security_door_face_open.png` | open, green keypad LED, keypad left, right-edge (inner seam) bolts painted out |
| `security_door_face_double_mirror.png` | 256x512 | derived from `security_door_face_double.png` | closed, red keypad LED, left leaf back: keypad and remaining bolts on the right (outer) edge, left-edge (inner seam) bolts painted out |
| `security_door_face_double_mirror_open.png` | 256x512 | derived from `security_door_face_double_open.png` | open, green keypad LED, left leaf back: keypad and remaining bolts on the right (outer) edge, left-edge (inner seam) bolts painted out |
| `security_door_face_double_plain.png` | 256x512 | derived from `security_door_face_double.png` | no keypad (keypad recess painted out), remaining bolts on the left, right-edge (inner seam) bolts painted out; used closed and open on `Leaf_Right_Back` |
| `security_door_face_double_mirror_plain.png` | 256x512 | derived from `security_door_face_double_plain.png` | no keypad, mirror orientation, remaining bolts on the right, left-edge (inner seam) bolts painted out; used closed and open on `Leaf_Right_Front` |

The four noise tiles are deterministic LCG outputs (same colours and seeds as the preview
workshop). The two original face textures and their six double/mirror/plain derivations are
decoded/derived Black Mesa game textures from an installed VPK (Crowbar Collective / Valve
Corporation); they are third-party assets, not generated by the model scripts, and are excluded
from the project's GPL-3.0-only grant. Source copies live in `textures/`; see the repository
`NOTICE`, `CREDITS.md` and `docs/licensing.md` for attribution and the fully GPL-3.0-only
replacement note.

The `_double` copies keep the original image and paint clean metal patches over the six
right-edge bolts (rows around y = 18, 108, 208, 306, 400 and 491; the patch rectangles are chosen
per bolt from clean metal in the same horizontal band, with the y = 400 patch starting at x = 236
so the louver at x <= 234, y >= 401 stays intact). The left-edge bolts are untouched because they
sit on the double doors' outer edges. `security_door_face_double_plain.png` starts from that
cleaned copy and paints clean metal from the same rows 100 px to the right over x 28..69,
y 248..329, covering the entire keypad recess (x 31..66, y 251..326) for the no-keypad right
leaf. The `_double_mirror` copies flip the cleaned keypad images horizontally and keep rows
150..202 (the SECURITY wordmark band) from the cleaned original, so the left leaf's keypad and
remaining bolts sit on the outer right edge while the text still reads left to right;
`security_door_face_double_mirror_plain.png` flips the plain copy the same way. The plain closed
and open copies are identical because the only red/green LED was on the removed keypad, so one
plain file per orientation is kept. The band boundaries are not visible because that area is a
flat metal stripe. The full-bolt `security_door_face*.png` pair remains in use on the single 1x2
door.

## Door declarations

- `DoorDecls.SECURITY_DOOR`: `footprint(0, 0, 0, 1, 0, 0)`, 30/30 ticks, 8F/1200F, static casing
  boxes + one moving leaf box bound to `Leaf_Front`, `.clipX(-0.415, +INF)`, leaf translate
  `-0.83`.
- `DoorDecls.SECURITY_DOOR_DOUBLE`: `footprint(0, 1, 0, 1, 0, 0)`, 30/30 ticks, 8F/1200F, static
  outer casing boxes + one moving box per leaf (`Leaf_Right_Front`, `Leaf_Left_Front`),
  `.clipX(-0.415, 1.415)`, left leaf translate `+0.915`, right leaf `-0.915`.
- `DoorDecls.SECURITY_DOOR_DOUBLE_3X3`: `footprint(0, 2, 0, 2, 0, 0)`, 30/30 ticks, 8F/1200F,
  scaled static casing boxes + scaled moving boxes, `.clipX(-0.3725, 2.3725)`, left leaf
  translate `+1.3725`, right leaf `-1.3725`.

All three are appended after Roller Curtin through `DoorDecls.AFTER_SIGNS` in the order single,
double, 3x3 so every earlier block and item ID keeps its position. No crafting recipe is added.

## Blockbench review project

`ntmdoors-preview/security-door-blockbench/` holds `security_door.bbmodel` (Blockbench 5 Generic
Model, format 5.0) for the single 1x2 template: 9 native cubes + 3 meshes, the `SecurityDoor` >
`Frame` / `Door` groups, 6 embedded textures and the converter `obj_to_bbmodel.ps1`. It is a
review source only and is not packaged in the mod jar.

## Rebuild

From the repository root:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\source-art\security-door\build_security_door.ps1
```

Optional parameter `-RepoRoot` redirects where the runtime OBJs and textures are copied. The two
original face source textures in `textures/` must exist before the script runs; the mirror copies
are generated from them.
