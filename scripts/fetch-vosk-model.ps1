# Downloads the small English Vosk model into app assets (not committed to git).
$dest = Join-Path $PSScriptRoot "..\app\src\main\assets\model-en-us"
$zip = Join-Path $env:TEMP "vosk-model-small-en-us-0.15.zip"
Invoke-WebRequest "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip" -OutFile $zip
Expand-Archive $zip -DestinationPath $env:TEMP -Force
if (Test-Path $dest) { Remove-Item $dest -Recurse -Force }
Move-Item (Join-Path $env:TEMP "vosk-model-small-en-us-0.15") $dest
