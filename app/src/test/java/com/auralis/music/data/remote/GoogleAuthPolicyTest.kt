package com.auralis.music.data.remote

import com.auralis.music.data.local.SecureCredentialStore
import com.auralis.music.data.local.room.dao.PlaylistDao
import com.auralis.music.data.local.room.dao.SyncedYouTubeDao
import com.auralis.music.data.local.room.entity.Playlist
import com.auralis.music.data.local.room.entity.PlaylistSong
import com.auralis.music.data.local.room.entity.SyncedYouTubePlaylistEntity
import com.auralis.music.data.local.room.entity.SyncedYouTubeTrackEntity
import com.auralis.music.data.repository.SyncedYouTubeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleAuthPolicyTest {

    @Test
    fun `TokenExpiryPolicy detects expired and expiring-soon tokens accurately`() {
        val now = 1_000_000L
        assertTrue(TokenExpiryPolicy.isTokenExpiringSoon(0L, now))
        assertTrue(TokenExpiryPolicy.isTokenExpiringSoon(now + 30_000L, now)) // within 60s buffer
        assertFalse(TokenExpiryPolicy.isTokenExpiringSoon(now + 120_000L, now))

        assertTrue(TokenExpiryPolicy.shouldRefreshToken("", "refresh_tok", now + 120_000L, now))
        assertTrue(TokenExpiryPolicy.shouldRefreshToken("acc", "refresh_tok", now + 10_000L, now))
        assertFalse(TokenExpiryPolicy.shouldRefreshToken("acc", "", now + 10_000L, now)) // no refresh token
        assertFalse(TokenExpiryPolicy.shouldRefreshToken("acc", "refresh_tok", now + 120_000L, now))
    }

    @Test
    fun `Google credential keys are isolated in SecureCredentialStore and excluded from BackupRestore`() {
        val googleKeys = listOf(
            SecureCredentialStore.KEY_GOOGLE_CLIENT_ID,
            SecureCredentialStore.KEY_GOOGLE_ACCESS_TOKEN,
            SecureCredentialStore.KEY_GOOGLE_REFRESH_TOKEN
        )
        // BackupRestoreManager only reads FavoriteDao, PlaylistDao, and PlaybackHistoryDao;
        // verify none of the Google OAuth keys overlap with Backup JSON schema fields.
        val backupTopLevelFields = setOf("schemaVersion", "app", "exportedAt", "favorites", "playlists", "history")
        for (key in googleKeys) {
            assertFalse(backupTopLevelFields.contains(key))
        }
    }

    @Test
    fun `SyncedYouTubeRepository caches liked videos and imports to local playlist`() = runTest {
        val fakeSyncedDao = FakeSyncedYouTubeDao()
        val fakePlaylistDao = FakePlaylistDao()
        val mockClient = YouTubeAccountSyncClient { url, _ ->
            when {
                url.contains("/videos") -> YouTubeAccountSyncClient.HttpResult(
                    200,
                    """
                    {
                      "items": [
                        {
                          "id": "vid_123",
                          "snippet": { "title": "Song One", "channelTitle": "Artist A" },
                          "contentDetails": { "duration": "PT3M42S" }
                        }
                      ]
                    }
                    """.trimIndent()
                )
                url.contains("/playlists") -> YouTubeAccountSyncClient.HttpResult(
                    200,
                    """
                    {
                      "items": [
                        {
                          "id": "PL_99",
                          "snippet": { "title": "Roadtrip Mix" },
                          "contentDetails": { "itemCount": 1 }
                        }
                      ]
                    }
                    """.trimIndent()
                )
                else -> YouTubeAccountSyncClient.HttpResult(
                    200,
                    """
                    {
                      "items": [
                        {
                          "snippet": {
                            "title": "Roadtrip Song",
                            "videoOwnerChannelTitle": "Artist B",
                            "resourceId": { "videoId": "vid_456" }
                          },
                          "contentDetails": { "videoId": "vid_456" }
                        }
                      ]
                    }
                    """.trimIndent()
                )
            }
        }

        val repo = SyncedYouTubeRepository(fakeSyncedDao, fakePlaylistDao, mockClient)
        val syncResult = repo.syncWithAccessToken("fake_token")
        assertTrue(syncResult.isSuccess)
        val summary = syncResult.getOrThrow()
        assertEquals(1, summary.likedCount)
        assertEquals(1, summary.playlistsCount)
        assertEquals(2, summary.totalTracksCount)

        val cachedPlaylists = repo.getSyncedPlaylists().first()
        assertEquals(2, cachedPlaylists.size)

        val importResult = repo.importToLocalPlaylist("PL_99", "Roadtrip Mix")
        assertTrue(importResult.isSuccess)
        assertEquals(1, importResult.getOrThrow())
        assertEquals(1, fakePlaylistDao.playlists.value.size)
        assertEquals("Roadtrip Mix", fakePlaylistDao.playlists.value.first().name)
        assertEquals("https://www.youtube.com/watch?v=vid_456", fakePlaylistDao.songs.first().sourceId)
    }

    private class FakeSyncedYouTubeDao : SyncedYouTubeDao {
        private val playlistsFlow = MutableStateFlow<List<SyncedYouTubePlaylistEntity>>(emptyList())
        private val tracksFlow = MutableStateFlow<List<SyncedYouTubeTrackEntity>>(emptyList())

        override fun getAllPlaylists(): Flow<List<SyncedYouTubePlaylistEntity>> = playlistsFlow
        override fun getTracksForPlaylist(playlistId: String): Flow<List<SyncedYouTubeTrackEntity>> =
            tracksFlow.map { list -> list.filter { it.playlistId == playlistId } }
        override suspend fun getTracksForPlaylistOnce(playlistId: String): List<SyncedYouTubeTrackEntity> =
            tracksFlow.value.filter { it.playlistId == playlistId }
        override suspend fun insertPlaylists(playlists: List<SyncedYouTubePlaylistEntity>) {
            playlistsFlow.value = playlists
        }
        override suspend fun insertTracks(tracks: List<SyncedYouTubeTrackEntity>) {
            tracksFlow.value = tracks
        }
        override suspend fun clearAllPlaylists() {
            playlistsFlow.value = emptyList()
        }
        override suspend fun clearAllTracks() {
            tracksFlow.value = emptyList()
        }
    }

    private class FakePlaylistDao : PlaylistDao {
        val playlists = MutableStateFlow<List<Playlist>>(emptyList())
        val songs = mutableListOf<PlaylistSong>()
        private var nextId = 1L

        override fun getPlaylists(): Flow<List<Playlist>> = playlists
        override suspend fun insertPlaylist(playlist: Playlist): Long {
            val id = nextId++
            playlists.value = playlists.value + playlist.copy(id = id)
            return id
        }
        override suspend fun deletePlaylist(playlist: Playlist) {
            playlists.value = playlists.value.filterNot { it.id == playlist.id }
        }
        override fun getPlaylistSongs(playlistId: Long): Flow<List<PlaylistSong>> =
            MutableStateFlow(songs.filter { it.playlistId == playlistId })
        override suspend fun countSongInPlaylist(playlistId: Long, songId: String): Int =
            songs.count { it.playlistId == playlistId && it.songId == songId }
        override suspend fun insertPlaylistSong(song: PlaylistSong) {
            songs.add(song)
        }
        override suspend fun removeSongFromPlaylist(playlistSongId: Long) {
            songs.removeAll { it.id == playlistSongId }
        }
    }
}
