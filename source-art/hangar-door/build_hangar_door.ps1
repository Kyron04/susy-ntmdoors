# SPDX-License-Identifier: GPL-3.0-only
param(
  [string]$RepoRoot = (Join-Path $PSScriptRoot '..\..'),
  [string]$ModelOut = '',
  [string]$TextureDir = ''
)

# Builds the runtime assets for the Hangar Door (ntmdoors:hangar_door) from the approved
# workshop template in ntmdoors-preview/model.js:
#   models/doors/hangar_door.obj
#   textures/models/doors/hangar_frame.png        16x16 (#6e6359 noise)
#   textures/models/doors/hangar_frame_trim.png   16x16 warm dark trim noise
#   textures/models/doors/hangar_leaf_sheet.png   64x64 ribbed light warm-grey sheet
#   textures/models/doors/hangar_leaf_frame.png   16x16 warm light-grey leaf frame noise
#   textures/models/doors/hangar_track.png        16x16 dark grey track/axle noise
#   textures/models/doors/hangar_roller.png       16x16 roller/hanger noise
#   textures/models/doors/hangar_bolt.png         16x16 dark axle/bolt noise
#
# Model space matches every other OBJ door: origin = bottom centre of the core cell, front faces
# NORTH (-Z), +X right, +Y up, +Z behind the door. 1 block = 1 unit.
#   Outer portal frame 27 x 14 x 1 (x -13.5..13.5, y 0..14, z -0.5..0.5), 1-block border around a
#   25 x 12 opening (x -12.5..12.5, y 1..13).
#   Six leaves (3 per side), each 25/6 wide x 11.70 tall, bottom y 1.05, top 12.75:
#     outer pair (stationary): z centre -0.20 (front layer, z -0.31..-0.09)
#     middle pair:             z centre +0.06 (z -0.05..+0.17)
#     centre pair:             z centre +0.32 (z +0.21..+0.43)
#   Opening: centre pair translates +/-2 leaf widths during open fraction 0..0.5; middle pair
#   translates +/-1 leaf width during 0.5..1. Outer pair stays still, so each side's three leaves
#   stack inside the frame behind the stationary outer leaf.
#
# Groups per leaf (all animated together by the DoorDecl):
#   Leaf_<Side>_Sheet    - two-quad ribbed core (front/back)
#   Leaf_<Side>_Frame    - perimeter stiles, top/bottom rails, one cross rail, split mullion
#   Leaf_<Side>_Hardware - two top hanger brackets and roller wheels under the fixed rails
#   Leaf_<Side>_Axles    - two roller axle pins
# Static groups: Frame, FrameTrim, Track.
# Tiled materials use world-space planar UVs at 1 unit = 1 texel (one 16x16 tile per block), so
# long frame beams and rails repeat their texture instead of stretching.

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$inv = [System.Globalization.CultureInfo]::InvariantCulture

if (-not $TextureDir) {
  $TextureDir = Join-Path $RepoRoot 'src\main\resources\assets\ntmdoors\textures\models\doors'
}
if (-not $ModelOut) {
  $ModelOut = Join-Path $RepoRoot 'src\main\resources\assets\ntmdoors\models\doors\hangar_door.obj'
}
$sourceTextureDir = Join-Path $PSScriptRoot 'textures'
New-Item -ItemType Directory -Force -Path $TextureDir | Out-Null
New-Item -ItemType Directory -Force -Path $sourceTextureDir | Out-Null
New-Item -ItemType Directory -Force -Path (Split-Path -Parent $ModelOut) | Out-Null

function Fmt([double]$value) {
  $r = [Math]::Round($value, 6, [MidpointRounding]::AwayFromZero)
  if ([Math]::Abs($r) -lt 1e-9) { $r = 0.0 }
  if ($r -eq 0.0) { return '0' }
  return $r.ToString('0.######', $inv)
}

