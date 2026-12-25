# Safety Signs

Original procedural source and runtime assets for the flat wall-mounted personalized safety sign
family (`ntmdoors:safety_sign`). The signs use ISO 3864-2/3864-4 and ANSI Z535 signal-word colour
conventions and the printed-label layout of a reference CAUTION sign: rounded corners, a colored
outer rim, a dark keyline and header strip, a bold smooth sans-serif signal word and a plain body.
They have no separate 3D frame mesh and no header icons.

## Templates and palette

The seven templates share one block id and one item id; item metadata and packet ordinals follow
this order:

| Meta | Template | Header/keyline | Header label | Body and outer rim | Player text |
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
text; PROHIBITED uses a light body with a red header/keyline and black text so the two red
templates stay distinct. The palette is mirrored in `SafetySignTemplate.java`.

## Files

| File | Purpose |
|---|---|
| `build_signage.ps1` | Generates every runtime asset below, the 64x64 item icons, item model JSON stubs and the contact-sheet preview. It renders the faces at 4x supersampling with procedural rounded shapes and Open Sans Bold outline paths, then downsampled with an exact premultiplied-alpha box filter. It also removes any stale runtime `frame.png`. |
| `fonts/OpenSans-Bold.ttf` | Open Sans Bold (SIL OFL 1.1), used at generation time for the sign header words and preview-sheet captions. Source-art only; not packaged in the mod jar. |
| `fonts/OFL.txt` | SIL Open Font License 1.1 text for Open Sans Bold. |
| `preview_signage.png` | Source-art contact sheet: all seven reference-style flat faces with sample player text, palette swatches and the behaviour summary. |
| `assets/ntmdoors/models/doors/safety_sign.obj` | Runtime flat face: group `Face`, 2 triangles, one quad 0.0005 block off the wall (effectively flush), NORTH-authored with the wall plane at `z = +0.5`. |
| `assets/ntmdoors/textures/models/doors/safety_sign/<template>.png` | Seven 260x200 printed faces: transparent rounded corners, 4px colored outer rim, 4px keyline/header strip, bold smooth header word and a plain flat body. |
| `assets/ntmdoors/textures/items/safety_sign_<template>.png` | Seven 64x64 flat inventory icons: the same rounded printed sign at 64x48, transparent outside. |
| `assets/ntmdoors/models/item/safety_sign_<template>.json` | Standard `item/generated` model stubs pointing at the icons. |

All runtime paths are relative to `src/main/resources/` in the repository.

## Layout

`SafetySignLayout.java` is the single source of truth for the code side:

- Flat face: 260x200 face texture mapped directly to a 13 x 9.75 model-pixel face (0.8125 x
  0.609375 blocks). In NORTH-authored model space the face spans `x = -0.40625..0.40625` and
  `y = 0.1953125..0.8046875`.
- Thinness: the single face quad sits at `z = 0.4995`, only 0.0005 block (0.008 model pixel) off
  the wall plane at `z = +0.5`, so there is no visible gap. There is no backing slab, lip, edge or
  side mesh; the collision and selection box spans the same 0.0005-block thickness.
  `RenderSafetySign` applies a `-1, -1` polygon depth offset while drawing the face so the nearly
  flush surface stays stable against the wall, then disables the offset before drawing live text.
- Printed face in 260x200 logical texture space:
  - outer rounded rectangle `0..260 x 0..200`, radius 14, body/rim colour;
  - rounded keyline `4..256 x 4..196`, radius 10, header/keyline colour (4px keyline);
  - rounded inner surface `8..252 x 8..192`, radius 6, body colour (4px outer rim);
  - header strip `y = 8..68` in the header colour, clipped to the inner rounded top corners, so it
    merges with the keyline like a printed safety label;
  - plain body `y = 68..192` in the body colour.
  - Pixels outside the outer rounded rectangle are transparent. `RenderSafetySign` draws this face
    with alpha testing, and the GUI/item icons blend it over their backgrounds.
