package com.auralis.music.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CrossfadeCalculatorTest {

    @Test
    fun `clampCrossfadeSeconds enforces 0 to 12 second bounds`() {
        assertEquals(0, CrossfadeCalculator.clampCrossfadeSeconds(-5))
        assertEquals(0, CrossfadeCalculator.clampCrossfadeSeconds(0))
        assertEquals(6, CrossfadeCalculator.clampCrossfadeSeconds(6))
        assertEquals(12, CrossfadeCalculator.clampCrossfadeSeconds(12))
        assertEquals(12, CrossfadeCalculator.clampCrossfadeSeconds(30))
    }

    @Test
    fun `computeFadeGains uses equal-power curve at start, midpoint, and end`() {
        val start = CrossfadeCalculator.computeFadeGains(0f)
        assertEquals(1f, start.fadeOutVolume, 0.001f)
        assertEquals(0f, start.fadeInVolume, 0.001f)

        val mid = CrossfadeCalculator.computeFadeGains(0.5f)
        val totalPower = mid.fadeOutVolume * mid.fadeOutVolume + mid.fadeInVolume * mid.fadeInVolume
        assertTrue("Equal-power midpoint sum of squares should be ~1.0", abs(totalPower - 1f) < 0.01f)

        val end = CrossfadeCalculator.computeFadeGains(1f)
        assertEquals(0f, end.fadeOutVolume, 0.001f)
        assertEquals(1f, end.fadeInVolume, 0.001f)
    }

    @Test
    fun `effectiveCrossfadeMs returns 0 when track is too short`() {
        assertEquals(0L, CrossfadeCalculator.effectiveCrossfadeMs(0, 180_000L))
        assertEquals(0L, CrossfadeCalculator.effectiveCrossfadeMs(10, 15_000L)) // < 2 * 10s
        assertEquals(10_000L, CrossfadeCalculator.effectiveCrossfadeMs(10, 25_000L))
    }

    @Test
    fun `shouldTriggerCrossfade triggers only inside remaining fade window`() {
        assertFalse(
            CrossfadeCalculator.shouldTriggerCrossfade(
                isPlaying = true,
                crossfadeSeconds = 5,
                durationMs = 120_000L,
                positionMs = 100_000L, // 20s remaining
                hasNextItem = true,
                repeatModeOne = false,
                isAlreadyCrossfading = false
            )
        )
        assertTrue(
            CrossfadeCalculator.shouldTriggerCrossfade(
                isPlaying = true,
                crossfadeSeconds = 5,
                durationMs = 120_000L,
                positionMs = 116_000L, // 4s remaining
                hasNextItem = true,
                repeatModeOne = false,
                isAlreadyCrossfading = false
            )
        )
    }

    @Test
    fun `shouldTriggerCrossfade blocks when paused, repeating one, no next item, or already crossfading`() {
        assertFalse(CrossfadeCalculator.shouldTriggerCrossfade(false, 5, 120_000L, 117_000L, true, false, false))
        assertFalse(CrossfadeCalculator.shouldTriggerCrossfade(true, 5, 120_000L, 117_000L, false, false, false))
        assertFalse(CrossfadeCalculator.shouldTriggerCrossfade(true, 5, 120_000L, 117_000L, true, true, false))
        assertFalse(CrossfadeCalculator.shouldTriggerCrossfade(true, 5, 120_000L, 117_000L, true, false, true))
    }

    @Test
    fun `evaluateIncomingReadiness holds outgoing while buffering and falls back on timeout`() {
        assertEquals(
            CrossfadeCalculator.CrossfadeReadinessAction.PROCEED_CROSSFADE,
            CrossfadeCalculator.evaluateIncomingReadiness(
                incomingReady = true,
                waitedMs = 200L,
                maxWaitMs = 2500L,
                remainingOutgoingMs = 4000L
            )
        )
        assertEquals(
            CrossfadeCalculator.CrossfadeReadinessAction.HOLD_OUTGOING_WAIT,
            CrossfadeCalculator.evaluateIncomingReadiness(
                incomingReady = false,
                waitedMs = 400L,
                maxWaitMs = 2500L,
                remainingOutgoingMs = 3000L
            )
        )
        assertEquals(
            CrossfadeCalculator.CrossfadeReadinessAction.FALLBACK_STANDARD_TRANSITION,
            CrossfadeCalculator.evaluateIncomingReadiness(
                incomingReady = false,
                waitedMs = 2600L,
                maxWaitMs = 2500L,
                remainingOutgoingMs = 3000L
            )
        )
        assertEquals(
            CrossfadeCalculator.CrossfadeReadinessAction.FALLBACK_STANDARD_TRANSITION,
            CrossfadeCalculator.evaluateIncomingReadiness(
                incomingReady = false,
                waitedMs = 100L,
                maxWaitMs = 2500L,
                remainingOutgoingMs = 300L
            )
        )
    }

    @Test
    fun `shouldUseSoftwareEq routes both players through software DSP when crossfade or automix is active`() {
        assertTrue(CrossfadeCalculator.shouldUseSoftwareEq(hardwareEqAvailable = false, eqEnabled = true, crossfadeSeconds = 0, automixEnabled = false))
        assertFalse(CrossfadeCalculator.shouldUseSoftwareEq(hardwareEqAvailable = true, eqEnabled = true, crossfadeSeconds = 0, automixEnabled = false))
        assertTrue(CrossfadeCalculator.shouldUseSoftwareEq(hardwareEqAvailable = true, eqEnabled = true, crossfadeSeconds = 5, automixEnabled = false))
        assertTrue(CrossfadeCalculator.shouldUseSoftwareEq(hardwareEqAvailable = true, eqEnabled = true, crossfadeSeconds = 0, automixEnabled = true))
    }
}
