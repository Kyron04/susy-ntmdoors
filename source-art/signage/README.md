# Safety Signs

Original procedural source and runtime assets for the flat wall-mounted personalized safety sign
family (`ntmdoors:safety_sign`). There is no separate 3D frame mesh and no header icons. Seven
header-bearing templates carry fixed signal words: CAUTION, MANDATORY and PROHIBITED use the rounded
colored rim/keyline printed-label layout; WARNING, DANGER, NOTICE and EMERGENCY follow their own
reference designs (high-visibility yellow/black, white card/red oval, white framed card with a
MANDATORY-blue `#215E8F` header band, and a red plate with a red/white caution-stripe border and
heavy white EMERGENCY header word). Seven headerless colour signs complete the colour set: BLUE,
YELLOW, ORANGE, GREEN, BLACK, RED and WHITE. They reuse the same rounded rim/keyline frame as the
standard faces with no header band or word, their whole inner plate holds up to six body lines, and
their border/keyline is white on BLUE/GREEN/BLACK/RED and black on YELLOW/ORANGE/WHITE. The
fifteenth template is the two-line ROOM_PLAQUE: a small 260x112 black plate with a 4px white frame
centered in the same 260x200 face, white text and a 150% default text scale. It has seven colour
skins — BLACK (default), BLUE, YELLOW, ORANGE, GREEN, RED and WHITE — reusing the headerless sign
palettes and cycled with the Screwdriver (sneak + right click).

## Templates and palette

All fifteen templates share one block id and one item id; item metadata 0-14 and packet ordinals
follow this order. Existing metadata 0-13, template ids and colours are unchanged.

| Meta | Template | Border/keyline/header | Header label | Body / card | Player text | Lines |
|---:|---|---|---|---|---|---:|
| 0 | `WARNING` | `#0A0A0A` | `#FFE600` | `#FFE600` (outer rim and body too) | `#161616` | 4 |
| 1 | `CAUTION` | `#2B2B2B` | `#F3AD1E` | `#F3AD1E` (outer rim too) | `#1B1B1B` | 4 |
| 2 | `DANGER` | `#0A0A0A` | `#FFFFFF` | `#F2F2F2` card/body; `#FAFAFA` rim; `#E31B23` red oval | `#1B1B1B` | 4 |
| 3 | `NOTICE` | `#215E8F` | `#FFFFFF` | `#FAFAFA` card/body; `#FFFFFF` rim; `#0A0A0A` outer outline + inner frame | `#161616` | 4 |
| 4 | `MANDATORY` | `#EBEEEC` | `#215E8F` | `#215E8F` (outer rim too) | `#EBEEEC` | 4 |
| 5 | `EMERGENCY` | `#0A0A0A` outline + `#FFFFFF`/`#E31B23` caution stripes | `#FFFFFF` | `#E31B23` field (white `#FFFFFF` rim) | `#FFFFFF` | 4 |
| 6 | `PROHIBITED` | `#9B2423` | `#EBEEEC` | `#EBEEEC` (outer rim too) | `#2B2B2B` | 4 |
| 7 | `BLUE` | `#FFFFFF` border | — (none) | `#215E8F` | `#FFFFFF` | 6 |
| 8 | `YELLOW` | `#0A0A0A` border | — (none) | `#FFE600` | `#161616` | 6 |
| 9 | `ORANGE` | `#0A0A0A` border | — (none) | `#F3AD1E` | `#1B1B1B` | 6 |
| 10 | `GREEN` | `#FFFFFF` border | — (none) | `#31865C` | `#FFFFFF` | 6 |
| 11 | `BLACK` | `#FFFFFF` border | — (none) | `#0A0A0A` | `#FFFFFF` | 6 |
| 12 | `RED` | `#FFFFFF` border | — (none) | `#9B2423` | `#FFFFFF` | 6 |
| 13 | `WHITE` | `#0A0A0A` border | – (none) | `#FFFFFF` | `#161616` | 6 |
| 14 | `ROOM_PLAQUE` | `#FFFFFF` 4px frame, rounded (7 skins: BLACK default, BLUE, YELLOW, ORANGE, GREEN, RED, WHITE) | – (none) | `#0A0A0A` default on a 260x112 slim plate (transparent margins) | `#FFFFFF` default | 2 (150% default) |

