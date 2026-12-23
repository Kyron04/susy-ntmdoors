param(
  [string]$BbPath = (Join-Path $PSScriptRoot 'hidden_door.bbmodel'),
  [string]$OutObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\hidden_door.obj'),
  [string]$OutTextureDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\models\doors')
)

# Converts the Hidden Door Blockbench Generic Model to the mod's runtime OBJ
# plus its three 16x16 repeating textures.
#
# Coordinate conversion (Blockbench units -> door-local blocks):
#   X = -x / 16
#   Y =  y / 16
#   Z = -z / 16 - 0.25
# The 180-degree Y rotation turns Blockbench's +Z front into the mod's NORTH
# (-Z) front; shifting Z by -0.25 blocks centres the 1-block-deep frame in the
# core cell (front z = -0.5, back z = +0.5, x -0.5..0.5, y 0..2).
#
# Static/animating groups written to the OBJ:
#   Frame              - brown body: non-front faces of the four frame rails + jamb stop
#   FrameFrontTop      - static top-half frame border on the front face, UV-aligned to a 1x1 tile
#   FrameFrontBottom   - static bottom-half frame border on the front face, UV-aligned to a 1x1 tile
#   DoorFrontTop       - top-half door leaf front face (animated), UV-aligned to the same 1x1 tile
#   DoorFrontBottom    - bottom-half door leaf front face (animated), UV-aligned to the same 1x1 tile
#   Door               - dark grey subtle-noise door leaf back/edges (animated)
#   DoorHinges         - silver hinge leaf plates, barrels and pin caps (animated)
#
# The four front groups split the 1x2 dark grey front into top/bottom 1x1 tiles so the mod can
# swap each half for an assigned block texture. The back/side faces and hinge meshes keep their
# texture-pixel / 16 UVs with GL repeat wrapping, and V is flipped for ObjModel's 1 - v convention.

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$inv = [System.Globalization.CultureInfo]::InvariantCulture

$t = Get-Content -LiteralPath $BbPath -Raw | ConvertFrom-Json

# ---------------------------------------------------------------------------
# Embedded Blockbench textures -> runtime repeating PNGs
# ---------------------------------------------------------------------------
$textureSpecs = [ordered]@{
  'door_brown.png' = @{ tile = 'brown'; output = 'hidden_door.png' }
  'door_dark_grey_noise.png' = @{ tile = 'dark'; output = 'hidden_door_dark.png' }
  'door_silver.png' = @{ tile = 'silver'; output = 'hidden_door_silver.png' }
}

New-Item -ItemType Directory -Force -Path $OutTextureDir | Out-Null
$tileByUuid = @{}
foreach ($specName in $textureSpecs.Keys) {
  $spec = $textureSpecs[$specName]
  $tex = $t.textures | Where-Object { $_.name -eq $specName } | Select-Object -First 1
  if (-not $tex) { throw "Missing embedded texture $specName" }
  if (-not $tex.source -or -not $tex.source.StartsWith('data:image/png;base64,')) {
    throw "Texture $specName is not an embedded PNG data URI"
  }
  $bytes = [Convert]::FromBase64String($tex.source.Substring($tex.source.IndexOf(',') + 1))
  $stream = New-Object System.IO.MemoryStream(,$bytes)
  $bmp = New-Object System.Drawing.Bitmap($stream)
  try {
    if ($bmp.Width -ne 16 -or $bmp.Height -ne 16) {
      throw "Texture $specName must be 16x16, got $($bmp.Width)x$($bmp.Height)"
    }
  }
  finally {
    $bmp.Dispose()
    $stream.Dispose()
  }
  $outPath = Join-Path $OutTextureDir $spec.output
  [System.IO.File]::WriteAllBytes($outPath, $bytes)
  $tileByUuid[$tex.uuid] = $spec.tile
  "texture: $specName -> $($spec.output) ($($bytes.Length) bytes)"
}

