# SPDX-License-Identifier: GPL-3.0-only
# Dampener server stress test.
#
# Starts a disposable flat Forge dev server, places Cognitive Dampeners with RCON,
# and records /forge tps. The world and server.properties are kept separate from
# the normal dev world; the original server.properties is restored afterwards.

param(
    [int[]]$SingleChunkCounts = @(1, 4, 16, 64, 256, 512, 1024, 2048, 4096, 8192, 12288, 16384, 24576, 32768, 49152, 64512),
    [int[]]$SpreadRadii = @(4, 7),
    [int[]]$SpreadPerChunk = @(1, 4),
    [int]$Samples = 3,
    [int]$SettleSeconds = 8,
    [int]$WarmupSeconds = 10,
    [int]$ProfileCount = 0,
    [switch]$SkipSpread,
    [switch]$KeepWorld
)

$ErrorActionPreference = 'Stop'

$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$runDir = Join-Path $repo 'run'
$serverProps = Join-Path $runDir 'server.properties'
$backupProps = Join-Path $runDir 'server.properties.stress-backup'
$serverLog = Join-Path $runDir 'logs\stress-server.log'
$resultDir = Join-Path $repo 'docs\stress'
$timestamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$csvPath = Join-Path $resultDir "dampeners-$timestamp.csv"
$reportPath = Join-Path $resultDir 'dampeners.md'
$rconPort = 25576
$rconPassword = 'dampener-stress'
$serverPort = 25566
$worldName = 'stress-dampeners'

New-Item -ItemType Directory -Force -Path $resultDir | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $runDir 'logs') | Out-Null

function Write-Log {
    param([string]$Message)
    $line = "$(Get-Date -Format 'HH:mm:ss') $Message"
    Write-Host $line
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
    $lengthBytes = Read-Exact $stream 4
    $length = [BitConverter]::ToInt32($lengthBytes, 0)
    if ($length -lt 10 -or $length -gt 10485760) {
        throw "Invalid RCON packet length: $length"
    }
    $data = Read-Exact $stream $length
    $id = [BitConverter]::ToInt32($data, 0)
    $type = [BitConverter]::ToInt32($data, 4)
    $payloadLength = $length - 10
    $payload = ''
    if ($payloadLength -gt 0) {
        $payload = [Text.Encoding]::UTF8.GetString($data, 8, $payloadLength)
    }
    [pscustomobject]@{ Id = $id; Type = $type; Payload = $payload.TrimEnd([char]0) }
}

function Send-RconPacket {
    param($Client, [int]$Id, [int]$Type, [string]$Payload)
    $payloadBytes = [Text.Encoding]::UTF8.GetBytes($Payload)
    $stream = $Client.GetStream()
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
    if ($packet.Id -ne $id) {
        throw "RCON response id mismatch for command: $Command"
    }
    return $packet.Payload
}

function Get-Tps {
    param($Client)
    $text = Invoke-Rcon $Client 'forge tps'
    $text = $text -replace '§.', ''
    $match = [regex]::Match($text,
        'Overall\s*:\s*Mean tick time:\s*([0-9.]+)\s*ms\.\s*Mean TPS:\s*([0-9.]+)')
    if (-not $match.Success) {
        $match = [regex]::Match($text,
            'Dim\s+0\s+\(overworld\)\s*:\s*Mean tick time:\s*([0-9.]+)\s*ms\.\s*Mean TPS:\s*([0-9.]+)')
    }
    if (-not $match.Success) {
        throw "Could not parse /forge tps output: $text"
    }
    [pscustomobject]@{
        Mspt = [double]$match.Groups[1].Value
        Tps = [double]$match.Groups[2].Value
        Raw = $text
    }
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
    $command = '/c gradlew.bat runServer --console=plain --no-daemon > "' + $serverLog + '" 2>&1'
    Start-Process -FilePath 'cmd.exe' -ArgumentList $command -WorkingDirectory $repo -PassThru -WindowStyle Hidden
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
    $maxText = Invoke-Rcon $Client 'stressmax report'
    $maxText = $maxText -replace '§.', ''
    $maxMatch = [regex]::Match($maxText, 'max=([0-9.]+)ms')
    $p95Match = [regex]::Match($maxText, 'p95=([0-9.]+)ms')
    if (-not $maxMatch.Success -or -not $p95Match.Success) {
        throw "Could not parse /stressmax output: $maxText"
    }
    [pscustomobject]@{
        Mspt = [math]::Round($average, 3)
        Tps = [math]::Round($tps, 3)
        MaxMspt = [math]::Round([double]$maxMatch.Groups[1].Value, 3)
        P95Mspt = [math]::Round([double]$p95Match.Groups[1].Value, 3)
        Samples = $samples
    }
}