WARNING uses the supplied high-visibility reference: black header/keyline, bright `#FFE600` outer
rim, body and heavy header word, and dark `#161616` body text. CAUTION, MANDATORY and PROHIBITED
keep their rounded rim/keyline palettes. DANGER uses the supplied white-card,
black-frame/header, white-outlined red-oval design with dark body text. NOTICE uses the supplied
white-card/reference layout with the same framed-card border treatment as the other signs: thin
`#0A0A0A` outer outline, `#FFFFFF` rim, `#0A0A0A` inner frame, near-white `#FAFAFA` card/body, inset
MANDATORY-blue `#215E8F` rectangular header band with a white word and dark `#161616` body text. EMERGENCY
uses the supplied red reference: thin `#0A0A0A` outer outline, `#FFFFFF` rim, diagonal `#FFFFFF`/
`#E31B23` caution-stripe border, solid `#E31B23` inner field, heavy white EMERGENCY word and white
player text underneath. The seven headerless colour signs reuse existing/standard palette fills
(BLUE = MANDATORY blue, YELLOW = WARNING yellow, ORANGE = CAUTION yellow-orange, GREEN = `#31865C`,
BLACK = `#0A0A0A`, RED = PROHIBITED red, WHITE = `#FFFFFF`), with black keyline/borders and dark
text on YELLOW (`#161616`), ORANGE
(`#1B1B1B`) and WHITE (`#161616`), and white `#FFFFFF` keyline/borders and matching `#FFFFFF`
player text on BLUE, GREEN, BLACK and RED. `SafetySignTemplate` stores only each template's body
fill and player text colour at runtime; the header, keyline and border colours live in
`build_signage.ps1` with the face artwork. `ROOM_PLAQUE` reuses the same headerless palette convention with a `#FFFFFF` frame,
`#0A0A0A` interior and `#FFFFFF` text; its plate is 260x112 inside the 260x200 face (transparent
above and below), with two editable lines and a 150% default text scale. Its seven skins follow
the headerless palettes exactly: BLACK (default: white frame, `#0A0A0A` interior, white text),
BLUE (white frame, `#215E8F` interior, white text), YELLOW (black frame, `#FFE600` interior,
`#161616` text), ORANGE (black frame, `#F3AD1E` interior, `#1B1B1B` text), GREEN (white frame,
`#31865C` interior, white text), RED (white frame, `#9B2423` interior, white text) and WHITE
(black frame, `#FFFFFF` interior, `#161616` text). Runtime colours are mirrored in
`SafetySignTemplate.java`; the DANGER red oval accent is defined in `build_signage.ps1`.

## Files

