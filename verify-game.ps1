$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
& "$PSScriptRoot\build-game.ps1"
New-Item -ItemType Directory -Path 'evidence\v4' -Force | Out-Null
& java '-Djava.awt.headless=true' -cp GridEscape.jar GameV2Tests evidence\v4 2>&1 | Tee-Object -FilePath evidence\v4\game-tests.txt
if ($LASTEXITCODE -ne 0) { throw 'Sector 07 regression failed' }
& java '-Djava.awt.headless=true' -Xmx512m -cp GridEscape.jar CampaignTests evidence\v4 2>&1 | Tee-Object -FilePath evidence\v4\campaign-tests.txt
if ($LASTEXITCODE -ne 0) { throw 'Campaign verification failed' }
& java -cp GridEscape.jar ProjectTests 2>&1 | Tee-Object -FilePath evidence\v4\core-regression.txt
if ($LASTEXITCODE -ne 0) { throw 'Pathfinding core regression failed' }
& java '-Djava.awt.headless=true' -cp GridEscape.jar SandboxApp --gui-test 2>&1 | Tee-Object -FilePath evidence\v4\lab-tests.txt
if ($LASTEXITCODE -ne 0) { throw 'Algorithm Lab verification failed' }
Write-Output 'BLACKOUT v0.4 automated verification passed. Physical input and audio require a real-device playtest.'
