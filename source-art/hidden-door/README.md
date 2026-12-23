# Hidden Door

Original NTM Doors model, authored in Blockbench 5 (Generic Model, `free`) and converted to the
runtime door assets by `bbmodel_to_mod_obj.ps1`. No third-party assets are used.

## Files

| File | Purpose |
|---|---|
| `hidden_door.bbmodel` | Blockbench 5 source: 8 native cubes + 6 smooth meshes, 2 groups, 3 embedded 16×16 palette textures, `Door_Open` animation |
| `bbmodel_to_mod_obj.ps1` | Converts the Blockbench model to the runtime OBJ and writes the three runtime PNGs |
| `hidden_door.png`, `hidden_door_dark.png`, `hidden_door_silver.png` | Copies of the three 16×16 runtime textures generated from the embedded Blockbench tiles |

Generated runtime assets (written by the script):

| Runtime asset | Group / use |
|---|---|
| `models/doors/hidden_door.obj` | Door-local OBJ with groups `Frame`, `FrameFrontTop`, `FrameFrontBottom`, `DoorFrontTop`, `DoorFrontBottom`, `Door`, `DoorHinges` |
| `textures/models/doors/hidden_door.png` | 16×16 brown frame body (`#896744`, subtle grain); default/frame texture |
| `textures/models/doors/hidden_door_dark.png` | 16×16 dark grey subtle noise (`#3c3f44`, ±4 grain); frame front face and door leaf |
| `textures/models/doors/hidden_door_silver.png` | 16×16 silver hinge hardware (`#b4b8be`, ±4 grain) |

## Blockbench source

- **Scale:** 16 Blockbench units = 1 block, so the model is 16 × 32 × 16 units = **1 × 2 × 1 blocks**.
  Bounds in Blockbench space: `x -8…8`, `y 0…32`, `z -12…4`; front is `+Z`, floor is `y = 0`.
- **Frame:** four 1-unit-thick rails, 16 units deep, plus a 1-unit-thick jamb stop along the inner
  left wall. The front (`south`) faces of the four rails are dark grey noise; all other frame faces
  and the jamb stop are brown.
- **Door leaf (`Door_Leaf`):** 14 × 30 × 1 units, dark grey subtle noise on every face, flush with
  the frame front when closed.
- **Hinges:** two rear hinge assemblies behind the left edge of the door leaf: door-side leaf plates,
  vertical barrels and top/bottom pin caps, all silver.
- **Hinge axis:** `x = -0.4375` blocks, `z = +0.125` blocks in Blockbench space (the vertical line
  through both barrels). In door-local mod space that becomes `x = +0.4375`, `z = -0.375`.
- **Animation:** `Door_Open` rotates group `Door_Panel` from `0°` to `+90°` around Y (inward swing);
  `hold` on the last key, 2.0 s at 24 fps snapping. Frame groups stay still.

## Conversion to mod space

`bbmodel_to_mod_obj.ps1` converts positions from Blockbench units to door-local blocks:

```text
X = -x / 16
Y =  y / 16
Z = -z / 16 - 0.25
```

The 180° Y rotation makes the Blockbench `+Z` front face the mod's NORTH (`-Z`) front. The
`-0.25`-block Z shift centres the 1-block-deep frame in the core cell:

- overall door-local bounds: `x -0.5…0.5`, `y 0…2`, `z -0.5…0.5`;
- closed door leaf: `x -0.4375…0.4375`, `y 0.0625…1.9375`, `z -0.5…-0.4375`;
- open leaf after the +90° hinge rotation: `x 0.3125…0.375`, `z -0.375…0.5`, seated against the
  static jamb stop and reaching the back of the frame.

OBJ groups and runtime textures:

