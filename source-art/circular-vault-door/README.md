# Bank Vault Door - Blockout Export

**Source:** local `vault-door/preview/index.html` design sketch (external to this repo), at the
2.5125 hardware hinge, 5.025 park, 1.7875 door centre (0.75 assembly scale about the base plane).
**Export:** `window.vault.exportOBJ('circular_vault_door_blockout')` from that sketch.

## Files

| File | Purpose |
|---|---|
| `circular_vault_door_blockout.bbmodel` | native Blockbench 5 project; `free` format, 5 meshes, pivots set, four textures embedded; **34,772 faces** including the 5x5 doorway bulkhead, straight 3x3 opening, parking opening and cut door base |
| `vault_steel.png`, `wheel_steel.png`, `rail_outer.png`, `rail_inner.png` | 512×512 per-group textures embedded in the Blockbench project; `vault_steel.png` is shared by the door panel and backplate/frame; the rails use medium-grey outer beds/flanges and darker inner heads with opaque noise |
| `bbmodel_to_mod_obj.ps1` | exports the five groups to the shipped mod OBJ at 1/16 scale, 180° Y rotation and flipped V coordinates |
| `README.md`, `texture-manifest.md` | source notes and the final atlas plan |

## Groups

| Group | Contents | Animation |
|---|---|---|
| `Frame` | sharp rectangular 3×3 doorway, hinge post/web/rings, **5×5×1 bulkhead wall** | static |
| `Door` | disc, face plates, bars, bolt blocks, guard, back boltwork, hinge barrels, carriage, flat base cap | −180° swing about hinge |
| `Wheel` | central wheel, spokes, hub | 360° spin, then rides the door |
| `RailOuter` | three floor rail beds and outer flanges; medium grey with opaque noise | static |
| `RailInner` | three floor rail heads/grooves; darker grey with opaque noise | static |

The carriage remains inside `Door`; it is deliberately **not** clipped at the door base.
The old 15-wide facade plate is still excluded from export.

## Bounds (blocks)

```text
x -5.971 .. 2.500
y 0.000 .. 5.000
z -4.508 .. 0.498
```

- The bulkhead is a **5×5 doorway wall** at `x −2.5…2.5, y 0…5, z −0.5…0.5`. The parking-side backplate and the top cell row were removed, so the parked leaf sits in open space.
- The **3×3 doorway is cut straight through the wall** with sharp top corners; the old arch liner and separate threshold slab are gone. Nothing protrudes behind the backplate, so blocks can be placed flush against `z = −0.5`.
- Door world bounds after the cut: `x −2.809…2.269, y 0.015…4.056, z −1.800…0.030` (the 4.5-wide leaf plus its face hardware and hinge barrels).
- Door world minimum y is the carriage (0.015); the leaf itself starts at **0.10**.
- The hazard floor arc was removed; only the three rails and their beds remain.

## Blockbench state

- Format: `free` (Generic Model), 16 units per block, 512×512 textures.
- Four embedded textures: a shared medium steel grey `vault_steel.png` for the door panel and backplate/frame, polished `wheel_steel.png`, and medium/dark two-tone `rail_outer.png` / `rail_inner.png`. The door and backplate steel has very faint brushed grain and no obvious noise.
- UVs are **per-face tangent-plane projected at 16 px/block** (1 Blockbench unit = 1 px on the 512 texture): the 5×5 wall occupies 80×80 px and the 4.5-block door face occupies 72×72 px. Slanted and curved triangles get their own local basis, so they no longer stretch; adjacent triangles can meet at slightly different orientations, which the uniform steel hides.
- This is still a placeholder mapping: front/back and adjacent surfaces overlap in UV. The final packed atlas with unique islands is a separate pass.
- Pivots are stored in the mesh origins and vertices are offset to keep the model in place:
  - `Door` origin: `(40.2, 28.6, 16.8)` units = `(2.5125, 1.7875, 1.05)` blocks (hinge axis).
  - `Wheel` origin: `(0, 28.6, 29.44)` units = `(0, 1.7875, 1.84)` blocks (wheel centre).
  - `Frame` / `RailOuter` / `RailInner`: origin `(0, 0, 0)`.
- Door leaf is clipped at `y = 0.10` with a flat cap and a dark base plate. The twin feet from the earlier pass were removed after the 0.75-scale review; the base stays flat and clean from the side. The generated cap is clipped to the 4.5-wide leaf, not the old 6-block chord.
- Bulkhead wall is a coarse extruded 5×5 plate with a straight 3×3 opening and sharp top corners. The parking backplate, top row, arch liner and separate threshold are intentionally absent.

## Known cleanup before the final asset

1. **Decimate/rebuild** from ~34.8k faces to the 500–700 quad budget (the preview is a design render, not a game mesh).
2. ~~Cut the flat base at y=0.10 and cap it~~ — done.
3. ~~Extend the bulkhead wall to the parking side~~ — removed again; the 5×5 doorway wall is the final blockout shape.
4. **Re-UV and paint** the 512 atlas at 16 px/block from `texture-manifest.md`; the current per-face projected UVs are correctly dense but overlap, so final unique islands and painting are still pending.
5. **Split/keep** `Door` and `Wheel`; the carriage stays in `Door`. For animation the Wheel must inherit the door swing in addition to its spin, or be parented under the door in the final rig.

## DoorDecl target

- Footprint: 5×5 doorway wall (25 cells) only. The former parking backplate, removed top row and rail floor have no door cells, so normal blocks can be placed there; the moving leaf still guards its sweep while open or moving.
- `times(200, 200)`: wheel 0–0.3 (60t), door 0.3–1.0 (140t).
- Hinge (2.5125, 1.7875, mid-z); collision box with 8 splits; `renderRadius(11)`.
- `Door` −180°, `Wheel` 360° then −180°.
