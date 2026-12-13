# 浮光天气 · 本地构建环境
# 用法：. .\scripts\env.ps1
$ErrorActionPreference = 'Stop'

$realRoot = Split-Path -Parent $PSScriptRoot
# Gradle 的 Java worker 在含中文/空格的路径下会丢失 classpath；用 ASCII junction 绕过。
if ($realRoot -match '[^\x00-\x7F]') {
    $link = Join-Path $env:TEMP 'lumina-build'
    try {
        if (-not (Test-Path $link)) {
            New-Item -ItemType Junction -Path $link -Target $realRoot -ErrorAction Stop | Out-Null
        }
        $script:Root = $link
    } catch {
        $script:Root = $realRoot
        Write-Warning "无法创建 ASCII 构建 junction，继续使用原路径：$realRoot"
    }
} else {
    $script:Root = $realRoot
}
$env:LUMINA_ROOT = $script:Root
$ToolRoot = 'E:\CateringComm\tools'

if (-not (Test-Path "$ToolRoot\jdk17\bin\java.exe")) {
    throw "未找到 JDK 17：$ToolRoot\jdk17。请参考 docs/04-构建与发布.md 安装工具链。"
}
if (-not (Test-Path "$ToolRoot\android-sdk\platforms\android-35\android.jar")) {
    throw "未找到 Android SDK 35：$ToolRoot\android-sdk。"
}

$env:JAVA_HOME = "$ToolRoot\jdk17"
$env:ANDROID_HOME = "$ToolRoot\android-sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:GRADLE_USER_HOME = Join-Path $script:Root '.gradle-user'
$env:ANDROID_USER_HOME = Join-Path $script:Root '.android-user'
New-Item -ItemType Directory -Force -Path $env:ANDROID_USER_HOME | Out-Null
$env:GRADLE_BIN = "$ToolRoot\gradle-8.9\bin\gradle.bat"
$env:PATH = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:ANDROID_HOME\build-tools\35.0.0;$env:PATH"
$env:JAVA_TOOL_OPTIONS = ''
$env:GRADLE_OPTS = '-Xmx3072m -Dfile.encoding=UTF-8'
$env:ADB = "$env:ANDROID_HOME\platform-tools\adb.exe"
if (-not (Test-Path $env:ADB)) { $env:ADB = 'E:\ADB\platform-tools\adb.exe' }

Write-Host "JAVA_HOME        = $env:JAVA_HOME"
Write-Host "ANDROID_HOME     = $env:ANDROID_HOME"
Write-Host "GRADLE_USER_HOME = $env:GRADLE_USER_HOME"
Write-Host "GRADLE_BIN       = $env:GRADLE_BIN"
