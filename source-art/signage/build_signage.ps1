# SPDX-License-Identifier: GPL-3.0-only
param(
  [string]$ObjOut = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\safety_sign.obj'),
  [string]$TextureDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\models\doors\safety_sign'),
  [string]$ItemTextureDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\items'),
  [string]$ItemModelDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\item'),
  [string]$PreviewOut = (Join-Path $PSScriptRoot 'preview_signage.png')
)

# Builds the runtime and source-art assets for the NTM Doors safety sign family (ntmdoors:safety_sign):
#   * seven 260x200 reference-style printed faces: rounded-corner colored rim, dark keyline/header
#     strip, bold smooth sans-serif signal word and a plain flat body, with no 3D frame,
#   * the ultra-thin flat runtime OBJ (single Face quad, NORTH-authored, 0.5 model pixel off the wall),
#   * seven 64x64 flat inventory icons and item model JSON stubs,
#   * preview_signage.png, a source-art contact sheet with sample player text.
#
# The sign face is rendered at 4x supersampling with an original procedural rounded shape and an
# original thick-stroke vector sans-serif alphabet defined below, then downsampled. No system or
# third-party font, image, vector or texture is used. Palette source: ISO 3864-2/3864-4 and
# ANSI Z535 hazard-level colours.

$ErrorActionPreference = 'Stop'
$inv = [System.Globalization.CultureInfo]::InvariantCulture
Add-Type -AssemblyName System.Drawing

# Exact premultiplied-alpha box downsampler for the 4x supersampled sign renders. It avoids the
# dark/bright halos that bicubic downsampling creates around high-contrast text and rounded edges.
if (-not ('SignagePixels' -as [type])) {
  Add-Type -TypeDefinition @'
using System;
public static class SignagePixels {
    public static byte[] Downsample(byte[] src, int srcW, int srcH, int factor, int outW, int outH) {
        byte[] dst = new byte[outW * outH * 4];
        for (int y = 0; y < outH; y++) {
            for (int x = 0; x < outW; x++) {
                long sa = 0, sr = 0, sg = 0, sb = 0, count = 0;
                for (int dy = 0; dy < factor; dy++) {
                    int sy = y * factor + dy;
                    if (sy >= srcH) continue;
                    for (int dx = 0; dx < factor; dx++) {
                        int sx = x * factor + dx;
                        if (sx >= srcW) continue;
                        int i = (sy * srcW + sx) * 4;
                        long a = src[i + 3];
                        sa += a;
                        sb += (long)src[i] * a;
                        sg += (long)src[i + 1] * a;
                        sr += (long)src[i + 2] * a;
                        count++;
                    }
                }
                int o = (y * outW + x) * 4;
                if (sa == 0) {
                    dst[o] = 0; dst[o + 1] = 0; dst[o + 2] = 0; dst[o + 3] = 0;
                } else {
                    dst[o] = (byte)Math.Round((double)sb / sa);
                    dst[o + 1] = (byte)Math.Round((double)sg / sa);
                    dst[o + 2] = (byte)Math.Round((double)sr / sa);
                    dst[o + 3] = (byte)Math.Round((double)sa / count);
                }
            }
        }
        return dst;
    }
}
'@
}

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

function New-RoundedPath([single]$x, [single]$y, [single]$w, [single]$h, [single]$r) {
  $path = New-Object System.Drawing.Drawing2D.GraphicsPath
  $d = [single](2.0 * $r)
  $path.AddArc($x, $y, $d, $d, 180.0, 90.0)
  $path.AddArc([single]($x + $w - $d), $y, $d, $d, 270.0, 90.0)
  $path.AddArc([single]($x + $w - $d), [single]($y + $h - $d), $d, $d, 0.0, 90.0)
  $path.AddArc($x, [single]($y + $h - $d), $d, $d, 90.0, 90.0)
  $path.CloseFigure()
  return $path
}

