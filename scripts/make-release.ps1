param(
    [string]$Notes = "",
    [switch]$SkipBuild
)

$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'env.ps1')

$root = $env:LUMINA_ROOT
$android = Join-Path $root 'android'
$repo = 'SwiQk-ovo/lumina-weather'

if (-not $SkipBuild) {
    Push-Location $android
    try {
        Write-Host "==> assembleRelease" -ForegroundColor Cyan
        & $env:GRADLE_BIN :app:assembleRelease --console=plain --no-daemon
        if ($LASTEXITCODE -ne 0) { throw "Gradle 构建失败（exit $LASTEXITCODE）" }
    } finally {
        Pop-Location
    }
}

$apk = Join-Path $android 'app\build\outputs\apk\release\app-release.apk'
if (-not (Test-Path $apk)) { throw "没有找到 release APK：$apk" }

$aapt = Join-Path $env:ANDROID_HOME 'build-tools\35.0.0\aapt2.exe'
$badging = & $aapt dump badging $apk 2>&1 | Out-String
$versionCode = [regex]::Match($badging, "versionCode='(\d+)'").Groups[1].Value
$versionName = [regex]::Match($badging, "versionName='([^']+)'").Groups[1].Value
if (-not $versionCode -or -not $versionName) { throw "无法从 APK 读取版本号" }

$tag = "v$versionName"
$assetName = "lumina-weather-$versionName.apk"
$apkUrl = "https://github.com/$repo/releases/download/$tag/$assetName"
$size = (Get-Item $apk).Length
$sha = (Get-FileHash $apk -Algorithm SHA256).Hash.ToLowerInvariant()

$apkDir = Join-Path $root 'apk'
$releaseDir = Join-Path $root 'release'
New-Item -ItemType Directory -Force -Path $apkDir, $releaseDir | Out-Null
$displayName = "浮光天气-v$versionName.apk"
Copy-Item $apk (Join-Path $apkDir $displayName) -Force
Copy-Item $apk (Join-Path $releaseDir $assetName) -Force

if ([string]::IsNullOrWhiteSpace($Notes)) {
    $Notes = "浮光天气 $versionName：液态玻璃、动态天空、分钟级降水、10 天趋势与自动更新。"
}

$manifest = [ordered]@{
    versionCode    = [int]$versionCode
    versionName    = $versionName
    apkUrl         = $apkUrl
    sha256         = $sha
    size           = [long]$size
    updateLog      = $Notes
    forceUpdate    = $false
    minVersionCode = 0
    publishedAt    = (Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')
}
$json = $manifest | ConvertTo-Json -Depth 5
$utf8 = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllText((Join-Path $releaseDir 'version.json'), $json, $utf8)
[System.IO.File]::WriteAllText((Join-Path $root 'update\version.json'), $json, $utf8)

Write-Host ""
Write-Host "APK     : $(Join-Path $apkDir $displayName)" -ForegroundColor Green
Write-Host "Version : $versionName ($versionCode)"
Write-Host "SHA256  : $sha"
Write-Host "Size    : $([math]::Round($size / 1MB, 2)) MB"
Write-Host "Tag     : $tag"
Write-Host "Asset   : $assetName"
Write-Host "Manifest: release/version.json"
