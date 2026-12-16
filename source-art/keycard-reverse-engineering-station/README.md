# Keycard Reverse Engineering Station textures

`generate_textures.ps1` derives the placeholder station's model and item textures from the
project-owned Keycard Programmer textures. Each pixel is converted to a near-black luminance ramp,
keeping the panel and icon detail while removing the programmer's original colour.

Run from the repository root:

```powershell
powershell -ExecutionPolicy Bypass -File source-art/keycard-reverse-engineering-station/generate_textures.ps1
```

The generated files are:

- `src/main/resources/assets/ntmdoors/textures/models/doors/keycard_reverse_engineering_station.png`
- `src/main/resources/assets/ntmdoors/textures/items/keycard_reverse_engineering_station.png`

The placed block reuses `keycard_programmer.obj`; the item model uses
`assets/ntmdoors/models/item/keycard_programmer_base.json`.
