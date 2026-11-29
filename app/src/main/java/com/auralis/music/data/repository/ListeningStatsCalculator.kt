package com.auralis.music.data.repository

import com.auralis.music.data.local.room.entity.PlaybackHistory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StatsTimeframe(val label: String, val windowMs: Long?) {
    SEVEN_DAYS("7 Days", 7L * 24L * 60L * 60L * 1000L),
    THIRTY_DAYS("30 Days", 30L * 24L * 60L * 60L * 1000L),
    ALL_TIME("All Time", null)
}

data class ArtistStat(
    val artist: String,
    val playCount: Int
)

data class TrackStat(
    val songId: String,
    val title: String,
    val artist: String,
    val playCount: Int
)

data class DailyActivityStat(
    val dayLabel: String,
    val plays: Int
)

data class ListeningStatsSummary(
    val totalPlays: Int,
    val estimatedDurationMs: Long,
    val uniqueTracks: Int,
    val favoritesCount: Int,
    val playlistsCount: Int,
    val topArtists: List<ArtistStat>,
    val topTracks: List<TrackStat>,
    val dailyActivity: List<DailyActivityStat>
)

object ListeningStatsCalculator {

    fun compute(
        history: List<PlaybackHistory>,
        favoritesCount: Int,
        playlistsCount: Int,
        timeframe: StatsTimeframe,
        nowMs: Long = System.currentTimeMillis()
    ): ListeningStatsSummary {
        val filtered = if (timeframe.windowMs == null) {
            history
        } else {
            val cutoff = nowMs - timeframe.windowMs
            history.filter { it.playedAt >= cutoff }
        }

        if (filtered.isEmpty()) {
            return ListeningStatsSummary(
                totalPlays = 0,
                estimatedDurationMs = 0L,
                uniqueTracks = 0,
                favoritesCount = favoritesCount,
                playlistsCount = playlistsCount,
                topArtists = emptyList(),
                topTracks = emptyList(),
                dailyActivity = emptyList()
            )
        }

        val totalPlays = filtered.sumOf { it.playCount.coerceAtLeast(1) }
        val estimatedDurationMs = filtered.sumOf { item ->
            val duration = item.durationMs.coerceAtLeast(0L)
            duration * item.playCount.coerceAtLeast(1)
        }
        val uniqueTracks = filtered.map { it.songId }.distinct().size

        val topArtists = filtered
            .groupBy { it.artist.ifBlank { "Unknown Artist" } }
            .map { (artist, items) ->
                ArtistStat(artist = artist, playCount = items.sumOf { it.playCount.coerceAtLeast(1) })
            }
            .sortedByDescending { it.playCount }
            .take(5)

        val topTracks = filtered
            .sortedByDescending { it.playCount }
            .take(5)
            .map { TrackStat(it.songId, it.title, it.artist, it.playCount.coerceAtLeast(1)) }

        val formatter = SimpleDateFormat("MMM dd", Locale.US)
        val dailyActivity = filtered
            .groupBy { formatter.format(Date(it.playedAt)) }
            .entries
            .map { (day, items) ->
                DailyActivityStat(dayLabel = day, plays = items.sumOf { it.playCount.coerceAtLeast(1) })
            }
            .take(7)

        return ListeningStatsSummary(
            totalPlays = totalPlays,
            estimatedDurationMs = estimatedDurationMs,
            uniqueTracks = uniqueTracks,
            favoritesCount = favoritesCount,
            playlistsCount = playlistsCount,
            topArtists = topArtists,
            topTracks = topTracks,
            dailyActivity = dailyActivity
        )
    }
}
