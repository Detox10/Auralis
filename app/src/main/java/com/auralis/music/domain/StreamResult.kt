package com.auralis.music.domain

data class StreamResult(
    val mediaUri: String,
    val title: String,
    val durationMs: Long,
    val mimeType: String? = null,
    val bitrate: Int? = null,
    val source: String
)