# ---------------------------------------------------------------------------
# Textures (same colours / seeds / patterns as ntmdoors-preview/model.js)
# ---------------------------------------------------------------------------
function Save-NoiseTexture([string]$file, [int]$size, [int[]]$rgb, [int]$variation, [uint32]$seed) {
  $bmp = New-Object System.Drawing.Bitmap $size, $size, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  try {
    [uint32]$state = $seed
    for ($y = 0; $y -lt $size; $y++) {
      for ($x = 0; $x -lt $size; $x++) {
        $state = [uint32]((([uint64]$state * 1664525) + 1013904223) % 4294967296)
        $unit = [double]$state / 4294967296.0
        $delta = [int][Math]::Round(($unit * 2.0 - 1.0) * $variation, [MidpointRounding]::AwayFromZero)
        $r = [Math]::Max(0, [Math]::Min(255, $rgb[0] + $delta))
        $g = [Math]::Max(0, [Math]::Min(255, $rgb[1] + $delta))
        $b = [Math]::Max(0, [Math]::Min(255, $rgb[2] + $delta))
        $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, $r, $g, $b))
      }
    }
    $bmp.Save((Join-Path $TextureDir $file), [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Save((Join-Path $sourceTextureDir $file), [System.Drawing.Imaging.ImageFormat]::Png)
  } finally { $bmp.Dispose() }
  Write-Output ("texture {0,-24} {1}x{1}" -f $file, $size)
}

function Save-RibbedTexture([string]$file, [int]$size, [int[]]$rgb, [int]$variation, [uint32]$seed) {
  $bmp = New-Object System.Drawing.Bitmap $size, $size, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  try {
    $rib = @(4, 7, -3, -6)
    [uint32]$state = $seed
    for ($y = 0; $y -lt $size; $y++) {
      for ($x = 0; $x -lt $size; $x++) {
        $state = [uint32]((([uint64]$state * 1664525) + 1013904223) % 4294967296)
        $unit = [double]$state / 4294967296.0
        $noise = [int][Math]::Round(($unit * 2.0 - 1.0) * $variation, [MidpointRounding]::AwayFromZero)
        $delta = $rib[$x % 4] + $noise
        $r = [Math]::Max(0, [Math]::Min(255, $rgb[0] + $delta))
        $g = [Math]::Max(0, [Math]::Min(255, $rgb[1] + $delta))
        $b = [Math]::Max(0, [Math]::Min(255, $rgb[2] + $delta))
        $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, $r, $g, $b))
      }
    }
    $bmp.Save((Join-Path $TextureDir $file), [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Save((Join-Path $sourceTextureDir $file), [System.Drawing.Imaging.ImageFormat]::Png)
  } finally { $bmp.Dispose() }
  Write-Output ("texture {0,-24} {1}x{1}" -f $file, $size)
}

Save-NoiseTexture 'hangar_frame.png' 16 @(110, 99, 89) 2 0x7a11
Save-NoiseTexture 'hangar_frame_trim.png' 16 @(82, 75, 68) 2 0x7a12
Save-RibbedTexture 'hangar_leaf_sheet.png' 64 @(166, 163, 144) 2 0x7a13
Save-NoiseTexture 'hangar_leaf_frame.png' 16 @(154, 151, 133) 2 0x7a14
Save-NoiseTexture 'hangar_track.png' 16 @(58, 64, 68) 2 0x7a15
Save-NoiseTexture 'hangar_roller.png' 16 @(126, 132, 136) 2 0x7a16
Save-NoiseTexture 'hangar_bolt.png' 16 @(76, 83, 88) 1 0x7a19

# ---------------------------------------------------------------------------
# OBJ builder
# ---------------------------------------------------------------------------
$objV = New-Object System.Collections.Generic.List[string]
$objVT = New-Object System.Collections.Generic.List[string]
$objVN = New-Object System.Collections.Generic.List[string]
$objGroups = [ordered]@{}
$objGroupTris = @{}

function Ensure-Group([string]$group) {
  if (-not $objGroups.Contains($group)) {
    $objGroups[$group] = New-Object System.Collections.Generic.List[string]
    $objGroupTris[$group] = 0
  }
}

function Add-Vert([double]$x, [double]$y, [double]$z) {
  $objV.Add((Fmt $x) + ' ' + (Fmt $y) + ' ' + (Fmt $z))
  return $objV.Count
}

function Add-UV([double]$u, [double]$v) {
  $objVT.Add((Fmt $u) + ' ' + (Fmt $v))
  return $objVT.Count
}

