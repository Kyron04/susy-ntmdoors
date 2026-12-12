param(
  [string]$OutDir = $PSScriptRoot
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

function Clamp([int]$value) {
  if ($value -lt 0) { return 0 }
  if ($value -gt 255) { return 255 }
  return $value
}

function Save-Texture($name, $red, $green, $blue, $alpha, $noise, $seed, [switch]$Hazard) {
  $size = if ($Hazard) { 32 } else { 16 }
  $bitmap = New-Object System.Drawing.Bitmap(
    $size, $size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  $random = New-Object System.Random($seed)
  for ($y = 0; $y -lt $size; $y++) {
    for ($x = 0; $x -lt $size; $x++) {
      $n = $random.Next(-$noise, $noise + 1)
      if ($Hazard) {
        $stripe = ((($x + $y) % 16) -lt 8)
        if ($stripe) {
          $r = Clamp (224 + $n)
          $g = Clamp (188 + $n)
          $b = Clamp (44 + $n)
        } else {
          $r = Clamp (20 + $n)
          $g = Clamp (20 + $n)
          $b = Clamp (20 + $n)
        }
      } else {
        $r = Clamp ($red + $n)
        $g = Clamp ($green + $n)
        $b = Clamp ($blue + $n)
      }
      $bitmap.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($alpha, $r, $g, $b))
    }
  }
  $path = Join-Path $OutDir $name
  $bitmap.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
  $bitmap.Dispose()
  "wrote $name"
}

Save-Texture 'gateway_frame_dark.png' 56 60 66 255 5 777
Save-Texture 'gateway_hazard.png' 0 0 0 255 3 4242 -Hazard
Save-Texture 'gateway_steel.png' 138 147 157 255 5 202
Save-Texture 'gateway_steel_dark.png' 84 92 101 255 4 303
Save-Texture 'gateway_energy.png' 18 176 92 255 4 404
Save-Texture 'gateway_glass.png' 159 216 255 70 3 505
