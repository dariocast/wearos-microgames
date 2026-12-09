package com.wearos.arcanedungeon.ui

import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.ui.components.RotaryAccumulator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RotaryAccumulatorTest {

    @Test
    fun accumulatesSubThresholdDeltasAndCarriesRemainder() {
        val accumulator = RotaryAccumulator(
            itemCount = 4,
            thresholdPx = GameBalance.ROTARY_PIXELS_PER_DETENT,
        )

        var index = 0
        index = accumulator.onDelta(15f, index)
        assertEquals(0, index)

        index = accumulator.onDelta(15f, index)
        assertEquals(0, index)

        // 15 + 15 + 20 = 50 >= 48 -> steps +1 and carries 2f remainder
        index = accumulator.onDelta(20f, index)
        assertEquals(1, index)

        // 2f carried + 45f = 47f < 48f -> stays at 1
        index = accumulator.onDelta(45f, index)
        assertEquals(1, index)

        // 47f + 1f = 48f -> steps +1 to 2 with 0f remainder
        index = accumulator.onDelta(1f, index)
        assertEquals(2, index)
    }

    @Test
    fun negativeDeltasWrapCleanlyFromZeroToLastIndex() {
        val accumulator = RotaryAccumulator(itemCount = 4, thresholdPx = 48f)

        var index = 0
        index = accumulator.onDelta(-25f, index)
        assertEquals(0, index)

        index = accumulator.onDelta(-25f, index)
        assertEquals(3, index)

        // Remainder is -2f; -46f reaches -48f and steps to 2
        index = accumulator.onDelta(-46f, index)
        assertEquals(2, index)
    }

    @Test
    fun largeFlickBurstClampsStepDeltaAndStaysWithinBounds() {
        val accumulator = RotaryAccumulator(itemCount = 4, thresholdPx = 48f)

        val nextForward = accumulator.onDelta(500f, currentIndex = 0)
        assertEquals(1, nextForward)
        assertTrue(nextForward in 0 until 4)

        // Excess burst energy was clamped/discarded, so a tiny follow-up does not ghost-spin
        val afterTinyFollowUp = accumulator.onDelta(10f, currentIndex = nextForward)
        assertEquals(1, afterTinyFollowUp)

        val nextBackward = accumulator.onDelta(-500f, currentIndex = 0)
        assertEquals(3, nextBackward)
        assertTrue(nextBackward in 0 until 4)
    }

    @Test
    fun resetClearsAccumulatedRemainder() {
        val accumulator = RotaryAccumulator(itemCount = 4, thresholdPx = 48f)

        assertEquals(0, accumulator.onDelta(40f, 0))
        accumulator.reset()
        // Without reset, 40f + 20f = 60f would step; after reset, 20f is below 48f
        assertEquals(0, accumulator.onDelta(20f, 0))
    }
}