# ---------------------------------------------------------------------------
# Geometry collection
# ---------------------------------------------------------------------------
$groupOrder = @('Frame', 'FrameFrontTop', 'FrameFrontBottom', 'DoorFrontTop', 'DoorFrontBottom', 'Door', 'DoorHinges')
$groupFaces = @{}
foreach ($group in $groupOrder) {
  $groupFaces[$group] = New-Object System.Collections.Generic.List[object]
}

function Get-FaceTile($face) {
  $key = [string]$face.texture
  if (-not $tileByUuid.ContainsKey($key)) { throw "Face references unknown texture UUID $key" }
  return $tileByUuid[$key]
}

function Add-DoorFace([string]$group, $positionsBb, $uvPixels, [string]$tile) {
  $positions = @()
  $uvs = @()
  foreach ($p in $positionsBb) {
    $positions += ,@(
      (-([double]$p[0] / 16.0)),
      ([double]$p[1] / 16.0),
      (-([double]$p[2] / 16.0) - 0.25)
    )
  }
  foreach ($uv in $uvPixels) {
    $uvs += ,@([double]$uv[0], [double]$uv[1])
  }
  $groupFaces[$group].Add([pscustomobject]@{ positions = $positions; uvs = $uvs; tile = $tile })
}

function Add-DoorCube($element) {
  $name = [string]$element.name
  $x0 = [Math]::Min([double]$element.from[0], [double]$element.to[0])
  $x1 = [Math]::Max([double]$element.from[0], [double]$element.to[0])
  $y0 = [Math]::Min([double]$element.from[1], [double]$element.to[1])
  $y1 = [Math]::Max([double]$element.from[1], [double]$element.to[1])
  $z0 = [Math]::Min([double]$element.from[2], [double]$element.to[2])
  $z1 = [Math]::Max([double]$element.from[2], [double]$element.to[2])

  foreach ($faceName in @('north', 'east', 'south', 'west', 'up', 'down')) {
    $face = $element.faces.$faceName
    if ($null -eq $face) { continue }
    $tile = Get-FaceTile $face
    $group = 'Frame'
    if ($name -match '^Frame_(Left|Right|Top|Bottom)$') {
      if ($faceName -eq 'south') {
        if ($tile -ne 'dark') { throw "$name south face is not dark grey noise" }
        continue
      }
      if ($tile -ne 'brown') { throw "$name $faceName face is not brown" }
    }
    elseif ($name -eq 'Frame_JambStop') {
      if ($tile -ne 'brown') { throw "$name $faceName face is not brown" }
    }
    elseif ($name -eq 'Door_Leaf') {
      if ($tile -ne 'dark') { throw "$name $faceName face is not dark grey noise" }
      if ($faceName -eq 'south') { continue }
      $group = 'Door'
    }
    elseif ($name -match '^Hinge_.*_Leaf$') {
      if ($tile -ne 'silver') { throw "$name $faceName face is not silver" }
      $group = 'DoorHinges'
    }
    else {
      throw "Unexpected cube element $name"
    }

    $uv = $face.uv
    $uvs = @(
      @([double]$uv[0], [double]$uv[1]),
      @([double]$uv[2], [double]$uv[1]),
      @([double]$uv[2], [double]$uv[3]),
      @([double]$uv[0], [double]$uv[3])
    )
    switch ($faceName) {
      'south' {
        $positions = @(
          @($x0, $y0, $z1), @($x1, $y0, $z1), @($x1, $y1, $z1), @($x0, $y1, $z1)
        )
      }
      'north' {
        $positions = @(
          @($x1, $y0, $z0), @($x0, $y0, $z0), @($x0, $y1, $z0), @($x1, $y1, $z0)
        )
      }
      'east' {
        $positions = @(
          @($x1, $y0, $z1), @($x1, $y0, $z0), @($x1, $y1, $z0), @($x1, $y1, $z1)
        )
      }
      'west' {
        $positions = @(
          @($x0, $y0, $z0), @($x0, $y0, $z1), @($x0, $y1, $z1), @($x0, $y1, $z0)
        )
      }
      'up' {
        $positions = @(
          @($x0, $y1, $z1), @($x1, $y1, $z1), @($x1, $y1, $z0), @($x0, $y1, $z0)
        )
      }
      'down' {
        $positions = @(
          @($x0, $y0, $z0), @($x1, $y0, $z0), @($x1, $y0, $z1), @($x0, $y0, $z1)
        )
      }
    }
    Add-DoorFace $group $positions $uvs $tile
  }
}

