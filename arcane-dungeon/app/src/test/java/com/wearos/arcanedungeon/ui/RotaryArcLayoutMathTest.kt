package com.wearos.arcanedungeon.ui

import com.wearos.arcanedungeon.ui.components.computeRotaryArcMetrics
import kotlin.math.hypot
import org.junit.Assert.assertTrue
import org.junit.Test

class RotaryArcLayoutMathTest {

    private val roundDiametersDp = listOf(192f, 200f, 213f, 227f, 240f)

    @Test
    fun allActionButtonsStayInsideRoundBezelWithSafeClearance() {
        for (diameter in roundDiametersDp) {
            val metrics = computeRotaryArcMetrics(diameter)
            val screenRadius = diameter / 2f
            val screenBottomPadding = if (diameter < 210f) 6f else 8f
            val buttonRadius = metrics.buttonSizeDp / 2f
            val totalRowWidth = 4f * metrics.buttonSizeDp + 3f * metrics.itemSpacingDp

            for (index in 0..3) {
                val centerFromRowLeft =
                    index * (metrics.buttonSizeDp + metrics.itemSpacingDp) + buttonRadius
                val dx = centerFromRowLeft - (totalRowWidth / 2f)
                val lift = if (index == 0 || index == 3) metrics.outerLiftDp else 0f
                val bottomFromScreenBottom =
                    screenBottomPadding + metrics.rowBottomPaddingDp + lift
                val dy = screenRadius - (bottomFromScreenBottom + buttonRadius)

                val clearance = screenRadius - (hypot(dx, dy) + buttonRadius)
                assertTrue(
                    "Button $index on ${diameter}dp watch needs >= 5dp clearance, got ${clearance}dp",
                    clearance >= 5f,
                )
            }
        }
    }

    @Test
    fun innerBadgesStayInsideRoundBezel() {
        val worstCaseBadgeHalfWidth = 12f
        val worstCaseBadgeProtrusionBelowButton = 2f

        for (diameter in roundDiametersDp) {
            val metrics = computeRotaryArcMetrics(diameter)
            val screenRadius = diameter / 2f
            val screenBottomPadding = if (diameter < 210f) 6f else 8f
            val buttonRadius = metrics.buttonSizeDp / 2f
            val totalRowWidth = 4f * metrics.buttonSizeDp + 3f * metrics.itemSpacingDp

            for (index in 1..2) {
                val centerFromRowLeft =
                    index * (metrics.buttonSizeDp + metrics.itemSpacingDp) + buttonRadius
                val dx = centerFromRowLeft - (totalRowWidth / 2f)
                val bottomFromScreenBottom = screenBottomPadding + metrics.rowBottomPaddingDp
                val badgeBottomY =
                    screenRadius - (bottomFromScreenBottom - worstCaseBadgeProtrusionBelowButton)
                val outerCornerX = kotlin.math.abs(dx) + worstCaseBadgeHalfWidth
                val clearance = screenRadius - hypot(outerCornerX, badgeBottomY)
                assertTrue(
                    "Badge $index on ${diameter}dp watch needs >= 4dp clearance, got ${clearance}dp",
                    clearance >= 4f,
                )
            }
        }
    }

    @Test
    fun containerHeightAccommodatesLiftedOuterButtons() {
        for (diameter in roundDiametersDp) {
            val metrics = computeRotaryArcMetrics(diameter)
            val requiredHeight =
                metrics.buttonSizeDp + metrics.outerLiftDp + metrics.rowBottomPaddingDp
            assertTrue(
                "Container height ${metrics.containerHeightDp}dp must cover required ${requiredHeight}dp on ${diameter}dp",
                metrics.containerHeightDp >= requiredHeight,
            )
        }
    }
}
