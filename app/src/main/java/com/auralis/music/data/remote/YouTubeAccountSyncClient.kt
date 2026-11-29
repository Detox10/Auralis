package com.auralis.music.data.remote

import com.auralis.music.domain.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.coroutineContext

data class YouTubePlaylistSummary(
    val playlistId: String,
    val title: String,
    val artworkUrl: String?,
    val itemCount: Int
)

/**
 * HTTPS-only YouTube Data API v3 client for syncing the authenticated user's
 * Liked Videos, Playlists, and Playlist Tracks.
 */
class YouTubeAccountSyncClient(
    private val httpGet: suspend (url: String, accessToken: String) -> HttpResult = ::defaultHttpsGet
) {

    data class HttpResult(
        val statusCode: Int,
        val body: String
    )

    companion object {
        const val LIKED_PLAYLIST_ID = "YT_LIKED_VIDEOS"
        const val LIKED_PLAYLIST_TITLE = "YouTube Likes"
        private const val BASE_URL = "https://www.googleapis.com/youtube/v3"
        private const val MAX_PAGES = 10
        private const val TIMEOUT_MS = 10_000

        private val ISO_DURATION_REGEX = Regex("^PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?$")

        /**
         * Parses ISO-8601 YouTube durations (e.g. "PT3M42S", "PT1H2M5S", "P0D") into milliseconds.
         */
        fun parseIso8601DurationMs(iso: String?): Long {
            if (iso.isNullOrBlank()) return 0L
            val trimmed = iso.trim()
            if (trimmed == "P0D") return 0L
            val match = ISO_DURATION_REGEX.matchEntire(trimmed) ?: return 0L
            val hours = match.groupValues[1].toLongOrNull() ?: 0L
            val minutes = match.groupValues[2].toLongOrNull() ?: 0L
            val seconds = match.groupValues[3].toLongOrNull() ?: 0L
            return ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L
        }

        fun buildYouTubeSong(
            videoId: String,
            title: String,
            artist: String,
            artworkUrl: String?,
            durationMs: Long
        ): Song {
            val canonicalUrl = "https://www.youtube.com/watch?v=$videoId"
            return Song(
                id = canonicalUrl,
                title = title,
                artist = artist,
                artworkUrl = artworkUrl,
                durationMs = durationMs,
                source = "youtube",
                sourceId = canonicalUrl
            )
        }

        private suspend fun defaultHttpsGet(url: String, accessToken: String): HttpResult =
            withContext(Dispatchers.IO) {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("Authorization", "Bearer $accessToken")
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val text = stream?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
                    HttpResult(code, text)
                } finally {
                    conn.disconnect()
                }
            }
    }

    suspend fun fetchLikedVideos(accessToken: String): Result<List<Song>> {
        val songs = mutableListOf<Song>()
        var pageToken: String? = null
        var page = 0

        try {
            do {
                coroutineContext.ensureActive()
                val url = buildString {
                    append("$BASE_URL/videos?part=snippet,contentDetails&myRating=like&maxResults=50")
                    if (!pageToken.isNullOrBlank()) {
                        append("&pageToken=").append(URLEncoder.encode(pageToken, "UTF-8"))
                    }
                }
                val res = httpGet(url, accessToken)
                if (res.statusCode !in 200..299) {
                    return Result.failure(mapApiError(res.statusCode, res.body))
                }
                val root = JSONObject(res.body)
                val items = root.optJSONArray("items")
                if (items != null) {
                    for (i in 0 until items.length()) {
                        val item = items.getJSONObject(i)
                        val videoId = item.optString("id")
                        val snippet = item.optJSONObject("snippet") ?: continue
                        val title = snippet.optString("title")
                        if (videoId.isBlank() || isUnavailablePlaceholder(title)) continue
                        val artist = snippet.optString("channelTitle", "YouTube").ifBlank { "YouTube" }
                        val thumb = extractBestThumbnail(snippet.optJSONObject("thumbnails"))
                        val isoDuration = item.optJSONObject("contentDetails")?.optString("duration")
                        songs.add(
                            buildYouTubeSong(
                                videoId = videoId,
                                title = title,
                                artist = artist,
                                artworkUrl = thumb,
                                durationMs = parseIso8601DurationMs(isoDuration)
                            )
                        )
                    }
                }
                pageToken = root.optString("nextPageToken").takeIf { it.isNotBlank() }
                page++
            } while (pageToken != null && page < MAX_PAGES)
            return Result.success(songs)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    suspend fun fetchUserPlaylists(accessToken: String): Result<List<YouTubePlaylistSummary>> {
        val playlists = mutableListOf<YouTubePlaylistSummary>()
        var pageToken: String? = null
        var page = 0

        try {
            do {
                coroutineContext.ensureActive()
                val url = buildString {
                    append("$BASE_URL/playlists?part=snippet,contentDetails&mine=true&maxResults=50")
                    if (!pageToken.isNullOrBlank()) {
                        append("&pageToken=").append(URLEncoder.encode(pageToken, "UTF-8"))
                    }
                }
                val res = httpGet(url, accessToken)
                if (res.statusCode !in 200..299) {
                    return Result.failure(mapApiError(res.statusCode, res.body))
                }
                val root = JSONObject(res.body)
                val items = root.optJSONArray("items")
                if (items != null) {
                    for (i in 0 until items.length()) {
                        val item = items.getJSONObject(i)
                        val id = item.optString("id")
                        val snippet = item.optJSONObject("snippet") ?: continue
                        val title = snippet.optString("title")
                        if (id.isBlank() || title.isBlank()) continue
                        val thumb = extractBestThumbnail(snippet.optJSONObject("thumbnails"))
                        val count = item.optJSONObject("contentDetails")?.optInt("itemCount", 0) ?: 0
                        playlists.add(YouTubePlaylistSummary(id, title, thumb, count))
                    }
                }
                pageToken = root.optString("nextPageToken").takeIf { it.isNotBlank() }
                page++
            } while (pageToken != null && page < MAX_PAGES)
            return Result.success(playlists)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    suspend fun fetchPlaylistTracks(accessToken: String, playlistId: String): Result<List<Song>> {
        val songs = mutableListOf<Song>()
        var pageToken: String? = null
        var page = 0

        try {
            do {
                coroutineContext.ensureActive()
                val url = buildString {
                    append("$BASE_URL/playlistItems?part=snippet,contentDetails&playlistId=")
                    append(URLEncoder.encode(playlistId, "UTF-8"))
                    append("&maxResults=50")
                    if (!pageToken.isNullOrBlank()) {
                        append("&pageToken=").append(URLEncoder.encode(pageToken, "UTF-8"))
                    }
                }
                val res = httpGet(url, accessToken)
                if (res.statusCode !in 200..299) {
                    return Result.failure(mapApiError(res.statusCode, res.body))
                }
                val root = JSONObject(res.body)
                val items = root.optJSONArray("items")
                if (items != null) {
                    for (i in 0 until items.length()) {
                        val item = items.getJSONObject(i)
                        val snippet = item.optJSONObject("snippet") ?: continue
                        val contentDetails = item.optJSONObject("contentDetails")
                        val videoId = contentDetails?.optString("videoId")?.takeIf { it.isNotBlank() }
                            ?: snippet.optJSONObject("resourceId")?.optString("videoId")
                            ?: ""
                        val title = snippet.optString("title")
                        if (videoId.isBlank() || isUnavailablePlaceholder(title)) continue
                        val artist = snippet.optString("videoOwnerChannelTitle")
                            .ifBlank { snippet.optString("channelTitle", "YouTube") }
                            .ifBlank { "YouTube" }
                        val thumb = extractBestThumbnail(snippet.optJSONObject("thumbnails"))
                        songs.add(
                            buildYouTubeSong(
                                videoId = videoId,
                                title = title,
                                artist = artist,
                                artworkUrl = thumb,
                                durationMs = 0L
                            )
                        )
                    }
                }
                pageToken = root.optString("nextPageToken").takeIf { it.isNotBlank() }
                page++
            } while (pageToken != null && page < MAX_PAGES)
            return Result.success(songs)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    private fun isUnavailablePlaceholder(title: String): Boolean {
        val t = title.trim().lowercase()
        return t.isBlank() || t == "private video" || t == "deleted video"
    }

    private fun extractBestThumbnail(thumbs: JSONObject?): String? {
        if (thumbs == null) return null
        return thumbs.optJSONObject("high")?.optString("url")?.takeIf { it.isNotBlank() }
            ?: thumbs.optJSONObject("medium")?.optString("url")?.takeIf { it.isNotBlank() }
            ?: thumbs.optJSONObject("default")?.optString("url")?.takeIf { it.isNotBlank() }
    }

    private fun mapApiError(statusCode: Int, body: String): Exception {
        val message = when (statusCode) {
            401 -> "YouTube authorization expired (HTTP 401). Please reconnect your Google Account."
            403 -> "YouTube Data API access denied or quota exceeded (HTTP 403)."
            else -> "YouTube API error (HTTP $statusCode)."
        }
        return IllegalStateException(if (body.isNotBlank()) "$message" else message)
    }
}
