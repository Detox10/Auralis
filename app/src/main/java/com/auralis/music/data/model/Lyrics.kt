package com.auralis.music.data.model

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class Lyrics(
    val songId: String,
    val isSynced: Boolean,
    val lines: List<LyricLine>,
    val rawText: String? = null
)

interface LyricsProvider {
    val providerName: String
    suspend fun fetchLyrics(songId: String, title: String, artist: String): Lyrics?
}
