# SPDX-License-Identifier: GPL-3.0-only
param(
  [string]$RepoRoot = (Join-Path $PSScriptRoot '..\..'),
  [string]$TextureOut = '',
  [string]$SourceTextureOut = '',
  [string]$ModelDir = ''
)

# Builds the runtime assets for the Facility Door family (ntmdoors):
#   facility_door.obj             - 1x2 single leaf, hinged on the right jamb
#   facility_door_double.obj      - 2x2 double door (two mirrored leaves)
#   facility_door_double_3x3.obj  - 3x3 double door (1.5x office-door scale)
#   facility_door[<skin>].png     - 64x32 runtime atlas (seven 16x16 material tiles); eight
#                                   copies differing only in the painted leaf tile: default
#                                   warm off-white, plus seven alternates using the Roller
#                                   Curtin palette (_grey_blue 0x85949E, _red, _yellow, _blue,
#                                   _green, _black, _orange; same colours, order and saddle
#                                   noise as the Roller Curtin screwdriver skins)
#
# Models are generated from the approved workshop template (ntmdoors-preview/model.js,
# earlier draft retained as source-art/facility-door/preview_model.js): brushed stainless
# casing with a stepped inner lip and dark rubber gasket, warm off-white painted leaf
# (alternate atlases recolour it to the Roller Curtin finishes), smooth-noise steel kick
# plates with folded top lips, and a narrow clear glass vision panel with satin trim and
# rubber gasket near the latch edge. No handles or screws.
#
# Model space matches the office doors: origin = bottom centre of the core cell, front
# faces NORTH (-Z). Leaf pivots and sizes match officeDoorSingle / officeDoorDouble /
# officeDoorScaled:
#   single: Door      pivot x=+0.395, x -0.395..+0.395, y 0.02..1.88
#   double: DoorRight pivot x=+0.900, x 0..+0.900; DoorLeft pivot x=-0.900, x -0.900..0
#   3x3:    DoorRight pivot x=+1.350, x 0..+1.350; DoorLeft pivot x=-1.350, x -1.350..0,
#           y 0.03..2.82 (1.5x model scale)
#
# Texture atlas (64x32, u right, v up in OBJ convention), seven 16x16 tiles:
#   (0,0)  HospDoorPaint   painted steel leaf: default warm off-white (RGB 245/242/233, seed
#                          0x40a17e1, subtle grain and faint vertical brush); alternate
#                          atlases use Roller Curtin saddle noise around the finish colour
#                          (seed 0xC051, +/-2)
#   (16,0) HospSteelFrame  satin brushed stainless casing
#   (32,0) HospSteelLip    brighter satin stepped lip
#   (48,0) HospSteelKick   stainless kick plate: smooth saddle noise (seed 0x5ee1a11, +/-3),
#                          no row bands or overt lines
#   (0,16) HospSteelTrim   satin steel window trim and kick top lips
#   (16,16) HospRubber     dark rubber gasket
#   (32,16) HospGlass      uniform clear cutout glass tile: alpha 0 field with opaque pale side
#                          columns only; the model adds thin top and bottom rim strips sampled
#                          from the side column (pane width / 16 tall) so all four rims are the
#                          same world thickness. World rendering stays binary cutout alpha with
#                          depth writes, the room shows through the window, and both mirrored
#                          leaves read the same.

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$inv = [System.Globalization.CultureInfo]::InvariantCulture

if (-not $TextureOut) {
  $TextureOut = Join-Path $RepoRoot 'src\main\resources\assets\ntmdoors\textures\models\doors\facility_door.png'
}
if (-not $SourceTextureOut) { $SourceTextureOut = Join-Path $PSScriptRoot 'facility_door.png' }
if (-not $ModelDir) {
  $ModelDir = Join-Path $RepoRoot 'src\main\resources\assets\ntmdoors\models\doors'
}

$TexW = 64
$TexH = 32

function Fmt([double]$value) {
  $r = [Math]::Round($value, 6, [MidpointRounding]::AwayFromZero)
  if ([Math]::Abs($r) -lt 1e-9) { $r = 0.0 }
  if ($r -eq 0.0) { return '0' }
  return $r.ToString('0.######', $inv)
}

function ClampByte([double]$value) {
  return [int][Math]::Max(0, [Math]::Min(255, [Math]::Round($value)))
}

# ---------------------------------------------------------------------------
# 16x16 tile generators (same colours, seeds and formulas as the workshop template)
# ---------------------------------------------------------------------------
$script:rngState = [uint32]0

function Seed-Rng([uint32]$seed) {
  $script:rngState = $seed
}

function Next-Rand() {
  $script:rngState = [uint32]((([uint64]$script:rngState * 1664525) + 1013904223) % 4294967296)
  return [double]$script:rngState / 4294967296.0
}

$tileRects = @{
  paint  = @{ px = 0;  py = 0;  size = 16 }
  frame  = @{ px = 16; py = 0;  size = 16 }
  lip    = @{ px = 32; py = 0;  size = 16 }
  kick   = @{ px = 48; py = 0;  size = 16 }
  trim   = @{ px = 0;  py = 16; size = 16 }
  rubber = @{ px = 16; py = 16; size = 16 }
  glass  = @{ px = 32; py = 16; size = 16 }
}

