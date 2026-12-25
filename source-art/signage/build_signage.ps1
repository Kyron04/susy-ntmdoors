# SPDX-License-Identifier: GPL-3.0-only
param(
  [string]$ObjOut = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\safety_sign.obj'),
  [string]$TextureDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\models\doors\safety_sign'),
  [string]$ItemTextureDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\items'),
  [string]$ItemModelDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\item'),
  [string]$PreviewOut = (Join-Path $PSScriptRoot 'preview_signage.png')
)

# Builds the runtime and source-art assets for the NTM Doors safety sign family (ntmdoors:safety_sign):
#   * seven 260x200 printed face textures (fixed header word + blank body panel, no icons),
#   * the thin wall-plate runtime OBJ (Frame + Face groups, NORTH-authored, wall at +Z),
#   * one 16x16 brushed steel frame tile,
#   * seven 64x64 flat inventory item icons and their item model JSON stubs,
#   * preview_signage.png, a source-art contact sheet with sample player text.
#
# Palette source: ISO 3864-2/3864-4 and ANSI Z535 hazard-level colours. Header words are drawn with
# the built-in 5x7 pixel font below, so the shipped textures have no system-font dependency.

$ErrorActionPreference = 'Stop'
$inv = [System.Globalization.CultureInfo]::InvariantCulture
Add-Type -AssemblyName System.Drawing

New-Item -ItemType Directory -Force -Path $TextureDir | Out-Null
New-Item -ItemType Directory -Force -Path $ItemTextureDir | Out-Null
New-Item -ItemType Directory -Force -Path $ItemModelDir | Out-Null
New-Item -ItemType Directory -Force -Path (Split-Path $ObjOut -Parent) | Out-Null

$Utf8NoBom = New-Object System.Text.UTF8Encoding($false)

# ---------------------------------------------------------------- shared helpers
function Get-Inv([double]$value) { return $value.ToString('0.######', $inv) }

function New-Color([string]$hex) {
  $r = [Convert]::ToInt32($hex.Substring(0, 2), 16)
  $g = [Convert]::ToInt32($hex.Substring(2, 2), 16)
  $b = [Convert]::ToInt32($hex.Substring(4, 2), 16)
  return [System.Drawing.Color]::FromArgb(255, $r, $g, $b)
}

function New-RgbColor([int]$rgb) {
  return [System.Drawing.Color]::FromArgb(255, (($rgb -shr 16) -band 255), (($rgb -shr 8) -band 255), ($rgb -band 255))
}

function Adjust-Color([System.Drawing.Color]$color, [double]$factor) {
  if ($factor -lt 0) {
    $k = 1.0 + $factor
    return [System.Drawing.Color]::FromArgb($color.A, [int][Math]::Max(0, [Math]::Min(255, [Math]::Round($color.R * $k))),
      [int][Math]::Max(0, [Math]::Min(255, [Math]::Round($color.G * $k))),
      [int][Math]::Max(0, [Math]::Min(255, [Math]::Round($color.B * $k))))
  }
  return [System.Drawing.Color]::FromArgb($color.A,
    [int][Math]::Max(0, [Math]::Min(255, [Math]::Round($color.R + (255 - $color.R) * $factor))),
    [int][Math]::Max(0, [Math]::Min(255, [Math]::Round($color.G + (255 - $color.G) * $factor))),
    [int][Math]::Max(0, [Math]::Min(255, [Math]::Round($color.B + (255 - $color.B) * $factor))))
}

function New-Canvas([int]$width, [int]$height) {
  $bmp = New-Object System.Drawing.Bitmap $width, $height, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  $g = [System.Drawing.Graphics]::FromImage($bmp)
  $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
  $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
  $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
  $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
  return [pscustomobject]@{ Bitmap = $bmp; Graphics = $g }
}

