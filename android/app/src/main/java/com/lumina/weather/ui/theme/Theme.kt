package com.lumina.weather.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val BrandMint = Color(0xFF7FE7D4)
val BrandSky = Color(0xFF7CC7FF)
val BrandViolet = Color(0xFFA996FF)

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
    displayLarge = TextStyle(fontSize = 84.sp, fontWeight = FontWeight.Light, letterSpacing = (-3).sp),
    displayMedium = TextStyle(fontSize = 60.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp),
    headlineLarge = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 17.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun LuminaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = LuminaTypography,
        content = content
    )
}
