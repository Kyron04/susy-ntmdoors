param(
  [string]$OutDir = (Join-Path $PSScriptRoot '..\..\..\src\main\resources\assets\ntmdoors\sounds\doors')
)

# Converts the supplied Barred Gate open/close clip into the runtime Ogg Vorbis sound.
#
# The source mp3 (steal-bar-door-close.mp3) is 5.73 s long with 2.125 s of leading silence,
# 2.50 s of active audio and 1.10 s of trailing silence. The active cue is trimmed to
# 2.08..4.72 s (2.64 s), with 10 ms/60 ms fades, downmixed to mono 44.1 kHz Ogg Vorbis q4
# to match the other door movement sounds.

$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$inputPath = Join-Path $PSScriptRoot 'steal-bar-door-close.mp3'
$outputPath = Join-Path $OutDir 'door_barred_gate.ogg'
if (-not (Test-Path -LiteralPath $inputPath)) { throw "Missing source clip: $inputPath" }

$arguments = @(
  '-y', '-v', 'error', '-i', $inputPath,
  '-af', 'atrim=start=2.08:end=4.72,asetpts=PTS-STARTPTS,afade=t=in:st=0:d=0.01,afade=t=out:st=2.58:d=0.06',
  '-vn', '-ac', '1', '-ar', '44100', '-c:a', 'libvorbis', '-q:a', '4',
  $outputPath
)
& ffmpeg @arguments
if ($LASTEXITCODE -ne 0) { throw 'ffmpeg failed for door_barred_gate.ogg' }
"wrote $outputPath ($((Get-Item -LiteralPath $outputPath).Length) bytes)"
