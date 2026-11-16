package com.auralis.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.offline.Download
import com.auralis.music.MainViewModel
import com.auralis.music.data.repository.DownloadStateInfo
import com.auralis.music.domain.Song
import com.auralis.music.ui.components.AuralisSongRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val downloadedSongs by viewModel.downloadedSongs.collectAsState()
    val activeDownloads by viewModel.app.downloadRepository.activeDownloads.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Downloads") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (downloadedSongs.isEmpty() && activeDownloads.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text("No downloads yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = paddingValues
            ) {
                if (activeDownloads.isNotEmpty()) {
                    item {
                        Text(
                            text = "Active Downloads",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    items(activeDownloads) { stateInfo ->
                        ActiveDownloadItem(
                            stateInfo = stateInfo,
                            onCancel = { viewModel.removeDownload(stateInfo.songId) },
                            onRetry = { viewModel.downloadSong(stateInfo.song) }
                        )
                    }
                }

                if (downloadedSongs.isNotEmpty()) {
                    item {
                        Text(
                            text = "Completed",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    items(downloadedSongs) { song ->
                        AuralisSongRow(
                            song = song,
                            onClick = { viewModel.playSong(song) },
                            trailingIcon = {
                                IconButton(onClick = { viewModel.removeDownload(song.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveDownloadItem(
    stateInfo: DownloadStateInfo,
    onCancel: () -> Unit,
    onRetry: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stateInfo.song.title, style = MaterialTheme.typography.bodyLarge)
            Text(text = stateInfo.song.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            
            Spacer(modifier = Modifier.height(4.dp))
            
            when (stateInfo.state) {
                Download.STATE_DOWNLOADING -> {
                    val progress = if (stateInfo.percentDownloaded != -1f) stateInfo.percentDownloaded / 100f else 0f
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    Text(text = "${stateInfo.percentDownloaded.toInt()}%", style = MaterialTheme.typography.labelSmall)
                }
                Download.STATE_QUEUED -> {
                    Text(text = "Queued...", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
                Download.STATE_FAILED -> {
                    Text(text = "Failed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }
        
        Spacer(modifier = Modifier.width(8.dp))
        
        if (stateInfo.state == Download.STATE_FAILED) {
            IconButton(onClick = onRetry) {
                Icon(Icons.Default.Refresh, contentDescription = "Retry")
            }
        } else {
            IconButton(onClick = onCancel) {
                Icon(Icons.Default.Delete, contentDescription = "Cancel")
            }
        }
    }
}
