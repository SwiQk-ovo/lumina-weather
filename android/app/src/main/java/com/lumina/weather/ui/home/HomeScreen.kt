package com.lumina.weather.ui.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.LocalCarWash
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumina.weather.WeatherUiState
import com.lumina.weather.WeatherViewModel
import com.lumina.weather.core.model.AirQuality
import com.lumina.weather.core.model.DailyPoint
import com.lumina.weather.core.model.HourlyPoint
import com.lumina.weather.core.model.MinutelyPoint
import com.lumina.weather.core.model.TempUnit
import com.lumina.weather.core.model.WeatherBundle
import com.lumina.weather.core.model.weatherInfo
import com.lumina.weather.core.util.airQualitySummary
import com.lumina.weather.core.util.aqiAdvice
import com.lumina.weather.core.util.formatDayLabel
import com.lumina.weather.core.util.formatDaylight
import com.lumina.weather.core.util.formatHourLabel
import com.lumina.weather.core.util.formatPercent
import com.lumina.weather.core.util.formatPrecip
import com.lumina.weather.core.util.formatPressure
import com.lumina.weather.core.util.formatTemp
import com.lumina.weather.core.util.formatTempValue
import com.lumina.weather.core.util.formatTime
import com.lumina.weather.core.util.formatUpdateTime
import com.lumina.weather.core.util.formatVisibility
import com.lumina.weather.core.util.formatWind
import com.lumina.weather.core.util.greeting
import com.lumina.weather.core.util.humidityLabel
import com.lumina.weather.core.util.lifeIndices
import com.lumina.weather.core.util.minutelyIntensity
import com.lumina.weather.core.util.minutelyNarrative
import com.lumina.weather.core.util.moonPhase
import com.lumina.weather.core.util.uvLabel
import com.lumina.weather.core.util.weatherSummary
import com.lumina.weather.core.util.windDirectionLabel
import com.lumina.weather.core.util.windScale
import com.lumina.weather.ui.components.WeatherGlyph
import com.lumina.weather.ui.theme.GlassIconButton
import com.lumina.weather.ui.theme.GlassPill
import com.lumina.weather.ui.theme.GlassSurface
import com.lumina.weather.ui.theme.SectionHeader
import com.lumina.weather.ui.theme.LocalGlassStyle
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
    viewModel: WeatherViewModel,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val locating by viewModel.locating.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) viewModel.useCurrentLocation() else viewModel.markLocationAsked()
    }
    val hasLocationPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    fun requestLocation() {
        if (hasLocationPermission) {
            viewModel.useCurrentLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        if (!settings.locationAsked && !hasLocationPermission) {
            viewModel.markLocationAsked()
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val content = state as? WeatherUiState.Content
    val bundle = content?.bundle

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item(key = "topbar") {
            HomeTopBar(
                placeName = bundle?.place?.name ?: selected.name,
                isCurrent = selected.isCurrent,
                isCached = content?.fromCache == true,
                refreshing = refreshing,
                locating = locating,
                onSearch = onOpenSearch,
                onRefresh = viewModel::refresh,
                onLocate = ::requestLocation
            )
        }
        if (bundle == null) {
            item(key = "loading") {
                when (val s = state) {
                    is WeatherUiState.Error -> ErrorCard(s.message, viewModel::refresh)
                    else -> LoadingCard()
                }
            }
        } else {
        item(key = "hero") {
            Reveal(0) {
                HeroSection(bundle, settings.tempUnit, content?.error)
            }
        }
        if (bundle.minutely.isNotEmpty()) {
            item(key = "minutely") {
                Reveal(40) {
                    MinutelyCard(bundle.minutely, bundle.current.time, settings.precipUnit)
                }
            }
        }
        item(key = "hourly") {
            Reveal(80) { HourlySection(bundle, settings.tempUnit) }
        }
        item(key = "daily") {
            Reveal(120) { DailySection(bundle, settings.tempUnit) }
        }
        bundle.air?.let { air ->
            item(key = "air") {
                Reveal(160) { AirQualityCard(air, settings.tempUnit) }
            }
        }
        item(key = "sun") {
            Reveal(200) { SunMoonCard(bundle) }
        }
        item(key = "life") {
            Reveal(240) { LifeIndexSection(bundle, settings.tempUnit) }
        }
        item(key = "details") {
            Reveal(280) { DetailSection(bundle, settings) }
        }
        item(key = "footer") {
            Reveal(320) {
                FooterSection(bundle, onOpenSettings)
            }
        }
        }
    }
}

@Composable
private fun HomeTopBar(
    placeName: String,
    isCurrent: Boolean,
    isCached: Boolean,
    refreshing: Boolean,
    locating: Boolean,
    onSearch: () -> Unit,
    onRefresh: () -> Unit,
    onLocate: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (refreshing) 360f else 0f,
        animationSpec = tween(900, easing = LinearEasing),
        label = "refreshRotation"
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = placeName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier.padding(top = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCurrent) {
                        StatusDot("当前位置")
                    } else {
                        StatusDot("手动城市")
                    }
                    if (isCached) StatusDot("缓存")
                    if (refreshing) StatusDot("更新中")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                GlassIconButton(
                    icon = Icons.Outlined.MyLocation,
                    contentDescription = "定位",
                    onClick = onLocate,
                    size = 39.dp
                )
                GlassIconButton(
                    icon = Icons.Outlined.Search,
                    contentDescription = "搜索城市",
                    onClick = onSearch,
                    size = 39.dp
                )
                GlassIconButton(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = "刷新",
                    onClick = onRefresh,
                    size = 39.dp,
                    modifier = Modifier.rotate(rotation)
                )
            }
        }
        if (locating) {
            Text(
                "正在定位…",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun StatusDot(text: String) {
    Box(
        modifier = Modifier
            .background(
                MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f),
                CircleShape
            )
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontSize = 9.sp,
            letterSpacing = 0.4.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f)
        )
    }
}

