# Stasis assets

`void_fabric.png` is the pure black 16x16 texture for the Void Fabric block. It is generated
from a flat black fill and is not derived from any third-party artwork.

`void_door.png` and `void_exit_door.png` are the flat black and white 16x16 textures for the
placeholder Void Door and Void Exit Door threshold panels. They are generated the same way and
are not derived from any third-party artwork.

Regenerate the source and runtime copies with:

```powershell
powershell -ExecutionPolicy Bypass -File source-art/stasis/generate_void_fabric.ps1
powershell -ExecutionPolicy Bypass -File source-art/stasis/generate_void_doors.ps1
```
