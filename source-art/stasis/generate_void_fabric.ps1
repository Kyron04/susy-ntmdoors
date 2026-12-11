# SPDX-License-Identifier: GPL-3.0-only
# Generates the pure-black 16x16 Void Fabric texture into source-art and the runtime assets.
# Run from anywhere:
#   powershell -ExecutionPolicy Bypass -File source-art/stasis/generate_void_fabric.ps1

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$targets = @(
    (Join-Path $root 'source-art\stasis\void_fabric.png'),
    (Join-Path $root 'src\main\resources\assets\ntmdoors\textures\blocks\void_fabric.png')
)

foreach ($target in $targets) {
    New-Item -ItemType Directory -Force -Path (Split-Path $target) | Out-Null
    $bitmap = New-Object System.Drawing.Bitmap 16, 16
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.Clear([System.Drawing.Color]::FromArgb(255, 0, 0, 0))
    $graphics.Dispose()
    $bitmap.Save($target, [System.Drawing.Imaging.ImageFormat]::Png)
    $bitmap.Dispose()
}
