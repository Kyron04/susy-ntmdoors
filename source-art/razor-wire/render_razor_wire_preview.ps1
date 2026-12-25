param(
  [string]$ModelPath = (Join-Path $PSScriptRoot 'razor_wire.bbmodel'),
  [string]$OutPath = (Join-Path $PSScriptRoot 'preview_razor_wire.png')
)

# Software-renders the model preview sheet directly from razor_wire.bbmodel.
# Left panel: isolated coil with the 16x16x16 px block cell bounds.
# Right panel: tiling check with two same-facing sections on a preview-only chain-link fence top;
# the first section's outgoing Y frame is hidden as it would be by the renderer next to a neighbour.
# The fence context is generated here only for the preview image and is not in the model files.

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

function Normalize([double[]]$a) {
  $l = [Math]::Sqrt($a[0] * $a[0] + $a[1] * $a[1] + $a[2] * $a[2])
  if ($l -le 1e-9) { return [double[]]@(0, 0, 0) }
  return [double[]]@(($a[0] / $l), ($a[1] / $l), ($a[2] / $l))
}
function Cross([double[]]$a, [double[]]$b) {
  return [double[]]@(
    ($a[1] * $b[2] - $a[2] * $b[1]),
    ($a[2] * $b[0] - $a[0] * $b[2]),
    ($a[0] * $b[1] - $a[1] * $b[0]))
}
function Dot([double[]]$a, [double[]]$b) { return ($a[0] * $b[0] + $a[1] * $b[1] + $a[2] * $b[2]) }
function SubV([double[]]$a, [double[]]$b) { return [double[]]@(($a[0] - $b[0]), ($a[1] - $b[1]), ($a[2] - $b[2])) }
function AddV([double[]]$a, [double[]]$b) { return [double[]]@(($a[0] + $b[0]), ($a[1] + $b[1]), ($a[2] + $b[2])) }
function ScaleV([double[]]$a, [double]$s) { return [double[]]@(($a[0] * $s), ($a[1] * $s), ($a[2] * $s)) }
function ClampByte([double]$v) { return [int][Math]::Max(0, [Math]::Min(255, [Math]::Round($v))) }

$model = Get-Content -Raw $ModelPath | ConvertFrom-Json

# Average colour of each embedded texture (resolved by name from the files beside this script).
$texAvg = @{}
foreach ($t in $model.textures) {
  $txPath = Join-Path $PSScriptRoot $t.name
  $bmp = [System.Drawing.Bitmap]::FromFile($txPath)
  [int64]$sumR = 0; [int64]$sumG = 0; [int64]$sumB = 0
  for ($ty = 0; $ty -lt $bmp.Height; $ty++) {
    for ($tx = 0; $tx -lt $bmp.Width; $tx++) {
      $col = $bmp.GetPixel($tx, $ty)
      $sumR += $col.R; $sumG += $col.G; $sumB += $col.B
    }
  }
  $count = $bmp.Width * $bmp.Height
  $bmp.Dispose()
  $texAvg[$t.uuid] = [double[]]@(($sumR / [double]$count), ($sumG / [double]$count), ($sumB / [double]$count))
}

# ---------------------------------------------------------------- model triangles (pixel space)
$modelTris = New-Object System.Collections.Generic.List[object]
foreach ($el in $model.elements) {
  if ($el.type -ne 'mesh') { continue }
  $vmap = @{}
  foreach ($prop in $el.vertices.PSObject.Properties) {
    $v = $prop.Value
    $vmap[$prop.Name] = [double[]]@([double]$v[0], [double]$v[1], [double]$v[2])
  }
  foreach ($fprop in $el.faces.PSObject.Properties) {
    $face = $fprop.Value
    $ks = @($face.vertices)
    $p0 = $vmap[$ks[0]]; $p1 = $vmap[$ks[1]]; $p2 = $vmap[$ks[2]]
    $n = Normalize (Cross (SubV $p1 $p0) (SubV $p2 $p0))
    $c = ScaleV (AddV $p0 (AddV $p1 $p2)) (1.0 / 3.0)
    $baseCol = $texAvg[$face.texture]
    if ($null -eq $baseCol) { $baseCol = [double[]]@(150, 150, 150) }
    $twoSided = $false
    if ($el.name -like 'Razor_Clips*') { $twoSided = $true }
    $modelTris.Add([pscustomobject]@{
      P0 = $p0; P1 = $p1; P2 = $p2; N = $n; C = $c; Kind = 0; TwoSided = $twoSided
      Name = $el.name; R = $baseCol[0]; G = $baseCol[1]; B = $baseCol[2]
    })
  }
}

