# SPDX-License-Identifier: GPL-3.0-only
param(
  [string]$ObjOut = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\safety_sign.obj'),
  [string]$TextureDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\models\doors\safety_sign'),
  [string]$ItemTextureDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\items'),
  [string]$ItemModelDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\item'),
  [string]$PreviewOut = (Join-Path $PSScriptRoot 'preview_signage.png')
)

# Builds the runtime and source-art assets for the NTM Doors safety sign family (ntmdoors:safety_sign):
#   * fifteen 260x200 printed faces, no 3D frame:
#       - CAUTION, MANDATORY and PROHIBITED use the rounded colored rim + dark keyline/header
#         layout with a bold Open Sans Bold signal word and a plain flat body;
#       - WARNING uses its owner-supplied reference: bright yellow rounded plate, black
#         keyline/header band with a tall heavy yellow WARNING word and a yellow body;
#       - DANGER uses its owner-supplied reference: white rounded card with a thin outer outline,
#         white rim, black inner frame/header, white-outlined red oval with heavy white DANGER
#         lettering and a light flat body with dark player text;
#       - NOTICE uses its owner-supplied reference: white rounded card with a thin outer outline,
#         MANDATORY-blue (#215E8F) rectangular header band with a heavy white NOTICE word and a
#         light body;
#       - EMERGENCY uses its owner-supplied reference: red plate with a thin black outer outline,
#         white rim, diagonal red/white caution-stripe border, heavy white EMERGENCY header word
#         and a red body for white player text;
#       - BLUE, YELLOW, ORANGE, GREEN, BLACK, RED and WHITE are headerless colour signs with the
#         same rounded rim/keyline frame but no header band or word: black borders on
#         YELLOW/ORANGE/WHITE, white borders on BLUE/GREEN/BLACK/RED (and matching #FFFFFF text on
#         those four), and the whole inner plate for up to six body lines;
#       - ROOM_PLAQUE is a two-line slim plaque: a 260x112 black (#0A0A0A) rounded plate with a
#         4px white frame centered in the transparent 260x200 face, white text and a 150% default
#         text scale (plate spans y=44..156, inner field 244x96 at x=8..252, y=52..148). Six
#         extra faces (room_plaque_blue/yellow/orange/green/red/white.png) reuse the headerless
#         sign palettes (border, body, text) as screwdriver-cycled colour skins; BLACK is the
#         default room_plaque.png.
#   * the ultra-thin flat runtime OBJ (single Face quad, NORTH-authored, 0.0005 block off the wall),
#   * post.png, the 16x16 oak wooden standing-sign post texture (standing signs reuse the same flat
#     face translated up onto the post's front plane),
#   * back_full.png and back_plaque.png, the 260x200 white RGB + alpha silhouette masks of the
#     rounded full-face plates and the slim centered room plaque, tinted at runtime by each
#     template or skin's primary body colour for the plain back face,
#   * body_font.png + body_font.txt, the runtime Open Sans Bold white alpha glyph atlas (printable
#     ASCII 32..126, 16x8 cells of 32x32 logical px; the 95 glyphs fill six rows) and its
#     advance/vertical metrics,
#   * fifteen 64x64 flat inventory icons and item model JSON stubs,
#   * preview_signage.png, a source-art contact sheet with sample player text drawn from that atlas.
#
# Every face, glyph and the body atlas are rendered at 4x supersampling with procedural shapes and
# GDI+ outline paths from Open Sans Bold / ExtraBold (SIL OFL 1.1; fonts/OpenSans-Bold.ttf,
# fonts/OpenSans-ExtraBold.ttf and fonts/OFL.txt), then downsampled with an exact
# premultiplied-alpha box filter. The TTFs and license are source-art only and are not packaged in
# the jar; only the rasterized textures, atlas and metrics are shipped. Palette source: ISO
# 3864-2/3864-4 and ANSI Z535 hazard-level colours; WARNING, DANGER and NOTICE also follow
# supplied references.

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

    /** Forces RGB to white in every pixel while preserving alpha, avoiding dark fringes when a tinted
     *  glyph atlas is magnified or filtered against its transparent background. */
    public static void ForceWhiteRgb(byte[] data, int width, int height, int stride) {
        for (int y = 0; y < height; y++) {
            int row = y * stride;
            for (int x = 0; x < width; x++) {
                int i = row + x * 4;
                data[i] = 255;
                data[i + 1] = 255;
                data[i + 2] = 255;
            }
        }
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

function Set-WhiteRgb([System.Drawing.Bitmap]$bmp) {
  $rect = New-Object System.Drawing.Rectangle 0, 0, $bmp.Width, $bmp.Height
  $data = $bmp.LockBits($rect, [System.Drawing.Imaging.ImageLockMode]::ReadWrite,
    [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  try {
    $bytes = New-Object byte[] ($data.Stride * $bmp.Height)
    [System.Runtime.InteropServices.Marshal]::Copy($data.Scan0, $bytes, 0, $bytes.Length)
    [SignagePixels]::ForceWhiteRgb($bytes, $bmp.Width, $bmp.Height, $data.Stride)
    [System.Runtime.InteropServices.Marshal]::Copy($bytes, 0, $data.Scan0, $bytes.Length)
  } finally {
    $bmp.UnlockBits($data)
  }
}

# ---------------------------------------------------------------- Open Sans font files (source-art only)
$HeaderFontPath = Join-Path $PSScriptRoot 'fonts\OpenSans-Bold.ttf'
if (-not (Test-Path -LiteralPath $HeaderFontPath)) { throw "Missing Open Sans Bold font: $HeaderFontPath" }
$script:HeaderFontCollection = New-Object System.Drawing.Text.PrivateFontCollection
$script:HeaderFontCollection.AddFontFile($HeaderFontPath)
$script:HeaderFontFamily = $script:HeaderFontCollection.Families[0]

$DangerFontPath = Join-Path $PSScriptRoot 'fonts\OpenSans-ExtraBold.ttf'
if (-not (Test-Path -LiteralPath $DangerFontPath)) { throw "Missing Open Sans ExtraBold font: $DangerFontPath" }
$script:DangerFontCollection = New-Object System.Drawing.Text.PrivateFontCollection
$script:DangerFontCollection.AddFontFile($DangerFontPath)
$script:DangerFontFamily = $script:DangerFontCollection.Families[0]

# ---------------------------------------------------------------- Open Sans Bold body font atlas
# Runtime body text uses a 512x256 white alpha glyph atlas (16x8 cells of 32x32 logical face
# pixels; printable ASCII 32..126 fills six rows) plus a small metrics file. Both are generated
# from Open Sans Bold at 4x supersampling, then downsampled with the same premultiplied-alpha box
# filter as the faces. The TTF stays source-art only; only the rasterized atlas and metrics ship.
$BodyFontColumns = 16
$BodyFontRows = 8
$BodyFontCell = 32
$BodyFontFirst = 32
$BodyFontCount = 95
$BodyFontEm = 23
$BodyFontBaseline = 25
$BodyFontPadX = 3
$BodyFontAscent = 18
$BodyFontDescent = 6
$BodyFontLinePitch = 26
$BodyFontMaxLineWidth = 226
$BodyFontSs = 4
$BodyFontAtlasW = $BodyFontColumns * $BodyFontCell
$BodyFontAtlasH = $BodyFontRows * $BodyFontCell
$BodyFontStyle = [int][System.Drawing.FontStyle]::Bold
$BodyFontPoint = New-Object System.Drawing.PointF 0, 0
$BodyFontFormat = [System.Drawing.StringFormat]::GenericTypographic
$BodyFontAdvancesMilli = New-Object 'int[]' $BodyFontCount

$bodyMeasureFont = New-Object System.Drawing.Font($script:HeaderFontFamily,
  [single]($BodyFontEm * $BodyFontSs), [System.Drawing.FontStyle]::Bold,
  [System.Drawing.GraphicsUnit]::Pixel)
$bodyProbeBmp = New-Object System.Drawing.Bitmap 8, 8
$bodyProbeG = [System.Drawing.Graphics]::FromImage($bodyProbeBmp)
try {
  $hPath = New-Object System.Drawing.Drawing2D.GraphicsPath
  try {
    $hPath.AddString('H', $script:HeaderFontFamily, $BodyFontStyle,
      [single]($BodyFontEm * $BodyFontSs), $BodyFontPoint, $BodyFontFormat)
    $bodyBaselineFromOrigin = [double]$hPath.GetBounds().Bottom
  } finally {
    $hPath.Dispose()
  }

  for ($c = $BodyFontFirst; $c -lt $BodyFontFirst + $BodyFontCount; $c++) {
    $ch = [string][char]$c
    if ($c -eq 32) {
      # GenericTypographic trims a lone space, so derive its advance from two reference letters.
      $withSpace = $bodyProbeG.MeasureString(('H' + $ch + 'H'), $bodyMeasureFont,
        $BodyFontPoint, $BodyFontFormat).Width
      $withoutSpace = $bodyProbeG.MeasureString('HH', $bodyMeasureFont,
        $BodyFontPoint, $BodyFontFormat).Width
      $widthPx = $withSpace - $withoutSpace
    } else {
      $widthPx = $bodyProbeG.MeasureString($ch, $bodyMeasureFont, $BodyFontPoint,
        $BodyFontFormat).Width
    }
    $logicalAdvance = $widthPx / $BodyFontSs
    $BodyFontAdvancesMilli[$c - $BodyFontFirst] = [int][Math]::Round($logicalAdvance * 1000.0,
      [MidpointRounding]::AwayFromZero)
  }
} finally {
  $bodyProbeG.Dispose()
  $bodyProbeBmp.Dispose()
  $bodyMeasureFont.Dispose()
}

$bodyAtlasCanvas = New-Canvas ($BodyFontAtlasW * $BodyFontSs) ($BodyFontAtlasH * $BodyFontSs)
$bodyAtlas = $null
try {
  $ag = $bodyAtlasCanvas.Graphics
  $ag.Clear([System.Drawing.Color]::Transparent)
  $ag.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
  $ag.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
  $ag.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality
  $white = [System.Drawing.Color]::White
  $whiteBrush = New-Object System.Drawing.SolidBrush $white
  try {
    for ($c = $BodyFontFirst; $c -lt $BodyFontFirst + $BodyFontCount; $c++) {
      if ($c -eq 32) { continue }
      $index = $c - $BodyFontFirst
      $col = $index % $BodyFontColumns
      $row = [int][Math]::Floor($index / $BodyFontColumns)
      $cellX = $col * $BodyFontCell * $BodyFontSs
      $cellY = $row * $BodyFontCell * $BodyFontSs
      $path = New-Object System.Drawing.Drawing2D.GraphicsPath
      $matrix = New-Object System.Drawing.Drawing2D.Matrix
      try {
        $path.AddString([string][char]$c, $script:HeaderFontFamily, $BodyFontStyle,
          [single]($BodyFontEm * $BodyFontSs), $BodyFontPoint, $BodyFontFormat)
        $matrix.Translate([single]($cellX + $BodyFontPadX * $BodyFontSs),
          [single]($cellY + $BodyFontBaseline * $BodyFontSs - $bodyBaselineFromOrigin))
        $path.Transform($matrix)
        $bounds = $path.GetBounds()
        $cellRight = $cellX + $BodyFontCell * $BodyFontSs
        $cellBottom = $cellY + $BodyFontCell * $BodyFontSs
        if ($bounds.Left -lt $cellX -or $bounds.Top -lt $cellY -or
            $bounds.Right -gt $cellRight -or $bounds.Bottom -gt $cellBottom) {
          throw ("Body glyph '{0}' (code {1}) does not fit its {2}px cell" -f [char]$c, $c, $BodyFontCell)
        }
        $ag.FillPath($whiteBrush, $path)
      } finally {
        $matrix.Dispose()
        $path.Dispose()
      }
    }
  } finally {
    $whiteBrush.Dispose()
  }
  $bodyAtlas = Convert-Downsampled $bodyAtlasCanvas.Bitmap $BodyFontAtlasW $BodyFontAtlasH
  # White RGB in transparent pixels too: tinted linear sampling then never darkens glyph edges.
  Set-WhiteRgb $bodyAtlas
  Save-Bitmap $bodyAtlas (Join-Path $TextureDir 'body_font.png')
} finally {
  if ($null -ne $bodyAtlas) { $bodyAtlas.Dispose() }
  $bodyAtlasCanvas.Graphics.Dispose()
  $bodyAtlasCanvas.Bitmap.Dispose()
}

$bodyMetrics = New-Object System.Collections.Generic.List[string]
$bodyMetrics.Add('# NTM Doors safety sign body font metrics. Generated by source-art/signage/build_signage.ps1.')
$bodyMetrics.Add('# Open Sans Bold (SIL OFL 1.1), white alpha glyph atlas, printable ASCII 32..126.')
$bodyMetrics.Add('# Logical face pixels (260x200 face space); advance is in 1/1000 logical pixel.')
$bodyMetrics.Add(('atlas {0} {1}' -f $BodyFontAtlasW, $BodyFontAtlasH))
$bodyMetrics.Add(('cell {0}' -f $BodyFontCell))
$bodyMetrics.Add(('columns {0}' -f $BodyFontColumns))
$bodyMetrics.Add(('first {0}' -f $BodyFontFirst))
$bodyMetrics.Add(('count {0}' -f $BodyFontCount))
$bodyMetrics.Add(('padding {0}' -f $BodyFontPadX))
$bodyMetrics.Add(('baseline {0}' -f $BodyFontBaseline))
$bodyMetrics.Add(('ascent {0}' -f $BodyFontAscent))
$bodyMetrics.Add(('descent {0}' -f $BodyFontDescent))
$bodyMetrics.Add(('linePitch {0}' -f $BodyFontLinePitch))
$bodyMetrics.Add(('maxLineWidth {0}' -f $BodyFontMaxLineWidth))
for ($c = $BodyFontFirst; $c -lt $BodyFontFirst + $BodyFontCount; $c++) {
  $bodyMetrics.Add(('advance {0} {1}' -f $c, $BodyFontAdvancesMilli[$c - $BodyFontFirst]))
}
[System.IO.File]::WriteAllText((Join-Path $TextureDir 'body_font.txt'),
  (($bodyMetrics -join "`n") + "`n"), $Utf8NoBom)
$BodyFontFormat.Dispose()
Write-Output ("bodyfont {0}x{1} {2}x{3} cells, {4} glyphs, em={5} logical px" -f `
  $BodyFontAtlasW, $BodyFontAtlasH, $BodyFontColumns, $BodyFontRows, $BodyFontCount, $BodyFontEm)

function Measure-BodyText([string]$text) {
  if ([string]::IsNullOrEmpty($text)) { return 0.0 }
  $width = 0.0
  for ($i = 0; $i -lt $text.Length; $i++) {
    $index = [int][char]$text[$i] - $BodyFontFirst
    if ($index -ge 0 -and $index -lt $BodyFontCount) {
      $width += $BodyFontAdvancesMilli[$index] / 1000.0
    }
  }
  return $width
}

# Draws one body line at an explicit cell-top into the 2x contact-sheet sign using the same
# white atlas and metrics the runtime uses, tinted to the template text colour, so the preview
# matches the in-game face (including 4-line and 6-line used-line centring at 100% scale).
function Draw-BodyTextLineFromAtlas {
  param([System.Drawing.Graphics]$g, [System.Drawing.Bitmap]$atlas, [string]$text,
    [double]$centerX, [double]$cellTop, [double]$scale, [System.Drawing.Color]$color)
  $width = Measure-BodyText $text
  if ($width -le 0.0) { return }
  # $scale is the preview's pixel scale (2x face size times the template text scale).
  $logicalScale = $scale / 2.0
  $fit = 1.0
  if ($width * $logicalScale -gt $BodyFontMaxLineWidth) {
    $fit = $BodyFontMaxLineWidth / ($width * $logicalScale)
  }
  $cellH = $BodyFontCell * $logicalScale * 2.0
  $cellW = $BodyFontCell * $fit * $logicalScale * 2.0

  $attrs = New-Object System.Drawing.Imaging.ImageAttributes
  $matrix = New-Object System.Drawing.Imaging.ColorMatrix
  $matrix.Matrix00 = [single]($color.R / 255.0)
  $matrix.Matrix11 = [single]($color.G / 255.0)
  $matrix.Matrix22 = [single]($color.B / 255.0)
  $matrix.Matrix33 = [single]1.0
  $matrix.Matrix44 = [single]1.0
  $attrs.SetColorMatrix($matrix)
  $previousInterpolation = $g.InterpolationMode
  try {
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $pen = -$width * 0.5
    for ($i = 0; $i -lt $text.Length; $i++) {
      $code = [int][char]$text[$i]
      $index = $code - $BodyFontFirst
      if ($index -lt 0 -or $index -ge $BodyFontCount) { continue }
      if ($code -ne 32) {
        $col = $index % $BodyFontColumns
        $row = [int][Math]::Floor($index / $BodyFontColumns)
        $destX = [single]($centerX + ($pen - $BodyFontPadX) * $fit * $logicalScale * 2.0)
        $topY = [single]$cellTop
        $srcRect = New-Object System.Drawing.RectangleF ($col * $BodyFontCell),
          ($row * $BodyFontCell), $BodyFontCell, $BodyFontCell
        $destPoints = [System.Drawing.PointF[]]@(
          (New-Object System.Drawing.PointF $destX, $topY),
          (New-Object System.Drawing.PointF ([single]($destX + $cellW)), $topY),
          (New-Object System.Drawing.PointF $destX, ([single]($topY + $cellH))))
        $g.DrawImage($atlas, $destPoints, $srcRect,
          [System.Drawing.GraphicsUnit]::Pixel, $attrs)
      }
      $pen += $BodyFontAdvancesMilli[$index] / 1000.0
    }
  } finally {
    $g.InterpolationMode = $previousInterpolation
    $attrs.Dispose()
  }
}

# ---------------------------------------------------------------- Open Sans header/display lettering
# Header words are rasterized from Open Sans Bold (CAUTION, MANDATORY, EMERGENCY, PROHIBITED and
# preview captions) and Open Sans ExtraBold (WARNING, DANGER, NOTICE), both SIL OFL 1.1 (see
# fonts/OFL.txt), using GDI+ outline paths at 4x supersampling. The TTFs and license live only in
# source-art and are not packaged in the mod jar; only the resulting rasterized textures are
# shipped.
function Draw-HeaderText {
  param([System.Drawing.Graphics]$g, [string]$text, [double]$centerX, [double]$centerY,
    [double]$maxW, [double]$maxH, [System.Drawing.Color]$color,
    [System.Drawing.FontFamily]$fontFamily = $null)
  if ($null -eq $fontFamily) { $fontFamily = $script:HeaderFontFamily }
  $format = [System.Drawing.StringFormat]::GenericTypographic
  $style = [int][System.Drawing.FontStyle]::Bold
  $probe = New-Object System.Drawing.Drawing2D.GraphicsPath
  try {
    $probe.AddString($text, $fontFamily, $style, 100.0, [System.Drawing.PointF]::Empty, $format)
    $bounds = $probe.GetBounds()
    if ($bounds.Width -le 0.0 -or $bounds.Height -le 0.0) { return }
    $emSize = 100.0 * [Math]::Min($maxW / $bounds.Width, $maxH / $bounds.Height)
  } finally {
    $probe.Dispose()
  }

  $path = New-Object System.Drawing.Drawing2D.GraphicsPath
  $brush = New-Object System.Drawing.SolidBrush $color
  try {
    $path.AddString($text, $fontFamily, $style, [single]$emSize,
      [System.Drawing.PointF]::Empty, $format)
    $bounds = $path.GetBounds()
    $matrix = New-Object System.Drawing.Drawing2D.Matrix
    try {
      $matrix.Translate([single]($centerX - ($bounds.X + $bounds.Width / 2.0)),
        [single]($centerY - ($bounds.Y + $bounds.Height / 2.0)))
      $path.Transform($matrix)
    } finally {
      $matrix.Dispose()
    }
    $g.FillPath($brush, $path)
  } finally {
    $path.Dispose()
    $brush.Dispose()
  }
}

# ---------------------------------------------------------------- templates (item metadata order)
$Templates = @(
  [ordered]@{ id = 'warning'; style = 'standard'; label = 'WARNING'; header = '0A0A0A'; labelColor = 'FFE600'; body = 'FFE600'; text = '161616'; headerBottom = 80; headerMaxW = 230; headerMaxH = 46; headerFont = 'extrabold'; textCenter = 0.68; samples = @('HIGH VOLTAGE', 'AUTHORIZED', 'STAFF ONLY', 'KEEP OUT') },
  [ordered]@{ id = 'caution'; label = 'CAUTION'; header = '2B2B2B'; labelColor = 'F3AD1E'; body = 'F3AD1E'; text = '1B1B1B'; samples = @('SLIPPERY FLOOR', 'CLEAN UP SPILLS', 'IMMEDIATELY', 'KEEP CLEAR') },
  [ordered]@{ id = 'danger'; style = 'danger'; label = 'DANGER'; header = '0A0A0A'; labelColor = 'FFFFFF'; body = 'F2F2F2'; text = '1B1B1B'; accent = 'E31B23'; textCenter = 0.68; samples = @('TEST CHAMBER', 'DO NOT ENTER', 'RESTRICTED', 'AREA') },
  [ordered]@{ id = 'notice'; style = 'notice'; label = 'NOTICE'; header = '215E8F'; labelColor = 'FFFFFF'; body = 'FAFAFA'; text = '161616'; textCenter = 0.665; samples = @('SECTOR 07', 'CHECK IN HERE', 'ALL VISITORS', 'REPORT TO DESK') },
  [ordered]@{ id = 'mandatory'; label = 'MANDATORY'; header = 'EBEEEC'; labelColor = '215E8F'; body = '215E8F'; text = 'EBEEEC'; samples = @('EYE PROTECTION', 'REQUIRED', 'IN THIS AREA', 'AT ALL TIMES') },
  [ordered]@{ id = 'emergency'; style = 'emergency'; label = 'EMERGENCY'; header = 'E31B23'; outline = '0A0A0A'; rim = 'FFFFFF'; stripeWhite = 'FFFFFF'; labelColor = 'FFFFFF'; body = 'E31B23'; text = 'FFFFFF'; textCenter = 0.635; samples = @('FIRST AID KIT', 'ASSEMBLY POINT', 'LOCATED HERE', 'KEEP CLEAR') },
  [ordered]@{ id = 'prohibited'; label = 'PROHIBITED'; header = '9B2423'; labelColor = 'EBEEEC'; body = 'EBEEEC'; text = '2B2B2B'; samples = @('NO SMOKING', 'AT ANY TIME', 'IN THIS', 'FACILITY') },
  [ordered]@{ id = 'blue'; style = 'headerless'; border = 'FFFFFF'; body = '215E8F'; text = 'FFFFFF'; textCenter = 0.5; samples = @('AUTHORIZED', 'PERSONNEL', 'ONLY BEYOND', 'THIS POINT', 'SAFETY FIRST', 'KEEP CLEAR') },
  [ordered]@{ id = 'yellow'; style = 'headerless'; border = '0A0A0A'; body = 'FFE600'; text = '161616'; textCenter = 0.5; samples = @('FORKLIFTS IN', 'USE', 'TEST WRITING', 'KEEP CLEAR', 'WATCH STEP', 'NO ENTRY') },
  [ordered]@{ id = 'orange'; style = 'headerless'; border = '0A0A0A'; body = 'F3AD1E'; text = '1B1B1B'; textCenter = 0.5; samples = @('SLIPPERY', 'FLOOR', 'CLEAN UP', 'SPILLS', 'IMMEDIATELY', 'KEEP CLEAR') },
  [ordered]@{ id = 'green'; style = 'headerless'; border = 'FFFFFF'; body = '31865C'; text = 'FFFFFF'; textCenter = 0.5; samples = @('FIRST AID KIT', 'ASSEMBLY POINT', 'LOCATED HERE', 'KEEP CLEAR', 'EMERGENCY', 'EXIT ROUTE') },
  [ordered]@{ id = 'black'; style = 'headerless'; border = 'FFFFFF'; body = '0A0A0A'; text = 'FFFFFF'; textCenter = 0.5; samples = @('NO SMOKING', 'AT ANY TIME', 'IN THIS', 'FACILITY', 'VIOLATORS', 'WILL BE FINED') },
  [ordered]@{ id = 'red'; style = 'headerless'; border = 'FFFFFF'; body = '9B2423'; text = 'FFFFFF'; textCenter = 0.5; samples = @('DANGER', 'HIGH VOLTAGE', 'AUTHORIZED', 'PERSONNEL', 'ONLY', 'KEEP OUT') },
  [ordered]@{ id = 'white'; style = 'headerless'; border = '0A0A0A'; body = 'FFFFFF'; text = '161616'; textCenter = 0.5; samples = @('WHITE SIGN', 'GENERAL', 'INFORMATION', 'IN THIS AREA', 'KEEP CLEAR', 'REPORT TO DESK') },
  [ordered]@{ id = 'room_plaque'; style = 'plaque'; border = 'FFFFFF'; body = '0A0A0A'; text = 'FFFFFF'; textCenter = 0.5; skins = @('blue', 'yellow', 'orange', 'green', 'red', 'white'); samples = @('BEDROOM', 'KYRON') }
)

$TemplateById = @{}
foreach ($templateEntry in $Templates) { $TemplateById[$templateEntry.id] = $templateEntry }

$FaceWidth = 260
$FaceHeight = 200

# Renders the rounded rim/keyline layout at any resolution using 4x supersampling:
#   outer rounded rim (body colour, 4px) -> rounded keyline (header colour, 4px) ->
#   rounded inner surface -> clipped header strip (default y 0..68 in 260x200 space, or the
#   template's headerBottom override) with the bold signal word -> flat body. Template keys
#   headerMaxW/headerMaxH/headerFont/textCenter customize WARNING's taller, heavier reference.
#   The corners outside the rounded outer rim stay transparent.
function New-FlatSignBitmap([System.Collections.IDictionary]$template, [int]$outW, [int]$outH) {
  $ss = 4
  $srcW = $outW * $ss
  $srcH = $outH * $ss
  $k = [double]$srcW / 260.0
  $bodyColor = New-Color $template.body
  $headerColor = New-Color $template.header
  $labelColor = New-Color $template.labelColor
  $headerBottom = 68.0
  if ($null -ne $template['headerBottom']) { $headerBottom = [double]$template['headerBottom'] }
  $headerMaxW = 228.0
  if ($null -ne $template['headerMaxW']) { $headerMaxW = [double]$template['headerMaxW'] }
  $headerMaxH = 40.0
  if ($null -ne $template['headerMaxH']) { $headerMaxH = [double]$template['headerMaxH'] }
  $headerFontFamily = $script:HeaderFontFamily
  if ($template['headerFont'] -eq 'extrabold') { $headerFontFamily = $script:DangerFontFamily }
  $headerCenterY = (8.0 + $headerBottom) * 0.5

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
      $g.FillRectangle($headerBrush, 0, 0, $srcW, [single]($headerBottom * $k))
      $g.ResetClip()
    } finally {
      $inner.Dispose()
      $bodyBrush.Dispose()
      $headerBrush.Dispose()
    }

    # Bold smooth header word, centred in the header strip (logical y 8..headerBottom).
    Draw-HeaderText $g $template.label (130.0 * $k) ($headerCenterY * $k) ($headerMaxW * $k) ($headerMaxH * $k) $labelColor $headerFontFamily

    return (Convert-Downsampled $canvas.Bitmap $outW $outH)
  } finally {
    $canvas.Graphics.Dispose()
    $canvas.Bitmap.Dispose()
  }
}

# DANGER uses the reference oval design: white rounded card, thin outer black outline, white rim,
# black inner frame/header, white-outlined red oval with heavy white DANGER text, light flat body.
# All coordinates are in 260x200 logical space and rendered with 4x supersampling.
function New-DangerSignBitmap([System.Collections.IDictionary]$template, [int]$outW, [int]$outH) {
  $ss = 4
  $srcW = $outW * $ss
  $srcH = $outH * $ss
  $k = [double]$srcW / 260.0
  $frameColor = New-Color $template.header
  $rimColor = New-Color 'FAFAFA'
  $bodyColor = New-Color $template.body
  $white = New-Color 'FFFFFF'
  $red = New-Color $template.accent

  $canvas = New-Canvas $srcW $srcH
  try {
    $g = $canvas.Graphics
    $g.Clear([System.Drawing.Color]::Transparent)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality

    # Thin outer outline, white rim, thick black inner frame (concentric radii).
    Fill-RoundedRect $g 0 0 $srcW $srcH (12.0 * $k) $frameColor
    Fill-RoundedRect $g (1.5 * $k) (1.5 * $k) (257.0 * $k) (197.0 * $k) (10.5 * $k) $rimColor
    Fill-RoundedRect $g (5.5 * $k) (5.5 * $k) (249.0 * $k) (189.0 * $k) (6.5 * $k) $frameColor

    # Inner rounded surface: light body, then black header band clipped to the rounded top.
    $inner = New-RoundedPath (8.0 * $k) (8.0 * $k) (244.0 * $k) (184.0 * $k) (4.0 * $k)
    $bodyBrush = New-Object System.Drawing.SolidBrush $bodyColor
    $headerBrush = New-Object System.Drawing.SolidBrush $frameColor
    try {
      $g.FillPath($bodyBrush, $inner)
      $g.SetClip($inner)
      $g.FillRectangle($headerBrush, 0, 0, $srcW, [single](80.0 * $k))
      $g.ResetClip()
    } finally {
      $inner.Dispose()
      $bodyBrush.Dispose()
      $headerBrush.Dispose()
    }

    # White-outlined red oval centred in the black header band.
    $ovalW = 206.0 * $k
    $ovalH = 46.0 * $k
    $ovalX = 130.0 * $k - $ovalW * 0.5
    $ovalY = 44.0 * $k - $ovalH * 0.5
    $inset = 2.5 * $k
    $whiteBrush = New-Object System.Drawing.SolidBrush $white
    $redBrush = New-Object System.Drawing.SolidBrush $red
    try {
      $g.FillEllipse($whiteBrush, [single]$ovalX, [single]$ovalY, [single]$ovalW, [single]$ovalH)
      $g.FillEllipse($redBrush, [single]($ovalX + $inset), [single]($ovalY + $inset),
        [single]($ovalW - 2.0 * $inset), [single]($ovalH - 2.0 * $inset))
    } finally {
      $whiteBrush.Dispose()
      $redBrush.Dispose()
    }

    # Heavy white DANGER word fitted inside the red oval.
    Draw-HeaderText $g $template.label (130.0 * $k) (44.0 * $k) (158.0 * $k) (27.0 * $k) $white $script:DangerFontFamily

    return (Convert-Downsampled $canvas.Bitmap $outW $outH)
  } finally {
    $canvas.Graphics.Dispose()
    $canvas.Bitmap.Dispose()
  }
}

# NOTICE uses the owner-supplied reference with the same framed-card border treatment as the other
# refined signs: thin black outer outline, white rim, black inner frame, near-white card, a
# MANDATORY-blue (#215E8F) rectangular header band inset inside the card, heavy white NOTICE word
# and dark player text. Coordinates are 260x200 logical space at 4x SS.
function New-NoticeSignBitmap([System.Collections.IDictionary]$template, [int]$outW, [int]$outH) {
  $ss = 4
  $srcW = $outW * $ss
  $srcH = $outH * $ss
  $k = [double]$srcW / 260.0
  $outlineColor = New-Color '0A0A0A'
  $rimColor = New-Color 'FFFFFF'
  $cardColor = New-Color $template.body
  $headerColor = New-Color $template.header
  $labelColor = New-Color $template.labelColor

  $canvas = New-Canvas $srcW $srcH
  try {
    $g = $canvas.Graphics
    $g.Clear([System.Drawing.Color]::Transparent)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality

    # Thin outer outline, white rim, black inner frame, inner rounded card (concentric radii).
    Fill-RoundedRect $g 0 0 $srcW $srcH (12.0 * $k) $outlineColor
    Fill-RoundedRect $g (1.5 * $k) (1.5 * $k) (257.0 * $k) (197.0 * $k) (10.5 * $k) $rimColor
    Fill-RoundedRect $g (5.5 * $k) (5.5 * $k) (249.0 * $k) (189.0 * $k) (6.5 * $k) $outlineColor

    $inner = New-RoundedPath (8.0 * $k) (8.0 * $k) (244.0 * $k) (184.0 * $k) (4.0 * $k)
    $cardBrush = New-Object System.Drawing.SolidBrush $cardColor
    try {
      $g.FillPath($cardBrush, $inner)
    } finally {
      $inner.Dispose()
      $cardBrush.Dispose()
    }

    # Sharp-cornered MANDATORY-blue (#215E8F) header band, inset from the inner black frame by a white margin.
    $headerBrush = New-Object System.Drawing.SolidBrush $headerColor
    try {
      $g.FillRectangle($headerBrush, [single](12.0 * $k), [single](12.0 * $k),
        [single](236.0 * $k), [single](62.0 * $k))
    } finally {
      $headerBrush.Dispose()
    }

    # Heavy white NOTICE word centred in the blue band (logical y 12..74).
    Draw-HeaderText $g $template.label (130.0 * $k) (43.0 * $k) (216.0 * $k) (46.0 * $k) $labelColor $script:DangerFontFamily

    return (Convert-Downsampled $canvas.Bitmap $outW $outH)
  } finally {
    $canvas.Graphics.Dispose()
    $canvas.Bitmap.Dispose()
  }
}

# EMERGENCY uses the owner-supplied red reference: thin black outer outline, white rim, diagonal
# red/white caution-stripe border, solid red inner field, heavy white EMERGENCY header word and a
# red body for white player text. Coordinates are 260x200 logical space at 4x supersampling.
function New-EmergencySignBitmap([System.Collections.IDictionary]$template, [int]$outW, [int]$outH) {
  $ss = 4
  $srcW = $outW * $ss
  $srcH = $outH * $ss
  $k = [double]$srcW / 260.0
  $outlineColor = New-Color $template.outline
  $rimColor = New-Color $template.rim
  $stripeWhite = New-Color $template.stripeWhite
  $redColor = New-Color $template.body
  $labelColor = New-Color $template.labelColor

  $canvas = New-Canvas $srcW $srcH
  $stripeCanvas = New-Canvas $srcW $srcH
  try {
    # White strip canvas with diagonal red bands; 16 px logical period, 8 px red / 8 px white.
    $sg = $stripeCanvas.Graphics
    $sg.Clear($stripeWhite)
    $sg.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
    $sg.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
    $sg.TranslateTransform([single](130.0 * $k), [single](100.0 * $k))
    $sg.RotateTransform(-45.0)
    $stripePeriod = 16.0 * $k
    $stripeHalf = 8.0 * $k
    $stripeSpan = 420.0 * $k
    $redBrush = New-Object System.Drawing.SolidBrush $redColor
    try {
      for ($y = -$stripeSpan; $y -lt $stripeSpan; $y += $stripePeriod) {
        $sg.FillRectangle($redBrush, [single](-$stripeSpan), [single]$y,
          [single](2.0 * $stripeSpan), [single]$stripeHalf)
      }
    } finally {
      $redBrush.Dispose()
    }

    $g = $canvas.Graphics
    $g.Clear([System.Drawing.Color]::Transparent)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality

    # Thin outer outline, white rim, caution-stripe band and inner red field.
    Fill-RoundedRect $g 0 0 $srcW $srcH (12.0 * $k) $outlineColor
    Fill-RoundedRect $g (1.5 * $k) (1.5 * $k) (257.0 * $k) (197.0 * $k) (10.5 * $k) $rimColor
    $stripePath = New-RoundedPath (4.0 * $k) (4.0 * $k) (252.0 * $k) (192.0 * $k) (9.0 * $k)
    try {
      $g.SetClip($stripePath)
      $g.DrawImageUnscaled($stripeCanvas.Bitmap, 0, 0)
      $g.ResetClip()
    } finally {
      $stripePath.Dispose()
    }
    Fill-RoundedRect $g (14.0 * $k) (14.0 * $k) (232.0 * $k) (172.0 * $k) (5.0 * $k) $redColor

    # Heavy white EMERGENCY header word inside the top of the red field.
    Draw-HeaderText $g $template.label (130.0 * $k) (41.0 * $k) (204.0 * $k) (34.0 * $k) $labelColor $script:DangerFontFamily

    return (Convert-Downsampled $canvas.Bitmap $outW $outH)
  } finally {
    $stripeCanvas.Graphics.Dispose()
    $stripeCanvas.Bitmap.Dispose()
    $canvas.Graphics.Dispose()
    $canvas.Bitmap.Dispose()
  }
}

# Headerless colour signs use the same rounded rim/keyline frame as the standard header faces but
# have no header strip or signal word. The template's border colour is the 4px keyline colour;
# the inner 244x184 plate is available for up to six body lines. Coordinates are 260x200 logical
# space at 4x supersampling.
function New-HeaderlessSignBitmap([System.Collections.IDictionary]$template, [int]$outW, [int]$outH) {
  $ss = 4
  $srcW = $outW * $ss
  $srcH = $outH * $ss
  $k = [double]$srcW / 260.0
  $bodyColor = New-Color $template.body
  $borderColor = New-Color $template.border

  $canvas = New-Canvas $srcW $srcH
  try {
    $g = $canvas.Graphics
    $g.Clear([System.Drawing.Color]::Transparent)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality

    # Rounded coloured rim, contrasting keyline/border, rounded inner plate (same geometry as the
    # standard faces), with no header strip or lettering.
    Fill-RoundedRect $g 0 0 $srcW $srcH (14.0 * $k) $bodyColor
    Fill-RoundedRect $g (4.0 * $k) (4.0 * $k) (252.0 * $k) (192.0 * $k) (10.0 * $k) $borderColor
    Fill-RoundedRect $g (8.0 * $k) (8.0 * $k) (244.0 * $k) (184.0 * $k) (6.0 * $k) $bodyColor

    return (Convert-Downsampled $canvas.Bitmap $outW $outH)
  } finally {
    $canvas.Graphics.Dispose()
    $canvas.Bitmap.Dispose()
  }
}

# ROOM_PLAQUE is a small two-line slim plaque centered in the 260x200 face. Its 260x112 plate
# spans y=44..156 with transparent margins above and below. The frame uses the same 4px white
# border and rounded corners as the headerless signs over a #0A0A0A black field; text is drawn
# live by the runtime at 150% by default. Coordinates are 260x200 logical space at 4x supersampling.
function New-PlaqueSignBitmap([System.Collections.IDictionary]$template, [int]$outW, [int]$outH) {
  $ss = 4
  $srcW = $outW * $ss
  $srcH = $outH * $ss
  $k = [double]$srcW / 260.0
  $bodyColor = New-Color $template.body
  $borderColor = New-Color $template.border

  $canvas = New-Canvas $srcW $srcH
  try {
    $g = $canvas.Graphics
    $g.Clear([System.Drawing.Color]::Transparent)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality

    # Slim plate y=44..156: outer black lip, 4px white frame, rounded black interior y=52..148.
    Fill-RoundedRect $g 0 (44.0 * $k) (260.0 * $k) (112.0 * $k) (12.0 * $k) $bodyColor
    Fill-RoundedRect $g (4.0 * $k) (48.0 * $k) (252.0 * $k) (104.0 * $k) (8.0 * $k) $borderColor
    Fill-RoundedRect $g (8.0 * $k) (52.0 * $k) (244.0 * $k) (96.0 * $k) (5.0 * $k) $bodyColor

    return (Convert-Downsampled $canvas.Bitmap $outW $outH)
  } finally {
    $canvas.Graphics.Dispose()
    $canvas.Bitmap.Dispose()
  }
}

function New-SignBitmap([System.Collections.IDictionary]$template, [int]$outW, [int]$outH) {
  if ($template['style'] -eq 'danger') {
    return (New-DangerSignBitmap $template $outW $outH)
  }
  if ($template['style'] -eq 'notice') {
    return (New-NoticeSignBitmap $template $outW $outH)
  }
  if ($template['style'] -eq 'emergency') {
    return (New-EmergencySignBitmap $template $outW $outH)
  }
  if ($template['style'] -eq 'headerless') {
    return (New-HeaderlessSignBitmap $template $outW $outH)
  }
  if ($template['style'] -eq 'plaque') {
    return (New-PlaqueSignBitmap $template $outW $outH)
  }
  return (New-FlatSignBitmap $template $outW $outH)
}

# ---------------------------------------------------------------- standing-sign post texture (16x16)
$postBmp = New-Object System.Drawing.Bitmap 16, 16, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
try {
  $pg = [System.Drawing.Graphics]::FromImage($postBmp)
  try {
    # Oak body with vertical grain bands, shaded ends and short horizontal grain breaks so the
    # 1-pixel post face reads as wood banding rather than a flat tint.
    Fill-Rect $pg 0 0 16 16 (New-Color 'B4905A')
    Fill-Rect $pg 0 0 2 16 (New-Color 'BC9862')
    Fill-Rect $pg 2 0 1 16 (New-Color '9F844D')
    Fill-Rect $pg 3 0 1 16 (New-Color 'B08C56')
    Fill-Rect $pg 4 0 1 16 (New-Color '9A7C49')
    Fill-Rect $pg 5 0 2 16 (New-Color 'B8945E')
    Fill-Rect $pg 7 0 1 16 (New-Color '8B6E3F')
    Fill-Rect $pg 8 0 2 16 (New-Color 'BC9862')
    Fill-Rect $pg 10 0 1 16 (New-Color 'A9854F')
    Fill-Rect $pg 11 0 1 16 (New-Color 'B4905A')
    Fill-Rect $pg 12 0 1 16 (New-Color '947746')
    Fill-Rect $pg 13 0 2 16 (New-Color 'B08C56')
    Fill-Rect $pg 15 0 1 16 (New-Color '9F844D')
    Fill-Rect $pg 0 0 16 1 (New-Color '8C7040')
    Fill-Rect $pg 0 15 16 1 (New-Color '6B5532')
    Fill-Rect $pg 0 14 16 1 (New-Color '8F7343')
    Fill-Rect $pg 4 4 6 1 (New-Color '9F844D')
    Fill-Rect $pg 0 6 5 1 (New-Color 'C19D66')
    Fill-Rect $pg 11 6 5 1 (New-Color '947746')
    Fill-Rect $pg 6 8 7 1 (New-Color 'C19D66')
    Fill-Rect $pg 1 10 5 1 (New-Color '947746')
    Fill-Rect $pg 10 10 5 1 (New-Color 'C19D66')
    Fill-Rect $pg 4 12 8 1 (New-Color '9F844D')
  } finally { $pg.Dispose() }
  Save-Bitmap $postBmp (Join-Path $TextureDir 'post.png')
} finally { $postBmp.Dispose() }
Write-Output 'post   16x16 oak wooden standing-sign post texture'

# ---------------------------------------------------------------- printed face textures (260x200)
foreach ($t in $Templates) {
  $facePath = Join-Path $TextureDir ($t.id + '.png')
  $face = New-SignBitmap $t $FaceWidth $FaceHeight
  try {
    Save-Bitmap $face $facePath
  } finally {
    $face.Dispose()
  }
  if ($t['style'] -eq 'headerless') {
    Write-Output ("face {0,-10} {1}x{2} headerless border={3} label=none body={4} text={5} lines=6" -f $t.id, $FaceWidth, $FaceHeight, $t.border, $t.body, $t.text)
  } elseif ($t['style'] -eq 'plaque') {
    Write-Output ("face {0,-12} {1}x{2} slim plaque border={3} label=none body={4} text={5} plate=260x112 lines=2 default=150%" -f $t.id, $FaceWidth, $FaceHeight, $t.border, $t.body, $t.text)
  } elseif ($t['style'] -eq 'emergency') {
    Write-Output ("face {0,-10} {1}x{2} caution-stripe outline={3} stripe={4}/{5} label={6} body={7} text={8}" -f $t.id, $FaceWidth, $FaceHeight, $t.outline, $t.stripeWhite, $t.body, $t.labelColor, $t.body, $t.text)
  } else {
    Write-Output ("face {0,-10} {1}x{2} rounded keyline header={3} label={4} body={5} text={6}" -f $t.id, $FaceWidth, $FaceHeight, $t.header, $t.labelColor, $t.body, $t.text)
  }
  if ($null -ne $t['skins']) {
    foreach ($skinId in @($t['skins'])) {
      $palette = $TemplateById[$skinId]
      $skinTemplate = [ordered]@{
        id = ($t.id + '_' + $skinId); style = 'plaque';
        border = $palette['border']; body = $palette['body']; text = $palette['text']; textCenter = 0.5
      }
      $skinPath = Join-Path $TextureDir ($skinTemplate.id + '.png')
      $skinFace = New-SignBitmap $skinTemplate $FaceWidth $FaceHeight
      try { Save-Bitmap $skinFace $skinPath } finally { $skinFace.Dispose() }
      Write-Output ("face {0,-18} {1}x{2} slim plaque border={3} label=none body={4} text={5} plate=260x112 skinOf={6}" -f $skinTemplate.id, $FaceWidth, $FaceHeight, $skinTemplate.border, $skinTemplate.body, $skinTemplate.text, $t.id)
    }
  }
}

# ---------------------------------------------------------------- back-face alpha silhouettes (260x200)
# White RGB + the rounded outer alpha shape copied from a representative full face and the room
# plaque; RenderSafetySign tints these with the template/skin body colour as the plain back face.
foreach ($pair in @(@('warning.png', 'back_full.png'), @('room_plaque.png', 'back_plaque.png'))) {
  $srcFace = New-Object System.Drawing.Bitmap (Join-Path $TextureDir $pair[0])
  try {
    $mask = New-Object System.Drawing.Bitmap $srcFace.Width, $srcFace.Height, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    try {
      $mg = [System.Drawing.Graphics]::FromImage($mask)
      try {
        $mg.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
        $mg.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
        $mg.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
        $mg.DrawImageUnscaled($srcFace, 0, 0)
      } finally { $mg.Dispose() }
      Set-WhiteRgb $mask
      Save-Bitmap $mask (Join-Path $TextureDir $pair[1])
    } finally { $mask.Dispose() }
  } finally { $srcFace.Dispose() }
}
Write-Output 'back   back_full.png + back_plaque.png 260x200 white alpha back-face silhouettes'

# Remove the old separate frame tile if present so the runtime asset tree never keeps an orphan.
$legacyFrame = Join-Path $TextureDir 'frame.png'
if (Test-Path -LiteralPath $legacyFrame) { Remove-Item -LiteralPath $legacyFrame -Force }

# ---------------------------------------------------------------- flat 64x64 item icons + item model JSON
foreach ($t in $Templates) {
  $icon = New-Object System.Drawing.Bitmap 64, 64, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  $face = New-SignBitmap $t 64 48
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
Write-Output ("items  64x64 flat icons and model stubs for {0} templates" -f $Templates.Count)

# ---------------------------------------------------------------- runtime OBJ (flat Face only)
# Dimensions mirror com.ntmdoors.sign.SafetySignLayout.
$BP = 1.0 / 16.0
$PanelW = 13.0 * $BP
$PanelH = 9.75 * $BP
$HalfW = $PanelW * 0.5
$PanelY0 = 0.5 - $PanelH * 0.5
$PanelY1 = 0.5 + $PanelH * 0.5
$WallZ = 0.5
$SurfaceOffset = 0.0005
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
$script:ObjLines.Add('# Ultra-thin: one flat printed Face quad 0.0005 block off the wall; no separate frame mesh.')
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
$PreviewCols = 4
$PreviewRows = 4
$PreviewW = $TileW * $PreviewCols
$PreviewH = $TileH * $PreviewRows
$sheet = New-Canvas $PreviewW $PreviewH
$bodyAtlasImage = [System.Drawing.Bitmap]::FromFile((Join-Path $TextureDir 'body_font.png'))
$captionFont = New-Object System.Drawing.Font($script:HeaderFontFamily, 12, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
$legendTitleFont = New-Object System.Drawing.Font($script:HeaderFontFamily, 15, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
$legendFont = New-Object System.Drawing.Font($script:HeaderFontFamily, 11, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
try {
  $g = $sheet.Graphics
  Fill-Rect $g 0 0 $PreviewW $PreviewH (New-Color '15171A')

  for ($index = 0; $index -lt $Templates.Count; $index++) {
    $t = $Templates[$index]
    $col = $index % $PreviewCols
    $row = [int][Math]::Floor($index / $PreviewCols)
    $cellX = $col * $TileW
    $cellY = $row * $TileH
    Fill-Rect $g ($cellX + 6) ($cellY + 6) ($TileW - 12) ($TileH - 12) (New-Color '1E2125')

    $sign = New-SignBitmap $t 520 400
    try {
      $sg = [System.Drawing.Graphics]::FromImage($sign)
      try {
        $sg.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
        $sg.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
        $sg.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
        $bodyLines = @($t.samples)
        $firstLine = -1
        $lastLine = -1
        for ($li = 0; $li -lt $bodyLines.Count; $li++) {
          if (-not [string]::IsNullOrEmpty([string]$bodyLines[$li])) {
            if ($firstLine -lt 0) { $firstLine = $li }
            $lastLine = $li
          }
        }
        if ($firstLine -ge 0) {
          $bodyCenter = 0.65
          if ($t['style'] -eq 'headerless' -or $t['style'] -eq 'plaque') { $bodyCenter = 0.5 }
          if ($null -ne $t['textCenter']) { $bodyCenter = [double]$t['textCenter'] }
          $textColor = New-Color $t.text
          $textScale = 1.0
          if ($t['style'] -eq 'plaque') { $textScale = 1.5 }
          $blockHeight = $BodyFontAscent + ($lastLine - $firstLine) * $BodyFontLinePitch + $BodyFontDescent
          $centerY = 400.0 * $bodyCenter
          for ($li = $firstLine; $li -le $lastLine; $li++) {
            $lineText = [string]$bodyLines[$li]
            if ([string]::IsNullOrEmpty($lineText)) { continue }
            $baselineRel = (-$blockHeight * 0.5 + $BodyFontAscent + ($li - $firstLine) * $BodyFontLinePitch) * $textScale
            $cellTop = $centerY + ($baselineRel - $BodyFontBaseline * $textScale) * 2.0
            Draw-BodyTextLineFromAtlas $sg $bodyAtlasImage $lineText 260.0 $cellTop (2.0 * $textScale) $textColor
          }
        }
      } finally {
        $sg.Dispose()
      }
      $g.DrawImageUnscaled($sign, ($cellX + 40), ($cellY + 20))
    } finally {
      $sign.Dispose()
    }

    $caption = '{0}  -  flat face, sample body text' -f $t.label
    if ($t.id -eq 'mandatory') {
      $textColor = New-Color '9CC7EA'
    } elseif ($t['style'] -eq 'headerless') {
      $caption = '{0}  -  headerless colour sign, 6 lines' -f $t.id.ToUpperInvariant()
      if ($t.id -eq 'yellow' -or $t.id -eq 'orange') {
        $textColor = New-Color $t.body
      } elseif ($t.id -eq 'blue') {
        $textColor = New-Color '9CC7EA'
      } elseif ($t.id -eq 'green') {
        $textColor = New-Color '8FD9B4'
      } elseif ($t.id -eq 'red') {
        $textColor = New-Color 'F08A84'
      } else {
        $textColor = New-Color 'E8E8E8'
      }
    } elseif ($t['style'] -eq 'plaque') {
      $caption = 'ROOM_PLAQUE  -  slim 2-line plaque, 150% default'
      $textColor = New-Color 'E8E8E8'
    } else {
      $textColor = New-Color $t.labelColor
    }
    $captionBrush = New-Object System.Drawing.SolidBrush $textColor
    $g.DrawString($caption, $captionFont, $captionBrush, [single]($cellX + 40), [single]($cellY + 438))
    $captionBrush.Dispose()
  }

  # Legend cell (bottom-right).
  $legendX = ($PreviewCols - 1) * $TileW + 34
  $legendY = ($PreviewRows - 1) * $TileH + 24
  Fill-Rect $g $legendX $legendY 532 2 (New-Color '4A4A4E')
  $legendBrush = New-Object System.Drawing.SolidBrush (New-Color 'E8E8E8')
  $mutedBrush = New-Object System.Drawing.SolidBrush (New-Color 'AFAFAF')
  $g.DrawString('NTM DOORS SAFETY SIGNAGE', $legendTitleFont, $legendBrush, [single]$legendX, [single]($legendY + 14))
  $notes = @(
    '15 templates: 7 signal-word + 7 headerless colour + 1 room plaque',
    'Headerless: no header, 6 body lines; black border on yellow/orange/white',
    'White borders on blue, green, black and red; same rounded frame',
    'ROOM_PLAQUE: 260x112 slim plaque, 7 headerless colour skins, 2 lines, 150%',
    'Bold Open Sans signal words and body text (no pixel font)',
    'Flat single face sits almost flush, 0.0005 block off the wall',
    'Body: 16 printable ASCII chars/line; 4 header, 6 headerless, 2 plaque',
    'Editor: preview, Clear/Shift/Size, Cancel/Done; anyone can edit'
  )
  for ($li = 0; $li -lt $notes.Count; $li++) {
    $g.DrawString(($notes[$li]), $legendFont, $mutedBrush, [single]$legendX, [single]($legendY + 46 + $li * 21))
  }
  $swatchCols = 5
  $swatchStep = 106
  $swatchWidth = 98
  $swatchRowH = 62
  for ($si = 0; $si -lt $Templates.Count; $si++) {
    $t = $Templates[$si]
    $swatchCol = $si % $swatchCols
    $swatchRow = [int][Math]::Floor($si / $swatchCols)
    $swatchX = $legendX + $swatchCol * $swatchStep
    $swatchY = $legendY + 220 + $swatchRow * $swatchRowH
    if ($t['style'] -eq 'danger') {
      Fill-Rect $g $swatchX $swatchY $swatchWidth 7 (New-Color $t.header)
      Fill-Rect $g $swatchX ($swatchY + 7) $swatchWidth 7 (New-Color $t.labelColor)
      Fill-Rect $g $swatchX ($swatchY + 14) $swatchWidth 7 (New-Color $t.accent)
      Fill-Rect $g $swatchX ($swatchY + 21) $swatchWidth 7 (New-Color $t.body)
    } elseif ($t['style'] -eq 'headerless' -or $t['style'] -eq 'plaque') {
      Fill-Rect $g $swatchX $swatchY $swatchWidth 9 (New-Color $t.border)
      Fill-Rect $g $swatchX ($swatchY + 9) $swatchWidth 18 (New-Color $t.body)
    } else {
      Fill-Rect $g $swatchX $swatchY $swatchWidth 9 (New-Color $t.header)
      Fill-Rect $g $swatchX ($swatchY + 9) $swatchWidth 9 (New-Color $t.labelColor)
      Fill-Rect $g $swatchX ($swatchY + 18) $swatchWidth 9 (New-Color $t.body)
    }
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
  $bodyAtlasImage.Dispose()
}
Write-Output ("preview {0} ({1}x{2})" -f $PreviewOut, $PreviewW, $PreviewH)
Write-Output 'signage assets generated successfully'
