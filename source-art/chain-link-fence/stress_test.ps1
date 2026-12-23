# SPDX-License-Identifier: GPL-3.0-only
# Chain-link fence server stress test.
#
# Starts a disposable flat Forge dev server with the test-only chunk-ticket
# mod, places many valid multi-cell fence pieces (CORE/DUMMY states and tile
# entities) with RCON, and records /forge tps plus /stressmax tick timings.
# The world and server.properties are kept separate from the normal dev world;
# the original server.properties is restored afterwards.

param(
    [int[]]$MixedCounts = @(250, 500, 1000, 2000),
    [int[]]$HeavyCounts = @(250, 500, 1000, 2000),
    [int]$Samples = 3,
    [int]$SettleSeconds = 5,
    [int]$WarmupSeconds = 8,
    [switch]$KeepWorld,
    [switch]$SkipHeavy
)

$ErrorActionPreference = 'Stop'

$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$runDir = Join-Path $repo 'run'
$serverProps = Join-Path $runDir 'server.properties'
$backupProps = Join-Path $runDir 'server.properties.fence-stress-backup'
$serverLog = Join-Path $runDir 'logs\stress-fences-server.log'
$resultDir = Join-Path $repo 'docs\stress'
$timestamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$csvPath = Join-Path $resultDir "fences-$timestamp.csv"
$reportPath = Join-Path $resultDir 'fences.md'
$rconPort = 25577
$rconPassword = 'fence-stress'
$serverPort = 25567
$worldName = 'stress-fences'

New-Item -ItemType Directory -Force -Path $resultDir | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $runDir 'logs') | Out-Null

function Write-Log {
    param([string]$Message)
    Write-Host "$(Get-Date -Format 'HH:mm:ss') $Message"
}

function Read-Exact {
    param($Stream, [int]$Count)
    $buffer = New-Object byte[] $Count
    $offset = 0
    while ($offset -lt $Count) {
        $read = $Stream.Read($buffer, $offset, $Count - $offset)
        if ($read -le 0) { throw 'RCON connection closed' }
        $offset += $read
    }
    return $buffer
}

function Read-RconPacket {
    param($Client)
    $stream = $Client.GetStream()
    $length = [BitConverter]::ToInt32((Read-Exact $stream 4), 0)
    if ($length -lt 10 -or $length -gt 10485760) { throw "Invalid RCON packet length: $length" }
    $data = Read-Exact $stream $length
    $id = [BitConverter]::ToInt32($data, 0)
    $type = [BitConverter]::ToInt32($data, 4)
    $payloadLength = $length - 10
    $payload = ''
    if ($payloadLength -gt 0) { $payload = [Text.Encoding]::UTF8.GetString($data, 8, $payloadLength) }
    [pscustomobject]@{ Id = $id; Type = $type; Payload = $payload.TrimEnd([char]0) }
}

function Send-RconPacket {
    param($Client, [int]$Id, [int]$Type, [string]$Payload)
    $payloadBytes = [Text.Encoding]::UTF8.GetBytes($Payload)
    $memory = New-Object System.IO.MemoryStream
    $writer = New-Object System.IO.BinaryWriter($memory)
    $writer.Write([int](4 + 4 + $payloadBytes.Length + 2))
    $writer.Write([int]$Id)
    $writer.Write([int]$Type)
    $writer.Write($payloadBytes)
    $writer.Write([byte]0)
    $writer.Write([byte]0)
    $writer.Flush()
    $packet = $memory.ToArray()
    $stream = $Client.GetStream()
    $stream.Write($packet, 0, $packet.Length)
    $stream.Flush()
}

function Connect-Rcon {
    $client = New-Object System.Net.Sockets.TcpClient
    $client.ReceiveTimeout = 120000
    $client.SendTimeout = 120000
    $client.Connect('127.0.0.1', $rconPort)
    $authId = 12345
    Send-RconPacket $client $authId 3 $rconPassword
    for ($i = 0; $i -lt 5; $i++) {
        $packet = Read-RconPacket $client
        if ($packet.Type -eq 2) {
            if ($packet.Id -eq $authId) { return $client }
            throw "RCON authentication failed (response id $($packet.Id))"
        }
    }
    throw 'RCON authentication response was not received'
}

