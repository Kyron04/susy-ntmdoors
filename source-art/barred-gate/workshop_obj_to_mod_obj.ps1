param(
  [string]$ObjPath = (Join-Path $PSScriptRoot 'prison_door.obj'),
  [string]$MainTexture = (Join-Path $PSScriptRoot 'barred_gate.png'),
  [string]$KeyholeTexture = (Join-Path $PSScriptRoot 'barred_gate_keyhole.png'),
  [string]$OutObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\barred_gate.obj'),
  [string]$OutTextureDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\models\doors')
)

# Converts the closed-pose workshop OBJ export of the Barred Gate model (also
# embedded in barred_gate.bbmodel) into the mod's runtime OBJ and 16x16
# repeating textures.
#
# Coordinate conversion (workshop blocks -> door-local blocks):
#   X = -x
#   Y =  y
#   Z = -z
# The 180-degree Y rotation turns the preview's +Z front into the mod's NORTH
# (-Z) front, so the left-side preview hinge (-0.453125, 0, 0) becomes the
# door-local right-side pivot (+0.453125, 0, 0). The hinge barrels are centred
# on the leaf panel plane, and the raw OBJ keeps the preview model centred
# around z = 0 with no model offset, so closed gates share the same depth plane
# as the Barred Fence pieces and the leaf spins in place on its hinge axis.
#
# Runtime OBJ groups:
#   Leaf     - every PrisonBlack object (frame, bars, plate, bolts, hinges)
#   Keyhole  - the four Black material objects (recessed round tops + slots)
# Both groups are animated by the same 90-degree Y hinge rotation; Keyhole gets
# its own solid near-black texture through DoorDecl.partTexture(...).
#
# UVs are converted from preview block-space planar projection (16 px/block
# repeating) with V flipped for ObjModel's 1 - v convention.

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$inv = [System.Globalization.CultureInfo]::InvariantCulture

function Format-Num([double]$value, [string]$format) {
  if ([Math]::Abs($value) -lt 1e-9) { $value = 0.0 }
  return $value.ToString($format, $inv)
}

function Assert-Texture([string]$path, [string]$label) {
  if (-not (Test-Path -LiteralPath $path)) { throw "Missing $label texture: $path" }
  $bmp = New-Object System.Drawing.Bitmap($path)
  try {
    if ($bmp.Width -ne 16 -or $bmp.Height -ne 16) {
      throw "$label texture must be 16x16, got $($bmp.Width)x$($bmp.Height)"
    }
  }
  finally {
    $bmp.Dispose()
  }
}

# ---------------------------------------------------------------------------
# Source textures -> runtime repeating PNGs
# ---------------------------------------------------------------------------
if (-not (Test-Path -LiteralPath $KeyholeTexture)) {
  $keyholeBmp = New-Object System.Drawing.Bitmap(16, 16, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  try {
    for ($y = 0; $y -lt 16; $y++) {
      for ($x = 0; $x -lt 16; $x++) {
        $keyholeBmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, 7, 9, 12))
      }
    }
    $keyholeBmp.Save($KeyholeTexture, [System.Drawing.Imaging.ImageFormat]::Png)
  }
  finally {
    $keyholeBmp.Dispose()
  }
}

Assert-Texture $MainTexture 'main'
Assert-Texture $KeyholeTexture 'keyhole'

# The keyhole map must be the uniform preview Black material colour #07090c.
$keyholeCheck = New-Object System.Drawing.Bitmap($KeyholeTexture)
try {
  for ($y = 0; $y -lt 16; $y++) {
    for ($x = 0; $x -lt 16; $x++) {
      $c = $keyholeCheck.GetPixel($x, $y)
      if ($c.R -ne 7 -or $c.G -ne 9 -or $c.B -ne 12 -or $c.A -ne 255) {
        throw "Keyhole texture pixel ($x,$y) is $($c.R),$($c.G),$($c.B),$($c.A); expected opaque 7,9,12"
      }
    }
  }
}
finally {
  $keyholeCheck.Dispose()
}

