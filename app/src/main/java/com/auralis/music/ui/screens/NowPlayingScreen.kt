package com.auralis.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.auralis.music.MainViewModel
import androidx.media3.common.Player
import com.auralis.music.ui.NowPlayingLayoutMode
import com.auralis.music.ui.components.AuralisSongRow
import com.auralis.music.ui.components.QueueSheet
import com.auralis.music.ui.components.AddToPlaylistSheet
import com.auralis.music.ui.components.CreatePlaylistDialog
import com.auralis.music.ui.rememberAuralisWindowSpec
import com.auralis.music.ui.theme.rememberArtworkPalette

@Composable
fun NowPlayingScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToLyrics: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentPosition by viewModel.currentPosition.collectAsState()
    val audioStats by viewModel.audioStats.collectAsState()
    val shuffleModeEnabled by viewModel.shuffleModeEnabled.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val queue by viewModel.queue.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val dynamicArtwork by viewModel.dynamicArtwork.collectAsState()
    val windowSpec = rememberAuralisWindowSpec()
    val layoutMode = windowSpec.nowPlayingLayoutMode
    val artworkPalette = rememberArtworkPalette(
        artworkUrl = currentSong?.artworkUrl,
        dynamicArtworkEnabled = dynamicArtwork
    )
    
    val isFavorite = currentSong?.let { song -> favorites.any { it.songId == song.id } } ?: false

    var showQueue by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showSaveQueueDialog by remember { mutableStateOf(false) }

    if (showQueue) {
        QueueSheet(
            queue = queue.map { qItem ->
                com.auralis.music.domain.Song(
                    id = qItem.songId,
                    title = qItem.title,
                    artist = qItem.artist,
                    album = qItem.album,
                    artworkUrl = qItem.artworkUrl,
                    durationMs = qItem.durationMs,
                    source = qItem.source,
                    sourceId = qItem.sourceId,
                    localUri = qItem.localUri
                )
            },
            playlists = playlists,
            favorites = favorites,
            onDismissRequest = { showQueue = false },
            onPlayNext = { viewModel.playNext(it) },
            onAddToQueue = { viewModel.enqueue(it) },
            onAddToPlaylist = { playlistId, song -> viewModel.addSongToPlaylist(playlistId, song) },
            onCreatePlaylist = { showCreateDialog = true },
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onRemove = { viewModel.dequeue(it) },
            onClear = { viewModel.clearQueue() },
            onClearPlayed = { viewModel.clearPlayedItems() },
            onSaveAsPlaylist = { 
                showSaveQueueDialog = true
            },
            onSongClick = { viewModel.playSong(it); showQueue = false },
            canDownload = { viewModel.canDownload(it) },
            onDownload = { viewModel.downloadSong(it) }
        )
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name ->
                viewModel.createPlaylist(name)
            }
        )
    }
    
    if (showSaveQueueDialog) {
        CreatePlaylistDialog(
            onDismiss = { showSaveQueueDialog = false },
            onCreate = { name ->
                viewModel.saveQueueAsPlaylist(name)
                showSaveQueueDialog = false
            }
        )
    }

    if (showAddToPlaylist && currentSong != null) {
        AddToPlaylistSheet(
            song = currentSong!!,
            playlists = playlists,
            onDismiss = { showAddToPlaylist = false },
            onCreateNew = { showCreateDialog = true },
            onSelectPlaylist = { playlist ->
                viewModel.addSongToPlaylist(playlist.id, currentSong!!)
            }
        )
    }

    // Immersive background driven by dynamic artwork palette when enabled
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        artworkPalette.dominantColor.copy(alpha = 0.65f),
                        artworkPalette.accentColor.copy(alpha = 0.25f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        val queueSongs = remember(queue) {
            queue.map { qItem ->
                com.auralis.music.domain.Song(
                    id = qItem.songId,
                    title = qItem.title,
                    artist = qItem.artist,
                    album = qItem.album,
                    artworkUrl = qItem.artworkUrl,
                    durationMs = qItem.durationMs,
                    source = qItem.source,
                    sourceId = qItem.sourceId,
                    localUri = qItem.localUri
                )
            }
        }

        @Composable
        fun ArtworkBox(artModifier: Modifier) {
            Box(
                modifier = artModifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceVariant,
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (currentSong?.artworkUrl != null) {
                    AsyncImage(
                        model = currentSong!!.artworkUrl,
                        contentDescription = "Album Art",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        @Composable
        fun TrackAndControlsBlock() {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentSong?.title ?: "No Track Playing",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentSong?.artist ?: "Unknown Artist",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { currentSong?.let { viewModel.toggleFavorite(it) } }) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val duration = currentSong?.durationMs ?: 0L
            val sliderValue = if (duration > 0) (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f

            Slider(
                value = sliderValue,
                onValueChange = { newValue ->
                    if (duration > 0) {
                        viewModel.seekTo((newValue * duration).toLong())
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(currentPosition), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatTime(duration), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = { viewModel.setShuffle(!shuffleModeEnabled) }) {
                    Icon(
                        Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleModeEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { viewModel.previous() }) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(32.dp))
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { viewModel.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                IconButton(onClick = { viewModel.next() }) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next", modifier = Modifier.size(32.dp))
                }
                val repeatIcon = when (repeatMode) {
                    Player.REPEAT_MODE_ONE -> Icons.Default.RepeatOne
                    else -> Icons.Default.Repeat
                }
                IconButton(
                    onClick = {
                        val nextMode = when (repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                        viewModel.setRepeatMode(nextMode)
                    }
                ) {
                    Icon(
                        repeatIcon,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Close", tint = MaterialTheme.colorScheme.onBackground)
                }
                Text(
                    text = currentSong?.source?.uppercase() ?: "AURALIS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
                Row {
                    IconButton(onClick = { showAddToPlaylist = true }) {
                        Icon(Icons.Default.PlaylistAdd, contentDescription = "Add to Playlist", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    val sleepTimerEpoch by viewModel.sleepTimerEndEpochMs.collectAsState()
                    var showSleepTimerDialog by remember { mutableStateOf(false) }

                    if (showSleepTimerDialog) {
                        AlertDialog(
                            onDismissRequest = { showSleepTimerDialog = false },
                            title = { Text("Sleep Timer") },
                            text = { Text("Stop playback after:") },
                            confirmButton = {
                                TextButton(onClick = { 
                                    viewModel.setSleepTimerEndEpochMs(System.currentTimeMillis() + 30 * 60 * 1000)
                                    showSleepTimerDialog = false 
                                }) { Text("30 min") }
                            },
                            dismissButton = {
                                TextButton(onClick = { 
                                    viewModel.setSleepTimerEndEpochMs(0)
                                    showSleepTimerDialog = false 
                                }) { Text("Off") }
                            }
                        )
                    }

                    IconButton(onClick = { showSleepTimerDialog = true }) {
                        Icon(
                            Icons.Default.Timer, 
                            contentDescription = "Sleep Timer", 
                            tint = if (sleepTimerEpoch > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(onClick = onNavigateToLyrics) {
                        Icon(androidx.compose.material.icons.Icons.Default.FormatQuote, contentDescription = "Lyrics", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    if (layoutMode != NowPlayingLayoutMode.TABLET_THREE_PANE) {
                        IconButton(onClick = { showQueue = true }) {
                            Icon(Icons.Default.QueueMusic, contentDescription = "Queue", tint = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            }

            when (layoutMode) {
                NowPlayingLayoutMode.TABLET_THREE_PANE -> {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(0.33f).fillMaxHeight(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ArtworkBox(Modifier.fillMaxWidth(0.85f))
                        }
                        Column(
                            modifier = Modifier.weight(0.35f).fillMaxHeight(),
                            verticalArrangement = Arrangement.Center
                        ) {
                            TrackAndControlsBlock()
                            Spacer(modifier = Modifier.height(16.dp))
                            OutlinedButton(
                                onClick = { showStats = !showStats },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (showStats) "Hide Stats for Nerds" else "Show Stats for Nerds")
                            }
                            if (showStats) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(12.dp)
                                ) {
                                    Text("Codec: ${audioStats.mimeType ?: "N/A"}", style = MaterialTheme.typography.bodySmall)
                                    Text("Bitrate: ${if (audioStats.bitrate > 0) "${audioStats.bitrate / 1000} kbps" else "N/A"}", style = MaterialTheme.typography.bodySmall)
                                    Text("Sample Rate: ${if (audioStats.sampleRate > 0) "${audioStats.sampleRate} Hz" else "N/A"}", style = MaterialTheme.typography.bodySmall)
                                    Text("Channels: ${if (audioStats.channelCount > 0) "${audioStats.channelCount}" else "N/A"}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.32f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                                .padding(12.dp)
                        ) {
                            Text("Up Next (${queueSongs.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(queueSongs) { qSong ->
                                    AuralisSongRow(song = qSong, onClick = { viewModel.playSong(qSong) })
                                }
                            }
                        }
                    }
                }
                NowPlayingLayoutMode.LANDSCAPE_PHONE_TWO_PANE -> {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.weight(0.42f).fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            ArtworkBox(Modifier.fillMaxHeight(0.88f))
                        }
                        Column(
                            modifier = Modifier.weight(0.58f).fillMaxHeight(),
                            verticalArrangement = Arrangement.Center
                        ) {
                            TrackAndControlsBlock()
                        }
                    }
                }
                NowPlayingLayoutMode.PORTRAIT_COMPACT -> {
                    Spacer(modifier = Modifier.weight(1f))
                    ArtworkBox(Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(48.dp))
                    TrackAndControlsBlock()
                    Spacer(modifier = Modifier.height(24.dp))
                    OutlinedButton(
                        onClick = { showStats = !showStats },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (showStats) "Hide Stats for Nerds" else "Show Stats for Nerds")
                    }
                    if (showStats) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(12.dp)
                        ) {
                            Text("Codec: ${audioStats.mimeType ?: "N/A"}", style = MaterialTheme.typography.bodySmall)
                            Text("Bitrate: ${if (audioStats.bitrate > 0) "${audioStats.bitrate / 1000} kbps" else "N/A"}", style = MaterialTheme.typography.bodySmall)
                            Text("Sample Rate: ${if (audioStats.sampleRate > 0) "${audioStats.sampleRate} Hz" else "N/A"}", style = MaterialTheme.typography.bodySmall)
                            Text("Channels: ${if (audioStats.channelCount > 0) "${audioStats.channelCount}" else "N/A"}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%d:%02d", minutes, seconds)
}