function Invoke-Rcon {
    param($Client, [string]$Command)
    $id = [int](Get-Random -Minimum 1 -Maximum 1000000)
    Send-RconPacket $Client $id 2 $Command
    $packet = Read-RconPacket $Client
    $guard = 0
    while ($packet.Id -ne $id -and $guard -lt 5) {
        $packet = Read-RconPacket $Client
        $guard++
    }
    if ($packet.Id -ne $id) { throw "RCON response id mismatch for command: $Command" }
    return $packet.Payload
}

function Get-Tps {
    param($Client)
    $text = (Invoke-Rcon $Client 'forge tps') -replace '§.', ''
    $match = [regex]::Match($text,
        'Overall\s*:\s*Mean tick time:\s*([0-9.]+)\s*ms\.\s*Mean TPS:\s*([0-9.]+)')
    if (-not $match.Success) {
        $match = [regex]::Match($text,
            'Dim\s+0\s+\(overworld\)\s*:\s*Mean tick time:\s*([0-9.]+)\s*ms\.\s*Mean TPS:\s*([0-9.]+)')
    }
    if (-not $match.Success) { throw "Could not parse /forge tps output: $text" }
    [pscustomobject]@{ Mspt = [double]$match.Groups[1].Value; Tps = [double]$match.Groups[2].Value; Raw = $text }
}

function Wait-Rcon {
    param($Process, [int]$TimeoutSeconds = 300)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        if ($Process -ne $null -and $Process.HasExited) {
            $tail = ''
            if (Test-Path $serverLog) { $tail = (Get-Content $serverLog -Tail 40) -join "`n" }
            throw "Server process exited before RCON was ready.`n$tail"
        }
        try { return Connect-Rcon } catch { Start-Sleep -Seconds 2 }
    }
    throw "Timed out waiting for RCON on port $rconPort"
}

function Start-ServerProcess {
    if (Test-Path $serverLog) { Remove-Item $serverLog -Force }
    $env:JAVA_TOOL_OPTIONS = '-Djava.awt.headless=true'
    $command = '/c gradlew.bat runServer -PnoVersionBump --console=plain --no-daemon > "' + $serverLog + '" 2>&1'
    Start-Process -FilePath 'cmd.exe' -ArgumentList $command -WorkingDirectory $repo -PassThru -WindowStyle Hidden
}

function Wait-Fill {
    param($Client, [int]$TimeoutSeconds = 180)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $status = (Invoke-Rcon $Client 'stressfill status') -replace '§.', ''
        if ($status -match 'done') { return }
        if ($status -match 'error') { throw "stressfill failed: $status" }
        Start-Sleep -Milliseconds 300
    }
    throw 'Timed out waiting for stressfill.'
}

function Wait-Fences {
    param($Client, [int]$TimeoutSeconds = 300)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $status = (Invoke-Rcon $Client 'stressfences status') -replace '§.', ''
        if ($status -match 'done') { return $status }
        if ($status -match 'error') { throw "stressfences failed: $status" }
        Start-Sleep -Milliseconds 300
    }
    throw 'Timed out waiting for stressfences.'
}

function Clear-FenceVolume {
    param($Client)
    Invoke-Rcon $Client 'stressfill 5 4 7 123 8 127 minecraft:air' | Out-Null
    Wait-Fill $Client
    Start-Sleep -Seconds 2
}

function Get-FenceTileEntities {
    param([string]$Profile, [int]$Count)
    if ($Profile -eq 'heavy') { return 9 * $Count }
    $tesPerChoice = @(1,1,1,1,1, 1,1,1, 1,1, 1,1,1, 9,9,9, 3,3, 3,3,3)
    $total = 0
    for ($i = 0; $i -lt $Count; $i++) { $total += $tesPerChoice[$i % $tesPerChoice.Length] }
    return $total
}

function Place-Fences {
    param($Client, [string]$Profile, [int]$Count)
    Invoke-Rcon $Client "stressfences place $Profile $Count" | Out-Null
    $status = Wait-Fences $Client
    Write-Log "  $status"
    Start-Sleep -Seconds $SettleSeconds
}