New-Item -ItemType Directory -Force -Path $OutTextureDir | Out-Null
$outMainTexture = Join-Path $OutTextureDir 'barred_gate.png'
$outKeyholeTexture = Join-Path $OutTextureDir 'barred_gate_keyhole.png'
Copy-Item -LiteralPath $MainTexture -Destination $outMainTexture -Force
Copy-Item -LiteralPath $KeyholeTexture -Destination $outKeyholeTexture -Force

# ---------------------------------------------------------------------------
# Parse the closed-pose workshop OBJ export
# ---------------------------------------------------------------------------
if (-not (Test-Path -LiteralPath $ObjPath)) { throw "Missing workshop OBJ: $ObjPath" }
$rawLines = [System.IO.File]::ReadAllLines($ObjPath)

$verts = New-Object System.Collections.Generic.List[object]
$uvs = New-Object System.Collections.Generic.List[object]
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
  elseif ($line -match '^vt\s+') {
    $p = $line -split '\s+'
    $uvs.Add([double[]]@(
      [double]::Parse($p[1], $inv),
      [double]::Parse($p[2], $inv)
    ))
  }
  elseif ($line -match '^vn\s+') {
    continue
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
    if ($null -eq $current) { throw 'usemtl before first object' }
    $current.material = $matches[1].Trim()
  }
  elseif ($line -match '^f\s+') {
    if ($null -eq $current) { throw 'face before first object' }
    $tokens = @($line -split '\s+' | Select-Object -Skip 1)
    if ($tokens.Count -lt 3) { throw "Face in $($current.name) has fewer than 3 vertices" }
    $vi = New-Object System.Collections.Generic.List[int]
    $ti = New-Object System.Collections.Generic.List[int]
    foreach ($token in $tokens) {
      if ($token -notmatch '^(\d+)/(\d+)(?:/\d+)?$') {
        throw "Unexpected face token '$token' in $($current.name)"
      }
      $vIndex = [int]$matches[1] - 1
      $tIndex = [int]$matches[2] - 1
      if ($vIndex -lt 0 -or $vIndex -ge $verts.Count) { throw "Vertex index out of range in $($current.name)" }
      if ($tIndex -lt 0 -or $tIndex -ge $uvs.Count) { throw "UV index out of range in $($current.name)" }
      $vi.Add($vIndex)
      $ti.Add($tIndex)
    }
    $current.faces.Add([pscustomobject]@{ v = @($vi); vt = @($ti) })
  }
}

$objects = @{}
foreach ($g in $objectList) {
  if ($objects.ContainsKey($g.name)) { throw "Duplicate OBJ object name: $($g.name)" }
  $objects[$g.name] = $g
}

$specs = @(
  @{ name = 'Frame_Left';               group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Frame_Right_Lower';        group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Frame_Right_Upper';        group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Frame_Top';                group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Frame_Bottom';             group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Bar_Vertical_L';           group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Bar_Vertical_C';           group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Bar_Vertical_R_Lower';     group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Bar_Vertical_R_Upper';     group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Bar_Cross_Lower';          group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Bar_Cross_Middle';         group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Bar_Cross_Upper';          group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Plate_Core';               group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Plate_Front_Left';         group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Plate_Front_Right';        group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Plate_Front_Bottom';       group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Plate_Front_Top';          group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Plate_Back_Left';          group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Plate_Back_Right';         group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Plate_Back_Bottom';        group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Plate_Back_Top';           group = 'Leaf';    material = 'PrisonBlack'; tris = 12 },
  @{ name = 'Plate_Bolt_TL';            group = 'Leaf';    material = 'PrisonBlack'; tris = 48 },
  @{ name = 'Plate_Bolt_TR';            group = 'Leaf';    material = 'PrisonBlack'; tris = 48 },
  @{ name = 'Plate_Bolt_BL';            group = 'Leaf';    material = 'PrisonBlack'; tris = 48 },
  @{ name = 'Plate_Bolt_BR';            group = 'Leaf';    material = 'PrisonBlack'; tris = 48 },
  @{ name = 'Plate_Keyhole_Front_Top';  group = 'Keyhole'; material = 'Black';       tris = 64 },
  @{ name = 'Plate_Keyhole_Front_Slot'; group = 'Keyhole'; material = 'Black';       tris = 12 },
  @{ name = 'Plate_Keyhole_Back_Top';   group = 'Keyhole'; material = 'Black';       tris = 64 },
  @{ name = 'Plate_Keyhole_Back_Slot';  group = 'Keyhole'; material = 'Black';       tris = 12 },
  @{ name = 'Hinge_Upper_Barrel';       group = 'Leaf';    material = 'PrisonBlack'; tris = 64 },
  @{ name = 'Hinge_Lower_Barrel';       group = 'Leaf';    material = 'PrisonBlack'; tris = 64 }
)

