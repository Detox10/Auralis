package com.auralis.music.data.repository

import com.auralis.music.data.model.LyricLine
import com.auralis.music.data.model.Lyrics
import com.auralis.music.data.model.LyricsProvider
import kotlinx.coroutines.delay

class MockLyricsProvider : LyricsProvider {
    override val providerName = "Mock"

    override suspend fun fetchLyrics(songId: String, title: String, artist: String): Lyrics? {
        delay(1000) // Simulate network delay
        return Lyrics(
            songId = songId,
            isSynced = true,
            lines = listOf(
                LyricLine(1000, "♫ (Music playing) ♫"),
                LyricLine(5000, "These are mock lyrics for $title"),
                LyricLine(10000, "By $artist"),
                LyricLine(15000, "Since the real provider is not implemented yet."),
                LyricLine(20000, "Enjoy the synced highlighting!"),
                LyricLine(30000, "...")
            ),
            rawText = "♫ (Music playing) ♫\nThese are mock lyrics for $title\nBy $artist\nSince the real provider is not implemented yet.\nEnjoy the synced highlighting!\n..."
        )
    }
}
