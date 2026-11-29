package com.auralis.music.player

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Kotlin crossfade curve and trigger heuristics for gapless track transitions.
 */
object CrossfadeCalculator {

    const val MIN_CROSSFADE_SECONDS = 0
    const val MAX_CROSSFADE_SECONDS = 12
    const val MAX_INCOMING_BUFFER_WAIT_MS = 2500L

    enum class CrossfadeReadinessAction {
        PROCEED_CROSSFADE,
        HOLD_OUTGOING_WAIT,
        FALLBACK_STANDARD_TRANSITION
    }

    data class FadeGains(
        val fadeOutVolume: Float,
        val fadeInVolume: Float
    )

    fun clampCrossfadeSeconds(seconds: Int): Int {
        return seconds.coerceIn(MIN_CROSSFADE_SECONDS, MAX_CROSSFADE_SECONDS)
    }

    /**
     * Computes equal-power (constant perceived loudness) fade-out and fade-in gains
     * for a normalized progress in [0f, 1f].
     */
    fun computeFadeGains(progress: Float): FadeGains {
        val p = progress.coerceIn(0f, 1f).toDouble()
        val angle = p * (PI / 2.0)
        return FadeGains(
            fadeOutVolume = cos(angle).toFloat().coerceIn(0f, 1f),
            fadeInVolume = sin(angle).toFloat().coerceIn(0f, 1f)
        )
    }

    /**
     * Returns the effective crossfade duration in ms, or 0L if disabled or the track is too short.
     */
    fun effectiveCrossfadeMs(crossfadeSeconds: Int, durationMs: Long): Long {
        val clamped = clampCrossfadeSeconds(crossfadeSeconds)
        if (clamped <= 0 || durationMs <= 0L) return 0L
        val requestedMs = clamped * 1000L
        // Avoid crossfading if the track is shorter than twice the crossfade window.
        return if (durationMs >= requestedMs * 2L) requestedMs else 0L
    }

    fun shouldTriggerCrossfade(
        isPlaying: Boolean,
        crossfadeSeconds: Int,
        durationMs: Long,
        positionMs: Long,
        hasNextItem: Boolean,
        repeatModeOne: Boolean,
        isAlreadyCrossfading: Boolean
    ): Boolean {
        if (!isPlaying || isAlreadyCrossfading || !hasNextItem || repeatModeOne) return false
        val fadeMs = effectiveCrossfadeMs(crossfadeSeconds, durationMs)
        if (fadeMs <= 0L) return false
        val remainingMs = durationMs - positionMs
        return remainingMs in 1L..fadeMs
    }

    /**
     * Evaluates whether the incoming player is ready for the crossfade volume ramp,
     * whether to hold the outgoing track while buffering, or whether to fall back cleanly.
     */
    fun evaluateIncomingReadiness(
        incomingReady: Boolean,
        waitedMs: Long,
        maxWaitMs: Long = MAX_INCOMING_BUFFER_WAIT_MS,
        remainingOutgoingMs: Long
    ): CrossfadeReadinessAction {
        if (incomingReady) return CrossfadeReadinessAction.PROCEED_CROSSFADE
        if (remainingOutgoingMs <= 500L || waitedMs >= maxWaitMs) {
            return CrossfadeReadinessAction.FALLBACK_STANDARD_TRANSITION
        }
        return CrossfadeReadinessAction.HOLD_OUTGOING_WAIT
    }

    /**
     * When crossfade/automix is active alongside EQ, both players must share the software
     * DSP processor so the outgoing track does not lose EQ during the transition.
     */
    fun shouldUseSoftwareEq(
        hardwareEqAvailable: Boolean,
        eqEnabled: Boolean,
        crossfadeSeconds: Int,
        automixEnabled: Boolean
    ): Boolean {
        if (!hardwareEqAvailable) return true
        return eqEnabled && (crossfadeSeconds > 0 || automixEnabled)
    }
}
