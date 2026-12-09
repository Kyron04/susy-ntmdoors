# Cognitive Dampener texture generator.
# Converts each speaker part texture to a light grey luminance ramp with deterministic noise.

Add-Type -AssemblyName System.Drawing

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$root = Resolve-Path (Join-Path $scriptDir '..\..')
$textureDir = Join-Path $root 'src\main\resources\assets\ntmdoors\textures\blocks'

$sourcePrefix = 'speaker_'
$targetPrefix = 'cognitive_dampener_'

Get-ChildItem $textureDir -Filter "$sourcePrefix*.png" | ForEach-Object {
    $suffix = $_.BaseName.Substring($sourcePrefix.Length)
    $output = Join-Path $textureDir ($targetPrefix + $suffix + '.png')

    $bitmap = New-Object System.Drawing.Bitmap($_.FullName)
    $min = 255
    $max = 0

    for ($y = 0; $y -lt $bitmap.Height; $y++) {
        for ($x = 0; $x -lt $bitmap.Width; $x++) {
            $color = $bitmap.GetPixel($x, $y)
            if ($color.A -eq 0) { continue }
            $luma = [int](0.299 * $color.R + 0.587 * $color.G + 0.114 * $color.B)
            if ($luma -lt $min) { $min = $luma }
            if ($luma -gt $max) { $max = $luma }
        }
    }

    $seed = 0
    foreach ($ch in $_.BaseName.ToCharArray()) {
        $seed = (($seed * 31) + [int]$ch) -band 0x7fffffff
    }
    $random = New-Object System.Random($seed)

    for ($y = 0; $y -lt $bitmap.Height; $y++) {
        for ($x = 0; $x -lt $bitmap.Width; $x++) {
            $color = $bitmap.GetPixel($x, $y)
            if ($color.A -eq 0) { continue }

            $luma = 0.299 * $color.R + 0.587 * $color.G + 0.114 * $color.B
            if ($max -gt $min) {
                $t = ($luma - $min) / ($max - $min)
            } else {
                $t = 0.5
            }

            $value = [int][Math]::Round(150 + $t * 65 + $random.Next(-10, 11))
            if ($value -lt 0) { $value = 0 }
            if ($value -gt 255) { $value = 255 }

            $bitmap.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($color.A, $value, $value, $value))
        }
    }

    $bitmap.Save($output, [System.Drawing.Imaging.ImageFormat]::Png)
    $bitmap.Dispose()
    Write-Host "Wrote $output"
}