function Add-Normal([double]$x, [double]$y, [double]$z) {
  $objVN.Add((Fmt $x) + ' ' + (Fmt $y) + ' ' + (Fmt $z))
  return $objVN.Count
}

function Project-UV([double]$x, [double]$y, [double]$z, [double]$nx, [double]$ny, [double]$nz) {
  $ax = [Math]::Abs($nx); $ay = [Math]::Abs($ny); $az = [Math]::Abs($nz)
  if ($az -ge $ax -and $az -ge $ay) { return @($x, $y) }
  if ($ax -ge $ay) { return @($z, $y) }
  return @($x, $z)
}

# Adds an n-gon (3 or 4 corners) with either tiled (world-space planar) UVs or explicit UVs.
# $pts / $nrms are arrays of @(x,y,z). If $uvs is $null, tiled projection per vertex normal.
function Add-Poly([string]$group, $pts, $nrms, $uvs) {
  Ensure-Group $group
  $tokens = @()
  for ($i = 0; $i -lt $pts.Count; $i++) {
    $p = $pts[$i]
    $n = $nrms[$i]
    $vi = Add-Vert $p[0] $p[1] $p[2]
    if ($null -eq $uvs) {
      $uv = Project-UV $p[0] $p[1] $p[2] $n[0] $n[1] $n[2]
    } else {
      $uv = $uvs[$i]
    }
    $ti = Add-UV $uv[0] $uv[1]
    $ni = Add-Normal $n[0] $n[1] $n[2]
    $tokens += ("{0}/{1}/{2}" -f $vi, $ti, $ni)
  }
  $objGroups[$group].Add('f ' + ($tokens -join ' '))
  $objGroupTris[$group] += ($pts.Count - 2)
}

function Add-QuadFlat([string]$group, [double[]]$p0, [double[]]$p1, [double[]]$p2, [double[]]$p3,
                      [double[]]$normal, $uvs = $null) {
  Add-Poly $group @($p0, $p1, $p2, $p3) @($normal, $normal, $normal, $normal) $uvs
}

function Add-Box([string]$group, [double]$x0, [double]$x1, [double]$y0, [double]$y1,
                 [double]$z0, [double]$z1) {
  if ($x0 -gt $x1) { $t = $x0; $x0 = $x1; $x1 = $t }
  if ($y0 -gt $y1) { $t = $y0; $y0 = $y1; $y1 = $t }
  if ($z0 -gt $z1) { $t = $z0; $z0 = $z1; $z1 = $t }
  Add-QuadFlat $group @($x1, $y0, $z0) @($x0, $y0, $z0) @($x0, $y1, $z0) @($x1, $y1, $z0) @(0, 0, -1)
  Add-QuadFlat $group @($x0, $y0, $z1) @($x1, $y0, $z1) @($x1, $y1, $z1) @($x0, $y1, $z1) @(0, 0, 1)
  Add-QuadFlat $group @($x0, $y0, $z0) @($x0, $y0, $z1) @($x0, $y1, $z1) @($x0, $y1, $z0) @(-1, 0, 0)
  Add-QuadFlat $group @($x1, $y0, $z1) @($x1, $y0, $z0) @($x1, $y1, $z0) @($x1, $y1, $z1) @(1, 0, 0)
  Add-QuadFlat $group @($x0, $y1, $z0) @($x0, $y1, $z1) @($x1, $y1, $z1) @($x1, $y1, $z0) @(0, 1, 0)
  Add-QuadFlat $group @($x0, $y0, $z1) @($x0, $y0, $z0) @($x1, $y0, $z0) @($x1, $y0, $z1) @(0, -1, 0)
}

