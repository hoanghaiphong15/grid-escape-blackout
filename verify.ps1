$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
& "$PSScriptRoot\build.ps1"
New-Item -ItemType Directory -Path 'evidence' -Force | Out-Null
& java -cp build ProjectTests 2>&1 | Tee-Object -FilePath 'evidence\tests.txt'
if ($LASTEXITCODE -ne 0) { throw 'Correctness tests failed' }
& java '-Djava.awt.headless=true' -jar PathfindingSandbox.jar --gui-test 2>&1 | Tee-Object -FilePath 'evidence\gui-tests.txt'
if ($LASTEXITCODE -ne 0) { throw 'Swing integration tests failed' }
& java -Xmx1g -cp build Benchmark evidence 2>&1 | Tee-Object -FilePath 'evidence\benchmark-run.txt'
if ($LASTEXITCODE -ne 0) { throw 'Benchmark failed' }
