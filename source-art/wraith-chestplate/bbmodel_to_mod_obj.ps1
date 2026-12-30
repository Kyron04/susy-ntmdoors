param(
  [string]$BbPath = (Join-Path $PSScriptRoot 'wraith_chestplate.bbmodel'),
  [string]$OutPath = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\armor\wraith_chestplate.obj'),
  [string]$AtlasPath = (Join-Path $PSScriptRoot 'wraith_chestplate_layer_1.png'),
  [string]$RuntimeAtlasPath = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\models\armor\wraith_chestplate_layer_1.png'),
  [int]$AtlasColumns = 4
)

# Converts the Wraith Chestplate Blockbench cube project into the runtime armor OBJ read by
# ObjModel / ModelSecurityShroudChestplate's shared chestplate renderer, and bakes the six
# embedded 128x128 material textures into one power-of-two armor-layer atlas PNG.
#
# Blockbench model space: Y up, front = +Z, waist bottom at y = 0, shoulder line at y = 14.
# Game biped OBJ space:   Y down, front = -Z, shoulder line at y = 0, waist bottom at y = 14:
#   (x, y, z) -> (x, 14 - y, -z)   (180 degree rotation about X, so winding stays outward).
# Groups: Body -> "body", LeftArm (+X, player's left) -> "left_arm", RightArm (-X) -> "right_arm".
#
# Every face keeps its unique UV island at one texel per UV unit. Each texture is copied 1:1
# into its 128x128 tile of the atlas in project.textures order (4 columns, 2 rows for 6 tiles
# -> 512x256). ObjModel flips V when loading, so the OBJ vt values are emitted with
# V = 1 - row/height.

$ErrorActionPreference = 'Stop'
$inv = [System.Globalization.CultureInfo]::InvariantCulture
Add-Type -AssemblyName System.Drawing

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
$textures = @($project.textures)
$tileCount = $textures.Count
if ($tileCount -le 0) { throw 'Blockbench model has no textures' }
if ($AtlasColumns -le 0) { throw 'AtlasColumns must be positive' }
$tileSize = [int]$project.resolution.width
if ($tileSize -le 0 -or [int]$project.resolution.height -ne $tileSize) {
  throw "Expected square Blockbench texture resolution, got $($project.resolution.width)x$($project.resolution.height)"
}
if ($tileCount -gt ($AtlasColumns * 2)) { throw "Atlas $AtlasColumns columns cannot hold $tileCount tiles in 2 rows" }

$textureUuidToIndex = @{}
for ($i = 0; $i -lt $tileCount; $i++) {
  $tex = $textures[$i]
  if ([int]$tex.width -ne $tileSize -or [int]$tex.height -ne $tileSize) {
    throw "Texture $($tex.name) is $($tex.width)x$($tex.height), expected ${tileSize}x${tileSize}"
  }
  if ([double]$tex.uv_width -ne $tileSize -or [double]$tex.uv_height -ne $tileSize) {
    throw "Texture $($tex.name) must use a 1:1 UV size (got $($tex.uv_width)x$($tex.uv_height))"
  }
  $src = [string]$tex.source
  $prefix = 'data:image/png;base64,'
  if (-not $src.StartsWith($prefix)) { throw "Texture $($tex.name) is not an embedded PNG data URI" }
  $textureUuidToIndex[[string]$tex.uuid] = $i
}

$atlasRows = [int][Math]::Ceiling($tileCount / [double]$AtlasColumns)
$atlasW = $AtlasColumns * $tileSize
$atlasH = $atlasRows * $tileSize

