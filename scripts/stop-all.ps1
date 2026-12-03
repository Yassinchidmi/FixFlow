param([switch]$KeepNacos)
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
if (-not $KeepNacos) {
  $nacosRoot = Join-Path $root 'tools\nacos-server-3.0.3'
  Get-CimInstance Win32_Process -Filter "Name='java.exe'" | Where-Object { $_.CommandLine -and $_.CommandLine.Contains($nacosRoot) -and $_.CommandLine.Contains('nacos-server.jar') } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force; Write-Host "Stopped project Nacos process $($_.ProcessId)." }
}
