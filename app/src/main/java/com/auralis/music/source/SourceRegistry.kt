package com.auralis.music.source

import com.auralis.music.domain.Song
import com.auralis.music.domain.StreamResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
class SourceRegistry(
    private val sources: Map<String, MusicSource>
) {
    constructor(
        localMusicSource: LocalMusicSource,
        youTubeMusicSource: YouTubeMusicSource,
        smbMusicSource: SmbMusicSource? = null
    ) : this(
        buildMap {
            put(localMusicSource.id, localMusicSource)
            put(youTubeMusicSource.id, youTubeMusicSource)
            if (smbMusicSource != null) {
                put(smbMusicSource.id, smbMusicSource)
            }
        }
    )

    private val _enabledSources = MutableStateFlow(sources.keys)
    val enabledSources: StateFlow<Set<String>> = _enabledSources.asStateFlow()

    fun setSourceEnabled(sourceId: String, enabled: Boolean) {
        val current = _enabledSources.value.toMutableSet()
        if (enabled) {
            current.add(sourceId)
        } else {
            current.remove(sourceId)
        }
        _enabledSources.value = current
    }

    fun getSource(sourceId: String): MusicSource? {
        return if (_enabledSources.value.contains(sourceId)) {
            sources[sourceId]
        } else {
            null
        }
    }

    suspend fun searchAll(query: String): Map<String, Result<List<Song>>> {
        val results = mutableMapOf<String, Result<List<Song>>>()
        for (sourceId in _enabledSources.value) {
            val source = sources[sourceId] ?: continue
            if (source.isAvailable()) {
                try {
                    val songs = source.search(query)
                    results[sourceId] = Result.success(songs)
                } catch (e: Exception) {
                    results[sourceId] = Result.failure(e)
                }
            } else {
                results[sourceId] = Result.failure(Exception("Source not available"))
            }
        }
        return results
    }

    suspend fun searchSource(sourceId: String, query: String): Result<List<Song>> {
        val source = getSource(sourceId) ?: return Result.failure(Exception("Source not enabled or found"))
        return if (source.isAvailable()) {
            try {
                Result.success(source.search(query))
            } catch (e: Exception) {
                Result.failure(e)
            }
        } else {
            Result.failure(Exception("Source not available"))
        }
    }

    suspend fun getStream(song: Song): Result<StreamResult> {
        val source = getSource(song.source) ?: return Result.failure(Exception("Source not enabled or found"))
        return try {
            val stream = source.getStream(song)
            if (stream != null) {
                Result.success(stream)
            } else {
                Result.failure(Exception("Stream is null"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun healthCheck(): Map<String, Boolean> {
        val health = mutableMapOf<String, Boolean>()
        for ((id, source) in sources) {
            health[id] = try {
                source.healthCheck()
            } catch (e: Exception) {
                false
            }
        }
        return health
    }
}