# Cylinder with axis along X, centred at (cx, cy, cz).
function Add-CylinderX([string]$group, [double]$cx, [double]$cy, [double]$cz,
                       [double]$radius, [double]$length, [int]$segments) {
  $x0 = $cx - $length * 0.5
  $x1 = $cx + $length * 0.5
  for ($i = 0; $i -lt $segments; $i++) {
    $a0 = 2.0 * [Math]::PI * $i / $segments
    $a1 = 2.0 * [Math]::PI * ($i + 1) / $segments
    $c0 = [Math]::Cos($a0); $s0 = [Math]::Sin($a0)
    $c1 = [Math]::Cos($a1); $s1 = [Math]::Sin($a1)
    $n0 = @(0.0, $c0, $s0); $n1 = @(0.0, $c1, $s1)
    $q0 = @($x0, ($cy + $radius * $c0), ($cz + $radius * $s0))
    $q1 = @($x1, ($cy + $radius * $c0), ($cz + $radius * $s0))
    $q2 = @($x1, ($cy + $radius * $c1), ($cz + $radius * $s1))
    $q3 = @($x0, ($cy + $radius * $c1), ($cz + $radius * $s1))
    Add-Poly $group @($q0, $q1, $q2, $q3) @($n0, $n0, $n1, $n1) $null
    # Caps (fan from centre)
    $p0 = @($x0, ($cy + $radius * $c0), ($cz + $radius * $s0))
    $p1 = @($x0, ($cy + $radius * $c1), ($cz + $radius * $s1))
    Add-Poly $group @(@($x0, $cy, $cz), $p1, $p0) @(@(-1, 0, 0), @(-1, 0, 0), @(-1, 0, 0)) $null
    $r0 = @($x1, ($cy + $radius * $c0), ($cz + $radius * $s0))
    $r1 = @($x1, ($cy + $radius * $c1), ($cz + $radius * $s1))
    Add-Poly $group @(@($x1, $cy, $cz), $r0, $r1) @(@(1, 0, 0), @(1, 0, 0), @(1, 0, 0)) $null
  }
}

# ---------------------------------------------------------------------------
# Layout constants (identical to ntmdoors-preview/model.js, with z mirrored: front = -Z)
# ---------------------------------------------------------------------------
$FRAME_HALF_W = 13.5
$FRAME_TOP = 14.0
$FRAME_DEPTH_HALF = 0.5
$BORDER = 1.0
$INNER_HALF_W = 12.5
$OPENING_BOTTOM = 1.0
$OPENING_TOP = 13.0
$LEAF_W = 25.0 / 6.0
$LEAF_BOTTOM = 1.05
$LEAF_H = 11.70
$Z_OUTER = -0.20
$Z_MID = 0.06
$Z_CENTER = 0.32
$LEAF_HALF_T = 0.11
$CORE_HALF_T = 0.055
$TRACK_RAIL_Z_HALF = 0.085
$STILE = 0.26
$TOP_RAIL = 0.24
$BOTTOM_RAIL = 0.30
$RAIL_H = 0.22
$MULLION_HALF = 0.10
$INNER_LEFT = -$LEAF_W / 2.0 + $STILE
$INNER_RIGHT = $LEAF_W / 2.0 - $STILE
$BAYS = 2
$BAY_H = (($LEAF_H - $TOP_RAIL - $BOTTOM_RAIL) - ($BAYS - 1) * $RAIL_H) / $BAYS
$RAIL_BOTTOM = 12.855
$RAIL_TOP = 12.995
$HANGER_LOCAL_Y = $LEAF_H
$ROLLER_LOCAL_Y = $RAIL_BOTTOM - $LEAF_BOTTOM + 0.005
$TRIM_W = 0.28
$TRIM_PROUD = 0.045

# Static portal frame
Add-Box 'Frame' (-$FRAME_HALF_W) (-$INNER_HALF_W) 0 $FRAME_TOP (-$FRAME_DEPTH_HALF) $FRAME_DEPTH_HALF
Add-Box 'Frame' $INNER_HALF_W $FRAME_HALF_W 0 $FRAME_TOP (-$FRAME_DEPTH_HALF) $FRAME_DEPTH_HALF
Add-Box 'Frame' (-$INNER_HALF_W) $INNER_HALF_W $OPENING_TOP $FRAME_TOP (-$FRAME_DEPTH_HALF) $FRAME_DEPTH_HALF
Add-Box 'Frame' (-$INNER_HALF_W) $INNER_HALF_W 0 $OPENING_BOTTOM (-$FRAME_DEPTH_HALF) $FRAME_DEPTH_HALF

