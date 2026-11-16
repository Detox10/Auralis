package com.auralis.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.auralis.music.domain.Song

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    queue: List<Song>,
    playlists: List<com.auralis.music.data.local.room.entity.Playlist>,
    favorites: List<com.auralis.music.data.local.room.entity.Favorite>,
    onDismissRequest: () -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Long, Song) -> Unit,
    onCreatePlaylist: () -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit,
    onClearPlayed: () -> Unit,
    onSaveAsPlaylist: () -> Unit,
    onSongClick: (Song) -> Unit,
    canDownload: (Song) -> Boolean = { false },
    onDownload: (Song) -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Up Next", style = MaterialTheme.typography.titleLarge)
                Row {
                    TextButton(onClick = onSaveAsPlaylist) {
                        Text("Save")
                    }
                    TextButton(onClick = onClearPlayed) {
                        Text("Clear Played")
                    }
                    TextButton(onClick = onClear) {
                        Text("Clear All")
                    }
                    IconButton(onClick = onDismissRequest) {
                        Icon(Icons.Default.Close, contentDescription = "Close Queue")
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            if (queue.isEmpty()) {
                AuralisEmptyState(message = "Queue is empty")
            } else {
                LazyColumn {
                    itemsIndexed(queue, key = { index, song -> "${song.id}_$index" }) { index, song ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = {
                                if (it == SwipeToDismissBoxValue.EndToStart || it == SwipeToDismissBoxValue.StartToEnd) {
                                    onRemove(index)
                                    true
                                } else false
                            }
                        )
                        
                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onErrorContainer)
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    AuralisSongRow(
                                        song = song,
                                        onClick = { onSongClick(song) },
                                        trailingIcon = {
                                            SongContextMenu(
                                                song = song,
                                                playlists = playlists,
                                                favorites = favorites,
                                                onPlayNext = { onPlayNext(song) },
                                                onAddToQueue = { onAddToQueue(song) },
                                                onAddToPlaylist = { playlistId -> onAddToPlaylist(playlistId, song) },
                                                onCreatePlaylist = onCreatePlaylist,
                                                onToggleFavorite = { onToggleFavorite(song) },
                                                onRemove = { onRemove(index) },
                                                onDownload = if (canDownload(song)) { { onDownload(song) } } else null
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
