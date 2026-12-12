@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.lumina.weather.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lumina.weather.R
import com.lumina.weather.core.model.ThemePack

val BrandMint = Color(0xFF7FE7D4)
val BrandSky = Color(0xFF7CC7FF)
val BrandViolet = Color(0xFFA996FF)

private val Manrope = FontFamily(
    Font(
        R.font.manrope_variable,
        weight = FontWeight.Light,
        variationSettings = FontVariation.Settings(FontVariation.weight(300))
    ),
    Font(
        R.font.manrope_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        R.font.manrope_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        R.font.manrope_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        R.font.manrope_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

private val DarkScheme = darkColorScheme(
    primary = BrandMint,
    onPrimary = Color(0xFF04211C),
    secondary = BrandSky,
    tertiary = BrandViolet,
    background = Color(0xFF07111F),
    onBackground = Color(0xFFF2F7FA),
    surface = Color(0xFF101C2B),
    onSurface = Color(0xFFF2F7FA),
    onSurfaceVariant = Color(0xFFB7C7D2),
    outline = Color(0xFF7E93A2)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0C6B63),
    onPrimary = Color.White,
    secondary = Color(0xFF24608A),
    tertiary = Color(0xFF5F4BB6),
    background = Color(0xFFF2F7F8),
    onBackground = Color(0xFF0A1A24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0A1A24),
    onSurfaceVariant = Color(0xFF526672),
    outline = Color(0xFF7D919C)
)

val LuminaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Manrope,
        fontSize = 84.sp,
        fontWeight = FontWeight.Light,
        letterSpacing = (-3).sp
    ),
    displayMedium = TextStyle(
        fontFamily = Manrope,
        fontSize = 58.sp,
        fontWeight = FontWeight.Light,
        letterSpacing = (-2).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = Manrope,
        fontSize = 28.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = Manrope,
        fontSize = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = Manrope,
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontFamily = Manrope,
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyLarge = TextStyle(
        fontFamily = Manrope,
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = Manrope,
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = Manrope,
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = Manrope,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontFamily = Manrope,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontFamily = Manrope,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun LuminaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themePack: ThemePack? = null,
    content: @Composable () -> Unit
) {
    val accent = themePack?.accent?.let(::parseHexColor)
    val base = if (darkTheme) DarkScheme else LightScheme
    val scheme = if (accent != null) {
        base.copy(primary = accent, secondary = accent.copy(alpha = 0.8f), tertiary = accent)
    } else {
        base
    }
    val glass = GlassStyle(
        enabled = true,
        tintAlpha = themePack?.glassAlpha?.toFloat()?.coerceIn(0.04f, 0.75f) ?: if (darkTheme) 0.15f else 0.55f,
        borderAlpha = if (darkTheme) 0.30f else 0.65f,
        blurRadiusDp = themePack?.blurRadius?.toFloat()?.coerceIn(0f, 40f) ?: 20f,
        isDark = darkTheme
    )
    CompositionLocalProvider(LocalGlassStyle provides glass) {
        MaterialTheme(
            colorScheme = scheme,
            typography = LuminaTypography,
            content = content
        )
    }
}

fun parseHexColor(value: String): Color? {
    val raw = value.trim().removePrefix("#")
    if (raw.length != 6 && raw.length != 8) return null
    return runCatching {
        val argb = if (raw.length == 6) "FF$raw" else raw
        Color(argb.toLong(16))
    }.getOrNull()
}
