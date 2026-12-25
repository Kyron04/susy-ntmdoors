param(
  [string]$OutDir = $PSScriptRoot
)

# Builds the Industrial Renewal-inspired Razor Wire fence-top coil preview model from procedural geometry:
#   razor_wire.obj         preview-space OBJ (1 unit = 1 block, Y up, front +Z, 16 px = 1 block)
#   razor_wire.mtl         preview materials RazorDark / RazorSteel
#   razor_wire.bbmodel     Blockbench 5 Generic Model project (pixel space, 16 px = 1 block)
#   razor_wire_dark.png    16x16 dark charcoal coil-wire tile
#   razor_wire_steel.png   16x16 galvanized silver razor-clip / support-frame tile
#
# Source and preview model for the in-game Razor Wire block (ntmdoors:razor_wire).
# convert_to_mod.ps1 builds the runtime three-group OBJ and copies both textures into the mod.
#
# Geometry (1 block = 16 px, origin = bottom centre of a 16x16x16 px cell):
#   Coil_Loops      4-turn octagonal helix along X (4 px pitch, 8 dark 0.5 px bars per turn).
#                   Turn 1 starts at x = -8 px and turn 4 ends at x = +8 px, so a same-facing
#                   neighbour at x = +16 px picks up the wire exactly at the shared block face.
#   Razor_Clips     24 light silver flat two-sided clip plates per turn (3 per octagon side), 1.1 px radial
#   Support_Frames  two Y-shaped tripod end frames at x = +/-8 px (post + two 22.5-degree arms);
#                   the incoming frame is always drawn, the outgoing frame is hidden when the wire continues

$ErrorActionPreference = 'Stop'
$inv = [System.Globalization.CultureInfo]::InvariantCulture
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

# ---------------------------------------------------------------- vector helpers
function VAdd([double[]]$a, [double[]]$b) { return [double[]]@(($a[0] + $b[0]), ($a[1] + $b[1]), ($a[2] + $b[2])) }
function VSub([double[]]$a, [double[]]$b) { return [double[]]@(($a[0] - $b[0]), ($a[1] - $b[1]), ($a[2] - $b[2])) }
function VScale([double[]]$a, [double]$s) { return [double[]]@(($a[0] * $s), ($a[1] * $s), ($a[2] * $s)) }
function VDot([double[]]$a, [double[]]$b) { return ($a[0] * $b[0] + $a[1] * $b[1] + $a[2] * $b[2]) }
function VCross([double[]]$a, [double[]]$b) {
  return [double[]]@(
    ($a[1] * $b[2] - $a[2] * $b[1]),
    ($a[2] * $b[0] - $a[0] * $b[2]),
    ($a[0] * $b[1] - $a[1] * $b[0]))
}
function VNorm([double[]]$a) {
  $len = [Math]::Sqrt($a[0] * $a[0] + $a[1] * $a[1] + $a[2] * $a[2])
  if ($len -le 1e-9) { return [double[]]@(0, 0, 0) }
  return [double[]]@(($a[0] / $len), ($a[1] / $len), ($a[2] / $len))
}
function RoundN([double]$value, [int]$digits = 5) {
  return [Math]::Round($value, $digits, [MidpointRounding]::AwayFromZero)
}
function RoundP([double[]]$p, [int]$digits = 5) {
  return [double[]]@((RoundN $p[0] $digits), (RoundN $p[1] $digits), (RoundN $p[2] $digits))
}

function New-Tri([double[]]$a, [double[]]$b, [double[]]$c, [bool]$twoSided = $false) {
  return [pscustomobject]@{ A = $a; B = $b; C = $c; TwoSided = $twoSided }
}

