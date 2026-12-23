param(
  [string]$ObjPath = (Join-Path $PSScriptRoot 'wraith_helmet_export.obj'),
  [string]$BbPath = (Join-Path $PSScriptRoot 'wraith_helmet.bbmodel'),
  [double]$HeadCenterWorldY = 1.75,
  [double]$HeadLocalCenterY = 5.0,
  [double]$UvOffset = 5.75
)

# Rebuilds the cube elements in wraith_helmet.bbmodel from the preview
# workshop OBJ export while preserving the three embedded custom textures,
# project metadata, group and outliner structure.
#
# - 1 block = 16 Blockbench units; 1 source pixel = 1 unit.
# - World height is re-originated to head-local armor space: shell bottom at
#   y = 0, player head centre at (0, 5, 0), front stays +Z.
# - The merged Helmet_Ring mesh is split back into its 5 cuboid bands.
# - Each face uses planar UVs shifted by UvOffset (5.75 px) so all faces,
#   including the 0.25 px raised top crest, stay inside the 16x16 tile.
# - Materials map onto the existing embedded textures:
#   SteelLight -> texture 0 (helmet_steel_light.png, grey)
#   Steel      -> texture 1 (helmet_steel_orange.png, orange)
#   SteelDark  -> texture 2 (helmet_steel_dark.png, charcoal)

$ErrorActionPreference = 'Stop'
$inv = [System.Globalization.CultureInfo]::InvariantCulture

$script:YOffsetPx = $HeadCenterWorldY * 16.0 - $HeadLocalCenterY
$script:UvOffsetPx = $UvOffset

function Round-Num([double]$value, [int]$digits = 4) {
  $r = [Math]::Round($value, $digits, [MidpointRounding]::AwayFromZero)
  if ([Math]::Abs($r) -lt 1e-9) { $r = 0.0 }
  return $r
}

if (-not (Test-Path $ObjPath)) { throw "Missing OBJ export: $ObjPath" }
if (-not (Test-Path $BbPath)) { throw "Missing Blockbench target: $BbPath" }

$project = Get-Content $BbPath -Raw | ConvertFrom-Json
if ($project.textures.Count -ne 3) {
  throw "Expected 3 embedded textures in $BbPath, got $($project.textures.Count)"
}
$expectedTextures = @('helmet_steel_light.png', 'helmet_steel_orange.png', 'helmet_steel_dark.png')
for ($i = 0; $i -lt 3; $i++) {
  if ($project.textures[$i].name -ne $expectedTextures[$i]) {
    throw "Unexpected texture $i in $BbPath`: $($project.textures[$i].name)"
  }
}
$materialIndex = @{ SteelLight = 0; Steel = 1; SteelDark = 2 }

# Parse the workshop OBJ export.
$verts = New-Object System.Collections.Generic.List[object]
$groupList = New-Object System.Collections.Generic.List[object]
$current = $null
foreach ($rawLine in [System.IO.File]::ReadAllLines($ObjPath)) {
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
  elseif ($line -match '^vt\s+' -or $line -match '^vn\s+') { continue }
  elseif ($line -match '^o\s+(.+)$') {
    $current = [pscustomobject]@{
      name = $matches[1].Trim()
      material = $null
      faces = (New-Object System.Collections.Generic.List[object])
    }
    $groupList.Add($current)
  }
  elseif ($line -match '^usemtl\s+(.+)$') {
    if ($null -ne $current) { $current.material = $matches[1].Trim() }
  }
  elseif ($line -match '^f\s+') {
    if ($null -eq $current) { continue }
    $tokens = @($line -split '\s+' | Select-Object -Skip 1)
    $indices = New-Object System.Collections.Generic.List[int]
    foreach ($token in $tokens) {
      if ($token -match '^(\d+)') { $indices.Add([int]$matches[1] - 1) }
    }
    for ($k = 1; $k -lt $indices.Count - 1; $k++) {
      $current.faces.Add([int[]]@($indices[0], $indices[$k], $indices[$k + 1]))
    }
  }
}

function ConvertTo-LocalPoint([int]$vertexIndex) {
  $v = $verts[$vertexIndex]
  return [double[]]@(
    ($v[0] * 16.0),
    ($v[1] * 16.0 - $script:YOffsetPx),
    ($v[2] * 16.0)
  )
}

