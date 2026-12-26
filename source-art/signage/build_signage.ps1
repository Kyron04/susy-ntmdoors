# SPDX-License-Identifier: GPL-3.0-only
param(
  [string]$ObjOut = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\safety_sign.obj'),
  [string]$TextureDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\models\doors\safety_sign'),
  [string]$ItemTextureDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\items'),
  [string]$ItemModelDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\item'),
  [string]$PreviewOut = (Join-Path $PSScriptRoot 'preview_signage.png')
)

# Builds the runtime and source-art assets for the NTM Doors safety sign family (ntmdoors:safety_sign):
#   * seven 260x200 printed faces, no 3D frame:
#       - CAUTION, MANDATORY, EMERGENCY and PROHIBITED use the rounded colored rim + dark
#         keyline/header layout with a bold Open Sans Bold signal word and a plain flat body;
#       - WARNING uses its owner-supplied reference: bright yellow rounded plate, black
#         keyline/header band with a tall heavy yellow WARNING word and a yellow body;
#       - DANGER uses its owner-supplied reference: white rounded card with a thin outer outline,
#         white rim, black inner frame/header, white-outlined red oval with heavy white DANGER
#         lettering and a light flat body with dark player text;
#       - NOTICE uses its owner-supplied reference: white rounded card with a thin outer outline,
#         bright blue rectangular header band with a heavy white NOTICE word and a light body,
#   * the ultra-thin flat runtime OBJ (single Face quad, NORTH-authored, 0.0005 block off the wall),
#   * seven 64x64 flat inventory icons and item model JSON stubs,
#   * preview_signage.png, a source-art contact sheet with sample player text.
#
# Every face is rendered at 4x supersampling with procedural shapes and GDI+ outline paths from
# Open Sans Bold / ExtraBold (SIL OFL 1.1; fonts/OpenSans-Bold.ttf, fonts/OpenSans-ExtraBold.ttf
# and fonts/OFL.txt), then downsampled with an exact premultiplied-alpha box filter. The TTFs and
# license are source-art only and are not packaged in the jar. Palette source: ISO 3864-2/3864-4
# and ANSI Z535 hazard-level colours; WARNING, DANGER and NOTICE also follow supplied references.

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

# ---------------------------------------------------------------- Open Sans Bold header lettering
# Header words are rasterized from Open Sans Bold (CAUTION, MANDATORY, EMERGENCY, PROHIBITED and
# preview captions) and Open Sans ExtraBold (WARNING, DANGER, NOTICE), both SIL OFL 1.1 (see
# fonts/OFL.txt), using GDI+ outline paths at 4x supersampling. The TTFs and license live only in
# source-art and are not packaged in the mod jar; only the resulting rasterized sign textures are
# shipped.
$HeaderFontPath = Join-Path $PSScriptRoot 'fonts\OpenSans-Bold.ttf'
if (-not (Test-Path -LiteralPath $HeaderFontPath)) { throw "Missing header font: $HeaderFontPath" }
$script:HeaderFontCollection = New-Object System.Drawing.Text.PrivateFontCollection
$script:HeaderFontCollection.AddFontFile($HeaderFontPath)
$script:HeaderFontFamily = $script:HeaderFontCollection.Families[0]

