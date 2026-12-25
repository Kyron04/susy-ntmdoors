param(
  [string]$Ffmpeg = 'ffmpeg',
  [string]$SoundsDir = (Join-Path $PSScriptRoot '..\..\..\src\main\resources\assets\ntmdoors\sounds\doors')
)

# Builds the Vent's short pre-move cue from the Water Door's opening lever/unlock cue.
#
# The Water Door opens with door_lever.ogg plus the separate door_wgh_big_start motor loop; its
# swinging panel does not start moving until 1.5 s (halfway through its 60-tick animation). The
# Vent keeps only the non-motor startup cue and cuts off before that 1.5 s move point. The lever
# cue itself ends at 0.900 s, so the cap leaves it intact; short fades prevent clicks.
$ErrorActionPreference = 'Stop'
$source = Join-Path $SoundsDir 'door_lever.ogg'
$out = Join-Path $SoundsDir 'door_vent.ogg'
if (-not (Test-Path -LiteralPath $source)) { throw "Missing source clip: $source" }

& $Ffmpeg -y -v error -i $source -af `
  'atrim=0:1.5,afade=t=in:st=0:d=0.01,afade=t=out:st=0.84:d=0.05' `
  -ac 1 -ar 44100 -c:a libvorbis -q:a 4 $out
if ($LASTEXITCODE -ne 0) { throw 'ffmpeg failed for door_vent.ogg' }

"wrote $out ($((Get-Item -LiteralPath $out).Length) bytes)"
