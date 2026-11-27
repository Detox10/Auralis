package com.auralis.music.data.local

import android.content.Context
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import com.auralis.music.domain.Song
import java.io.File

object DownloadCacheManager {
    const val MAX_CACHE_SIZE_BYTES = 200L * 1024L * 1024L // 200 MB LRU ceiling per STORAGE_BUDGET.md

    private var downloadCache: SimpleCache? = null
    private var databaseProvider: StandaloneDatabaseProvider? = null

    @Synchronized
    fun getCache(context: Context): SimpleCache {
        if (downloadCache == null) {
            val cacheDir = getCacheDir(context)
            if (!cacheDir.exists()) {
                cacheDir.mkdirs()
            }
            databaseProvider = StandaloneDatabaseProvider(context)
            downloadCache = SimpleCache(
                cacheDir,
                LeastRecentlyUsedCacheEvictor(MAX_CACHE_SIZE_BYTES),
                databaseProvider!!
            )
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

    fun getCacheDir(context: Context): File {
        return File(context.getExternalFilesDir(null) ?: context.filesDir, "downloads")
    }

    fun getCacheSize(context: Context): Long {
        val cache = downloadCache
        return if (cache != null) {
            cache.cacheSpace
        } else {
            val dir = getCacheDir(context)
            if (dir.exists()) {
                dir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
            } else 0L
        }
    }

    fun buildCacheKey(source: String, trackId: String): String {
        val cleanTrackId = when {
            trackId.contains("v=") -> trackId.substringAfter("v=").substringBefore("&")
            trackId.contains("youtu.be/") -> trackId.substringAfter("youtu.be/").substringBefore("?").substringBefore("&")
            else -> trackId
        }
        return "auralis_${source}_${cleanTrackId}"
    }

    fun isCached(context: Context, song: Song): Boolean {
        return try {
            val cache = getCache(context)
            val key = buildCacheKey(song.source, song.sourceId.ifEmpty { song.id })
            cache.keys.contains(key)
        } catch (e: Exception) {
            false
        }
    }

    fun clearCache(context: Context) {
        synchronized(this) {
            val cache = downloadCache
            if (cache != null) {
                for (key in cache.keys.toList()) {
                    try {
                        cache.removeResource(key)
                    } catch (e: Exception) {
                        // ignore individual cleanup error
                    }
                }
            } else {
                val dir = getCacheDir(context)
                if (dir.exists()) {
                    dir.deleteRecursively()
                }
            }
        }
    }
}