# Alternate painted leaf finishes: the seven Roller Curtin colours, in the same order and with
# the same body saddle noise (seed 0xC051, +/-2). The default facility_door.png keeps the warm
# off-white paint tile instead; it is written first and has no suffix.
$altSkins = @(
  @{ suffix = '_grey_blue'; rgb = @(133, 148, 158) },
  @{ suffix = '_red';       rgb = @(158, 62, 54) },
  @{ suffix = '_yellow';    rgb = @(217, 166, 43) },
  @{ suffix = '_blue';      rgb = @(63, 110, 150) },
  @{ suffix = '_green';     rgb = @(79, 138, 88) },
  @{ suffix = '_black';     rgb = @(51, 56, 61) },
  @{ suffix = '_orange';    rgb = @(210, 118, 42) }
)

function New-FacilityAtlas($paintRgb) {
  $bmp = New-Object System.Drawing.Bitmap($TexW, $TexH, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  $g = [System.Drawing.Graphics]::FromImage($bmp)
  try { $g.Clear([System.Drawing.Color]::FromArgb(0, 0, 0, 0)) } finally { $g.Dispose() }

  # Painted steel leaf: default warm off-white with subtle grain and faint vertical brush;
  # alternate atlases use the Roller Curtin body saddle noise around their finish colour.
  $t = $tileRects.paint
  if ($null -eq $paintRgb) {
    Seed-Rng 0x40a17e1
    $columns = @()
    for ($x = 0; $x -lt 16; $x++) {
      $columns += [int][Math]::Round(((Next-Rand) * 2.0 - 1.0) * 1.4)
    }
    for ($y = 0; $y -lt 16; $y++) {
      for ($x = 0; $x -lt 16; $x++) {
        $grain = [int][Math]::Round(((Next-Rand) * 2.0 - 1.0) * 1.8) + $columns[$x]
        $bmp.SetPixel($t.px + $x, $t.py + $y, [System.Drawing.Color]::FromArgb(
          255, (ClampByte (245 + $grain)), (ClampByte (242 + $grain)), (ClampByte (233 + $grain))))
      }
    }
  } else {
    Seed-Rng 0xC051
    $pr = [int]$paintRgb[0]; $pg = [int]$paintRgb[1]; $pb = [int]$paintRgb[2]
    for ($y = 0; $y -lt 16; $y++) {
      for ($x = 0; $x -lt 16; $x++) {
        $delta = [int][Math]::Floor(((Next-Rand) * 2.0 - 1.0) * 2.0 + 0.5)
        $bmp.SetPixel($t.px + $x, $t.py + $y, [System.Drawing.Color]::FromArgb(
          255, (ClampByte ($pr + $delta)), (ClampByte ($pg + $delta)), (ClampByte ($pb + $delta))))
      }
    }
  }

  # Satin brushed stainless for casing, lip and trim.
  foreach ($entry in @(@{ key = 'frame'; base = 174 }, @{ key = 'lip'; base = 196 }, @{ key = 'trim'; base = 168 })) {
    $t = $tileRects[$entry.key]
    $base = [int]$entry.base
    Seed-Rng ([uint32](0x57ee1 + $base))
    for ($i = 0; $i -lt 256; $i++) {
      $grain = [int][Math]::Round(((Next-Rand) * 2.0 - 1.0) * 3.2)
      if (($i % 16) -eq 0) { $grain += 2 }
      $bmp.SetPixel($t.px + ($i % 16), $t.py + [Math]::Floor($i / 16), [System.Drawing.Color]::FromArgb(
        255, (ClampByte ($base + $grain)), (ClampByte ($base + 4 + $grain)),
        (ClampByte ($base + 8 + $grain))))
    }
  }

  # Kick plate: smooth saddle noise with no row bands or overt lines.
  $t = $tileRects.kick
  Seed-Rng 0x5ee1a11
  for ($y = 0; $y -lt 16; $y++) {
    for ($x = 0; $x -lt 16; $x++) {
      $delta = [int][Math]::Floor(((Next-Rand) * 2.0 - 1.0) * 3.0 + 0.5)
      $bmp.SetPixel($t.px + $x, $t.py + $y, [System.Drawing.Color]::FromArgb(
        255, (ClampByte (186 + $delta)), (ClampByte (190 + $delta)), (ClampByte (195 + $delta))))
    }
  }

  # Dark rubber gasket.
  $t = $tileRects.rubber
  Seed-Rng 0x2abbe12
  for ($i = 0; $i -lt 256; $i++) {
    $grain = [int][Math]::Round(((Next-Rand) * 2.0 - 1.0) * 3.0)
    $bmp.SetPixel($t.px + ($i % 16), $t.py + [Math]::Floor($i / 16), [System.Drawing.Color]::FromArgb(
      255, (ClampByte (33 + $grain)), (ClampByte (35 + $grain)), (ClampByte (38 + $grain))))
  }

  # Uniform clear cutout glass: fully transparent field with opaque pale side columns only.
  # The model adds thin top and bottom rim strips (pane width / 16, the same world thickness
  # as one side column) that sample the left opaque column, so all four rims are equally thin
  # and the mirrored leaves render identical panes.
  $t = $tileRects.glass
  for ($y = 0; $y -lt 16; $y++) {
    for ($x = 0; $x -lt 16; $x++) {
      $alpha = 0
      if ($x -eq 0 -or $x -eq 15) { $alpha = 255 }
      $bmp.SetPixel($t.px + $x, $t.py + $y, [System.Drawing.Color]::FromArgb($alpha, 182, 208, 222))
    }
  }
  return $bmp
}

$texDir = Split-Path -Parent $TextureOut
$srcDir = Split-Path -Parent $SourceTextureOut
New-Item -ItemType Directory -Force -Path $texDir | Out-Null
New-Item -ItemType Directory -Force -Path $srcDir | Out-Null

# Default warm off-white atlas.
$bmp = New-FacilityAtlas $null
try {
  $bmp.Save($TextureOut, [System.Drawing.Imaging.ImageFormat]::Png)
  $bmp.Save($SourceTextureOut, [System.Drawing.Imaging.ImageFormat]::Png)
} finally {
  $bmp.Dispose()
}
Write-Output ("atlas {0}x{1} paint RGB 245/242/233 (default off-white) -> {2} (+ source copy)" -f $TexW, $TexH, $TextureOut)

# Alternate Roller Curtin finish atlases.
foreach ($skin in $altSkins) {
  $suffix = [string]$skin.suffix
  $runtimePath = Join-Path $texDir ("facility_door" + $suffix + ".png")
  $sourcePath = Join-Path $srcDir ("facility_door" + $suffix + ".png")
  $bmp = New-FacilityAtlas ([int[]]$skin.rgb)
  try {
    $bmp.Save($runtimePath, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Save($sourcePath, [System.Drawing.Imaging.ImageFormat]::Png)
  } finally {
    $bmp.Dispose()
  }
  Write-Output ("atlas {0}x{1} paint RGB {2}/{3}/{4} -> {5} (+ source copy)" -f $TexW, $TexH, $skin.rgb[0], $skin.rgb[1], $skin.rgb[2], $runtimePath)
}

# UV rectangles in OBJ space (v0 = bottom, v1 = top).
$tiles = @{}
foreach ($name in $tileRects.Keys) {
  $t = $tileRects[$name]
  $tiles[$name] = @{
    u0 = [double]$t.px / $TexW
    u1 = [double]($t.px + $t.size) / $TexW
    v0 = 1.0 - [double]($t.py + $t.size) / $TexH
    v1 = 1.0 - [double]$t.py / $TexH
  }
}

# ---------------------------------------------------------------------------
# OBJ builder
# ---------------------------------------------------------------------------
$objV = New-Object System.Collections.Generic.List[string]
$objVT = New-Object System.Collections.Generic.List[string]
$objVN = New-Object System.Collections.Generic.List[string]
$objGroups = [ordered]@{}

function Ensure-Group([string]$name) {
  if (-not $objGroups.Contains($name)) {
    $objGroups[$name] = New-Object System.Collections.Generic.List[string]
  }
}

function Add-RawVert([double]$x, [double]$y, [double]$z) {
  $objV.Add((Fmt $x) + ' ' + (Fmt $y) + ' ' + (Fmt $z))
  return $objV.Count
}

function Add-RawUV([double]$u, [double]$v) {
  $objVT.Add((Fmt $u) + ' ' + (Fmt $v))
  return $objVT.Count
}

function Add-RawNormal([double]$x, [double]$y, [double]$z) {
  $objVN.Add((Fmt $x) + ' ' + (Fmt $y) + ' ' + (Fmt $z))
  return $objVN.Count
}

# Adds a quad whose corner vertices (p0..p3 counter-clockwise seen from outside) carry UVs
# given as fractions 0..1 inside the material tile. mirror reflects across the YZ plane.
function Add-QuadFrac([string]$group, $points, $uvFrac, $normal, $tile, [bool]$mirror = $false) {
  if ($mirror) {
    $mp = @()
    $mu = @()
    foreach ($idx in 3, 2, 1, 0) {
      $p = $points[$idx]
      $mp += ,@((-$p[0]), $p[1], $p[2])
      $mu += ,@($uvFrac[$idx][0], $uvFrac[$idx][1])
    }
    $points = $mp
    $uvFrac = $mu
    $normal = @((-$normal[0]), $normal[1], $normal[2])
  }
  Ensure-Group $group
  $ni = Add-RawNormal $normal[0] $normal[1] $normal[2]
  $tokens = @()
  for ($i = 0; $i -lt $points.Count; $i++) {
    $p = $points[$i]
    $vi = Add-RawVert $p[0] $p[1] $p[2]
    $u = $tile.u0 + ($tile.u1 - $tile.u0) * $uvFrac[$i][0]
    $v = $tile.v0 + ($tile.v1 - $tile.v0) * $uvFrac[$i][1]
    $ti = Add-RawUV $u $v
    $tokens += ("{0}/{1}/{2}" -f $vi, $ti, $ni)
  }
  $objGroups[$group].Add('f ' + ($tokens -join ' '))
}

function Add-QuadTile([string]$group, $p0, $p1, $p2, $p3, $normal, $tile, [bool]$mirror = $false) {
  Add-QuadFrac $group @($p0, $p1, $p2, $p3) @(@(0, 0), @(1, 0), @(1, 1), @(0, 1)) $normal $tile $mirror
}

function Add-ZFace([string]$group, [double]$x0, [double]$x1, [double]$y0, [double]$y1,
                   [double]$z, [int]$sign, $tile, [bool]$mirror = $false) {
  if ($sign -gt 0) {
    $p = @(@($x0, $y0, $z), @($x1, $y0, $z), @($x1, $y1, $z), @($x0, $y1, $z))
  } else {
    $p = @(@($x1, $y0, $z), @($x0, $y0, $z), @($x0, $y1, $z), @($x1, $y1, $z))
  }
  Add-QuadTile $group $p[0] $p[1] $p[2] $p[3] @(0, 0, $sign) $tile $mirror
}

function Add-XFace([string]$group, [double]$x, [double]$y0, [double]$y1,
                   [double]$z0, [double]$z1, [int]$sign, $tile, [bool]$mirror = $false) {
  if ($sign -gt 0) {
    $p = @(@($x, $y0, $z1), @($x, $y0, $z0), @($x, $y1, $z0), @($x, $y1, $z1))
  } else {
    $p = @(@($x, $y0, $z0), @($x, $y0, $z1), @($x, $y1, $z1), @($x, $y1, $z0))
  }
  Add-QuadTile $group $p[0] $p[1] $p[2] $p[3] @($sign, 0, 0) $tile $mirror
}

function Add-YFace([string]$group, [double]$y, [double]$x0, [double]$x1,
                   [double]$z0, [double]$z1, [int]$sign, $tile, [bool]$mirror = $false) {
  if ($sign -gt 0) {
    $p = @(@($x0, $y, $z1), @($x1, $y, $z1), @($x1, $y, $z0), @($x0, $y, $z0))
  } else {
    $p = @(@($x0, $y, $z0), @($x1, $y, $z0), @($x1, $y, $z1), @($x0, $y, $z1))
  }
  Add-QuadTile $group $p[0] $p[1] $p[2] $p[3] @(0, $sign, 0) $tile $mirror
}

# Painted leaf face quad with UVs mapped continuously across the whole leaf face bounds
# (bx0..bx1, by0..by1), so the separate strips around the vision panel keep one texture.
function Add-WhiteFace([string]$group, [double]$x0, [double]$x1, [double]$y0, [double]$y1,
                       [double]$z, [int]$sign, [double]$bx0, [double]$bx1,
                       [double]$by0, [double]$by1, $tile, [bool]$mirror = $false) {
  $uv = @()
  if ($sign -gt 0) {
    $pts = @(@($x0, $y0, $z), @($x1, $y0, $z), @($x1, $y1, $z), @($x0, $y1, $z))
    foreach ($p in $pts) {
      $uv += ,@((($p[0] - $bx0) / ($bx1 - $bx0)), (($p[1] - $by0) / ($by1 - $by0)))
    }
  } else {
    $pts = @(@($x1, $y0, $z), @($x0, $y0, $z), @($x0, $y1, $z), @($x1, $y1, $z))
    foreach ($p in $pts) {
      $uv += ,@((($bx1 - $p[0]) / ($bx1 - $bx0)), (($p[1] - $by0) / ($by1 - $by0)))
    }
  }
  Add-QuadFrac $group $pts $uv @(0, 0, $sign) $tile $mirror
}

# ---------------------------------------------------------------------------
# Frame: brushed stainless casing, stepped inner lip and dark rubber gasket.
# halfW is the model half width (0.5 single, 1.0 double, 1.5 for the 3x3 double);
# leafHalf is the hinge pivot x (0.395 / 0.90 / 1.35) where the gasket meets the leaf.
# ---------------------------------------------------------------------------
function Add-Frame([double]$s, [double]$halfW, [double]$leafHalf) {
  $fw = 0.075 * $s
  $hh = 0.085 * $s
  $cd = 0.085 * $s
  $lw = 0.015 * $s
  $lp = 0.010 * $s
  $ld = $cd + $lp
  $top = 2.0 * $s
  $cInX = $halfW - $fw
  $cInY = $top - $hh
  $ox = $cInX - $lw
  $oy = $cInY - $lw
  $gz = 0.032 * $s
  $leafTop = 1.88 * $s
  $frame = $tiles.frame
  $lip = $tiles.lip
  $rubber = $tiles.rubber

  # Casing jambs: front/back, outer side and floor bottom.
  Add-ZFace Frame (-$halfW) (-$cInX) 0 $cInY (-$cd) -1 $frame
  Add-ZFace Frame (-$halfW) (-$cInX) 0 $cInY $cd 1 $frame
  Add-XFace Frame (-$halfW) 0 $cInY (-$cd) $cd -1 $frame
  Add-YFace Frame 0 (-$halfW) (-$cInX) (-$cd) $cd -1 $frame
  Add-ZFace Frame $cInX $halfW 0 $cInY (-$cd) -1 $frame
  Add-ZFace Frame $cInX $halfW 0 $cInY $cd 1 $frame
  Add-XFace Frame $halfW 0 $cInY (-$cd) $cd 1 $frame
  Add-YFace Frame 0 $cInX $halfW (-$cd) $cd -1 $frame
  # Casing head: front/back, top and both ends; its bottom sits on lip and jambs.
  Add-ZFace Frame (-$halfW) $halfW $cInY $top (-$cd) -1 $frame
  Add-ZFace Frame (-$halfW) $halfW $cInY $top $cd 1 $frame
  Add-YFace Frame $top (-$halfW) $halfW (-$cd) $cd 1 $frame
  Add-XFace Frame (-$halfW) $cInY $top (-$cd) $cd -1 $frame
  Add-XFace Frame $halfW $cInY $top (-$cd) $cd 1 $frame

  # Stepped inner lip jambs (y 0..oy) and head (oy..cInY).
  Add-ZFace Frame (-$cInX) (-$ox) 0 $oy (-$ld) -1 $lip
  Add-ZFace Frame (-$cInX) (-$ox) 0 $oy $ld 1 $lip
  Add-XFace Frame (-$ox) 0 $oy (-$ld) $ld 1 $lip
  Add-XFace Frame (-$cInX) 0 $oy (-$ld) $ld -1 $lip
  Add-YFace Frame 0 (-$cInX) (-$ox) (-$ld) $ld -1 $lip
  Add-ZFace Frame $ox $cInX 0 $oy (-$ld) -1 $lip
  Add-ZFace Frame $ox $cInX 0 $oy $ld 1 $lip
  Add-XFace Frame $ox 0 $oy (-$ld) $ld -1 $lip
  Add-XFace Frame $cInX 0 $oy (-$ld) $ld 1 $lip
  Add-YFace Frame 0 $ox $cInX (-$ld) $ld -1 $lip
  Add-ZFace Frame (-$cInX) $cInX $oy $cInY (-$ld) -1 $lip
  Add-ZFace Frame (-$cInX) $cInX $oy $cInY $ld 1 $lip
  Add-YFace Frame $oy (-$cInX) $cInX (-$ld) $ld -1 $lip
  Add-XFace Frame (-$cInX) $oy $cInY (-$ld) $ld -1 $lip
  Add-XFace Frame $cInX $oy $cInY (-$ld) $ld 1 $lip

  # Dark rubber gasket lining the gap around the leaf (verticals to leaf top, head above).
  Add-ZFace Frame (-$ox) (-$leafHalf) 0 $leafTop (-$gz) -1 $rubber
  Add-ZFace Frame (-$ox) (-$leafHalf) 0 $leafTop $gz 1 $rubber
  Add-XFace Frame (-$leafHalf) 0 $leafTop (-$gz) $gz 1 $rubber
  Add-YFace Frame 0 (-$ox) (-$leafHalf) (-$gz) $gz -1 $rubber
  Add-ZFace Frame $leafHalf $ox 0 $leafTop (-$gz) -1 $rubber
  Add-ZFace Frame $leafHalf $ox 0 $leafTop $gz 1 $rubber
  Add-XFace Frame $leafHalf 0 $leafTop (-$gz) $gz -1 $rubber
  Add-YFace Frame 0 $leafHalf $ox (-$gz) $gz -1 $rubber
  Add-ZFace Frame (-$ox) $ox $leafTop $oy (-$gz) -1 $rubber
  Add-ZFace Frame (-$ox) $ox $leafTop $oy $gz 1 $rubber
  Add-YFace Frame $leafTop (-$ox) $ox (-$gz) $gz -1 $rubber
}

# ---------------------------------------------------------------------------
# Leaf: white painted panel with through-cut clear vision panel, brushed kick plates
# with folded top lips, satin window trim and rubber window gasket. Built as the
# right-hinged leaf (hinge at +pivot, latch at +pivot - width); mirror=true builds the
# left-hinged twin reflected across x = 0 for the double door families.
# ---------------------------------------------------------------------------
function Add-Leaf([string]$group, [double]$pivot, [double]$width, [double]$yMin,
                  [double]$yMax, [double]$s, [bool]$mirror, [bool]$meetingSeal = $false) {
  $paint = $tiles.paint
  $kick = $tiles.kick
  $trim = $tiles.trim
  $rubber = $tiles.rubber
  $glass = $tiles.glass

  $xLatch = $pivot - $width
  $xHinge = $pivot
  $halfT = 0.024 * $s
  $kickZ = 0.031 * $s
  $kickLipZ = 0.033 * $s
  $trimZ = 0.030 * $s
  $windowGasketZ = 0.028 * $s

  # Vision panel near the latch edge.
  $winW = 0.135 * $s
  $winH = 0.605 * $s
  $wx0 = $xLatch + 0.141 * $s
  $wx1 = $wx0 + $winW
  $wy0 = 1.055 * $s
  $wy1 = $wy0 + $winH
  $trimW = 0.014 * $s
  $tx0 = $wx0 - $trimW
  $tx1 = $wx1 + $trimW
  $ty0 = $wy0 - $trimW
  $ty1 = $wy1 + $trimW
  $gW = 0.006 * $s
  $gx0 = $wx0 + $gW
  $gx1 = $wx1 - $gW
  $gy0 = $wy0 + $gW
  $gy1 = $wy1 - $gW

  # White painted faces around the cut; continuous UVs span the whole leaf face.
  Add-WhiteFace $group $xLatch $wx0 $yMin $yMax (-$halfT) -1 $xLatch $xHinge $yMin $yMax $paint $mirror
  Add-WhiteFace $group $wx1 $xHinge $yMin $yMax (-$halfT) -1 $xLatch $xHinge $yMin $yMax $paint $mirror
  Add-WhiteFace $group $wx0 $wx1 $yMin $wy0 (-$halfT) -1 $xLatch $xHinge $yMin $yMax $paint $mirror
  Add-WhiteFace $group $wx0 $wx1 $wy1 $yMax (-$halfT) -1 $xLatch $xHinge $yMin $yMax $paint $mirror
  Add-WhiteFace $group $xLatch $wx0 $yMin $yMax $halfT 1 $xLatch $xHinge $yMin $yMax $paint $mirror
  Add-WhiteFace $group $wx1 $xHinge $yMin $yMax $halfT 1 $xLatch $xHinge $yMin $yMax $paint $mirror
  Add-WhiteFace $group $wx0 $wx1 $yMin $wy0 $halfT 1 $xLatch $xHinge $yMin $yMax $paint $mirror
  Add-WhiteFace $group $wx0 $wx1 $wy1 $yMax $halfT 1 $xLatch $xHinge $yMin $yMax $paint $mirror
  # Outer rim exposed when the door swings open. The latch edge uses the dark rubber finish
  # on double leaves so the pair reads with a sealed meeting seam.
  Add-XFace $group $xLatch $yMin $yMax (-$halfT) $halfT -1 $(if ($meetingSeal) { $rubber } else { $paint }) $mirror
  Add-XFace $group $xHinge $yMin $yMax (-$halfT) $halfT 1 $paint $mirror
  Add-YFace $group $yMax $xLatch $xHinge (-$halfT) $halfT 1 $paint $mirror
  Add-YFace $group $yMin $xLatch $xHinge (-$halfT) $halfT -1 $paint $mirror

  # Double-door meeting seal: a narrow dark rubber strip on both faces along the centre edge.
  if ($meetingSeal) {
    $sealW = 0.007 * $s
    $sealProud = 0.004 * $s
    $sx1 = $xLatch + $sealW
    Add-ZFace $group $xLatch $sx1 $yMin $yMax (-$halfT - $sealProud) -1 $rubber $mirror
    Add-XFace $group $sx1 $yMin $yMax (-$halfT - $sealProud) (-$halfT) 1 $rubber $mirror
    Add-XFace $group $xLatch $yMin $yMax (-$halfT - $sealProud) (-$halfT) -1 $rubber $mirror
    Add-YFace $group $yMax $xLatch $sx1 (-$halfT - $sealProud) (-$halfT) 1 $rubber $mirror
    Add-YFace $group $yMin $xLatch $sx1 (-$halfT - $sealProud) (-$halfT) -1 $rubber $mirror
    Add-ZFace $group $xLatch $sx1 $yMin $yMax ($halfT + $sealProud) 1 $rubber $mirror
    Add-XFace $group $sx1 $yMin $yMax $halfT ($halfT + $sealProud) 1 $rubber $mirror
    Add-XFace $group $xLatch $yMin $yMax $halfT ($halfT + $sealProud) -1 $rubber $mirror
    Add-YFace $group $yMax $xLatch $sx1 $halfT ($halfT + $sealProud) 1 $rubber $mirror
    Add-YFace $group $yMin $xLatch $sx1 $halfT ($halfT + $sealProud) -1 $rubber $mirror
  }

  # Brushed kick plates on both faces with left/right/bottom returns; top is under the lip.
  $kickInset = 0.004 * $s
  $kx0 = $xLatch + $kickInset
  $kx1 = $xHinge - $kickInset
  $ky0 = $yMin + 0.010 * $s
  $ky1 = $ky0 + 0.318 * $s
  Add-ZFace $group $kx0 $kx1 $ky0 $ky1 (-$kickZ) -1 $kick $mirror
  Add-XFace $group $kx0 $ky0 $ky1 (-$kickZ) (-$halfT) -1 $kick $mirror
  Add-XFace $group $kx1 $ky0 $ky1 (-$kickZ) (-$halfT) 1 $kick $mirror
  Add-YFace $group $ky0 $kx0 $kx1 (-$kickZ) (-$halfT) -1 $kick $mirror
  Add-ZFace $group $kx0 $kx1 $ky0 $ky1 $kickZ 1 $kick $mirror
  Add-XFace $group $kx0 $ky0 $ky1 $halfT $kickZ -1 $kick $mirror
  Add-XFace $group $kx1 $ky0 $ky1 $halfT $kickZ 1 $kick $mirror
  Add-YFace $group $ky0 $kx0 $kx1 $halfT $kickZ -1 $kick $mirror

  # Folded top lips on the kick plates: front face, top and both ends.
  $lipH = 0.008 * $s
  $ly1 = $ky1 + $lipH
  Add-ZFace $group $kx0 $kx1 $ky1 $ly1 (-$kickLipZ) -1 $trim $mirror
  Add-YFace $group $ly1 $kx0 $kx1 (-$kickLipZ) (-$halfT) 1 $trim $mirror
  Add-XFace $group $kx0 $ky1 $ly1 (-$kickLipZ) (-$halfT) -1 $trim $mirror
  Add-XFace $group $kx1 $ky1 $ly1 (-$kickLipZ) (-$halfT) 1 $trim $mirror
  Add-ZFace $group $kx0 $kx1 $ky1 $ly1 $kickLipZ 1 $trim $mirror
  Add-YFace $group $ly1 $kx0 $kx1 $halfT $kickLipZ 1 $trim $mirror
  Add-XFace $group $kx0 $ky1 $ly1 $halfT $kickLipZ -1 $trim $mirror
  Add-XFace $group $kx1 $ky1 $ly1 $halfT $kickLipZ 1 $trim $mirror

  # Satin window trim on both faces: ring face, outer step returns and inner returns.
  Add-ZFace $group $tx0 $wx0 $wy0 $wy1 (-$trimZ) -1 $trim $mirror
  Add-ZFace $group $wx1 $tx1 $wy0 $wy1 (-$trimZ) -1 $trim $mirror
  Add-ZFace $group $tx0 $tx1 $ty0 $wy0 (-$trimZ) -1 $trim $mirror
  Add-ZFace $group $tx0 $tx1 $wy1 $ty1 (-$trimZ) -1 $trim $mirror
  Add-XFace $group $tx0 $wy0 $wy1 (-$trimZ) (-$halfT) -1 $trim $mirror
  Add-XFace $group $tx1 $wy0 $wy1 (-$trimZ) (-$halfT) 1 $trim $mirror
  Add-YFace $group $ty0 $tx0 $tx1 (-$trimZ) (-$halfT) -1 $trim $mirror
  Add-YFace $group $ty1 $tx0 $tx1 (-$trimZ) (-$halfT) 1 $trim $mirror
  Add-XFace $group $wx0 $wy0 $wy1 (-$trimZ) (-$halfT) 1 $trim $mirror
  Add-XFace $group $wx1 $wy0 $wy1 (-$trimZ) (-$halfT) -1 $trim $mirror
  Add-YFace $group $wy0 $wx0 $wx1 (-$trimZ) (-$halfT) 1 $trim $mirror
  Add-YFace $group $wy1 $wx0 $wx1 (-$trimZ) (-$halfT) -1 $trim $mirror
  Add-ZFace $group $tx0 $wx0 $wy0 $wy1 $trimZ 1 $trim $mirror
  Add-ZFace $group $wx1 $tx1 $wy0 $wy1 $trimZ 1 $trim $mirror
  Add-ZFace $group $tx0 $tx1 $ty0 $wy0 $trimZ 1 $trim $mirror
  Add-ZFace $group $tx0 $tx1 $wy1 $ty1 $trimZ 1 $trim $mirror
  Add-XFace $group $tx0 $wy0 $wy1 $halfT $trimZ -1 $trim $mirror
  Add-XFace $group $tx1 $wy0 $wy1 $halfT $trimZ 1 $trim $mirror
  Add-YFace $group $ty0 $tx0 $tx1 $halfT $trimZ -1 $trim $mirror
  Add-YFace $group $ty1 $tx0 $tx1 $halfT $trimZ 1 $trim $mirror
  Add-XFace $group $wx0 $wy0 $wy1 $halfT $trimZ 1 $trim $mirror
  Add-XFace $group $wx1 $wy0 $wy1 $halfT $trimZ -1 $trim $mirror
  Add-YFace $group $wy0 $wx0 $wx1 $halfT $trimZ 1 $trim $mirror
  Add-YFace $group $wy1 $wx0 $wx1 $halfT $trimZ -1 $trim $mirror

  # Dark rubber gasket ring inside the window cut: front/back rings and inner returns.
  Add-ZFace $group $wx0 $gx0 $wy0 $wy1 (-$windowGasketZ) -1 $rubber $mirror
  Add-ZFace $group $gx1 $wx1 $wy0 $wy1 (-$windowGasketZ) -1 $rubber $mirror
  Add-ZFace $group $gx0 $gx1 $wy0 $gy0 (-$windowGasketZ) -1 $rubber $mirror
  Add-ZFace $group $gx0 $gx1 $gy1 $wy1 (-$windowGasketZ) -1 $rubber $mirror
  Add-ZFace $group $wx0 $gx0 $wy0 $wy1 $windowGasketZ 1 $rubber $mirror
  Add-ZFace $group $gx1 $wx1 $wy0 $wy1 $windowGasketZ 1 $rubber $mirror
  Add-ZFace $group $gx0 $gx1 $wy0 $gy0 $windowGasketZ 1 $rubber $mirror
  Add-ZFace $group $gx0 $gx1 $gy1 $wy1 $windowGasketZ 1 $rubber $mirror
  Add-XFace $group $gx0 $wy0 $wy1 (-$windowGasketZ) $windowGasketZ 1 $rubber $mirror
  Add-XFace $group $gx1 $wy0 $wy1 (-$windowGasketZ) $windowGasketZ -1 $rubber $mirror
  Add-YFace $group $gy0 $gx0 $gx1 (-$windowGasketZ) $windowGasketZ 1 $rubber $mirror
  Add-YFace $group $gy1 $gx0 $gx1 (-$windowGasketZ) $windowGasketZ -1 $rubber $mirror

  # Clear cutout glass pane across the opening (renderer culls nothing, so one face suffices).
  # The tile carries the opaque side columns; the top and bottom rim strips sample the left
  # opaque column and are only pane width / 16 tall, matching the side rim thickness in world
  # space. Both strips are horizontally mirror-symmetric, like the side columns.
  Add-ZFace $group $gx0 $gx1 $gy0 $gy1 0 -1 $glass $mirror
  $rim = ($gx1 - $gx0) / 16.0
  $ru = 0.5 / 16.0
  $rimUV = @(@($ru, 0.5), @($ru, 0.5), @($ru, 0.5), @($ru, 0.5))
  Add-QuadFrac $group @(@($gx1, $gy0, 0.0), @($gx0, $gy0, 0.0), @($gx0, ($gy0 + $rim), 0.0), @($gx1, ($gy0 + $rim), 0.0)) $rimUV @(0, 0, -1) $glass $mirror
  Add-QuadFrac $group @(@($gx1, ($gy1 - $rim), 0.0), @($gx0, ($gy1 - $rim), 0.0), @($gx0, $gy1, 0.0), @($gx1, $gy1, 0.0)) $rimUV @(0, 0, -1) $glass $mirror
}

# ---------------------------------------------------------------------------
# Build the three model variants
# ---------------------------------------------------------------------------
$variants = @(
  @{
    id = 'facility_door'
    halfW = 0.5; s = 1.0; leafHalf = 0.395
    leaves = @(@{ name = 'Door'; pivot = 0.395; width = 0.79; mirror = $false })
  },
  @{
    id = 'facility_door_double'
    halfW = 1.0; s = 1.0; leafHalf = 0.90; meetingSeal = $true
    leaves = @(
      @{ name = 'DoorRight'; pivot = 0.90; width = 0.90; mirror = $false },
      @{ name = 'DoorLeft'; pivot = 0.90; width = 0.90; mirror = $true }
    )
  },
  @{
    id = 'facility_door_double_3x3'
    halfW = 1.5; s = 1.5; leafHalf = 1.35; meetingSeal = $true
    leaves = @(
      @{ name = 'DoorRight'; pivot = 1.35; width = 1.35; mirror = $false },
      @{ name = 'DoorLeft'; pivot = 1.35; width = 1.35; mirror = $true }
    )
  }
)

foreach ($variant in $variants) {
  $objV.Clear(); $objVT.Clear(); $objVN.Clear(); $objGroups.Clear()
  $s = [double]$variant.s
  Add-Frame $s ([double]$variant.halfW) ([double]$variant.leafHalf)
  $yMin = 0.02 * $s
  $yMax = 1.88 * $s
  foreach ($leaf in $variant.leaves) {
    Add-Leaf $leaf.name ([double]$leaf.pivot) ([double]$leaf.width) $yMin $yMax $s ([bool]$leaf.mirror) $variant.ContainsKey('meetingSeal')
  }
  $outPath = Join-Path $ModelDir ($variant.id + '.obj')
  $sb = New-Object System.Text.StringBuilder
  [void]$sb.AppendLine('# ' + $variant.id)
  [void]$sb.AppendLine('# Generated by source-art/facility-door/build_facility_door.ps1.')
  [void]$sb.AppendLine('# Model space: origin = bottom centre of the core cell, front faces NORTH (-Z).')
  [void]$sb.AppendLine('# Leaf pivots match the office-door helpers; textures sample the 64x32 facility_door.png atlas.')
  foreach ($line in $objV) { [void]$sb.AppendLine('v ' + $line) }
  foreach ($line in $objVT) { [void]$sb.AppendLine('vt ' + $line) }
  foreach ($line in $objVN) { [void]$sb.AppendLine('vn ' + $line) }
  foreach ($group in $objGroups.Keys) {
    [void]$sb.AppendLine('o ' + $group)
    foreach ($face in $objGroups[$group]) { [void]$sb.AppendLine($face) }
  }
  [System.IO.File]::WriteAllText($outPath, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))
  $tris = 0
  foreach ($group in $objGroups.Keys) {
    $faceCount = 0
    foreach ($face in $objGroups[$group]) {
      $toks = @($face -split '\s+' | Select-Object -Skip 1)
      $tris += ($toks.Count - 2)
      $faceCount++
    }
    Write-Output ("{0}: group {1} faces={2}" -f $variant.id, $group, $faceCount)
  }
  Write-Output ("{0,-28} -> {1} ({2} triangles, {3} bytes)" -f $variant.id, $outPath, $tris, (Get-Item $outPath).Length)
}
