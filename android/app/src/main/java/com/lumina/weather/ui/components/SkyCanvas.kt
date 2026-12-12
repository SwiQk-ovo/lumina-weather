package com.lumina.weather.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.lumina.weather.core.model.WeatherKind
import com.lumina.weather.core.model.weatherInfo
import com.lumina.weather.ui.theme.SkyPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private data class CloudSpec(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val speed: Float,
    val alpha: Float
)

private val clouds = listOf(
    CloudSpec(0.06f, 0.22f, 0.62f, 0.12f, 0.7f, 0.34f),
    CloudSpec(0.54f, 0.14f, 0.50f, 0.10f, 0.5f, 0.28f),
    CloudSpec(-0.08f, 0.38f, 0.72f, 0.14f, 0.4f, 0.22f),
    CloudSpec(0.70f, 0.34f, 0.58f, 0.11f, 0.8f, 0.20f)
)

private data class Star(val x: Float, val y: Float, val radius: Float, val phase: Float)

@Composable
fun SkyCanvas(
    palette: SkyPalette,
    code: Int,
    isDay: Boolean,
    motionScale: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "sky")
    val animated by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(56_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skyPhase"
    )
    val phase = if (motionScale > 0f) animated else 0.18f
    val stars = remember {
        val random = Random(20261212)
        List(76) {
            Star(
                x = random.nextFloat(),
                y = random.nextFloat() * 0.62f,
                radius = 0.6f + random.nextFloat() * 1.6f,
                phase = random.nextFloat() * 6.28f
            )
        }
    }
    val info = weatherInfo(code, isDay)
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(palette.top, palette.mid, palette.bottom),
                startY = 0f,
                endY = size.height
            )
        )
        // 主光晕：太阳 / 月亮 / 城市光
        val glowCenter = Offset(size.width * 0.72f, size.height * 0.18f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.glowA.copy(alpha = 0.32f), Color.Transparent),
                center = glowCenter,
                radius = size.minDimension * 0.62f
            ),
            radius = size.minDimension * 0.62f,
            center = glowCenter
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.glowB.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(size.width * 0.14f, size.height * 0.42f),
                radius = size.minDimension * 0.55f
            ),
            radius = size.minDimension * 0.55f,
            center = Offset(size.width * 0.14f, size.height * 0.42f)
        )
        if (!isDay) {
            stars.forEach { star ->
                val twinkle = 0.35f + 0.65f * abs(sin(phase * 2 * PI + star.phase)).toFloat()
                drawCircle(
                    color = Color.White.copy(alpha = 0.42f * twinkle),
                    radius = star.radius,
                    center = Offset(star.x * size.width, star.y * size.height)
                )
            }
            drawMoon(size, palette, phase)
        } else {
            drawSun(size, palette, phase)
        }
        if (info.kind in listOf(
                WeatherKind.CLOUDY,
                WeatherKind.OVERCAST,
                WeatherKind.PARTLY,
                WeatherKind.RAIN,
                WeatherKind.SHOWERS,
                WeatherKind.DRIZZLE,
                WeatherKind.SNOW,
                WeatherKind.SLEET,
                WeatherKind.THUNDER,
                WeatherKind.FOG
            )
        ) {
            drawClouds(size, palette, phase, info.kind)
        }
        when {
            info.isSnow -> drawSnow(size, palette, phase)
            info.isPrecip -> drawRain(size, palette, phase, info.kind)
        }
        if (info.kind == WeatherKind.THUNDER) {
            val flash = ((sin(phase * 2 * PI * 3.0).toFloat() + 1f) / 2f).pow(10) * 0.10f
            if (flash > 0.01f) {
                drawRect(Color(0xFFD9D1FF).copy(alpha = flash))
            }
        }
        if (info.kind == WeatherKind.FOG) {
            repeat(4) { i ->
                val y = size.height * (0.34f + i * 0.13f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette.cloud.copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(0f, y),
                    size = Size(size.width, size.height * 0.08f)
                )
            }
        }
        // 地平线微光，增加空间纵深
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, palette.horizon.copy(alpha = 0.22f)),
                startY = size.height * 0.62f,
                endY = size.height
            )
        )
        // 极轻的暗角，保证边缘文字可读
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.16f)),
                center = Offset(size.width * 0.5f, size.height * 0.4f),
                radius = size.maxDimension * 0.78f
            )
        )
    }
}

