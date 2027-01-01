# Reinforced Glass sources

Source folder for **Reinforced Glass** (legacy registry/asset name `ntmdoors:bulletproof_glass`)
and its fence/wall variant **Reinforced Glass Slab** (`ntmdoors:reinforced_glass_slab`). The
in-game display names are now "Reinforced Glass" and "Reinforced Glass Slab"; the legacy registry
ID and texture filenames stay unchanged so existing worlds keep their blocks.

## What it is

A basic static 1x1x1 decorative block plus its centered fence panel variant. Both use the same
64x64 translucent wire-grid glass texture and 16x16 opaque dark-grain frame texture, have no tile
entity, GUI, door-system logic or crafting recipe.

- **Reinforced Glass:** a black steel frame around the perimeter of the glass block surface.
- **Reinforced Glass Slab:** a full-height 16x16 vertical glass panel, half a block thick (8 px),
  centered in the block footprint; four-way horizontal facing; connects to other coplanar slabs
  into continuous framed slab walls but never to full Reinforced Glass blocks.

- **Glass texture:** 64x64 RGBA (`textures/bulletproof_glass.png`): clean cool blue-green tint
  with only fine per-pixel grain (no baked blotches, gradients or glare marks that would repeat
  per block) and a uniform 8x8 wire grid of fully opaque 1 px metallic lines (`rgb(128, 158, 168)`),
  no welded nodes or crossing blocks. Grid lines sit at cell starts (0, 8, 16, 24, 32, 40, 48,
  56), so the next block's 0 line is the shared seam line and the pattern tiles without a double
  line between blocks.
- **Frame texture:** 16x16 opaque dark powder-coat grain (`textures/bulletproof_glass_frame.png`,
  RGB 13/15/18 +/- 2).
- **Preview:** the 64 px review model is `ntmdoors-preview/model.js`; a snapshot is kept here as
  `preview_model.js` with `preview.png` (the 3/4 preview capture). The preview uses 12 black frame
  boxes around six recessed glass panes on a single block. The runtime block draws the same 1 px
  frame and six thin glass faces, plus connected-glass and inner-corner beams, through a dynamic
  baked model.

## Runtime files

- `src/main/resources/assets/ntmdoors/blockstates/bulletproof_glass.json` - one `normal` variant
  pointing at the placeholder dynamic model. The block has no listed blockstate properties, so
  its state container is a single state.
- `src/main/resources/assets/ntmdoors/models/block/bulletproof_glass_dynamic.json` - minimal
  placeholder model (particle texture only); `BulletproofGlassModel` replaces its baked model on
  `ModelBakeEvent`.
- `src/main/resources/assets/ntmdoors/models/block/bulletproof_glass.json` - full isolated-block
  item model used for inventory/hand rendering: the 0.01..15.99 glass cube comes first, followed
  by all 12 beams, so the opaque frame draws over the glass in first-person item rendering.
- `src/main/resources/assets/ntmdoors/models/item/bulletproof_glass.json` - parent the full item
  model.
- `src/main/resources/assets/ntmdoors/textures/blocks/bulletproof_glass.png` - 64x64 RGBA glass
  texture, identical to `textures/bulletproof_glass.png` here; shared by both blocks.
- `src/main/resources/assets/ntmdoors/textures/blocks/bulletproof_glass_frame.png` - 16x16 opaque
  frame texture, identical to `textures/bulletproof_glass_frame.png` here; shared by both blocks.
- `src/main/resources/assets/ntmdoors/blockstates/reinforced_glass_slab.json` - one `normal`
  variant pointing at the slab placeholder model; `ClientModels` maps all four block states to
  this single model key, and `ReinforcedGlassSlabModel` reads the listed `facing` from the state.
- `src/main/resources/assets/ntmdoors/models/block/reinforced_glass_slab_dynamic.json` - slab
  placeholder (particle texture only), replaced by `ReinforcedGlassSlabModel` on `ModelBakeEvent`.
