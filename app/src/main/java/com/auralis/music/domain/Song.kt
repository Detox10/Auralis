package com.auralis.music.domain

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val source: String, // e.g., "youtube", "local"
    val sourceId: String, // ID specific to the source, e.g., video ID for YouTube or MediaStore URI for local
    val localUri: String? = null // if it's a local file
)