# ---------------------------------------------------------------- preview-only fence context
function Add-ContextTri($list, [double[]]$a, [double[]]$b, [double[]]$c, [double[]]$base) {
  $n = Normalize (Cross (SubV $b $a) (SubV $c $a))
  $cen = ScaleV (AddV $a (AddV $b $c)) (1.0 / 3.0)
  $list.Add([pscustomobject]@{
    P0 = $a; P1 = $b; P2 = $c; N = $n; C = $cen; Kind = 1
    R = $base[0]; G = $base[1]; B = $base[2]
  })
}
function Add-ContextBox($list, [double]$x0, [double]$x1, [double]$y0, [double]$y1, [double]$z0, [double]$z1, [double[]]$col) {
  $p = @(
    [double[]]@($x0, $y0, $z0), [double[]]@($x1, $y0, $z0), [double[]]@($x1, $y1, $z0), [double[]]@($x0, $y1, $z0),
    [double[]]@($x0, $y0, $z1), [double[]]@($x1, $y0, $z1), [double[]]@($x1, $y1, $z1), [double[]]@($x0, $y1, $z1)
  )
  $quads = @(@(0,1,2,3), @(5,4,7,6), @(4,0,3,7), @(1,5,6,2), @(3,2,6,7), @(4,5,1,0))
  foreach ($q in $quads) {
    Add-ContextTri $list $p[$q[0]] $p[$q[1]] $p[$q[2]] $col
    Add-ContextTri $list $p[$q[0]] $p[$q[2]] $p[$q[3]] $col
  }
}
function Add-ContextWire($list, [double[]]$a, [double[]]$b, [double]$thick, [double[]]$col) {
  $dx = $b[0] - $a[0]; $dy = $b[1] - $a[1]
  $len = [Math]::Sqrt($dx * $dx + $dy * $dy)
  if ($len -le 1e-6) { return }
  $nx = -$dy / $len * $thick * 0.5
  $ny = $dx / $len * $thick * 0.5
  $p0 = [double[]]@(($a[0] + $nx), ($a[1] + $ny), $a[2])
  $p1 = [double[]]@(($b[0] + $nx), ($b[1] + $ny), $b[2])
  $p2 = [double[]]@(($b[0] - $nx), ($b[1] - $ny), $b[2])
  $p3 = [double[]]@(($a[0] - $nx), ($a[1] - $ny), $a[2])
  Add-ContextTri $list $p0 $p1 $p2 $col
  Add-ContextTri $list $p0 $p2 $p3 $col
  Add-ContextTri $list $p0 $p2 $p1 $col
  Add-ContextTri $list $p0 $p3 $p2 $col
}

$fenceTris = New-Object System.Collections.Generic.List[object]
$railCol = [double[]]@(78, 86, 97)
$postCol = [double[]]@(64, 72, 82)
$meshCol = [double[]]@(70, 78, 88)
Add-ContextBox $fenceTris -8.4 24.4 -1.3 0.0 -0.8 0.8 $railCol
Add-ContextBox $fenceTris -8.4 -6.6 -22.0 0.0 -0.8 0.8 $postCol
Add-ContextBox $fenceTris 6.8 8.8 -22.0 0.0 -0.8 0.8 $postCol
Add-ContextBox $fenceTris 22.6 24.4 -22.0 0.0 -0.8 0.8 $postCol
Add-ContextBox $fenceTris -8.4 24.4 -22.6 -21.6 -0.6 0.6 $railCol
foreach ($panel in @(@(-6.6, 6.8), @(8.8, 22.6))) {
  $x0 = $panel[0]; $x1 = $panel[1]
  for ($k = -14; $k -le 14; $k++) {
    foreach ($sign in @(1.0, -1.0)) {
      $ya0 = -21.6 + $k * 3.0
      $pa = [double[]]@($x0, $ya0, 0)
      $pb = [double[]]@($x1, ($ya0 + $sign * ($x1 - $x0)), 0)
      $t0 = 0.0; $t1 = 1.0
      $dy = $pb[1] - $pa[1]
      if ($dy -ne 0) {
        if ($pb[1] -lt -21.6) { $t1 = [Math]::Min($t1, (-21.6 - $pa[1]) / $dy) }
        if ($pb[1] -gt -1.0) { $t1 = [Math]::Min($t1, (-1.0 - $pa[1]) / $dy) }
        if ($pa[1] -lt -21.6) { $t0 = [Math]::Max($t0, (-21.6 - $pa[1]) / $dy) }
        if ($pa[1] -gt -1.0) { $t0 = [Math]::Max($t0, (-1.0 - $pa[1]) / $dy) }
      }
      if ($t1 -gt $t0) {
        $qa = [double[]]@(($pa[0] + ($pb[0] - $pa[0]) * $t0), ($pa[1] + $dy * $t0), 0)
        $qb = [double[]]@(($pa[0] + ($pb[0] - $pa[0]) * $t1), ($pa[1] + $dy * $t1), 0)
        Add-ContextWire $fenceTris $qa $qb 0.32 $meshCol
      }
    }
  }
}

