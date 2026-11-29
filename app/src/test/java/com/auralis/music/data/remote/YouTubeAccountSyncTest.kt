package com.auralis.music.data.remote

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeAccountSyncTest {

    @Test
    fun `parseIso8601DurationMs parses hours, minutes, seconds, live P0D, and malformed inputs`() {
        assertEquals(222_000L, YouTubeAccountSyncClient.parseIso8601DurationMs("PT3M42S"))
        assertEquals(3_725_000L, YouTubeAccountSyncClient.parseIso8601DurationMs("PT1H2M5S"))
        assertEquals(45_000L, YouTubeAccountSyncClient.parseIso8601DurationMs("PT45S"))
        assertEquals(7_200_000L, YouTubeAccountSyncClient.parseIso8601DurationMs("PT2H"))
        assertEquals(0L, YouTubeAccountSyncClient.parseIso8601DurationMs("P0D"))
        assertEquals(0L, YouTubeAccountSyncClient.parseIso8601DurationMs("invalid"))
        assertEquals(0L, YouTubeAccountSyncClient.parseIso8601DurationMs(null))
    }

    @Test
    fun `fetchLikedVideos paginates via nextPageToken and skips deleted or private videos`() = runTest {
        var callCount = 0
        val client = YouTubeAccountSyncClient { url, token ->
            assertEquals("test_token", token)
            callCount++
            if (!url.contains("pageToken=")) {
                YouTubeAccountSyncClient.HttpResult(
                    200,
                    """
                    {
                      "nextPageToken": "PAGE_2",
                      "items": [
                        {
                          "id": "abc111",
                          "snippet": {
                            "title": "First Track",
                            "channelTitle": "Artist One",
                            "thumbnails": { "high": { "url": "https://img.example/1.jpg" } }
                          },
                          "contentDetails": { "duration": "PT3M10S" }
                        },
                        {
                          "id": "priv222",
                          "snippet": { "title": "Private video", "channelTitle": "Unknown" },
                          "contentDetails": { "duration": "PT0S" }
                        }
                      ]
                    }
                    """.trimIndent()
                )
            } else {
                YouTubeAccountSyncClient.HttpResult(
                    200,
                    """
                    {
                      "items": [
                        {
                          "id": "del333",
                          "snippet": { "title": "Deleted video", "channelTitle": "Unknown" },
                          "contentDetails": { "duration": "PT0S" }
                        },
                        {
                          "id": "xyz444",
                          "snippet": {
                            "title": "Second Track",
                            "channelTitle": "Artist Two"
                          },
                          "contentDetails": { "duration": "PT4M05S" }
                        }
                      ]
                    }
                    """.trimIndent()
                )
            }
        }

        val result = client.fetchLikedVideos("test_token")
        assertTrue(result.isSuccess)
        assertEquals(2, callCount)
        val songs = result.getOrThrow()
        assertEquals(2, songs.size)
        assertEquals("https://www.youtube.com/watch?v=abc111", songs[0].sourceId)
        assertEquals(190_000L, songs[0].durationMs)
        assertEquals("https://www.youtube.com/watch?v=xyz444", songs[1].sourceId)
        assertEquals(245_000L, songs[1].durationMs)
    }

    @Test
    fun `fetchPlaylistTracks handles HTTP 401 and 403 errors cleanly`() = runTest {
        val client401 = YouTubeAccountSyncClient { _, _ ->
            YouTubeAccountSyncClient.HttpResult(401, """{"error": {"message": "Invalid Credentials"}}""")
        }
        val res401 = client401.fetchPlaylistTracks("expired", "PL_1")
        assertTrue(res401.isFailure)
        assertTrue(res401.exceptionOrNull()?.message?.contains("401") == true)

        val client403 = YouTubeAccountSyncClient { _, _ ->
            YouTubeAccountSyncClient.HttpResult(403, """{"error": {"message": "Quota Exceeded"}}""")
        }
        val res403 = client403.fetchUserPlaylists("token")
        assertTrue(res403.isFailure)
        assertTrue(res403.exceptionOrNull()?.message?.contains("403") == true)
    }
}
