# Keycard Reverse Engineering Station textures

`generate_textures.ps1` derives the placeholder station's model and item textures from the
project-owned Keycard Programmer textures. Each pixel is converted to a near-black luminance ramp,
keeping the panel detail while removing the programmer's original colour. For the 16x16 item icon,
the script also paints out the two front button pixels with the surrounding panel colour and
replaces the screen interior with a black background and a small green code pattern.

Run from the repository root:

```powershell
powershell -ExecutionPolicy Bypass -File source-art/keycard-reverse-engineering-station/generate_textures.ps1
```

The generated files are:

- `src/main/resources/assets/ntmdoors/textures/models/doors/keycard_reverse_engineering_station.png`
- `src/main/resources/assets/ntmdoors/textures/items/keycard_reverse_engineering_station.png`

The placed block reuses `keycard_programmer.obj`. `RenderKeycardReverseEngineeringStation` skips
its `Buttons` group and draws the green message screen over the recessed glass. The item model uses
`assets/ntmdoors/models/item/keycard_programmer_base.json`.
