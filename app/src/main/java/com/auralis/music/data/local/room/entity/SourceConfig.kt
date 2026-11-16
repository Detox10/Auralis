package com.auralis.music.data.local.room.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "source_configs")
data class SourceConfig(
    @PrimaryKey
    val sourceId: String,
    val isEnabled: Boolean,
    val requiresConfig: Boolean
)
