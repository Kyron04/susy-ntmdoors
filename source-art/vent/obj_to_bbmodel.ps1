param(
  [string]$ObjPath = (Join-Path $PSScriptRoot 'vent_template.obj'),
  [string]$OutPath = (Join-Path $PSScriptRoot 'vent_template.bbmodel'),
  [string]$TextureDir = (Join-Path $PSScriptRoot 'textures')
)

# Converts the crude vent hatch OBJ into a Blockbench 5 Generic Model project.
# 1 block = 16 Blockbench units. The vent stays wall-mounted at z = 0 with +Z front.
# - Frame, lips, stiles, rails, latch keeper and louvers become native editable cubes.
# - The four cylindrical hinge pieces become flat-shaded mesh elements.
# - Louvers use the source 0.32 rad X tilt (18.3346 degrees) around their centre.
# - Outliner groups: Vent_Frame and Vent_Grille (grille pivot at -6.96, 8, 1.76 units).

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$inv = [System.Globalization.CultureInfo]::InvariantCulture
$TextureSize = 16
$UvScale = $TextureSize / 16.0

function Round-Num([double]$value, [int]$digits = 4) {
  $r = [Math]::Round($value, $digits, [MidpointRounding]::AwayFromZero)
  if ([Math]::Abs($r) -lt 1e-9) { $r = 0.0 }
  return $r
}

function PixelNoise([int]$x, [int]$y, [int]$seed) {
  [int64]$n = ([int64]$x * 374761393 + [int64]$y * 668265263 + [int64]$seed * 1442695041) % 2147483647
  if ($n -lt 0) { $n = -$n }
  $n = (($n -bxor ($n -shr 13)) * 1103515245 + 12345) % 2147483648
  if ($n -lt 0) { $n = -$n }
  return (($n % 1000) / 1000.0)
}

if (-not (Test-Path -LiteralPath $ObjPath)) { throw "Missing OBJ: $ObjPath" }
New-Item -ItemType Directory -Force -Path $TextureDir | Out-Null

# ---------------------------------------------------------------------------
# Embedded vent textures: flat grey grille, dark matte housing, light grey hinges
# ---------------------------------------------------------------------------
$textureSpecs = [ordered]@{
  SteelDark  = @{ file = 'vent_frame.png';  kind = 'frame';  r = 52;  g = 56;  b = 60;  seed = 11 }
  Steel      = @{ file = 'vent_grille.png'; kind = 'flat';   r = 138; g = 138; b = 138; seed = 23 }
  SteelLight = @{ file = 'vent_hinge.png';  kind = 'flat';   r = 152; g = 154; b = 156; seed = 37 }
}
$textureUuid = @{}
$textureEntries = @()
foreach ($matName in $textureSpecs.Keys) {
  $spec = $textureSpecs[$matName]
  $bmp = New-Object System.Drawing.Bitmap $TextureSize, $TextureSize
  try {
    for ($y = 0; $y -lt $TextureSize; $y++) {
      for ($x = 0; $x -lt $TextureSize; $x++) {
        if ($spec.kind -eq 'frame') {
          # Matte dark coated-metal housing: faint vertical brushing and a soft bevel.
          $column = (PixelNoise $x 0 ($spec.seed + 3)) - 0.5
          $fine = (PixelNoise $x $y $spec.seed) - 0.5
          $delta = $column * 6.0 + $fine * 2.0
          if ($y -eq 0) { $delta += 4.0 }
          if ($y -eq ($TextureSize - 1)) { $delta -= 4.0 }
          if ($x -eq 0) { $delta += 2.0 }
          if ($x -eq ($TextureSize - 1)) { $delta -= 2.0 }
          $r = [Math]::Max(0, [Math]::Min(255, [int][Math]::Round($spec.r + $delta)))
          $g = [Math]::Max(0, [Math]::Min(255, [int][Math]::Round($spec.g + $delta)))
          $b = [Math]::Max(0, [Math]::Min(255, [int][Math]::Round($spec.b + $delta)))
        } else {
          # Flat grey grille and hinge metal, with no grain or dust noise.
          $r = $spec.r
          $g = $spec.g
          $b = $spec.b
        }
        $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($r, $g, $b))
      }
    }
    $pngPath = Join-Path $TextureDir $spec.file
    $bmp.Save($pngPath, [System.Drawing.Imaging.ImageFormat]::Png)
  }
  finally {
    $bmp.Dispose()
  }
  $uuid = ([guid]::NewGuid()).ToString()
  $textureUuid[$matName] = $uuid
  $b64 = [Convert]::ToBase64String([System.IO.File]::ReadAllBytes($pngPath))
  $textureEntries += [ordered]@{
    name = $spec.file
    path = ''
    folder = ''
    namespace = ''
    id = '0'
    group = ''
    scope = 0
    width = $TextureSize
    height = $TextureSize
    uv_width = $TextureSize
    uv_height = $TextureSize
    particle = $false
    use_as_default = ($matName -eq 'Steel')
    layers_enabled = $false
    sync_to_project = ''
    file_format = 'png'
    render_mode = 'default'
    render_sides = 'auto'
    wrap_mode = 'repeat'
    pbr_channel = 'color'
    fps = 7
    force_translucent = $false
    frame_time = 1
    frame_order_type = 'loop'
    frame_order = ''
    frame_interpolate = $false
    visible = $true
    internal = $true
    saved = $false
    uuid = $uuid
    relative_path = ''
    source = 'data:image/png;base64,' + $b64
  }
}

