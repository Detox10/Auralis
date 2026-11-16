package com.auralis.music.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.auralis.music.data.local.room.entity.SourceConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface SourceConfigDao {
    @Query("SELECT * FROM source_configs")
    fun getAllConfigs(): Flow<List<SourceConfig>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(config: SourceConfig)
}