private fun DrawScope.drawSun(size: Size, palette: SkyPalette, phase: Float) {
    val center = Offset(size.width * 0.72f, size.height * 0.17f)
    val radius = size.minDimension * 0.055f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF4D8), Color(0xFFFFD18A)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
    val rayAlpha = 0.10f + 0.05f * sin(phase * 2 * PI).toFloat()
    repeat(7) { i ->
        val angle = i * (2 * PI / 7) + phase * 0.5
        val start = Offset(
            center.x + (radius * 1.8f * cos(angle)).toFloat(),
            center.y + (radius * 1.8f * sin(angle)).toFloat()
        )
        val end = Offset(
            center.x + (radius * 3.6f * cos(angle)).toFloat(),
            center.y + (radius * 3.6f * sin(angle)).toFloat()
        )
        drawLine(
            color = Color(0xFFFFE2B0).copy(alpha = rayAlpha),
            start = start,
            end = end,
            strokeWidth = radius * 0.45f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawMoon(size: Size, palette: SkyPalette, phase: Float) {
    val center = Offset(size.width * 0.74f, size.height * 0.15f)
    val radius = size.minDimension * 0.048f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFF7FBFF), Color(0xFFC5DDFF)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = palette.top.copy(alpha = 0.92f),
        radius = radius * 0.82f,
        center = Offset(center.x + radius * 0.50f, center.y - radius * 0.22f)
    )
}

private fun DrawScope.drawClouds(size: Size, palette: SkyPalette, phase: Float, kind: WeatherKind) {
    val alphaBoost = when (kind) {
        WeatherKind.OVERCAST -> 1.35f
        WeatherKind.THUNDER -> 1.45f
        WeatherKind.RAIN, WeatherKind.SHOWERS -> 1.28f
        WeatherKind.SNOW -> 1.15f
        else -> 1f
    }
    clouds.forEach { cloud ->
        val drift = ((cloud.x + phase * cloud.speed) % 1.36f) - 0.18f
        val cx = size.width * drift
        val cy = size.height * cloud.y
        val w = size.width * cloud.width
        val h = size.height * cloud.height
        drawSoftCloud(
            cx = cx,
            cy = cy,
            w = w,
            h = h,
            color = palette.cloud.copy(alpha = (cloud.alpha * alphaBoost).coerceAtMost(0.48f))
        )
    }
}

private fun DrawScope.drawSoftCloud(cx: Float, cy: Float, w: Float, h: Float, color: Color) {
    fun blob(x: Float, y: Float, r: Float) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = color.alpha * 0.70f), Color.Transparent),
                center = Offset(x, y),
                radius = r
            ),
            radius = r,
            center = Offset(x, y)
        )
    }
    blob(cx - w * 0.28f, cy, h * 0.62f)
    blob(cx, cy - h * 0.16f, h * 0.82f)
    blob(cx + w * 0.26f, cy + h * 0.02f, h * 0.56f)
    drawOval(
        color = color.copy(alpha = color.alpha * 0.55f),
        topLeft = Offset(cx - w * 0.5f, cy - h * 0.18f),
        size = Size(w, h * 0.52f)
    )
}

private fun DrawScope.drawRain(size: Size, palette: SkyPalette, phase: Float, kind: WeatherKind) {
    val count = when (kind) {
        WeatherKind.DRIZZLE -> 42
        WeatherKind.RAIN -> 76
        WeatherKind.SHOWERS -> 92
        WeatherKind.THUNDER -> 84
        else -> 50
    }
    val random = Random(91)
    repeat(count) { i ->
        val baseX = random.nextFloat()
        val baseY = random.nextFloat()
        val speed = 0.55f + random.nextFloat() * 0.8f
        val y = ((baseY + phase * speed * 1.8f) % 1.12f) * size.height - size.height * 0.06f
        val x = baseX * size.width + (sin(phase * 2 * PI + i.toFloat()) * size.width * 0.018f).toFloat()
        drawLine(
            color = Color(0xFFB9DCFF).copy(alpha = 0.18f + random.nextFloat() * 0.22f),
            start = Offset(x, y),
            end = Offset(x - size.width * 0.010f, y + size.height * 0.045f),
            strokeWidth = size.width * 0.0022f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSnow(size: Size, palette: SkyPalette, phase: Float) {
    val random = Random(37)
    repeat(58) { i ->
        val baseX = random.nextFloat()
        val baseY = random.nextFloat()
        val speed = 0.22f + random.nextFloat() * 0.42f
        val y = ((baseY + phase * speed) % 1.08f) * size.height - size.height * 0.04f
        val sway = (sin(phase * 2 * PI * 1.6f + i.toFloat()) * size.width * 0.018f).toFloat()
        val radius = size.width * (0.0012f + random.nextFloat() * 0.0022f)
        drawCircle(
            color = Color(0xFFF2FCFF).copy(alpha = 0.35f + random.nextFloat() * 0.45f),
            radius = radius,
            center = Offset(baseX * size.width + sway, y)
        )
    }
}