# ---------------------------------------------------------------------------
# Parse the workshop OBJ
# ---------------------------------------------------------------------------
$verts = New-Object System.Collections.Generic.List[object]
$objects = New-Object System.Collections.Generic.List[object]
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
  elseif ($line -match '^o\s+(.+)$') {
    $current = [pscustomobject]@{
      name = $matches[1].Trim()
      material = $null
      faces = (New-Object System.Collections.Generic.List[object])
    }
    $objects.Add($current)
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
    if ($indices.Count -ne 3) { throw "$($current.name): expected triangles, got $($indices.Count) vertices" }
    $current.faces.Add([int[]]@($indices[0], $indices[1], $indices[2]))
  }
}

$faceNames = @('north', 'east', 'south', 'west', 'up', 'down')
$groupChildren = [ordered]@{
  Vent_Frame = New-Object System.Collections.Generic.List[string]
  Vent_Grille = New-Object System.Collections.Generic.List[string]
}
$elements = @()
$cubeCount = 0
$meshCount = 0
$louverRotation = Round-Num (0.32 * 180.0 / [Math]::PI) 4

function Get-CubeFaceUv([string]$faceName, [double[]]$from, [double[]]$to) {
  switch ($faceName) {
    'north' { $w = $to[0] - $from[0]; $h = $to[1] - $from[1] }
    'south' { $w = $to[0] - $from[0]; $h = $to[1] - $from[1] }
    'east'  { $w = $to[2] - $from[2]; $h = $to[1] - $from[1] }
    'west'  { $w = $to[2] - $from[2]; $h = $to[1] - $from[1] }
    'up'    { $w = $to[0] - $from[0]; $h = $to[2] - $from[2] }
    'down'  { $w = $to[0] - $from[0]; $h = $to[2] - $from[2] }
    default { throw "Unknown cube face: $faceName" }
  }
  return @(0, 0, (Round-Num ($w * $UvScale) 3), (Round-Num ($h * $UvScale) 3))
}

function New-CubeElement([string]$name, [double[]]$from, [double[]]$to,
                        [double[]]$origin, [double[]]$rotation, [string]$matName) {
  if (-not $textureUuid.ContainsKey($matName)) {
    throw "$name`: unknown material '$matName'"
  }
  $tex = $textureUuid[$matName]
  $faces = [ordered]@{}
  foreach ($f in $faceNames) {
    $faces[$f] = [ordered]@{
      uv = @(Get-CubeFaceUv $f $from $to)
      texture = $tex
    }
  }
  return [ordered]@{
    name = $name
    box_uv = $false
    rescale = $false
    locked = $false
    light_emission = 0
    render_order = 'default'
    allow_mirror_modeling = $true
    from = @($from[0], $from[1], $from[2])
    to = @($to[0], $to[1], $to[2])
    autouv = 0
    color = 0
    origin = @($origin[0], $origin[1], $origin[2])
    rotation = @($rotation[0], $rotation[1], $rotation[2])
    faces = $faces
    type = 'cube'
    uuid = ([guid]::NewGuid()).ToString()
    export = $true
  }
}

function Get-ObjectPoints($obj) {
  $byVertex = @{}
  $coords = New-Object System.Collections.Generic.List[object]
  $sigToKey = @{}
  foreach ($tri in $obj.faces) {
    foreach ($vi in $tri) {
      if ($byVertex.ContainsKey($vi)) { continue }
      $v = $verts[$vi]
      $wx = Round-Num ($v[0] * 16.0)
      $wy = Round-Num ($v[1] * 16.0)
      $wz = Round-Num ($v[2] * 16.0)
      $sig = $wx.ToString('0.####', $inv) + ',' + $wy.ToString('0.####', $inv) + ',' + $wz.ToString('0.####', $inv)
      if ($sigToKey.ContainsKey($sig)) {
        $byVertex[$vi] = $sigToKey[$sig]
      }
      else {
        $key = 'p' + $coords.Count
        $sigToKey[$sig] = $key
        $byVertex[$vi] = $key
        $coords.Add([pscustomobject]@{ key = $key; x = $wx; y = $wy; z = $wz })
      }
    }
  }
  return [pscustomobject]@{ byVertex = $byVertex; coords = $coords }
}

