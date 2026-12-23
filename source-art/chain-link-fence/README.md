# Chain Link Fence

Original NTM Doors static fence set:

- **Chain Link Fence**, **Chain Link Fence Inner Corner**, **Chain Link Fence Outer Corner**
- **Chain Link Fence Left Beam**, **Chain Link Fence Right Beam**
- **1 by 2 Chain Link Fence**, **1 by 2 Chain Link Fence (Left Beam)**,
  **1 by 2 Chain Link Fence (Right Beam)**
- **1 by 2 Chain Link Fence Inner Corner**, **1 by 2 Chain Link Fence Outer Corner**
- **2 by 2 Chain Link Fence**, **2 by 2 Chain Link Fence (Left Beam)**,
  **2 by 2 Chain Link Fence (Right Beam)**
- **3 by 3 Chain Link Fence**, **3 by 3 Chain Link Fence (Left Beam)**,
  **3 by 3 Chain Link Fence (Right Beam)**, **3 by 3 Chain Link Fence Inner Corner**,
  **3 by 3 Chain Link Fence Outer Corner**
- **3 by 1 Chain Link Fence**, **3 by 1 Chain Link Fence (Left Beam)**,
  **3 by 1 Chain Link Fence (Right Beam)**
- **1 by 2 Chain Link Fence T Junction**, **1 by 2 Chain Link Fence Four Way Junction**
- **Chain Link Fence T Junction**, **Chain Link Fence Four Way Junction**
- **3 by 3 Chain Link Fence T Junction**, **3 by 3 Chain Link Fence Four Way Junction**

The column pieces are 1 block wide and 2 blocks tall. The **1 by 2** pieces have a 1-block-deep,
2-blocks-across, 1-block-tall footprint (two side-by-side cells). The **1 by 2** corners occupy one
cell footprint and are 1 block tall. The **2 by 2** pieces are two blocks across and two blocks
tall with the same 1-block-deep footprint (four cells). The **3 by 3** panel pieces are three
blocks across and three blocks tall with a 1-block-deep footprint (nine cells), and their
inner/outer corners occupy one cell footprint and stand three blocks tall. The **3 by 1** pieces
occupy one cell footprint and stand three blocks tall (three stacked cells). The T junction and
four-way junction pieces are single-cell, one-block-deep pieces at each fence height: the **1 by 2**
pair are one block tall, the **column** pair are two blocks tall and the **3 by 3** pair are three
blocks tall (three stacked cells). Each junction arm reuses the matching corner's 7.5 px arm
pattern and pivots on the cell centre, so T junctions and four-way junctions meet straight panels
and corners at the face centres. All twenty-seven use the Chain Link Fence Gate's design language
— round 1 px tubular steel frame, flat inner tension bars, fine woven diamond lattice with knuckle
loops — with the horizontal middle bar and hinge barrels removed. The inner/outer corners follow
the Barred Fence layout; the beam panels add one round 1 px diagonal beam across the face. No
third-party model or texture assets are used.

## Files