function Fill-Rect([System.Drawing.Graphics]$g, [int]$x, [int]$y, [int]$w, [int]$h, [System.Drawing.Color]$color) {
  $brush = New-Object System.Drawing.SolidBrush $color
  try { $g.FillRectangle($brush, $x, $y, $w, $h) } finally { $brush.Dispose() }
}

function Save-Bitmap([System.Drawing.Bitmap]$bmp, [string]$path) {
  $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
}

# ---------------------------------------------------------------- 5x7 pixel font (header words + preview samples)
$script:PixelFont = @{
  'A' = @('.###.','#...#','#...#','#####','#...#','#...#','#...#')
  'B' = @('####.','#...#','#...#','####.','#...#','#...#','####.')
  'C' = @('.####','#....','#....','#....','#....','#....','.####')
  'D' = @('####.','#...#','#...#','#...#','#...#','#...#','####.')
  'E' = @('#####','#....','#....','####.','#....','#....','#####')
  'F' = @('#####','#....','#....','####.','#....','#....','#....')
  'G' = @('.###.','#...#','#....','#.###','#...#','#...#','.###.')
  'H' = @('#...#','#...#','#...#','#####','#...#','#...#','#...#')
  'I' = @('#####','..#..','..#..','..#..','..#..','..#..','#####')
  'J' = @('..###','...#.','...#.','...#.','...#.','#..#.','.##..')
  'K' = @('#...#','#..#.','#.#..','##...','#.#..','#..#.','#...#')
  'L' = @('#....','#....','#....','#....','#....','#....','#####')
  'M' = @('#...#','##.##','#.#.#','#.#.#','#...#','#...#','#...#')
  'N' = @('#...#','##..#','#.#.#','#.#.#','#..##','#...#','#...#')
  'O' = @('.###.','#...#','#...#','#...#','#...#','#...#','.###.')
  'P' = @('####.','#...#','#...#','####.','#....','#....','#....')
  'Q' = @('.###.','#...#','#...#','#...#','#.#.#','#..#.','.##.#')
  'R' = @('####.','#...#','#...#','####.','#.#..','#..#.','#...#')
  'S' = @('.####','#....','#....','.###.','....#','....#','####.')
  'T' = @('#####','..#..','..#..','..#..','..#..','..#..','..#..')
  'U' = @('#...#','#...#','#...#','#...#','#...#','#...#','.###.')
  'V' = @('#...#','#...#','#...#','#...#','#...#','.#.#.','..#..')
  'W' = @('#...#','#...#','#...#','#.#.#','#.#.#','##.##','#...#')
  'X' = @('#...#','#...#','.#.#.','..#..','.#.#.','#...#','#...#')
  'Y' = @('#...#','#...#','.#.#.','..#..','..#..','..#..','..#..')
  'Z' = @('#####','....#','...#.','..#..','.#...','#....','#####')
  '0' = @('.###.','#...#','#..##','#.#.#','##..#','#...#','.###.')
  '1' = @('..#..','.##..','..#..','..#..','..#..','..#..','.###.')
  '2' = @('.###.','#...#','....#','...#.','..#..','.#...','#####')
  '3' = @('####.','....#','....#','.###.','....#','....#','####.')
  '4' = @('...#.','..##.','.#.#.','#..#.','#####','...#.','...#.')
  '5' = @('#####','#....','####.','....#','....#','#...#','.###.')
  '6' = @('.###.','#....','#....','####.','#...#','#...#','.###.')
  '7' = @('#####','....#','...#.','..#..','.#...','.#...','.#...')
  '8' = @('.###.','#...#','#...#','.###.','#...#','#...#','.###.')
  '9' = @('.###.','#...#','#...#','.####','....#','....#','.###.')
  ' ' = @('.....','.....','.....','.....','.....','.....','.....')
  '-' = @('.....','.....','.....','#####','.....','.....','.....')
}

function Measure-PixelText([string]$text, [int]$scaleX) {
  if ([string]::IsNullOrEmpty($text)) { return 0 }
  return ($text.Length * 6 - 1) * $scaleX
}