function Get-BoxInfo($faces, [int]$start, [int]$count) {
  $minX = [double]::PositiveInfinity; $minY = [double]::PositiveInfinity; $minZ = [double]::PositiveInfinity
  $maxX = [double]::NegativeInfinity; $maxY = [double]::NegativeInfinity; $maxZ = [double]::NegativeInfinity
  for ($i = $start; $i -lt $start + $count; $i++) {
    foreach ($vi in $faces[$i]) {
      $p = ConvertTo-LocalPoint $vi
      if ($p[0] -lt $minX) { $minX = $p[0] }
      if ($p[1] -lt $minY) { $minY = $p[1] }
      if ($p[2] -lt $minZ) { $minZ = $p[2] }
      if ($p[0] -gt $maxX) { $maxX = $p[0] }
      if ($p[1] -gt $maxY) { $maxY = $p[1] }
      if ($p[2] -gt $maxZ) { $maxZ = $p[2] }
    }
  }
  $from = @((Round-Num $minX), (Round-Num $minY), (Round-Num $minZ))
  $to = @((Round-Num $maxX), (Round-Num $maxY), (Round-Num $maxZ))
  $corners = New-Object 'System.Collections.Generic.HashSet[string]'
  for ($i = $start; $i -lt $start + $count; $i++) {
    foreach ($vi in $faces[$i]) {
      $p = ConvertTo-LocalPoint $vi
      for ($axis = 0; $axis -lt 3; $axis++) {
        $dMin = [Math]::Abs($p[$axis] - $from[$axis])
        $dMax = [Math]::Abs($p[$axis] - $to[$axis])
        if ($dMin -gt 1e-3 -and $dMax -gt 1e-3) {
          throw "Non-cuboid vertex found in mesh chunk (axis $axis = $($p[$axis]))"
        }
      }
      $key = (Round-Num $p[0] 3).ToString('0.###', $inv) + ',' +
             (Round-Num $p[1] 3).ToString('0.###', $inv) + ',' +
             (Round-Num $p[2] 3).ToString('0.###', $inv)
      [void]$corners.Add($key)
    }
  }
  if ($count -ne 12 -or $corners.Count -ne 8) {
    throw "Mesh chunk is not a 12-triangle cuboid (triangles=$count, corners=$($corners.Count))"
  }
  return [pscustomobject]@{ from = $from; to = $to }
}

function Get-RingPartName([double[]]$from, [double[]]$to, [int]$partIndex) {
  $dx = Round-Num ($to[0] - $from[0]) 3
  $dy = Round-Num ($to[1] - $from[1]) 3
  $dz = Round-Num ($to[2] - $from[2]) 3
  $cx = ($from[0] + $to[0]) / 2.0
  $isLeft = ($cx -lt 0)
  if ([Math]::Abs($dz - 1.0) -lt 1e-3 -and [Math]::Abs($dx - 0.5) -lt 1e-3) {
    if ($isLeft) { return 'Helmet_Ring_DropLeft' } else { return 'Helmet_Ring_DropRight' }
  }
  if ([Math]::Abs($dx - 10.0) -lt 1e-3) { return 'Helmet_Ring_Back' }
  if ([Math]::Abs($dx - 0.5) -lt 1e-3 -and [Math]::Abs($dy - 5.0) -lt 1e-3) {
    if ($isLeft) { return 'Helmet_Ring_SideLeft' } else { return 'Helmet_Ring_SideRight' }
  }
  return 'Helmet_Ring_Part' + ($partIndex + 1)
}

$faceNames = @('north', 'east', 'south', 'west', 'up', 'down')
function Get-FaceUv([string]$faceName, [double[]]$from, [double[]]$to) {
  $ox = $script:UvOffsetPx
  switch ($faceName) {
    'north' { $u0 = $from[0]; $u1 = $to[0]; $v0 = $from[1]; $v1 = $to[1] }
    'south' { $u0 = $from[0]; $u1 = $to[0]; $v0 = $from[1]; $v1 = $to[1] }
    'east'  { $u0 = $from[2]; $u1 = $to[2]; $v0 = $from[1]; $v1 = $to[1] }
    'west'  { $u0 = $from[2]; $u1 = $to[2]; $v0 = $from[1]; $v1 = $to[1] }
    'up'    { $u0 = $from[0]; $u1 = $to[0]; $v0 = $from[2]; $v1 = $to[2] }
    'down'  { $u0 = $from[0]; $u1 = $to[0]; $v0 = $from[2]; $v1 = $to[2] }
    default { throw "Unknown face name: $faceName" }
  }
  $uv = @(
    (Round-Num ($u0 + $ox) 3),
    (Round-Num ($v0 + $ox) 3),
    (Round-Num ($u1 + $ox) 3),
    (Round-Num ($v1 + $ox) 3)
  )
  foreach ($val in $uv) {
    if ($val -lt -0.0001 -or $val -gt 16.0001) {
      throw "UV $val is outside the 16x16 texture tile on $faceName"
    }
  }
  return $uv
}