| File | Purpose |
|---|---|
| `build_signage.ps1` | Generates every runtime asset below, the body font atlas/metrics, the 64x64 item icons, item model JSON stubs and the contact-sheet preview. It renders the faces and body glyphs at 4x supersampling with procedural shapes and Open Sans Bold/ExtraBold outline paths, then downsamples with an exact premultiplied-alpha box filter. It branches to the dedicated DANGER oval renderer (`danger`), the NOTICE framed blue-header renderer (`notice`), the EMERGENCY caution-stripe renderer (`emergency`), the headerless colour-plate renderer (`headerless`; no band or word, contrasting border), the slim room-plaque renderer (`plaque`; 260x112 centered plate, white frame, black interior, 2 lines at 150% in the preview) and the customizable rim/keyline renderer (others; WARNING overrides the taller header, heavier ExtraBold fit and yellow palette), and removes any stale runtime `frame.png`. |
| `fonts/OpenSans-Bold.ttf` | Open Sans Bold (SIL OFL 1.1), used at generation time for the runtime body glyph atlas, CAUTION, MANDATORY and PROHIBITED header words plus preview captions. Source-art only; not packaged in the mod jar. |
| `fonts/OpenSans-ExtraBold.ttf` | Open Sans ExtraBold (SIL OFL 1.1), used at generation time for the heavy WARNING, DANGER, NOTICE and EMERGENCY words. Source-art only; not packaged in the mod jar. |
| `fonts/OFL.txt` | SIL Open Font License 1.1 text for the Open Sans fonts. |
| `preview_signage.png` | Source-art contact sheet (2400x1968, 4x4 cells): all fifteen flat faces with sample player text drawn from the runtime body font atlas (four lines on the seven header signs, six lines on the seven headerless colour signs, two lines at 150% on the room plaque), palette swatches and the behaviour summary. |
| `assets/ntmdoors/models/doors/safety_sign.obj` | Runtime flat face: group `Face`, 2 triangles, one quad 0.0005 block off the wall (effectively flush), NORTH-authored with the wall plane at `z = +0.5`. |
| `assets/ntmdoors/textures/models/doors/safety_sign/<template>.png` | Fifteen 260x200 printed faces: CAUTION, MANDATORY and PROHIBITED use transparent rounded corners, 4px colored outer rim, 4px keyline/header strip, bold header word and a plain flat body; `warning.png` uses the yellow/black reference with a taller header; `danger.png` uses the white-card/black-frame red-oval design; `notice.png` uses the framed white-card/MANDATORY-blue-header design (#215E8F band); `emergency.png` uses the red plate with a thin black outline, white rim, diagonal red/white caution-stripe border, heavy white EMERGENCY word and red body; `blue.png`, `yellow.png`, `orange.png`, `green.png`, `black.png`, `red.png` and `white.png` are headerless colour plates with the rounded outer rim, contrasting keyline/border (white on blue/green/black/red, black on yellow/orange/white), flat fill and no header band or word; `room_plaque.png` is a 260x112 centered black `#0A0A0A` slim plate with a 4px white `#FFFFFF` frame and rounded corners, transparent above y=44 and below y=156 in the 260x200 face; `room_plaque_blue/yellow/orange/green/red/white.png` are the six alternate colour skin faces using the headerless border/body colours. |
| `assets/ntmdoors/textures/models/doors/safety_sign/body_font.png` | Runtime 512x256 white alpha glyph atlas for live body text: 16x8 cells of 32x32 logical face pixels (printable ASCII 32..126 fills 16x6 cells; two rows are blank padding). Generated from Open Sans Bold at em 23 logical px with 4x supersampling and box-filter downsampling. |
| `assets/ntmdoors/textures/models/doors/safety_sign/post.png` | Runtime 16x16 oak wooden standing-sign post texture: #B4905A body, #BC9862/#B8945E/#B08C56 light grain, #9F844D/#9A7C49 mid grain, #947746/#8B6E3F dark grain, #8C7040 top cap, #8F7343 lower band and #6B5532 bottom shadow with horizontal grain breaks; generated by `build_signage.ps1` for the 1x1-pixel post prism. |
| `assets/ntmdoors/textures/models/doors/safety_sign/back_full.png` | Runtime 260x200 white RGB + alpha silhouette mask of a rounded full-face plate (alpha copied from `warning.png`); `RenderSafetySign` tints it with the template body colour for the plain back face. |
| `assets/ntmdoors/textures/models/doors/safety_sign/back_plaque.png` | Runtime 260x200 white RGB + alpha silhouette mask of the slim centered room plaque (alpha copied from `room_plaque.png`); tinted with the plaque skin's body colour for the plain back face. |
| `assets/ntmdoors/textures/models/doors/safety_sign/body_font.txt` | Runtime metrics for the body font atlas: atlas size, cell size, columns, first code, glyph count, padding, baseline, ascent, descent, line pitch, maximum line width and one advance per printable ASCII glyph in 1/1000 logical pixel. |
| `assets/ntmdoors/textures/items/safety_sign_<template>.png` | Fifteen 64x64 flat inventory icons: the same rounded printed sign at 64x48, transparent outside (the room plaque icon is the slim plate centered in the 64x64 canvas, y=18..46). |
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
  flush surface stays stable against the wall. Live text is drawn 0.0008 block closer with a
  stronger `-2, -2` polygon offset, so it stays in front of the face at long range where the tiny
  physical separation is below depth precision; both offsets are disabled afterwards.
- Standard printed face (CAUTION, MANDATORY, PROHIBITED) in 260x200 logical space:
  - outer rounded rectangle `0..260 x 0..200`, radius 14, body/rim colour;
  - rounded keyline `4..256 x 4..196`, radius 10, header/keyline colour (4px keyline);
  - rounded inner surface `8..252 x 8..192`, radius 6, body colour (4px outer rim);
  - header strip `y = 8..68` in the header colour, clipped to the inner rounded top corners;
  - plain body `y = 68..192` in the body colour; Open Sans Bold word inside 228x40 at `(130, 38)`;
  - body text centre is texture V `130/200`.
- WARNING face (owner-supplied WARNING reference) uses the same rim/keyline geometry (radii 14,
  10, 6; 4px rim/keyline) with the reference palette and a taller band:
  - outer rim, body and header word `#FFE600`; keyline and header band `#0A0A0A`;
  - header strip `y = 8..80` (40% band), clipped to the inner rounded top;
  - Open Sans ExtraBold yellow WARNING word inside 230x46, centred at `(130, 44)`;
  - yellow body `y = 80..192` with dark `#161616` player text; body text centre V `136/200`.
- DANGER face (owner-supplied DANGER reference) in 260x200 logical space:
  - outer rounded card `0..260 x 0..200`, radius 12, `#0A0A0A` thin outer outline;
  - white rim `1.5..258.5 x 1.5..198.5`, radius 10.5, `#FAFAFA`;
  - black inner frame `5.5..254.5 x 5.5..194.5`, radius 6.5;
  - inner rounded surface `8..252 x 8..192`, radius 4, body `#F2F2F2`; clipped header strip
    `y = 0..80` in `#0A0A0A` merges with the inner frame, leaving a 40% black top band;
  - white-outlined red oval centred at `(130, 44)`: outer white ellipse 206x46, inner red ellipse
    `#E31B23` inset 2.5px (201x41);
  - heavy white `DANGER` word (Open Sans ExtraBold) inside 158x27 at the oval centre;
  - light body `y = 80..192` with dark `#1B1B1B` player text; body text centre V `136/200`.
- NOTICE face (owner-supplied NOTICE reference with framed-card border) in 260x200 logical space:
  - outer rounded card `0..260 x 0..200`, radius 12, `#0A0A0A` thin outer outline;
  - white rim `1.5..258.5 x 1.5..198.5`, radius 10.5, `#FFFFFF`;
  - black inner frame `5.5..254.5 x 5.5..194.5`, radius 6.5, `#0A0A0A`;
  - inner rounded card `8..252 x 8..192`, radius 4, `#FAFAFA`;
  - sharp-cornered MANDATORY-blue header band `x = 12..248`, `y = 12..74` (236x62), `#215E8F`
    (the same blue as the MANDATORY sign), inset 4px inside the inner card like a printed label
    header;
  - heavy white NOTICE word (Open Sans ExtraBold) inside 216x46, centred at `(130, 43)`;
  - near-white body `#FAFAFA` below `y = 74` with dark `#161616` player text; body text centre
    V `133/200`.
- EMERGENCY face (owner-supplied red reference) in 260x200 logical space:
  - outer rounded card `0..260 x 0..200`, radius 12, `#0A0A0A` thin outer outline;
  - white rim `1.5..258.5 x 1.5..198.5`, radius 10.5, `#FFFFFF`;
  - rounded caution-stripe band `4..256 x 4..196`, radius 9, clipped diagonal stripes: white
    `#FFFFFF` base with 8px `#E31B23` red stripes at 45 degrees on a 16px logical period;
  - inner red field `14..246 x 14..186`, radius 5, `#E31B23`;
  - heavy white `EMERGENCY` word (Open Sans ExtraBold) inside 204x34, centred at `(130, 41)`;
  - red body below the header (`y = 68..186`, 118px high) for white `#FFFFFF` player text; body
    text centre V `127/200`.
- Headerless colour faces (BLUE, YELLOW, ORANGE, GREEN, BLACK, RED, WHITE) in 260x200 logical
  space:
  - outer rounded rectangle `0..260 x 0..200`, radius 14, body/rim colour;
  - rounded keyline/border `4..256 x 4..196`, radius 10, contrasting border colour (`#0A0A0A` on
    YELLOW/ORANGE/WHITE, `#FFFFFF` on BLUE/GREEN/BLACK/RED);
  - rounded inner plate `8..252 x 8..192`, radius 6, body colour;
  - no header strip, no header band and no header word; the whole 244x184 inner plate is writable
    body area for up to six body lines, body text centre V `100/200`.
- ROOM_PLAQUE face in 260x200 logical space (small two-line slim plaque):
  - transparent above y=44 and below y=156, so only the slim plate is visible in the same flat face;
  - outer black rounded plate `0..260 x 44..156`, radius 12, `#0A0A0A`;
  - rounded white frame `4..256 x 48..152`, radius 8, `#FFFFFF` (4px border);
  - rounded black interior `8..252 x 52..148`, radius 5, `#0A0A0A`;
  - no header strip, band or word; the 244x96 inner field holds two editable lines at body text
    centre V `100/200`, with a 150% default text scale.
  - seven colour skins reuse the headerless border/body/text colours on the same geometry; the
    default `room_plaque.png` is skin 0 (BLACK), and skin 1..6 are `room_plaque_blue.png`,
    `room_plaque_yellow.png`, `room_plaque_orange.png`, `room_plaque_green.png`,
    `room_plaque_red.png` and `room_plaque_white.png`.
- Standing sign layout (same flat face, post-mounted in the cell above a solid floor block):
  - the wall-authored 260x200 face is translated in the renderer by `STANDING_SHIFT_Y` =
    `0.1640625` (plate spans y `0.359375..0.96875`) and `STANDING_SHIFT_Z` = `-0.53125`, putting the
    face plane at z `-0.03175` in NORTH-authored cell space (back of the plate just clear of the
    post front at z `-0.03125`, with the plain back face at `BACK_Z` = `0.49975` local, half the
    plate thickness behind the printed face);
  - small oak wooden post `1x1` model pixel (`POST_WIDTH` = `0.0625`) centered on x/z `0`, from the
    floor y=0 to `POST_TOP` = `0.625` (10 model pixels) so its top rises a little way up behind the
    plate for support; post texture is `post.png`, drawn with explicit outward normals for shader
    packs;
  - selection outline is the union box x ±0.40625, y 0..0.96875, z `-0.03175..0.03125`; collision
    adds the thin plate box (y `0.359375..0.96875`, z `-0.03175..-0.03125`) plus the 0.0625-square
    post box (y 0..0.625).
- Pixels outside the outer rounded rectangle are transparent on every face. `RenderSafetySign`
  draws the face with alpha testing, and the GUI/item icons blend it over their backgrounds. When
  the camera is behind a sign, `RenderSafetySign` draws only the plain back face (a white alpha
  silhouette mask tinted with the template or skin's primary `getBodyColor()`, with an outward +Z
  normal) so mirrored face textures, header words, header bands and player text are never visible
  from the back.
- Header words and body font: Open Sans Bold for the runtime body glyph atlas, CAUTION,
  MANDATORY, PROHIBITED and preview captions; Open Sans ExtraBold for WARNING, DANGER, NOTICE and
  EMERGENCY. Copyright 2020 The Open Sans Project Authors, licensed under SIL OFL 1.1
  (`fonts/OFL.txt`). `build_signage.ps1` loads `fonts/OpenSans-Bold.ttf` and
  `fonts/OpenSans-ExtraBold.ttf` into private font collections and builds GDI+ outline paths with
  `GraphicsPath.AddString`. The font files and license are source-art only and are not packaged in
  the jar; the rasterized header textures, body glyph atlas and metrics are.
- Body font atlas and layout: 512x256 white alpha glyph atlas, 16x8 cells of 32x32 logical face
  pixels, covering printable ASCII 32..126 (95 glyphs; the 16x6 used cells leave two blank rows).
  Glyphs are rendered with Open Sans Bold at em 23 logical px, 4x supersampled and box-filtered,
  with the pen origin 3 logical px into each cell and the baseline at y=25. Runtime metrics in
  `body_font.txt`: padding 3, baseline 25, ascent 18, descent 6, line pitch 26, maximum line width
  226, plus each glyph advance in 1/1000 logical pixel. Two line slots (the room plaque) span a
  50-logical-pixel block (`ascent + linePitch + descent`); four line slots span a 102-logical-pixel
  block (`ascent + 3 * linePitch + descent`); six line slots span a 154-logical-pixel block
  (`ascent + 5 * linePitch + descent`), horizontally centred on x=130. Lines wider than 226
  logical px are condensed horizontally to fit. At 100%, four lines leave symmetric clearances
  inside each header body panel: 5 px top/bottom on WARNING and DANGER, 8 px on NOTICE and
  EMERGENCY and 11 px on CAUTION, MANDATORY and PROHIBITED; six lines leave 15 px top/bottom on
  each headerless plate. The two-line room plaque spans 75 px at its 150% default inside its
  96 px inner field (at least 10 px clearance top/bottom).
- Player text: header signs have four lines, headerless colour signs have six, and the room plaque
  has two, up to 16 printable ASCII characters per line, drawn live from the packaged Open Sans
  Bold atlas by `SignBodyFont` in the template's text colour. The same atlas, metrics, scale and
  layout drive both `RenderSafetySign` and the `GuiSafetySign` preview, so the editor preview
  matches the world face. The body centre is selected per template (`SafetySignTemplate`
  `getBodyCenterV()`): V `136/200` for WARNING and DANGER, V `133/200` for NOTICE, V `127/200`
  for EMERGENCY, V `130/200` for CAUTION, MANDATORY and PROHIBITED, and V `100/200` for the seven
  headerless colour signs and the room plaque. Each template also exposes its body-panel height
  (`getBodyHeightPixels()`): 112 px for WARNING and DANGER, 118 px for NOTICE and EMERGENCY,
  124 px for CAUTION, MANDATORY and PROHIBITED, 184 px for the headerless signs and 96 px for the
  room plaque's inner field, plus its line count (`getLineCount()`: 4, 6 or 2). One logical face
  pixel is 1/320 block
  (`SafetySignLayout.FACE_TEXEL_WORLD_SIZE`), so at 100% em 23 px is 0.071875 block, the 102 px
  four-line block is 0.31875 block high and the 154 px six-line block is 0.48125 block high. Body
  text is alpha-tested and blended over the face; the text quads use a `-2, -2` polygon offset
  against the face's `-1, -1` so they remain visible at long range.
- Text scale: each sign stores an optional `textScale` percentage preset: 100 (default for
  existing templates), 115, 130 or 150; the room plaque's default is 150
  (`SafetySignTemplate.getDefaultTextScale()`; `SafetySignText.normalizeTextScale` snaps malformed
  values; `MIN`/`MAX` are 100/150). `SignBodyFont` finds the first and last lines containing visible glyphs, centres that used-line
  block vertically on the body centre, scales glyphs and line pitch by the requested factor, and
  clamps the effective scale to `(bodyHeight - 2 * 2 px) / usedBaseBlockHeight` so the scaled block
  keeps at least 2 px clearance top and bottom and never clips. Lines still condense horizontally
  to the 226 px cap. On header signs with four lines, the effective maximum is about 105.9% on
  WARNING/DANGER, 111.8% on NOTICE/EMERGENCY and 117.6% on CAUTION/MANDATORY/PROHIBITED; three
  lines reach 142.1% on WARNING/DANGER and 150% on the other header signs, and one or two lines
  can use the full 150% everywhere. On the 184 px headerless plates, six lines cap near 116.9%,
  five lines near 140.6%, and four or fewer lines can use the full 150%. The 96 px room-plaque
  field has 92 px usable height, so both two-line and one-line text can use the full 150% default.
  Blank gaps between used lines keep their slot spacing, and one-to-three-line signs are centred
  as a group instead of sitting at the top of a four-line block.

The ISO 3864-2/3864-4 and ANSI Z535 publications and the owner-supplied CAUTION, WARNING, DANGER,
NOTICE and EMERGENCY reference images were colour, layout and proportion references only. Apart
from Open Sans Bold and ExtraBold (documented above), no third-party images, fonts, vectors or
textures are included in the shipped textures; every other pixel is written by the generator.

## Regenerate

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art/signage/build_signage.ps1
```

The generator is deterministic and rewrites the runtime OBJ, fifteen template face textures plus
the six room-plaque skin faces, the body font atlas and metrics, fifteen item icons, fifteen item
model stubs and `preview_signage.png`. It
needs `fonts/OpenSans-Bold.ttf`, `fonts/OpenSans-ExtraBold.ttf` and `fonts/OFL.txt` beside the
script, validates every body glyph fits its 32x32 cell and every generated triangle winding
against its intended normal while writing the OBJ, and removes any stale `frame.png`.

## Behaviour (code)

- `BlockSafetySign`: wall-style placement on horizontal faces of solid blocks or static chain-link
  fences and standing post placement on solid floors, four horizontal facings, ultra-thin flat face
  collision and selection, the fifteen templates stored in `TileEntitySafetySign` and applied
  through `getActualState`; metadata bits 0-1 store facing and bits 2-3 store mount (0 wall,
  1 fence, 2 standing; old saves keep wall/fence), while the template comes from the tile entity.
  Fence-mounted selection and collision boxes slide back from the sign cell into the fence cell by
  the fence's per-cell mount inset so the plate sits flush on the panel, arm or rim. Standing signs
  use a selection union around plate+post; `addCollisionBoxToList` adds the thin plate box and
  1x1-pixel wooden post box separately. There is no harvest-tool requirement, so any break destroys the text and
  scale and drops one blank sign of the stored template. Losing the supporting wall, fence
  (including a partner cell of a multi-block chain-link piece) or floor below a standing sign pops
  it off with the same blank drop. Right-click opens the editor for any player.
- `ItemSafetySign`: item metadata 0-14, named subtypes (`Warning Sign`, `Caution Sign`, `Danger
  Sign`, `Notice Sign`, `Mandatory Sign`, `Emergency Sign`, `Prohibited Sign`, then `Blue Sign`,
  `Yellow Sign`, `Orange Sign`, `Green Sign`, `Black Sign`, `Red Sign`, `White Sign` and `Room
  Identification Plaque`), flat icons registered in `ClientModels` and creative-tab entries in the
  same order. Placement accepts solid
  horizontal faces and any static chain-link fence cell (1x2, wide, 2x2 and 3x3 sets, at any
  height) while rejecting fence gates, barred fences and vanilla/other fences. Top-face clicks on
  a solid block (or horizontal side clicks that cannot host a wall/fence sign) place a standing
  sign in the cell above, facing the player four ways; top clicks on chain-link fences and bottom
  clicks are rejected. No new block, item or network IDs are added.
- `ChainLinkFenceSupport`: shared static class that recognizes the 27 static chain-link fence
  blocks (`BlockChainLinkFence`, `BlockChainLinkFenceWide`, `BlockChainLinkFence2x2`,
  `BlockChainLinkFence3x3`, `BlockChainLinkFenceWideCorner`; gates excluded) and computes the flush
  mount inset from the clicked fence cell's `getBoundingBox` surface along the clicked horizontal
  side (0 at cell-boundary arms/edges, 0.46875 on a straight panel face).
- `TileEntitySafetySign`: stores the template, two lines for the room plaque, four lines for header
  signs or six lines for headerless colour signs, `textScale` and the room plaque skin index in NBT
  (`template`, `lines`, `textScale`, `skin`). Room-plaque saves write two entries in `lines`,
  header-sign saves write four and headerless saves write six; `skin` defaults to 0 for old saves
  and non-plaque templates. Missing `textScale` loads the template default (150 for a new room
  plaque, 100 for all existing templates); malformed values snap to a preset, and extra lines on a
  legacy header template are ignored, so older saves and signs created before the size option keep
  their exact appearance. `cycleSkin()` advances the room plaque through the seven headerless
  colour skins (wrapping to the default BLACK) and syncs the tile entity; it returns false for all
  other templates. Breaking or pick-blocking a sign returns the plain default item with no NBT
  skin, so the skin is not carried by dropped items. `setContent(lines, scale)` truncates
  to the template's line count, sanitizes both values, syncs the tile entity when either changes
  and leaves breaking/drops unchanged (a broken or unsupported sign still drops one blank sign of
  the same template). Client rendering uses `getMaxRenderDistanceSquared()` backed by `SignConfig`'s
  `ntmdoors-signs.render.RenderDistance` (default 48 blocks, 0 = unlimited): Forge's TESR
  dispatcher skips signs beyond that limit before any lightmap, light or GL state work, while their
  stored lines and scale stay loaded and reappear when you return within range.
- `GuiSafetySign`: simple vanilla-style screen with the dimmed world behind it, the title
  `Edit sign message`, a live flat sign preview on the left (the full 260x200 face is scaled down
  into 140x105 with `drawScaledCustomSizeModalRect`, then the player lines are drawn with
  `SignBodyFont` using the same scale and layout as the world renderer, with the room plaque's
  active skin face and text colour), two plain `GuiTextField`
  rows on the right for the room plaque, four for header signs or six for headerless colour signs
  (the last row ends at y=194, clear of the buttons and bottom row), small `Clear` and `Shift` buttons under the
  preview, a wider `Size: 100%` button below them, and `Cancel` / `Done` at the bottom. `Clear`
  empties all lines of the current sign without changing the selected size; `Shift` cycles the
  active line; `Size` cycles 100% -> 115% -> 130% -> 150% -> 100% and updates the preview live.
  When the body panel clamps the selected preset for the current lines, the button appends the
  fitted value (for example `Size: 150% (fit 106%)`). Enter saves, Escape cancels and Tab/Shift-Tab
  cycles fields. There is no custom dark panel, chip, helper copy or frame chrome.
- `MessageSafetySignOpen` / `MessageSafetySignText`: packets 56/57 (no new network IDs). Both
  packets carry six line slots plus a `textScale` byte; the open packet (56) also carries the
  normalized skin byte so the editor preview shows the active room-plaque colour, while the save
  packet (57) leaves skin to the screwdriver. Room plaques keep two slots, header signs
  keep four and the server truncates to the template's two, four or six lines. The server validates reach and that
  the block is still a sign, re-sanitizes every line (keeps printable ASCII 32..126 only, stripping
  formatting codes, control characters and non-ASCII glyphs; 16-character cap), snaps the scale to
  a preset, updates lines and scale together and syncs the tile entity. There is no ownership or
  lock check.
- `ItemScrewdriver`: sneak + right click on a room plaque cycles its skin index (server-side
  `TileEntitySafetySign.cycleSkin()` then sync) and returns SUCCESS so the editor does not open;
  plain right click returns PASS and opens the editor as usual. Sneaking on any other sign
  template returns PASS because only the room plaque has alternate skins.
- `RenderSafetySign`: draws only the flat `Face` OBJ group with a `-1, -1` polygon depth offset and
  alpha-tested rounded corners, selecting the face texture and text colour for the tile entity's
  skin index (`SafetySignTemplate.getFaceTextureId(skin)` and `getSkin(skin).getTextColor()`), then
  the player's live lines in the skin's text colour with
  `SignBodyFont` under a `-2, -2` polygon offset and alpha-tested blending so the text stays
  visible beyond a few metres. Fence-mounted signs translate the whole face and text toward the
  support cell by the same `ChainLinkFenceSupport.mountInset()` used by the collision box so the
  plate and writing sit flush on the fence, and their render bounding box grows by one block to
  cover the shifted plate. Standing signs first draw the small oak wooden post with explicit
  outward normals from `post.png`, then translate the same wall-authored face and text by
  `STANDING_SHIFT_Y`/`STANDING_SHIFT_Z` onto the post front. The renderer checks which side of the
  sign plane the camera is on: from the front it draws the printed face and live text; from the
  back it draws only `drawBackFace` (the `back_full.png` or `back_plaque.png` white alpha mask
  tinted by `skin.getBodyColor()` with a +Z normal), so text, headers and mirrored artwork never
  show from behind. It passes the tile entity's `getTextScale()` and template to
  `SignBodyFont`. While drawing text it disables lighting, colour material and fog through both
  `GlStateManager` and raw GL calls, resets the raw blend equation/function, and restores them
  afterwards. Because shader packs ignore fixed-function lighting and use vertex normals in their
  deferred pass, the glyph quads carry per-vertex normals aligned with the printed face (the text
  matrix's 180-degree Y turn would otherwise flip the inherited face normal and shade white text as
  a back face, leaving it grey). Light text therefore renders at its exact colour (pure `#FFFFFF`
  on white-bordered signs) regardless of outside render state, stale vertex arrays, blend modes,
  fog or shader-pack lighting.