# Raised darker trim along top and both sides (front face, -Z); no bottom/ground trim.
$trimZ0 = -$FRAME_DEPTH_HALF - $TRIM_PROUD
$trimZ1 = -$FRAME_DEPTH_HALF
Add-Box 'FrameTrim' (-$INNER_HALF_W - $TRIM_W) ($INNER_HALF_W + $TRIM_W) ($OPENING_TOP - 0.24) $OPENING_TOP $trimZ0 $trimZ1
Add-Box 'FrameTrim' (-$INNER_HALF_W - $TRIM_W) (-$INNER_HALF_W) $OPENING_BOTTOM ($OPENING_TOP - 0.24) $trimZ0 $trimZ1
Add-Box 'FrameTrim' $INNER_HALF_W ($INNER_HALF_W + $TRIM_W) $OPENING_BOTTOM ($OPENING_TOP - 0.24) $trimZ0 $trimZ1

# Fixed overhead and floor tracks (one per depth layer) + end stops (trim texture).
$layerDefs = @(
  @{ name = 'Outer'; z = $Z_OUTER },
  @{ name = 'Mid'; z = $Z_MID },
  @{ name = 'Center'; z = $Z_CENTER }
)
foreach ($layer in $layerDefs) {
  $z = [double]$layer.z
  $name = $layer.name
  Add-Box 'Track' (-$INNER_HALF_W) $INNER_HALF_W $RAIL_BOTTOM $RAIL_TOP ($z - $TRACK_RAIL_Z_HALF) ($z + $TRACK_RAIL_Z_HALF)
  Add-Box 'Track' (-$INNER_HALF_W) $INNER_HALF_W $OPENING_BOTTOM ($OPENING_BOTTOM + 0.045) ($z - 0.075) ($z + 0.075)
  Add-Box 'FrameTrim' (-$INNER_HALF_W) (-$INNER_HALF_W + 0.16) ($RAIL_BOTTOM - 0.06) ($RAIL_TOP + 0.02) ($z - 0.11) ($z + 0.11)
  Add-Box 'FrameTrim' ($INNER_HALF_W - 0.16) $INNER_HALF_W ($RAIL_BOTTOM - 0.06) ($RAIL_TOP + 0.02) ($z - 0.11) ($z + 0.11)
}

# Six sliding leaves (3 per side, authored in closed pose at their home X on their depth layer).
$leafSpecs = @(
  @{ id = 'L_Outer'; homeX = -2.5 * $LEAF_W; z = $Z_OUTER },
  @{ id = 'L_Mid'; homeX = -1.5 * $LEAF_W; z = $Z_MID },
  @{ id = 'L_Center'; homeX = -0.5 * $LEAF_W; z = $Z_CENTER },
  @{ id = 'R_Center'; homeX = 0.5 * $LEAF_W; z = $Z_CENTER },
  @{ id = 'R_Mid'; homeX = 1.5 * $LEAF_W; z = $Z_MID },
  @{ id = 'R_Outer'; homeX = 2.5 * $LEAF_W; z = $Z_OUTER }
)

