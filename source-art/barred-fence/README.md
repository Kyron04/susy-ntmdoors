# Barred Fence

Original NTM Doors static fence set: **Barred Fence**, **Barred Fence Inner Corner** and
**Barred Fence Outer Corner**. The three 1 × 2 barred pieces were authored in the standalone preview
workshop, converted to a Blockbench 5 Generic Model, and exported from their closed poses for the
mod converter. No third-party assets are used; all three reuse the Barred Gate's 16 × 16 near-black
noise texture.

## Files

| File | Purpose |
|---|---|
| `barred_fences.bbmodel` | Blockbench 5 Generic Model source showing all three pieces side by side: 40 native cubes in 3 top-level groups, 1 embedded 16 × 16 texture, static (no animations) |
| `barred_fences.obj` | Combined row-pose workshop OBJ export used by the Blockbench converter (40 objects, 480 triangles) |
| `barred_fence.obj` | Closed-pose workshop OBJ export of the straight panel at the origin (10 objects, 120 triangles) |
| `barred_fence_inner_corner.obj` | Closed-pose workshop OBJ export of the inner corner at the origin (15 objects, 180 triangles) |
| `barred_fence_outer_corner.obj` | Closed-pose workshop OBJ export of the outer corner at the origin (15 objects, 180 triangles) |
| `workshop_objs_to_mod_objs.ps1` | Converts the three origin exports into the runtime OBJs and validates counts, materials, triangles and bounds |

Generated runtime assets (written by the script):

| Runtime asset | Contents |
|---|---|
| `models/doors/barred_fence.obj` | Single group `Fence`: 10 cube objects, 120 triangles, 212 unique position+UV vertices |
| `models/doors/barred_fence_inner_corner.obj` | Single group `Fence`: 15 cube objects, 180 triangles, 300 unique position+UV vertices |
| `models/doors/barred_fence_outer_corner.obj` | Single group `Fence`: 15 cube objects, 180 triangles, 300 unique position+UV vertices |

All three blocks draw the existing `textures/models/doors/barred_gate.png` (16 × 16 near-black
subtle-noise map, base RGB 20/20/22 ±4 grain); no new runtime texture is needed.

## Geometry

All pieces are 1 × 1 block in footprint, 2 blocks tall (`y 0…2`), and 1 px thick for the frame,
walls and vertical bars (`0.0625` blocks), with 0.75 px thick crossbars. Each carries its own 1 px
frame rails at the ends that connect to neighbouring fences, so adjacent pieces meet with a 2 px
frame joint just like straight panels placed side by side.

- **Straight (`Barred Fence`)**: 16 × 32 px centre panel at `z 0`, 1 px perimeter frame and a full
  4 × 4 lattice (3 interior vertical bars + 3 crossbars at y 8, 16 and 24 px). This is the Barred
  Gate leaf with hinges and right-side plate removed; the right frame rail and right inner vertical
  bar are continuous where the plate used to sit. Connects the two opposite faces perpendicular to
  the panel.
- **Inner Corner**: L bend **at the block centre**. The 1 px corner post is the square around the
  block centre; two 8 px arms run to two adjacent face centres. Each arm has a 1 px end rail at the
  face, one interior vertical bar (4 px spacing), top/bottom rails and 3 crossbars, forming a 2 × 4
  grid per arm (16 openings total). In the preview (front `+Z`) the default arms point toward `+X`
  and `+Z`; after the 180° runtime conversion the NORTH-facing model joins the **WEST and NORTH**
  face centres.
- **Outer Corner**: L bend that **wraps a block corner**. The 1 px walls hug the inside of the two
  cell edges meeting at that corner (preview: right edge `x 7…8` and front edge `z 7…8`), the corner
  post sits at the block corner, and the arms run back to end rails at the same two face centres.
  Each arm has one interior vertical bar, top/bottom rails and 3 crossbars. In the runtime
  NORTH-facing model the bend wraps the NORTH-WEST corner; it joins the same west and north
  neighbours as the inner corner but takes the outer route around the cell corner. Bounds match the
  inner corner square.

Because both corners have 4-way horizontal facing, rotating either one covers every turn; the
straight panel rotates between east–west and north–south runs.

