param(
  [string]$ObjPath = (Join-Path $PSScriptRoot 'razor_wire.obj'),
  [string]$OutModelsDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors'),
  [string]$OutTextureDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\textures\models\doors')
)

# Converts the source-art preview OBJ (front +Z, preview block units) into the runtime NORTH-facing
# model used by BlockRazorWire's static TESR: X = -x, Y = y, Z = -z. Faces are merged into three
# runtime groups: Coil_Loops (dark helical wire), Razor_Detail (steel clips + incoming Y frame) and
# End_Frame (outgoing Y frame, hidden by RenderRazorWire when the next wire continues the coil).

$ErrorActionPreference = 'Stop'
$inv = [System.Globalization.CultureInfo]::InvariantCulture
if (-not (Test-Path -LiteralPath $ObjPath)) { throw "Missing source OBJ: $ObjPath" }

function RoundN([double]$value, [int]$digits = 5) {
  return [Math]::Round($value, $digits, [MidpointRounding]::AwayFromZero)
}

$verts = New-Object System.Collections.Generic.List[object]
$uvs = New-Object System.Collections.Generic.List[string]
$normals = New-Object System.Collections.Generic.List[object]
$facesDark = New-Object System.Collections.Generic.List[string]
$facesSteel = New-Object System.Collections.Generic.List[string]
$facesEnd = New-Object System.Collections.Generic.List[string]
$material = ''
$object = ''

foreach ($rawLine in [System.IO.File]::ReadAllLines($ObjPath)) {
  $line = $rawLine.Trim()
  if ($line.Length -eq 0 -or $line.StartsWith('#')) { continue }
  if ($line -match '^v\s+') {
    $p = $line -split '\s+'
    $x = [double]::Parse($p[1], $inv)
    $y = [double]::Parse($p[2], $inv)
    $z = [double]::Parse($p[3], $inv)
    $verts.Add([double[]]@((RoundN (-$x)), (RoundN $y), (RoundN (-$z))))
  } elseif ($line -match '^vt\s+') {
    $uvs.Add($line)
  } elseif ($line -match '^vn\s+') {
    $p = $line -split '\s+'
    $nx = [double]::Parse($p[1], $inv)
    $ny = [double]::Parse($p[2], $inv)
    $nz = [double]::Parse($p[3], $inv)
    $normals.Add([double[]]@((RoundN (-$nx)), (RoundN $ny), (RoundN (-$nz))))
  } elseif ($line -match '^usemtl\s+(.+)$') {
    $material = $matches[1].Trim()
  } elseif ($line -match '^[og]\s+(.+)$') {
    $object = $matches[1].Trim()
  } elseif ($line -match '^f\s+') {
    if ($material -eq 'RazorDark') { $facesDark.Add($line) }
    elseif ($material -eq 'RazorSteel') {
      if ($object -eq 'Support_Outgoing') { $facesEnd.Add($line) } else { $facesSteel.Add($line) }
    } else { throw "Unexpected material '$material' on face: $line" }
  }
}

if ($verts.Count -eq 0 -or $facesDark.Count -eq 0 -or $facesSteel.Count -eq 0 -or $facesEnd.Count -eq 0) {
  throw "Unexpected OBJ contents: verts=$($verts.Count) darkFaces=$($facesDark.Count) steelFaces=$($facesSteel.Count) endFaces=$($facesEnd.Count)"
}

$out = New-Object System.Collections.Generic.List[string]
$out.Add('# Razor Wire - runtime static model generated from source-art/razor-wire/razor_wire.obj')
$out.Add('# NORTH-facing runtime convention: X = -x, Y = y, Z = -z (one block = 1.0)')
$out.Add('# Groups: Coil_Loops (RazorDark helix), Razor_Detail (steel clips + incoming Y frame), End_Frame (outgoing Y frame)')
foreach ($v in $verts) {
  $out.Add('v ' + $v[0].ToString('0.######', $inv) + ' ' + $v[1].ToString('0.######', $inv) + ' ' + $v[2].ToString('0.######', $inv))
}
foreach ($vt in $uvs) { $out.Add($vt) }
foreach ($n in $normals) {
  $out.Add('vn ' + $n[0].ToString('0.000000', $inv) + ' ' + $n[1].ToString('0.000000', $inv) + ' ' + $n[2].ToString('0.000000', $inv))
}
$out.Add('g Coil_Loops')
foreach ($f in $facesDark) { $out.Add($f) }
$out.Add('g Razor_Detail')
foreach ($f in $facesSteel) { $out.Add($f) }
$out.Add('g End_Frame')
foreach ($f in $facesEnd) { $out.Add($f) }

New-Item -ItemType Directory -Force -Path $OutModelsDir | Out-Null
New-Item -ItemType Directory -Force -Path $OutTextureDir | Out-Null
$outObj = Join-Path $OutModelsDir 'razor_wire.obj'
[System.IO.File]::WriteAllLines($outObj, $out, (New-Object System.Text.UTF8Encoding($false)))
Copy-Item (Join-Path $PSScriptRoot 'razor_wire_dark.png') (Join-Path $OutTextureDir 'razor_wire_dark.png') -Force
Copy-Item (Join-Path $PSScriptRoot 'razor_wire_steel.png') (Join-Path $OutTextureDir 'razor_wire_steel.png') -Force

"runtime model: $outObj"
"faces: Coil_Loops=$($facesDark.Count), Razor_Detail=$($facesSteel.Count), End_Frame=$($facesEnd.Count), total=$($facesDark.Count + $facesSteel.Count + $facesEnd.Count)"
"textures: razor_wire_dark.png, razor_wire_steel.png -> $OutTextureDir"