function Draw-PixelText([System.Drawing.Graphics]$g, [string]$text, [int]$scaleX, [int]$scaleY, [int]$x, [int]$y, [System.Drawing.Color]$color) {
  $upper = $text.ToUpperInvariant()
  $cursor = $x
  for ($i = 0; $i -lt $upper.Length; $i++) {
    $ch = [string]$upper[$i]
    if ($script:PixelFont.ContainsKey($ch)) {
      $rows = $script:PixelFont[$ch]
      for ($row = 0; $row -lt 7; $row++) {
        $line = $rows[$row]
        for ($col = 0; $col -lt 5; $col++) {
          if ($line[$col] -eq '#') {
            Fill-Rect $g ($cursor + $col * $scaleX) ($y + $row * $scaleY) $scaleX $scaleY $color
          }
        }
      }
    }
    $cursor += 6 * $scaleX
  }
}

# ---------------------------------------------------------------- templates (item metadata order)
$Templates = @(
  [ordered]@{ id = 'warning'; label = 'WARNING'; header = '2B2B2B'; labelColor = 'F2A36F'; body = 'D05D29'; text = '161616'; samples = @('HIGH VOLTAGE', 'AUTHORIZED', 'STAFF ONLY') },
  [ordered]@{ id = 'caution'; label = 'CAUTION'; header = '2B2B2B'; labelColor = 'F3AD1E'; body = 'F3AD1E'; text = '1B1B1B'; samples = @('SLIPPERY FLOOR', 'CLEAN UP SPILLS') },
  [ordered]@{ id = 'danger'; label = 'DANGER'; header = '6E1818'; labelColor = 'F2F2F2'; body = '9B2423'; text = 'F2F2F2'; samples = @('TEST CHAMBER', 'DO NOT ENTER') },
  [ordered]@{ id = 'notice'; label = 'NOTICE'; header = '163E5E'; labelColor = 'EBEEEC'; body = '215E8F'; text = 'EBEEEC'; samples = @('SECTOR 07', 'CHECK IN HERE') },
  [ordered]@{ id = 'mandatory'; label = 'MANDATORY'; header = 'EBEEEC'; labelColor = '215E8F'; body = '215E8F'; text = 'EBEEEC'; samples = @('EYE PROTECTION', 'REQUIRED') },
  [ordered]@{ id = 'emergency'; label = 'EMERGENCY'; header = '1F5A3D'; labelColor = 'EBEEEC'; body = '31865C'; text = 'EBEEEC'; samples = @('FIRST AID KIT', 'ASSEMBLY POINT') },
  [ordered]@{ id = 'prohibited'; label = 'PROHIBITED'; header = '9B2423'; labelColor = 'EBEEEC'; body = 'EBEEEC'; text = '2B2B2B'; samples = @('NO SMOKING', 'AT ANY TIME') }
)

$FaceWidth = 260
$FaceHeight = 200
$HeaderHeight = 58

