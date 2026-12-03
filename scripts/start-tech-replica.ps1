param([Parameter(Mandatory=$true)][ValidateSet(8072,8073)][int]$Port)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$jar = Join-Path $root 'service-technician\target\service-technician-1.0.0.jar'
if (-not (Test-Path $jar)) { throw 'Build first with .\scripts\build.ps1.' }
if (Test-NetConnection 127.0.0.1 -Port $Port -InformationLevel Quiet -WarningAction SilentlyContinue) { throw "Port $Port is already in use." }
$runDir = Join-Path $root 'run'; $logDir = Join-Path $root 'logs'
New-Item -ItemType Directory -Force -Path $runDir,$logDir,(Join-Path $root 'data') | Out-Null
$env:NACOS_SERVER_ADDR = '127.0.0.1:8848'
$dataFile=Join-Path $runDir 'data-directory.txt'
if(Test-Path -LiteralPath $dataFile){$env:FIXFLOW_DATA_DIR=(Get-Content -LiteralPath $dataFile -Raw).Trim()}
$env:FIXFLOW_JWT_SECRET = 'local-fixflow-demo-signing-key-change-before-deployment-2026'
$env:FIXFLOW_GATEWAY_KEY = 'local-fixflow-gateway-key-change-before-deployment'
$env:FIXFLOW_INTERNAL_KEY = 'local-fixflow-internal-key-change-before-deployment'
$proc = Start-Process -FilePath 'java' -ArgumentList @("-Xms64m","-Xmx384m","-Dserver.port=$Port","-Dspring.cloud.nacos.discovery.ip=127.0.0.1",'-jar',"`"$jar`"") -WorkingDirectory $root -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $logDir "service-technician-$Port.log") -RedirectStandardError (Join-Path $logDir "service-technician-$Port-error.log")
Set-Content -LiteralPath (Join-Path $runDir "service-technician-$Port.pid") -Value $proc.Id -Encoding ascii
Write-Host "Started technician replica on port $Port (PID $($proc.Id)); it shares the H2 slot store under .\data."
