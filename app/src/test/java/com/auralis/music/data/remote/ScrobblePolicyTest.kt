package com.auralis.music.data.remote

import com.auralis.music.domain.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrobblePolicyTest {

    private fun sampleSong(durationMs: Long = 200_000L) = Song(
        id = "song_1",
        title = "Midnight City",
        artist = "M83",
        durationMs = durationMs,
        source = "youtube",
        sourceId = "song_1"
    )

    @Test
    fun `scrobbleThresholdMs uses 50 percent or 4 minutes whichever is smaller`() {
        assertEquals(Long.MAX_VALUE, ScrobblePolicy.scrobbleThresholdMs(20_000L)) // < 30s
        assertEquals(100_000L, ScrobblePolicy.scrobbleThresholdMs(200_000L)) // 50% of 200s
        assertEquals(240_000L, ScrobblePolicy.scrobbleThresholdMs(600_000L)) // capped at 4 min
    }

    @Test
    fun `shouldScrobble triggers at threshold and prevents duplicate scrobbles`() {
        val song = sampleSong(durationMs = 200_000L)
        assertFalse(ScrobblePolicy.shouldScrobble(song, 99_000L, null))
        assertTrue(ScrobblePolicy.shouldScrobble(song, 100_000L, null))
        assertFalse(ScrobblePolicy.shouldScrobble(song, 150_000L, "song_1"))
    }

    @Test
    fun `computeLastFmApiSig produces deterministic MD5 signature excluding format`() {
        val sig = ScrobblePolicy.computeLastFmApiSig(
            params = mapOf("method" to "track.scrobble", "artist" to "M83", "format" to "json"),
            apiSecret = "secret123"
        )
        assertEquals(32, sig.length)
        // Verify deterministic
        val sig2 = ScrobblePolicy.computeLastFmApiSig(
            params = mapOf("artist" to "M83", "method" to "track.scrobble"),
            apiSecret = "secret123"
        )
        assertEquals(sig, sig2)
    }
}