# ---------------------------------------------------------------- printed face textures
foreach ($t in $Templates) {
  $headerColor = New-Color $t.header
  $labelColor = New-Color $t.labelColor
  $bodyColor = New-Color $t.body
  $facePath = Join-Path $TextureDir ($t.id + '.png')

  $canvas = New-Canvas $FaceWidth $FaceHeight
  try {
    $g = $canvas.Graphics
    # Body field and header strip.
    Fill-Rect $g 0 0 $FaceWidth $FaceHeight $bodyColor
    Fill-Rect $g 0 0 $FaceWidth $HeaderHeight $headerColor
    Fill-Rect $g 0 $HeaderHeight $FaceWidth 4 (Adjust-Color $headerColor -0.35)

    # Recessed body panel border: dark top/left, light bottom/right.
    $borderDark = Adjust-Color $bodyColor -0.24
    $borderLight = Adjust-Color $bodyColor 0.20
    Fill-Rect $g 12 72 236 2 $borderDark
    Fill-Rect $g 12 72 2 116 $borderDark
    Fill-Rect $g 12 186 236 2 $borderLight
    Fill-Rect $g 246 72 2 116 $borderLight

    # Fixed header word, centred and auto-fitted to the strip; no icons are drawn.
    $label = $t.label
    $totalUnits = $label.Length * 6 - 1
    $scaleX = [Math]::Max(1, [Math]::Min(6, [int][Math]::Floor(236.0 / $totalUnits)))
    $scaleY = 5
    $textWidth = $totalUnits * $scaleX
    $textX = [int][Math]::Floor(($FaceWidth - $textWidth) / 2.0)
    $textY = [int][Math]::Floor(($HeaderHeight - 7 * $scaleY) / 2.0)
    Draw-PixelText $g $label $scaleX $scaleY $textX $textY $labelColor

    Save-Bitmap $canvas.Bitmap $facePath
  } finally {
    $canvas.Graphics.Dispose()
    $canvas.Bitmap.Dispose()
  }
  Write-Output ("face {0,-10} {1}x{2} header={3} label={4} body={5} text={6}" -f $t.id, $FaceWidth, $FaceHeight, $t.header, $t.labelColor, $t.body, $t.text)
}

# ---------------------------------------------------------------- brushed steel frame tile (16x16)
function Pixel-Noise([int]$x, [int]$y, [int]$seed) {
  [int64]$n = ([int64]$x * 374761393 + [int64]$y * 668265263 + [int64]$seed * 1442695041) % 2147483647
  if ($n -lt 0) { $n = -$n }
  $n = (($n -bxor ($n -shr 13)) * 1103515245 + 12345) % 2147483648
  if ($n -lt 0) { $n = -$n }
  return (($n % 1000) / 1000.0)
}

$framePath = Join-Path $TextureDir 'frame.png'
$frameBmp = New-Object System.Drawing.Bitmap 16, 16, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
try {
  for ($y = 0; $y -lt 16; $y++) {
    for ($x = 0; $x -lt 16; $x++) {
      $drift = [int][Math]::Round(((Pixel-Noise $x $y 511) - 0.5) * 20.0)
      $streak = 0
      if (($y % 4) -eq 0) { $streak = 3 } elseif (($y % 5) -eq 2) { $streak = -3 }
      $r = [Math]::Max(0, [Math]::Min(255, 74 + $drift + $streak))
      $g = [Math]::Max(0, [Math]::Min(255, 80 + $drift + $streak))
      $b = [Math]::Max(0, [Math]::Min(255, 86 + $drift + $streak))
      $frameBmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, $r, $g, $b))
    }
  }
  Save-Bitmap $frameBmp $framePath
} finally {
  $frameBmp.Dispose()
}
Write-Output 'frame 16x16 brushed steel tile'