function Add-DoorMesh($element) {
  if ([string]$element.name -notmatch '^Hinge_') {
    throw "Unexpected mesh element $($element.name)"
  }
  foreach ($faceProperty in $element.faces.PSObject.Properties) {
    $face = $faceProperty.Value
    $keys = @($face.vertices)
    if ($keys.Count -lt 3) { continue }
    $tile = Get-FaceTile $face
    if ($tile -ne 'silver') {
      throw "$($element.name) face $($faceProperty.Name) is not silver"
    }
    $positions = @()
    $uvs = @()
    foreach ($key in $keys) {
      $pos = $element.vertices.$key
      $uv = $face.uv.$key
      if ($null -eq $pos -or $null -eq $uv) {
        throw "$($element.name) face $($faceProperty.Name) has no vertex or UV for $key"
      }
      $positions += ,@([double]$pos[0], [double]$pos[1], [double]$pos[2])
      $uvs += ,@([double]$uv[0], [double]$uv[1])
    }
    Add-DoorFace 'DoorHinges' $positions $uvs $tile
  }
}

foreach ($element in $t.elements) {
  $properties = $element.PSObject.Properties.Name
  if ($properties -contains 'from' -and $properties -contains 'to') {
    Add-DoorCube $element
  }
  else {
    Add-DoorMesh $element
  }
}

# ---------------------------------------------------------------------------
# Front face top/bottom tiles (frame border strips + moving door leaf front)
# ---------------------------------------------------------------------------
function Add-DoorLocalFace([string]$group, $positions, $uvPixels, [string]$tile) {
  $uvs = @()
  foreach ($uv in $uvPixels) {
    $uvs += ,@([double]$uv[0], [double]$uv[1])
  }
  $groupFaces[$group].Add([pscustomobject]@{ positions = $positions; uvs = $uvs; tile = $tile })
}

# Adds a front-plane (-Z) rectangle with UVs mapped across the full 1x1 half tile:
# U = 0.5 - X (viewer's left is +X), V = halfTop - Y (0 at the top of the half).
function Add-FrontRect([string]$group, [double]$x0, [double]$y0, [double]$x1, [double]$y1,
                       [double]$halfBottom, [double]$halfTop, [string]$tile) {
  $z = -0.5
  $positions = @(
    @($x1, $y0, $z), @($x0, $y0, $z), @($x0, $y1, $z), @($x1, $y1, $z)
  )
  $uvPixels = @(
    @(((0.5 - $x1) * 16.0), (($halfTop - $y0) * 16.0)),
    @(((0.5 - $x0) * 16.0), (($halfTop - $y0) * 16.0)),
    @(((0.5 - $x0) * 16.0), (($halfTop - $y1) * 16.0)),
    @(((0.5 - $x1) * 16.0), (($halfTop - $y1) * 16.0))
  )
  Add-DoorLocalFace $group $positions $uvPixels $tile
}

# Top half: top rail + upper side-rail strips; door leaf front interior.
Add-FrontRect 'FrameFrontTop' (-0.5) (1.9375) (0.5) (2.0) 1.0 2.0 'dark'
Add-FrontRect 'FrameFrontTop' (-0.5) (1.0) (-0.4375) (1.9375) 1.0 2.0 'dark'
Add-FrontRect 'FrameFrontTop' (0.4375) (1.0) (0.5) (1.9375) 1.0 2.0 'dark'
Add-FrontRect 'DoorFrontTop' (-0.4375) (1.0) (0.4375) (1.9375) 1.0 2.0 'dark'