@Composable
private fun HeroSection(bundle: WeatherBundle, unit: TempUnit, error: String?) {
    val current = bundle.current
    val info = weatherInfo(current.weatherCode, current.isDay)
    val now = current.time ?: LocalDateTime.now()
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = greeting(now.hour),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
            modifier = Modifier.padding(top = 18.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    AnimatedTemperature(current.temperature, unit)
                    Spacer(Modifier.width(8.dp))
                    WeatherGlyph(
                        code = current.weatherCode,
                        isDay = current.isDay,
                        modifier = Modifier
                            .padding(top = 20.dp)
                            .size(92.dp),
                        animated = true,
                        tint = Color.White.copy(alpha = 0.92f)
                    )
                }
                Text(
                    text = info.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.94f),
                    modifier = Modifier.offset(y = (-8).dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.offset(y = (-3).dp)
                ) {
                    Text(
                        text = "体感 ${formatTemp(current.apparent, unit)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.60f)
                    )
                    bundle.today?.let { today ->
                        Text(
                            text = "最高 ${formatTemp(today.max, unit)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.60f)
                        )
                        Text(
                            text = "最低 ${formatTemp(today.min, unit)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.60f)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    GlassPill(
                        text = "${windDirectionLabel(current.windDirection)} ${windScale(current.windSpeed)}",
                        leading = {
                            Icon(
                                Icons.Outlined.Air,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                        }
                    )
                    if ((current.humidity ?: 0) > 0) {
                        GlassPill(text = "湿度 ${current.humidity}%")
                    }
                }
            }
        }
        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFFC37A),
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

