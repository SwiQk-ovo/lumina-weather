package com.lumina.weather.core.model

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class TempUnit { C, F }

enum class WindUnit { KMH, MS, MPH }

enum class PrecipUnit { MM, IN }

enum class GlassLevel { FULL, BALANCED, OFF }

enum class MotionLevel { FULL, REDUCED }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val tempUnit: TempUnit = TempUnit.C,
    val windUnit: WindUnit = WindUnit.KMH,
    val precipUnit: PrecipUnit = PrecipUnit.MM,
    val glassLevel: GlassLevel = GlassLevel.FULL,
    val motionLevel: MotionLevel = MotionLevel.FULL,
    val autoCheckUpdate: Boolean = true,
    val autoCheckTheme: Boolean = true,
    val locationAsked: Boolean = false,
    val updateUrl: String = "",
    val lastUpdateCheck: Long = 0L,
    val themePackJson: String? = null
)
