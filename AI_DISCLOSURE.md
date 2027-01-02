# AI Assistance Disclosure

This file records how AI assistance was used in this repository, so users, pack maintainers and
downstream redistributors can judge the contribution.

## Tool and model

- **Agent:** OpenCode coding agent
- **Model:** DeepSeek V4.1 Flash
- **Session:** supervised by the repository owner, Kyron04

## Scope of AI assistance

AI assistance was used for the **new, non-ported NTM Doors content and the native security logic**.
It was not used to create the HBM-ported doors, the NTM CE concrete set, the HL1 Blacks or the
HL Blocks assets.

### AI-assisted content

- The new, non-ported doors: Test Door, Blast Shutter, Office Doors (single, 2x2 double and 3x3
  double), Porthole Window Doors (single, 2x2 double and 3x3 double), Hangar Door, Roller Curtin,
  Security Door, Facility Door, Bank Vault
  Door, Shroud Tech Artificial Gateway, Hidden Door and Barred Gate. The Porthole Window Door template was modeled
  in the standalone preview workspace, transferred to Blockbench for review
  (`ntmdoors-preview/kitchen-doors-blockbench/`), then converted to runtime assets by
  `source-art/porthole-doors/build_porthole_doors.ps1`: the three OBJ models reuse the matching
  office-door Frame groups and add generated porthole leaves, and the shared 64x128 atlas keeps
  the office-door frame texture regions with generated leaf swatches. The doors reuse the office
  door collision, 30-tick swing pivots and `door_latch` sounds. This
  covers their block/item code, models, textures and colour variants, animation, collision, recipes
  and registration, including the gateway's client-side ring/field activation effect and
  walk-through Stasis transit. The Hidden Door is a 1x2x1 hinged door with brown body, dark-grey
  subtle-noise front/door and silver hinges converted from its Blockbench source
  (`source-art/hidden-door/`). Its item tooltip, sneak + right-click front-face block-texture
  camouflage (block registry name + metadata persisted in tile-entity NBT and synced for
  rendering), static frame-strip / moving leaf-front overlay groups and renderer hooks are also
  included; a recipe is not made yet. The Barred Gate is a 1x2x1 swinging barred door with a thin
  near-black leaf: 1 px perimeter frame, 4x4 lattice of intersecting bars, solid right-side plate
  with four bolts and a small recessed keyhole, and two left-side hinge barrels. Its whole leaf
  swings 90 degrees inward around the left hinge axis with its supplied open/close audio cue
  (`steal-bar-door-close.mp3`, trimmed and converted to `door_barred_gate.ogg`); the `Leaf` and `Keyhole`
  groups share the hinge animation, with the recessed keyhole on its own solid near-black texture
  (`source-art/barred-gate/`). Its normal, locked and security forms are registered in
  `DoorDecls.NEWEST` order after the Hidden Door so existing numeric IDs keep their positions, and
  a recipe is not made yet.
- The Barred Fence set: static `BlockBarredFence` / `ItemBarredFence` / render-anchor
  `TileEntityBarredFence`, `RenderBarredFence` and `RenderBarredFenceItem` code, collision and
  placement for the straight panel, inner corner and outer corner; static OBJ conversion,
  per-fence item rendering, four-way facing and registration after every existing block and item.
  All three pieces are 1x2 barred fence blocks in the Barred Gate's frame-and-lattice style with the
  hinges and plate removed; the inner corner bends at the block centre and the outer corner wraps a
  block corner. Their Blockbench source, workshop exports, conversion script and README are in
  `source-art/barred-fence/`. No connectivity, redstone or door logic and no recipes are added.
- The Chain Link Fence Gate: `DoorDecls.CHAIN_LINK_FENCE_GATE` (display name Chain Link Fence
  Gate), runtime OBJ/texture conversion, and `DoorDecls.LATEST` / `ModContent.LATEST_DOORS`
  ordered registration after the barred fence blocks so existing IDs stay put. The 1x2x1 swinging
  gate has a round tubular dark silver steel frame, round middle crossbar, flat inner tension bars,
  fine woven diamond chain-link lattice with knuckle loops, and two left-side hinge barrels; it
  spins 90 degrees inward on its panel-plane hinge axis with the same 30-tick animation and
  centred placement as the Barred Gate; the shared short `door_chain_link_gate` cue
  (trimmed from the Portal 2 public library recording `ol12chainlinkopen.wav` in
  `source-art/chain-link-gate-audio/`) starts with both opening and closing. The model was authored in the preview workshop and refined against a
  public Fence Depot temporary chain-link gate product
  reference. Its Blockbench source, workshop OBJ export, 16x16 dark silver noise map, preview
  captures and conversion script are in `source-art/chain-link-fence-gate/`. Normal, locked and
  security forms are included; no crafting recipe is added.
- The 3 by 1 Chain Link Fence Gate: `DoorDecls.CHAIN_LINK_FENCE_GATE_3X1` (display name 3 by 1
  Chain Link Fence Gate), a three-block-tall version of the gate for the big fence sets, with
  runtime OBJ conversion and `DoorDecls.AFTER_FENCES` / `ModContent.AFTER_FENCE_DOORS` ordered
  registration after every earlier block and item so existing IDs stay put. It extends the same
  round tubular dark silver frame, flat inner tension bars, fine woven diamond lattice with knuckle
  loops and left-side hinge barrels to 48 px tall, with two round middle crossbars and three hinge
  barrels. It spins 90 degrees inward on its panel-plane hinge axis with the same 30-tick timing
  and the same short `door_chain_link_gate` rattle cue as the 1x2 gate. Its workshop source, export,
  preview capture, converter and README are in `source-art/chain-link-fence-gate-3x1/`. Normal,
  locked and security forms are included; no crafting recipe is added. The shared cue's
  source, third-party Valve/Portal 2 license note and converter are documented in
  `source-art/chain-link-gate-audio/`.
- Linked double gates: both Chain Link Fence Gate declarations opt into `linkAdjacent()` and
  `mirrorLinkedHinges()`; `TileEntityDoorGeneric.isMirroredLeaf()` pairs each contiguous
  same-facing row along the model width axis from its negative end, mirrors the first leaf of every
  pair and leaves the second and any odd leftover on the normal hinge. The renderer (`RenderDoor`),
  collision/selection (`DoorDecl`, `DoorGeometry`, `TileEntityDoorGeneric`, `BlockDoorGeneric`) and
  placement guard mirror the moving boxes across the model YZ plane, and the shared click, redstone
  and system request paths move the linked row together.
