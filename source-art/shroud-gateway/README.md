# Shroud Tech Artificial Gateway

**Source:** local `ntmdoors-preview/gateway-blockbench/shroud_gateway_blockout.bbmodel`
(Blockbench 5, `free` format, 16 units per block). The project is a 3×3×1 gateway
with a clear 1×2 central doorway and a 270-degree ring.

## Files

| File | Purpose |
|---|---|
| `shroud_gateway_blockout.bbmodel` | Source project; 41 meshes + 18 hazard cubes, 2 injector groups |
| `gateway_*.png` | The six 16×16 / 32×32 source textures embedded in the project |
| `generate_textures.ps1` | Rebuilds the six placeholder textures deterministically |
| `gateway_energy_field.png` | 256×256 green wisp texture used by the model's ring segments |
| `generate_energy_texture.ps1` | Recolours the grill field map into the green energy texture |
| `audio/` | Source charge, thunder and portal clips, generated hum/bass-drop Oggs and `convert_audio.ps1` |
| `bbmodel_to_mod_obj.ps1` | Exports the mod OBJ plus the generated energy/field groups |
| `README.md` | Source notes and export contract |

The shipped assets are `assets/ntmdoors/models/doors/shroud_gateway.obj` and the
`shroud_gateway_*.png` textures under `assets/ntmdoors/textures/models/doors/`.

## Groups

| Group | Contents | Animation |
|---|---|---|
| `Frame` | door frame, ring, webs, beams, feet, supports, braces | static |
| `Hazard` | 18 black/yellow base trim segments | static |
| `Steel` | top rails and other bright steel details | static |
| `SteelDark` | ring rail, groove, threshold and dark steel details | static |
| `Glass` | two curved side windows | static |
| `InjectorLeftBody/Panel/Core/Cap` | left injector assembly | slides down 0.36 block |
| `InjectorRightBody/Panel/Core/Cap` | right injector assembly | slides down 0.36 block |
| `EnergyRight0…23`, `EnergyLeft0…23` | 24 ring segments per side, matching the glass arc radii | shown bottom-to-top with the ring fill |
| `Field` | one plane at the frame threshold, spanning the 1×2 opening | solid black with a pure white outline; walking into the open field triggers the Stasis transit |

The doorway field plane is part of the model, so its position is fixed to the frame. The black fill,
white outline and moving reveal are added by the client renderer.

The injector groups are the only moving model parts. The ring energy is real
segmented model geometry generated into the OBJ at the same coordinates as the
glass: the ring fills from 0.08 to 0.48, the injectors seat from 0.50 to 0.70, and
the doorway field materializes from 0.73 to 0.95. The field is a model plane at
the frame threshold, rendered as solid black with a pure white outline. The field is a
walk-through Stasis portal: entering the fully open threshold triggers the same fade transit as the
Void Doors, and the white Void Exit Door returns the player outside the gateway. Activation audio
uses timed cues plus a client-side open hum; redstone/security behavior beyond the shared door
framework is not implemented yet.

## Audio

`audio/` contains the source clips used by the preview plus the generated hum and
bass drop:

- `blackmesa-charge.wav` — Black Mesa charge; converted to `door_shroud_charge.ogg`
  and, reversed, `door_shroud_charge_down.ogg`.
- `blackmesa-thunder.wav` — Black Mesa thunder; converted to `door_shroud_thunder.ogg`.
- `portal-open.mp3` — portal opening; converted to `door_shroud_portal.ogg` and,
  reversed, `door_shroud_portal_close.ogg`.
- `door_shroud_hum.ogg` — 4-second looping portal hum, synthesised by
  `convert_audio.ps1`.
- `door_shroud_bass_drop.ogg` — 1.4-second bass drop, synthesised by
  `convert_audio.ps1`.

`convert_audio.ps1` rebuilds every runtime clip. The opening beep reuses the existing
Thermite Charge beep. The runtime cues are timed to the open fraction in
`DoorDecls.SHROUD_GATEWAY`: beep at tick 0, charge at 13, bass drop and thunder at 77,
portal at 117, and the client starts the hum once the door reaches OPEN. Closing plays
the reversed portal at tick 7 and the reversed charge at 73.

## Coordinates and orientation

- Blockbench coordinates are divided by 16. X and Z are negated so the source
  front (+Z) becomes the door's front (-Z); Y stays up.
- The OBJ bounds before the `DoorDecl.modelOffset` are
  `x -1.39…1.39, y 0…2.89, z -0.134…0.5` blocks.
- `DoorDecl.modelOffset(0, 0, -0.183)` centres the 1-deep model in its cell.
- Door footprint: 3×3×1, `.footprint(-1, 1, 0, 2, 0, 0)`.
- The ring collision is a stack of 18 AABBs over its 270-degree band; the lower
  90-degree gap and the 1×2 doorway remain clear.

## Textures

- `gateway_frame_dark.png` — 16×16 dark grey frame grain.
- `gateway_hazard.png` — 32×32 black/yellow 45-degree caution trim.
- `gateway_steel.png` / `gateway_steel_dark.png` — 16×16 steel noise.
- `gateway_glass.png` — 16×16 translucent blue placeholder.
- `gateway_energy.png` — 16×16 green energy placeholder.

The source model uses world-space UVs with repeat wrapping. The OBJ exporter
preserves those UVs; the door's per-group textures are bound by `DoorDecl`.

## Rebuild

```powershell
powershell -ExecutionPolicy Bypass -File source-art/shroud-gateway/generate_textures.ps1
powershell -ExecutionPolicy Bypass -File source-art/shroud-gateway/bbmodel_to_mod_obj.ps1
```

Then copy the six `gateway_*.png` files to
`src/main/resources/assets/ntmdoors/textures/models/doors/` with the
`shroud_gateway_*` names listed above.
