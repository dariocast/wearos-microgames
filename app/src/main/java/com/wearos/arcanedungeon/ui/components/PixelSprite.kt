package com.wearos.arcanedungeon.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.wearos.arcanedungeon.domain.model.AscensionRank
import com.wearos.arcanedungeon.domain.model.MagicSchool
import com.wearos.arcanedungeon.ui.theme.ArcaneColors
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Maps a [MagicSchool] to its bundled 16x16 pixel-art icon asset name.
 */
fun schoolIconFileName(school: MagicSchool): String = when (school) {
    MagicSchool.FLAME -> "school_flame.png"
    MagicSchool.FROST -> "school_frost.png"
    MagicSchool.NATURE -> "school_nature.png"
    MagicSchool.STORM -> "school_storm.png"
    MagicSchool.SHADOW -> "school_shadow.png"
}

/**
 * Renders a crisp 16x16 pixel-art HUD/school icon using [FilterQuality.None].
 */
@Composable
fun PixelIcon(
    bitmap: ImageBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val semanticModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }
    Canvas(modifier = semanticModifier) {
        val side = min(size.width, size.height).roundToInt().coerceAtLeast(1)
        val left = ((size.width - side) / 2f).roundToInt()
        val top = ((size.height - side) / 2f).roundToInt()
        drawImage(
            image = bitmap,
            dstOffset = IntOffset(left, top),
            dstSize = IntSize(side, side),
            filterQuality = FilterQuality.None,
        )
    }
}

/**
 * Renders a pixel-art character sprite strictly via nearest-neighbor sampling ([FilterQuality.None]),
 * adding a lightweight pixel-stepped elemental/runic aura for ADEPT and ARCHMAGE ranks.
 */
@Composable
fun PixelSprite(
    bitmap: ImageBitmap,
    rank: AscensionRank,
    school: MagicSchool,
    modifier: Modifier = Modifier,
    offsetX: Float = 0f,
    scale: Float = 1f,
    hitFlashColor: Color? = null,
) {
    val schoolColor = ArcaneColors.schoolColor(school)
    val animStepState = if (rank != AscensionRank.NOVICE) {
        val transition = rememberInfiniteTransition(label = "rankAura")
        val phase = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "auraStep",
        )
        remember(phase) {
            derivedStateOf { (phase.value * 4f).toInt().coerceIn(0, 3) }
        }
    } else {
        null
    }
    val hitFlashFilter = remember(hitFlashColor) {
        hitFlashColor?.let { ColorFilter.tint(it.copy(alpha = 0.65f), BlendMode.SrcAtop) }
    }

    Canvas(modifier = modifier) {
        val canvasSide = min(size.width, size.height)
        if (canvasSide <= 0f) return@Canvas

        // Leave a small perimeter margin for R2/R3 pixel aura when ascended.
        val spriteRatio = when (rank) {
            AscensionRank.NOVICE -> 1.0f
            AscensionRank.ADEPT -> 0.86f
            AscensionRank.ARCHMAGE -> 0.82f
        }
        val spriteSide = (canvasSide * spriteRatio).roundToInt().coerceAtLeast(1)
        val left = ((size.width - spriteSide) / 2f).roundToInt()
        val top = ((size.height - spriteSide) / 2f).roundToInt()

        withTransform({
            translate(left = offsetX, top = 0f)
            scale(scaleX = scale, scaleY = scale, pivot = center)
        }) {
            if (animStepState != null && (rank == AscensionRank.ADEPT || rank == AscensionRank.ARCHMAGE)) {
                drawPixelAura(
                    rank = rank,
                    schoolColor = schoolColor,
                    canvasSide = canvasSide,
                    step = animStepState.value,
                )
            }

            drawImage(
                image = bitmap,
                dstOffset = IntOffset(left, top),
                dstSize = IntSize(spriteSide, spriteSide),
                colorFilter = hitFlashFilter,
                filterQuality = FilterQuality.None,
            )
        }
    }
}

