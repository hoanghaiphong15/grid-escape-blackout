$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$gameBuildRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot 'build'))
$gameClassesPath = [System.IO.Path]::GetFullPath((Join-Path $gameBuildRoot 'game'))
if ($gameClassesPath -ne (Join-Path $gameBuildRoot 'game')) { throw 'Unexpected game build target' }
if (Test-Path -LiteralPath $gameClassesPath) { Remove-Item -LiteralPath $gameClassesPath -Recurse -Force }
New-Item -ItemType Directory -Path $gameClassesPath -Force | Out-Null
$sources = Get-ChildItem -LiteralPath 'src' -Filter '*.java' | ForEach-Object { $_.FullName }
& javac -encoding UTF-8 --release 17 -d $gameClassesPath $sources
if ($LASTEXITCODE -ne 0) { throw 'Game compilation failed' }
$jarTool = Get-Command jar -ErrorAction SilentlyContinue
if ($jarTool) { $jarPath = $jarTool.Source } else {
    $javaSettings = (& java -XshowSettings:properties -version 2>&1 | Out-String)
    $javaHomeMatch = [regex]::Match($javaSettings, 'java.home\s*=\s*([^\r\n]+)')
    if (-not $javaHomeMatch.Success) { throw 'Cannot locate the JDK jar tool' }
    $jarPath = Join-Path $javaHomeMatch.Groups[1].Value.Trim() 'bin\jar.exe'
}
& $jarPath --create --file 'GridEscape.jar' --main-class GameLauncher -C $gameClassesPath . -C resources .
if ($LASTEXITCODE -ne 0) { throw 'Game packaging failed. Close the running game and try again.' }
Write-Output 'BLACKOUT v0.4 build complete: GridEscape.jar (Java 17+)'
