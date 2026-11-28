package com.auralis.music.data.repository

import android.content.Context
import com.auralis.music.data.local.DownloadCacheManager
import com.auralis.music.data.local.room.AuralisDatabase
import com.auralis.music.data.local.room.entity.Favorite
import com.auralis.music.data.local.room.entity.PlaybackHistory
import com.auralis.music.data.local.room.entity.Playlist
import com.auralis.music.data.local.room.entity.PlaylistSong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupSummary(
    val favoritesCount: Int,
    val playlistsCount: Int,
    val playlistSongsCount: Int,
    val historyCount: Int
)

object BackupRestoreManager {

    const val CURRENT_SCHEMA_VERSION = 1

    fun validateBackupHeader(schemaVersion: Int): Boolean {
        return schemaVersion in 1..CURRENT_SCHEMA_VERSION
    }

    suspend fun exportToJson(database: AuralisDatabase): String = withContext(Dispatchers.IO) {
        val favorites = database.favoriteDao().getFavorites().first()
        val playlists = database.playlistDao().getPlaylists().first()
        val history = database.playbackHistoryDao().getRecentHistory(500).first()

        val root = JSONObject().apply {
            put("schemaVersion", CURRENT_SCHEMA_VERSION)
            put("app", "Auralis")
            put("exportedAt", System.currentTimeMillis())

            put("favorites", JSONArray().apply {
                favorites.forEach { fav ->
                    put(JSONObject().apply {
                        put("songId", fav.songId)
                        put("title", fav.title)
                        put("artist", fav.artist)
                        put("album", fav.album)
                        put("artworkUrl", fav.artworkUrl ?: JSONObject.NULL)
                        put("durationMs", fav.durationMs)
                        put("source", fav.source)
                        put("sourceId", fav.sourceId)
                        put("localUri", fav.localUri ?: JSONObject.NULL)
                        put("addedAt", fav.addedAt)
                    })
                }
            })

            put("playlists", JSONArray().apply {
                playlists.forEach { playlist ->
                    val songs = database.playlistDao().getPlaylistSongs(playlist.id).first()
                    put(JSONObject().apply {
                        put("name", playlist.name)
                        put("createdAt", playlist.createdAt)
                        put("updatedAt", playlist.updatedAt)
                        put("songs", JSONArray().apply {
                            songs.forEach { song ->
                                put(JSONObject().apply {
                                    put("songId", song.songId)
                                    put("title", song.title)
                                    put("artist", song.artist)
                                    put("album", song.album)
                                    put("artworkUrl", song.artworkUrl ?: JSONObject.NULL)
                                    put("durationMs", song.durationMs)
                                    put("source", song.source)
                                    put("sourceId", song.sourceId)
                                    put("localUri", song.localUri ?: JSONObject.NULL)
                                    put("position", song.position)
                                    put("addedAt", song.addedAt)
                                })
                            }
                        })
                    })
                }
            })

            put("history", JSONArray().apply {
                history.forEach { item ->
                    put(JSONObject().apply {
                        put("songId", item.songId)
                        put("title", item.title)
                        put("artist", item.artist)
                        put("album", item.album)
                        put("artworkUrl", item.artworkUrl ?: JSONObject.NULL)
                        put("durationMs", item.durationMs)
                        put("source", item.source)
                        put("sourceId", item.sourceId)
                        put("localUri", item.localUri ?: JSONObject.NULL)
                        put("playedAt", item.playedAt)
                        put("playCount", item.playCount)
                    })
                }
            })
        }
        root.toString(2)
    }