function Measure-Tps {
    param($Client, [int]$Count)
    Invoke-Rcon $Client 'stressmax reset' | Out-Null
    $samples = @()
    for ($i = 0; $i -lt $Count; $i++) {
        $samples += Get-Tps $Client
        if ($i -lt $Count - 1) { Start-Sleep -Seconds 1 }
    }
    $average = ($samples | Measure-Object -Property Mspt -Average).Average
    $tps = ($samples | Measure-Object -Property Tps -Average).Average
    $maxText = (Invoke-Rcon $Client 'stressmax report') -replace '§.', ''
    $maxMatch = [regex]::Match($maxText, 'avg=([0-9.]+)ms p95=([0-9.]+)ms max=([0-9.]+)ms')
    if (-not $maxMatch.Success) { throw "Could not parse /stressmax output: $maxText" }
    [pscustomobject]@{
        Mspt = [math]::Round($average, 3)
        TickAvgMspt = [math]::Round([double]$maxMatch.Groups[1].Value, 3)
        P95Mspt = [math]::Round([double]$maxMatch.Groups[2].Value, 3)
        MaxMspt = [math]::Round([double]$maxMatch.Groups[3].Value, 3)
        Tps = [math]::Round($tps, 3)
    }
}

$results = New-Object System.Collections.Generic.List[object]
$serverProcess = $null
$rcon = $null
$previousJavaToolOptions = $env:JAVA_TOOL_OPTIONS

function Add-Result {
    param($Client, [string]$Mode, [string]$Profile, [int]$Fences, [int]$Tes, [string]$Note)
    $measure = Measure-Tps $Client $Samples
    $results.Add([pscustomobject]@{
        Mode = $Mode; Profile = $Profile; Fences = $Fences; TileEntities = $Tes
        Mspt = $measure.Mspt; P95Mspt = $measure.P95Mspt; MaxMspt = $measure.MaxMspt
        Tps = $measure.Tps; Note = $Note
    }) | Out-Null
    Write-Log ("  {0}: fences={1} TEs={2} mspt={3} p95={4} max={5} tps={6}" -f
        $Mode, $Fences, $Tes, $measure.Mspt, $measure.P95Mspt, $measure.MaxMspt, $measure.Tps)
}

