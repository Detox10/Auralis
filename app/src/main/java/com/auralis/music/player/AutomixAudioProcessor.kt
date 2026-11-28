package com.auralis.music.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.sqrt

/**
 * Lightweight pass-through AudioProcessor that measures live PCM RMS energy
 * and onset beat intervals for Automix cue detection without altering audio samples.
 */
@OptIn(UnstableApi::class)
class AutomixAudioProcessor : BaseAudioProcessor() {

    private var sampleRate: Int = 44100
    private var channelCount: Int = 2
    private var samplesPerWindow: Int = 4410 * 2 // ~100ms window

    private var windowSumSq: Double = 0.0
    private var windowSampleCount: Int = 0

    @Volatile
    var recentRmsDb: Double = -20.0
        private set

    @Volatile
    var consecutiveQuietWindows: Int = 0
        private set

    @Volatile
    var estimatedBeatIntervalMs: Long? = null
        private set

    private var rollingEnergyAvg: Double = 0.0
    private var totalWindowsProcessed: Long = 0L
    private var lastOnsetWindow: Long = -100L
    private val recentBeatIntervalsMs = ArrayDeque<Long>(8)

    fun resetAnalysis() {
        windowSumSq = 0.0
        windowSampleCount = 0
        recentRmsDb = -20.0
        consecutiveQuietWindows = 0
        estimatedBeatIntervalMs = null
        rollingEnergyAvg = 0.0
        totalWindowsProcessed = 0L
        lastOnsetWindow = -100L
        recentBeatIntervalsMs.clear()
    }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        samplesPerWindow = (sampleRate / 10) * channelCount // 100ms window
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        // Inspect a read-only view for energy/onset metrics while copying cleanly to output.
        val view = inputBuffer.asReadOnlyBuffer().order(inputBuffer.order())
        while (view.remaining() >= 2) {
            val normalized = view.short.toDouble() / 32768.0
            windowSumSq += normalized * normalized
            windowSampleCount++
            if (windowSampleCount >= samplesPerWindow) {
                finalizeWindow()
            }
        }

        val outBuffer = replaceOutputBuffer(remaining)
        outBuffer.put(inputBuffer)
        outBuffer.flip()
    }

    private fun finalizeWindow() {
        val rms = sqrt(windowSumSq / windowSampleCount.coerceAtLeast(1))
        val db = if (rms <= 1e-5) -96.0 else (20.0 * kotlin.math.log10(rms)).coerceIn(-96.0, 0.0)
        recentRmsDb = db

        if (db <= AutomixEngine.OUTRO_SILENCE_THRESHOLD_DB) {
            consecutiveQuietWindows++
        } else {
            consecutiveQuietWindows = 0
        }

        // Simple onset peak detector on 100ms windows
        if (rollingEnergyAvg > 0.0 && rms > rollingEnergyAvg * 1.35 && rms > 0.02) {
            val windowsSinceLast = totalWindowsProcessed - lastOnsetWindow
            val intervalMs = windowsSinceLast * 100L
            if (intervalMs in 300L..1000L) {
                if (recentBeatIntervalsMs.size >= 8) {
                    recentBeatIntervalsMs.removeFirst()
                }
                recentBeatIntervalsMs.addLast(intervalMs)
                if (recentBeatIntervalsMs.size >= 3) {
                    estimatedBeatIntervalMs = recentBeatIntervalsMs.average().toLong()
                }
            }
            lastOnsetWindow = totalWindowsProcessed
        }
        rollingEnergyAvg = if (rollingEnergyAvg == 0.0) rms else (rollingEnergyAvg * 0.85 + rms * 0.15)

        totalWindowsProcessed++
        windowSumSq = 0.0
        windowSampleCount = 0
    }

    override fun onFlush() {
        windowSumSq = 0.0
        windowSampleCount = 0
    }

    override fun onReset() {
        resetAnalysis()
    }
}