$DangerFontPath = Join-Path $PSScriptRoot 'fonts\OpenSans-ExtraBold.ttf'
if (-not (Test-Path -LiteralPath $DangerFontPath)) { throw "Missing DANGER font: $DangerFontPath" }
$script:DangerFontCollection = New-Object System.Drawing.Text.PrivateFontCollection
$script:DangerFontCollection.AddFontFile($DangerFontPath)
$script:DangerFontFamily = $script:DangerFontCollection.Families[0]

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
  [ordered]@{ id = 'warning'; style = 'standard'; label = 'WARNING'; header = '0A0A0A'; labelColor = 'FFE600'; body = 'FFE600'; text = '161616'; headerBottom = 80; headerMaxW = 230; headerMaxH = 46; headerFont = 'extrabold'; textCenter = 0.68; samples = @('HIGH VOLTAGE', 'AUTHORIZED', 'STAFF ONLY') },
  [ordered]@{ id = 'caution'; label = 'CAUTION'; header = '2B2B2B'; labelColor = 'F3AD1E'; body = 'F3AD1E'; text = '1B1B1B'; samples = @('SLIPPERY FLOOR', 'CLEAN UP SPILLS') },
  [ordered]@{ id = 'danger'; style = 'danger'; label = 'DANGER'; header = '0A0A0A'; labelColor = 'FFFFFF'; body = 'F2F2F2'; text = '1B1B1B'; accent = 'E31B23'; textCenter = 0.68; samples = @('TEST CHAMBER', 'DO NOT ENTER') },
  [ordered]@{ id = 'notice'; style = 'notice'; label = 'NOTICE'; header = '00A3FF'; labelColor = 'FFFFFF'; body = 'FAFAFA'; text = '161616'; textCenter = 0.665; samples = @('SECTOR 07', 'CHECK IN HERE') },
  [ordered]@{ id = 'mandatory'; label = 'MANDATORY'; header = 'EBEEEC'; labelColor = '215E8F'; body = '215E8F'; text = 'EBEEEC'; samples = @('EYE PROTECTION', 'REQUIRED') },
  [ordered]@{ id = 'emergency'; label = 'EMERGENCY'; header = '1F5A3D'; labelColor = 'EBEEEC'; body = '31865C'; text = 'EBEEEC'; samples = @('FIRST AID KIT', 'ASSEMBLY POINT') },
  [ordered]@{ id = 'prohibited'; label = 'PROHIBITED'; header = '9B2423'; labelColor = 'EBEEEC'; body = 'EBEEEC'; text = '2B2B2B'; samples = @('NO SMOKING', 'AT ANY TIME') }
)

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
# refined signs: thin black outer outline, white rim, black inner frame, near-white card, bright
# blue rectangular header band inset inside the card, heavy white NOTICE word and dark player text.
# Coordinates are 260x200 logical space at 4x SS.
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

    # Sharp-cornered bright blue header band, inset from the inner black frame by a white margin.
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

function New-SignBitmap([System.Collections.IDictionary]$template, [int]$outW, [int]$outH) {
  if ($template['style'] -eq 'danger') {
    return (New-DangerSignBitmap $template $outW $outH)
  }
  if ($template['style'] -eq 'notice') {
    return (New-NoticeSignBitmap $template $outW $outH)
  }
  return (New-FlatSignBitmap $template $outW $outH)
}

# ---------------------------------------------------------------- printed face textures (260x200)
foreach ($t in $Templates) {
  $facePath = Join-Path $TextureDir ($t.id + '.png')
  $face = New-SignBitmap $t $FaceWidth $FaceHeight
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
$PreviewW = $TileW * 4
$PreviewH = $TileH * 2
$sheet = New-Canvas $PreviewW $PreviewH
$captionFont = New-Object System.Drawing.Font($script:HeaderFontFamily, 12, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
$legendTitleFont = New-Object System.Drawing.Font($script:HeaderFontFamily, 15, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
$legendFont = New-Object System.Drawing.Font($script:HeaderFontFamily, 11, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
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

    $sign = New-SignBitmap $t 520 400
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
        $bodyCenter = 0.65
        if ($null -ne $t['textCenter']) { $bodyCenter = [double]$t['textCenter'] }
        $top = [int][Math]::Floor(400.0 * $bodyCenter - $blockHeight / 2.0)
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
    'Flat single face sits almost flush, 0.0005 block off the wall',
    'Body: 4 plain player lines, 16 characters each',
    'Simple editor: preview, 4 fields, Clear/Shift, Cancel/Done',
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
    if ($t['style'] -eq 'danger') {
      Fill-Rect $g $swatchX $swatchY 118 7 (New-Color $t.header)
      Fill-Rect $g $swatchX ($swatchY + 7) 118 7 (New-Color $t.labelColor)
      Fill-Rect $g $swatchX ($swatchY + 14) 118 7 (New-Color $t.accent)
      Fill-Rect $g $swatchX ($swatchY + 21) 118 7 (New-Color $t.body)
    } else {
      Fill-Rect $g $swatchX $swatchY 118 9 (New-Color $t.header)
      Fill-Rect $g $swatchX ($swatchY + 9) 118 9 (New-Color $t.labelColor)
      Fill-Rect $g $swatchX ($swatchY + 18) 118 9 (New-Color $t.body)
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
}
Write-Output ("preview {0} ({1}x{2})" -f $PreviewOut, $PreviewW, $PreviewH)
Write-Output 'signage assets generated successfully'
