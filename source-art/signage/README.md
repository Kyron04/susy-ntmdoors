# Safety Signs

Original procedural source and runtime assets for the flat wall-mounted personalized safety sign
family (`ntmdoors:safety_sign`). The signs use ISO 3864-2/3864-4 and ANSI Z535 signal-word colour
conventions: a fixed signal word in the header strip, no header icons, a plain player-written body
and no outer or inner frame.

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
| `build_signage.ps1` | Generates every runtime asset below, the 64x64 item icons, item model JSON stubs and the contact-sheet preview. It also removes any stale runtime `frame.png`. |
| `preview_signage.png` | Source-art contact sheet: all seven flat templates with sample player text, palette swatches and the behaviour summary. |
| `assets/ntmdoors/models/doors/safety_sign.obj` | Runtime flat face: group `Face`, 2 triangles, one quad 0.5 model pixel off the wall, NORTH-authored with the wall plane at `z = +0.5`. |
| `assets/ntmdoors/textures/models/doors/safety_sign/<template>.png` | Seven 260x200 flat printed faces: solid header strip with the fixed word and a plain body colour, with no frame, trim, inner border or icons. |
| `assets/ntmdoors/textures/items/safety_sign_<template>.png` | Seven 64x64 flat inventory icons: the plain printed face only, transparent outside, with no frame or shadow. |
| `assets/ntmdoors/models/item/safety_sign_<template>.json` | Standard `item/generated` model stubs pointing at the icons. |

All runtime paths are relative to `src/main/resources/` in the repository.

## Layout

`SafetySignLayout.java` is the single source of truth for the code side:

- Flat face: 260x200 face texture mapped directly to a 13 x 9.75 model-pixel face (0.8125 x
  0.609375 blocks), with no frame. In NORTH-authored model space the face spans `x = -0.40625..0.40625`
  and `y = 0.1953125..0.8046875`.
- Thinness: the single face quad sits at `z = 0.46875`, only 0.5 model pixel (1/32 block) off the
  wall plane at `z = +0.5`. There is no backing slab, lip, edge or side mesh; the collision and
  selection box spans the same 0.5-pixel thickness.
- Face texture: flat header strip `y = 0..58` in the header colour; flat body `y = 58..200` in the
  body colour. No header trim, outer border, inner border, bevel or background panel.
- Header word: centred 5x7 pixel font, 5x vertical scale and horizontal scale auto-fitted to
  236 texels (6 for DANGER/NOTICE, 5 for WARNING/CAUTION, 4 for MANDATORY/EMERGENCY/PROHIBITED).
  No icons are drawn in the header.
- Player text: four lines, up to 16 characters per line, drawn live by `RenderSafetySign` in the
  template's text colour. Body centre is texture V `130/200`, the world scale is `1/144` block per
  font pixel, line pitch is 12 font pixels, and the first line starts at `-22` font pixels from the
  centre. Lines wider than 104 font pixels are condensed to fit.

The ISO 3864-2/3864-4 and ANSI Z535 publications were colour and layout references only. No
third-party images, fonts, vectors or textures are included: the header font is the 5x7 bitmap
table in `build_signage.ps1` and every pixel is written by the generator.

## Regenerate

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art/signage/build_signage.ps1
```

The generator is deterministic and rewrites the runtime OBJ, seven face textures, seven item icons,
seven item model stubs and `preview_signage.png`. It validates every generated triangle winding
against its intended normal while writing the OBJ.

## Behaviour (code)

- `BlockSafetySign`: wall-only placement, four horizontal facings, ultra-thin flat face collision
  and selection, template stored in `TileEntitySafetySign` and applied through `getActualState`;
  metadata stores only the facing. There is no harvest-tool requirement, so any break destroys the
  text and drops one blank sign of the stored template. Losing the supporting wall pops the sign
  off with the same blank drop. Right-click opens the editor for any player.
- `ItemSafetySign`: item metadata 0-6, named subtypes (`Warning Sign` ... `Prohibited Sign`), flat
  icons registered in `ClientModels`.
- `GuiSafetySign`: simple vanilla-style screen with the dimmed world behind it, the title
  `Edit sign message`, a live flat sign preview on the left, four plain `GuiTextField` lines on the
  right, small `Clear` and `Shift` buttons, and `Cancel` / `Done` at the bottom. `Clear` empties all
  four lines; `Shift` cycles the active line. Enter saves, Escape cancels and Tab/Shift-Tab cycles
  fields. There is no custom dark panel, chip, helper copy or frame chrome.
- `MessageSafetySignOpen` / `MessageSafetySignText`: packets 56/57. The server validates reach and
  that the block is still a sign, re-sanitizes every line (strips section-sign formatting codes and
  control characters, 16-character cap) and syncs the tile entity. There is no ownership or lock
  check.
- `RenderSafetySign`: draws only the `Face` OBJ group, then the player's live lines in the
  template's text colour.

## Verification

- Disposable dev-server probe (12 checks, 0 failures): registry IDs (block 752 after Razor Wire 751;
  item 4662 after Razor Wire 4661), no harvest-tool requirement, wall-only placement, all four
  facings with flat 0.03125-block collision boxes (0.96875..1.0 / 0.0..0.03125 etc.), all seven
  variants, TE template restoration from metadata-only reload state, sanitization, NBT round-trip,
  direct blank drops and pick-block, breaking with text destroyed and one blank drop, support-loss
  blank drop, and full test-area cleanup.
- `preview_signage.png` visually checked: all seven faces are flat with no outer or inner border,
  correct header spelling and flat item icons.