private fun DrawScope.drawPixelAura(
    rank: AscensionRank,
    schoolColor: Color,
    canvasSide: Float,
    step: Int,
) {
    val px = (canvasSide / 24f).coerceAtLeast(2f)
    val originX = (size.width - canvasSide) / 2f
    val originY = (size.height - canvasSide) / 2f
    val maxX = originX + canvasSide - px
    val maxY = originY + canvasSide - px
    val midX = originX + (canvasSide - px) / 2f
    val midY = originY + (canvasSide - px) / 2f

    // Pixel-stepped corner brackets for R2+
    val bracketColor = schoolColor.copy(alpha = 0.78f)
    drawCornerBrackets(originX, originY, maxX, maxY, px, bracketColor)

    // 4 orbiting pixel sparks stepped around the perimeter
    val shift = step * px * 2f
    val sparkSize = Size(px, px)
    val sparkColor = schoolColor.copy(alpha = 0.95f)
    drawRect(sparkColor, Offset((originX + px * 3f + shift).coerceAtMost(maxX - px), originY), sparkSize)
    drawRect(sparkColor, Offset(maxX, (originY + px * 3f + shift).coerceAtMost(maxY - px)), sparkSize)
    drawRect(sparkColor, Offset((maxX - px * 3f - shift).coerceAtLeast(originX + px), maxY), sparkSize)
    drawRect(sparkColor, Offset(originX, (maxY - px * 3f - shift).coerceAtLeast(originY + px)), sparkSize)

    if (rank == AscensionRank.ARCHMAGE) {
        // Double runic aura: inner school diamonds + outer gold cardinal sparks
        val gold = ArcaneColors.GoldAccent.copy(alpha = 0.92f)
        val pulseOffset = if (step % 2 == 0) 0f else px
        drawRect(gold, Offset(midX, originY - pulseOffset * 0.5f), Size(px, px))
        drawRect(gold, Offset(midX, maxY + pulseOffset * 0.5f), Size(px, px))
        drawRect(gold, Offset(originX - pulseOffset * 0.5f, midY), Size(px, px))
        drawRect(gold, Offset(maxX + pulseOffset * 0.5f, midY), Size(px, px))

        // Inner runic corner pips
        val innerColor = schoolColor.copy(alpha = 0.65f)
        val inset = px * 2f
        drawRect(innerColor, Offset(originX + inset, originY + inset), sparkSize)
        drawRect(innerColor, Offset(maxX - inset, originY + inset), sparkSize)
        drawRect(innerColor, Offset(originX + inset, maxY - inset), sparkSize)
        drawRect(innerColor, Offset(maxX - inset, maxY - inset), sparkSize)
    }
}

private fun DrawScope.drawCornerBrackets(
    originX: Float,
    originY: Float,
    maxX: Float,
    maxY: Float,
    px: Float,
    color: Color,
) {
    val unit = Size(px, px)
    // Top-left
    drawRect(color, Offset(originX + px, originY + px), unit)
    drawRect(color, Offset(originX + px * 2f, originY + px), unit)
    drawRect(color, Offset(originX + px, originY + px * 2f), unit)
    // Top-right
    drawRect(color, Offset(maxX - px, originY + px), unit)
    drawRect(color, Offset(maxX - px * 2f, originY + px), unit)
    drawRect(color, Offset(maxX - px, originY + px * 2f), unit)
    // Bottom-left
    drawRect(color, Offset(originX + px, maxY - px), unit)
    drawRect(color, Offset(originX + px * 2f, maxY - px), unit)
    drawRect(color, Offset(originX + px, maxY - px * 2f), unit)
    // Bottom-right
    drawRect(color, Offset(maxX - px, maxY - px), unit)
    drawRect(color, Offset(maxX - px * 2f, maxY - px), unit)
    drawRect(color, Offset(maxX - px, maxY - px * 2f), unit)
}
