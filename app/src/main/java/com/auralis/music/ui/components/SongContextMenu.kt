package com.auralis.music.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.auralis.music.domain.Song
import com.auralis.music.data.local.room.entity.Playlist
import com.auralis.music.data.local.room.entity.Favorite as FavoriteEntity

@Composable
fun SongContextMenu(
    song: Song,
    playlists: List<Playlist>,
    favorites: List<FavoriteEntity>,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onCreatePlaylist: () -> Unit,
    onToggleFavorite: () -> Unit,
    canDownload: Boolean = false,
    onDownload: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    var showPlaylistsMenu by remember { mutableStateOf(false) }
    val isFavorite = favorites.any { it.songId == song.id }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "More Options")
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Play Next") },
                onClick = {
                    onPlayNext()
                    expanded = false
                }
            )
            DropdownMenuItem(
                text = { Text("Add to Queue") },
                onClick = {
                    onAddToQueue()
                    expanded = false
                }
            )
            DropdownMenuItem(
                text = { Text("Add to Playlist") },
                onClick = {
                    showPlaylistsMenu = true
                }
            )
            DropdownMenuItem(
                text = { Text(if (isFavorite) "Unfavorite" else "Favorite") },
                onClick = {
                    onToggleFavorite()
                    expanded = false
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null
                    )
                }
            )
            if (onDownload != null) {
                DropdownMenuItem(
                    text = {
                        androidx.compose.foundation.layout.Column {
                            Text("Download")
                            if (!canDownload) {
                                Text(
                                    text = "Auto-cached on playback",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    onClick = {
                        onDownload()
                        expanded = false
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = null,
                            tint = if (canDownload) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }
            if (onRemove != null) {
                DropdownMenuItem(
                    text = { Text("Remove") },
                    onClick = {
                        onRemove()
                        expanded = false
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Delete, contentDescription = null)
                    }
                )
            }
        }

        // Sub-menu for Playlists
        if (showPlaylistsMenu) {
            DropdownMenu(
                expanded = showPlaylistsMenu,
                onDismissRequest = { 
                    showPlaylistsMenu = false 
                    expanded = false 
                }
            ) {
                if (playlists.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text("Create New Playlist") },
                        onClick = {
                            onCreatePlaylist()
                            showPlaylistsMenu = false
                            expanded = false
                        }
                    )
                } else {
                    playlists.forEach { playlist ->
                        DropdownMenuItem(
                            text = { Text(playlist.name) },
                            onClick = {
                                onAddToPlaylist(playlist.id)
                                showPlaylistsMenu = false
                                expanded = false
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Create New Playlist") },
                        onClick = {
                            onCreatePlaylist()
                            showPlaylistsMenu = false
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
