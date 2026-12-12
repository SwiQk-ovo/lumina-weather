param(
    [ValidateSet('debug', 'release')]
    [string]$Variant = 'debug',
    [switch]$Install,
    [switch]$NoCopy
)

$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'env.ps1')

$root = Split-Path -Parent $PSScriptRoot
$android = Join-Path $root 'android'

Push-Location $android
try {
    $task = if ($Variant -eq 'release') { 'assembleRelease' } else { 'assembleDebug' }
    Write-Host "==> gradle $task" -ForegroundColor Cyan
    & $env:GRADLE_BIN $task --console=plain --no-daemon
    if ($LASTEXITCODE -ne 0) { throw "Gradle 构建失败（exit $LASTEXITCODE）" }
} finally {
    Pop-Location
}

$apkDir = if ($Variant -eq 'release') {
    Join-Path $android 'app\build\outputs\apk\release'
} else {
    Join-Path $android 'app\build\outputs\apk\debug'
}
$apk = Get-ChildItem $apkDir -Filter '*.apk' -File -ErrorAction SilentlyContinue |
    Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $apk) { throw "没有找到生成的 APK：$apkDir" }

if (-not $NoCopy) {
    $destDir = Join-Path $root 'apk'
    New-Item -ItemType Directory -Force -Path $destDir | Out-Null
    $dest = Join-Path $destDir ("lumina-weather-$Variant.apk")
    Copy-Item $apk.FullName $dest -Force
    Write-Host "APK => $dest" -ForegroundColor Green
    $apk = Get-Item $dest
} else {
    Write-Host "APK => $($apk.FullName)" -ForegroundColor Green
}

if ($Install) {
    Write-Host "==> adb install -r" -ForegroundColor Cyan
    & $env:ADB install -r $apk.FullName
}