# Adds a flat two-triangle plate in the plane spanned by $vAxis and $wAxis (vAxis x wAxis = normal).
# Marked two-sided so flat razor clips stay visible from both faces without back-side geometry.
function Add-PlaneQuad($list, [double[]]$c, [double[]]$vAxis, [double[]]$wAxis,
                       [double]$hv, [double]$hw) {
  $p0 = VAdd $c (VAdd (VScale $vAxis (-$hv)) (VScale $wAxis (-$hw)))
  $p1 = VAdd $c (VAdd (VScale $vAxis $hv) (VScale $wAxis (-$hw)))
  $p2 = VAdd $c (VAdd (VScale $vAxis $hv) (VScale $wAxis $hw))
  $p3 = VAdd $c (VAdd (VScale $vAxis (-$hv)) (VScale $wAxis $hw))
  $list.Add((New-Tri $p0 $p1 $p2 $true))
  $list.Add((New-Tri $p0 $p2 $p3 $true))
}

# Adds a closed box centred at $c with right-handed orthonormal axes $u, $v, $w (u x v = w) and half sizes.
function Add-OrientedBox($list, [double[]]$c, [double[]]$u, [double[]]$v, [double[]]$w,
                         [double]$hu, [double]$hv, [double]$hw) {
  $corners = @()
  for ($i = 0; $i -lt 8; $i++) {
    $sx = if (($i -band 1) -ne 0) { 1.0 } else { -1.0 }
    $sy = if (($i -band 2) -ne 0) { 1.0 } else { -1.0 }
    $sz = if (($i -band 4) -ne 0) { 1.0 } else { -1.0 }
    $p = $c
    $p = VAdd $p (VScale $u ($sx * $hu))
    $p = VAdd $p (VScale $v ($sy * $hv))
    $p = VAdd $p (VScale $w ($sz * $hw))
    $corners += ,$p
  }
  $faces = @(
    @(1, 3, 7, 5), # +U
    @(0, 4, 6, 2), # -U
    @(2, 6, 7, 3), # +V
    @(0, 1, 5, 4), # -V
    @(4, 5, 7, 6), # +W
    @(0, 2, 3, 1)  # -W
  )
  foreach ($f in $faces) {
    $list.Add((New-Tri $corners[$f[0]] $corners[$f[1]] $corners[$f[2]]))
    $list.Add((New-Tri $corners[$f[0]] $corners[$f[2]] $corners[$f[3]]))
  }
}

# ---------------------------------------------------------------- coil parameters
$CenterY = 8.0
$CenterZ = 0.0
$LoopCount = 4
$LoopPitch = 4.0          # 4 turns x 4 px = 16 px block, so the helix meets the next block at x = +8
$LoopStartX = -8.0        # turn 1 starts on the incoming block face
$LoopSide = 5.8
$OctHalf = [Math]::PI / 8.0
$CircumRadius = $LoopSide / (2.0 * [Math]::Sin($OctHalf))
$StepX = $LoopPitch / 8.0 # axial advance per octagon side makes each turn a helix segment
$BarHalf = 0.25          # 0.5 px x 0.5 px dark structural bar
$ClipWidthHalf = 0.29    # 0.58 px across the clip along the wire's axial frame
$ClipRadialHalf = 0.55   # 1.10 px across the wire (protrudes 0.3 px each side)
$ClipFractions = @(0.22, 0.50, 0.78)

