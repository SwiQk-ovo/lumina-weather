param(
    [string]$Notes = "",
    [switch]$SkipBuild,
    [switch]$SkipPush
)

$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'env.ps1')

$root = $env:LUMINA_ROOT
$realRoot = Split-Path -Parent $PSScriptRoot
$repo = 'SwiQk-ovo/lumina-weather'
$tokenFile = Join-Path $realRoot '.secrets\github-token.txt'
if (-not (Test-Path $tokenFile)) { throw "缺少 .secrets/github-token.txt" }
$token = (Get-Content $tokenFile -Raw).Trim()
if ([string]::IsNullOrWhiteSpace($token)) { throw "GitHub token 为空" }

& (Join-Path $PSScriptRoot 'make-release.ps1') -Notes $Notes -SkipBuild:$SkipBuild

$manifest = Get-Content (Join-Path $root 'release\version.json') -Raw | ConvertFrom-Json
$tag = "v$($manifest.versionName)"

Set-Location $realRoot
if (-not $SkipPush) {
    git add -A
    $dirty = git status --porcelain
    if ($dirty) {
        git -c user.name='Lumina Builder' -c user.email='lumina@local' commit -m "release: $tag" | Out-Null
    }
    $remoteWithToken = "https://SwiQk-ovo:$token@github.com/$repo.git"
    Write-Host "==> push main" -ForegroundColor Cyan
    git push $remoteWithToken HEAD:main
    if ($LASTEXITCODE -ne 0) { throw "push main 失败" }
    $existingTag = git tag --list $tag
    if (-not $existingTag) { git tag -a $tag -m "Lumina Weather $tag" }
    Write-Host "==> push tag $tag" -ForegroundColor Cyan
    git push $remoteWithToken $tag
    if ($LASTEXITCODE -ne 0) { throw "push tag 失败" }
    git remote set-url origin "https://github.com/$repo.git" 2>$null
}

Write-Host "==> upload release assets" -ForegroundColor Cyan
$env:LUMINA_REPO = $repo
$env:LUMINA_TOKEN_FILE = $tokenFile
node (Join-Path $PSScriptRoot 'publish-github.mjs')
if ($LASTEXITCODE -ne 0) { throw "GitHub Release 上传失败" }

Write-Host ""
Write-Host "Release: https://github.com/$repo/releases/tag/$tag" -ForegroundColor Green
Write-Host "Update : https://github.com/$repo/releases/latest/download/version.json"