| OBJ group | Contents | Animated | Default runtime texture |
|---|---|---|---|
| `Frame` | non-front faces of the four frame rails + `Frame_JambStop` | no | `hidden_door.png` |
| `FrameFrontTop` | static top-half frame border strips on the front face, UV-aligned to a 1×1 half tile | no | `hidden_door_dark.png` |
| `FrameFrontBottom` | static bottom-half frame border strips on the front face, UV-aligned to a 1×1 half tile | no | `hidden_door_dark.png` |
| `DoorFrontTop` | top-half door leaf front face, UV-aligned to the same 1×1 half tile | +90° Y hinge swing | `hidden_door_dark.png` |
| `DoorFrontBottom` | bottom-half door leaf front face, UV-aligned to the same 1×1 half tile | +90° Y hinge swing | `hidden_door_dark.png` |
| `Door` | `Door_Leaf` back and edge faces | +90° Y hinge swing | `hidden_door_dark.png` |
| `DoorHinges` | hinge leaf plates, barrels, pin caps | +90° Y hinge swing | `hidden_door_silver.png` |

Cube faces are exported as quads and the smooth cylinder meshes as triangles. The non-front faces
and hinge meshes keep UVs in texture-pixel space divided by 16 with GL repeat wrapping; the four
front groups instead map U = `0.5 - X` and V from the top of their 1×1 half tile, so the frame strips
and door-leaf interior form one continuous 16×16 block-sized texture per half. Each group uses its
own 16×16 texture through `DoorDecl.partTexture(...)`.

The script writes straight to the runtime asset tree:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art/hidden-door/bbmodel_to_mod_obj.ps1
```

## Camouflage logic

- `HiddenDoorEvents.onRightClickBlock` handles sneak + right-click while holding an `ItemBlock`
  (main hand, or offhand when the main hand is empty). It only acts on the front face
  (`side == FACING`) of an intact, fully closed Hidden Door, using the clicked cell to choose the
  top or bottom half. It cancels block placement and calls `TileEntityDoorGeneric.setHiddenFrontBlock`.
- `TileEntityDoorGeneric` stores `hiddenTopBlock`/`hiddenTopMeta` and
  `hiddenBottomBlock`/`hiddenBottomMeta` (block registry name + item metadata, default empty/0) and
  syncs them through its existing NBT/description-packet path. Overwriting either half replaces its
  block; there is no clear/reset action yet.
- `RenderDoor.drawHiddenDoor` resolves each assigned half with `Block.getBlockFromName` +
  `getStateFromMeta` + `BlockModelShapes.getTexture` and draws the half's frame strips and leaf
  front using the block atlas sprite (`TextureMap.LOCATION_BLOCKS_TEXTURE`). The front faces are
  drawn with standard GL lighting disabled, the world lightmap coordinate sampled from the air cell
  directly in front of each half, and vertex colors carrying face-direction diffuse shading, biome
  tint and corner AO sampled from that same outer air layer, so their lighting matches neighboring
  blocks. The unassigned half, or a half whose block is missing, keeps the default dark-grey noise
  texture with the same block lighting. The object also renders the static front borders with
  assigned sprites when a breached door's moving groups are hidden.
- For the inventory item, `RenderDoorItem` keeps drawing through `RenderDoor.drawParts`, so the item
  shows the closed default frame/panel textures.

## Mod declaration

`DoorDecls.HIDDEN_DOOR` (`ntmdoors:hidden_door`, display name **Hidden Door**) is a late-registration
entry with the standard normal, locked and security forms. `ModContent.NEWEST_DOORS` registers
those three forms after every existing block and item so previously saved numeric IDs do not
shift. It wires the generic door behavior: 2-cell footprint `(0,0,0)…(0,1,0)`, 30-tick open/close,
thin frame and leaf collision boxes, the +90° hinge swing on `Door`, `DoorHinges`, `DoorFrontTop`
and `DoorFrontBottom`, the per-group textures above, and the `HiddenDoorEvents` / `RenderDoor`
camouflage hooks. The tooltip is added in `ItemDoorBlock.addInformation`. There is no crafting
recipe yet.
