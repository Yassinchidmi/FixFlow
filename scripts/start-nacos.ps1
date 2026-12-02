param([string]$Version = '3.0.3')
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$nacos = Join-Path $root "tools\nacos-server-$Version"
$startup = Join-Path $nacos 'bin\startup.cmd'
if (-not (Test-Path $startup)) { throw "Nacos is not installed. Run .\scripts\install-nacos.ps1 first." }
$configPath = Join-Path $nacos 'conf\application.properties'
$javaExe = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\java.exe' } else { $null }
if (-not $javaExe -or -not (Test-Path -LiteralPath $javaExe)) {
  $javaCommand = Get-Command java.exe -ErrorAction Stop
  $env:JAVA_HOME = Split-Path -Parent (Split-Path -Parent $javaCommand.Source)
  $javaExe = Join-Path $env:JAVA_HOME 'bin\java.exe'
}
if (-not (Test-Path -LiteralPath $javaExe)) { throw "Java was found, but JAVA_HOME could not be resolved: $($env:JAVA_HOME)" }

function Set-NacosConfigIfBlank([string]$Key, [string]$Value, [string]$Path) {
  $text = [System.IO.File]::ReadAllText($Path)
  $escapedKey = [regex]::Escape($Key)
  $blankLine = "(?m)^$escapedKey\s*=\s*$"
  if ([regex]::IsMatch($text, $blankLine)) {
    $text = ([regex]::new($blankLine)).Replace($text, "${Key}=${Value}", 1)
  } elseif (-not [regex]::IsMatch($text, "(?m)^$escapedKey\s*=")) {
    $text = $text.TrimEnd() + "`r`n$Key=$Value`r`n"
  }
  [System.IO.File]::WriteAllText($Path, $text, [System.Text.UTF8Encoding]::new($false))
}

# The Nacos Windows script prompts for these blank values. Generate local-only values
# before starting it hidden so startup cannot wait forever for interactive input.
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try {
  $secretBytes = New-Object byte[] 32
  $rng.GetBytes($secretBytes)
  $tokenSecret = [Convert]::ToBase64String($secretBytes)
  $identityKeyBytes = New-Object byte[] 24
  $rng.GetBytes($identityKeyBytes)
  $identityKey = [BitConverter]::ToString($identityKeyBytes).Replace('-', '').ToLowerInvariant()
  $identityValueBytes = New-Object byte[] 24
  $rng.GetBytes($identityValueBytes)
  $identityValue = [BitConverter]::ToString($identityValueBytes).Replace('-', '').ToLowerInvariant()
} finally {
  $rng.Dispose()
}
Set-NacosConfigIfBlank 'nacos.core.auth.plugin.nacos.token.secret.key' $tokenSecret $configPath
Set-NacosConfigIfBlank 'nacos.core.auth.server.identity.key' $identityKey $configPath
Set-NacosConfigIfBlank 'nacos.core.auth.server.identity.value' $identityValue $configPath

$url = 'http://127.0.0.1:8848/nacos/v3/admin/core/state/readiness'
try {
  $health = Invoke-RestMethod -Uri $url -TimeoutSec 2
  if ($health.code -eq 0 -and $health.data -eq 'ok') { Write-Host 'Nacos is already ready on port 8848.'; exit 0 }
} catch { }
Start-Process -FilePath $startup -ArgumentList @('-m', 'standalone') -WorkingDirectory $nacos -WindowStyle Hidden | Out-Null
Write-Host 'Starting Nacos standalone...'
for ($i = 0; $i -lt 60; $i++) {
  Start-Sleep -Seconds 2
  try {
    $health = Invoke-RestMethod -Uri $url -TimeoutSec 2
    if ($health.code -eq 0 -and $health.data -eq 'ok') {
      Write-Host 'Nacos is ready at http://127.0.0.1:8848; console: http://127.0.0.1:8080'
      exit 0
    }
  } catch { }
}
throw 'Nacos did not answer on port 8848 within two minutes. Check tools\nacos-server-3.0.3\logs.'
