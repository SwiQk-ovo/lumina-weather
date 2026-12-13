# 浮光天气 · Lumina Weather

> 把天气，做成一块会呼吸的玻璃。

一个无广告、无登录、无统计 SDK 的 Android 天气应用。Kotlin + Jetpack Compose 实现，天气数据来自 Open-Meteo 多模式融合与 CAMS 空气质量，界面围绕**液态玻璃、动态天空、深浅双主题**设计。

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.10-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/data-Open--Meteo%20%2F%20CAMS-7FE7D4)](#数据来源)

---

## 1. 这是什么

浮光天气是一个**信息详细、视觉克制**的天气 App：

- **天气**：实时温度/体感、24 小时逐小时、10 天预报、2 小时分钟级降水、空气质量、日出日落、月相、生活指数、湿度/风/紫外线/气压/能见度/露点
- **城市**：全球城市搜索、当前定位、收藏城市、缓存温度
- **趋势**：24 小时 / 10 天，温度、降水、风速、湿度图表，支持拖拽读数
- **我的**：深浅色、玻璃强度、动画强度、单位、更新、主题热更新、数据来源说明
- **视觉**：Canvas 实时天空（云/雨/雪/星/雷暴/雾）、玻璃卡片、悬浮玻璃导航、天气主题色、进入/按压/图表动画
- **数据**：Open-Meteo Best Match（ECMWF IFS、NOAA GFS、DWD ICON、CMA GRAPES 等）、CAMS 空气质量、GeoNames 地理编码
- **更新**：GitHub Release 应用内更新；`theme.json` 主题/文案热更新，无需重装

![浮光天气 · 视觉方案预览](design/preview.png)

设计预览（深色 + 浅色）：[`design/preview.html`](design/preview.html) · 渲染图 [`design/preview.png`](design/preview.png)  
产品与设计规格：[`docs/01-产品与设计规格.md`](docs/01-产品与设计规格.md)  
数据来源与边界：[`docs/03-数据与来源.md`](docs/03-数据与来源.md)

---

## 2. 安装

直接安装工作区内的签名包：

```text
apk/浮光天气-v1.0.0.apk
```

或从 GitHub Release 下载：

https://github.com/SwiQk-ovo/lumina-weather/releases/tag/v1.0.0

或使用 ADB：

```powershell
adb install -r "apk\浮光天气-v1.0.0.apk"
```

要求 Android 8.0（API 26）及以上。Android 13+ 可启用完整玻璃折射；低版本自动降级为半透明渐变玻璃。

---

## 3. 构建

### 3.1 环境

- JDK 17
- Android SDK Platform 35、Build-Tools 35.0.0
- Gradle 8.9（仓库含 wrapper）

### 3.2 命令

```powershell
. .\scripts\env.ps1
cd .\android
..\gradlew.bat :app:assembleDebug
```

或使用封装脚本：

```powershell
.\scripts\build.ps1 -Variant debug -Install
```

Release（使用 `android/keystore.properties` 中的固定签名）：

```powershell
.\scripts\make-release.ps1 -Notes "本次更新说明"
```

> 工作区路径含中文时，`scripts/env.ps1` 会自动在 `%TEMP%\lumina-build` 创建 ASCII junction 供 Gradle 使用，源码与产物仍留在工作区。

更多构建/发布细节见 [`docs/04-构建与发布.md`](docs/04-构建与发布.md)。

---

## 4. 自动更新与热更新

> GitHub Actions 工作流模板在 [`ci/android-workflow.yml`](ci/android-workflow.yml)。当前 token 只有 `repo` 权限，无法推送 `.github/workflows/`（GitHub 要求 `workflow` scope）；配置带 `workflow` 权限的 token 后，把模板复制回 `.github/workflows/android.yml` 即可启用。本地 `publish-github.ps1` 不依赖 Actions，已可直接发布 Release。

### 4.1 APK 更新

1. GitHub Actions 在 `v*` tag 上构建签名 APK；
2. 同时生成并上传 `version.json`；
3. App 请求 `https://github.com/SwiQk-ovo/lumina-weather/releases/latest/download/version.json`；
4. 下载 APK → 校验 SHA-256 → 调起系统安装器。

普通应用无法完全静默安装，系统会要求确认一次；覆盖安装保留数据，前提是使用同一签名。

### 4.2 主题热更新

`update/theme.json` 只包含颜色、玻璃参数、文案与功能开关，不包含可执行代码。App 启动时拉取、校验、写入 DataStore，立即重组生效；失败自动回滚内置主题。

详细协议与安全边界见 [`docs/05-更新与热更新.md`](docs/05-更新与热更新.md)。

---

## 5. 数据来源

| 内容 | 来源 |
|---|---|
| 天气预报 | [Open-Meteo](https://open-meteo.com/) Best Match，融合 ECMWF IFS、NOAA GFS、DWD ICON、CMA GRAPES、Météo-France、JMA 等 |
| 空气质量 | CAMS（Copernicus Atmosphere Monitoring Service），经 Open-Meteo Air Quality API |
| 地理编码 | GeoNames / Open-Meteo Geocoding |
| 中国 AQI | 本项目按 HJ 633-2012 用污染物浓度估算 |
| 天文 | 日出日落来自 Open-Meteo；月相本地计算 |

**边界**：不展示官方气象预警；空气质量为模式估算，不是国控站实测；生活指数为本地规则推导。所有数据仅供日常参考，出行决策请以当地气象部门发布为准。

---

## 6. 目录

```text
android/                 Android 工程（Kotlin + Compose）
apk/                     可安装 APK
design/                  视觉方案 HTML 预览
docs/                    产品、技术、数据、构建、更新、验收文档
release/                 发布用 APK + version.json
scripts/                 环境、构建、发布脚本
update/                  远程 version.json / theme.json
keystore/                发布签名（不入库，需离线备份）
vendor/                  Manrope 字体与 OFL 许可
.github/workflows/       GitHub Actions 构建/发布
screenshots/             截图（真机回归后补）
```

---

## 7. 隐私

- 不收集账号、不做行为统计、不接入广告 SDK；
- 定位仅在前台用于查询天气，可拒绝并手动选择城市；
- 天气缓存保存在本机 `filesDir/weather-cache`；
- 更新只访问 GitHub；主题只访问 GitHub raw/jsDelivr。

---

## 8. 许可与致谢

- 代码：个人项目，未声明开源许可证前保留所有权利。
- 字体：[Manrope](https://github.com/google/fonts/tree/main/ofl/manrope)，SIL Open Font License 1.1，见 [`vendor/Manrope-OFL.txt`](vendor/Manrope-OFL.txt)。
- 组件：Jetpack Compose、OkHttp、kotlinx.serialization、DataStore，均为 Apache-2.0。
- 设计参考：Apple Liquid Glass 的折射/边缘高光/动态形变语言；Open-Meteo 文档；和风天气数据归因页。