function Fill-RoundedRect([System.Drawing.Graphics]$g, [single]$x, [single]$y, [single]$w, [single]$h, [single]$r, [System.Drawing.Color]$color) {
  $path = New-RoundedPath $x $y $w $h $r
  $brush = New-Object System.Drawing.SolidBrush $color
  try { $g.FillPath($brush, $path) } finally { $brush.Dispose(); $path.Dispose() }
}

function Convert-Downsampled([System.Drawing.Bitmap]$src, [int]$outW, [int]$outH) {
  $factor = [int]($src.Width / $outW)
  $srcRect = New-Object System.Drawing.Rectangle 0, 0, $src.Width, $src.Height
  $srcData = $src.LockBits($srcRect, [System.Drawing.Imaging.ImageLockMode]::ReadOnly,
    [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  try {
    $srcBytes = New-Object byte[] ($srcData.Stride * $src.Height)
    [System.Runtime.InteropServices.Marshal]::Copy($srcData.Scan0, $srcBytes, 0, $srcBytes.Length)
  } finally {
    $src.UnlockBits($srcData)
  }
  $dstBytes = [SignagePixels]::Downsample($srcBytes, $src.Width, $src.Height, $factor, $outW, $outH)
  $dst = New-Object System.Drawing.Bitmap $outW, $outH, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  $dstRect = New-Object System.Drawing.Rectangle 0, 0, $outW, $outH
  $dstData = $dst.LockBits($dstRect, [System.Drawing.Imaging.ImageLockMode]::WriteOnly,
    [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  try {
    [System.Runtime.InteropServices.Marshal]::Copy($dstBytes, 0, $dstData.Scan0, $dstBytes.Length)
  } finally {
    $dst.UnlockBits($dstData)
  }
  return $dst
}

# ---------------------------------------------------------------- 5x7 pixel font for preview body samples only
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

# ---------------------------------------------------------------- original thick-stroke vector sans-serif alphabet
# Glyphs live on a centerline grid y = 0..6 with a 1.35-unit pen, giving a bold 7.35-unit cap height.
# The paths are original geometry (not a system font) and are rendered antialiased at 4x.
$script:FontPen = 1.35
$script:FontGap = 0.85
$script:FontHeightUnits = 6.0
$script:GlyphWidths = @{
  'A' = 4.4; 'B' = 3.8; 'C' = 4.1; 'D' = 4.0; 'E' = 3.5; 'F' = 3.3; 'G' = 4.3;
  'H' = 4.0; 'I' = 0.0; 'J' = 3.2; 'K' = 4.0; 'L' = 3.2; 'M' = 5.2; 'N' = 4.1;
  'O' = 4.4; 'P' = 3.9; 'Q' = 4.4; 'R' = 4.0; 'S' = 3.9; 'T' = 4.0; 'U' = 4.0;
  'V' = 4.4; 'W' = 5.8; 'X' = 4.0; 'Y' = 4.2; 'Z' = 4.0; ' ' = 2.2
}

function Get-GlyphWidth([string]$ch) {
  if ($script:GlyphWidths.ContainsKey($ch)) { return [double]$script:GlyphWidths[$ch] }
  return 2.2
}

function Measure-VectorText([string]$text) {
  $upper = $text.ToUpperInvariant()
  $cursor = 0.0
  $have = $false
  for ($i = 0; $i -lt $upper.Length; $i++) {
    $ch = [string]$upper[$i]
    if ($ch -eq ' ') { $cursor += 2.2; continue }
    if ($have) { $cursor += $script:FontGap }
    $cursor += (Get-GlyphWidth $ch) + $script:FontPen
    $have = $true
  }
  return $cursor
}

function Draw-VectorGlyph([System.Drawing.Graphics]$g, [string]$ch, [double]$baseX, [double]$baseY, [double]$unit, [double]$penPx, [System.Drawing.Color]$color) {
  $path = New-Object System.Drawing.Drawing2D.GraphicsPath
  function X([double]$v) { return [single]($baseX + $v * $unit) }
  function Y([double]$v) { return [single]($baseY + $v * $unit) }
  function NF() { $path.StartFigure() }
  function CF() { $path.CloseFigure() }
  function L([double]$x1, [double]$y1, [double]$x2, [double]$y2) {
    $path.AddLine((X $x1), (Y $y1), (X $x2), (Y $y2))
  }
  function A([double]$cx, [double]$cy, [double]$rx, [double]$ry, [double]$start, [double]$sweep) {
    $path.AddArc((X ($cx - $rx)), (Y ($cy - $ry)), [single](2.0 * $rx * $unit), [single](2.0 * $ry * $unit), [single]$start, [single]$sweep)
  }
  function BZ([double]$c1x, [double]$c1y, [double]$c2x, [double]$c2y, [double]$ex, [double]$ey) {
    $path.AddBezier((X $c1x), (Y $c1y), (X $c2x), (Y $c2y), (X $ex), (Y $ey))
  }
  function E([double]$cx, [double]$cy, [double]$rx, [double]$ry) {
    $path.AddEllipse((X ($cx - $rx)), (Y ($cy - $ry)), [single](2.0 * $rx * $unit), [single](2.0 * $ry * $unit))
  }

  switch ($ch) {
    'A' { L 0 6 2.2 0; L 2.2 0 4.4 6; NF; L 0.65 4.2 3.75 4.2 }
    'B' {
      L 0 6 0 0; L 0 0 1.8 0; A 1.8 1.5 1.85 1.5 -90 180; L 1.8 3.0 0 3.0
      NF; A 1.8 4.5 2.05 1.5 -90 180; L 1.8 6.0 0 6.0
    }
    'C' { A 2.05 3.0 2.05 3.0 45 270 }
    'D' { L 0 6 0 0; L 0 0 1.9 0; A 1.9 3.0 2.1 3.0 -90 180; L 1.9 6.0 0 6.0; CF }
    'E' { L 3.5 0 0 0; L 0 0 0 6; L 0 6 3.5 6; NF; L 0 3.0 2.9 3.0 }
    'F' { L 3.3 0 0 0; L 0 0 0 6; NF; L 0 3.0 2.7 3.0 }
    'G' {
      A 2.15 3.0 2.15 3.0 25 270
      NF; L 2.35 3.2 4.3 3.2; L 4.3 3.2 4.3 4.15
    }
    'H' { L 0 0 0 6; NF; L 4.0 0 4.0 6; NF; L 0 3.0 4.0 3.0 }
    'I' { L 0 0 0 6 }
    'J' { L 3.2 0 3.2 4.1; A 1.6 4.1 1.6 1.9 0 180; L 0 4.1 0 4.55 }
    'K' { L 0 0 0 6; NF; L 4.0 0 0.15 3.25; NF; L 0.85 2.65 4.0 6.0 }
    'L' { L 0 0 0 6; L 0 6 3.2 6 }
    'M' { L 0 6 0 0; L 0 0 2.6 4.2; L 2.6 4.2 5.2 0; L 5.2 0 5.2 6 }
    'N' { L 0 6 0 0; L 0 0 4.1 6; L 4.1 6 4.1 0 }
    'O' { E 2.2 3.0 2.2 3.0 }
    'P' { L 0 6 0 0; L 0 0 1.9 0; A 1.9 1.8 2.0 1.8 -90 180; L 1.9 3.6 0 3.6 }
    'Q' { E 2.2 3.0 2.2 3.0; NF; L 2.7 4.55 4.35 6.25 }
    'R' {
      L 0 6 0 0; L 0 0 1.9 0; A 1.9 1.8 2.0 1.8 -90 180; L 1.9 3.6 0 3.6
      NF; L 2.0 3.6 4.0 6.0
    }
    'S' {
      L 3.5 1.15 3.55 1.15
      BZ 3.35 0.35 2.7 0.0 1.95 0.0
      BZ 1.05 0.0 0.2 0.5 0.2 1.55
      BZ 0.2 2.65 1.0 2.95 1.95 3.0
      BZ 2.9 3.05 3.7 3.3 3.7 4.35
      BZ 3.7 5.3 2.95 6.0 1.9 6.0
      BZ 1.0 6.0 0.3 5.55 0.05 4.65
    }
    'T' { L 0 0 4.0 0; NF; L 2.0 0 2.0 6 }
    'U' { L 0 0 0 3.1; A 2.0 3.1 2.0 2.9 180 -180; L 4.0 3.1 4.0 0 }
    'V' { L 0 0 2.2 6; L 2.2 6 4.4 0 }
    'W' { L 0 0 1.45 6; L 1.45 6 2.9 1.8; L 2.9 1.8 4.35 6; L 4.35 6 5.8 0 }
    'X' { L 0 0 4.0 6; NF; L 4.0 0 0 6 }
    'Y' { L 0 0 2.1 3.1; L 2.1 3.1 4.2 0; NF; L 2.1 3.1 2.1 6 }
    'Z' { L 0 0 4.0 0; L 4.0 0 0 6; L 0 6 4.0 6 }
    default { }
  }

  $pen = New-Object System.Drawing.Pen $color, ([single]$penPx)
  try {
    $pen.LineJoin = [System.Drawing.Drawing2D.LineJoin]::Miter
    $pen.MiterLimit = 2.0
    $pen.StartCap = [System.Drawing.Drawing2D.LineCap]::Flat
    $pen.EndCap = [System.Drawing.Drawing2D.LineCap]::Flat
    $g.DrawPath($pen, $path)
  } finally {
    $pen.Dispose()
    $path.Dispose()
  }
}

function Draw-VectorText([System.Drawing.Graphics]$g, [string]$text, [double]$centerX, [double]$centerY, [double]$maxW, [double]$maxH, [System.Drawing.Color]$color) {
  $upper = $text.ToUpperInvariant()
  $widthUnits = Measure-VectorText $upper
  if ($widthUnits -le 0.0) { return }
  $unitH = $maxH / ($script:FontHeightUnits + $script:FontPen)
  $unitW = $maxW / $widthUnits
  $unit = [Math]::Min($unitH, $unitW)
  $penPx = $script:FontPen * $unit
  $startX = $centerX - $widthUnits * $unit * 0.5
  $topY = $centerY - ($script:FontHeightUnits + $script:FontPen) * $unit * 0.5
  $baseY = $topY + $penPx * 0.5

  $cursor = 0.0
  $have = $false
  for ($i = 0; $i -lt $upper.Length; $i++) {
    $ch = [string]$upper[$i]
    if ($ch -eq ' ') { $cursor += 2.2; continue }
    if ($have) { $cursor += $script:FontGap }
    $w = Get-GlyphWidth $ch
    $baseX = $startX + $cursor * $unit + $penPx * 0.5
    Draw-VectorGlyph $g $ch $baseX $baseY $unit $penPx $color
    $cursor += $w + $script:FontPen
    $have = $true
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
$HeaderBottom = 68

# Renders the reference-style flat face at any resolution using 4x supersampling:
#   outer rounded rim (body colour, 4px) -> rounded keyline (header colour, 4px) ->
#   rounded inner surface -> clipped header strip (y 0..68 in 260x200 space) with the bold
#   signal word -> flat body. The corners outside the rounded outer rim stay transparent.
function New-FlatSignBitmap([System.Collections.IDictionary]$template, [int]$outW, [int]$outH) {
  $ss = 4
  $srcW = $outW * $ss
  $srcH = $outH * $ss
  $k = [double]$srcW / 260.0
  $bodyColor = New-Color $template.body
  $headerColor = New-Color $template.header
  $labelColor = New-Color $template.labelColor

  $canvas = New-Canvas $srcW $srcH
  try {
    $g = $canvas.Graphics
    $g.Clear([System.Drawing.Color]::Transparent)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality

    # Rounded colored rim and inner keyline.
    Fill-RoundedRect $g 0 0 $srcW $srcH (14.0 * $k) $bodyColor
    Fill-RoundedRect $g (4.0 * $k) (4.0 * $k) (252.0 * $k) (192.0 * $k) (10.0 * $k) $headerColor

    # Inner rounded surface: flat body colour, then the header strip clipped to the rounded top.
    $inner = New-RoundedPath (8.0 * $k) (8.0 * $k) (244.0 * $k) (184.0 * $k) (6.0 * $k)
    $bodyBrush = New-Object System.Drawing.SolidBrush $bodyColor
    $headerBrush = New-Object System.Drawing.SolidBrush $headerColor
    try {
      $g.FillPath($bodyBrush, $inner)
      $g.SetClip($inner)
      $g.FillRectangle($headerBrush, 0, 0, $srcW, [single]($HeaderBottom * $k))
      $g.ResetClip()
    } finally {
      $inner.Dispose()
      $bodyBrush.Dispose()
      $headerBrush.Dispose()
    }

    # Bold smooth header word, centred in the header strip (logical y 8..68).
    Draw-VectorText $g $template.label (130.0 * $k) (38.0 * $k) (228.0 * $k) (40.0 * $k) $labelColor

    return (Convert-Downsampled $canvas.Bitmap $outW $outH)
  } finally {
    $canvas.Graphics.Dispose()
    $canvas.Bitmap.Dispose()
  }
}

# ---------------------------------------------------------------- printed face textures (260x200)
foreach ($t in $Templates) {
  $facePath = Join-Path $TextureDir ($t.id + '.png')
  $face = New-FlatSignBitmap $t $FaceWidth $FaceHeight
  try {
    Save-Bitmap $face $facePath
  } finally {
    $face.Dispose()
  }
  Write-Output ("face {0,-10} {1}x{2} rounded keyline header={3} label={4} body={5} text={6}" -f $t.id, $FaceWidth, $FaceHeight, $t.header, $t.labelColor, $t.body, $t.text)
}

# Remove the old separate frame tile if present so the runtime asset tree never keeps an orphan.
$legacyFrame = Join-Path $TextureDir 'frame.png'
if (Test-Path -LiteralPath $legacyFrame) { Remove-Item -LiteralPath $legacyFrame -Force }

# ---------------------------------------------------------------- flat 64x64 item icons + item model JSON
foreach ($t in $Templates) {
  $icon = New-Object System.Drawing.Bitmap 64, 64, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  $face = New-FlatSignBitmap $t 64 48
  try {
    $ig = [System.Drawing.Graphics]::FromImage($icon)
    try {
      $ig.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
      $ig.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
      $ig.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
      $ig.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
      $ig.Clear([System.Drawing.Color]::Transparent)
      $ig.DrawImageUnscaled($face, 0, 8)
    } finally {
      $ig.Dispose()
    }
    Save-Bitmap $icon (Join-Path $ItemTextureDir ('safety_sign_' + $t.id + '.png'))
  } finally {
    $face.Dispose()
    $icon.Dispose()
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
Write-Output 'items  64x64 flat icons and model stubs for 7 templates'

# ---------------------------------------------------------------- runtime OBJ (flat Face only)
# Dimensions mirror com.ntmdoors.sign.SafetySignLayout.
$BP = 1.0 / 16.0
$PanelW = 13.0 * $BP
$PanelH = 9.75 * $BP
$HalfW = $PanelW * 0.5
$PanelY0 = 0.5 - $PanelH * 0.5
$PanelY1 = 0.5 + $PanelH * 0.5
$WallZ = 0.5
$SurfaceOffset = 0.5 * $BP
$FaceZ = $WallZ - $SurfaceOffset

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

$script:ObjLines.Add('# NTM Doors flat wall-mounted safety sign (ntmdoors:safety_sign)')
$script:ObjLines.Add('# Generated by source-art/signage/build_signage.ps1.')
$script:ObjLines.Add('# 1 unit = 1 block; NORTH-authored (front = -Z); cell centre at (0, 0.5, 0); wall at z = +0.5.')
$script:ObjLines.Add('# Ultra-thin: one flat printed Face quad 0.5 model pixel off the wall; no separate frame mesh.')
$script:ObjLines.Add('g Face')
# Flat printed face, viewed from -Z: local +X is the viewer's left. OBJ V is bottom-up; ObjModel flips it.
Add-ObjTri ([double[]]@($HalfW, $PanelY1, $FaceZ)) ([double[]]@($HalfW, $PanelY0, $FaceZ)) ([double[]]@(-$HalfW, $PanelY0, $FaceZ)) ([double[]]@(0, 0, -1)) ([double[]]@(0, 1)) ([double[]]@(0, 0)) ([double[]]@(1, 0))
Add-ObjTri ([double[]]@($HalfW, $PanelY1, $FaceZ)) ([double[]]@(-$HalfW, $PanelY0, $FaceZ)) ([double[]]@(-$HalfW, $PanelY1, $FaceZ)) ([double[]]@(0, 0, -1)) ([double[]]@(0, 1)) ([double[]]@(1, 0)) ([double[]]@(1, 1))

[System.IO.File]::WriteAllText($ObjOut, (($script:ObjLines -join "`n") + "`n"), $Utf8NoBom)
$triCount = @($script:ObjLines | Where-Object { $_.StartsWith('f ') }).Count
Write-Output ("obj    {0} triangles, flat face x +/-{1} y {2}..{3} z {4} (offset {5} from wall)" -f $triCount, (Get-Inv $HalfW), (Get-Inv $PanelY0), (Get-Inv $PanelY1), (Get-Inv $FaceZ), (Get-Inv $SurfaceOffset))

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

    $sign = New-FlatSignBitmap $t 520 400
    try {
      $sg = [System.Drawing.Graphics]::FromImage($sign)
      try {
        $sg.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
        $sg.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
        $sg.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
        $bodyLines = @($t.samples)
        $sampleScale = 4
        $linePitch = 48
        $blockHeight = 7 * $sampleScale + ($bodyLines.Count - 1) * $linePitch
        $top = [int][Math]::Floor(400.0 * 0.65 - $blockHeight / 2.0)
        $textColor = New-Color $t.text
        for ($li = 0; $li -lt $bodyLines.Count; $li++) {
          $lineText = [string]$bodyLines[$li]
          $lineW = Measure-PixelText $lineText $sampleScale
          $lineX = [int][Math]::Floor((520.0 - $lineW) / 2.0)
          Draw-PixelText $sg $lineText $sampleScale $sampleScale $lineX ($top + $li * $linePitch) $textColor
        }
      } finally {
        $sg.Dispose()
      }
      $g.DrawImageUnscaled($sign, ($cellX + 40), ($cellY + 20))
    } finally {
      $sign.Dispose()
    }

    $caption = '{0}  -  flat face, sample body text' -f $t.label
    $textColor = New-Color $t.labelColor
    if ($t.id -eq 'mandatory') { $textColor = New-Color '9CC7EA' }
    $captionBrush = New-Object System.Drawing.SolidBrush $textColor
    $g.DrawString($caption, $captionFont, $captionBrush, [single]($cellX + 40), [single]($cellY + 438))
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
    'Rounded corner rim + dark keyline, like printed safety labels',
    'Bold smooth sans-serif signal word on a dark header strip',
    'Flat single face sits 0.5 model pixel off the wall',
    'Body: 4 plain player lines, 16 characters each',
    'Blank body allowed; simple editor: preview, 4 fields, Clear/Shift, Cancel/Done',
    'Anyone can edit; breaking drops a blank sign of the same template'
  )
  for ($li = 0; $li -lt $notes.Count; $li++) {
    $g.DrawString(($notes[$li]), $legendFont, $mutedBrush, [single]$legendX, [single]($legendY + 46 + $li * 21))
  }
  for ($si = 0; $si -lt $Templates.Count; $si++) {
    $t = $Templates[$si]
    $swatchCol = $si % 4
    $swatchRow = [int][Math]::Floor($si / 4)
    $swatchX = $legendX + $swatchCol * 128
    $swatchY = $legendY + 220 + $swatchRow * 70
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