if ($specs.Count -ne 31) { throw "Expected 31 object specs, got $($specs.Count)" }
if ($objects.Count -ne $specs.Count) {
  throw "Expected $($specs.Count) OBJ objects, got $($objects.Count)"
}
foreach ($spec in $specs) {
  if (-not $objects.ContainsKey($spec.name)) { throw "Missing expected OBJ object: $($spec.name)" }
  $g = $objects[$spec.name]
  if ($g.material -ne $spec.material) {
    throw "$($spec.name): expected material $($spec.material), got $($g.material)"
  }
  $triCount = 0
  foreach ($face in $g.faces) { $triCount += ($face.v.Count - 2) }
  if ($triCount -ne $spec.tris) {
    throw "$($spec.name): expected $($spec.tris) triangles, got $triCount"
  }
}

# ---------------------------------------------------------------------------
# Convert to door-local space and collapse into Leaf / Keyhole groups
# ---------------------------------------------------------------------------
$vertexIndex = 0
$triCountTotal = 0
$vertexMap = New-Object 'System.Collections.Generic.Dictionary[string,int]'
$bounds = @{}
$groupOrder = @('Leaf', 'Keyhole')
$groupObjects = @{}
foreach ($group in $groupOrder) {
  $groupObjects[$group] = New-Object System.Collections.Generic.List[string]
  $bounds[$group] = @{
    minX = [double]::PositiveInfinity; minY = [double]::PositiveInfinity; minZ = [double]::PositiveInfinity
    maxX = [double]::NegativeInfinity; maxY = [double]::NegativeInfinity; maxZ = [double]::NegativeInfinity
  }
}
foreach ($spec in $specs) {
  $groupObjects[$spec.group].Add($spec.name)
}

$sb = New-Object System.Text.StringBuilder
[void]$sb.Append("# Barred Gate - generated from prison_door.obj (closed-pose workshop export of barred_gate.bbmodel)`n")
[void]$sb.Append("# Preview blocks rotated 180 degrees about Y (X = -x, Y = y, Z = -z); door-local space, front faces NORTH (-Z)`n")
[void]$sb.Append("# Origin bottom-centre of core cell, +X right, +Y up, +Z behind; hinge pivot (0.453125, 0, 0) in the panel plane`n")
[void]$sb.Append("# No model offset: the raw OBJ is centred on the cell like the Barred Fence pieces`n")
[void]$sb.Append("# Raw model bounds: x -0.5..0.5, y 0..2, z -0.046875..0.046875; UV V flipped for ObjModel; 16 px/block repeating`n")

