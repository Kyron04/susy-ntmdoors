# 3 by 1 Chain Link Fence Gate

Original NTM Doors gate model for the big fence sets. It extends the 1 × 2 Chain Link Fence Gate
design to three blocks tall: round 1 px tubular steel frame with welded square corners, two round
horizontal middle crossbars, flat inner tension bars, fine woven diamond chain-link lattice with
knuckle loops, and three left-side hinge barrels centred on the panel plane. No third-party model
or texture assets are used.

Both Chain Link Fence Gate sizes opt into `.linkAdjacent().mirrorLinkedHinges()`: adjacent 3 by 1
gates of the same facing and form (normal, locked or security) link into one row, open and close
together, and pair into mirrored double doors whose leaves hinge on the outer edges and meet in
the middle, with an odd leftover keeping its normal hinge. The runtime logic and verification live
with the fence set in `source-art/chain-link-fence/`.

## Files

| File | Purpose |
|---|---|
| `workshop_model_chain_link_gate_3x1.js` | Snapshot of the preview-workshop source that builds the 3 × 1 px-accurate panel (`NTM.exportOBJ('chain_link_gate_3x1')`) |
| `chain_link_gate_3x1.obj` | Closed-pose workshop OBJ export (192 objects, 24,360 triangles; bounds `x -0.5…0.5`, `y 0…3`, `z -0.046875…0.046875` blocks) |
| `chain_link_steel.png` | Shared 16 × 16 dark silver galvanized-noise texture (base RGB 112/120/130 ±5 grain), identical to the 1 × 2 gate texture |
| `obj_to_mod_obj.ps1` | Converts the workshop OBJ into the runtime door OBJ and validates counts, material, triangles and bounds |
| `preview_panel.png` | Workshop capture of the 3 × 1 gate panel |

Generated runtime assets (written by the script):

| Runtime asset | Contents |
|---|---|
| `models/doors/chain_link_fence_gate_3x1.obj` | Door-local OBJ with one group `Leaf` (all 192 source objects merged); 24,360 triangles, 24,418 position+UV vertices, 2,089,526 bytes |
| `textures/models/doors/chain_link_fence_gate.png` | Runtime copy of the shared 16 × 16 dark silver texture (the 1 × 2 gate's existing texture) |

## Geometry

All dimensions are preview pixels (1 block = 16 px, floor `y = 0`, front `+Z`, 1 px tube radius
0.5 px):

- **Frame:** 16 × 48 px outer, 1 px round tubes. Vertical rails at `x = ±7.5 px` are 48 px tall
  (centre `y = 24 px`); top/bottom rails are 15 px long at `y = 47.5 / 0.5 px`.
- **Middle crossbars:** two round 0.9 px tubes (radius 0.45 px) spanning `x -7…7` at `y = 16` and
  `y = 32 px` (`Middle_Bar_Lower`, `Middle_Bar_Upper`), dividing the leaf into three 16 px bands.
- **Tension bars:** flat 0.45 × 0.8 px bars at `x -7…-6.55` and `6.55…7 px`, `y 1…47 px`.
- **Lattice:** woven diamond mesh in `x -6.55…6.55`, `y 1…47 px` with 1.2 slope, 3 px intercept
  pitch (`intercepts 24 + 3k`, `k -10…10`), 0.3 px wires on two z offsets (`+0.10 / -0.10 px`),
  21 rise + 21 fall wire strands and 139 alternating knuckle loops.
- **Hinges:** three 1.5 px diameter barrels (radius 0.75 px, 3 px long) on the left rail at
  `x = -7.25 px`, `z = 0`, centred at `y = 44 / 24 / 4 px` (`Hinge_Upper_Barrel`,
  `Hinge_Middle_Barrel`, `Hinge_Lower_Barrel`).
- **Source objects:** 4 frame tubes + 2 middle bars + 2 tension bars + 3 hinge barrels + 21 rise
  wires + 21 fall wires + 139 knuckles = 192 objects; 24,360 triangles.
- **Preview bounds:** `x -8…8 px`, `y 0…48 px`, `z -0.75…0.75 px` → `1 × 3 × 0.09375` blocks.

## Conversion to mod space

`obj_to_mod_obj.ps1` uses the same transform as the other doors/fences:

```text
X = -x
Y =  y
Z = -z
```

The 180° Y rotation turns preview `+Z` front into runtime NORTH (`-Z`) front. The preview hinge
axis at `x = -7.25 px, z = 0` becomes runtime raw pivot `(0.453125, 0, 0)` in the panel plane. No
model offset is applied, so the closed panel is centred in its cell like the other gates and fence
panels. All 192 source objects merge into one runtime group `Leaf`; UVs are recomputed as
16 px/block planar projection with `V = 1 - v` for `ObjModel`. The script validates the expected
192 object names, `ChainLinkSilver` material, 24,360 triangles, the 16 × 16 texture and converted
bounds `x -0.5…0.5`, `y 0…3`, `z -0.046875…0.046875` before writing.

Rebuild straight to the runtime asset tree:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art/chain-link-fence-gate-3x1/obj_to_mod_obj.ps1
```

To refresh `chain_link_gate_3x1.obj` from the preview workshop, temporarily load
`workshop_model_chain_link_gate_3x1.js` as the preview `model.js`, run
`await NTM.exportOBJ('chain_link_gate_3x1')`, copy the export here and rerun the converter.

## Mod declaration

`DoorDecls.CHAIN_LINK_FENCE_GATE_3X1` (`ntmdoors:chain_link_fence_gate_3x1`) is registered through
`DoorDecls.regAfterFences(...)` and listed in `DoorDecls.AFTER_FENCES`. `ModContent.AFTER_FENCE_DOORS`
expands it into normal, locked and security forms in that order and registers them after every
older block and item (including all chain-link fences and the 1 × 2 gate), so every previously
saved numeric block and item ID keeps its position.

- **Display names:** `3 by 1 Chain Link Fence Gate` (lang keys `tile.ntmdoors.chain_link_fence_gate_3x1`,
  `_locked`, `_security`).
- **Footprint:** 1 wide × 3 tall (`footprint(0, 0, 0, 2, 0, 0)`), 1 block deep; centred, no model
  offset.
- **Behaviour/animation:** 30-tick open/close, strength 8 / resistance 1200,
  `PartAnim.rotate(90, 0, 1, 0, 0.453125, 0, 0, 0F, 1F)` on `Leaf` — the same inward 90° swing on
  the same panel-plane hinge axis as the 1 × 2 gate and Barred Gate. The shared short
  `door_chain_link_gate` rattle cue (`source-art/chain-link-gate-audio/`) plays at the start of both
  opening and closing; no dedicated per-gate cue and no crafting recipe yet.
- **Collision:** one moving box for group `Leaf` in raw model coordinates:
  `(-0.5, 0, -0.046875)…(0.5, 3, 0.046875)`, with `collisionSplits(12)` and 12 box slices.
- **Texture:** reuses `textures/models/doors/chain_link_fence_gate.png`.
