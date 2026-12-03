param([switch]$Rebuild,[switch]$Restart)
$ErrorActionPreference='Stop'
if ($Restart) { & "$PSScriptRoot\stop-all.ps1" -KeepNacos }
if ($Rebuild) { & "$PSScriptRoot\build.ps1" }
& "$PSScriptRoot\start-all.ps1"
& "$PSScriptRoot\start-frontend.ps1"
Write-Host 'Open http://localhost:5173. Demo data resets on a complete restart.'
