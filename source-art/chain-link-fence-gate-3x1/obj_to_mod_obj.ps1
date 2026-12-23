param(
  [string]$ObjPath = (Join-Path $PSScriptRoot 'chain_link_gate_3x1.obj'),
  [string]$TexturePath = (Join-Path $PSScriptRoot 'chain_link_steel.png'),
  [string]$OutObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\chain_link_fence_gate_3x1.obj'),
  [string]$OutTexture = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\models\doors\chain_link_fence_gate.png')
)

# Converts the workshop OBJ export of the 3 by 1 chain-link gate panel
# (3 blocks tall x 1 block wide x 1 block deep) into the runtime door OBJ.
# It reuses the shared 16x16 dark silver texture of the 1x2 Chain Link Fence Gate.
#
# Coordinate conversion (workshop blocks -> door-local blocks):
#   X = -x
#   Y =  y
#   Z = -z
# The 180-degree Y rotation turns the preview's +Z front into the mod's NORTH
# (-Z) front, so the left preview hinge (-7.25 px, 0, 0) becomes the door-local
# right-side pivot (+0.453125, 0, 0). The raw OBJ is centred on the cell with
# no model offset, matching the other gates and fence panels.
#
# All 192 workshop objects (round frame tubes, 2 round middle bars, 2 flat
# tension bars, 3 hinge barrels, 42 wire strands and 139 knuckle loops) are
# merged into one runtime OBJ group, "Leaf", which the DoorDecl rotates +90
# degrees around (0.453125, 0, 0) on the panel plane.
#
# UVs are recomputed as 16 px/block world-space planar projection from the
# preview positions, then V is flipped for ObjModel's 1 - v convention.

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$inv = [System.Globalization.CultureInfo]::InvariantCulture

function Format-Num([double]$value, [string]$format) {
  if ([Math]::Abs($value) -lt 1e-9) { $value = 0.0 }
  return $value.ToString($format, $inv)
}

function Assert-Close([double]$actual, [double]$expected, [string]$label) {
  if ([Math]::Abs($actual - $expected) -gt 1e-5) {
    throw "Unexpected $label = $actual (expected $expected)"
  }
}

if (-not (Test-Path -LiteralPath $ObjPath)) { throw "Missing workshop OBJ: $ObjPath" }
if (-not (Test-Path -LiteralPath $TexturePath)) { throw "Missing texture: $TexturePath" }

# Validate and copy the 16x16 texture under the shared gate's runtime name.
$bmp = New-Object System.Drawing.Bitmap($TexturePath)
try {
  if ($bmp.Width -ne 16 -or $bmp.Height -ne 16) {
    throw "Texture must be 16x16, got $($bmp.Width)x$($bmp.Height)"
  }
}
finally {
  $bmp.Dispose()
}
$outTexDir = Split-Path -Path $OutTexture -Parent
if ($outTexDir -and -not (Test-Path $outTexDir)) { New-Item -ItemType Directory -Force -Path $outTexDir | Out-Null }
Copy-Item -LiteralPath $TexturePath -Destination $OutTexture -Force

# Parse the workshop OBJ.
$verts = New-Object System.Collections.Generic.List[object]
$objectList = New-Object System.Collections.Generic.List[object]
$current = $null
foreach ($rawLine in [System.IO.File]::ReadAllLines($ObjPath)) {
  $line = $rawLine.Trim()
  if ($line.Length -eq 0 -or $line.StartsWith('#')) { continue }
  if ($line -match '^v\s+') {
    $p = $line -split '\s+'
    $verts.Add([double[]]@(
      [double]::Parse($p[1], $inv), [double]::Parse($p[2], $inv), [double]::Parse($p[3], $inv)
    ))
  }
  elseif ($line -match '^vt\s+' -or $line -match '^vn\s+') { continue }
  elseif ($line -match '^o\s+(.+)$') {
    $current = [pscustomobject]@{
      name = $matches[1].Trim()
      material = $null
      faces = (New-Object System.Collections.Generic.List[object])
    }
    $objectList.Add($current)
  }
  elseif ($line -match '^usemtl\s+(.+)$') {
    if ($null -eq $current) { throw 'usemtl before first object' }
    $current.material = $matches[1].Trim()
  }
  elseif ($line -match '^f\s+') {
    if ($null -eq $current) { throw 'face before first object' }
    $tokens = @($line -split '\s+' | Select-Object -Skip 1)
    $indices = New-Object System.Collections.Generic.List[int]
    foreach ($token in $tokens) {
      if ($token -match '^(\d+)(?:/\d+)?(?:/\d+)?$') { $indices.Add([int]$matches[1] - 1) }
      else { throw "Unexpected face token '$token' in $($current.name)" }
    }
    for ($k = 1; $k -lt $indices.Count - 1; $k++) {
      $current.faces.Add([int[]]@($indices[0], $indices[$k], $indices[$k + 1]))
    }
  }
}

