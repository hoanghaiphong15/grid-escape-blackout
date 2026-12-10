$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (-not (Test-Path -LiteralPath 'GridEscape.jar')) { & "$PSScriptRoot\build-game.ps1" }
& java -jar "$PSScriptRoot\GridEscape.jar"