@Composable
private fun AnimatedTemperature(celsius: Double, unit: TempUnit) {
    val value = formatTempValue(celsius, unit)
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            (fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 6 })
                .togetherWith(fadeOut(tween(220)) + slideOutVertically(tween(220)) { -it / 6 })
        },
        label = "temperature"
    ) { target ->
        val negative = target.startsWith("-")
        val digits = target.removePrefix("-")
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (negative) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 18.dp)
                        .width(26.dp)
                        .height(6.dp)
                        .background(
                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
                            CircleShape
                        )
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = digits,
                fontSize = 104.sp,
                lineHeight = 100.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-4).sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "°",
                fontSize = 42.sp,
                lineHeight = 48.sp,
                fontWeight = FontWeight.Light,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun MinutelyCard(points: List<MinutelyPoint>, now: LocalDateTime?, unit: com.lumina.weather.core.model.PrecipUnit) {
    val narrative = minutelyNarrative(points, now)
    val intensity = minutelyIntensity(points)
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(15.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "分钟级降水",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "未来 2 小时 · $intensity",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        narrative,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Text(
                        "峰值 ${formatPrecip(points.maxOfOrNull { it.precipitation }, unit)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.48f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                PrecipitationSparkline(
                    points = points,
                    modifier = Modifier
                        .width(132.dp)
                        .height(38.dp)
                )
            }
        }
    }
}

@Composable
private fun PrecipitationSparkline(points: List<MinutelyPoint>, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(points) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900))
    }
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        if (points.size < 2) return@Canvas
        val max = (points.maxOfOrNull { it.precipitation } ?: 0.1).coerceAtLeast(0.1)
        val step = size.width / (points.size - 1)
        val path = Path()
        val area = Path()
        points.forEachIndexed { index, point ->
            val x = index * step
            val y = size.height - (point.precipitation / max).toFloat() * size.height * 0.75f - 2f
            if (index == 0) {
                path.moveTo(x, y)
                area.moveTo(x, size.height)
                area.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                area.lineTo(x, y)
            }
        }
        area.lineTo(size.width, size.height)
        area.close()
        drawPath(
            area,
            brush = Brush.verticalGradient(
                listOf(accent.copy(alpha = 0.30f), Color.Transparent)
            )
        )
        drawPath(
            path,
            color = accent.copy(alpha = 0.82f),
            style = Stroke(width = 2f, cap = StrokeCap.Round)
        )
        drawLine(
            color = accent.copy(alpha = 0.16f),
            start = Offset(0f, size.height - 1f),
            end = Offset(size.width * progress.value, size.height - 1f),
            strokeWidth = 1.5f
        )
    }
}

@Composable
private fun HourlySection(bundle: WeatherBundle, unit: TempUnit) {
    val now = bundle.current.time ?: LocalDateTime.now()
    val points = bundle.hourly
        .filter { !it.time.isBefore(now.minusMinutes(25)) }
        .take(24)
        .ifEmpty { bundle.hourly.take(24) }
    Column(modifier = Modifier.padding(top = 20.dp)) {
        SectionHeader("24 小时", trailing = { Text("逐小时预报", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.42f)) })
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 4.dp)
        ) {
            items(points, key = { it.time.toString() }) { point ->
                HourCell(
                    point = point,
                    unit = unit,
                    isNow = point.time.hour == now.hour && point.time.toLocalDate() == now.toLocalDate()
                )
            }
        }
    }
}

