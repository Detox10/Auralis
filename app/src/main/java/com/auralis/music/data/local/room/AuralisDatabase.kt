package com.auralis.music.data.local.room

import androidx.room.Database
import androidx.room.RoomDatabase
import com.auralis.music.data.local.room.dao.DownloadRecordDao
import com.auralis.music.data.local.room.dao.FavoriteDao
import com.auralis.music.data.local.room.dao.PlaybackHistoryDao
import com.auralis.music.data.local.room.dao.PlaylistDao
import com.auralis.music.data.local.room.dao.QueueDao
import com.auralis.music.data.local.room.dao.SourceConfigDao
import com.auralis.music.data.local.room.entity.DownloadRecord
import com.auralis.music.data.local.room.entity.Favorite
import com.auralis.music.data.local.room.entity.PlaybackHistory
import com.auralis.music.data.local.room.entity.Playlist
import com.auralis.music.data.local.room.entity.PlaylistSong
import com.auralis.music.data.local.room.entity.QueueItem
import com.auralis.music.data.local.room.entity.SourceConfig

@Database(
    entities = [
        QueueItem::class,
        PlaybackHistory::class,
        Favorite::class,
        Playlist::class,
        PlaylistSong::class,
        DownloadRecord::class,
        SourceConfig::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AuralisDatabase : RoomDatabase() {
    abstract fun queueDao(): QueueDao
    abstract fun playbackHistoryDao(): PlaybackHistoryDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun downloadRecordDao(): DownloadRecordDao
    abstract fun sourceConfigDao(): SourceConfigDao
}