- Header word: Open Sans Bold, Copyright 2020 The Open Sans Project Authors, licensed under SIL OFL
  1.1 (`fonts/OFL.txt`). `build_signage.ps1` loads `fonts/OpenSans-Bold.ttf` into a private font
  collection, builds GDI+ outline paths with `GraphicsPath.AddString`, auto-fits the word inside
  228x40 logical pixels and centres it at `(130, 38)`. The font file and license are source-art
  only and are not packaged in the jar.
- Player text: four lines, up to 16 characters per line, drawn live by `RenderSafetySign` in the
  template's text colour. Body centre is texture V `130/200`, the world scale is `1/144` block per
  font pixel, line pitch is 12 font pixels, and the first line starts at `-22` font pixels from the
  centre. Lines wider than 104 font pixels are condensed to fit inside the printed body.

The ISO 3864-2/3864-4 and ANSI Z535 publications and the owner-supplied CAUTION reference image
were colour, layout and proportion references only. Apart from Open Sans Bold (documented above),
no third-party images, fonts, vectors or textures are included in the shipped textures; every
other pixel is written by the generator.

## Regenerate

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art/signage/build_signage.ps1
```

The generator is deterministic and rewrites the runtime OBJ, seven face textures, seven item icons,
seven item model stubs and `preview_signage.png`. It needs `fonts/OpenSans-Bold.ttf` beside the
script, validates every generated triangle winding against its intended normal while writing the
OBJ, and removes any stale `frame.png`.

## Behaviour (code)

- `BlockSafetySign`: wall-only placement, four horizontal facings, ultra-thin flat face collision
  and selection, template stored in `TileEntitySafetySign` and applied through `getActualState`;
  metadata stores only the facing. There is no harvest-tool requirement, so any break destroys the
  text and drops one blank sign of the stored template. Losing the supporting wall pops the sign
  off with the same blank drop. Right-click opens the editor for any player.
- `ItemSafetySign`: item metadata 0-6, named subtypes (`Warning Sign` ... `Prohibited Sign`), flat
  icons registered in `ClientModels`.
- `GuiSafetySign`: simple vanilla-style screen with the dimmed world behind it, the title
  `Edit sign message`, a live flat sign preview on the left (the full 260x200 face is scaled down
  into 140x105 with `drawScaledCustomSizeModalRect`), four plain `GuiTextField` lines on the
  right, small `Clear` and `Shift` buttons, and `Cancel` / `Done` at the bottom. `Clear` empties all
  four lines; `Shift` cycles the active line. Enter saves, Escape cancels and Tab/Shift-Tab cycles
  fields. There is no custom dark panel, chip, helper copy or frame chrome.
- `MessageSafetySignOpen` / `MessageSafetySignText`: packets 56/57. The server validates reach and
  that the block is still a sign, re-sanitizes every line (strips section-sign formatting codes and
  control characters, 16-character cap) and syncs the tile entity. There is no ownership or lock
  check.
- `RenderSafetySign`: draws only the flat `Face` OBJ group with a polygon depth offset and
  alpha-tested rounded corners, then the player's live lines in the template's text colour.

## Verification

- Disposable dev-server probe (11 checks, 0 failures): registry IDs (block 752 after Razor Wire
  751; item 4662 after Razor Wire 4661), no harvest-tool requirement, wall-only placement, all four
  facings with flat 0.0005-block collision boxes flush to the wall, all seven variants, TE template
  restoration from metadata-only reload state, sanitization, NBT round-trip, direct blank drops and
  pick-block, breaking with text destroyed and one blank drop, support-loss blank drop, and area
  cleanup.
- Static texture check: all faces are 260x200 with transparent corners and exact rim, keyline,
  header and body colours; all icons are 64x64 with transparent corners.
- `preview_signage.png` visually checked: upright Open Sans Bold header words, reference-style
  rounded rim/keyline, flat bodies and flat icons across all seven templates.
