package com.lumina.weather.ui.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumina.weather.BuildConfig
import com.lumina.weather.WeatherViewModel
import com.lumina.weather.core.model.GlassLevel
import com.lumina.weather.core.model.MotionLevel
import com.lumina.weather.core.model.PrecipUnit
import com.lumina.weather.core.model.TempUnit
import com.lumina.weather.core.model.ThemeMode
import com.lumina.weather.core.model.WindUnit
import com.lumina.weather.core.update.UpdateState
import com.lumina.weather.ui.theme.GlassPill
import com.lumina.weather.ui.theme.GlassSurface
import com.lumina.weather.ui.theme.SectionHeader

@Composable
fun SettingsScreen(
    viewModel: WeatherViewModel,
    onOpenSearch: () -> Unit,
    onOpenCities: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val themePack by viewModel.themePack.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showSources by remember { mutableStateOf(false) }
    val updateLabel = when (val s = updateState) {
        is UpdateState.Checking -> "检查中…"
        is UpdateState.UpToDate -> "已是最新版本"
        is UpdateState.Available -> "发现 ${s.manifest.versionName}"
        is UpdateState.Downloading -> "下载中 ${(s.progress * 100).toInt()}%"
        is UpdateState.Ready -> "待安装"
        is UpdateState.Failed -> "检查失败"
        else -> "检查更新"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 132.dp)
    ) {
        Text(
            "我的",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            "把天空调成你喜欢的样子",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.46f),
            modifier = Modifier.padding(top = 5.dp, bottom = 16.dp)
        )
        BrandCard(version = BuildConfig.VERSION_NAME)

        SettingsGroup(title = "外观") {
            SettingChoiceRow(
                title = "主题",
                subtitle = "跟随系统，或固定浅色 / 深色",
                options = listOf(
                    "跟随系统" to ThemeMode.SYSTEM,
                    "浅色" to ThemeMode.LIGHT,
                    "深色" to ThemeMode.DARK
                ),
                selected = settings.themeMode,
                onSelect = viewModel::setThemeMode
            )
            DividerLine()
            SettingChoiceRow(
                title = "玻璃强度",
                subtitle = "完整：更强的折射与模糊观感；关闭：纯色卡片",
                options = listOf(
                    "完整" to GlassLevel.FULL,
                    "均衡" to GlassLevel.BALANCED,
                    "关闭" to GlassLevel.OFF
                ),
                selected = settings.glassLevel,
                onSelect = viewModel::setGlassLevel
            )
            DividerLine()
            SettingChoiceRow(
                title = "动画",
                subtitle = "减弱后会停止背景呼吸与粒子",
                options = listOf(
                    "完整" to MotionLevel.FULL,
                    "减弱" to MotionLevel.REDUCED
                ),
                selected = settings.motionLevel,
                onSelect = viewModel::setMotionLevel
            )
        }

        SettingsGroup(title = "单位") {
            SettingChoiceRow(
                title = "温度",
                subtitle = "仅改变显示，数据仍按摄氏缓存",
                options = listOf("°C" to TempUnit.C, "°F" to TempUnit.F),
                selected = settings.tempUnit,
                onSelect = viewModel::setTempUnit
            )
            DividerLine()
            SettingChoiceRow(
                title = "风速",
                subtitle = "km/h、m/s、mph",
                options = listOf(
                    "km/h" to WindUnit.KMH,
                    "m/s" to WindUnit.MS,
                    "mph" to WindUnit.MPH
                ),
                selected = settings.windUnit,
                onSelect = viewModel::setWindUnit
            )
            DividerLine()
            SettingChoiceRow(
                title = "降水",
                subtitle = "毫米 / 英寸",
                options = listOf("mm" to PrecipUnit.MM, "in" to PrecipUnit.IN),
                selected = settings.precipUnit,
                onSelect = viewModel::setPrecipUnit
            )
        }

        SettingsGroup(title = "城市与数据") {
            SettingActionRow(
                title = "添加城市",
                subtitle = "搜索全球城市，自动使用当地时区",
                icon = Icons.Outlined.Search,
                onClick = onOpenSearch
            )
            DividerLine()
            SettingActionRow(
                title = "城市管理",
                subtitle = "查看已收藏城市与当前定位",
                icon = Icons.Outlined.LocationCity,
                onClick = onOpenCities
            )
            DividerLine()
            SettingActionRow(
                title = "数据来源与边界",
                subtitle = "Open-Meteo / CAMS / GeoNames",
                icon = Icons.Outlined.Info,
                onClick = { showSources = true }
            )
        }

        SettingsGroup(title = "更新") {
            SettingActionRow(
                title = "检查更新",
                subtitle = "当前版本 ${BuildConfig.VERSION_NAME} · 更新来自 GitHub Release",
                icon = Icons.Outlined.Info,
                trailing = updateLabel,
                onClick = { viewModel.checkForUpdates() }
            )
            DividerLine()
            SettingSwitchRow(
                title = "启动时自动检查",
                subtitle = "每 12 小时最多检查一次",
                checked = settings.autoCheckUpdate,
                onCheckedChange = viewModel::setAutoUpdate
            )
            DividerLine()
            SettingActionRow(
                title = "主题热更新",
                subtitle = themePack?.let { "当前：${it.name} v${it.version}" } ?: "从 GitHub 拉取配色与文案，无需重装",
                icon = Icons.Outlined.Language,
                trailing = "检查",
                onClick = {
                    viewModel.checkThemeNow()
                    Toast.makeText(context, "正在检查主题", Toast.LENGTH_SHORT).show()
                }
            )
            DividerLine()
            SettingSwitchRow(
                title = "启动时自动同步主题",
                subtitle = "主题仅包含颜色、玻璃参数与文案，不执行代码",
                checked = settings.autoCheckTheme,
                onCheckedChange = viewModel::setAutoTheme
            )
            if (themePack != null) {
                DividerLine()
                SettingActionRow(
                    title = "恢复内置主题",
                    subtitle = "清除远程主题包，立即回到默认视觉",
                    icon = Icons.Outlined.Info,
                    trailing = "恢复",
                    onClick = viewModel::resetTheme
                )
            }
        }

        SettingsGroup(title = "关于") {
            SettingActionRow(
                title = "GitHub 仓库",
                subtitle = if (BuildConfig.GITHUB_REPO.isBlank()) "尚未配置仓库" else BuildConfig.GITHUB_REPO,
                icon = Icons.Outlined.Language,
                trailing = "打开",
                onClick = {
                    if (BuildConfig.GITHUB_REPO.isNotBlank()) {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${BuildConfig.GITHUB_REPO}"))
                            )
                        }
                    } else {
                        Toast.makeText(context, "尚未配置 GitHub 仓库", Toast.LENGTH_SHORT).show()
                    }
                }
            )
            DividerLine()
            SettingActionRow(
                title = "开源许可",
                subtitle = "Manrope OFL · Compose / OkHttp Apache-2.0",
                icon = Icons.Outlined.Info,
                trailing = "查看",
                onClick = {
                    Toast.makeText(context, "Manrope OFL 1.1；其余组件见各自仓库", Toast.LENGTH_LONG).show()
                }
            )
            DividerLine()
            Text(
                "浮光天气不收集账号、不做行为统计。定位只在应用前台用于查询天气；缓存保存在本机。",
                fontSize = 9.sp,
                lineHeight = 14.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f),
                modifier = Modifier.padding(vertical = 11.dp)
            )
        }

        Text(
            "Lumina Weather · ${BuildConfig.VERSION_NAME} · Made for calm mornings",
            fontSize = 8.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.22f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }

    if (showSources) {
        SourcesDialog(onDismiss = { showSources = false })
    }
}