@Composable
private fun HourCell(point: HourlyPoint, unit: TempUnit, isNow: Boolean) {
    val glass = LocalGlassStyle.current
    GlassSurface(
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(vertical = 9.dp, horizontal = 3.dp),
        tint = if (isNow) {
            MaterialTheme.colorScheme.primary.copy(alpha = if (glass.isDark) 0.16f else 0.20f)
        } else null
    ) {
        Column(
            modifier = Modifier.width(48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = formatHourLabel(point.time, null).let { if (isNow) "现在" else it },
                fontSize = 9.sp,
                letterSpacing = 0.2.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = if (isNow) 0.86f else 0.48f)
            )
            WeatherGlyph(
                code = point.weatherCode,
                isDay = point.time.hour in 6..18,
                modifier = Modifier
                    .padding(vertical = 5.dp)
                    .size(25.dp),
                animated = false,
                tint = Color.White.copy(alpha = 0.90f)
            )
            Text(
                text = formatTemp(point.temperature, unit),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),

            )
            Text(
                text = formatPercent(point.precipProbability?.toDouble()),
                fontSize = 8.sp,
                color = Color(0xFF8FC7FF).copy(alpha = 0.78f),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun DailySection(bundle: WeatherBundle, unit: TempUnit) {
    val days = bundle.daily.take(10)
    if (days.isEmpty()) return
    val allMin = days.mapNotNull { it.min }.minOrNull() ?: 0.0
    val allMax = days.mapNotNull { it.max }.maxOrNull() ?: 1.0
    val span = (allMax - allMin).coerceAtLeast(1.0)
    Column(modifier = Modifier.padding(top = 18.dp)) {
        SectionHeader("未来 10 天", trailing = { Text("温度区间", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.42f)) })
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(vertical = 5.dp)
        ) {
            Column {
                days.forEachIndexed { index, day ->
                    DailyRow(
                        day = day,
                        today = days.first().date,
                        unit = unit,
                        allMin = allMin,
                        span = span,
                        showDivider = index != days.lastIndex
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyRow(
    day: DailyPoint,
    today: java.time.LocalDate,
    unit: TempUnit,
    allMin: Double,
    span: Double,
    showDivider: Boolean
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.width(48.dp)) {
                Text(
                    text = formatDayLabel(day.date, today),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f)
                )
                Text(
                    text = formatPercent(day.precipProbabilityMax?.toDouble()),
                    fontSize = 8.sp,
                    color = Color(0xFF8FC7FF).copy(alpha = 0.62f),
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
            WeatherGlyph(
                code = day.weatherCode,
                isDay = true,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(25.dp),
                animated = false,
                tint = Color.White.copy(alpha = 0.90f)
            )
            Text(
                text = formatTemp(day.min, unit),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.42f),
                modifier = Modifier.width(34.dp),
                textAlign = TextAlign.End,

            )
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            ) {
                val width = maxWidth
                val start = (((day.min ?: allMin) - allMin) / span).toFloat().coerceIn(0f, 1f)
                val end = (((day.max ?: (allMin + span)) - allMin) / span).toFloat().coerceIn(start, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(
                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.09f),
                            CircleShape
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .offset(x = width * start)
                            .fillMaxWidth((end - start).coerceAtLeast(0.03f))
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF8FC7FF), Color(0xFFFFD18A))
                                ),
                                CircleShape
                            )
                    )
                }
            }
            Text(
                text = formatTemp(day.max, unit),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.90f),
                modifier = Modifier.width(34.dp),

            )
        }
        if (showDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.055f))
            )
        }
    }
}

@Composable
private fun AirQualityCard(air: AirQuality, unit: TempUnit) {
    val color = aqiColor(air.category)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(air.aqi) {
        progress.animateTo(((air.aqi ?: 0) / 300f).coerceIn(0f, 1f), tween(900))
    }
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        shape = RoundedCornerShape(26.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "空气质量",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f)
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.padding(top = 5.dp)
                    ) {
                        Text(
                            text = air.aqi?.toString() ?: "—",
                            fontSize = 42.sp,
                            lineHeight = 42.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-2).sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = " AQI",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f),
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                        Box(
                            modifier = Modifier
                                .padding(start = 8.dp, bottom = 6.dp)
                                .background(color.copy(alpha = 0.18f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                air.category,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = color
                            )
                        }
                    }
                }
                Box(modifier = Modifier.size(82.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 8.dp.toPx()
                        drawArc(
                            color = Color.White.copy(alpha = 0.10f),
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(color.copy(alpha = 0.45f), color)),
                            startAngle = 135f,
                            sweepAngle = 270f * progress.value,
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            air.category,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = color
                        )
                        Text(
                            air.primary ?: "首要污染物 —",
                            fontSize = 7.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.40f)
                        )
                    }
                }
            }
            Text(
                text = air.advice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f),
                modifier = Modifier.padding(top = 7.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .height(27.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                val max = air.hourly.take(24).mapNotNull { it.aqi }.maxOrNull()?.coerceAtLeast(1) ?: 1
                air.hourly.take(24).forEach { point ->
                    val h = ((point.aqi ?: 0).toFloat() / max).coerceIn(0.08f, 1f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(h)
                            .background(
                                color.copy(alpha = 0.22f + h * 0.55f),
                                RoundedCornerShape(2.dp)
                            )
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("现在", fontSize = 7.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f))
                Text("24 小时趋势", fontSize = 7.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f))
            }
        }
    }
}

