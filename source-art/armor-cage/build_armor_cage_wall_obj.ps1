# SPDX-License-Identifier: GPL-3.0-only
param(
  [string]$ObjPath = (Join-Path $PSScriptRoot 'armor_cage.obj'),
  [string]$CageRuntimeObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\armor_cage.obj'),
  [string]$OutWallObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\armor_cage_wall_mount.obj'),
  [switch]$NoOptimize
)

# Builds the wall-mounted (semicircle) armor cage runtime OBJ from the full-cage raw workshop
# export and the already-converted full cage runtime OBJ:
# - footprint 3 wide x 5 high x 2 deep (local z -1.5..+0.5), flat back at z = +0.50
# - front geometry, floor pad, stand and front glass panels are unchanged (local z <= +0.48)
# - outer geometry behind z = +0.48 is clipped away and closed by a flat green back plate
#   (CageGreen outside, CageLiner inner face) following the full cage's front silhouette
# - the rear glass arc is clipped at z = +0.48 so its left and right side panels remain as
#   static CageGlass geometry joining the front panels to the flat back; the rear liner, rims and
#   back shell are removed and the rear interior pipes/conduits are shifted slightly forward so
#   they stay in front of the flat back wall
# - front panel groups remain Chamber_GlassPanel_LeftOuter / _Center / _RightOuter

$ErrorActionPreference = 'Stop'
$inv = [System.Globalization.CultureInfo]::InvariantCulture

function Round-Num([double]$value, [int]$digits = 4) {
  $r = [Math]::Round($value, $digits, [MidpointRounding]::AwayFromZero)
  if ([Math]::Abs($r) -lt 1e-9) { $r = 0.0 }
  return $r
}

function Fmt([double]$value, [int]$digits = 4) {
  $r = Round-Num $value $digits
  $text = $r.ToString('0.####', $inv)
  if ($text -eq '-0') { $text = '0' }
  return $text
}

$cageLiftY = 0.004
$cutZ = 0.48
$backZ = 0.50
$innerZ = 0.46
$panelNames = @{
  Chamber_GlassPanel_LeftOuter = $true
  Chamber_GlassPanel_Center = $true
  Chamber_GlassPanel_RightOuter = $true
}
$dropExact = @{
  Chamber_Liner = $true
  Chamber_BackShell = $true
}

# ---------------------------------------------------------------------------
# Parse the raw workshop OBJ
# ---------------------------------------------------------------------------
$rawLines = [System.IO.File]::ReadAllLines($ObjPath)
$verts = New-Object System.Collections.Generic.List[double[]]
$vnormals = New-Object System.Collections.Generic.List[double[]]
$objects = New-Object System.Collections.Generic.List[object]
$current = $null
foreach ($rawLine in $rawLines) {
  $line = $rawLine.Trim()
  if ($line.Length -eq 0 -or $line.StartsWith('#')) { continue }
  if ($line -match '^v\s+') {
    $p = $line -split '\s+'
    $verts.Add([double[]]@([double]::Parse($p[1], $inv), [double]::Parse($p[2], $inv), [double]::Parse($p[3], $inv)))
  } elseif ($line -match '^vn\s+') {
    $p = $line -split '\s+'
    $vnormals.Add([double[]]@([double]::Parse($p[1], $inv), [double]::Parse($p[2], $inv), [double]::Parse($p[3], $inv)))
  } elseif ($line -match '^o\s+(.+)$') {
    $current = [pscustomobject]@{ name = $matches[1].Trim(); material = $null; faces = (New-Object System.Collections.Generic.List[object]) }
    $objects.Add($current)
  } elseif ($line -match '^usemtl\s+(.+)$') {
    if ($null -ne $current) { $current.material = $matches[1].Trim() }
  } elseif ($line -match '^f\s+') {
    if ($null -eq $current) { continue }
    $tokens = @($line -split '\s+' | Select-Object -Skip 1)
    if ($tokens.Count -ne 3) { throw "$($current.name): expected triangulated OBJ faces" }
    $vi = New-Object int[] 3; $ni = New-Object int[] 3
    for ($k = 0; $k -lt 3; $k++) {
      if ($tokens[$k] -match '^(\d+)/(\d+)/(\d+)$') { $vi[$k] = [int]$matches[1] - 1; $ni[$k] = [int]$matches[3] - 1 }
      elseif ($tokens[$k] -match '^(\d+)/(\d+)$') { $vi[$k] = [int]$matches[1] - 1; $ni[$k] = -1 }
      elseif ($tokens[$k] -match '^(\d+)//(\d+)$') { $vi[$k] = [int]$matches[1] - 1; $ni[$k] = [int]$matches[2] - 1 }
      else { throw "Unsupported face token $($tokens[$k])" }
    }
    $current.faces.Add([pscustomobject]@{ v = $vi; n = $ni })
  }
}

