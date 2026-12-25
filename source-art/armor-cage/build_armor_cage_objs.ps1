# SPDX-License-Identifier: GPL-3.0-only
param(
  [string]$ObjPath = (Join-Path $PSScriptRoot 'armor_cage.obj'),
  [string]$HierarchyPath = (Join-Path $PSScriptRoot 'hierarchy.json'),
  [string]$OutCageObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\armor_cage.obj'),
  [string]$OutRampObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\armor_cage_ramp.obj'),
  [string]$OutTextureDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\models\doors\armor_cage'),
  [int]$TextureSize = 16,
  [switch]$NoOptimize
)

# Builds the runtime mod assets for the armor cage and its ramp from the raw
# workshop export in this folder:
#
#   armor_cage.obj + hierarchy.json
#     -> models/doors/armor_cage.obj       (cage only, 3x3x6 cell footprint)
#     -> models/doors/armor_cage_ramp.obj  (ramp only, 1x2x2 cell footprint)
#     -> textures/models/doors/armor_cage/*.png (13 16x16 material tiles)
#
# Coordinates:
# - The raw export has the cage axis at (0, 0, 0), floor at y = 0 and the
#   front (ramp side) toward +Z, at world scale (MODEL_SCALE 1.25 applied).
# - Both runtime models are NORTH-authored for the mod's Facings.yaw() rotation:
#   the preview's +Z front becomes -Z (180 degree turn around Y). One OBJ unit
#   is one block.
# - Cage: the core cell is the bottom-centre cell, so the model origin is the
#   centre of the core cell at floor height. The cage is lifted by 0.004 so the
#   thin orange port marking under the base sits flush with y = 0.
# - Ramp: the core cell is the bottom-back cell (nearest the cage). The ramp's
#   foot is compressed to end exactly at the front edge of the second cell
#   (preview z = 3.5), while its top docking lip stays at its original preview
#   z = 1.17 (0.33 overhang into the neighbouring cell) so it still meets the
#   cage platform rim when the ramp is placed directly in front of the cage.
# - Faces are grouped by material (group name = material name) so the mod's
#   ObjModel draws one display list per material texture. UVs are regenerated
#   per vertex with world-space planar projection along the dominant normal
#   axis, 1 texture repeat per block for the noise tiles and 4 repeats per
#   block for the hazard stripes (matching the Blockbench conversion).
# - Textures use the same seeded 16x16 noise tiles as the Blockbench project.

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$inv = [System.Globalization.CultureInfo]::InvariantCulture

function Round-Num([double]$value, [int]$digits = 4) {
  $r = [Math]::Round($value, $digits, [MidpointRounding]::AwayFromZero)
  if ([Math]::Abs($r) -lt 1e-9) { $r = 0.0 }
  return $r
}

function Fmt([double]$value, [int]$digits = 4) {
  $r = Round-Num $value $digits
  $text = $r.ToString('0.####', $inv)
  if ($text -eq '-0') { $text = '0' }
  return $text
}