private fun aqiColor(category: String): Color = when (category) {
    "优" -> Color(0xFF6FE3C8)
    "良" -> Color(0xFFC9E36F)
    "轻度污染" -> Color(0xFFFFC35A)
    "中度污染" -> Color(0xFFFF926B)
    "重度污染" -> Color(0xFFE06B9A)
    else -> Color(0xFFA46BE0)
}

@Composable
private fun SunMoonCard(bundle: WeatherBundle) {
    val today = bundle.today ?: return
    val sunrise = today.sunrise
    val sunset = today.sunset
    if (sunrise == null || sunset == null) return
    val now = bundle.current.time ?: LocalDateTime.now()
    val total = java.time.Duration.between(sunrise, sunset).toMinutes().coerceAtLeast(1)
    val elapsed = java.time.Duration.between(sunrise, now).toMinutes().coerceIn(0, total)
    val progress = (elapsed.toFloat() / total).coerceIn(0f, 1f)
    val moon = moonPhase(today.date)
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        shape = RoundedCornerShape(26.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "日出 · 日落",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "昼长 ${formatDaylight(today.daylightSeconds)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.80f)
                )
            }
            SunArc(
                progress = progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .height(76.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("日出", fontSize = 8.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.40f))
                    Text(formatTime(sunrise), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.86f))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("日落", fontSize = 8.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.40f))
                    Text(formatTime(sunset), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.86f))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .background(
                        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MoonGlyph(illumination = moon.illumination, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "${moon.name} · 照亮 ${(moon.illumination * 100).toInt()}%",
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "月相",
                    fontSize = 8.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f)
                )
            }
        }
    }
}

@Composable
private fun SunArc(progress: Float, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val start = Offset(size.width * 0.07f, size.height * 0.90f)
        val end = Offset(size.width * 0.93f, size.height * 0.90f)
        val control = Offset(size.width * 0.50f, -size.height * 0.45f)
        val path = Path().apply {
            moveTo(start.x, start.y)
            quadraticBezierTo(control.x, control.y, end.x, end.y)
        }
        drawPath(
            path,
            color = Color.White.copy(alpha = 0.16f),
            style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 4f)))
        )
        val t = progress
        val x = (1 - t) * (1 - t) * start.x + 2 * (1 - t) * t * control.x + t * t * end.x
        val y = (1 - t) * (1 - t) * start.y + 2 * (1 - t) * t * control.y + t * t * end.y
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFF4D8), Color(0xFFFFD18A)),
                center = Offset(x, y),
                radius = 10.dp.toPx()
            ),
            radius = 6.dp.toPx(),
            center = Offset(x, y)
        )
        drawCircle(
            color = Color(0xFFFFD18A).copy(alpha = 0.18f),
            radius = 14.dp.toPx(),
            center = Offset(x, y)
        )
    }
}

@Composable
private fun MoonGlyph(illumination: Double, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawCircle(Color(0xFFDCEBFF).copy(alpha = 0.85f), size.minDimension * 0.44f)
        drawCircle(
            color = Color(0xFF0B1A28).copy(alpha = 0.92f),
            radius = size.minDimension * 0.42f,
            center = Offset(size.width * 0.64f, size.height * 0.36f)
        )
    }
}

