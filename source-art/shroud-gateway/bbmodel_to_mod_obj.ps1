param(
  [string]$BbPath = (Join-Path $PSScriptRoot 'shroud_gateway_blockout.bbmodel'),
  [string]$OutPath = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\shroud_gateway.obj')
)

$ErrorActionPreference = 'Stop'
$inv = [System.Globalization.CultureInfo]::InvariantCulture
$t = Get-Content $BbPath -Raw | ConvertFrom-Json

$textureNames = @{}
foreach ($texture in $t.textures) {
  $textureNames[$texture.uuid] = $texture.name
}

$materialGroups = @{
  'gateway_frame_dark.png' = 'Frame'
  'gateway_hazard.png'     = 'Hazard'
  'gateway_steel.png'      = 'Steel'
  'gateway_steel_dark.png' = 'SteelDark'
  'gateway_glass.png'      = 'Glass'
  'gateway_energy.png'     = 'Energy'
}

$groupOrder = @(
  'Frame', 'Hazard', 'Steel', 'SteelDark', 'Glass', 'Energy',
  'InjectorLeftBody', 'InjectorLeftPanel', 'InjectorLeftCore', 'InjectorLeftCap',
  'InjectorRightBody', 'InjectorRightPanel', 'InjectorRightCore', 'InjectorRightCap'
)

$groupFaces = @{}
foreach ($group in $groupOrder) {
  $groupFaces[$group] = New-Object System.Collections.Generic.List[object]
}

function Get-FaceTexture($element) {
  $face = $element.faces.PSObject.Properties | Select-Object -First 1
  if ($null -eq $face) { return $null }
  return $textureNames[$face.Value.texture]
}

function Get-GroupName($element) {
  if ($element.name -like 'Gateway_Injector_Left_*') {
    return ($element.name -replace '^Gateway_Injector_Left_', 'InjectorLeft')
  }
  if ($element.name -like 'Gateway_Injector_Right_*') {
    return ($element.name -replace '^Gateway_Injector_Right_', 'InjectorRight')
  }
  $texture = Get-FaceTexture $element
  if ($texture -and $materialGroups.ContainsKey($texture)) {
    return $materialGroups[$texture]
  }
  return 'Frame'
}

function Add-MeshFace($group, $positions, $uvs) {
  if ($positions.Count -lt 3) { return }
  $groupFaces[$group].Add([pscustomobject]@{ positions = $positions; uvs = $uvs })
}

