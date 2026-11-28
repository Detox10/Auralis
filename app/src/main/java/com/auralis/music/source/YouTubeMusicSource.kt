package com.auralis.music.source

import com.auralis.music.data.repository.SettingsRepository
import com.auralis.music.domain.Song
import com.auralis.music.domain.StreamResult
import com.auralis.music.util.NetworkMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log

class YouTubeMusicSource(
    private val context: Context,
    private val settingsRepository: SettingsRepository? = null
) : MusicSource {
    override val id = "youtube"
    override val displayName = "YouTube Music"

    override val canSearch = true
    override val canStream = true
    override val canDownload = false // DO NOT download temporary stream URLs
    override val hasMetadata = true
    override val hasLyrics = false // External lyrics provider must handle this
    override val supportsQualitySelection = true
    override val requiresAuthentication = false

    private fun isOnline(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
        return capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    override suspend fun search(query: String): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        if (!isOnline()) return@withContext songs
        try {
            Log.d("AURALIS_YOUTUBE", "SEARCH_STARTED")
            Log.d("AURALIS_YOUTUBE", "SEARCH_REQUEST query=$query")
            val searchExtractor = ServiceList.YouTube.getSearchExtractor(query, listOf(), "")
            searchExtractor.fetchPage()
            
            val items = searchExtractor.initialPage.items
            if (items.isEmpty()) {
                Log.d("AURALIS_YOUTUBE", "SEARCH_EMPTY")
            } else {
                Log.d("AURALIS_YOUTUBE", "SEARCH_SUCCESS count=${items.size}")
            }
            for (item in items) {
                if (item is StreamInfoItem) {
                    songs.add(
                        Song(
                            id = item.url,
                            title = item.name,
                            artist = item.uploaderName ?: "Unknown Artist",
                            artworkUrl = item.thumbnails.firstOrNull()?.url,
                            durationMs = item.duration * 1000L,
                            source = this@YouTubeMusicSource.id,
                            sourceId = item.url
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("AURALIS_ERROR", "SEARCH_FAILED error=${e.javaClass.simpleName}/${e.message}")
        }
        songs
    }

    override suspend fun getStream(song: Song): StreamResult? = withContext(Dispatchers.IO) {
        try {
            Log.d("AURALIS_YOUTUBE", "EXTRACTION_STARTED")
            val streamExtractor = ServiceList.YouTube.getStreamExtractor(song.sourceId)
            streamExtractor.fetchPage()
            
            val audioStreams = streamExtractor.audioStreams
            if (audioStreams.isNullOrEmpty()) {
                Log.e("AURALIS_ERROR", "EXTRACTION_FAILED: No audio streams found")
                return@withContext null
            }
            
            val isWifi = NetworkMonitor(context).isWifiConnected()
            val qualityCeiling = if (isWifi) {
                settingsRepository?.wifiCeilingFlow?.first() ?: "Highest"
            } else {
                settingsRepository?.mobileCeilingFlow?.first() ?: "High"
            }

            val candidates = audioStreams.map { stream ->
                val mime = stream.format?.mimeType?.lowercase() ?: ""
                AudioQualitySelector.StreamCandidate(
                    item = stream,
                    bitrateKbps = AudioQualitySelector.normalizeBitrateKbps(stream.averageBitrate),
                    isPreferredContainer = mime.contains("mp4") || mime.contains("m4a")
                )
            }
            val bestAudio = AudioQualitySelector.selectStream(candidates, qualityCeiling)?.item
                ?: audioStreams.first()

            Log.d(
                "AURALIS_YOUTUBE",
                "EXTRACTION_SUCCESS network=${if (isWifi) "wifi" else "mobile"} ceiling=$qualityCeiling bitrate=${bestAudio.averageBitrate}"
            )
            StreamResult(
                mediaUri = bestAudio.content,
                title = song.title,
                durationMs = song.durationMs,
                mimeType = bestAudio.format?.mimeType,
                bitrate = bestAudio.averageBitrate,
                source = this@YouTubeMusicSource.id
            )
        } catch (e: Exception) {
            Log.e("AURALIS_ERROR", "EXTRACTION_FAILED error=${e.javaClass.simpleName}/${e.message}")
            null
        }
    }

    override fun isAvailable(): Boolean = true

    override suspend fun healthCheck(): Boolean = withContext(Dispatchers.IO) {
        try {
            // Attempt to hit the search API for a quick check.
            val searchExtractor = ServiceList.YouTube.getSearchExtractor("test", listOf(), "")
            searchExtractor.fetchPage()
            searchExtractor.initialPage.items.isNotEmpty()
        } catch (e: Exception) {
            false
        }
    }
}