try {
    Copy-Item -LiteralPath $serverProps -Destination $backupProps -Force
    Write-Log "Backed up server.properties to $backupProps"

    $stressModSource = Join-Path $repo 'source-art\cognitive-dampener\stress-mod'
    $stressModJar = Join-Path $runDir 'mods\ntmdoorsstress-1.0.jar'
    $needsBuild = -not (Test-Path $stressModJar)
    if (-not $needsBuild) {
        $jarTime = (Get-Item $stressModJar).LastWriteTime
        $newer = Get-ChildItem $stressModSource -Recurse -File -ErrorAction SilentlyContinue |
            Where-Object { $_.LastWriteTime -gt $jarTime } | Select-Object -First 1
        if ($null -ne $newer) { $needsBuild = $true }
    }
    if ($needsBuild) {
        Write-Log 'Building the test chunk-loader/fence placement mod...'
        & (Join-Path $stressModSource 'build.ps1')
    }

    $stressProperties = @"
#Minecraft server properties
#Fence stress test - generated by source-art/chain-link-fence/stress_test.ps1
generator-settings=
op-permission-level=4
allow-nether=false
level-name=$worldName
enable-query=false
allow-flight=true
prevent-proxy-connections=false
server-port=$serverPort
max-world-size=29999984
level-type=FLAT
enable-rcon=true
rcon.port=$rconPort
rcon.password=$rconPassword
broadcast-rcon-to-ops=false
force-gamemode=true
level-seed=
server-ip=
network-compression-threshold=256
max-build-height=256
spawn-npcs=false
white-list=false
spawn-animals=false
snooper-enabled=false
hardcore=false
resource-pack-sha1=
online-mode=false
resource-pack=
pvp=false
difficulty=0
enable-command-block=false
player-idle-timeout=0
gamemode=1
max-players=1
max-tick-time=-1
spawn-monsters=false
generate-structures=false
view-distance=4
motd=Fence stress test
"@
    Set-Content -Path $serverProps -Value $stressProperties -Encoding ASCII

    Write-Log 'Starting dev server (prepare world spawn)...'
    $serverProcess = Start-ServerProcess
    $rcon = Wait-Rcon -Process $serverProcess
    Invoke-Rcon $rcon 'setworldspawn 0 4 0' | Out-Null
    Invoke-Rcon $rcon 'save-all' | Out-Null
    Start-Sleep -Seconds 3
    try { Invoke-Rcon $rcon 'stop' | Out-Null } catch { }
    try { $rcon.Close() } catch { }
    $rcon = $null
    if (-not $serverProcess.WaitForExit(120000)) {
        taskkill /PID $serverProcess.Id /T /F | Out-Null
    }

    Write-Log 'Restarting dev server with force-loaded chunks...'
    $serverProcess = Start-ServerProcess
    $rcon = Wait-Rcon -Process $serverProcess
    Invoke-Rcon $rcon 'setworldspawn 0 4 0' | Out-Null
    Invoke-Rcon $rcon 'gamerule doDaylightCycle false' | Out-Null
    Invoke-Rcon $rcon 'gamerule doWeatherCycle false' | Out-Null
    Invoke-Rcon $rcon 'gamerule doMobSpawning false' | Out-Null
    Invoke-Rcon $rcon 'gamerule doFireTick false' | Out-Null
    Invoke-Rcon $rcon 'gamerule randomTickSpeed 0' | Out-Null
    Invoke-Rcon $rcon 'difficulty peaceful' | Out-Null
    Invoke-Rcon $rcon 'time set 6000' | Out-Null
    Invoke-Rcon $rcon 'weather clear' | Out-Null
    $chunkForce = Invoke-Rcon $rcon 'stresschunk force 0 0 7'
    Write-Log "  $chunkForce"
    Clear-FenceVolume $rcon
    Invoke-Rcon $rcon 'save-off' | Out-Null
    Write-Log "Warming up the server for $WarmupSeconds seconds..."
    Start-Sleep -Seconds $WarmupSeconds

    Write-Log 'Baseline (0 fences)'
    Add-Result $rcon 'baseline' 'none' 0 0 'empty 225 forced chunks'

    foreach ($count in $MixedCounts) {
        Write-Log "Mixed all-types profile: $count fence pieces"
        Place-Fences $rcon 'all' $count
        $tes = Get-FenceTileEntities 'all' $count
        Add-Result $rcon 'mixed-all' 'all' $count $tes '21-type cycle'
    }
    Clear-FenceVolume $rcon
    Write-Log 'Control after clearing mixed fences'
    Add-Result $rcon 'control-mixed' 'none' 0 0 'after clear'

    if (-not $SkipHeavy) {
        foreach ($count in $HeavyCounts) {
            Write-Log "Heavy 3x3 straight-panel profile: $count fence pieces"
            Place-Fences $rcon 'heavy' $count
            $tes = Get-FenceTileEntities 'heavy' $count
            Add-Result $rcon 'heavy-3x3' 'heavy' $count $tes '3x3 straight'
        }
        Clear-FenceVolume $rcon
        Write-Log 'Control after clearing heavy fences'
        Add-Result $rcon 'control-heavy' 'none' 0 0 'after clear'
    }

    $results | Export-Csv -Path $csvPath -NoTypeInformation -Encoding UTF8
    Write-Log "Results CSV: $csvPath"

    $lines = New-Object System.Collections.Generic.List[string]
    $lines.Add('# Chain-link fence stress test') | Out-Null
    $lines.Add('') | Out-Null
    $lines.Add("Generated: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')") | Out-Null
    $lines.Add('') | Out-Null
    $lines.Add('Environment: Forge 1.12.2 dev server, flat world, 225 force-loaded chunks (test-only chunk-ticket mod), no players, no mobs, no weather, saves off, JDK 8.') | Out-Null
    $lines.Add('') | Out-Null
    $lines.Add('| Mode | Fences | Tile entities | Mean (ms) | P95 (ms) | Max (ms) | Mean TPS | Notes |') | Out-Null
    $lines.Add('| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |') | Out-Null
    foreach ($row in $results) {
        $lines.Add(("| {0} | {1} | {2} | {3} | {4} | {5} | {6} | {7} |" -f
            $row.Mode, $row.Fences, $row.TileEntities, $row.Mspt, $row.P95Mspt, $row.MaxMspt, $row.Tps, $row.Note)) | Out-Null
    }
    $lines.Add('') | Out-Null
    $lines.Add('The mixed profile cycles through all 21 fence blocks (straight, inner/outer corners, beam panels, 1x2 wide pieces, 2x2 panels and 3x3 panels/corners plus 3x1 panels). The heavy profile places only 3x3 straight panels at 9 tile entities per piece. Fences are static and do not tick; the server cost is loaded tile-entity bookkeeping, chunk data and placement/removal work. Client rendering cost is not included in server tick time.') | Out-Null
    $baseline = $results | Where-Object { $_.Mode -eq 'baseline' } | Select-Object -First 1
    $lastMixed = $results | Where-Object { $_.Mode -eq 'mixed-all' } | Select-Object -Last 1
    $lastHeavy = $results | Where-Object { $_.Mode -eq 'heavy-3x3' } | Select-Object -Last 1
    if ($null -ne $lastMixed) {
        $lines.Add('') | Out-Null
        $delta = [double]$lastMixed.Mspt - [double]$baseline.Mspt
        $lines.Add(("Mixed at {0} pieces / {1} tile entities: {2} ms mean (delta {3:+0.000;-0.000;0.000} ms vs baseline), {4} ms p95, {5} ms max, {6} TPS." -f
            $lastMixed.Fences, $lastMixed.TileEntities, $lastMixed.Mspt, $delta, $lastMixed.P95Mspt, $lastMixed.MaxMspt, $lastMixed.Tps)) | Out-Null
    }
    if ($null -ne $lastHeavy) {
        $deltaHeavy = [double]$lastHeavy.Mspt - [double]$baseline.Mspt
        $lines.Add(("3x3-heavy at {0} pieces / {1} tile entities: {2} ms mean (delta {3:+0.000;-0.000;0.000} ms vs baseline), {4} ms p95, {5} ms max, {6} TPS." -f
            $lastHeavy.Fences, $lastHeavy.TileEntities, $lastHeavy.Mspt, $deltaHeavy, $lastHeavy.P95Mspt, $lastHeavy.MaxMspt, $lastHeavy.Tps)) | Out-Null
    }
    Set-Content -Path $reportPath -Value $lines -Encoding UTF8
    Write-Log "Report: $reportPath"
} finally {
    if ($rcon -ne $null) {
        try { Invoke-Rcon $rcon 'stresschunk release' | Out-Null } catch { }
        try { Invoke-Rcon $rcon 'save-on' | Out-Null } catch { }
        try { Invoke-Rcon $rcon 'stop' | Out-Null } catch { }
        try { $rcon.Close() } catch { }
    }
    if ($serverProcess -ne $null -and -not $serverProcess.HasExited) {
        try { $serverProcess.WaitForExit(120000) | Out-Null } catch { }
        if (-not $serverProcess.HasExited) {
            try { taskkill /PID $serverProcess.Id /T /F | Out-Null } catch { }
        }
    }
    if (Test-Path $backupProps) {
        Copy-Item -LiteralPath $backupProps -Destination $serverProps -Force
        Remove-Item -LiteralPath $backupProps -Force
        Write-Log 'Restored server.properties'
    }
    if ($null -eq $previousJavaToolOptions) {
        Remove-Item Env:JAVA_TOOL_OPTIONS -ErrorAction SilentlyContinue
    } else {
        $env:JAVA_TOOL_OPTIONS = $previousJavaToolOptions
    }
    if (-not $KeepWorld) {
        $worldPath = Join-Path $runDir $worldName
        if (Test-Path $worldPath) {
            try { Remove-Item $worldPath -Recurse -Force } catch { Write-Log "Could not delete $worldPath" }
        }
    }
}
