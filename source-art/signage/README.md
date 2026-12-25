# Safety Signs

Original procedural source and runtime assets for the wall-mounted personalized safety sign family
(`ntmdoors:safety_sign`). The signs use the ISO 3864-2/3864-4 and ANSI Z535 signal-word colour
conventions: fixed signal word in the header strip, blank body box for player text, no header
icons.

## Templates and palette

The seven templates share one block id and one item id; item metadata and packet ordinals follow
this order:

| Meta | Template | Header strip | Header label | Body | Player text |
|---:|---|---|---|---|---|
| 0 | `WARNING` | `#2B2B2B` | `#F2A36F` | `#D05D29` | `#161616` |
| 1 | `CAUTION` | `#2B2B2B` | `#F3AD1E` | `#F3AD1E` | `#1B1B1B` |
| 2 | `DANGER` | `#6E1818` | `#F2F2F2` | `#9B2423` | `#F2F2F2` |
| 3 | `NOTICE` | `#163E5E` | `#EBEEEC` | `#215E8F` | `#EBEEEC` |
| 4 | `MANDATORY` | `#EBEEEC` | `#215E8F` | `#215E8F` | `#EBEEEC` |
| 5 | `EMERGENCY` | `#1F5A3D` | `#EBEEEC` | `#31865C` | `#EBEEEC` |
| 6 | `PROHIBITED` | `#9B2423` | `#EBEEEC` | `#EBEEEC` | `#2B2B2B` |

CAUTION is signal yellow and WARNING is signal orange, following ISO 3864-2/ANSI Z535 severity
order rather than the common yellow WARNING convention. DANGER uses a solid red body with white
text; PROHIBITED uses a light body with a red header and black text so the two red templates stay
distinct. The palette is mirrored in `SafetySignTemplate.java`.

## Files

| File | Purpose |
|---|---|
| `build_signage.ps1` | Generates every runtime asset below, the 64x64 item icons, item model JSON stubs and the contact-sheet preview. |
| `preview_signage.png` | Source-art contact sheet: all seven templates with sample player text, palette swatches and the behaviour summary. |
| `assets/ntmdoors/models/doors/safety_sign.obj` | Runtime plate mesh, groups `Frame` and `Face`, 62 triangles, NORTH-authored with the wall plane at `z = +0.5`. |
| `assets/ntmdoors/textures/models/doors/safety_sign/frame.png` | 16x16 brushed dark steel frame tile. |
| `assets/ntmdoors/textures/models/doors/safety_sign/<template>.png` | Seven 260x200 opaque printed faces: fixed header word, thin header trim, blank recessed body panel. |
| `assets/ntmdoors/textures/items/safety_sign_<template>.png` | Seven 64x64 flat inventory icons with a steel frame and the blank face. |
| `assets/ntmdoors/models/item/safety_sign_<template>.json` | Standard `item/generated` model stubs pointing at the icons. |

All runtime paths are relative to `src/main/resources/` in the repository.

## Layout

`SafetySignLayout.java` is the single source of truth for the code side:

- Printed face: 260x200 face texture mapped to a 13 x 9.75 model-pixel panel inside a 0.5-pixel
  steel frame, giving a 14 x 10.75 model-pixel plate (0.875 x 0.671875 blocks).
- Plate depth: 1.25 model pixels from the wall to the frame lip (`z = 0.421875` to `0.5` for a
  NORTH-facing sign). The printed face sits at `z = 0.434375`, recessed 0.2 model pixel behind the
  lip; the backing slab runs from `z = 0.44375` to the wall.
- Face texture: header strip `y = 0..58`, 4-pixel inset shadow at `y = 58..62`, body panel border
  `x = 12..248`, `y = 72..188` with a dark top/left and light bottom/right edge.
- Header word: centred 5x7 pixel font, 5x vertical scale and horizontal scale auto-fitted to
  236 texels (6 for DANGER/NOTICE, 5 for WARNING/CAUTION, 4 for MANDATORY/EMERGENCY/PROHIBITED).
  No icons are drawn in the header.
- Player text: four lines, up to 16 characters per line, drawn live by `RenderSafetySign` in the
  template's text colour. Body centre is texture V `130/200`, the world scale is `1/144` block per
  font pixel, line pitch is 12 font pixels, and the first line starts at `-22` font pixels from the
  centre. Lines wider than 104 font pixels are condensed to fit.

The shape of the printed face, header placement and frame proportions were chosen from public ISO
3864 and ANSI Z535 reference descriptions. No third-party images, fonts, vectors or textures are
included: the header font is the 5x7 bitmap table in `build_signage.ps1` and every pixel is written
by the generator.

## Regenerate

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art/signage/build_signage.ps1
```

The generator is deterministic and rewrites the runtime OBJ, face/frame/item textures, seven item
model stubs and `preview_signage.png`. It validates every generated triangle winding against its
intended normal while writing the OBJ.

## Behaviour (code)

- `BlockSafetySign`: wall-only placement, four horizontal facings, thin plate collision/selection,
  template stored in `TileEntitySafetySign` and applied through `getActualState`; metadata stores
  only the facing. Right-click opens the editor for any player. Breaking or losing wall support
  drops one blank sign of the stored template.
- `ItemSafetySign`: item metadata 0-6, named subtypes (`Warning Sign` ... `Prohibited Sign`), flat
  icons registered in `ClientModels`.
- `GuiSafetySign`: live preview using the real face texture and world text layout, four
  `GuiTextField` lines, DONE/Enter to save, ESC to cancel, TAB/Shift-TAB between lines.
- `MessageSafetySignOpen` / `MessageSafetySignText`: packets 56/57. The server validates reach and
  that the block is still a sign, re-sanitizes every line (strips `§` formatting codes and control
  characters, 16-character cap) and syncs the tile entity. There is no ownership or lock check.
- `RenderSafetySign`: draws the `Frame` and `Face` OBJ groups, then the player's live lines in the
  template's text colour.

## Verification

- Disposable dev-server probe (36 checks, 0 failures): registry IDs (block 752 after Razor Wire 751;
  item 4662 after Razor Wire 4661), template metadata/names/palette, wall-only placement, all four
  facings and collision boxes, all seven variants, TE template restoration from metadata-only
  reload state, text sanitization, NBT round-trip/defaults, packet codecs, in-reach/out-of-reach/
  spectator/non-sign packet handling, pick-block, blank drops with text destroyed, support-loss
  pop-off and area cleanup.
- `preview_signage.png` visually checked for all seven palettes, header spelling and item icons.
