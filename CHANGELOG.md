NTM DOORS: 1.0.101 Pre Release (Official CurseForge release)
Minecraft 1.12.2 / Forge 14.23.5.2847

> **CurseForge versioning note:** The official CurseForge release for this launch is
> **1.0.101 Pre Release** (`ntmdoors-1.0.101.jar`). Higher version numbers in this file and other
> project material — including the `1.0.102` through `1.0.111` development entries below,
> development jars, build history and source-art notes — are from internal development testing and
> iterations. They are not official CurseForge jars; all of their changes are included in the
> official 1.0.101 build. See `CURSEFORGE-CHANGELOG-1.0.101.md` for the official release note and
> jar SHA-256.

1.0.101 Pre Release (Official CurseForge release)
This is the official CurseForge launch build. It rolls up all work from the earlier development
iterations (1.0.84 through 1.0.111):
- Renamed the creative tab to `Closedsecurity` (previously `NTM Doors`); the tab id `ntmdoors` is
  unchanged.
- All configs consolidated into `config/NTM Doors/ntmdoors.cfg` under four top-level sections
  named after the old files: `ntmdoors`, `ntmdoors-recipes`, `ntmdoors-void` and
  `ntmdoors-energy`. Legacy root-level `config/ntmdoors*.cfg` files migrate automatically on first
  launch with their values preserved.
- Added the `ntmdoors-uhpc` config section for developer tuning of Ultra High Performance Concrete
  and UHPC Panels: hardness, explosion/breach resistance, harvest level, mining duration and panel
  hardness/resistance.
- Added the `ntmdoors-signs` config section with `render.RenderDistance` (default 48 blocks, 0 =
  unlimited): placed safety signs beyond the configured client distance are skipped by Forge's TESR
  dispatcher before any sign draw work, while their block, stored lines and text scale stay intact.
- Optional Energy system: Energy Gate (GTCEu EU and FE/RF input, 4 FE/RF = 1 EU, higher-voltage
  packet acceptance, no cable/pipe extraction), Energy Relay Key wireless linking, Energy Monocle
  blue link overlay, powered Emancipation Grills, powered Compact Cognitive Dampeners, powered
  Armor Cages and Wall Mounts with Security Shroud and third-party armor charging, per-piece
  Security Shroud buffers, numeric tooltips, optional The One Probe readouts,
  and live-reloaded `ntmdoors-energy` section (disabled by default).
- Project Stasis, Void Doors, `/stasis` commands and the `ntmdoors-void` config section.
- Shroud Tech Artificial Gateway.
- Black Mesa Approved Armor Cage, Wall Mount and decorative Armor Cage Ramp.
- Barred Gate, Barred Fence set, Chain Link Fence Gate, 3x1 Chain Link Fence Gate and the
  27-piece Chain Link Fence set including junctions.
- Vent door (`ntmdoors:vent`): a 1x1x1 grey metal vent hatch placeable on walls, floors and
  ceilings, with a flat-grey seven-louver grille that swings 90 degrees outward without leaving its
  cell, a dark matte housing frame, the appended `door_vent` Water Door pre-move lever cue on open
  and close (no motor), normal/locked/security forms and the tooltip `Pretty sus`.
- Deco Vent (`ntmdoors:vent_deco`): a separate static, hinge-free single-block Vent variant without
  hinge knuckles or barrels, with wall/floor/ceiling placement, matching collision, no moving parts
  or sounds, appended after every existing block/item and placed at the bottom of the creative tab.
- QE Sliding Door (3x3) (`ntmdoors:qe_sliding_door_3x3`): the 2x2 QE sliding door scaled 1.5x to a
  3x3 footprint with matching collision and 1.425-block slide travel, same wall depth and sounds,
  and default plus white screwdriver skins; normal/locked/security forms appended after the Deco
  Vent.
- Porthole Window Doors (`ntmdoors:porthole_window_door`, `porthole_window_door_double`,
  `porthole_window_door_double_3x3`): new 1x2 single, 2x2 double and 3x3 double doors built on the
  office-door frame, collision, 30-tick swing animations and `door_latch` opening/closing sounds.
  Each dark grey leaf has a circular steel-ring porthole with six hex bolts per ring and dark glass
  over a black backing disc, a light grey steel kick plate near the base and two simple outer-edge
  hinges, with no handle. The leaf geometry and shared 64x128 atlas are generated procedurally in
  `source-art/porthole-doors/` (with the Blockbench review model); the Frame groups are reused from
  the matching office-door models. Normal, locked and security forms are appended after the Safety
  Signs so every earlier block and item ID keeps its position; no crafting recipe.
- Hangar Door (`ntmdoors:hangar_door`): a 27-wide by 14-tall telescoping hangar door with a grey
  steel portal frame (1-block border around a 25x12 opening), raised darker top and side trim (no
  bottom trim), and fixed overhead and floor tracks on three depth layers. Six light warm-grey
  ribbed leaves (three per side, each with a 2x2 grid, matching inner frames, top hangers, rollers
  and axles) ride the tracks. The outer pair stays fixed at the ends, the middle pair slides one
  leaf width outward behind it, and the centre pair slides two leaf widths outward behind the
  middle pair. Opening moves the centre pair first (0-0.5) and the middle pair second (0.5-1) over
  120 ticks; closing reverses the same timeline. Every parked leaf stays inside the frame on its
  own depth layer. Collision and selection keep the frame and outer leaves static while four boxes
  follow the moving leaves. The 27-group OBJ and seven per-group textures (16x16 frame, trim, leaf
  frame, track, roller and axle tiles plus a 64x64 ribbed leaf sheet) are generated procedurally
  by `source-art/hangar-door/build_hangar_door.ps1`. Normal, locked and security forms are
  appended after the Porthole Window Doors so every earlier block and item ID keeps its position.
  It reuses the shared HBM-derived garage movement loop and stop cues as placeholders; dedicated
  hangar control logic, custom audio and a crafting recipe are not added yet.
- Roller Curtin (`ntmdoors:roller_curtin`): a 3x3 tile door (0x85949E grey-blue painted metal)
  with a slim top header and inset front trim, two-sided slats with rolled top lips over a dark
  gap core, a bent bottom rail with a centred pull handle and 1 px side guide channels with dark
  inner seals. The door extends by one block across (4x3, 5x3 ...) and above (3x4, 4x4 ...) up to
  12x12: using another Roller Curtin item on the outer half-block band of the left, right or top
  edge grows the door by one column or row. The frame (header, fascia, guides, rail) extends
  modularly, the handle re-centres on the whole door (on the middle block for odd widths, across
  the block seam for even widths) and the slats rescale to a uniform pitch filling the new height
  (14 slats at 3 high, 19 at 4, 24 at 5, 30 at 6 ...). The curtain rolls up into the header
  over 70 ticks, clipped at the header underside. The travel is the curtain opening height, so the bottom
  rail with the pull handle comes to rest directly under the header at the top of the frame
  instead of vanishing; header and guides stay in place and collision and selection follow the
  rising curtain. The model is generated per footprint at runtime (`RollerCurtinGeometry`) rather
  than read from an OBJ file; the saddle-noise textures are generated by
  `source-art/roller-curtin/build_roller_curtin.ps1`. The screwdriver cycles seven finishes:
  default grey-blue, red, yellow, blue, green, black and orange (painted slats, lips,
  frame/rail and fascia swap texture; the dark gasket and bare metal handle stay the same).
  Normal, locked and security forms are appended after the Hangar Door so every earlier block
  and item ID keeps its position.
  It reuses the shared HBM-derived garage movement loop and stop cues as placeholders; dedicated
  audio and a crafting recipe are not added yet.
- Security Door family (`ntmdoors:security_door`, `ntmdoors:security_door_double`,
  `ntmdoors:security_door_double_3x3`): sliding doors styled after the Black Mesa SECURITY door.
  Flat black steel casings with thin inner lips and dark reveal strips frame leaves whose 256x512
  SECURITY faces (keypad, flat bolts, flat bottom louver) are decoded Black Mesa game textures;
  there are no hinges and no modelled relief. The 1x2 single leaf slides 0.83 blocks to the
  viewer's right (local -X) over 30 ticks and is clipped at the inner right casing edge; its
  footprint is only the 1x2 doorway, so blocks can be placed directly on the right (the pocket is
  visual clipping, not a dummy cell). The 2x2 double has two mirrored leaves that meet at the
  centre and slide apart 0.915 blocks each into the outer casings, with 1.3725-block travel and
  matching scaled collision for the 3x3 double; neither double uses pocket cells. Only the
  viewer's left leaf carries a keypad, on its outer left edge from the front and outer right edge
  from behind, so each face has one keypad; the right leaf uses plain no-keypad face copies. The
  double face copies paint out the bolts along the inner edges where the two leaves meet and keep
  the SECURITY wordmark readable on the mirrored copies. The keypad leaf swaps from the red-LED
  closed face to the green-LED open face once the door starts opening (`openPartTextures`); the
  plain right-leaf faces do not change. The three OBJs (12 groups / 60 quads single, 15 groups /
  66 quads per double), four 16x16 noise tiles and six seam-cleaned double/mirror/plain face
  derivations are generated by `source-art/security-door/build_security_door.ps1`; the single and
  double doors are shifted 0.288 blocks toward the player (0.182 for the 3x3) so the front of the
  casing and its collision/selection boxes sit on the side of the block nearest the player like a
  vanilla door; normal,
  locked and security forms are appended after Roller Curtin (single, double, 3x3 order) so every earlier
  block and item ID keeps its position. The decoded Black Mesa door-face textures and their
  double/mirror/plain derivations are third-party assets (see `NOTICE`); shared sliding-door cues
  are placeholders and a crafting recipe is not added yet.
- Facility Door family (`ntmdoors:facility_door`, `ntmdoors:facility_door_double`,
  `ntmdoors:facility_door_double_3x3`): painted single-leaf swing doors in a brushed stainless
  casing with a stepped inner lip and dark rubber gasket lining the leaf gap. The painted leaf
  keeps its default warm off-white finish; the Screwdriver (sneak + right click) cycles it through
  seven alternate Roller Curtin finishes — grey-blue (`0x85949E`), red, yellow, blue, green,
  black and orange — using the same saddle-noise texture as the Roller Curtin body. The stainless
  casing, kick plates, trim, gasket and glass stay the same on every finish. Each leaf also
  carries a smooth-noise stainless kick plate with folded top lip on both faces and a narrow
  vertical clear glass vision panel with satin steel trim and rubber gasket beside the latch
  edge; there are no handles or screws, and all material textures are 16x16 tiles packed in eight
  shared 64x32 atlases (the default plus seven alternates that recolour only the painted leaf
  tile). The 1x2 single, 2x2 double and 3x3 double use the standard office-door swing helpers
  for footprint, collision, 30-tick timing, hinge pivots and latch sounds; the double leaves are
  mirrored with their vision panels near the centre meeting edge and a dark rubber meeting seal
  along the seam, and the 3x3 is the 2x2 layout scaled 1.5x. The models are built from visible
  outward faces only (2 groups / 106 faces / 212 triangles single, 3 groups / 193 faces / 386
  triangles per double) and generated with the atlases by
  `source-art/facility-door/build_facility_door.ps1`; the clear glass tile keeps opaque pale side
  columns only, and the model adds thin top and bottom rim strips (one-sixteenth of the pane width
  tall, sampled from the side column) so all four rims have the same world thickness, the runtime
  door renderer shows the room through the pane and both mirrored leaves read the same. Normal,
  locked and security forms are appended after the Security Door family so earlier block and item
  IDs keep their positions; no crafting recipe yet.
- Office Doors 1-3, Porthole Window Doors and Facility Doors now swing away from the player's side
  on hand opens (including the Creative Keycard): a front-side player opens toward the back and a
  back-side player opens toward the front. Redstone, keypad, scanner, Security terminal and system
  opens keep the default front swing. Reversed leaves pivot inside the doorway cells; the 3x3
  versions reserve one extra back clearance cell in their footprint, and legacy 3x3 doors fill
  missing back clearance cells with dummies on load when those cells are air (single and 2x2
  footprints are unchanged). Door NBT adds optional `reverseSwing` and `queuedReverseSwing`
  booleans that default to false for old saves; the full reversed collision, selection, render and
  placement-guard paths follow the active swing.
- Reinforced Glass (legacy registry and asset name `bulletproof_glass`; displayed as
  "Reinforced Glass"): a basic 1x1x1 decorative security-glass block
  with a 64x64 RGBA blue-green glass texture carrying a clean tint with fine per-pixel grain (no
  baked blotches or glare that repeat per block) and a uniform 8x8 grid of opaque 1 px metallic
  wire lines (`rgb(128, 158, 168)`) with no node squares, plus a 16x16 dark-grain 1 px black
  frame; grid line positions tile seamlessly across blocks. A dynamic baked model
  (`BulletproofGlassModel`) draws six thin glass faces and 12 full-length frame beams from the
  block's unlisted extended-state connection mask (six face neighbours plus 12 edge diagonals;
  metadata stays 0). Glass faces toward adjacent glass blocks are omitted, so connected glass is
  one continuous sheet and a 3x3 wall shows its border only around the outer perimeter. Each glass
  face is cropped 1 px inside the edges where outer beams are present so translucent glass never
  covers a frame face in the same plane. Beams sit
  on outer creases; concave vertical corners (two horizontal glass neighbours with an open
  diagonal cell) get one full-height inner post in that open diagonal cell, visible at the corner
  and meeting neighbouring outer rails, while horizontal concave creases stay unframed so
  stepped/offset corners do not sprout short stubs and solid glass interiors stay beam-free.
  Translucent rendering
  with neighbour-brightness
  sampling like vanilla glass; the nominal `CUTOUT` layer plus `canRenderInLayer` keeps depth writes
  on for the held item and draws the glass before the frame beams, so its border stays visible in
  hand. `shouldSideBeRendered` always returns true so neighbour-based face-list culling cannot drop
  the inset beam and post faces. No light blocking, drops itself; provisional hardness 5.0 and base
  blast resistance 30.0 (survives a center TNT blast; an UHPC-style config section is planned for
  later). Appended after the newest door forms and items so every earlier numeric ID stays put,
  sits at the bottom of the creative tab after the safety signs, and has no tile entity or
  crafting recipe yet. Black Mesa's `glass/unbreakable` security-window wire mesh was a visual
  reference only; no Black Mesa files are included.
- Reinforced Glass Slab (`ntmdoors:reinforced_glass_slab`): fence/wall variant of Reinforced
  Glass, a full-height 16x16 panel half a block thick (8 px) centered in the block footprint,
  with four-way horizontal facing in metadata (0-3, facing the player when placed) and
  collision/selection bounds matching the panel. `ReinforcedGlassSlabModel` draws two broad
  wire-grid glass faces and an 8 px-thick dark-grain frame; slab neighbours on the panel's
  in-plane ends hide internal end posts and any slab directly above/below hides internal
  top/bottom rails, so straight runs and vertically stacked slabs form one continuous wall.
  Horizontally,
  slabs connect like fences to adjacent slabs in all four directions regardless of the
  neighbour's facing: a slab on either thickness-axis side adds a full-height 8 px glass arm,
  perpendicular neighbours hide their end post at the joint, and at a 90 degree L corner the
  open end of the panel trims back to the arm's outer face; its trimmed corner face is glass-only
  (a full-height glass end face aligned with the arm's broad glass face plus top/bottom frame
  caps, no end post/rim), so the corner shows glass rather than black frame; the broad glass
  face is cut where a perpendicular arm attaches so
  the panes meet cleanly at 90 degrees, and face UVs come from model-space bounds so the wire
  grid stays aligned across trimmed panels, arms and joints. Broad glass faces are cropped to
  the opening inside the frame border (1 px at posts and rails, 4 px at a trimmed corner), leave
  concave-corner notches open for the filler caps, and the trimmed corner end face and arm faces
  stop at their rails and caps, so translucent glass never covers a border or cap in the same
  plane. A slab directly above or below, whatever its thickness axis, marks a vertical seam:
  top/bottom rails, trimmed-corner rail caps and arm rails are hidden there and the glass
  extends to that seam, so stacked corners and junctions — including one where the corner slab
  is rotated 90 degrees relative to the layer below — continue as one glass wall with borders
  only at the exposed top and bottom. A diagonal cell occupied by any slab, whatever its facing,
  closes the concave corner filler and its glass notch so rotated stacked corners sprout no
  seam caps. Concave corners in coplanar slab
  grids get thin 1 px frame caps on both
  broad faces plus two full-depth reveal faces toward the glass opening, so concave corners stay
  continuous and framed through the glass. Frame boxes
  and corner reveal faces keep their faces looking into the glass opening, so the 8 px frame depth
  and back remain visible through the panel and around corners; `shouldSideBeRendered` always
  returns true so renderers that cull a whole face direction against an opaque neighbour cannot
  drop the inner rail, post and corner faces. Full Reinforced Glass blocks
  never connect to slabs. Same translucent layer, neighbour-brightness sampling, provisional
  hardness 5.0 and
  resistance 30.0, no recipe; block and item appended immediately after Reinforced Glass so every
  earlier numeric ID keeps its position.
- Razor Wire (`ntmdoors:razor_wire`): a static, fence-top razor wire coil block built as a
  continuous four-turn octagonal dark wire helix with 96 bright silver two-sided razor clips and
  Y-shaped end supports. Adjacent same-facing blocks join into one continuous coil and hide the
  earlier block's outgoing end frame at the shared face. It rotates four ways horizontally with
  the player and has no collision box, so players can walk through it, while living entities
  inside are caught like cobweb (25% walking speed and damped jumping). Its selection outline
  matches vanilla cactus and touching it deals 2.5 hearts (5.0 damage) with the cactus damage
  source, with none of the cactus block's growth, placement-support or neighbour-break rules.
  Appended after the QE Sliding Door (3x3), placed at the bottom of the creative tab after the
  Deco Vent, and no crafting recipe; its model and two 16x16 textures are original procedural
  assets (Industrial Renewal was visual reference only; no Industrial Renewal files, geometry or
  textures are included).