| File | Purpose |
|---|---|
| `workshop_model_chain_link_fences.js` | Snapshot of the live preview-workshop source (`ntmdoors-preview/model.js`) that builds all twenty-seven pieces (`NTM.chainFence.show('junctionRow' \| 'row' \| 'straight' \| 'inner' \| 'outer' \| 'leftBeam' \| 'rightBeam' \| 'wideRow' \| 'wideStraight' \| 'wideLeftBeam' \| 'wideRightBeam' \| 'wideCornerRow' \| 'wideInnerCorner' \| 'wideOuterCorner' \| 'wideJunctionRow' \| 'wideTJunction' \| 'wideFourWayJunction' \| 'twoByTwoRow' \| 'twoByTwoStraight' \| 'twoByTwoLeftBeam' \| 'twoByTwoRightBeam' \| 'threeByThreeRow' \| 'threeByThreeStraight' \| 'threeByThreeLeftBeam' \| 'threeByThreeRightBeam' \| 'threeByThreeCornerRow' \| 'threeByThreeInnerCorner' \| 'threeByThreeOuterCorner' \| 'threeByThreeJunctionRow' \| 'threeByThreeTJunction' \| 'threeByThreeFourWayJunction' \| 'threeByOneRow' \| 'threeByOneStraight' \| 'threeByOneLeftBeam' \| 'threeByOneRightBeam' \| 'tJunction' \| 'fourWayJunction')`) |
| `chain_link_fence.obj` | Closed-pose workshop OBJ export of the straight column panel at the origin (121 objects, 14,856 triangles) |
| `chain_link_fence_inner_corner.obj` | Closed-pose workshop OBJ export of the inner corner at the origin (132 objects, 13,656 triangles) |
| `chain_link_fence_outer_corner.obj` | Closed-pose workshop OBJ export of the outer corner at the origin (133 objects, 13,704 triangles) |
| `chain_link_fence_1_by_2_left_beam.obj` | Closed-pose workshop OBJ export of the 1-block-wide column Left Beam panel at the origin (122 objects, 14,904 triangles; top-left to bottom-right beam) |
| `chain_link_fence_1_by_2_right_beam.obj` | Closed-pose workshop OBJ export of the 1-block-wide column Right Beam panel at the origin (122 objects, 14,904 triangles; bottom-left to top-right beam) |
| `chain_link_fence_wide.obj` | Closed-pose workshop OBJ export of the wide 2-across × 1-tall straight panel centred on the origin (143 objects, 17,928 triangles) |
| `chain_link_fence_wide_left_beam.obj` | Closed-pose workshop OBJ export of the wide 2-across × 1-tall Left Beam panel (144 objects, 17,976 triangles; top-left to bottom-right beam) |
| `chain_link_fence_wide_right_beam.obj` | Closed-pose workshop OBJ export of the wide 2-across × 1-tall Right Beam panel (144 objects, 17,976 triangles; bottom-left to top-right beam) |
| `chain_link_fence_wide_inner_corner.obj` | Closed-pose workshop OBJ export of the 1-tall 1 by 2 inner corner at the origin (72 objects, 6,696 triangles) |
| `chain_link_fence_wide_outer_corner.obj` | Closed-pose workshop OBJ export of the 1-tall 1 by 2 outer corner at the origin (73 objects, 6,744 triangles) |
| `chain_link_fence_2x2.obj` | Closed-pose workshop OBJ export of the 2-across × 2-tall straight panel centred on the origin (267 objects, 37,512 triangles) |
| `chain_link_fence_2x2_left_beam.obj` | Closed-pose workshop OBJ export of the 2-across × 2-tall Left Beam panel (268 objects, 37,560 triangles; top-left to bottom-right beam) |
| `chain_link_fence_2x2_right_beam.obj` | Closed-pose workshop OBJ export of the 2-across × 2-tall Right Beam panel (268 objects, 37,560 triangles; bottom-left to top-right beam) |
| `chain_link_fence_3x3.obj` | Closed-pose workshop OBJ export of the 3-across × 3-tall straight panel centred on the origin (615 objects, 92,232 triangles) |
| `chain_link_fence_3x3_left_beam.obj` | Closed-pose workshop OBJ export of the 3-across × 3-tall Left Beam panel (616 objects, 92,280 triangles; top-left to bottom-right beam) |
| `chain_link_fence_3x3_right_beam.obj` | Closed-pose workshop OBJ export of the 3-across × 3-tall Right Beam panel (616 objects, 92,280 triangles; bottom-left to top-right beam) |
| `chain_link_fence_3x3_inner_corner.obj` | Closed-pose workshop OBJ export of the 3-tall 3 by 3 inner corner at the origin (204 objects, 22,008 triangles) |
| `chain_link_fence_3x3_outer_corner.obj` | Closed-pose workshop OBJ export of the 3-tall 3 by 3 outer corner at the origin (205 objects, 22,056 triangles) |
| `chain_link_fence_3x1.obj` | Closed-pose workshop OBJ export of the 3-tall 1-wide straight panel at the origin (187 objects, 24,072 triangles) |
| `chain_link_fence_3x1_left_beam.obj` | Closed-pose workshop OBJ export of the 3-tall 1-wide Left Beam panel (188 objects, 24,120 triangles; top-left to bottom-right beam) |
| `chain_link_fence_3x1_right_beam.obj` | Closed-pose workshop OBJ export of the 3-tall 1-wide Right Beam panel (188 objects, 24,120 triangles; bottom-left to top-right beam) |
| `chain_link_fence_wide_t_junction.obj` | Closed-pose workshop OBJ export of the 1-tall 1 by 2 T junction at the origin (108 objects, 10,044 triangles) |
| `chain_link_fence_wide_four_way_junction.obj` | Closed-pose workshop OBJ export of the 1-tall 1 by 2 four-way junction at the origin (144 objects, 13,392 triangles) |
| `chain_link_fence_t_junction.obj` | Closed-pose workshop OBJ export of the 2-tall column T junction at the origin (198 objects, 20,484 triangles) |
| `chain_link_fence_four_way_junction.obj` | Closed-pose workshop OBJ export of the 2-tall column four-way junction at the origin (264 objects, 27,312 triangles) |
| `chain_link_fence_3x3_t_junction.obj` | Closed-pose workshop OBJ export of the 3-tall 3 by 3 T junction at the origin (306 objects, 33,012 triangles) |
| `chain_link_fence_3x3_four_way_junction.obj` | Closed-pose workshop OBJ export of the 3-tall 3 by 3 four-way junction at the origin (408 objects, 44,016 triangles) |
| `chain_link_steel.png` | Shared 16×16 dark silver galvanized-noise texture (base RGB 112/120/130 ±5 grain), same as the gate |
| `workshop_objs_to_mod_objs.ps1` | Converts the twenty-seven origin exports into the runtime OBJs and validates counts, materials, triangles and bounds; accepts `-Only` with a comma-separated list of file names to refresh a subset |
| `preview_row.png`, `preview_inner.png`, `preview_outer.png`, `preview_left_beam.png`, `preview_right_beam.png` | Workshop captures of the column pieces |
| `preview_wide_row.png`, `preview_wide_straight.png`, `preview_wide_left_beam.png`, `preview_wide_right_beam.png` | Workshop captures of the wide pieces |
| `preview_wide_corner_row.png`, `preview_wide_inner_corner.png`, `preview_wide_outer_corner.png` | Workshop captures of the 1-tall 1 by 2 corners |
| `preview_wide_junction_row.png`, `preview_wide_t_junction.png`, `preview_wide_four_way_junction.png` | Workshop captures of the 1-tall 1 by 2 junctions |
| `preview_2x2_row.png`, `preview_2x2_straight.png`, `preview_2x2_left_beam.png`, `preview_2x2_right_beam.png` | Workshop captures of the 2x2 pieces |
| `preview_junction_row.png`, `preview_t_junction.png`, `preview_four_way_junction.png` | Workshop captures of the 2-tall column junctions |
| `preview_3x3_row.png`, `preview_3x3_straight.png`, `preview_3x3_left_beam.png`, `preview_3x3_right_beam.png` | Workshop captures of the 3x3 panels |
| `preview_3x3_corner_row.png`, `preview_3x3_inner_corner.png`, `preview_3x3_outer_corner.png` | Workshop captures of the 3x3 corners |
| `preview_3x3_junction_row.png`, `preview_3x3_t_junction.png`, `preview_3x3_four_way_junction.png` | Workshop captures of the 3-tall 3 by 3 junctions |
| `preview_3x1_row.png`, `preview_3x1_straight.png`, `preview_3x1_left_beam.png`, `preview_3x1_right_beam.png` | Workshop captures of the 3 by 1 panels |
| `verify_junctions_gates.ps1` | Disposable dev-server verification of the six junctions (item placement, outlines, collision, neighbour updates, dismantling, registry order), the creative tab listing and linked double gates (mirrored leaves, linked open/close, swing side, variant isolation) |
| `verify_last.txt` | Latest output transcript of `verify_junctions_gates.ps1` (all checks passed) |

