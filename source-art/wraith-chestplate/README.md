# Wraith Chestplate source art

Blockbench source model, conversion script, runtime armor OBJ and armor-layer atlas for the
Wraith Chestplate (`ntmdoors:wraith_chestplate`), plus the supplied item sprite.

## Files

| File | Purpose |
|---|---|
| `wraith_chestplate.bbmodel` | Blockbench 5 Generic Model: 126 cube elements in `Body` (98), `LeftArm` (14) and `RightArm` (14) groups, waist bottom at y = 0, shoulder line at y = 14, front = +Z, with six embedded 128×128 textures (`wraith_charcoal`, `wraith_orange`, `wraith_orange_bright`, `wraith_steel`, `wraith_core`, `wraith_core_gold`). Every face has its own unique UV island at one texel per UV unit. |
| `bbmodel_to_mod_obj.ps1` | Converts the cube elements to the runtime armor OBJ and bakes the six embedded textures into the 512×256 armor-layer atlas. |
| `wraith_chestplate_layer_1.png` | Generated 512×256 armor-layer atlas (6 tiles of 128×128 in a 4×2 grid); copied to `textures/models/armor/wraith_chestplate_layer_1.png`. |
| `wraith_chestplate.png` | Supplied 16×16 Wraith Chestplate item sprite, copied bit for bit to `textures/items/wraith_chestplate.png`. |

## Model revision

The Blockbench model is the adjusted hand-off revision:

- 1 px-thick armor surfaces around the recessed torso core; the torso is a continuous 1 px
  charcoal/orange base sheet carrying 1 px-thick raised charcoal caps.
- The whole back sheet is raised charcoal (no back core, no colour panels): the spine, ribs,
  blades, power-cell housing, lower fills, collar and belt are charcoal base + cap tiles.
- The front upper chest has a raised black staircase on each side (3×2 + 2×1 + 1×1 px) and the
  shoulder-front strips are charcoal with 1 px raised caps; the remaining front orange panels stay
  on the base plane (outer chest column, inner mid column, lower side panels, belt tabs) along
  with the steel belt clasp.
- Center chest: 5×4 px raised charcoal panel around the flush 2×2 px amber/gold front core.
- Arms: 1 px charcoal/orange shells; the four orange edge stripes use the same burnt orange as
  the regular orange panels. The two front belt tabs are charcoal.
- Textures are tiled saddle-noise placeholder maps; paint final art over the packed tiles.

## Conversion

`bbmodel_to_mod_obj.ps1` converts Blockbench coordinates `(x, y, z)` to
`(x, 14 − y, −z)`: a 180° rotation about X into the biped's Y-down space with the shoulder line at
y = 0, the waist at y = 14 and the front at −Z; +X stays the player's left arm. Groups map
`Body` → `body`, `LeftArm` → `left_arm`, `RightArm` → `right_arm` (the three groups
`ModelSecurityShroudChestplate` renders).

- Each cube contributes six outward quads with per-face UVs and normals: 126 cubes → 756 faces
  and 3,024 vertices.
- Bounds: `body` x −4.5…4.5, y 0…14, z −4.5…4.5; `left_arm` x 4.5…9.5, y 0…10, z −3.5…3.5;
  `right_arm` x −9.5…−4.5, y 0…10, z −3.5…3.5.
- The atlas is 512×256: textures in `project.textures` order fill a 4-column × 2-row grid of
  128×128 tiles. Each face UV is shifted into its material tile at one texel per UV unit; V is
  emitted as `1 − row/height` because `ObjModel` flips V on load.

## Regenerate

From this directory:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\bbmodel_to_mod_obj.ps1
```

The script writes the runtime OBJ to
`src/main/resources/assets/ntmdoors/models/armor/wraith_chestplate.obj`, the atlas to
`wraith_chestplate_layer_1.png`, and copies the atlas to
`src/main/resources/assets/ntmdoors/textures/models/armor/wraith_chestplate_layer_1.png`. It does
not touch the item sprite.

The runtime item model is `src/main/resources/assets/ntmdoors/models/item/wraith_chestplate.json`,
which points at `ntmdoors:items/wraith_chestplate`. `ItemWraithChestplate` returns
`ModelWraithChestplate.INSTANCE` from `getArmorModel` and
`ntmdoors:textures/models/armor/wraith_chestplate_layer_1.png` from `getArmorTexture`;
`ModelWraithChestplate` extends `ModelSecurityShroudChestplate` with
`models/armor/wraith_chestplate.obj`.
