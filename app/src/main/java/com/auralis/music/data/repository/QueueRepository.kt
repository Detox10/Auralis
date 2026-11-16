package com.auralis.music.data.repository

import com.auralis.music.data.local.room.dao.QueueDao
import com.auralis.music.data.local.room.entity.QueueItem
import kotlinx.coroutines.flow.Flow

class QueueRepository(private val queueDao: QueueDao) {

    fun getQueue(): Flow<List<QueueItem>> {
        return queueDao.getQueue()
    }

    suspend fun saveQueue(items: List<QueueItem>) {
        queueDao.clearQueue()
        queueDao.insertAll(items)
    }

    suspend fun clearQueue() {
        queueDao.clearQueue()
    }
}