# ---------------------------------------------------------------------------
# 16x16 material textures (same palette and seeds as obj_to_bbmodel.ps1)
# ---------------------------------------------------------------------------
$materialDefs = [ordered]@{
  CageSteel      = @{ file = 'armor_cage_steel.png';       base = @(0x56, 0x65, 0x6d); variance = 3; seed = 0xAC01 }
  CageSteelDark  = @{ file = 'armor_cage_steel_dark.png';  base = @(0x20, 0x27, 0x2c); variance = 3; seed = 0xAC02 }
  CagePlate      = @{ file = 'armor_cage_plate.png';       base = @(0x7b, 0x8a, 0x93); variance = 4; seed = 0xAC03 }
  CageGreen      = @{ file = 'armor_cage_green.png';       base = @(0x2c, 0x4a, 0x3b); variance = 3; seed = 0xAC04 }
  CageLiner      = @{ file = 'armor_cage_liner.png';       base = @(0x1c, 0x32, 0x28); variance = 2; seed = 0xAC05 }
  CageGlass      = @{ file = 'armor_cage_glass.png';       base = @(0xa9, 0xdc, 0xcb); variance = 3; seed = 0xAC06; alpha = 128 }
  CageLamp       = @{ file = 'armor_cage_lamp.png';        base = @(0xff, 0xf3, 0xd2); variance = 2; seed = 0xAC07 }
  CageLampAmber  = @{ file = 'armor_cage_lamp_amber.png';  base = @(0xff, 0xb6, 0x48); variance = 3; seed = 0xAC08 }
  CagePortOrange = @{ file = 'armor_cage_port_orange.png'; base = @(0xff, 0x7a, 0x1a); variance = 3; seed = 0xAC0D }
  Hazard         = @{ file = 'armor_cage_hazard.png';      pattern = 'hazard'; yellow = @(224, 188, 44); dark = @(20, 20, 20); variance = 3; seed = 0xAC09 }
  CageStandBlack = @{ file = 'armor_cage_stand_black.png'; base = @(0x0d, 0x10, 0x14); variance = 2; seed = 0xAC0A }
  CageDarkWood   = @{ file = 'armor_cage_dark_wood.png';   base = @(0x2a, 0x20, 0x18); variance = 3; seed = 0xAC0B }
  CageBlack      = @{ file = 'armor_cage_black.png';       base = @(0x09, 0x0b, 0x0d); variance = 2; seed = 0xAC0C }
}
# The three front glass panel meshes use the CageGlassPanel material in the preview
# and share the one glass tile at runtime.
$materialAlias = @{ CageGlassPanel = 'CageGlass' }

New-Item -ItemType Directory -Force -Path $OutTextureDir | Out-Null
foreach ($mat in $materialDefs.Keys) {
  $def = $materialDefs[$mat]
  $texPath = Join-Path $OutTextureDir $def.file
  $bmp = New-Object System.Drawing.Bitmap($TextureSize, $TextureSize, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  [uint32]$state = [uint32]$def.seed
  for ($y = 0; $y -lt $TextureSize; $y++) {
    for ($x = 0; $x -lt $TextureSize; $x++) {
      $state = [uint32]((([uint64]$state * 1664525) + 1013904223) % 4294967296)
      $unit = [double]$state / 4294967296.0
      $delta = [int][Math]::Round(($unit * 2.0 - 1.0) * $def.variance, [MidpointRounding]::AwayFromZero)
      $rgb = $def.base
      if ($def.pattern -eq 'hazard') {
        if (((($x + $y) % 8) -lt 4)) { $rgb = $def.yellow } else { $rgb = $def.dark }
      }
      $channels = @(0, 0, 0)
      for ($c = 0; $c -lt 3; $c++) {
        $channels[$c] = [Math]::Max(0, [Math]::Min(255, [int]$rgb[$c] + $delta))
      }
      $alpha = 255
      if ($def.ContainsKey('alpha')) { $alpha = [int]$def.alpha }
      $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($alpha, $channels[0], $channels[1], $channels[2]))
    }
  }
  $bmp.Save($texPath, [System.Drawing.Imaging.ImageFormat]::Png)
  $bmp.Dispose()
}
Write-Output "textures: $($materialDefs.Count) generated in $OutTextureDir"

# ---------------------------------------------------------------------------
# Hierarchy: collect the object names under ArmorCage_Ramp
# ---------------------------------------------------------------------------
if (-not (Test-Path $HierarchyPath)) { throw "Missing hierarchy file: $HierarchyPath" }
$hierarchy = [System.IO.File]::ReadAllText($HierarchyPath) | ConvertFrom-Json
$hierarchyNames = New-Object 'System.Collections.Generic.HashSet[string]'
$rampNames = New-Object 'System.Collections.Generic.HashSet[string]'
function Read-Hierarchy($node, [bool]$inRamp) {
  if ($node.type -eq 'mesh') {
    if (-not $hierarchyNames.Add($node.name)) { throw "Duplicate hierarchy mesh: $($node.name)" }
    if ($inRamp) { [void]$rampNames.Add($node.name) }
    return
  }
  $childInRamp = $inRamp -or ($node.name -eq 'ArmorCage_Ramp')
  foreach ($child in $node.children) { Read-Hierarchy $child $childInRamp }
}
Read-Hierarchy $hierarchy $false
if ($rampNames.Count -eq 0) { throw 'No meshes found under ArmorCage_Ramp in hierarchy.json' }

