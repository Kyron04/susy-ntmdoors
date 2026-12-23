# Chain Link Fence Gate

Original NTM Doors model, authored in the standalone preview workshop and converted to a
Blockbench 5 Generic Model (`free`) for texturing. The 1 × 2 panel was refined against a public
Fence Depot temporary chain-link gate product reference (round tubular frame, central crossbar,
flat inner tension bars, fine woven diamond mesh and left-side hinges). No third-party model or
texture assets are used.

Both Chain Link Fence Gate sizes opt into `.linkAdjacent().mirrorLinkedHinges()`: adjacent gates
of the same facing and form (normal, locked or security) link into one row, open and close
together, and pair into mirrored double doors whose leaves hinge on the outer edges and meet in
the middle, with an odd leftover keeping its normal hinge. The runtime logic and verification live
with the fence set in `source-art/chain-link-fence/`.

## Files

| File | Purpose |
|---|---|
| `chain_link_gate.bbmodel` | Blockbench 5 Generic Model source: 2 native cubes + 122 smooth meshes (124 elements), 6 nested groups, 1 embedded 16×16 texture, static (no animations) |
| `chain_link_gate.obj` | Closed-pose workshop OBJ export (124 objects, 15,032 triangles) |
| `chain_link_steel.png` | 16×16 dark silver galvanized-noise texture (base RGB 112/120/130 with ±5 per-pixel grain) |
| `obj_to_mod_obj.ps1` | Converts the workshop OBJ to the runtime door OBJ and copies the runtime texture |
| `preview_panel.png` | Workshop capture of the refined panel |

Generated runtime assets (written by the script):

| Runtime asset | Contents |
|---|---|
| `models/doors/chain_link_fence_gate.obj` | Door-local OBJ with one group `Leaf` (all 124 source objects merged); 15,032 triangles, 15,142 position+UV vertices |
| `textures/models/doors/chain_link_fence_gate.png` | Runtime copy of the 16×16 dark silver noise texture |

## Blockbench source

- **Scale and bounds:** 16 Blockbench units = 1 block; 1 workshop pixel = 1 unit. Bounds are
  `x -8…8`, `y 0…32`, `z -0.75…0.75` units → **1 × 2 × 0.09375 blocks**. Floor is `y = 0`;
  preview front is `+Z`.
- **Root pivot:** `ChainLinkGate` origin `(-7.25, 0, 0)` units — the left hinge barrel axis in the
  panel plane (`z = 0`).
- **Hierarchy:**
  - `ChainLinkGate` → `ChainLinkFence_Frame` (7 elements), `ChainLinkFence_Hinges` (2),
    `ChainLinkFence_Lattice` → `Lattice_Wires` (30), `Lattice_Knuckles` (85).
  - `ChainLinkFence_Frame`: 4 round frame tubes (`Frame_Left/Right/Top/Bottom`), round
    `Middle_Bar`, flat native cubes `Tension_Bar_Left/Right`.
  - `ChainLinkFence_Hinges`: `Hinge_Upper_Barrel`, `Hinge_Lower_Barrel` on the left rail at
    `x = -7.25 px`, `z = 0`, centres `y = 28 / 4 px`, radius `0.75 px`, height `3 px`.
  - `Lattice_Wires`: 15 rise + 15 fall wire strands (`1.2` slope, 3 px intercept pitch, 0.3 px
    wires, slight z offset for the two woven families).
  - `Lattice_Knuckles`: 85 alternating flattened torus loops at wire crossings.
- **Elements:** 2 native cubes (tension bars) + 122 smooth meshes (96 cylinder triangles per
  round tube, wire boxes, knuckle toruses). See
  `ntmdoors-preview/chain-link-gate-blockbench/README.md` for the full Blockbench breakdown.
- **Texture:** one embedded 16×16 dark silver noise map `chain_link_steel.png` with `repeat`
  wrapping and planar world-space UVs (1 Blockbench unit = 1 texel, offset +64 texels).

## Conversion to mod space

`obj_to_mod_obj.ps1` converts positions from preview blocks to door-local blocks:

```text
X = -x
Y =  y
Z = -z
```

The 180° Y rotation maps preview `+Z` front to runtime NORTH (`-Z`) front; the preview pivot
`(-7.25 px, 0, 0)` becomes runtime raw pivot `(0.453125, 0, 0)`. No model offset is applied, so
the closed panel is centred in its cell like the Barred Gate and fence panels.

- Raw runtime bounds: `x -0.5…0.5`, `y 0…2`, `z -0.046875…0.046875` (frame tubes `z ±0.03125`,
  tension bars `z ±0.025`, wires/knuckles about `z ±0.016`, hinge barrels `z ±0.046875`).
- The script merges all 124 source objects into one runtime group `Leaf` and recomputes
  16 px/block planar UVs from the preview positions (dominant-axis projection), writing
  `V = 1 - v` for `ObjModel`'s `1 - v` convention.
- It validates the 124 object names, `SteelLight` material, 15,032 triangles, 16×16 texture and
  converted bounds before writing. Runtime size is 1,253,341 bytes.

Rebuild straight to the runtime asset tree:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art/chain-link-fence-gate/obj_to_mod_obj.ps1
```

To refresh `chain_link_gate.obj` from the preview workshop, run `await NTM.exportOBJ('chain_link_gate')`,
copy `ntmdoors-preview/exports/chain_link_gate.obj` here (and the updated `chain_link_steel.png`),
and rerun the converter. The Blockbench project is rebuilt by
`ntmdoors-preview/chain-link-gate-blockbench/obj_to_bbmodel.ps1`.

## Mod declaration

`DoorDecls.CHAIN_LINK_FENCE_GATE` (`ntmdoors:chain_link_fence_gate`) is registered through
`DoorDecls.regLatest(...)` and listed in `DoorDecls.LATEST`. `ModContent.LATEST_DOORS` expands it
into normal, locked and security forms in that order and registers them after the barred fence
blocks/items, so every previously saved numeric block and item ID (including the fences) keeps
its position.

- **Display name:** `Chain Link Fence Gate` (lang keys `tile.ntmdoors.chain_link_fence_gate`,
  `_locked`, `_security`).
- **Footprint:** 1 wide × 2 tall (`footprint(0, 0, 0, 1, 0, 0)`), 1 block deep; centred, no offset.
- **Behaviour/animation:** 30-tick open/close, strength 8 / resistance 1200,
  `PartAnim.rotate(90, 0, 1, 0, 0.453125, 0, 0, 0F, 1F)` on `Leaf` — the same inward 90° swing on
  the same panel-plane hinge axis as the Barred Gate. The shared short `door_chain_link_gate` rattle
  cue (`source-art/chain-link-gate-audio/`) plays at the start of both opening and closing; no
  dedicated per-gate cue and no crafting recipe yet.
- **Collision:** one moving box for group `Leaf` in raw model coordinates:
  `(-0.5, 0, -0.046875)…(0.5, 2, 0.046875)`, with `collisionSplits(8)`. There are no static
  `open(...)` boxes because the whole frame, mesh, hinges and knuckles move together.
