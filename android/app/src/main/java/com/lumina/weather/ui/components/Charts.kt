package com.lumina.weather.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun TrendLineChart(
    values: List<Float?>,
    labels: List<String>,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val valid = values.filterNotNull()
    if (valid.size < 2) {
        EmptyChart("暂无数据", modifier)
        return
    }
    val minValue = (valid.minOrNull() ?: 0f) - 1.5f
    val maxValue = (valid.maxOrNull() ?: 1f) + 1.5f
    val span = (maxValue - minValue).coerceAtLeast(1f)
    var selected by remember(values) { mutableIntStateOf(values.indexOfLast { it != null }.coerceAtLeast(0)) }
    val progress = remember(values) { Animatable(0f) }
    LaunchedEffect(values) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(850))
    }
    val textColor = MaterialTheme.colorScheme.onBackground
    Box(modifier = modifier.fillMaxWidth().height(210.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(values) {
                    detectTapGestures { offset ->
                        selected = indexFor(offset.x, size.width.toFloat(), values.size)
                    }
                }
                .pointerInput(values) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            selected = indexFor(offset.x, size.width.toFloat(), values.size)
                        },
                        onDrag = { change, _ ->
                            selected = indexFor(change.position.x, size.width.toFloat(), values.size)
                        }
                    )
                }
        ) {
            val left = 8.dp.toPx()
            val right = size.width - 8.dp.toPx()
            val top = 30.dp.toPx()
            val bottom = size.height - 22.dp.toPx()
            val chartW = right - left
            val chartH = bottom - top
            if (chartW <= 0 || chartH <= 0) return@Canvas
            val stepX = chartW / (values.size - 1).coerceAtLeast(1)

            repeat(3) { i ->
                val y = top + chartH * i / 2f
                drawLine(
                    color = textColor.copy(alpha = 0.075f),
                    start = Offset(left, y),
                    end = Offset(right, y),
                    strokeWidth = 1f
                )
            }
            val points = values.mapIndexed { index, value ->
                val x = left + stepX * index
                val y = if (value == null) null else bottom - ((value - minValue) / span) * chartH
                Offset(x, y ?: bottom)
            }
            val path = Path()
            points.forEachIndexed { index, point ->
                if (values[index] == null) return@forEachIndexed
                if (index == 0 || values[index - 1] == null) {
                    path.moveTo(point.x, point.y)
                } else {
                    val prev = points[index - 1]
                    val midX = (prev.x + point.x) / 2f
                    path.cubicTo(midX, prev.y, midX, point.y, point.x, point.y)
                }
            }
            val measure = PathMeasure()
            measure.setPath(path, false)
            val total = measure.length
            val drawn = Path()
            if (total > 0f) {
                measure.getSegment(0f, total * progress.value.coerceIn(0f, 1f), drawn, true)
            }
            val area = Path().apply {
                addPath(drawn)
                lineTo(points.last().x, bottom)
                lineTo(points.first().x, bottom)
                close()
            }
            drawPath(
                area,
                brush = Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.015f)),
                    startY = top,
                    endY = bottom
                )
            )
            drawPath(
                drawn,
                brush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.70f), accent)),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
            // 选中点
            val selectedPoint = points.getOrNull(selected) ?: points.last()
            if (values.getOrNull(selected) != null) {
                drawLine(
                    color = accent.copy(alpha = 0.28f),
                    start = Offset(selectedPoint.x, top),
                    end = Offset(selectedPoint.x, bottom),
                    strokeWidth = 1f
                )
                drawCircle(accent.copy(alpha = 0.20f), 11.dp.toPx(), selectedPoint)
                drawCircle(accent, 4.dp.toPx(), selectedPoint)
                drawCircle(Color.White.copy(alpha = 0.92f), 1.8.dp.toPx(), selectedPoint)
            }
            // x 轴稀疏标签
            val labelStep = (values.size / 5).coerceAtLeast(1)
            labels.forEachIndexed { index, label ->
                if (index % labelStep != 0 && index != values.lastIndex) return@forEachIndexed
                // 文本由外层绘制，这里只画刻度
                drawLine(
                    color = textColor.copy(alpha = 0.10f),
                    start = Offset(left + stepX * index, bottom),
                    end = Offset(left + stepX * index, bottom + 3.dp.toPx()),
                    strokeWidth = 1f
                )
            }
        }
        val chosenValue = values.getOrNull(selected)
        if (chosenValue != null) {
            Text(
                text = "${String.format(java.util.Locale.US, "%.0f", chosenValue)}$unit  ·  ${labels.getOrNull(selected) ?: ""}",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.TopStart)
                    .padding(start = 8.dp, top = 2.dp)
            )
        }
    }
}