# ---------------------------------------------------------------------------
# Parse the raw workshop OBJ
# ---------------------------------------------------------------------------
if (-not (Test-Path $ObjPath)) { throw "Missing OBJ export: $ObjPath" }
$rawLines = [System.IO.File]::ReadAllLines($ObjPath)
$verts = New-Object System.Collections.Generic.List[double[]]
$vnormals = New-Object System.Collections.Generic.List[double[]]
$objectList = New-Object System.Collections.Generic.List[object]
$current = $null

foreach ($rawLine in $rawLines) {
  $line = $rawLine.Trim()
  if ($line.Length -eq 0 -or $line.StartsWith('#')) { continue }
  if ($line -match '^v\s+') {
    $p = $line -split '\s+'
    $verts.Add([double[]]@(
      [double]::Parse($p[1], $inv),
      [double]::Parse($p[2], $inv),
      [double]::Parse($p[3], $inv)
    ))
  }
  elseif ($line -match '^vn\s+') {
    $p = $line -split '\s+'
    $vnormals.Add([double[]]@(
      [double]::Parse($p[1], $inv),
      [double]::Parse($p[2], $inv),
      [double]::Parse($p[3], $inv)
    ))
  }
  elseif ($line -match '^vt\s+') {
    # UVs are regenerated for the runtime material groups.
  }
  elseif ($line -match '^o\s+(.+)$') {
    $current = [pscustomobject]@{
      name = $matches[1].Trim()
      material = $null
      faces = (New-Object System.Collections.Generic.List[object])
    }
    $objectList.Add($current)
  }
  elseif ($line -match '^usemtl\s+(.+)$') {
    if ($null -ne $current) { $current.material = $matches[1].Trim() }
  }
  elseif ($line -match '^f\s+') {
    if ($null -eq $current) { continue }
    $tokens = @($line -split '\s+' | Select-Object -Skip 1)
    if ($tokens.Count -ne 3) {
      throw "$($current.name): expected triangulated OBJ faces, got $($tokens.Count)-gon"
    }
    $vi = New-Object int[] 3
    $ni = New-Object int[] 3
    for ($k = 0; $k -lt 3; $k++) {
      if ($tokens[$k] -match '^(\d+)/(\d+)/(\d+)$') {
        $vi[$k] = [int]$matches[1] - 1
        $ni[$k] = [int]$matches[3] - 1
      }
      elseif ($tokens[$k] -match '^(\d+)/(\d+)$') {
        $vi[$k] = [int]$matches[1] - 1
        $ni[$k] = -1
      }
      elseif ($tokens[$k] -match '^(\d+)//(\d+)$') {
        $vi[$k] = [int]$matches[1] - 1
        $ni[$k] = [int]$matches[2] - 1
      }
      else {
        throw "$($current.name): unsupported face token '$($tokens[$k])'"
      }
    }
    $current.faces.Add([pscustomobject]@{ v = $vi; n = $ni })
  }
}

$objNames = New-Object 'System.Collections.Generic.HashSet[string]'
foreach ($g in $objectList) {
  if (-not $objNames.Add($g.name)) { throw "Duplicate OBJ object name: $($g.name)" }
  if (-not $g.material) { throw "OBJ object $($g.name) has no material" }
  if (-not $hierarchyNames.Contains($g.name)) { throw "OBJ object $($g.name) is missing from hierarchy.json" }
  if (-not $materialDefs.Contains($g.material) -and -not $materialAlias.ContainsKey($g.material)) {
    throw "No texture mapping for material $($g.material) on $($g.name)"
  }
}
foreach ($name in $hierarchyNames) {
  if (-not $objNames.Contains($name)) { throw "Hierarchy mesh $name is missing from the OBJ export" }
}

$cageObjects = New-Object System.Collections.Generic.List[object]
$rampObjects = New-Object System.Collections.Generic.List[object]
foreach ($g in $objectList) {
  if ($rampNames.Contains($g.name)) { $rampObjects.Add($g) } else { $cageObjects.Add($g) }
}
if ($rampObjects.Count -ne $rampNames.Count) { throw 'Ramp object count mismatch' }
Write-Output "source: $($cageObjects.Count) cage objects, $($rampObjects.Count) ramp objects"

