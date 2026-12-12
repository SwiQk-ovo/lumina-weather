package com.lumina.weather.ui.trends

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumina.weather.WeatherUiState
import com.lumina.weather.WeatherViewModel
import com.lumina.weather.core.model.TempUnit
import com.lumina.weather.core.model.WeatherBundle
import com.lumina.weather.core.util.dailyInsight
import com.lumina.weather.core.util.formatDayLabel
import com.lumina.weather.core.util.formatHourLabel
import com.lumina.weather.core.util.formatPrecip
import com.lumina.weather.core.util.formatTemp
import com.lumina.weather.core.util.formatWind
import com.lumina.weather.core.util.trendInsight
import com.lumina.weather.ui.components.ChartXLabels
import com.lumina.weather.ui.components.PrecipBarChart
import com.lumina.weather.ui.components.TrendLineChart
import com.lumina.weather.ui.theme.GlassPill
import com.lumina.weather.ui.theme.GlassSurface
import com.lumina.weather.ui.theme.SectionHeader

private enum class TrendRange { HOURS, DAYS }

private enum class TrendMetric(val label: String) {
    TEMP("温度"),
    PRECIP("降水"),
    WIND("风速"),
    HUMIDITY("湿度")
}

@Composable
fun TrendsScreen(viewModel: WeatherViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bundle = (state as? WeatherUiState.Content)?.bundle
    var rangeName by rememberSaveable { mutableStateOf(TrendRange.HOURS.name) }
    var metricName by rememberSaveable { mutableStateOf(TrendMetric.TEMP.name) }
    val range = runCatching { TrendRange.valueOf(rangeName) }.getOrDefault(TrendRange.HOURS)
    val metric = runCatching { TrendMetric.valueOf(metricName) }.getOrDefault(TrendMetric.TEMP)

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 132.dp)
    ) {
        item {
            Text(
                "趋势",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                "把接下来的变化，摊开来看",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.46f),
                modifier = Modifier.padding(top = 5.dp, bottom = 16.dp)
            )
        }
        if (bundle == null) {
            item {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = PaddingValues(22.dp)
                ) {
                    Text(
                        "正在准备趋势数据…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.56f)
                    )
                }
            }
        } else {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TrendRange.entries.forEach { item ->
                    GlassPill(
                        text = if (item == TrendRange.HOURS) "24 小时" else "10 天",
                        selected = range == item,
                        onClick = { rangeName = item.name }
                    )
                }
            }
            Row(
                modifier = Modifier.padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                TrendMetric.entries.forEach { item ->
                    if (range == TrendRange.DAYS && item == TrendMetric.HUMIDITY) return@forEach
                    GlassPill(
                        text = item.label,
                        selected = metric == item,
                        onClick = { metricName = item.name }
                    )
                }
            }
        }
        item {
            val chartData = rememberChartData(bundle, range, metric)
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                Column {
                    SectionHeader(
                        title = if (range == TrendRange.HOURS) "未来 24 小时" else "未来 10 天",
                        trailing = {
                            Text(
                                chartData.unit,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.34f)
                            )
                        }
                    )
                    Text(
                        chartData.insight,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.76f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    AnimatedContent(
                        targetState = metric to range,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "chart",
                        modifier = Modifier.padding(top = 6.dp)
                    ) { (_, _) ->
                        if (metric == TrendMetric.PRECIP) {
                            PrecipBarChart(
                                values = chartData.values,
                                labels = chartData.labels,
                                unit = chartData.unit,
                                accent = Color(0xFF8FC7FF)
                            )
                        } else {
                            TrendLineChart(
                                values = chartData.values,
                                labels = chartData.labels,
                                unit = chartData.unit,
                                accent = chartData.accent
                            )
                        }
                    }
                    ChartXLabels(chartData.labels)
                }
            }
        }
        item {
            val hours = bundle.hourly.take(24)
            val temps = hours.mapNotNull { it.temperature }
            val precip = hours.mapNotNull { it.precipitation }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                StatCard(
                    title = "24h 最高",
                    value = formatTemp(temps.maxOrNull(), settings.tempUnit),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "24h 最低",
                    value = formatTemp(temps.minOrNull(), settings.tempUnit),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "累计降水",
                    value = formatPrecip(precip.sum(), settings.precipUnit),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                Column {
                    Text(
                        "出行建议",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.44f)
                    )
                    Text(
                        buildString {
                            append(dailyInsight(bundle.daily, settings.tempUnit))
                            append("。")
                            bundle.hourly.take(24).maxByOrNull { it.precipProbability ?: 0 }?.let {
                                append(" 降水概率最高在 ${formatHourLabel(it.time)}（${it.precipProbability}%）。")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.66f),
                        modifier = Modifier.padding(top = 7.dp)
                    )
                }
            }
        }
        }
    }
}

private data class ChartData(
    val values: List<Float?>,
    val labels: List<String>,
    val unit: String,
    val accent: Color,
    val insight: String
)

private fun rememberChartData(bundle: WeatherBundle, range: TrendRange, metric: TrendMetric): ChartData {
    val unit = when (metric) {
        TrendMetric.TEMP -> "°"
        TrendMetric.PRECIP -> " mm"
        TrendMetric.WIND -> " km/h"
        TrendMetric.HUMIDITY -> " %"
    }
    val accent = when (metric) {
        TrendMetric.TEMP -> Color(0xFFFFD18A)
        TrendMetric.PRECIP -> Color(0xFF8FC7FF)
        TrendMetric.WIND -> Color(0xFF7FE7D4)
        TrendMetric.HUMIDITY -> Color(0xFFB7A4FF)
    }
    return if (range == TrendRange.HOURS) {
        val now = bundle.current.time
        val points = bundle.hourly
            .filter { now == null || !it.time.isBefore(now.minusMinutes(25)) }
            .take(24)
            .ifEmpty { bundle.hourly.take(24) }
        val values = points.map {
            when (metric) {
                TrendMetric.TEMP -> it.temperature?.toFloat()
                TrendMetric.PRECIP -> it.precipitation?.toFloat()
                TrendMetric.WIND -> it.windSpeed?.toFloat()
                TrendMetric.HUMIDITY -> it.humidity?.toFloat()
            }
        }
        ChartData(
            values = values,
            labels = points.map { formatHourLabel(it.time, null) },
            unit = unit,
            accent = accent,
            insight = trendInsight(points, TempUnit.C)
        )
    } else {
        val today = bundle.daily.firstOrNull()?.date
        val values = bundle.daily.take(10).map {
            when (metric) {
                TrendMetric.TEMP -> it.max?.toFloat()
                TrendMetric.PRECIP -> it.precipSum?.toFloat()
                TrendMetric.WIND -> it.windMax?.toFloat()
                TrendMetric.HUMIDITY -> null
            }
        }
        ChartData(
            values = values,
            labels = bundle.daily.take(10).map { if (today != null) formatDayLabel(it.date, today) else "" },
            unit = unit,
            accent = accent,
            insight = dailyInsight(bundle.daily, TempUnit.C)
        )
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(12.dp)
    ) {
        Column {
            Text(
                title,
                fontSize = 8.sp,
                letterSpacing = 0.4.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.40f)
            )
            Text(
                value,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.90f),
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}