# Bottom half: bottom rail + lower side-rail strips; door leaf front interior.
Add-FrontRect 'FrameFrontBottom' (-0.5) (0.0) (0.5) (0.0625) 0.0 1.0 'dark'
Add-FrontRect 'FrameFrontBottom' (-0.5) (0.0625) (-0.4375) (1.0) 0.0 1.0 'dark'
Add-FrontRect 'FrameFrontBottom' (0.4375) (0.0625) (0.5) (1.0) 0.0 1.0 'dark'
Add-FrontRect 'DoorFrontBottom' (-0.4375) (0.0625) (0.4375) (1.0) 0.0 1.0 'dark'

# ---------------------------------------------------------------------------
# Write the runtime OBJ
# ---------------------------------------------------------------------------
$sb = New-Object System.Text.StringBuilder
[void]$sb.Append("# Hidden Door - generated from $(Split-Path -Path $BbPath -Leaf)`n")
[void]$sb.Append("# Blockbench units / 16, rotated 180 degrees about Y, Z shifted -0.25 blocks to centre the 1-deep frame`n")
[void]$sb.Append("# Door-local space: origin bottom-centre of core, +X right, +Y up, +Z behind, front faces NORTH (-Z)`n")
[void]$sb.Append("# UV V flipped for ObjModel; 16 px/block repeating textures`n")

$vertexIndex = 0
$faceCount = 0
$vertexMap = New-Object 'System.Collections.Generic.Dictionary[string,int]'

foreach ($group in $groupOrder) {
  $faces = $groupFaces[$group]
  if ($faces.Count -eq 0) { throw "Group $group has no faces" }
  [void]$sb.Append("g $group`n")
  foreach ($face in $faces) {
    $tokens = @()
    for ($i = 0; $i -lt $face.positions.Count; $i++) {
      $pos = $face.positions[$i]
      $uv = $face.uvs[$i]
      $mx = [double]$pos[0]
      $my = [double]$pos[1]
      $mz = [double]$pos[2]
      $u = [double]$uv[0] / 16.0
      $v = 1.0 - ([double]$uv[1] / 16.0)
      $signature = $group + '|' +
        $mx.ToString('0.#####', $inv) + '|' + $my.ToString('0.#####', $inv) + '|' +
        $mz.ToString('0.#####', $inv) + '|' +
        $u.ToString('0.#####', $inv) + '|' + $v.ToString('0.#####', $inv)
      $index = 0
      if (-not $vertexMap.TryGetValue($signature, [ref]$index)) {
        $vertexIndex++
        $index = $vertexIndex
        $vertexMap.Add($signature, $index)
        [void]$sb.Append('v ' + $mx.ToString('0.######', $inv) + ' ' +
          $my.ToString('0.######', $inv) + ' ' + $mz.ToString('0.######', $inv) + "`n")
        [void]$sb.Append('vt ' + $u.ToString('0.######', $inv) + ' ' +
          $v.ToString('0.######', $inv) + "`n")
      }
      $tokens += ('' + $index + '/' + $index)
    }
    [void]$sb.Append('f ' + ($tokens -join ' ') + "`n")
    $faceCount++
  }
}

$outDir = Split-Path -Path $OutObj -Parent
if ($outDir -and -not (Test-Path $outDir)) { New-Item -ItemType Directory -Force -Path $outDir | Out-Null }
[System.IO.File]::WriteAllText($OutObj, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))

"wrote $OutObj"
"vertices: $vertexIndex, faces: $faceCount, groups: $($groupOrder -join ', '), size: $((Get-Item $OutObj).Length) bytes"
