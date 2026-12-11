$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
& "$PSScriptRoot\build-game.ps1"
New-Item -ItemType Directory -Path 'evidence\v2' -Force | Out-Null
& java '-Djava.awt.headless=true' -cp GridEscape.jar GameV2Tests evidence\v2 2>&1 | Tee-Object -FilePath evidence\v2\game-tests.txt
if ($LASTEXITCODE -ne 0) { throw 'V2 game verification failed' }
& java -cp GridEscape.jar ProjectTests 2>&1 | Tee-Object -FilePath evidence\v2\core-regression.txt
if ($LASTEXITCODE -ne 0) { throw 'Pathfinding core regression failed' }
& java '-Djava.awt.headless=true' -cp GridEscape.jar SandboxApp --gui-test 2>&1 | Tee-Object -FilePath evidence\v2\lab-tests.txt
if ($LASTEXITCODE -ne 0) { throw 'Algorithm Lab verification failed' }
Write-Output 'Game v0.2 automated verification passed. Native keyboard/audio still need a real-device playtest.'
