# SPDX-License-Identifier: GPL-3.0-only
# Chain-link fence junction and double-gate verification.
#
# Starts a disposable flat Forge dev server with the test-only stress mod,
# places the six junction fences and several rows of Chain Link Fence Gates
# with the real item placement path, and checks registry order, junction
# outlines/collision/dismantling, mirrored-leaf pairing, linked opening, swing
# side and variant isolation. The world and server.properties are kept
# separate from the normal dev world; the original server.properties is
# restored afterwards.

param(
    [switch]$KeepWorld,
    [int]$GateTimeoutSeconds = 240
)

$ErrorActionPreference = 'Stop'

$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$runDir = Join-Path $repo 'run'
$serverProps = Join-Path $runDir 'server.properties'
$backupProps = Join-Path $runDir 'server.properties.verify-backup'
$serverLog = Join-Path $runDir 'logs\verify-junctions-server.log'
$transcriptPath = Join-Path $PSScriptRoot 'verify_last.txt'
$rconPort = 25578
$rconPassword = 'verify-junctions'
$serverPort = 25568
$worldName = 'verify-junctions'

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
    return ($packet.Payload -replace '\u00A7.', '')
}

function Wait-Rcon {
    param($Process, [int]$TimeoutSeconds = 420)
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
        $status = Invoke-Rcon $Client 'stressfill status'
        if ($status -match 'done') { return }
        if ($status -match 'error') { throw "stressfill failed: $status" }
        Start-Sleep -Milliseconds 300
    }
    throw 'Timed out waiting for stressfill.'
}

function Wait-Verify {
    param($Client, [string]$Label, [int]$TimeoutSeconds = 240)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $payload = Invoke-Rcon $Client 'stressverify status'
        if ($payload -match '(?m)^verify: done') { return $payload }
        if ($payload -match '(?m)^verify: error') { throw "$Label verification failed:`n$payload" }
        Start-Sleep -Milliseconds 500
    }
    throw "Timed out waiting for $Label verification."
}

$transcript = New-Object System.Collections.Generic.List[string]
$serverProcess = $null
$rcon = $null
$previousJavaToolOptions = $env:JAVA_TOOL_OPTIONS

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
        Write-Log 'Building the test-only verification mod...'
        & (Join-Path $stressModSource 'build.ps1')
    }

    $serverProperties = @"
#Minecraft server properties
#Junction and double-gate verification - generated by source-art/chain-link-fence/verify_junctions_gates.ps1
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
motd=Junction verification
"@
    Set-Content -Path $serverProps -Value $serverProperties -Encoding ASCII

    Write-Log 'Starting disposable dev server...'
    $serverProcess = Start-ServerProcess
    $rcon = Wait-Rcon -Process $serverProcess
    Write-Log 'Server is ready.'

    Invoke-Rcon $rcon 'setworldspawn 0 4 0' | Out-Null
    Invoke-Rcon $rcon 'gamerule doDaylightCycle false' | Out-Null
    Invoke-Rcon $rcon 'gamerule doWeatherCycle false' | Out-Null
    Invoke-Rcon $rcon 'gamerule doMobSpawning false' | Out-Null
    Invoke-Rcon $rcon 'gamerule doFireTick false' | Out-Null
    Invoke-Rcon $rcon 'gamerule randomTickSpeed 0' | Out-Null
    Invoke-Rcon $rcon 'gamerule doMobSpawning false' | Out-Null
    Invoke-Rcon $rcon 'difficulty peaceful' | Out-Null
    Invoke-Rcon $rcon 'time set 6000' | Out-Null
    Invoke-Rcon $rcon 'weather clear' | Out-Null
    $chunkForce = Invoke-Rcon $rcon 'stresschunk force 0 0 2'
    Write-Log "  $chunkForce"
    Invoke-Rcon $rcon 'stressfill 4 3 4 32 10 48 minecraft:air' | Out-Null
    Wait-Fill $rcon
    Start-Sleep -Seconds 2

    $registry = Invoke-Rcon $rcon 'stressverify registry'
    Write-Log 'Registry order:'
    foreach ($line in ($registry -split "`r?`n")) {
        if ($line.Trim().Length -gt 0) { Write-Log "  $line" }
    }
    if ($registry -notmatch 'PASS registry') { throw "Registry verification failed: $registry" }
    $transcript.Add('== registry ==')
    $transcript.Add($registry)

    $creative = Invoke-Rcon $rcon 'stressverify creative'
    Write-Log 'Creative tab:'
    foreach ($line in ($creative -split "`r?`n")) {
        if ($line.Trim().Length -gt 0) { Write-Log "  $line" }
    }
    if ($creative -notmatch 'PASS creative') { throw "Creative tab verification failed: $creative" }
    $transcript.Add('== creative ==')
    $transcript.Add($creative)

    Write-Log 'Running fence junction verification...'
    Invoke-Rcon $rcon 'stressverify fences' | Out-Null
    $fenceOut = Wait-Verify $rcon 'fences' 120
    foreach ($line in ($fenceOut -split "`r?`n")) {
        if ($line.Trim().Length -gt 0) { Write-Log "  $line" }
    }
    $transcript.Add('== fences ==')
    $transcript.Add($fenceOut)

    Write-Log 'Running double-gate verification (opens and closes rows of 1-4 gates)...'
    Invoke-Rcon $rcon 'stressverify gates' | Out-Null
    $gateOut = Wait-Verify $rcon 'gates' $GateTimeoutSeconds
    foreach ($line in ($gateOut -split "`r?`n")) {
        if ($line.Trim().Length -gt 0) { Write-Log "  $line" }
    }
    $transcript.Add('== gates ==')
    $transcript.Add($gateOut)

    $errorHits = @(Select-String -LiteralPath $serverLog -Pattern 'Exception|/ERROR|FAIL ' -ErrorAction SilentlyContinue |
        Where-Object { $_.Line -notmatch 'Apache Maven library folder' -and $_.Line -notmatch 'maven-artifact' })
    if ($errorHits.Count -gt 0) {
        throw "Server log contains errors:`n$(($errorHits | Select-Object -First 20 | ForEach-Object { $_.Line }) -join "`n")"
    }
    $transcript.Add('== result ==')
    $transcript.Add('ALL CHECKS PASSED')
    Set-Content -Path $transcriptPath -Value $transcript -Encoding UTF8
    Write-Log "ALL CHECKS PASSED (saved $transcriptPath)"
} finally {
    if ($rcon -ne $null) {
        try { Invoke-Rcon $rcon 'stresschunk release' | Out-Null } catch { }
        try { Invoke-Rcon $rcon 'save-off' | Out-Null } catch { }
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
