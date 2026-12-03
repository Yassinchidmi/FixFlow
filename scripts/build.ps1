param([switch]$BackendOnly)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Push-Location $root
try {
  & mvn.cmd clean verify
  if ($LASTEXITCODE -ne 0) { throw "Backend build or tests failed." }
  if (-not $BackendOnly) {
    Set-Location (Join-Path $root 'front-end')
    & npm.cmd ci
    if ($LASTEXITCODE -ne 0) { throw "Frontend dependency install failed." }
    & npm.cmd run build
    if ($LASTEXITCODE -ne 0) { throw "Frontend build failed." }
  }
} finally { Pop-Location }
