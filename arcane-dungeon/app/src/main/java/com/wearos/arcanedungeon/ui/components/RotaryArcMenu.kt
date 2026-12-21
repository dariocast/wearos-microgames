package com.wearos.arcanedungeon.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.wear.compose.material3.Text
import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.ui.haptics.LocalWearHaptics
import com.wearos.arcanedungeon.ui.haptics.WearHapticsController
import com.wearos.arcanedungeon.ui.theme.ArcaneColors
import kotlin.math.roundToInt

private data class ArcActionSlot(
    val index: Int,
    val label: String,
    val iconFileName: String,
    val enabled: Boolean,
    val badgeText: String? = null,
    val badgeColor: Color = ArcaneColors.TextMuted,
)

internal data class RotaryArcMetrics(
    val buttonSizeDp: Float,
    val iconSizeDp: Float,
    val itemSpacingDp: Float,
    val outerLiftDp: Float,
    val rowBottomPaddingDp: Float,
    val containerHeightDp: Float,
)

internal fun computeRotaryArcMetrics(maxWidthDp: Float): RotaryArcMetrics =
    if (maxWidthDp < 210f) {
        RotaryArcMetrics(
            buttonSizeDp = 28f,
            iconSizeDp = 17f,
            itemSpacingDp = 5f,
            outerLiftDp = 15f,
            rowBottomPaddingDp = 6f,
            containerHeightDp = 49f,
        )
    } else {
        RotaryArcMetrics(
            buttonSizeDp = 32f,
            iconSizeDp = 19f,
            itemSpacingDp = 6f,
            outerLiftDp = 18f,
            rowBottomPaddingDp = 7f,
            containerHeightDp = 57f,
        )
    }

/**
 * Bottom curved rotary-crown action arc for Wear OS battle controls.
 *
 * Supports physical crown rotation (with sub-threshold accumulation & haptic ticks)
 * as well as direct tap (selects if unselected; confirms if already selected and enabled).
 */