$elements = @()
$elementUuids = @()
$elementNames = @{}
$sourceMeshCount = 0
$ringPartCount = 0

foreach ($g in $groupList) {
  if ($g.faces.Count -eq 0) { continue }
  $mat = [string]$g.material
  if (-not $materialIndex.ContainsKey($mat)) {
    throw "Unknown or missing material '$mat' on $($g.name)"
  }
  $texIdx = $materialIndex[$mat]
  $isRing = ($g.name -eq 'Helmet_Ring')
  $chunks = @()
  if ($isRing) {
    if ($g.faces.Count -ne 60) {
      throw "Expected Helmet_Ring to contain 5 cuboids (60 triangles), got $($g.faces.Count)"
    }
    for ($s = 0; $s -lt $g.faces.Count; $s += 12) { $chunks += ,@($s, 12) }
  } else {
    if ($g.faces.Count -ne 12) {
      throw "Expected single cuboid (12 triangles) for $($g.name), got $($g.faces.Count)"
    }
    $chunks += ,@(0, $g.faces.Count)
  }

  $partIndex = 0
  foreach ($chunk in $chunks) {
    $box = Get-BoxInfo $g.faces ([int]$chunk[0]) ([int]$chunk[1])
    $from = $box.from
    $to = $box.to
    if ($isRing) {
      $name = Get-RingPartName $from $to $partIndex
      $ringPartCount++
    } else {
      $name = $g.name
    }
    if ($elementNames.ContainsKey($name)) { throw "Duplicate element name: $name" }
    $elementNames[$name] = $true

    $faces = [ordered]@{}
    foreach ($f in $faceNames) {
      $faces[$f] = [ordered]@{
        uv = @(Get-FaceUv $f $from $to)
        texture = $texIdx
      }
    }

    $elements += [ordered]@{
      name = $name
      box_uv = $false
      rescale = $false
      locked = $false
      light_emission = 0
      render_order = 'default'
      allow_mirror_modeling = $true
      from = $from
      to = $to
      autouv = 0
      color = 0
      origin = @(
        (Round-Num (($from[0] + $to[0]) / 2.0) 4),
        (Round-Num (($from[1] + $to[1]) / 2.0) 4),
        (Round-Num (($from[2] + $to[2]) / 2.0) 4)
      )
      rotation = @(0, 0, 0)
      faces = $faces
      type = 'cube'
      uuid = ([guid]::NewGuid()).ToString()
      export = $true
    }
    $elementUuids += $elements[$elements.Count - 1].uuid
    $partIndex++
  }
  $sourceMeshCount++
}

# Replace only geometry and outliner children; textures and metadata stay untouched.
$project.elements = @($elements)
$project.outliner[0].children = @($elementUuids)
$json = $project | ConvertTo-Json -Depth 30 -Compress
[System.IO.File]::WriteAllText($BbPath, $json, (New-Object System.Text.UTF8Encoding($false)))

$minX = [double]::PositiveInfinity; $minY = [double]::PositiveInfinity; $minZ = [double]::PositiveInfinity
$maxX = [double]::NegativeInfinity; $maxY = [double]::NegativeInfinity; $maxZ = [double]::NegativeInfinity
foreach ($e in $elements) {
  if ($e.from[0] -lt $minX) { $minX = $e.from[0] }; if ($e.to[0] -gt $maxX) { $maxX = $e.to[0] }
  if ($e.from[1] -lt $minY) { $minY = $e.from[1] }; if ($e.to[1] -gt $maxY) { $maxY = $e.to[1] }
  if ($e.from[2] -lt $minZ) { $minZ = $e.from[2] }; if ($e.to[2] -gt $maxZ) { $maxZ = $e.to[2] }
}
"source meshes: $sourceMeshCount (Helmet_Ring split into $ringPartCount cubes)"
"elements: $($elements.Count) cubes (1 group: Helmet)"
"bounds: x $minX..$maxX, y $minY..$maxY, z $minZ..$maxZ units"
"updated: $BbPath"
