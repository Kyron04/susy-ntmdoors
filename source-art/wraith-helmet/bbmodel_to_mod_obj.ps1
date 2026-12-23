param(
  [string]$BbPath = (Join-Path $PSScriptRoot 'wraith_helmet.bbmodel'),
  [string]$OutPath = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\armor\wraith_helmet.obj'),
  [string]$Group = 'helmet',
  [int]$TextureSize = 64
)

# Converts the Wraith Helmet Blockbench cube project into the OBJ read by
# ObjModel / ModelSecurityShroudHelmet's shared armor renderer.
#
# Blockbench model space: Y up, front = +Z, shell bottom at y = 0.
# Game armor OBJ space:   Y down, front = -Z (rotated 180 degrees about Y),
#                         head pivot at the bottom of the helmet (y = 0).
# UVs are placed in the TextureSize armor-layer atlas: each cube face samples
# its texture's 16px tile in the top row (tile 0 at x 0, tile 1 at x 16,
# tile 2 at x 32) and V is flipped for ObjModel. This matches the atlas built
# by generate_placeholder_textures.ps1 from the Blockbench textures.

$ErrorActionPreference = 'Stop'
$inv = [System.Globalization.CultureInfo]::InvariantCulture

function Round-Num([double]$value, [int]$digits = 6) {
  $r = [Math]::Round($value, $digits, [MidpointRounding]::AwayFromZero)
  if ([Math]::Abs($r) -lt 1e-9) { $r = 0.0 }
  return $r
}

function Format-Num([double]$value, [int]$digits = 6) {
  return (Round-Num $value $digits).ToString('0.######', $inv)
}

if (-not (Test-Path $BbPath)) { throw "Missing Blockbench source model: $BbPath" }
$project = Get-Content $BbPath -Raw | ConvertFrom-Json
if ($project.meta.format_version -ne '5.0') {
  throw "Unsupported Blockbench format version: $($project.meta.format_version)"
}
$tileSize = [int]$project.resolution.width
if ($tileSize -le 0 -or [int]$project.resolution.height -ne $tileSize) {
  throw "Expected square Blockbench texture resolution, got $($project.resolution.width)x$($project.resolution.height)"
}
$tileCount = $project.textures.Count
if ($tileCount -le 0 -or $tileCount * $tileSize -gt $TextureSize) {
  throw "Texture atlas size $TextureSize cannot hold $tileCount tiles of ${tileSize}px"
}
$textureUuidToIndex = @{}
for ($i = 0; $i -lt $tileCount; $i++) {
  $textureUuidToIndex[[string]$project.textures[$i].uuid] = $i
}

$bbFaceOrder = @('north', 'south', 'east', 'west', 'up', 'down')
# Rotating 180 degrees about Y maps Blockbench +Z (front) to OBJ -Z (north).
$objFaceForBbFace = @{
  south = 'north'
  north = 'south'
  west  = 'east'
  east  = 'west'
  up    = 'up'
  down  = 'down'
}

$outDir = Split-Path -Parent $OutPath
if ($outDir -and -not (Test-Path $outDir)) { New-Item -ItemType Directory -Force -Path $outDir | Out-Null }

$sb = New-Object System.Text.StringBuilder
[void]$sb.Append("# SPDX-License-Identifier: GPL-3.0-only`n")
[void]$sb.Append("# Wraith Helmet - generated from $([System.IO.Path]::GetFileName($BbPath)) by bbmodel_to_mod_obj.ps1.`n")
[void]$sb.Append("# Vertices baked into head-local space (Y down, rotated 180 degrees about Y; front = -Z).`n")
[void]$sb.Append("# Texture coordinates target a $($TextureSize)x$($TextureSize) armor layer texture.`n")
[void]$sb.Append("o wraith_helmet`n")
[void]$sb.Append("g $Group`n")

$vertexIndex = 0
$uvIndex = 0
$normalIndex = 0
$faceCount = 0
$cubeCount = 0
$minX = [double]::PositiveInfinity; $minY = [double]::PositiveInfinity; $minZ = [double]::PositiveInfinity
$maxX = [double]::NegativeInfinity; $maxY = [double]::NegativeInfinity; $maxZ = [double]::NegativeInfinity

