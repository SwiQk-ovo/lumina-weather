package com.lumina.weather.core.util

import com.lumina.weather.core.model.AirQuality
import com.lumina.weather.core.model.DailyPoint
import com.lumina.weather.core.model.HourlyPoint
import com.lumina.weather.core.model.MinutelyPoint
import com.lumina.weather.core.model.TempUnit
import com.lumina.weather.core.model.WeatherBundle
import com.lumina.weather.core.model.weatherInfo
import java.time.Duration
import java.time.LocalDateTime
import kotlin.math.roundToInt

data class LifeIndex(
    val title: String,
    val value: String,
    val detail: String,
    val glyph: String
)

fun minutelyNarrative(points: List<MinutelyPoint>, now: LocalDateTime?): String {
    if (points.isEmpty()) return "暂无分钟级降水数据"
    val first = points.first()
    val isSnow = weatherInfo(first.weatherCode, true).isSnow
    val currentWet = first.precipitation >= 0.05
    if (!currentWet) {
        val start = points.firstOrNull { it.precipitation >= 0.08 }
            ?: return "未来 2 小时没有明显降水"
        val minutes = Duration.between(first.time, start.time).toMinutes().coerceAtLeast(0)
        return if (minutes <= 0) {
            if (isSnow) "马上可能有雪" else "马上可能开始下雨"
        } else {
            "约 $minutes 分钟后${if (isSnow) "可能飘雪" else "可能下雨"}"
        }
    }
    // 当前有降水：找连续 3 个无降水点，视为结束
    var end: MinutelyPoint? = null
    for (i in 1 until points.size - 2) {
        if (points[i].precipitation < 0.05 &&
            points[i + 1].precipitation < 0.05 &&
            points[i + 2].precipitation < 0.05
        ) {
            end = points[i]
            break
        }
    }
    if (end == null) {
        val max = points.maxOf { it.precipitation }
        return if (max >= 2.5) {
            "降水较强，未来 2 小时仍将持续"
        } else {
            "未来 2 小时降水仍将持续"
        }
    }
    val minutes = Duration.between(first.time, end.time).toMinutes().coerceAtLeast(0)
    return if (minutes <= 0) {
        if (isSnow) "降雪即将停止" else "降雨即将停止"
    } else {
        "预计 $minutes 分钟后${if (isSnow) "雪停" else "雨停"}"
    }
}

fun minutelyIntensity(points: List<MinutelyPoint>): String {
    val max = points.maxOfOrNull { it.precipitation } ?: 0.0
    return when {
        max < 0.05 -> "无降水"
        max < 0.5 -> "轻微"
        max < 2.5 -> "小"
        max < 8.0 -> "中"
        max < 16.0 -> "大"
        else -> "强"
    }
}

fun weatherSummary(bundle: WeatherBundle, tempUnit: TempUnit): String {
    val current = bundle.current
    val info = weatherInfo(current.weatherCode, current.isDay)
    val today = bundle.today
    val high = today?.max?.let { formatTemp(it, tempUnit) } ?: "—"
    val low = today?.min?.let { formatTemp(it, tempUnit) } ?: "—"
    return "${info.label} · 最高 $high · 最低 $low"
}

fun lifeIndices(bundle: WeatherBundle, tempUnit: TempUnit): List<LifeIndex> {
    val current = bundle.current
    val today = bundle.today
    val tomorrow = bundle.daily.getOrNull(1)
    val feels = current.apparent
    val wear = when {
        feels <= -10 -> "严寒" to "羽绒服、帽子手套，尽量减少户外停留"
        feels <= 0 -> "寒冷" to "厚外套 + 毛衣，注意防风"
        feels <= 10 -> "较冷" to "大衣或厚外套，早晚加衣"
        feels <= 18 -> "舒适" to "薄外套或卫衣即可"
        feels <= 26 -> "温暖" to "短袖/薄衬衫，注意防晒"
        else -> "炎热" to "轻薄透气，及时补水"
    }
    val rain2h = bundle.minutely.take(8).maxOfOrNull { it.precipitation } ?: 0.0
    val rainToday = today?.precipProbabilityMax ?: 0
    val umbrella = when {
        rain2h >= 1.0 || (today?.precipSum ?: 0.0) >= 5.0 -> "务必携带" to "两小时内有明显降水"
        rain2h >= 0.1 || rainToday >= 45 -> "建议携带" to "降水概率较高"
        else -> "无需带伞" to "降水概率较低"
    }
    val aqi = bundle.air?.aqi
    val wind = current.windSpeed ?: 0.0
    val sport = when {
        aqi != null && aqi > 150 -> "不宜" to "空气质量较差"
        (today?.precipProbabilityMax ?: 0) >= 60 -> "一般" to "可能有降水"
        wind >= 35 -> "不宜" to "风力较大"
        else -> "适宜" to "适合户外活动"
    }
    val wash = when {
        (tomorrow?.precipProbabilityMax ?: 0) >= 45 -> "不宜" to "未来 24 小时有降水"
        (today?.windGustMax ?: 0.0) >= 40 -> "较不宜" to "风力较大，易落灰"
        else -> "适宜" to "未来 24 小时较干燥"
    }
    return listOf(
        LifeIndex("穿衣", wear.first, wear.second, "shirt"),
        LifeIndex("带伞", umbrella.first, umbrella.second, "umbrella"),
        LifeIndex("运动", sport.first, sport.second, "run"),
        LifeIndex("洗车", wash.first, wash.second, "car")
    )
}

fun airQualitySummary(air: AirQuality?): String {
    if (air?.aqi == null) return "空气质量数据暂不可用"
    val primary = air.primary?.let { " · 首要污染物 $it" } ?: ""
    return "AQI ${air.aqi} ${air.category}$primary"
}

fun trendInsight(points: List<HourlyPoint>, tempUnit: TempUnit): String {
    if (points.size < 2) return "暂无趋势"
    val first = points.first().temperature ?: return "暂无趋势"
    val last = points.last().temperature ?: return "暂无趋势"
    val delta = (last - first).roundToInt()
    return when {
        delta >= 3 -> "未来 ${points.size} 小时升温约 $delta°"
        delta <= -3 -> "未来 ${points.size} 小时降温约 ${-delta}°"
        else -> "未来 ${points.size} 小时气温平稳"
    }
}

fun dailyInsight(daily: List<DailyPoint>, tempUnit: TempUnit): String {
    if (daily.isEmpty()) return "暂无趋势"
    val wettest = daily.maxByOrNull { it.precipProbabilityMax ?: 0 }
    return if ((wettest?.precipProbabilityMax ?: 0) >= 50) {
        "未来 ${daily.size} 天中，${formatDayLabel(wettest!!.date, daily.first().date)}降水概率最高（${wettest.precipProbabilityMax}%）"
    } else {
        "未来 ${daily.size} 天降水较少，适合安排出行"
    }
}
