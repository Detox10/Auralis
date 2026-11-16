package com.auralis.music.data.local

import android.content.Context
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.offline.DownloadManager
import java.io.File

object DownloadCacheManager {
    private var downloadCache: SimpleCache? = null
    private var databaseProvider: StandaloneDatabaseProvider? = null
    private var downloadManager: DownloadManager? = null

    @Synchronized
    fun getCache(context: Context): SimpleCache {
        if (downloadCache == null) {
            val cacheDir = File(context.getExternalFilesDir(null), "downloads")
            databaseProvider = StandaloneDatabaseProvider(context)
            downloadCache = SimpleCache(cacheDir, NoOpCacheEvictor(), databaseProvider!!)
        }
        return downloadCache!!
    }

    @Synchronized
    fun getDatabaseProvider(context: Context): StandaloneDatabaseProvider {
        if (databaseProvider == null) {
            databaseProvider = StandaloneDatabaseProvider(context)
        }
        return databaseProvider!!
    }
}
