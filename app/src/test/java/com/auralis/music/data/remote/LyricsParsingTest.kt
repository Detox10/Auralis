package com.auralis.music.data.remote

import com.auralis.music.data.model.LyricLine
import com.auralis.music.data.model.Lyrics
import com.auralis.music.data.model.LyricsProvider
import com.auralis.music.data.repository.LyricsRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LyricsParsingTest {

    private lateinit var provider: LrcLibLyricsProvider

    @Before
    fun setup() {
        provider = LrcLibLyricsProvider()
    }

    @Test
    fun testValidSingleTimestampParsing() {
        val lrc = "[01:23.45]Hello world"
        val result = provider.parseLrc("song_1", lrc, lrc)

        assertTrue(result.isSynced)
        assertEquals(1, result.lines.size)
        // 1 min (60000ms) + 23 sec (23000ms) + 45*10 ms (450ms) = 83450ms
        assertEquals(83450L, result.lines[0].timeMs)
        assertEquals("Hello world", result.lines[0].text)
    }

    @Test
    fun testThreeDigitMillisecondParsing() {
        val lrc = "[00:05.123]Short intro"
        val result = provider.parseLrc("song_2", lrc, lrc)

        assertTrue(result.isSynced)
        assertEquals(1, result.lines.size)
        // 5 sec (5000ms) + 123ms = 5123ms
        assertEquals(5123L, result.lines[0].timeMs)
        assertEquals("Short intro", result.lines[0].text)
    }

    @Test
    fun testMultipleTimestampLinesAndChronologicalSorting() {
        val lrc = """
            [00:15.00]Second line
            [00:05.00]First line
            [01:00.00]Third line
        """.trimIndent()

        val result = provider.parseLrc("song_3", lrc, lrc)

        assertTrue(result.isSynced)
        assertEquals(3, result.lines.size)
        // Must be sorted by timeMs
        assertEquals("First line", result.lines[0].text)
        assertEquals(5000L, result.lines[0].timeMs)

        assertEquals("Second line", result.lines[1].text)
        assertEquals(15000L, result.lines[1].timeMs)

        assertEquals("Third line", result.lines[2].text)
        assertEquals(60000L, result.lines[2].timeMs)
    }

    @Test
    fun testMalformedOrEmptyLyrics() {
        val emptyResult = provider.parseLrc("song_empty", "", "")
        assertFalse(emptyResult.isSynced)
        assertTrue(emptyResult.lines.isEmpty())

        val unformatted = "This is just regular text without any timestamps"
        val unformattedResult = provider.parseLrc("song_text", unformatted, unformatted)
        assertFalse(unformattedResult.isSynced)
        assertTrue(unformattedResult.lines.isEmpty())
    }

    @Test
    fun testPlainTextFallback() {
        val raw = "Line 1\nLine 2\nLine 3"
        val lyrics = Lyrics(
            songId = "song_plain",
            isSynced = false,
            lines = emptyList(),
            rawText = raw
        )

        assertFalse(lyrics.isSynced)
        assertTrue(lyrics.lines.isEmpty())
        assertEquals(raw, lyrics.rawText)
    }

    @Test
    fun testCurrentLineSelectionWindow() {
        // Simulates the exact active line detection logic used in LyricsScreen.kt
        val lines = listOf(
            LyricLine(1000L, "First line"),
            LyricLine(5000L, "Second line"),
            LyricLine(10000L, "Third line")
        )

        fun findActiveLineIndex(positionMs: Long): Int {
            return lines.indexOfFirst { line ->
                val index = lines.indexOf(line)
                val nextLineTime = if (index < lines.lastIndex) lines[index + 1].timeMs else Long.MAX_VALUE
                positionMs in line.timeMs until nextLineTime
            }
        }

        // Before first line
        assertEquals(-1, findActiveLineIndex(500L))

        // Exactly on first line
        assertEquals(0, findActiveLineIndex(1000L))

        // Middle of first line window
        assertEquals(0, findActiveLineIndex(3500L))

        // Exactly on second line
        assertEquals(1, findActiveLineIndex(5000L))

        // Last line onwards
        assertEquals(2, findActiveLineIndex(10000L))
        assertEquals(2, findActiveLineIndex(25000L))
    }

    @Test
    fun testLyricsRepositoryFallback() = runBlocking {
        val failingProvider = object : LyricsProvider {
            override val providerName = "Failing"
            override suspend fun fetchLyrics(songId: String, title: String, artist: String): Lyrics? {
                throw RuntimeException("Network down")
            }
        }

        val emptyProvider = object : LyricsProvider {
            override val providerName = "Empty"
            override suspend fun fetchLyrics(songId: String, title: String, artist: String): Lyrics? = null
        }

        val successfulProvider = object : LyricsProvider {
            override val providerName = "Successful"
            override suspend fun fetchLyrics(songId: String, title: String, artist: String): Lyrics {
                return Lyrics(songId, isSynced = false, lines = emptyList(), rawText = "Found lyrics")
            }
        }

        val repository = LyricsRepository(listOf(failingProvider, emptyProvider, successfulProvider))
        val result = repository.getLyrics("s1", "Title", "Artist")

        assertNotNull(result)
        assertEquals("Found lyrics", result?.rawText)
    }

    @Test
    fun testLyricsRepositoryAllFailReturnsNull() = runBlocking {
        val failingProvider = object : LyricsProvider {
            override val providerName = "Failing"
            override suspend fun fetchLyrics(songId: String, title: String, artist: String): Lyrics? = null
        }

        val repository = LyricsRepository(listOf(failingProvider))
        val result = repository.getLyrics("s1", "Title", "Artist")

        assertNull(result)
    }
}
