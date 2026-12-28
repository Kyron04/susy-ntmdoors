# SPDX-License-Identifier: GPL-3.0-only
param(
  [string]$RepoRoot = (Join-Path $PSScriptRoot '..\..'),
  [string]$TextureOut = '',
  [string]$SourceTextureOut = '',
  [string]$ModelDir = ''
)

# Builds the runtime assets for the Porthole Window Door family (ntmdoors):
#   porthole_window_door.obj             - 1x2 single leaf, hinged on the right jamb
#   porthole_window_door_double.obj      - 2x2 double door (two mirrored leaves)
#   porthole_window_door_double_3x3.obj  - 3x3 double door (1.5x office-door scale)
#   porthole_window_door.png             - 64x128 runtime atlas
#
# The Frame group of each model is copied verbatim (geometry + UVs) from the matching
# HBM/office door model so the doorway, footprint and collision boxes line up with the
# office doors. The Door group(s) are generated from the workshop kitchen door template
# (ntmdoors-preview/model.js): dark grey panel, circular steel-ring portholes with six
# hex bolts per ring, dark glass over a black backing disc, light grey lower steel kick
# plate and two simple outer-edge hinges per leaf. No handles.
#
# Model space matches the office doors: origin = bottom centre of the core cell, front
# faces NORTH (-Z). Leaf pivots and sizes match officeDoorSingle / officeDoorScaled:
#   single: Door      pivot x=+0.395, x -0.395..0.395, y 0.02..1.88, panel half-depth 0.035
#   double: DoorRight pivot x=+0.900, x 0..0.8798; DoorLeft pivot x=-0.900, x -0.8798..0
#   3x3:    DoorRight pivot x=+1.350, x 0..1.3197; DoorLeft pivot x=-1.350, x -1.3197..0
#
# Texture atlas (64x128, u right, v up in OBJ convention):
#   The old 32x64 office_door_1.png is upscaled 2x for the Frame UV regions (right column
#   x 48..64 y 0..80 and bottom strip x 0..48 y 120..128). The remaining free area holds
#   16x16/32x32 material swatches matching the previewer's Kitchen* materials. Glass is an
#   opaque dark composite tile (matching the preview's translucent glass over the backing)
#   so the runtime cutout-alpha door path needs no transparency sorting.

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$inv = [System.Globalization.CultureInfo]::InvariantCulture

if (-not $TextureOut) {
  $TextureOut = Join-Path $RepoRoot 'src\main\resources\assets\ntmdoors\textures\models\doors\porthole_window_door.png'
}
if (-not $SourceTextureOut) { $SourceTextureOut = Join-Path $PSScriptRoot 'porthole_window_door.png' }
if (-not $ModelDir) { $ModelDir = Join-Path $RepoRoot 'src\main\resources\assets\ntmdoors\models\doors' }

$officeModelDir = Join-Path $RepoRoot 'src\main\resources\assets\ntmdoors\models\doors'
$officeTexture = Join-Path $RepoRoot 'src\main\resources\assets\ntmdoors\textures\models\doors\office_door_1.png'
$TexW = 64
$TexH = 128

function Fmt([double]$value) {
  $r = [Math]::Round($value, 6, [MidpointRounding]::AwayFromZero)
  if ([Math]::Abs($r) -lt 1e-9) { $r = 0.0 }
  if ($r -eq 0.0) { return '0' }
  return $r.ToString('0.######', $inv)
}

