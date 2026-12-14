$ErrorActionPreference = 'Stop'
$folder = Join-Path $PSScriptRoot '..\.work\wav'
New-Item -ItemType Directory -Path $folder -Force | Out-Null
$lines = Import-Csv (Join-Path $PSScriptRoot 'voices.tsv') -Encoding UTF8 -Delimiter "`t"
$speaker = New-Object -ComObject SAPI.SpVoice
foreach ($language in 'zh','en') {
    $name = if ($language -eq 'zh') { 'Huihui' } else { 'Zira' }
    $token = $speaker.GetVoices() | Where-Object { $_.GetDescription().Contains($name) } | Select-Object -First 1
    if (!$token) { throw "Missing Windows voice $name" }
    $speaker.Voice = $token
    $speaker.Rate = 1
    foreach ($line in $lines) {
        $path = Join-Path $folder "$language-$($line.id).wav"
        $stream = New-Object -ComObject SAPI.SpFileStream
        $stream.Format.Type = 22
        $stream.Open($path, 3, $false)
        try {
            $speaker.AudioOutputStream = $stream
            $null = $speaker.Speak($line.$language, 0)
        } finally {
            $stream.Close()
        }
    }
    Write-Output "$name $($lines.Count)"
}