$eX = [double[]]@(1, 0, 0)
$loopBars = @()
$loopClips = @()
for ($li = 0; $li -lt $LoopCount; $li++) {
  $turnX = $LoopStartX + $li * $LoopPitch
  $bars = New-Object System.Collections.Generic.List[object]
  $clips = New-Object System.Collections.Generic.List[object]
  for ($s = 0; $s -lt 8; $s++) {
    $a0 = $OctHalf + $s * [Math]::PI / 4.0
    $a1 = $a0 + [Math]::PI / 4.0
    $am = ($a0 + $a1) * 0.5
    $x0 = $turnX + $s * $StepX
    $x1 = $x0 + $StepX
    $v0 = [double[]]@($x0, ($CenterY + $CircumRadius * [Math]::Cos($a0)), ($CenterZ + $CircumRadius * [Math]::Sin($a0)))
    $v1 = [double[]]@($x1, ($CenterY + $CircumRadius * [Math]::Cos($a1)), ($CenterZ + $CircumRadius * [Math]::Sin($a1)))
    $sideVec = VSub $v1 $v0
    $barLen = [Math]::Sqrt((VDot $sideVec $sideVec))
    $tDir = VScale $sideVec (1.0 / $barLen)                         # tangent along the helical wire
    $nRad = [double[]]@(0.0, [Math]::Cos($am), [Math]::Sin($am))    # radial outward
    $bDir = VNorm (VCross $nRad $tDir)                               # axial-ish frame; tDir x bDir = nRad
    $barCenter = VScale (VAdd $v0 $v1) 0.5
    Add-OrientedBox $bars $barCenter $tDir $bDir $nRad ($barLen * 0.5) $BarHalf $BarHalf
    foreach ($frac in $ClipFractions) {
      $clipCenter = VAdd $v0 (VScale $sideVec $frac)
      # Flat clip plate spans the axial frame and radial N; its normal is the wire tangent.
      Add-PlaneQuad $clips $clipCenter $bDir $nRad $ClipWidthHalf $ClipRadialHalf
    }
  }
  $loopBars += ,[pscustomobject]@{ Name = ('Coil_Loop_' + ($li + 1)); Triangles = $bars }
  $loopClips += ,[pscustomobject]@{ Name = ('Razor_Clips_Loop_' + ($li + 1)); Triangles = $clips }
}

