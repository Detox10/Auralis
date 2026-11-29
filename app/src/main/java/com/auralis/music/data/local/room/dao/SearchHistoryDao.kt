package com.auralis.music.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.auralis.music.data.local.room.entity.SearchHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY timestampMs DESC LIMIT :limit")
    fun getRecentSearches(limit: Int = 30): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE normalizedQuery = :normalizedQuery")
    suspend fun deleteByNormalizedQuery(normalizedQuery: String)

    @Query("DELETE FROM search_history WHERE id NOT IN (SELECT id FROM search_history ORDER BY timestampMs DESC LIMIT :maxItems)")
    suspend fun trimOldest(maxItems: Int = 30)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()

    @Transaction
    suspend fun recordQuery(rawQuery: String, nowMs: Long = System.currentTimeMillis(), maxItems: Int = 30) {
        val trimmed = rawQuery.trim()
        if (trimmed.isBlank()) return
        val normalized = trimmed.lowercase()
        deleteByNormalizedQuery(normalized)
        insertOrReplace(
            SearchHistoryEntity(
                query = trimmed,
                normalizedQuery = normalized,
                timestampMs = nowMs
            )
        )
        trimOldest(maxItems)
    }
}