$expectedNames = New-Object System.Collections.Generic.List[string]
foreach ($n in @('Frame_Left', 'Frame_Right', 'Frame_Top', 'Frame_Bottom',
    'Middle_Bar_Lower', 'Middle_Bar_Upper', 'Tension_Bar_Left', 'Tension_Bar_Right',
    'Hinge_Upper_Barrel', 'Hinge_Middle_Barrel', 'Hinge_Lower_Barrel')) {
  $expectedNames.Add($n)
}
for ($i = 1; $i -le 21; $i++) {
  $expectedNames.Add(('Wire_Rise_{0:d2}' -f $i))
  $expectedNames.Add(('Wire_Fall_{0:d2}' -f $i))
}
for ($i = 1; $i -le 139; $i++) { $expectedNames.Add(('Knuckle_{0:d2}' -f $i)) }

if ($objectList.Count -ne 192 -or $expectedNames.Count -ne 192) {
  throw "Expected 192 objects, got $($objectList.Count) / $($expectedNames.Count)"
}
$seen = New-Object 'System.Collections.Generic.HashSet[string]'
$triTotal = 0
foreach ($g in $objectList) {
  if (-not $seen.Add($g.name)) { throw "Duplicate object: $($g.name)" }
  if (-not $expectedNames.Contains($g.name)) { throw "Unexpected object: $($g.name)" }
  if ($g.material -ne 'ChainLinkSilver') { throw "$($g.name): expected material ChainLinkSilver, got $($g.material)" }
  $triTotal += $g.faces.Count
}
foreach ($name in $expectedNames) {
  if (-not $seen.Contains($name)) { throw "Missing expected object: $name" }
}
if ($triTotal -ne 24360) { throw "Expected 24360 triangles, got $triTotal" }

# Convert all geometry into one runtime group, "Leaf".
$sb = New-Object System.Text.StringBuilder
[void]$sb.Append("# 3 by 1 Chain Link Fence Gate - generated from chain_link_gate_3x1.obj (closed-pose workshop export)`n")
[void]$sb.Append("# Preview blocks rotated 180 degrees about Y (X = -x, Y = y, Z = -z); door-local space, front faces NORTH (-Z)`n")
[void]$sb.Append("# Origin bottom-centre of core cell, +X right, +Y up, +Z behind; hinge pivot (0.453125, 0, 0) in the panel plane`n")
[void]$sb.Append("# No model offset: raw OBJ is centred on the cell like the other gates and fence panels`n")
[void]$sb.Append("# Raw model bounds: x -0.5..0.5, y 0..3, z -0.046875..0.046875; UV V flipped for ObjModel; 16 px/block repeating`n")
[void]$sb.Append("g Leaf`n")

$vertexIndex = 0
$vertexMap = New-Object 'System.Collections.Generic.Dictionary[string,int]'
$minX = [double]::PositiveInfinity; $minY = [double]::PositiveInfinity; $minZ = [double]::PositiveInfinity
$maxX = [double]::NegativeInfinity; $maxY = [double]::NegativeInfinity; $maxZ = [double]::NegativeInfinity
$triCount = 0

