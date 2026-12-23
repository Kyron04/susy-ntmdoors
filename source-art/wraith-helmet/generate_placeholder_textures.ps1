param(
  [string]$BbPath = (Join-Path $PSScriptRoot 'wraith_helmet.bbmodel'),
  [string]$OutDir = $PSScriptRoot,
  [int[]]$GreyBase = @(42, 45, 50),
  [int[]]$OrangeBase = @(250, 122, 4),
  [int[]]$CharcoalBase = @(20, 22, 26)
)

# Rebuilds the temporary runtime placeholder textures from the three 16x16
# texture tiles embedded in wraith_helmet.bbmodel.
#
# The saddle-noise grain from the embedded grey tile is reused and applied to
# the current palette: near-black grey shell/frame, vibrant orange accents and
# deeper near-black charcoal visor/mouth parts. The embedded tiles in the
# .bbmodel are updated to match, then wraith_layer_1.png (64x64 armor-layer
# atlas) is written with the three 16px tiles laid out left to right on the top
# row. The 16x16 item sprite wraith_helmet.png is supplied art and is not
# touched by this script.

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

if (-not (Test-Path $BbPath)) { throw "Missing Blockbench source model: $BbPath" }
$rawJson = [System.IO.File]::ReadAllText($BbPath)
$project = $rawJson | ConvertFrom-Json
if ($project.meta.format_version -ne '5.0') {
  throw "Unsupported Blockbench format version: $($project.meta.format_version)"
}
$tileSize = [int]$project.resolution.width
if ($tileSize -ne 16 -or [int]$project.resolution.height -ne 16) {
  throw "Expected 16x16 Blockbench textures, got $($project.resolution.width)x$($project.resolution.height)"
}
if ($project.textures.Count -ne 3) {
  throw "Expected 3 embedded Blockbench textures, got $($project.textures.Count)"
}

New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