@Composable
fun PrecipBarChart(
    values: List<Float?>,
    labels: List<String>,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val valid = values.filterNotNull()
    if (valid.isEmpty()) {
        EmptyChart("暂无降水", modifier)
        return
    }
    val maxValue = max(valid.maxOrNull() ?: 1f, 0.5f)
    var selected by remember(values) { mutableIntStateOf(0) }
    val progress = remember(values) { Animatable(0f) }
    LaunchedEffect(values) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(750))
    }
    val textColor = MaterialTheme.colorScheme.onBackground
    Box(modifier = modifier.fillMaxWidth().height(210.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(values) {
                    detectTapGestures { offset -> selected = indexFor(offset.x, size.width.toFloat(), values.size) }
                }
                .pointerInput(values) {
                    detectDragGestures(
                        onDragStart = { offset -> selected = indexFor(offset.x, size.width.toFloat(), values.size) },
                        onDrag = { change, _ -> selected = indexFor(change.position.x, size.width.toFloat(), values.size) }
                    )
                }
        ) {
            val left = 8.dp.toPx()
            val right = size.width - 8.dp.toPx()
            val top = 26.dp.toPx()
            val bottom = size.height - 22.dp.toPx()
            val chartW = right - left
            val chartH = bottom - top
            val gap = chartW / values.size
            val barW = (gap * 0.48f).coerceAtMost(14.dp.toPx()).coerceAtLeast(3f)
            repeat(3) { i ->
                val y = top + chartH * i / 2f
                drawLine(
                    color = textColor.copy(alpha = 0.075f),
                    start = Offset(left, y),
                    end = Offset(right, y),
                    strokeWidth = 1f
                )
            }
            values.forEachIndexed { index, value ->
                val v = value ?: 0f
                val h = (v / maxValue).coerceIn(0f, 1f) * chartH * progress.value
                val x = left + gap * index + (gap - barW) / 2f
                if (h > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.92f), accent.copy(alpha = 0.32f)),
                            startY = bottom - h,
                            endY = bottom
                        ),
                        topLeft = Offset(x, bottom - h),
                        size = Size(barW, h),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f, barW / 2f)
                    )
                } else {
                    drawRoundRect(
                        color = textColor.copy(alpha = 0.08f),
                        topLeft = Offset(x, bottom - 2f),
                        size = Size(barW, 2f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
            val selectedValue = values.getOrNull(selected)
            if (selectedValue != null) {
                val x = left + gap * selected + gap / 2f
                drawLine(
                    color = accent.copy(alpha = 0.28f),
                    start = Offset(x, top),
                    end = Offset(x, bottom),
                    strokeWidth = 1f
                )
            }
        }
        val selectedValue = values.getOrNull(selected)
        if (selectedValue != null) {
            Text(
                text = "${String.format(java.util.Locale.US, "%.1f", selectedValue)}$unit  ·  ${labels.getOrNull(selected) ?: ""}",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.TopStart)
                    .padding(start = 8.dp, top = 2.dp)
            )
        }
    }
}

@Composable
private fun EmptyChart(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Text(text, fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.36f))
    }
}

private fun indexFor(x: Float, width: Float, count: Int): Int {
    if (count <= 1 || width <= 0f) return 0
    val left = width * 0.02f
    val usable = width * 0.96f
    return (((x - left) / usable) * (count - 1)).toInt().coerceIn(0, count - 1)
}

@Composable
fun ChartXLabels(labels: List<String>, modifier: Modifier = Modifier) {
    val textColor = MaterialTheme.colorScheme.onBackground
    androidx.compose.foundation.layout.Row(modifier = modifier.fillMaxWidth()) {
        labels.forEachIndexed { index, label ->
            if (index % (labels.size / 5).coerceAtLeast(1) == 0 || index == labels.lastIndex) {
                Text(
                    text = label,
                    fontSize = 8.sp,
                    color = textColor.copy(alpha = 0.36f),
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Start
                )
            } else {
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        }
    }
}