foreach ($obj in $objects) {
  if ($obj.faces.Count -eq 0) { continue }
  $isHinge = ($obj.name -match 'Hinge')
  $isLouver = ($obj.name -match '^Vent_Grille_Louver_')
  $groupName = if ($obj.name.StartsWith('Vent_Grille_')) { 'Vent_Grille' } else { 'Vent_Frame' }

  if ($isHinge) {
    if ($obj.faces.Count -ne 48) {
      throw "$($obj.name): expected 12-sided cylinder mesh (48 triangles), got $($obj.faces.Count)"
    }
    $pointData = Get-ObjectPoints $obj
    $pointIndex = $pointData.byVertex
    $verticesJson = [ordered]@{}
    $uvMap = @{}
    # Map the cylinder side at 1:1 texel density: circumference and height in units.
    $sumX = 0.0; $sumZ = 0.0; $minY = [double]::PositiveInfinity
    foreach ($pt in $pointData.coords) {
      $sumX += $pt.x; $sumZ += $pt.z
      if ($pt.y -lt $minY) { $minY = $pt.y }
    }
    $centerX = $sumX / [Math]::Max(1, $pointData.coords.Count)
    $centerZ = $sumZ / [Math]::Max(1, $pointData.coords.Count)
    $maxRadius = 0.0
    foreach ($pt in $pointData.coords) {
      $dx = $pt.x - $centerX; $dz = $pt.z - $centerZ
      $rad = [Math]::Sqrt($dx * $dx + $dz * $dz)
      if ($rad -gt $maxRadius) { $maxRadius = $rad }
    }
    $circumference = 2.0 * [Math]::PI * $maxRadius
    foreach ($pt in $pointData.coords) {
      $key = $pt.key
      $verticesJson[$key] = @($pt.x, $pt.y, $pt.z)
      $angle = [Math]::Atan2($pt.z - $centerZ, $pt.x - $centerX) + [Math]::PI
      $uvMap[$key] = @(
        (Round-Num ($angle / (2.0 * [Math]::PI) * $circumference * $UvScale) 3),
        (Round-Num (($pt.y - $minY) * $UvScale) 3)
      )
    }
    $facesJson = [ordered]@{}
    $fi = 0
    foreach ($tri in $obj.faces) {
      $keys = @($pointIndex[$tri[0]], $pointIndex[$tri[1]], $pointIndex[$tri[2]])
      $uvJson = [ordered]@{}
      foreach ($key in $keys) { $uvJson[$key] = $uvMap[$key] }
      $facesJson['f' + $fi] = [ordered]@{
        vertices = $keys
        uv = $uvJson
        texture = $textureUuid[$obj.material]
      }
      $fi++
    }
    $mesh = [ordered]@{
      name = $obj.name
      type = 'mesh'
      uuid = ([guid]::NewGuid()).ToString()
      origin = @(0, 0, 0)
      rotation = @(0, 0, 0)
      shading = 'flat'
      visibility = $true
      export = $true
      locked = $false
      render_order = 'default'
      color = 0
      vertices = $verticesJson
      faces = $facesJson
    }
    $elements += $mesh
    $groupChildren[$groupName].Add($mesh.uuid)
    $meshCount++
    continue
  }

  if ($obj.faces.Count -ne 12) {
    throw "$($obj.name): expected 12 triangles for a cuboid, got $($obj.faces.Count)"
  }
  $pointData = Get-ObjectPoints $obj
  if ($pointData.coords.Count -ne 8) {
    throw "$($obj.name): expected 8 corners, got $($pointData.coords.Count)"
  }

  if ($isLouver) {
    # Source louver: 0.824 x 0.018 x 0.042 blocks, rotated +0.32 rad around local X.
    $minX = [double]::PositiveInfinity; $minY = [double]::PositiveInfinity; $minZ = [double]::PositiveInfinity
    $maxX = [double]::NegativeInfinity; $maxY = [double]::NegativeInfinity; $maxZ = [double]::NegativeInfinity
    foreach ($pt in $pointData.coords) {
      $x = $pt.x; $y = $pt.y; $z = $pt.z
      if ($x -lt $minX) { $minX = $x }; if ($x -gt $maxX) { $maxX = $x }
      if ($y -lt $minY) { $minY = $y }; if ($y -gt $maxY) { $maxY = $y }
      if ($z -lt $minZ) { $minZ = $z }; if ($z -gt $maxZ) { $maxZ = $z }
    }
    $cx = ($minX + $maxX) / 2.0
    $cy = ($minY + $maxY) / 2.0
    $cz = ($minZ + $maxZ) / 2.0
    $halfX = 0.824 * 16.0 / 2.0
    $halfY = 0.018 * 16.0 / 2.0
    $halfZ = 0.042 * 16.0 / 2.0
    $element = New-CubeElement $obj.name `
      @((Round-Num ($cx - $halfX)), (Round-Num ($cy - $halfY)), (Round-Num ($cz - $halfZ))) `
      @((Round-Num ($cx + $halfX)), (Round-Num ($cy + $halfY)), (Round-Num ($cz + $halfZ))) `
      @((Round-Num $cx), (Round-Num $cy), (Round-Num $cz)) `
      @($louverRotation, 0, 0) $obj.material
  }
  else {
    $minX = [double]::PositiveInfinity; $minY = [double]::PositiveInfinity; $minZ = [double]::PositiveInfinity
    $maxX = [double]::NegativeInfinity; $maxY = [double]::NegativeInfinity; $maxZ = [double]::NegativeInfinity
    foreach ($pt in $pointData.coords) {
      $x = $pt.x; $y = $pt.y; $z = $pt.z
      if ($x -lt $minX) { $minX = $x }; if ($x -gt $maxX) { $maxX = $x }
      if ($y -lt $minY) { $minY = $y }; if ($y -gt $maxY) { $maxY = $y }
      if ($z -lt $minZ) { $minZ = $z }; if ($z -gt $maxZ) { $maxZ = $z }
    }
    $from = @((Round-Num $minX), (Round-Num $minY), (Round-Num $minZ))
    $to = @((Round-Num $maxX), (Round-Num $maxY), (Round-Num $maxZ))
    $origin = @(
      (Round-Num (($minX + $maxX) / 2.0)),
      (Round-Num (($minY + $maxY) / 2.0)),
      (Round-Num (($minZ + $maxZ) / 2.0))
    )
    $element = New-CubeElement $obj.name $from $to $origin @(0, 0, 0) $obj.material
  }
  $elements += $element
  $groupChildren[$groupName].Add($element.uuid)
  $cubeCount++
}