- The Chain Link Fence set: static `BlockChainLinkFence` / `ItemChainLinkFence` / render-anchor
  `TileEntityChainLinkFence`, `RenderChainLinkFence` and `RenderChainLinkFenceItem` code, thin
  collision/placement for the straight panel, inner corner and outer corner, preview-workshop
  geometry and OBJ conversion, per-fence 3D item rendering, four-way facing and registration after
  every existing block and item. Same round-tube/tension-bar/woven chain-link design as the Chain
  Link Fence Gate with the middle bar and hinges removed; corners follow the Barred Fence
  inner/outer layout. Preview source snapshot, workshop exports, texture, conversion script and
  README are in `source-art/chain-link-fence/`. Two extra straight 1x2 variants with a round 1 px
  diagonal beam across the face — Chain Link Fence Left Beam (`chain_link_fence_1_by_2_left_beam`,
  top-left to bottom-right) and Chain Link Fence Right Beam (`chain_link_fence_1_by_2_right_beam`,
  bottom-left to top-right) — are included in the same classes, preview source and converter. The
  wide 1 by 2 set adds `BlockChainLinkFenceWide` / `ItemChainLinkFenceWide` with three static
  2-across x 1-tall panels — 1 by 2 Chain Link Fence (`chain_link_fence_wide`), 1 by 2 Chain Link
  Fence (Left Beam) (`chain_link_fence_wide_left_beam`) and 1 by 2 Chain Link Fence (Right Beam)
  (`chain_link_fence_wide_right_beam`) — reusing the `TileEntityChainLinkFence` anchor,
  `RenderChainLinkFence` and `RenderChainLinkFenceItem`, with thin per-cell collision, four-way
  facing and registration after the other chain-link fences. The 2 by 2 set adds
  `BlockChainLinkFence2x2` / `ItemChainLinkFence2x2` with three static 2-across x 2-tall panels —
  2 by 2 Chain Link Fence (`chain_link_fence_2x2`), 2 by 2 Chain Link Fence (Left Beam)
  (`chain_link_fence_2x2_left_beam`) and 2 by 2 Chain Link Fence (Right Beam)
  (`chain_link_fence_2x2_right_beam`) — with four-cell placement, thin per-cell collision,
  four-way facing, shared anchor tile entity/renderers and registration after the wide fences. The
  1 by 2 corners add `BlockChainLinkFenceWideCorner` / `ItemChainLinkFenceWideCorner` for
  1 by 2 Chain Link Fence Inner Corner (`chain_link_fence_wide_inner_corner`) and 1 by 2 Chain Link
  Fence Outer Corner (`chain_link_fence_wide_outer_corner`): single-cell, one-block-tall corner
  geometry matching the wide panels, with four-way facing, thin arm collision and registration
  after every older block and item. The 3 by 3 set adds `BlockChainLinkFence3x3` /
  `ItemChainLinkFence3x3` and the `TileEntityChainLinkFencePart` core-link tile entity for
  3 by 3 Chain Link Fence (`chain_link_fence_3x3`), its Left Beam (`_left_beam`) and Right Beam
  (`_right_beam`) forms, and 3 by 3 Chain Link Fence Inner Corner (`_inner_corner`) and Outer
  Corner (`_outer_corner`), covering whole-panel (nine-cell) and corner-column (three-cell)
  placement, core/dummy states, thin per-cell collision, four-way facing and registration after
  every older block and item. The 3 by 1 set reuses the same classes and `Shape.COLUMN` footprint
  for 3 by 1 Chain Link Fence (`chain_link_fence_3x1`), 3 by 1 Chain Link Fence (Left Beam)
  (`chain_link_fence_3x1_left_beam`) and 3 by 1 Chain Link Fence (Right Beam)
  (`chain_link_fence_3x1_right_beam`): one block wide, three blocks tall static panels placed as
  three-cell columns, registered after the 3 by 1 gate. The T junction and four-way junction pieces
  add `Kind.T_JUNCTION` / `Kind.FOUR_WAY_JUNCTION` to `BlockChainLinkFenceWideCorner`,
  `BlockChainLinkFence` and `BlockChainLinkFence3x3` (with `Shape.JUNCTION` for the three stacked
  cells), preview-workshop arm geometry built from each height's corner arm pattern, workshop
  exports, runtime OBJs, item placement, creative-tab listing and registration after every older
  fence and gate. No connectivity, redstone, door or recipe logic is added for the fences.
  Partner and dummy cell removal in the chain-link fences now notifies neighbours so safety signs
  mounted on any fence cell drop with the piece; signs mount wall-style on any static chain-link
  fence cell through `ChainLinkFenceSupport`, which derives the flush plate inset from the fence
  piece's per-cell bounds, while barred fences and fence gates remain excluded.
- The Black Mesa Approved Armor Cage (`black_mesa_approved_armor_cage`), its wall-mounted variant
  Black Mesa Approved Armor Cage (Wall Mount) (`black_mesa_approved_armor_cage_wall_mount`) and the
  Armor Cage Ramp (`armor_cage_ramp`): `BlockArmorCage`, `BlockArmorCageWall`, `BlockArmorCageRamp`,
  `ItemArmorCage`, `ItemArmorCageRamp`, `TileEntityArmorCage`,
  `TileEntityArmorCagePart`, `RenderArmorCage` and `RenderArmorCageItem`; CORE/DUMMY one-click
  placement and whole-structure dismantle, four-way facing, cage tooltip, creative-tab ordering
  and appended registration; wall-mount footprint geometry in `BlockArmorCage` (shared 3x5x2 cell
  set and per-cell collision bands) and shared `ItemArmorCage` placement for both cage variants
  (the wall mount can be placed anywhere, with no backing-wall requirement); the wall runtime OBJ
  is built by
  `source-art/armor-cage/build_armor_cage_wall_obj.ps1` (clip at z = +0.48, flat green back plate
  at z = +0.50 with dark-green liner face, rear glass arc clipped into fixed left/right side glass
  panels, rear fittings shifted forward, front geometry and front-panel groups preserved);
  circular-band collision and selection for the 3x3x5 cage,
  open-chamber collision and the locked-by-default access control added to the existing cage
  code (placer ownership, screwdriver-bound keypad codes, screwdriver-bound keycard scanners with
  toggle scans and no auto-close, keypad/scanner exclusivity and shared 9-target limit, owner-only
  Redstone Monocle toggle and Redstone Gate link, Breaker Relay Key support, direct right-click
  toggle by Creative Keycards / themed creative cards (bypassing the cage lock and scanner
  lockdown), the single soft ceiling lamp (block light level 9 from the
  centre cell above the stand) and the functional armor stand on the open cage's floor pad with
  vanilla armor-layer rendering, sync and drop handling), uniform client glass animation across
  the three front panels (wide centre panel replacing the removed centre stay), the 3 s open/close
  cues edited from the existing sliding-door audio by
  `source-art/armor-cage/audio/build_armor_cage_audio.ps1`, staircase/lip collision for the 1x2x2
  ramp; core-link syncing for dummy cells; height-trimmed Blockbench-to-mod conversion of the
  preview workshop armour cage (raw workshop export, converter, runtime OBJ models including the
  wall mount, separate front-panel groups and 13 generated 16x16 palette textures in
  `source-art/armor-cage/`); and the disposable-server verification command and script (19
  checks, including the wall mount's placement, footprint, collision/light, toggle and breaker
  behavior). No energy, GUI, recipe, direct cage redstone
  power or Redstone Activities toggle pages are added, and the ramp stays independent.
