$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
& "$PSScriptRoot\build-game.ps1"
$jarTool = Get-Command jar -ErrorAction SilentlyContinue
if ($jarTool) { $jarPath = $jarTool.Source } else {
    $javaSettings = (& java -XshowSettings:properties -version 2>&1 | Out-String)
    $javaHomeMatch = [regex]::Match($javaSettings, 'java.home\s*=\s*([^\r\n]+)')
    if (-not $javaHomeMatch.Success) { throw 'Cannot locate JDK jar tool. Add the JDK bin folder to PATH.' }
    $jarPath = Join-Path $javaHomeMatch.Groups[1].Value.Trim() 'bin\jar.exe'
    if (-not (Test-Path -LiteralPath $jarPath)) { throw 'JDK 17+ is required to build (a JRE alone is insufficient).' }
}
& $jarPath --create --file 'PathfindingSandbox.jar' --main-class SandboxApp -C build/game . -C resources .
if ($LASTEXITCODE -ne 0) { throw 'JAR packaging failed' }
Write-Output 'Build complete: PathfindingSandbox.jar'
