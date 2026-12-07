# Texture Manifest - NTM Bank Vault Door

**Status:** locked before Blockbench blockout. The Blockbench blockout currently uses four group textures (shared vault steel for door/backplate, wheel, and two rails); final single-atlas paint per this manifest is still pending.
**Scale:** 1 block = 16 px = 16 Blockbench units
**Rule:** every 1 x 1 block surface gets a 16 x 16 texel region. No 2x density, no smooth/high-res painted face.
The complete 4.5-block door front is 72 x 72 (4.5 x 4.5 tiles), not a single 16 x 16 image stretched across the leaf.

---

## 1. Atlas

| Item | Value |
|---|---|
| Main texture | **512 x 512**, one PNG |
| Tile grid | 32 x 32 tiles of 16 x 16 |
| Filter | Nearest, no mipmap blur in the preview; mipmaps only with padding |
| Padding | 2 px between UV islands |
| Alpha | binary cutout for slots / grilles |
| Item icon | no flat `textures/items` PNG; `RenderDoorItem` draws the OBJ |

A 256 x 256 atlas was the earlier estimate, but it only covered the front, back, rim and frame.
Once the back boltwork, hinge, carriage, rails, floor and archway are all at native 16 px/block,
the unique area passes 256 squared. **512 is the safe budget.**

---

## 2. Surface inventory

### Door — front (72 x 72 island)
- Outer disc face: 72 x 72 (20.25 tiles). Medium neutral bank-vault steel grey, the same tone as the frame/backplate; very faint vertical grain, no obvious noise.
- Flat base edge included in the same island.
- Door rim: 240 x 16 strip (15 tiles) — circumference ~14.14 blocks x 1 block thick.
- Face hardware, separate 16-px-aligned islands (0.75-scaled):
  - 5 radial bars: 21 x 2 px face strips; 21 x 2 px side strips; 2 x 2 ends.
  - 5 outer bolt blocks: 5 x 4 px faces; 5 x 2 sides; 4 x 2 ends.
  - 5 white caps: 4 x 2 px faces; 3 x 2 sides.
  - 5 inner hub pads: 2 x 2 px faces.
  - C-guard: 72 x 16 strip (curved length ~4.0 blocks, tube ~0.10 block = 2 px).
  - Hub stack: 3 x 15 x 15 px rings; 3 x 2 hub faces.
- **Wheel** group (0.81 block in the current model, 1.08 x 0.75):
  - 13 x 13 face, 13 x 13 back, 2 px rim strip.
  - 3 spokes at 1 px; hub 2 x 2 px.

### Door — back (72 x 72 island)
- Back disc: 72 x 72 (20.25 tiles). Same medium bank-vault steel grey and subtle grain as the front.
- 8 sliding bolt bars: 14 x 2 px strips.
- 8 bolt blocks: 4 x 4 px faces.
- Gear ring and teeth: 12-px strips.
- Linkage arms: 22 x 2 px strips.
- Service plate, vent lines, central gearbox crosses: 16-px-aligned small islands.
- Back ribs: 2 px strips.

### Frame
- Front face: **80 x 80** (5 x 5 blocks, 25 tiles), with the straight 3 x 3 doorway left empty. Same medium bank-vault steel grey as the door panel, with very faint grain.
- Doorway reveal: 48 x 16 strip for the 1-block wall thickness; sharp top corners, no arch.
- Outer sides: **80 x 16** top and bottom strips; 80 x 16 left/right strips.
- Back: not usually visible; UV it at **80 x 80** or reuse a 48 x 48 metal region.
- Doorway sill: 48 x 16 at the wall bottom edge.
- Hinge post, web, black rings and silver bands: 48 x 48 hardware region; 1-2 px black bands.
- Hinge barrels: 30 x 8 px strips each; hinge lugs 12 x 12.

### Rails and floor
- Three rails. The outer beds and flanges are medium grey; the inner heads/grooves are a darker grey. Both use **opaque, non-transparent noise**.
- The blockout uses two per-group 512 textures (`RailOuter`, `RailInner`); the final atlas can pack the outer surfaces as a 192 x 32 strip and the inner heads as a 192 x 16 strip (longest arc ~10.4 blocks).
- Rail flanges: 1 px strips.
- Metal floor slab inside the portal: 48 x 24 (2.475 x 1.0125 blocks).
- Concrete apron / threshold trim: reused 16 x 16 tiles.

### Carriage (hidden under the door, still textured)
- Spine: 33 x 3 px strip.
- 3 carriers: 12 x 12 px blocks; wheels 3 x 3 px faces; axles 12 x 2 px.
- Support block: 12 x 6.

### Optional label
- Separate 64 x 64 texture, `partSkin("Label")`; 16 px/block, no anti-aliasing.

---

## 3. Budget

| Group | Tiles (16 x 16) |
|---|---:|
| Door front + back + rim | ~55 |
| Door face hardware + wheel | ~20 |
| Door back boltwork | ~20 |
| Frame front/sides/back/doorway | ~47 |
| Hinge + web + rings | ~9 |
| Rails | ~12 |
| Floor / threshold | ~5 |
| Carriage | ~7 |
| **Total unique** | **~175 tiles** |

175 tiles = 44,800 px². A 256 x 256 atlas is close to its limit once 2 px gutters and reused metal
regions are counted; the **512 x 512 atlas remains the target** for comfortable padding and the
label.

---

## 4. UV rules

1. Every face gets a UV island; no face may be left white/checker.
2. 16-px grid: island edges land on 16-px boundaries where the part is block-sized.
3. Thin parts may round to 1-3 px: a 0.12-block bar face is 1.92 px, painted at 2 px.
4. Do not subdivide a texture below 1 px for bolts, weld lines or stencils; merge if smaller.
5. Reuse plain metal/dark-steel tiles where the surface is unexposed or hidden (door back ribs, carriage underside, frame back).
6. Keep the front disc, back disc, rim, frame and wheel on unique islands.
7. 2 px gutters; no bleed across the 512 atlas.
8. Front faces use baked highlights on the top/left and dark seams on the bottom/right, 1-px brush.
9. Palette: near-black, dark steel, mid steel, edge highlight, rust, hazard yellow, warning red, stencil off-white.

---

## 5. Blockbench verification

- 16 units = 1 block; grid 16; texture 512.
- Build a 1 x 1 x 1 reference cube with a 16 x 16 checker texture next to the door; every
  surface must show 16 x 16 squares across one block.
- Inspect the front disc: 72 x 72 px across 4.5 blocks = 4.5 tiles per side.
- Inspect the frame: 80 x 80 px across 5 x 5 blocks = 5 x 5 tiles.
- Inspect the rails: 2-px heads; no rail texture island larger than 8 px tall.
- Final check: every group in the outliner has a texture and every face has a UV.

---

## 6. NTM hooks

- `DoorDecl.modelPath(obj, png)` → one 512 x 512 PNG.
- `partSkin("Label", ...)` only if the label stays separate.
- The blockout binds per-group textures for `Frame`, `Door`, `Wheel`, `RailOuter` and `RailInner`; the final single atlas remains the target.
- The item render uses the same UV atlas, normalized to one block.