@Composable
fun RotaryArcMenu(
    selectedIndex: Int,
    specialCharges: Int,
    runes: Int,
    isBossBlockedForSeal: Boolean,
    onSelectIndex: (Int) -> Unit,
    onConfirmIndex: (Int) -> Unit,
    iconProvider: (String) -> ImageBitmap,
    modifier: Modifier = Modifier,
    haptics: WearHapticsController? = LocalWearHaptics.current,
) {
    val context = LocalContext.current
    val resolvedHaptics = haptics ?: remember(context) { WearHapticsController(context) }
    val accumulator = remember { RotaryAccumulator(itemCount = ACTION_COUNT) }
    val focusRequester = remember { FocusRequester() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelectIndex)

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                runCatching { focusRequester.requestFocus() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val clampedSpecial = specialCharges.coerceIn(0, GameBalance.MAX_SPECIAL_CHARGES)
    val specialReady = clampedSpecial >= GameBalance.MAX_SPECIAL_CHARGES
    val sealEnabled = runes > 0 && !isBossBlockedForSeal
    val sealBadge = when {
        isBossBlockedForSeal -> ">30%"
        runes <= 0 -> "0"
        else -> runes.toString()
    }
    val sealBadgeColor = when {
        isBossBlockedForSeal -> ArcaneColors.DangerRed
        runes <= 0 -> ArcaneColors.TextMuted
        else -> ArcaneColors.Frost
    }

    val actions = listOf(
        ArcActionSlot(
            index = 0,
            label = "Attacca",
            iconFileName = "action_attack.png",
            enabled = true,
        ),
        ArcActionSlot(
            index = 1,
            label = "Speciale",
            iconFileName = "action_special.png",
            enabled = specialReady,
            badgeText = if (specialReady) null else "$clampedSpecial/${GameBalance.MAX_SPECIAL_CHARGES}",
            badgeColor = ArcaneColors.GoldAccent,
        ),
        ArcActionSlot(
            index = 2,
            label = "Sigillo",
            iconFileName = "action_seal.png",
            enabled = sealEnabled,
            badgeText = sealBadge,
            badgeColor = sealBadgeColor,
        ),
        ArcActionSlot(
            index = 3,
            label = "Squadra",
            iconFileName = "action_party.png",
            enabled = true,
        ),
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .onRotaryScrollEvent { event ->
                val nextIndex = accumulator.onDelta(event.verticalScrollPixels, currentSelected)
                if (nextIndex != currentSelected) {
                    resolvedHaptics.tickDetent()
                    currentOnSelect(nextIndex)
                }
                true
            }
            .focusRequester(focusRequester)
            .focusable(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val metrics = computeRotaryArcMetrics(maxWidth.value)
        val buttonSize = metrics.buttonSizeDp.dp
        val iconSize = metrics.iconSizeDp.dp
        val itemSpacing = metrics.itemSpacingDp.dp
        val outerLift = metrics.outerLiftDp.dp
        val rowBottomPadding = metrics.rowBottomPaddingDp.dp
        val containerHeight = metrics.containerHeightDp.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(containerHeight),
            contentAlignment = Alignment.BottomCenter,
        ) {
            // Subtle curved arc guide along the bottom watch bezel
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .padding(bottom = rowBottomPadding)
                    .align(Alignment.BottomCenter),
            ) {
                val arcPath = Path().apply {
                    moveTo(size.width * 0.24f, size.height * 0.14f)
                    quadraticTo(
                        size.width * 0.50f,
                        size.height * 0.74f,
                        size.width * 0.76f,
                        size.height * 0.14f,
                    )
                }
                drawPath(
                    path = arcPath,
                    color = ArcaneColors.BorderSubtle.copy(alpha = 0.8f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            Row(
                modifier = Modifier.padding(bottom = rowBottomPadding),
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                verticalAlignment = Alignment.Bottom,
            ) {
                actions.forEach { slot ->
                    val isSelected = slot.index == currentSelected
                    val yOffset = if (slot.index == 0 || slot.index == 3) -outerLift else 0.dp
                    ArcActionButton(
                        slot = slot,
                        isSelected = isSelected,
                        icon = iconProvider(slot.iconFileName),
                        iconSize = iconSize,
                        modifier = Modifier
                            .offset(y = yOffset)
                            .size(buttonSize),
                        onClick = {
                            if (!isSelected) {
                                accumulator.reset()
                                resolvedHaptics.tickDetent()
                                onSelectIndex(slot.index)
                            } else if (slot.enabled) {
                                onConfirmIndex(slot.index)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArcActionButton(
    slot: ArcActionSlot,
    isSelected: Boolean,
    icon: ImageBitmap,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = when {
        isSelected && slot.enabled -> ArcaneColors.GoldAccent
        isSelected -> ArcaneColors.TextMuted
        else -> ArcaneColors.BorderSubtle
    }
    val containerColor = if (isSelected) {
        ArcaneColors.SurfaceElevated
    } else {
        ArcaneColors.SurfaceDark
    }
    val contentAlpha = when {
        slot.enabled -> 1.0f
        isSelected -> 0.58f
        else -> 0.38f
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .background(containerColor, CircleShape)
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = borderColor,
                    shape = CircleShape,
                )
                .clickable(
                    role = Role.Button,
                    onClickLabel = slot.label,
                    onClick = onClick,
                )
                .semantics {
                    contentDescription = if (slot.badgeText != null) {
                        "${slot.label} ${slot.badgeText}"
                    } else {
                        slot.label
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .size(iconSize)
                    .alpha(contentAlpha),
            ) {
                val iconSide = size.minDimension.roundToInt().coerceAtLeast(1)
                val left = ((size.width - iconSide) / 2f).roundToInt()
                val top = ((size.height - iconSide) / 2f).roundToInt()
                drawImage(
                    image = icon,
                    dstOffset = IntOffset(left, top),
                    dstSize = IntSize(iconSide, iconSide),
                    filterQuality = FilterQuality.None,
                )
            }
        }

        if (slot.badgeText != null) {
            Text(
                text = slot.badgeText,
                color = slot.badgeColor,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 8.sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 1.dp)
                    .wrapContentWidth(unbounded = true)
                    .background(
                        color = ArcaneColors.OledBlack.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(4.dp),
                    )
                    .padding(horizontal = 3.dp),
            )
        }
    }
}

private const val ACTION_COUNT = 4