foreach ($leaf in $leafSpecs) {
  $id = $leaf.id
  $homeX = [double]$leaf.homeX
  $zc = [double]$leaf.z
  $gSheet = "Leaf_${id}_Sheet"
  $gFrame = "Leaf_${id}_Frame"
  $gHardware = "Leaf_${id}_Hardware"
  $gAxles = "Leaf_${id}_Axles"

  # Sheet core: front (-Z) and back (+Z) two-quad faces with 0..1 UVs.
  $xL = $homeX - $LEAF_W / 2.0
  $xR = $homeX + $LEAF_W / 2.0
  $yB = $LEAF_BOTTOM
  $yT = $LEAF_BOTTOM + $LEAF_H
  $zF = $zc - $CORE_HALF_T
  $zB = $zc + $CORE_HALF_T
  Add-QuadFlat $gSheet @($xR, $yB, $zF) @($xL, $yB, $zF) @($xL, $yT, $zF) @($xR, $yT, $zF) @(0, 0, -1) @(
    @(0, 0), @(1, 0), @(1, 1), @(0, 1))
  Add-QuadFlat $gSheet @($xL, $yB, $zB) @($xR, $yB, $zB) @($xR, $yT, $zB) @($xL, $yT, $zB) @(0, 0, 1) @(
    @(0, 0), @(1, 0), @(1, 1), @(0, 1))

  function LBox([string]$group, [double]$lx0, [double]$lx1, [double]$ly0, [double]$ly1,
                [double]$lz0, [double]$lz1) {
    Add-Box $group ($homeX + $lx0) ($homeX + $lx1) ($LEAF_BOTTOM + $ly0) ($LEAF_BOTTOM + $ly1) ($zc + $lz0) ($zc + $lz1)
  }

  # Leaf grid frame: perimeter stiles/rails, one cross rail, split central mullion.
  LBox $gFrame (-$LEAF_W / 2.0) $INNER_LEFT 0 $LEAF_H (-$LEAF_HALF_T) $LEAF_HALF_T
  LBox $gFrame $INNER_RIGHT ($LEAF_W / 2.0) 0 $LEAF_H (-$LEAF_HALF_T) $LEAF_HALF_T
  LBox $gFrame $INNER_LEFT $INNER_RIGHT 0 $BOTTOM_RAIL (-$LEAF_HALF_T) $LEAF_HALF_T
  LBox $gFrame $INNER_LEFT $INNER_RIGHT ($LEAF_H - $TOP_RAIL) $LEAF_H (-$LEAF_HALF_T) $LEAF_HALF_T
  for ($i = 0; $i -lt $BAYS; $i++) {
    $y0 = $BOTTOM_RAIL + $i * ($BAY_H + $RAIL_H)
    $y1 = $y0 + $BAY_H
    LBox $gFrame (-$MULLION_HALF) $MULLION_HALF $y0 $y1 (-$LEAF_HALF_T) $LEAF_HALF_T
    if ($i -lt $BAYS - 1) {
      LBox $gFrame $INNER_LEFT $INNER_RIGHT $y1 ($y1 + $RAIL_H) (-$LEAF_HALF_T) $LEAF_HALF_T
    }
  }

  # Top hangers and rollers.
  $rollerY = $LEAF_BOTTOM + $ROLLER_LOCAL_Y
  foreach ($hxLocal in @((-$LEAF_W / 2.0 + 0.64), ($LEAF_W / 2.0 - 0.64))) {
    $hx = $homeX + $hxLocal
    LBox $gHardware ($hxLocal - 0.11) ($hxLocal + 0.11) ($HANGER_LOCAL_Y - 0.04) ($HANGER_LOCAL_Y + 0.085) (-0.06) 0.06
    Add-CylinderX $gHardware $hx $rollerY $zc 0.075 0.16 8
    Add-CylinderX $gAxles $hx $rollerY $zc 0.035 0.20 4
  }
}

# ---------------------------------------------------------------------------
# Write OBJ
# ---------------------------------------------------------------------------
$sb = New-Object System.Text.StringBuilder
[void]$sb.AppendLine('# ntmdoors:hangar_door')
[void]$sb.AppendLine('# Generated by source-art/hangar-door/build_hangar_door.ps1.')
[void]$sb.AppendLine('# Model space: origin = bottom centre of the core cell, front faces NORTH (-Z).')
[void]$sb.AppendLine('# Outer frame 27x14x1; 25x12 opening; 6 leaves (3 per side) on three depth tracks.')
foreach ($line in $objV) { [void]$sb.AppendLine('v ' + $line) }
foreach ($line in $objVT) { [void]$sb.AppendLine('vt ' + $line) }
foreach ($line in $objVN) { [void]$sb.AppendLine('vn ' + $line) }
foreach ($group in $objGroups.Keys) {
  [void]$sb.AppendLine('o ' + $group)
  foreach ($face in $objGroups[$group]) { [void]$sb.AppendLine($face) }
}
[System.IO.File]::WriteAllText($ModelOut, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))

$totalTris = 0
foreach ($group in $objGroups.Keys) {
  Write-Output ("group {0,-28} tris={1}" -f $group, $objGroupTris[$group])
  $totalTris += $objGroupTris[$group]
}
Write-Output ("hangar_door.obj -> {0} ({1} triangles, {2} bytes, {3} groups)" -f $ModelOut, $totalTris, (Get-Item $ModelOut).Length, $objGroups.Count)
