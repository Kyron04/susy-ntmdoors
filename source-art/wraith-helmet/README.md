# Wraith Helmet source art

Blockbench source model, conversion scripts, placeholder texture generator and supplied item sprite
for the Wraith Helmet (`ntmdoors:wraith_helmet`).

## Files

| File | Purpose |
|---|---|
| `wraith_helmet.bbmodel` | Blockbench 5 Generic Model of the blocky helmet: 40 cube elements in one `Helmet` group (35 boxes + the 5 wrap-ring cuboids), shell bottom at y = 0, front = +Z, top crest up to y = 10.25, with three embedded 16×16 baked saddle-noise textures (near-black grey `helmet_steel_light.png`, vibrant orange `helmet_steel_orange.png`, deep charcoal `helmet_steel_dark.png`). |
| `wraith_helmet_export.obj` | Raw OBJ export from the preview workshop (`NTM.exportOBJ('helmet_template')`) used as the geometry input for `obj_to_bbmodel.ps1`. |
| `obj_to_bbmodel.ps1` | Rebuilds the cube elements and outliner children in `wraith_helmet.bbmodel` from the OBJ export while preserving the three embedded custom textures, metadata and group. |
| `bbmodel_to_mod_obj.ps1` | Converts the cube elements to the runtime armor OBJ at `src/main/resources/assets/ntmdoors/models/armor/wraith_helmet.obj`, routing each face to its texture tile in the 64×64 armor-layer atlas. |
| `generate_placeholder_textures.ps1` | Recolors the saddle-noise grain to the current palette, updates the `.bbmodel` embedded tiles, and writes the 64×64 armor-layer atlas. It does not touch the item sprite. |
| `wraith_layer_1.png` | 64×64 armor-layer placeholder atlas, copied to `textures/models/armor/wraith_layer_1.png`. |
| `wraith_helmet.png` | Supplied 16×16 Wraith Helmet item sprite (the project owner's Pixilart edit of the Shroud Helmet sprite), copied bit for bit to `textures/items/wraith_helmet.png`. |

## Model revision

The current `.bbmodel` is from the preview revision after the vertical grey frame sides were removed:

- The vertical grey outer-frame bars are gone; the stepped orange side fills extend to the 5.5 px
  wrap-ring line and join the outer orange ring.
- Orange side columns run from the middle step up to the top frame.
- The top front frame bar is orange; the bottom frame corners and chin pieces remain grey/charcoal.
- A stepped orange top crest sits 0.25 px proud on the top face, widening 3 px → 4 px → 5 px from
  back to front, and a back link drops down the back face onto the wrap ring's rear bar.
- The removed side columns no longer overlap the shell side walls, so the model has no coplanar
  Z-fighting faces.

## Conversion

`obj_to_bbmodel.ps1` converts preview world-space OBJ coordinates to head-local Blockbench units:
`x = obj.x × 16`, `y = obj.y × 16 − 23`, `z = obj.z × 16`. That puts the shell bottom at y = 0 and
the head centre at (0, 5, 0), with front still +Z. Each OBJ cuboid becomes one cube element, and the
merged `Helmet_Ring` mesh is split back into `SideLeft`, `SideRight`, `Back`, `DropLeft` and
`DropRight` cubes. Face UVs use planar projection shifted by 5.75 px so the 0.25 px top crest stays
inside the 16×16 tile. Materials map to the existing embedded textures: `SteelLight` → tile 0
(grey), `Steel` → tile 1 (orange), `SteelDark` → tile 2 (charcoal).

`bbmodel_to_mod_obj.ps1` writes one `g helmet` group read by `ObjModel` and the shared armor-head
renderer:

- Blockbench coordinates `(x, y, z)` become `(-x, -y, -z)`: the front (+Z in Blockbench) rotates
  180° about Y to the game armor front (-Z), and Y is negated for the Y-down, pivot-at-bottom head
  space. Bounds are `x -5.5…5.5`, `y -10.25…0`, `z -5.55…5.5`.
- Each cube contributes six outward-wound quads with per-face UVs and normals. The current model
  produces 40 cubes → 240 faces and 960 vertices (60 grey-tile faces, 102 orange-tile faces and
  78 charcoal-tile faces).
- UVs target a 64×64 armor-layer atlas: each face samples its material's 16 px tile in the top row
  (tile 0 near-black grey at x 0–15, tile 1 vibrant orange at x 16–31, tile 2 charcoal at x 32–47),
  with V flipped for `ObjModel`.

## Placeholder layer atlas

`generate_placeholder_textures.ps1` decodes the three embedded base64 PNGs from
`wraith_helmet.bbmodel`, extracts the saddle-noise grain, and applies the current palette
(default bases: grey `42,45,50`, orange `250,122,4`, charcoal `20,22,26`). It bakes the recolored
tiles back into the `.bbmodel` and writes `wraith_layer_1.png` (64×64): tile 0 fills the atlas as
an opaque near-black grey base, tile 1 (vibrant orange accents) sits at x 16–31 and tile 2
(charcoal visor, mouth housing, chin and rails) at x 32–47 on the top row.

The runtime OBJ uses the full 64×64 atlas mapping so the Blockbench colours show on the worn helmet
immediately. The layer atlas is still a placeholder and can be replaced with painted art; if a
final texture uses a different resolution or layout, update the converter's `-TextureSize`/UV
handling and regenerate.

## Item sprite

`wraith_helmet.png` is the supplied 16×16 orange-and-dark helmet item sprite, exported from
Pixilart. It is kept bit for bit in the runtime files and is not regenerated by the scripts. To
update it, replace the file in this folder and copy it to
`src/main/resources/assets/ntmdoors/textures/items/wraith_helmet.png`.

## Regenerate

From this directory, after exporting the preview model with `NTM.exportOBJ('helmet_template')` and
copying the export to `wraith_helmet_export.obj`:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\obj_to_bbmodel.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\bbmodel_to_mod_obj.ps1
```

`bbmodel_to_mod_obj.ps1` writes directly to the runtime OBJ path. Re-run
`generate_placeholder_textures.ps1` only when recoloring the layer atlas; it does not overwrite the
item sprite.

The runtime item model is
`src/main/resources/assets/ntmdoors/models/item/wraith_helmet.json`, which points at
`ntmdoors:items/wraith_helmet`.