# Common forward shift for the rear interior fittings so they clear the flat back wall.
$rearMaxZ = [double]::NegativeInfinity
foreach ($g in $objects) {
  if ($g.name -notmatch '^Rear_') { continue }
  foreach ($tri in $g.faces) {
    foreach ($vi in $tri.v) {
      $z = -$verts[$vi][2]
      if ($z -gt $rearMaxZ) { $rearMaxZ = $z }
    }
  }
}
$rearDz = 0.0
if ($rearMaxZ -gt 0.445) { $rearDz = 0.445 - $rearMaxZ }
Write-Output ("wall: rear fittings max runtime z {0:F4}, shared forward shift {1:F4}" -f $rearMaxZ, $rearDz)

# ---------------------------------------------------------------------------
# Output groups (ordered by first use)
# ---------------------------------------------------------------------------
$groupOrder = New-Object System.Collections.Generic.List[string]
$groups = @{}
function Get-Group([string]$group, [string]$material) {
  if (-not $groups.ContainsKey($group)) {
    $groups[$group] = @{
      mat = $material
      verts = (New-Object System.Collections.Generic.List[double[]])
      map = @{}
      faces = (New-Object System.Collections.Generic.List[int[]])
    }
    $groupOrder.Add($group)
  }
  return $groups[$group]
}

function Add-Vertex($g, [string]$material, [double]$x, [double]$y, [double]$z,
                    [double]$nx, [double]$ny, [double]$nz) {
  $len = [Math]::Sqrt($nx * $nx + $ny * $ny + $nz * $nz)
  if ($len -gt 1e-9) { $nx /= $len; $ny /= $len; $nz /= $len } else { $nx = 0.0; $ny = 1.0; $nz = 0.0 }
  $anx = [Math]::Abs($nx); $any = [Math]::Abs($ny); $anz = [Math]::Abs($nz)
  if ($anz -ge $anx -and $anz -ge $any) { $u = $x; $v = $y }
  elseif ($anx -ge $any) { $u = $z; $v = $y }
  else { $u = $x; $v = $z }
  $uvScale = 1.0
  if ($material -eq 'Hazard') { $uvScale = 4.0 }
  $u *= $uvScale; $v *= $uvScale
  $sx = Fmt $x; $sy = Fmt $y; $sz = Fmt $z
  $su = Fmt $u; $sv = Fmt $v
  $snx = Fmt $nx; $sny = Fmt $ny; $snz = Fmt $nz
  $key = "$sx|$sy|$sz|$su|$sv|$snx|$sny|$snz"
  if ($g.map.ContainsKey($key)) { return [int]$g.map[$key] }
  $index = $g.verts.Count
  $g.verts.Add([double[]]@([double]$sx, [double]$sy, [double]$sz, [double]$su, [double]$sv,
      [double]$snx, [double]$sny, [double]$snz))
  $g.map[$key] = $index
  return $index
}

function Add-Tri([string]$group, [string]$material, $a, $b, $c) {
  # Each point is @{ p = @(x,y,z); n = @(nx,ny,nz) }
  $g = Get-Group $group $material
  $i0 = Add-Vertex $g $material $a.p[0] $a.p[1] $a.p[2] $a.n[0] $a.n[1] $a.n[2]
  $i1 = Add-Vertex $g $material $b.p[0] $b.p[1] $b.p[2] $b.n[0] $b.n[1] $b.n[2]
  $i2 = Add-Vertex $g $material $c.p[0] $c.p[1] $c.p[2] $c.n[0] $c.n[1] $c.n[2]
  $g.faces.Add([int[]]@($i0, $i1, $i2))
}

