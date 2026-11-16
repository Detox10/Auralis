package com.auralis.music.data.repository

import com.auralis.music.data.model.Lyrics
import com.auralis.music.data.model.LyricsProvider

class LyricsRepository(
    private val providers: List<LyricsProvider>
) {
    suspend fun getLyrics(songId: String, title: String, artist: String): Lyrics? {
        for (provider in providers) {
            try {
                val lyrics = provider.fetchLyrics(songId, title, artist)
                if (lyrics != null) {
                    return lyrics
                }
            } catch (e: Exception) {
                // Ignore and try next provider
            }
        }
        return null
    }
}