- `SignBodyFont`: client-only loader/renderer for `body_font.png` and `body_font.txt`. It validates
  the metrics header and all 95 advances, caches them until a resource reload (`clear()`), measures
  up to six lines and condenses them to 226 logical px, centres the used lines, scales and
  auto-fits them (keeping 2 px clearance top and bottom in the template body), and draws textured
  per-vertex-coloured glyph quads with explicit local `+Z` normals (matching the printed face after
  the text matrix transform) from the atlas in logical face pixels for both world and GUI rendering
  (forcing textured modulation only while glyphs draw). If the metrics are missing or invalid it
  logs one warning and skips body text instead of crashing.

## Verification

- Disposable dev-server probes, all 0 failures: the safety sign/config probe (14 checks: config
  `ntmdoors-signs.render.RenderDistance=48`, registry IDs, no harvest tool, wall-only top/bottom
  rejection, flush 0.0005-block boxes for all four facings, 14 then-current templates and TE
  restore, NBT line counts, sanitization/scale edit round-trip, header truncation, blank drops,
  support-loss drop and cleanup), the fence-mount probe (9 checks: 27 static chain-link blocks all recognized with
  6 gates and barred/vanilla fences rejected; all 27 blocks × 4 horizontal sides = 108 placements
  with exact flush plate boxes, fence mount metadata round-trip and TE template; fence top/bottom
  face clicks rejected; barred/vanilla fence placement rejected; real 1x2 fence with lower/upper
  north/south signs where breaking either half drops all 4; wide, 2x2, 3x3, 3x1, wide T-junction
  and 3x3 T-junction pieces each breaking one cell and dropping every mounted sign; wall-mount
  regression; cleanup) and the room-plaque probe (6 checks: 15 templates with ROOM_PLAQUE ordinal
  14, id/name/key, 2 lines, default 150, black/white palette, 96 px field, 15 creative subtypes and
  registry IDs 752/4662; wall placement at default 150 with NBT lines=2/textScale=150, missing
  textScale defaults 150 for plaque and 100 for WARNING, stored scale 115, six-slot edit truncated
  to two lines with sanitization and NBT round-trip; pick/break blank drop metadata 14; chain-link
  fence mount flush at 0.46875 inset and fence-break drop; existing 4/6-line default-100
  regression; cleanup), and the room-plaque skin probe (6 checks: 7 skins in order black/blue/
  yellow/orange/green/red/white with exact headerless border/body/text colours and face ids,
  all other templates single-skin; tile entity cycle sequence 1..6->0, skin NBT write/read, missing
  skin -> 0, invalid skin 99 -> 1, setContent preserves skin, WARNING cannot cycle; screwdriver
  plain right click PASS, sneak right click SUCCESS cycling 1..6->0->1 including fence-mounted
  plaque, WARNING PASS; pick/break drop plain metadata-14 item with no NBT tag; open packet skin
  byte round-trip and normalization; cleanup). Client-only render offset/bounds compile-checked
  and derived from the same verified `ChainLinkFenceSupport.mountInset()` geometry.