function Add-Quad([string]$group, [string]$material, $p0, $p1, $p2, $p3, [double[]]$normal) {
  $n = @{ p = $null; n = $normal }
  $a = @{ p = $p0; n = $normal }; $b = @{ p = $p1; n = $normal }
  $c = @{ p = $p2; n = $normal }; $d = @{ p = $p3; n = $normal }
  Add-Tri $group $material $a $b $c
  Add-Tri $group $material $a $c $d
}

# ---------------------------------------------------------------------------
# Clip and emit the raw cage geometry
# ---------------------------------------------------------------------------
$dropped = 0
$clippedTris = 0
foreach ($obj in $objects) {
  if ($obj.name -match '^Ramp_') { continue }
  if ($dropExact.ContainsKey($obj.name) -or $obj.name -match '^Chamber_Rim_') { continue }
  $material = $obj.material
  if (-not $material) { continue }
  $group = $material
  if ($panelNames.ContainsKey($obj.name)) { $group = $obj.name }
  $dz = 0.0
  if ($obj.name -match '^Rear_') { $dz = $rearDz }

  foreach ($tri in $obj.faces) {
    $p = New-Object 'object[]' 3
    $n = New-Object 'object[]' 3
    for ($k = 0; $k -lt 3; $k++) {
      $v = $verts[$tri.v[$k]]
      $p[$k] = @((- $v[0]), ($v[1] + $cageLiftY), ((- $v[2]) + $dz))
      if ($tri.n[$k] -ge 0 -and $tri.n[$k] -lt $vnormals.Count) {
        $rn = $vnormals[$tri.n[$k]]
        $nx = -$rn[0]; $ny = $rn[1]; $nz = -$rn[2]
        $nl = [Math]::Sqrt($nx * $nx + $ny * $ny + $nz * $nz)
        if ($nl -gt 1e-9) { $n[$k] = @(($nx / $nl), ($ny / $nl), ($nz / $nl)) } else { $n[$k] = $null }
      } else { $n[$k] = $null }
    }
    # Fallback face normal in runtime space.
    $ax = $p[1][0] - $p[0][0]; $ay = $p[1][1] - $p[0][1]; $az = $p[1][2] - $p[0][2]
    $bx = $p[2][0] - $p[0][0]; $by = $p[2][1] - $p[0][1]; $bz = $p[2][2] - $p[0][2]
    $fx = $ay * $bz - $az * $by; $fy = $az * $bx - $ax * $bz; $fz = $ax * $by - $ay * $bx
    $fl = [Math]::Sqrt($fx * $fx + $fy * $fy + $fz * $fz)
    if ($fl -gt 1e-12) { $fx /= $fl; $fy /= $fl; $fz /= $fl } else { $fx = 0.0; $fy = 1.0; $fz = 0.0 }
    for ($k = 0; $k -lt 3; $k++) {
      if ($null -eq $n[$k]) { $n[$k] = @($fx, $fy, $fz) }
    }
    $z0 = $p[0][2]; $z1 = $p[1][2]; $z2 = $p[2][2]
    if ($z0 -le $cutZ -and $z1 -le $cutZ -and $z2 -le $cutZ) {
      Add-Tri $group $material @{ p = $p[0]; n = $n[0] } @{ p = $p[1]; n = $n[1] } @{ p = $p[2]; n = $n[2] }
    } elseif ($z0 -gt $cutZ -and $z1 -gt $cutZ -and $z2 -gt $cutZ) {
      $dropped++
    } else {
      $clippedTris++
      $poly = New-Object System.Collections.Generic.List[object]
      for ($k = 0; $k -lt 3; $k++) {
        $poly.Add(@{ p = $p[$k]; n = $n[$k] })
      }
      $outPoly = New-Object System.Collections.Generic.List[object]
      for ($i = 0; $i -lt $poly.Count; $i++) {
        $curr = $poly[$i]
        $next = $poly[($i + 1) % $poly.Count]
        $currIn = $curr.p[2] -le $cutZ
        $nextIn = $next.p[2] -le $cutZ
        if ($currIn) { $outPoly.Add($curr) }
        if ($currIn -ne $nextIn) {
          $t = ($cutZ - $curr.p[2]) / ($next.p[2] - $curr.p[2])
          $ip = @(
            ($curr.p[0] + ($next.p[0] - $curr.p[0]) * $t),
            ($curr.p[1] + ($next.p[1] - $curr.p[1]) * $t),
            $cutZ)
          $inx = $curr.n[0] + ($next.n[0] - $curr.n[0]) * $t
          $iny = $curr.n[1] + ($next.n[1] - $curr.n[1]) * $t
          $inz = $curr.n[2] + ($next.n[2] - $curr.n[2]) * $t
          $outPoly.Add(@{ p = $ip; n = @($inx, $iny, $inz) })
        }
      }
      for ($i = 1; $i -lt $outPoly.Count - 1; $i++) {
        Add-Tri $group $material $outPoly[0] $outPoly[$i] $outPoly[($i + 1)]
      }
    }
  }
}