# Ramp alignment in preview coordinates: keep the top docking lip where it is
# and compress the run just enough that the foot ends at preview z = 3.5 (the
# front edge of the ramp's second cell).
$rampMinZ = [double]::PositiveInfinity
$rampMaxZ = [double]::NegativeInfinity
foreach ($g in $rampObjects) {
  foreach ($tri in $g.faces) {
    foreach ($vi in $tri.v) {
      $z = $verts[$vi][2]
      if ($z -lt $rampMinZ) { $rampMinZ = $z }
      if ($z -gt $rampMaxZ) { $rampMaxZ = $z }
    }
  }
}
$rampScale = (3.5 - $rampMinZ) / ($rampMaxZ - $rampMinZ)
Write-Output ("ramp alignment: minZ={0:F4} maxZ={1:F4} zScale={2:F6} -> local z {3:F4}..{4:F4}" -f $rampMinZ, $rampMaxZ, $rampScale, (2.0 - 3.5), (2.0 - $rampMinZ))

$cageLiftY = 0.004
$hazardMaterials = @{ Hazard = $true }
# The three front glass panels animate together in the mod, so each stays in its own group
# (named after its preview object) while still using the CageGlassPanel material. The wide
# centre panel covers the old centre stay, which is removed from the model.
$panelGroupNames = @{
  Chamber_GlassPanel_LeftOuter = $true
  Chamber_GlassPanel_Center = $true
  Chamber_GlassPanel_RightOuter = $true
}

function Get-UVScale([string]$material) {
  if ($hazardMaterials.ContainsKey($material)) { return 4.0 }
  return 1.0
}