$prefix = 'data:image/png;base64,'
$sourceTiles = @()
$sourceStreams = @()
try {
  foreach ($texture in $project.textures) {
    $source = [string]$texture.source
    if (-not $source.StartsWith($prefix)) {
      throw "Texture $($texture.name) is not an embedded PNG data URI"
    }
    $bytes = [Convert]::FromBase64String($source.Substring($prefix.Length))
    $stream = New-Object System.IO.MemoryStream(, $bytes)
    $sourceStreams += $stream
    $bitmap = New-Object System.Drawing.Bitmap($stream)
    if ($bitmap.Width -ne $tileSize -or $bitmap.Height -ne $tileSize) {
      $bitmap.Dispose()
      throw "Texture $($texture.name) must be ${tileSize}x${tileSize}"
    }
    $sourceTiles += $bitmap
  }

  # Recover the per-pixel saddle-noise delta from the embedded grey tile.
  $grain = New-Object 'double[,]' $tileSize, $tileSize
  $sumG = 0.0
  for ($y = 0; $y -lt $tileSize; $y++) {
    for ($x = 0; $x -lt $tileSize; $x++) {
      $sumG += $sourceTiles[0].GetPixel($x, $y).G
    }
  }
  $meanG = $sumG / ($tileSize * $tileSize)
  for ($y = 0; $y -lt $tileSize; $y++) {
    for ($x = 0; $x -lt $tileSize; $x++) {
      $grain[$x, $y] = $sourceTiles[0].GetPixel($x, $y).G - $meanG
    }
  }

  function Clamp-Byte([double]$value) {
    $rounded = [int][Math]::Round($value, [MidpointRounding]::AwayFromZero)
    if ($rounded -lt 0) { return 0 }
    if ($rounded -gt 255) { return 255 }
    return $rounded
  }

  function New-PaletteTile([int[]]$base, [double]$grainScale, [bool]$splitBlue) {
    $bitmap = New-Object System.Drawing.Bitmap(
      $tileSize, $tileSize, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    for ($y = 0; $y -lt $tileSize; $y++) {
      for ($x = 0; $x -lt $tileSize; $x++) {
        $delta = $grain[$x, $y] * $grainScale
        $r = Clamp-Byte ($base[0] + $delta)
        $g = Clamp-Byte ($base[1] + $delta)
        if ($splitBlue) {
          $b = Clamp-Byte ($base[2] + ($delta * 0.5))
        } else {
          $b = Clamp-Byte ($base[2] + $delta)
        }
        $bitmap.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, $r, $g, $b))
      }
    }
    return $bitmap
  }

  $sourceTiles[0].Dispose(); $sourceTiles[1].Dispose(); $sourceTiles[2].Dispose()
  $sourceTiles = @()

  # Tile 0: near-black grey shell/frame/bars; tile 1: vibrant orange;
  # tile 2: deeper charcoal visor/mouth/rails.
  $tiles = @(
    (New-PaletteTile $GreyBase 1.0 $false),
    (New-PaletteTile $OrangeBase 1.0 $true),
    (New-PaletteTile $CharcoalBase 1.0 $false)
  )

  # Bake the recolored tiles back into the Blockbench project's embedded PNGs.
  $newRawJson = $rawJson
  for ($tileIndex = 0; $tileIndex -lt $tiles.Count; $tileIndex++) {
    $oldSource = [string]$project.textures[$tileIndex].source
    $ms = New-Object System.IO.MemoryStream
    $tiles[$tileIndex].Save($ms, [System.Drawing.Imaging.ImageFormat]::Png)
    $newSource = $prefix + [Convert]::ToBase64String($ms.ToArray())
    $ms.Dispose()
    if ($oldSource -ne $newSource) {
      if (-not $newRawJson.Contains($oldSource)) {
        throw "Could not locate embedded texture $tileIndex in $BbPath"
      }
      $newRawJson = $newRawJson.Replace($oldSource, $newSource)
    }
  }
  if ($newRawJson -ne $rawJson) {
    [System.IO.File]::WriteAllText($BbPath, $newRawJson, (New-Object System.Text.UTF8Encoding($false)))
    "updated embedded textures in $BbPath"
  }

  # 64x64 armor layer atlas. Tile 0 fills the whole texture as a safe base;
  # tiles 1 and 2 sit to its right on the top row, matching bbmodel_to_mod_obj.ps1.
  $atlasSize = 64
  if ($tiles.Count * $tileSize -gt $atlasSize) {
    throw "Atlas is too small for $($tiles.Count) tiles of ${tileSize}px"
  }
  $atlas = New-Object System.Drawing.Bitmap(
    $atlasSize, $atlasSize, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  $baseTile = $tiles[0]
  for ($y = 0; $y -lt $atlasSize; $y++) {
    for ($x = 0; $x -lt $atlasSize; $x++) {
      $atlas.SetPixel($x, $y, $baseTile.GetPixel($x % $tileSize, $y % $tileSize))
    }
  }
  for ($tileIndex = 1; $tileIndex -lt $tiles.Count; $tileIndex++) {
    $tile = $tiles[$tileIndex]
    $offsetX = $tileIndex * $tileSize
    for ($y = 0; $y -lt $tileSize; $y++) {
      for ($x = 0; $x -lt $tileSize; $x++) {
        $atlas.SetPixel($offsetX + $x, $y, $tile.GetPixel($x, $y))
      }
    }
  }
  $layerPath = Join-Path $OutDir 'wraith_layer_1.png'
  $atlas.Save($layerPath, [System.Drawing.Imaging.ImageFormat]::Png)
  $atlas.Dispose()
  "wrote $layerPath"
  "palette bases: grey=$($GreyBase -join ','), orange=$($OrangeBase -join ','), charcoal=$($CharcoalBase -join ',')"

  foreach ($tile in $tiles) { $tile.Dispose() }
}
finally {
  foreach ($tile in $sourceTiles) { if ($tile) { $tile.Dispose() } }
  foreach ($stream in $sourceStreams) { if ($stream) { $stream.Dispose() } }
}
