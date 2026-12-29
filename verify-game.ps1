$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
& "$PSScriptRoot\build-game.ps1"
New-Item -ItemType Directory -Path 'evidence\v5' -Force | Out-Null
& java '-Djava.awt.headless=true' -cp GridEscape.jar GameV2Tests evidence\v5 2>&1 | Tee-Object -FilePath evidence\v5\game-tests.txt
if ($LASTEXITCODE -ne 0) { throw 'Sector 07 regression failed' }
& java '-Djava.awt.headless=true' -Xmx512m -cp GridEscape.jar CampaignTests evidence\v5 2>&1 | Tee-Object -FilePath evidence\v5\campaign-tests.txt
if ($LASTEXITCODE -ne 0) { throw 'Campaign verification failed' }
& java -cp GridEscape.jar ProjectTests 2>&1 | Tee-Object -FilePath evidence\v5\core-regression.txt
if ($LASTEXITCODE -ne 0) { throw 'Pathfinding core regression failed' }
& java '-Djava.awt.headless=true' -cp GridEscape.jar SandboxApp --gui-test 2>&1 | Tee-Object -FilePath evidence\v5\lab-tests.txt
if ($LASTEXITCODE -ne 0) { throw 'Algorithm Lab verification failed' }
& java '-Djava.awt.headless=true' -cp GridEscape.jar DemoTests evidence/v5
if ($LASTEXITCODE -ne 0) { throw 'Demo tests failed' }
Write-Output 'BLACKOUT v0.5 automated verification passed. Physical input and audio require a real-device playtest.'