# ---------------------------------------------------------------------------
# Texture generation
# ---------------------------------------------------------------------------
function Set-NoiseTile([System.Drawing.Bitmap]$bmp, [int]$px, [int]$py, [int]$size,
                       [int[]]$rgb, [int]$variation, [uint32]$seed) {
  [uint32]$state = $seed
  for ($y = 0; $y -lt $size; $y++) {
    for ($x = 0; $x -lt $size; $x++) {
      $state = [uint32]((([uint64]$state * 1664525) + 1013904223) % 4294967296)
      $unit = [double]$state / 4294967296.0
      $delta = [int][Math]::Round(($unit * 2.0 - 1.0) * $variation, [MidpointRounding]::AwayFromZero)
      $r = [Math]::Max(0, [Math]::Min(255, $rgb[0] + $delta))
      $g = [Math]::Max(0, [Math]::Min(255, $rgb[1] + $delta))
      $b = [Math]::Max(0, [Math]::Min(255, $rgb[2] + $delta))
      $bmp.SetPixel($px + $x, $py + $y, [System.Drawing.Color]::FromArgb(255, $r, $g, $b))
    }
  }
}

function Set-SolidTile([System.Drawing.Bitmap]$bmp, [int]$px, [int]$py, [int]$size, [int[]]$rgb) {
  for ($y = 0; $y -lt $size; $y++) {
    for ($x = 0; $x -lt $size; $x++) {
      $bmp.SetPixel($px + $x, $py + $y, [System.Drawing.Color]::FromArgb(255, $rgb[0], $rgb[1], $rgb[2]))
    }
  }
}

# Tile rectangles in pixels: @{ px; py; size }
$tilePx = @{
  panel   = @{ px = 0;  py = 0;  size = 32 }
  kick    = @{ px = 32; py = 0;  size = 16 }
  ring    = @{ px = 32; py = 16; size = 16 }
  lip     = @{ px = 0;  py = 32; size = 16 }
  bolt    = @{ px = 16; py = 32; size = 16 }
  hinge   = @{ px = 32; py = 32; size = 16 }
  backing = @{ px = 0;  py = 48; size = 16 }
  glass   = @{ px = 16; py = 48; size = 16 }
}

$oldBmp = New-Object System.Drawing.Bitmap($officeTexture)
$bmp = New-Object System.Drawing.Bitmap($TexW, $TexH, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
try {
  if ($oldBmp.Width -ne 32 -or $oldBmp.Height -ne 64) {
    throw "Expected 32x64 office_door_1.png, got $($oldBmp.Width)x$($oldBmp.Height)"
  }
  $g = [System.Drawing.Graphics]::FromImage($bmp)
  try {
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
    $g.DrawImage($oldBmp, 0, 0, $TexW, $TexH)
  } finally { $g.Dispose() }

  # Overwrite the old Door/Handle atlas area with a plain panel-grey base; the Frame UV
  # islands (right column x48..64 y0..80 and bottom strip x0..48 y120..128) stay untouched.
  for ($y = 0; $y -lt 120; $y++) {
    for ($x = 0; $x -lt 48; $x++) {
      $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, 68, 74, 77))
    }
  }
  for ($y = 80; $y -lt 128; $y++) {
    for ($x = 48; $x -lt 64; $x++) {
      $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, 68, 74, 77))
    }
  }

  Set-NoiseTile $bmp 0 0 32 @(68, 74, 77) 1 0x51a7
  Set-NoiseTile $bmp 32 0 16 @(180, 185, 188) 2 0x9c31
  Set-NoiseTile $bmp 32 16 16 @(200, 205, 208) 1 0x77c1
  Set-SolidTile $bmp 0 32 16 @(137, 146, 152)
  Set-SolidTile $bmp 16 32 16 @(85, 92, 97)
  Set-SolidTile $bmp 32 32 16 @(146, 154, 160)
  Set-SolidTile $bmp 0 48 16 @(6, 9, 11)
  Set-SolidTile $bmp 16 48 16 @(28, 38, 44)

  New-Item -ItemType Directory -Force -Path (Split-Path -Parent $TextureOut) | Out-Null
  $bmp.Save($TextureOut, [System.Drawing.Imaging.ImageFormat]::Png)
  $bmp.Save($SourceTextureOut, [System.Drawing.Imaging.ImageFormat]::Png)
} finally {
  $bmp.Dispose()
  $oldBmp.Dispose()
}
Write-Output "texture  $TexW x $TexH -> $TextureOut (+ source copy)"

