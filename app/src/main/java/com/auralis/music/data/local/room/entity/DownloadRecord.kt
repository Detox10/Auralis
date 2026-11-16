package com.auralis.music.data.local.room.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "download_records")
data class DownloadRecord(
    @PrimaryKey
    val songId: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String?,
    val durationMs: Long,
    val source: String, // original source
    val sourceId: String, // original sourceId
    val localUri: String, // the downloaded file URI
    val downloadedAt: Long,
    val sizeBytes: Long
)
