param(
  [string]$SourceDir = $PSScriptRoot,
  [string]$OutDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors')
)

# Converts the three closed-pose workshop OBJ exports of the Barred Fence set
# (straight panel, inner corner, outer corner) into the mod's runtime OBJs.
#
# Coordinate conversion (workshop blocks -> door-local blocks):
#   X = -x
#   Y =  y
#   Z = -z
# The 180-degree Y rotation turns the preview's +Z front into the mod's NORTH
# (-Z) front, so the fence models are authored facing NORTH for their default
# blockstate. No model offset is applied: the pieces are centred on their cell
# origin and fill one 1 x 1 footprint, two blocks tall.
#
# Each runtime OBJ has a single group, "Fence", drawn at the lower cell's tile
# entity and rotated by Facings.yaw(FACING). All three reuse the Barred Gate's
# 16x16 near-black noise texture (textures/models/doors/barred_gate.png).
# UVs are converted from preview block-space planar projection (16 px/block
# repeating) with V flipped for ObjModel's 1 - v convention.

$ErrorActionPreference = 'Stop'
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

$pieces = @(
  @{
    file = 'barred_fence.obj'; out = 'barred_fence.obj'; objects = 10; triangles = 120
    label = 'Barred Fence'
    bounds = @(-0.5, 0.0, -0.03125, 0.5, 2.0, 0.03125)
  },
  @{
    file = 'barred_fence_inner_corner.obj'; out = 'barred_fence_inner_corner.obj'; objects = 15; triangles = 180
    label = 'Barred Fence Inner Corner'
    bounds = @(-0.5, 0.0, -0.5, 0.03125, 2.0, 0.03125)
  },
  @{
    file = 'barred_fence_outer_corner.obj'; out = 'barred_fence_outer_corner.obj'; objects = 15; triangles = 180
    label = 'Barred Fence Outer Corner'
    bounds = @(-0.5, 0.0, -0.5, 0.03125, 2.0, 0.03125)
  }
)

if (-not (Test-Path -LiteralPath $OutDir)) { New-Item -ItemType Directory -Force -Path $OutDir | Out-Null }

