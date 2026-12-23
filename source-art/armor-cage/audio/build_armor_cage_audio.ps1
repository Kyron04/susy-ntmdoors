param(
  [string]$Ffmpeg = 'ffmpeg',
  [string]$SoundsDir = (Join-Path $PSScriptRoot '..\..\..\src\main\resources\assets\ntmdoors\sounds\doors')
)

# Builds the armor cage glass open/close cues from the existing Sliding Blast Door audio.
#
# The glass panels slide for exactly 3.0 s (uniform, no stagger), so both cues are one continuous
# 3.0 s clip with no looping: the Sliding Blast Door movement clip (door_sliding_opening.ogg,
# 1.10 s) is slowed with ffmpeg's pitch-preserving atempo filter to fill the travel and is followed
# by the matching Sliding Blast Door end cue (door_sliding_opened.ogg or door_sliding_shut.ogg).
# Outputs mono 44.1 kHz Ogg Vorbis q4, exactly 3.000 s long, matching the other door sounds.

$ErrorActionPreference = 'Stop'
$opening = Join-Path $SoundsDir 'door_sliding_opening.ogg'
$opened = Join-Path $SoundsDir 'door_sliding_opened.ogg'
$shut = Join-Path $SoundsDir 'door_sliding_shut.ogg'
foreach ($input in @($opening, $opened, $shut)) {
  if (-not (Test-Path -LiteralPath $input)) { throw "Missing source clip: $input" }
}
$outOpen = Join-Path $SoundsDir 'door_armor_cage_open.ogg'
$outClose = Join-Path $SoundsDir 'door_armor_cage_close.ogg'

# Open: 2.12 s stretched slide (atempo 0.52) + 0.89 s opened cue, padded/trimmed to 3.000 s.
& $Ffmpeg -y -v error -i $opening -i $opened -filter_complex `
  "[0:a]atempo=0.52,afade=t=in:st=0:d=0.03[slide];[1:a]afade=t=in:st=0:d=0.02[stop];[slide][stop]concat=n=2:v=0:a=1,apad=whole_dur=3.0,atrim=0:3.0,afade=t=out:st=2.95:d=0.05[out]" `
  -map "[out]" -ac 1 -ar 44100 -c:a libvorbis -q:a 4 $outOpen
if ($LASTEXITCODE -ne 0) { throw 'ffmpeg failed for door_armor_cage_open.ogg' }

# Close: 2.34 s stretched slide (atempo 0.5 x 0.94 = 0.47) + 0.66 s shut cue, padded/trimmed to 3.000 s.
& $Ffmpeg -y -v error -i $opening -i $shut -filter_complex `
  "[0:a]atempo=0.5,atempo=0.94,afade=t=in:st=0:d=0.03[slide];[1:a]afade=t=in:st=0:d=0.02[stop];[slide][stop]concat=n=2:v=0:a=1,apad=whole_dur=3.0,atrim=0:3.0,afade=t=out:st=2.96:d=0.04[out]" `
  -map "[out]" -ac 1 -ar 44100 -c:a libvorbis -q:a 4 $outClose
if ($LASTEXITCODE -ne 0) { throw 'ffmpeg failed for door_armor_cage_close.ogg' }

"wrote $outOpen ($((Get-Item -LiteralPath $outOpen).Length) bytes)"
"wrote $outClose ($((Get-Item -LiteralPath $outClose).Length) bytes)"