foreach ($g in $objectList) {
  foreach ($tri in $g.faces) {
    $a = $verts[$tri[0]]; $b = $verts[$tri[1]]; $c = $verts[$tri[2]]
    $e1x = $b[0] - $a[0]; $e1y = $b[1] - $a[1]; $e1z = $b[2] - $a[2]
    $e2x = $c[0] - $a[0]; $e2y = $c[1] - $a[1]; $e2z = $c[2] - $a[2]
    $nx = $e1y * $e2z - $e1z * $e2y
    $ny = $e1z * $e2x - $e1x * $e2z
    $nz = $e1x * $e2y - $e1y * $e2x
    $nlen = [Math]::Sqrt($nx * $nx + $ny * $ny + $nz * $nz)
    if ($nlen -lt 1e-12) { throw "Degenerate triangle in $($g.name)" }
    $nx /= $nlen; $ny /= $nlen; $nz /= $nlen
    $ax = [Math]::Abs($nx); $ay = [Math]::Abs($ny); $az = [Math]::Abs($nz)

    $tokens = @()
    foreach ($vi in $tri) {
      $p = $verts[$vi]
      # World-space planar UV on the preview coordinates (1 block = 1 tile = 16 px).
      if ($az -ge $ax -and $az -ge $ay) { $u = $p[0]; $v = $p[1] }
      elseif ($ax -ge $ay) { $u = $p[2]; $v = $p[1] }
      else { $u = $p[0]; $v = $p[2] }
      $mx = -$p[0]; $my = $p[1]; $mz = -$p[2]
      $storedV = 1.0 - $v
      if ($mx -lt $minX) { $minX = $mx }; if ($mx -gt $maxX) { $maxX = $mx }
      if ($my -lt $minY) { $minY = $my }; if ($my -gt $maxY) { $maxY = $my }
      if ($mz -lt $minZ) { $minZ = $mz }; if ($mz -gt $maxZ) { $maxZ = $mz }
      $sig = 'Leaf|' +
        (Format-Num $mx '0.######') + '|' + (Format-Num $my '0.######') + '|' + (Format-Num $mz '0.######') + '|' +
        (Format-Num $u '0.######') + '|' + (Format-Num $storedV '0.######')
      $index = 0
      if (-not $vertexMap.TryGetValue($sig, [ref]$index)) {
        $vertexIndex++
        $index = $vertexIndex
        $vertexMap.Add($sig, $index)
        [void]$sb.Append('v ' + (Format-Num $mx '0.######') + ' ' + (Format-Num $my '0.000000') + ' ' + (Format-Num $mz '0.######') + "`n")
        [void]$sb.Append('vt ' + (Format-Num $u '0.000000') + ' ' + (Format-Num $storedV '0.000000') + "`n")
      }
      $tokens += ('' + $index + '/' + $index)
    }
    [void]$sb.Append('f ' + ($tokens -join ' ') + "`n")
    $triCount++
  }
}

Assert-Close $minX -0.5 'Leaf minX'
Assert-Close $maxX 0.5 'Leaf maxX'
Assert-Close $minY 0.0 'Leaf minY'
Assert-Close $maxY 3.0 'Leaf maxY'
Assert-Close $minZ -0.046875 'Leaf minZ'
Assert-Close $maxZ 0.046875 'Leaf maxZ'
if ($triCount -ne 24360) { throw "Expected 24360 output triangles, got $triCount" }

$outDir = Split-Path -Path $OutObj -Parent
if ($outDir -and -not (Test-Path $outDir)) { New-Item -ItemType Directory -Force -Path $outDir | Out-Null }
[System.IO.File]::WriteAllText($OutObj, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))

"source objects: $($objectList.Count), triangles: $triCount"
"wrote $OutObj"
"vertices: $vertexIndex, size: $((Get-Item $OutObj).Length) bytes"
"Leaf bounds: x $minX..$maxX, y $minY..$maxY, z $minZ..$maxZ"
"wrote $OutTexture"
