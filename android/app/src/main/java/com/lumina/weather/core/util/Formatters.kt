package com.lumina.weather.core.util

import com.lumina.weather.core.model.PrecipUnit
import com.lumina.weather.core.model.TempUnit
import com.lumina.weather.core.model.WindUnit
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

fun formatTemp(celsius: Double?, unit: TempUnit, showUnit: Boolean = false): String {
    if (celsius == null || celsius.isNaN()) return "—"
    val value = when (unit) {
        TempUnit.C -> celsius
        TempUnit.F -> celsius * 9.0 / 5.0 + 32.0
    }
    val rounded = value.roundToInt()
    val sign = if (rounded > 0 && abs(rounded) < 1) "" else ""
    return "$sign$rounded°" + if (showUnit) {
        if (unit == TempUnit.C) "C" else "F"
    } else {
        ""
    }
}

fun formatTempValue(celsius: Double?, unit: TempUnit): String {
    if (celsius == null || celsius.isNaN()) return "—"
    val value = when (unit) {
        TempUnit.C -> celsius
        TempUnit.F -> celsius * 9.0 / 5.0 + 32.0
    }
    return value.roundToInt().toString()
}

fun formatWind(kmh: Double?, unit: WindUnit, withUnit: Boolean = true): String {
    if (kmh == null || kmh.isNaN()) return "—"
    val value = when (unit) {
        WindUnit.KMH -> kmh
        WindUnit.MS -> kmh / 3.6
        WindUnit.MPH -> kmh * 0.621371
    }
    val text = if (value >= 100) value.roundToInt().toString() else String.format(Locale.US, "%.1f", value)
    if (!withUnit) return text
    return "$text " + when (unit) {
        WindUnit.KMH -> "km/h"
        WindUnit.MS -> "m/s"
        WindUnit.MPH -> "mph"
    }
}

fun formatPrecip(mm: Double?, unit: PrecipUnit): String {
    if (mm == null || mm.isNaN()) return "—"
    return when (unit) {
        PrecipUnit.MM -> if (mm < 10) String.format(Locale.US, "%.1f mm", mm) else "${mm.roundToInt()} mm"
        PrecipUnit.IN -> String.format(Locale.US, "%.2f in", mm / 25.4)
    }
}

fun formatVisibility(meters: Double?, metric: Boolean = true): String {
    if (meters == null || meters.isNaN()) return "—"
    return if (metric) {
        if (meters >= 1000) String.format(Locale.US, "%.0f km", meters / 1000) else "${meters.roundToInt()} m"
    } else {
        String.format(Locale.US, "%.1f mi", meters / 1609.34)
    }
}

fun formatPressure(hPa: Double?, metric: Boolean = true): String {
    if (hPa == null || hPa.isNaN()) return "—"
    return if (metric) "${hPa.roundToInt()} hPa" else String.format(Locale.US, "%.2f inHg", hPa * 0.02953)
}

fun formatPercent(value: Double?): String = if (value == null) "—" else "${value.roundToInt()}%"

fun windDirectionLabel(degrees: Int?): String {
    if (degrees == null) return "—"
    val directions = listOf(
        "北", "东北偏北", "东北", "东北偏东",
        "东", "东南偏东", "东南", "东南偏南",
        "南", "西南偏南", "西南", "西南偏西",
        "西", "西北偏西", "西北", "西北偏北"
    )
    val index = (((degrees % 360) + 360) % 360 / 22.5).roundToInt() % 16
    return directions[index]
}

fun windScale(kmh: Double?): String {
    if (kmh == null) return "—"
    val level = when {
        kmh < 1 -> 0
        kmh < 6 -> 1
        kmh < 12 -> 2
        kmh < 20 -> 3
        kmh < 29 -> 4
        kmh < 39 -> 5
        kmh < 50 -> 6
        kmh < 62 -> 7
        kmh < 75 -> 8
        kmh < 89 -> 9
        kmh < 103 -> 10
        kmh < 118 -> 11
        else -> 12
    }
    return "$level 级"
}

fun uvLabel(uv: Double?): String = when {
    uv == null -> "—"
    uv < 3 -> "低"
    uv < 6 -> "中等"
    uv < 8 -> "高"
    uv < 11 -> "很高"
    else -> "极高"
}

fun humidityLabel(humidity: Int?): String = when {
    humidity == null -> "—"
    humidity < 30 -> "干燥"
    humidity < 60 -> "舒适"
    humidity < 80 -> "潮湿"
    else -> "很潮湿"
}

fun aqiAdvice(category: String): String = when (category) {
    "优" -> "空气清新，适合户外活动。"
    "良" -> "空气质量可接受，敏感人群可适当减少长时间户外活动。"
    "轻度污染" -> "敏感人群应减少户外活动，外出建议佩戴口罩。"
    "中度污染" -> "建议减少户外活动，室内可开启空气净化器。"
    "重度污染" -> "尽量避免户外活动，关闭门窗，开启净化器。"
    "严重污染" -> "留在室内，必须外出时佩戴防护口罩。"
    else -> "暂无建议。"
}

fun formatTime(time: LocalDateTime?, pattern: String = "HH:mm"): String {
    if (time == null) return "—"
    return time.format(DateTimeFormatter.ofPattern(pattern, Locale.SIMPLIFIED_CHINESE))
}

fun formatHourLabel(time: LocalDateTime, now: LocalDateTime? = null): String {
    if (now != null && time.hour == now.hour && time.toLocalDate() == now.toLocalDate()) return "现在"
    return time.format(DateTimeFormatter.ofPattern("HH:mm", Locale.SIMPLIFIED_CHINESE))
}

fun formatDayLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "今天"
    today.plusDays(1) -> "明天"
    else -> when (date.dayOfWeek.value) {
        1 -> "周一"
        2 -> "周二"
        3 -> "周三"
        4 -> "周四"
        5 -> "周五"
        6 -> "周六"
        else -> "周日"
    }
}

fun formatMonthDay(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("M月d日", Locale.SIMPLIFIED_CHINESE))

fun formatUpdateTime(epochMillis: Long, zoneId: ZoneId): String {
    if (epochMillis <= 0) return "尚未更新"
    return java.time.Instant.ofEpochMilli(epochMillis)
        .atZone(zoneId)
        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.SIMPLIFIED_CHINESE))
}

fun formatDaylight(seconds: Int?): String {
    if (seconds == null || seconds <= 0) return "—"
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return "${hours}小时${minutes}分"
}

fun greeting(hour: Int): String = when (hour) {
    in 5..8 -> "早上好"
    in 9..11 -> "上午好"
    in 12..13 -> "中午好"
    in 14..17 -> "下午好"
    in 18..22 -> "晚上好"
    else -> "夜深了"
}

fun tempColorArgb(celsius: Double?): Long = when {
    celsius == null -> 0xFFB8C9D4
    celsius <= -10 -> 0xFFB9E4FF
    celsius <= 0 -> 0xFFD8F3FF
    celsius <= 10 -> 0xFF9DD9FF
    celsius <= 20 -> 0xFF7FE7D4
    celsius <= 28 -> 0xFFFFD18A
    celsius <= 35 -> 0xFFFFA76B
    else -> 0xFFFF7A7A
}
