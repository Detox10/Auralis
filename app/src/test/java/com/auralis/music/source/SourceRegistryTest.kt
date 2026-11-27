package com.auralis.music.source

import com.auralis.music.domain.Song
import com.auralis.music.domain.StreamResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class SourceRegistryTest {

    private class FakeSource(
        override val id: String,
        override val displayName: String = id,
        var isAvailableFlag: Boolean = true,
        var shouldThrowInSearch: Boolean = false,
        var shouldThrowInHealth: Boolean = false,
        var mockStreamResult: StreamResult? = null,
        var searchResults: List<Song> = emptyList()
    ) : MusicSource {
        override val canSearch: Boolean = true
        override val canStream: Boolean = true
        override val canDownload: Boolean = false
        override val hasMetadata: Boolean = true
        override val hasLyrics: Boolean = false
        override val supportsQualitySelection: Boolean = false
        override val requiresAuthentication: Boolean = false

        override suspend fun search(query: String): List<Song> {
            if (shouldThrowInSearch) throw IOException("Network error on $id")
            return searchResults
        }

        override suspend fun getStream(song: Song): StreamResult? {
            return mockStreamResult
        }

        override fun isAvailable(): Boolean = isAvailableFlag

        override suspend fun healthCheck(): Boolean {
            if (shouldThrowInHealth) throw RuntimeException("Health check crashed on $id")
            return isAvailableFlag
        }
    }

    private fun createSong(id: String, source: String): Song {
        return Song(
            id = id,
            title = "Test Song $id",
            artist = "Test Artist",
            album = "Test Album",
            artworkUrl = null,
            durationMs = 180000L,
            source = source,
            sourceId = "src_$id"
        )
    }

    @Test
    fun defaultSourcesEnabled_allKeysPresent() {
        val sourceA = FakeSource("local")
        val sourceB = FakeSource("youtube")
        val registry = SourceRegistry(mapOf("local" to sourceA, "youtube" to sourceB))

        val enabled = registry.enabledSources.value
        assertEquals(2, enabled.size)
        assertTrue(enabled.contains("local"))
        assertTrue(enabled.contains("youtube"))
        assertEquals(sourceA, registry.getSource("local"))
        assertEquals(sourceB, registry.getSource("youtube"))
    }

    @Test
    fun disableSource_removesFromEnabledSources_andGetSourceReturnsNull() {
        val sourceA = FakeSource("local")
        val sourceB = FakeSource("youtube")
        val registry = SourceRegistry(mapOf("local" to sourceA, "youtube" to sourceB))

        registry.setSourceEnabled("youtube", false)

        assertFalse(registry.enabledSources.value.contains("youtube"))
        assertTrue(registry.enabledSources.value.contains("local"))
        assertNull(registry.getSource("youtube"))
        assertEquals(sourceA, registry.getSource("local"))
    }

    @Test
    fun enableSource_restoresAccess() {
        val sourceA = FakeSource("local")
        val registry = SourceRegistry(mapOf("local" to sourceA))

        registry.setSourceEnabled("local", false)
        assertNull(registry.getSource("local"))

        registry.setSourceEnabled("local", true)
        assertEquals(sourceA, registry.getSource("local"))
        assertTrue(registry.enabledSources.value.contains("local"))
    }

    @Test
    fun searchAll_failureIsolation_whenOneSourceThrows_otherSourceStillSucceeds() = runTest {
        val songA = createSong("song_local", "local")
        val sourceA = FakeSource("local", searchResults = listOf(songA))
        val sourceB = FakeSource("youtube", shouldThrowInSearch = true)

        val registry = SourceRegistry(mapOf("local" to sourceA, "youtube" to sourceB))

        val results = registry.searchAll("query")

        assertEquals(2, results.size)
        assertTrue("Local source must succeed", results["local"]?.isSuccess == true)
        assertEquals(listOf(songA), results["local"]?.getOrNull())

        assertTrue("YouTube source must fail with exception", results["youtube"]?.isFailure == true)
        val exception = results["youtube"]?.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception is IOException)
        assertEquals("Network error on youtube", exception?.message)
    }

    @Test
    fun searchAll_skipsDisabledSources() = runTest {
        val songA = createSong("song_local", "local")
        val sourceA = FakeSource("local", searchResults = listOf(songA))
        val sourceB = FakeSource("youtube", searchResults = listOf(createSong("song_yt", "youtube")))

        val registry = SourceRegistry(mapOf("local" to sourceA, "youtube" to sourceB))
        registry.setSourceEnabled("youtube", false)

        val results = registry.searchAll("test")

        assertEquals(1, results.size)
        assertTrue(results.containsKey("local"))
        assertFalse(results.containsKey("youtube"))
    }

    @Test
    fun searchAll_unavailableSourceReturnsFailure() = runTest {
        val sourceA = FakeSource("local", isAvailableFlag = false)
        val registry = SourceRegistry(mapOf("local" to sourceA))

        val results = registry.searchAll("query")
        assertTrue(results["local"]?.isFailure == true)
        assertEquals("Source not available", results["local"]?.exceptionOrNull()?.message)
    }

    @Test
    fun searchSource_disabledOrUnavailable_fails() = runTest {
        val sourceA = FakeSource("local", isAvailableFlag = true)
        val registry = SourceRegistry(mapOf("local" to sourceA))

        // Disabled
        registry.setSourceEnabled("local", false)
        val resDisabled = registry.searchSource("local", "query")
        assertTrue(resDisabled.isFailure)
        assertEquals("Source not enabled or found", resDisabled.exceptionOrNull()?.message)

        // Enabled but unavailable
        registry.setSourceEnabled("local", true)
        sourceA.isAvailableFlag = false
        val resUnavailable = registry.searchSource("local", "query")
        assertTrue(resUnavailable.isFailure)
        assertEquals("Source not available", resUnavailable.exceptionOrNull()?.message)
    }

    @Test
    fun searchSource_success() = runTest {
        val song = createSong("1", "local")
        val sourceA = FakeSource("local", searchResults = listOf(song))
        val registry = SourceRegistry(mapOf("local" to sourceA))

        val result = registry.searchSource("local", "query")
        assertTrue(result.isSuccess)
        assertEquals(listOf(song), result.getOrNull())
    }

    @Test
    fun getStream_sourceDisabled_returnsFailure() = runTest {
        val song = createSong("1", "youtube")
        val source = FakeSource("youtube")
        val registry = SourceRegistry(mapOf("youtube" to source))
        registry.setSourceEnabled("youtube", false)

        val res = registry.getStream(song)
        assertTrue(res.isFailure)
        assertEquals("Source not enabled or found", res.exceptionOrNull()?.message)
    }

    @Test
    fun getStream_nullStream_returnsFailure() = runTest {
        val song = createSong("1", "youtube")
        val source = FakeSource("youtube", mockStreamResult = null)
        val registry = SourceRegistry(mapOf("youtube" to source))

        val res = registry.getStream(song)
        assertTrue(res.isFailure)
        assertEquals("Stream is null", res.exceptionOrNull()?.message)
    }

    @Test
    fun getStream_validStream_returnsSuccess() = runTest {
        val song = createSong("1", "youtube")
        val stream = StreamResult(
            mediaUri = "https://example.com/audio.m4a",
            title = "Test Song 1",
            durationMs = 180000L,
            mimeType = "audio/mp4",
            bitrate = 128000,
            source = "youtube"
        )
        val source = FakeSource("youtube", mockStreamResult = stream)
        val registry = SourceRegistry(mapOf("youtube" to source))

        val res = registry.getStream(song)
        assertTrue(res.isSuccess)
        assertEquals("https://example.com/audio.m4a", res.getOrNull()?.mediaUri)
    }

    @Test
    fun healthCheck_failureIsolation_crashedSourceReturnsFalse_healthySourceReturnsTrue() = runTest {
        val sourceA = FakeSource("local", isAvailableFlag = true)
        val sourceB = FakeSource("youtube", shouldThrowInHealth = true)
        val registry = SourceRegistry(mapOf("local" to sourceA, "youtube" to sourceB))

        val health = registry.healthCheck()
        assertEquals(2, health.size)
        assertEquals(true, health["local"])
        assertEquals(false, health["youtube"])
    }
}