# ---------------------------------------------------------------- flat 64x64 item icons + item model JSON
foreach ($t in $Templates) {
  $facePath = Join-Path $TextureDir ($t.id + '.png')
  $faceImage = [System.Drawing.Bitmap]::FromFile($facePath)
  $iconPath = Join-Path $ItemTextureDir ('safety_sign_' + $t.id + '.png')
  $icon = New-Object System.Drawing.Bitmap 64, 64, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  try {
    # Soft offset shadow, then the steel plate frame.
    for ($sy = 0; $sy -lt 64; $sy++) {
      for ($sx = 0; $sx -lt 64; $sx++) { $icon.SetPixel($sx, $sy, [System.Drawing.Color]::FromArgb(0, 0, 0, 0)) }
    }
    $g = [System.Drawing.Graphics]::FromImage($icon)
    try {
      $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
      Fill-Rect $g 4 11 60 46 ([System.Drawing.Color]::FromArgb(72, 0, 0, 0))
      Fill-Rect $g 2 8 60 46 (New-Color '30363B')
      Fill-Rect $g 2 8 60 1 (New-Color '8F969D')
      Fill-Rect $g 2 8 1 46 (New-Color '7C848B')
      Fill-Rect $g 2 53 60 1 (New-Color '1A1D20')
      Fill-Rect $g 61 8 1 46 (New-Color '22262A')
      Fill-Rect $g 3 9 58 44 (New-Color '4A5056')
      Fill-Rect $g 3 9 58 1 (New-Color '6E767D')
      Fill-Rect $g 3 9 1 44 (New-Color '60686F')
      Fill-Rect $g 3 52 58 1 (New-Color '2B3035')
      Fill-Rect $g 60 9 1 44 (New-Color '343A3F')
    } finally {
      $g.Dispose()
    }

    # Nearest-neighbour downsample of the 260x200 printed face into 56x42 pixels.
    $faceX = 4; $faceY = 10; $faceW = 56; $faceH = 42
    for ($py = 0; $py -lt $faceH; $py++) {
      $sy = [int][Math]::Floor(($py + 0.5) * $faceImage.Height / $faceH)
      for ($px = 0; $px -lt $faceW; $px++) {
        $sx = [int][Math]::Floor(($px + 0.5) * $faceImage.Width / $faceW)
        $icon.SetPixel($faceX + $px, $faceY + $py, $faceImage.GetPixel($sx, $sy))
      }
    }
    Save-Bitmap $icon $iconPath
  } finally {
    $icon.Dispose()
    $faceImage.Dispose()
  }

  $json = @"
{
  "parent": "item/generated",
  "textures": {
    "layer0": "ntmdoors:items/safety_sign_$($t.id)"
  }
}
"@
  [System.IO.File]::WriteAllText((Join-Path $ItemModelDir ('safety_sign_' + $t.id + '.json')), $json, $Utf8NoBom)
}
Write-Output 'items  64x64 icons and model stubs for 7 templates'

# ---------------------------------------------------------------- runtime OBJ (Frame + Face)
# Dimensions mirror com.ntmdoors.sign.SafetySignLayout.
$BP = 1.0 / 16.0
$PanelW = 13.0 * $BP
$PanelH = 9.75 * $BP
$FrameBorder = 0.5 * $BP
$PlateW = $PanelW + 2.0 * $FrameBorder
$PlateH = $PanelH + 2.0 * $FrameBorder
$HalfW = $PlateW * 0.5
$PlateY0 = 0.5 - $PlateH * 0.5
$PlateY1 = 0.5 + $PlateH * 0.5
$PanelX = $PanelW * 0.5
$PanelY0 = $PlateY0 + $FrameBorder
$PanelY1 = $PlateY1 - $FrameBorder
$WallZ = 0.5
$LipZ = $WallZ - 1.25 * $BP
$BaseZ = $WallZ - 0.9 * $BP
$FaceZ = $WallZ - 1.05 * $BP

$ObjLines = New-Object System.Collections.Generic.List[string]
$ObjIndex = 0

function VSub([double[]]$a, [double[]]$b) { return [double[]]@(($a[0] - $b[0]), ($a[1] - $b[1]), ($a[2] - $b[2])) }
function VCross([double[]]$a, [double[]]$b) {
  return [double[]]@(
    ($a[1] * $b[2] - $a[2] * $b[1]),
    ($a[2] * $b[0] - $a[0] * $b[2]),
    ($a[0] * $b[1] - $a[1] * $b[0]))
}
function VDot([double[]]$a, [double[]]$b) { return ($a[0] * $b[0] + $a[1] * $b[1] + $a[2] * $b[2]) }