if ($cubeCount -ne 20 -or $meshCount -ne 4 -or $elements.Count -ne 24) {
  throw "Unexpected conversion counts: cubes=$cubeCount meshes=$meshCount total=$($elements.Count)"
}

# ---------------------------------------------------------------------------
# Groups and outliner
# ---------------------------------------------------------------------------
function New-Group([string]$name, [double[]]$origin, $children) {
  return [ordered]@{
    name = $name
    uuid = ([guid]::NewGuid()).ToString()
    export = $true
    locked = $false
    scope = 0
    selected = $false
    visibility = $true
    _static = [ordered]@{ properties = [ordered]@{}; temp_data = [ordered]@{} }
    origin = $origin
    rotation = @(0, 0, 0)
    color = 0
    children = @($children)
    reset = $false
    shade = $true
    mirror_uv = $false
    autouv = 0
    isOpen = $true
    primary_selected = $false
  }
}

$frameGroup = New-Group 'Vent_Frame' @(0, 8, 0) @($groupChildren['Vent_Frame'])
$grilleGroup = New-Group 'Vent_Grille' @(-6.96, 8, 1.76) @($groupChildren['Vent_Grille'])
$groups = @($frameGroup, $grilleGroup)
$outliner = @(
  [ordered]@{ uuid = $frameGroup.uuid; isOpen = $true; children = @($groupChildren['Vent_Frame']) },
  [ordered]@{ uuid = $grilleGroup.uuid; isOpen = $true; children = @($groupChildren['Vent_Grille']) }
)

$doc = [ordered]@{
  meta = [ordered]@{ format_version = '5.0'; model_format = 'free'; box_uv = $false }
  name = 'vent_template'
  model_identifier = 'ntmdoors_vent_template'
  visible_box = @(1, 1, 1)
  variable_placeholders = ''
  variable_placeholder_buttons = @()
  resolution = [ordered]@{ width = $TextureSize; height = $TextureSize }
  elements = @($elements)
  groups = $groups
  outliner = $outliner
  textures = @($textureEntries)
  animations = @()
}

$json = $doc | ConvertTo-Json -Depth 30 -Compress
[System.IO.File]::WriteAllText($OutPath, $json, (New-Object System.Text.UTF8Encoding($false)))

"source objects: $($objects.Count) ($(($objects | ForEach-Object { $_.faces.Count } | Measure-Object -Sum).Sum) triangles)"
"elements: $($elements.Count) ($cubeCount cubes, $meshCount hinge meshes)"
"groups: Vent_Frame, Vent_Grille pivot @ (-6.96, 8, 1.76)"
"textures: $($textureEntries.Count) embedded ${TextureSize}x${TextureSize} vent tiles"
"louver tilt: $louverRotation deg X"
"size: $((Get-Item -LiteralPath $OutPath).Length) bytes"
$OutPath