# ---------------------------------------------------------------------------
# Silhouette from the full runtime cage OBJ, then flat back plate strips
# ---------------------------------------------------------------------------
$cageLines = [System.IO.File]::ReadAllLines($CageRuntimeObj)
$cv = New-Object System.Collections.Generic.List[double[]]
$ct = New-Object System.Collections.Generic.List[int[]]
foreach ($rawLine in $cageLines) {
  $line = $rawLine.Trim()
  if ($line -match '^v\s+') {
    $q = $line -split '\s+'
    $cv.Add([double[]]@([double]::Parse($q[1], $inv), [double]::Parse($q[2], $inv), [double]::Parse($q[3], $inv)))
  } elseif ($line -match '^f\s+') {
    $q = $line -split '\s+'
    $ct.Add([int[]]@(
      ([int](($q[1] -split '/')[0]) - 1),
      ([int](($q[2] -split '/')[0]) - 1),
      ([int](($q[3] -split '/')[0]) - 1)))
  }
}

$bands = 240
$yMin = 0.0
$yMax = 5.0
$dy = ($yMax - $yMin) / $bands
$buckets = New-Object 'System.Collections.Generic.List[int][]' $bands
for ($i = 0; $i -lt $bands; $i++) { $buckets[$i] = New-Object System.Collections.Generic.List[int] }
for ($ti = 0; $ti -lt $ct.Count; $ti++) {
  $tri = $ct[$ti]
  $ya = $cv[$tri[0]][1]; $yb = $cv[$tri[1]][1]; $yc = $cv[$tri[2]][1]
  $lo = [Math]::Min($ya, [Math]::Min($yb, $yc))
  $hi = [Math]::Max($ya, [Math]::Max($yb, $yc))
  if ($hi -lt $yMin -or $lo -gt $yMax) { continue }
  $b0 = [Math]::Max(0, [int][Math]::Floor(($lo - $yMin) / $dy))
  $b1 = [Math]::Min($bands - 1, [int][Math]::Floor(($hi - $yMin) / $dy))
  for ($b = $b0; $b -le $b1; $b++) { $buckets[$b].Add($ti) }
}

function Silhouette-HalfWidth([int]$band, [double]$y) {
  $minX = [double]::PositiveInfinity; $maxX = [double]::NegativeInfinity
  foreach ($ti in $buckets[$band]) {
    $tri = $ct[$ti]
    $xs = New-Object System.Collections.Generic.List[double]
    for ($e = 0; $e -lt 3; $e++) {
      $a = $cv[$tri[$e]]; $b = $cv[$tri[($e + 1) % 3]]
      $ay = $a[1]; $by = $b[1]
      if ([Math]::Abs($ay - $by) -lt 1e-12) {
        if ([Math]::Abs($y - $ay) -lt 1e-9) { $xs.Add($a[0]); $xs.Add($b[0]) }
      } elseif (($ay - $y) * ($by - $y) -le 0.0) {
        $t = ($y - $ay) / ($by - $ay)
        if ($t -ge -1e-9 -and $t -le 1.0 + 1e-9) { $xs.Add($a[0] + ($b[0] - $a[0]) * $t) }
      }
    }
    foreach ($x in $xs) {
      if ($x -lt $minX) { $minX = $x }
      if ($x -gt $maxX) { $maxX = $x }
    }
  }
  if ($minX -eq [double]::PositiveInfinity) { return 0.0 }
  $left = [Math]::Abs([Math]::Min($minX, 0.0))
  $right = [Math]::Max($maxX, 0.0)
  return [Math]::Min($left, $right)
}