function Add-ObjTri([double[]]$a, [double[]]$b, [double[]]$c, [double[]]$normal, [double[]]$uvA, [double[]]$uvB, [double[]]$uvC) {
  $actual = VCross (VSub $b $a) (VSub $c $a)
  if ((VDot $actual $normal) -le 0.0) { throw 'OBJ triangle winding does not match its intended normal' }
  $points = @($a, $b, $c)
  $uvs = @($uvA, $uvB, $uvC)
  $faceIds = @()
  for ($k = 0; $k -lt 3; $k++) {
    $script:ObjIndex++
    $id = $script:ObjIndex
    $p = $points[$k]; $uv = $uvs[$k]
    $script:ObjLines.Add(('v ' + (Get-Inv $p[0]) + ' ' + (Get-Inv $p[1]) + ' ' + (Get-Inv $p[2])))
    $script:ObjLines.Add(('vt ' + (Get-Inv $uv[0]) + ' ' + (Get-Inv $uv[1])))
    $script:ObjLines.Add(('vn ' + (Get-Inv $normal[0]) + ' ' + (Get-Inv $normal[1]) + ' ' + (Get-Inv $normal[2])))
    $faceIds += $id
  }
  $script:ObjLines.Add(('f ' + $faceIds[0] + '/' + $faceIds[0] + '/' + $faceIds[0] + ' ' + $faceIds[1] + '/' + $faceIds[1] + '/' + $faceIds[1] + ' ' + $faceIds[2] + '/' + $faceIds[2] + '/' + $faceIds[2]))
}

function Add-ObjQuad([double[]]$a, [double[]]$b, [double[]]$c, [double[]]$d, [double[]]$normal) {
  Add-ObjTri $a $b $c $normal ([double[]]@(0, 0)) ([double[]]@(0, 1)) ([double[]]@(1, 1))
  Add-ObjTri $a $c $d $normal ([double[]]@(0, 0)) ([double[]]@(1, 1)) ([double[]]@(1, 0))
}

function Add-ObjBox([double]$x0, [double]$x1, [double]$y0, [double]$y1, [double]$z0, [double]$z1) {
  $p = @(
    [double[]]@($x0, $y0, $z0), [double[]]@($x1, $y0, $z0), [double[]]@($x1, $y1, $z0), [double[]]@($x0, $y1, $z0),
    [double[]]@($x0, $y0, $z1), [double[]]@($x1, $y0, $z1), [double[]]@($x1, $y1, $z1), [double[]]@($x0, $y1, $z1)
  )
  Add-ObjQuad $p[0] $p[3] $p[2] $p[1] ([double[]]@(0, 0, -1))
  Add-ObjQuad $p[4] $p[5] $p[6] $p[7] ([double[]]@(0, 0, 1))
  Add-ObjQuad $p[0] $p[4] $p[7] $p[3] ([double[]]@(-1, 0, 0))
  Add-ObjQuad $p[1] $p[2] $p[6] $p[5] ([double[]]@(1, 0, 0))
  Add-ObjQuad $p[0] $p[1] $p[5] $p[4] ([double[]]@(0, -1, 0))
  Add-ObjQuad $p[3] $p[7] $p[6] $p[2] ([double[]]@(0, 1, 0))
}

$script:ObjLines.Add('# NTM Doors wall-mounted safety sign (ntmdoors:safety_sign)')
$script:ObjLines.Add('# Generated by source-art/signage/build_signage.ps1.')
$script:ObjLines.Add('# 1 unit = 1 block; NORTH-authored (front = -Z); cell centre at (0, 0.5, 0); wall at z = +0.5.')
$script:ObjLines.Add('g Frame')
# Backing slab (sides, back and hidden front).
Add-ObjBox (-$HalfW) $HalfW $PlateY0 $PlateY1 $BaseZ $WallZ
# Raised lip ring around the recessed printed panel.
Add-ObjBox (-$HalfW) $HalfW $PanelY1 $PlateY1 $LipZ $BaseZ                 # top lip
Add-ObjBox (-$HalfW) $HalfW $PlateY0 $PanelY0 $LipZ $BaseZ                 # bottom lip
Add-ObjBox $PanelX $HalfW $PanelY0 $PanelY1 $LipZ $BaseZ                   # +X lip
Add-ObjBox (-$HalfW) (-$PanelX) $PanelY0 $PanelY1 $LipZ $BaseZ             # -X lip