Generated runtime assets (written by the script):

| Runtime asset | Contents |
|---|---|
| `models/doors/chain_link_fence.obj` | Single group `Fence`: 121 source objects merged, 14,856 triangles, 14,936 unique position+UV vertices, 1,272,003 bytes |
| `models/doors/chain_link_fence_inner_corner.obj` | Single group `Fence`: 132 source objects, 13,656 triangles, 13,997 vertices, 1,172,557 bytes |
| `models/doors/chain_link_fence_outer_corner.obj` | Single group `Fence`: 133 source objects, 13,704 triangles, 14,053 vertices, 1,191,358 bytes |
| `models/doors/chain_link_fence_1_by_2_left_beam.obj` | Single group `Fence`: 122 source objects, 14,904 triangles, 14,989 vertices, 1,276,521 bytes |
| `models/doors/chain_link_fence_1_by_2_right_beam.obj` | Single group `Fence`: 122 source objects, 14,904 triangles, 14,989 vertices, 1,276,523 bytes |
| `models/doors/chain_link_fence_wide.obj` | Single group `Fence`: 143 source objects, 17,928 triangles, 17,984 vertices, 1,539,817 bytes |
| `models/doors/chain_link_fence_wide_left_beam.obj` | Single group `Fence`: 144 source objects, 17,976 triangles, 18,032 vertices, 1,543,953 bytes |
| `models/doors/chain_link_fence_wide_right_beam.obj` | Single group `Fence`: 144 source objects, 17,976 triangles, 18,032 vertices, 1,543,955 bytes |
| `models/doors/chain_link_fence_wide_inner_corner.obj` | Single group `Fence`: 72 source objects, 6,696 triangles, 6,957 vertices, 562,164 bytes |
| `models/doors/chain_link_fence_wide_outer_corner.obj` | Single group `Fence`: 73 source objects, 6,744 triangles, 7,013 vertices, 573,325 bytes |
| `models/doors/chain_link_fence_2x2.obj` | Single group `Fence`: 267 source objects, 37,512 triangles, 37,200 vertices, 3,281,220 bytes |
| `models/doors/chain_link_fence_2x2_left_beam.obj` | Single group `Fence`: 268 source objects, 37,560 triangles, 37,252 vertices, 3,285,610 bytes |
| `models/doors/chain_link_fence_2x2_right_beam.obj` | Single group `Fence`: 268 source objects, 37,560 triangles, 37,252 vertices, 3,285,612 bytes |
| `models/doors/chain_link_fence_3x3.obj` | Single group `Fence`: 615 source objects, 92,232 triangles, 90,912 vertices, 8,142,058 bytes |
| `models/doors/chain_link_fence_3x3_left_beam.obj` | Single group `Fence`: 616 source objects, 92,280 triangles, 90,969 vertices, 8,146,730 bytes |
| `models/doors/chain_link_fence_3x3_right_beam.obj` | Single group `Fence`: 616 source objects, 92,280 triangles, 90,969 vertices, 8,146,732 bytes |
| `models/doors/chain_link_fence_3x3_inner_corner.obj` | Single group `Fence`: 204 source objects, 22,008 triangles, 22,445 vertices, 1,924,228 bytes |
| `models/doors/chain_link_fence_3x3_outer_corner.obj` | Single group `Fence`: 205 source objects, 22,056 triangles, 22,501 vertices, 1,951,873 bytes |
| `models/doors/chain_link_fence_3x1.obj` | Single group `Fence`: 187 source objects, 24,072 triangles, 24,080 vertices, 2,097,486 bytes |
| `models/doors/chain_link_fence_3x1_left_beam.obj` | Single group `Fence`: 188 source objects, 24,120 triangles, 24,133 vertices, 2,102,007 bytes |
| `models/doors/chain_link_fence_3x1_right_beam.obj` | Single group `Fence`: 188 source objects, 24,120 triangles, 24,133 vertices, 2,102,009 bytes |
| `models/doors/chain_link_fence_wide_t_junction.obj` | Single group `Fence`: 108 source objects, 10,044 triangles, 10,263 vertices, 838,543 bytes |
| `models/doors/chain_link_fence_wide_four_way_junction.obj` | Single group `Fence`: 144 source objects, 13,392 triangles, 13,569 vertices, 1,128,702 bytes |
| `models/doors/chain_link_fence_t_junction.obj` | Single group `Fence`: 198 source objects, 20,484 triangles, 20,727 vertices, 1,774,723 bytes |
| `models/doors/chain_link_fence_four_way_junction.obj` | Single group `Fence`: 264 source objects, 27,312 triangles, 27,457 vertices, 2,369,511 bytes |
| `models/doors/chain_link_fence_3x3_t_junction.obj` | Single group `Fence`: 306 source objects, 33,012 triangles, 33,255 vertices, 2,895,870 bytes |
| `models/doors/chain_link_fence_3x3_four_way_junction.obj` | Single group `Fence`: 408 source objects, 44,016 triangles, 44,065 vertices, 3,853,966 bytes |

All pieces reuse the runtime texture `textures/models/doors/chain_link_fence_gate.png` (copied from
`chain_link_steel.png` for the gate); no separate runtime texture is needed.

## Geometry

The column pieces fit a 1 × 1 block footprint and stand 2 blocks tall (`y 0…2`). The wide pieces
fit a 2 × 1 horizontal footprint (two cells across) and stand 1 block tall (`y 0…1`). The 1 by 2
corners fit a 1 × 1 cell footprint and stand 1 block tall (`y 0…1`). The 2x2 pieces occupy a 2 × 1
horizontal footprint (two cells across) and stand 2 blocks tall (`y 0…2`). The 3x3 panels occupy a
3 × 1 horizontal footprint (three cells across) and stand 3 blocks tall (`y 0…3`); the 3x3 corners
occupy a 1 × 1 cell footprint and stand 3 blocks tall (`y 0…3`). The 3 by 1 pieces fit a 1 × 1
cell footprint and stand 3 blocks tall (`y 0…3`). Every piece uses the gate's round
1 px tubular frame (radius 0.5 px), flat tension bars (0.45 × 0.8 px) and woven lattice (1.2 slope,
3 px intercept pitch, 0.3 px wires). All pieces are one pixel thick (`z -0.03125…0.03125`).