- The native security logic and devices: keycards, biometric identity cards, keycard programmers,
  keycard scanners, keypads, safes, monitors and terminals, motion sensors, Redstone Gates, relay
  keys, the Emancipation Grill, the Security Shroud, the Cognitive Dampener, the Thermite Charge,
  the Documents Folder and the Notepad. This covers their GUIs, packets, NBT, ownership and access
  checks, recipes and integration.
- The Cognitive Dampener's Chaos effect: the countdown and death handling, the custom status icon
  wiring, and the red HUD tint. The 16x16 Chaos sprite itself was supplied by the repository owner.
- The Amnestic Pills item, model wiring and tooltip; the instant consumption and stack-size logic;
  the Amnestisised potion and its dampener-immunity checks; the two-line dampener entry message;
  and the immediate removal of active dampener effects. The 16x16 item and status sprites were
  supplied by the repository owner.
- KYN's Keycard subclass, model wiring and tooltip; it reuses the Creative Keycard logic. The
  16x16 sprite was supplied by the repository owner.
- The Keycard Reverse Engineering Station: block, item, tooltip, tile entity, renderer including
  its buttonless body and green message screen, model/item wiring and registration, container and
  GUI with upload, scrolling extracted-key list, row selection and Bind onto a fresh Relay Key
  with the Engineered name prefix, plus its dark and icon textures derived deterministically from
  the Keycard Programmer textures by
  `source-art/keycard-reverse-engineering-station/generate_textures.ps1`.
- The Extraction Relay Key: item, tooltip, Undefined Relay Key picker exclusion, 30-second
  player-bound extraction timer, 6-block range check, cancellation and key return, start, loop,
  completion and cancellation audio cues using existing project sounds, and extraction support on
  the scanner, motion sensor, cognitive dampeners and emancipation grill. The 16x16 sprite was
  supplied by the repository owner.
- The Wraith Helmet: plain armor scaffold item sharing the Security Shroud material's configured
  durability and helmet protection, registration, creative-tab wiring, shared head-model renderer
  reuse, Blockbench-to-OBJ conversion script, and placeholder armor-layer atlas built from the
  Blockbench model's baked near-black grey, vibrant orange and charcoal textures by
  `source-art/wraith-helmet/generate_placeholder_textures.ps1`. The 16x16 item icon is the
  repository owner's Pixilart edit of the supplied Security Shroud Helmet sprite. The blocky
  helmet cube model was authored in the standalone preview workshop and converted to Blockbench
  before this pass.
- The Wraith Chestplate: plain armor scaffold item sharing the Security Shroud material's configured
  durability and chestplate protection, registration, creative-tab wiring, shared chestplate-model
  renderer reuse, Blockbench-to-OBJ conversion script, and armor-layer atlas baked from the
  Blockbench model's six embedded 128x128 textures by
  `source-art/wraith-chestplate/bbmodel_to_mod_obj.ps1`. The 16x16 item sprite was supplied by the
  repository owner. The blocky chestplate cube model was authored in the standalone preview
  workshop, adjusted in Blockbench by the repository owner, and converted to the runtime OBJ
  before this pass; no gameplay logic is added.
- The Wraith Leggings: plain armor scaffold item sharing the Security Shroud material's configured
  durability and leggings protection, registration, creative-tab wiring, and the temporary
  default-model worn placeholder layer built from the supplied 16x16 item sprite by
  `source-art/wraith-leggings/generate_placeholder_layer.ps1`. A custom leggings model is not made
  yet; the 16x16 item sprite was supplied by the repository owner.
- The Wraith Boots: plain armor scaffold item sharing the Security Shroud material's configured
  durability and boots protection, registration, creative-tab wiring, and the temporary
  default-model worn placeholder layer built from the supplied 16x16 item sprite by
  `source-art/wraith-boots/generate_placeholder_layer.ps1`, completing the four Wraith armor
  items. A custom boots model is not made yet; the 16x16 item sprite was supplied by the
  repository owner.
- All four Wraith armor items share `WraithArmor`: a custom `IRarity` (gold colour) returned from
  `getForgeRarity` plus a gold `getItemStackDisplayName` prefix, so their item names and tooltip
  titles render in orange.
- The Vent door: the 1x1x1 vent blockout, Blockbench project, flat-grey grille and dark matte
  housing textures, runtime OBJ conversion (`Vent_Frame` static frame and `Vent_Grille` hinged
  seven-louver grille),
  door declaration with a 90-degree outward hinge animation, wall/floor/ceiling mount states with
  persisted metadata, oriented collision/selection and placement-guard geometry,
  normal/locked/security registration and `Pretty sus` tooltip. Its `door_vent` open/close cue is
  an edited 0.9 s derivative of the HBM-derived Water Door lever cue `door_lever.ogg`, built by
  `source-art/vent/audio/build_vent_audio.ps1` and registered last so existing sound IDs stay put.
  The static **Deco Vent** block (`vent_deco`) is generated by the same converter from the same
  source OBJ with the four hinge objects omitted, with original block/collision/orientation logic,
  static TESR and 3D item renderer, and is appended after the Vent door forms at the bottom of the
  creative tab. The original vent design brief and review direction were supplied by the repository
  owner.
- The QE Sliding Door (3x3): the existing HBM-derived 2x2 QE sliding door OBJ scaled 1.5x on its
  width and height by `source-art/qe-sliding-door-3x3/build_qe_3x3_model.ps1`, reusing the existing
  QE door textures (default and white). Its declaration scales the footprint, collision, model
  offset and panel travel to 3x3 and registers the normal, locked and security forms after the Deco
  Vent; no new third-party asset was added.
