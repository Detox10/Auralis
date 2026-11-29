package com.auralis.music.data.repository

import com.auralis.music.data.local.room.dao.PlaylistDao
import com.auralis.music.data.local.room.dao.SyncedYouTubeDao
import com.auralis.music.data.local.room.entity.Playlist
import com.auralis.music.data.local.room.entity.PlaylistSong
import com.auralis.music.data.local.room.entity.SyncedYouTubePlaylistEntity
import com.auralis.music.data.local.room.entity.SyncedYouTubeTrackEntity
import com.auralis.music.data.remote.GoogleAuthManager
import com.auralis.music.data.remote.YouTubeAccountSyncClient
import com.auralis.music.domain.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class YouTubeSyncSummary(
    val likedCount: Int,
    val playlistsCount: Int,
    val totalTracksCount: Int
)

class SyncedYouTubeRepository(
    private val syncedYouTubeDao: SyncedYouTubeDao,
    private val playlistDao: PlaylistDao,
    private val syncClient: YouTubeAccountSyncClient = YouTubeAccountSyncClient()
) {

    fun getSyncedPlaylists(): Flow<List<SyncedYouTubePlaylistEntity>> =
        syncedYouTubeDao.getAllPlaylists()

    fun getTracksForPlaylist(playlistId: String): Flow<List<SyncedYouTubeTrackEntity>> =
        syncedYouTubeDao.getTracksForPlaylist(playlistId)

    suspend fun syncWithAccessToken(accessToken: String): Result<YouTubeSyncSummary> =
        withContext(Dispatchers.IO) {
            val likedResult = syncClient.fetchLikedVideos(accessToken)
            if (likedResult.isFailure) {
                return@withContext Result.failure(likedResult.exceptionOrNull() ?: Exception("Failed to sync Liked Videos"))
            }
            val likedSongs = likedResult.getOrThrow()

            val playlistsResult = syncClient.fetchUserPlaylists(accessToken)
            if (playlistsResult.isFailure) {
                return@withContext Result.failure(playlistsResult.exceptionOrNull() ?: Exception("Failed to sync YouTube Playlists"))
            }
            val remotePlaylists = playlistsResult.getOrThrow()

            val now = System.currentTimeMillis()
            val playlistEntities = mutableListOf<SyncedYouTubePlaylistEntity>()
            val trackEntities = mutableListOf<SyncedYouTubeTrackEntity>()

            playlistEntities.add(
                SyncedYouTubePlaylistEntity(
                    playlistId = YouTubeAccountSyncClient.LIKED_PLAYLIST_ID,
                    title = YouTubeAccountSyncClient.LIKED_PLAYLIST_TITLE,
                    artworkUrl = likedSongs.firstOrNull()?.artworkUrl,
                    itemCount = likedSongs.size,
                    syncedAt = now
                )
            )
            likedSongs.forEachIndexed { idx, song ->
                trackEntities.add(song.toSyncedTrackEntity(YouTubeAccountSyncClient.LIKED_PLAYLIST_ID, idx))
            }

            for (remote in remotePlaylists) {
                val tracksRes = syncClient.fetchPlaylistTracks(accessToken, remote.playlistId)
                val tracks = tracksRes.getOrElse { emptyList() }
                playlistEntities.add(
                    SyncedYouTubePlaylistEntity(
                        playlistId = remote.playlistId,
                        title = remote.title,
                        artworkUrl = remote.artworkUrl ?: tracks.firstOrNull()?.artworkUrl,
                        itemCount = tracks.size,
                        syncedAt = now
                    )
                )
                tracks.forEachIndexed { idx, song ->
                    trackEntities.add(song.toSyncedTrackEntity(remote.playlistId, idx))
                }
            }

            syncedYouTubeDao.replaceAllSyncedData(playlistEntities, trackEntities)
            Result.success(
                YouTubeSyncSummary(
                    likedCount = likedSongs.size,
                    playlistsCount = remotePlaylists.size,
                    totalTracksCount = trackEntities.size
                )
            )
        }

    suspend fun syncFromAuthManager(authManager: GoogleAuthManager): Result<YouTubeSyncSummary> {
        val tokenRes = authManager.ensureValidAccessToken()
        val token = tokenRes.getOrElse { return Result.failure(it) }
        val syncRes = syncWithAccessToken(token)
        if (syncRes.isSuccess) {
            authManager.markSyncedNow()
        }
        return syncRes
    }

    suspend fun importToLocalPlaylist(remotePlaylistId: String, localName: String): Result<Int> =
        withContext(Dispatchers.IO) {
            val tracks = syncedYouTubeDao.getTracksForPlaylistOnce(remotePlaylistId)
            if (tracks.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("No synced tracks found to import."))
            }
            val now = System.currentTimeMillis()
            val localId = playlistDao.insertPlaylist(
                Playlist(
                    name = localName.ifBlank { "Imported YouTube Playlist" },
                    createdAt = now,
                    updatedAt = now
                )
            )
            tracks.forEachIndexed { idx, track ->
                playlistDao.insertPlaylistSong(
                    PlaylistSong(
                        playlistId = localId,
                        songId = track.songId,
                        title = track.title,
                        artist = track.artist,
                        album = "",
                        artworkUrl = track.artworkUrl,
                        durationMs = track.durationMs,
                        source = track.source,
                        sourceId = track.sourceId,
                        localUri = null,
                        position = idx,
                        addedAt = now
                    )
                )
            }
            Result.success(tracks.size)
        }

    suspend fun clearSyncedData() = withContext(Dispatchers.IO) {
        syncedYouTubeDao.clearAllTracks()
        syncedYouTubeDao.clearAllPlaylists()
    }

    private fun Song.toSyncedTrackEntity(playlistId: String, position: Int): SyncedYouTubeTrackEntity {
        return SyncedYouTubeTrackEntity(
            playlistId = playlistId,
            songId = id,
            title = title,
            artist = artist,
            artworkUrl = artworkUrl,
            durationMs = durationMs,
            source = source,
            sourceId = sourceId,
            position = position
        )
    }
}