- **Straight (`Chain Link Fence`)**: full 16 × 32 px column panel — left/right vertical tubes at
  `x = ±7.5 px`, top/bottom tubes at `y = 31.5 / 0.5 px`, flat tension bars at `x -7…-6.55` and
  `6.55…7 px`, diamond lattice between the tension bars (15 rise + 15 fall wires, 85 knuckles). No
  middle bar, no hinges. Bounds `x -0.5…0.5`, `y 0…2`, `z -0.03125…0.03125` blocks.
- **Inner Corner**: bends at the block centre like the Barred Fence inner corner. Each arm runs
  7.5 px centre-to-centre from the bend to its end tube at the `+X` / `+Z` face centres (outer face
  at `+8 px`), with its own tension bar, top/bottom rail tubes and end tube. The unwrapped
  chain-link pattern is split at the fold line `u = 0`, so wires and knuckles fold around the
  corner without a corner post. Preview bounds `x -0.03125…0.5`, `y 0…2`, `z -0.03125…0.5`;
  after the 180° runtime rotation it joins the WEST and NORTH face centres with bounds
  `x -0.5…0.03125`, `z -0.5…0.03125` blocks.
- **Outer Corner**: wraps the front-right block corner like the Barred Fence outer corner. A round
  corner post sits at `(+7.5, +7.5) px`; the panel planes hug the right edge (`x 7…8 px`) and
  front edge (`z 7…8 px`), running from the corner post to end tubes at the `+X` and `+Z` face
  centres. The same unwrapped pattern is folded around the corner post (wires and knuckle loops
  inside the 0.5 px corner-post radius are hidden/omitted). Preview bounds match the inner corner
  square; after runtime rotation it wraps the NORTH-WEST block corner and joins the same WEST and
  NORTH faces.
- **Left Beam / Right Beam (column)**: the straight column panel above plus one 12-segment round
  tube of the same 1 px frame diameter (`radius 0.5 px`, `z = 0` panel plane) running between
  opposite frame corner centre lines: from `(-7.5, 31.5)` to `(7.5, 0.5)` for Left Beam (upper end
  at the top-left corner) and from `(-7.5, 0.5)` to `(7.5, 31.5)` for Right Beam (upper end at the
  top-right corner). Length `sqrt(15² + 31²) ≈ 34.44 px`. Bounds and straight-panel collision
  boxes are unchanged; each panel has 122 objects / 14,904 triangles (48 more than the plain
  straight panel).
- **1 by 2 wide straight**: full 32 × 16 px panel centred on `x = 0` (the boundary between its two
  cells). Vertical end tubes sit at `x = ±15.5 px` (16 px long, centre `y = 8 px`); top/bottom
  rails are 31 px long at `y = 15.5 / 0.5 px`; flat tension bars sit at `x -15…-14.55` and
  `14.55…15 px`, `y 1…15 px`; the diamond lattice fills `x -14.55…14.55`, `y 1…15` with intercepts
  `8 + 3k` (`k -8…8`), giving 17 rise + 17 fall wires and 103 knuckle loops. Bounds
  `x -1…1`, `y 0…1`, `z -0.03125…0.03125` blocks (2 blocks across, 1 block tall, 1 block deep).
  No middle post, middle bar or hinges.
- **1 by 2 wide Left Beam / Right Beam**: the wide straight panel above plus the same 12-segment
  round diagonal beam between opposite frame corner centre lines: from `(-15.5, 15.5)` to
  `(15.5, 0.5)` for Left Beam (upper end at the top-left corner) and from `(-15.5, 0.5)` to
  `(15.5, 15.5)` for Right Beam (upper end at the top-right corner). Length
  `sqrt(31² + 15²) = sqrt(1186) ≈ 34.44 px`. Each wide beam panel has 144 objects / 17,976
  triangles (48 more than the plain wide panel).
- **1 by 2 Inner Corner / Outer Corner**: one-cell, 16 px tall corners using the same 7.5 px arm
  layout as the column corners (top/bottom rails 7.5 px long at `y = 15.5 / 0.5 px`, 16 px tall end
  tubes at local `x = 7.5 px`, tension bars local `x 6.55…7 px`, `y 1…15`). The unwrapped lattice
  pattern covers `x -6.55…6.55`, `y 1…15` with intercepts `8 + 3k` (`k -4…4`) and is split at the
  fold line `u = 0` into 14 rise + 14 fall arm wire pieces and 36 knuckle loops. The **inner
  corner** bends at the block centre with arms to the preview +X / +Z face centres; the **outer
  corner** adds a 16 px round corner post at `(+7.5, +7.5) px` and wraps the preview front-right
  block corner along the `x 7…8` / `z 7…8 px` edges. Preview bounds `x -0.03125…0.5`, `y 0…1`,
  `z -0.03125…0.5`; after the 180° runtime rotation both fit `x -0.5…0.03125`,
  `y 0…1`, `z -0.5…0.03125` blocks, bending at the cell centre (inner) or wrapping the NORTH-WEST
  corner (outer) and joining the WEST and NORTH face centres. The inner corner has 72 objects /
  6,696 triangles; the outer corner has 73 objects / 6,744 triangles (one extra 48-triangle post).
