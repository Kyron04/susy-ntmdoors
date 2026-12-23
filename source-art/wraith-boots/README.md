# Wraith Boots source art

Supplied item sprite and temporary worn-layer placeholder for the Wraith Boots
(`ntmdoors:wraith_boots`). The custom boots OBJ model is not modeled yet; the item uses the default
vanilla armor model until then.

## Files

| File | Purpose |
|---|---|
| `wraith_boots.png` | Supplied 16×16 Wraith Boots item sprite (exported from Pixilart), copied bit for bit to `textures/items/wraith_boots.png`. |
| `generate_placeholder_layer.ps1` | Builds the temporary 64×64 armor-layer texture from the supplied sprite. |
| `wraith_boots_layer_1.png` | 64×64 placeholder layer: the 16×16 sprite alpha-composited over near-black `#14161a` and tiled 4×4, copied to `textures/models/armor/wraith_boots_layer_1.png`. |

## Placeholder worn layer

`ItemWraithBoots` returns `ntmdoors:textures/models/armor/wraith_boots_layer_1.png` from
`getArmorTexture` and does not override `getArmorModel`, so wearing the item renders the default
vanilla boots model with the placeholder layer until a custom boots OBJ replaces it. Replace the
layer texture and add a custom armor model when the boots are modeled.

## Regenerate

From this directory:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\generate_placeholder_layer.ps1
Copy-Item .\wraith_boots_layer_1.png ..\..\src\main\resources\assets\ntmdoors\textures\models\armor\wraith_boots_layer_1.png -Force
Copy-Item .\wraith_boots.png ..\..\src\main\resources\assets\ntmdoors\textures\items\wraith_boots.png -Force
```

The runtime item model is
`src/main/resources/assets/ntmdoors/models/item/wraith_boots.json`, which points at
`ntmdoors:items/wraith_boots`.
