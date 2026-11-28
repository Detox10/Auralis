package com.auralis.music.player

import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Pure Kotlin heuristics for Automix cue-point detection, beat-aligned fade duration,
 * and graceful fallback to standard crossfade when tempo cannot be analyzed.
 */
object AutomixEngine {

    const val DEFAULT_AUTOMIX_FADE_SECONDS = 4
    const val OUTRO_WINDOW_MS = 15_000L
    const val MIN_TRACK_DURATION_MS = 20_000L
    const val OUTRO_SILENCE_THRESHOLD_DB = -32.0
    const val REQUIRED_QUIET_WINDOWS = 3

    data class AutomixDecision(
        val shouldTrigger: Boolean,
        val fadeDurationMs: Long,
        val reason: String
    )

    /**
     * Computes RMS level in dBFS [-96.0, 0.0] for 16-bit PCM samples.
     */
    fun computeRmsDb(samples: ShortArray, count: Int = samples.size): Double {
        if (count <= 0) return -96.0
        var sumSq = 0.0
        for (i in 0 until count) {
            val normalized = samples[i].toDouble() / 32768.0
            sumSq += normalized * normalized
        }
        val rms = sqrt(sumSq / count)
        if (rms <= 1e-5) return -96.0
        return (20.0 * log10(rms)).coerceIn(-96.0, 0.0)
    }

    /**
     * Chooses a beat-aligned fade duration (4 or 8 beats within 3-8s) if a reliable
     * beat interval (300-1000 ms, i.e., 60-200 BPM) is available; otherwise falls back
     * to the configured crossfade or DEFAULT_AUTOMIX_FADE_SECONDS.
     */
    fun computeFadeDurationMs(
        configuredCrossfadeSeconds: Int,
        estimatedBeatIntervalMs: Long?
    ): Long {
        val fallbackSeconds = if (configuredCrossfadeSeconds > 0) {
            CrossfadeCalculator.clampCrossfadeSeconds(configuredCrossfadeSeconds)
        } else {
            DEFAULT_AUTOMIX_FADE_SECONDS
        }

        if (estimatedBeatIntervalMs != null && estimatedBeatIntervalMs in 300L..1000L) {
            // Prefer an 8-beat phrase if it fits in 3000..8000ms, else 4-beat bar.
            val eightBeats = estimatedBeatIntervalMs * 8L
            val fourBeats = estimatedBeatIntervalMs * 4L
            val beatAlignedMs = when {
                eightBeats in 3000L..8000L -> eightBeats
                fourBeats in 2500L..8000L -> fourBeats
                else -> fallbackSeconds * 1000L
            }
            return beatAlignedMs.coerceIn(2500L, 12_000L)
        }

        return fallbackSeconds * 1000L
    }

    fun evaluateTransition(
        isPlaying: Boolean,
        automixEnabled: Boolean,
        configuredCrossfadeSeconds: Int,
        durationMs: Long,
        positionMs: Long,
        hasNextItem: Boolean,
        repeatModeOne: Boolean,
        isAlreadyCrossfading: Boolean,
        recentRmsDb: Double,
        consecutiveQuietWindows: Int,
        estimatedBeatIntervalMs: Long?
    ): AutomixDecision {
        if (!isPlaying || !automixEnabled || isAlreadyCrossfading || !hasNextItem || repeatModeOne) {
            return AutomixDecision(false, 0L, "inactive")
        }
        if (durationMs < MIN_TRACK_DURATION_MS || positionMs < 0L) {
            return AutomixDecision(false, 0L, "track_too_short")
        }

        val fadeMs = computeFadeDurationMs(configuredCrossfadeSeconds, estimatedBeatIntervalMs)
            .coerceAtMost(durationMs / 2L)
        val remainingMs = durationMs - positionMs

        if (remainingMs in 1L..fadeMs) {
            val reason = if (estimatedBeatIntervalMs != null) "beat_aligned_end" else "fallback_crossfade"
            return AutomixDecision(true, fadeMs, reason)
        }

        if (remainingMs in (fadeMs + 1L)..OUTRO_WINDOW_MS &&
            recentRmsDb <= OUTRO_SILENCE_THRESHOLD_DB &&
            consecutiveQuietWindows >= REQUIRED_QUIET_WINDOWS
        ) {
            return AutomixDecision(true, fadeMs, "outro_energy_drop")
        }

        return AutomixDecision(false, fadeMs, "monitoring")
    }
}