- `src/main/resources/assets/ntmdoors/models/block/reinforced_glass_slab.json` - full isolated
  slab item model: the centered 8 px-thick glass panel (north/south faces) comes first, then the
  four full-thickness frame beams, so the frame draws over the glass in first-person rendering.
- `src/main/resources/assets/ntmdoors/models/item/reinforced_glass_slab.json` - parent the full
  slab item model.

## Connected frame, seamless glass and inner corners

`BlockBulletproofGlass` overrides `createBlockState` to return an `ExtendedBlockState` with no
listed properties and one unlisted `CONNECTIONS` integer property. `getExtendedState` computes an
18-bit mask from the world around the block (`getMetaFromState` returns 0 and `getStateFromMeta`
returns the default state, so metadata is always 0):

- bits 0..5: whether each of the six neighbours is also Reinforced Glass;
- bits 6..17: for each of the 12 cube edges, whether the diagonal cell across that edge (the
  block offset by the two side directions) is **non-air** (glass or any other block).

`BulletproofGlassModel` (`src/main/java/com/ntmdoors/client/`) is a dynamic `IBakedModel` built
from `FaceBakery` quads with the stitched glass and frame sprites. It decodes the mask per render
call:

- **Glass faces:** a face is returned only when that side has no glass neighbour. Internal faces
  between connected glass blocks are never emitted, so a wall reads as one continuous glass sheet
  (the same effect as GregTech's tempered glass face culling and CTM). Each glass face is cropped
  1 px inside every edge whose outer beam is present (the edge's adjacent side is open air), so
  translucent glass never covers a beam face in the same plane and the black border stays visible
  regardless of quad draw order; where the adjacent side connects to glass the face reaches the
  block boundary. Cropped faces use model-space UVs so the wire grid stays aligned across blocks.
- **Outer frame beams:** a 1 px beam is returned on an edge when neither adjacent side has a glass
  neighbour (convex crease). These are the 12 full-length beams: four vertical posts and eight
  top/bottom rails. Beams span the full block edge (0..16) so connected runs meet without gaps at
  seams; overlapping 1x1x1 corners use opaque frame texture and `ambientocclusion: false`.
- **Inner vertical corner posts:** on the four vertical edges only (both adjacent sides are
  horizontal), a 1 px full-height post is returned when both sides have glass neighbours and the
  diagonal cell is air (concave corner). It sits in that open diagonal cell (outside both faces)
  so it is visible at the corner and meets neighbouring outer rails; only the block diagonally
  opposite the open cell qualifies, so the corner gets one post.
- **Horizontal concave creases:** no inner beam is emitted on edges involving up/down. This keeps
  stepped/offset corners from sprouting short horizontal stubs above or below the outer rails.
- **Solid interiors:** if the diagonal cell is occupied (glass or another block), no inner post is
  emitted; thick glass clusters stay seamless inside.

Valid configurations handled by the same rule:

| Configuration | Result |
|---|---|
| Isolated block | 6 glass faces + 12 outer beams (1 px black border on every side) |
| Flat 3x3 wall | only exposed front/back glass faces; outer beams only on the wall perimeter; no seams |
| L-shaped wall corner | outer post on the outside corner; one inner vertical post in the open diagonal cell at the inside corner; rails continue along both legs |
| Glass enclosure corner | vertical inner posts appear where two horizontal glass sides meet an open diagonal room cell; horizontal concave creases stay unframed so stepped/offset corners show no stubs |
| 2x2x2 solid glass | only outer glass faces and outer perimeter beams; no internal faces or beams |

The dynamic model is needed because the inner-corner rule depends on 12 diagonal cells in addition
to the six face neighbours; listing all of those as blockstate properties would create 2^18
states, while the unlisted extended-state mask keeps the blockstate container at one state and
metadata at 0.

## Reinforced Glass Slab (fence/wall panel)

`BlockReinforcedGlassSlab` (`ntmdoors:reinforced_glass_slab`, displayed as "Reinforced Glass
Slab") is a full-height 16x16 panel, 8 px thick, centered in the block footprint:

- Listed property `facing` (four horizontal directions, stored in metadata 0-3): the panel normal
  / thickness axis. `getStateForPlacement` uses the placer's horizontal facing opposite, so the
  broad face points toward the player when placed. `FACING north/south` puts the thickness along Z
  (bounds z 0.25..0.75); `FACING east/west` puts it along X (bounds x 0.25..0.75). Collision and
  selection bounds match the 8 px panel.
- One unlisted `CONNECTIONS` integer property in an `ExtendedBlockState` carries 16 bits:
  - `HAS_NORTH/EAST/SOUTH/WEST`: any adjacent slab horizontally (fence-like connection,
    regardless of the neighbour's facing);
  - `COPLANAR_NORTH/EAST/SOUTH/WEST/DOWN/UP`: adjacent slab with the **same thickness axis**
    (same facing plane);
  - `DIAGONAL_NEG_UP/POS_UP/NEG_DOWN/POS_DOWN`: any slab (whatever its facing) in the four
    plane-diagonal cells around the slab's in-plane corners; an occupied diagonal closes the
    concave filler corner and its glass notch. Counting perpendicular slabs matters at stacked
    corners where the corner slab is rotated relative to the layer below;
  - `VERTICAL_DOWN/UP`: any slab directly below/above regardless of thickness axis. These mark a
    vertical seam so horizontal rails, trimmed-corner caps and arm rails are hidden there and the
    glass extends to the seam; `COPLANAR_DOWN/UP` still carry true same-axis vertical connections.
- Full Reinforced Glass blocks never connect to slabs. True vertical connection bits are set only
  for same-axis slabs, while any slab directly above/below hides the horizontal border between
  layers so stacked corners and junctions (even with a rotated corner slab) show no seam border
  band. Horizontal neighbours connect in all four directions like fences.
- `ReinforcedGlassSlabModel` (dynamic `IBakedModel`, installed on `ModelBakeEvent`) draws:
  - two broad glass faces at thickness planes 4.01 / 11.99, cropped to the opening inside the
    frame border with the tiling wire-grid texture: 1 px inside exposed end posts and top/bottom
    rails, 4 px inside a trimmed corner, and reaching the block boundary where a slab neighbour
    hides that border. The glass also leaves any concave-corner notch square open for the filler
    caps, so translucent glass never overlaps a frame border, cap or reveal face in the same
    plane (critical because both frame and glass render in the translucent layer without depth
    writes, where draw order can otherwise hide borders behind glass);
  - main top/bottom rails (hidden when any slab sits directly up/down, whatever its facing);
  - main in-plane end posts (hidden for any slab neighbour on that in-plane end; at a 90 degree
    L corner where a perpendicular thickness-axis arm exists and the in-plane side has no slab,
    the panel, glass and rails are trimmed back to the arm's outer face. The trimmed corner face
    is glass-only: a glass end face aligned with the arm's broad glass face plus top/bottom rail
    end caps, with no end post, so no black post rim appears on the player's side of the formed
    corner. The rail caps and the glass end-face top/bottom bands only exist at an exposed stack
    top/bottom; when any slab sits directly up/down the cap is hidden and the glass extends to
    the block boundary, so stacked corners and junctions (including a corner slab rotated 90
    degrees relative to the layer below) form one continuous glass corner with borders only at
    the top and bottom of the stack);
  - for each thickness-axis neighbour (`HAS_NORTH/SOUTH` for a Z-thickness panel,
    `HAS_WEST/EAST` for an X-thickness panel), an 8 px glass arm from that cell boundary to the
    main panel's frame plane, with its own top/bottom rails (hidden when any slab sits directly
    up/down; the arm glass likewise extends to the stacking seam). Arm glass and rails end at the
    frame planes 4 / 12 so they never overlap the panel's end-post faces. Arms meet the
    neighbour's arm, coplanar panel edge or panel face, giving
    fence-like turns and T/cross junctions;
  - when a perpendicular arm attaches on a thickness-axis side, the main broad glass face on that
    side is cut over the arm's cross-section (remaining west/east or north/south segments are
    drawn) so the two glass panes meet at 90 degrees without an internal glass face overlapping
    the arm grid;
  - all face UVs are cropped from the face's model-space bounds using FaceBakery's per-side axis
    orientation, so trimmed panels, arms and corner reveals keep the 64x64 wire grid aligned
    across piece and block boundaries;
  - four concave-corner filler pairs: at each concave corner of a coplanar slab grid (both
    adjacent coplanar neighbours present, plane diagonal cell containing no slab of any facing),
    thin 1 px x 1 px frame caps are added on both broad faces (emitting only their outer and
    inner broad-face quads; the cap edges are hidden by the neighbouring blocks or covered by the
    reveal faces), plus two full-depth (8 px) reveal faces looking into the glass opening (for
    example EAST + DOWN for a northwest corner of a Z-thickness panel). The caps close the frame
    border on both broad sides and the reveal faces continue the adjoining rail/post inner faces
    around the corner without a full solid filler box. The broad glass faces leave the 1 px
    corner notch square open so the caps are never drawn over; this works the same on stacked
    layers (a stacked concave corner keeps the notch and reveal faces continuous across the seam).
    When the diagonal cell holds a perpendicular slab (as at a stacked corner/junction whose
    corner slab is rotated between layers), the diagonal bit is still set so no filler cap or
    glass notch appears in the seam.
  - Frame boxes keep their faces toward the glass opening (inner rail, post and arm faces) and
    corner fillers keep their two reveal faces, so the 8 px frame depth and back stay visible
    through the translucent panel and around concave corners; only faces hidden at block
    boundaries between connected pieces are omitted.
- Straight runs hide internal vertical posts; stacked slabs hide internal horizontal rails and
  trimmed-corner rail caps at the stacking seam regardless of the upper/lower slab's facing;
  perpendicular turns connect through one slab's arm meeting the other slab's panel with both end
  posts hidden at the joint, and open L corners trim to a clean 90 degree corner; coplanar
  L-shaped regions get capped and revealed corners, while rotated corner slabs at a stacked
  corner/junction leave the seam borderless and their diagonal cells suppress stray filler caps.
  Full Reinforced Glass blocks are unaffected.

## Block and render setup

- `BlockBulletproofGlass` and `BlockReinforcedGlassSlab` (`src/main/java/com/ntmdoors/block/`):
  `Material.GLASS`, `SoundType.GLASS`, hardness `5.0`, base explosion resistance `30.0` (stored
  90, Forge reports 18.0; a center TNT blast in the dedicated-server check leaves both blocks
  intact). These are provisional defaults; the planned UHPC-style config section has not been
  added yet.
- Slab facing/connection registration: `PropertyDirection FACING` from `Facings.horizontalProperty`
  with metadata 0-3; block and item are appended immediately after Reinforced Glass in
  `ModContent` and in the creative tab so every earlier numeric ID keeps its position.
- Transparency and light: `isOpaqueCube = false`, `isFullCube = false`, `getLightOpacity = 0`
  (sky light passes straight through a glass roof), and `useNeighborBrightness = true` like
  vanilla glass and GregTech's tempered glass, so glass faces sample the brightest neighbour
  instead of rendering darker than the surrounding air.
- Render layers and held item: `getRenderLayer()` reports `CUTOUT` and `canRenderInLayer` admits
  only `TRANSLUCENT`, matching GregTech's tempered glass. World rendering uses the translucent
  layer (the RGBA texture blends and the block does not cull neighbours). Vanilla's
  `ItemRenderer.renderItemSide` disables depth writes when a block's nominal layer is `TRANSLUCENT`;
  reporting `CUTOUT` keeps depth writes on for the held item. The full item model also lists the
  glass cube before the 12 frame beams, so opaque beam quads draw over the glass if depth writes
  are ever off. `RenderEmancipationField` checks `canRenderInLayer(..., TRANSLUCENT)` so this block
  still occludes the field like vanilla glass.
- Inset-face culling: both blocks override `shouldSideBeRendered(...)` to return true.
  Celeritas/Sodium-style chunk builders call `IBlockState.shouldSideBeRendered` once per face
  direction and skip that direction's whole quad list when it returns false. The inner rail, post
  and beam faces look into the glass opening, but their quad direction can point at an opaque floor
  or wall block (for example a slab's top rail inner DOWN face above an opaque wall base), so
  returning true keeps every face direction rendered.
- Registration: `ModContent.BULLETPROOF_GLASS` is registered after the newest door/security
  forms so every earlier block and item numeric ID keeps its position; the item is appended at
  the bottom of the creative tab after the safety signs. `ClientModels`' generic inventory
  fallback points the item at its `inventory` variant model and installs the dynamic block model
  on `ModelBakeEvent`.

## Reference note

The implementation follows the same rendering ideas as GregTech Community Edition's tempered
glass: a glass block whose faces toward same-glass neighbours are culled, a connected
border/frame that only appears on the outside, `useNeighborBrightness`, and the nominal `CUTOUT` /
translucent `canRenderInLayer` layer pair. An agent also checked Black Mesa's game textures:
`materials/glass/unbreakable.vtf` (`unbreakable_wgh_a.vmt`, the security office window in
`bm_c1a3a`) is dark blue-gray glass with a curved diagonal diamond wire mesh; Black Mesa has no
straight square-grid texture. Those were visual references only. This block's square 8x8 grid,
textures and geometry are original NTM Doors work, and no GregTech or Black Mesa files are
included here or in the mod jar.

## Verification

- JDK 8 `.\gradlew.bat build -PnoVersionBump` succeeds with version `1.0.103`.
- Dedicated-server checks pass: Reinforced Glass and Reinforced Glass Slab registered with items,
  translucent/full-cube flags, light opacity 0, neighbour brightness enabled, glass sound, hardness
  5.0, placement in world, survival of a power-4 TNT explosion at the block position, extended-state
  connection masks (Reinforced Glass east/west face bits and L-corner empty/filled diagonal bits),
  and slab facing metadata 0-3 round-trips, 8 px panel bounds, coplanar east/west and up/down slab
  connections, fence-style perpendicular horizontal HAS/COPLANAR mask bits, rejection of
  normal-glass horizontal neighbours and non-coplanar vertical connections, VERTICAL_UP/DOWN
  seam bits for a perpendicular slab above/below (and not for full Reinforced Glass), and
  concave-corner diagonal bits (empty NE diagonal opens the corner filler, filled coplanar or
  perpendicular diagonal slab suppresses it).
- Model smoke checks pass for both dynamic baked models: Reinforced Glass quad counts for
  isolated / L-corner vertical inner post / horizontal concave pair with no inner beam / filled
  diagonal / solid interior and outer beam bounds, glass faces cropped 1 px inside active outer
  beams with no glass-over-beam overlap, and cropped opening areas; Reinforced Glass Slab quad
  counts for isolated, coplanar straight run, vertical stack, perpendicular neighbour hiding its
  joint post, thickness-axis fence arm, trimmed 90 degree L corner (panel trim, glass-only corner
  end face, frame rail caps, cut broad glass face and arm), concave coplanar corner caps plus
  reveal faces, filled diagonal removal, two-high stacked L corner layers (corner caps only on the
  exposed top/bottom, glass reaching the stacking seam, trimmed corner openings), two-high wall
  layers, stacked concave corner and stacked arm, rotated-corner stacked junction layers from the
  saved test build (any vertical slab hides seam rails/caps, glass reaches the seam, no filler
  caps in the seam band, and a diagonal occupied by a perpendicular slab still closes the concave
  filler), plus per-mask checks that no glass quad overlaps
  a frame face in front of or coplanar with it, no glass quads overlap each other, concave corner
  notches stay free of glass, and each glass opening's area matches the frame opening.
- Sky-light check passes: level 15 under open sky and under a glass roof, level 0 under a stone
  roof.
- Client-side in-game visual checks remain with the player (dynamic models, inventory/hand icons,
  placement facing, and connected slab walls).
