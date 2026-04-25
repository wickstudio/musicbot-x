$ErrorActionPreference = "Stop"
$jar = Join-Path (Split-Path -Parent $PSScriptRoot) "musicbot-x.jar"
if (-not (Test-Path $jar)) {
    throw "musicbot-x.jar was not found. Build with: .\scripts\build.ps1"
}
java -jar $jar
