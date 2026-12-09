# Monitor display wallpapers

Drop the source images for the cosmetic monitor Display module here. The build copies
`*.png` from this directory into `assets/ntmdoors/textures/display/`; JPEG files are not
packaged. Spaces are replaced with underscores and names are lowercased.

The built-in display grid expects these file names:

| File | Display label |
|---|---|
| `supersymmetry.png` | SUPERSYMMETRY |
| `black_mesa.png` | BLACK MESA |
| `goog.png` | GOOG... |
| `world_map.png` | WORLD MAP |
| `windows_error.png` | WINDOWS ERROR |
| `aperture.png` | APERTURE |
| `gman.png` | G-MAN |
| `scp.png` | SCP |
| `generic_1.png` | GENERIC 1 |
| `generic_2.png` | GENERIC 2 |
| `generic_3.png` | GENERIC 3 |
| `generic_4.png` | GENERIC 4 |
| `blob.png` | BLOB |

The source images are included. Only packaged images are supported; the monitor does not
download custom URLs. Keep the originals reasonably small because they are packaged directly into
the mod jar.
