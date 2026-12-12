package com.lumina.weather.ui.theme

import androidx.compose.ui.graphics.Color
import com.lumina.weather.core.model.WeatherKind
import com.lumina.weather.core.model.weatherInfo

data class SkyPalette(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val glowA: Color,
    val glowB: Color,
    val accent: Color,
    val cloud: Color,
    val horizon: Color,
    val isDark: Boolean
)

fun skyPalette(code: Int, isDay: Boolean, dark: Boolean): SkyPalette {
    val kind = weatherInfo(code, isDay).kind
    if (dark) {
        return when (kind) {
            WeatherKind.CLEAR -> if (isDay) SkyPalette(
                top = Color(0xFF071725),
                mid = Color(0xFF0E3A52),
                bottom = Color(0xFF2C7280),
                glowA = Color(0xFFFFD18A),
                glowB = Color(0xFF7CC7FF),
                accent = Color(0xFFFFD18A),
                cloud = Color(0xFFD7EBF2),
                horizon = Color(0xFF5FA6A6),
                isDark = true
            ) else SkyPalette(
                top = Color(0xFF030912),
                mid = Color(0xFF07182B),
                bottom = Color(0xFF0B283C),
                glowA = Color(0xFFBFD8FF),
                glowB = Color(0xFF7C9CFF),
                accent = Color(0xFFBFD8FF),
                cloud = Color(0xFFB7CBE0),
                horizon = Color(0xFF163C55),
                isDark = true
            )
            WeatherKind.PARTLY -> SkyPalette(
                top = Color(0xFF07131F),
                mid = Color(0xFF10283A),
                bottom = Color(0xFF204A5B),
                glowA = if (isDay) Color(0xFFFFD6A0) else Color(0xFFAFC8FF),
                glowB = Color(0xFF7CC7FF),
                accent = if (isDay) Color(0xFFFFD18A) else Color(0xFFAFC8FF),
                cloud = Color(0xFFD8E8EF),
                horizon = Color(0xFF3D7B85),
                isDark = true
            )
            WeatherKind.CLOUDY, WeatherKind.OVERCAST -> SkyPalette(
                top = Color(0xFF07131F),
                mid = Color(0xFF162B3B),
                bottom = Color(0xFF2A4654),
                glowA = Color(0xFF9DB9C9),
                glowB = Color(0xFF7CC7FF),
                accent = Color(0xFFA9C4D4),
                cloud = Color(0xFFD2E1E8),
                horizon = Color(0xFF44606B),
                isDark = true
            )
            WeatherKind.FOG -> SkyPalette(
                top = Color(0xFF10171C),
                mid = Color(0xFF24323A),
                bottom = Color(0xFF3A4A52),
                glowA = Color(0xFFB9CCD4),
                glowB = Color(0xFF8AA4B2),
                accent = Color(0xFFB9CCD4),
                cloud = Color(0xFFD9E3E7),
                horizon = Color(0xFF5B6B73),
                isDark = true
            )
            WeatherKind.DRIZZLE, WeatherKind.RAIN, WeatherKind.SHOWERS -> SkyPalette(
                top = Color(0xFF050D16),
                mid = Color(0xFF0C1E2E),
                bottom = Color(0xFF173847),
                glowA = Color(0xFF6FA8D8),
                glowB = Color(0xFF4A7FA8),
                accent = Color(0xFF8FC7FF),
                cloud = Color(0xFFC2D8E4),
                horizon = Color(0xFF245264),
                isDark = true
            )
            WeatherKind.SLEET, WeatherKind.SNOW -> SkyPalette(
                top = Color(0xFF08141E),
                mid = Color(0xFF18303F),
                bottom = Color(0xFF315260),
                glowA = Color(0xFFD8F3FF),
                glowB = Color(0xFF9DD9FF),
                accent = Color(0xFFD8F3FF),
                cloud = Color(0xFFEAF7FC),
                horizon = Color(0xFF5C8794),
                isDark = true
            )
            WeatherKind.THUNDER -> SkyPalette(
                top = Color(0xFF070711),
                mid = Color(0xFF1A1630),
                bottom = Color(0xFF2A2450),
                glowA = Color(0xFFA996FF),
                glowB = Color(0xFF6D5BD0),
                accent = Color(0xFFB7A4FF),
                cloud = Color(0xFFC9C0E0),
                horizon = Color(0xFF3B3470),
                isDark = true
            )
        }
    }
    return when (kind) {
        WeatherKind.CLEAR -> if (isDay) SkyPalette(
            top = Color(0xFFDFF4FA),
            mid = Color(0xFFBFE4EE),
            bottom = Color(0xFFF8FCFB),
            glowA = Color(0xFFFFE0A6),
            glowB = Color(0xFF8FD4FF),
            accent = Color(0xFFB86B00),
            cloud = Color(0xFFFFFFFF),
            horizon = Color(0xFF9ED6D2),
            isDark = false
        ) else SkyPalette(
            top = Color(0xFFDCE8F2),
            mid = Color(0xFFBFD3E6),
            bottom = Color(0xFFF4F8FB),
            glowA = Color(0xFFC7D8FF),
            glowB = Color(0xFF8FB3FF),
            accent = Color(0xFF24608A),
            cloud = Color(0xFFFFFFFF),
            horizon = Color(0xFF9AB8CE),
            isDark = false
        )
        WeatherKind.PARTLY -> SkyPalette(
            top = Color(0xFFE3F2F6),
            mid = Color(0xFFC6E2EA),
            bottom = Color(0xFFF7FBFA),
            glowA = Color(0xFFFFE1B0),
            glowB = Color(0xFF9AD8FF),
            accent = Color(0xFF9A6400),
            cloud = Color(0xFFFFFFFF),
            horizon = Color(0xFFA5D4D2),
            isDark = false
        )
        WeatherKind.CLOUDY, WeatherKind.OVERCAST -> SkyPalette(
            top = Color(0xFFE6F1F4),
            mid = Color(0xFFC9DFE7),
            bottom = Color(0xFFF7FBFA),
            glowA = Color(0xFFFFFFFF),
            glowB = Color(0xFFB7D8E6),
            accent = Color(0xFF3F6677),
            cloud = Color(0xFFFFFFFF),
            horizon = Color(0xFFA6C0C8),
            isDark = false
        )
        WeatherKind.FOG -> SkyPalette(
            top = Color(0xFFE8EEF0),
            mid = Color(0xFFD2DDE1),
            bottom = Color(0xFFF7F9FA),
            glowA = Color(0xFFFFFFFF),
            glowB = Color(0xFFC4D2D8),
            accent = Color(0xFF556A73),
            cloud = Color(0xFFFFFFFF),
            horizon = Color(0xFFB7C4C8),
            isDark = false
        )
        WeatherKind.DRIZZLE, WeatherKind.RAIN, WeatherKind.SHOWERS -> SkyPalette(
            top = Color(0xFFDCEAF0),
            mid = Color(0xFFB8D2DE),
            bottom = Color(0xFFEEF6F8),
            glowA = Color(0xFFD8ECF7),
            glowB = Color(0xFF8FB9D0),
            accent = Color(0xFF24608A),
            cloud = Color(0xFFFFFFFF),
            horizon = Color(0xFF91B3C2),
            isDark = false
        )
        WeatherKind.SLEET, WeatherKind.SNOW -> SkyPalette(
            top = Color(0xFFEAF7FB),
            mid = Color(0xFFD2EAF2),
            bottom = Color(0xFFFBFDFE),
            glowA = Color(0xFFFFFFFF),
            glowB = Color(0xFFB9E6F7),
            accent = Color(0xFF3A7C96),
            cloud = Color(0xFFFFFFFF),
            horizon = Color(0xFFB6DCE5),
            isDark = false
        )
        WeatherKind.THUNDER -> SkyPalette(
            top = Color(0xFFE4E0F2),
            mid = Color(0xFFC8C0E2),
            bottom = Color(0xFFF4F1FB),
            glowA = Color(0xFFE9E3FF),
            glowB = Color(0xFFAFA0DD),
            accent = Color(0xFF5F4BB6),
            cloud = Color(0xFFFFFFFF),
            horizon = Color(0xFFB1A6CC),
            isDark = false
        )
    }
}
