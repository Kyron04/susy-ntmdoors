param(
  [string]$OutDir = (Join-Path $PSScriptRoot '..\..\..\src\main\resources\assets\ntmdoors\sounds\doors')
)

$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

function Convert-Sound($input, $output, [switch]$Reverse) {
  $arguments = @('-y', '-v', 'error', '-i', (Join-Path $PSScriptRoot $input))
  if ($Reverse) { $arguments += @('-af', 'areverse') }
  $arguments += @('-ac', '1', '-ar', '44100', '-c:a', 'libvorbis', '-q:a', '4',
      (Join-Path $OutDir $output))
  & ffmpeg @arguments
  if ($LASTEXITCODE -ne 0) { throw "ffmpeg failed for $input" }
  "wrote $output"
}

Convert-Sound 'blackmesa-charge.wav' 'door_shroud_charge.ogg'
Convert-Sound 'blackmesa-thunder.wav' 'door_shroud_thunder.ogg'
Convert-Sound 'portal-open.mp3' 'door_shroud_portal.ogg'
Convert-Sound 'portal-open.mp3' 'door_shroud_portal_close.ogg' -Reverse
Convert-Sound 'blackmesa-charge.wav' 'door_shroud_charge_down.ogg' -Reverse

# The open hum and bass drop are original project audio, synthesised here rather than
# converted from a third-party recording.
& ffmpeg -y -v error `
    -f lavfi -i 'sine=frequency=55:duration=4' `
    -f lavfi -i 'sine=frequency=110:duration=4' `
    -filter_complex '[0:a]volume=0.35[a];[1:a]volume=0.15[b];[a][b]amix=inputs=2:duration=longest' `
    -ac 1 -ar 44100 -c:a libvorbis -q:a 4 (Join-Path $OutDir 'door_shroud_hum.ogg')
if ($LASTEXITCODE -ne 0) { throw 'ffmpeg failed for door_shroud_hum.ogg' }
'wrote door_shroud_hum.ogg'

& ffmpeg -y -v error `
    -f lavfi -i 'aevalsrc=0.7*sin(2*PI*(90*t-15*t*t)):s=44100:d=1.4' `
    -af 'afade=t=out:st=0.6:d=0.8' `
    -ac 1 -ar 44100 -c:a libvorbis -q:a 4 (Join-Path $OutDir 'door_shroud_bass_drop.ogg')
if ($LASTEXITCODE -ne 0) { throw 'ffmpeg failed for door_shroud_bass_drop.ogg' }
'wrote door_shroud_bass_drop.ogg'
