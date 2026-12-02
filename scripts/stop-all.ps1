$ErrorActionPreference = 'Continue'
$root = [System.IO.Path]::GetFullPath((Split-Path -Parent $PSScriptRoot)).TrimEnd('\')
$runDir = Join-Path $root 'run'
if (Test-Path $runDir) {
  foreach ($file in Get-ChildItem -LiteralPath $runDir -Filter '*.pid' -File) {
    $raw = Get-Content -LiteralPath $file.FullName -Raw
    $procId = 0
    if (-not [int]::TryParse($raw.Trim(), [ref]$procId)) { Write-Warning "Skipping invalid PID file $($file.Name)."; continue }
    $proc = Get-CimInstance Win32_Process -Filter "ProcessId=$procId" -ErrorAction SilentlyContinue
    if (-not $proc) { Remove-Item -LiteralPath $file.FullName -Force; continue }
    $cmd = [string]$proc.CommandLine
    $isFixFlow = $cmd.Contains($root) -and ($cmd.Contains('service-customer-1.0.0.jar') -or $cmd.Contains('service-technician-1.0.0.jar') -or $cmd.Contains('service-parts-1.0.0.jar') -or $cmd.Contains('service-ticket-1.0.0.jar') -or $cmd.Contains('service-gateway-1.0.0.jar') -or $cmd.Contains('front-end\node_modules\vite\bin\vite.js'))
    if ($isFixFlow) { Stop-Process -Id $procId -Force; Write-Host "Stopped FixFlow process $procId." }
    else { Write-Warning "PID $procId no longer identifies the recorded FixFlow command; left it running." }
    Remove-Item -LiteralPath $file.FullName -Force
  }
}
$shutdown = Join-Path $root 'tools\nacos-server-3.0.3\bin\shutdown.cmd'
if ((Test-Path $shutdown) -and (Test-NetConnection 127.0.0.1 -Port 8848 -InformationLevel Quiet -WarningAction SilentlyContinue)) {
  Start-Process -FilePath 'cmd.exe' -ArgumentList @('/c', "`"$shutdown`"") -WorkingDirectory (Split-Path -Parent $shutdown) -WindowStyle Hidden -Wait | Out-Null
  Write-Host 'Stopped local Nacos.'
}