$light = Normalize ([double[]]@(-0.42, 0.78, 0.46))

function Project-Point([double[]]$p, [double[]]$eye, [double[]]$right, [double[]]$up, [double[]]$fwd,
                       [double]$focal, [double]$cx, [double]$cy) {
  $d = SubV $p $eye
  $depth = Dot $d $fwd
  if ($depth -le 0.1) { return $null }
  $u = Dot $d $right
  $v = Dot $d $up
  return [pscustomobject]@{
    X = ($cx + ($u * $focal / $depth))
    Y = ($cy - ($v * $focal / $depth))
    Depth = $depth
  }
}

function Render-Scene($g, $baseTris, $contextTris, [double[]]$eye, [double[]]$target, [double]$focal,
                      [double]$cx, [double]$cy, $offsets, [bool]$drawBounds) {
  $fwd = Normalize (SubV $target $eye)
  $right = Normalize (Cross $fwd ([double[]]@(0, 1, 0)))
  $up = Cross $right $fwd
  $drawList = New-Object System.Collections.Generic.List[object]

  foreach ($slot in $offsets) {
    $off = $slot.Offset
    foreach ($t in $baseTris) {
      if ($slot.HideOutgoing -and $t.Name -eq 'Support_Outgoing') { continue }
      $p0 = AddV $t.P0 $off; $p1 = AddV $t.P1 $off; $p2 = AddV $t.P2 $off
      $c = AddV $t.C $off
      $viewDir = SubV $eye $c
      $n = $t.N
      if ($t.TwoSided) {
        if ((Dot $n $viewDir) -le 0.0) { $n = ScaleV $n -1.0 }
      } elseif ((Dot $n $viewDir) -le 0.0) {
        continue
      }
      $s0 = Project-Point $p0 $eye $right $up $fwd $focal $cx $cy
      $s1 = Project-Point $p1 $eye $right $up $fwd $focal $cx $cy
      $s2 = Project-Point $p2 $eye $right $up $fwd $focal $cx $cy
      if ($null -eq $s0 -or $null -eq $s1 -or $null -eq $s2) { continue }
      $diff = [Math]::Max(0.0, (Dot $n $light))
      $viewN = Normalize $viewDir
      $half = Normalize (AddV $light $viewN)
      $spec = [Math]::Pow([Math]::Max(0.0, (Dot $n $half)), 20.0)
      $inten = 0.44 + 0.58 * $diff + 0.38 * $spec
      $specBoost = 255.0 * 0.24 * $spec
      [void]$drawList.Add([pscustomobject]@{
        Depth = ($s0.Depth + $s1.Depth + $s2.Depth) / 3.0
        S0 = $s0; S1 = $s1; S2 = $s2
        Col = [System.Drawing.Color]::FromArgb(255,
          (ClampByte ($t.R * $inten + $specBoost)),
          (ClampByte ($t.G * $inten + $specBoost)),
          (ClampByte ($t.B * $inten + $specBoost)))
      })
    }
  }
  foreach ($t in $contextTris) {
    $c = $t.C
    $n = $t.N
    $viewDir = SubV $eye $c
    if ((Dot $n $viewDir) -le 0.0) { $n = ScaleV $n -1.0 }
    $s0 = Project-Point $t.P0 $eye $right $up $fwd $focal $cx $cy
    $s1 = Project-Point $t.P1 $eye $right $up $fwd $focal $cx $cy
    $s2 = Project-Point $t.P2 $eye $right $up $fwd $focal $cx $cy
    if ($null -eq $s0 -or $null -eq $s1 -or $null -eq $s2) { continue }
    $diff = [Math]::Max(0.0, (Dot $n $light))
    $inten = 0.65 + 0.45 * $diff
    [void]$drawList.Add([pscustomobject]@{
      Depth = ($s0.Depth + $s1.Depth + $s2.Depth) / 3.0
      S0 = $s0; S1 = $s1; S2 = $s2
      Col = [System.Drawing.Color]::FromArgb(255,
        (ClampByte ($t.R * $inten)),
        (ClampByte ($t.G * $inten)),
        (ClampByte ($t.B * $inten)))
    })
  }

  $sorted = $drawList | Sort-Object Depth -Descending
  foreach ($rec in $sorted) {
    $pts = [System.Drawing.PointF[]]@(
      [System.Drawing.PointF]::new([float]$rec.S0.X, [float]$rec.S0.Y),
      [System.Drawing.PointF]::new([float]$rec.S1.X, [float]$rec.S1.Y),
      [System.Drawing.PointF]::new([float]$rec.S2.X, [float]$rec.S2.Y)
    )
    $brush = New-Object System.Drawing.SolidBrush $rec.Col
    $g.FillPolygon($brush, $pts)
    $brush.Dispose()
  }

  if ($drawBounds) {
    $bx0 = -8.0; $bx1 = 8.0; $by0 = 0.0; $by1 = 16.0; $bz0 = -8.0; $bz1 = 8.0
    $corners = @(
      [double[]]@($bx0, $by0, $bz0), [double[]]@($bx1, $by0, $bz0), [double[]]@($bx1, $by1, $bz0), [double[]]@($bx0, $by1, $bz0),
      [double[]]@($bx0, $by0, $bz1), [double[]]@($bx1, $by0, $bz1), [double[]]@($bx1, $by1, $bz1), [double[]]@($bx0, $by1, $bz1)
    )
    $proj = @()
    foreach ($cp in $corners) { $proj += (Project-Point $cp $eye $right $up $fwd $focal $cx $cy) }
    $edges = @(@(0,1), @(1,2), @(2,3), @(3,0), @(4,5), @(5,6), @(6,7), @(7,4), @(0,4), @(1,5), @(2,6), @(3,7))
    $pen = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(135, 95, 205, 235)), 2.2
    $pen.DashPattern = [single[]]@(6.0, 4.0)
    foreach ($e in $edges) {
      $pa = $proj[$e[0]]; $pb = $proj[$e[1]]
      if ($null -eq $pa -or $null -eq $pb) { continue }
      $g.DrawLine($pen, [float]$pa.X, [float]$pa.Y, [float]$pb.X, [float]$pb.Y)
    }
    $pen.Dispose()
  }
}

