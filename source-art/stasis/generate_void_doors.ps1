# SPDX-License-Identifier: GPL-3.0-only
# Generates the placeholder Void Door and Void Exit Door textures into source-art and the runtime
# assets. Both are flat solid colours; the panel edges use the same texture as the faces.
# Run from anywhere:
#   powershell -ExecutionPolicy Bypass -File source-art/stasis/generate_void_doors.ps1

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path

function New-PanelTexture {
    param(
        [string]$Path,
        [System.Drawing.Color]$Color
    )

    New-Item -ItemType Directory -Force -Path (Split-Path $Path) | Out-Null
    $bitmap = New-Object System.Drawing.Bitmap 16, 16
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.Clear($Color)
    $graphics.Dispose()
    $bitmap.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
    $bitmap.Dispose()
}

$doors = @(
    @{
        Name = 'void_door'
        Color = [System.Drawing.Color]::FromArgb(255, 0, 0, 0)
    },
    @{
        Name = 'void_exit_door'
        Color = [System.Drawing.Color]::FromArgb(255, 255, 255, 255)
    }
)

foreach ($door in $doors) {
    $targets = @(
        (Join-Path $root "source-art\stasis\$($door.Name).png"),
        (Join-Path $root "src\main\resources\assets\ntmdoors\textures\blocks\$($door.Name).png")
    )
    foreach ($target in $targets) {
        New-PanelTexture -Path $target -Color $door.Color
    }
}