# UV tiles in OBJ coordinates (vt v=1 is image top; v decreases downward).
$tiles = @{}
foreach ($name in $tilePx.Keys) {
  $t = $tilePx[$name]
  $tiles[$name] = @{
    u0 = $t.px / $TexW
    u1 = ($t.px + $t.size) / $TexW
    vTop = 1.0 - $t.py / $TexH
    vBottom = 1.0 - ($t.py + $t.size) / $TexH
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

function Add-Quad([string]$group, [double[]]$p0, [double[]]$p1, [double[]]$p2, [double[]]$p3,
                  [double[]]$normal, $tile) {
  Ensure-Group $group
  $v0 = Add-RawVert $p0[0] $p0[1] $p0[2]
  $v1 = Add-RawVert $p1[0] $p1[1] $p1[2]
  $v2 = Add-RawVert $p2[0] $p2[1] $p2[2]
  $v3 = Add-RawVert $p3[0] $p3[1] $p3[2]
  $t0 = Add-RawUV $tile.u0 $tile.vTop
  $t1 = Add-RawUV $tile.u1 $tile.vTop
  $t2 = Add-RawUV $tile.u1 $tile.vBottom
  $t3 = Add-RawUV $tile.u0 $tile.vBottom
  $objVN.Add((Fmt $normal[0]) + ' ' + (Fmt $normal[1]) + ' ' + (Fmt $normal[2]))
  $n = $objVN.Count
  $objGroups[$group].Add("f $v0/$t0/$n $v1/$t1/$n $v2/$t2/$n $v3/$t3/$n")
}

function Add-Tri([string]$group, [double[]]$p0, [double[]]$p1, [double[]]$p2,
                 [double[]]$normal, [double[]]$uv0, [double[]]$uv1, [double[]]$uv2, $tile) {
  Ensure-Group $group
  $v0 = Add-RawVert $p0[0] $p0[1] $p0[2]
  $v1 = Add-RawVert $p1[0] $p1[1] $p1[2]
  $v2 = Add-RawVert $p2[0] $p2[1] $p2[2]
  $t0 = Add-RawUV ($tile.u0 + ($tile.u1 - $tile.u0) * $uv0[0]) ($tile.vTop + ($tile.vBottom - $tile.vTop) * $uv0[1])
  $t1 = Add-RawUV ($tile.u0 + ($tile.u1 - $tile.u0) * $uv1[0]) ($tile.vTop + ($tile.vBottom - $tile.vTop) * $uv1[1])
  $t2 = Add-RawUV ($tile.u0 + ($tile.u1 - $tile.u0) * $uv2[0]) ($tile.vTop + ($tile.vBottom - $tile.vTop) * $uv2[1])
  $objVN.Add((Fmt $normal[0]) + ' ' + (Fmt $normal[1]) + ' ' + (Fmt $normal[2]))
  $n = $objVN.Count
  $objGroups[$group].Add("f $v0/$t0/$n $v1/$t1/$n $v2/$t2/$n")
}

function Add-Box([string]$group, [double]$x0, [double]$x1, [double]$y0, [double]$y1,
                 [double]$z0, [double]$z1, $tile) {
  if ($x0 -gt $x1) { $tmp = $x0; $x0 = $x1; $x1 = $tmp }
  if ($y0 -gt $y1) { $tmp = $y0; $y0 = $y1; $y1 = $tmp }
  if ($z0 -gt $z1) { $tmp = $z0; $z0 = $z1; $z1 = $tmp }
  # -Z front
  Add-Quad $group @($x1, $y0, $z0) @($x0, $y0, $z0) @($x0, $y1, $z0) @($x1, $y1, $z0) @(0, 0, -1) $tile
  # +Z back
  Add-Quad $group @($x0, $y0, $z1) @($x1, $y0, $z1) @($x1, $y1, $z1) @($x0, $y1, $z1) @(0, 0, 1) $tile
  # -X left
  Add-Quad $group @($x0, $y0, $z0) @($x0, $y0, $z1) @($x0, $y1, $z1) @($x0, $y1, $z0) @(-1, 0, 0) $tile
  # +X right
  Add-Quad $group @($x1, $y0, $z1) @($x1, $y0, $z0) @($x1, $y1, $z0) @($x1, $y1, $z1) @(1, 0, 0) $tile
  # +Y top
  Add-Quad $group @($x0, $y1, $z0) @($x0, $y1, $z1) @($x1, $y1, $z1) @($x1, $y1, $z0) @(0, 1, 0) $tile
  # -Y bottom
  Add-Quad $group @($x0, $y0, $z1) @($x0, $y0, $z0) @($x1, $y0, $z0) @($x1, $y0, $z1) @(0, -1, 0) $tile
}

function Add-ZCylinder([string]$group, [double]$cx, [double]$cy, [double]$r,
                       [double]$z0, [double]$z1, [int]$segments, $tile,
                       [bool]$side = $true, [bool]$frontCap = $true, [bool]$backCap = $true) {
  if ($z0 -gt $z1) { $tmp = $z0; $z0 = $z1; $z1 = $tmp }
  for ($i = 0; $i -lt $segments; $i++) {
    $a0 = 2.0 * [Math]::PI * $i / $segments
    $a1 = 2.0 * [Math]::PI * ($i + 1) / $segments
    $c0 = [Math]::Cos($a0); $s0 = [Math]::Sin($a0)
    $c1 = [Math]::Cos($a1); $s1 = [Math]::Sin($a1)
    $p0 = @(($cx + $r * $c0), ($cy + $r * $s0), $z0)
    $p1 = @(($cx + $r * $c1), ($cy + $r * $s1), $z0)
    $q0 = @(($cx + $r * $c0), ($cy + $r * $s0), $z1)
    $q1 = @(($cx + $r * $c1), ($cy + $r * $s1), $z1)
    if ($side) {
      $am = ($a0 + $a1) * 0.5
      $nm = @([Math]::Cos($am), [Math]::Sin($am), 0.0)
      Add-Quad $group $q0 $p0 $p1 $q1 $nm $tile
    }
    $cc = @($cx, $cy)
    if ($frontCap) {
      $uvC = @(0.5, 0.5)
      $uv0 = @((0.5 + 0.42 * $c0), (0.5 + 0.42 * $s0))
      $uv1 = @((0.5 + 0.42 * $c1), (0.5 + 0.42 * $s1))
      Add-Tri $group @($cx, $cy, $z0) $p1 $p0 @(0, 0, -1) $uvC $uv1 $uv0 $tile
    }
    if ($backCap) {
      $uvC = @(0.5, 0.5)
      $uv0 = @((0.5 + 0.42 * $c0), (0.5 - 0.42 * $s0))
      $uv1 = @((0.5 + 0.42 * $c1), (0.5 - 0.42 * $s1))
      Add-Tri $group @($cx, $cy, $z1) $q0 $q1 @(0, 0, 1) $uvC $uv0 $uv1 $tile
    }
  }
}

function Add-YCylinder([string]$group, [double]$cx, [double]$cy, [double]$cz, [double]$r,
                       [double]$height, [int]$segments, $tile) {
  $y0 = $cy - $height * 0.5
  $y1 = $cy + $height * 0.5
  for ($i = 0; $i -lt $segments; $i++) {
    $a0 = 2.0 * [Math]::PI * $i / $segments
    $a1 = 2.0 * [Math]::PI * ($i + 1) / $segments
    $c0 = [Math]::Cos($a0); $s0 = [Math]::Sin($a0)
    $c1 = [Math]::Cos($a1); $s1 = [Math]::Sin($a1)
    $t0 = @(($cx + $r * $c0), $y1, ($cz + $r * $s0))
    $t1 = @(($cx + $r * $c1), $y1, ($cz + $r * $s1))
    $b1 = @(($cx + $r * $c1), $y0, ($cz + $r * $s1))
    $b0 = @(($cx + $r * $c0), $y0, ($cz + $r * $s0))
    $am = ($a0 + $a1) * 0.5
    $nm = @([Math]::Cos($am), 0.0, [Math]::Sin($am))
    Add-Quad $group $t0 $t1 $b1 $b0 $nm $tile
    $uvC = @(0.5, 0.5)
    $uv0 = @((0.5 + 0.42 * $c0), (0.5 + 0.42 * $s0))
    $uv1 = @((0.5 + 0.42 * $c1), (0.5 + 0.42 * $s1))
    # top cap (+Y): center, P1, P0
    Add-Tri $group @($cx, $y1, $cz) $t0 $t1 @(0, 1, 0) $uvC $uv0 $uv1 $tile
    # bottom cap (-Y): center, P0, P1
    Add-Tri $group @($cx, $y0, $cz) $b0 $b1 @(0, -1, 0) $uvC $uv0 $uv1 $tile
  }
}

function Add-RingBand([string]$group, [double]$cx, [double]$cy, [double]$rIn, [double]$rOut,
                      [double]$z0, [double]$z1, [int]$segments, $tile) {
  if ($z0 -gt $z1) { $tmp = $z0; $z0 = $z1; $z1 = $tmp }
  for ($i = 0; $i -lt $segments; $i++) {
    $a0 = 2.0 * [Math]::PI * $i / $segments
    $a1 = 2.0 * [Math]::PI * ($i + 1) / $segments
    $c0 = [Math]::Cos($a0); $s0 = [Math]::Sin($a0)
    $c1 = [Math]::Cos($a1); $s1 = [Math]::Sin($a1)
    $in0 = @(($cx + $rIn * $c0), ($cy + $rIn * $s0))
    $in1 = @(($cx + $rIn * $c1), ($cy + $rIn * $s1))
    $out0 = @(($cx + $rOut * $c0), ($cy + $rOut * $s0))
    $out1 = @(($cx + $rOut * $c1), ($cy + $rOut * $s1))
    # front cap (-Z)
    Add-Quad $group @($in0[0], $in0[1], $z0) @($in1[0], $in1[1], $z0) @($out1[0], $out1[1], $z0) @($out0[0], $out0[1], $z0) @(0, 0, -1) $tile
    # back cap (+Z)
    Add-Quad $group @($in0[0], $in0[1], $z1) @($out0[0], $out0[1], $z1) @($out1[0], $out1[1], $z1) @($in1[0], $in1[1], $z1) @(0, 0, 1) $tile
    $am = ($a0 + $a1) * 0.5
    $rad = @([Math]::Cos($am), [Math]::Sin($am), 0.0)
    $inward = @((-$rad[0]), (-$rad[1]), 0.0)
    # outer wall
    Add-Quad $group @($out0[0], $out0[1], $z1) @($out0[0], $out0[1], $z0) @($out1[0], $out1[1], $z0) @($out1[0], $out1[1], $z1) $rad $tile
    # inner wall
    Add-Quad $group @($in0[0], $in0[1], $z0) @($in0[0], $in0[1], $z1) @($in1[0], $in1[1], $z1) @($in1[0], $in1[1], $z0) $inward $tile
  }
}

# ---------------------------------------------------------------------------
# Frame import from an existing office-door OBJ (Frame group, v/vt only)
# ---------------------------------------------------------------------------
function Copy-FrameGroup([string]$sourcePath, [string]$group) {
  $lines = [System.IO.File]::ReadAllLines($sourcePath)
  $sv = New-Object System.Collections.Generic.List[double[]]
  $svt = New-Object System.Collections.Generic.List[double[]]
  $inFrame = $false
  $srcFaces = New-Object System.Collections.Generic.List[object]
  foreach ($rawLine in $lines) {
    $line = $rawLine.Trim()
    if ($line.Length -eq 0 -or $line.StartsWith('#')) { continue }
    if ($line -match '^v\s+') {
      $p = $line -split '\s+'
      $sv.Add([double[]]@([double]::Parse($p[1], $inv), [double]::Parse($p[2], $inv), [double]::Parse($p[3], $inv)))
    } elseif ($line -match '^vt\s+') {
      $p = $line -split '\s+'
      $svt.Add([double[]]@([double]::Parse($p[1], $inv), [double]::Parse($p[2], $inv)))
    } elseif ($line -match '^o\s+(.+)$') {
      $inFrame = ($Matches[1].Trim() -eq 'Frame')
    } elseif ($inFrame -and $line -match '^f\s+') {
      $tokens = @($line -split '\s+' | Select-Object -Skip 1)
      $pairs = New-Object System.Collections.Generic.List[object]
      foreach ($tok in $tokens) {
        if ($tok -match '^(\d+)/(\d+)') {
          $pairs.Add(@(([int]$Matches[1] - 1), ([int]$Matches[2] - 1)))
        } else { throw "Unsupported Frame face token '$tok' in $sourcePath" }
      }
      $srcFaces.Add($pairs)
    }
  }
  if ($srcFaces.Count -eq 0) { throw "No Frame faces found in $sourcePath" }
  Ensure-Group $group
  $mapV = @{}
  $mapVT = @{}
  foreach ($pairs in $srcFaces) {
    $tokens = @()
    foreach ($pair in $pairs) {
      $oldV = [int]$pair[0]; $oldVT = [int]$pair[1]
      if (-not $mapV.ContainsKey($oldV)) {
        $p = $sv[$oldV]
        $mapV[$oldV] = Add-RawVert $p[0] $p[1] $p[2]
      }
      if (-not $mapVT.ContainsKey($oldVT)) {
        $p = $svt[$oldVT]
        $mapVT[$oldVT] = Add-RawUV $p[0] $p[1]
      }
      $tokens += ("{0}/{1}" -f $mapV[$oldV], $mapVT[$oldVT])
    }
    $objGroups[$group].Add('f ' + ($tokens -join ' '))
  }
  return $srcFaces.Count
}

# ---------------------------------------------------------------------------
# Previewer constants (workshop pixels relative to the leaf hinge axis)
# ---------------------------------------------------------------------------
$AXIS_GAP = 0.35
$LEAF_W = 15.25
$PIVOT_TO_INNER = $AXIS_GAP + $LEAF_W  # 15.60 px, mapped to the office-door leaf span
$SEAM_HALF = 0.25
$WINDOW_U = $LEAF_W / 2.0
$WINDOW_Y = 22.0
$RING_OUTER_R = 3.75
$RING_INNER_R = 2.65
$RING_LIP_OUTER_R = 2.76
$RING_LIP_INNER_R = 2.49
$GLASS_R = 2.58
$BOLT_COUNT = 6
$BOLT_RING_R = 3.20
$BOLT_R = 0.29
$BOLT_SEGMENTS = 6
$RING_SEGMENTS = 32
$GLASS_SEGMENTS = 24
$HINGE_Y = @(6.0, 26.0)
$HINGE_PLATE_W = 1.55
$HINGE_PLATE_H = 2.6
$HINGE_BARREL_R = 0.48
$HINGE_BARREL_H = 2.8
$HINGE_BARREL_SEGMENTS = 12

function Build-Leaf([string]$group, [string]$side, [double]$pivotX, [double]$span,
                    [double]$yMin, [double]$yMax, [double]$halfT) {
  # side: 'right' = hinged at pivot on the right, leaf extends toward -X;
  #       'left'  = hinged at pivot on the left, leaf extends toward +X.
  $xDir = if ($side -eq 'left') { 1.0 } else { -1.0 }
  $sx = $span / $PIVOT_TO_INNER
  $sy = ($yMax - $yMin) / 32.0
  $sz = $halfT
  $sr = $sx

  function XU([double]$u) { return $pivotX + $xDir * ($AXIS_GAP + $u) * $sx }
  function YP([double]$y) { return $yMin + $y * $sy }
  function ZP([double]$z) { return -$z * $sz }

  $tPanel = $tiles.panel; $tKick = $tiles.kick; $tRing = $tiles.ring; $tLip = $tiles.lip
  $tBolt = $tiles.bolt; $tHinge = $tiles.hinge; $tBacking = $tiles.backing; $tGlass = $tiles.glass

  $cx = XU $WINDOW_U
  $cy = YP $WINDOW_Y

  # Main dark grey panel.
  $px0 = [Math]::Min((XU 0), (XU $LEAF_W))
  $px1 = [Math]::Max((XU 0), (XU $LEAF_W))
  Add-Box $group $px0 $px1 (YP 0) (YP 32) (-$halfT) $halfT $tPanel

  # Light grey steel kick plates near the base, on both faces.
  $ku0 = 0.15
  $ku1 = $LEAF_W - 0.15
  $kx0 = [Math]::Min((XU $ku0), (XU $ku1))
  $kx1 = [Math]::Max((XU $ku0), (XU $ku1))
  Add-Box $group $kx0 $kx1 (YP 0) (YP 4.7) (ZP 1.32) (ZP 1.0) $tKick
  Add-Box $group $kx0 $kx1 (YP 0) (YP 4.7) (ZP -1.0) (ZP -1.32) $tKick

  # Porthole rings, glass, backing and bolts on both faces.
  foreach ($face in @('front', 'back')) {
    $s = if ($face -eq 'front') { 1.0 } else { -1.0 }
    if ($face -eq 'front') {
      $flangeZ0 = ZP 1.75; $flangeZ1 = ZP 0.95
      $lipZ0 = ZP 1.91; $lipZ1 = ZP 1.75
      $backZ0 = ZP 1.10; $backZ1 = ZP 0.94
      $glassZ0 = ZP 1.21; $glassZ1 = ZP 1.17
      $boltZ0 = ZP 1.91; $boltZ1 = ZP 1.75
      $hingeZ0 = ZP 1.24; $hingeZ1 = ZP 1.0
    } else {
      $flangeZ0 = ZP -0.95; $flangeZ1 = ZP -1.75
      $lipZ0 = ZP -1.75; $lipZ1 = ZP -1.91
      $backZ0 = ZP -0.94; $backZ1 = ZP -1.10
      $glassZ0 = ZP -1.17; $glassZ1 = ZP -1.21
      $boltZ0 = ZP -1.75; $boltZ1 = ZP -1.91
      $hingeZ0 = ZP -1.0; $hingeZ1 = ZP -1.24
    }
    Add-RingBand $group $cx $cy ($RING_INNER_R * $sr) ($RING_OUTER_R * $sr) $flangeZ0 $flangeZ1 $RING_SEGMENTS $tRing
    Add-RingBand $group $cx $cy ($RING_LIP_INNER_R * $sr) ($RING_LIP_OUTER_R * $sr) $lipZ0 $lipZ1 $RING_SEGMENTS $tLip
    Add-ZCylinder $group $cx $cy (($GLASS_R - 0.04) * $sr) $backZ0 $backZ1 $GLASS_SEGMENTS $tBacking
    Add-ZCylinder $group $cx $cy ($GLASS_R * $sr) $glassZ0 $glassZ1 $GLASS_SEGMENTS $tGlass
    for ($i = 0; $i -lt $BOLT_COUNT; $i++) {
      $angle = ($i + 0.5) * 2.0 * [Math]::PI / $BOLT_COUNT
      $bx = $cx + [Math]::Cos($angle) * $BOLT_RING_R * $sr
      $by = $cy + [Math]::Sin($angle) * $BOLT_RING_R * $sr
      Add-ZCylinder $group $bx $by ($BOLT_R * $sr) $boltZ0 $boltZ1 $BOLT_SEGMENTS $tBolt
    }
    # Hinge plates on both faces.
    foreach ($yPx in $HINGE_Y) {
      $hx0 = [Math]::Min((XU 0.15), (XU (0.15 + $HINGE_PLATE_W)))
      $hx1 = [Math]::Max((XU 0.15), (XU (0.15 + $HINGE_PLATE_W)))
      $hy0 = YP ($yPx - $HINGE_PLATE_H / 2.0)
      $hy1 = YP ($yPx + $HINGE_PLATE_H / 2.0)
      Add-Box $group $hx0 $hx1 $hy0 $hy1 $hingeZ0 $hingeZ1 $tHinge
    }
  }

  # Two simplified hinge barrels on the outer hinge axis (lower and upper).
  foreach ($yPx in $HINGE_Y) {
    Add-YCylinder $group $pivotX (YP $yPx) 0.0 ($HINGE_BARREL_R * $sr) ($HINGE_BARREL_H * $sy) $HINGE_BARREL_SEGMENTS $tHinge
  }
}

function Write-Obj([string]$path, [string[]]$headerLines) {
  $sb = New-Object System.Text.StringBuilder
  foreach ($h in $headerLines) { [void]$sb.AppendLine($h) }
  foreach ($line in $objV) { [void]$sb.AppendLine('v ' + $line) }
  foreach ($line in $objVT) { [void]$sb.AppendLine('vt ' + $line) }
  foreach ($line in $objVN) { [void]$sb.AppendLine('vn ' + $line) }
  foreach ($group in $objGroups.Keys) {
    [void]$sb.AppendLine('o ' + $group)
    foreach ($face in $objGroups[$group]) { [void]$sb.AppendLine($face) }
  }
  [System.IO.File]::WriteAllText($path, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))
}

$variants = @(
  @{
    id = 'porthole_window_door'
    frameSource = 'office_door_1.obj'
    yMin = 0.02; yMax = 1.88; span = 0.79; halfT = 0.035
    leaves = @(@{ name = 'Door'; side = 'right'; pivot = 0.395 })
  },
  @{
    id = 'porthole_window_door_double'
    frameSource = 'office_door_1_double.obj'
    yMin = 0.02; yMax = 1.88; span = 0.90; halfT = 0.035
    leaves = @(
      @{ name = 'DoorRight'; side = 'right'; pivot = 0.90 },
      @{ name = 'DoorLeft'; side = 'left'; pivot = -0.90 }
    )
  },
  @{
    id = 'porthole_window_door_double_3x3'
    frameSource = 'office_door_1_double_3x3.obj'
    yMin = 0.03; yMax = 2.82; span = 1.35; halfT = 0.0525
    leaves = @(
      @{ name = 'DoorRight'; side = 'right'; pivot = 1.35 },
      @{ name = 'DoorLeft'; side = 'left'; pivot = -1.35 }
    )
  }
)

foreach ($variant in $variants) {
  $objV.Clear(); $objVT.Clear(); $objVN.Clear(); $objGroups.Clear()
  $frameFaces = Copy-FrameGroup (Join-Path $officeModelDir $variant.frameSource) 'Frame'
  foreach ($leaf in $variant.leaves) {
    Build-Leaf $leaf.name $leaf.side $leaf.pivot $variant.span $variant.yMin $variant.yMax $variant.halfT
  }
  $outPath = Join-Path $ModelDir ($variant.id + '.obj')
  $headers = @(
    '# ' + $variant.id,
    '# Generated by source-art/porthole-doors/build_porthole_doors.ps1.',
    '# Model space: origin = bottom centre of the core cell, front faces NORTH (-Z).',
    '# Frame group copied from ' + $variant.frameSource + '; leaves generated from the porthole template.'
  )
  Write-Obj $outPath $headers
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
  Write-Output ("{0,-36} -> {1} ({2} triangles, {3} bytes)" -f $variant.id, $outPath, $tris, (Get-Item $outPath).Length)
}