- Static texture check: all faces are 260x200 with transparent corners. WARNING matches its
  `#FFE600` rim/body through to its black `#0A0A0A` keyline/header band ending at y=80; DANGER
  matches its thin black outer outline, `#FAFAFA` rim, `#0A0A0A` frame/header, `#E31B23` red oval,
  white word and `#F2F2F2` body; NOTICE matches its thin `#0A0A0A` outer outline, `#FFFFFF` rim,
  `#0A0A0A` inner frame, `#FAFAFA` card, `#215E8F` MANDATORY-blue band at x 12..248 / y 12..74 and
  near-white body. CAUTION, MANDATORY and PROHIBITED match their existing rim/keyline/header/body colours, and
  EMERGENCY matches its red/caution-stripe reference. ROOM_PLAQUE is transparent at y 0..43 and
  156..199; its opaque bounds are x 0..259, y 44..155 with black `#0A0A0A` at y 44..47/52..147,
  white `#FFFFFF` border at y 48..51/148..151 and black interior throughout the center; its icon
  is 64x64 with the slim plate at y 18..46. The six alternate room-plaque faces keep the same
  transparent margins/bounds and use the headerless colours: BLUE white border/#215E8F fill,
  YELLOW black border/#FFE600 fill, ORANGE black border/#F3AD1E fill, GREEN white border/#31865C
  fill, RED white border/#9B2423 fill, WHITE black border/#FFFFFF fill. All icons are 64x64 with
  transparent corners.
