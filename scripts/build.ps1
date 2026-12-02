$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Push-Location $root
try { & mvn -DskipTests clean package; if ($LASTEXITCODE -ne 0) { throw "Maven exited with code $LASTEXITCODE." } }
finally { Pop-Location }
