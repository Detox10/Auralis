package com.auralis.music.source

import com.auralis.music.domain.Song
import com.auralis.music.domain.StreamResult

interface MusicSource {
    val id: String
    val displayName: String

    // Capabilities
    val canSearch: Boolean
    val canStream: Boolean
    val canDownload: Boolean
    val hasMetadata: Boolean
    val hasLyrics: Boolean
    val supportsQualitySelection: Boolean
    val requiresAuthentication: Boolean

    suspend fun search(query: String): List<Song>
    suspend fun getStream(song: Song): StreamResult?

    fun isAvailable(): Boolean
    fun isEnabled(): Boolean = true
    suspend fun healthCheck(): Boolean
}
