$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

Write-Host "Building MusicBot X..."
mvn -B package

$source = Join-Path $root "target\musicbot-x.jar"
$target = Join-Path $root "musicbot-x.jar"

if (-not (Test-Path $source)) {
    throw "Build finished, but target\musicbot-x.jar was not found."
}

Copy-Item $source $target -Force
Write-Host "Built $target"