# ---------------------------------------------------------------------------
# Build the armor-layer atlas: copy each embedded texture 1:1 into its tile.
# ---------------------------------------------------------------------------
$atlas = New-Object System.Drawing.Bitmap(
  $atlasW, $atlasH, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$bg = [System.Drawing.Color]::FromArgb(255, 20, 22, 26)
for ($y = 0; $y -lt $atlasH; $y++) {
  for ($x = 0; $x -lt $atlasW; $x++) { $atlas.SetPixel($x, $y, $bg) }
}
for ($i = 0; $i -lt $tileCount; $i++) {
  $tex = $textures[$i]
  $b64 = [string]$tex.source
  $b64 = $b64.Substring($b64.IndexOf(',') + 1)
  $ms = New-Object System.IO.MemoryStream(, [Convert]::FromBase64String($b64))
  $img = New-Object System.Drawing.Bitmap($ms)
  try {
    if ($img.Width -ne $tileSize -or $img.Height -ne $tileSize) {
      throw "Embedded texture $($tex.name) is $($img.Width)x$($img.Height), expected ${tileSize}x${tileSize}"
    }
    $col = $i % $AtlasColumns
    $row = [int][Math]::Floor($i / $AtlasColumns)
    $ox = $col * $tileSize
    $oy = $row * $tileSize
    for ($y = 0; $y -lt $tileSize; $y++) {
      for ($x = 0; $x -lt $tileSize; $x++) {
        $c = $img.GetPixel($x, $y)
        $atlas.SetPixel($ox + $x, $oy + $y, [System.Drawing.Color]::FromArgb(255, $c.R, $c.G, $c.B))
      }
    }
  }
  finally {
    $img.Dispose()
    $ms.Dispose()
  }
}
$atlasDir = Split-Path -Parent $AtlasPath
if ($atlasDir -and -not (Test-Path $atlasDir)) { New-Item -ItemType Directory -Force -Path $atlasDir | Out-Null }
$atlas.Save($AtlasPath, [System.Drawing.Imaging.ImageFormat]::Png)
$atlas.Dispose()
$runtimeAtlasDir = Split-Path -Parent $RuntimeAtlasPath
if ($runtimeAtlasDir -and -not (Test-Path $runtimeAtlasDir)) { New-Item -ItemType Directory -Force -Path $runtimeAtlasDir | Out-Null }
Copy-Item $AtlasPath $RuntimeAtlasPath -Force

# ---------------------------------------------------------------------------
# Convert the cubes to OBJ quads in biped space.
# ---------------------------------------------------------------------------
$groupOrder = @('body', 'left_arm', 'right_arm')
$groupElements = @{}
foreach ($g in $groupOrder) { $groupElements[$g] = New-Object System.Collections.Generic.List[object] }

foreach ($element in $project.elements) {
  $names = @($element.PSObject.Properties.Name)
  if ($names -notcontains 'from' -or $names -notcontains 'to') {
    throw "Unsupported non-cube element in Wraith Chestplate source: $($element.name)"
  }
  foreach ($dir in @('north', 'south', 'east', 'west', 'up', 'down')) {
    if ($null -eq $element.faces.$dir) { throw "Cube $($element.name) has no $dir face" }
  }
  $group = $null
  if ($element.name.StartsWith('Body_')) { $group = 'body' }
  elseif ($element.name.StartsWith('LeftArm_')) { $group = 'left_arm' }
  elseif ($element.name.StartsWith('RightArm_')) { $group = 'right_arm' }
  else { throw "Object '$($element.name)' does not start with Body_, LeftArm_ or RightArm_" }
  $groupElements[$group].Add($element)
}

$outDir = Split-Path -Parent $OutPath
if ($outDir -and -not (Test-Path $outDir)) { New-Item -ItemType Directory -Force -Path $outDir | Out-Null }

$sb = New-Object System.Text.StringBuilder
[void]$sb.Append("# SPDX-License-Identifier: GPL-3.0-only`n")
[void]$sb.Append("# Wraith Chestplate - generated from $([System.IO.Path]::GetFileName($BbPath)) by bbmodel_to_mod_obj.ps1.`n")
[void]$sb.Append("# Vertices baked into biped space (Y down, shoulder line at y = 0, waist at y = 14, front = -Z).`n")
[void]$sb.Append("# Texture coordinates target the $($atlasW)x$($atlasH) armor-layer atlas (wraith_chestplate_layer_1.png).`n")
[void]$sb.Append("o wraith_chestplate`n")

$vertexIndex = 0
$uvIndex = 0
$normalIndex = 0
$faceCount = 0
$cubeCount = 0
$groupFaceCount = @{}
$groupBounds = @{}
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

# Face UV corners in Blockbench space, ordered top-left, top-right, bottom-right, bottom-left
# as they appear on the face texture (u increases right, v increases down).
function Get-BbFaceCorners([string]$face, [double]$x0, [double]$x1, [double]$y0, [double]$y1,
                           [double]$z0, [double]$z1) {
  switch ($face) {
    'south' {
      return @(
        @($x0, $y1, $z1), @($x1, $y1, $z1), @($x1, $y0, $z1), @($x0, $y0, $z1)
      )
    }
    'north' {
      return @(
        @($x1, $y1, $z0), @($x0, $y1, $z0), @($x0, $y0, $z0), @($x1, $y0, $z0)
      )
    }
    'east' {
      return @(
        @($x1, $y1, $z1), @($x1, $y1, $z0), @($x1, $y0, $z0), @($x1, $y0, $z1)
      )
    }
    'west' {
      return @(
        @($x0, $y1, $z0), @($x0, $y1, $z1), @($x0, $y0, $z1), @($x0, $y0, $z0)
      )
    }
    'up' {
      return @(
        @($x0, $y1, $z0), @($x1, $y1, $z0), @($x1, $y1, $z1), @($x0, $y1, $z1)
      )
    }
    'down' {
      return @(
        @($x0, $y0, $z1), @($x1, $y0, $z1), @($x1, $y0, $z0), @($x0, $y0, $z0)
      )
    }
    default { throw "Unknown Blockbench face $face" }
  }
}

$bbNormals = @{
  north = @(0, 0, -1)
  south = @(0, 0, 1)
  east  = @(1, 0, 0)
  west  = @(-1, 0, 0)
  up    = @(0, 1, 0)
  down  = @(0, -1, 0)
}

# (x, y, z) -> (x, 14 - y, -z): 180 degree rotation about X into Y-down biped space.
function ConvertTo-BipedX([double]$v) { return $v }
function ConvertTo-BipedY([double]$v) { return 14.0 - $v }
function ConvertTo-BipedZ([double]$v) { return -$v }

$bbFaceOrder = @('north', 'south', 'east', 'west', 'up', 'down')
foreach ($group in $groupOrder) {
  $elements = $groupElements[$group]
  if ($elements.Count -eq 0) { continue }
  [void]$sb.Append("g $group`n")
  $gx1 = [double]::PositiveInfinity; $gy1 = [double]::PositiveInfinity; $gz1 = [double]::PositiveInfinity
  $gx2 = [double]::NegativeInfinity; $gy2 = [double]::NegativeInfinity; $gz2 = [double]::NegativeInfinity
  $gFaceCount = 0
  foreach ($element in $elements) {
    $cubeCount++
    $bx0 = [Math]::Min([double]$element.from[0], [double]$element.to[0])
    $bx1 = [Math]::Max([double]$element.from[0], [double]$element.to[0])
    $by0 = [Math]::Min([double]$element.from[1], [double]$element.to[1])
    $by1 = [Math]::Max([double]$element.from[1], [double]$element.to[1])
    $bz0 = [Math]::Min([double]$element.from[2], [double]$element.to[2])
    $bz1 = [Math]::Max([double]$element.from[2], [double]$element.to[2])
    if ($element.PSObject.Properties.Name -contains 'rotation') {
      $rot = @($element.rotation)
      if (($rot.Count -eq 3) -and (([double]$rot[0] -ne 0) -or ([double]$rot[1] -ne 0) -or ([double]$rot[2] -ne 0))) {
        throw "Rotated cube '$($element.name)' is not supported by the armor OBJ converter"
      }
    }

    foreach ($bbFace in $bbFaceOrder) {
      $face = $element.faces.$bbFace
      if ($null -eq $face -or $face.uv.Count -ne 4) {
        throw "Cube $($element.name) has no valid $bbFace face UV"
      }
      $tileIndex = -1
      if ($face.texture -is [string]) {
        if (-not $textureUuidToIndex.ContainsKey([string]$face.texture)) {
          throw "Cube $($element.name).$bbFace references unknown texture '$($face.texture)'"
        }
        $tileIndex = $textureUuidToIndex[[string]$face.texture]
      }
      else {
        $tileIndex = [int]$face.texture
      }
      if ($tileIndex -lt 0 -or $tileIndex -ge $tileCount) {
        throw "Cube $($element.name).$bbFace references unknown texture '$($face.texture)'"
      }
      $u1 = [double]$face.uv[0]; $v1 = [double]$face.uv[1]
      $u2 = [double]$face.uv[2]; $v2 = [double]$face.uv[3]
      $minU = [Math]::Min($u1, $u2); $maxU = [Math]::Max($u1, $u2)
      $minV = [Math]::Min($v1, $v2); $maxV = [Math]::Max($v1, $v2)
      if ($minU -lt -0.0001 -or $minV -lt -0.0001 -or $maxU -gt ($tileSize + 0.0001) -or $maxV -gt ($tileSize + 0.0001)) {
        throw "Cube $($element.name).$bbFace UV exceeds its ${tileSize}px tile: ($u1,$v1)..($u2,$v2)"
      }
      $col = $tileIndex % $AtlasColumns
      $row = [int][Math]::Floor($tileIndex / $AtlasColumns)
      $ax1 = $col * $tileSize + $minU
      $ax2 = $col * $tileSize + $maxU
      $ay1 = $row * $tileSize + $minV
      $ay2 = $row * $tileSize + $maxV
      $au1 = $ax1 / $atlasW; $au2 = $ax2 / $atlasW
      $av1 = 1.0 - ($ay1 / $atlasH); $av2 = 1.0 - ($ay2 / $atlasH)
      $uvs = @(
        @((Format-Num $au1), (Format-Num $av1)),
        @((Format-Num $au2), (Format-Num $av1)),
        @((Format-Num $au2), (Format-Num $av2)),
        @((Format-Num $au1), (Format-Num $av2))
      )
      foreach ($uvPair in $uvs) {
        foreach ($val in $uvPair) {
          if ([double]$val -lt -0.0001 -or [double]$val -gt 1.0001) {
            throw "Normalized UV out of range on $($element.name).$bbFace`: $val"
          }
        }
      }

      $bbCorners = Get-BbFaceCorners $bbFace $bx0 $bx1 $by0 $by1 $bz0 $bz1
      $positions = @()
      foreach ($corner in $bbCorners) {
        $px = ConvertTo-BipedX ([double]$corner[0])
        $py = ConvertTo-BipedY ([double]$corner[1])
        $pz = ConvertTo-BipedZ ([double]$corner[2])
        $positions += , @((Format-Num $px), (Format-Num $py), (Format-Num $pz))
        if ($px -lt $gx1) { $gx1 = $px }; if ($px -gt $gx2) { $gx2 = $px }
        if ($py -lt $gy1) { $gy1 = $py }; if ($py -gt $gy2) { $gy2 = $py }
        if ($pz -lt $gz1) { $gz1 = $pz }; if ($pz -gt $gz2) { $gz2 = $pz }
        if ($px -lt $minX) { $minX = $px }; if ($px -gt $maxX) { $maxX = $px }
        if ($py -lt $minY) { $minY = $py }; if ($py -gt $maxY) { $maxY = $py }
        if ($pz -lt $minZ) { $minZ = $pz }; if ($pz -gt $maxZ) { $maxZ = $pz }
      }
      $bbN = $bbNormals[$bbFace]
      $normal = @(
        (Format-Num (ConvertTo-BipedX ([double]$bbN[0]))),
        (Format-Num (ConvertTo-BipedY ([double]$bbN[1]) - 14.0)),
        (Format-Num (ConvertTo-BipedZ ([double]$bbN[2])))
      )
      Add-ObjFace $positions $uvs $normal ([ref]$vertexIndex) ([ref]$uvIndex) ([ref]$normalIndex) ([ref]$faceCount)
      $gFaceCount++
    }
  }
  $groupFaceCount[$group] = $gFaceCount
  $groupBounds[$group] = "x $(Format-Num $gx1 4)..$(Format-Num $gx2 4), y $(Format-Num $gy1 4)..$(Format-Num $gy2 4), z $(Format-Num $gz1 4)..$(Format-Num $gz2 4)"
}

[System.IO.File]::WriteAllText($OutPath, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))

"cubes: $cubeCount"
"faces: $faceCount"
"vertices: $vertexIndex"
"bounds: x $(Format-Num $minX 4)..$(Format-Num $maxX 4), y $(Format-Num $minY 4)..$(Format-Num $maxY 4), z $(Format-Num $minZ 4)..$(Format-Num $maxZ 4)"
"groups: " + (($groupOrder | ForEach-Object { "$_=$($groupElements[$_].Count) cubes/$($groupFaceCount[$_]) faces [$($groupBounds[$_])]" }) -join '; ')
"atlas: ${atlasW}x${atlasH} ($tileCount tiles of ${tileSize}px, $AtlasColumns columns)"
"wrote OBJ: $OutPath ($((Get-Item $OutPath).Length) bytes)"
"wrote atlas: $AtlasPath and $RuntimeAtlasPath"