# ---------------------------------------------------------------- Y-shaped end supports
# The incoming frame (x = -8) is always drawn. The outgoing frame (x = +8) is a separate
# runtime group so the renderer can hide it when the next same-facing block continues the coil.
$supportIncomingTris = New-Object System.Collections.Generic.List[object]
$supportOutgoingTris = New-Object System.Collections.Generic.List[object]
$eY = [double[]]@(0, 1, 0)
$eZ = [double[]]@(0, 0, 1)
$SupportHalf = 0.45
$ArmAngle = 22.5 * [Math]::PI / 180.0
foreach ($sx in @(-1.0, 1.0)) {
  if ($sx -lt 0) { $supportTris = $supportIncomingTris } else { $supportTris = $supportOutgoingTris }
  $px = $sx * 8.0
  # Lower post y 0..8.
  Add-OrientedBox $supportTris ([double[]]@($px, 4.0, 0.0)) $eX $eY $eZ `
    $SupportHalf 4.0 $SupportHalf
  # Two upper arms: y 8..16 rotated +/-22.5 degrees around X at pivot (y=8, z=0).
  for ($arm = -1; $arm -le 1; $arm += 2) {
    $ang = $arm * $ArmAngle
    $c = [Math]::Cos($ang)
    $s = [Math]::Sin($ang)
    $uArmY = [double[]]@(0.0, $c, $s)
    $uArmZ = [double[]]@(0.0, (-$s), $c)
    $center = [double[]]@($px, (8.0 + 4.0 * $c), (4.0 * $s))
    Add-OrientedBox $supportTris $center $eX $uArmY $uArmZ $SupportHalf 4.0 $SupportHalf
  }
}
$supportsIncoming = [pscustomobject]@{ Name = 'Support_Incoming'; Triangles = $supportIncomingTris }
$supportsOutgoing = [pscustomobject]@{ Name = 'Support_Outgoing'; Triangles = $supportOutgoingTris }

# ---------------------------------------------------------------- bounds report
$minX = [double]::PositiveInfinity; $minY = [double]::PositiveInfinity; $minZ = [double]::PositiveInfinity
$maxX = [double]::NegativeInfinity; $maxY = [double]::NegativeInfinity; $maxZ = [double]::NegativeInfinity
$totalTris = 0
$allGroups = @()
foreach ($g in @($loopBars) + @($loopClips) + @($supportsIncoming) + @($supportsOutgoing)) { $allGroups += $g }
foreach ($g in $allGroups) {
  foreach ($tri in $g.Triangles) {
    $totalTris++
    foreach ($p in @($tri.A, $tri.B, $tri.C)) {
      if ($p[0] -lt $minX) { $minX = $p[0] }; if ($p[0] -gt $maxX) { $maxX = $p[0] }
      if ($p[1] -lt $minY) { $minY = $p[1] }; if ($p[1] -gt $maxY) { $maxY = $p[1] }
      if ($p[2] -lt $minZ) { $minZ = $p[2] }; if ($p[2] -gt $maxZ) { $maxZ = $p[2] }
    }
  }
}

# ---------------------------------------------------------------- textures (16x16)
Add-Type -AssemblyName System.Drawing
function PixelNoise([int]$x, [int]$y, [int]$seed) {
  [int64]$n = ([int64]$x * 374761393 + [int64]$y * 668265263 + [int64]$seed * 1442695041) % 2147483647
  if ($n -lt 0) { $n = -$n }
  $n = (($n -bxor ($n -shr 13)) * 1103515245 + 12345) % 2147483648
  if ($n -lt 0) { $n = -$n }
  return (($n % 1000) / 1000.0)
}
function Save-MetalTexture([string]$path, [int]$baseR, [int]$baseG, [int]$baseB, [int]$seed) {
  $bmp = New-Object System.Drawing.Bitmap 16, 16
  try {
    for ($y = 0; $y -lt 16; $y++) {
      for ($x = 0; $x -lt 16; $x++) {
        $fine = (PixelNoise $x $y $seed) - 0.5
        $coarse = (PixelNoise ([int][Math]::Floor($x / 4)) ([int][Math]::Floor($y / 4)) ($seed + 12)) - 0.5
        $delta = $fine * 8.0 + $coarse * 4.0
        $r = [Math]::Max(0, [Math]::Min(255, [int][Math]::Round($baseR + $delta)))
        $g = [Math]::Max(0, [Math]::Min(255, [int][Math]::Round($baseG + $delta)))
        $b = [Math]::Max(0, [Math]::Min(255, [int][Math]::Round($baseB + $delta)))
        $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($r, $g, $b))
      }
    }
    $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
  } finally { $bmp.Dispose() }
}
$darkTexPath = Join-Path $OutDir 'razor_wire_dark.png'
$steelTexPath = Join-Path $OutDir 'razor_wire_steel.png'
Save-MetalTexture $darkTexPath 58 60 64 71
Save-MetalTexture $steelTexPath 156 161 167 97

# ---------------------------------------------------------------- UV projection helper
function Get-Props([pscustomobject]$tri) {
  $p0 = $tri.A; $p1 = $tri.B; $p2 = $tri.C
  $n = VNorm (VCross (VSub $p1 $p0) (VSub $p2 $p0))
  $ax = [Math]::Abs($n[0]); $ay = [Math]::Abs($n[1]); $az = [Math]::Abs($n[2])
  $uvs = @()
  foreach ($p in @($p0, $p1, $p2)) {
    if ($az -ge $ax -and $az -ge $ay) { $u = $p[0]; $v = $p[1] }
    elseif ($ax -ge $ay) { $u = $p[2]; $v = $p[1] }
    else { $u = $p[0]; $v = $p[2] }
    $uvs += ,@(($u + 64.0), ($v + 64.0))
  }
  return [pscustomobject]@{ N = $n; Uv = $uvs }
}

# ---------------------------------------------------------------- OBJ export (preview blocks, 1 unit = 1 block)
$objPath = Join-Path $OutDir 'razor_wire.obj'
$obj = New-Object System.Collections.Generic.List[string]
$obj.Add('# Razor Wire fence-top coil section - preview model (runtime model is built by convert_to_mod.ps1)')
$obj.Add('# Preview space: 1 unit = 1 block, 16 px = 1 block, Y up, front +Z')
$obj.Add('# Bounds (px): x ' + (RoundN $minX 3) + '..' + (RoundN $maxX 3) + ', y ' + (RoundN $minY 3) +
         '..' + (RoundN $maxY 3) + ', z ' + (RoundN $minZ 3) + '..' + (RoundN $maxZ 3))
$obj.Add('mtllib razor_wire.mtl')
$vIndex = 0; $vtIndex = 0; $vnIndex = 0

function Write-ObjObject([string]$name, $tris, [string]$material) {
  $script:obj.Add('o ' + $name)
  $script:obj.Add('usemtl ' + $material)
  foreach ($tri in $tris) {
    $props = Get-Props $tri
    for ($i = 0; $i -lt 3; $i++) {
      $p = if ($i -eq 0) { $tri.A } elseif ($i -eq 1) { $tri.B } else { $tri.C }
      $script:obj.Add('v ' + (RoundN ($p[0] / 16.0) 6).ToString('0.000000', $inv) + ' ' +
                      (RoundN ($p[1] / 16.0) 6).ToString('0.000000', $inv) + ' ' +
                      (RoundN ($p[2] / 16.0) 6).ToString('0.000000', $inv))
      $script:vIndex++
    }
    for ($i = 0; $i -lt 3; $i++) {
      $uv = $props.Uv[$i]
      $script:obj.Add('vt ' + (RoundN ($uv[0] / 16.0) 6).ToString('0.000000', $inv) + ' ' +
                      (RoundN (1.0 - $uv[1] / 16.0) 6).ToString('0.000000', $inv))
      $script:vtIndex++
    }
    $script:obj.Add('vn ' + (RoundN $props.N[0] 6).ToString('0.000000', $inv) + ' ' +
                    (RoundN $props.N[1] 6).ToString('0.000000', $inv) + ' ' +
                    (RoundN $props.N[2] 6).ToString('0.000000', $inv))
    $script:vnIndex++
    $base = $script:vIndex - 3
    $vtBase = $script:vtIndex - 3
    $obj.Add('f ' + ($base + 1) + '/' + ($vtBase + 1) + '/' + $script:vnIndex + ' ' +
                     ($base + 2) + '/' + ($vtBase + 2) + '/' + $script:vnIndex + ' ' +
                     ($base + 3) + '/' + ($vtBase + 3) + '/' + $script:vnIndex)
  }
}
foreach ($g in $loopBars) { Write-ObjObject $g.Name $g.Triangles 'RazorDark' }
foreach ($g in $loopClips) { Write-ObjObject $g.Name $g.Triangles 'RazorSteel' }
Write-ObjObject $supportsIncoming.Name $supportsIncoming.Triangles 'RazorSteel'
Write-ObjObject $supportsOutgoing.Name $supportsOutgoing.Triangles 'RazorSteel'
[System.IO.File]::WriteAllLines($objPath, $obj, (New-Object System.Text.UTF8Encoding($false)))
$mtlPath = Join-Path $OutDir 'razor_wire.mtl'
[System.IO.File]::WriteAllLines($mtlPath, @(
  '# Razor Wire preview materials',
  'newmtl RazorDark',
  'Kd 0.24 0.25 0.27',
  'Ks 0.28 0.29 0.30',
  'Ns 32',
  'illum 2',
  'map_Kd razor_wire_dark.png',
  '',
  'newmtl RazorSteel',
  'Kd 0.63 0.65 0.68',
  'Ks 0.62 0.64 0.67',
  'Ns 72',
  'illum 2',
  'map_Kd razor_wire_steel.png'
), (New-Object System.Text.UTF8Encoding($false)))

# ---------------------------------------------------------------- Blockbench project
function New-EmbeddedTexture([string]$file, [string]$id, [bool]$default) {
  $bytes = [System.IO.File]::ReadAllBytes((Join-Path $OutDir $file))
  return [ordered]@{
    path = ''
    name = $file
    folder = ''
    namespace = ''
    id = $id
    group = ''
    scope = 0
    width = 16
    height = 16
    uv_width = 16
    uv_height = 16
    particle = $default
    use_as_default = $default
    layers_enabled = $false
    sync_to_project = ''
    file_format = 'png'
    render_mode = 'default'
    render_sides = 'auto'
    wrap_mode = 'repeat'
    pbr_channel = 'color'
    fps = 7
    force_translucent = $false
    frame_time = 1
    frame_order_type = 'loop'
    frame_order = ''
    frame_interpolate = $false
    visible = $true
    internal = $true
    saved = $false
    uuid = ([guid]::NewGuid()).ToString()
    relative_path = ''
    source = ('data:image/png;base64,' + [Convert]::ToBase64String($bytes))
  }
}
$darkTexEntry = New-EmbeddedTexture 'razor_wire_dark.png' '0' $true
$steelTexEntry = New-EmbeddedTexture 'razor_wire_steel.png' '1' $false

function New-MeshElement([string]$name, $tris, [string]$textureUuid, [string]$shading) {
  $vertices = [ordered]@{}
  $sigToKey = @{}
  $coords = @()
  foreach ($tri in $tris) {
    foreach ($p in @($tri.A, $tri.B, $tri.C)) {
      $rp = RoundP $p 4
      $sig = $rp[0].ToString('0.####', $inv) + ',' + $rp[1].ToString('0.####', $inv) + ',' + $rp[2].ToString('0.####', $inv)
      if (-not $sigToKey.ContainsKey($sig)) {
        $key = 'p' + $coords.Count
        $sigToKey[$sig] = $key
        $vertices[$key] = @($rp[0], $rp[1], $rp[2])
        $coords += [pscustomobject]@{ Key = $key; P = $rp }
      }
    }
  }
  $faces = [ordered]@{}
  $fi = 0
  foreach ($tri in $tris) {
    $props = Get-Props $tri
    $keys = @()
    $uvJson = [ordered]@{}
    $pts = @($tri.A, $tri.B, $tri.C)
    for ($i = 0; $i -lt 3; $i++) {
      $rp = RoundP $pts[$i] 4
      $sig = $rp[0].ToString('0.####', $inv) + ',' + $rp[1].ToString('0.####', $inv) + ',' + $rp[2].ToString('0.####', $inv)
      $key = $sigToKey[$sig]
      $keys += $key
      $uv = $props.Uv[$i]
      $uvJson[$key] = @((RoundN $uv[0] 3), (RoundN $uv[1] 3))
    }
    $faces['f' + $fi] = [ordered]@{
      vertices = @($keys[0], $keys[1], $keys[2])
      uv = $uvJson
      texture = $textureUuid
    }
    $fi++
  }
  return [ordered]@{
    name = $name
    type = 'mesh'
    uuid = ([guid]::NewGuid()).ToString()
    origin = @(0, 0, 0)
    rotation = @(0, 0, 0)
    shading = $shading
    visibility = $true
    export = $true
    locked = $false
    render_order = 'default'
    color = 0
    vertices = $vertices
    faces = $faces
  }
}

$elements = @()
$barElements = @()
foreach ($g in $loopBars) {
  $el = New-MeshElement $g.Name $g.Triangles $darkTexEntry.uuid 'flat'
  $elements += $el; $barElements += $el
}
$clipElements = @()
foreach ($g in $loopClips) {
  $el = New-MeshElement $g.Name $g.Triangles $steelTexEntry.uuid 'flat'
  $elements += $el; $clipElements += $el
}
$supportIncomingElement = New-MeshElement $supportsIncoming.Name $supportsIncoming.Triangles $steelTexEntry.uuid 'flat'
$supportOutgoingElement = New-MeshElement $supportsOutgoing.Name $supportsOutgoing.Triangles $steelTexEntry.uuid 'flat'
$elements += $supportIncomingElement
$elements += $supportOutgoingElement

function New-Group([string]$name, [double[]]$origin, $children) {
  return [ordered]@{
    name = $name
    uuid = ([guid]::NewGuid()).ToString()
    export = $true
    locked = $false
    scope = 0
    selected = $false
    visibility = $true
    _static = [ordered]@{ properties = [ordered]@{}; temp_data = [ordered]@{} }
    origin = $origin
    rotation = @(0, 0, 0)
    color = 0
    children = @($children)
    reset = $false
    shade = $true
    mirror_uv = $false
    autouv = 0
    isOpen = $true
    primary_selected = $false
  }
}

$barsGroup = New-Group 'Coil_Loops' @(0, 8, 0) @($barElements | ForEach-Object { $_.uuid })
$clipsGroup = New-Group 'Razor_Clips' @(0, 8, 0) @($clipElements | ForEach-Object { $_.uuid })
$supportIncomingGroup = New-Group 'Support_Incoming' @(0, 8, 0) @($supportIncomingElement.uuid)
$supportOutgoingGroup = New-Group 'Support_Outgoing' @(0, 8, 0) @($supportOutgoingElement.uuid)
$groups = @($barsGroup, $clipsGroup, $supportIncomingGroup, $supportOutgoingGroup)
$outliner = @(
  [ordered]@{ uuid = $barsGroup.uuid; isOpen = $true; children = @($barElements | ForEach-Object { $_.uuid }) },
  [ordered]@{ uuid = $clipsGroup.uuid; isOpen = $true; children = @($clipElements | ForEach-Object { $_.uuid }) },
  [ordered]@{ uuid = $supportIncomingGroup.uuid; isOpen = $true; children = @($supportIncomingElement.uuid) },
  [ordered]@{ uuid = $supportOutgoingGroup.uuid; isOpen = $true; children = @($supportOutgoingElement.uuid) }
)

$doc = [ordered]@{
  meta = [ordered]@{ format_version = '5.0'; model_format = 'free'; box_uv = $false }
  name = 'razor_wire'
  model_identifier = 'ntmdoors_razor_wire'
  visible_box = @(1, 1, 1)
  variable_placeholders = ''
  variable_placeholder_buttons = @()
  resolution = [ordered]@{ width = 16; height = 16 }
  elements = @($elements)
  groups = $groups
  outliner = $outliner
  textures = @($darkTexEntry, $steelTexEntry)
  animations = @()
}
$bbPath = Join-Path $OutDir 'razor_wire.bbmodel'
$json = $doc | ConvertTo-Json -Depth 30 -Compress
[System.IO.File]::WriteAllText($bbPath, $json, (New-Object System.Text.UTF8Encoding($false)))

# ---------------------------------------------------------------- report
$barsTris = ($loopBars | ForEach-Object { $_.Triangles.Count } | Measure-Object -Sum).Sum
$clipsTris = ($loopClips | ForEach-Object { $_.Triangles.Count } | Measure-Object -Sum).Sum
$supportTriCount = $supportIncomingTris.Count + $supportOutgoingTris.Count
"triangles: $totalTris (loops=$barsTris, clips=$clipsTris, supports=$supportTriCount)"
"elements: $($elements.Count) meshes, 4 helical turns, 4 clip sets, 2 support-frame meshes"
"bounds px: x $((RoundN $minX 3))..$((RoundN $maxX 3)), y $((RoundN $minY 3))..$((RoundN $maxY 3)), z $((RoundN $minZ 3))..$((RoundN $maxZ 3))"
"bounds blocks: x $(RoundN ($minX / 16.0) 4)..$(RoundN ($maxX / 16.0) 4), y $(RoundN ($minY / 16.0) 4)..$(RoundN ($maxY / 16.0) 4), z $(RoundN ($minZ / 16.0) 4)..$(RoundN ($maxZ / 16.0) 4)"
"wrote razor_wire.obj, razor_wire.mtl, razor_wire_dark.png, razor_wire_steel.png, razor_wire.bbmodel"
