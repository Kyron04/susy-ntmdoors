param(
  [string]$TexturesDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures')
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

function Convert-BlackTexture($source, $target) {
  $src = New-Object System.Drawing.Bitmap($source)
  $dst = New-Object System.Drawing.Bitmap($src.Width, $src.Height,
      [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  for ($y = 0; $y -lt $src.Height; $y++) {
    for ($x = 0; $x -lt $src.Width; $x++) {
      $c = $src.GetPixel($x, $y)
      $lum = (0.2126 * $c.R + 0.7152 * $c.G + 0.0722 * $c.B) / 255.0
      $v = [int](6 + 28 * [Math]::Pow($lum, 0.85))
      if ($v -gt 38) { $v = 38 }
      $r = $v
      $g = $v
      $b = [Math]::Min(255, $v + [int](4 * $lum + 2))
      $dst.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($c.A, $r, $g, $b))
    }
  }
  $dst.Save($target, [System.Drawing.Imaging.ImageFormat]::Png)
  $dst.Dispose()
  $src.Dispose()
  "wrote $target"
}

Convert-BlackTexture (Join-Path $TexturesDir 'models\doors\keycard_programmer.png') `
    (Join-Path $TexturesDir 'models\doors\keycard_reverse_engineering_station.png')
Convert-BlackTexture (Join-Path $TexturesDir 'items\keycard_programmer.png') `
    (Join-Path $TexturesDir 'items\keycard_reverse_engineering_station.png')
