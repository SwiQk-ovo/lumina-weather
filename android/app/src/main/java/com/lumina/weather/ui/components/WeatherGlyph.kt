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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.lumina.weather.core.model.WeatherKind
import com.lumina.weather.core.model.weatherInfo
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun WeatherGlyph(
    code: Int,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    tint: Color = Color.White
) {
    val phase = if (animated) {
        val transition = rememberInfiniteTransition(label = "glyph")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "glyphPhase"
        )
        value
    } else {
        0f
    }
    Canvas(modifier = modifier) {
        drawGlyph(code, isDay, phase, tint)
    }
}

private fun DrawScope.drawGlyph(code: Int, isDay: Boolean, phase: Float, tint: Color) {
    val kind = weatherInfo(code, isDay).kind
    val w = size.width
    val h = size.height
    val sunCenter = Offset(w * 0.63f, h * 0.33f)
    val sunRadius = w * 0.17f
    when (kind) {
        WeatherKind.CLEAR -> {
            if (isDay) drawSun(sunCenter, sunRadius, phase, tint)
            else drawMoon(sunCenter, sunRadius * 1.1f, tint)
        }
        WeatherKind.PARTLY -> {
            if (isDay) drawSun(sunCenter, sunRadius * 0.86f, phase, tint)
            else drawMoon(sunCenter, sunRadius * 0.9f, tint)
            drawCloud(w * 0.40f, h * 0.62f, w * 0.60f, h * 0.30f, tint, 0f)
        }
        WeatherKind.CLOUDY, WeatherKind.OVERCAST -> {
            drawCloud(w * 0.50f, h * 0.54f, w * 0.76f, h * 0.34f, tint, 0f)
            if (kind == WeatherKind.OVERCAST) {
                drawCloud(w * 0.42f, h * 0.66f, w * 0.48f, h * 0.22f, tint.copy(alpha = 0.55f), 0f)
            }
        }
        WeatherKind.FOG -> {
            drawCloud(w * 0.50f, h * 0.44f, w * 0.70f, h * 0.28f, tint, 0f)
            repeat(3) { i ->
                val y = h * (0.60f + i * 0.10f)
                drawLine(
                    color = tint.copy(alpha = 0.34f - i * 0.06f),
                    start = Offset(w * 0.20f, y),
                    end = Offset(w * 0.80f, y),
                    strokeWidth = h * 0.035f,
                    cap = StrokeCap.Round
                )
            }
        }
        WeatherKind.DRIZZLE, WeatherKind.RAIN, WeatherKind.SHOWERS -> {
            drawCloud(w * 0.50f, h * 0.42f, w * 0.72f, h * 0.30f, tint, 0f)
            val drops = if (kind == WeatherKind.DRIZZLE) 3 else 4
            repeat(drops) { i ->
                val x = w * (0.32f + i * 0.13f)
                val startY = h * (0.58f + 0.04f * sin(phase * 2 * PI + i).toFloat())
                drawLine(
                    color = Color(0xFF9DD9FF).copy(alpha = 0.85f),
                    start = Offset(x, startY),
                    end = Offset(x - w * 0.03f, startY + h * 0.18f),
                    strokeWidth = w * 0.025f,
                    cap = StrokeCap.Round
                )
            }
        }
        WeatherKind.SLEET, WeatherKind.SNOW -> {
            drawCloud(w * 0.50f, h * 0.42f, w * 0.72f, h * 0.30f, tint, 0f)
            repeat(4) { i ->
                val x = w * (0.31f + i * 0.13f)
                val y = h * (0.66f + 0.05f * sin(phase * 2 * PI + i * 1.7).toFloat())
                drawCircle(Color(0xFFE6FAFF).copy(alpha = 0.92f), w * 0.026f, Offset(x, y))
            }
        }
        WeatherKind.THUNDER -> {
            drawCloud(w * 0.50f, h * 0.40f, w * 0.74f, h * 0.30f, tint, 0f)
            val path = Path().apply {
                moveTo(w * 0.52f, h * 0.54f)
                lineTo(w * 0.44f, h * 0.72f)
                lineTo(w * 0.53f, h * 0.70f)
                lineTo(w * 0.47f, h * 0.90f)
                lineTo(w * 0.63f, h * 0.65f)
                lineTo(w * 0.54f, h * 0.67f)
                lineTo(w * 0.60f, h * 0.54f)
                close()
            }
            drawPath(path, Color(0xFFFFD86B))
        }
    }
}

private fun DrawScope.drawSun(center: Offset, radius: Float, phase: Float, tint: Color) {
    val rayAlpha = 0.55f + 0.20f * sin(phase * 2 * PI).toFloat()
    repeat(8) { i ->
        val angle = (i * 45.0 + phase * 18.0) * PI / 180.0
        val start = Offset(
            center.x + (radius * 1.35f * kotlin.math.cos(angle)).toFloat(),
            center.y + (radius * 1.35f * kotlin.math.sin(angle)).toFloat()
        )
        val end = Offset(
            center.x + (radius * 1.75f * kotlin.math.cos(angle)).toFloat(),
            center.y + (radius * 1.75f * kotlin.math.sin(angle)).toFloat()
        )
        drawLine(
            color = tint.copy(alpha = rayAlpha),
            start = start,
            end = end,
            strokeWidth = radius * 0.12f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(
        brush = androidx.compose.ui.graphics.Brush.radialGradient(
            colors = listOf(Color(0xFFFFF3D0), Color(0xFFFFD18A)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawMoon(center: Offset, radius: Float, tint: Color) {
    drawCircle(
        brush = androidx.compose.ui.graphics.Brush.radialGradient(
            colors = listOf(Color(0xFFF4FAFF), Color(0xFFBFD8FF)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color(0xFF0A1522).copy(alpha = 0.92f),
        radius = radius * 0.86f,
        center = Offset(center.x + radius * 0.42f, center.y - radius * 0.28f)
    )
}

private fun DrawScope.drawCloud(cx: Float, cy: Float, w: Float, h: Float, tint: Color, alpha: Float) {
    val c = tint.copy(alpha = if (alpha == 0f) 0.88f else alpha)
    drawOval(
        color = c,
        topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
        size = Size(w, h)
    )
    drawCircle(c, h * 0.62f, Offset(cx - w * 0.24f, cy - h * 0.30f))
    drawCircle(c, h * 0.78f, Offset(cx + w * 0.02f, cy - h * 0.42f))
    drawCircle(c, h * 0.52f, Offset(cx + w * 0.28f, cy - h * 0.18f))
}
