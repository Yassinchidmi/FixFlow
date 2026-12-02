param([string]$Version = '3.0.3')
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$tools = Join-Path $root 'tools'
$target = Join-Path $tools "nacos-server-$Version"
New-Item -ItemType Directory -Force -Path $tools | Out-Null
if (Test-Path (Join-Path $target 'bin\startup.cmd')) {
  Write-Host "Nacos $Version is already installed at $target"
  exit 0
}

$archive = Join-Path $tools "nacos-server-$Version.zip"
$extract = Join-Path $tools "nacos-extract-$Version"
Write-Host "Finding the official Nacos $Version release asset..."
$release = Invoke-RestMethod -Uri "https://api.github.com/repos/alibaba/nacos/releases/tags/$Version" -Headers @{ 'User-Agent' = 'FixFlow-local-installer' }
$asset = $release.assets | Where-Object { $_.name -eq "nacos-server-$Version.zip" } | Select-Object -First 1
if (-not $asset) { throw "The official Nacos release did not publish nacos-server-$Version.zip." }
$manualArchive = Join-Path $tools "nacos-server-$Version.full.zip"
if (Test-Path -LiteralPath $manualArchive) {
  $manualLength = (Get-Item -LiteralPath $manualArchive).Length
  if ($manualLength -eq $asset.size) {
    Copy-Item -LiteralPath $manualArchive -Destination $archive -Force
    Write-Host "Using the complete Chrome download at $manualArchive"
  } else {
    Write-Host "The Chrome download is incomplete ($manualLength of $($asset.size) bytes); keeping it and the resumable archive."
  }
}
$currentLength = if (Test-Path $archive) { (Get-Item -LiteralPath $archive).Length } else { 0 }
if ($currentLength -gt $asset.size) {
  Remove-Item -LiteralPath $archive -Force
  $currentLength = 0
}
if ($currentLength -lt $asset.size) {
  Write-Host "Resuming Nacos download at $currentLength of $($asset.size) bytes..."
  $curl = Get-Command curl.exe -ErrorAction Stop
  & $curl.Source --fail --location --retry 5 --retry-all-errors --continue-at - --output $archive $asset.browser_download_url
  if ($LASTEXITCODE -ne 0) { throw "Nacos download failed with curl exit code $LASTEXITCODE." }
}
if ((Get-Item -LiteralPath $archive).Length -ne $asset.size) { throw "Nacos archive size does not match the official asset size ($($asset.size) bytes)." }

if (Test-Path $extract) { throw "Temporary extraction folder already exists: $extract. Remove it after checking its contents, then rerun." }
$toolsFull = [System.IO.Path]::GetFullPath($tools).TrimEnd('\') + [System.IO.Path]::DirectorySeparatorChar
$extractFull = [System.IO.Path]::GetFullPath($extract)
$targetFull = [System.IO.Path]::GetFullPath($target)
if (-not $extractFull.StartsWith($toolsFull, [System.StringComparison]::OrdinalIgnoreCase) -or -not $targetFull.StartsWith($toolsFull, [System.StringComparison]::OrdinalIgnoreCase)) {
  throw 'Resolved Nacos install paths are outside the project tools directory.'
}
Expand-Archive -LiteralPath $archive -DestinationPath $extract
$source = Join-Path $extract 'nacos'
if (-not (Test-Path (Join-Path $source 'bin\startup.cmd'))) { throw "Expected Nacos startup.cmd was not found in $archive." }
Move-Item -LiteralPath $source -Destination $target
$sourceFull = [System.IO.Path]::GetFullPath($source)
if (-not $sourceFull.StartsWith($extractFull + [System.IO.Path]::DirectorySeparatorChar, [System.StringComparison]::OrdinalIgnoreCase)) { throw 'Resolved extraction source is outside the temporary extraction directory.' }
Remove-Item -LiteralPath $extractFull -Recurse -Force
Write-Host "Installed Nacos $Version at $target"
Write-Host 'Start it with: .\scripts\start-nacos.ps1'
