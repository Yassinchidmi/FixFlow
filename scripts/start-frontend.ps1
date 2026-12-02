$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$front = Join-Path $root 'front-end'
$vite = Join-Path $front 'node_modules\vite\bin\vite.js'
if (-not (Test-Path $vite)) { throw 'Run .\scripts\build.ps1, then run npm.cmd install in .\front-end before starting the UI.' }
$runDir = Join-Path $root 'run'; $logDir = Join-Path $root 'logs'
New-Item -ItemType Directory -Force -Path $runDir,$logDir | Out-Null
if (Test-NetConnection 127.0.0.1 -Port 5173 -InformationLevel Quiet -WarningAction SilentlyContinue) { throw 'Port 5173 is already in use.' }
$proc = Start-Process -FilePath 'node' -ArgumentList @($vite,'--host','0.0.0.0') -WorkingDirectory $front -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $logDir 'frontend.log') -RedirectStandardError (Join-Path $logDir 'frontend-error.log')
Set-Content -LiteralPath (Join-Path $runDir 'frontend.pid') -Value $proc.Id -Encoding ascii
Write-Host "Started Vite on http://localhost:5173 (PID $($proc.Id))."
