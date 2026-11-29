package com.auralis.music.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.auralis.music.data.local.room.entity.SyncedYouTubePlaylistEntity
import com.auralis.music.data.local.room.entity.SyncedYouTubeTrackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncedYouTubeDao {
    @Query("SELECT * FROM synced_youtube_playlists ORDER BY CASE WHEN playlistId = 'YT_LIKED_VIDEOS' THEN 0 ELSE 1 END, syncedAt DESC")
    fun getAllPlaylists(): Flow<List<SyncedYouTubePlaylistEntity>>

    @Query("SELECT * FROM synced_youtube_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    fun getTracksForPlaylist(playlistId: String): Flow<List<SyncedYouTubeTrackEntity>>

    @Query("SELECT * FROM synced_youtube_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getTracksForPlaylistOnce(playlistId: String): List<SyncedYouTubeTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylists(playlists: List<SyncedYouTubePlaylistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<SyncedYouTubeTrackEntity>)

    @Query("DELETE FROM synced_youtube_playlists")
    suspend fun clearAllPlaylists()

    @Query("DELETE FROM synced_youtube_tracks")
    suspend fun clearAllTracks()

    @Transaction
    suspend fun replaceAllSyncedData(
        playlists: List<SyncedYouTubePlaylistEntity>,
        tracks: List<SyncedYouTubeTrackEntity>
    ) {
        clearAllTracks()
        clearAllPlaylists()
        if (playlists.isNotEmpty()) insertPlaylists(playlists)
        if (tracks.isNotEmpty()) insertTracks(tracks)
    }
}
