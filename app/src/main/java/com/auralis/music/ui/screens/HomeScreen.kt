package com.auralis.music.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.auralis.music.MainViewModel
import com.auralis.music.ui.AuralisWidthClass
import com.auralis.music.ui.components.AuralisEmptyState
import com.auralis.music.ui.components.AuralisSongRow
import com.auralis.music.ui.components.AuralisSongCard
import com.auralis.music.ui.rememberAuralisWindowSpec
import androidx.compose.runtime.setValue

@Composable
fun HomeScreen(viewModel: MainViewModel, onNavigate: (String) -> Unit, modifier: Modifier = Modifier) {
    val windowSpec = rememberAuralisWindowSpec()
    val isExpanded = windowSpec.widthClass == AuralisWidthClass.EXPANDED
    val localMusic by viewModel.localMusic.collectAsState()
    val discoveryMusic by viewModel.discoveryMusic.collectAsState()
    val discoveryError by viewModel.discoveryError.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val history by viewModel.history.collectAsState()

    val playlists by viewModel.playlists.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    var showCreateDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    val isOffline by viewModel.isEffectivelyOffline.collectAsState()

    if (showCreateDialog) {
        com.auralis.music.ui.components.CreatePlaylistDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name -> viewModel.createPlaylist(name) }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 32.dp, bottom = 96.dp)
    ) {
        item {
            Text(
                text = "Good Evening",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            if (isOffline) {
                Text(
                    text = "Offline Mode",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
            } else {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
        
        if (currentSong != null) {
            item {
                SectionHeader(title = "Current Playback")
                AuralisSongRow(
                    song = currentSong!!,
                    onClick = { viewModel.playSong(currentSong!!) },
                    trailingIcon = {
                        com.auralis.music.ui.components.SongContextMenu(
                            song = currentSong!!,
                            playlists = playlists,
                            favorites = favorites,
                            onPlayNext = { viewModel.playNext(currentSong!!) },
                            onAddToQueue = { viewModel.enqueue(currentSong!!) },
                            onAddToPlaylist = { playlistId -> viewModel.addSongToPlaylist(playlistId, currentSong!!) },
                            onCreatePlaylist = { showCreateDialog = true },
                            onToggleFavorite = { viewModel.toggleFavorite(currentSong!!) },
                            canDownload = viewModel.canDownload(currentSong!!),
                            onDownload = { viewModel.downloadSong(currentSong!!) }
                        )
                    }
                )
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
        
        if (!isOffline) {
            item {
                SectionHeader(title = "Discover on YouTube")
                if (discoveryMusic.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(discoveryMusic) { song ->
                        AuralisSongCard(
                            song = song,
                            onClick = { viewModel.playSong(song) }
                        )
                    }
                }
            } else if (discoveryError != null) {
                Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    AuralisEmptyState(
                        message = discoveryError ?: "Failed to load.",
                        modifier = Modifier.padding(vertical = 16.dp).height(80.dp)
                    )
                    androidx.compose.material3.Button(onClick = { viewModel.loadDiscoveryMusic() }) {
                        Text("Retry")
                    }
                }
            } else {
                AuralisEmptyState(
                    message = "Loading remote content...",
                    modifier = Modifier.padding(vertical = 16.dp).height(120.dp)
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
        }

        if (isExpanded) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionHeader(title = "Recently Played")
                        if (history.isNotEmpty()) {
                            history.take(5).forEach { historyItem ->
                                val song = com.auralis.music.domain.Song(
                                    id = historyItem.songId,
                                    title = historyItem.title,
                                    artist = historyItem.artist,
                                    album = historyItem.album,
                                    artworkUrl = historyItem.artworkUrl,
                                    durationMs = historyItem.durationMs,
                                    source = historyItem.source,
                                    sourceId = historyItem.sourceId,
                                    localUri = historyItem.localUri
                                )
                                AuralisSongRow(song = song, onClick = { viewModel.playSong(song) })
                            }
                        } else {
                            AuralisEmptyState(
                                message = "Your listening history will appear here.",
                                modifier = Modifier.padding(vertical = 16.dp).height(120.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        SectionHeader(title = "On Your Device")
                        if (localMusic.isNotEmpty()) {
                            localMusic.take(5).forEach { song ->
                                AuralisSongRow(
                                    song = song,
                                    onClick = { viewModel.playSong(song) },
                                    trailingIcon = {
                                        com.auralis.music.ui.components.SongContextMenu(
                                            song = song,
                                            playlists = playlists,
                                            favorites = favorites,
                                            onPlayNext = { viewModel.playNext(song) },
                                            onAddToQueue = { viewModel.enqueue(song) },
                                            onAddToPlaylist = { playlistId -> viewModel.addSongToPlaylist(playlistId, song) },
                                            onCreatePlaylist = { showCreateDialog = true },
                                            onToggleFavorite = { viewModel.toggleFavorite(song) },
                                            canDownload = viewModel.canDownload(song),
                                            onDownload = { viewModel.downloadSong(song) }
                                        )
                                    }
                                )
                            }
                        } else {
                            AuralisEmptyState(
                                message = "No local music found on your device.",
                                modifier = Modifier.padding(vertical = 16.dp).height(120.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        } else {
        item {
            SectionHeader(title = "Recently Played")
            if (history.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(history) { historyItem ->
                        val song = com.auralis.music.domain.Song(
                            id = historyItem.songId,
                            title = historyItem.title,
                            artist = historyItem.artist,
                            album = historyItem.album,
                            artworkUrl = historyItem.artworkUrl,
                            durationMs = historyItem.durationMs,
                            source = historyItem.source,
                            sourceId = historyItem.sourceId,
                            localUri = historyItem.localUri
                        )
                        AuralisSongCard(
                            song = song,
                            onClick = { viewModel.playSong(song) }
                        )
                    }
                }
            } else {
                AuralisEmptyState(
                    message = "Your listening history will appear here.",
                    modifier = Modifier.padding(vertical = 16.dp).height(120.dp)
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
        
        item {
            SectionHeader(title = "On Your Device")
            if (localMusic.isNotEmpty()) {
                Column {
                    localMusic.take(3).forEach { song ->
                        AuralisSongRow(
                            song = song,
                            onClick = { viewModel.playSong(song) },
                            trailingIcon = {
                                com.auralis.music.ui.components.SongContextMenu(
                                    song = song,
                                    playlists = playlists,
                                    favorites = favorites,
                                    onPlayNext = { viewModel.playNext(song) },
                                    onAddToQueue = { viewModel.enqueue(song) },
                                    onAddToPlaylist = { playlistId -> viewModel.addSongToPlaylist(playlistId, song) },
                                    onCreatePlaylist = { showCreateDialog = true },
                                    onToggleFavorite = { viewModel.toggleFavorite(song) },
                                    canDownload = viewModel.canDownload(song),
                                    onDownload = { viewModel.downloadSong(song) }
                                )
                            }
                        )
                    }
                }
            } else {
                AuralisEmptyState(
                    message = "No local music found on your device. Add some music to get started.",
                    modifier = Modifier.padding(vertical = 16.dp).height(120.dp)
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
        }

        item {
            SectionHeader(title = "Quick Access")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val sections = listOf("Local Music", "Favorites", "Playlists", "Downloads")
                items(sections) { section ->
                    QuickAccessCard(
                        title = section,
                        onClick = { onNavigate("Library") }
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(bottom = 12.dp)
    )
}

@Composable
fun QuickAccessCard(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    androidx.compose.material3.Surface(
        modifier = modifier.size(width = 120.dp, height = 80.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        onClick = onClick
    ) {
        Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
