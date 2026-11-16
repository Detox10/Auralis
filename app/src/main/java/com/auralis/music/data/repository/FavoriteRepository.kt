package com.auralis.music.data.repository

import com.auralis.music.data.local.room.dao.FavoriteDao
import com.auralis.music.data.local.room.entity.Favorite
import kotlinx.coroutines.flow.Flow

class FavoriteRepository(private val dao: FavoriteDao) {
    fun getFavorites(): Flow<List<Favorite>> = dao.getFavorites()
    
    fun isFavorite(songId: String): Flow<Boolean> = dao.isFavorite(songId)
    
    suspend fun addFavorite(favorite: Favorite) {
        dao.insert(favorite)
    }
    
    suspend fun removeFavorite(songId: String) {
        dao.removeBySongId(songId)
    }
}
