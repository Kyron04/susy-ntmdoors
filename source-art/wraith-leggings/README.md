# Wraith Leggings source art

Supplied item sprite and temporary worn-layer placeholder for the Wraith Leggings
(`ntmdoors:wraith_leggings`). The custom leggings OBJ model is not modeled yet; the item uses the
default vanilla armor model until then.

## Files

| File | Purpose |
|---|---|
| `wraith_leggings.png` | Supplied 16×16 Wraith Leggings item sprite (exported from Pixilart), copied bit for bit to `textures/items/wraith_leggings.png`. |
| `generate_placeholder_layer.ps1` | Builds the temporary 64×64 armor-layer texture from the supplied sprite. |
| `wraith_leggings_layer_2.png` | 64×64 placeholder layer: the 16×16 sprite alpha-composited over near-black `#14161a` and tiled 4×4, copied to `textures/models/armor/wraith_leggings_layer_2.png`. |

## Placeholder worn layer

`ItemWraithLeggings` returns `ntmdoors:textures/models/armor/wraith_leggings_layer_2.png` from
`getArmorTexture` (leggings use Minecraft's layer 2) and does not override `getArmorModel`, so
wearing the item renders the default vanilla leggings model with the placeholder layer until a
custom leggings OBJ replaces it. Replace the layer texture and add a custom armor model when the
leggings are modeled.

## Regenerate

From this directory:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\generate_placeholder_layer.ps1
Copy-Item .\wraith_leggings_layer_2.png ..\..\src\main\resources\assets\ntmdoors\textures\models\armor\wraith_leggings_layer_2.png -Force
Copy-Item .\wraith_leggings.png ..\..\src\main\resources\assets\ntmdoors\textures\items\wraith_leggings.png -Force
```

The runtime item model is
`src/main/resources/assets/ntmdoors/models/item/wraith_leggings.json`, which points at
`ntmdoors:items/wraith_leggings`.