- The Hangar Door (`hangar_door`): the approved 27x14 telescoping hangar template from the
  standalone preview workspace converted to a 27-group runtime OBJ and seven per-group textures by
  `source-art/hangar-door/build_hangar_door.ps1` (16x16 frame, trim, leaf frame, track, roller and
  axle tiles plus a 64x64 ribbed leaf sheet). The grey portal frame has a 25x12 opening, raised
  darker top/side trim and three depth tracks; six light warm-grey 2x2-grid leaves sit three per
  side, with the outer pair fixed, the middle pair sliding one leaf width and the centre pair two
  leaf widths inside the frame. The centre pair moves first (open fraction 0-0.5) and the middle
  pair second (0.5-1) over 120 ticks, and closing reverses the timeline. Static frame/outer-leaf
  collision and selection boxes plus four moving boxes follow the animation. Normal, locked and
  security forms are appended after the Porthole Window Doors through `DoorDecls.AFTER_SIGNS`.
  The shared HBM-derived garage movement loop and stop cues are used as placeholders; no dedicated
  hangar control logic, custom audio or crafting recipe is added yet.
- The Roller Curtin (`roller_curtin`): the tile-door template approved in the standalone preview
  workspace, ported to the mod as a runtime-generated model (`RollerCurtinGeometry`) for any whole
  width and height from 3x3 to 12x12 instead of a shipped OBJ, plus deterministic 16x16
  saddle-noise textures generated by `source-art/roller-curtin/build_roller_curtin.ps1` (default
  0x85949E body 133/148/158, lip 147/161/171, frame 115/131/143, fascia 129/144/155, gasket
  26/30/34, handle 60/68/76, plus red, yellow, blue, green, black and orange screwdriver skins
  whose painted body/lip/frame/fascia tiles apply the same offsets around each skin base colour).
  The base 3x3 door rolls its curtain up into the header over 70 ticks, clipped at the header
  underside, travelling by the curtain opening height so the bottom rail with the pull handle comes to rest
  directly under the header at the top of the frame; static frame boxes and one moving curtain
  box follow the animation, and the shared HBM-derived garage loop and stop cues are used as
  placeholders. Using another Roller Curtin item on the outer half-block band of the left, right
  or top edge grows the door by one column or row; the growth
  logic, the per-instance size stored in tile-entity NBT/sync, the dynamic footprint/collision
  hooks, the modular frame, re-centred handle, uniformly rescaled slats and the screwdriver skin
  cycling are original NTM Doors code. Normal, locked and security forms are appended after the
  Hangar Door through `DoorDecls.AFTER_SIGNS`; no dedicated audio or crafting recipe is added yet.