@Composable
private fun LifeIndexSection(bundle: WeatherBundle, unit: TempUnit) {
    val indices = lifeIndices(bundle, unit)
    Column(modifier = Modifier.padding(top = 18.dp)) {
        SectionHeader("生活指数", trailing = { Text("根据预报推算", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f)) })
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            indices.forEach { index ->
                GlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(modifier = Modifier.width(84.dp)) {
                        Icon(
                            imageVector = lifeIcon(index.glyph),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            index.title,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.46f),
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Text(
                            index.value,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.90f),
                            modifier = Modifier.padding(top = 1.dp)
                        )
                        Text(
                            index.detail,
                            fontSize = 8.sp,
                            lineHeight = 11.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.40f),
                            modifier = Modifier.padding(top = 3.dp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun lifeIcon(glyph: String): ImageVector = when (glyph) {
    "umbrella" -> Icons.Outlined.Umbrella
    "run" -> Icons.Outlined.DirectionsRun
    "car" -> Icons.Outlined.LocalCarWash
    else -> Icons.Outlined.Checkroom
}

@Composable
private fun DetailSection(bundle: WeatherBundle, settings: com.lumina.weather.core.model.AppSettings) {
    val current = bundle.current
    val today = bundle.today
    val hourly = bundle.hourly.firstOrNull { (it.time.hour) == (current.time?.hour ?: 0) }
    Column(modifier = Modifier.padding(top = 18.dp)) {
        SectionHeader("天气细节", trailing = { Text("实时与今日", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f)) })
        Column(
            modifier = Modifier.padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                DetailCell(
                    title = "湿度",
                    value = current.humidity?.let { "$it%" } ?: "—",
                    sub = humidityLabel(current.humidity),
                    modifier = Modifier.weight(1f)
                ) {
                    MiniBar(value = (current.humidity ?: 0) / 100f, color = Color(0xFF8FC7FF))
                }
                DetailCell(
                    title = "风速",
                    value = formatWind(current.windSpeed, settings.windUnit, withUnit = false),
                    sub = "${windDirectionLabel(current.windDirection)} · ${windScale(current.windSpeed)}",
                    modifier = Modifier.weight(1f)
                ) {
                    WindCompass(direction = current.windDirection ?: 0, modifier = Modifier.size(34.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                DetailCell(
                    title = "紫外线",
                    value = uvLabel(today?.uvMax ?: hourly?.uvIndex),
                    sub = "今日最高 ${today?.uvMax?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: "—"}",
                    modifier = Modifier.weight(1f)
                ) {
                    GradientBar(
                        value = ((today?.uvMax ?: hourly?.uvIndex ?: 0.0) / 11.0).toFloat().coerceIn(0f, 1f),
                        colors = listOf(Color(0xFF7FE7D4), Color(0xFFFFD18A), Color(0xFFFF7A7A))
                    )
                }
                DetailCell(
                    title = "气压",
                    value = formatPressure(current.pressure, metric = true),
                    sub = "海平面气压",
                    modifier = Modifier.weight(1f)
                ) {
                    MiniBar(value = (((current.pressure ?: 1013.0) - 970.0) / 80.0).toFloat().coerceIn(0f, 1f), color = Color(0xFFB7A4FF))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                DetailCell(
                    title = "能见度",
                    value = formatVisibility(hourly?.visibility, metric = true),
                    sub = "水平能见度",
                    modifier = Modifier.weight(1f)
                ) {
                    MiniBar(value = ((hourly?.visibility ?: 10000.0) / 20000.0).toFloat().coerceIn(0f, 1f), color = Color(0xFF9DD9FF))
                }
                DetailCell(
                    title = "露点",
                    value = formatTemp(hourly?.dewPoint, settings.tempUnit),
                    sub = "接近露点易起雾",
                    modifier = Modifier.weight(1f)
                ) {
                    MiniBar(value = (((hourly?.dewPoint ?: 0.0) + 10) / 40.0).toFloat().coerceIn(0f, 1f), color = Color(0xFF7FE7D4))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                DetailCell(
                    title = "降水",
                    value = formatPrecip(current.precipitation, settings.precipUnit),
                    sub = "当前小时",
                    modifier = Modifier.weight(1f)
                ) {
                    MiniBar(value = (current.precipitation / 10.0).toFloat().coerceIn(0f, 1f), color = Color(0xFF8FC7FF))
                }
                DetailCell(
                    title = "云量",
                    value = current.cloudCover?.let { "$it%" } ?: "—",
                    sub = "天空覆盖",
                    modifier = Modifier.weight(1f)
                ) {
                    MiniBar(value = (current.cloudCover ?: 0) / 100f, color = Color(0xFFD2E1E8))
                }
            }
        }
    }
}

@Composable
private fun DetailCell(
    title: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    viz: @Composable () -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(13.dp)
    ) {
        Column {
            Text(
                title,
                fontSize = 9.sp,
                letterSpacing = 0.5.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.44f)
            )
            Text(
                value,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
                modifier = Modifier.padding(top = 3.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                sub,
                fontSize = 8.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(modifier = Modifier.padding(top = 7.dp)) { viz() }
        }
    }
}

@Composable
private fun MiniBar(value: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.09f), CircleShape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(value.coerceIn(0.02f, 1f))
                .fillMaxHeight()
                .background(color.copy(alpha = 0.82f), CircleShape)
        )
    }
}

@Composable
private fun GradientBar(value: Float, colors: List<Color>) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .background(Brush.horizontalGradient(colors.map { it.copy(alpha = 0.32f) }), CircleShape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(value.coerceIn(0.03f, 1f))
                .fillMaxHeight()
                .background(Brush.horizontalGradient(colors), CircleShape)
        )
    }
}

@Composable
private fun WindCompass(direction: Int, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawCircle(Color.White.copy(alpha = 0.10f), size.minDimension * 0.47f)
        drawCircle(
            color = Color.White.copy(alpha = 0.24f),
            radius = size.minDimension * 0.47f,
            style = Stroke(width = 1f)
        )
        rotate(direction.toFloat()) {
            val path = Path().apply {
                moveTo(size.width * 0.5f, size.height * 0.16f)
                lineTo(size.width * 0.62f, size.height * 0.64f)
                lineTo(size.width * 0.5f, size.height * 0.55f)
                lineTo(size.width * 0.38f, size.height * 0.64f)
                close()
            }
            drawPath(path, Color(0xFF7FE7D4).copy(alpha = 0.84f))
        }
        drawCircle(Color.White.copy(alpha = 0.7f), size.minDimension * 0.035f, center)
    }
}

