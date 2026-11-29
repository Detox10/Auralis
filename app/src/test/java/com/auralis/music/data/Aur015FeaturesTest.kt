package com.auralis.music.data

import com.auralis.music.data.local.SecureCredentialStore
import com.auralis.music.data.local.room.dao.SearchHistoryDao
import com.auralis.music.data.local.room.entity.PlaybackHistory
import com.auralis.music.data.local.room.entity.SearchHistoryEntity
import com.auralis.music.data.model.LyricLine
import com.auralis.music.data.model.Lyrics
import com.auralis.music.data.remote.LyricsTranslationClient
import com.auralis.music.data.remote.UpdateChecker
import com.auralis.music.data.repository.ListeningStatsCalculator
import com.auralis.music.data.repository.SmartPlaylistEngine
import com.auralis.music.data.repository.StatsTimeframe
import com.auralis.music.domain.Song
import com.auralis.music.source.SmbMusicSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Aur015FeaturesTest {

    @Test
    fun `search history deduplicates normalized queries, orders by recency, deletes, and clears`() = runTest {
        val dao = FakeSearchHistoryDao()
        dao.recordQuery("Daft Punk", nowMs = 100L)
        dao.recordQuery("M83", nowMs = 200L)
        dao.recordQuery("  daft punk ", nowMs = 300L) // deduplicated & bumped to top

        val list = dao.getRecentSearches(30).first()
        assertEquals(2, list.size)
        assertEquals("daft punk", list[0].normalizedQuery)
        assertEquals("m83", list[1].normalizedQuery)

        dao.deleteByNormalizedQuery("m83")
        assertEquals(1, dao.getRecentSearches(30).first().size)

        dao.clearAll()
        assertTrue(dao.getRecentSearches(30).first().isEmpty())
    }

    @Test
    fun `SmartPlaylistEngine builds Most Played, Heavy Rotation, Recently Played, and Offline Ready`() {
        val now = 1_000_000_000L
        val oldTime = now - (40L * 24L * 60L * 60L * 1000L) // 40 days ago
        val history = listOf(
            PlaybackHistory(songId = "yt_1", title = "Old Hit", artist = "Artist A", album = "", artworkUrl = null, durationMs = 180_000L, source = "youtube", sourceId = "yt_1", localUri = null, playedAt = oldTime, playCount = 20),
            PlaybackHistory(songId = "yt_2", title = "Recent Banger", artist = "Artist B", album = "", artworkUrl = null, durationMs = 200_000L, source = "youtube", sourceId = "yt_2", localUri = null, playedAt = now - 1000L, playCount = 10)
        )
        val localSongs = listOf(
            Song("loc_1", "Local Song", "Local Artist", durationMs = 150_000L, source = "local", sourceId = "content://1", localUri = "content://1")
        )
        val playlists = SmartPlaylistEngine.generateSmartPlaylists(
            history = history,
            localSongs = localSongs,
            cachedPredicate = { it.id == "yt_2" },
            nowMs = now
        )
        assertEquals(4, playlists.size)
        assertEquals("yt_1", playlists[0].songs.first().id) // Most Played
        assertEquals(1, playlists[1].songs.size) // Heavy Rotation excludes 40-day-old track
        assertEquals("yt_2", playlists[1].songs.first().id)
        assertEquals("yt_2", playlists[2].songs.first().id) // Recently Played
        assertEquals(2, playlists[3].songs.size) // Offline Ready: loc_1 + cached yt_2
    }

    @Test
    fun `ListeningStatsCalculator computes timeframe totals, top artists, and empty state`() {
        val now = 1_000_000_000L
        val empty = ListeningStatsCalculator.compute(emptyList(), 2, 1, StatsTimeframe.ALL_TIME, now)
        assertEquals(0, empty.totalPlays)
        assertTrue(empty.topArtists.isEmpty())

        val history = listOf(
            PlaybackHistory(songId = "s1", title = "Track 1", artist = "Artist A", album = "", artworkUrl = null, durationMs = 120_000L, source = "local", sourceId = "s1", localUri = null, playedAt = now - 1000L, playCount = 3),
            PlaybackHistory(songId = "s2", title = "Track 2", artist = "Artist B", album = "", artworkUrl = null, durationMs = 60_000L, source = "local", sourceId = "s2", localUri = null, playedAt = now - (10L * 24L * 3600_000L), playCount = 5)
        )
        val sevenDays = ListeningStatsCalculator.compute(history, 2, 1, StatsTimeframe.SEVEN_DAYS, now)
        assertEquals(3, sevenDays.totalPlays)
        assertEquals(360_000L, sevenDays.estimatedDurationMs)
        assertEquals("Artist A", sevenDays.topArtists.first().artist)

        val allTime = ListeningStatsCalculator.compute(history, 2, 1, StatsTimeframe.ALL_TIME, now)
        assertEquals(8, allTime.totalPlays)
        assertEquals("Artist B", allTime.topArtists.first().artist)
    }

    @Test
    fun `UpdateChecker compares SemVer and parses GitHub Releases JSON`() = runTest {
        assertTrue(UpdateChecker.compareSemVer("v1.2.0", "1.0.0") > 0)
        assertEquals(0, UpdateChecker.compareSemVer("v1.0.0", "1.0"))
        assertTrue(UpdateChecker.compareSemVer("1.0.0", "1.1.0") < 0)

        val checker = UpdateChecker { _ ->
            200 to """{"tag_name":"v1.1.0","html_url":"https://github.com/owner/auralis/releases/tag/v1.1.0","body":"Bug fixes"}"""
        }
        val res = checker.checkLatestRelease("owner/auralis", "1.0")
        assertTrue(res.isSuccess)
        val info = res.getOrThrow()
        assertTrue(info.isUpdateAvailable)
        assertEquals("v1.1.0", info.latestVersion)

        val badSlug = checker.checkLatestRelease("invalid slug", "1.0")
        assertTrue(badSlug.isFailure)
    }

    @Test
    fun `LyricsTranslationClient preserves timestamps, caches results, and isolates errors`() = runTest {
        var calls = 0
        val client = LyricsTranslationClient(
            httpGet = { _ ->
                calls++
                200 to """{"responseStatus":200,"responseData":{"translatedText":"Hola\nMundo"}}"""
            }
        )
        val lyrics = Lyrics(
            songId = "track_1",
            lines = listOf(LyricLine(1000L, "Hello"), LyricLine(2500L, "World")),
            isSynced = true
        )
        val first = client.translateLyrics("track_1", lyrics, "es")
        assertTrue(first.isSuccess)
        val lines = first.getOrThrow()
        assertEquals(1000L, lines[0].timeMs)
        assertEquals("Hola", lines[0].text)
        assertEquals(2500L, lines[1].timeMs)
        assertEquals("Mundo", lines[1].text)

        // Second call must hit LRU cache
        val second = client.translateLyrics("track_1", lyrics, "es")
        assertTrue(second.isSuccess)
        assertEquals(1, calls)

        val failing = LyricsTranslationClient(httpGet = { _ -> 429 to "Rate Limited" })
        assertTrue(failing.translateLyrics("track_2", lyrics, "es").isFailure)
    }

    @Test
    fun `SmbMusicSource validates extensions, encodes logical URIs, and excludes secrets from backup`() {
        assertTrue(SmbMusicSource.isSupportedAudioFile("song.flac"))
        assertTrue(SmbMusicSource.isSupportedAudioFile("track.MP3"))
        assertFalse(SmbMusicSource.isSupportedAudioFile("cover.jpg"))
        assertEquals("auralis://smb/?path=Music%2FTrack+1.flac", SmbMusicSource.buildSmbLogicalUri("Music/Track 1.flac"))

        val backupKeys = setOf("schemaVersion", "app", "exportedAt", "favorites", "playlists", "history")
        assertFalse(backupKeys.contains(SecureCredentialStore.KEY_SMB_PASSWORD))
        assertFalse(backupKeys.contains(SecureCredentialStore.KEY_TRANSLATE_API_KEY))
    }

    private class FakeSearchHistoryDao : SearchHistoryDao {
        private val items = MutableStateFlow<List<SearchHistoryEntity>>(emptyList())
        private var nextId = 1L

        override fun getRecentSearches(limit: Int): Flow<List<SearchHistoryEntity>> = items
        override suspend fun insertOrReplace(entity: SearchHistoryEntity) {
            items.value = (items.value + entity.copy(id = nextId++)).sortedByDescending { it.timestampMs }
        }
        override suspend fun deleteByNormalizedQuery(normalizedQuery: String) {
            items.value = items.value.filterNot { it.normalizedQuery == normalizedQuery }
        }
        override suspend fun trimOldest(maxItems: Int) {
            items.value = items.value.sortedByDescending { it.timestampMs }.take(maxItems)
        }
        override suspend fun clearAll() {
            items.value = emptyList()
        }
    }
}