- **2 by 2 straight**: full 32 × 32 px panel centred on `x = 0` (the boundary between its two
  columns), spanning `y 0…32 px`. Vertical end tubes are 32 px long at `x = ±15.5 px` (centre
  `y = 16 px`); top/bottom rails are 31 px long at `y = 31.5 / 0.5 px`; flat tension bars sit at
  `x -15…-14.55` and `14.55…15 px`, `y 1…31 px`; the diamond lattice fills `x -14.55…14.55`,
  `y 1…31` with intercepts `16 + 3k` (`k -10…10`), giving 21 rise + 21 fall wires and 219 knuckle
  loops. Bounds `x -1…1`, `y 0…2`, `z -0.03125…0.03125` blocks (2 blocks across, 2 blocks tall,
  1 block deep). No middle post, middle bar or hinges.
- **2 by 2 Left Beam / Right Beam**: the 2x2 straight panel above plus the same 12-segment round
  diagonal beam between opposite frame corner centre lines: from `(-15.5, 31.5)` to
  `(15.5, 0.5)` for Left Beam (upper end at the top-left corner) and from `(-15.5, 0.5)` to
  `(15.5, 31.5)` for Right Beam (upper end at the top-right corner). Length
  `sqrt(31² + 31²) = 31·sqrt(2) ≈ 43.84 px`. Each 2x2 beam panel has 268 objects / 37,560
  triangles (48 more than the plain 2x2 panel).
- **3 by 3 straight**: full 48 × 48 px panel centred on `x = 0` (the boundary between its centre
  and left/right columns), spanning `y 0…48 px`. Vertical end tubes are 48 px long at
  `x = ±23.5 px` (centre `y = 24 px`); top/bottom rails are 47 px long at `y = 47.5 / 0.5 px`;
  flat tension bars sit at `x -23…-22.55` and `22.55…23 px`, `y 1…47 px`; the diamond lattice fills
  `x -22.55…22.55`, `y 1…47` with intercepts `24 + 3k` (`k -16…16`), giving 33 rise + 33 fall wires
  and 543 knuckle loops. Bounds `x -1.5…1.5`, `y 0…3`, `z -0.03125…0.03125` blocks (3 blocks
  across, 3 blocks tall, 1 block deep). No middle post, middle bar or hinges; each panel has
  615 objects / 92,232 triangles.
- **3 by 3 Left Beam / Right Beam**: the 3x3 straight panel above plus the same 12-segment round
  diagonal beam between opposite frame corner centre lines: from `(-23.5, 47.5)` to
  `(23.5, 0.5)` for Left Beam (upper end at the top-left corner) and from `(-23.5, 0.5)` to
  `(23.5, 47.5)` for Right Beam (upper end at the top-right corner). Length
  `sqrt(47² + 47²) = 47·sqrt(2) ≈ 66.47 px`. Each 3x3 beam panel has 616 objects / 92,280
  triangles (48 more than the plain panel).
- **3 by 3 Inner Corner / Outer Corner**: one-cell, 48 px tall corners using the same 7.5 px arm
  layout (top/bottom rails 7.5 px long at `y = 47.5 / 0.5 px`, 48 px tall end tubes at local
  `x = 7.5 px`, tension bars local `x 6.55…7 px`, `y 1…47`). The unwrapped lattice pattern covers
  `x -6.55…6.55`, `y 1…47` with intercepts `24 + 3k` (`k -10…10`) and is split at the fold line
  `u = 0` into 36 rise + 36 fall arm wire pieces and 124 knuckle loops. The **inner corner** bends
  at the block centre with arms to the preview +X / +Z face centres; the **outer corner** adds a
  48 px round corner post at `(+7.5, +7.5) px` and wraps the preview front-right block corner along
  the `x 7…8` / `z 7…8 px` edges. Preview bounds `x -0.03125…0.5`, `y 0…3`, `z -0.03125…0.5`;
  after the 180° runtime rotation both fit `x -0.5…0.03125`, `y 0…3`, `z -0.5…0.03125` blocks,
  bending at the core cell centre (inner) or wrapping the NORTH-WEST corner (outer) and joining
  the WEST and NORTH face centres. The inner corner has 204 objects / 22,008 triangles; the outer
  corner has 205 objects / 22,056 triangles (one extra 48-triangle post).

- **3 by 1 straight**: full 16 × 48 px panel — left/right vertical tubes at `x = ±7.5 px`
  (48 px long, centre `y = 24 px`), top/bottom rails 15 px long at `y = 47.5 / 0.5 px`, flat
  tension bars at `x -7…-6.55` and `6.55…7 px`, `y 1…47 px`. The diamond lattice fills
  `x -6.55…6.55`, `y 1…47` with intercepts `24 + 3k` (`k -10…10`), giving 21 rise + 21 fall wires
  and 139 knuckle loops. Bounds `x -0.5…0.5`, `y 0…3`, `z -0.03125…0.03125` blocks (1 block wide,
  3 blocks tall, 1 block deep). No middle bar or hinges; 187 objects / 24,072 triangles.
- **3 by 1 Left Beam / Right Beam**: the 3 by 1 straight panel above plus the same 12-segment round
  diagonal beam between opposite frame corner centre lines: from `(-7.5, 47.5)` to `(7.5, 0.5)` for
  Left Beam (upper end at the top-left corner) and from `(-7.5, 0.5)` to `(7.5, 47.5)` for Right
  Beam (upper end at the top-right corner). Length `sqrt(15² + 47²) = sqrt(2434) ≈ 49.34 px`. Each
  beam panel has 188 objects / 24,120 triangles (48 more than the plain 3 by 1 panel).
- **T junctions and four-way junctions**: single-cell pieces assembled from the matching corner's
  7.5 px arm — top/bottom rails, end tube, tension bar and the folded half lattice of that height
  (16 px tall for the 1 by 2 pair, 32 px for the 2-tall column pair and 48 px for the 3 by 3 pair).
  In preview space the arms leave the cell centre toward the `+X`, `-X` and `+Z` face centres for
  the T junction; the four-way junction adds the `-Z` arm. The `+X` and `-X` arms reuse the
  positive-`u` lattice half rotated 0° and 180°; the `+Z` and `-Z` arms reuse the negative-`u` half
  rotated -90° and +90°. Knuckle names carry the arm tag so every exported object name is unique.
  Preview bounds are `x -0.5…0.5`, `z -0.03125…0.5` for a T junction and `x -0.5…0.5`,
  `z -0.5…0.5` for a four-way junction; after the 180° runtime rotation the T joins the WEST, EAST
  and NORTH face centres (stem toward NORTH, the default facing) with bounds `x -0.5…0.5`,
  `z -0.5…0.03125`, and the four-way junction joins all four face centres. Object counts: 108 /
  10,044 triangles (1-tall T), 144 / 13,392 (1-tall four-way), 198 / 20,484 (2-tall T), 264 / 27,312
  (2-tall four-way), 306 / 33,012 (3-tall T) and 408 / 44,016 (3-tall four-way).

