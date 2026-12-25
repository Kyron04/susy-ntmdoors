# Vent Hatch Source Art

Source model and textures for the **Vent** door (`ntmdoors:vent`). The vent is registered in
normal, locked and security forms with the tooltip `Pretty sus` and can be placed on walls, floors
and ceilings; the model is converted to the runtime door assets by `obj_to_mod_obj.ps1`, and the
open/close cue is built by `audio/build_vent_audio.ps1` from the Water Door's pre-move lever sound
(no motor loop).

## Preview

The checked-in captures below are earlier review previews from before the flat-grey grille, dark
matte housing and 90-degree swing. The preview script and generated textures now use the current
finish and pose.

Closed:

![Vent closed](preview_closed.png)

Open:

![Vent open](preview_open.png)

## Model notes

- **Size:** 1 x 1 block wall frame, 0.09 block front depth. No rear duct housing behind the
  grille; the thin wall sheet/backdrop is preview-only.
- **Orientation:** wall plane `z = 0`, front faces `+Z`, bottom at `y = 0`.
- **Opening:** wider 0.89 x 0.89 frame opening (`x -0.445..0.445`, `y 0.055..0.945`), with a
  0.82-block-wide clear grille span.
- **Grille:** separate `Vent_Grille` group with its pivot at the left edge
  `(-0.435, 0.50, 0.110)`. It swings outward on the vertical hinge axis; the open pose uses
  `rotation.y = -Math.PI / 2` (90 degrees) so the grille stays inside its own block cell and does
  not clip into a neighbouring block. The checked-in `preview_open.png` is the earlier 102-degree
  review capture.
- **Louvers:** seven thin angled horizontal bars spanning the full 0.82-block inner width and
  connecting into both door stiles.
- **Groups in the OBJ:** `Vent_Frame_*`, `Vent_Hinge*`, `Vent_LatchPlate` and the moving
  `Vent_Grille_*` parts (stiles, rails, seven louvers and hinge barrels).
- **Deco variant:** the static **Deco Vent** block uses `models/doors/vent_deco.obj`, generated
  from the same source OBJ with the four hinge objects (`Vent_HingeTop`, `Vent_HingeBottom`,
  `Vent_Grille_HingeTop`, `Vent_Grille_HingeBottom`) omitted. Its remaining frame and grille are
  static groups drawn with the same two textures; the runtime model has 240 faces instead of 432.
- **Materials:** the workshop material names `SteelDark`, `Steel` and `SteelLight` map to dedicated
  16x16 vent tiles: a dark matte coated-metal housing frame (`vent_frame.png`) with faint vertical
  brushing and a soft bevel, a flat uniform grey grille (`vent_grille.png`, RGB 138/138/138), and
  flat light-grey hinges (`vent_hinge.png`, RGB 152/154/156). No noise or dust textures remain.
- **Preview scene:** the wall slab is a preview-only backdrop added directly to the preview scene;
  it is not in `vent_template.obj`.

## Blockbench project

`vent_template.bbmodel` is a Blockbench 5 Generic Model (`free`) project converted from
`vent_template.obj` with `obj_to_bbmodel.ps1`.

- 24 elements: 20 native editable cubes (frame, lip, door, seven tilted louvers, latch keeper) plus
  4 flat-shaded mesh elements for the cylindrical hinges.
- Two outliner groups: `Vent_Frame` and `Vent_Grille`; the grille group origin is the hinge pivot
  `(-6.96, 8, 1.76)` Blockbench units (1 block = 16 units). Rotate the group around Y by `-90°`
  to pose it open.
- Louvers keep the source `+0.32` rad X tilt (`18.3346°`).
- Cube face UVs are proportional to each face's actual width and height (uniform texel density,
  16 texture pixels per block), so the flat finish is not stretched across thin or long faces.
  Hinge mesh UVs use the cylinder circumference and height.
- Three embedded 16x16 vent tiles: `vent_frame.png`, `vent_grille.png` and `vent_hinge.png`
  (copies in `textures/`). The runtime model uses `vent_grille.png` as `vent.png` and
  `vent_frame.png` as `vent_frame.png`.

## Files

| File | Purpose |
|---|---|
| `vent_template.obj` | Exported closed-pose blockout model (24 named groups, 432 triangles, no rear duct and no preview wall) |
| `vent_template.bbmodel` | Blockbench 5 Generic Model project with editable cubes, hinge meshes, outliner groups and embedded textures |
| `obj_to_bbmodel.ps1` | Converts `vent_template.obj` into `vent_template.bbmodel` and writes `textures/` |
| `obj_to_mod_obj.ps1` | Converts `vent_template.obj` into the runtime `models/doors/vent.obj` and the hinge-free `models/doors/vent_deco.obj` (both `Vent_Frame` / `Vent_Grille` groups) and copies `vent.png` / `vent_frame.png` |
| `textures/` | Generated 16x16 vent tiles embedded in the Blockbench project (`vent_frame.png`, `vent_grille.png`, `vent_hinge.png`) |
| `vent_template_preview.js` | Workshop preview builder with the hinged grille and `O` open/close toggle |
| `audio/build_vent_audio.ps1` | Builds `sounds/doors/door_vent.ogg` from the Water Door's pre-move lever cue (`door_lever.ogg`), without the motor loop |
| `preview_closed.png` | Closed-pose workshop capture |
| `preview_open.png` | Open-pose workshop capture |
