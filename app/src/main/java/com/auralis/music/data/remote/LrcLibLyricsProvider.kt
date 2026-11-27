package com.auralis.music.data.remote

import com.auralis.music.data.model.LyricLine
import com.auralis.music.data.model.Lyrics
import com.auralis.music.data.model.LyricsProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.regex.Pattern

class LrcLibLyricsProvider : LyricsProvider {
    override val providerName: String = "LRCLIB"

    override suspend fun fetchLyrics(songId: String, title: String, artist: String): Lyrics? {
        return withContext(Dispatchers.IO) {
            try {
                // Try precise search first
                val encodedTitle = URLEncoder.encode(title, "UTF-8")
                val encodedArtist = URLEncoder.encode(artist, "UTF-8")
                val url = URL("https://lrclib.net/api/search?track_name=$encodedTitle&artist_name=$encodedArtist")

                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", "Auralis/1.0.0")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                if (connection.responseCode == 200) {
                    val reader = BufferedReader(InputStreamReader(connection.inputStream))
                    val response = reader.use { it.readText() }
                    val jsonArray = JSONArray(response)

                    if (jsonArray.length() > 0) {
                        val firstMatch = jsonArray.getJSONObject(0)
                        val syncedLyrics = if (firstMatch.has("syncedLyrics") && !firstMatch.isNull("syncedLyrics")) {
                            firstMatch.getString("syncedLyrics")
                        } else null

                        val plainLyrics = if (firstMatch.has("plainLyrics") && !firstMatch.isNull("plainLyrics")) {
                            firstMatch.getString("plainLyrics")
                        } else null

                        if (!syncedLyrics.isNullOrEmpty()) {
                            return@withContext parseLrc(songId, syncedLyrics, rawText = syncedLyrics)
                        } else if (!plainLyrics.isNullOrEmpty()) {
                            return@withContext Lyrics(
                                songId = songId,
                                isSynced = false,
                                lines = emptyList(),
                                rawText = plainLyrics
                            )
                        }
                    }
                }
                null
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    internal fun parseLrc(songId: String, lrc: String, rawText: String): Lyrics {
        val lines = mutableListOf<LyricLine>()
        // Match [mm:ss.xx] or [mm:ss:xx] or [mm:ss]
        val pattern = Pattern.compile("\\[(\\d{2,}):(\\d{2})(?:[\\.:](\\d{2,3}))?\\](.*)")
        
        lrc.lines().forEach { lineText ->
            val matcher = pattern.matcher(lineText.trim())
            while (matcher.find()) {
                val minutes = matcher.group(1)?.toLong() ?: 0L
                val seconds = matcher.group(2)?.toLong() ?: 0L
                val millisString = matcher.group(3)
                
                var millis = 0L
                if (millisString != null) {
                    millis = if (millisString.length == 2) {
                        millisString.toLong() * 10
                    } else {
                        millisString.toLong()
                    }
                }

                val text = matcher.group(4)?.trim() ?: ""
                val timeMs = (minutes * 60 * 1000) + (seconds * 1000) + millis

                lines.add(LyricLine(timeMs, text))
            }
        }

        lines.sortBy { it.timeMs }

        return Lyrics(
            songId = songId,
            isSynced = lines.isNotEmpty(),
            lines = lines,
            rawText = rawText
        )
    }
}
