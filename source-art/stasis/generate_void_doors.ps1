# SPDX-License-Identifier: GPL-3.0-only
# Generates the placeholder Void Door and Void Exit Door panel textures into source-art and the
# runtime assets. Run from anywhere:
#   powershell -ExecutionPolicy Bypass -File source-art/stasis/generate_void_doors.ps1

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path

function New-PanelTexture {
    param(
        [string]$Path,
        [System.Drawing.Color]$Fill,
        [System.Drawing.Color]$Frame,
        [System.Drawing.Color]$Inner,
        [System.Drawing.Color]$Sheen,
        [System.Drawing.Color]$Shadow
    )

    New-Item -ItemType Directory -Force -Path (Split-Path $Path) | Out-Null
    $bitmap = New-Object System.Drawing.Bitmap 16, 16
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.Clear($Fill)

    $framePen = New-Object System.Drawing.Pen $Frame
    $innerPen = New-Object System.Drawing.Pen $Inner
    $sheenPen = New-Object System.Drawing.Pen $Sheen
    $shadowPen = New-Object System.Drawing.Pen $Shadow

    # Vertical frame only: the texture repeats on the upper and lower cells, so a top or bottom
    # border would draw a seam across the middle of the 1x2 panel.
    $graphics.DrawLine($framePen, 0, 0, 0, 15)
    $graphics.DrawLine($framePen, 15, 0, 15, 15)
    $graphics.DrawLine($innerPen, 1, 0, 1, 15)
    $graphics.DrawLine($innerPen, 14, 0, 14, 15)
    $graphics.DrawLine($sheenPen, 2, 0, 2, 15)
    $graphics.DrawLine($shadowPen, 13, 0, 13, 15)

    $framePen.Dispose()
    $innerPen.Dispose()
    $sheenPen.Dispose()
    $shadowPen.Dispose()
    $graphics.Dispose()
    $bitmap.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
    $bitmap.Dispose()
}

$doors = @(
    @{
        Name = 'void_door'
        Fill = [System.Drawing.Color]::FromArgb(255, 10, 10, 13)
        Frame = [System.Drawing.Color]::FromArgb(255, 74, 74, 84)
        Inner = [System.Drawing.Color]::FromArgb(255, 38, 38, 44)
        Sheen = [System.Drawing.Color]::FromArgb(255, 26, 26, 31)
        Shadow = [System.Drawing.Color]::FromArgb(255, 8, 8, 10)
    },
    @{
        Name = 'void_exit_door'
        Fill = [System.Drawing.Color]::FromArgb(255, 242, 242, 244)
        Frame = [System.Drawing.Color]::FromArgb(255, 168, 168, 176)
        Inner = [System.Drawing.Color]::FromArgb(255, 216, 216, 222)
        Sheen = [System.Drawing.Color]::FromArgb(255, 255, 255, 255)
        Shadow = [System.Drawing.Color]::FromArgb(255, 228, 228, 232)
    }
)

foreach ($door in $doors) {
    $targets = @(
        (Join-Path $root "source-art\stasis\$($door.Name).png"),
        (Join-Path $root "src\main\resources\assets\ntmdoors\textures\blocks\$($door.Name).png")
    )
    foreach ($target in $targets) {
        New-PanelTexture -Path $target -Fill $door.Fill -Frame $door.Frame -Inner $door.Inner `
                -Sheen $door.Sheen -Shadow $door.Shadow
    }
}
