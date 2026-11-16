package com.auralis.music.data.repository

import com.auralis.music.data.local.room.dao.PlaybackHistoryDao
import com.auralis.music.data.local.room.entity.PlaybackHistory
import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val dao: PlaybackHistoryDao) {
    fun getHistory(): Flow<List<PlaybackHistory>> = dao.getRecentHistory(100)
    
    fun getMostPlayed(): Flow<List<PlaybackHistory>> = dao.getMostPlayedHistory(100)
    
    suspend fun addHistory(history: PlaybackHistory) {
        val existing = dao.getBySongId(history.songId)
        if (existing != null) {
            dao.insert(history.copy(
                id = existing.id,
                playCount = existing.playCount + 1,
                playedAt = history.playedAt
            ))
        } else {
            dao.insert(history.copy(playCount = 1))
        }
    }

    suspend fun removeHistory(songId: String) {
        dao.deleteBySongId(songId)
    }

    suspend fun clearHistory() {
        dao.clearHistory()
    }
}
