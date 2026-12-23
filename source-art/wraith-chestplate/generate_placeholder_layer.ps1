param(
  [string]$SpritePath = (Join-Path $PSScriptRoot 'wraith_chestplate.png'),
  [string]$OutPath = (Join-Path $PSScriptRoot 'wraith_chestplate_layer_1.png')
)

# Builds the temporary 64x64 armor-layer placeholder for the Wraith Chestplate
# from the supplied 16x16 item sprite. The sprite is alpha-composited over a
# near-black base and tiled 4x4 so the default vanilla chestplate model shows
# an opaque dark/orange placeholder until a custom chestplate OBJ is modeled.

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

if (-not (Test-Path $SpritePath)) { throw "Missing chestplate sprite: $SpritePath" }
$sprite = New-Object System.Drawing.Bitmap($SpritePath)
if ($sprite.Width -ne 16 -or $sprite.Height -ne 16) {
  $sprite.Dispose()
  throw "Expected 16x16 sprite, got $($sprite.Width)x$($sprite.Height)"
}

$layer = New-Object System.Drawing.Bitmap(
  64, 64, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$bgR = 20; $bgG = 22; $bgB = 26
for ($y = 0; $y -lt 64; $y++) {
  for ($x = 0; $x -lt 64; $x++) {
    $c = $sprite.GetPixel($x % 16, $y % 16)
    $a = $c.A / 255.0
    $r = [int][Math]::Round($c.R * $a + $bgR * (1.0 - $a))
    $g = [int][Math]::Round($c.G * $a + $bgG * (1.0 - $a))
    $b = [int][Math]::Round($c.B * $a + $bgB * (1.0 - $a))
    $layer.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, $r, $g, $b))
  }
}
$layer.Save($OutPath, [System.Drawing.Imaging.ImageFormat]::Png)
$layer.Dispose()
$sprite.Dispose()
"wrote $OutPath"
