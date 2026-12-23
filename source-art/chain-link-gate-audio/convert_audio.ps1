param(
  [string]$InputWav = (Join-Path $PSScriptRoot 'ol12chainlinkopen.wav'),
  [string]$OutOgg = (Join-Path $PSScriptRoot '..\..\src\main\resources\assets\ntmdoors\sounds\doors\door_chain_link_gate.ogg')
)

# Trims a short open/close chain-link gate rattle from the Portal 2 public
# sound library recording "ol12chainlinkopen.wav" (sourcesounds/portal2) and
# converts it to the runtime mono 44.1 kHz Ogg Vorbis cue shared by the
# 1x2 Chain Link Fence Gate and 3 by 1 Chain Link Fence Gate.
#
# The 10.138 s source is a continuous chain-link gate opening recording with
# the chain rattle throughout. The cue takes the first 1.20 s (0.00-1.20 s),
# which includes the opening clank and rattle, applies a 20 ms fade-in and a
# 200 ms fade-out, a +3.0 dB level lift (mean about -20.5 dB, peak about
# -4.5 dB, matching the other short gate cues), and writes libvorbis quality 4.

$ErrorActionPreference = 'Stop'
if (-not (Test-Path -LiteralPath $InputWav)) { throw "Missing source WAV: $InputWav" }
$outDir = Split-Path -Path $OutOgg -Parent
if ($outDir -and -not (Test-Path -LiteralPath $outDir)) { New-Item -ItemType Directory -Force -Path $outDir | Out-Null }

& ffmpeg -y -hide_banner -loglevel error -ss 0.0 -t 1.20 -i $InputWav `
  -ac 1 -ar 44100 `
  -af "volume=3.0dB,afade=t=in:st=0:d=0.02,afade=t=out:st=1.0:d=0.20" `
  -c:a libvorbis -q:a 4 $OutOgg
if ($LASTEXITCODE -ne 0) { throw "ffmpeg failed with exit code $LASTEXITCODE" }

"wrote $OutOgg ($((Get-Item -LiteralPath $OutOgg).Length) bytes)"
