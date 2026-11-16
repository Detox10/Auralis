package com.auralis.music.data.repository

import com.auralis.music.data.local.room.dao.PlaylistDao
import com.auralis.music.data.local.room.entity.Playlist
import com.auralis.music.data.local.room.entity.PlaylistSong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class PlaylistRepository(private val dao: PlaylistDao) {
    fun getPlaylists(): Flow<List<Playlist>> = dao.getPlaylists()
    
    suspend fun createPlaylist(playlist: Playlist): Long {
        return dao.insertPlaylist(playlist)
    }
    
    suspend fun deletePlaylist(playlist: Playlist) {
        dao.deletePlaylist(playlist)
    }
    
    fun getPlaylistSongs(playlistId: Long): Flow<List<PlaylistSong>> {
        return dao.getPlaylistSongs(playlistId)
    }
    
    suspend fun addSongToPlaylist(song: PlaylistSong) {
        val count = dao.countSongInPlaylist(song.playlistId, song.songId)
        if (count == 0) {
            val nextPosition = (dao.getPlaylistSongs(song.playlistId).firstOrNull()?.size ?: 0)
            dao.insertPlaylistSong(song.copy(position = nextPosition))
        }
    }
    
    suspend fun removeSongFromPlaylist(playlistSongId: Long) {
        dao.removeSongFromPlaylist(playlistSongId)
    }
}
