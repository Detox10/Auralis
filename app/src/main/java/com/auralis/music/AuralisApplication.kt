package com.auralis.music

import android.app.Application
import androidx.room.Room
import com.auralis.music.data.local.room.AuralisDatabase
import com.auralis.music.data.repository.QueueRepository
import com.auralis.music.data.repository.SettingsRepository
import com.auralis.music.data.repository.FavoriteRepository
import com.auralis.music.data.repository.HistoryRepository
import com.auralis.music.data.repository.PlaylistRepository
import com.auralis.music.source.AppDownloader
import org.schabi.newpipe.extractor.NewPipe

class AuralisApplication : Application() {
    
    lateinit var database: AuralisDatabase
        private set
        
    lateinit var queueRepository: QueueRepository
        private set
        
    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var favoriteRepository: FavoriteRepository
        private set
        
    lateinit var historyRepository: HistoryRepository
        private set
        
    lateinit var playlistRepository: PlaylistRepository
        private set

    lateinit var sourceRegistry: com.auralis.music.source.SourceRegistry
        private set

    lateinit var lyricsRepository: com.auralis.music.data.repository.LyricsRepository
        private set

    lateinit var downloadManager: androidx.media3.exoplayer.offline.DownloadManager
        private set

    lateinit var downloadRepository: com.auralis.music.data.repository.DownloadRepository
        private set

    lateinit var googleAuthManager: com.auralis.music.data.remote.GoogleAuthManager
        private set

    lateinit var syncedYouTubeRepository: com.auralis.music.data.repository.SyncedYouTubeRepository
        private set

    lateinit var smbMusicSource: com.auralis.music.source.SmbMusicSource
        private set

    override fun onCreate() {
        super.onCreate()
        
        database = Room.databaseBuilder(
            this,
            AuralisDatabase::class.java,
            "auralis_db"
        ).addMigrations(
            AuralisDatabase.MIGRATION_2_3,
            AuralisDatabase.MIGRATION_3_4
        ).build()
        
        queueRepository = QueueRepository(database.queueDao())
        settingsRepository = SettingsRepository(this)
        favoriteRepository = FavoriteRepository(database.favoriteDao())
        historyRepository = HistoryRepository(database.playbackHistoryDao())
        playlistRepository = PlaylistRepository(database.playlistDao())

        val localSource = com.auralis.music.source.LocalMusicSource(this)
        val youtubeSource = com.auralis.music.source.YouTubeMusicSource(this, settingsRepository)
        smbMusicSource = com.auralis.music.source.SmbMusicSource(this, settingsRepository)
        sourceRegistry = com.auralis.music.source.SourceRegistry(localSource, youtubeSource, smbMusicSource)

        lyricsRepository = com.auralis.music.data.repository.LyricsRepository(
            listOf(com.auralis.music.data.remote.LrcLibLyricsProvider())
        )

        val databaseProvider = com.auralis.music.data.local.DownloadCacheManager.getDatabaseProvider(this)
        val downloadCache = com.auralis.music.data.local.DownloadCacheManager.getCache(this)
        
        downloadManager = androidx.media3.exoplayer.offline.DownloadManager(
            this,
            databaseProvider,
            downloadCache,
            androidx.media3.datasource.DefaultDataSource.Factory(this),
            java.util.concurrent.Executors.newFixedThreadPool(6)
        )

        try {
            androidx.media3.exoplayer.offline.DownloadService.start(
                this,
                com.auralis.music.service.AuralisDownloadService::class.java
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        downloadRepository = com.auralis.music.data.repository.DownloadRepository(this)
        googleAuthManager = com.auralis.music.data.remote.GoogleAuthManager(this)
        syncedYouTubeRepository = com.auralis.music.data.repository.SyncedYouTubeRepository(
            syncedYouTubeDao = database.syncedYouTubeDao(),
            playlistDao = database.playlistDao()
        )

        NewPipe.init(AppDownloader())
    }
}