- Safety Signs (`ntmdoors:safety_sign`): flat, ultra-thin wall-mounted personalized ISO/ANSI-style
  safety signs with no header icons and a live player-written body: seven header signs with a fixed
  signal word and four lines, seven headerless colour signs with six lines, plus the two-line Room
  Identification Plaque with a 150% default text scale. There is no separate
  3D frame, and a single printed face sits just 0.0005 block off the wall (effectively flush, with
  a renderer depth offset). CAUTION, MANDATORY and PROHIBITED use the printed-label layout:
  rounded corners, a colored outer rim, a dark keyline and header strip, and a bold smooth
  sans-serif word over a plain body. WARNING uses its dedicated high-visibility reference: a bright
  yellow rounded plate with a black keyline/header band, heavy yellow WARNING word and yellow body.
  DANGER uses its reference design: a white rounded card with a thin black outer outline, white
  rim, black inner frame/header and a white-outlined red oval carrying a heavy white DANGER word,
  with a light body and dark player text. NOTICE uses its reference design with the same framed-card
  border treatment as the other signs: a white rounded card with a thin black outer outline, white
  rim and black inner frame, a MANDATORY-blue (#215E8F) rectangular header band inset inside the
  card with a heavy white NOTICE word, and a near-white body with dark player text. EMERGENCY uses its new red
  reference: a red plate with a thin black outer outline, white rim, diagonal red/white
  caution-stripe border, heavy white EMERGENCY header word (Open Sans ExtraBold) and white player
  text underneath. One block id carries all fifteen templates, also listed as named item subtypes: WARNING, CAUTION,
  DANGER, NOTICE, MANDATORY, EMERGENCY and PROHIBITED, each with its own ISO 3864-2/3864-4 and
  ANSI Z535 colour scheme and readable text colour, followed by the headerless colour signs BLUE,
  YELLOW, ORANGE, GREEN, BLACK, RED and WHITE (item metadata 7-13) and the Room Identification
  Plaque (item metadata 14): a small two-line slim plaque with a white rounded frame, #0A0A0A black
  interior and #FFFFFF text, its 260x112 plate centered in the transparent face, defaulting to
  150% text. The plaque also has seven headerless-palette colour skins — BLACK (default), BLUE,
  YELLOW, ORANGE, GREEN, RED and WHITE — cycled with sneak + right click of the Screwdriver,
  stored as `skin` in tile entity NBT, synced to clients and shown in the editor preview; broken or
  pick-blocked signs drop the plain default item with no NBT skin. Headerless signs have no
  header band, icon or word: they reuse the same rounded outer rim and keyline frame, with a white
  border and matching #FFFFFF body text on BLUE (#215E8F fill), GREEN (#31865C), BLACK (#0A0A0A)
  and RED (#9B2423), and a black border with dark text on YELLOW (#FFE600, #161616 text), ORANGE
  (#F3AD1E, #1B1B1B) and WHITE (#FFFFFF fill, #161616 text), with the whole 184 px inner plate
  reserved for six body lines. Right-click opens a simple
  vanilla-style editor for any player with no ownership or locking: flat live preview on the left,
  two plain text fields on the right for the room plaque, four for header signs or six for
  headerless signs, Clear/Shift/Size buttons and Cancel/Done at the bottom. Header signs take four
  lines, headerless signs six and the room plaque two, each up to 16 printable ASCII characters
  (blank allowed); formatting codes, control characters and non-ASCII glyphs are stripped. The
  existing packets 56/57 carry six line slots so the server truncates to the template's two, four
  or six lines. Body text uses a packaged Open Sans Bold glyph
  atlas with the same metrics in the world renderer and editor preview, so it is smooth and bold
  instead of Minecraft's pixel font, and a stronger text polygon offset keeps it visible in front
  of the face at long range. World text is drawn with explicit per-vertex colours and per-vertex
  normals matching the printed face (so shader packs light the glyphs like the face and its border
  instead of shading them as a back face) while raw lighting, colour-material, fog, blend and
  texture-environment state are reset/disabled, so light text renders at its exact colour (pure
  `#FFFFFF` on the white-bordered signs) instead of being shaded or dimmed grey. Placed signs
  render within the configurable `ntmdoors-signs.render.RenderDistance` (default 48 blocks, 0 =
  unlimited); farther signs are skipped before any TESR state or draw work and keep their stored
  text. Body text is sized to use the body panel better: em 23 logical pixels (was 20), 26 px
  line pitch (was 24), a 102 px four-line block (was 92) and the same 226 px maximum line width
  with horizontal condensing; four lines leave 5 px top/bottom clearance on WARNING and DANGER,
  8 px on NOTICE and EMERGENCY and 11 px on CAUTION, MANDATORY and PROHIBITED. Each sign also
  saves an optional text scale (`textScale` NBT, default 100 for old worlds/signs and 150 for the
  room plaque) chosen with the `Size` button from 100%, 115%, 130% or 150%, which shows the fitted
  percentage when the body panel clamps the target; the preview and world
  renderer centre the used lines as a group and auto-fit the scaled block inside the template body
  with at least 2 px clearance, so fewer-line signs can grow up to 150% while full signs stay
  safely capped: header signs cap near 106%/112%/118% at four lines, headerless plates cap near
  117% at six lines and 141% at five. Signs mount wall-style on horizontal faces of solid blocks
  or any static chain-link fence cell (all 1x2, wide, 2x2 and 3x3 chain-link sets, at any height;
  fence gates are excluded); fence-mounted plates slide flush onto the panel, arm or rim.
  Clicking the top face of a solid block (or a horizontal side that cannot host a wall/fence sign)
  places a standing sign on a small wooden post (1x1 model pixel) in the cell above, facing the
  player four ways; the post top reaches 10 model pixels (0.625) so it rises a little way up
  behind the plate, with selection over plate and post and collision on the thin plate plus wooden
  post. Seen from behind, every sign draws only a plain primary-colour back face (its body colour
  over a rounded silhouette mask) instead of mirrored face art, header words, header bands or
  player text. Mount style
  lives in metadata bits 2-3 (0 wall, 1 fence, 2 standing) so old signs keep wall/fence mounts.
  They rotate four ways horizontally, drop one blank sign of the same template with the text and
  scale destroyed when broken, and pop off blank when their wall, fence or floor support is lost.
  Appended after Razor Wire as block 752 and item 4662
  (tile entity and network messages 56/57 appended), placed at the bottom of the creative tab, and
  no crafting recipe. The flat face OBJ, fifteen 260x200 template face textures plus six
  room-plaque colour skin faces, the 16x16 oak wooden standing post texture, two 260x200 white-alpha
  back-face silhouette masks, body glyph
  atlas/metrics, fifteen 64x64 flat icons and preview are original procedural assets in
  `source-art/signage/`;
  header words, body glyphs and preview captions are rasterized from Open Sans Bold and ExtraBold
  for WARNING, DANGER, NOTICE and EMERGENCY (SIL OFL 1.1), with the fonts and license kept
  source-art-only in `source-art/signage/fonts/`.
- Hidden Door, Creative Relay Key, Extraction Relay Key, Keycard Reverse Engineering Station,
  Void and IDEA keycards, Wraith armor set and Compact Cognitive Dampener.
- The Creative Keycard tooltip now reads `Override EVERYTHING`.
- Keypad, keycard scanner and monitor desk ownership/security fixes, plus the fixes listed in the
  development entries below (including the Energy Gate FE StackOverflowError fix, third-party GT
  `ArmorMetaItem` armor charging, numeric-only armor tooltip and malformed-config reload safety).
See `CURSEFORGE-CHANGELOG-1.0.101.md` for the complete player-facing release note.
Official jar: `ntmdoors-1.0.101.jar` (25,262,317 bytes), SHA-256
`EB39ED35EAAAF717FE8BA7164663A0A65210E24B2087DEBF3969A055B9265C89`.
FIXES
- Fixed a `ConcurrentModificationException` server crash when reloading a chunk containing a
  Redstone Gate or Speaker next to an unloaded chunk. The gate now applies its saved-state refresh
  on the first server tick instead of reading neighbours in `onLoad`, and the speaker no longer
  reads neighbours in `onLoad` (its normal tick already recomputes input).
- Removed the worn Security Shroud armor HUD panel and the now-unused `energy.ShowArmorHud` config
  option; the standard durability bar, numeric tooltip energy line and The One Probe armor-cage
  readouts remain.
- Fixed Safety Signs switching to their plain back face when a player pressed against them from
  the front: the renderer now compares the camera against the actual printed face plane (including
  the fence mount inset) instead of the block cell centre, so wall and fence faces near the cell
  boundary keep showing the printed side unless the camera is truly behind the sign.
- Fixed Safety Sign body text disappearing beyond a few metres: live text now uses a `-2, -2`
  polygon offset against the face's `-1, -1`, so the face depth bias no longer overtakes the tiny
  text separation at range. Replaced Minecraft's pixel body font with a packaged Open Sans Bold
  glyph atlas (body lines now accept printable ASCII 32..126 only).
- Fixed custom-rendered blocks disappearing at distance due to Minecraft's tile-entity
  render-distance cap (Chain Link Fences, Barred Fences, Armor Cages, Wall Mounts, Armor Cage Ramps,
  monitor desks, the Keycard Reverse Engineering Station and the mod's other custom-rendered
  devices).
- Optimized the Armor Cage, Armor Cage (Wall Mount) and Armor Cage Ramp runtime models: 5,231
  hidden or coplanar triangles were removed (30,260 -> 25,029, 17.3% fewer) with no change to the
  rendered surface, bounds or glass panels.
- Ordinary concrete no longer has elevated blast resistance: plain, dyed, Builder's Choice, brick,
  pillar, rebar, asbestos, Aober Concrete, Moldy Debris, stairs and slabs now use vanilla concrete's
  explosion resistance, so TNT and normal explosions break them. Only the hard UHPC set is
  explosion-resistant; UHPC Panels remain soft (their default resistance is unchanged).
- WorldEdit copy/paste now preserves Barred Fences, Chain Link Fences (all sizes), Armor Cages,
  Armor Cage Wall Mounts and Armor Cage Ramps. Multi-cell structures defer their missing-part
  validation by one tick, so pasted cells are no longer destroyed when a neighbour update arrives
  before the rest of the piece is placed; dummy cells also repair their saved core link after a
  move. Genuinely stray cells are still removed one tick later, and breaking any cell still
  dismantles the whole piece.

1.0.111 Pre Release (development iteration - not an official CurseForge release)
FIXES
- Malformed or partial energy config rewrites are now rejected during live reload, preserving the
  previous valid values instead of falling back to defaults. The server/client log records the
  rejected reload and keeps running.

1.0.110 Pre Release (development iteration - not an official CurseForge release)
FIXES
- Armor Cages and Wall Mounts now charge third-party capability armor without requiring it to be a
  vanilla `ItemArmor`. This fixes GregTech CEu `ArmorMetaItem` pieces such as the electric helmet,
  which extend `MetaItem` instead. `energy.AcceptThirdPartyArmors` still controls the feature.

1.0.109 Pre Release (development iteration - not an official CurseForge release)
CHANGES
- Removed the text progress bar from the Security Shroud tooltip. The numeric
  `Energy: stored / capacity EU` line remains; worn armor still shows the HUD energy bars.

1.0.108 Pre Release (development iteration - not an official CurseForge release)
FEATURES
- The Energy Gate now accepts whole higher-voltage and multi-amp GregTech packets (MV/HV/EV and
  above) when its buffer has room. `gate.inputPerTick` remains the average input budget, with the
  excess carried as a short input debt so the configured rate is preserved.
- Added `energy.AcceptThirdPartyArmors` (default true). Armor Cages and Wall Mounts can now charge
  non-Shroud armor items that expose Forge Energy item storage (4 FE per EU) or GregTech CEu
  `IElectricItem` storage, alongside configured Security Shroud pieces on the stand or worn by
  chamber occupants. Set false to restore Shroud-only charging.
- Moved the Energy Relay Key next to the other relay keys in the creative tab.

1.0.107 Pre Release (development iteration - not an official CurseForge release)
FIXES
- Fixed the Energy Gate Forge Energy `getEnergyStored` readout recursing into itself and throwing
  a `StackOverflowError`. This caused The One Probe's default provider to show
  `Error: theoneprobe:default` on the gate and could break FE/RF readers.
- Made the Security Shroud energy readout clearly visible on the HUD and tooltip. Worn configured
  Shroud pieces now get a compact labelled bar with `stored/max EU` above the vanilla armor bar
  (`energy.ShowArmorHud`, default true), and item tooltips show the amount on its own line followed
  by a high-contrast `#`/`-` bar.
- Added optional The One Probe integration via IMC: looking at an Energy Gate, Emancipation Grill,
  Compact Cognitive Dampener, Armor Cage or Wall Mount shows its buffer amount/bar, and armor cages
  show a bar for each mounted Security Shroud piece. TOP's generic RF line is suppressed on the
  gate so it does not duplicate the EU bar; GregTech's own EU provider is used when present.

1.0.106 Pre Release (development iteration - not an official CurseForge release)
FEATURES
- Added the Energy Gate, Energy Relay Key, Energy Monocle logic and the optional energy system,
  defaulting to disabled in `config/ntmdoors-energy.cfg` with live config reload. The Energy Gate
  accepts GTCEu EU through an optional `IEnergyContainer` capability and Forge Energy (FE/RF) on
  any face at 4 FE/RF per EU, buffers energy, never outputs by cable/pipe and wirelessly transfers
  round-robin to linked devices. Links are same-dimension, range-limited (64 blocks by default),
  capped at 16 devices by default, and pause while unloaded/out of range without being dropped.
  Config covers the master switch, gate buffer/input/transfer, link range/limit, and master plus
  per-device buffers and usage; defaults are LV scale (32 EU/t).
- Added the Energy Relay Key item with a blue relay-key sprite. Sneak + right-click an Energy Gate
  to start or end a session, then sneak + right-click a Grill, Compact Cognitive Dampener, Armor
  Cage or Wall Mount to toggle its link. Gates cannot link to gates, any player may link/unlink,
  and the decorative Armor Cage Ramp is excluded.
- Energized the Emancipation Grill (usage while the field is active; field shuts off at zero),
  Compact Cognitive Dampener only (usage while a player is in its bound area; disabled at zero),
  Armor Cages and Wall Mounts (keep working at zero energy; charge stand-mounted or worn Security
  Shroud armor while their buffer has energy, open or closed, even when unlinked), and Security
  Shroud armor (per-piece buffers, helmet/leggings drain while active, chestplate only under Unity,
  boots only on a prevented lethal fall, Unity drains all pieces; abilities stop at zero). Wraith
  armor is unchanged. Armor keeps its durability bar and adds a tooltip energy bar while energy is
  enabled.
- The Energy Monocle now draws only Energy Gate-to-device links in blue, through walls, within
  four chunks of both endpoints; it does not show energy levels. The Redstone Monocle is unchanged.
FIXES
- Converted the previous Energy Gate placeholder block into a full block with tile entity, blue
  item tooltip and legacy-block tile creation; the previous Energy Monocle placeholder now has its
  held overlay and tooltip.
INTERNAL
- Appended the `energy_gate` tile entity after every existing tile entity and the Energy Relay Key
  item after every existing item. New gate/device/armor NBT keys default safely for old worlds; no
  network message IDs or existing registry IDs moved.
- Added `docs/energy.md` with the config table, conversion rules, link behavior and device/armor
  consumption rules.

1.0.105 Pre Release (development iteration - not an official CurseForge release)
FEATURES
- Added the Energy Gate (`ntmdoors:energy_gate`), a blue-named placeholder block using the
  Redstone Gate cube shape with its dark panels recoloured blue. It has no tooltip, tile entity,
  redstone or GUI logic yet. The block and item are appended after every existing registration.

1.0.104 Pre Release (development iteration - not an official CurseForge release)
FEATURES
- Added the Creative Relay Key (`ntmdoors:creative_relay_key`), a light-purple debug key using the
  standard relay key shape with the Creative Keycard's gold border and flat pink fill. Right-click
  a Keycard Scanner, Motion Sensor, Cognitive Dampener (including the compact plate) or
  Emancipation Grill to copy all of its assigned private keys and biometric IDs onto the key;
  the device keeps its own copies. The copied keys stay in the standard `PrivateKeys` NBT list and
  the IDs in `BiometricIds`. Sneak + right-click away from an interactive block opens the keycard
  viewer with every copied key and ID.
- Added the Energy Monocle (`ntmdoors:energy_monocle`), a blue-named placeholder item using the
  Redstone Monocle shape with its red shades recoloured blue. It has no tooltip or logic yet.

1.0.103 Pre Release (development iteration - not an official CurseForge release)
FIXES
- Trimmed one pixel from the bottom of the Breaker Relay Key and Emancipation Relay Key sprites
  and raised their bottom black border so they match the height of the other relay keys.

1.0.101 Pre Release (development snapshot - superseded by the official CurseForge release)
FIXES
- Keypads now record the placing player as their owner. Only the owner can open the Redstone Relay
  Key security-code screen, start or finish the keypad's wireless gate binding, or use the
  screwdriver to reset or rebind it; anyone can still type door codes on the pad. A keypad placed
  next to an already-bound door or armor cage inherits the original keypad's owner, and the door or
  cage stores that owner so a replacement keypad inherits it after the first pad is broken. Legacy
  ownerless keypads keep the old unrestricted behaviour.
- Keycard scanners now record the placing player as their owner. Only the owner can start, collect
  or confirm a scanner binding session with the screwdriver, and binding a security door or armor
  cage owned by another player is refused. A new scanner placed next to an already scanner-bound
  door or cage joins the setup and takes its original owner (the security door's or cage's owner,
  or the owner of another scanner bound to the door). Operator Keycard scanner screens and legacy
  ownerless scanners, doors and cages are unchanged.
- Monitor desks now record the placing player as their owner. Starting or confirming a Terminal
  Relay Key binding session on a password-protected desk now shows a password prompt to anyone
  other than the owner, and the session does not start without the correct password; the owner
  skips that prompt only for binding. The normal terminal password screen still applies to
  everyone, including the owner, and legacy ownerless or passwordless desks bind as before.
  Restoring terminal data never changes the desk owner.
- Removed the UTF-8 byte order marks from the Cognitive Dampener and Compact Cognitive Dampener
  blockstates and models, and the build now strips a leading BOM from packaged JSON, so strict
  model readers no longer log parse failures for those files.
INTERNAL
- Appended network messages 53-55 for the Terminal Relay Key binding password prompt and result;
  existing message IDs did not move. New owner NBT fields default safely, so existing worlds load
  with legacy ownerless devices.

1.0.99 Pre Release
FEATURES
- Added the Black Mesa Approved Armor Cage (`ntmdoors:black_mesa_approved_armor_cage`), a
  decorative 3x3x5 multiblock converted from the Blockbench armour cage source (214 elements,
  45 native cubes and 169 smooth meshes, 13 generated 16x16 noise textures) with the top tower
  trimmed so the model is exactly 5 blocks tall. It uses one CORE cell at the bottom centre and
  44 DUMMY cells placed by one item click, faces the placing player, rotates four ways
  horizontally, and breaking any cell dismantles the whole cage with one item drop. The cage is
  locked by default and plain right-clicks do nothing; its three front glass panels (a wide
  90-degree centre panel replacing the removed centre front stay between two outer panels) open and close
  only through a screwdriver-bound keypad code, a screwdriver-bound keycard scanner (a valid scan
  toggles the cage and it never auto-closes), or a Redstone Gate after its owner enables the cage's
  Redstone function with the Redstone Monocle (owner-only toggle and link; the gate holds it open
  while powered). Keypad and scanner bindings follow the door flows, share the 9-target limit and
  are mutually exclusive per cage until the keypad is reset; the placing player is recorded as
  owner for the Monocle toggle, gate link and Breaker Relay Key. Creative Keycards (including
  themed creative cards such as KYN's Keycard) override the cage lock on right-click and toggle
  the cage directly like they do for doors. A single recessed ceiling lamp
  centred directly above the stand adds soft interior block light level 9 (only that centre cell
  emits light) with a warm-tinted fullbright lens, and the baked dark wooden stand works like an
  armor stand while the cage is open: armor in hand mounts or swaps into its slot, an empty hand
  removes the mounted piece nearest the clicked height, non-armor items are ignored, mounted armor
  renders through the vanilla armor-stand armor layers, syncs to clients and drops on dismantle;
  closed cages refuse it. The three front glass panels move
  uniformly together, sliding down into the base on a slow, uniform 3 s ease-in-out move and
  rising back together on the next authorized toggle, clipped at the top of the base deck so the
  glass retracts into the base without ever showing below the cage or clipping through the base
  or ground. Each move plays one continuous 3 s cue derived from the existing Sliding Blast Door
  audio (`door_armor_cage_open` / `door_armor_cage_close`: slowed `door_sliding_opening` plus the
  matching `door_sliding_opened` or `door_sliding_shut` end cue) so the sound spans the whole
  animation instead of looping; the two new sound events are appended after every existing sound.
  Collision and selection follow the round silhouette with horizontal circular bands (base plinth
  and drum radius 1.25, rim band 1.28, platform 1.23, deck ring 1.17, glass chamber 1.10, upper
  tower 1.30) sliced per cell inside the 3x3 grid, leaving the footprint corners open instead of
  a full cube. When open, the chamber keeps the rear half plus thin front stay-rod posts solid so
  the entrance is walkable, and closing is refused while a living entity is inside. Translucent
  glass, fullbright ceiling lamps, the grey tooltip "Secure your armor in a glorified armor stand
  inspired by the BMRF", no GUI or recipe, and no direct redstone-power input at the cage yet. The
  block and item are appended after every existing registration, and the cage is listed next to
  the Emancipation Grills in the creative tab.
- Added the Armor Cage Ramp (`ntmdoors:armor_cage_ramp`), a separate decorative 1x2x2 multiblock
  (one CORE at the bottom-back cell and three DUMMY cells) placed by one item click, rotating four
  ways horizontally, with breaking any cell dismantling the whole ramp and dropping one item. Its
  run is aligned to the two-cell depth (foot at the front edge of the second cell) with its top
  docking lip overhanging about 0.33 blocks into the cell behind the core so it meets the cage
  platform rim when placed directly in front of the cage. Collision is a walkable staircase
  matching the sloped hazard deck, foot plate, raised foot lip and top lip; the two upper cells are
  open air. Registered immediately before the cage so the ramp-then-cage registration order keeps
  every existing block/item ID in place, the ramp is listed at the very bottom of the creative tab
  after the fences, and it has no recipe or other logic yet. Source, converter and server
  verification are in `source-art/armor-cage/`.
- Added the Black Mesa Approved Armor Cage (Wall Mount) (`ntmdoors:black_mesa_approved_armor_cage_wall_mount`),
  a separate wall-mounted semicircle variant of the approved armor cage occupying 3 wide x 5 high
  x 2 deep cells (30 cells: one CORE at the bottom-centre back row and 29 DUMMY cells). It reuses
  the full cage's `TileEntityArmorCage` / `TileEntityArmorCagePart`, access control, keypad and
  scanner bindings, owner-only Monocle toggle and Redstone Gate link, Creative Keycard override,
  Breaker Relay Key behavior, single interior lamp (block light level 9), functional armor stand,
  front glass animation with the same 3 s audio cues and the same tooltip. Its front geometry,
  stand, floor pad, front glass, lamp and core origin are unchanged so an existing Armor Cage Ramp
  docks identically; the rear is clipped and closed into a flat green steel back flush with the
  rear footprint face (z = +0.50), keeping the dark-green inner liner back wall, fixed left and
  right side glass panels joining the front panels to the flat back, and the rear interior
  fittings shifted forward, with no rear-facing lamps or ports. It can be placed anywhere
  like the full cage, with no backing-wall requirement. A new
  `armor_cage_wall_mount.obj` runtime model (generated by
  `source-art/armor-cage/build_armor_cage_wall_obj.ps1` from the raw and full runtime cage OBJs)
  is selected by the renderer for both the placed block and the item preview. The wall mount
  block and item are appended after every existing registration (ramp, full cage, wall mount)
  and listed directly after the full cage in the creative tab before the ramp (which stays last).
- Added Chain Link Fence T junctions and four-way junctions at all three fence heights:
  `ntmdoors:chain_link_fence_wide_t_junction` (1 by 2 Chain Link Fence T Junction),
  `ntmdoors:chain_link_fence_wide_four_way_junction` (1 by 2 Chain Link Fence Four Way Junction),
  `ntmdoors:chain_link_fence_t_junction` (Chain Link Fence T Junction),
  `ntmdoors:chain_link_fence_four_way_junction` (Chain Link Fence Four Way Junction),
  `ntmdoors:chain_link_fence_3x3_t_junction` (3 by 3 Chain Link Fence T Junction) and
  `ntmdoors:chain_link_fence_3x3_four_way_junction` (3 by 3 Chain Link Fence Four Way Junction).
  Each is a single-cell piece: the 1-tall pair match the 1 by 2 wide panels and corners, the 2-tall
  pair match the Chain Link Fence columns and corners, and the 3-tall pair use the three-cell
  stacked layout of the 3 by 3 corners and 3 by 1 columns. T junctions join the west, east and
  north face centres in their default NORTH facing (stem toward the facing) and four-way junctions
  join all four face centres. They use the existing round tubular dark silver frame, flat tension
  bars and woven diamond lattice with knuckle loops, rotate four ways horizontally with the
  placing player, and have thin arm collision/selection. They are registered after every older
  block and item so all saved numeric IDs keep their positions; no connectivity, redstone, door or
  crafting logic is added.
- Adjacent Chain Link Gates and 3 by 1 Chain Link Gates of the same facing and form (normal, locked
  or security) now link into one row and open and close together. Rows pair into mirrored double
  doors from one end: the first leaf of each pair mirrors its model and hinge to its outer edge and
  the second keeps the normal hinge, so each pair meets and swings inward from the middle; an odd
  leftover gate keeps its normal hinge. Hand clicks, redstone and system requests move the whole
  linked row, and each moving leaf keeps the shared `door_chain_link_gate` rattle cue.
- Added a 3 by 1 Chain Link Fence set: `ntmdoors:chain_link_fence_3x1` (3 by 1 Chain Link Fence),
  `ntmdoors:chain_link_fence_3x1_left_beam` (3 by 1 Chain Link Fence (Left Beam)) and
  `ntmdoors:chain_link_fence_3x1_right_beam` (3 by 1 Chain Link Fence (Right Beam)). These are
  static 1-block-wide, 3-block-tall, 1-block-deep chain-link fence panels matching the 3 by 1 gate,
  using the same round tubular dark silver frame, flat inner tension bars and woven diamond lattice
  with knuckle loops as the other fences; the beam forms add a round 1 px diagonal beam (Left Beam:
  top-left to bottom-right; Right Beam: bottom-left to top-right). Each item places the three
  stacked cells in one click, facing the placing player, with thin per-cell collision and selection.
  They reuse the 3-tall CORE/DUMMY column architecture and register after every existing block and
  item so all previously saved numeric IDs keep their positions; no connectivity, redstone, door or
  crafting logic is added.
- Added a shared short chain-link rattle cue for both Chain Link Fence Gates: sound event
  `door_chain_link_gate` (`sounds/doors/door_chain_link_gate.ogg`, 1.20 s mono 44.1 kHz Ogg
  Vorbis), registered after `door_barred_gate` so every existing sound ID keeps its position and
  played at the start of both opening and closing in place of the shared latch clicks. The cue is
  trimmed from `ol12chainlinkopen.wav` in the Portal 2 public sound library
  (`https://github.com/sourcesounds/portal2`, 0.00-1.20 s, 20 ms fade-in, 200 ms fade-out,
  +3.0 dB), a third-party Valve Corporation audio asset. Source and converter are in
  `source-art/chain-link-gate-audio/`.
- Added the 3 by 1 Chain Link Fence Gate (`ntmdoors:chain_link_fence_gate_3x1`), a swinging gate for
  the big fence sets: 3 blocks tall, 1 block wide and 1 block deep. It uses the Chain Link Fence
  Gate's round tubular dark silver frame, flat inner tension bars, fine woven diamond lattice with
  knuckle loops and left-side hinge barrels at three-block height, with two round middle crossbars
  at the one-third and two-thirds heights and three hinge barrels. The closed panel is centred in
  its cell; the whole leaf spins 90 degrees inward on its panel-plane hinge axis with the same
  30-tick timing as the 1x2 gate and the shared dedicated short chain-link rattle cue on open start
  and close end. Normal, locked and
  security forms are appended after every earlier block and item so all previously saved numeric
  IDs keep their positions; no crafting recipe is added.
- Added three panel forms, an inner corner and an outer corner as 3 by 3 Chain Link Fence pieces:
  `ntmdoors:chain_link_fence_3x3` (3 by 3 Chain Link Fence),
  `ntmdoors:chain_link_fence_3x3_left_beam` (3 by 3 Chain Link Fence (Left Beam)),
  `ntmdoors:chain_link_fence_3x3_right_beam` (3 by 3 Chain Link Fence (Right Beam)),
  `ntmdoors:chain_link_fence_3x3_inner_corner` (3 by 3 Chain Link Fence Inner Corner) and
  `ntmdoors:chain_link_fence_3x3_outer_corner` (3 by 3 Chain Link Fence Outer Corner). The panel
  forms are static chain-link panels three blocks across and three blocks tall with a 1-block-deep
  footprint, using the same round tubular dark silver frame, flat inner tension bars and woven
  diamond lattice with knuckle loops as Chain Link Fence; the left/right beam forms add a round
  1 px diagonal beam (Left Beam: top-left to bottom-right; Right Beam: bottom-left to top-right).
  The inner corner bends at the block centre and the outer corner wraps a block corner around a
  round corner post; both fit a single cell footprint and stand three blocks tall. Each item places
  the full nine-cell panel or three-cell corner column in one click, facing the placing player,
  with thin per-cell collision and selection. A new appended `chain_link_fence_part` tile entity
  links non-core cells to the core render anchor; blockstate only stores `facing` and `part`.
  All five blocks and items register after every existing block and item so all previously saved
  numeric IDs keep their positions; no connectivity, redstone, door or crafting logic is added.
- Added inner and outer corner versions of the 1 by 2 Chain Link Fence:
  `ntmdoors:chain_link_fence_wide_inner_corner` (1 by 2 Chain Link Fence Inner Corner) and
  `ntmdoors:chain_link_fence_wide_outer_corner` (1 by 2 Chain Link Fence Outer Corner). These are
  static single-cell, one-block-tall corner pieces matching the 1-block-tall wide panels: the inner
  corner bends at the block centre and the outer corner wraps a block corner around a round corner
  post. Each joins the 1 by 2 panels at the face centres, rotates four ways horizontally with the
  placing player, and has thin collision and selection boxes matching its arms. The blocks and
  items register after every existing block and item so all previously saved numeric IDs keep their
  positions; no connectivity, redstone, door or crafting logic is added.
- Added three 2x2 Chain Link Fence pieces: `ntmdoors:chain_link_fence_2x2` (2 by 2 Chain Link
  Fence), `ntmdoors:chain_link_fence_2x2_left_beam` (2 by 2 Chain Link Fence (Left Beam)) and
  `ntmdoors:chain_link_fence_2x2_right_beam` (2 by 2 Chain Link Fence (Right Beam)). These are
  static chain-link fence panels two blocks across and two blocks tall with a 1-block-deep
  footprint, using the same round tubular dark silver frame, flat inner tension bars and woven
  diamond lattice with knuckle loops as Chain Link Fence. The beam forms add a round 1 px diagonal
  beam across the face: Left Beam from top-left to bottom-right, Right Beam from bottom-left to
  top-right. Each item places all four cells in one click, facing four ways horizontally with the
  placing player, with thin per-cell collision and selection boxes matching the panel. The blocks
  and items register after every existing block and item so all previously saved numeric IDs keep
  their positions; no connectivity, redstone, door or crafting logic is added.
- Added three wide "1 by 2" Chain Link Fence pieces: `ntmdoors:chain_link_fence_wide`
  (1 by 2 Chain Link Fence), `ntmdoors:chain_link_fence_wide_left_beam` (1 by 2 Chain Link Fence
  (Left Beam)) and `ntmdoors:chain_link_fence_wide_right_beam` (1 by 2 Chain Link Fence (Right
  Beam)). These are static chain-link fence panels with a 1-block-deep, 2-blocks-across,
  1-block-tall footprint, using the same round tubular dark silver frame, flat inner tension bars
  and woven diamond lattice with knuckle loops as Chain Link Fence. The beam forms add a round 1 px
  diagonal beam across the face: Left Beam from top-left to bottom-right, Right Beam from
  bottom-left to top-right. Each item places both side-by-side cells in one click, facing four ways
  horizontally with the placing player, with thin per-cell collision and selection boxes matching
  the panel. The blocks and items register after every existing block and item so all previously
  saved numeric IDs keep their positions; no connectivity, redstone, door or crafting logic is
  added.
- Added two diagonal-beam versions of the Chain Link Fence: `ntmdoors:chain_link_fence_1_by_2_left_beam`
  (Chain Link Fence Left Beam) and `ntmdoors:chain_link_fence_1_by_2_right_beam`
  (Chain Link Fence Right Beam). Both are straight static 1x2 chain-link panels with a
  round 1 px diagonal beam across the face (Left Beam: top-left to bottom-right; Right Beam:
  bottom-left to top-right), sharing the same placement, four-way facing, thin collision and dark
  silver texture as Chain Link Fence. They register after the other chain-link fences so all
  existing numeric IDs keep their positions; no crafting recipes.
- Added the Chain Link Fence set: `ntmdoors:chain_link_fence` (Chain Link Fence),
  `ntmdoors:chain_link_fence_inner_corner` (Chain Link Fence Inner Corner) and
  `ntmdoors:chain_link_fence_outer_corner` (Chain Link Fence Outer Corner). These are static 1x2
  blocks using the Chain Link Fence Gate's round tubular dark silver frame, flat inner tension
  bars and woven diamond lattice with knuckle loops, with the middle crossbar and hinge barrels
  removed and the Barred Fence inner/outer corner layout added. Each places as one lower/upper
  column in a single click, rotates four ways horizontally with the placing player, has thin
  collision and selection boxes matching its arms, and reuses the gate's dark silver texture. The
  blocks and their items register after every existing block and item so all previously saved
  numeric IDs (including both fence sets and both gates) keep their positions; they sit after the
  barred fences at the bottom of the NTM Doors creative tab. No connectivity, redstone, door or
  crafting logic is added.
- Added the Chain Link Fence Gate (`ntmdoors:chain_link_fence_gate`), a 1x2x1 swinging door
  converted from its Blockbench source with a round tubular dark silver steel frame, round middle
  crossbar, flat inner tension bars, fine woven diamond chain-link lattice with knuckle loops, and
  two left-side hinge barrels. The whole leaf spins 90 degrees inward on its panel-plane hinge
  axis with the same 30-tick animation and centred placement as the Barred Gate, with the shared
  dedicated short chain-link rattle cue on open start and close end. Normal, locked and security
  forms register after the barred fence blocks so every earlier numeric block and item ID
  (including the fences) keeps its position. No crafting recipe yet.
- Added the Barred Fence set: `ntmdoors:barred_fence` (Barred Fence),
  `ntmdoors:barred_fence_inner_corner` (Barred Fence Inner Corner) and
  `ntmdoors:barred_fence_outer_corner` (Barred Fence Outer Corner). These are static 1x2 blocks
  converted from the Barred Gate's Blockbench style with the hinges and right-side plate removed,
  keeping a thin 1 px near-black frame and full 4x4 bar lattice. The straight panel spans its full
  width; the inner corner bends at the block centre; the outer corner wraps around a block corner.
  Each places as one lower/upper column in a single click, rotates four ways horizontally with the
  placing player, has thin collision and selection boxes matching its bars, and reuses the Barred
  Gate texture. The blocks and their items register after every existing block and item so all
  previously saved numeric IDs keep their positions, and the three pieces sit at the bottom of the
  NTM Doors creative tab. No connectivity, redstone or door logic is added, and no crafting
  recipes yet.
- Added the Barred Gate (`ntmdoors:barred_gate`), a 1x2x1 swinging barred door model converted from
  its Blockbench source. It has a thin near-black leaf with a 1 px perimeter frame, a 4x4 lattice of
  intersecting bars, a solid right-side plate with four bolts and a small recessed keyhole, and two
  left-side hinge barrels; the whole leaf swings 90 degrees inward around the left hinge axis with
  a dedicated `door_barred_gate` cue triggered at the start of both opening and closing (trimmed
  mono conversion of the supplied `steal-bar-door-close.mp3`). Its closed leaf is centred in the
  cell like the Barred Fence
  panels so gates and fences share one depth plane, and its hinge barrels and rotation axis sit in
  the leaf panel plane so the leaf spins on its axis without sliding ahead of the bars. Normal,
  locked and security forms are registered after the Hidden Door so every existing block and item
  numeric ID keeps its position. No crafting recipe yet.
- Added the Hidden Door (`ntmdoors:hidden_door`), a 1x2x1 hinged door model converted from its
  Blockbench source. It has a thin, 1-block-deep brown frame, dark-grey subtle-noise front faces
  and flush door leaf, and silver rear hinges; the leaf swings 90 degrees inward into the frame.
  Normal, locked and security forms are registered through the standard generic door system.
  Sneak + right-clicking the closed front face with a block item assigns that block's texture to
  the clicked top or bottom half of the front panel, persisted in the door's NBT and synced to
  clients; the item tooltip describes the interaction. The front panel halves use the world
  lightmap and block-style shading/AO sampled from the air cells in front of them, with standard
  item lighting disabled, so they match the lighting of adjacent blocks. Craft/upgrade recipes are
  not implemented yet.
- Added the Extraction Relay Key using the supplied 16x16 sprite. It is not listed by the
  Undefined Relay Key picker. Sneak right-clicking a Keycard Scanner, Motion Sensor, Cognitive
  Dampener or Emancipation Grill with assigned private keys removes the key for a 30-second
  countdown; the player must stay within 6 blocks, after which the key returns carrying the
  device's private-key NBT. Empty devices refuse, and leaving range or losing the device returns
  the key unchanged. Logging out, death and duplicate active jobs are handled safely.
- The Extraction Relay Key now plays the existing button click on start, the Keycard Programmer
  backup bell loop throughout the countdown, the success chime on completion and the cancel chime
  when interrupted.
- Added the Keycard Reverse Engineering Station: a placeable block using the Keycard Programmer
  model and collision box in black, without the two front buttons and with a black screen showing
  a green Closedsecurity public relations message. Its right-click console takes an Extraction
  Relay Key in the top slot; Upload copies its stored private keys into a persistent scrolling
  list, and selecting a key and pressing Bind writes it onto a blank plain Relay Key in the lower
  slot as `Engineered <name>` with the original serial. It carries the tooltip
  `The main counter security option for bypassing security`. No crafting recipe yet.
- Added the Shroud Tech Artificial Gateway as a 3x3x1 multiblock door. The central 1x2 doorway is
  open and the two injector assemblies lower when the door is right-clicked.
- Added the gateway's client-side activation sequence: the ring energy fills, the injector cores
  glow as they seat, and a top-down doorway field materializes. Opening audio follows the same
  timeline: beep, ring power-up, bass drop and thunder, portal open, then the looping open hum.
  Closing plays the portal close and power-down layers.
- The doorway field is now a model plane at the frame threshold, rendered as an opaque,
  depth-writing black surface with a pure white outline, so nothing behind it shows through. The
  temporary injector glow overlays were removed.
- Entering the fully open Shroud Gateway portal now sends the player to their Stasis plot with the
  same fade as the Void Doors. The last position outside the gateway is saved as the return point,
  so the white Void Exit Door brings the player back outside the open portal.
- Added the gateway item tooltip describing its Stasis security role and closing message.
- Stasis plot allocation now keeps at least 1000 blocks of empty void between plot edges. Existing
  plots stay where they are; the guard applies to new allocations.
- Added the Void Keycard and IDEA Keycard as themed RFID cards using the supplied 16x16 sprites.
- The white Void Exit Door is now unbreakable in survival, and each Stasis plot receives one near
  its arrival platform when the player enters.
- Thermite Charges can now be lit by right-clicking them with any item or an empty hand; flint and
  steel still takes durability when used.
- Thermite Charges are now restricted to closed doors. Office doors and blast shutters are
  supported when closed; open or moving doors refuse placement.
- Added the Wraith Helmet (`ntmdoors:wraith_helmet`), a creative-only helmet rendered from its
  own blocky OBJ model. It follows the Security Shroud material for configured durability and
  helmet protection (2500 durability and 3 armor points by default) and rare rarity, but has no
  Security Shroud tooltips, item-list enrollment, or unique behavior yet. It uses the supplied
  orange-and-dark 16x16 item icon and placeholder armor-layer textures built from the Blockbench
  model's near-black grey, vibrant orange and charcoal maps, and has no crafting recipe. The
  model was updated to the preview revision: the vertical grey frame sides are replaced by orange
  side columns joining the inner orange to the wrap ring, the top front bar is orange, and a stepped
  orange top crest runs back into the ring's rear bar. All four Wraith armor pieces use orange
  (gold) item names and tooltip titles matching their orange-and-dark sprites.
- Added the Wraith Chestplate (`ntmdoors:wraith_chestplate`) using the supplied 16x16 orange-and-dark
  sprite. It follows the Security Shroud material for configured durability and chestplate
  protection (2500 durability and 8 armor points by default) and rare rarity, with no Security
  Shroud tooltips, item-list enrollment, or unique behavior yet. Its worn model is its own blocky
  OBJ (body and both arm shells; 126 cubes, 756 faces) rendered with a 512x256 armor-layer atlas
  baked from the Blockbench source textures, replacing the earlier default vanilla placeholder
  layer. It has no crafting recipe.
- Added the Wraith Leggings (`ntmdoors:wraith_leggings`) using the supplied 16x16 orange-and-dark
  sprite. They follow the Security Shroud material for configured durability and leggings
  protection (2500 durability and 6 armor points by default) and rare rarity, with no Security
  Shroud tooltips, item-list enrollment, effects, or movement speed bonus yet. Their worn model is
  the default vanilla leggings with a placeholder layer texture until a custom leggings model is
  made, and they have no crafting recipe.
- Added the Wraith Boots (`ntmdoors:wraith_boots`) using the supplied 16x16 orange-and-dark sprite,
  completing the four-piece Wraith armor item set. They follow the Security Shroud material for
  configured durability and boots protection (2500 durability and 3 armor points by default) and
  rare rarity, with no Security Shroud tooltips, item-list enrollment, effects, or lethal-fall
  protection yet. Their worn model is the default vanilla boots with a placeholder layer texture
  until a custom boots model is made, and they have no crafting recipe.
FIXES
- Fixed the six chain-link fence T/four-way junctions being absent from the NTM Doors creative tab.
  The tab now lists all 27 chain-link fence items (after the 3 by 1 set, in the existing fixed
  order) exactly once.
- Redstone Gates now drop their output before re-reading input, wait two ticks for attached
  redstone or red alloy wire to settle, and explicitly refresh every adjacent block. A wire
  powered by the gate can no longer latch it back on, and a gate turned off by a linked gate now
  turns off its own downstream devices.
- Thermite Charges can now be attached from both broad faces of a door panel; the invisible
  clearance dummy cells in front of office doors no longer block the front side.
- Redstone Gate links to Compact Cognitive Dampeners now apply immediately on a rising gate edge
  instead of waiting for the plate's one-second scan, and the plate no longer emits a block update
  when a linked gate changes. This keeps short gate pulses responsive and stops linked-device syncs
  from disturbing an inverted gate.
- Redstone Gates now ignore the neighbor updates raised by their own linked devices while applying
  an output edge, so `Invert operation` keeps working with gates, doors, grills, speakers and
  compact dampeners bound.
- Turning `Invert operation` off while `Stay active after signal` is on no longer leaves the gate
  powered by the old inverted state; it drops the output and only re-latches on a real input.
- Moved the Compact Cognitive Dampener's `Redstone Activities` toggle to the top of its settings
  page so gate control is visible without scrolling.
INTERNAL
- `source-art/chain-link-fence/stress_test.ps1` now starts the dev server with `-PnoVersionBump`
  so test runs no longer advance `mod_version` and `NTMDoors.java`. Added
  `source-art/chain-link-fence/verify_junctions_gates.ps1` and test-only `/stressverify` checks
  covering junction placement/collision/dismantling, registry order and linked double gates.
- Removed the unused StasisPlots entry overloads left over from the door transition work. No
  behavior change.
- Repository audit cleanup: removed unused Java helpers, accessors and fields, refreshed stale
  placeholder comments, and updated source-art, attribution and standards notes. No behavior,
  registry, NBT or network change.

1.0.95 Pre Release
FEATURES
- Increased the door transition timings: a one-second fade-out, a longer fully covered hold before
  the teleport, a half-second hold after the destination loads, and a 1.5-second fade-in. This
  gives both worlds more time to load before the screen reveals.
- Door arrivals now face away from the door. Entering the black door places the player on the plot
  pad facing away from the entrance side; leaving through the white door returns the player to the
  saved threshold facing away from the black door.

1.0.94 Pre Release
FIXES
- Fixed the 1.0.93 launch failure: StasisDoorTransitions no longer registers the
  FMLServerStoppingEvent lifecycle event on the Forge event bus. Pending door transitions are
  cleared on player logout instead.

1.0.93 Pre Release
FEATURES
- Added a fade transition to the debug Void Doors. The black entrance fades to black and the
  white exit fades to white, the fade screen stays covered while the destination loads instead of
  showing the vanilla terrain-loading screen, and the screen then fades into the new dimension.
  No sound effects are played during the transition.

1.0.92 Pre Release
FIXES
- Replaced the rotated void door blockstate models with explicit per-facing models. The rendered
  panel and the collision box now use the same edge for every facing, so they cannot drift apart.
  The panel still sits on the edge opposite the door's facing, matching vanilla door placement.

1.0.91 Pre Release
FIXES
- Reworked the Void Door and Void Exit Door placement to use the vanilla door's actual three-pixel
  model and facing convention. The panel now sits on the edge opposite the door's stored facing,
  which is the side the placing player was on. Existing placed debug doors may need to be broken
  and replaced because they use the previous facing convention.

1.0.90 Pre Release
FIXES
- Changed the Void Door and Void Exit Door panels from a centred slab to a three-pixel slab
  flush with the side the placing player was on, like a vanilla door. Placement now requires the
  top face of a solid block, and the standing check also accepts the free space inside the door
  block on the far side of the panel.

1.0.89 Pre Release
FEATURES
- Added debug door transit. Standing in either block touching a broad face of the black Void Door
  and right-clicking it enters the player's own Stasis plot. The white Void Exit Door only works
  inside Stasis and returns the player to where they entered. Return points are saved in the
  Stasis world, so they survive server restarts. The admin /stasis command now uses the same
  transit path and persisted return points.

1.0.88 Pre Release
FIXES
- Moved the placeholder Void Door and Void Exit Door items into the door section of the creative
  tab instead of the void-device section.

1.0.87 Pre Release
FIXES
- Changed the placeholder Void Door and Void Exit Door textures to flat pure black and pure
  white, removing the frame, sheen and shadow gradients.

1.0.86 Pre Release
FEATURES
- Added the placeholder Void Door and Void Exit Door: 1x2 black and white panels for entering and
  leaving Project Stasis. Both render fullbright regardless of the world light level, so the black
  panel remains visible in the unlit void; only the white Void Exit Door emits light. Placing the
  item creates both halves, and breaking either half removes the pair. They have no opening
  animation or dimension transition yet.

1.0.85 Pre Release
FEATURES
- Added Project Stasis: a shared pocket void dimension (ID 1000) with a custom black sky and
  drifting white streaks, no sky light, no weather, and normal time. Each player owns a persistent
  5x5-chunk plot in a random free slot, separated by a 5-chunk gap. Plots have a 16x16 quartz
  arrival platform and a 2x2 Void Fabric centre pad. Crossing the current plot's 5x5-chunk edge or
  falling below y=0 returns the player to that plot's centre; a visitor stays in the owner's plot
  instead of being sent to their own.
- Added Void Fabric: a pure-black block. The generated locked pad is unbreakable, even in
  creative, and blast-resistant; player-placed Void Fabric is a normal breakable block.
- Void player rules: health is preserved, status effects are suspended on entry and restored on
  exit (the suspended list persists in Stasis world data across server restarts), natural healing
  is cancelled, hunger still runs and can kill, and eating works. Mobs and dropped items behave
  normally. Any form of fire or fluid placement is rejected: player items, dispensers, fluid flow
  and fluid sources are covered, fire/fluid-capable dispenser items are voided, and any fire/fluid
  block that still appears is removed. Fire spread is disabled. Building is allowed inside the
  current 5x5 plot only; visitors currently build like the owner.
- Added ntmdoors-void.cfg with toggles for F3 coordinates, the JourneyMap minimap, waypoints and
  screens, and the InGameInfoXML date/light/experience/ore/weather lines. The HUD text toggles are
  written to config/ntmdoors/void-*.txt for InGameInfoXML; all changes are limited to dimension
  1000.
- Added the admin /stasis and /stasis visit <player> commands for testing the void before the
  threshold/door system is added.

FIXES
- Fixed dedicated-server startup: weather clearing no longer calls the client-only
  World.setRainStrength/setThunderStrength methods; it updates WorldInfo instead.
- Fixed Cleanroom compatibility for block facing properties by using the Collection overload of
  PropertyDirection.create across all affected blocks.

1.0.84 Pre Release
FEATURES
- Added the Compact Cognitive Dampener: the regular Dampener's 14x14 front plate as a
  2-pixel-deep surface-mounted block. It mounts on walls, floors and ceilings and breaks
  normally. Its console, owner, assigned keys and IDs, and effect toggles match the full
  Dampener. Page three selects a 5x5 footprint projecting up to five blocks from the mounting
  surface, and its effects apply only while the player's model touches a selected box. Compact
  effects fade within roughly 1.5 seconds after contact ends. The owner can configure the console
  and bound area with the Cognitive Relay Key or an Operator Keycard. A new plate starts unbound
  and records its placer as owner. Its item tooltip describes the sonic pulse and 5x5x5 area.
  The compact-only **Redstone Activities** toggle (off by default) allows a Redstone Gate session
  to link the plate; a powered linked gate activates the CCD field, and an unpowered gate turns it
  off.
- Cognitive Dampener hazard and Amnestics feedback now stays on the action bar instead of
  spilling into the chat log.
- Added the Cognitive Relay Key sprite and item. It appears in the Undefined Relay Key
  picker; right-clicking a Compact Cognitive Dampener toggles the reddish-orange bound-area
  projection. Right-clicking a regular Cognitive Dampener, or shift + right-clicking a compact
  one, opens the console for its owner.

1.0.83 Pre Release
FEATURES
- Added the Bank Vault Door: a 5x5 doorway bulkhead with a straight 3x3 passage and sharp top
  corners, a 4.5-block circular leaf, a 360-degree wheel unlock followed by a 180-degree park, and
  four part textures. The leaf, hinge and hinge pillar are scaled 0.75 against the fixed 3x3
  passage, so the hardware stays larger than the threshold without dominating it. The old arch
  liner and separate threshold are gone. The door panel and backplate share a medium steel-grey
  bank-vault finish with very faint grain and no obvious noise. The base is flat, trimmed to the
  4.5-block leaf, with the twin feet removed and no protruding plates.
  The parking-side backplate, top cell row and dashed floor outline were removed; only the three
  rails remain on the floor. The rail beds/flanges are medium grey and the inner
  heads/grooves are darker grey, both with opaque noise. The 5x5 doorway footprint no longer
  claims the former backplate, top-row or rail-floor cells, so normal blocks can be placed there.
  The Bank Vault Door is registered in normal, locked and security forms; the security form opens
  only to a bound Keycard Scanner, the Creative Keycard, or an owner-enabled redstone/gate link.
- Added Generic 1-4 wallpapers and the supplied Blob wallpaper to the monitor Display task. The
  Display grid uses five columns, grows to a third row, and sizes its tiles to fit smaller windows,
  giving thirteen built-in images alongside the Terminal tile.
- The Emancipation Grill now carries the four field-mode warning signs below the existing warning
  label, spaced evenly; the horizontal grill variants include the same labels.
- Added the Filter Toggles submenu to the Grill's page five. Isolate Whitelist makes the whitelist
  the allowlist; Isolate Blacklist removes only blacklisted items. The modes are mutually exclusive.
  Isolate Whitelist cannot be enabled with an empty whitelist, and turns itself off if the last
  whitelist entry is cleared. Players carrying an assigned key, assigned ID or Creative Keycard are
  skipped by Filter mode entirely; mobs, dropped items and nested container contents use the same
  rule.
- The Undefined Relay Key picker now includes the Emancipation Relay Key, and the Keycard Holder
  accepts it as a relay/utility key.
- Added the Aperture Science Keycard, a standard RFID card using the supplied orange/blue sprite.
  It shows "We're making science!" and behaves like the other colour cards, appearing in the
  creative tab and the 36-entry Keycard Programmer palette.
- Added `config/ntmdoors-recipes.cfg`, which lets pack authors enable or disable all mod recipes
  or the individual door, door-upgrade, device, monitor, component, card/key, tool and concrete
  categories. Every category defaults to enabled.
- Added the Cognitive Dampener, a light-grey speaker-cabinet block. It applies Blindness,
  Slowness, Mining Fatigue, Nausea, Weakness and Hunger to players in its chunk, with entry
  feedback and a Security Shroud bypass; creative and spectator players are unaffected. The placer
  owns it; its console assigns private keys and biometric IDs and exposes Enabled, Match user,
  Ignore private keys, Ignore biometric IDs and seven status-effect toggles: the six standard
  effects plus Chaos. Assigned keys and IDs bypass the field. Survival mining cannot remove it;
  the Breaker Relay Key and regular explosives can.
- Added Chaos, the Cognitive Dampener's seventh effect. It starts off. While enabled and a player
  stays in the chunk, it starts a one-shot 2-minute countdown; at zero the player dies with
  `was driven mad` unless the full Security Shroud is worn. Leaving the chunk resets the countdown,
  and turning the dampener or Chaos off cancels it. A subtle red HUD tint shows while Chaos is
  active. Milk does not cure it.
- Added Amnestic Pills (`ntmdoors:amnestic_pills`), a 16x16 pill-bottle consumable with the grey
  tooltip `Temporarily negates the effects of cognito hazards`. It stacks to 16 and is consumed
  instantly on right-click with no eating animation. It grants the beneficial Amnestisised effect
  for two minutes, which makes the player immune to every Cognitive Dampener effect including
  Chaos. Consuming a pill also removes active dampener effects immediately. Entering a dampener
  with Amnestisised shows the normal warning plus a green `Amnestics present` line; a full
  Security Shroud takes precedence and shows no amnestic line. The effect uses the supplied green
  status icon.
- Added KYN's Keycard (`ntmdoors:kyn_keycard`), a purple-named themed Creative Keycard with the
  tooltip `Your favorite security propagandist`. It inherits the Creative Keycard's bypass, console
  and viewer logic one-to-one.
FIXES
- Copying and pasting a multiblock door with WorldEdit now re-binds the copied cells to the
  pasted core. Breaking a pasted cell no longer dismantles the original door.
- Grill pairing now stops at the first grill along the facing line, and the placement snap refuses
  a candidate that is already paired. Placing a new grill behind an existing pair no longer creates
  a field through the old grill or joins the pair.
- QE sliding door glass now uses cutout alpha, so a closed panel no longer writes depth over the
  room behind it.
- Clipped door collision is now built in raw model space before the model offset. The 1x2 QE
  sliding panel therefore has a full-width collision box instead of half, so clicks cannot reach
  blocks or entities through the missing half.
- Closed doors now refuse right-click, left-click and entity interactions that would reach through
  the panel. The server re-traces to the target block's centre instead of trusting the client's
  hit vector.
- Resource locations are now read through their canonical string form, so the mod loads under
  Cleanroom's remapped runtime as well as the standard Forge development environment.
- The Cognitive Dampener console no longer reopens when the server resends its open packet while
  the player holds right-click, fixing the cursor recentering while the screen is open.
- The Keycard Scanner and Cognitive Dampener option lists now scroll all the way to the last row;
  the scroll clamp uses each page's own row height instead of the key-list row height.
CHANGES
- Relicensed the project to GPL-3.0-only to match the GPL-3.0 terms of HBM's Nuclear Tech Mod and
  NTM CE. Added the full `LICENSE`, moved the HL Blocks LGPL-3.0 text to
  `LICENSES/LGPL-3.0.txt`, and updated every Java and OBJ SPDX header.
- Added `CREDITS.md` and `docs/licensing.md`, rewrote `NOTICE`, and updated the README, CurseForge
  description, `mcmod.info` and repository standards. HBM's Nuclear Tech Mod by HBM (Bobcat) and
  contributors, NTM CE by Warfactory-Official and contributors, Neorussia's HL Blocks project,
  Yordi111 and the third-party audio contributors are now credited explicitly.
- Confirmed that Builder's Choice is the HBM/NTM `concrete_colored_ext` concrete family, not a
  separate mod; Neorussia ported the family into NTM Doors.
- Corrected the door provenance: 16 doors are HBM-ported; the Test Door, Blast Shutter, Office
  Doors and Bank Vault Door are original NTM Doors models and textures. The shared door movement
  sounds remain HBM-derived; `door_latch.ogg` is project-supplied.
- Recorded the Portal 2 fizzler sounds and the jeremayjimenez / 8footdino_on_scratch speaker-alarm
  sources as third-party assets outside the project's GPL-3.0-only grant. They need replacement or
  separate permission for a fully GPL-3.0-only jar; see `docs/licensing.md`.
- Corrected the mod credits: Kyron04 is credited as lead developer, Neorussia for the HL Blocks
  project, Builder's Choice Concrete Deco Block Port and HL1 Blacks, and Yordi111 for the initial
  port of the NTM Doors. The historical HL Blocks attribution below was corrected to Neorussia.
- Corrected `AI_DISCLOSURE.md`: the new, non-ported doors and the native security logic are
  AI-assisted; the HBM-ported doors, NTM CE concrete set and HL Blocks/HL1 assets are not.
- Removed the legacy `LICENSE.LESSER` pointer. The HL Blocks LGPL-3.0 text remains in
  `LICENSES/LGPL-3.0.txt`, and the historical license references now point there.
COMPATIBILITY
- Existing 1.0.82 worlds load unchanged; no registry IDs or existing saved NBT formats moved. The
  Aperture Science Keycard and the Generic display images are appended registrations and assets;
  Filter Toggles adds a new NBT byte with a safe NONE default.
- The new Bank Vault Door normal and locked blocks and items register after every existing block and
  item, so the existing security form and all saved numeric IDs keep their positions.
- `config/ntmdoors-recipes.cfg` defaults every category to enabled, so existing crafting behavior is
  unchanged.
- The `security_keycard` test name is remapped automatically; new worlds use
  `aperture_science_keycard`.
- Clients and servers must both update. Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31 are
  required; no NTM installation is required.

1.0.82 Pre Release
FEATURES
- Added the Security Shroud armor set: helmet, chestplate, leggings and boots with custom OBJ armor
  models, layer textures, creative-tab entries and armor-stand/crouch support. Each piece has 2500
  durability by default and the set is creative-only with no recipes.
- Added the per-piece Security Shroud effects: the helmet conceals name tags, the chestplate ignores
  Dead Man's Hand weapons-relay bindings, the leggings grant 1.5x normal movement speed and the
  boots prevent a lethal fall from taking the wearer below one heart.
- The boots' lethal-fall protection has a per-entity one-minute cooldown, configurable with
  `securityshroud.boots.FallProtectionCooldownTicks`. It starts only when a fall is actually capped;
  falls during the cooldown deal full damage. The boots tooltip shows the cooldown.
- Added the full-set Unity effect: Motion Sensors and Emancipation Grills ignore a full-set living
  entity, including players and armored mobs/enemies. The sensor skips detection and Match User
  events; the grill skips clearance, blocking, Lethal damage, Filter inventory scans and Match User
  signals. A player may use inventory pieces when `RequireWorn` is false; non-players must wear them.
- The armor uses rare (aqua) item names. Tooltips show current/max durability, each piece's damage
  resistance and the effective full-set total, capped at 20. Default protection is 3/8/6/3 for 20
  total armor points.
- Added `config/ntmdoors.cfg`, which controls durability, protection, every effect value and the item
  lists used for each armor slot. Other mods' armor pieces can be added to those lists and mixed into
  a full set.
- Emancipation Grill Solid and Wall fields now stop non-living entities and projectiles at the plane.
  Lethal with `Ignore Items` stops dropped items at the plane instead of erasing them.
- Confiscated Filter Mode items now show `Contraband confiscated` when the bound container accepts
  everything, or `Contraband eliminated` when any part is voided.
- Security terminals can now open a net-linked Emancipation Grill's full console from the Devices
  tab. The terminal session authorizes remote access without holding the Relay Key; key assignment
  still uses an Operator Keycard and contraband binding still uses a Relay Key in the inventory.
  Escape returns to the same net.
- Added Aperture Laboratories, G-Man and SCP wallpapers to the monitor Display task. The Display
  grid now uses five columns, giving eight built-in images alongside the Terminal tile.
- Motion Sensors can now link directly to Redstone Gates, doors, grills and speakers with the
  Redstone Relay Key, without an intermediate gate. A new `PULSE` control on the sensor's redstone
  page sets the event duration from 1 second to 5 minutes; persist-within and persist-out-of-bounds
  hold the direct targets as well as linked gates.
- Redstone Gates can now link speakers directly. A linked speaker sounds while a gate or sensor
  output is active and stops when it releases.
- Grills and speakers now have a receiver-side `Remain active after wireless signal` latch and an
  activation-duration timer in their redstone controls. Both start off; with the latch off, the
  timer keeps the field raised or the alarm sounding for 1 second to 5 minutes after the wireless
  signal ends. Turning the latch on holds it until the field or speaker is switched off.
- The Redstone Monocle now draws direct sensor links and speaker targets: amber for doors, cyan for
  grills, green for speakers and blue for device-to-gate links.
- Fixed the Emancipation field painting over glass and other translucent blocks. Nearby translucent
  geometry is depth-tested against its texture alpha before the field is drawn, so glass frames and
  opaque texels occlude the field while clear pane centres still show it.
FIXES
- The Redstone Relay Key now ends the binding session after each successful link. The new link stays
  in place, and the next click starts a fresh session, so another device or gate can be bound
  without first clearing the old session.
- Corrected the Security Shroud armor-stand head pivot and reset the shared body/arm pivots so
  armor-stand renderers and 3D inventory previews such as Obscure Tooltips align correctly.
- Draw the armor double-sided like vanilla entity layers, so armor-stand previews no longer show the
  stand through the armor.
- Marked item tooltip overrides as client-only to avoid dedicated-server class-loading errors.
- Added the missing concrete metadata blockstate variants, including asbestos, brick, rebar,
  colored/hazard and ultra-high-performance concrete blocks.
INTERNAL
- Removed a duplicate door security check and stale comments; no behavior change.
COMPATIBILITY
- Existing 1.0.81 worlds load unchanged; no registry IDs or NBT formats moved. The Security Shroud
  items and the new redstone target lists, speaker wireless power and sensor `PULSE` setting are
  appended registrations or appended NBT keys. Grills and speakers start with `Remain active` off
  and a 1-second post-signal timer; enable `Remain active` on a grill to keep the previous latch.
- `config/ntmdoors.cfg` is generated on first launch. Keep it identical on the client and server so
  name-tag, speed, fall-protection and Unity behavior agree.
- Clients and servers must both update. Chisel 1.12.2-1.0.2.45 remains required; no NTM installation
  is required.

1.0.81
FEATURES
- Added Contraband Containment to Filter Mode. A valid container bound to the Grill receives the
  blacklisted stacks from player inventories, armor, offhand, nested container items, mob
  equipment and mob inventories.
- Added a sixth Grill console page for the containment toggle, container binding, container
  status and the Begin Binding Session button.
- The Emancipation Relay Key now carries a five-minute pending binding session. Starting at the
  Grill moves the key to the main hand with a safe inventory swap. The player selects a container
  within 8 chunks in the same dimension, returns to the original Grill and sneak + right-clicks it
  to confirm.
- Containers use Forge's item-handler capability. Vanilla chests, hoppers and furnaces work;
  automation-blocked containers, locked containers and blocks without a handler are rejected.
- Items are inserted up to the container's capacity. When no valid container is bound, or the
  container is full, missing, unloaded, out of range or in another dimension, the remainder is
  voided. Loose dropped items keep the normal Filter Mode void behavior.
COMPATIBILITY
- Existing 1.0.80 worlds load normally. The containment toggle defaults off and no container is
  bound until the player completes the confirmation.
- Clients and servers must both update for the new binding packets.

1.0.80
FEATURES
- Added Emancipation Grill field modes: Solid, Neutral and Lethal. Lethal disintegrates unauthorized
  players and destroys their inventory and armor unless Ignore Inventory is enabled.
- Added the grill console's toggles page: Solid/Neutral/Lethal mode, Match User, Ignore Private Key,
  Ignore Biometric ID, Enable Field, Disable Field, Ignore Inventory, Detect Players, Detect Hostile
  Mobs and Detect Neutral Mobs.
- Grill consoles can now be opened by an owner holding either an Operator Keycard or the Emancipation
  Relay Key. Creative Keycards still bypass ownership. Operator Keycard tooltips now list the
  private keys stored on the card.
- Creative Keycards can also open the grill console directly.
- Added Portal 2 fizzler start, loop and shutdown sounds for active fields, plus the material
  emancipation one-shot for lethal disintegration. The grill audio has a three-block radius, a lower
  mix, and an Audio toggle on the console.
- Added an Ignore Items toggle. Lethal still erases dropped items by default, but leaves them alone
  when this is enabled. Lethal mob deaths play the disintegration one-shot once per death.
- Emancipation Grills can now be bound to Security terminals and Redstone Gates. Terminal device
  toggles raise/drop the field, and the Events page has net-wide Drop all fields / Raise all fields
  actions. Linking a grill to an off gate drops the field once so the console can be configured.
  Afterwards gate activation can raise the field, but gate deactivation never drops it, and the
  grill's own signal pulses do not feed back into the field.
- The grill console's third page controls redstone event outputs. Linked Redstone Gates emit a
  one-tick pulse when an authorized player passes a Solid field, when an unauthorized entity is
  blocked, when a Lethal field kills a player or mob, and when a Match User check succeeds or fails.
  The five signals default to off and persist in NBT.
- Added a horizontal Emancipation Grill variant. Its 3x1x1 bar runs left/right along the wall,
  pairs with another horizontal bar, and shares the console, Redstone, terminal, ownership and field
  logic. Its paired field is a horizontal sheet at the emitter line.
- Added Wall Mode to the grill console. It blocks detected players and mobs with no clearance checks,
  no killing and no item erasure. Detect Players / Hostile / Neutral still decide who can be blocked.
- The field now scans all living entities, not just players. Solid stops unauthorized mobs and
  Lethal disintegrates them; the detection toggles match the Motion Sensor's player/hostile/neutral
  categories.
- Lethal fields now also erase non-living entities that touch or cross the plane, including dropped
  items, arrows and other projectiles, minecarts, boats, item frames, XP orbs and armor stands.
- Added the console's field colour page with red, green and blue palettes.
- Added Filter Mode. It lets everyone pass regardless of clearance and applies page-five whitelist
  and blacklist patterns to player inventories, mob equipment and inventories, dropped items and
  nested containers. Whitelist wins, blacklisted stacks are voided, and each void plays the
  disintegration one-shot.
- Page five configures two 9x6 grids (54 patterns each). JEI/HEI dragging sets a pattern,
  right-click clears it, and clicking a slot does not take the held hotbar item. JEI/HEI is optional;
  the overlay only loads when present.
- Filter mode checks the main inventory, armor and offhand, plus villager, horse/donkey/llama and
  standard mob inventories. Nested containers are scanned through Forge's item-handler capability
  and the standard `Items` NBT layout; creative and spectator players are skipped.
FIXES
- Fixed the Emancipation field being overwritten by doors and devices when the TESR order put them
  after the grill. The translucent plane is now collected during the TESR pass and drawn in the
  world-last pass with depth testing, so it blends over things behind it and is hidden by things in
  front.
- Device special renderers now start and end on a known GL baseline. A tile entity rendered earlier
  in the frame can no longer leave a tinted colour, disabled lighting, or a changed depth/cull
  state that makes the keypad, scanner, programmer, monitor, motion sensor or door change shade or
  pick up a red tint as the visible render order changes.
- Matched the Emancipation Grill's Redstone page heading, row hover and ON/OFF pill colours to the
  other device Redstone pages.
- Gates linked to a grill from the gate side now also receive that grill's Redstone event pulses,
  without needing a second reverse link.
- The Redstone Relay Key now refuses to start a binding session on an owned grill unless the player
  is its owner. Non-owners cannot change the grill's Redstone links.
COMPATIBILITY
- Existing 1.0.79 worlds load normally. The Grill and filter lists default safely.
- Clients and servers must both update for the Grill console packet changes.

1.0.79
FIXES
- Fixed the monitor Notepad dark mode reverting to light after a moment. The client applies the
  toggle immediately and the desk sync confirms it, so the page and physical screen stay dark.

1.0.78
FEATURES
- Added a dark mode toggle to the Documents Folder and the monitor Notepad.
- The dark writing field uses #3E434B with white text. The folder also uses a complementary dark
  palette; the Notepad casing, sidebar and buttons keep their existing colours.
- The folder stores its theme in item NBT. The Notepad stores it on the desk, shares it with
  everyone using that terminal, and mirrors it on the physical monitor screen.

1.0.77
CHANGES
- Both Silo Hatch recipes now use iron blocks instead of vanilla iron doors, with the center slot
  left empty.
- The Fire Door recipe now uses iron ingots in place of glass.
INTERNAL
- Prepared the 1.0.77 CurseForge release changelog and updated the public recipe and Documents
  Folder notes.

1.0.76
FEATURES
- Added crafting recipes for the remaining twelve doors: Vault Door, Sliding Blast Door, Fire
  Door, Secure Access Door, Round Airlock Door, both Silo Hatches, Large Vehicle Door,
  QE Containment, Blast Door, Transition Seal and Test Door.
- All 27 doors now have normal, locked and security recipes. The large doors use iron blocks,
  iron bars, glass and pistons around vanilla iron-door cores.

1.0.75
FEATURES
- Added crafting recipes for the Blast Shutter, Water Door, Sliding Seal, Cargo Door and both
  QE sliding doors. Each is built around vanilla iron doors with iron bars, ingots, glass, iron
  blocks and pistons.
- Locked and security variants of those doors are shapeless upgrades from the normal door using
  two redstone or two ID Chips.

1.0.74
FEATURES
- Added crafting recipes for all Office Door 1/2/3 single, 2x2 double and 3x3 forms, including
  their locked and security variants.
- Each office door is built around a vanilla door. Office Doors 1 and 3 use a wood-plank frame
  with an iron or wooden door core; Office Door 2 uses a red concrete frame around an iron door
  core. Locked recipes replace the two module slots with redstone, and security recipes replace
  them with ID Chips.

1.0.73
FIXES
- Filled the two transparent corner pixels used by the Documents Folder's 3D front face and
  limited the page-edge UVs to opaque pixels, removing the missing corner on the held model.

1.0.72
FIXES
- The Vault-Tec door's closing scrape now starts on the first tick of the close instead of 30
  ticks in, so the beginning of the closing movement is no longer silent.
- The Documents Folder's right-side page-edge strip now spans the full height of the folder,
  filling the small notch at the top and bottom corners when the item is held.

1.0.71
FIXES
- The Documents Folder and Notepad editors now draw all interface text without the vanilla font
  drop shadow. The Documents heading is a single flat label instead of a dark offset layer.

1.0.70
FEATURES
- Added the O5 Keycard. It uses the supplied 16x16 black card sprite byte-for-byte, carries the
  tooltip "For the 13 most powerful beings in the Foundation", and behaves as an ordinary RFID
  card in the creative tab and Keycard Programmer palette.

1.0.69
FIXES
- The Safe Binding Key now requires the safe's owner or a player who has already unlocked it
  before starting a binding session. Legacy ownerless safes remain public. This closes an
  access-control gap on owned safes.

1.0.68
FEATURES
- Added crafting recipes for the decorative monitor-only blocks: a Single Monitor uses a Monitor
  Screen, a Circuit Board and an iron ingot, and the 1x2 and 1x3 versions combine two or three
  Single Monitors.
FIXES
- Monitor-only blocks now use the same half-depth monitor collision as the monitor desks, leaving
  the front half of the cell walkable.
- The 1x2 and 1x3 Desk item icons now show the desk-only model instead of a keyboard and mouse,
  and the oversized item models are gone.
- The Keycard Holder now rejects invalid offhand swaps as well as invalid hotbar swaps.
INTERNAL
- Removed UTF-8 BOMs from 13 model JSON files.
- Removed unused Keycard Holder count helpers and two unused imports.
- Corrected the SCP card level labels, the Keycard Programmer recipe note, the scanner and flat-icon
  documentation, and stale item and Keycard Holder comments. Updated the AI disclosure for the
  current feature set.

1.0.67
FEATURES
- Reworked the Keycard Holder into two 4x4 sections: 16 keycards and 16 relay/utility keys.
  Relay keys use their own empty-slot ghost, both sections have separate counts, and the tooltip
  now includes "Also holds Relay Keys".

1.0.66
FIXES
- Breaker Relay Key sneak-clicks now claim the high-priority block interaction event, so clicking
  a door cell opens the confirmation screen instead of being consumed by the door.

1.0.65
FIXES
- The Breaker Relay Key can now break ownerless security doors. Security doors with an owner
  remain restricted to that owner; doors owned by another player ignore the key entirely.

1.0.64
FEATURES
- Added the Breaker Relay Key. Sneak + right-click a security door or safe you placed to open a
  confirmation screen. The server revalidates ownership and reach before breaking it; other owners
  are refused.
- Security doors drop their door item. Safes drop the safe item and all stored contents regardless
  of the Void on Destroy setting.
- Code and biometric safes now record their placer as owner. Legacy ownerless safes refuse the
  Breaker.

1.0.63
FIXES
- Tooltips in the Keycard Programmer, Safe, Keycard Holder, Terminal Backup and Documents Folder
  now draw inside a scoped GL state save/restore. Hovering a slot no longer leaks lighting, depth,
  blend, alpha or rescale state into the next frame.
- The shared GUI baseline reset now also restores alpha testing and the standard GUI blend
  function.

1.0.62
FIXES
- Right-aligned the Keycard Programmer page-two `CARD STYLE` label so it no longer overlaps the
  `RFID Card` heading.

1.0.61
FIXES
- Reworked Keycard Programmer page two: the RFID card slot is now at the top-left, the card-style
  palette occupies the right side, and the palette shows six columns by four rows instead of two
  rows. The remaining styles scroll as before.

1.0.60
FEATURES
- Added Yellow, Blue and Red UAC Keycards. They are ordinary RFID cards with the supplied
  16x16 sprites, normal private-key storage, the standard card viewer, scanner support and
  Keycard Programmer palette entries.

1.0.59
FIXES
- The Redstone Monocle overlay now only draws links whose two endpoints are within four
  chunks of the player. This is a rendering limit only; link behaviour and range are unchanged.
- Non-door devices newly confirmed into a Security net now start with their enabled toggle off.
  Existing links and doors keep their current state; use the monitor's ON/OFF switch to enable a
  device.

1.0.58
FEATURES
- Added decorative monitor-only blocks: Single Monitor (1x1), 1x2 Monitor and 1x3 Monitor.
  They reuse the monitor desk's monitor geometry without the desk, terminal or tile entity.
  The 1x2 and 1x3 versions place as one multi-block structure and break as one.

1.0.57
FEATURES
- Added crafting recipes for the new components, keycards, keys, tools, security machines, monitor
  desks and decorative desks.
- Doors, relay keys, programmer-made RFID card colours, the Creative Keycard, Developer Keycard and
  Spatial Disrupter remain recipe-free.

1.0.56
FEATURES
- Added the RFID Chip crafting component, in the same end-of-tab crafting section.
CHANGES
- Replaced the ID Chip, Monitor Screen, Uncased USB, Circuit Board and Card Reader textures with
  the supplied 16x16 sprites, copied byte-for-byte.

1.0.55
FEATURES
- Added the Uncased USB, Circuit Board and Card Reader crafting components. They are plain items
  with no logic and sit in the same end-of-tab crafting section as ID Chip and Monitor Screen.

1.0.54
FEATURES
- Added the ID Chip and Monitor Screen crafting components. They are plain items with no logic.
- Added decorative desk-only blocks: Single Desk (1x1), 1x2 Desk and 1x3 Desk. They reuse the
  monitor desk's desk geometry without monitors, terminals or tile entities. The 1x2 and 1x3
  versions place as multi-block bottom rows.
- All five new items are appended to the existing NTM Doors creative tab.

1.0.53
FIXES
- Added the Undefined Relay Key to the mod's fixed creative-tab list. It was registered and
  usable, but the custom NTM Doors tab does not use registry order, so it was not visible there.

1.0.52
FEATURES
- Added the Undefined Relay Key. Sneak + Right Click opens a key-type picker; choosing a type
  replaces the held programming key with a fresh blank key of that type.
- The picker covers the six relay keys plus the Safe Binding Key and Terminal Backup Key.
- The Undefined Relay Key is creative-only for now; a recipe can be added later. No recipes were
  added for the target keys.

1.0.51
CHANGES
- Removed the monitor's custom URL wallpaper import. The Display page now offers only the packaged
  built-in images, so clients no longer make outbound HTTP requests for monitor content.
- Monitor terminal actions now require a server-side session created by a successful password
  check or by opening a passwordless desk. Direct action packets sent without unlocking are
  ignored.
COMPATIBILITY
- The feature set is otherwise unchanged from 1.0.50. Existing worlds load normally.
- Clients and servers must both update; older jars keep the old behavior.

1.0.50
This entry is the complete feature changelog for 1.0.50. The first part lists what changed in this
build; the rest is the full feature inventory for players upgrading from 1.0.44 or earlier.

RELEASE HIGHLIGHTS

### Office doors
- Added Office Door 1, Office Door 2 and Office Door 3 as 1x2 swing doors.
- Added the 2x2 double version of each office door.
- Added the 3x3 double version of each office door. They reuse the 2x2 models at 1.5x scale and use
  a two-cell-deep front footprint so the longer open leaves keep working collision. The existing
  2x2 doubles are unchanged, so both sizes are available.
- Office Door 1 is the Black Mesa-style metal door with straight front/back levers and a dark
  frame. Office Door 2 is the red painted office door with a wire-glass window. Office Door 3 is
  the brown wood office door with straight levers.
- Added screwdriver colour skin cycles:
  - Office Door 1: original plus dark blue, olive, taupe and black.
  - Office Door 2: original plus dark red, charcoal, green, yellow, light grey and black.
  - Office Door 3: original plus light grey, red, blue and black.
  - The double and 3x3 variants inherit the same skin sets.
- Office Door 1 handles are split into separate groups (Handle on the single door, HandleLeft /
  HandleRight on the doubles) so the leaf and hidden edge faces can be recoloured without tinting
  the metal hardware.
- Office door textures are now 32x64, reducing their pixel count by 75%. The original 64x128
  atlases remain in source-art/office-doors/64x128/.
- Added proper inventory/hotbar item models for every 3x3 office door.

### Test Door
- The 3x3 red/white containment Test Door is shipped and documented as the 27th public door. It
  has normal, locked and security variants like every other door.

### Door fixes
- Added a placement guard that refuses block placement inside the swept volume of an open or moving
  door panel. Fully closed doors do not reserve their future sweep, so normal building next to
  closed doors still works.
- Open doors now count as passable for mob pathing; the large silo hatch also passes falling blocks.
- Fixed a server-side NullPointerException in the door selection-box code when a core position was
  not loaded.
- Fixed an empty-cell selection crash on doors.

### Rendering and data fixes
- Removed the monitor's custom URL wallpaper import. The Display page now offers only the packaged
  built-in images, so clients no longer make outbound HTTP requests for monitor content.
- Monitor terminal actions now require a server-side session created by a successful password
  check or by opening a passwordless desk. Direct action packets sent without unlocking are
  ignored.
- Fixed the Redstone Monocle overlay leaking GL state into the next frame. The overlay now restores
  depth, cull, texture and blend state in a finally block, preventing missing-chunk-looking visual
  corruption.
- Removed UTF-8 BOMs from 45 block/item model and blockstate JSON files. Some model loaders
  rejected the BOM and left items with placeholder icons.
- Excluded stale .bak files from packaged resources.

### Internal
- New doors register after every existing block and item, so saved numeric block and item IDs do
  not shift.
- Monitor terminal display state is stored per physical screen in a ScreenState value object; the
  Display page was extracted into GuiMonitorDisplayController. One screen's page, net, tab or
  scroll position can no longer affect another screen.
- The jar contains no .bak files or UTF-8 BOMs.

FULL FEATURE SET

### Doors
The 17 classic HBM doors:
- Vault-Tec Blast Door: 5x5 rolling gear door with an extended side track.
- Sliding Blast Door: 7x4 double-panel blast door.
- Roller Blast Door: 1x7 roller shutter.
- Blast Shutter: 3x3 vertical steel shutter, mounted flush to the wall behind it.
- Secure Access Door: 5x5 rising security door.
- Fire Door: 4x3 roller/fire door.
- QE Sliding Door: 2x2 double panel.
- QE Sliding Door, 1x2 Column: single-column version.
- QE Containment Door: 3x3 rising shield.
- Sliding Seal Door: 1x2 pocket door.
- Round Airlock Door: 4x4 split iris.
- Cargo Door: 3x3 two-stage lift.
- Large Vehicle Door: 7x6 split vehicle door.
- Water Door: 3x3 swinging watertight door.
- Silo Hatch: 5x5 tilting hatch.
- Large Silo Hatch: 7x7 tilting hatch.
- Transition Seal: huge 24-second keyframed opening sequence.

The 10 additional public doors:
- Test Door: 3x3 red/white containment door.
- Office Door 1: 1x2 Black Mesa-style swing door.
- Office Door 2: 1x2 red painted office door with a wire-glass window.
- Office Door 3: 1x2 brown wood office door with straight levers.
- Office Door 1 (Double): 2x2 mirrored-leaf version.
- Office Door 2 (Double): 2x2 mirrored-leaf version.
- Office Door 3 (Double): 2x2 mirrored-leaf version.
- Office Door 1 (3x3): 3x3 scaled double with a two-cell-deep front footprint.
- Office Door 2 (3x3): 3x3 scaled double with a two-cell-deep front footprint.
- Office Door 3 (3x3): 3x3 scaled double with a two-cell-deep front footprint.

Common door behaviour:
- Places in one click, faces the player, and is removed as one structure.
- Core tile entity state machine: CLOSED / OPENING / OPEN / CLOSING, synced to clients.
- Every moving part animates with the original HBM timings, easing, clipping and sounds.
- State-dependent collision and selection boxes follow the animation continuously: walk through
  when open, click the remaining frame and gaps.
- Responds to redstone from any door cell (edge-triggered) and to right-click.
- Every door is registered as a normal door, a redstone-only <door>_locked twin, and a
  <door>_security twin. All 27 door types have all three forms.
- Security doors only open to a keycard scanner or the Creative Keycard by default. They record the
  player who placed them as their owner; that owner can sneak + right-click with the Redstone
  Monocle to allow redstone and Redstone Gate links. Security doors placed before owner tracking
  have no recorded owner and cannot be enabled until replaced.
- Security doors take three real hours of continuous mining with any tool and resist explosions.
  Normal and locked doors keep their original break times.
- Keypads can bind and drive normal and locked doors. Security doors are off limits to keypads, and
  a door is never driven by both a keypad and a scanner.
- Doors render their 3D item form in the inventory, hand and on the ground from the same OBJ model.
- The creative tab lists normal, locked and security forms, with each 3x3 office door placed next to
  its 2x2 counterpart.

Door skins (screwdriver + sneak + right-click):
- Vault-Tec: seven plate/label combinations.
- Secure Access: nine: red, yellow, green, blue, grey, black with white text, HBM yellow, white with
  black text, orange with white text.
- Sliding Seal: six: default, clean, trefoil, plain white, plain red, plain grey. The plain skins
  have no markings.
- Fire Door: five: default, black, orange, yellow, trefoil.
- Round Airlock: four: worn, clean, green, space, all keeping the grey concrete frame.
- Sliding Blast: three: default, black, grey.
- QE Sliding Door / Column: default and white.
- QE Containment: plain, trefoil, yellow trefoil.
- Water Door: default and clean.
- Office Door 1: original plus dark blue, olive, taupe and black.
- Office Door 2: original plus dark red, charcoal, green, yellow, light grey and black.
- Office Door 3: original plus light grey, red, blue and black.

The screwdriver also starts a keypad code reset, cycles an unused keypad's binding mode, and plays
button9 for every interaction it handles so nearby players hear the tool being used.

### Keypad
A wall-mounted code panel that binds to the door it touches:
- 1-6 digit codes, physical buttons, LCD prompts, leading zeros preserved.
- A second keypad on the same door shares its code. Placing one next to an already-bound door
  auto-syncs and shows purple Code synced.
- The binding stays on the door if the keypad is broken, until the door itself is destroyed.
- R closes an open door when the pad's code matches the door.
- Screwdriver reset: confirm, enter the current code, and the door plus all linked pads are cleared.
- Sneak + screwdriver cycles binding modes while the pad is unused:
  - Distance: link one closed door within 32 blocks.
  - Multi: link up to 9 doors, adjacent or remote, all on one shared code.
- After linking, Confirm Door Bounding? is shown and E accepts; the pad then shows Input code /
  Input multi code.
- Once a pad has a code or any link, its mode is locked and the screwdriver can only reset it.
- Keypads have a separate GUI security code in addition to the normal door code.
- Redstone Relay Key: normal right-click starts or finishes a wireless gate-binding session.
- Redstone Relay Key: sneak + right-click opens a security-code screen, then a two-page keypad
  screen. Page one sets the first door code; page two has On fail / On success gate outputs plus
  Reset Code, Override Door Locks and Force Close.
- Every key press clicks, and each result chimes at the pad: granted for an accepted code, set or
  reset code, or auto-synced code; denied for a wrong code or an impossible binding.

### Keycard access control
- Keycard Scanner: wall-mounted reader with an LCD, security stripe and green/yellow/red indicator
  lenses. Sneak + right-click with the screwdriver starts a binding session, then link up to nine
  closed doors within 32 blocks and confirm. Normal, locked and security doors can all be bound.
  Cards only open a scanner when they carry one of its assigned private keys, and the Creative
  Keycard opens everything. Bound doors close again after ten seconds.
- Keycard Programmer: desk console with a card slot, live screen and three GUI pages:
  - Page one binds a Relay Key's private key onto an Operator Keycard or a coloured RFID card.
  - Page two restyles a card from the 31-entry palette: seven colours, five themed cards, six SCP
    clearance cards, the Googa card and the Level 1-12 access cards. Operator, Creative, Biometric
    and Developer cards are excluded.
  - Page three is the Legacy Backup Programmer: Relay -> Relay, Relay -> Operator and
    Operator -> Operator are allowed; Operator -> Relay is not. It uses a five-frame, ten-second
    progress bar.
- RFID cards: blank plus red, violet, green, blue, black, orange and yellow variants.
- Themed keycards: Keycard with Blue Marking, Labyrinth, Engine Room, Terminal and Terragroup Labs
  Access, each with its own sprite and flavour line.
- SCP access cards: SCP Level 0-5 clearance cards, plus the Googa security keycard with its gold
  name and Security is goog tooltip.
- Level 1-12 Access Keycards: numbered cards that can be programmed and used like normal RFID cards
  and are available from the programmer's card palette.
- Developer Keycard: gold-named card for pack developers. It behaves like a normal RFID card, but
  displays stored private keys and biometric IDs as Unknown. Excluded from the programmer's card
  palette.
- Operator Keycard: aimed at a bound scanner, opens its security code screen; aimed at a Redstone
  Gate, opens its settings screen. Elsewhere it shows its private keys. The Biometric Operator
  Keycard does the same.
- Creative Keycard: bypasses card checks on bound doors, opens every scanner, opens both safes, and
  sneak + right-clicking a scanner opens its full console without a code or bound doors. It also
  opens the Redstone Gate screen.
- Relay Key and Biometric Relay Key: create named private keys; the biometric version captures the
  holder's identity instead. A Relay Key name can be up to 32 characters, and confirming it
  generates a ten-digit serial on the server. A key can be created once and never reset.
- Biometric Keycard and Biometric Operator Keycard: carry an identity, show the owner in the
  tooltip, and work with the scanner's Match biometric holder option. The Operator version also
  lists its stored private keys in the tooltip.
- Keycard Holder: carried 3x4 case for twelve keycards, with its own NBT storage, empty-slot ghosts
  and shift-click transfer. Stored cards survive inventory moves, death drops and world saves.
- Keycard Viewer: sneak-right-click a card to read every private key stored on it. The Creative
  Keycard shows the joke entry THE ENTIRE LIBRARY OF BABEL under
  You have access to EVERYTHING!!!!!.

Scanner security code and assignment:
- Security code screen: set a 1-6 digit code with one entry; later visits repeat it. Correct and
  wrong codes show SUCCESS!!! / FAILED!!! cards.
- Key assignment screen: ASSIGNED KEYS on the left, NON-ASSIGNED KEYS from the held Operator
  Keycard on the right, with click-to-move rows and wheel scrolling.
- Options: Match biometric holder, Lockdown mode, Lockout mode, Ignore private keys, Ignore
  biometric IDs, Override door locks, Force close and Reset security code.
- Lockdown closes every bound door and refuses cards, codes, keypads and redstone until it is
  lifted.
- Lockout shuts the reader for five minutes after three bad cards or codes; the Biometric Operator
  Keycard can still reach the code screen.
- Scanner audio: button3 on insert/success, button8 on denial and a looping bell1 while scanning.

### Safes
- Code Safe: a 1x1x1 steel safe with a keypad front. The first accepted 1-6 digit code becomes its
  code; later entries must match. There is no owner restriction, so anyone who knows the code can
  open it. A correct code shows the SUCCESS!!! card and then opens a 27-slot container.
- Biometric Safe: the same shell and 27-slot container, opened by a bound Biometric Operator Keycard
  or the Creative Keycard. A newly placed safe records the placer's biometric ID, and only a card
  carrying that ID can open it. Safes placed before this change stay unowned and accept any valid
  biometric card. Match user restricts access to the card's enrolled holder; with it off, any bound
  biometric operator card carrying the safe owner's ID opens the safe.
- Both safes save their contents and settings, show full item names and NBT tooltip lines in the
  container, and keep their slots hidden from hoppers and logistics automation.
- Both safes take three real hours of continuous mining with any tool and resist explosions.
- Each safe has a second options page:
  - Code Safe: Binding Activities, Lockout mode, Reset code and Void on destroy.
  - Biometric Safe: Match user, Binding Activities, Lockout mode and Void on destroy.
- Lockout mode stops access for five minutes after three failed codes or cards. Reset code clears
  the code so the next entry sets a new one.
- Void on destroy starts on: breaking the safe voids the safe item and everything inside it.
  Switching it off makes the broken safe drop its contents again.

Safe-to-door binding:
- Safe Binding Key: a small green USB key with a green name and a tooltip explaining its controls.
- Sneak + right-click a safe to start or finish a binding session, then sneak + right-click closed
  doors within 32 blocks to link or unlink them.
- A safe can link several doors. A door belongs to at most one safe, but a door already controlled
  by a keypad or scanner keeps that binding; the safe link is additive and both systems remain
  respected.
- Both safes have a Binding Activities toggle, on by default. When on, the safe's lockout closes
  every linked door once. Turning it off prevents new binding sessions and pauses the lockout-door
  response without deleting existing links.
- Breaking a safe or a door clears the link.

### Monitor desks and security terminal
Desks:
- 6 Monitor Setup (ntmdoors:monitor_setup, 3x3x1): six monitors, a keyboard, mouse and mousepad.
  The bottom row is solid, while the two upper rows use a half-depth collision wall over the
  monitors so the player can stand and jump on the front half of the desk but cannot walk through
  the screens.
- 3 Monitor Setup (ntmdoors:triple_monitor_setup, 3x2x1).
- Dual Monitor Setup (ntmdoors:dual_monitor_setup, 3x2x1, with the open right-middle cell left free).
- Dual Monitor Setup (short table) (ntmdoors:dual_monitor_setup_2x2, 2x2x1).
- Monitor (ntmdoors:single_monitor_setup, 2x2x1).
- All five place as one item, face the player, reserve their full footprint, and break as one
  structure when any cell is broken.
- Every monitor cell opens the same password-gated terminal. The desk and keyboard row stays inert,
  and sneak-right-click still lets blocks be placed against the monitors.
- The 6-monitor desk is split into nine cell models so every element stays inside the 1.12 model
  limits. The supplied 15-degree side-monitor yaw is rounded to 22.5 degrees, the closest legal JSON
  angle.
- Three block types (bottom/middle/top) each carry three columns, so the part and facing fit in the
  four metadata bits. The bottom core carries the terminal tile entity.

Terminal access:
- The first open offers to set a per-desk password; later opens require it. Passwords are stored as
  SHA-256 hashes on the desk core, checked server-side, and never sent to clients.
- The unlocked task menu lists Security, Opencomputers, Factory, Display, Notepad and Terminal
  Backup. Opencomputers and Factory are reserved menu entries and do not open a page yet; the other
  four are fully implemented.
- Every page has an EXIT control and uses the supplied mouse-click sound for buttons and rows; the
  Notepad's EXIT sits in its title bar.
- Physical monitor screens mirror the live terminal page. Each physical screen keeps its own page,
  selected Security net, tab and scroll position, so using one screen never changes the others.
  This per-screen state is the 1.0.50 ScreenState / GuiMonitorDisplayController refactor.

Security nets:
- Security is organised into named Security nets with per-desk device lists. The landing page lists
  each net with its device count; an Add security net row sits beneath them.
- Adding a net prompts for a name and uses Security net N when the name is left blank.
- Each net page has a Terminal Relay Key slot: hold a key, click the slot, then press Bind to link
  the key to that net. Rename changes the linked key's display name and Unlink clears the link.
  Delete net asks for confirmation, then removes the net and its device list and unlinks its key.
- A Devices / Events tab row switches between the device list and per-net event controls.
- Terminal Relay Key: sneak + right-click a monitor desk to start a binding session, then sneak +
  right-click doors, keypads, keycard scanners, motion sensors, Redstone Gates and speakers to add
  them, with a naming prompt for each device. Return to the same desk and sneak + right-click it
  again to confirm the whole list. Starting at a different desk discards an unconfirmed session.
- Door rows carry Open and Close buttons that control that door directly, including doors with no
  scanner or keypad binding; the terminal bypasses those local locks.
- Every other device row has an ON / OFF switch: off makes a keypad or scanner ignore input, stops
  a motion sensor detecting, forces a Redstone Gate output low, and mutes a speaker. The switch
  state is saved on the device.
- Events: System Shutdown idles every device in the net; System Lockdown closes all net doors and
  keeps them shut; Trigger Alarms sounds every speaker; Disable Keypads, Disable Scanners, Disable
  Sensors and Disable Redstone Gates switch off those device families. Close all doors and Open all
  doors are one-shot actions.
- Event state is stored in the world save and stays enforced while the desk chunk is unloaded.
  Toggling an event never changes device bindings.
- A key links to one net at a time and a net accepts one key. Starting a linked key at another desk
  reports Key is already linked.
- Remote access: clicking a linked device opens its screen while the player remains at the terminal.
  The session requires the player to stay within reach of the desk and the device to remain in the
  confirmed net; it expires after ten minutes of inactivity. Keypads and scanners still ask for
  their security codes. A linked door opens the first loaded scanner controlling it, or reports No
  scanner. Escape returns to that net's linked-device list.
- Each physical screen renders a passive SECURITY status panel with net and device counts plus the
  active event state. Clicking any screen opens the normal terminal GUI.

Display wallpapers:
- A per-screen Display task: five built-in wallpapers plus a Terminal tile that restores the normal
  terminal page.
- Selecting a tile applies it immediately to the screen that was clicked.
- Only packaged images are offered; custom URL import is not supported, so a monitor never makes an
  outbound network request.
- The choice is stored on the desk and survives restarts. Built-in source images live in
  source-art/display/ and are packaged under assets/ntmdoors/textures/display/.

Notepad:
- A shared multi-document editor stored on the desk: up to 16 documents of 8,192 characters each.
- The sliding left sidebar lists documents, creates new ones, and renames or deletes the selected
  document.
- Notes open as a blank paper page with keyboard editing, wrapped lines and scrolling. Save is at
  the bottom right and EXIT is in the title bar.
- Closing or switching documents with unsaved changes offers Save, Discard and Cancel.
- Leaving the terminal with EXIT keeps the current document and the document list displayed on the
  physical monitor screen. A saved wallpaper steps aside while the notebook is shown and returns on
  the task menu.
- Documents are stored in the desk's world NBT and shared by everyone using that terminal. Holding
  a key repeats typing.

Terminal backup:
- Terminal Backup Key: a black and red USB key. A blank key shows no data; an uploaded key lists its
  saved net and document counts in the tooltip.
- Initiate backup: put a Terminal Backup Key in the left slot and press Upload to write every
  Security net, device binding, event state, Notepad document, wallpaper, saved screen page, next ID
  and the terminal password hash onto that key. Put a blank Terminal Backup Key in the right slot
  and press Backup; the copy takes ten seconds and uses the same progress bar, loop and completion
  chime as the keycard programmer's legacy backup.
- Restore backup: opens the same console with a single key slot. Press Restore to overwrite the
  current terminal with the key's saved data. The key is not consumed. Backups made before password
  support keep the target terminal's current password.

### Speaker
- A 1x1x1 black-ash cabinet with a woofer, tweeter and bass reflex port.
- Shift-right-click with any item or an empty hand opens a safe-style toggle screen with Enabled,
  four selectable sounds (Air Raid, Facility, Industrial, EAS), a 1-64 block range slider and a
  0-100% volume slider. Anyone may use it.
- While enabled and receiving redstone power, it loops the selected alarm until the signal or
  Enabled is removed. The alarm uses a client-side loop, so switching off redstone or Enabled stops
  it immediately instead of letting a long alarm ring out.
- The alarm is mixed at the listener, so looking toward or away from the speaker does not change its
  loudness; only distance inside the configured range fades it.
- The sound, range, volume and enabled state are saved with the block.
- A normal right-click with the Redstone Relay Key starts or finishes a wireless binding session, and
  starting the alarm pulses every linked Redstone Gate.

### Motion Sensor
- A compact 8x8x1.375 surface-mounted PIR sensor with an off-white ABS housing, charcoal bezel,
  ringed concentric Fresnel lens and a status light.
- It can be placed on floors, walls and ceilings; the clicked face becomes the lens direction. The
  collision and selection boxes follow the lens direction.
- It scans the cells selected inside a 5x5 footprint that projects five blocks away from the
  mounting surface along the sensor's facing, and checks every card in a player's inventory against
  the private keys and biometric IDs assigned through its console. Detection goes through walls.
- A normal right-click with the Motion Relay Key opens the console. Page three is a 5x5 grid:
  left-click adds one block of depth to a column, right-click removes one, and opacity shows the
  selected depth. The centre cell keeps the green sensor dot. Sneak + right-click the sensor toggles
  a client-side transparent blue projection of the selected cells; sneak + right-click again hides
  it.
- Page two has Detect players, Detect hostile mobs and Detect neutral mobs; all three start on, so
  every living entity type is covered. Non-player living entities are always unauthorized
  intruders, while players use the card rules above.
- Persist within bounds is also on page two: when on, a linked gate stays powered while any entity
  matching an enabled entry event remains inside, and releases as soon as the area is empty. Persist
  out of bounds is the inverse and mutually exclusive with it: the gate is powered while the area is
  empty and the hold drops as soon as anything steps in. When several out-of-bounds sensors share
  one gate, every one of them must be empty.
- Status light: green means idle, blue means authorised players are inside, red means any
  unauthorized player or mob is inside, and yellow means the sensor is disabled or has no area
  bound. Creative right-click cycles the light for preview.
- Page four is the red REDSTONE page with Authorized entry, Unauthorized entry, Sensor disabled and
  Sensor enabled event switches. Sneak + right-click the sensor with the Redstone Relay Key to start
  or finish a gate-binding session, then sneak + right-click gates to link them. With both
  persistence modes off, each enabled event pulses every linked gate on the matching entry edge.

### Redstone and wireless control
- Redstone Gate: a full-cube redstone component with separate off and on textures. It starts off,
  turns on while it receives redstone power or a wireless pulse, and emits a full-strength signal
  while on. Redstone dust sitting on top is refreshed when the gate switches, so it cannot stay
  latched after the signal or a hold is removed.
- A wireless event keeps the gate powered for its configured duration; another event extends the
  pulse. The settings screen has Stay active after signal, Invert operation, and activation duration
  controls from 1 second to 5 minutes using +1/+5/+10/+20 second and matching subtract buttons. Both
  plain and Biometric Operator Keycards, and the Creative Keycard, open the screen.
- A gate can also be the start of a relay-key session: link other gates and doors to its output, and
  they follow it on and off. Links are directional, work in the same dimension, and a link that
  would close a feedback loop is refused.
- Redstone Relay Key: a red-named creative key. Sneak + right-click a safe, scanner or motion sensor
  to start or finish a wireless binding session, then sneak + right-click a Redstone Gate to link or
  unlink it. On a keypad or speaker, a normal right-click starts or finishes the session; sneak +
  right-click opens the keypad screen, while the speaker uses shift-right-click for its own screen.
  Sneak + right-click a gate to start or finish a gate session, then sneak + right-click other gates
  to relay the signal or doors to open and close them with that gate. Devices and gates can be
  linked many-to-many in the same dimension. Doors are driven by gate sessions only, breached doors
  refuse the link, and security doors accept it only after their owner enables Redstone access with
  the Monocle.
- Redstone Monocle: a red-named creative diagnostic item. While held in either hand it draws the
  loaded wireless links through walls: red for gate-to-gate, amber for gate-to-door, and blue for
  device-to-gate. Sneak + right-click a security door as its owner to toggle whether that door
  accepts redstone and gate links; other players are refused.
- Weapons Relay Key: a red creative key. Sneak + right-click opens a mode screen: Regular Bounding
  links any explosive block to Redstone Gates (a powered gate triggers it immediately), and Dead
  Man's Hand hard-locks the explosive so anyone without the matching key sets it off by
  right-clicking, left-clicking, breaking it, or placing/breaking a block next to it. The key holder
  can mine it safely. Works with any explosive block, not only ICBM.
- Both safes and the keycard scanner have a third Redstone page with a red panel tint and scrolling.
  Event toggles start off and pulse every linked gate for that gate's configured activation duration
  when enabled:
  - Code Safe: Code fail, Code success, Binding activities, Lockout.
  - Biometric Safe: Scan fail, Scan success, Match holder fail, Match holder success, Lockout.
  - Keycard Scanner: Scan fail, Scan success, Match holder fail, Match holder success, Private key
    fail, Private key success, Biometric fail, Biometric success, Lockout.
  - Keypad (Redstone Relay Key screen): On fail, On success.
- Safe-to-door, scanner-to-door, keypad and safe-binding links are untouched. Breaking a safe,
  scanner, keypad, gate or linked door clears its reciprocal wireless links.

### Breaching and demolition
- Thermite Charge: a framed breaching charge with a flat 16x16 item sprite and a 3D placed model. It
  mounts flush to the clicked block or door face in all six directions and sits on the door's hitbox
  surface. Silo hatches, the transition seal, the roller blast door and the Vault-Tec door refuse
  placement.
- Flint and steel lights a five-second fuse with a beep countdown, smoke, flame particles and a
  supplied explosion sound. While it burns, the attached door ignores hand clicks, redstone,
  keypads, scanners, safes, security nets and the screwdriver; breaking the charge defuses it.
- Detonation breaches a supported door: the animated moving panel and its collision are removed
  while every static frame cell and frame box stays, and the door becomes permanently unusable.
  Breached doors count as open for mob pathing.
- A charge on a normal block destroys that block; unbreakable blocks are left alone. A burning
  charge that loses its support or attached door detonates instead of dropping.

### Building sets
Concrete:
- The full NTM CE concrete building set: plain, smooth, 16 dyed, Builder's Choice, concrete bricks,
  pillar, rebar, asbestos, Über Concrete and Moldy Debris.
- 61 placeable block ids plus 6 technical double slabs, covering 142 texture/metadata variants.
  Creative and HEI list 127 of them; Über Concrete stages 1-15 are deliberately hidden and remain
  reachable by metadata.
- Cubes are one block id per family; metadata selects the texture. Stairs stay one block id per
  texture because BlockStairs already uses its metadata bits for facing and half. Slabs use one
  block id per family with variant and half, plus a technical _double_slab block for the double
  form.
- Über Concrete decays through sixteen stages on random ticks; the last stage crumbles into Moldy
  Debris that falls like sand or gravel.
- Concrete has crafting recipes, including half-scale crafting-table stand-ins for CE's chemical
  plant and crystallizer steps. Smooth, asbestos and rebar concrete use clay, string and iron bars
  respectively. Blocks make slabs and stairs, never the reverse.
- Every concrete cube, stair and single slab is registered under concrete; full cubes are also under
  blockConcrete.
- The concrete families are registered as flat Chisel carving groups: concrete, concrete_stairs,
  concrete_slabs, concrete_colored, concrete_colored_stairs, concrete_colored_slabs,
  concrete_bricks, concrete_bricks_stairs and concrete_bricks_slabs. Pillar, rebar, asbestos and
  Über Concrete are not registered.
- Shift + scroll cycles a held concrete stack through its texture family. The cycle modifier is
  rebindable under Controls -> HL Blocks.

HL Blocks:
- The included HL Blocks set: three simple blocks and seven metadata groups: freezer, fifties,
  crete, duct, lab, tunnel and generic.
- Every included HL block is registered under the blockhl ore dictionary entry.
- HL Blocks are creative-only and are listed in the NTM Doors creative tab. Shift + scroll also
  cycles their metadata families.

Ultra High Performance Concrete:
- Ultra High Performance Concrete: six grayscale shades: original, light gray, gray, dark gray,
  charcoal and black. Every variant takes three real hours of continuous mining with any tool.
- Blast resistance is an explicit allow-list: only ICBM Classic nuclear, antimatter and red matter
  warheads can damage it. Thermobaric, TNT, creepers and every other explosion are fully resisted.
  The hard set reports iron as its material so ICBM's exothermic/endothermic terrain beams skip it.
- UHPC Panel: a decorative set with the same six textures and vanilla-concrete hardness, so it
  breaks and blasts apart normally.
- The hard set carries the GBU-57 not included tooltip; the soft panels do not.
- Both sets register under concrete and blockConcrete, are creative-only and are not registered in
  a Chisel group.

### Documents Folder
- A carried folder item drawn as three stacked sheet layers, 3 px deep in total, with only the
  middle layer's page edge protruding.
- Right-click opens a twenty-page editor styled as an open manila folder in the item's tan, grey and
  dark-red palette, with the writing sheet in white behind a thin ink border.
- Typed caret with click-to-place, arrows, Home/End, Delete/Backspace, Ctrl+V paste and word wrap.
- Enter starts a new line; press it twice for a blank paragraph gap.
- Bottom index tabs jump to any page; arrows, Page Up/Down and the mouse wheel also flip pages.
- Auto-saves on close, with no signing step. Pages, custom folder name and last page are stored in
  NBT and synchronised to the server.
- Reopens on the page you closed on. The top-right title is editable: click to rename, Enter saves,
  Esc cancels, clearing restores the default name.
- The editor screen is scaled up 1.5x, with a fit guard for smaller windows. The tooltip shows the
  number of pages written.

### Rendering, sounds and compatibility
- OBJ/TESR door rendering with per-group translate/rotate animations, X/Y/Z clipping and shared door
  sound events. 28 sound entries cover doors, alarms, scanners, keypads and machines.
- 3D door item rendering in the inventory, hand and on the ground from the same OBJ model, matching
  HBM's door item renderer.
- Minecraft 1.12.2, Forge 14.23.5.2847+ (tested on 14.23.5.2860).
- Requires Chisel 1.12.2-1.0.2.45. No NTM installation is required. Every model, texture and sound
  is bundled.
- No configs and no NTM dependency. The mod adds no global worldgen.
- New blocks and items register after the existing entries, so saved numeric IDs keep their
  positions. Existing 1.0.44 worlds load normally.
- The screwdriver and the concrete set have crafting recipes. Doors, keypads, scanners, programmers,
  safes, cards, holders, folders, monitors, redstone devices, speakers, sensors, Thermite Charges,
  Spatial Disrupters and UHPC are creative-only unless a pack adds its own recipes.
- All doors, tools, cards, machines, monitors, concrete and HL Blocks are listed in the NTM Doors
  creative tab.

### Credits and license

NTM Doors is a standalone Minecraft 1.12.2 port of the door system and related security equipment
from HBM's Nuclear Tech Mod. It is not affiliated with the original authors, and no endorsement is
implied.

Credits:
- HBM's Nuclear Tech Mod and contributors: original door system, door models, textures, sounds and
  reference behaviour. GitHub: https://github.com/HbmMods/Hbm-s-Nuclear-Tech-GIT
  CurseForge: https://www.curseforge.com/minecraft/mc-mods/hbms-nuclear-tech-mod
- HBM's Nuclear Tech Mod Community Edition (NTM CE): concrete assets and reference behaviour.
- Neorussia's HL Blocks: HL Blocks assets and original block definitions.
- Office-door assets: original recreations inspired by the Black Mesa/Half-Life office-door style.
  They are not extracted from Black Mesa or Half-Life game files. Black Mesa and Half-Life are
  properties of their respective owners; no endorsement is implied.
- Developers of the port: Lead Developer KYN4; Advisors and Contributors Oliver509, Unitazer,
  Yordi111 and mxobxx; and an Unknown third party.
- Playtesters: Neeyo, Creg2, SuperObama, Juniper Kynour and Gloo.

License:
- The project code and original assets are released under the GNU Lesser General Public License,
  version 3 (LGPL-3.0). See LICENSES/LGPL-3.0.txt for the full license text.
- HBM-derived door models, textures, sounds and behaviour are used under the LGPL-3.0. The concrete
  set is derived from NTM CE, and the HL Blocks set is derived from Neorussia's HL Blocks project,
  both under the LGPL-3.0. See NOTICE for the exact file lists and attribution.
- Office-door models and textures are original recreations and are released under this project's
  LGPL-3.0 license. The door latch sound was supplied by the project owner.
- AI assistance: AI tools were used during development for code work and some asset variants, under
  human review and testing. See AI_DISCLOSURE.md for the exact scope. All features were tested in
  singleplayer and on dedicated servers, quality assured, and reviewed before release.

1.0.44
FEATURES
- Security doors now record the player who placed them as their owner. By default they still
  require a keycard scanner or the Creative Keycard; the owner can opt a security door in to
  redstone and Redstone Gate links by sneak + right-clicking it with the Redstone Monocle. Other
  players are refused, and security doors placed before owner tracking have no recorded owner and
  cannot be enabled until replaced.
- Added the Redstone Monocle, a red-named creative diagnostic item. While held in either hand it
  draws loaded wireless Redstone links through walls (red: gate to gate, amber: gate to door,
  blue: device to gate). Sneak + right-click an owned security door with it to toggle Redstone
  access.
- The Redstone Relay Key can start a binding session from a Redstone Gate (sneak + right-click),
  then link other gates to relay its signal or link doors to open/close with that gate. Links are
  directional, same-dimension, and refuse feedback loops. Breached doors refuse gate-door links;
  security doors accept them only after owner-enabled Redstone access. Existing device/gate and
  safe/scanner/keypad links are unchanged.
- Added the Developer Keycard (gold name) for pack developers integrating security systems into
  structures. It behaves like a normal RFID card but displays stored private keys and biometric
  IDs as Unknown. Excluded from the keycard programmer card page.
- Added Level 1-12 Access Keycards, programmable/usable numbered keycards available from the
  keycard programmer card page.

1.0.43
FEATURES
- Added the Thermite Charge, a framed breaching charge with a flat 16x16 item sprite and a
  supplied 3D placed model. It mounts flush to the clicked block or door face in all six
  directions and sits on the door's hitbox surface. Silo hatches, the transition seal, the
  roller blast door and the Vault-Tec door refuse placement.
- Flint and steel lights a five-second fuse with a beep countdown, smoke, flame particles and a
  supplied explosion sound. While it burns, the attached door ignores hand clicks, redstone,
  keypads, scanners, safes, security nets and the screwdriver; breaking the charge defuses it.
- Detonation breaches a supported door: the animated moving panel and its collision are removed
  while every static frame cell and frame box stays, and the door becomes permanently unusable.
  Breached doors count as open for mob pathing. A charge on a normal block destroys that block;
  unbreakable blocks are left alone. A burning charge that loses its support or attached door
  detonates instead of dropping.
FIXES
- The Spatial Disrupter can now be broken in creative mode while remaining unbreakable in
  survival.

1.0.42
FEATURES
- Added Ultra High Performance Concrete: six grayscale shades (original plus five darker tones),
  three-hour mining time, and blast resistance that only allows ICBM nuclear, antimatter and red
  matter warheads through.
- Added the decorative UHPC Panel set with the same textures and vanilla-concrete hardness.
- Added the Weapons Relay Key: Regular Bounding links any explosive to Redstone Gates; Dead Man's
  Hand hard-locks an explosive so anyone without the matching key sets it off by interacting with
  it, while the key holder can mine it safely.
- Added the Spatial Disrupter: a bedrock-hard decorative machine that, when activated, converts
  every hard UHPC block in a 16x16 chunk area into the soft UHPC Panel and then consumes itself.
FIXES
- Removed the hard set's tooltip from the soft UHPC Panel.
- Moved the Blast Shutter flush against the blocks behind it, with matching collision and
  selection boxes.
- Fixed the Spatial Disrupter self-destruct to remove its block outside the tile-entity tick loop,
  avoiding a server-side ConcurrentModificationException.

1.0.36
CHANGES
- Pressed the Motion Sensor front assembly flush against the back plate, reducing its depth from
  2.25 to 1.375 pixels.
- Updated the collision and selection boxes and the centred inventory model to the new depth.

1.0.35
CHANGES
- Pressed the Motion Sensor's front assembly into the back plate, reducing its depth from 4.5 to
  2.25 pixels.
- Updated the collision and selection boxes and the centred inventory model to the new depth.
- Kept the 8x8 footprint, ringed lens and status-light behaviour.

1.0.34
CHANGES
- Reduced the Motion Sensor to a smoke-detector-sized 8x8 footprint and 4.5 pixel depth.
- Rebuilt the lens with a defined metal border and concentric Fresnel rings, removing the central
  cross.
- Added a separate centred model for the inventory icon so the shallow housing does not sit
  off-centre in the GUI.

1.0.33
CHANGES
- Scaled the Motion Sensor housing down to a 10x10 footprint and 10.5 pixel depth.
- Rebuilt the lens from the supplied rounded reference, with noise and a symmetrical
  four-quadrant Fresnel pattern.
- The Motion Sensor can now be placed on floors, walls and ceilings. The clicked face becomes the
  lens direction, and the collision and selection boxes follow it.
- The status light now lives on the tile entity and is applied through the actual block state, so
  all four colours work with six-way facing. Creative right-click cycles the preview.

1.0.32
FEATURES
- Added the Motion Sensor block with a 16x16 wall-mounted PIR model, a symmetrical Fresnel lens
  and four status-light textures: green for idle, blue for authorised personnel, yellow for
  maintenance and red for motion. Detection logic is not wired yet.
- Added the Motion Sensor to the NTM Doors creative tab.

## Internal development history

The public 1.0.31 release was the cumulative build of the internal 1.0.31-1.0.47 changes. Entries
below are internal build numbers, not public releases; the public 1.0.32-1.0.44 notes above are
cumulative release builds with different content.

Internal 1.0.47
FIXES
- Concrete and HL Blocks now appear in the NTM Doors creative tab. The separate NTM Concrete tab
  and the vanilla Building Blocks placement were removed.
- Renamed the SCP access cards from levels 1-6 to 0-5, including their registry names, models,
  textures and display names. Existing level 6 cards are remapped to level 5 when an old world
  loads; the shared 1-5 registry names remain valid.

Internal 1.0.46
FEATURES
- Added the NTM CE concrete building set: plain, smooth, 16 dyed, Builder's Choice, bricks,
  pillar, rebar, asbestos, Über Concrete and Moldy Debris.
- Added the included HL Blocks: three simple blocks and seven metadata groups.
- Added metadata families for concrete cubes and slabs, flat Chisel carving groups, shift-scroll
  cycling, recipes and `concrete` / `blockConcrete` / `blockhl` ore dictionary entries.
- Added the single-slab blockstate key-order fix.
CHANGES
- Chisel 1.12.2-1.0.2.45 is now required.
- Concrete and HL Blocks register after all existing blocks and items, so saved numeric IDs do not
  move.
- Chisel stairs and slabs register one canonical state per texture instead of every orientation, so
  carving no longer cycles through stair facings or slab halves.
FIXES
- Fixed the concrete slab model lookup by writing blockstate keys in the order Forge uses.

Internal 1.0.45
FEATURES
- The Speaker now offers four selectable alarms: Air Raid, Facility, Industrial and EAS.
- Added an independent 0-100% volume slider next to the range slider.
- Speaker alarms now use a client-side loop, so switching off redstone or Enabled stops the
  selected sound immediately instead of letting a long alarm ring out.

Internal 1.0.44
FEATURES
- Added a 1-64 block range slider to the Speaker screen, defaulting to 32. The range controls how
  far the alarm is heard; the value is saved with the block.
- Speakers can now join the Redstone Gate network. A normal right-click with the Redstone Relay Key
  starts/finishes the speaker's binding session, then gates are linked as usual. Starting the alarm
  pulses every linked gate.

Internal 1.0.43
FEATURES
- The Speaker is now functional. Shift-right-click (any held item or empty hand) opens a
  safe-style toggle screen with Enabled and Sound; anyone may use it. While enabled and receiving
  redstone power, it loops the existing lockout alarm until the signal or Enabled is removed.
  The alarm is the first placeholder sound; the selected sound is saved with the block.

Internal 1.0.42
FIXES
- The Speaker now uses the safe's non-opaque, non-full-cube rendering/support setup, so its
  recessed front and shallow driver/trim details are not culled by neighbouring blocks.

Internal 1.0.41
FEATURES
- Added the decorative Speaker block (`ntmdoors:speaker`). It is a 1x1x1 cabinet with a woofer,
  tweeter and bass reflex port, faces the player when placed, and has no tile entity or behaviour.

Internal 1.0.40
INTERNAL
- Removed unused Redstone Gate and Redstone Binding accessors.
- Cached each door's normalized item-model bounds instead of recalculating them every frame.
- Door rendering now skips redundant texture binds when consecutive groups share a texture.
- Removed the stale version-specific CurseForge 1.0.30 notes; the changelog and current
  CurseForge description are the maintained release documents.

Internal 1.0.39
FEATURES
- Keypads now have a separate GUI security code. Sneak + right-click with the Redstone Relay Key
  opens a code screen: the first entry sets the code, later entries must match before the keypad
  screen opens. The normal door code remains a separate code.
- The Redstone Gate screen now has Stay active after signal, Invert operation, and activation
  duration controls: +1/+5/+10/+20 seconds and -1/-5/-10/-20 seconds, clamped to 1 second - 5
  minutes. Both the plain and Biometric Operator Keycard can open the gate screen.
- Inverted gates are powered without input and switch off while a signal is present, including
  wireless pulses and connected redstone.

FIXES
- Added the missing item models for the security silo hatches, and limited the silo item preview
  to the hatch lid so both silo variants render correctly in hand.

Internal 1.0.38
FEATURES
- Keypads now work with the Redstone Relay Key. A normal click starts/finishes the wireless gate
  session; sneak + right-click opens a two-page keypad screen. Page one sets the first code, and
  page two has the On fail / On success gate toggles plus Reset Code, Override Door Locks and Force
  Close actions.
- Added security variants for both silo hatches. All 16 doors now have a `_security` form.
- Safes and security doors now take three real hours of continuous mining with any tool to break,
  and their blast resistance is raised so explosions cannot shortcut that.
- Normal and locked doors keep their existing break times.

Internal 1.0.37
FIXES
- The whole redstone network attached to a Redstone Gate now settles after a wireless pulse.
  The gate ignores input for one tick while it is forced off, so lines beyond the first dust
  drop to 0 and the gate cannot latch itself back on.

Internal 1.0.36
FIXES
- Fixed the Redstone Gate latching on when redstone dust sits on top of it. The pulse expiry
  now forces the gate off before it checks for real external power, so the dust can no longer
  feed the gate's own output back in as an input.

Internal 1.0.35
FEATURES
- The Creative Keycard now opens the scanner console directly on sneak + right-click, with no
  security code and even when the scanner has no bound doors.
- The Redstone Gate now has a screen, opened by sneak + right-clicking it with a Biometric
  Operator Keycard or the Creative Keycard. It uses the scanner's red page and is intentionally
  empty for now, ready for gate-specific controls.
- Wireless events now keep the gate powered for a full 20 ticks using an absolute expiry, so the
  pulse cannot lose a tick depending on tile-entity update order. Further events extend it.

Internal 1.0.34
FIXES
- Fixed Redstone Relay Key binding on Keycard Scanners. The scanner right-click guard
  canceled any held item except its allow-list, and the Redstone Relay Key was missing.
- Safes no longer expose their slots to hoppers or logistics automation. Their sided
  inventory is empty and their item-handler capability exposes zero slots.

Internal 1.0.33
FIXES
- Fixed the Redstone Relay Key not starting a binding session on sneak + right-click. Vanilla
  skips block activation while sneaking, so the Redstone binding now runs from the key's
  item-use path, matching the Safe Binding Key.

Internal 1.0.32
REDSTONE NETWORK
- Both safes and the keycard scanner have a third Redstone page with scrolling and a red
  panel tint. The safe page does not show the player inventory.
- Safe event toggles: Code fail, Code success, Binding activities and Lockout on the code
  safe; Scan fail, Scan success, Match holder fail, Match holder success and Lockout on the
  biometric safe.
- Scanner event toggles: Scan fail, Scan success, Match holder fail, Match holder success,
  Private key fail, Private key success, Biometric fail, Biometric success and Lockout.
- Event toggles are off by default. Enabled events pulse every linked Redstone Gate for 20
  ticks.
- Sneak + right-click a safe or scanner with the Redstone Relay Key to start/finish binding,
  then sneak + right-click a Redstone Gate to link or unlink it. Devices and gates can be
  linked many-to-many, in the same dimension, with no range limit.
- Breaking a safe, scanner or gate clears its reciprocal links. Existing safe-door,
  scanner-door, keypad and safe-binding links are untouched.

Internal 1.0.31
REDSTONE
- Normal and locked doors now both respond to redstone. Security doors still require a
  keycard scanner or the Creative Keycard, and lockdown still blocks redstone edges.
- Added the Redstone Relay Key. It has a red menu name and the tooltip "Allows Keypads,
  Keycard Scanners, and Safes to be bound to the Redstone Gate". The binding logic is not
  implemented yet.
- Added the Redstone Gate. It has a red menu name, starts off, switches to its on texture
  while receiving redstone, and emits a full-strength signal while on. The bound-activity
  logic is not implemented yet.

Internal 1.0.30
SAFE BINDING
- The Safe Binding Key now has a green name and lists its sneak + right-click controls in the
  tooltip. Sneak right-click a safe to start or finish a binding session, then sneak right-click
  closed doors to link or unlink them.
- A safe can link several doors. A door belongs to at most one safe, and can still be controlled
  by its keypad or scanner; those bindings are left untouched.
- Both safes have a Binding Activities toggle on the options page. When on, the safe's lockout
  closes every linked door once. Turning it off pauses linking and the lockout-door response
  without deleting existing links. Breaking a safe or door clears the link.

Internal 1.0.29
SAFES
- Code Safe: a 1x1x1 steel safe with a keypad front. The first accepted 1-6 digit code becomes
  the safe's code; later entries must match. There is no owner restriction, so anyone who knows
  the code can open it.
- The safe container has 27 slots and a second page with Lockout mode and Reset code. Lockout
  mode stops code entry for five minutes after three wrong codes; Reset code clears the code so
  the next entry sets a new one.
- Biometric Safe: the same shell and 27-slot container, opened by a bound Biometric Operator
  Keycard or the Creative Keycard. Its second page has Match user and Lockout mode.
- Both safes save their contents and settings, drop their inventory when broken, and show full
  item names and NBT tooltip lines in the container.
- The Creative Keycard opens both safes and every scanner directly.

CARDS
- SCP Level 1-6 access keycards, with Level 1-6 clearance tooltips.
- Googa security keycard, with the tooltip Security is goog and a gold name.
- The Biometric Operator Keycard lists its stored private keys in the tooltip.

FIXES
- The Biometric Relay Key now records the player UUID and name on dedicated servers. The old
  right-click check called a client-only ray trace and crashed the server.
- Operator Keycard scanner lookup uses the same server-safe ray trace.

Internal 1.0.28
Everything below is new since the 1.0.26 CurseForge release. The 1.0.26 jar contained
the doors, keypad and screwdriver only; 1.0.28 added the full keycard access-control layer
and the Documents Folder.

KEYCARD ACCESS CONTROL
- Keycard Scanner: wall-mounted reader with an LCD, security stripe and green/yellow/red
  lenses. Bind up to nine closed doors within 32 blocks using the screwdriver; bound
  doors close again after ten seconds. Cards only open a scanner when they carry one of
  its assigned private keys, and the Creative Keycard opens everything.
- Keycard Programmer: desk console with a card slot, live screen and three GUI pages.
  Bind Relay Keys to Operator Keycards and RFID cards, recolour cards with seven colour
  options, and run the Legacy Backup Programmer with its five-stage progress bar.
- RFID cards: blank plus red, violet, green, blue, black, orange and yellow variants.
- Themed keycards: Keycard with Blue Marking, Labyrinth, Engine Room, Terminal and
  Terragroup Labs Access.
- Operator Keycard: aimed at a bound scanner, opens its security code screen; elsewhere
  it shows its private keys.
- Creative Keycard: bypasses card checks on bound doors.
- Relay Key and Biometric Relay Key: create named private keys; the biometric version
  captures the holder's identity instead.
- Biometric Keycard and Biometric Operator Keycard: carry an identity, show the owner in
  the tooltip, and work with the scanner's Match biometric holder option.
- Keycard Holder: carried 3x4 case for twelve keycards, with its own NBT storage,
  empty-slot ghosts and shift-click transfer.
- Keycard Viewer: sneak-right-click a card to read every private key stored on it.
- Security door variants: fourteen doors now have a _security version that only a
  scanner (or the Creative Keycard) can open. The two silo hatches have no security
  variant.
- Keypads can bind and drive locked doors; security doors stay off limits, and a door is
  never driven by both a keypad and a scanner.

SCANNER CONTROL
- Security code screen: set a 1-6 digit code with one entry; later visits repeat it.
  Correct and wrong codes show SUCCESS!!! / FAILED!!! cards.
- Key assignment screen: ASSIGNED KEYS on the left, NON-ASSIGNED KEYS from the held
  Operator Keycard on the right, with click-to-move rows and wheel scrolling.
- Options: Match biometric holder, Lockdown mode, Lockout mode, Ignore private keys,
  Ignore biometric IDs, Override door locks and Force close.
- Lockdown closes every bound door and refuses cards, codes, keypads and redstone until
  it is lifted.
- Lockout shuts the reader for five minutes after three bad cards or codes; the
  Biometric Operator Keycard can still reach the code screen.
- Scanner audio: button3 on insert/success, button8 on denial and a looping bell1 while
  scanning.

DOCUMENTS FOLDER
- New carried folder item with a three-layer paper model.
- Right-click opens a twenty-page editor styled as an open manila folder in the item's
  tan, grey and dark-red palette.
- Typed caret with click-to-place, arrows, Home/End, Delete/Backspace, Ctrl+V paste and
  word wrap.
- Enter starts a new line; press it twice for a blank paragraph gap.
- Bottom index tabs jump to any page; arrows, Page Up/Down and the mouse wheel also flip
  pages.
- Auto-saves on close, with no signing step. Pages, custom folder name and last page are
  stored in NBT and synchronised to the server.
- Reopens on the page you closed on.
- Top-right title is editable: click to rename, Enter saves, Esc cancels, clearing
  restores the default name.
- The editor screen is scaled up 1.5x, with a fit guard for smaller windows.
- Tooltip shows the number of pages written.

FIXES
- Fixed multiplayer access holes and kept scanner/keycard state in sync.
- Tightened keypad/scanner access tiers and restored keypad control of locked doors.
- Fixed keypad binding, reset scope, model caching and collision-box clipping.
- Door lighting and collision fixes: each side lights from its own room, glass QE doors
  pass light, the opened vault panel is solid, cargo doors opt out of light sealing, and
  doors stay lit when a block is placed against them.
- Fixed scanner and programmer item models and held transforms; programmer tooltips stay
  above JEI and keep their light rig.
- Halved the programmer backup loop volume.
- Added keypad success and failure sounds.
- Added item tooltips and card name colours.
- Version reset to 1.0.28 for the previous release (the CurseForge build before it: 1.0.26).
