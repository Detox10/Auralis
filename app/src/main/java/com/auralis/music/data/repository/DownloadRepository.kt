package com.auralis.music.data.repository

import android.content.Context
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.Download
import androidx.media3.common.MediaItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.auralis.music.domain.Song
import com.auralis.music.AuralisApplication
import com.auralis.music.data.local.room.entity.DownloadRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DownloadStateInfo(
    val songId: String,
    val state: Int,
    val percentDownloaded: Float,
    val bytesDownloaded: Long,
    val song: Song
)

class DownloadRepository(private val context: Context) {
    
    private val app = context.applicationContext as AuralisApplication
    private val downloadManager: DownloadManager
        get() = app.downloadManager
    private val dao = app.database.downloadRecordDao()
    private val scope = CoroutineScope(Dispatchers.IO)
    
    val downloadedRecords = dao.getDownloads()
    
    private val _activeDownloads = MutableStateFlow<List<DownloadStateInfo>>(emptyList())
    val activeDownloads: StateFlow<List<DownloadStateInfo>> = _activeDownloads.asStateFlow()
    
    // We map records back to Song domain models for playback
    val downloadedSongs = downloadedRecords.map { records ->
        records.map { r ->
            Song(
                id = r.songId,
                title = r.title,
                artist = r.artist,
                album = r.album,
                artworkUrl = r.artworkUrl,
                durationMs = r.durationMs,
                source = r.source,
                sourceId = r.sourceId,
                localUri = r.localUri
            )
        }
    }

    private val queuedMetadata = mutableMapOf<String, Song>()

    init {
        downloadManager.addListener(object : DownloadManager.Listener {
            override fun onDownloadChanged(
                downloadManager: DownloadManager,
                download: Download,
                finalException: Exception?
            ) {
                updateActiveDownloads()
                
                if (download.state == Download.STATE_COMPLETED) {
                    val metadata = queuedMetadata[download.request.id] ?: return
                    scope.launch {
                        dao.insert(DownloadRecord(
                            songId = metadata.id,
                            title = metadata.title,
                            artist = metadata.artist,
                            album = metadata.album,
                            artworkUrl = metadata.artworkUrl,
                            durationMs = metadata.durationMs,
                            source = metadata.source,
                            sourceId = metadata.sourceId,
                            localUri = "offline://${metadata.id}",
                            downloadedAt = System.currentTimeMillis(),
                            sizeBytes = download.contentLength
                        ))
                        queuedMetadata.remove(metadata.id)
                    }
                }
            }

            override fun onDownloadRemoved(
                downloadManager: DownloadManager,
                download: Download
            ) {
                updateActiveDownloads()
                scope.launch {
                    dao.deleteBySongId(download.request.id)
                }
            }
        })
        updateActiveDownloads()
    }
    
    private fun updateActiveDownloads() {
        val cursor = downloadManager.downloadIndex.getDownloads()
        val list = mutableListOf<DownloadStateInfo>()
        try {
            while (cursor.moveToNext()) {
                val download = cursor.download
                if (download.state != Download.STATE_COMPLETED) {
                    val metadata = queuedMetadata[download.request.id] ?: Song(
                        id = download.request.id,
                        title = "Unknown",
                        artist = "Unknown",
                        album = "",
                        artworkUrl = null,
                        durationMs = 0L,
                        source = "youtube",
                        sourceId = download.request.id
                    )
                    list.add(
                        DownloadStateInfo(
                            songId = download.request.id,
                            state = download.state,
                            percentDownloaded = download.percentDownloaded,
                            bytesDownloaded = download.bytesDownloaded,
                            song = metadata
                        )
                    )
                }
            }
        } finally {
            cursor.close()
        }
        _activeDownloads.value = list
    }
    
    fun canDownload(song: Song): Boolean {
        val source = app.sourceRegistry.getSource(song.source)
        return source != null && source.canDownload
    }

    fun startDownload(song: Song): Result<Unit> {
        if (!canDownload(song)) {
            val reason = if (song.source == "youtube") {
                "Direct download of YouTube streams is disabled to comply with platform policies. Tracks are automatically saved to your transient Stream Cache during playback."
            } else if (song.source == "local") {
                "Local files are already stored directly on your device."
            } else {
                "Direct download is not supported for source '${song.source}'."
            }
            return Result.failure(IllegalArgumentException(reason))
        }

        queuedMetadata[song.id] = song
        val mediaUri = android.net.Uri.parse("auralis://${song.source}?id=${song.id}")
        
        val request = DownloadRequest.Builder(song.id, mediaUri)
            .build()
            
        androidx.media3.exoplayer.offline.DownloadService.sendAddDownload(
            context,
            com.auralis.music.service.AuralisDownloadService::class.java,
            request,
            false
        )
        return Result.success(Unit)
    }
    
    fun removeDownload(songId: String) {
        androidx.media3.exoplayer.offline.DownloadService.sendRemoveDownload(
            context,
            com.auralis.music.service.AuralisDownloadService::class.java,
            songId,
            false
        )
        scope.launch {
            dao.deleteBySongId(songId)
        }
    }
}
