package com.auralis.music.data.local.room

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.auralis.music.data.local.room.dao.DownloadRecordDao
import com.auralis.music.data.local.room.dao.FavoriteDao
import com.auralis.music.data.local.room.dao.PlaybackHistoryDao
import com.auralis.music.data.local.room.dao.PlaylistDao
import com.auralis.music.data.local.room.dao.QueueDao
import com.auralis.music.data.local.room.dao.SearchHistoryDao
import com.auralis.music.data.local.room.dao.SourceConfigDao
import com.auralis.music.data.local.room.dao.SyncedYouTubeDao
import com.auralis.music.data.local.room.entity.DownloadRecord
import com.auralis.music.data.local.room.entity.Favorite
import com.auralis.music.data.local.room.entity.PlaybackHistory
import com.auralis.music.data.local.room.entity.Playlist
import com.auralis.music.data.local.room.entity.PlaylistSong
import com.auralis.music.data.local.room.entity.QueueItem
import com.auralis.music.data.local.room.entity.SearchHistoryEntity
import com.auralis.music.data.local.room.entity.SourceConfig
import com.auralis.music.data.local.room.entity.SyncedYouTubePlaylistEntity
import com.auralis.music.data.local.room.entity.SyncedYouTubeTrackEntity

@Database(
    entities = [
        QueueItem::class,
        PlaybackHistory::class,
        Favorite::class,
        Playlist::class,
        PlaylistSong::class,
        DownloadRecord::class,
        SourceConfig::class,
        SyncedYouTubePlaylistEntity::class,
        SyncedYouTubeTrackEntity::class,
        SearchHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AuralisDatabase : RoomDatabase() {
    abstract fun queueDao(): QueueDao
    abstract fun playbackHistoryDao(): PlaybackHistoryDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun downloadRecordDao(): DownloadRecordDao
    abstract fun sourceConfigDao(): SourceConfigDao
    abstract fun syncedYouTubeDao(): SyncedYouTubeDao
    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `synced_youtube_playlists` (
                        `playlistId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artworkUrl` TEXT,
                        `itemCount` INTEGER NOT NULL,
                        `syncedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`playlistId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `synced_youtube_tracks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `playlistId` TEXT NOT NULL,
                        `songId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `artworkUrl` TEXT,
                        `durationMs` INTEGER NOT NULL,
                        `source` TEXT NOT NULL,
                        `sourceId` TEXT NOT NULL,
                        `position` INTEGER NOT NULL,
                        FOREIGN KEY(`playlistId`) REFERENCES `synced_youtube_playlists`(`playlistId`) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_synced_youtube_tracks_playlistId` ON `synced_youtube_tracks` (`playlistId`)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `search_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `query` TEXT NOT NULL,
                        `normalizedQuery` TEXT NOT NULL,
                        `timestampMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_search_history_normalizedQuery` ON `search_history` (`normalizedQuery`)"
                )
            }
        }
    }
}
