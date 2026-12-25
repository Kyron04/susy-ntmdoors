# Razor Wire

Original procedural source for the in-game **Razor Wire** block (`ntmdoors:razor_wire`). The model
and both textures are NTM Doors work released under GPL-3.0-only.

Industrial Renewal's razor wire was visual reference only for the idea of a coiled razor-wire
fence topper. No Industrial Renewal files, geometry or textures were copied or converted; that
project's README is CC BY-NC-SA 4.0 and it ships no `LICENSE` file, so nothing was taken from it.

## Files

| File | Purpose |
|---|---|
| `build_razor_wire.ps1` | Generates the preview OBJ/MTL, Blockbench project and both 16x16 textures from procedural geometry. |
| `render_razor_wire_preview.ps1` | Software-renders `preview_razor_wire.png` from `razor_wire.bbmodel`. The chain-link fence in the tiling panel is preview-only context and is not part of the model. |
| `convert_to_mod.ps1` | Converts the preview OBJ to the runtime NORTH-facing three-group OBJ and copies the two textures into `src/main/resources/assets/ntmdoors/`. |
| `razor_wire_dark.png`, `razor_wire_steel.png` | Original generated 16x16 tiles: dark charcoal coil wire and galvanized silver clips/support frames. |
| `razor_wire.obj`, `razor_wire.mtl`, `razor_wire.bbmodel`, `preview_razor_wire.png` | Preview-space outputs (1 block = 16 px, Y up, front +Z). |

## Geometry

- `Coil_Loops`: a continuous 4-turn octagonal helix along X with a 4 px pitch. Each turn has 8 dark
  0.5 px bars and advances 0.5 px along X per octagon side. Turn 1 starts at x = -8 px and turn 4
  ends at x = +8 px, so a same-facing neighbour block picks the wire up at the shared face and the
  coil runs unbroken across a row.
- `Razor_Clips`: 24 flat two-sided silver clip plates per turn (96 clips total, 1.1 px radial),
  oriented across the slanted wire tangent.
- `Support_Frames`: two Y-shaped tripod end frames at x = +/-8 px (post plus two 22.5-degree arms).
  The incoming frame (x = -8) is always drawn; the outgoing frame (x = +8) is a separate runtime
  group that is hidden when the next same-facing Razor Wire continues the coil.
- 648 triangles total. The runtime OBJ merges the preview groups into `Coil_Loops` (384 faces, dark
  texture), `Razor_Detail` (228 faces, clips and incoming Y frame, steel texture) and `End_Frame`
  (36 faces, outgoing Y frame, steel texture).
- Runtime conversion mirrors the preview axes to the NORTH-facing block convention: X = -x, Y = y,
  Z = -z. The outgoing wire end therefore leaves through local -X, which `BlockRazorWire.outgoing`
  rotates with the block facing.

## Rebuild

From the repository root:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art\razor-wire\build_razor_wire.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File source-art\razor-wire\render_razor_wire_preview.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File source-art\razor-wire\convert_to_mod.ps1
```

## In-game wiring

`BlockRazorWire`, `ItemRazorWire`, `TileEntityRazorWire`, `RenderRazorWire` and
`RenderRazorWireItem` render the runtime OBJ. The block rotates four ways horizontally with the
player. It has no collision box, so players can walk straight through the wire; living entities
inside are caught like cobweb (`setInWeb`, 25% horizontal speed and damped jumping), and touching
it deals 5.0 damage (2.5 hearts) with the cactus damage source. Its selection outline matches
vanilla cactus. The block is appended after the QE Sliding Door (3x3), sits at the bottom of the
creative tab after the Deco Vent, and has no crafting recipe.