function Add-ObjFace($positions, $uvs, $normal, [ref]$vi, [ref]$ti, [ref]$ni, [ref]$faces) {
  for ($i = 0; $i -lt 4; $i++) {
    [void]$sb.Append("v $($positions[$i][0]) $($positions[$i][1]) $($positions[$i][2])`n")
    [void]$sb.Append("vt $($uvs[$i][0]) $($uvs[$i][1])`n")
  }
  [void]$sb.Append("vn $($normal[0]) $($normal[1]) $($normal[2])`n")
  $tokens = @()
  for ($i = 0; $i -lt 4; $i++) {
    $vIdx = $vi.Value + $i + 1
    $tIdx = $ti.Value + $i + 1
    $tokens += "$vIdx/$tIdx/$($ni.Value + 1)"
  }
  [void]$sb.Append('f ' + ($tokens -join ' ') + "`n")
  $vi.Value += 4
  $ti.Value += 4
  $ni.Value += 1
  $faces.Value += 1
}

foreach ($element in $project.elements) {
  $names = @($element.PSObject.Properties.Name)
  if ($names -notcontains 'from' -or $names -notcontains 'to') {
    throw "Unsupported non-cube element in Wraith Helmet source: $($element.name)"
  }
  if ($element.faces.PSObject.Properties.Name.Count -ne 6) {
    throw "Cube $($element.name) does not have six faces"
  }
  $cubeCount++

  $bx0 = [Math]::Min([double]$element.from[0], [double]$element.to[0])
  $bx1 = [Math]::Max([double]$element.from[0], [double]$element.to[0])
  $by0 = [Math]::Min([double]$element.from[1], [double]$element.to[1])
  $by1 = [Math]::Max([double]$element.from[1], [double]$element.to[1])
  $bz0 = [Math]::Min([double]$element.from[2], [double]$element.to[2])
  $bz1 = [Math]::Max([double]$element.from[2], [double]$element.to[2])

  # (x, y, z) -> (-x, -y, -z): rotate 180 degrees about Y for the front (-Z)
  # game convention, then negate Y for the Y-down head-local armor space.
  $x0 = -$bx1; $x1 = -$bx0
  $y0 = -$by1; $y1 = -$by0
  $z0 = -$bz1; $z1 = -$bz0
  if ($x0 -lt $minX) { $minX = $x0 }; if ($x1 -gt $maxX) { $maxX = $x1 }
  if ($y0 -lt $minY) { $minY = $y0 }; if ($y1 -gt $maxY) { $maxY = $y1 }
  if ($z0 -lt $minZ) { $minZ = $z0 }; if ($z1 -gt $maxZ) { $maxZ = $z1 }

  foreach ($bbFace in $bbFaceOrder) {
    $objFace = $objFaceForBbFace[$bbFace]
    $face = $element.faces.$bbFace
    if ($null -eq $face -or $face.uv.Count -ne 4) {
      throw "Cube $($element.name) has no valid $bbFace face UV"
    }
    $tileIndex = -1
    if ($face.texture -is [string]) {
      if ($textureUuidToIndex.ContainsKey([string]$face.texture)) {
        $tileIndex = $textureUuidToIndex[[string]$face.texture]
      }
    } else {
      $tileIndex = [int]$face.texture
    }
    if ($tileIndex -lt 0 -or $tileIndex -ge $tileCount) {
      throw "Cube $($element.name).$bbFace references unknown texture '$($face.texture)'"
    }
    $u1 = [double]$face.uv[0]; $v1 = [double]$face.uv[1]
    $u2 = [double]$face.uv[2]; $v2 = [double]$face.uv[3]
    $uShift = $tileIndex * $tileSize
    if ($u1 -lt 0 -or $u2 -gt $tileSize -or $v1 -lt 0 -or $v2 -gt $tileSize) {
      throw "Cube $($element.name).$bbFace UV exceeds its ${tileSize}px tile"
    }
    $ao1 = ($u1 + $uShift) / $TextureSize
    $ao2 = ($u2 + $uShift) / $TextureSize
    $vo1 = 1.0 - ($v1 / $TextureSize)
    $vo2 = 1.0 - ($v2 / $TextureSize)
    $uvs = @(
      @((Format-Num $ao1), (Format-Num $vo1)),
      @((Format-Num $ao2), (Format-Num $vo1)),
      @((Format-Num $ao2), (Format-Num $vo2)),
      @((Format-Num $ao1), (Format-Num $vo2))
    )
    foreach ($uvPair in $uvs) {
      foreach ($val in $uvPair) {
        if ($val -lt -0.0001 -or $val -gt 1.0001) { throw "UV out of range on $($element.name).${objFace}: $val" }
      }
    }

    switch ($objFace) {
      'north' {
        $positions = @(
          @((Format-Num $x1), (Format-Num $y0), (Format-Num $z0)),
          @((Format-Num $x0), (Format-Num $y0), (Format-Num $z0)),
          @((Format-Num $x0), (Format-Num $y1), (Format-Num $z0)),
          @((Format-Num $x1), (Format-Num $y1), (Format-Num $z0))
        )
        $normal = @('0', '0', '-1')
      }
      'south' {
        $positions = @(
          @((Format-Num $x0), (Format-Num $y0), (Format-Num $z1)),
          @((Format-Num $x1), (Format-Num $y0), (Format-Num $z1)),
          @((Format-Num $x1), (Format-Num $y1), (Format-Num $z1)),
          @((Format-Num $x0), (Format-Num $y1), (Format-Num $z1))
        )
        $normal = @('0', '0', '1')
      }
      'east' {
        $positions = @(
          @((Format-Num $x1), (Format-Num $y0), (Format-Num $z1)),
          @((Format-Num $x1), (Format-Num $y0), (Format-Num $z0)),
          @((Format-Num $x1), (Format-Num $y1), (Format-Num $z0)),
          @((Format-Num $x1), (Format-Num $y1), (Format-Num $z1))
        )
        $normal = @('1', '0', '0')
      }
      'west' {
        $positions = @(
          @((Format-Num $x0), (Format-Num $y0), (Format-Num $z0)),
          @((Format-Num $x0), (Format-Num $y0), (Format-Num $z1)),
          @((Format-Num $x0), (Format-Num $y1), (Format-Num $z1)),
          @((Format-Num $x0), (Format-Num $y1), (Format-Num $z0))
        )
        $normal = @('-1', '0', '0')
      }
      'up' {
        $positions = @(
          @((Format-Num $x0), (Format-Num $y0), (Format-Num $z0)),
          @((Format-Num $x1), (Format-Num $y0), (Format-Num $z0)),
          @((Format-Num $x1), (Format-Num $y0), (Format-Num $z1)),
          @((Format-Num $x0), (Format-Num $y0), (Format-Num $z1))
        )
        $normal = @('0', '-1', '0')
      }
      'down' {
        $positions = @(
          @((Format-Num $x0), (Format-Num $y1), (Format-Num $z0)),
          @((Format-Num $x0), (Format-Num $y1), (Format-Num $z1)),
          @((Format-Num $x1), (Format-Num $y1), (Format-Num $z1)),
          @((Format-Num $x1), (Format-Num $y1), (Format-Num $z0))
        )
        $normal = @('0', '1', '0')
      }
      default { throw "Unknown OBJ face $objFace" }
    }
    Add-ObjFace $positions $uvs $normal ([ref]$vertexIndex) ([ref]$uvIndex) ([ref]$normalIndex) ([ref]$faceCount)
  }
}

[System.IO.File]::WriteAllText($OutPath, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))
"cubes: $cubeCount"
"faces: $faceCount"
"vertices: $vertexIndex"
"bounds: x $(Format-Num $minX 4)..$(Format-Num $maxX 4), y $(Format-Num $minY 4)..$(Format-Num $maxY 4), z $(Format-Num $minZ 4)..$(Format-Num $maxZ 4)"
"size: $((Get-Item $OutPath).Length) bytes"
$OutPath
