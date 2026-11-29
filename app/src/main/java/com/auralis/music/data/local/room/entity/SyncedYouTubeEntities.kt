package com.auralis.music.data.local.room.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "synced_youtube_playlists")
data class SyncedYouTubePlaylistEntity(
    @PrimaryKey val playlistId: String,
    val title: String,
    val artworkUrl: String? = null,
    val itemCount: Int = 0,
    val syncedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "synced_youtube_tracks",
    foreignKeys = [
        ForeignKey(
            entity = SyncedYouTubePlaylistEntity::class,
            parentColumns = ["playlistId"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["playlistId"])]
)
data class SyncedYouTubeTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: String,
    val songId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val source: String = "youtube",
    val sourceId: String,
    val position: Int = 0
)