- The Security Door family (`security_door`, `security_door_double`,
  `security_door_double_3x3`): the approved Black Mesa-style SECURITY sliding-door template from
  the standalone preview workspace ported to the mod and extended to double doors.
  `source-art/security-door/build_security_door.ps1` generates the 12-group single runtime OBJ
  (nine frame boxes, the leaf rim and two textured leaf faces: 60 quads / 120 triangles), the two
  15-group double runtime OBJs (each adds a second leaf, two extra textured faces and four rim
  quads: 66 quads / 132 triangles) and four 16x16 noise tiles, rotating the preview 180 degrees
  about Y into door-local space. The single footprint is just `footprint(0, 0, 0, 1, 0, 0)` and
  the leaf slides 0.83 blocks to the viewer's right (local -X) over 30 ticks, clipped at
  x = -0.415, with three static casing boxes and one clipped moving box; there is no dummy pocket
  cell, so blocks can be placed directly on the right. The 2x2 double uses
  `footprint(0, 1, 0, 1, 0, 0)`: two leaves meet at the centre and slide apart 0.915 blocks each
  (left leaf +X, right leaf -X) with one moving box each and `.clipX(-0.415, 1.415)`. The 3x3
  double is the 2x2 layout scaled 1.5x and shifted +0.25 in x (`footprint(0, 2, 0, 2, 0, 0)`,
  outward travel 1.3725, `.clipX(-0.3725, 2.3725)`). `DoorDecl.partTextureOpen(...)` /
  `openPartTextures` and the `RenderDoor.drawParts` state check swap the keypad leaf (the left
  leaf's front and back faces) to its green-LED faces once opening; the right leaf has no keypad
  and keeps its plain faces in both states, and `ClientProxy.logMissingAssets` checks the open
  textures. The double doors keep only one keypad per face: the viewer's left leaf carries it on
  both sides, while the right leaf uses plain no-keypad copies. All double faces have the six
  inner-edge bolts painted out with clean metal patches, and the left leaf's back plus the
  right leaf's front use mirrored copies with the wordmark band kept readable. The script writes
  the `security_door_face_double*.png` (keypad left, right-edge bolts removed),
  `security_door_face_double_mirror*.png` (mirrored, keypad right),
  `security_door_face_double_plain.png` (keypad removed, original orientation) and
  `security_door_face_double_mirror_plain.png` (keypad removed, mirrored) files. The single and
  double models, static casing boxes and moving-leaf boxes are shifted -0.288 blocks in Z (0.182
  for the 3x3) through `DoorDecl.modelOffset` and matching static box Z values, so the casing front
  sits on the side of the cell nearest the player like a vanilla door. Normal, locked
  and security forms are appended after Roller Curtin through `DoorDecls.AFTER_SIGNS` in single,
  double, 3x3 order; shared sliding-door cues are placeholders and no crafting recipe is added.
  The closed and open 256x512 door-face textures are decoded Black Mesa game textures
  (`metal/metal_security_doorb.vtf` and `metal/metal_security_doorb_open.vtf`) and their six
  double/mirror/plain derivations are third-party assets documented in `NOTICE`, `CREDITS.md`
  and `docs/licensing.md`, not original GPL-3.0 assets. The Blockbench review project in
  `ntmdoors-preview/security-door-blockbench/` covers the single 1x2 template.
- The Facility Door family (`facility_door`, `facility_door_double`,
  `facility_door_double_3x3`): a single-leaf swing-door template modeled in the preview
  workshop (`ntmdoors-preview/model.js`, snapshot in
  `source-art/facility-door/preview_model.js` and preview capture in
  `source-art/facility-door/preview.png`) from a corridor reference photo. Every material is a
  16x16 procedural tile (painted door leaf, satin casing/lip/trim steel, smooth-noise kick
  plate steel, rubber, clear cutout glass), packed by
  `source-art/facility-door/build_facility_door.ps1` into eight 64x32 atlases with the 16x16
  tile coordinates: the default `facility_door.png` keeps the warm off-white painted leaf
  (RGB 245/242/233, seed `0x40a17e1`, subtle grain and faint vertical brush), and the
  `_grey_blue`, `_red`, `_yellow`, `_blue`, `_green`, `_black` and `_orange` copies recolour only
  the painted leaf tile to the seven Roller Curtin saddle-noise colours (seed `0xC051`, +/-2;
  each alternate paint tile is pixel-identical to the matching `roller_curtin*_body.png`). The
  painted tile swaps only its colours and noise; the model geometry is identical across the eight
  atlases. The script emits the three runtime OBJs from the same generator: a 1x2 single leaf
  (`Frame` + `Door`, 39 + 67 visible quads = 212 triangles), a 2x2 double (`Frame` + `DoorRight`
  + `DoorLeft`, each leaf adding a 10-quad dark rubber meeting seal plus two thin glass rim
  strips: 193 quads = 386 triangles) and a 3x3 double that
  uniformly scales the 2x2 layout 1.5x. Model space matches the office doors (origin at the
  bottom centre of the core cell, front facing -Z); leaves use the standard right/left hinge
  pivots (+0.395, +/-0.90, +/-1.35) and y bounds (0.02..1.88, or 0.03..2.82 at 3x3) so they plug
  into the existing `officeDoorSingle` / `officeDoorDouble` / `officeDoorScaled` helpers for
  footprint, collision, 30-tick swing timing, `door_latch` cues and the seven alternate atlas
  variants passed through `applySkins` (skin 0 stays the default off-white atlas; the Screwdriver
  cycles all eight atlases through the existing door skin code). Hand opens swing away from the
  player's side through `DoorDecl.swingAwayFromOpener` / `TileEntityDoorGeneric.isSwingReversed()`:
  collision, selection, rendering and the placement guard negate the animated rotation for the
  active stroke, non-player controls keep the default direction, and the 3x3 footprint reserves
  one extra back clearance cell (legacy 3x3 doors fill missing air back cells on load).
  The stainless casing carries a stepped inner lip and dark rubber gasket around the leaf gap;
  each leaf has a painted face cut around the vision panel, smooth-noise steel kick plates with
  folded top lips (seed `0x5ee1a11`, +/-3, no row bands), a narrow clear glass vision panel near
  the latch edge with satin trim and rubber gasket, and no handles or screws. The clear glass
  tile is a binary cutout with a fully transparent field and opaque pale side columns only; two
  thin model rim strips at the top and bottom of the pane (one-sixteenth of the pane width tall,
  sampling the left column) make all four rims the same world thickness so the runtime door
  renderer's cutout-alpha pass shows the room through the pane and both mirrored leaves read
  identically. Normal, locked and
  security forms are appended after the Security Door family through `DoorDecls.AFTER_SIGNS` in
  single, double, 3x3 order; no crafting recipe is added. The original reference image was used
  for visual guidance only; all geometry and textures are original NTM Doors work.
- Reinforced Glass (legacy registry and asset name `bulletproof_glass`): the 1x1x1 decorative
  security-glass model
  from `ntmdoors-preview/model.js` (12 black frame beams and six transparent wire-grid preview
  panes) ported to a basic static `BlockBulletproofGlass` with a 64x64 RGBA wire-grid glass
  texture (uniform opaque 1 px grid lines, no node squares) and 16x16 dark-grain frame texture
  generated from the preview canvases, with grid lines at cell starts so the pattern tiles
  seamlessly. Rendering uses a dynamic client model (`BulletproofGlassModel`, installed on
  `ModelBakeEvent`) that draws six thin glass faces and 12 full-length frame beams; the item uses
  a separate full model (glass element first, then the 12 opaque beams). `BlockBulletproofGlass`
  uses an `ExtendedBlockState` with one unlisted connection property (18 bits: six face neighbours
  plus 12 edge diagonals marking non-air diagonal cells; metadata stays 0). Connected glass omits
  shared glass faces so a wall is one continuous sheet with no internal faces; each glass face is
  cropped 1 px inside the edges where outer beams are present so translucent glass never covers a
  beam face in the same plane. Beams sit on
  outer creases plus concave vertical corners (two horizontal glass neighbours and an open
  diagonal cell). The inner vertical post sits in that open diagonal cell where only the block
  diagonally opposite the open cell qualifies, so it is visible at the corner and meets
  neighbouring outer rails; horizontal concave creases get no inner beam (avoiding short stubs at
  stepped/offset corners) and solid glass interiors stay beam-free. Provisional hardness 5.0 and base blast
  resistance 30.0,
  light opacity 0, neighbour-brightness sampling enabled, and a nominal `CUTOUT` render layer whose
  `canRenderInLayer` only admits `TRANSLUCENT` (the GregTech tempered-glass setup, which also keeps
  held-item depth writes enabled); `shouldSideBeRendered` always returns true so neighbour-based
  face-list culling (Celeritas/Sodium-style renderers) cannot drop the inset beam and post faces.
  A UHPC-style config section is planned for later. Appended after the newest doors and items so earlier IDs stay put; no tile
  entity, GUI or recipe. Source snapshot and textures are in `source-art/bulletproof-glass/`.
  Black Mesa's `glass/unbreakable` security-office window was checked as a visual reference only;
  no Black Mesa files are included.
- Reinforced Glass Slab (`reinforced_glass_slab`): the fence/wall variant of Reinforced Glass, a
  full-height 16x16 panel 8 px thick centered in the block footprint, with listed horizontal
  `FACING` (metadata 0-3, opposite the placer's horizontal facing) stored in an
  `ExtendedBlockState` whose unlisted connection property carries fence-style horizontal
  neighbour bits, coplanar bits for same-axis horizontal and vertical neighbours, vertical seam
  bits for any slab directly above/below whatever its facing, and plane-diagonal bits set by any
  slab in each diagonal cell. `ReinforcedGlassSlabModel` (dynamic `IBakedModel`, installed on
  `ModelBakeEvent`) draws two broad wire-grid glass faces, top/bottom rails, end posts, full-height
  8 px-thick glass/rail arms toward thickness-axis slab neighbours, and at concave coplanar
  corners thin 1 px caps on both broad faces plus two full-depth reveal faces looking into the
  glass opening; slab neighbours on in-plane ends hide internal posts, perpendicular neighbours
  hide their end post at the joint, and 90 degree L corners trim the open panel end back to the
  arm's outer face; its trimmed corner face is glass-only (a full-height glass end face aligned
  with the arm's broad glass face plus top/bottom frame caps, no end post rim), so no black
  frame shows on the player's side of the formed corner. The
  main broad glass face is cut where a perpendicular arm attaches so the two panes meet cleanly
  at 90 degrees, and face UVs derive from model-space bounds so the wire grid aligns across
  trimmed panels, arms and joints. Broad glass faces are cropped to the opening inside the frame
  border (1 px at posts and rails, 4 px at a trimmed corner), leave concave-corner notches open
  for the filler caps, and the trimmed corner end face and arm faces stop at their rails and caps
  so translucent glass never covers a border or cap in the same plane. A slab directly above or
  below, whatever its thickness axis, marks a vertical seam: top/bottom rails, trimmed-corner
  rail caps and arm rails are hidden there and the glass extends to that seam, so stacked
  corners and junctions — including one where the corner slab is rotated 90 degrees relative to
  the layer below — read as one glass wall with borders only at the exposed top and bottom. A
  diagonal cell occupied by any slab, whatever its facing, closes the concave corner filler and
  its glass notch so rotated stacked corners sprout no seam caps.
  Frame boxes and corner reveal faces keep their faces toward the glass
  opening so the 8 px frame depth and back stay visible through the translucent panel and around
  corners; only faces hidden at block
  boundaries between connected pieces are omitted. Full Reinforced Glass blocks never connect to slabs. Collision/selection bounds match
  the centered 8 px panel. `shouldSideBeRendered` always returns true so renderers that cull a
  whole face direction against an opaque neighbour cannot drop the inner rail, post and corner faces. Same
  light opacity 0, neighbour-brightness sampling and nominal `CUTOUT` / translucent
  `canRenderInLayer` setup as Reinforced Glass; provisional hardness 5.0 and resistance 30.0; no tile entity, GUI or recipe.
  Block and item are appended immediately after Reinforced Glass so earlier numeric IDs stay put;
  the field texture/block model JSON uses the existing wire-grid glass and frame textures.
- The Razor Wire (`razor_wire`): an original procedural continuous 4-turn octagonal helix /
  96-flat-clip / 2-Y-frame model and two generated 16x16 textures (`source-art/razor-wire/`), the
  runtime three-group OBJ conversion (`Coil_Loops` dark helical wire, `Razor_Detail` steel clips
  and incoming Y frame, `End_Frame` outgoing Y frame), `BlockRazorWire`, `ItemRazorWire`,
  `TileEntityRazorWire`, static `RenderRazorWire` and 3D `RenderRazorWireItem`. Same-facing
  neighbours connect the wire across the shared face and the renderer hides the earlier block's
  outgoing `End_Frame`; the block has no collision box (walk-through), catches living entities
  with cobweb-style slowdown (`setInWeb`, 25% walking speed), keeps the vanilla cactus selection
  outline and deals 5.0 cactus touch damage. It also adds four-way horizontal facing, appended
  registration after the QE Sliding Door (3x3), the creative-tab entry after the Deco Vent and the
  `Razor Wire` display name. Industrial Renewal was visual reference only for the idea of a coiled
  razor-wire fence topper; no Industrial Renewal files, geometry or textures were copied or
  included. No crafting recipe is added.
- The Safety Signs (`safety_sign`): an original procedural fifteen-template ISO/ANSI-style wall
  sign family. One block id and one metadata-subtyped item carry seven header templates (WARNING,
  CAUTION, DANGER, NOTICE, MANDATORY, EMERGENCY and PROHIBITED) with fixed header words (no
  icons), approved ISO 3864-2/3864-4 and ANSI Z535 colour schemes and four body lines, followed by
  seven headerless colour templates (BLUE, YELLOW, ORANGE, GREEN, BLACK, RED and WHITE, metadata
  7-13) with no header band or word, the same rounded rim/keyline frame (black border on
  YELLOW/ORANGE/WHITE, white border on BLUE/GREEN/BLACK/RED with matching `#FFFFFF` body text) and
  six body lines, then the Room Identification Plaque (ROOM_PLAQUE, metadata 14): a two-line slim
  260x112 black plate with a 4px white rounded frame centered in the transparent 260x200 face,
  white text and a 150% default text scale. ROOM_PLAQUE has seven colour skins in the order
  BLACK (default), BLUE, YELLOW, ORANGE, GREEN, RED and WHITE, reusing the headerless templates'
  border/body/text colours; `SafetySignTemplate.getSkinCount()`, `getSkin()`, `normalizeSkin()` and
  `getFaceTextureId()` expose them, `TileEntitySafetySign` stores `skin` in NBT (default 0) and
  `cycleSkin()`, `ItemScrewdriver` sneak + right-click cycles it like door skins,
  `MessageSafetySignOpen` carries the skin byte for the editor preview, `RenderSafetySign` and
  `GuiSafetySign` select the matching skin face texture and text colour, and broken or
  pick-blocked signs drop the plain default item without NBT skin. Every line holds up to 16
  printable ASCII characters. It includes
  `SafetySignTemplate`, `SafetySignText`,
  `SafetySignLayout`, `BlockSafetySign`, `ItemSafetySign`, `TileEntitySafetySign`, `SignConfig`,
  `RenderSafetySign`, `SignBodyFont`, `GuiSafetySign`, `MessageSafetySignOpen` and
  `MessageSafetySignText`, plus the generator, single-quad flat face OBJ, face textures, the 16x16
  oak wooden standing-post texture (`post.png`), two 260x200 white alpha back-face silhouette masks
  (`back_full.png`/`back_plaque.png`), Open Sans
  Bold body glyph atlas and metrics (`body_font.png`/`body_font.txt`), 64x64 flat item icons, model
  stubs and preview sheet in `source-art/signage/`. The signs have no separate 3D frame and sit
  0.0005 block off the wall (effectively flush, with a renderer depth offset); when viewed from
  behind, only a plain primary-colour back face (a silhouette mask tinted with the template or
  skin body colour) is drawn, so mirrored face art, headers and text never show through. Standing
  signs reuse the same flat face translated up and forward onto the front of a 1x1-pixel oak
  wooden post whose top reaches 10 model pixels (0.625) inside
  the cell above a solid floor block, with selection over plate and post and separate plate/post
  collision boxes; live body text uses
  a stronger polygon offset than the face so it stays visible at long range, is drawn as alpha-tested
  per-vertex-coloured quads carrying normals aligned with the printed face (raw lighting,
  colour-material, fog, blend and texture-environment state reset/disabled) from the body glyph
  atlas instead of Minecraft's pixel font, and shares its metrics, layout and per-sign text scale
  with the editor preview. Each sign stores an optional normalized
  `textScale` preset in NBT (100 default for older saves and 150 for a new room plaque, then 115,
  130 or 150), sent in the
  existing open/save packets (56/57); the `Size` button cycles it, the server validates and syncs
  it, and both renderers centre the used lines as a group and auto-fit the scaled block inside the
  template's body panel with 2 px clearance. Placed signs use the configurable
  `ntmdoors-signs.render.RenderDistance` (default 48 blocks, 0 = unlimited) through
  `TileEntitySafetySign.getMaxRenderDistanceSquared()`; Forge's TESR dispatcher skips signs beyond
  it before any draw work, leaving their stored text and scale intact. CAUTION, MANDATORY and
  PROHIBITED faces use the rounded colored rim/keyline/header layout following the owner-supplied
  CAUTION reference.
  WARNING uses the owner-supplied high-visibility reference: a bright yellow rounded plate with a
  black keyline/header band, heavy yellow WARNING lettering and a yellow body. DANGER uses the
  owner-supplied DANGER reference: a white rounded card with a thin black outer outline, white rim,
  black inner frame/header and a white-outlined red oval carrying heavy white DANGER lettering,
  with a light body and dark player text. NOTICE uses the owner-supplied NOTICE reference with the
  same framed-card border treatment as the other signs: a white rounded card with a thin black
  outer outline, white rim and black inner frame, a MANDATORY-blue (#215E8F) rectangular header
  band inset inside the card carrying heavy white NOTICE lettering, a near-white body and dark
  player text.
  EMERGENCY uses the owner-supplied red reference: a red plate with a thin black outer outline,
  white rim, diagonal red/white caution-stripe border, heavy white EMERGENCY lettering and white
  player text underneath.
  The seven headerless faces are original procedural colour plates built by the same generator with
  no header strip, word or icon; their outer rim is the fill color, the 4px keyline is the
  contrasting border, and the inner 244x184 plate holds only live player text. The room plaque face
  is transparent above y=44 and below y=156 in the same 260x200 face, with a black `#0A0A0A`
  260x112 plate, a 4px white frame and a 244x96 inner field for two live lines; six alternate
  face textures (room_plaque_blue/yellow/orange/green/red/white.png) carry the same geometry with
  the headerless border/body colours. NBT `lines` stores two entries for the room plaque, four for
  header signs and six for headerless signs, plus `skin` for the plaque's colour skin. Packets
  56/57 still use the same IDs and carry six line slots plus the scale byte; the open packet (56)
  also carries the skin byte for the editor preview while the save packet (57) leaves skin to the
  screwdriver, and the server truncates lines to the template's two, four or six lines. The editor
  shows two plain fields for the room plaque, four for header signs and six for headerless signs,
  with Clear/Shift/Size and Cancel/Done.
  Header words, body glyphs and preview captions are rasterized at generation time from Open Sans
  Bold (and Open Sans ExtraBold for WARNING, DANGER, NOTICE and EMERGENCY), Copyright 2020 The Open
  Sans Project Authors, licensed under SIL OFL 1.1; the rasterized body glyph atlas and metrics ship
  in the jar, while the TTFs and `OFL.txt` are kept source-art-only in
  `source-art/signage/fonts/` and are not packaged in the jar. Signs mount wall-style on solid wall
  faces or any static chain-link fence cell (not fence gates), or stand on a post in the cell above
  a solid floor block when placed on a top face (or a horizontal side that cannot host a wall/fence
  sign), facing the player four ways; `BlockSafetySign.Mount` (WALL/FENCE/STANDING) is stored in
  metadata bits 2-3 so old wall/fence signs keep their mounts and missing bits read as wall-mounted.
  Standing signs pop off blank when the floor below is removed. They are editable by anyone, destroy their text,
  scale and room-plaque skin when broken and drop a blank default sign of the same template
  (without NBT skin); registration, tile entity and
  network IDs are appended after Razor Wire and no crafting recipe is added. ISO and ANSI publications and the CAUTION, WARNING, DANGER, NOTICE and EMERGENCY
  references were colour, layout and proportion references only; apart from Open Sans Bold and
  ExtraBold, no third-party images, fonts, geometry or textures are included.
- Energy system: the Energy Gate tile entity and capability bridges (optional GTCEu EU plus Forge
  Energy FE/RF, higher-voltage GT packet acceptance with average-rate throttling), Energy Relay Key
  linking/session flow, Energy Monocle blue overlay, live-reload `EnergyConfig` with malformed-edit
  rejection, device energy buffers and consumption for Grills, Compact Cognitive Dampeners and
  Armor Cages/Wall Mounts, third-party Forge Energy/GTCEu `IElectricItem` armor charging in cages,
  optional The One Probe providers, per-piece Security Shroud armor buffers, drain rules and
  numeric tooltip energy line. The Energy Relay Key texture is a blue channel swap
  of the project's existing Redstone Relay Key sprite.
- Combined configuration layout: `ModConfig` centralizes the four former root-level configs into
  `config/NTM Doors/ntmdoors.cfg` under `ntmdoors`, `ntmdoors-recipes`, `ntmdoors-void` and
  `ntmdoors-energy` sections, with one shared `Configuration` load/save pass and automatic
  value-preserving migration of legacy `config/ntmdoors*.cfg` files. `UHPCConfig` adds the
  `ntmdoors-uhpc` section for developer tuning of UHPC block and panel values, and `SignConfig`
  adds `ntmdoors-signs` for the client safety sign render distance.
- Security and device fixes: the closed-door interaction guard, the Cognitive Dampener cursor and
  option-list scrolling fixes, the Cleanroom `ResourceLocation` access fix, and the Breaker Relay
  Key ownership and reach checks.
- Repository formatting standards, asset-reference validation, housekeeping, repository audit
  and dead-code cleanup, release documentation, and the GPL-3.0 relicense and credits audit.

### Not AI-assisted

- The HBM-ported doors: vault, sliding blast, QE sliding, QE sliding panel, fire, secure access,
  sliding seal, round airlock, silo hatches, cargo, large vehicle, QE containment, blast door, water
  door and transition seal. Their models, textures, sounds, geometry, animation, timings and
  behaviour come from HBM's Nuclear Tech Mod.
- The NTM CE concrete building set: textures, block names, metadata, materials, recipes and Über
  Concrete decay.
- The HL1 Blacks and the HL Blocks assets and block definitions, which come from Neorussia's
  HL Blocks project.
- The HBM, NTM CE, Portal 2 and reference assets listed in `NOTICE`.

## What was not generated by AI

- No textures, models, sounds or other media were produced with a generative image model. The
  Emancipation Grill warning/mode sign sprites, the Aperture Science Keycard sprite, KYN's Keycard
  sprite, the Chaos status icon, the Amnestic Pills sprite, the Amnestisised status icon, the
  Extraction Relay Key sprite, the Wraith Helmet item icon (a Pixilart edit of the supplied
  Shroud Helmet sprite), the Wraith Chestplate item icon, the Wraith Leggings item icon, the
  Wraith Boots item icon and the Barred Gate open/close audio clip
  (`source-art/barred-gate/audio/steal-bar-door-close.mp3`) were supplied by the repository owner.
  The runtime `door_barred_gate.ogg` is a deterministic trim and mono Ogg conversion of that clip by
  `source-art/barred-gate/audio/convert_audio.ps1`. The Emancipation Grill field/wisp textures,
  Motion Sensor textures and Cognitive Dampener textures are deterministic procedural outputs from
  project scripts
  (`source-art/emancipation-grill/tools/FieldTextureGenerator.java`,
  `source-art/motion-sensor/scripts/generate_motion_sensor_textures.ps1` and
  `source-art/cognitive-dampener/generate_textures.ps1`). The Shroud Gateway model is deterministic
  geometry authored in Blockbench and its six textures are generated by
  `source-art/shroud-gateway/generate_textures.ps1`. The Barred Gate model is deterministic
  geometry authored in the preview workshop and converted to Blockbench, and its two original
  16x16 textures (a near-black subtle-noise map and a solid `#07090c` keyhole map) are embedded in
  `source-art/barred-gate/barred_gate.bbmodel`; its runtime OBJ is converted from the closed-pose
  workshop export by `source-art/barred-gate/workshop_obj_to_mod_obj.ps1`. The Barred Fence set's
  three models are deterministic geometry authored in the preview workshop and converted to one
  Blockbench project (`source-art/barred-fence/barred_fences.bbmodel`); their runtime OBJs are
  converted from the closed-pose workshop exports by
  `source-art/barred-fence/workshop_objs_to_mod_objs.ps1`, reusing the Barred Gate's embedded
  near-black noise texture. The Chain Link Fence Gate model is deterministic geometry authored in
  the preview workshop and converted to Blockbench (`source-art/chain-link-fence-gate/chain_link_gate.bbmodel`);
  its 16x16 dark silver noise map (base RGB 112/120/130 with +/-5 grain) is a deterministic
  project output, and its runtime OBJ is produced by
  `source-art/chain-link-fence-gate/obj_to_mod_obj.ps1`. The 3 by 1 Chain Link Fence Gate model is
  deterministic geometry authored in the preview workshop
  (`source-art/chain-link-fence-gate-3x1/workshop_model_chain_link_gate_3x1.js`); its runtime OBJ
  is produced by `source-art/chain-link-fence-gate-3x1/obj_to_mod_obj.ps1` and reuses the same
  dark silver noise texture. The shared `door_chain_link_gate.ogg` cue is a deterministic trim and
  mono Ogg conversion of `ol12chainlinkopen.wav` from the Portal 2 public sound library
  (`sourcesounds/portal2`, Valve Corporation; third-party asset) by
  `source-art/chain-link-gate-audio/convert_audio.ps1`. The Chain Link Fence set's straight,
  inner-corner, outer-corner, beam, wide 2-across x 1-tall, 2-across x 2-tall and
  3-across x 3-tall panel/corner models are deterministic geometry authored in the preview
  workshop (`source-art/chain-link-fence/workshop_model_chain_link_fences.js`); their runtime
  OBJs are produced by `source-art/chain-link-fence/workshop_objs_to_mod_objs.ps1` and share the
  same dark silver noise texture. The 3-tall x 1-wide 3 by 1 panels are also deterministic
  preview-workshop geometry in the same source and converter. The Security Door family's three
  runtime OBJs (single 12-group, 2x2 and 3x3 doubles 15-group) are deterministic geometry produced
  by `source-art/security-door/build_security_door.ps1`, and its four 16x16 casing, lip, reveal
  and leaf-rim noise tiles plus the six seam-cleaned double face images
  (`security_door_face_double.png`, `security_door_face_double_open.png`,
  `security_door_face_double_mirror.png`, `security_door_face_double_mirror_open.png`,
  `security_door_face_double_plain.png`, `security_door_face_double_mirror_plain.png`, built by
  patching clean metal over the six right-edge bolts, removing the keypad recess for the plain
  right-leaf copies, then flipping horizontally with the wordmark band kept readable) are
  deterministic outputs of the same script; the Facility Door family's three runtime OBJs and
  eight 64x32 seven-tile atlases (default off-white plus seven paint-tile recolours matching the
  Roller Curtin finishes) are deterministic outputs of
  `source-art/facility-door/build_facility_door.ps1` from the preview-workshop template snapshot
  `source-art/facility-door/preview_model.js`; the two 256x512 door-face textures
  (`security_door_face.png`, `security_door_face_open.png`) are decoded Black Mesa game textures
  (third-party assets, not AI-generated). The Reinforced Glass textures are deterministic canvas
  outputs from the preview model (64x64 RGBA wire-grid glass, 16x16 opaque dark-grain frame) and
  are shared by the Reinforced Glass Slab; Black Mesa's security-office window texture was a visual
  reference only and no Black Mesa files
  are included. The single door's Blockbench review project is
  `ntmdoors-preview/security-door-blockbench/security_door.bbmodel`. The Wraith Helmet's
  placeholder armor-layer atlas is a deterministic output of
  `source-art/wraith-helmet/generate_placeholder_textures.ps1`
  built from the three baked textures embedded in its Blockbench model, and its runtime OBJ is
  converted from the Blockbench cube source by
  `source-art/wraith-helmet/bbmodel_to_mod_obj.ps1`. The Wraith Chestplate's runtime OBJ and
  512x256 armor-layer atlas are deterministic outputs of
  `source-art/wraith-chestplate/bbmodel_to_mod_obj.ps1` built from the cube elements and six
  embedded textures in its Blockbench model; the Wraith Leggings placeholder
  armor layer is a deterministic tiling of its supplied item sprite by
  `source-art/wraith-leggings/generate_placeholder_layer.ps1`; the Wraith Boots placeholder armor
  layer is a deterministic tiling of their supplied item sprite by
  `source-art/wraith-boots/generate_placeholder_layer.ps1`. The Razor Wire model and its two 16x16
  textures are deterministic procedural outputs of `source-art/razor-wire/build_razor_wire.ps1`,
  and its runtime OBJ is produced by `source-art/razor-wire/convert_to_mod.ps1`; its preview image
  is software-rendered by `source-art/razor-wire/render_razor_wire_preview.ps1`. The HBM door
  assets, NTM CE concrete assets and HL Blocks assets are upstream or contributed assets, not
  AI-generated. The office-door
  models and textures are original NTM Doors recreations, not extracted game assets; their
  AI-assisted status is recorded in the scope above. This section only records that no generative
  image model produced the media.
- No AI co-author trailers are added to commits. Git history records the human author only.

## Human review

Kyron04 reviewed the AI-assisted new-door and security changes, built the mod with the repository's
Gradle setup, and tested the new doors, keycard/scanner/keypad/safe/monitor/motion-sensor systems,
the Emancipation Grill, the Security Shroud and the Cognitive Dampener in game and on a dedicated
server. The Shroud Tech Artificial Gateway's model, client-side activation effects and audio cues
were reviewed in game; the walk-through Stasis transit added in the same pass is build-verified and
pending in-game review. The concrete, HL Blocks, HL1 and HBM-ported door content was supplied or
ported separately and is not claimed as AI-assisted. The repository owner owns the code, can
explain it, and is responsible for supporting it.

If you redistribute this mod or a pack containing it, keep this disclosure with the sources.
