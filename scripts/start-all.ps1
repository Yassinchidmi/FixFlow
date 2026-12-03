param([switch]$SkipNacos, [int]$HealthTimeoutSeconds = 180)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$runDir = Join-Path $root 'run'
$logDir = Join-Path $root 'logs'
New-Item -ItemType Directory -Force -Path $runDir, $logDir, (Join-Path $root 'data') | Out-Null

# Local demonstration credentials only. Replace these values before exposing the app beyond localhost.
$env:FIXFLOW_JWT_SECRET = 'local-fixflow-demo-signing-key-change-before-deployment-2026'
$env:FIXFLOW_GATEWAY_KEY = 'local-fixflow-gateway-key-change-before-deployment'
$env:FIXFLOW_INTERNAL_KEY = 'local-fixflow-internal-key-change-before-deployment'
$env:NACOS_SERVER_ADDR = '127.0.0.1:8848'
# The other business services are in memory; use a fresh shared technician store
# for each complete demo start, preserving all earlier stores and the original DB.
$sessionName = 'session-' + (Get-Date -Format 'yyyyMMdd-HHmmss')
$env:FIXFLOW_DATA_DIR = (Join-Path $root "data\$sessionName").Replace('\','/')
New-Item -ItemType Directory -Force -Path $env:FIXFLOW_DATA_DIR | Out-Null
Set-Content -LiteralPath (Join-Path $runDir 'data-directory.txt') -Value $env:FIXFLOW_DATA_DIR -Encoding ascii

if (-not $SkipNacos) { & (Join-Path $PSScriptRoot 'start-nacos.ps1') }

function Start-FixFlowService([string]$Name, [int]$Port, [string]$JarName) {
  $jar = Join-Path $root "$Name\target\$JarName-1.0.0.jar"
  if (-not (Test-Path $jar)) { throw "Missing $jar. Build the project first with .\scripts\build.ps1." }
  $busy = Test-NetConnection 127.0.0.1 -Port $Port -InformationLevel Quiet -WarningAction SilentlyContinue
  if ($busy) { throw "Port $Port is already in use. Stop the other process before starting FixFlow." }
  $stdout = Join-Path $logDir "$JarName-$Port.log"
  $stderr = Join-Path $logDir "$JarName-$Port-error.log"
  $process = Start-Process -FilePath 'java' -ArgumentList @("-Xms64m", "-Xmx384m", "-Dserver.port=$Port", "-Dspring.cloud.nacos.discovery.ip=127.0.0.1", '-jar', "`"$jar`"") -WorkingDirectory $root -WindowStyle Hidden -PassThru -RedirectStandardOutput $stdout -RedirectStandardError $stderr
  Set-Content -LiteralPath (Join-Path $runDir "$JarName-$Port.pid") -Value $process.Id -Encoding ascii
  Write-Host "Started $JarName on port $Port (PID $($process.Id))."
}

function Wait-FixFlowHealth([int]$Port) {
  $uri = "http://127.0.0.1:$Port/actuator/health"
  for ($i = 0; $i -lt $HealthTimeoutSeconds; $i += 3) {
    Start-Sleep -Seconds 3
    $pidFile = Get-ChildItem -LiteralPath $runDir -Filter "service-*-$Port.pid" | Select-Object -First 1
    if ($pidFile -and -not (Get-Process -Id ([int](Get-Content $pidFile.FullName)) -ErrorAction SilentlyContinue)) { throw "Service on port $Port exited. Check logs\service-*-$Port*.log." }
    try {
      $response = Invoke-RestMethod -Uri $uri -TimeoutSec 2
      if ($response.status -eq 'UP') { Write-Host "Healthy: $uri"; return }
    } catch { }
  }
  throw "Service on port $Port did not become healthy. Check logs\service-*-$Port*.log."
}

$services = @(
  @{ Name = 'service-customer'; Jar = 'service-customer'; Port = 8071 },
  @{ Name = 'service-technician'; Jar = 'service-technician'; Port = 8072 },
  @{ Name = 'service-technician'; Jar = 'service-technician'; Port = 8073 },
  @{ Name = 'service-parts'; Jar = 'service-parts'; Port = 8074 },
  @{ Name = 'service-ticket'; Jar = 'service-ticket'; Port = 8091 },
  @{ Name = 'service-gateway'; Jar = 'service-gateway'; Port = 7000 }
)
foreach ($service in $services) {
  Start-FixFlowService $service.Name $service.Port $service.Jar
  Wait-FixFlowHealth $service.Port
}
Write-Host ''
Write-Host 'FixFlow is ready. Open http://localhost:5173 after starting the frontend.'
Write-Host 'Nacos console: http://localhost:8080/'