$script:ObjLines.Add('g Face')
# Printed face, viewed from -Z: local +X is the viewer's left. OBJ V is bottom-up; ObjModel flips it.
Add-ObjTri ([double[]]@($PanelX, $PanelY1, $FaceZ)) ([double[]]@($PanelX, $PanelY0, $FaceZ)) ([double[]]@(-$PanelX, $PanelY0, $FaceZ)) ([double[]]@(0, 0, -1)) ([double[]]@(0, 1)) ([double[]]@(0, 0)) ([double[]]@(1, 0))
Add-ObjTri ([double[]]@($PanelX, $PanelY1, $FaceZ)) ([double[]]@(-$PanelX, $PanelY0, $FaceZ)) ([double[]]@(-$PanelX, $PanelY1, $FaceZ)) ([double[]]@(0, 0, -1)) ([double[]]@(0, 1)) ([double[]]@(1, 0)) ([double[]]@(1, 1))

[System.IO.File]::WriteAllText($ObjOut, (($script:ObjLines -join "`n") + "`n"), $Utf8NoBom)
$triCount = @($script:ObjLines | Where-Object { $_.StartsWith('f ') }).Count
Write-Output ("obj    {0} triangles, bounds x +/-{1} y {2}..{3} z {4}..{5}" -f $triCount, (Get-Inv $HalfW), (Get-Inv $PlateY0), (Get-Inv $PlateY1), (Get-Inv $LipZ), (Get-Inv $WallZ))

