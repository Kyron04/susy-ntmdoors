# Roller Curtin sources

Source folder for the **Roller Curtin** tile door (`ntmdoors:roller_curtin` and its `_locked` /
`_security` forms), ported from the approved standalone preview-workshop model
(`ntmdoors-preview/model.js`).

## What the door is

- A 3x3 roller-curtain door in 0x85949E grey-blue painted metal: a slim 0.16-high top header with
  an inset front trim panel, two-sided slats with bright rolled top lips over a dark gap core, a
  0.20-high bent bottom rail (vertical front sheet plus an inward flange) with a centred pull
  handle, and 1 px side guide channels with dark inner seals.
- **Tile door:** the base door is 3 wide x 3 high and extends by one block across and above, up
  to 12x12. Using another Roller Curtin item on the outer half-block band of the door's left,
  right or top edge grows the door by one column or row. The frame (header, fascia, guides, rail)
  extends modularly at the same 16 px per block texture pitch.
- **Centred handle:** the pull handle is always on the door's centre - on the middle block for
  odd widths (3, 5, 7 ...), across the seam between the two middle blocks for even widths
  (4, 6, 8 ...).
- **Uniform slats:** the slat count fills the curtain height at the base pitch (2.672 / 14) with
  the same 0.032 gap; the slat height absorbs the remainder: 14 slats at 3 high, 19 at 4, 24 at 5,
  30 at 6, 35 at 7, 40 at 8.
- **Roll-up:** the whole curtain translates up by the curtain opening height (`height - 0.36`)
  over 70 ticks and is clipped at the header underside (`height - 0.16`). The slats roll up behind the header while the
  bottom rail with the pull handle comes to rest directly under the header at the top of the
  frame, so it does not vanish; the header and guide channels stay static. Collision and
  selection are the static header/guide boxes plus one moving curtain box that follows the
  animation.
- **Skins:** the screwdriver cycles seven finishes: the default 0x85949E grey-blue plus red,
  yellow, blue, green, black and orange. The painted parts (slats, lips, frame/rail and fascia)
  swap texture; the near-black gasket and the bare metal handle stay the same on every skin.

## Model

The runtime mesh is **generated in Java** per footprint by
`src/main/java/com/ntmdoors/door/RollerCurtinGeometry.java` (`buildObj(width, height)`, an
in-memory Wavefront OBJ read by `ObjModel.getRollerCurtin`), so there is no shipped door OBJ.
Only outward faces that can be seen are emitted; the base 3x3 door has 442 triangles (54 faces).

| Group | Moving | Texture | Contents |
|---|---|---|---|
| `Frame` | no | `roller_curtin_frame.png` | header beam, guide channels |
| `Fascia` | no | `roller_curtin_fascia.png` | inset front trim panel |
| `Seal` | no | `roller_curtin_gasket.png` | dark guide linings |
| `Curtain_Core` | yes | `roller_curtin_gasket.png` | dark inner gap sheet |
| `Curtain_Slats` | yes | `roller_curtin_body.png` | slat bodies |
| `Curtain_Lips` | yes | `roller_curtin_lip.png` | rolled top lips (front and back) |
| `Curtain_Rail` | yes | `roller_curtin_frame.png` | bottom rail front and flange |
| `Curtain_Handle` | yes | `roller_curtin_handle.png` | handle bar and posts |

## Textures

`build_roller_curtin.ps1` regenerates the textures into `textures/` and copies them to
`src/main/resources/assets/ntmdoors/textures/models/doors/`. Every tile is 16x16 saddle noise
driven by the same deterministic LCG (`state = state * 1664525 + 1013904223 mod 2^32`).

Each skin has four painted tiles (`body`, `lip`, `frame`, `fascia`) derived from one base RGB by
fixed offsets: lip +14/+13/+13 (variation 1), frame -18/-17/-15, fascia -4/-4/-3 (the base body
uses variation 2). The seeds are 0xC051 (body), 0xC052 (lip), 0xC053 (frame) and 0xC054 (fascia).
File names are `roller_curtin_body.png` ... for the default skin and `roller_curtin_<skin>_body.png`
... for the others.

| Skin | Suffix | Base RGB | Body hex |
|---|---|---|---|
| default grey-blue | (none) | 133 / 148 / 158 | `0x85949E` |
| Red | `_red` | 158 / 62 / 54 | `0x9E3E36` |
| Yellow | `_yellow` | 217 / 166 / 43 | `0xD9A62B` |
| Blue | `_blue` | 63 / 110 / 150 | `0x3F6E96` |
| Green | `_green` | 79 / 138 / 88 | `0x4F8A58` |
| Black | `_black` | 51 / 56 / 61 | `0x33383D` |
| Orange | `_orange` | 210 / 118 / 42 | `0xD2762A` |

Shared by every skin:

| Runtime asset | Base RGB | Variation | Seed |
|---|---|---|---|
| `roller_curtin_gasket.png` | 26 / 30 / 34 | 2 | `0xC057` |
| `roller_curtin_handle.png` | 60 / 68 / 76 | 2 | `0xC059` |

Run from this folder:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build_roller_curtin.ps1
```

Optional parameter `-RepoRoot` redirects where the runtime textures are copied.

## Door declaration

`DoorDecls.rollerCurtin(width, height)` builds and caches a `DoorDecl` per size (footprint
`minX..maxX, 0..height-1, 0..0`, with `minX = -((width - 1) / 2)` so the core cell stays in the
bottom row). The registered 3x3 entry is `DoorDecls.ROLLER_CURTIN`, appended after the Hangar Door
through `AFTER_SIGNS`; the tile entity stores the current width and height in NBT (`curtainW` /
`curtainH`, synced to clients) and `getDecl()` resolves the matching sized declaration.

The door has no crafting or upgrade recipes and no dedicated audio yet; it reuses the shared
HBM-derived garage movement loop and stop cues as placeholders. The screwdriver cycles the
seven skins through the per-group skin lists (`partSkin`) on the painted groups.