foreach ($group in $groupOrder) {
  [void]$sb.Append("g $group`n")
  foreach ($objectName in $groupObjects[$group]) {
    $g = $objects[$objectName]
    foreach ($face in $g.faces) {
      $tokens = @()
      for ($i = 0; $i -lt $face.v.Count; $i++) {
        $srcPos = $verts[$face.v[$i]]
        $srcUv = $uvs[$face.vt[$i]]
        $mx = -[double]$srcPos[0]
        $my = [double]$srcPos[1]
        $mz = -[double]$srcPos[2]
        $u = [double]$srcUv[0]
        $v = 1.0 - [double]$srcUv[1]
        $b = $bounds[$group]
        if ($mx -lt $b.minX) { $b.minX = $mx }; if ($mx -gt $b.maxX) { $b.maxX = $mx }
        if ($my -lt $b.minY) { $b.minY = $my }; if ($my -gt $b.maxY) { $b.maxY = $my }
        if ($mz -lt $b.minZ) { $b.minZ = $mz }; if ($mz -gt $b.maxZ) { $b.maxZ = $mz }

        $sig = $group + '|' +
          (Format-Num $mx '0.######') + '|' + (Format-Num $my '0.######') + '|' +
          (Format-Num $mz '0.######') + '|' +
          (Format-Num $u '0.######') + '|' + (Format-Num $v '0.######')
        $index = 0
        if (-not $vertexMap.TryGetValue($sig, [ref]$index)) {
          $vertexIndex++
          $index = $vertexIndex
          $vertexMap.Add($sig, $index)
          [void]$sb.Append('v ' + (Format-Num $mx '0.######') + ' ' +
            (Format-Num $my '0.000000') + ' ' + (Format-Num $mz '0.######') + "`n")
          [void]$sb.Append('vt ' + (Format-Num $u '0.######') + ' ' +
            (Format-Num $v '0.######') + "`n")
        }
        $tokens += ('' + $index + '/' + $index)
      }
      if ($tokens.Count -eq 3) {
        [void]$sb.Append('f ' + ($tokens -join ' ') + "`n")
        $triCountTotal++
      }
      else {
        for ($k = 1; $k -lt $tokens.Count - 1; $k++) {
          [void]$sb.Append('f ' + $tokens[0] + ' ' + $tokens[$k] + ' ' + $tokens[$k + 1] + "`n")
          $triCountTotal++
        }
      }
    }
  }
}

# Validate the converted bounds that the DoorDecl collision box relies on.
function Assert-Close([double]$actual, [double]$expected, [string]$label) {
  if ([Math]::Abs($actual - $expected) -gt 1e-5) {
    throw "Unexpected $label = $actual (expected $expected)"
  }
}
$leaf = $bounds['Leaf']
Assert-Close $leaf.minX -0.5 'Leaf minX'
Assert-Close $leaf.maxX 0.5 'Leaf maxX'
Assert-Close $leaf.minY 0.0 'Leaf minY'
Assert-Close $leaf.maxY 2.0 'Leaf maxY'
Assert-Close $leaf.minZ -0.046875 'Leaf minZ'
Assert-Close $leaf.maxZ 0.046875 'Leaf maxZ'
$keyhole = $bounds['Keyhole']
Assert-Close $keyhole.minX -0.371875 'Keyhole minX'
Assert-Close $keyhole.maxX -0.346875 'Keyhole maxX'
Assert-Close $keyhole.minY 0.7275 'Keyhole minY'
Assert-Close $keyhole.maxY 0.77 'Keyhole maxY'
Assert-Close $keyhole.minZ -0.015 'Keyhole minZ'
Assert-Close $keyhole.maxZ 0.015 'Keyhole maxZ'

if ($triCountTotal -ne 724) { throw "Expected 724 triangles, got $triCountTotal" }

$outDir = Split-Path -Path $OutObj -Parent
if ($outDir -and -not (Test-Path $outDir)) { New-Item -ItemType Directory -Force -Path $outDir | Out-Null }
[System.IO.File]::WriteAllText($OutObj, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))

"source objects: $($objectList.Count) (Leaf $(@($groupObjects['Leaf']).Count) objects, Keyhole $(@($groupObjects['Keyhole']).Count) objects)"
"wrote $OutObj"
"vertices: $vertexIndex, triangles: $triCountTotal, size: $((Get-Item $OutObj).Length) bytes"
foreach ($group in $groupOrder) {
  $b = $bounds[$group]
  "bounds $group (raw model blocks): x $($b.minX)..$($b.maxX), y $($b.minY)..$($b.maxY), z $($b.minZ)..$($b.maxZ)"
}
"wrote $outMainTexture"
"wrote $outKeyholeTexture"
