package com.wearos.arcanedungeon.ui.components

import com.wearos.arcanedungeon.domain.GameBalance

/**
 * Accumulates sub-threshold Wear OS rotary scroll deltas into discrete, clamped menu detents.
 */
class RotaryAccumulator(
    private val itemCount: Int = 4,
    private val thresholdPx: Float = GameBalance.ROTARY_PIXELS_PER_DETENT,
) {
    private var accumulatedPx: Float = 0f

    init {
        require(itemCount > 0) { "itemCount must be positive" }
        require(thresholdPx > 0f) { "thresholdPx must be positive" }
    }

    fun onDelta(deltaPx: Float, currentIndex: Int): Int {
        val safeCurrent = Math.floorMod(currentIndex, itemCount)
        if (!deltaPx.isFinite() || deltaPx == 0f) {
            return safeCurrent
        }

        accumulatedPx += deltaPx
        val rawSteps = (accumulatedPx / thresholdPx).toInt()
        if (rawSteps == 0) {
            return safeCurrent
        }

        val clampedSteps = rawSteps.coerceIn(-1, 1)
        accumulatedPx = if (rawSteps == clampedSteps) {
            accumulatedPx - clampedSteps * thresholdPx
        } else {
            // Discard excess burst energy so a fast flick advances one detent without ghost-spinning.
            0f
        }
        return Math.floorMod(safeCurrent + clampedSteps, itemCount)
    }

    fun reset() {
        accumulatedPx = 0f
    }
}