- `preview_signage.png` (2400x1968, 4x4 cells) visually checked: WARNING uses the yellow/black
  high-visibility reference, DANGER the white-card/red-oval reference, NOTICE the framed
  white-card/MANDATORY-blue-header reference and EMERGENCY the red plate with thin black outline,
  white rim, diagonal red/white caution-stripe border, heavy white EMERGENCY word and four white
  sample lines, while CAUTION, MANDATORY and PROHIBITED keep the Open Sans Bold rounded rim/keyline
  layout. BLUE, YELLOW, ORANGE, GREEN, BLACK, RED and WHITE
  show the headerless six-line plates with no header band or word, white borders and matching white
  sample text on BLUE/GREEN/BLACK/RED, and black borders with dark sample text on YELLOW/ORANGE/
  WHITE. ROOM_PLAQUE shows the slim 260x112 black plaque with a white frame and two white sample
  lines (BEDROOM / KYRON) at 150% default. Every tile's sample body text is drawn from the runtime
  body atlas and metrics in bold Open Sans rather than Minecraft's pixel font; header tiles show
  four lines centred at V 136/200 (WARNING/DANGER), 133/200 (NOTICE) or 130/200 (other four),
  headerless tiles show six lines centred at V 100/200, and the room plaque shows two lines
  centred at V 100/200. The legend fits all fifteen swatches and labels in the final 4x4 grid.
