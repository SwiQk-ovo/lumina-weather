package com.lumina.weather.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.sin

data class GlassStyle(
    val enabled: Boolean = true,
    val tintAlpha: Float = 0.14f,
    val borderAlpha: Float = 0.30f,
    val blurRadiusDp: Float = 20f,
    val isDark: Boolean = true
)

val LocalGlassStyle = staticCompositionLocalOf { GlassStyle() }

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    tint: Color? = null,
    borderWidth: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassStyle.current
    val dark = glass.isDark
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "glassPress"
    )
    val phase by rememberInfiniteTransition(label = "glassSheen").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(11_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheenPhase"
    )
    val top = tint ?: Color.White.copy(alpha = if (dark) glass.tintAlpha else glass.tintAlpha + 0.06f)
    val bottom = tint?.copy(alpha = (tint.alpha * 0.55f).coerceAtLeast(0.04f))
        ?: Color.White.copy(alpha = if (dark) glass.tintAlpha * 0.45f else glass.tintAlpha * 0.35f)
    val border = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = glass.borderAlpha),
            Color.White.copy(alpha = glass.borderAlpha * 0.20f),
            Color.White.copy(alpha = glass.borderAlpha * 0.55f)
        )
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (dark) 18.dp else 20.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (dark) 0.28f else 0.10f),
                spotColor = Color.Black.copy(alpha = if (dark) 0.24f else 0.08f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (glass.enabled) listOf(top, bottom)
                    else listOf(
                        (if (dark) Color(0xFF162535) else Color(0xFFF8FCFC)).copy(alpha = 0.96f),
                        (if (dark) Color(0xFF0E1925) else Color(0xFFEAF3F4)).copy(alpha = 0.96f)
                    )
                )
            )
            .drawWithContentCompat(phase, glass.enabled)
            .border(borderWidth, border, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null
                    ) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else Modifier
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * 在玻璃表面画一条很淡、很慢的高光扫过，增加“液态”感。
 * 不使用 RenderEffect，兼容 API 26；真正的模糊来自背景本身的柔和光斑 + 半透明叠层。
 */
private fun Modifier.drawWithContentCompat(phase: Float, enabled: Boolean): Modifier =
    this.then(
        Modifier.graphicsLayer {
            // 占位，保持 API 26 可用
        }
    ).then(
        Modifier.drawWithContent {
            drawContent()
            if (enabled) {
                val x = size.width * (phase * 1.35f - 0.25f)
                val band = size.width * 0.42f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.055f),
                            Color.White.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        start = Offset(x - band, -size.height * 0.15f),
                        end = Offset(x + band, size.height * 1.15f)
                    ),
                    blendMode = BlendMode.Screen
                )
            }
        }
    )

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 600f),
        label = "iconPress"
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (LocalGlassStyle.current.isDark) 0.085f else 0.44f))
            .border(1.dp, Color.White.copy(alpha = if (LocalGlassStyle.current.isDark) 0.22f else 0.62f), CircleShape)
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.86f),
            modifier = Modifier.size(size * 0.46f)
        )
    }
}

@Composable
fun GlassPill(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null
) {
    val glass = LocalGlassStyle.current
    val accent = MaterialTheme.colorScheme.primary
    val bg = if (selected) {
        Brush.horizontalGradient(listOf(accent.copy(alpha = 0.90f), accent.copy(alpha = 0.55f)))
    } else {
        Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = if (glass.isDark) 0.10f else 0.48f),
                Color.White.copy(alpha = if (glass.isDark) 0.05f else 0.28f)
            )
        )
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(
                1.dp,
                if (selected) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = glass.borderAlpha * 0.8f),
                CircleShape
            )
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                ) else Modifier
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp)
        ) {
            leading?.invoke()
            Text(
                text = text,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    androidx.compose.foundation.layout.Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
fun ProvideGlassEnabled(enabled: Boolean, content: @Composable () -> Unit) {
    val current = LocalGlassStyle.current
    CompositionLocalProvider(LocalGlassStyle provides current.copy(enabled = enabled), content = content)
}
