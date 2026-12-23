# Barred Gate

Original NTM Doors model. The 1 × 2 barred prison-door leaf was authored in the standalone preview
workshop (`ntmdoors-preview/model.js`), converted to a Blockbench 5 Generic Model (`free`) project,
and exported from its closed pose for the mod converter. No third-party model or texture assets are
used; the supplied open/close audio clip is documented under [Audio](#audio).

## Files

| File | Purpose |
|---|---|
| `barred_gate.bbmodel` | Blockbench 5 Generic Model source: 23 native cubes + 8 smooth meshes (31 elements, 5 nested groups), 2 embedded 16×16 textures, `Door_Open` animation |
| `prison_door.obj` | Closed-pose workshop OBJ export (31 objects, 1256 vertices, 724 triangles) |
| `barred_gate.png` | 16×16 near-black subtle-noise map (base RGB 20/20/22 with ±4 per-pixel luminance grain) |
| `barred_gate_keyhole.png` | 16×16 solid black keyhole map (RGB 7/9/12, matching the preview `Black` material) |
| `workshop_obj_to_mod_obj.ps1` | Converts the workshop OBJ into the runtime OBJ and writes the runtime textures |
| `audio/steal-bar-door-close.mp3` | Supplied open/close clip (5.73 s stereo mp3; 2.125 s leading silence, 2.50 s active cue, 1.10 s trailing silence) |
| `audio/convert_audio.ps1` | Trims and converts the mp3 to the runtime mono Ogg Vorbis cue |

Generated runtime assets (written by the script):

| Runtime asset | Contents |
|---|---|
| `models/doors/barred_gate.obj` | Door-local OBJ with groups `Leaf` (27 objects, 572 triangles) and `Keyhole` (4 objects, 152 triangles); 888 position+UV vertices, 724 triangles total |
| `textures/models/doors/barred_gate.png` | Default texture for `Leaf` (and the door's base texture) |
| `textures/models/doors/barred_gate_keyhole.png` | Per-group texture for `Keyhole` via `DoorDecl.partTexture(...)` |
| `sounds/doors/door_barred_gate.ogg` | 2.64 s mono 44.1 kHz Ogg Vorbis open/close cue (trimmed 2.08–4.72 s of the supplied mp3, fades at both ends) |

## Blockbench source

- **Scale and bounds:** 16 Blockbench units = 1 block. Bounds are `x -8…8`, `y 0…32`,
  `z -0.75…0.75` units → **1 × 2 × 0.09375 blocks**. Floor is `y = 0`; preview front is `+Z`.
- **Hierarchy:** `PrisonDoor_Leaf` (origin/pivot `(-7.25, 0, 0)` units — the left hinge axis in the
  panel plane) →
  - `PrisonDoor_Frame`: five 1 px cube pieces wrapping the 16 × 32 px perimeter; the right rail is
    split around the plate.
  - `PrisonDoor_Bars`: 3 vertical bars + 3 horizontal crossbars forming a 4 × 4 lattice; the
    crossings interpenetrate and the bar ends meet the frame.
  - `PrisonDoor_Plate`: core sheet + front/back face layers leaving a recessed keyhole window,
    four smooth-mesh bolts, and the recessed keyhole (smooth-mesh round tops + cube slots).
  - `PrisonDoor_Hinges`: upper and lower 16-segment smooth-mesh barrels on the left hinge axis,
    centred on the panel plane (`z = 0`) so the leaf spins on its axis without shifting ahead of
    the frame/bars.
- **Elements:** 23 native cubes and 8 smooth meshes (528 mesh vertices, 448 mesh triangles); with
  the cube faces the project totals 724 triangles.
- **Animation:** `Door_Open` rotates group `PrisonDoor_Leaf` from `0°` to `+90°` around Y (inward),
  with `hold` looping, 2.0 s length and 24 fps snapping. Fourteen linear rotation keys: 0° at
  `0.0 s` and `0.5 s`, then 12 keys every 0.125 s following an ease-in-out curve to 90° at `2.0 s`.
  This matches the preview's 0.6 s delay + 1.5 s ease-in-out, quantised to 24 fps frames.
- **Textures:** both 16×16 maps are embedded with repeat wrapping. `prison_door_black.png` (source
  copy `barred_gate.png`) is used by the `PrisonBlack` material on the frame, bars, plate, bolts
  and hinges. `prison_door_keyhole_black.png` (source copy `barred_gate_keyhole.png`) is the solid
  RGB 7/9/12 map used by the `Black` material on the keyhole round tops and slots.

## Conversion to mod space

`workshop_obj_to_mod_obj.ps1` converts positions from preview blocks to door-local blocks:

```text
X = -x
Y =  y
Z = -z
```

The 180° Y rotation turns the preview `+Z` front into the mod's NORTH (`-Z`) front and maps the
left hinge axis to the door-local right-side pivot:

- preview pivot `(-7.25 px, 0, 0 px)` = `(-0.453125, 0, 0)` blocks →
  runtime raw pivot `(0.453125, 0, 0)` blocks;
- raw runtime bounds: `x -0.5…0.5`, `y 0…2`, `z -0.046875…0.046875` (the 1 px body/plate spans
  `z -0.03125…0.03125`; bolts reach `±0.040625`; hinge barrels are centred on the panel plane at
  `z ±0.046875`).

`DoorDecls.BARRED_GATE` applies **no model offset**: the raw coordinates above are already centred
on the cell, so the closed 1 px leaf body spans `z -0.03125…0.03125` in the same depth plane as the
Barred Fence pieces (bolts reach `z ±0.040625` and the hinge barrels `z ±0.046875`). The +90° hinge
rotation spins the whole leaf inward around `(0.453125, 0, 0)` — the hinge barrel axis lies in the
leaf panel plane, so the leaf does not slide sideways ahead of the bars/fence plane while turning.
At full open the leaf occupies `x 0.40625…0.5`, `z -0.046875…0.953125`, entirely inside the gate's
cell width, with the moving collision box following the same transform (the free edge reaches
`0.453125` blocks behind the core cell's back face at `z = 0.5`).

OBJ groups and runtime textures:

| OBJ group | Preview objects | Runtime texture | Animated |
|---|---|---|---|
| `Leaf` | all 27 `PrisonBlack` objects: frame, bars, plate, bolts and hinge barrels | `barred_gate.png` (default) | +90° Y hinge swing about `(0.453125, 0, 0)` |
| `Keyhole` | the 4 `Black` objects: `Plate_Keyhole_Front_Top`, `Plate_Keyhole_Front_Slot`, `Plate_Keyhole_Back_Top`, `Plate_Keyhole_Back_Slot` | `barred_gate_keyhole.png` via `partTexture` | same +90° Y hinge swing |

Workshop UVs are already planar block-space coordinates at 16 px/block with repeat wrapping; the
script keeps U unchanged and writes `V = 1 - v` for `ObjModel`'s `1 - v` sampling convention, so
the textures land in the same orientation as the preview. The converter validates the 31 source
objects and materials, the 724-triangle count, both 16×16 textures (including every keyhole pixel
being opaque RGB 7/9/12), and the converted `Leaf`/`Keyhole` bounds before writing.

Rebuild straight to the runtime asset tree:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art/barred-gate/workshop_obj_to_mod_obj.ps1
```

To refresh `prison_door.obj` from the preview workshop, run `NTM.door.set(0)` and
`await NTM.exportOBJ('prison_door')`, then copy `ntmdoors-preview/exports/prison_door.obj` here
and rerun the converter.

## Audio

`audio/steal-bar-door-close.mp3` was supplied to the project by the project owner for the Barred
Gate's opening and closing cue. The source is 5.73 s stereo 44.1 kHz at 128 kb/s with 2.125 s of
leading silence and 1.10 s of trailing silence. `audio/convert_audio.ps1` trims the active cue to
2.08–4.72 s (2.64 s), applies a 10 ms fade-in and 60 ms fade-out, and writes mono 44.1 kHz Ogg
Vorbis (`-q:a 4`) to `sounds/doors/door_barred_gate.ogg`. The sound event `door_barred_gate` is
registered last in `DoorDecl.ALL_SOUNDS` so existing sound registry IDs keep their positions.

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art/barred-gate/audio/convert_audio.ps1
```

No separate license text or creator credit for the mp3 is recorded in the repository; see
`NOTICE` and `docs/licensing.md` for its attribution status.

## Mod declaration

`DoorDecls.BARRED_GATE` (`ntmdoors:barred_gate`) is registered through `DoorDecls.regNewest(...)`
and listed in `DoorDecls.NEWEST` immediately after `HIDDEN_DOOR`. `ModContent` expands `NEWEST`
per declaration into normal, locked and security forms, so Hidden Door keeps its existing three
numeric block and item IDs and Barred Gate's three forms append after them.

- **Display name:** `Barred Gate` (lang keys `tile.ntmdoors.barred_gate`, `_locked`, `_security`).
- **Footprint:** 1 wide × 2 tall (`footprint(0, 0, 0, 1, 0, 0)`), 1 block deep.
- **Behaviour:** 30-tick open/close, strength 8 / resistance 1200, dedicated `door_barred_gate`
  cue played at the start of both opening and closing (`sounds(SND_BARRED_GATE, null, null)`), no
  crafting recipe.
- **Collision:** one moving box for group `Leaf` in raw model coordinates:
  `(-0.5, 0, -0.046875)…(0.5, 2, 0.046875)`, with `collisionSplits(8)`. There are no static
  `open(...)` frame boxes because the entire thin frame is part of the moving leaf.
- **Animation:** `PartAnim.rotate(90, 0, 1, 0, 0.453125, 0, 0, 0F, 1F)` on both `Leaf` and
  `Keyhole`; `PartAnim.progress` applies smoothstep easing across the 30-tick open and close.
