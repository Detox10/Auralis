package com.auralis.music.player

import android.media.audiofx.Equalizer
import android.util.Log

data class EqualizerInfo(
    val isAvailable: Boolean,
    val numBands: Short,
    val minLevel: Short,
    val maxLevel: Short,
    val bandFrequencies: List<Int>
)

object EqualizerUtil {
    fun getEqualizerInfo(): EqualizerInfo? {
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
                numBands = numBands,
                minLevel = minLevel,
                maxLevel = maxLevel,
                bandFrequencies = freqs
            )
        } catch (e: Exception) {
            Log.e("AURALIS_EQ", "Equalizer not available or failed to init: ${e.message}")
            null
        } finally {
            try { eq?.release() } catch (e: Exception) {}
        }
    }
}