$widths = New-Object double[] $bands
for ($i = 0; $i -lt $bands; $i++) {
  $y0 = $yMin + $i * $dy
  $y1 = $y0 + $dy
  $w0 = Silhouette-HalfWidth $i ($y0 + $dy * 0.2)
  $wm = Silhouette-HalfWidth $i ($y0 + $dy * 0.5)
  $w1 = Silhouette-HalfWidth $i ($y1 - $dy * 0.2)
  $w = [Math]::Min($w0, [Math]::Min($wm, $w1)) * 0.996
  if ($w -lt 0.0) { $w = 0.0 }
  $widths[$i] = $w
}

# Flat back plate: CageGreen back/sides/steps at z = +0.50, CageLiner inner face at z = +0.46.
for ($i = 0; $i -lt $bands; $i++) {
  $y0 = $yMin + $i * $dy
  $y1 = $y0 + $dy
  $w = $widths[$i]
  if ($w -le 0.002) { continue }
  # Back face (+Z) and inner face (-Z).
  Add-Quad 'CageGreen' 'CageGreen' @(-$w, $y0, $backZ) @($w, $y0, $backZ) @($w, $y1, $backZ) @(-$w, $y1, $backZ) @(0.0, 0.0, 1.0)
  Add-Quad 'CageLiner' 'CageLiner' @(-$w, $y0, $innerZ) @($w, $y0, $innerZ) @($w, $y1, $innerZ) @(-$w, $y1, $innerZ) @(0.0, 0.0, -1.0)
  # Side edges.
  Add-Quad 'CageGreen' 'CageGreen' @($w, $y0, $innerZ) @($w, $y1, $innerZ) @($w, $y1, $backZ) @($w, $y0, $backZ) @(1.0, 0.0, 0.0)
  Add-Quad 'CageGreen' 'CageGreen' @(-$w, $y0, $innerZ) @(-$w, $y1, $innerZ) @(-$w, $y1, $backZ) @(-$w, $y0, $backZ) @(-1.0, 0.0, 0.0)
}
for ($i = 1; $i -lt $bands; $i++) {
  $wp = $widths[$i - 1]; $wc = $widths[$i]
  if ([Math]::Abs($wc - $wp) -lt 1e-5) { continue }
  $y = $yMin + $i * $dy
  $lo = [Math]::Min($wp, $wc); $hi = [Math]::Max($wp, $wc)
  $ny = if ($wc -gt $wp) { -1.0 } else { 1.0 }
  Add-Quad 'CageGreen' 'CageGreen' @($lo, $y, $innerZ) @($hi, $y, $innerZ) @($hi, $y, $backZ) @($lo, $y, $backZ) @(0.0, $ny, 0.0)
  Add-Quad 'CageGreen' 'CageGreen' @(-$lo, $y, $innerZ) @(-$hi, $y, $innerZ) @(-$hi, $y, $backZ) @(-$lo, $y, $backZ) @(0.0, $ny, 0.0)
}
$wBottom = $widths[0]; $wTop = $widths[$bands - 1]
Add-Quad 'CageGreen' 'CageGreen' @(-$wBottom, $yMin, $innerZ) @($wBottom, $yMin, $innerZ) @($wBottom, $yMin, $backZ) @(-$wBottom, $yMin, $backZ) @(0.0, -1.0, 0.0)
Add-Quad 'CageGreen' 'CageGreen' @(-$wTop, $yMax, $innerZ) @($wTop, $yMax, $innerZ) @($wTop, $yMax, $backZ) @(-$wTop, $yMax, $backZ) @(0.0, 1.0, 0.0)

