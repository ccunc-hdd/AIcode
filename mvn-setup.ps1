# One-time Maven user settings installer (Windows)
# Copies maven-settings.xml (nexus read account) to ~/.m2/settings.xml with backup.
$ErrorActionPreference = 'Stop'
$src = Join-Path $PSScriptRoot 'maven-settings.xml'
$m2 = Join-Path $HOME '.m2'
$dst = Join-Path $m2 'settings.xml'

if (-not (Test-Path $src)) {
    Write-Error 'maven-settings.xml not found next to this script'
    exit 1
}
if (-not (Test-Path $m2)) {
    New-Item -ItemType Directory -Path $m2 -Force | Out-Null
}
if (Test-Path $dst) {
    $bak = $dst + '.bak-' + (Get-Date -Format 'yyyyMMddHHmmss')
    Copy-Item $dst $bak
    Write-Output ("backup existing settings -> " + $bak)
}
Copy-Item $src $dst -Force
Write-Output 'installed: ~/.m2/settings.xml (nexus read account maven-guest)'
Write-Output 'done. Maven builds can now resolve com.huidiandian artifacts from nexus.'
