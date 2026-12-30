param(
    [string]$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$sourceDir = Join-Path $PSScriptRoot 'textures'
$runtimeDir = Join-Path $RepoRoot 'src\main\resources\assets\ntmdoors\textures\models\doors'
New-Item -ItemType Directory -Force -Path $sourceDir | Out-Null
New-Item -ItemType Directory -Force -Path $runtimeDir | Out-Null

# 16x16 saddle-noise tiles for the Roller Curtin door. The default painted metal is 0x85949E
# (RGB 133/148/158); the screwdriver skins are red, yellow, blue, green, black and orange. Each
# skin paints the body, rolled lips, frame/rail and fascia by the same offsets around its base
# colour (lip +14/+13/+13, frame -18/-17/-15, fascia -4/-4/-3); the near-black gasket and the
# dark bare-metal pull handle are shared by every skin. The same deterministic LCG
# (state = state * 1664525 + 1013904223 mod 2^32) drives every texel.
$skins = @(
    @{ suffix = '';        rgb = @(133, 148, 158) },
    @{ suffix = '_red';    rgb = @(158, 62, 54) },
    @{ suffix = '_yellow'; rgb = @(217, 166, 43) },
    @{ suffix = '_blue';   rgb = @(63, 110, 150) },
    @{ suffix = '_green';  rgb = @(79, 138, 88) },
    @{ suffix = '_black';  rgb = @(51, 56, 61) },
    @{ suffix = '_orange'; rgb = @(210, 118, 42) }
)
$parts = @(
    @{ part = 'body';   offset = @(0, 0, 0);         variation = 2; seed = 0xC051 },
    @{ part = 'lip';    offset = @(14, 13, 13);      variation = 1; seed = 0xC052 },
    @{ part = 'frame';  offset = @(-18, -17, -15);   variation = 2; seed = 0xC053 },
    @{ part = 'fascia'; offset = @(-4, -4, -3);      variation = 2; seed = 0xC054 }
)
$shared = @(
    @{ file = 'roller_curtin_gasket.png'; rgb = @(26, 30, 34); variation = 2; seed = 0xC057 },
    @{ file = 'roller_curtin_handle.png'; rgb = @(60, 68, 76); variation = 2; seed = 0xC059 }
)

function New-SaddleTile([int]$R, [int]$G, [int]$B, [int]$variation, [uint64]$seed, [string]$out) {
    $bmp = New-Object System.Drawing.Bitmap(16, 16, [System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
    [uint64]$state = $seed
    for ($y = 0; $y -lt 16; $y++) {
        for ($x = 0; $x -lt 16; $x++) {
            $state = ($state * 1664525 + 1013904223) % 4294967296
            $random = $state / 4294967296.0
            $delta = [int][Math]::Floor(($random * 2.0 - 1.0) * $variation + 0.5)
            $cr = [Math]::Max(0, [Math]::Min(255, $R + $delta))
            $cg = [Math]::Max(0, [Math]::Min(255, $G + $delta))
            $cb = [Math]::Max(0, [Math]::Min(255, $B + $delta))
            $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($cr, $cg, $cb))
        }
    }
    $bmp.Save($out, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
    Copy-Item -LiteralPath $out -Destination (Join-Path $runtimeDir (Split-Path $out -Leaf)) -Force
    Write-Host "wrote $(Split-Path $out -Leaf)"
}

foreach ($skin in $skins) {
    foreach ($p in $parts) {
        $r = [Math]::Max(0, [Math]::Min(255, $skin.rgb[0] + $p.offset[0]))
        $g = [Math]::Max(0, [Math]::Min(255, $skin.rgb[1] + $p.offset[1]))
        $b = [Math]::Max(0, [Math]::Min(255, $skin.rgb[2] + $p.offset[2]))
        $file = "roller_curtin$($skin.suffix)_$($p.part).png"
        New-SaddleTile $r $g $b $p.variation ([uint64]$p.seed) (Join-Path $sourceDir $file)
    }
}
foreach ($s in $shared) {
    New-SaddleTile $s.rgb[0] $s.rgb[1] $s.rgb[2] $s.variation ([uint64]$s.seed) (Join-Path $sourceDir $s.file)
}
