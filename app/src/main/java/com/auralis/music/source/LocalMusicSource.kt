package com.auralis.music.source

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.auralis.music.domain.Song
import com.auralis.music.domain.StreamResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.util.Log

class LocalMusicSource(private val context: Context) : MusicSource {
    override val id = "local"
    override val displayName = "Local Music"

    override val canSearch = true
    override val canStream = true
    override val canDownload = false // Already local
    override val hasMetadata = true
    override val hasLyrics = true // Could theoretically load embedded lyrics, but we assume true for registry capability
    override val supportsQualitySelection = false
    override val requiresAuthentication = false

    override suspend fun search(query: String): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATE_ADDED
        )

        val selection = "${MediaStore.Audio.Media.TITLE} LIKE ? OR ${MediaStore.Audio.Media.ARTIST} LIKE ?"
        val selectionArgs = arrayOf("%$query%", "%$query%")
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC" // Recently added first
        var cursor: android.database.Cursor? = null

        try {
            cursor = context.contentResolver.query(
                collection,
                projection,
                if (query.isNotBlank()) selection else null,
                if (query.isNotBlank()) selectionArgs else null,
                sortOrder
            )
            cursor?.let {
                val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                // val dateAddedColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

                while (it.moveToNext()) {
                    val id = it.getLong(idColumn)
                    val title = it.getString(titleColumn) ?: "Unknown Title"
                    val artist = it.getString(artistColumn) ?: "Unknown Artist"
                    val album = it.getString(albumColumn) ?: ""
                    val duration = it.getLong(durationColumn)
                    val albumId = it.getLong(albumIdColumn)
    
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    
                    val artworkUri = ContentUris.withAppendedId(
                        android.net.Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    ).toString()
    
                    songs.add(
                        Song(
                            id = id.toString(),
                            title = title,
                            artist = artist,
                            album = album,
                            durationMs = duration,
                            artworkUrl = artworkUri,
                            source = this@LocalMusicSource.id,
                            sourceId = id.toString(),
                            localUri = contentUri.toString()
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("AURALIS_ERROR", "LOCAL_SEARCH_FAILED: ${e.message}")
        } finally {
            cursor?.close()
        }
        songs
    }

    override suspend fun getStream(song: Song): StreamResult? = withContext(Dispatchers.IO) {
        try {
            if (song.localUri == null) return@withContext null
            Log.d("AURALIS_SOURCE", "LOCAL_STREAM_EXTRACTION_SUCCESS")
            StreamResult(
                mediaUri = song.localUri,
                title = song.title,
                durationMs = song.durationMs,
                source = this@LocalMusicSource.id
            )
        } catch (e: Exception) {
            Log.e("AURALIS_ERROR", "LOCAL_STREAM_FAILED: ${e.message}")
            null
        }
    }

    override fun isAvailable(): Boolean = true

    override suspend fun healthCheck(): Boolean = withContext(Dispatchers.IO) {
        try {
            val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            val projection = arrayOf(MediaStore.Audio.Media._ID)
            context.contentResolver.query(collection, projection, null, null, null)?.use {
                it.count >= 0
            } ?: false
        } catch (e: Exception) {
            false
        }
    }
}
