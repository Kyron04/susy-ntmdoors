param(
  [string]$SourceDir = $PSScriptRoot,
  [string]$OutDir = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors'),
  [string]$Only = ''
)

# Converts the twenty-seven closed-pose workshop OBJ exports of the Chain Link
# Fence set (straight panel, inner corner, outer corner, 1x2 left/right-beam
# column panels, wide 2-across x 1-tall straight/left-beam/right-beam panels,
# wide 2-across x 1-tall inner/outer corners, 2-across x 2-tall
# straight/left-beam/right-beam panels, 3-across x 3-tall
# straight/left-beam/right-beam panels plus inner/outer corners, the
# 3-tall x 1-wide straight/left-beam/right-beam panels, and the single-cell
# T junctions and four-way junctions at each of the three heights) into the
# mod's runtime OBJs. Pass -Only with a comma-separated list of source/out file
# names to refresh a subset.
#
# Coordinate conversion (workshop blocks -> door-local blocks):
#   X = -x
#   Y =  y
#   Z = -z
# The 180-degree Y rotation turns the preview's +Z front into the mod's NORTH
# (-Z) front, so the pieces are authored facing NORTH for their default
# blockstate. Column pieces and wide corners are centred on their single cell
# origin; wide and 2x2 panels are centred on the boundary between their two
# columns (x -1..1).
#
# Each runtime OBJ has one group, "Fence", drawn from the anchor tile entity
# (the lower cell for vertical pieces, the left cell for wide pieces, offset
# by -0.5 blocks local X by the renderer) and rotated by Facings.yaw(FACING).
# All pieces reuse the Chain Link Fence Gate's 16x16 dark silver noise texture
# (textures/models/doors/chain_link_fence_gate.png). UVs are recomputed as
# 16 px/block world-space planar projection from the preview positions and
# stored with V flipped for ObjModel's 1 - v convention.

$ErrorActionPreference = 'Stop'
$inv = [System.Globalization.CultureInfo]::InvariantCulture

function Format-Num([double]$value, [string]$format) {
  if ([Math]::Abs($value) -lt 1e-9) { $value = 0.0 }
  return $value.ToString($format, $inv)
}

function Assert-Close([double]$actual, [double]$expected, [string]$label) {
  if ([Math]::Abs($actual - $expected) -gt 1e-5) {
    throw "Unexpected $label = $actual (expected $expected)"
  }
}

