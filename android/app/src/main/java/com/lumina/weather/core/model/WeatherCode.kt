package com.lumina.weather.core.model

enum class WeatherKind {
    CLEAR,
    PARTLY,
    CLOUDY,
    OVERCAST,
    FOG,
    DRIZZLE,
    RAIN,
    SLEET,
    SNOW,
    SHOWERS,
    THUNDER
}

data class WeatherInfo(
    val code: Int,
    val label: String,
    val kind: WeatherKind,
    val isPrecip: Boolean,
    val isSnow: Boolean,
    val isStorm: Boolean
)

fun weatherInfo(code: Int, isDay: Boolean = true): WeatherInfo {
    val info = when (code) {
        0 -> WeatherInfo(code, "晴", WeatherKind.CLEAR, false, false, false)
        1 -> WeatherInfo(code, "大部晴朗", WeatherKind.CLEAR, false, false, false)
        2 -> WeatherInfo(code, "多云", WeatherKind.PARTLY, false, false, false)
        3 -> WeatherInfo(code, "阴", WeatherKind.OVERCAST, false, false, false)
        45, 48 -> WeatherInfo(code, "雾", WeatherKind.FOG, false, false, false)
        51 -> WeatherInfo(code, "小毛毛雨", WeatherKind.DRIZZLE, true, false, false)
        53 -> WeatherInfo(code, "毛毛雨", WeatherKind.DRIZZLE, true, false, false)
        55 -> WeatherInfo(code, "密毛毛雨", WeatherKind.DRIZZLE, true, false, false)
        56, 57 -> WeatherInfo(code, "冻毛毛雨", WeatherKind.SLEET, true, false, false)
        61 -> WeatherInfo(code, "小雨", WeatherKind.RAIN, true, false, false)
        63 -> WeatherInfo(code, "中雨", WeatherKind.RAIN, true, false, false)
        65 -> WeatherInfo(code, "大雨", WeatherKind.RAIN, true, false, false)
        66, 67 -> WeatherInfo(code, "冻雨", WeatherKind.SLEET, true, false, false)
        71 -> WeatherInfo(code, "小雪", WeatherKind.SNOW, true, true, false)
        73 -> WeatherInfo(code, "中雪", WeatherKind.SNOW, true, true, false)
        75 -> WeatherInfo(code, "大雪", WeatherKind.SNOW, true, true, false)
        77 -> WeatherInfo(code, "米雪", WeatherKind.SNOW, true, true, false)
        80 -> WeatherInfo(code, "小阵雨", WeatherKind.SHOWERS, true, false, false)
        81 -> WeatherInfo(code, "阵雨", WeatherKind.SHOWERS, true, false, false)
        82 -> WeatherInfo(code, "强阵雨", WeatherKind.SHOWERS, true, false, false)
        85 -> WeatherInfo(code, "小阵雪", WeatherKind.SHOWERS, true, true, false)
        86 -> WeatherInfo(code, "阵雪", WeatherKind.SHOWERS, true, true, false)
        95 -> WeatherInfo(code, "雷暴", WeatherKind.THUNDER, true, false, true)
        96, 99 -> WeatherInfo(code, "雷暴伴冰雹", WeatherKind.THUNDER, true, false, true)
        else -> WeatherInfo(code, "未知", WeatherKind.CLOUDY, false, false, false)
    }
    return if (!isDay && (info.kind == WeatherKind.CLEAR || info.kind == WeatherKind.PARTLY)) {
        info.copy(label = if (info.kind == WeatherKind.CLEAR) "晴夜" else "多云")
    } else {
        info
    }
}

fun weatherAccentArgb(code: Int, isDay: Boolean): Long = when (weatherInfo(code, isDay).kind) {
    WeatherKind.CLEAR -> if (isDay) 0xFFFFC978 else 0xFFBFD8FF
    WeatherKind.PARTLY -> if (isDay) 0xFFFFD18A else 0xFFA9C8FF
    WeatherKind.CLOUDY, WeatherKind.OVERCAST -> 0xFFA9C4D4
    WeatherKind.FOG -> 0xFFB9CCD4
    WeatherKind.DRIZZLE, WeatherKind.RAIN, WeatherKind.SHOWERS -> 0xFF8FC7FF
    WeatherKind.SLEET -> 0xFFB7D9EE
    WeatherKind.SNOW -> 0xFFD8F3FF
    WeatherKind.THUNDER -> 0xFFB7A4FF
}