foreach ($piece in $pieces) {
  $objPath = Join-Path $SourceDir $piece.file
  if (-not (Test-Path -LiteralPath $objPath)) { throw "Missing workshop OBJ: $objPath" }

  $verts = New-Object System.Collections.Generic.List[object]
  $uvs = New-Object System.Collections.Generic.List[object]
  $objects = New-Object System.Collections.Generic.List[object]
  $current = $null
  foreach ($rawLine in [System.IO.File]::ReadAllLines($objPath)) {
    $line = $rawLine.Trim()
    if ($line.Length -eq 0 -or $line.StartsWith('#')) { continue }
    if ($line -match '^v\s+') {
      $p = $line -split '\s+'
      $verts.Add([double[]]@(
        [double]::Parse($p[1], $inv), [double]::Parse($p[2], $inv), [double]::Parse($p[3], $inv)
      ))
    }
    elseif ($line -match '^vt\s+') {
      $p = $line -split '\s+'
      $uvs.Add([double[]]@([double]::Parse($p[1], $inv), [double]::Parse($p[2], $inv)))
    }
    elseif ($line -match '^vn\s+') { continue }
    elseif ($line -match '^o\s+(.+)$') {
      $current = [pscustomobject]@{
        name = $matches[1].Trim()
        material = $null
        faces = (New-Object System.Collections.Generic.List[object])
      }
      $objects.Add($current)
    }
    elseif ($line -match '^usemtl\s+(.+)$') {
      if ($null -eq $current) { throw 'usemtl before first object' }
      $current.material = $matches[1].Trim()
    }
    elseif ($line -match '^f\s+') {
      if ($null -eq $current) { throw 'face before first object' }
      $tokens = @($line -split '\s+' | Select-Object -Skip 1)
      if ($tokens.Count -ne 3) { throw "Expected triangle face in $($current.name), got $($tokens.Count) vertices" }
      $vi = New-Object System.Collections.Generic.List[int]
      $ti = New-Object System.Collections.Generic.List[int]
      foreach ($token in $tokens) {
        if ($token -notmatch '^(\d+)/(\d+)(?:/\d+)?$') { throw "Unexpected face token '$token' in $($current.name)" }
        $vIndex = [int]$matches[1] - 1
        $tIndex = [int]$matches[2] - 1
        if ($vIndex -lt 0 -or $vIndex -ge $verts.Count) { throw "Vertex index out of range in $($current.name)" }
        if ($tIndex -lt 0 -or $tIndex -ge $uvs.Count) { throw "UV index out of range in $($current.name)" }
        $vi.Add($vIndex); $ti.Add($tIndex)
      }
      $current.faces.Add([pscustomobject]@{ v = @($vi); vt = @($ti) })
    }
  }

  if ($objects.Count -ne $piece.objects) {
    throw "$($piece.file): expected $($piece.objects) objects, got $($objects.Count)"
  }
  $seen = New-Object 'System.Collections.Generic.HashSet[string]'
  $triCount = 0
  foreach ($g in $objects) {
    if (-not $seen.Add($g.name)) { throw "$($piece.file): duplicate object name $($g.name)" }
    if ($g.material -ne 'PrisonBlack') { throw "$($piece.file): $($g.name) uses material $($g.material), expected PrisonBlack" }
    $triCount += $g.faces.Count
  }
  if ($triCount -ne $piece.triangles) {
    throw "$($piece.file): expected $($piece.triangles) triangles, got $triCount"
  }

  $sb = New-Object System.Text.StringBuilder
  [void]$sb.Append("# $($piece.label) - generated from $($piece.file) (closed-pose workshop export)`n")
  [void]$sb.Append("# Preview blocks rotated 180 degrees about Y (X = -x, Y = y, Z = -z); door-local space, front faces NORTH (-Z)`n")
  [void]$sb.Append("# Origin bottom-centre of block cell, +X right, +Y up, +Z behind; 1 x 1 footprint, 2 blocks tall, 1 px thick`n")
  [void]$sb.Append("# UV V flipped for ObjModel; 16 px/block repeating texture (textures/models/doors/barred_gate.png)`n")
  [void]$sb.Append("g Fence`n")

  $vertexIndex = 0
  $vertexMap = New-Object 'System.Collections.Generic.Dictionary[string,int]'
  $minX = [double]::PositiveInfinity; $minY = [double]::PositiveInfinity; $minZ = [double]::PositiveInfinity
  $maxX = [double]::NegativeInfinity; $maxY = [double]::NegativeInfinity; $maxZ = [double]::NegativeInfinity

  foreach ($g in $objects) {
    foreach ($face in $g.faces) {
      $tokens = @()
      for ($i = 0; $i -lt 3; $i++) {
        $srcPos = $verts[$face.v[$i]]
        $srcUv = $uvs[$face.vt[$i]]
        $mx = -[double]$srcPos[0]
        $my = [double]$srcPos[1]
        $mz = -[double]$srcPos[2]
        $u = [double]$srcUv[0]
        $v = 1.0 - [double]$srcUv[1]
        if ($mx -lt $minX) { $minX = $mx }; if ($mx -gt $maxX) { $maxX = $mx }
        if ($my -lt $minY) { $minY = $my }; if ($my -gt $maxY) { $maxY = $my }
        if ($mz -lt $minZ) { $minZ = $mz }; if ($mz -gt $maxZ) { $maxZ = $mz }
        $sig = 'Fence|' +
          (Format-Num $mx '0.######') + '|' + (Format-Num $my '0.######') + '|' + (Format-Num $mz '0.######') + '|' +
          (Format-Num $u '0.######') + '|' + (Format-Num $v '0.######')
        $index = 0
        if (-not $vertexMap.TryGetValue($sig, [ref]$index)) {
          $vertexIndex++
          $index = $vertexIndex
          $vertexMap.Add($sig, $index)
          [void]$sb.Append('v ' + (Format-Num $mx '0.######') + ' ' + (Format-Num $my '0.000000') + ' ' + (Format-Num $mz '0.######') + "`n")
          [void]$sb.Append('vt ' + (Format-Num $u '0.######') + ' ' + (Format-Num $v '0.000000') + "`n")
        }
        $tokens += ('' + $index + '/' + $index)
      }
      [void]$sb.Append('f ' + ($tokens -join ' ') + "`n")
    }
  }

  $exp = $piece.bounds
  Assert-Close $minX $exp[0] "$($piece.file) minX"
  Assert-Close $minY $exp[1] "$($piece.file) minY"
  Assert-Close $minZ $exp[2] "$($piece.file) minZ"
  Assert-Close $maxX $exp[3] "$($piece.file) maxX"
  Assert-Close $maxY $exp[4] "$($piece.file) maxY"
  Assert-Close $maxZ $exp[5] "$($piece.file) maxZ"

  $outPath = Join-Path $OutDir $piece.out
  [System.IO.File]::WriteAllText($outPath, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))
  "$($piece.label): $($piece.objects) objects, $triCount triangles, $vertexIndex vertices -> $outPath ($((Get-Item $outPath).Length) bytes)"
  "  raw bounds: x $minX..$maxX, y $minY..$maxY, z $minZ..$maxZ"
}