# ---------------------------------------------------------------- sheet layout
$W = 1200; $H = 720; $S = 2
$sheet = New-Object System.Drawing.Bitmap ($W * $S), ($H * $S)
$g = [System.Drawing.Graphics]::FromImage($sheet)
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
$g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
$g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit

$bgRect = New-Object System.Drawing.Rectangle 0, 0, ($W * $S), ($H * $S)
$bgBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush $bgRect,
  ([System.Drawing.Color]::FromArgb(255, 29, 35, 44)), ([System.Drawing.Color]::FromArgb(255, 12, 16, 21)), 90
$g.FillRectangle($bgBrush, $bgRect)
$bgBrush.Dispose()

function Px([double]$v) { return [int][Math]::Round($v * $S) }

$panelBrush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 23, 30, 39))
$panelPen = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(110, 78, 94, 112)), 1.5
$leftRect = New-Object System.Drawing.Rectangle (Px 28), (Px 108), (Px 558), (Px 520)
$rightRect = New-Object System.Drawing.Rectangle (Px 614), (Px 108), (Px 558), (Px 520)
$g.FillRectangle($panelBrush, $leftRect); $g.DrawRectangle($panelPen, $leftRect)
$g.FillRectangle($panelBrush, $rightRect); $g.DrawRectangle($panelPen, $rightRect)
$gridPen = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(14, 130, 160, 190)), 1.0
foreach ($rect in @($leftRect, $rightRect)) {
  for ($gy = $rect.Top + 40; $gy -lt $rect.Bottom; $gy += 40) {
    $g.DrawLine($gridPen, $rect.Left, $gy, $rect.Right, $gy)
  }
  for ($gx = $rect.Left + 40; $gx -lt $rect.Right; $gx += 40) {
    $g.DrawLine($gridPen, $gx, $rect.Top, $gx, $rect.Bottom)
  }
}
$gridPen.Dispose()
$panelBrush.Dispose(); $panelPen.Dispose()