$pieces = @(
  @{
    file = 'chain_link_fence.obj'; out = 'chain_link_fence.obj'; prefix = 'Straight_'
    objects = 121; triangles = 14856; label = 'Chain Link Fence'
    bounds = @(-0.5, 0.0, -0.03125, 0.5, 2.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_inner_corner.obj'; out = 'chain_link_fence_inner_corner.obj'; prefix = 'Inner_'
    objects = 132; triangles = 13656; label = 'Chain Link Fence Inner Corner'
    bounds = @(-0.5, 0.0, -0.5, 0.03125, 2.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_outer_corner.obj'; out = 'chain_link_fence_outer_corner.obj'; prefix = 'Outer_'
    objects = 133; triangles = 13704; label = 'Chain Link Fence Outer Corner'
    bounds = @(-0.5, 0.0, -0.5, 0.03125, 2.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_1_by_2_left_beam.obj'; out = 'chain_link_fence_1_by_2_left_beam.obj'; prefix = 'LeftBeam_'
    objects = 122; triangles = 14904; label = 'Chain Link Fence Left Beam'
    bounds = @(-0.5, 0.0, -0.03125, 0.5, 2.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_1_by_2_right_beam.obj'; out = 'chain_link_fence_1_by_2_right_beam.obj'; prefix = 'RightBeam_'
    objects = 122; triangles = 14904; label = 'Chain Link Fence Right Beam'
    bounds = @(-0.5, 0.0, -0.03125, 0.5, 2.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_wide.obj'; out = 'chain_link_fence_wide.obj'; prefix = 'Wide_'
    objects = 143; triangles = 17928; label = '1 by 2 Chain Link Fence'
    bounds = @(-1.0, 0.0, -0.03125, 1.0, 1.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_wide_left_beam.obj'; out = 'chain_link_fence_wide_left_beam.obj'; prefix = 'WideLeftBeam_'
    objects = 144; triangles = 17976; label = '1 by 2 Chain Link Fence (Left Beam)'
    bounds = @(-1.0, 0.0, -0.03125, 1.0, 1.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_wide_right_beam.obj'; out = 'chain_link_fence_wide_right_beam.obj'; prefix = 'WideRightBeam_'
    objects = 144; triangles = 17976; label = '1 by 2 Chain Link Fence (Right Beam)'
    bounds = @(-1.0, 0.0, -0.03125, 1.0, 1.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_wide_inner_corner.obj'; out = 'chain_link_fence_wide_inner_corner.obj'; prefix = 'WideInnerCorner_'
    objects = 72; triangles = 6696; label = '1 by 2 Chain Link Fence Inner Corner'
    bounds = @(-0.5, 0.0, -0.5, 0.03125, 1.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_wide_outer_corner.obj'; out = 'chain_link_fence_wide_outer_corner.obj'; prefix = 'WideOuterCorner_'
    objects = 73; triangles = 6744; label = '1 by 2 Chain Link Fence Outer Corner'
    bounds = @(-0.5, 0.0, -0.5, 0.03125, 1.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_2x2.obj'; out = 'chain_link_fence_2x2.obj'; prefix = 'TwoByTwo_'
    objects = 267; triangles = 37512; label = '2 by 2 Chain Link Fence'
    bounds = @(-1.0, 0.0, -0.03125, 1.0, 2.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_2x2_left_beam.obj'; out = 'chain_link_fence_2x2_left_beam.obj'; prefix = 'TwoByTwoLeftBeam_'
    objects = 268; triangles = 37560; label = '2 by 2 Chain Link Fence (Left Beam)'
    bounds = @(-1.0, 0.0, -0.03125, 1.0, 2.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_2x2_right_beam.obj'; out = 'chain_link_fence_2x2_right_beam.obj'; prefix = 'TwoByTwoRightBeam_'
    objects = 268; triangles = 37560; label = '2 by 2 Chain Link Fence (Right Beam)'
    bounds = @(-1.0, 0.0, -0.03125, 1.0, 2.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_3x3.obj'; out = 'chain_link_fence_3x3.obj'; prefix = 'ThreeByThree_'
    objects = 615; triangles = 92232; label = '3 by 3 Chain Link Fence'
    bounds = @(-1.5, 0.0, -0.03125, 1.5, 3.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_3x3_left_beam.obj'; out = 'chain_link_fence_3x3_left_beam.obj'; prefix = 'ThreeByThreeLeftBeam_'
    objects = 616; triangles = 92280; label = '3 by 3 Chain Link Fence (Left Beam)'
    bounds = @(-1.5, 0.0, -0.03125, 1.5, 3.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_3x3_right_beam.obj'; out = 'chain_link_fence_3x3_right_beam.obj'; prefix = 'ThreeByThreeRightBeam_'
    objects = 616; triangles = 92280; label = '3 by 3 Chain Link Fence (Right Beam)'
    bounds = @(-1.5, 0.0, -0.03125, 1.5, 3.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_3x3_inner_corner.obj'; out = 'chain_link_fence_3x3_inner_corner.obj'; prefix = 'ThreeByThreeInnerCorner_'
    objects = 204; triangles = 22008; label = '3 by 3 Chain Link Fence Inner Corner'
    bounds = @(-0.5, 0.0, -0.5, 0.03125, 3.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_3x3_outer_corner.obj'; out = 'chain_link_fence_3x3_outer_corner.obj'; prefix = 'ThreeByThreeOuterCorner_'
    objects = 205; triangles = 22056; label = '3 by 3 Chain Link Fence Outer Corner'
    bounds = @(-0.5, 0.0, -0.5, 0.03125, 3.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_3x1.obj'; out = 'chain_link_fence_3x1.obj'; prefix = 'ThreeByOne_'
    objects = 187; triangles = 24072; label = '3 by 1 Chain Link Fence'
    bounds = @(-0.5, 0.0, -0.03125, 0.5, 3.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_3x1_left_beam.obj'; out = 'chain_link_fence_3x1_left_beam.obj'; prefix = 'ThreeByOneLeftBeam_'
    objects = 188; triangles = 24120; label = '3 by 1 Chain Link Fence (Left Beam)'
    bounds = @(-0.5, 0.0, -0.03125, 0.5, 3.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_3x1_right_beam.obj'; out = 'chain_link_fence_3x1_right_beam.obj'; prefix = 'ThreeByOneRightBeam_'
    objects = 188; triangles = 24120; label = '3 by 1 Chain Link Fence (Right Beam)'
    bounds = @(-0.5, 0.0, -0.03125, 0.5, 3.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_wide_t_junction.obj'; out = 'chain_link_fence_wide_t_junction.obj'; prefix = 'WideTJunction_'
    objects = 108; triangles = 10044; label = '1 by 2 Chain Link Fence T Junction'
    bounds = @(-0.5, 0.0, -0.5, 0.5, 1.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_wide_four_way_junction.obj'; out = 'chain_link_fence_wide_four_way_junction.obj'; prefix = 'WideFourWayJunction_'
    objects = 144; triangles = 13392; label = '1 by 2 Chain Link Fence Four Way Junction'
    bounds = @(-0.5, 0.0, -0.5, 0.5, 1.0, 0.5)
  },
  @{
    file = 'chain_link_fence_t_junction.obj'; out = 'chain_link_fence_t_junction.obj'; prefix = 'TJunction_'
    objects = 198; triangles = 20484; label = 'Chain Link Fence T Junction'
    bounds = @(-0.5, 0.0, -0.5, 0.5, 2.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_four_way_junction.obj'; out = 'chain_link_fence_four_way_junction.obj'; prefix = 'FourWayJunction_'
    objects = 264; triangles = 27312; label = 'Chain Link Fence Four Way Junction'
    bounds = @(-0.5, 0.0, -0.5, 0.5, 2.0, 0.5)
  },
  @{
    file = 'chain_link_fence_3x3_t_junction.obj'; out = 'chain_link_fence_3x3_t_junction.obj'; prefix = 'ThreeByThreeTJunction_'
    objects = 306; triangles = 33012; label = '3 by 3 Chain Link Fence T Junction'
    bounds = @(-0.5, 0.0, -0.5, 0.5, 3.0, 0.03125)
  },
  @{
    file = 'chain_link_fence_3x3_four_way_junction.obj'; out = 'chain_link_fence_3x3_four_way_junction.obj'; prefix = 'ThreeByThreeFourWayJunction_'
    objects = 408; triangles = 44016; label = '3 by 3 Chain Link Fence Four Way Junction'
    bounds = @(-0.5, 0.0, -0.5, 0.5, 3.0, 0.5)
  }
)

if (-not (Test-Path -LiteralPath $OutDir)) { New-Item -ItemType Directory -Force -Path $OutDir | Out-Null }

if ([string]::IsNullOrWhiteSpace($Only)) {
  $selectedPieces = $pieces
} else {
  $wanted = @($Only -split ',' | ForEach-Object { $_.Trim() } | Where-Object { $_ -ne '' })
  $selectedPieces = @($pieces | Where-Object { $wanted -contains $_.out })
  if ($selectedPieces.Count -eq 0) { throw "No pieces matched -Only: $Only" }
}

foreach ($piece in $selectedPieces) {
  $objPath = Join-Path $SourceDir $piece.file
  if (-not (Test-Path -LiteralPath $objPath)) { throw "Missing workshop OBJ: $objPath" }

  $verts = New-Object System.Collections.Generic.List[object]
  $objects = New-Object System.Collections.Generic.List[object]
  $current = $null
  foreach ($rawLine in [System.IO.File]::ReadAllLines($objPath)) {
    $line = $rawLine.Trim()
    if ($line.Length -eq 0 -or $line.StartsWith('#')) { continue }
    if ($line -match '^v\s+') {
      $p = $line -split '\s+'
      $verts.Add([double[]]@(
        [double]::Parse($p[1], $inv), [double]::Parse($p[2], $inv), [double]::Parse($p[3], $inv)
      ))
    }
    elseif ($line -match '^vt\s+' -or $line -match '^vn\s+') { continue }
    elseif ($line -match '^o\s+(.+)$') {
      $current = [pscustomobject]@{
        name = $matches[1].Trim()
        material = $null
        faces = (New-Object System.Collections.Generic.List[object])
      }
      $objects.Add($current)
    }
    elseif ($line -match '^usemtl\s+(.+)$') {
      if ($null -eq $current) { throw 'usemtl before first object' }
      $current.material = $matches[1].Trim()
    }
    elseif ($line -match '^f\s+') {
      if ($null -eq $current) { throw 'face before first object' }
      $tokens = @($line -split '\s+' | Select-Object -Skip 1)
      $indices = New-Object System.Collections.Generic.List[int]
      foreach ($token in $tokens) {
        if ($token -match '^(\d+)(?:/\d+)?(?:/\d+)?$') { $indices.Add([int]$matches[1] - 1) }
        else { throw "Unexpected face token '$token' in $($current.name)" }
      }
      for ($k = 1; $k -lt $indices.Count - 1; $k++) {
        $current.faces.Add([int[]]@($indices[0], $indices[$k], $indices[$k + 1]))
      }
    }
  }

  if ($objects.Count -ne $piece.objects) {
    throw "$($piece.file): expected $($piece.objects) objects, got $($objects.Count)"
  }
  $seen = New-Object 'System.Collections.Generic.HashSet[string]'
  $triTotal = 0
  foreach ($g in $objects) {
    if (-not $seen.Add($g.name)) { throw "$($piece.file): duplicate object name $($g.name)" }
    if (-not $g.name.StartsWith($piece.prefix)) {
      throw "$($piece.file): object $($g.name) lacks expected prefix $($piece.prefix)"
    }
    if ($g.material -ne 'ChainLinkSilver') {
      throw "$($piece.file): $($g.name) uses material $($g.material), expected ChainLinkSilver"
    }
    $triTotal += $g.faces.Count
  }
  if ($triTotal -ne $piece.triangles) {
    throw "$($piece.file): expected $($piece.triangles) triangles, got $triTotal"
  }

  $sb = New-Object System.Text.StringBuilder
  [void]$sb.Append("# $($piece.label) - generated from $($piece.file) (closed-pose workshop export)`n")
  [void]$sb.Append("# Preview blocks rotated 180 degrees about Y (X = -x, Y = y, Z = -z); door-local space, front faces NORTH (-Z)`n")
  [void]$sb.Append("# Origin bottom-centre of block cell, +X right, +Y up, +Z behind; 1 x 1 footprint, 1 px frame`n")
  [void]$sb.Append("# No model offset; UV V flipped for ObjModel; 16 px/block repeating texture (textures/models/doors/chain_link_fence_gate.png)`n")
  [void]$sb.Append("g Fence`n")

  $vertexIndex = 0
  $vertexMap = New-Object 'System.Collections.Generic.Dictionary[string,int]'
  $minX = [double]::PositiveInfinity; $minY = [double]::PositiveInfinity; $minZ = [double]::PositiveInfinity
  $maxX = [double]::NegativeInfinity; $maxY = [double]::NegativeInfinity; $maxZ = [double]::NegativeInfinity
  $triCount = 0

  foreach ($g in $objects) {
    foreach ($tri in $g.faces) {
      $a = $verts[$tri[0]]; $b = $verts[$tri[1]]; $c = $verts[$tri[2]]
      $e1x = $b[0] - $a[0]; $e1y = $b[1] - $a[1]; $e1z = $b[2] - $a[2]
      $e2x = $c[0] - $a[0]; $e2y = $c[1] - $a[1]; $e2z = $c[2] - $a[2]
      $nx = $e1y * $e2z - $e1z * $e2y
      $ny = $e1z * $e2x - $e1x * $e2z
      $nz = $e1x * $e2y - $e1y * $e2x
      $nlen = [Math]::Sqrt($nx * $nx + $ny * $ny + $nz * $nz)
      if ($nlen -lt 1e-12) { throw "Degenerate triangle in $($g.name)" }
      $nx /= $nlen; $ny /= $nlen; $nz /= $nlen
      $ax = [Math]::Abs($nx); $ay = [Math]::Abs($ny); $az = [Math]::Abs($nz)

      $tokens = @()
      foreach ($vi in $tri) {
        $p = $verts[$vi]
        if ($az -ge $ax -and $az -ge $ay) { $u = $p[0]; $v = $p[1] }
        elseif ($ax -ge $ay) { $u = $p[2]; $v = $p[1] }
        else { $u = $p[0]; $v = $p[2] }
        $mx = -$p[0]; $my = $p[1]; $mz = -$p[2]
        $storedV = 1.0 - $v
        if ($mx -lt $minX) { $minX = $mx }; if ($mx -gt $maxX) { $maxX = $mx }
        if ($my -lt $minY) { $minY = $my }; if ($my -gt $maxY) { $maxY = $my }
        if ($mz -lt $minZ) { $minZ = $mz }; if ($mz -gt $maxZ) { $maxZ = $mz }
        $sig = 'Fence|' +
          (Format-Num $mx '0.######') + '|' + (Format-Num $my '0.######') + '|' + (Format-Num $mz '0.######') + '|' +
          (Format-Num $u '0.0000') + '|' + (Format-Num $storedV '0.0000')
        $index = 0
        if (-not $vertexMap.TryGetValue($sig, [ref]$index)) {
          $vertexIndex++
          $index = $vertexIndex
          $vertexMap.Add($sig, $index)
          [void]$sb.Append('v ' + (Format-Num $mx '0.######') + ' ' + (Format-Num $my '0.000000') + ' ' + (Format-Num $mz '0.000000') + "`n")
          [void]$sb.Append('vt ' + (Format-Num $u '0.000000') + ' ' + (Format-Num $storedV '0.000000') + "`n")
        }
        $tokens += ('' + $index + '/' + $index)
      }
      [void]$sb.Append('f ' + ($tokens -join ' ') + "`n")
      $triCount++
    }
  }

  $exp = $piece.bounds
  Assert-Close $minX $exp[0] "$($piece.file) minX"
  Assert-Close $minY $exp[1] "$($piece.file) minY"
  Assert-Close $minZ $exp[2] "$($piece.file) minZ"
  Assert-Close $maxX $exp[3] "$($piece.file) maxX"
  Assert-Close $maxY $exp[4] "$($piece.file) maxY"
  Assert-Close $maxZ $exp[5] "$($piece.file) maxZ"
  if ($triCount -ne $piece.triangles) { throw "Expected $($piece.triangles) output triangles, got $triCount" }

  # Round the few float sums that can be 0.031250000000000004 to 8 decimals in
  # the signature key only; positions above are exact to 6 decimals.
  $outPath = Join-Path $OutDir $piece.out
  [System.IO.File]::WriteAllText($outPath, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))
  "$($piece.label): $($piece.objects) objects, $triCount triangles, $vertexIndex vertices -> $outPath ($((Get-Item $outPath).Length) bytes)"
  "  raw bounds: x $minX..$maxX, y $minY..$maxY, z $minZ..$maxZ"
}