All pieces rotate four ways horizontally, covering every turn. Adjacent separately placed pieces
keep their own 1 px frame tubes at the join, giving the same double-frame seam as adjacent
straight panels.

## Conversion to mod space

`workshop_objs_to_mod_objs.ps1` uses the same transform as the other doors/fences:

```text
X = -x
Y =  y
Z = -z
```

The 180° Y rotation makes preview `+Z` the mod's NORTH (`-Z`) front. Column pieces, 1 by 2 corners,
3 by 3 corners, all T/four-way junctions and 3 by 1 columns are centred on their single cell origin;
wide and 2x2 panels are
centred on the boundary between their two columns (`x -1…1`), with the 2x2 panel bottom at the
lower row (`y 0…2`); 3x3 panels are centred on the boundary between their left and centre columns
(`x -1.5…1.5`, `y 0…3`). The script recomputes 16 px/block world-space planar UVs from the preview
positions and writes `V = 1 - v` for `ObjModel`; every piece becomes a single runtime group
`Fence`. It validates each source OBJ's object count, unique prefixed object names,
`ChainLinkSilver` material, triangle count and converted bounds before writing. Runtime OBJs keep
all source triangles.

Rebuild all twenty-seven runtime assets (or pass `-Only` with a comma-separated list of file names to
refresh selected pieces):

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art/chain-link-fence/workshop_objs_to_mod_objs.ps1
```

To refresh the OBJs from the preview workshop, run `NTM.chainFence.show(...)` for the piece and
then `NTM.exportOBJ(...)` with the matching file name, copy the exports from
`ntmdoors-preview/exports/` here and rerun the converter:

| Mode | Export name |
|---|---|
| `straight` | `chain_link_fence` |
| `inner` | `chain_link_fence_inner_corner` |
| `outer` | `chain_link_fence_outer_corner` |
| `leftBeam` | `chain_link_fence_1_by_2_left_beam` |
| `rightBeam` | `chain_link_fence_1_by_2_right_beam` |
| `wideStraight` | `chain_link_fence_wide` |
| `wideLeftBeam` | `chain_link_fence_wide_left_beam` |
| `wideRightBeam` | `chain_link_fence_wide_right_beam` |
| `wideInnerCorner` | `chain_link_fence_wide_inner_corner` |
| `wideOuterCorner` | `chain_link_fence_wide_outer_corner` |
| `twoByTwoStraight` | `chain_link_fence_2x2` |
| `twoByTwoLeftBeam` | `chain_link_fence_2x2_left_beam` |
| `twoByTwoRightBeam` | `chain_link_fence_2x2_right_beam` |
| `threeByThreeStraight` | `chain_link_fence_3x3` |
| `threeByThreeLeftBeam` | `chain_link_fence_3x3_left_beam` |
| `threeByThreeRightBeam` | `chain_link_fence_3x3_right_beam` |
| `threeByThreeInnerCorner` | `chain_link_fence_3x3_inner_corner` |
| `threeByThreeOuterCorner` | `chain_link_fence_3x3_outer_corner` |
| `threeByOneStraight` | `chain_link_fence_3x1` |
| `threeByOneLeftBeam` | `chain_link_fence_3x1_left_beam` |
| `threeByOneRightBeam` | `chain_link_fence_3x1_right_beam` |
| `wideTJunction` | `chain_link_fence_wide_t_junction` |
| `wideFourWayJunction` | `chain_link_fence_wide_four_way_junction` |
| `tJunction` | `chain_link_fence_t_junction` |
| `fourWayJunction` | `chain_link_fence_four_way_junction` |
| `threeByThreeTJunction` | `chain_link_fence_3x3_t_junction` |
| `threeByThreeFourWayJunction` | `chain_link_fence_3x3_four_way_junction` |

Row modes `wideJunctionRow`, `junctionRow` and `threeByThreeJunctionRow` build the T junction and
four-way junction of each height side by side for captures and combined reference OBJs.

## Stress test

`stress_test.ps1` starts a disposable flat Forge dev server with the test-only chunk-ticket mod,
places valid multi-cell fence pieces (including CORE/DUMMY states and tile entities) with RCON, and
records `/forge tps` plus `/stressmax` tick timings. The latest results are in
`docs/stress/fences.md` and `docs/stress/fences-*.csv`; 2,000 mixed fences (5,230 tile entities)
and 2,000 dense 3x3 panels (18,000 tile entities) both held 20 TPS at sub-millisecond server tick
times.

## Junction and double-gate verification

`verify_junctions_gates.ps1` starts the same disposable flat dev server and drives the test-only
`/stressverify` commands. It checks that the block and item registry IDs of the six junctions follow
every older fence and gate, then invokes the creative tab's item listing and checks that all 27
chain-link fence items are present exactly once, then places the six junctions with their real
items and checks their outlines (T stem toward NORTH, four-way full cell), per-cell collision
boxes, survival of neighbour updates and whole-piece dismantling when one cell breaks. It then
places rows of 1, 2, 3 and 4
Chain Link Fence Gates, a 3 by 1 gate pair and a mixed normal/security pair, asserting mirrored
leaf order, linked open/close state changes when either leaf is clicked, and each open leaf's
collision box: mirrored leaves sweep the `-X` side of their cell and normal leaves the `+X` side,
both inward to `z 0.95`; normal and security gates never link. Both gate declarations use
`.linkAdjacent().mirrorLinkedHinges()`: `TileEntityDoorGeneric.isMirroredLeaf()` pairs contiguous
same-facing rows from the negative width end, `RenderDoor` draws mirrored leaves as the reflected
`Leaf` model before the same hinge animation, and `DoorDecl` / `DoorGeometry` mirror the moving
collision, selection and placement-guard boxes. The latest transcript is `verify_last.txt` (all
checks passed). This is a dedicated-server logic check; the reflected client-side rendering and
in-game look were not exercised by the script (use the preview captures for geometry review).

## Mod blocks

The chain-link fence blocks register as six appended groups after every older block and item, so
all previously saved numeric IDs — Hidden/Barred/Chain Link doors, both barred and chain-link fence
sets and the Chain Link Fence Gates — keep their positions.

`ModContent.CHAIN_LINK_FENCE_BLOCKS` registers five static `BlockChainLinkFence` column instances,
in order: `chain_link_fence` (`Kind.STRAIGHT`), `chain_link_fence_inner_corner`
(`Kind.INNER_CORNER`), `chain_link_fence_outer_corner` (`Kind.OUTER_CORNER`),
`chain_link_fence_1_by_2_left_beam` (`Kind.LEFT_BEAM`) and
`chain_link_fence_1_by_2_right_beam` (`Kind.RIGHT_BEAM`).

`ModContent.WIDE_CHAIN_LINK_FENCE_BLOCKS` registers three static `BlockChainLinkFenceWide` wide
instances after them, in order: `chain_link_fence_wide` (`Kind.STRAIGHT`),
`chain_link_fence_wide_left_beam` (`Kind.LEFT_BEAM`) and `chain_link_fence_wide_right_beam`
(`Kind.RIGHT_BEAM`).

`ModContent.TWO_BY_TWO_CHAIN_LINK_FENCE_BLOCKS` registers three static `BlockChainLinkFence2x2`
instances after the wide group, in order: `chain_link_fence_2x2` (`Kind.STRAIGHT`),
`chain_link_fence_2x2_left_beam` (`Kind.LEFT_BEAM`) and `chain_link_fence_2x2_right_beam`
(`Kind.RIGHT_BEAM`).

`ModContent.WIDE_CORNER_CHAIN_LINK_FENCE_BLOCKS` registers two static
`BlockChainLinkFenceWideCorner` corner instances after the 2x2 group, in order:
`chain_link_fence_wide_inner_corner` (`Kind.INNER_CORNER`) and
`chain_link_fence_wide_outer_corner` (`Kind.OUTER_CORNER`).

`ModContent.THREE_BY_THREE_CHAIN_LINK_FENCE_BLOCKS` registers five static `BlockChainLinkFence3x3`
instances after the wide corners, in order: `chain_link_fence_3x3` (`Kind.STRAIGHT`),
`chain_link_fence_3x3_left_beam` (`Kind.LEFT_BEAM`), `chain_link_fence_3x3_right_beam`
(`Kind.RIGHT_BEAM`), `chain_link_fence_3x3_inner_corner` (`Kind.INNER_CORNER`) and
`chain_link_fence_3x3_outer_corner` (`Kind.OUTER_CORNER`).

`ModContent.THREE_BY_ONE_CHAIN_LINK_FENCE_BLOCKS` registers three static `BlockChainLinkFence3x3`
column instances after the 3 by 1 fence gate, in order: `chain_link_fence_3x1`
(`Kind.THREE_BY_ONE_STRAIGHT`), `chain_link_fence_3x1_left_beam` (`Kind.THREE_BY_ONE_LEFT_BEAM`)
and `chain_link_fence_3x1_right_beam` (`Kind.THREE_BY_ONE_RIGHT_BEAM`).

`ModContent.WIDE_CORNER_CHAIN_LINK_FENCE_JUNCTIONS` registers two `BlockChainLinkFenceWideCorner`
junction instances, `ModContent.CHAIN_LINK_FENCE_JUNCTIONS` registers two `BlockChainLinkFence`
column junction instances and `ModContent.THREE_BY_THREE_CHAIN_LINK_FENCE_JUNCTIONS` registers two
`BlockChainLinkFence3x3` three-tall junction instances, all after the 3 by 1 group, in order:
`chain_link_fence_wide_t_junction` (`Kind.T_JUNCTION`), `chain_link_fence_wide_four_way_junction`
(`Kind.FOUR_WAY_JUNCTION`), `chain_link_fence_t_junction` (`Kind.T_JUNCTION`),
`chain_link_fence_four_way_junction` (`Kind.FOUR_WAY_JUNCTION`), `chain_link_fence_3x3_t_junction`
(`Kind.T_JUNCTION`) and `chain_link_fence_3x3_four_way_junction` (`Kind.FOUR_WAY_JUNCTION`).

All twenty-seven sit after the barred fences, with the junction pieces last at the bottom of the
NTM Doors creative tab.

- **Display names:** `Chain Link Fence`, `Chain Link Fence Inner Corner`,
  `Chain Link Fence Outer Corner`, `Chain Link Fence Left Beam`, `Chain Link Fence Right Beam`,
  `1 by 2 Chain Link Fence`, `1 by 2 Chain Link Fence (Left Beam)`,
  `1 by 2 Chain Link Fence (Right Beam)`, `1 by 2 Chain Link Fence Inner Corner`,
  `1 by 2 Chain Link Fence Outer Corner`, `2 by 2 Chain Link Fence`,
  `2 by 2 Chain Link Fence (Left Beam)`, `2 by 2 Chain Link Fence (Right Beam)`,
  `3 by 3 Chain Link Fence`, `3 by 3 Chain Link Fence (Left Beam)`,
  `3 by 3 Chain Link Fence (Right Beam)`, `3 by 3 Chain Link Fence Inner Corner`,
  `3 by 3 Chain Link Fence Outer Corner`, `3 by 1 Chain Link Fence`,
  `3 by 1 Chain Link Fence (Left Beam)`, `3 by 1 Chain Link Fence (Right Beam)`,
  `1 by 2 Chain Link Fence T Junction`, `1 by 2 Chain Link Fence Four Way Junction`,
  `Chain Link Fence T Junction`, `Chain Link Fence Four Way Junction`,
  `3 by 3 Chain Link Fence T Junction`, `3 by 3 Chain Link Fence Four Way Junction`.
- **Column placement:** `ItemChainLinkFence` places the lower and upper cells in one click, facing
  toward the placing player (`placer.getHorizontalFacing().getOpposite()`); breaking either cell
  removes the partner and drops one item. No connectivity, redstone, door or recipe logic.
- **Wide placement:** `ItemChainLinkFenceWide` places the left anchor cell at the clicked position
  and its right-hand partner in one click, facing toward the placing player. Both cells must be
  replaceable, loaded and editable before either is placed. Breaking either cell removes the
  partner and drops one item. No connectivity, redstone, door or recipe logic.
- **2x2 placement:** `ItemChainLinkFence2x2` places the lower-left anchor cell at the clicked
  position plus its lower-right, upper-left and upper-right partners in one click, facing toward
  the placing player. All four cells must be replaceable, loaded and editable before any is placed.
  The four states are set with neighbour notifications suppressed, then neighbours are notified for
  all four cells, so the orphan check never sees a partial panel. Breaking any cell removes the
  other three and drops one item. No connectivity, redstone, door or recipe logic.
- **Column blockstate:** `facing` (north/east/south/west) + `half` (lower/upper). Only the lower
  cell owns the empty render-anchor `TileEntityChainLinkFence`; the upper cell is invisible.
- **Wide blockstate:** `facing` (north/east/south/west) + `side` (left/right). The `left` cell is
  the viewer's left when looking at the panel front and owns `TileEntityChainLinkFence`; the
  `right` cell is its partner and has no tile entity. Meta bit 4 selects `right`.
- **2x2 blockstate:** `facing` (north/east/south/west) + `cell`
  (`lower_left`/`lower_right`/`upper_left`/`upper_right`). Only `lower_left` owns
  `TileEntityChainLinkFence`. Meta bits 2-3 select the cell in that order (`lower_left` = 0).
- **Wide corner placement/state:** `ItemChainLinkFenceWideCorner` uses standard single-block
  ItemBlock placement; each corner is a single cell with only `facing` (meta 0-3) and always owns
  `TileEntityChainLinkFence`. No partner cells or orphan logic are needed.
- **Wide junction placement/state:** the two 1-tall junctions use the same
  `ItemChainLinkFenceWideCorner` / `BlockChainLinkFenceWideCorner` single-cell path and always own
  `TileEntityChainLinkFence`. The 2-tall column junctions use `ItemChainLinkFence` /
  `BlockChainLinkFence` as a lower/upper pair whose lower cell owns the anchor; the 3-tall junctions
  use `ItemChainLinkFence3x3` / `BlockChainLinkFence3x3` as a three-cell CORE/DUMMY stack. Junction
  blockstates add no properties, and items place all cells for their height in one click.
- **3-tall placement:** `ItemChainLinkFence3x3` places all nine 3x3 panel cells (three columns by
  three rows) or the three stacked cells of a corner, junction or 3 by 1 piece in one click, with the CORE at
  the clicked lower-left (3x3 panel) or bottom (corner / 3 by 1) cell and every cell facing toward
  the placing player. All cells must be replaceable, loaded and editable before any is placed.
  DUMMY cells are set first with their `TileEntityChainLinkFencePart` core link, then the CORE cell
  is set, then neighbours are notified for every cell. Breaking any cell removes the rest of the
  piece and drops one item.
- **3-tall blockstate:** `facing` (north/east/south/west) + `part` (`core`/`dummy`); meta bit 4
  selects `dummy`. The CORE owns `TileEntityChainLinkFence` and draws the whole model; each DUMMY
  owns `TileEntityChainLinkFencePart` (registered as `chain_link_fence_part`) remembering the core
  position in NBT key `core`. The cell offsets are derived from the kind shape (9-cell panel grid,
  3-cell stacked corner/junction column or 3-cell 3 by 1 column), so all states fit the four
  metadata bits.
- **Rendering:** `RenderChainLinkFence` draws the static OBJ from `TileEntityChainLinkFence` using
  `Facings.yaw(facing)` and the shared gate texture `chain_link_fence_gate.png`. Column pieces,
  corners and 3 by 1 pieces are drawn centred on their single core cell; wide, 2x2 and 3x3 panel
  pieces are offset toward their right-hand partner columns so the model is centred on the panel
  (half a block for wide/2x2, one block for 3x3; the 3x3 model spans `x -1.5…1.5`, `y 0…3`).
  `RenderChainLinkFenceItem` draws the same OBJs in inventory, hand and ground, normalising each
  model by its bounds and caching by model location.
- **Collision / selection:** column pieces use the per-cell boxes from the Barred Fence layout
  (straight and both beam column panels `z 0.46875…0.53125`; inner L arms `0…0.53125` across one
  axis; outer 1 px edge rims `0…0.0625` × `0…0.53125`), rotated by `FACING` and unioned for the
  outline. Wide, 2x2, 3x3 and 3 by 1 straight/beam panels use the straight thin box in each cell
  (full cell width, `z ±0.03125` from the cell centre), rotated by `FACING`. The 1 by 2 and 3 by 3
  corners use the same inner L arm and outer 1 px edge-rim boxes as the column corners, one block
  tall per cell, rotated by `FACING`. T junctions use a full-width thin run plus a perpendicular
  stem to the facing face (`0…0.53125` on that axis); four-way junctions use crossing full-width
  thin runs through the cell centre (`0…0.53125` on the thin axis, the full cell on the other).
  Each stacked cell of the 2-tall and 3-tall junctions repeats the same junction boxes per block
  of height, rotated by `FACING`.
