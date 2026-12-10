package com.wearos.arcanedungeon.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.wearos.arcanedungeon.ui.theme.ArcaneColors

/**
 * Crisp OLED pixel-framed health bar with animated damage drain.
 */
@Composable
fun HpBar(
    current: Int,
    max: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val safeMax = max.coerceAtLeast(1)
    val clampedCurrent = current.coerceIn(0, safeMax)
    val targetFraction = clampedCurrent.toFloat() / safeMax.toFloat()
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 220),
        label = "hpFill",
    )

    Canvas(modifier = modifier.height(9.dp)) {
        val borderStroke = 1.dp.toPx()
        val inset = borderStroke
        val innerWidth = (size.width - inset * 2f).coerceAtLeast(0f)
        val innerHeight = (size.height - inset * 2f).coerceAtLeast(0f)

        // OLED dark track
        drawRect(
            color = ArcaneColors.SurfaceDark,
            topLeft = Offset(inset, inset),
            size = Size(innerWidth, innerHeight),
        )

        // Health fill + crisp 16-bit top highlight strip
        val fillWidth = (innerWidth * animatedFraction.coerceIn(0f, 1f))
        if (fillWidth > 0.5f && innerHeight > 0f) {
            drawRect(
                color = accentColor,
                topLeft = Offset(inset, inset),
                size = Size(fillWidth, innerHeight),
            )
            val highlightHeight = (innerHeight * 0.30f).coerceAtLeast(1f)
            drawRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(inset, inset),
                size = Size(fillWidth, highlightHeight),
            )
        }

        // Subtle pixel border
        drawRect(
            color = ArcaneColors.BorderSubtle,
            topLeft = Offset(borderStroke / 2f, borderStroke / 2f),
            size = Size(
                (size.width - borderStroke).coerceAtLeast(0f),
                (size.height - borderStroke).coerceAtLeast(0f),
            ),
            style = Stroke(width = borderStroke),
        )
    }
}

/**
 * Compact 3.dp OLED experience progress bar rendered beneath the active fighter's HP bar.
 */
@Composable
fun XpBar(
    fraction: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 260),
        label = "xpFill",
    )

    Canvas(modifier = modifier.height(3.dp)) {
        drawRect(color = ArcaneColors.SurfaceDark)
        val fillWidth = size.width * animatedFraction
        if (fillWidth > 0.5f) {
            drawRect(
                color = accentColor,
                size = Size(fillWidth, size.height),
            )
        }
    }
}
