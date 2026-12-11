param([string]$Python = 'python')
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
& "$PSScriptRoot\verify-game.ps1"
& java '-Djava.awt.headless=true' -Xmx1g -cp GridEscape.jar Benchmark evidence/coursework 2>&1 | Tee-Object -FilePath 'evidence\coursework-run.txt'
if ($LASTEXITCODE -ne 0) { throw 'Benchmark failed' }
& $Python tools/verify_benchmark.py evidence/coursework
if ($LASTEXITCODE -ne 0) { throw 'Benchmark coverage verification failed' }
& $Python tools/test_benchmark_validation.py evidence/coursework
if ($LASTEXITCODE -ne 0) { throw 'Benchmark corruption regression failed' }
& $Python tools/test_packaging.py
if ($LASTEXITCODE -ne 0) { throw 'Packaging regression failed' }
