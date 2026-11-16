package com.auralis.music.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.auralis.music.data.local.room.entity.Playlist
import com.auralis.music.data.local.room.entity.PlaylistSong
import com.auralis.music.domain.Song

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Playlist") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Name") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (text.isNotBlank()) {
                        onCreate(text.trim())
                    }
                    onDismiss()
                }
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    song: Song,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onCreateNew: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Add to Playlist",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(16.dp)
            )
            
            ListItem(
                headlineContent = { Text("New Playlist") },
                leadingContent = { Icon(Icons.Default.Add, contentDescription = null) },
                modifier = Modifier.clickable {
                    onDismiss()
                    onCreateNew()
                }
            )
            
            HorizontalDivider()
            
            LazyColumn {
                items(playlists) { playlist ->
                    ListItem(
                        headlineContent = { Text(playlist.name) },
                        modifier = Modifier.clickable {
                            onSelectPlaylist(playlist)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailSheet(
    playlist: Playlist,
    songs: List<PlaylistSong>,
    playlists: List<Playlist> = emptyList(),
    favorites: List<com.auralis.music.data.local.room.entity.Favorite> = emptyList(),
    onDismiss: () -> Unit,
    onPlayAll: (List<Song>) -> Unit,
    onPlaySong: (Song) -> Unit,
    onPlayNext: (Song) -> Unit = {},
    onAddToQueue: (Song) -> Unit = {},
    onAddToPlaylist: (Long, Song) -> Unit = { _, _ -> },
    onCreatePlaylist: () -> Unit = {},
    onToggleFavorite: (Song) -> Unit = {},
    onRemoveSong: (PlaylistSong) -> Unit,
    onDeletePlaylist: () -> Unit,
    canDownload: (Song) -> Boolean = { false },
    onDownload: (Song) -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDeletePlaylist) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Playlist")
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            if (songs.isNotEmpty()) {
                Button(
                    onClick = {
                        val mappedSongs = songs.map {
                            Song(it.songId, it.title, it.artist, it.album, it.artworkUrl, it.durationMs, it.source, it.sourceId, it.localUri)
                        }
                        onPlayAll(mappedSongs)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Play All")
                }

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    items(songs) { pSong ->
                        val song = Song(pSong.songId, pSong.title, pSong.artist, pSong.album, pSong.artworkUrl, pSong.durationMs, pSong.source, pSong.sourceId, pSong.localUri)
                        AuralisSongRow(
                            song = song,
                            onClick = { onPlaySong(song) },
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
                                    onRemove = { onRemoveSong(pSong) }, // We repurpose onRemove in the context menu for remove from playlist
                                    onDownload = if (canDownload(song)) { { onDownload(song) } } else null
                                )
                            }
                        )
                    }
                }
            } else {
                AuralisEmptyState(
                    message = "This playlist is empty.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}
