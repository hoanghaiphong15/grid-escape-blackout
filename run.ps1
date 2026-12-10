$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (-not (Test-Path -LiteralPath 'PathfindingSandbox.jar')) { & "$PSScriptRoot\build.ps1" }
& java -jar 'PathfindingSandbox.jar'