@Composable
private fun FooterSection(bundle: WeatherBundle, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "数据来源 Open-Meteo · CAMS · GeoNames",
            fontSize = 8.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.30f),
            letterSpacing = 0.3.sp
        )
        Text(
            "更新于 ${formatUpdateTime(bundle.fetchedAt, runCatching { ZoneId.of(bundle.timezone) }.getOrDefault(ZoneId.systemDefault()))} · 非官方预警",
            fontSize = 8.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.26f),
            modifier = Modifier.padding(top = 3.dp)
        )
        Text(
            "查看数据说明",
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
            modifier = Modifier
                .padding(top = 5.dp)
                .background(Color.White.copy(alpha = 0.06f), CircleShape)
                .clickable(onClick = onOpenSettings)
                .padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun LoadingCard() {
    Column(modifier = Modifier.padding(top = 36.dp)) {
        Text(
            "正在读取天空…",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.80f)
        )
        Text(
            "第一次打开需要几秒钟",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.42f),
            modifier = Modifier.padding(top = 6.dp)
        )
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp),
            shape = RoundedCornerShape(26.dp),
            contentPadding = PaddingValues(18.dp)
        ) {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth(0.28f)
                        .height(64.dp)
                        .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                )
                Box(
                    Modifier
                        .padding(top = 14.dp)
                        .fillMaxWidth(0.62f)
                        .height(10.dp)
                        .background(Color.White.copy(alpha = 0.08f), CircleShape)
                )
                Box(
                    Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth(0.45f)
                        .height(10.dp)
                        .background(Color.White.copy(alpha = 0.06f), CircleShape)
                )
            }
        }
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 32.dp),
        shape = RoundedCornerShape(26.dp),
        contentPadding = PaddingValues(20.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "天空暂时没有回应",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.52f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
            Box(
                modifier = Modifier
                    .padding(top = 14.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    "重新加载",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun Reveal(delayMillis: Int, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(delayMillis.toLong())
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(440)) + slideInVertically(tween(440)) { it / 7 },
        exit = fadeOut(tween(160))
    ) {
        content()
    }
}
