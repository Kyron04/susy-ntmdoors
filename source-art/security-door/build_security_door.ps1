param(
    [string]$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$inv = [System.Globalization.CultureInfo]::InvariantCulture

$sourceTexDir = Join-Path $PSScriptRoot 'textures'
$runtimeTexDir = Join-Path $RepoRoot 'src\main\resources\assets\ntmdoors\textures\models\doors'
$runtimeModelDir = Join-Path $RepoRoot 'src\main\resources\assets\ntmdoors\models\doors'
New-Item -ItemType Directory -Force -Path $sourceTexDir, $runtimeTexDir, $runtimeModelDir | Out-Null

# ---------------------------------------------------------------------------
# 16x16 noise tiles (same deterministic LCG, colours and seeds as the preview)
# ---------------------------------------------------------------------------
$tiles = @(
    @{ file = 'security_door_casing.png';      rgb = @(101, 104, 108); variation = 3; seed = 0x5ec1 },
    @{ file = 'security_door_casing_edge.png'; rgb = @(80, 83, 87);    variation = 2; seed = 0x5ec2 },
    @{ file = 'security_door_reveal.png';      rgb = @(28, 31, 35);    variation = 2; seed = 0x5ec3 },
    @{ file = 'security_door_leaf_edge.png';   rgb = @(112, 117, 123); variation = 2; seed = 0x5ec5 }
)
foreach ($tile in $tiles) {
    $bmp = New-Object System.Drawing.Bitmap(16, 16, [System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
    [uint64]$state = [uint64]$tile.seed
    for ($y = 0; $y -lt 16; $y++) {
        for ($x = 0; $x -lt 16; $x++) {
            $state = ($state * 1664525 + 1013904223) % 4294967296
            $random = $state / 4294967296.0
            $delta = [int][Math]::Floor(($random * 2.0 - 1.0) * $tile.variation + 0.5)
            $r = [Math]::Max(0, [Math]::Min(255, $tile.rgb[0] + $delta))
            $g = [Math]::Max(0, [Math]::Min(255, $tile.rgb[1] + $delta))
            $b = [Math]::Max(0, [Math]::Min(255, $tile.rgb[2] + $delta))
            $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($r, $g, $b))
        }
    }
    $out = Join-Path $sourceTexDir $tile.file
    $bmp.Save($out, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
    Copy-Item -LiteralPath $out -Destination (Join-Path $runtimeTexDir $tile.file) -Force
    Write-Host "wrote $($tile.file)"
}

# ---------------------------------------------------------------------------
# Black Mesa door faces: decoded game textures kept in textures/ as source copies
# (security_door_face.png = metal/metal_security_doorb.vtf, red LED;
#  security_door_face_open.png = metal/metal_security_doorb_open.vtf, green LED).
# Double-leaf face copies: the two leaves meet at the centre, so the six bolts along the
# inner edge are painted out, and only the left leaf keeps a keypad (one keypad per face).
#   _double                 original orientation, right-edge bolts removed, keypad left
#   _double_plain           same without the keypad (right leaf back)
#   _double_mirror          mirror of _double: keypad and remaining bolts on the outer right
#   _double_mirror_plain    mirror of _double_plain: no keypad, only right/outer bolts
# The mirror copies flip the cleaned image horizontally and keep the SECURITY lettering band
# (rows 150..202) from the original so the text still reads left to right. Each bolt is
# replaced by a patch of clean metal from the same horizontal band; the louver starts at
# y = 401 / x = 234, so the patch around the y = 400 bolt starts at x = 236. The keypad is
# removed by copying clean metal from the same rows 100 px to the right over x 28..69,
# y 248..329 (the keypad recess sits at x 31..66, y 251..326).
# ---------------------------------------------------------------------------
function Copy-Patch($dst, $src, [int]$dx, [int]$dy, [int]$w, [int]$h, [int]$sx, [int]$sy) {
    for ($y = 0; $y -lt $h; $y++) {
        for ($x = 0; $x -lt $w; $x++) {
            $dst.SetPixel($dx + $x, $dy + $y, $src.GetPixel($sx + $x, $sy + $y))
        }
    }
}

function New-MirrorCopy($from, [string]$dstPath) {
    $mirror = New-Object System.Drawing.Bitmap($from.Width, $from.Height, [System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
    try {
        for ($y = 0; $y -lt $from.Height; $y++) {
            for ($x = 0; $x -lt $from.Width; $x++) {
                if ($y -ge 150 -and $y -le 202) {
                    $mirror.SetPixel($x, $y, $from.GetPixel($x, $y))
                } else {
                    $mirror.SetPixel($x, $y, $from.GetPixel($from.Width - 1 - $x, $y))
                }
            }
        }
        $mirror.Save($dstPath, [System.Drawing.Imaging.ImageFormat]::Png)
    } finally { $mirror.Dispose() }
}

function New-DoubleFaces([string]$srcPath, [string]$doublePath, [string]$plainPath,
                         [string]$mirrorPath, [string]$mirrorPlainPath) {
    $src = New-Object System.Drawing.Bitmap($srcPath)
    try {
        $orig = New-Object System.Drawing.Bitmap($src.Width, $src.Height, [System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
        try {
            for ($y = 0; $y -lt $src.Height; $y++) {
                for ($x = 0; $x -lt $src.Width; $x++) {
                    $orig.SetPixel($x, $y, $src.GetPixel($x, $y))
                }
            }
            # Right-edge bolts (top to bottom): y ~ 18, 108, 208, 306, 400, 491.
            Copy-Patch $orig $src 232 4 24 28 232 32
            Copy-Patch $orig $src 232 94 24 28 232 122
            Copy-Patch $orig $src 228 194 28 28 228 228
            Copy-Patch $orig $src 232 292 24 48 232 340
            Copy-Patch $orig $src 236 386 20 28 236 340
            Copy-Patch $orig $src 236 476 20 30 236 436
            $orig.Save($doublePath, [System.Drawing.Imaging.ImageFormat]::Png)

            if ($plainPath) {
                # The right leaf has no keypad, so its plain copies are identical closed/open.
                $plain = New-Object System.Drawing.Bitmap($src.Width, $src.Height, [System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
                try {
                    for ($y = 0; $y -lt $src.Height; $y++) {
                        for ($x = 0; $x -lt $src.Width; $x++) {
                            $plain.SetPixel($x, $y, $orig.GetPixel($x, $y))
                        }
                    }
                    # Remove the keypad recess (x 31..66, y 251..326) with clean metal same rows +100 px.
                    Copy-Patch $plain $orig 28 248 42 82 128 248
                    $plain.Save($plainPath, [System.Drawing.Imaging.ImageFormat]::Png)
                    New-MirrorCopy $plain $mirrorPlainPath
                } finally { $plain.Dispose() }
            }
            New-MirrorCopy $orig $mirrorPath
        } finally { $orig.Dispose() }
    } finally { $src.Dispose() }
}

$faces = @(
    @{ src = 'security_door_face.png'; double = 'security_door_face_double.png'; plain = 'security_door_face_double_plain.png'; mirror = 'security_door_face_double_mirror.png'; mirrorPlain = 'security_door_face_double_mirror_plain.png' },
    @{ src = 'security_door_face_open.png'; double = 'security_door_face_double_open.png'; plain = $null; mirror = 'security_door_face_double_mirror_open.png'; mirrorPlain = $null }
)
foreach ($face in $faces) {
    $src = Join-Path $sourceTexDir $face.src
    if (-not (Test-Path -LiteralPath $src)) { throw "Missing door face source texture: $src" }
    Copy-Item -LiteralPath $src -Destination (Join-Path $runtimeTexDir $face.src) -Force
    $plainPath = if ($face.plain) { Join-Path $sourceTexDir $face.plain } else { $null }
    $mirrorPlainPath = if ($face.mirrorPlain) { Join-Path $sourceTexDir $face.mirrorPlain } else { $null }
    New-DoubleFaces $src (Join-Path $sourceTexDir $face.double) $plainPath (Join-Path $sourceTexDir $face.mirror) $mirrorPlainPath
    foreach ($key in 'double', 'plain', 'mirror', 'mirrorPlain') {
        if ($face[$key]) {
            Copy-Item -LiteralPath (Join-Path $sourceTexDir $face[$key]) -Destination (Join-Path $runtimeTexDir $face[$key]) -Force
        }
    }
    $written = @('double', 'plain', 'mirror', 'mirrorPlain') | Where-Object { $face[$_] } | ForEach-Object { $face[$_] }
    Write-Host "wrote $($written -join ', ')"
}

# ---------------------------------------------------------------------------
# Runtime OBJ helpers
# Door-local space: origin = bottom centre of the core cell, front = -Z,
# +X = viewer's left (door right in world space), +Y = up, +Z = behind.
# The 2x2 double frame spans core-relative x -0.5..1.5; the 3x3 double is the same
# layout scaled 1.5x and shifted by +0.25 in x so it spans x -0.5..2.5, y 0..3.
# ---------------------------------------------------------------------------
$obj = $null
$vBase = 0; $vtBase = 0; $vnBase = 0
$tS = 1.0; $tX = 0.0

function Reset-Obj([double]$scale = 1.0, [double]$xShift = 0.0) {
    $script:obj = New-Object System.Collections.Generic.List[string]
    $script:vBase = 0; $script:vtBase = 0; $script:vnBase = 0
    $script:tS = $scale; $script:tX = $xShift
}

function Fmt([double]$value) {
    $r = [Math]::Round($value, 6, [MidpointRounding]::AwayFromZero)
    if ([Math]::Abs($r) -lt 1e-9) { $r = 0.0 }
    return $r.ToString('0.######', $inv)
}

function Add-Group([string]$name, [string]$material) {
    $script:obj.Add("o $name")
    $script:obj.Add("usemtl $material")
}

function PlanarUv($p, $n) {
    $ax = [Math]::Abs([double]$n[0]); $ay = [Math]::Abs([double]$n[1]); $az = [Math]::Abs([double]$n[2])
    if ($az -ge $ax -and $az -ge $ay) { return @($p[0], $p[1]) }
    elseif ($ax -ge $ay) { return @($p[2], $p[1]) }
    else { return @($p[0], $p[2]) }
}

function Add-Quad($p0, $p1, $p2, $p3, $n, $uvs = $null) {
    if ($null -eq $uvs) {
        $uvs = @((PlanarUv $p0 $n), (PlanarUv $p1 $n), (PlanarUv $p2 $n), (PlanarUv $p3 $n))
    }
    $corners = @($p0, $p1, $p2, $p3)
    foreach ($p in $corners) { $script:obj.Add("v $(Fmt $p[0]) $(Fmt $p[1]) $(Fmt $p[2])") }
    foreach ($uv in $uvs) { $script:obj.Add("vt $(Fmt $uv[0]) $(Fmt $uv[1])") }
    $script:obj.Add("vn $(Fmt $n[0]) $(Fmt $n[1]) $(Fmt $n[2])")
    $ni = $script:vnBase + 1
    $idx = @()
    for ($i = 0; $i -lt 4; $i++) {
        $idx += "$($script:vBase + $i + 1)/$($script:vtBase + $i + 1)/$ni"
    }
    $script:obj.Add('f ' + ($idx -join ' '))
    $script:vBase += 4; $script:vtBase += 4; $script:vnBase += 1
}

function P([double]$x, [double]$y, [double]$z) {
    return @(($script:tX + $x * $script:tS), ($y * $script:tS), ($z * $script:tS))
}

function Add-QuadT($p0, $p1, $p2, $p3, $n, $uvs = $null) {
    $q0 = P $p0[0] $p0[1] $p0[2]
    $q1 = P $p1[0] $p1[1] $p1[2]
    $q2 = P $p2[0] $p2[1] $p2[2]
    $q3 = P $p3[0] $p3[1] $p3[2]
    Add-Quad $q0 $q1 $q2 $q3 $n $uvs
}

function Add-BoxT([string]$name, [string]$material, [double]$x0, [double]$x1, [double]$y0, [double]$y1,
                  [double]$z0, [double]$z1) {
    $A = P $x0 $y0 $z0; $B = P $x1 $y0 $z0; $C = P $x1 $y1 $z0; $D = P $x0 $y1 $z0
    $E = P $x0 $y0 $z1; $F = P $x1 $y0 $z1; $G = P $x1 $y1 $z1; $H = P $x0 $y1 $z1
    Add-Group $name $material
    Add-Quad $E $F $G $H @(0, 0, 1)
    Add-Quad $B $A $D $C @(0, 0, -1)
    Add-Quad $F $B $C $G @(1, 0, 0)
    Add-Quad $A $E $H $D @(-1, 0, 0)
    Add-Quad $H $G $C $D @(0, 1, 0)
    Add-Quad $A $B $F $E @(0, -1, 0)
}

function Save-Obj([string]$fileName, [string]$modelName) {
    $objPath = Join-Path $runtimeModelDir $fileName
    $header = "# ntmdoors/$modelName - generated by source-art/security-door/build_security_door.ps1`n"
    [System.IO.File]::WriteAllText($objPath, ($header + ($script:obj -join "`n") + "`n"), (New-Object System.Text.UTF8Encoding($false)))
    Write-Host "wrote $objPath ($((Get-Item $objPath).Length) bytes)"
}

# ---------------------------------------------------------------------------
# Single door (1x2): the approved preview template rotated 180 degrees about Y into
# door-local space. The preview's +X (viewer's right) becomes model -X. 9 boxes +
# 4-face leaf rim + 2 textured leaf faces = 60 quads / 120 triangles.
# ---------------------------------------------------------------------------
Reset-Obj
$HALF_W = 0.5
$DOOR_TOP = 2.0
$CASING_INNER = 0.415
$HEAD_INNER = 1.915
$CASING_FRONT = -0.20
$CASING_BACK = 0.10
$LIP_Z0 = -0.212
$LEAF_X = 0.395
$LEAF_Y0 = 0.01
$LEAF_Y1 = 1.89
$LEAF_FRONT = -0.10
$LEAF_BACK = -0.03
$LEAF_FACE_FRONT = -0.102
$LEAF_FACE_BACK = -0.028

Add-BoxT 'Casing_Left'  'SecCasing'     $CASING_INNER  $HALF_W       0.0      $DOOR_TOP   $CASING_FRONT $CASING_BACK
Add-BoxT 'Casing_Right' 'SecCasing'     (-$HALF_W)     (-$CASING_INNER) 0.0  $DOOR_TOP   $CASING_FRONT $CASING_BACK
Add-BoxT 'Casing_Head'  'SecCasing'     (-$CASING_INNER) $CASING_INNER $HEAD_INNER $DOOR_TOP $CASING_FRONT $CASING_BACK
Add-BoxT 'Casing_Lip_Left'  'SecCasingEdge' 0.395  0.415   0.0      $HEAD_INNER $LIP_Z0 $CASING_FRONT
Add-BoxT 'Casing_Lip_Right' 'SecCasingEdge' (-0.415) (-0.395) 0.0   $HEAD_INNER $LIP_Z0 $CASING_FRONT
Add-BoxT 'Casing_Lip_Head'  'SecCasingEdge' (-0.395) 0.395 1.895    $HEAD_INNER $LIP_Z0 $CASING_FRONT
Add-BoxT 'Reveal_Left'  'SecReveal'     0.395  0.415  0.0    $HEAD_INNER (-0.165) (-0.05)
Add-BoxT 'Reveal_Right' 'SecReveal'     (-0.415) (-0.395) 0.0 $HEAD_INNER (-0.165) (-0.05)
Add-BoxT 'Reveal_Head'  'SecReveal'     (-0.395) 0.395 1.89  $HEAD_INNER (-0.165) (-0.05)

Add-Group 'Leaf_Core' 'SecLeafEdge'
Add-QuadT @($LEAF_X, $LEAF_Y0, $LEAF_BACK) @($LEAF_X, $LEAF_Y0, $LEAF_FRONT) @($LEAF_X, $LEAF_Y1, $LEAF_FRONT) @($LEAF_X, $LEAF_Y1, $LEAF_BACK) @(1, 0, 0)
Add-QuadT @((-$LEAF_X), $LEAF_Y0, $LEAF_FRONT) @((-$LEAF_X), $LEAF_Y0, $LEAF_BACK) @((-$LEAF_X), $LEAF_Y1, $LEAF_BACK) @((-$LEAF_X), $LEAF_Y1, $LEAF_FRONT) @(-1, 0, 0)
Add-QuadT @((-$LEAF_X), $LEAF_Y1, $LEAF_BACK) @($LEAF_X, $LEAF_Y1, $LEAF_BACK) @($LEAF_X, $LEAF_Y1, $LEAF_FRONT) @((-$LEAF_X), $LEAF_Y1, $LEAF_FRONT) @(0, 1, 0)
Add-QuadT @((-$LEAF_X), $LEAF_Y0, $LEAF_FRONT) @($LEAF_X, $LEAF_Y0, $LEAF_FRONT) @($LEAF_X, $LEAF_Y0, $LEAF_BACK) @((-$LEAF_X), $LEAF_Y0, $LEAF_BACK) @(0, -1, 0)

Add-Group 'Leaf_Front' 'SecDoorFace'
Add-QuadT @($LEAF_X, $LEAF_Y0, $LEAF_FACE_FRONT) @((-$LEAF_X), $LEAF_Y0, $LEAF_FACE_FRONT) @((-$LEAF_X), $LEAF_Y1, $LEAF_FACE_FRONT) @($LEAF_X, $LEAF_Y1, $LEAF_FACE_FRONT) @(0, 0, -1) @(
    @(0, 0), @(1, 0), @(1, 1), @(0, 1))
Add-Group 'Leaf_Back' 'SecDoorFace'
Add-QuadT @((-$LEAF_X), $LEAF_Y0, $LEAF_FACE_BACK) @($LEAF_X, $LEAF_Y0, $LEAF_FACE_BACK) @($LEAF_X, $LEAF_Y1, $LEAF_FACE_BACK) @((-$LEAF_X), $LEAF_Y1, $LEAF_FACE_BACK) @(0, 0, 1) @(
    @(0, 0), @(1, 0), @(1, 1), @(0, 1))
Save-Obj 'security_door.obj' 'security_door'

# ---------------------------------------------------------------------------
# Double doors (2x2 and 3x3): two mirrored leaves meeting at the centre x = 0.5
# in the base 2x2 layout. The left leaf (viewer's left, local +X) slides +X and
# the right leaf slides -X; each travel is 0.915 (half the inner casing opening),
# scaled to 1.3725 for the 3x3 version. All coordinates below are in 2x2 base
# units; P() scales them by $scale and shifts x by $xShift.
# ---------------------------------------------------------------------------
function Build-DoubleModel([string]$fileName, [string]$modelName, [double]$scale, [double]$xShift) {
    Reset-Obj $scale $xShift
    $top = 2.0
    $innerLeft = 1.415; $innerRight = -0.415
    $lipLeft = 1.395; $lipRight = -0.395
    $headInner = 1.915
    $casingFront = -0.20; $casingBack = 0.10; $lipZ = -0.212
    $leafY0 = 0.01; $leafY1 = 1.89
    $leafCoreFront = -0.10; $leafCoreBack = -0.03
    $leafFaceFront = -0.102; $leafFaceBack = -0.028

    # Frame spans x -0.5..1.5: two blocks wide, centre x = 0.5.
    Add-BoxT 'Casing_Left'  'SecCasing' $innerLeft 1.5       0.0 $top $casingFront $casingBack
    Add-BoxT 'Casing_Right' 'SecCasing' (-0.5)     $innerRight 0.0 $top $casingFront $casingBack
    Add-BoxT 'Casing_Head'  'SecCasing' $innerRight $innerLeft $headInner $top $casingFront $casingBack
    Add-BoxT 'Casing_Lip_Left'  'SecCasingEdge' $lipLeft  $innerLeft 0.0 1.895 $lipZ $casingFront
    Add-BoxT 'Casing_Lip_Right' 'SecCasingEdge' $innerRight $lipRight 0.0 1.895 $lipZ $casingFront
    Add-BoxT 'Casing_Lip_Head'  'SecCasingEdge' $lipRight $lipLeft 1.895 $headInner $lipZ $casingFront
    Add-BoxT 'Reveal_Left'  'SecReveal' $lipLeft  $innerLeft 0.0 1.895 (-0.165) (-0.05)
    Add-BoxT 'Reveal_Right' 'SecReveal' $innerRight $lipRight 0.0 1.895 (-0.165) (-0.05)
    Add-BoxT 'Reveal_Head'  'SecReveal' $lipRight $lipLeft 1.89 $headInner (-0.165) (-0.05)

    # Leaves: left leaf (viewer's left) x 0.5..1.395, right leaf x -0.395..0.5.
    $leaves = @(
        @{ prefix = 'Leaf_Left';  x0 = 0.5;    x1 = 1.395 },
        @{ prefix = 'Leaf_Right'; x0 = -0.395; x1 = 0.5 }
    )
    foreach ($leaf in $leaves) {
        $g = $leaf.prefix
        $x0 = [double]$leaf.x0
        $x1 = [double]$leaf.x1
        Add-Group "$($g)_Core" 'SecLeafEdge'
        Add-QuadT @($x1, $leafY0, $leafCoreBack) @($x1, $leafY0, $leafCoreFront) @($x1, $leafY1, $leafCoreFront) @($x1, $leafY1, $leafCoreBack) @(1, 0, 0)
        Add-QuadT @($x0, $leafY0, $leafCoreFront) @($x0, $leafY0, $leafCoreBack) @($x0, $leafY1, $leafCoreBack) @($x0, $leafY1, $leafCoreFront) @(-1, 0, 0)
        Add-QuadT @($x0, $leafY1, $leafCoreBack) @($x1, $leafY1, $leafCoreBack) @($x1, $leafY1, $leafCoreFront) @($x0, $leafY1, $leafCoreFront) @(0, 1, 0)
        Add-QuadT @($x0, $leafY0, $leafCoreFront) @($x1, $leafY0, $leafCoreFront) @($x1, $leafY0, $leafCoreBack) @($x0, $leafY0, $leafCoreBack) @(0, -1, 0)

        Add-Group "$($g)_Front" 'SecDoorFace'
        Add-QuadT @($x1, $leafY0, $leafFaceFront) @($x0, $leafY0, $leafFaceFront) @($x0, $leafY1, $leafFaceFront) @($x1, $leafY1, $leafFaceFront) @(0, 0, -1) @(
            @(0, 0), @(1, 0), @(1, 1), @(0, 1))
        Add-Group "$($g)_Back" 'SecDoorFace'
        Add-QuadT @($x0, $leafY0, $leafFaceBack) @($x1, $leafY0, $leafFaceBack) @($x1, $leafY1, $leafFaceBack) @($x0, $leafY1, $leafFaceBack) @(0, 0, 1) @(
            @(0, 0), @(1, 0), @(1, 1), @(0, 1))
    }
    Save-Obj $fileName $modelName
}

Build-DoubleModel 'security_door_double.obj' 'security_door_double' 1.0 0.0
Build-DoubleModel 'security_door_double_3x3.obj' 'security_door_double_3x3' 1.5 0.25
