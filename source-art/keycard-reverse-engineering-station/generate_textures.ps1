param(
  [string]$TexturesDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures')
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

function Convert-BlackPixel($c) {
  $lum = (0.2126 * $c.R + 0.7152 * $c.G + 0.0722 * $c.B) / 255.0
  $v = [int](6 + 28 * [Math]::Pow($lum, 0.85))
  if ($v -gt 38) { $v = 38 }
  $r = $v
  $g = $v
  $b = [Math]::Min(255, $v + [int](4 * $lum + 2))
  [System.Drawing.Color]::FromArgb($c.A, $r, $g, $b)
}

function Convert-BlockTexture($source, $target) {
  $src = New-Object System.Drawing.Bitmap($source)
  $dst = New-Object System.Drawing.Bitmap($src.Width, $src.Height,
      [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  for ($y = 0; $y -lt $src.Height; $y++) {
    for ($x = 0; $x -lt $src.Width; $x++) {
      $black = Convert-BlackPixel ($src.GetPixel($x, $y))
      $dst.SetPixel($x, $y, $black)
    }
  }
  $dst.Save($target, [System.Drawing.Imaging.ImageFormat]::Png)
  $dst.Dispose()
  $src.Dispose()
  "wrote $target"
}

function Convert-ItemTexture($source, $target) {
  $src = New-Object System.Drawing.Bitmap($source)
  if ($src.Width -ne 16 -or $src.Height -ne 16) {
    $src.Dispose()
    throw "Expected a 16x16 programmer icon: $source"
  }
  $dst = New-Object System.Drawing.Bitmap($src.Width, $src.Height,
      [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  $panel = $src.GetPixel(5, 10)
  $codeGreen = [System.Drawing.Color]::FromArgb(255, 56, 255, 106)
  $codeDim = [System.Drawing.Color]::FromArgb(255, 28, 153, 60)
  $codeBlack = [System.Drawing.Color]::FromArgb(255, 0, 0, 0)
  $screen = @(
    @($codeGreen, $codeDim, $codeGreen, $codeBlack, $codeGreen),
    @($codeDim, $codeBlack, $codeGreen, $codeDim, $codeGreen)
  )
  for ($y = 0; $y -lt $src.Height; $y++) {
    for ($x = 0; $x -lt $src.Width; $x++) {
      $c = $src.GetPixel($x, $y)
      # The station has no front buttons, so paint over the programmer icon's two button dots.
      if ($y -eq 10 -and (($x -ge 3 -and $x -le 4) -or ($x -ge 6 -and $x -le 7))) {
        $c = $panel
      }
      if ($y -ge 4 -and $y -le 5 -and $x -ge 8 -and $x -le 12) {
        $dst.SetPixel($x, $y, $screen[$y - 4][$x - 8])
      } else {
        $black = Convert-BlackPixel $c
        $dst.SetPixel($x, $y, $black)
      }
    }
  }
  $dst.Save($target, [System.Drawing.Imaging.ImageFormat]::Png)
  $dst.Dispose()
  $src.Dispose()
  "wrote $target"
}

Convert-BlockTexture (Join-Path $TexturesDir 'models\doors\keycard_programmer.png') `
    (Join-Path $TexturesDir 'models\doors\keycard_reverse_engineering_station.png')
Convert-ItemTexture (Join-Path $TexturesDir 'items\keycard_programmer.png') `
    (Join-Path $TexturesDir 'items\keycard_reverse_engineering_station.png')
