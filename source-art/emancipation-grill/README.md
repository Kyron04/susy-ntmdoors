# Emancipation Grill - Portal 2-style emitter and field

The physical emitter and paired energy field implemented in this repository.

The visual target is the modern Portal 2 fizzler: a pale white-cyan, glassy curtain with soft
wisps and bright emitter seams, rather than a solid blue wall.

## In-game status

The grill is a paired 1x3x1 vertical field or 3x1x1 horizontal bar. It has Solid, Neutral, Lethal,
Wall and Filter modes, a six-page console, Redstone Gate and Security terminal integration, and an
optional contraband container. Page five also opens the Filter Toggles submenu for whitelist and
blacklist isolation. The full behaviour, clearance rules and compatibility notes live in the root
[README.md](../../README.md#emancipation-grill); this file covers the source model, textures and
regeneration tools.

## Files

| Path | Purpose |
|---|---|
| `emancipation_grill.bbmodel` | Blockbench source model. Open this to edit the grill. |
| `textures/grill_*.png` | Source 16x16 textures (also embedded in the `.bbmodel`). |
| `refs/` | Portal 2 reference images. |
| `previews/emancipation_grill_preview.png` | Static model preview. |
| `preview/field_preview.html` | Interactive field design target. Open it in a browser or the OpenCode Review pane. |
| `tools/generate_grill_textures.ps1` | Rebuilds the generated source texture set. The warning and mode signs are supplied art. |
| `tools/make_grill_bbmodel.ps1` | Rebuilds the `.bbmodel` from the element table. |
| `tools/render_grill_preview.ps1` | Optional software preview render. |
| `tools/inspect_grill_model.ps1` | Checks coplanar face overlaps and UV aspect ratios. |
| `tools/make_mod_assets.ps1` | Bakes the `.bbmodel` into the three layer models, mirrored variants, blockstates and item icon. |
| `tools/make_horizontal_assets.ps1` | Rolls the same `.bbmodel` into the 3x1x1 horizontal left/centre/right models, blockstates and item icon. |
| `tools/FieldTextureGenerator.java` | Generates the field, edge and spark textures. |

## Rebuilding the model assets

From this folder:

```powershell
powershell -ExecutionPolicy Bypass -File tools\make_mod_assets.ps1
powershell -ExecutionPolicy Bypass -File tools\make_horizontal_assets.ps1
```

This writes into `..\..\src\main\resources\assets\ntmdoors`.

`make_mod_assets.ps1` does **not** generate the field effect textures; those are handled by the
Java tool below so the two pipelines can be tuned independently.

## Rebuilding the field textures

Use any JDK 8 or newer. From this folder:

```powershell
$jdk = 'C:\path\to\jdk8'
& "$jdk\bin\javac.exe" -d tools\build tools\FieldTextureGenerator.java
& "$jdk\bin\java.exe" -cp tools\build FieldTextureGenerator ..\..\src\main\resources\assets\ntmdoors\textures\blocks
```

Outputs:

- `emancipation_grill_field.png` - variant 1, 256x256 seamless wisp texture.
- `emancipation_grill_field_2.png` - variant 2.
- `emancipation_grill_field_3.png` - variant 3.
- `emancipation_grill_field_4.png` - variant 4.
- `emancipation_grill_field_edge.png` - 64x16 soft edge gradient.
- `emancipation_grill_field_spark.png` - 16x16 spark sprite.

## Model notes

- 1 block wide x 3 blocks high x 1 block deep (16 x 48 x 16 model units).
- Front is north; the wall plate is on the south face.
- 17 parts, with eleven embedded 16x16 textures.
- The emitter strip is on the inner edge of the unit. The opposite-wall unit uses the mirrored
  model so both strips line up.
- The 48-unit model is split into three 16-high layer models for Minecraft 1.12's model height
  limit. Each layer has a mirrored variant and its own blockstate.
- The horizontal variant is the same model rolled 90 degrees around its front axis, then split into
  three 16-wide cells. It uses the same textures and a 3x1x1 blockstate; `mirrored` only affects
  pairing, not the horizontal model.

## Field notes

- The rendered plane sits in the middle of the 1/16-thick field cell. The cell remains the logical
  volume for future fizzle, collision or entity checks.
- The field is drawn once per pair per frame, by whichever grill the renderer visits first. This
  keeps it visible when the lower grill's chunk is off screen but the opposite grill is in view.
- The renderer picks one of four field variants per pair, plus a deterministic starting UV offset
  and a small scale jitter. Two fields using the same variant still show different patches.
- The field texture is tileable; the three layers use different UV scales and scroll speeds.
- Layer colours, alphas, UV scales and speeds are constants at the top of
  `RenderEmancipationField`.

## Model audit

`tools/inspect_grill_model.ps1` checks every face pair for coplanar overlaps and compares each
face's UV aspect ratio to its geometry. The current model has no coplanar face overlaps. The only
deliberate UV stretch is the emitter strip's front/back, which uses the full 16x16 glow texture
across the narrow strip.
