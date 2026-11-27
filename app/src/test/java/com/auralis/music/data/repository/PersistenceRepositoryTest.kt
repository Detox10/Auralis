package com.auralis.music.data.repository

import com.auralis.music.data.local.room.dao.FavoriteDao
import com.auralis.music.data.local.room.dao.PlaybackHistoryDao
import com.auralis.music.data.local.room.dao.PlaylistDao
import com.auralis.music.data.local.room.dao.QueueDao
import com.auralis.music.data.local.room.entity.Favorite
import com.auralis.music.data.local.room.entity.PlaybackHistory
import com.auralis.music.data.local.room.entity.Playlist
import com.auralis.music.data.local.room.entity.PlaylistSong
import com.auralis.music.data.local.room.entity.QueueItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PersistenceRepositoryTest {

    // --- Fakes ---

    private class FakePlaylistDao : PlaylistDao {
        val playlists = mutableListOf<Playlist>()
        val playlistSongs = mutableListOf<PlaylistSong>()
        private var nextPlaylistId = 1L
        private var nextSongEntryId = 1L

        private val playlistsFlow = MutableStateFlow<List<Playlist>>(emptyList())
        private val songsFlow = MutableStateFlow<List<PlaylistSong>>(emptyList())

        private fun updateFlows() {
            playlistsFlow.value = playlists.sortedByDescending { it.updatedAt }
            songsFlow.value = playlistSongs.toList()
        }

        override fun getPlaylists(): Flow<List<Playlist>> = playlistsFlow

        override suspend fun insertPlaylist(playlist: Playlist): Long {
            val id = if (playlist.id == 0L) nextPlaylistId++ else playlist.id
            val stored = playlist.copy(id = id)
            playlists.removeAll { it.id == id }
            playlists.add(stored)
            updateFlows()
            return id
        }

        override suspend fun deletePlaylist(playlist: Playlist) {
            playlists.removeAll { it.id == playlist.id }
            playlistSongs.removeAll { it.playlistId == playlist.id }
            updateFlows()
        }

        override fun getPlaylistSongs(playlistId: Long): Flow<List<PlaylistSong>> {
            return songsFlow.map { list ->
                list.filter { it.playlistId == playlistId }.sortedBy { it.position }
            }
        }

        override suspend fun countSongInPlaylist(playlistId: Long, songId: String): Int {
            return playlistSongs.count { it.playlistId == playlistId && it.songId == songId }
        }

        override suspend fun insertPlaylistSong(song: PlaylistSong) {
            val id = if (song.id == 0L) nextSongEntryId++ else song.id
            val stored = song.copy(id = id)
            playlistSongs.add(stored)
            updateFlows()
        }

        override suspend fun removeSongFromPlaylist(playlistSongId: Long) {
            playlistSongs.removeAll { it.id == playlistSongId }
            updateFlows()
        }
    }

    private class FakeFavoriteDao : FavoriteDao {
        val favorites = mutableListOf<Favorite>()
        private val flow = MutableStateFlow<List<Favorite>>(emptyList())

        private fun update() {
            flow.value = favorites.sortedByDescending { it.addedAt }
        }

        override fun getFavorites(): Flow<List<Favorite>> = flow

        override fun isFavorite(songId: String): Flow<Boolean> {
            return flow.map { list -> list.any { it.songId == songId } }
        }

        override suspend fun insert(favorite: Favorite) {
            favorites.removeAll { it.songId == favorite.songId }
            favorites.add(favorite)
            update()
        }

        override suspend fun removeBySongId(songId: String) {
            favorites.removeAll { it.songId == songId }
            update()
        }
    }

    private class FakePlaybackHistoryDao : PlaybackHistoryDao {
        val historyList = mutableListOf<PlaybackHistory>()
        private var nextId = 1L
        private val flow = MutableStateFlow<List<PlaybackHistory>>(emptyList())

        private fun update() {
            flow.value = historyList.toList()
        }

        override fun getRecentHistory(limit: Int): Flow<List<PlaybackHistory>> {
            return flow.map { list ->
                list.sortedByDescending { it.playedAt }.take(limit)
            }
        }

        override fun getMostPlayedHistory(limit: Int): Flow<List<PlaybackHistory>> {
            return flow.map { list ->
                list.sortedByDescending { it.playCount }.take(limit)
            }
        }

        override suspend fun getBySongId(songId: String): PlaybackHistory? {
            return historyList.firstOrNull { it.songId == songId }
        }

        override suspend fun insert(history: PlaybackHistory) {
            val id = if (history.id == 0L) nextId++ else history.id
            val stored = history.copy(id = id)
            historyList.removeAll { it.songId == history.songId }
            historyList.add(stored)
            update()
        }

        override suspend fun deleteBySongId(songId: String) {
            historyList.removeAll { it.songId == songId }
            update()
        }

        override suspend fun clearHistory() {
            historyList.clear()
            update()
        }
    }

    private class FakeQueueDao : QueueDao {
        val queueItems = mutableListOf<QueueItem>()
        private val flow = MutableStateFlow<List<QueueItem>>(emptyList())

        private fun update() {
            flow.value = queueItems.sortedBy { it.position }
        }

        override fun getQueue(): Flow<List<QueueItem>> = flow

        override suspend fun insertAll(items: List<QueueItem>) {
            queueItems.addAll(items)
            update()
        }

        override suspend fun clearQueue() {
            queueItems.clear()
            update()
        }
    }

    // --- Tests ---

    private lateinit var playlistDao: FakePlaylistDao
    private lateinit var playlistRepo: PlaylistRepository

    private lateinit var favoriteDao: FakeFavoriteDao
    private lateinit var favoriteRepo: FavoriteRepository

    private lateinit var historyDao: FakePlaybackHistoryDao
    private lateinit var historyRepo: HistoryRepository

    private lateinit var queueDao: FakeQueueDao
    private lateinit var queueRepo: QueueRepository

    @Before
    fun setup() {
        playlistDao = FakePlaylistDao()
        playlistRepo = PlaylistRepository(playlistDao)

        favoriteDao = FakeFavoriteDao()
        favoriteRepo = FavoriteRepository(favoriteDao)

        historyDao = FakePlaybackHistoryDao()
        historyRepo = HistoryRepository(historyDao)

        queueDao = FakeQueueDao()
        queueRepo = QueueRepository(queueDao)
    }

    private fun makePlaylist(name: String, createdAt: Long = 1000L, updatedAt: Long = 1000L) =
        Playlist(name = name, createdAt = createdAt, updatedAt = updatedAt)

    private fun makePlaylistSong(
        playlistId: Long,
        songId: String,
        title: String,
        artist: String,
        position: Int = 0,
        album: String = "Test Album",
        artworkUrl: String? = null,
        durationMs: Long = 180000L,
        source: String = "local",
        sourceId: String = songId,
        localUri: String? = null,
        addedAt: Long = 1000L
    ) = PlaylistSong(
        playlistId = playlistId,
        position = position,
        songId = songId,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        durationMs = durationMs,
        source = source,
        sourceId = sourceId,
        localUri = localUri,
        addedAt = addedAt
    )

    private fun makeFavorite(
        songId: String,
        title: String,
        artist: String,
        album: String = "Test Album",
        artworkUrl: String? = null,
        durationMs: Long = 180000L,
        source: String = "local",
        sourceId: String = songId,
        localUri: String? = null,
        addedAt: Long = 5000L
    ) = Favorite(
        songId = songId,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        durationMs = durationMs,
        source = source,
        sourceId = sourceId,
        localUri = localUri,
        addedAt = addedAt
    )

    private fun makeHistory(
        songId: String,
        title: String,
        artist: String,
        playedAt: Long = 1000L,
        album: String = "Test Album",
        artworkUrl: String? = null,
        durationMs: Long = 180000L,
        source: String = "local",
        sourceId: String = songId,
        localUri: String? = null,
        playCount: Int = 1
    ) = PlaybackHistory(
        songId = songId,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        durationMs = durationMs,
        source = source,
        sourceId = sourceId,
        localUri = localUri,
        playedAt = playedAt,
        playCount = playCount
    )

    private fun makeQueueItem(
        position: Int,
        songId: String,
        title: String,
        artist: String,
        album: String = "Test Album",
        artworkUrl: String? = null,
        durationMs: Long = 180000L,
        source: String = "local",
        sourceId: String = songId,
        localUri: String? = null
    ) = QueueItem(
        position = position,
        songId = songId,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        durationMs = durationMs,
        source = source,
        sourceId = sourceId,
        localUri = localUri
    )

    // A. Playlist Tests
    @Test
    fun testCreateAndGetPlaylists() = runBlocking {
        val p1 = makePlaylist("Chill Beats", createdAt = 1000L, updatedAt = 1000L)
        val p2 = makePlaylist("Workout", createdAt = 2000L, updatedAt = 2000L)

        val id1 = playlistRepo.createPlaylist(p1)
        val id2 = playlistRepo.createPlaylist(p2)

        assertTrue(id1 > 0)
        assertTrue(id2 > id1)

        val list = playlistRepo.getPlaylists().first()
        assertEquals(2, list.size)
        assertEquals("Workout", list[0].name) // ordered by updatedAt DESC
    }

    @Test
    fun testAddSongToPlaylistAndOrder() = runBlocking {
        val playlistId = playlistRepo.createPlaylist(makePlaylist("Favorites 2026"))

        val song1 = makePlaylistSong(playlistId = playlistId, songId = "s1", title = "Song One", artist = "Artist A")
        val song2 = makePlaylistSong(playlistId = playlistId, songId = "s2", title = "Song Two", artist = "Artist B")

        playlistRepo.addSongToPlaylist(song1)
        playlistRepo.addSongToPlaylist(song2)

        val songs = playlistRepo.getPlaylistSongs(playlistId).first()
        assertEquals(2, songs.size)
        assertEquals("Song One", songs[0].title)
        assertEquals(0, songs[0].position)
        assertEquals("Song Two", songs[1].title)
        assertEquals(1, songs[1].position)
    }

    @Test
    fun testAddDuplicateSongToPlaylistIgnored() = runBlocking {
        val playlistId = playlistRepo.createPlaylist(makePlaylist("Unique Tracks"))
        val song = makePlaylistSong(playlistId = playlistId, songId = "dup1", title = "Song", artist = "Artist")

        playlistRepo.addSongToPlaylist(song)
        playlistRepo.addSongToPlaylist(song) // Duplicate attempt

        val songs = playlistRepo.getPlaylistSongs(playlistId).first()
        assertEquals(1, songs.size)
    }

    @Test
    fun testRemoveSongFromPlaylist() = runBlocking {
        val playlistId = playlistRepo.createPlaylist(makePlaylist("Test List"))
        val song = makePlaylistSong(playlistId = playlistId, songId = "s1", title = "To Remove", artist = "Artist")
        playlistRepo.addSongToPlaylist(song)

        val songsBefore = playlistRepo.getPlaylistSongs(playlistId).first()
        assertEquals(1, songsBefore.size)

        playlistRepo.removeSongFromPlaylist(songsBefore[0].id)

        val songsAfter = playlistRepo.getPlaylistSongs(playlistId).first()
        assertTrue(songsAfter.isEmpty())
    }

    @Test
    fun testDeletePlaylistCascadesSongs() = runBlocking {
        val playlistId = playlistRepo.createPlaylist(makePlaylist("Temporary"))
        val song = makePlaylistSong(playlistId = playlistId, songId = "s1", title = "Song", artist = "Artist")
        playlistRepo.addSongToPlaylist(song)

        val playlist = playlistRepo.getPlaylists().first().first()
        playlistRepo.deletePlaylist(playlist)

        assertTrue(playlistRepo.getPlaylists().first().isEmpty())
        assertTrue(playlistRepo.getPlaylistSongs(playlistId).first().isEmpty())
    }

    // B. Favorite Tests
    @Test
    fun testAddAndRemoveFavorite() = runBlocking {
        val fav = makeFavorite(
            songId = "yt_123",
            title = "Midnight City",
            artist = "M83",
            addedAt = 5000L
        )

        favoriteRepo.addFavorite(fav)
        val listAfterAdd = favoriteRepo.getFavorites().first()
        assertEquals(1, listAfterAdd.size)
        assertEquals("yt_123", listAfterAdd[0].songId)

        favoriteRepo.removeFavorite("yt_123")
        val listAfterRemove = favoriteRepo.getFavorites().first()
        assertTrue(listAfterRemove.isEmpty())
    }

    // C. History Tests
    @Test
    fun testAddNewHistoryTrackStartsAtPlayCountOne() = runBlocking {
        val track = makeHistory(
            songId = "track_1",
            title = "Solar Sailer",
            artist = "Daft Punk",
            playedAt = 1000L
        )

        historyRepo.addHistory(track)

        val history = historyRepo.getHistory().first()
        assertEquals(1, history.size)
        assertEquals(1, history[0].playCount)
    }

    @Test
    fun testDuplicateHistoryIncrementsPlayCountAndUpdatesTimestamp() = runBlocking {
        val track1 = makeHistory(songId = "track_1", title = "Song", artist = "Artist", playedAt = 1000L)
        val track2 = makeHistory(songId = "track_1", title = "Song", artist = "Artist", playedAt = 5000L)

        historyRepo.addHistory(track1)
        historyRepo.addHistory(track2)

        val history = historyRepo.getHistory().first()
        assertEquals(1, history.size)
        assertEquals(2, history[0].playCount)
        assertEquals(5000L, history[0].playedAt)
    }

    @Test
    fun testMostPlayedHistoryRanking() = runBlocking {
        historyRepo.addHistory(makeHistory(songId = "A", title = "Song A", artist = "A", playedAt = 100L))
        historyRepo.addHistory(makeHistory(songId = "B", title = "Song B", artist = "B", playedAt = 200L))
        historyRepo.addHistory(makeHistory(songId = "B", title = "Song B", artist = "B", playedAt = 300L)) // B played twice

        val mostPlayed = historyRepo.getMostPlayed().first()
        assertEquals(2, mostPlayed.size)
        assertEquals("B", mostPlayed[0].songId)
        assertEquals(2, mostPlayed[0].playCount)
        assertEquals("A", mostPlayed[1].songId)
        assertEquals(1, mostPlayed[1].playCount)
    }

    @Test
    fun testClearHistory() = runBlocking {
        historyRepo.addHistory(makeHistory(songId = "A", title = "A", artist = "A"))
        historyRepo.addHistory(makeHistory(songId = "B", title = "B", artist = "B"))

        assertEquals(2, historyRepo.getHistory().first().size)
        historyRepo.clearHistory()
        assertTrue(historyRepo.getHistory().first().isEmpty())
    }

    // D. Queue Tests
    @Test
    fun testSaveQueueReplacesOldQueueAndPreservesOrder() = runBlocking {
        val initialItems = listOf(
            makeQueueItem(position = 0, songId = "old_1", title = "Old 1", artist = "Old Artist")
        )
        queueRepo.saveQueue(initialItems)
        assertEquals(1, queueRepo.getQueue().first().size)

        val newItems = listOf(
            makeQueueItem(position = 0, songId = "new_1", title = "Track 1", artist = "Artist 1"),
            makeQueueItem(position = 1, songId = "new_2", title = "Track 2", artist = "Artist 2"),
            makeQueueItem(position = 2, songId = "new_3", title = "Track 3", artist = "Artist 3")
        )
        queueRepo.saveQueue(newItems)

        val queue = queueRepo.getQueue().first()
        assertEquals(3, queue.size)
        assertEquals("new_1", queue[0].songId)
        assertEquals("new_2", queue[1].songId)
        assertEquals("new_3", queue[2].songId)
    }

    @Test
    fun testClearQueue() = runBlocking {
        queueRepo.saveQueue(listOf(makeQueueItem(position = 0, songId = "s1", title = "T", artist = "A")))
        assertEquals(1, queueRepo.getQueue().first().size)

        queueRepo.clearQueue()
        assertTrue(queueRepo.getQueue().first().isEmpty())
    }
}
