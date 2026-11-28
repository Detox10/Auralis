package com.auralis.music.data.remote

import com.auralis.music.domain.Song
import java.security.MessageDigest

/**
 * Pure Kotlin scrobbling eligibility rules (50% duration or 4 minutes) and API signing helpers.
 */
object ScrobblePolicy {

    const val MIN_SCROBBLE_DURATION_MS = 30_000L
    const val MAX_SCROBBLE_THRESHOLD_MS = 240_000L // 4 minutes

    fun scrobbleThresholdMs(durationMs: Long): Long {
        if (durationMs < MIN_SCROBBLE_DURATION_MS) return Long.MAX_VALUE
        return minOf(durationMs / 2L, MAX_SCROBBLE_THRESHOLD_MS)
    }

    fun shouldScrobble(
        song: Song?,
        positionMs: Long,
        alreadyScrobbledSongId: String?
    ): Boolean {
        if (song == null) return false
        if (song.id == alreadyScrobbledSongId) return false
        if (song.title.isBlank() || song.artist.isBlank()) return false
        val threshold = scrobbleThresholdMs(song.durationMs)
        return positionMs >= threshold
    }

    /**
     * Computes Last.fm API signature: MD5 of sorted key+value pairs concatenated with apiSecret.
     */
    fun computeLastFmApiSig(params: Map<String, String>, apiSecret: String): String {
        val sorted = params.toSortedMap()
        val sb = StringBuilder()
        for ((k, v) in sorted) {
            if (k != "format" && k != "callback") {
                sb.append(k).append(v)
            }
        }
        sb.append(apiSecret)
        val digest = MessageDigest.getInstance("MD5").digest(sb.toString().toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
