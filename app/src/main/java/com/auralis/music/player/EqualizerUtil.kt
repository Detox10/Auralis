package com.auralis.music.player

import android.media.audiofx.Equalizer
import android.util.Log

data class EqualizerInfo(
    val isAvailable: Boolean,
    val isSoftwareFallback: Boolean = false,
    val numBands: Short,
    val minLevel: Short,
    val maxLevel: Short,
    val bandFrequencies: List<Int>
)

object EqualizerUtil {
    fun softwareFallbackInfo(): EqualizerInfo = EqualizerInfo(
        isAvailable = true,
        isSoftwareFallback = true,
        numBands = SoftwareEqualizerAudioProcessor.NUM_BANDS.toShort(),
        minLevel = SoftwareEqualizerAudioProcessor.MIN_LEVEL_MB,
        maxLevel = SoftwareEqualizerAudioProcessor.MAX_LEVEL_MB,
        bandFrequencies = SoftwareEqualizerAudioProcessor.CENTER_FREQUENCIES_MILLIHZ
    )

    fun getEqualizerInfo(): EqualizerInfo {
        var eq: Equalizer? = null
        return try {
            eq = Equalizer(0, 0)
            val numBands = eq.numberOfBands
            val minLevel = eq.bandLevelRange[0]
            val maxLevel = eq.bandLevelRange[1]
            val freqs = mutableListOf<Int>()
            for (i in 0 until numBands) {
                freqs.add(eq.getCenterFreq(i.toShort()))
            }
            EqualizerInfo(
                isAvailable = true,
                isSoftwareFallback = false,
                numBands = numBands,
                minLevel = minLevel,
                maxLevel = maxLevel,
                bandFrequencies = freqs
            )
        } catch (e: Exception) {
            Log.w("AURALIS_EQ", "Hardware Equalizer unavailable (${e.message}); using software DSP fallback.")
            softwareFallbackInfo()
        } finally {
            try { eq?.release() } catch (e: Exception) {}
        }
    }
}
