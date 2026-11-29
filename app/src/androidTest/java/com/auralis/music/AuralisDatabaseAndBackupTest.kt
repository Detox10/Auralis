package com.auralis.music

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.auralis.music.data.local.SecureCredentialStore
import com.auralis.music.data.local.room.AuralisDatabase
import com.auralis.music.data.local.room.entity.SyncedYouTubePlaylistEntity
import com.auralis.music.data.local.room.entity.SyncedYouTubeTrackEntity
import com.auralis.music.data.repository.BackupRestoreManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AuralisDatabaseAndBackupTest {

    private lateinit var context: Context
    private lateinit var dbFile: File
    private var database: AuralisDatabase? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        dbFile = File(context.cacheDir, "auralis_migration_test_${System.currentTimeMillis()}.db")
        if (dbFile.exists()) dbFile.delete()
    }

    @After
    fun tearDown() {
        database?.close()
        if (dbFile.exists()) dbFile.delete()
        File("${dbFile.absolutePath}-wal").delete()
        File("${dbFile.absolutePath}-shm").delete()
    }

    @Test
    fun migrationV2ToV4_preservesExistingData_andSupportsNewTables() = runBlocking {
        // 1. Create real SQLite v2 database and seed sample v2 rows
        val factory = FrameworkSQLiteOpenHelperFactory()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbFile.absolutePath)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `playlists` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `playlist_songs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `playlistId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `songId` TEXT NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `album` TEXT NOT NULL, `artworkUrl` TEXT, `durationMs` INTEGER NOT NULL, `source` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `localUri` TEXT, `addedAt` INTEGER NOT NULL, FOREIGN KEY(`playlistId`) REFERENCES `playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_playlist_songs_playlistId` ON `playlist_songs` (`playlistId`)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `favorites` (`songId` TEXT NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `album` TEXT NOT NULL, `artworkUrl` TEXT, `durationMs` INTEGER NOT NULL, `source` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `localUri` TEXT, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`songId`))"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `playback_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `songId` TEXT NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `album` TEXT NOT NULL, `artworkUrl` TEXT, `durationMs` INTEGER NOT NULL, `source` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `localUri` TEXT, `playedAt` INTEGER NOT NULL, `playCount` INTEGER NOT NULL)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `queue_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `position` INTEGER NOT NULL, `songId` TEXT NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `album` TEXT NOT NULL, `artworkUrl` TEXT, `durationMs` INTEGER NOT NULL, `source` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `localUri` TEXT)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `download_records` (`songId` TEXT NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `album` TEXT NOT NULL, `artworkUrl` TEXT, `durationMs` INTEGER NOT NULL, `source` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `localUri` TEXT NOT NULL, `downloadedAt` INTEGER NOT NULL, `sizeBytes` INTEGER NOT NULL, PRIMARY KEY(`songId`))"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `source_configs` (`sourceId` TEXT NOT NULL, `isEnabled` INTEGER NOT NULL, `requiresConfig` INTEGER NOT NULL, PRIMARY KEY(`sourceId`))"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val v2Helper = factory.create(config)
        val v2Db = v2Helper.writableDatabase
        v2Db.execSQL("INSERT INTO `playlists` (`id`, `name`, `createdAt`, `updatedAt`) VALUES (1, 'Roadtrip', 1000, 1000)")
        v2Db.execSQL("INSERT INTO `playlist_songs` (`playlistId`, `position`, `songId`, `title`, `artist`, `album`, `artworkUrl`, `durationMs`, `source`, `sourceId`, `localUri`, `addedAt`) VALUES (1, 0, 's1', 'Track One', 'Artist A', 'Album X', NULL, 180000, 'local', 's1', 'file:///track1.mp3', 1000)")
        v2Db.execSQL("INSERT INTO `favorites` (`songId`, `title`, `artist`, `album`, `artworkUrl`, `durationMs`, `source`, `sourceId`, `localUri`, `addedAt`) VALUES ('fav1', 'Fav Track', 'Artist B', 'Album Y', NULL, 200000, 'youtube', 'yt123', NULL, 2000)")
        v2Db.execSQL("INSERT INTO `playback_history` (`songId`, `title`, `artist`, `album`, `artworkUrl`, `durationMs`, `source`, `sourceId`, `localUri`, `playedAt`, `playCount`) VALUES ('hist1', 'Hist Track', 'Artist C', 'Album Z', NULL, 210000, 'local', 'hist1', NULL, 3000, 4)")
        v2Db.execSQL("INSERT INTO `queue_items` (`position`, `songId`, `title`, `artist`, `album`, `artworkUrl`, `durationMs`, `source`, `sourceId`, `localUri`) VALUES (0, 'q1', 'Queued Track', 'Artist D', 'Album Q', NULL, 150000, 'local', 'q1', NULL)")
        v2Db.close()
        v2Helper.close()

        // 2. Open with Room applying MIGRATION_2_3 and MIGRATION_3_4
        val roomDb = Room.databaseBuilder(context, AuralisDatabase::class.java, dbFile.absolutePath)
            .addMigrations(AuralisDatabase.MIGRATION_2_3, AuralisDatabase.MIGRATION_3_4)
            .build()
        database = roomDb

        val playlists = roomDb.playlistDao().getPlaylists().first()
        assertEquals(1, playlists.size)
        assertEquals("Roadtrip", playlists.first().name)

        val playlistSongs = roomDb.playlistDao().getPlaylistSongs(playlists.first().id).first()
        assertEquals(1, playlistSongs.size)
        assertEquals("Track One", playlistSongs.first().title)

        val favorites = roomDb.favoriteDao().getFavorites().first()
        assertEquals(1, favorites.size)
        assertEquals("fav1", favorites.first().songId)

        val history = roomDb.playbackHistoryDao().getRecentHistory(10).first()
        assertEquals(1, history.size)
        assertEquals(4, history.first().playCount)

        val queue = roomDb.queueDao().getQueue().first()
        assertEquals(1, queue.size)
        assertEquals("Queued Track", queue.first().title)

        // 3. Verify new v3 SyncedYouTube and v4 SearchHistory tables
        roomDb.syncedYouTubeDao().insertPlaylists(
            listOf(SyncedYouTubePlaylistEntity("PL_TEST", "YT Mix", null, 1, 5000L))
        )
        roomDb.syncedYouTubeDao().insertTracks(
            listOf(
                SyncedYouTubeTrackEntity(
                    playlistId = "PL_TEST",
                    songId = "yt_song_1",
                    title = "YT Track",
                    artist = "YT Artist",
                    artworkUrl = null,
                    durationMs = 123000L,
                    source = "youtube",
                    sourceId = "yt_song_1",
                    position = 0
                )
            )
        )
        val syncedPlaylists = roomDb.syncedYouTubeDao().getAllPlaylists().first()
        assertEquals(1, syncedPlaylists.size)
        assertEquals("YT Mix", syncedPlaylists.first().title)

        roomDb.searchHistoryDao().recordQuery("Ambient Synth", 1000L)
        roomDb.searchHistoryDao().recordQuery("ambient synth", 2000L)
        val searchQueries = roomDb.searchHistoryDao().getRecentSearches(10).first()
        assertEquals(1, searchQueries.size)
        assertEquals(2000L, searchQueries.first().timestampMs)

        // 4. Backup export -> clear -> restore round-trip, plus secret exclusion check
        val credentialStore = SecureCredentialStore(context)
        credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_ACCESS_TOKEN, "TEST_SECRET_GOOGLE_ACCESS_TOKEN")
        credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_REFRESH_TOKEN, "TEST_SECRET_GOOGLE_REFRESH_TOKEN")
        credentialStore.putSecret(SecureCredentialStore.KEY_SMB_PASSWORD, "TEST_SECRET_SMB_PASS")
        credentialStore.putSecret(SecureCredentialStore.KEY_TRANSLATE_API_KEY, "TEST_SECRET_TRANSLATE_KEY")
        credentialStore.putSecret(SecureCredentialStore.KEY_LASTFM_SESSION_KEY, "TEST_SECRET_SCROBBLER_KEY")

        val exportedJson = BackupRestoreManager.exportToJson(roomDb)
        assertFalse(exportedJson.contains("TEST_SECRET_GOOGLE_ACCESS_TOKEN"))
        assertFalse(exportedJson.contains("TEST_SECRET_GOOGLE_REFRESH_TOKEN"))
        assertFalse(exportedJson.contains("TEST_SECRET_SMB_PASS"))
        assertFalse(exportedJson.contains("TEST_SECRET_TRANSLATE_KEY"))
        assertFalse(exportedJson.contains("TEST_SECRET_SCROBBLER_KEY"))

        roomDb.clearAllTables()
        assertTrue(roomDb.playlistDao().getPlaylists().first().isEmpty())
        assertTrue(roomDb.favoriteDao().getFavorites().first().isEmpty())

        val importResult = BackupRestoreManager.importFromJson(roomDb, exportedJson)
        assertTrue(importResult.isSuccess)
        val summary = importResult.getOrThrow()
        assertEquals(1, summary.favoritesCount)
        assertEquals(1, summary.playlistsCount)
        assertEquals(1, summary.playlistSongsCount)
        assertEquals(1, summary.historyCount)

        assertEquals("Roadtrip", roomDb.playlistDao().getPlaylists().first().first().name)
        assertEquals("fav1", roomDb.favoriteDao().getFavorites().first().first().songId)
        assertEquals("hist1", roomDb.playbackHistoryDao().getRecentHistory(10).first().first().songId)

        credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_ACCESS_TOKEN, "")
        credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_REFRESH_TOKEN, "")
        credentialStore.putSecret(SecureCredentialStore.KEY_SMB_PASSWORD, "")
        credentialStore.putSecret(SecureCredentialStore.KEY_TRANSLATE_API_KEY, "")
        credentialStore.putSecret(SecureCredentialStore.KEY_LASTFM_SESSION_KEY, "")
    }
}
