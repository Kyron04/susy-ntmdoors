# SPDX-License-Identifier: GPL-3.0-only
# Builds the test-only chunk-ticket mod into run/mods. It is not part of the
# shipped NTM Doors jar.

$ErrorActionPreference = 'Stop'

$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..')).Path
$javaHome = $env:JAVA_HOME
if (-not $javaHome -or -not (Test-Path (Join-Path $javaHome 'bin\javac.exe'))) {
    throw 'JAVA_HOME must point at a JDK 8 installation.'
}

$forge = Get-ChildItem "$env:USERPROFILE\.gradle\caches\minecraft\net\minecraftforge\forge" `
    -Recurse -Filter 'forgeBin-1.12.2-*.jar' -ErrorAction SilentlyContinue |
    Sort-Object LastWriteTime -Descending | Select-Object -First 1
if ($null -eq $forge) {
    throw 'Could not find the Forge 1.12.2 forgeBin jar in the Gradle cache.'
}

$minecraft = Get-ChildItem "$env:USERPROFILE\.gradle\caches\minecraft\net\minecraft\minecraft_merged\1.12.2" `
    -Filter 'minecraft_merged-1.12.2.jar' -ErrorAction SilentlyContinue |
    Select-Object -First 1
if ($null -eq $minecraft) {
    throw 'Could not find minecraft_merged-1.12.2.jar in the Gradle cache.'
}

$classpath = @($forge.FullName, $minecraft.FullName)
foreach ($entry in @(
        @('com.google.guava\guava', 'guava-21.0.jar'),
        @('com.google.code.gson\gson', 'gson-2.8.0.jar'),
        @('org.apache.commons\commons-lang3', 'commons-lang3-3.5.jar'),
        @('org.apache.logging.log4j\log4j-api', 'log4j-api-*.jar'))) {
    $directory = Join-Path "$env:USERPROFILE\.gradle\caches\modules-2\files-2.1" $entry[0]
    $jar = Get-ChildItem $directory -Recurse -Filter $entry[1] -ErrorAction SilentlyContinue |
        Select-Object -First 1
    if ($null -ne $jar) {
        $classpath += $jar.FullName
    }
}

$buildDir = Join-Path $PSScriptRoot 'build'
if (Test-Path $buildDir) {
    Remove-Item $buildDir -Recurse -Force
}
New-Item -ItemType Directory -Force -Path $buildDir | Out-Null

$sources = @(Get-ChildItem (Join-Path $PSScriptRoot 'src') -Recurse -Filter '*.java' |
    Select-Object -ExpandProperty FullName)
& (Join-Path $javaHome 'bin\javac.exe') -source 1.8 -target 1.8 -encoding UTF-8 `
    -cp ($classpath -join ';') -d $buildDir $sources
if ($LASTEXITCODE -ne 0) {
    throw 'javac failed.'
}

Copy-Item (Join-Path $PSScriptRoot 'resources\*') $buildDir -Recurse -Force

$jarPath = Join-Path $repo 'run\mods\ntmdoorsstress-1.0.jar'
New-Item -ItemType Directory -Force -Path (Split-Path $jarPath) | Out-Null
& (Join-Path $javaHome 'bin\jar.exe') cf $jarPath -C $buildDir .
if ($LASTEXITCODE -ne 0) {
    throw 'jar failed.'
}

Write-Host "Built $jarPath"
