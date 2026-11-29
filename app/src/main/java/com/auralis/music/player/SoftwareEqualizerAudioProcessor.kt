package com.auralis.music.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * 5-band biquad peaking equalizer AudioProcessor used as a pure-Kotlin software DSP fallback
 * when the device's hardware AudioEffect Equalizer HAL fails (e.g., OEM error -3).
 */
@OptIn(UnstableApi::class)
class SoftwareEqualizerAudioProcessor : BaseAudioProcessor() {

    companion object {
        const val NUM_BANDS = 5
        val CENTER_FREQUENCIES_HZ = doubleArrayOf(60.0, 230.0, 910.0, 3600.0, 14000.0)
        val CENTER_FREQUENCIES_MILLIHZ = listOf(60_000, 230_000, 910_000, 3_600_000, 14_000_000)
        const val MIN_LEVEL_MB: Short = -1500
        const val MAX_LEVEL_MB: Short = 1500
        private const val Q_FACTOR = 1.4
    }

    private data class BiquadCoeffs(
        val b0: Double = 1.0,
        val b1: Double = 0.0,
        val b2: Double = 0.0,
        val a1: Double = 0.0,
        val a2: Double = 0.0,
        val isIdentity: Boolean = true
    )

    private class ChannelState {
        var x1 = 0.0
        var x2 = 0.0
        var y1 = 0.0
        var y2 = 0.0

        fun reset() {
            x1 = 0.0
            x2 = 0.0
            y1 = 0.0
            y2 = 0.0
        }
    }

    @Volatile
    private var enabled: Boolean = false

    private val bandLevelsMb = ShortArray(NUM_BANDS) { 0 }

    @Volatile
    private var coeffs: Array<BiquadCoeffs> = Array(NUM_BANDS) { BiquadCoeffs() }

    private var states: Array<Array<ChannelState>> = emptyArray()
    private var activeSampleRate: Int = 44100
    private var activeChannelCount: Int = 2
    private var activeEncoding: Int = C.ENCODING_PCM_16BIT

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    fun isEnabled(): Boolean = enabled

    fun setBandLevels(levelsMb: List<Short>) {
        synchronized(this) {
            for (i in 0 until NUM_BANDS) {
                val raw = levelsMb.getOrElse(i) { 0 }
                bandLevelsMb[i] = raw.coerceIn(MIN_LEVEL_MB, MAX_LEVEL_MB)
            }
            recomputeCoeffs(activeSampleRate)
        }
    }

    fun setBandLevelsFromString(bandsString: String) {
        if (bandsString.isBlank()) {
            setBandLevels(emptyList())
            return
        }
        val parsed = bandsString.split(",").mapNotNull { it.trim().toShortOrNull() }
        setBandLevels(parsed)
    }

    private fun recomputeCoeffs(sampleRate: Int) {
        if (sampleRate <= 0) return
        coeffs = Array(NUM_BANDS) { band ->
            val gainDb = bandLevelsMb[band] / 100.0
            computePeakingCoeffs(CENTER_FREQUENCIES_HZ[band], sampleRate.toDouble(), gainDb, Q_FACTOR)
        }
    }

    private fun computePeakingCoeffs(
        f0: Double,
        sampleRate: Double,
        gainDb: Double,
        q: Double
    ): BiquadCoeffs {
        if (kotlin.math.abs(gainDb) < 0.05 || f0 >= sampleRate * 0.45) {
            return BiquadCoeffs(isIdentity = true)
        }
        val a = 10.0.pow(gainDb / 40.0)
        val omega = 2.0 * PI * f0 / sampleRate
        val sn = sin(omega)
        val cs = cos(omega)
        val alpha = sn / (2.0 * q)
        val a0 = 1.0 + alpha / a
        return BiquadCoeffs(
            b0 = (1.0 + alpha * a) / a0,
            b1 = (-2.0 * cs) / a0,
            b2 = (1.0 - alpha * a) / a0,
            a1 = (-2.0 * cs) / a0,
            a2 = (1.0 - alpha / a) / a0,
            isIdentity = false
        )
    }

    private fun ensureStates(channelCount: Int) {
        if (states.size != NUM_BANDS || (states.isNotEmpty() && states[0].size != channelCount)) {
            states = Array(NUM_BANDS) { Array(channelCount) { ChannelState() } }
        }
    }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            return AudioFormat.NOT_SET
        }
        activeSampleRate = inputAudioFormat.sampleRate
        activeChannelCount = inputAudioFormat.channelCount
        activeEncoding = inputAudioFormat.encoding
        synchronized(this) {
            ensureStates(activeChannelCount)
            recomputeCoeffs(activeSampleRate)
        }
        return inputAudioFormat
    }

    private fun processSampleBiquad(
        inputSample: Double,
        channel: Int,
        currentCoeffs: Array<BiquadCoeffs>
    ): Double {
        var sample = inputSample
        for (band in 0 until NUM_BANDS) {
            val c = currentCoeffs[band]
            if (!c.isIdentity) {
                val st = states[band][channel]
                val y = c.b0 * sample + c.b1 * st.x1 + c.b2 * st.x2 - c.a1 * st.y1 - c.a2 * st.y2
                st.x2 = st.x1
                st.x1 = sample
                st.y2 = st.y1
                st.y1 = y
                sample = y
            }
        }
        return sample
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outBuffer = replaceOutputBuffer(remaining)
        val currentCoeffs = coeffs
        val isBypassed = !enabled || currentCoeffs.all { it.isIdentity }

        if (isBypassed) {
            outBuffer.put(inputBuffer)
            outBuffer.flip()
            return
        }

        ensureStates(activeChannelCount)
        val channels = activeChannelCount.coerceAtLeast(1)
        var channel = 0

        if (activeEncoding == C.ENCODING_PCM_FLOAT) {
            while (inputBuffer.remaining() >= 4) {
                val processed = processSampleBiquad(inputBuffer.float.toDouble(), channel, currentCoeffs)
                val clamped = processed.coerceIn(-1.0, 1.0).toFloat()
                outBuffer.putFloat(clamped)
                channel = (channel + 1) % channels
            }
        } else {
            while (inputBuffer.remaining() >= 2) {
                val processed = processSampleBiquad(inputBuffer.short.toDouble(), channel, currentCoeffs)
                val clamped = processed.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                outBuffer.putShort(clamped)
                channel = (channel + 1) % channels
            }
        }
        while (inputBuffer.hasRemaining()) {
            outBuffer.put(inputBuffer.get())
        }
        outBuffer.flip()
    }

    override fun onFlush() {
        for (bandStates in states) {
            for (st in bandStates) {
                st.reset()
            }
        }
    }

    override fun onReset() {
        onFlush()
        states = emptyArray()
    }
}
