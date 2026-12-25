param(
  [string]$ObjPath = (Join-Path $PSScriptRoot 'vent_template.obj'),
  [string]$OutObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\vent.obj'),
  [string]$OutDecoObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\vent_deco.obj'),
  [string]$OutTextureDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\models\doors')
)

# Builds the runtime vent door model and the static deco variant from vent_template.obj.
# Converts the workshop front(+Z) model into the door-local NORTH-facing convention:
#   X = -x, Y = y, Z = 0.5 - z
# The frame/grille/backing plane is the cell's back face at z = +0.5, with the vent
# protruding toward the doorway front (-Z). The door model merges frame/hinge/latch into
# Vent_Frame and moving grille parts into Vent_Grille so the door animates one group.
# The deco model drops the four hinge objects (Vent_HingeTop/Bottom and
# Vent_Grille_HingeTop/Bottom) and keeps the remaining frame and grille as static groups.

$ErrorActionPreference = 'Stop'
$inv = [System.Globalization.CultureInfo]::InvariantCulture

if (-not (Test-Path -LiteralPath $ObjPath)) { throw "Missing source OBJ: $ObjPath" }

$verts = New-Object System.Collections.Generic.List[object]
$uvs = New-Object System.Collections.Generic.List[string]
$normals = New-Object System.Collections.Generic.List[object]
$frameFaces = New-Object System.Collections.Generic.List[string]
$grilleFaces = New-Object System.Collections.Generic.List[string]
$decoFrameFaces = New-Object System.Collections.Generic.List[string]
$decoGrilleFaces = New-Object System.Collections.Generic.List[string]
$currentGroup = 'Vent_Frame'
$isHinge = $false
$hingeFaceCount = 0
$faceCount = 0

function Round-Num([double]$value, [int]$digits = 6) {
  $r = [Math]::Round($value, $digits, [MidpointRounding]::AwayFromZero)
  if ([Math]::Abs($r) -lt 1e-9) { $r = 0.0 }
  return $r
}

foreach ($rawLine in [System.IO.File]::ReadAllLines($ObjPath)) {
  $line = $rawLine.Trim()
  if ($line.Length -eq 0 -or $line.StartsWith('#')) { continue }
  if ($line -match '^v\s+') {
    $p = $line -split '\s+'
    $x = [double]::Parse($p[1], $inv)
    $y = [double]::Parse($p[2], $inv)
    $z = [double]::Parse($p[3], $inv)
    $verts.Add([double[]]@((Round-Num (-$x)), (Round-Num $y), (Round-Num (0.5 - $z))))
  }
  elseif ($line -match '^vt\s+') {
    $p = $line -split '\s+'
    # ObjModel flips v; keep source vt values and let the loader handle orientation.
    $uvs.Add($line)
  }
  elseif ($line -match '^vn\s+') {
    $p = $line -split '\s+'
    $nx = [double]::Parse($p[1], $inv)
    $ny = [double]::Parse($p[2], $inv)
    $nz = [double]::Parse($p[3], $inv)
    $normals.Add([double[]]@((Round-Num (-$nx)), (Round-Num $ny), (Round-Num (-$nz))))
  }
  elseif ($line -match '^o\s+(.+)$') {
    $name = $matches[1].Trim()
    $currentGroup = if ($name.StartsWith('Vent_Grille_')) { 'Vent_Grille' } else { 'Vent_Frame' }
    $isHinge = $name -match '^Vent_(Grille_)?Hinge'
  }
  elseif ($line -match '^f\s+') {
    if ($currentGroup -eq 'Vent_Grille') { $grilleFaces.Add($line) }
    else { $frameFaces.Add($line) }
    if ($isHinge) {
      $hingeFaceCount++
    } elseif ($currentGroup -eq 'Vent_Grille') {
      $decoGrilleFaces.Add($line)
    } else {
      $decoFrameFaces.Add($line)
    }
    $faceCount++
  }
}