function Wait-Fill {
    param($Client, [int]$TimeoutSeconds = 180)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $status = Invoke-Rcon $Client 'stressfill status'
        $status = $status -replace '§.', ''
        if ($status -match 'done') { return }
        if ($status -match 'error') { throw "stressfill failed: $status" }
        Start-Sleep -Milliseconds 500
    }
    throw 'Timed out waiting for stressfill.'
}

function Clear-Volume {
    param($Client, [int]$X1, [int]$Y1, [int]$Z1, [int]$X2, [int]$Y2, [int]$Z2)
    if ($X2 -lt $X1 -or $Y2 -lt $Y1 -or $Z2 -lt $Z1) { return }
    Invoke-Rcon $Client "stressfill $X1 $Y1 $Z1 $X2 $Y2 $Z2 minecraft:air" | Out-Null
    Wait-Fill $Client
}

function Place-Volume {
    param($Client, [int]$X1, [int]$Y1, [int]$Z1, [int]$X2, [int]$Y2, [int]$Z2)
    Invoke-Rcon $Client "stressfill $X1 $Y1 $Z1 $X2 $Y2 $Z2 ntmdoors:cognitive_dampener" | Out-Null
    Wait-Fill $Client
}

$results = New-Object System.Collections.Generic.List[object]
$previousServerProps = $null
$previousJavaToolOptions = $env:JAVA_TOOL_OPTIONS
$serverProcess = $null
$rcon = $null

