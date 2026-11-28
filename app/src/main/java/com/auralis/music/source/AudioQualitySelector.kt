package com.auralis.music.source

/**
 * Selects an audio stream matching a user-configured quality ceiling ("Low", "Medium", "High", "Highest").
 * Pure Kotlin logic so it can be unit-tested without Android or network dependencies.
 */
object AudioQualitySelector {

    data class StreamCandidate<T>(
        val item: T,
        val bitrateKbps: Int,
        val isPreferredContainer: Boolean = false
    )

    val QUALITY_OPTIONS = listOf("Low", "Medium", "High", "Highest")

    fun maxBitrateKbpsForCeiling(ceiling: String): Int {
        return when (ceiling.trim().lowercase()) {
            "low" -> 64
            "medium" -> 128
            "high" -> 192
            "highest", "auto" -> Int.MAX_VALUE
            else -> Int.MAX_VALUE
        }
    }

    /**
     * Normalizes bitrate values to kbps in case a provider reports bps.
     */
    fun normalizeBitrateKbps(rawBitrate: Int): Int {
        if (rawBitrate <= 0) return 0
        return if (rawBitrate > 10_000) rawBitrate / 1000 else rawBitrate
    }

    fun <T> selectStream(
        candidates: List<StreamCandidate<T>>,
        ceiling: String
    ): StreamCandidate<T>? {
        if (candidates.isEmpty()) return null

        val maxKbps = maxBitrateKbpsForCeiling(ceiling)
        if (maxKbps == Int.MAX_VALUE) {
            return candidates.maxWithOrNull(
                compareBy<StreamCandidate<T>> { it.bitrateKbps }
                    .thenBy { it.isPreferredContainer }
            )
        }

        val withinCeiling = candidates.filter { it.bitrateKbps in 1..maxKbps }
        if (withinCeiling.isNotEmpty()) {
            return withinCeiling.maxWithOrNull(
                compareBy<StreamCandidate<T>> { it.bitrateKbps }
                    .thenBy { it.isPreferredContainer }
            )
        }

        // If all known-bitrate streams exceed the ceiling, pick the lowest bitrate to conserve bandwidth.
        val positiveBitrate = candidates.filter { it.bitrateKbps > 0 }
        if (positiveBitrate.isNotEmpty()) {
            return positiveBitrate.minWithOrNull(
                compareBy<StreamCandidate<T>> { it.bitrateKbps }
                    .thenByDescending { it.isPreferredContainer }
            )
        }

        return candidates.first()
    }
}