function Write-RuntimeObj($objects, [bool]$isRamp, [string]$outPath, [string]$header) {
  $sb = New-Object System.Text.StringBuilder
  [void]$sb.AppendLine('# ' + $header)
  [void]$sb.AppendLine('# Generated by source-art/armor-cage/build_armor_cage_objs.ps1 from the workshop export.')
  [void]$sb.AppendLine('# 1 unit = 1 block; NORTH-authored (front = -Z); core cell centre at (0, 0, 0).')

  $remap = @{}
  $nextIndex = 1
  $lastGroup = $null
  $triCount = 0
  $matTriangles = @{}
  $matObjects = @{}
  $minX = [double]::PositiveInfinity; $minY = [double]::PositiveInfinity; $minZ = [double]::PositiveInfinity
  $maxX = [double]::NegativeInfinity; $maxY = [double]::NegativeInfinity; $maxZ = [double]::NegativeInfinity

  foreach ($g in $objects) {
    $material = $g.material
    $groupName = $material
    if (-not $isRamp -and $panelGroupNames.ContainsKey($g.name)) { $groupName = $g.name }
    if ($groupName -ne $lastGroup) {
      [void]$sb.AppendLine('g ' + $groupName)
      $lastGroup = $groupName
    }
    if (-not $matTriangles.ContainsKey($material)) { $matTriangles[$material] = 0; $matObjects[$material] = 0 }
    $matObjects[$material]++
    $uvScale = Get-UVScale $material

    foreach ($tri in $g.faces) {
      $px = New-Object double[] 3; $py = New-Object double[] 3; $pz = New-Object double[] 3
      for ($k = 0; $k -lt 3; $k++) {
        $v = $verts[$tri.v[$k]]
        if ($isRamp) {
          $zAligned = $rampMinZ + ($v[2] - $rampMinZ) * $rampScale
          $px[$k] = -$v[0]
          $py[$k] = $v[1]
          $pz[$k] = 2.0 - $zAligned
        } else {
          $px[$k] = -$v[0]
          $py[$k] = $v[1] + $cageLiftY
          $pz[$k] = -$v[2]
        }
      }
      # Fallback face normal for any vertex without an OBJ normal.
      $ax = $px[1] - $px[0]; $ay = $py[1] - $py[0]; $az = $pz[1] - $pz[0]
      $bx = $px[2] - $px[0]; $by = $py[2] - $py[0]; $bz = $pz[2] - $pz[0]
      $fx = $ay * $bz - $az * $by
      $fy = $az * $bx - $ax * $bz
      $fz = $ax * $by - $ay * $bx
      $flen = [Math]::Sqrt($fx * $fx + $fy * $fy + $fz * $fz)
      if ($flen -gt 1e-12) { $fx /= $flen; $fy /= $flen; $fz /= $flen }
      else { $fx = 0.0; $fy = 1.0; $fz = 0.0 }

      $faceTokens = New-Object string[] 3
      for ($k = 0; $k -lt 3; $k++) {
        $vi = $tri.v[$k]
        $ni = $tri.n[$k]
        $key = "$vi|$ni|$material"
        if (-not $remap.ContainsKey($key)) {
          $nx = $fx; $ny = $fy; $nz = $fz
          if ($ni -ge 0 -and $ni -lt $vnormals.Count) {
            $n = $vnormals[$ni]
            if ($isRamp) {
              $nx = -$n[0]
              $ny = $n[1]
              $nz = -$n[2] / $rampScale
            } else {
              $nx = -$n[0]
              $ny = $n[1]
              $nz = -$n[2]
            }
            $nlen = [Math]::Sqrt($nx * $nx + $ny * $ny + $nz * $nz)
            if ($nlen -gt 1e-9) { $nx /= $nlen; $ny /= $nlen; $nz /= $nlen }
            else { $nx = $fx; $ny = $fy; $nz = $fz }
          }
          $anx = [Math]::Abs($nx); $any = [Math]::Abs($ny); $anz = [Math]::Abs($nz)
          if ($anz -ge $anx -and $anz -ge $any) { $u = $px[$k]; $vv = $py[$k] }
          elseif ($anx -ge $any) { $u = $pz[$k]; $vv = $py[$k] }
          else { $u = $px[$k]; $vv = $pz[$k] }
          $u = $u * $uvScale
          $vv = $vv * $uvScale

          [void]$sb.AppendLine('v ' + (Fmt $px[$k]) + ' ' + (Fmt $py[$k]) + ' ' + (Fmt $pz[$k]))
          [void]$sb.AppendLine('vt ' + (Fmt $u) + ' ' + (Fmt $vv))
          [void]$sb.AppendLine('vn ' + (Fmt $nx) + ' ' + (Fmt $ny) + ' ' + (Fmt $nz))
          $remap[$key] = $nextIndex
          $nextIndex++

          if ($px[$k] -lt $minX) { $minX = $px[$k] }
          if ($px[$k] -gt $maxX) { $maxX = $px[$k] }
          if ($py[$k] -lt $minY) { $minY = $py[$k] }
          if ($py[$k] -gt $maxY) { $maxY = $py[$k] }
          if ($pz[$k] -lt $minZ) { $minZ = $pz[$k] }
          if ($pz[$k] -gt $maxZ) { $maxZ = $pz[$k] }
        }
        $idx = $remap[$key]
        $faceTokens[$k] = "$idx/$idx/$idx"
      }
      [void]$sb.AppendLine('f ' + $faceTokens[0] + ' ' + $faceTokens[1] + ' ' + $faceTokens[2])
      $triCount++
      $matTriangles[$material]++
    }
  }

  $outDir = Split-Path -Parent $outPath
  New-Item -ItemType Directory -Force -Path $outDir | Out-Null
  [System.IO.File]::WriteAllText($outPath, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))
  Write-Output ("{0}: {1} vertices, {2} triangles, bounds x {3:F4}..{4:F4} y {5:F4}..{6:F4} z {7:F4}..{8:F4}" -f `
      (Split-Path -Leaf $outPath), ($nextIndex - 1), $triCount, $minX, $maxX, $minY, $maxY, $minZ, $maxZ)
  foreach ($mat in ($matObjects.Keys | Sort-Object)) {
    Write-Output ("  {0,-16} objects={1,3} triangles={2,5}" -f $mat, $matObjects[$mat], $matTriangles[$mat])
  }
}

Write-RuntimeObj $cageObjects $false $OutCageObj 'NTM Doors armor cage (Black Mesa Approved Armor Cage), cage only'
Write-RuntimeObj $rampObjects $true $OutRampObj 'NTM Doors armor cage ramp (Armor Cage Ramp)'

if (-not $NoOptimize) {
  & (Join-Path $PSScriptRoot 'optimize_armor_cage_objs.ps1') -CageObj $OutCageObj -RampObj $OutRampObj -Only 'cage,ramp'
  if ($LASTEXITCODE -ne 0) { throw 'Armor cage optimizer failed for the cage or ramp' }
}
