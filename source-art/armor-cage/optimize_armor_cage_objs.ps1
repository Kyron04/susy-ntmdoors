# SPDX-License-Identifier: GPL-3.0-only
param(
  [string]$CageObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\armor_cage.obj'),
  [string]$RampObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\armor_cage_ramp.obj'),
  [string]$WallObj = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\models\doors\armor_cage_wall_mount.obj'),
  [string]$Only = 'cage,ramp,wall'
)

# Compiles ArmorCageOptimizer.java into a temporary folder and runs it on the requested runtime
# armor cage OBJ files. The optimizer removes opaque triangles that are never the frontmost surface
# from any sampled exterior, close-up or chamber-interior view (glass is never removed) and
# retriangulates flat coplanar regions without changing their boundary, UVs or normals.

$ErrorActionPreference = 'Stop'

function Resolve-JavaTool([string]$exeName, [string]$plainName) {
  if ($env:JAVA_HOME) {
    $candidate = Join-Path (Join-Path $env:JAVA_HOME 'bin') $exeName
    if (Test-Path -LiteralPath $candidate) { return $candidate }
  }
  $cmd = Get-Command $plainName -ErrorAction SilentlyContinue
  if ($cmd) { return $cmd.Source }
  throw "Could not find $plainName. Set JAVA_HOME to a JDK 8 installation before running the armor cage optimizer."
}

$javac = Resolve-JavaTool 'javac.exe' 'javac'
$java = Resolve-JavaTool 'java.exe' 'java'
$source = Join-Path $PSScriptRoot 'ArmorCageOptimizer.java'
if (-not (Test-Path -LiteralPath $source)) { throw "Missing optimizer source: $source" }

$classes = Join-Path ([System.IO.Path]::GetTempPath()) 'ntmdoors-armor-cage-optimizer'
if (Test-Path -LiteralPath $classes) { Remove-Item -LiteralPath $classes -Recurse -Force }
New-Item -ItemType Directory -Force -Path $classes | Out-Null

try {
  & $javac -d $classes $source
  if ($LASTEXITCODE -ne 0) { throw 'ArmorCageOptimizer.java failed to compile' }

  $targets = @($Only -split ',' | ForEach-Object { $_.Trim().ToLowerInvariant() } | Where-Object { $_ })
  $profiles = @(
    @{ name = 'cage'; path = $CageObj; header = 'NTM Doors armor cage (Black Mesa Approved Armor Cage), cage only' },
    @{ name = 'ramp'; path = $RampObj; header = 'NTM Doors armor cage ramp (Armor Cage Ramp)' },
    @{ name = 'wall'; path = $WallObj; header = 'NTM Doors wall-mounted armor cage (Black Mesa Approved Armor Cage (Wall Mount))' }
  )
  foreach ($profile in $profiles) {
    if ($targets -notcontains $profile.name) { continue }
    if (-not (Test-Path -LiteralPath $profile.path)) { throw "Missing armor cage OBJ: $($profile.path)" }
    & $java -Xmx3g -cp $classes ArmorCageOptimizer $profile.path $profile.path $profile.name $profile.header
    if ($LASTEXITCODE -ne 0) { throw "Armor cage optimizer failed for $($profile.name)" }
  }
} finally {
  if (Test-Path -LiteralPath $classes) { Remove-Item -LiteralPath $classes -Recurse -Force -ErrorAction SilentlyContinue }
}
