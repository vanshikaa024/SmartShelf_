$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$outDir = Join-Path $root "out"

if (-not (Test-Path $outDir)) {
    & (Join-Path $root "build.ps1")
}

$cp = "$outDir;" + (Join-Path $root "lib\mysql-connector-j-26.10.0.jar")
& java -cp $cp Main
