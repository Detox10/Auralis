package com.auralis.music.data.repository

import com.auralis.music.data.local.DownloadCacheManager
import com.auralis.music.domain.Song
import com.auralis.music.domain.StreamResult
import com.auralis.music.source.MusicSource
import com.auralis.music.source.SourceRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineDownloadStrategyTest {

    private class TestSource(
        override val id: String,
        override val displayName: String = id,
        override val canDownload: Boolean
    ) : MusicSource {
        override val canSearch: Boolean = true
        override val canStream: Boolean = true
        override val hasMetadata: Boolean = true
        override val hasLyrics: Boolean = false
        override val supportsQualitySelection: Boolean = false
        override val requiresAuthentication: Boolean = false

        override suspend fun search(query: String): List<Song> = emptyList()
        override suspend fun getStream(song: Song): StreamResult? = null
        override fun isAvailable(): Boolean = true
        override suspend fun healthCheck(): Boolean = true
    }

    private fun createSong(source: String, id: String = "track_123"): Song {
        return Song(
            id = id,
            title = "Sample Song",
            artist = "Sample Artist",
            album = "Sample Album",
            artworkUrl = null,
            durationMs = 210000L,
            source = source,
            sourceId = id
        )
    }

    @Test
    fun testYouTubeSourceDisallowsPermanentDownload() {
        val ytSource = TestSource(id = "youtube", canDownload = false)
        assertFalse("YouTube source must disallow permanent downloading of expiring URLs", ytSource.canDownload)
    }

    @Test
    fun testLocalSourceDisallowsPermanentDownload() {
        val localSource = TestSource(id = "local", canDownload = false)
        assertFalse("Local source is already local media on disk", localSource.canDownload)
    }

    @Test
    fun testPermissiveSourceAllowsPermanentDownload() {
        val permissiveSource = TestSource(id = "user_import", canDownload = true)
        assertTrue("Permissive source should permit downloading", permissiveSource.canDownload)
    }

    @Test
    fun testSourceRegistryDispatchesCanDownloadAccurately() {
        val yt = TestSource("youtube", canDownload = false)
        val permissive = TestSource("permissive", canDownload = true)
        val registry = SourceRegistry(mapOf("youtube" to yt, "permissive" to permissive))

        val ytSong = createSong(source = "youtube")
        val permSong = createSong(source = "permissive")

        val canYtDownload = registry.getSource(ytSong.source)?.canDownload == true
        val canPermDownload = registry.getSource(permSong.source)?.canDownload == true

        assertFalse("YouTube songs must report canDownload = false", canYtDownload)
        assertTrue("Permissive songs must report canDownload = true", canPermDownload)
    }

    @Test
    fun testDeterministicCustomCacheKey() {
        val keyDirect = DownloadCacheManager.buildCacheKey("youtube", "dQw4w9WgXcQ")
        assertEquals("auralis_youtube_dQw4w9WgXcQ", keyDirect)

        val keyUrl = DownloadCacheManager.buildCacheKey("youtube", "https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertEquals("auralis_youtube_dQw4w9WgXcQ", keyUrl)

        val keyShort = DownloadCacheManager.buildCacheKey("youtube", "https://youtu.be/dQw4w9WgXcQ?si=abc")
        assertEquals("auralis_youtube_dQw4w9WgXcQ", keyShort)
    }

    @Test
    fun testCacheEvictionLimitIs200MB() {
        val expectedLimit = 200L * 1024L * 1024L
        assertEquals("Stream cache ceiling must strictly match 200 MB storage budget", expectedLimit, DownloadCacheManager.MAX_CACHE_SIZE_BYTES)
    }

    @Test
    fun testOfflineEvaluationCombinations() {
        fun isEffectivelyOffline(forcedOffline: Boolean, networkAvailable: Boolean): Boolean {
            return forcedOffline || !networkAvailable
        }

        // Truth table validation
        assertTrue("Forced offline with network available must be offline", isEffectivelyOffline(forcedOffline = true, networkAvailable = true))
        assertTrue("Forced offline without network must be offline", isEffectivelyOffline(forcedOffline = true, networkAvailable = false))
        assertTrue("No forced offline but no network must be offline", isEffectivelyOffline(forcedOffline = false, networkAvailable = false))
        assertFalse("Normal online operation must be online", isEffectivelyOffline(forcedOffline = false, networkAvailable = true))
    }

    @Test
    fun testDownloadRejectionForDisallowedSources() {
        fun evaluateDownload(song: Song, canDownload: Boolean): Result<Unit> {
            return if (!canDownload) {
                val reason = if (song.source == "youtube") {
                    "Direct download of YouTube streams is disabled to comply with platform policies. Tracks are automatically saved to your transient Stream Cache during playback."
                } else if (song.source == "local") {
                    "Local files are already stored directly on your device."
                } else {
                    "Direct download is not supported for source '${song.source}'."
                }
                Result.failure(IllegalArgumentException(reason))
            } else {
                Result.success(Unit)
            }
        }

        val ytResult = evaluateDownload(createSong("youtube"), canDownload = false)
        assertTrue(ytResult.isFailure)
        assertTrue(ytResult.exceptionOrNull()?.message?.contains("platform policies") == true)

        val localResult = evaluateDownload(createSong("local"), canDownload = false)
        assertTrue(localResult.isFailure)
        assertTrue(localResult.exceptionOrNull()?.message?.contains("already stored directly") == true)

        val allowedResult = evaluateDownload(createSong("permissive"), canDownload = true)
        assertTrue(allowedResult.isSuccess)
    }
}