- Body font atlas check: `body_font.png` is 512x256; the 95 printable ASCII cells (space blank,
  94 glyphs non-blank) use rows 0..5 only, rows 6..7 are fully transparent, every glyph stays
  inside its 32x32 cell (ink x 1..25, y 7..30), and RGB is white (255) in every pixel, including
  transparent background pixels, so tinted sampling has no dark edge fringe. `body_font.txt` parses
  with 95 advances, padding 3, baseline 25, ascent 18, descent 6, line pitch 26, max line width
  226 and a 102 px four-line block. Sample widths at em 23: `ABCDEFGHIJKLMNOP` 239.39 logical px
  (condensed by 0.944 to 226), 16 `W`s 355.78 logical px condensed by 0.635 to 226,
  `SLIPPERY FLOOR` 187.97 logical px. A four-line sample using the owner's lines (`FORKLIFTS IN` /
  `USE` / `TEST WRITING` / `GOOOOOOOOOOOOOOOG`) confirmed the first three lines are uncondensed
  (152.89, 42.93 and 159.48 logical px), the long fourth line condenses to 226 logical px, and all
  four lines fit inside the WARNING body with top/bottom clearance.
- Text scale checks: old NBT without `textScale` loads as 100; NBT round-trip writes `textScale`;
  stored values normalize to presets (0/50 -> 100, 121 -> 115, 124/130 -> 130, 200 -> 150) and a
  wrong-type key falls back to 100. Raw and normal packet round-trips preserve the scale byte and
  normalize invalid values; non-ASCII text is stripped. Layout check sheet: WARNING four lines on
  the owner's sample grows from 100% to the 105.9% fit at a 150% request, three lines reach 142.1%
  with 2 px reserved clearance, two lines and one line reach 150%, and one-to-three-line bodies
  render vertically centred. No visual clipping or overlaps observed.
