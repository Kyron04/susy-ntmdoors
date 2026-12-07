param(
  [string]$BbPath = "C:\Users\goods\OneDrive\Documents\Default Project\vault-door\model\circular_vault_door_blockout.bbmodel",
  [string]$OutPath = "C:\Users\goods\OneDrive\Documents\Default Project\susy-ntmdoors\src\main\resources\assets\ntmdoors\models\doors\circular_vault_door.obj"
)

$ErrorActionPreference = 'Stop'
$inv = [System.Globalization.CultureInfo]::InvariantCulture
$t = Get-Content $BbPath -Raw | ConvertFrom-Json
$order = @('Frame', 'Door', 'Wheel', 'RailOuter', 'RailInner')

$sb = New-Object System.Text.StringBuilder
[void]$sb.Append("# Circular vault door - generated from $([System.IO.Path]::GetFileName($BbPath))`n")
[void]$sb.Append("# Blockbench units / 16, rotated 180 deg about Y, UV V flipped for ObjModel`n")

$vIndex = 0
$tIndex = 0
$faceCount = 0
$map = @{}

foreach ($name in $order) {
  $e = $t.elements | Where-Object { $_.name -eq $name } | Select-Object -First 1
  if (-not $e) { continue }
  $ox = [double]$e.origin[0]
  $oy = [double]$e.origin[1]
  $oz = [double]$e.origin[2]

  [void]$sb.Append("g $name`n")
  foreach ($fp in $e.faces.PSObject.Properties) {
    $face = $fp.Value
    $keys = @($face.vertices)
    if ($keys.Count -lt 3) { continue }
    $tokens = @()
    foreach ($key in $keys) {
      $uvPair = $face.uv.$key
      if ($null -eq $uvPair) { throw "Face $($fp.Name) in $name has no UV for $key" }
      $uPix = [double]$uvPair[0]
      $vPix = [double]$uvPair[1]
      $sig = "$key|$($uPix.ToString('0.###',$inv))|$($vPix.ToString('0.###',$inv))"
      $idx = $map[$sig]
      if (-not $idx) {
        $v = $e.vertices.$key
        $wx = ([double]$v[0] + $ox) / 16.0
        $wy = ([double]$v[1] + $oy) / 16.0
        $wz = ([double]$v[2] + $oz) / 16.0
        $mx = -$wx
        $mz = -$wz
        $vIndex++
        $tIndex++
        [void]$sb.Append('v ' + $mx.ToString('0.######',$inv) + ' ' + $wy.ToString('0.######',$inv) + ' ' + $mz.ToString('0.######',$inv) + "`n")
        [void]$sb.Append('vt ' + ($uPix / 512.0).ToString('0.######',$inv) + ' ' + (1.0 - ($vPix / 512.0)).ToString('0.######',$inv) + "`n")
        $idx = $vIndex
        $map[$sig] = $idx
      }
      $tokens += ('' + $idx + '/' + $idx)
    }
    [void]$sb.Append('f ' + ($tokens -join ' ') + "`n")
    $faceCount++
  }
}

[System.IO.File]::WriteAllText($OutPath, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))
"wrote $OutPath"
"vertices: $vIndex, faces: $faceCount, size: $((Get-Item $OutPath).Length) bytes"
