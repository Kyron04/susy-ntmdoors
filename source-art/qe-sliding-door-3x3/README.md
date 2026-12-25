# QE Sliding Door (3x3)

Builds the runtime `models/doors/qe_sliding_door_3x3.obj` used by the 3x3 **QE Sliding Door**
(`ntmdoors:qe_sliding_door_3x3`).

- Input: `src/main/resources/assets/ntmdoors/models/doors/qe_sliding_door.obj` (the existing 2x2
  QE sliding door, ported from HBM's Nuclear Tech Mod under GPL-3.0).
- Scaling: authored width (Z) and height (Y) vertices are multiplied by `1.5`; authored depth (X)
  is left unchanged so the scaled door stays inside the same one-cell-deep wall footprint. UVs,
  normals, groups (`Right`, `Frame`, `Left`) and faces are copied unchanged; the runtime model has
  342 faces like the source.
- Textures: reuses `textures/models/doors/qe_sliding_door.png` and
  `textures/models/doors/qe_sliding_door_white.png`; the screwdriver cycles between them.
- The declaration in `DoorDecls.QE_SLIDING_DOOR_3X3` scales the 3x3 footprint, collision/jamb
  boxes, model offset (`modelOffset(0.53125, 0.001, 1.0)`) and panel slide travel (`±1.425`).

Rebuild the model with:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art\qe-sliding-door-3x3\build_qe_3x3_model.ps1
```