    suspend fun importFromJson(database: AuralisDatabase, jsonString: String): Result<BackupSummary> =
        withContext(Dispatchers.IO) {
            try {
                val root = JSONObject(jsonString)
                val schemaVersion = root.optInt("schemaVersion", -1)
                if (!validateBackupHeader(schemaVersion)) {
                    return@withContext Result.failure(IllegalArgumentException("Unsupported backup schema version: $schemaVersion"))
                }

                var favCount = 0
                val favArray = root.optJSONArray("favorites") ?: JSONArray()
                for (i in 0 until favArray.length()) {
                    val obj = favArray.getJSONObject(i)
                    val songId = obj.optString("songId")
                    if (songId.isBlank()) continue
                    database.favoriteDao().insert(
                        Favorite(
                            songId = songId,
                            title = obj.optString("title", "Unknown"),
                            artist = obj.optString("artist", "Unknown"),
                            album = obj.optString("album", ""),
                            artworkUrl = obj.optString("artworkUrl").takeIf { it.isNotBlank() && it != "null" },
                            durationMs = obj.optLong("durationMs", 0L),
                            source = obj.optString("source", "local"),
                            sourceId = obj.optString("sourceId", songId),
                            localUri = obj.optString("localUri").takeIf { it.isNotBlank() && it != "null" },
                            addedAt = obj.optLong("addedAt", System.currentTimeMillis())
                        )
                    )
                    favCount++
                }

                var playlistCount = 0
                var playlistSongCount = 0
                val playlistArray = root.optJSONArray("playlists") ?: JSONArray()
                for (i in 0 until playlistArray.length()) {
                    val obj = playlistArray.getJSONObject(i)
                    val name = obj.optString("name").trim()
                    if (name.isBlank()) continue
                    val newPlaylistId = database.playlistDao().insertPlaylist(
                        Playlist(
                            name = name,
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                    playlistCount++
                    val songsArr = obj.optJSONArray("songs") ?: JSONArray()
                    for (j in 0 until songsArr.length()) {
                        val s = songsArr.getJSONObject(j)
                        val songId = s.optString("songId")
                        if (songId.isBlank()) continue
                        database.playlistDao().insertPlaylistSong(
                            PlaylistSong(
                                playlistId = newPlaylistId,
                                songId = songId,
                                title = s.optString("title", "Unknown"),
                                artist = s.optString("artist", "Unknown"),
                                album = s.optString("album", ""),
                                artworkUrl = s.optString("artworkUrl").takeIf { it.isNotBlank() && it != "null" },
                                durationMs = s.optLong("durationMs", 0L),
                                source = s.optString("source", "local"),
                                sourceId = s.optString("sourceId", songId),
                                localUri = s.optString("localUri").takeIf { it.isNotBlank() && it != "null" },
                                position = s.optInt("position", j),
                                addedAt = s.optLong("addedAt", System.currentTimeMillis())
                            )
                        )
                        playlistSongCount++
                    }
                }

                var historyCount = 0
                val historyArray = root.optJSONArray("history") ?: JSONArray()
                for (i in 0 until historyArray.length()) {
                    val obj = historyArray.getJSONObject(i)
                    val songId = obj.optString("songId")
                    if (songId.isBlank()) continue
                    database.playbackHistoryDao().insert(
                        PlaybackHistory(
                            songId = songId,
                            title = obj.optString("title", "Unknown"),
                            artist = obj.optString("artist", "Unknown"),
                            album = obj.optString("album", ""),
                            artworkUrl = obj.optString("artworkUrl").takeIf { it.isNotBlank() && it != "null" },
                            durationMs = obj.optLong("durationMs", 0L),
                            source = obj.optString("source", "local"),
                            sourceId = obj.optString("sourceId", songId),
                            localUri = obj.optString("localUri").takeIf { it.isNotBlank() && it != "null" },
                            playedAt = obj.optLong("playedAt", System.currentTimeMillis()),
                            playCount = obj.optInt("playCount", 1)
                        )
                    )
                    historyCount++
                }

                Result.success(BackupSummary(favCount, playlistCount, playlistSongCount, historyCount))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun clearAllUserData(context: Context, database: AuralisDatabase) = withContext(Dispatchers.IO) {
        database.clearAllTables()
        DownloadCacheManager.clearCache(context)
    }
}
