package com.auralis.music.data.repository

import com.auralis.music.data.local.room.entity.PlaybackHistory
import com.auralis.music.domain.Song

data class SmartPlaylist(
    val id: String,
    val title: String,
    val subtitle: String,
    val songs: List<Song>
)

/**
 * Computes dynamic Smart Playlists strictly from persisted Room history, local MediaStore
 * tracks, and cached offline stream keys (never fabricated).
 */
object SmartPlaylistEngine {

    private const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L

    fun generateSmartPlaylists(
        history: List<PlaybackHistory>,
        localSongs: List<Song>,
        cachedPredicate: (Song) -> Boolean,
        nowMs: Long = System.currentTimeMillis(),
        maxPerList: Int = 50
    ): List<SmartPlaylist> {
        val mostPlayed = history
            .sortedWith(compareByDescending<PlaybackHistory> { it.playCount }.thenByDescending { it.playedAt })
            .take(maxPerList)
            .map { it.toSong() }

        val cutoff30d = nowMs - THIRTY_DAYS_MS
        val heavyRotation = history
            .filter { it.playedAt >= cutoff30d }
            .sortedWith(compareByDescending<PlaybackHistory> { it.playCount }.thenByDescending { it.playedAt })
            .take(maxPerList)
            .map { it.toSong() }

        val recentlyPlayed = history
            .sortedByDescending { it.playedAt }
            .distinctBy { it.songId }
            .take(maxPerList)
            .map { it.toSong() }

        val cachedFromHistory = history
            .map { it.toSong() }
            .filter { it.source != "local" && cachedPredicate(it) }
        val offlineReady = (localSongs + cachedFromHistory)
            .distinctBy { it.id }
            .take(maxPerList)

        return listOf(
            SmartPlaylist(
                id = "smart_most_played",
                title = "Most Played",
                subtitle = "${mostPlayed.size} tracks • Top play counts",
                songs = mostPlayed
            ),
            SmartPlaylist(
                id = "smart_heavy_rotation",
                title = "Heavy Rotation",
                subtitle = "${heavyRotation.size} tracks • Last 30 days",
                songs = heavyRotation
            ),
            SmartPlaylist(
                id = "smart_recently_played",
                title = "Recently Played",
                subtitle = "${recentlyPlayed.size} tracks • Latest unique plays",
                songs = recentlyPlayed
            ),
            SmartPlaylist(
                id = "smart_offline_ready",
                title = "Offline Ready",
                subtitle = "${offlineReady.size} tracks • Local & cached",
                songs = offlineReady
            )
        )
    }

    private fun PlaybackHistory.toSong(): Song = Song(
        id = songId,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        durationMs = durationMs,
        source = source,
        sourceId = sourceId,
        localUri = localUri
    )
}
