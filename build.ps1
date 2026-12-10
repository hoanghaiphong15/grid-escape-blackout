$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Path 'build' -Force | Out-Null
$sources = Get-ChildItem -LiteralPath 'src' -Filter '*.java' | ForEach-Object { $_.FullName }
& javac -encoding UTF-8 --release 17 -d build $sources
if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed' }
$jarTool = Get-Command jar -ErrorAction SilentlyContinue
if ($jarTool) { $jarPath = $jarTool.Source } else {
    $javaSettings = (& java -XshowSettings:properties -version 2>&1 | Out-String)
    $javaHomeMatch = [regex]::Match($javaSettings, 'java.home\s*=\s*([^\r\n]+)')
    if (-not $javaHomeMatch.Success) { throw 'Cannot locate JDK jar tool. Add the JDK bin folder to PATH.' }
    $jarPath = Join-Path $javaHomeMatch.Groups[1].Value.Trim() 'bin\jar.exe'
    if (-not (Test-Path -LiteralPath $jarPath)) { throw 'JDK 17+ is required to build (a JRE alone is insufficient).' }
}
& $jarPath --create --file 'PathfindingSandbox.jar' --main-class SandboxApp -C build .
if ($LASTEXITCODE -ne 0) { throw 'JAR packaging failed' }
Write-Output 'Build complete: PathfindingSandbox.jar'
