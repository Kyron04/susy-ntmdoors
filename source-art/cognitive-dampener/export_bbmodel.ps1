# SPDX-License-Identifier: GPL-3.0-only
# Converts the Cognitive Dampener's runtime Java model into a Blockbench
# .bbmodel with its nine part textures embedded. Run from the repository root:
#   powershell -ExecutionPolicy Bypass -File source-art/cognitive-dampener/export_bbmodel.ps1

$ErrorActionPreference = 'Stop'

$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$modelPath = Join-Path $root 'src\main\resources\assets\ntmdoors\models\block\cognitive_dampener.json'
$textureDir = Join-Path $root 'src\main\resources\assets\ntmdoors\textures\blocks'
$outputPath = Join-Path $PSScriptRoot 'cognitive_dampener.bbmodel'

$model = Get-Content $modelPath -Raw | ConvertFrom-Json

$textureOrder = @(
    'cabinet',
    'baffle',
    'trim',
    'surround',
    'cone',
    'dustcap',
    'tweeter',
    'port',
    'screw'
)
$textureIndex = @{}
for ($i = 0; $i -lt $textureOrder.Count; $i++) {
    $textureIndex[$textureOrder[$i]] = $i
}
$textureIndex['particle'] = $textureIndex['cabinet']

$textures = @()
for ($i = 0; $i -lt $textureOrder.Count; $i++) {
    $key = $textureOrder[$i]
    $pngPath = Join-Path $textureDir ("cognitive_dampener_$key.png")
    if (-not (Test-Path $pngPath)) {
        throw "Missing texture: $pngPath"
    }
    $base64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($pngPath))
    $textures += [ordered]@{
        path = ''
        name = "cognitive_dampener_$key.png"
        folder = 'block'
        namespace = ''
        id = [string]$i
        group = ''
        width = 16
        height = 16
        uv_width = 16
        uv_height = 16
        particle = ($key -eq 'cabinet')
        use_as_default = ($key -eq 'cabinet')
        layers_enabled = $false
        sync_to_project = ''
        render_mode = 'default'
        render_sides = 'auto'
        frame_time = 1
        frame_order_type = 'loop'
        frame_order = ''
        frame_interpolate = $false
        visible = $true
        internal = $true
        saved = $false
        uuid = [guid]::NewGuid().ToString()
        relative_path = ''
        source = "data:image/png;base64,$base64"
    }
}

$elements = @()
$elementUuids = @()
$index = 0
foreach ($element in $model.elements) {
    $from = @([double]$element.from[0], [double]$element.from[1], [double]$element.from[2])
    $to = @([double]$element.to[0], [double]$element.to[1], [double]$element.to[2])
    $origin = @(
        [math]::Round(($from[0] + $to[0]) / 2.0, 4),
        [math]::Round(($from[1] + $to[1]) / 2.0, 4),
        [math]::Round(($from[2] + $to[2]) / 2.0, 4)
    )
    $faces = [ordered]@{}
    foreach ($faceProperty in $element.faces.PSObject.Properties) {
        $faceName = $faceProperty.Name
        $textureKey = [string]$faceProperty.Value.texture
        if ($textureKey.StartsWith('#')) {
            $textureKey = $textureKey.Substring(1)
        }
        if (-not $textureIndex.ContainsKey($textureKey)) {
            throw "Unknown texture '$textureKey' on element $index face $faceName"
        }
        $faces[$faceName] = [ordered]@{
            uv = @(0, 0, 16, 16)
            texture = [int]$textureIndex[$textureKey]
        }
    }
    $uuid = [guid]::NewGuid().ToString()
    $elementUuids += $uuid
    $elements += [ordered]@{
        name = "part_$index"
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
        origin = $origin
        rotation = @(0, 0, 0)
        faces = $faces
        type = 'cube'
        uuid = $uuid
    }
    $index++
}

$groupUuid = [guid]::NewGuid().ToString()
$outliner = @(
    [ordered]@{
        name = 'cognitive_dampener'
        uuid = $groupUuid
        isOpen = $true
        children = $elementUuids
        origin = @(0, 0, 0)
        export = $true
        mirror_uv = $false
        locked = $false
        visibility = $true
        autouv = 0
    }
)

$bbmodel = [ordered]@{
    meta = [ordered]@{
        format_version = '5.0'
        model_format = 'java_block'
        box_uv = $false
    }
    name = 'cognitive_dampener'
    model_identifier = 'cognitive_dampener'
    visible_box = @(1, 1, 0)
    variable_placeholders = ''
    variable_placeholder_buttons = @()
    resolution = [ordered]@{
        width = 16
        height = 16
    }
    elements = $elements
    outliner = $outliner
    textures = $textures
}

$bbmodel | ConvertTo-Json -Depth 20 | Set-Content -Path $outputPath -Encoding UTF8
Write-Host "Wrote $outputPath"