@Composable
private fun BrandCard(version: String) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.92f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f))
                        ),
                        RoundedCornerShape(18.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("光", fontSize = 22.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.onPrimary)
            }
            Column(modifier = Modifier.padding(start = 13.dp)) {
                Text(
                    "浮光天气",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "Lumina Weather · v$version",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.42f),
                    modifier = Modifier.padding(top = 2.dp)
                )
                Text(
                    "把天气，做成一块会呼吸的玻璃。",
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(top = 18.dp)) {
        SectionHeader(title)
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 9.dp),
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp)
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingActionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    trailing: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.66f),
            modifier = Modifier.size(17.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 11.dp)
        ) {
            Text(
                title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f)
            )
            Text(
                subtitle,
                fontSize = 8.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        if (trailing != null) {
            Text(
                trailing,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f)
            )
            Text(
                subtitle,
                fontSize = 8.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.42f),
                uncheckedTrackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f)
            )
        )
    }
}

@Composable
private fun <T> SettingChoiceRow(
    title: String,
    subtitle: String,
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 10.dp)) {
        Text(
            title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f)
        )
        Text(
            subtitle,
            fontSize = 8.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f),
            modifier = Modifier.padding(top = 2.dp)
        )
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { (label, value) ->
                GlassPill(
                    text = label,
                    selected = selected == value,
                    onClick = { onSelect(value) }
                )
            }
        }
    }
}

@Composable
private fun DividerLine() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.055f))
    )
}

@Composable
private fun SourcesDialog(onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            contentPadding = PaddingValues(20.dp)
        ) {
            Column {
                Text(
                    "数据来源与边界",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "天气：Open-Meteo Best Match，自动选择 ECMWF IFS、NOAA GFS、DWD ICON、CMA GRAPES、Météo-France、JMA 等模式中适合该坐标的结果。",
                    fontSize = 10.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f),
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(
                    "空气质量：CAMS 模式，经 Open-Meteo 提供；中国 AQI 由本项目按 HJ 633-2012 用污染物浓度估算，不是国控站实测。",
                    fontSize = 10.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f),
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    "边界：不展示官方气象预警；生活指数为本地规则推导；所有数据仅供日常参考，出行决策请以当地气象部门发布为准。",
                    fontSize = 10.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f),
                    modifier = Modifier.padding(top = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    GlassPill(text = "知道了", selected = true, onClick = onDismiss)
                }
            }
        }
    }
}