## Preview and conversion to mod space

Preview/Blockbench space uses 1 block = 16 units, floor `y = 0`, front `+Z`, `+X` right. The
runtime converter uses:

```text
X = -x
Y =  y
Z = -z
```

The 180° Y rotation turns preview `+Z` into the mod's NORTH (`-Z`) front, so the runtime models are
authored facing NORTH for `facing=north` (yaw 0). No model offset is applied. Preview and runtime
raw bounds (origin at the bottom-centre of the lower cell):

| Piece | Preview raw bounds (blocks) | Runtime raw bounds (blocks) |
|---|---|---|
| Straight | x -0.5…0.5, y 0…2, z -0.03125…0.03125 | x -0.5…0.5, y 0…2, z -0.03125…0.03125 |
| Inner Corner | x -0.03125…0.5, y 0…2, z -0.03125…0.5 | x -0.5…0.03125, y 0…2, z -0.5…0.03125 |
| Outer Corner | x -0.03125…0.5, y 0…2, z -0.03125…0.5 | x -0.5…0.03125, y 0…2, z -0.5…0.03125 |

Workshop UVs are planar block-space coordinates at 16 px/block with repeat wrapping. The script
keeps U unchanged and writes `V = 1 - v` for `ObjModel`'s `1 - v` sampling convention. The converter
validates each source OBJ's object count, `PrisonBlack` material, triangle count and converted
bounds before writing. Runtime OBJ triangles match the converted workshop triangles exactly in an
independent triangle-signature comparison.

Rebuild straight to the runtime asset tree:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art/barred-fence/workshop_objs_to_mod_objs.ps1
```

To refresh the source OBJs from the preview workshop, use `NTM.fence.show('straight' | 'inner' |
'outer')` followed by `NTM.exportOBJ('barred_fence' | 'barred_fence_inner_corner' |
'barred_fence_outer_corner')`, copy the exports from `ntmdoors-preview/exports/` into this folder,
and rerun the converter. The Blockbench project is rebuilt by
`ntmdoors-preview/barred-fence-blockbench/obj_to_bbmodel.ps1`; copy the resulting
`barred_fences.bbmodel` here when it changes.

## Mod blocks

`ModContent.BARRED_FENCE_BLOCKS` registers three static `BlockBarredFence` instances, in order:
`barred_fence` (`Kind.STRAIGHT`), `barred_fence_inner_corner` (`Kind.INNER_CORNER`),
`barred_fence_outer_corner` (`Kind.OUTER_CORNER`). Their blocks and `ItemBarredFence` items are
registered after every existing block and item, so all previously saved numeric IDs keep their
positions.

- **Display names:** `Barred Fence`, `Barred Fence Inner Corner`, `Barred Fence Outer Corner`.
- **Placement:** `ItemBarredFence` places the lower and upper cells in one click, facing toward the
  placing player (`placer.getHorizontalFacing().getOpposite()`) without floor support requirements.
  Breaking either cell removes the partner and drops one item. `neighborChanged` removes an orphan
  half. No connectivity, redstone, door, GUI or recipe logic is added.
- **Blockstate:** `facing` (north/east/south/west) and `half` (lower/upper). Only the lower cell
  owns the empty render-anchor `TileEntityBarredFence`; the upper cell has no tile entity and uses
  the invisible blockstate mapper.
- **Rendering:** `RenderBarredFence` draws the static two-block-tall OBJ from the lower cell using
  `Facings.yaw(facing)` and the shared `barred_gate.png` texture; `RenderBarredFenceItem` draws the
  same OBJ in inventory, hand and ground using the builtin/entity 3D item model.
- **Collision / selection:** per-cell block-local boxes rotated by `FACING`, matching the thin
  panel arms:
  - straight: `x 0…1, z 0.46875…0.53125, y 0…1`;
  - inner corner: arm `x 0…0.53125, z 0.46875…0.53125` plus arm `x 0.46875…0.53125, z 0…0.53125`
    (before rotation);
  - outer corner: rim `x 0…0.0625, z 0…0.53125` plus rim `x 0…0.53125, z 0…0.0625`
    (before rotation).
  Lower and upper cells each contribute these boxes for their own one-block height; the outline box
  is the union of the arms.
