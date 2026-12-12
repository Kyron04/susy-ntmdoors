param(
  [string]$OutDir = $PSScriptRoot,
  [string]$Source = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\blocks\emancipation_grill_field.png')
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$bitmap = [System.Drawing.Bitmap]::FromFile($Source)
$result = New-Object System.Drawing.Bitmap(
  $bitmap.Width, $bitmap.Height, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
for ($y = 0; $y -lt $bitmap.Height; $y++) {
  for ($x = 0; $x -lt $bitmap.Width; $x++) {
    $pixel = $bitmap.GetPixel($x, $y)
    $lum = ($pixel.R + $pixel.G + $pixel.B) / (3.0 * 255.0)
    $alpha = [Math]::Min(255, [int]($pixel.A * 2.15))
    $r = [Math]::Min(255, [int](6 + 12 * $lum))
    $g = [Math]::Min(255, [int](34 + 150 * $lum))
    $b = [Math]::Min(255, [int](16 + 48 * $lum))
    $result.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($alpha, $r, $g, $b))
  }
}
$bitmap.Dispose()
$path = Join-Path $OutDir 'gateway_energy_field.png'
$result.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
$result.Dispose()
"wrote $path"