# ---------------------------------------------------------------------------
# Write runtime wall OBJ
# ---------------------------------------------------------------------------
$sb = New-Object System.Text.StringBuilder
[void]$sb.AppendLine('# NTM Doors wall-mounted armor cage (Black Mesa Approved Armor Cage (Wall Mount))')
[void]$sb.AppendLine('# Generated by source-art/armor-cage/build_armor_cage_wall_obj.ps1 from armor_cage.obj + armor_cage.obj runtime.')
[void]$sb.AppendLine('# 1 unit = 1 block; NORTH-authored (front = -Z); footprint 3x5x2, flat back at z = +0.50.')
$nextIndex = 1
$totalTris = 0
$minX = [double]::PositiveInfinity; $minY = [double]::PositiveInfinity; $minZ = [double]::PositiveInfinity
$maxX = [double]::NegativeInfinity; $maxY = [double]::NegativeInfinity; $maxZ = [double]::NegativeInfinity
$groupStats = @()
foreach ($groupName in $groupOrder) {
  $g = $groups[$groupName]
  if ($g.faces.Count -eq 0) { continue }
  [void]$sb.AppendLine('g ' + $groupName)
  $base = $nextIndex
  foreach ($vtx in $g.verts) {
    [void]$sb.AppendLine('v ' + (Fmt $vtx[0]) + ' ' + (Fmt $vtx[1]) + ' ' + (Fmt $vtx[2]))
    [void]$sb.AppendLine('vt ' + (Fmt $vtx[3]) + ' ' + (Fmt $vtx[4]))
    [void]$sb.AppendLine('vn ' + (Fmt $vtx[5]) + ' ' + (Fmt $vtx[6]) + ' ' + (Fmt $vtx[7]))
    if ($vtx[0] -lt $minX) { $minX = $vtx[0] }
    if ($vtx[0] -gt $maxX) { $maxX = $vtx[0] }
    if ($vtx[1] -lt $minY) { $minY = $vtx[1] }
    if ($vtx[1] -gt $maxY) { $maxY = $vtx[1] }
    if ($vtx[2] -lt $minZ) { $minZ = $vtx[2] }
    if ($vtx[2] -gt $maxZ) { $maxZ = $vtx[2] }
  }
  foreach ($face in $g.faces) {
    $a = $base + $face[0]; $b = $base + $face[1]; $c = $base + $face[2]
    [void]$sb.AppendLine("f $a/$a/$a $b/$b/$b $c/$c/$c")
  }
  $nextIndex += $g.verts.Count
  $totalTris += $g.faces.Count
  $groupStats += [pscustomobject]@{ Group = $groupName; Material = $g.mat; Verts = $g.verts.Count; Tris = $g.faces.Count }
}
$outDir = Split-Path -Parent $OutWallObj
New-Item -ItemType Directory -Force -Path $outDir | Out-Null
[System.IO.File]::WriteAllText($OutWallObj, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))
Write-Output ("{0}: {1} vertices, {2} triangles, bounds x {3:F4}..{4:F4} y {5:F4}..{6:F4} z {7:F4}..{8:F4}" -f `
    (Split-Path -Leaf $OutWallObj), ($nextIndex - 1), $totalTris, $minX, $maxX, $minY, $maxY, $minZ, $maxZ)
Write-Output ("wall: clipped={0} fullyDropped={1} rearShift={2:F4}" -f $clippedTris, $dropped, $rearDz)
foreach ($st in $groupStats) {
  Write-Output ("  {0,-32} material={1,-14} verts={2,5} triangles={3,5}" -f $st.Group, $st.Material, $st.Verts, $st.Tris)
}

if (-not $NoOptimize) {
  & (Join-Path $PSScriptRoot 'optimize_armor_cage_objs.ps1') -WallObj $OutWallObj -Only 'wall'
  if ($LASTEXITCODE -ne 0) { throw 'Armor cage optimizer failed for the wall mount' }
}
