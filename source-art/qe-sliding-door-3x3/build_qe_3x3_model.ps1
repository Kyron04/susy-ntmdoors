param(
  [string]$InObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\qe_sliding_door.obj'),
  [string]$OutObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\qe_sliding_door_3x3.obj')
)

# Builds the 3x3 QE Sliding Door model by scaling the existing 2x2 QE sliding door geometry
# 1.5x on the authored width (Z) and height (Y) axes. The authored depth (X) is left unchanged so
# the scaled door remains flush inside the same one-cell-deep wall footprint. UVs, normals, groups
# and faces are copied unchanged; the door declaration adjusts the model offset and slide travel.

$ErrorActionPreference = 'Stop'
$inv = [System.Globalization.CultureInfo]::InvariantCulture
$scale = 1.5
if (-not (Test-Path -LiteralPath $InObj)) { throw "Missing source model: $InObj" }

$out = New-Object System.Collections.Generic.List[string]
$out.Add('# QE Sliding Door (3x3) - scaled from source-art/qe-sliding-door-3x3 input model')
$out.Add('# Width (Z) and height (Y) scaled 1.5x; depth (X) kept unchanged for a one-cell wall footprint')
$vertexCount = 0
$faceCount = 0
foreach ($rawLine in [System.IO.File]::ReadAllLines($InObj)) {
  $line = $rawLine.Trim()
  if ($line.StartsWith('v ')) {
    $p = $line -split '\s+'
    $x = [double]::Parse($p[1], $inv)
    $y = [double]::Parse($p[2], $inv) * $scale
    $z = [double]::Parse($p[3], $inv) * $scale
    $out.Add('v ' + $x.ToString('0.######', $inv) + ' ' +
            $y.ToString('0.######', $inv) + ' ' + $z.ToString('0.######', $inv))
    $vertexCount++
  } elseif ($line.StartsWith('f ')) {
    $out.Add($line)
    $faceCount++
  } else {
    $out.Add($rawLine)
  }
}

New-Item -ItemType Directory -Force -Path (Split-Path -Parent $OutObj) | Out-Null
[System.IO.File]::WriteAllLines($OutObj, $out, (New-Object System.Text.UTF8Encoding($false)))
"wrote $OutObj ($vertexCount vertices, $faceCount faces)"