# Left: isolated coil, 3/4 view with block bounds.
$noContext = New-Object System.Collections.Generic.List[object]
$singleOffset = New-Object System.Collections.Generic.List[object]
$singleOffset.Add([pscustomobject]@{ Offset = [double[]]@(0, 0, 0); HideOutgoing = $false })
$leftTarget = [double[]]@(0, 8, 0)
$leftDir = Normalize ([double[]]@(-0.58, 0.28, 1.0))
$leftEye = AddV $leftTarget (ScaleV $leftDir 46.0)
Render-Scene $g $modelTris $noContext $leftEye $leftTarget 1120.0 (Px 307) (Px 370) $singleOffset $true

# Right: two tiled sections on a preview-only chain-link fence top.
$twoOffsets = New-Object System.Collections.Generic.List[object]
$twoOffsets.Add([pscustomobject]@{ Offset = [double[]]@(0, 0, 0); HideOutgoing = $true })
$twoOffsets.Add([pscustomobject]@{ Offset = [double[]]@(16, 0, 0); HideOutgoing = $false })
$rightTarget = [double[]]@(8, -4.0, 0)
$rightDir = Normalize ([double[]]@(-0.30, 0.18, 1.0))
$rightEye = AddV $rightTarget (ScaleV $rightDir 94.0)
Render-Scene $g $modelTris $fenceTris $rightEye $rightTarget 1140.0 (Px 893) (Px 362) $twoOffsets $false

# ---------------------------------------------------------------- text
$white = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 240, 243, 247))
$muted = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 158, 172, 187))
$dim = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 118, 132, 148))
$cyan = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 104, 211, 238))
$titleFont = New-Object System.Drawing.Font('Segoe UI', (26 * $S), [System.Drawing.FontStyle]::Bold)
$subFont = New-Object System.Drawing.Font('Segoe UI', (11.5 * $S), [System.Drawing.FontStyle]::Regular)
$labelFont = New-Object System.Drawing.Font('Segoe UI', (11 * $S), [System.Drawing.FontStyle]::Bold)
$smallFont = New-Object System.Drawing.Font('Segoe UI', (9.5 * $S), [System.Drawing.FontStyle]::Regular)
$tinyFont = New-Object System.Drawing.Font('Consolas', (8.5 * $S), [System.Drawing.FontStyle]::Regular)

$g.DrawString('RAZOR WIRE', $titleFont, $white, (Px 28), (Px 20))
$g.DrawString('Original procedural fence-top coil section  |  in game as ntmdoors:razor_wire', $subFont, $muted, (Px 30), (Px 67))
$g.DrawString('MODEL PREVIEW', $labelFont, $cyan, (Px 728), (Px 42))
$g.DrawString('block cell 16 x 16 x 16 px', $smallFont, $dim, (Px 728), (Px 64))

$g.DrawString('ISOLATED SECTION  /  3/4 VIEW', $labelFont, $cyan, (Px 46), (Px 124))
$g.DrawString('1-block section  |  4-turn helical coil  |  96 razor clips  |  2 Y frames  |  648 tris', $smallFont, $white, (Px 46), (Px 638))
$g.DrawString('Continuous 0.5 px dark wire, 4 px pitch; flat two-sided clips; Y frames from y 0 to 16 px.', $smallFont, $muted, (Px 46), (Px 658))
$g.DrawString('Cyan dashed cell = 16 x 16 x 16 px (1 block).', $tinyFont, $dim, (Px 46), (Px 680))

$g.DrawString('TILING CHECK  /  TWO SECTIONS ON FENCE TOP', $labelFont, $cyan, (Px 632), (Px 124))
$g.DrawString('Two same-facing sections tiled on a preview-only chain-link fence.', $smallFont, $white, (Px 632), (Px 638))
$g.DrawString('Wire runs straight across the seam; the first section hides its outgoing Y frame.', $smallFont, $muted, (Px 632), (Px 658))
$g.DrawString('Files: razor_wire.bbmodel | .obj | razor_wire_dark.png + razor_wire_steel.png', $tinyFont, $dim, (Px 632), (Px 680))

$g.Dispose()

$final = New-Object System.Drawing.Bitmap $W, $H
$fg = [System.Drawing.Graphics]::FromImage($final)
$fg.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$fg.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
$fg.DrawImage($sheet, 0, 0, $W, $H)
$fg.Dispose()
$sheet.Dispose()
$final.Save($OutPath, [System.Drawing.Imaging.ImageFormat]::Png)
$final.Dispose()

Write-Output $OutPath
