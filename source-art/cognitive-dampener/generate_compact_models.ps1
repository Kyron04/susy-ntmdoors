# SPDX-License-Identifier: GPL-3.0-only
# Derives the Compact Cognitive Dampener's block and item models from the
# regular Dampener's front face (the elements at or in front of z = 2).
# Run from the repository root:
#   powershell -ExecutionPolicy Bypass -File source-art/cognitive-dampener/generate_compact_models.ps1

$ErrorActionPreference = 'Stop'

$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$assets = Join-Path $root 'src\main\resources\assets\ntmdoors'
$sourcePath = Join-Path $assets 'models\block\cognitive_dampener.json'
$motionItemPath = Join-Path $assets 'models\item\motion_sensor.json'

$source = Get-Content $sourcePath -Raw | ConvertFrom-Json
$front = @($source.elements | Where-Object { [double]$_.to[2] -le 2.0 })
if ($front.Count -ne 14) {
    throw "Expected 14 front-face elements, found $($front.Count)"
}

$textures = [ordered]@{}
foreach ($property in $source.textures.PSObject.Properties) {
    $textures[$property.Name] = $property.Value
}

function New-CompactElements {
    param([double]$Offset)

    $elements = @()
    foreach ($element in $front) {
        $faces = [ordered]@{}
        foreach ($faceProperty in $element.faces.PSObject.Properties) {
            $face = [ordered]@{}
            foreach ($faceValue in $faceProperty.Value.PSObject.Properties) {
                $face[$faceValue.Name] = $faceValue.Value
            }
            $faces[$faceProperty.Name] = $face
        }

        # The regular model's baffle was backed by the cabinet. The compact
        # plate needs its own back face, which sits against the clicked block.
        if ([double]$element.to[2] -eq 2.0) {
            $faces['south'] = [ordered]@{
                texture = '#baffle'
                cullface = 'south'
            }
        }

        $fromZ = [double]$element.from[2] + $Offset
        $toZ = [double]$element.to[2] + $Offset
        $elements += [ordered]@{
            from = @(
                [double]$element.from[0],
                [double]$element.from[1],
                $fromZ
            )
            to = @(
                [double]$element.to[0],
                [double]$element.to[1],
                $toZ
            )
            faces = $faces
        }
    }
    return $elements
}

# The block model puts the plate against the south edge for facing=north, the
# same convention as the motion sensor. The item model centres it in the block.
$blockElements = @(New-CompactElements 14)
$itemElements = @(New-CompactElements 7)

$blockModel = [ordered]@{
    parent = 'block/block'
    gui_light = 'front'
    textures = $textures
    elements = $blockElements
}
$itemBlockModel = [ordered]@{
    parent = 'block/block'
    gui_light = 'front'
    textures = $textures
    elements = $itemElements
}

$motionItem = Get-Content $motionItemPath -Raw | ConvertFrom-Json
$display = $motionItem.display
# The sensor model is 8x8 and uses a 1.25 GUI scale. The compact plate is
# 14x14 and its angled 3D projection needs extra clearance, so use a smaller
# GUI scale that stays inside the hotbar slot.
$display.gui.scale = @(0.5, 0.5, 0.5)
$itemModel = [ordered]@{
    parent = 'ntmdoors:block/compact_cognitive_dampener_item'
    display = $display
}

$variants = [ordered]@{
    'facing=north' = [ordered]@{ model = 'ntmdoors:compact_cognitive_dampener' }
    'facing=east' = [ordered]@{ model = 'ntmdoors:compact_cognitive_dampener'; y = 90 }
    'facing=south' = [ordered]@{ model = 'ntmdoors:compact_cognitive_dampener'; y = 180 }
    'facing=west' = [ordered]@{ model = 'ntmdoors:compact_cognitive_dampener'; y = 270 }
    'facing=up' = [ordered]@{ model = 'ntmdoors:compact_cognitive_dampener'; x = 270 }
    'facing=down' = [ordered]@{ model = 'ntmdoors:compact_cognitive_dampener'; x = 90 }
}
$blockstate = [ordered]@{ variants = $variants }

$blockModel | ConvertTo-Json -Depth 20 |
    Set-Content -Path (Join-Path $assets 'models\block\compact_cognitive_dampener.json') -Encoding UTF8
$itemBlockModel | ConvertTo-Json -Depth 20 |
    Set-Content -Path (Join-Path $assets 'models\block\compact_cognitive_dampener_item.json') -Encoding UTF8
$itemModel | ConvertTo-Json -Depth 10 |
    Set-Content -Path (Join-Path $assets 'models\item\compact_cognitive_dampener.json') -Encoding UTF8
$blockstate | ConvertTo-Json -Depth 5 |
    Set-Content -Path (Join-Path $assets 'blockstates\compact_cognitive_dampener.json') -Encoding UTF8

Write-Host 'Wrote the Compact Cognitive Dampener blockstate and models.'