function Add-CubeElement($group, $element) {
  $x0 = [math]::Min([double]$element.from[0], [double]$element.to[0])
  $x1 = [math]::Max([double]$element.from[0], [double]$element.to[0])
  $y0 = [math]::Min([double]$element.from[1], [double]$element.to[1])
  $y1 = [math]::Max([double]$element.from[1], [double]$element.to[1])
  $z0 = [math]::Min([double]$element.from[2], [double]$element.to[2])
  $z1 = [math]::Max([double]$element.from[2], [double]$element.to[2])

  foreach ($faceName in @('north', 'south', 'east', 'west', 'up', 'down')) {
    $face = $element.faces.$faceName
    if ($null -eq $face) { continue }
    $uv = $face.uv
    $u1 = [double]$uv[0]
    $v1 = [double]$uv[1]
    $u2 = [double]$uv[2]
    $v2 = [double]$uv[3]
    $uvs = @(
      @($u1, $v1), @($u2, $v1), @($u2, $v2), @($u1, $v2)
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
    Add-MeshFace $group $positions $uvs
  }
}

foreach ($element in $t.elements) {
  $group = Get-GroupName $element
  $properties = $element.PSObject.Properties.Name
  if ($properties -contains 'from' -and $properties -contains 'to') {
    Add-CubeElement $group $element
    continue
  }

  foreach ($faceProperty in $element.faces.PSObject.Properties) {
    $face = $faceProperty.Value
    $keys = @($face.vertices)
    $positions = @()
    $uvs = @()
    foreach ($key in $keys) {
      $positions += ,@($element.vertices.$key)
      $uvs += ,@($face.uv.$key)
    }
    Add-MeshFace $group $positions $uvs
  }
}

function To-BbPosition($point) {
  return ,@((-([double]$point[0]) * 16.0), ([double]$point[1] * 16.0),
    (-([double]$point[2]) * 16.0))
}

# The ring animation is part of the model: fixed arc segments are generated in the
# same coordinate space as the glass, so the game only has to hide/show groups.
$energySegments = 24
$energyInner = 1.16
$energyOuter = 1.315
$energyCenterY = 1.5
$energyZ = -0.005
$energyArcs = @(
  @{ Prefix = 'EnergyRight'; Start = (-[Math]::PI * 2.0 / 9.0); Sweep = ([Math]::PI * 17.0 / 36.0) },
  @{ Prefix = 'EnergyLeft'; Start = ([Math]::PI * 11.0 / 9.0); Sweep = (-[Math]::PI * 17.0 / 36.0) }
)
foreach ($arc in $energyArcs) {
  for ($i = 0; $i -lt $energySegments; $i++) {
    $a0 = $arc.Start + $arc.Sweep * $i / $energySegments
    $a1 = $arc.Start + $arc.Sweep * ($i + 1) / $energySegments
    $group = $arc.Prefix + $i
    $groupFaces[$group] = New-Object System.Collections.Generic.List[object]
    $groupOrder += $group
    $positions = @()
    $positions += ,(To-BbPosition @(($energyInner * [Math]::Cos($a0)),
        ($energyCenterY + $energyInner * [Math]::Sin($a0)), $energyZ))
    $positions += ,(To-BbPosition @(($energyOuter * [Math]::Cos($a0)),
        ($energyCenterY + $energyOuter * [Math]::Sin($a0)), $energyZ))
    $positions += ,(To-BbPosition @(($energyOuter * [Math]::Cos($a1)),
        ($energyCenterY + $energyOuter * [Math]::Sin($a1)), $energyZ))
    $positions += ,(To-BbPosition @(($energyInner * [Math]::Cos($a1)),
        ($energyCenterY + $energyInner * [Math]::Sin($a1)), $energyZ))
    $u0 = 4.0 * 256.0 * $i / $energySegments
    $u1 = 4.0 * 256.0 * ($i + 1) / $energySegments
    $uvs = @(@($u0, 0.0), @($u0, 256.0), @($u1, 256.0), @($u1, 0.0))
    Add-MeshFace $group $positions $uvs
  }
}

$fieldGroup = 'Field'
$groupFaces[$fieldGroup] = New-Object System.Collections.Generic.List[object]
$groupOrder += $fieldGroup
$fieldPositions = @()
$fieldPositions += ,(To-BbPosition @(-0.34, 0.09, -0.06))
$fieldPositions += ,(To-BbPosition @(0.34, 0.09, -0.06))
$fieldPositions += ,(To-BbPosition @(0.34, 1.92, -0.06))
$fieldPositions += ,(To-BbPosition @(-0.34, 1.92, -0.06))
$fieldUvs = @(@(0.0, 0.0), @(256.0, 0.0), @(256.0, 256.0), @(0.0, 256.0))
Add-MeshFace $fieldGroup $fieldPositions $fieldUvs

$sb = New-Object System.Text.StringBuilder
[void]$sb.Append("# Shroud Tech Artificial Gateway - generated from $([System.IO.Path]::GetFileName($BbPath))`n")
[void]$sb.Append("# Blockbench units / 16, rotated 180 degrees about Y, UV V flipped for ObjModel`n")

$vertexIndex = 0
$textureIndex = 0
$faceCount = 0
$vertexMap = New-Object 'System.Collections.Generic.Dictionary[string,int]'

foreach ($group in $groupOrder) {
  $faces = $groupFaces[$group]
  if ($faces.Count -eq 0) { continue }
  $textureSize = if ($group -match '^Energy') { 256.0 }
    elseif ($group -eq 'Hazard') { 32.0 } else { 16.0 }
  [void]$sb.Append("g $group`n")
  foreach ($face in $faces) {
    $tokens = @()
    for ($i = 0; $i -lt $face.positions.Count; $i++) {
      $position = $face.positions[$i]
      $uv = $face.uvs[$i]
      $mx = -([double]$position[0] / 16.0)
      $my = [double]$position[1] / 16.0
      $mz = -([double]$position[2] / 16.0)
      $u = [double]$uv[0] / $textureSize
      $v = 1.0 - ([double]$uv[1] / $textureSize)
      $signature = $group + '|' +
        $mx.ToString('0.#####', $inv) + '|' + $my.ToString('0.#####', $inv) + '|' +
        $mz.ToString('0.#####', $inv) + '|' +
        $u.ToString('0.#####', $inv) + '|' + $v.ToString('0.#####', $inv)
      $index = 0
      if (-not $vertexMap.TryGetValue($signature, [ref]$index)) {
        $vertexIndex++
        $textureIndex++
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

[System.IO.File]::WriteAllText($OutPath, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))
"wrote $OutPath"
"vertices: $vertexIndex, faces: $faceCount, size: $((Get-Item $OutPath).Length) bytes"