# ---------------------------------------------------------------- preview contact sheet (source-art only)
$TileW = 600
$TileH = 492
$PreviewW = $TileW * 4
$PreviewH = $TileH * 2
$sheet = New-Canvas $PreviewW $PreviewH
$captionFont = New-Object System.Drawing.Font('Segoe UI', 13, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
$legendTitleFont = New-Object System.Drawing.Font('Segoe UI', 16, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
$legendFont = New-Object System.Drawing.Font('Segoe UI', 13, [System.Drawing.FontStyle]::Regular, [System.Drawing.GraphicsUnit]::Pixel)
try {
  $g = $sheet.Graphics
  Fill-Rect $g 0 0 $PreviewW $PreviewH (New-Color '15171A')

  for ($index = 0; $index -lt 7; $index++) {
    $t = $Templates[$index]
    $col = $index % 4
    $row = [int][Math]::Floor($index / 4)
    $cellX = $col * $TileW
    $cellY = $row * $TileH
    Fill-Rect $g ($cellX + 6) ($cellY + 6) ($TileW - 12) ($TileH - 12) (New-Color '1E2125')

    # Compose a 1x face with sample player text, then upscale it 2x into the framed preview.
    $faceImage = [System.Drawing.Bitmap]::FromFile((Join-Path $TextureDir ($t.id + '.png')))
    $sample = New-Object System.Drawing.Bitmap $FaceWidth, $FaceHeight, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    try {
      $sg = [System.Drawing.Graphics]::FromImage($sample)
      try {
        $sg.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
        $sg.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
        $sg.DrawImageUnscaled($faceImage, 0, 0)
        $bodyLines = @($t.samples)
        $linePitch = 24
        $blockHeight = 7 * 2 + ($bodyLines.Count - 1) * $linePitch
        $top = [int][Math]::Floor(130.0 - $blockHeight / 2.0)
        $textColor = New-Color $t.text
        for ($li = 0; $li -lt $bodyLines.Count; $li++) {
          $lineText = [string]$bodyLines[$li]
          $lineW = Measure-PixelText $lineText 2
          $lineX = [int][Math]::Floor(($FaceWidth - $lineW) / 2.0)
          Draw-PixelText $sg $lineText 2 2 $lineX ($top + $li * $linePitch) $textColor
        }
      } finally {
        $sg.Dispose()
      }

      $plateX = $cellX + 20
      $plateY = $cellY + 16
      # Shadow, outer edge, brushed steel frame with bevel, inner groove, printed face.
      Fill-Rect $g ($plateX + 5) ($plateY + 6) 560 440 ([System.Drawing.Color]::FromArgb(105, 0, 0, 0))
      Fill-Rect $g ($plateX - 2) ($plateY - 2) 564 444 (New-Color '090A0B')
      Fill-Rect $g $plateX $plateY 560 440 (New-Color '4A5056')
      Fill-Rect $g $plateX $plateY 560 4 (New-Color '9AA1A8')
      Fill-Rect $g $plateX $plateY 4 440 (New-Color '7C838A')
      Fill-Rect $g $plateX ($plateY + 436) 560 4 (New-Color '2A2E32')
      Fill-Rect $g ($plateX + 556) $plateY 4 440 (New-Color '34393E')
      Fill-Rect $g ($plateX + 16) ($plateY + 16) 528 408 (New-Color '111315')
      $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
      $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
      $g.DrawImage($sample, (New-Object System.Drawing.Rectangle(($plateX + 20), ($plateY + 20), 520, 400)))
      $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
    } finally {
      $sample.Dispose()
      $faceImage.Dispose()
    }

    $caption = '{0}  -  sample body text' -f $t.label
    $textColor = New-Color $t.labelColor
    if ($t.id -eq 'mandatory') { $textColor = New-Color '9CC7EA' }
    $captionBrush = New-Object System.Drawing.SolidBrush $textColor
    $g.DrawString($caption, $captionFont, $captionBrush, [single]($cellX + 34), [single]($cellY + 466))
    $captionBrush.Dispose()
  }

  # Legend cell (row 2, column 4).
  $legendX = 3 * $TileW + 34
  $legendY = $TileH + 24
  Fill-Rect $g $legendX $legendY 532 2 (New-Color '4A4A4E')
  $legendBrush = New-Object System.Drawing.SolidBrush (New-Color 'E8E8E8')
  $mutedBrush = New-Object System.Drawing.SolidBrush (New-Color 'AFAFAF')
  $g.DrawString('NTM DOORS SAFETY SIGNAGE', $legendTitleFont, $legendBrush, [single]$legendX, [single]($legendY + 14))
  $notes = @(
    '7 fixed templates, no header icons',
    'Header strip: fixed signal word only',
    'Body: 4 player lines, 16 characters each',
    'Blank body allowed; right-click to edit',
    'Anyone can edit; no ownership or locks',
    'Wall-mounted only, four horizontal facings',
    'Breaking drops a blank sign of the same template'
  )
  for ($li = 0; $li -lt $notes.Count; $li++) {
    $g.DrawString(($notes[$li]), $legendFont, $mutedBrush, [single]$legendX, [single]($legendY + 46 + $li * 21))
  }
  for ($si = 0; $si -lt $Templates.Count; $si++) {
    $t = $Templates[$si]
    $swatchCol = $si % 4
    $swatchRow = [int][Math]::Floor($si / 4)
    $swatchX = $legendX + $swatchCol * 128
    $swatchY = $legendY + 210 + $swatchRow * 70
    Fill-Rect $g $swatchX $swatchY 118 9 (New-Color $t.header)
    Fill-Rect $g $swatchX ($swatchY + 9) 118 9 (New-Color $t.labelColor)
    Fill-Rect $g $swatchX ($swatchY + 18) 118 9 (New-Color $t.body)
    $g.DrawString($t.id.ToUpperInvariant(), $captionFont, $mutedBrush, [single]$swatchX, [single]($swatchY + 31))
  }
  $legendBrush.Dispose(); $mutedBrush.Dispose()

  Save-Bitmap $sheet.Bitmap $PreviewOut
} finally {
  $sheet.Graphics.Dispose()
  $sheet.Bitmap.Dispose()
  $captionFont.Dispose()
  $legendTitleFont.Dispose()
  $legendFont.Dispose()
}
Write-Output ("preview {0} ({1}x{2})" -f $PreviewOut, $PreviewW, $PreviewH)
Write-Output 'signage assets generated successfully'