- Headerless and room-plaque template checks: enum order/appended metadata 7-14 is BLUE, YELLOW,
  ORANGE, GREEN, BLACK, RED, WHITE then ROOM_PLAQUE after PROHIBITED; all fifteen names/translation
  keys resolve; line counts are `[4,4,4,4,4,4,4,6,6,6,6,6,6,6,2]`; body-panel heights are
  `[112,124,112,118,124,118,124,184,184,184,184,184,184,184,96]` with body centres V 100/200 on
  the headerless plates and the room plaque. Text colours are `#FFFFFF` on
  BLUE/GREEN/BLACK/RED/ROOM_PLAQUE (matching their white borders), `#161616` on YELLOW and WHITE
  and `#1B1B1B` on ORANGE. Default text scale is 150 for ROOM_PLAQUE and 100 for all other
  templates. Static pixel checks on all seven headerless 260x200 faces confirmed transparent
  corners, exact rim/body fill, 4px border band at the same coordinates as the header faces
  (`#FFFFFF` on BLUE/GREEN/BLACK/RED, `#0A0A0A` on YELLOW/ORANGE/WHITE), flat fill across the old
  header area (no header band or word), and matching 64x64 transparent-corner icons. ROOM_PLAQUE
  face/icon pixel checks confirmed transparent margins y 0..43 and 156..199, black lip y 44..47,
  white 4px frame y 48..51, black interior y 52..147 with the matching bottom border y 148..151
  and lip y 152..155, plus its 64x64 icon plate y 18..46. NBT checks confirmed old four-line header
  saves stay four lines, headerless saves write six (including WHITE), room-plaque saves write two
  lines and default to 150% when `textScale` is absent, legacy templates ignore rogue 5th/6th lines
  on load, and packet round-trips carry six line slots plus the normalized scale byte.
- EMERGENCY check: `emergency.png` is 260x200 with transparent corners, `#0A0A0A` outer outline,
  `#FFFFFF` rim, alternating `#FFFFFF`/`#E31B23` diagonal stripes in the caution border band, solid
  `#E31B23` inner field with heavy white EMERGENCY lettering, and white sample body text centred
  at V 127/200; its template entry uses body height 118px, four lines, `#FFFFFF` label/text
  colours and `#E31B23` header/body metadata.