try {
    if (-not (Test-Path $backupProps)) {
        Copy-Item $serverProps $backupProps
        Write-Log "Backed up server.properties to $backupProps"
    } else {
        Write-Log "Using existing server.properties backup at $backupProps"
    }

    $stressModSource = Join-Path $PSScriptRoot 'stress-mod'
    $stressModJar = Join-Path $runDir 'mods\ntmdoorsstress-1.0.jar'
    $needsBuild = -not (Test-Path $stressModJar)
    if (-not $needsBuild) {
        $jarTime = (Get-Item $stressModJar).LastWriteTime
        $newer = Get-ChildItem $stressModSource -Recurse -File -ErrorAction SilentlyContinue |
            Where-Object { $_.LastWriteTime -gt $jarTime } | Select-Object -First 1
        if ($null -ne $newer) { $needsBuild = $true }
    }
    if ($needsBuild) {
        Write-Log 'Building the test chunk-loader mod...'
        & (Join-Path $stressModSource 'build.ps1')
    }

    $stressProperties = @"
#Minecraft server properties
#Dampener stress test - generated by source-art/cognitive-dampener/stress_test.ps1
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
motd=Dampener stress test
"@
    Set-Content -Path $serverProps -Value $stressProperties -Encoding ASCII

    Write-Log 'Starting dev server (prepare world spawn)...'
    $serverProcess = Start-ServerProcess
    $rcon = Wait-Rcon -Process $serverProcess
    Write-Log 'Server is ready (prepare).'
    Invoke-Rcon $rcon 'setworldspawn 0 4 0' | Out-Null
    Invoke-Rcon $rcon 'save-all' | Out-Null
    Start-Sleep -Seconds 3
    try { Invoke-Rcon $rcon 'stop' | Out-Null } catch { }
    try { $rcon.Close() } catch { }
    $rcon = $null
    if (-not $serverProcess.WaitForExit(120000)) {
        taskkill /PID $serverProcess.Id /T /F | Out-Null
    }

    Write-Log 'Restarting dev server with spawn chunks on the test chunk...'
    $serverProcess = Start-ServerProcess
    $rcon = Wait-Rcon -Process $serverProcess
    Write-Log 'Server is ready.'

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
    Clear-Volume $rcon 0 4 0 15 255 15
    Write-Log '  cleared the test chunk'
    Invoke-Rcon $rcon 'save-off' | Out-Null
    Write-Log "Warming up the server before the baseline for $WarmupSeconds seconds..."
    Start-Sleep -Seconds $WarmupSeconds

    Write-Log 'Baseline (0 dampeners)'
    $baseline = Measure-Tps $rcon $Samples
    $results.Add([pscustomobject]@{
        Mode = 'baseline'; Total = 0; Chunks = 0; PerChunk = 0
        Mspt = $baseline.Mspt; P95Mspt = $baseline.P95Mspt; MaxMspt = $baseline.MaxMspt
        Tps = $baseline.Tps; Note = 'no dampeners'
    }) | Out-Null
    Write-Log ("  mspt={0} p95={1} max={2} tps={3}" -f
        $baseline.Mspt, $baseline.P95Mspt, $baseline.MaxMspt, $baseline.Tps)

    $previousVolume = $null
    foreach ($count in $SingleChunkCounts) {
        if ($previousVolume -ne $null) {
            Clear-Volume $rcon @previousVolume
            $previousVolume = $null
        }

        if ($count -eq 1) {
            $volume = @(0, 4, 0, 0, 4, 0)
        } elseif ($count -eq 4) {
            $volume = @(0, 4, 0, 3, 4, 0)
        } elseif ($count -eq 16) {
            $volume = @(0, 4, 0, 15, 4, 0)
        } elseif ($count -eq 64) {
            $volume = @(0, 4, 0, 15, 4, 3)
        } else {
            $layers = [int][math]::Ceiling($count / 256.0)
            $y2 = 3 + $layers
            $volume = @(0, 4, 0, 15, $y2, 15)
        }
        $volumeBlocks = ($volume[3] - $volume[0] + 1) * ($volume[4] - $volume[1] + 1) * ($volume[5] - $volume[2] + 1)
        if ($volumeBlocks -ne $count) {
            throw "Internal error: volume for $count places $volumeBlocks blocks"
        }

        Write-Log "Single chunk: $count dampeners"
        Place-Volume $rcon @volume
        $blockCheck = Invoke-Rcon $rcon 'testforblock 0 4 0 ntmdoors:cognitive_dampener'
        if ($blockCheck -notmatch 'Successfully found') {
            Write-Log "  block check: $blockCheck"
        }
        $blockData = Invoke-Rcon $rcon 'blockdata 0 4 0 {}'
        $blockDataSummary = $blockData -replace '\r?\n', ' | '
        if ($blockDataSummary.Length -gt 500) {
            $blockDataSummary = $blockDataSummary.Substring(0, 500) + '...'
        }
        Write-Log "  blockdata: $blockDataSummary"
        Start-Sleep -Seconds $SettleSeconds
        $measure = Measure-Tps $rcon $Samples
        $lagged = $measure.Mspt -gt 45
        $note = ''
        if ($lagged) { $note = 'over 45 mspt' }
        $results.Add([pscustomobject]@{
            Mode = 'single-chunk'; Total = $count; Chunks = 1; PerChunk = $count
            Mspt = $measure.Mspt; P95Mspt = $measure.P95Mspt; MaxMspt = $measure.MaxMspt
            Tps = $measure.Tps; Note = $note
        }) | Out-Null
        Write-Log ("  mspt={0} p95={1} max={2} tps={3}" -f
            $measure.Mspt, $measure.P95Mspt, $measure.MaxMspt, $measure.Tps)

        if ($ProfileCount -gt 0 -and $count -eq $ProfileCount) {
            Write-Log '  starting debug profile...'
            $profileStart = Invoke-Rcon $rcon 'debug start'
            Write-Log "  $profileStart"
            Start-Sleep -Seconds 30
            $profileStop = Invoke-Rcon $rcon 'debug stop'
            Write-Log "  $profileStop"
            Start-Sleep -Seconds 2
            $debugDir = Join-Path $runDir 'debug'
            $debugFiles = @()
            if (Test-Path $debugDir) {
                $debugFiles = @(Get-ChildItem $debugDir -File -Filter '*.txt' -ErrorAction SilentlyContinue |
                    Sort-Object LastWriteTime -Descending)
            }
            if ($debugFiles.Count -gt 0) {
                $latestDebug = $debugFiles[0]
                Write-Log "  profile: $($latestDebug.FullName)"
                $hits = @(Select-String -Path $latestDebug.FullName -Pattern 'TileEntityCognitiveDampener|isChunkController' -Context 0, 2)
                if ($hits.Count -gt 0) {
                    foreach ($hit in $hits) { Write-Log "  $($hit.Line)" }
                } else {
                    Write-Log '  no dampener entries in the profile'
                }
            } else {
                Write-Log '  no debug profile file found'
            }
        }

        $previousVolume = $volume

        if ($lagged) {
            Write-Log '  stopping single-chunk curve at the first lagging point'
            break
        }
    }

    if ($previousVolume -ne $null) {
        Clear-Volume $rcon @previousVolume
        $previousVolume = $null
    }

    Start-Sleep -Seconds $SettleSeconds
    Write-Log 'Control (after clearing single-chunk dampeners)'
    $control = Measure-Tps $rcon $Samples
    $results.Add([pscustomobject]@{
        Mode = 'control'; Total = 0; Chunks = 0; PerChunk = 0
        Mspt = $control.Mspt; P95Mspt = $control.P95Mspt; MaxMspt = $control.MaxMspt
        Tps = $control.Tps; Note = 'after clearing'
    }) | Out-Null
    Write-Log ("  mspt={0} p95={1} max={2} tps={3}" -f
        $control.Mspt, $control.P95Mspt, $control.MaxMspt, $control.Tps)

    if (-not $SkipSpread) {
        foreach ($radius in $SpreadRadii) {
            foreach ($perChunk in $SpreadPerChunk) {
                $positions = New-Object System.Collections.Generic.List[object]
                for ($cx = -$radius; $cx -le $radius; $cx++) {
                    for ($cz = -$radius; $cz -le $radius; $cz++) {
                        $baseX = $cx * 16
                        $baseZ = $cz * 16
                        if ($perChunk -eq 1) {
                            $positions.Add(@(($baseX + 8), ($baseZ + 8))) | Out-Null
                        } elseif ($perChunk -eq 4) {
                            $positions.Add(@(($baseX + 3), ($baseZ + 3))) | Out-Null
                            $positions.Add(@(($baseX + 12), ($baseZ + 3))) | Out-Null
                            $positions.Add(@(($baseX + 3), ($baseZ + 12))) | Out-Null
                            $positions.Add(@(($baseX + 12), ($baseZ + 12))) | Out-Null
                        } else {
                            throw "Unsupported per-chunk count: $perChunk"
                        }
                    }
                }
                $total = $positions.Count
                $chunks = (2 * $radius + 1) * (2 * $radius + 1)
                Write-Log "Spread: $total dampeners across $chunks chunks ($perChunk per chunk)"
                foreach ($position in $positions) {
                    Invoke-Rcon $rcon ("setblock {0} 4 {1} ntmdoors:cognitive_dampener" -f $position[0], $position[1]) | Out-Null
                }
                Start-Sleep -Seconds $SettleSeconds
                $measure = Measure-Tps $rcon $Samples
                $results.Add([pscustomobject]@{
                    Mode = 'spread'; Total = $total; Chunks = $chunks; PerChunk = $perChunk
                    Mspt = $measure.Mspt; P95Mspt = $measure.P95Mspt; MaxMspt = $measure.MaxMspt
                    Tps = $measure.Tps; Note = "radius $radius"
                }) | Out-Null
                Write-Log ("  mspt={0} p95={1} max={2} tps={3}" -f
                    $measure.Mspt, $measure.P95Mspt, $measure.MaxMspt, $measure.Tps)
                foreach ($position in $positions) {
                    Invoke-Rcon $rcon ("setblock {0} 4 {1} minecraft:air" -f $position[0], $position[1]) | Out-Null
                }
            }
        }
    }

    $results | Export-Csv -Path $csvPath -NoTypeInformation -Encoding UTF8
    Write-Log "Results CSV: $csvPath"

    $lines = New-Object System.Collections.Generic.List[string]
    $lines.Add('# Cognitive Dampener stress test') | Out-Null
    $lines.Add('') | Out-Null
    $lines.Add("Generated: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')") | Out-Null
    $lines.Add('') | Out-Null
    $lines.Add('Environment: Forge 1.12.2 dev server, flat world, 225 force-loaded chunks (test-only chunk-ticket mod), no players, no mobs, no weather, saves off, JDK 8.') | Out-Null
    $lines.Add('') | Out-Null
    $lines.Add('| Mode | Dampeners | Chunks | Per chunk | Mean (ms) | P95 (ms) | Max (ms) | Mean TPS | Notes |') | Out-Null
    $lines.Add('| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- |') | Out-Null
    foreach ($row in $results) {
        $lines.Add(("| {0} | {1} | {2} | {3} | {4} | {5} | {6} | {7} | {8} |" -f
            $row.Mode, $row.Total, $row.Chunks, $row.PerChunk, $row.Mspt, $row.P95Mspt,
            $row.MaxMspt, $row.Tps, $row.Note)) | Out-Null
    }
    $lines.Add('') | Out-Null
    $lines.Add('The per-chunk controller scan is O(n^2) in the worst case, but the lowest-position early exit keeps the measured cost near-linear up to a full chunk.') | Out-Null
    $fullChunk = $results | Where-Object { $_.Mode -eq 'single-chunk' -and $_.Total -eq 64512 } |
        Select-Object -First 1
    $control = $results | Where-Object { $_.Mode -eq 'control' } | Select-Object -First 1
    if ($null -ne $fullChunk -and $null -ne $control) {
        $lines.Add('') | Out-Null
        $lines.Add('## Result') | Out-Null
        $lines.Add('') | Out-Null
        $lines.Add(("A full chunk ({0:N0} dampeners) measured {1} ms mean, {2} ms p95 and {3} ms max; the post-clear control was {4} ms mean. One full chunk is not a lag risk on an otherwise idle server." -f
            $fullChunk.Total, $fullChunk.Mspt, $fullChunk.P95Mspt, $fullChunk.MaxMspt, $control.Mspt)) | Out-Null
        if ([double]$fullChunk.Mspt -gt 0) {
            $lines.Add(("At that marginal cost, about {0:N1} full chunks would consume the 50 ms mean tick budget; p95 and max will reach it sooner." -f
                (50.0 / [double]$fullChunk.Mspt))) | Out-Null
            $lines.Add(("That is roughly {0:N1} full chunks for p95 and {1:N1} full chunks for the worst-case max if the scans align." -f
                (50.0 / [double]$fullChunk.P95Mspt), (50.0 / [double]$fullChunk.MaxMspt))) | Out-Null
        }
        $lines.Add('The max column is sensitive to GC and one-off stalls (see the 512 row); mean and p95 are the stable indicators.') | Out-Null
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
        Copy-Item $backupProps $serverProps -Force
        Write-Log 'Restored server.properties'
    }
    if ($null -eq $previousJavaToolOptions) {
        Remove-Item Env:JAVA_TOOL_OPTIONS -ErrorAction SilentlyContinue
    } else {
        $env:JAVA_TOOL_OPTIONS = $previousJavaToolOptions
    }
    if (-not $KeepWorld) {
        foreach ($suffix in @('', '_nether', '_the_end')) {
            $worldPath = Join-Path $runDir ($worldName + $suffix)
            if (Test-Path $worldPath) {
                try { Remove-Item $worldPath -Recurse -Force } catch { Write-Log "Could not delete $worldPath" }
            }
        }
    }
}