if ($verts.Count -eq 0 -or $frameFaces.Count -eq 0 -or $grilleFaces.Count -eq 0 `
    -or $decoFrameFaces.Count -eq 0 -or $decoGrilleFaces.Count -eq 0) {
  throw "Unexpected vent OBJ contents: vertices=$($verts.Count), frameFaces=$($frameFaces.Count), grilleFaces=$($grilleFaces.Count), decoFrame=$($decoFrameFaces.Count), decoGrille=$($decoGrilleFaces.Count)"
}

function New-ModelLines([string[]]$frameList, [string[]]$grilleList, [string[]]$headerLines) {
  $lines = New-Object System.Collections.Generic.List[string]
  foreach ($h in $headerLines) { $lines.Add($h) }
  foreach ($v in $verts) {
    $lines.Add('v ' + $v[0].ToString('0.######', $inv) + ' ' + $v[1].ToString('0.######', $inv) + ' ' + $v[2].ToString('0.######', $inv))
  }
  foreach ($vt in $uvs) { $lines.Add($vt) }
  foreach ($n in $normals) {
    $lines.Add('vn ' + $n[0].ToString('0.######', $inv) + ' ' + $n[1].ToString('0.######', $inv) + ' ' + $n[2].ToString('0.######', $inv))
  }
  $lines.Add('g Vent_Frame')
  foreach ($f in $frameList) { $lines.Add($f) }
  $lines.Add('g Vent_Grille')
  foreach ($f in $grilleList) { $lines.Add($f) }
  return $lines
}

$out = New-ModelLines $frameFaces.ToArray() $grilleFaces.ToArray() @(
  '# Vent door - generated from source-art/vent/vent_template.obj',
  '# Door-local space: origin bottom-centre, front faces NORTH (-Z), wall/back plane at z=+0.5',
  '# Groups: Vent_Frame static shell/hinges/latch, Vent_Grille moving hinged grille',
  '# 16x16 vent tiles; flat-grey grille and dark matte housing frame'
)
$outDeco = New-ModelLines $decoFrameFaces.ToArray() $decoGrilleFaces.ToArray() @(
  '# Deco Vent - generated from source-art/vent/vent_template.obj',
  '# Static vent hatch with no hinge knuckles or grille hinge barrels',
  '# Door-local space: origin bottom-centre, front faces NORTH (-Z), wall/back plane at z=+0.5',
  '# Groups: Vent_Frame static housing/lips/latch, Vent_Grille static flat-grey louvered grille',
  '# 16x16 vent tiles; flat-grey grille and dark matte housing frame'
)

New-Item -ItemType Directory -Force -Path (Split-Path -Parent $OutObj) | Out-Null
New-Item -ItemType Directory -Force -Path (Split-Path -Parent $OutDecoObj) | Out-Null
New-Item -ItemType Directory -Force -Path $OutTextureDir | Out-Null
[System.IO.File]::WriteAllLines($OutObj, $out, (New-Object System.Text.UTF8Encoding($false)))
[System.IO.File]::WriteAllLines($OutDecoObj, $outDeco, (New-Object System.Text.UTF8Encoding($false)))
Copy-Item (Join-Path $PSScriptRoot 'textures\vent_grille.png') (Join-Path $OutTextureDir 'vent.png') -Force
Copy-Item (Join-Path $PSScriptRoot 'textures\vent_frame.png') (Join-Path $OutTextureDir 'vent_frame.png') -Force

# Report transformed bounds of each group.
function Get-Bounds([string[]]$faceLines) {
  $minX = [double]::PositiveInfinity; $minY = [double]::PositiveInfinity; $minZ = [double]::PositiveInfinity
  $maxX = [double]::NegativeInfinity; $maxY = [double]::NegativeInfinity; $maxZ = [double]::NegativeInfinity
  foreach ($fl in $faceLines) {
    $tokens = $fl -split '\s+' | Select-Object -Skip 1
    foreach ($tok in $tokens) {
      $vi = [int](($tok -split '/')[0]) - 1
      $v = $verts[$vi]
      if ($v[0] -lt $minX) { $minX = $v[0] }; if ($v[0] -gt $maxX) { $maxX = $v[0] }
      if ($v[1] -lt $minY) { $minY = $v[1] }; if ($v[1] -gt $maxY) { $maxY = $v[1] }
      if ($v[2] -lt $minZ) { $minZ = $v[2] }; if ($v[2] -gt $maxZ) { $maxZ = $v[2] }
    }
  }
  return "x $([Math]::Round($minX,4))..$([Math]::Round($maxX,4)), y $([Math]::Round($minY,4))..$([Math]::Round($maxY,4)), z $([Math]::Round($minZ,4))..$([Math]::Round($maxZ,4))"
}

"vertices: $($verts.Count), UVs: $($uvs.Count), normals: $($normals.Count), faces: $faceCount"
"Vent_Frame: $($frameFaces.Count) faces; $(Get-Bounds $frameFaces.ToArray())"
"Vent_Grille: $($grilleFaces.Count) faces; $(Get-Bounds $grilleFaces.ToArray())"
"model: $OutObj"
"Deco Vent_Frame: $($decoFrameFaces.Count) faces; $(Get-Bounds $decoFrameFaces.ToArray())"
"Deco Vent_Grille: $($decoGrilleFaces.Count) faces; $(Get-Bounds $decoGrilleFaces.ToArray())"
"deco model: $OutDecoObj (skipped $hingeFaceCount hinge faces)"
"textures: vent.png, vent_frame.png -> $OutTextureDir"
