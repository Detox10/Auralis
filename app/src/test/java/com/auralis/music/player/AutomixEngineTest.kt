package com.auralis.music.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomixEngineTest {

    @Test
    fun `computeRmsDb returns -96 for silence and near 0 for full scale`() {
        val silence = ShortArray(100) { 0 }
        assertEquals(-96.0, AutomixEngine.computeRmsDb(silence), 0.1)

        val fullScale = ShortArray(100) { Short.MAX_VALUE }
        assertTrue(AutomixEngine.computeRmsDb(fullScale) > -0.5)
    }

    @Test
    fun `computeFadeDurationMs aligns to 8 or 4 beats when tempo is valid`() {
        // 120 BPM -> 500ms per beat -> 8 beats = 4000ms
        assertEquals(4000L, AutomixEngine.computeFadeDurationMs(0, 500L))
        // 75 BPM -> 800ms per beat -> 8 beats = 6400ms
        assertEquals(6400L, AutomixEngine.computeFadeDurationMs(0, 800L))
    }

    @Test
    fun `computeFadeDurationMs falls back gracefully when tempo unavailable`() {
        assertEquals(4000L, AutomixEngine.computeFadeDurationMs(0, null))
        assertEquals(7000L, AutomixEngine.computeFadeDurationMs(7, null))
        assertEquals(4000L, AutomixEngine.computeFadeDurationMs(0, 1500L)) // out of BPM range
    }

    @Test
    fun `evaluateTransition triggers early on sustained outro energy drop`() {
        val decision = AutomixEngine.evaluateTransition(
            isPlaying = true,
            automixEnabled = true,
            configuredCrossfadeSeconds = 0,
            durationMs = 180_000L,
            positionMs = 170_000L, // 10s remaining (inside 15s outro window)
            hasNextItem = true,
            repeatModeOne = false,
            isAlreadyCrossfading = false,
            recentRmsDb = -40.0,
            consecutiveQuietWindows = 4,
            estimatedBeatIntervalMs = 500L
        )
        assertTrue(decision.shouldTrigger)
        assertEquals("outro_energy_drop", decision.reason)
        assertEquals(4000L, decision.fadeDurationMs)
    }

    @Test
    fun `evaluateTransition falls back to standard crossfade near track end when loud`() {
        val decision = AutomixEngine.evaluateTransition(
            isPlaying = true,
            automixEnabled = true,
            configuredCrossfadeSeconds = 5,
            durationMs = 180_000L,
            positionMs = 176_000L, // 4s remaining (< 5s fallback fade)
            hasNextItem = true,
            repeatModeOne = false,
            isAlreadyCrossfading = false,
            recentRmsDb = -10.0, // still loud
            consecutiveQuietWindows = 0,
            estimatedBeatIntervalMs = null
        )
        assertTrue(decision.shouldTrigger)
        assertEquals("fallback_crossfade", decision.reason)
        assertEquals(5000L, decision.fadeDurationMs)
    }

    @Test
    fun `evaluateTransition does not trigger early if track is loud and outside end window`() {
        val decision = AutomixEngine.evaluateTransition(
            isPlaying = true,
            automixEnabled = true,
            configuredCrossfadeSeconds = 0,
            durationMs = 180_000L,
            positionMs = 168_000L, // 12s remaining, loud
            hasNextItem = true,
            repeatModeOne = false,
            isAlreadyCrossfading = false,
            recentRmsDb = -12.0,
            consecutiveQuietWindows = 0,
            estimatedBeatIntervalMs = 500L
        )
        assertFalse(decision.shouldTrigger)
        assertEquals("monitoring", decision.reason)
    }
}
