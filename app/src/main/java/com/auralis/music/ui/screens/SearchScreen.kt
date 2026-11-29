package com.auralis.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.auralis.music.MainViewModel
import com.auralis.music.ui.AuralisWidthClass
import com.auralis.music.ui.components.AuralisErrorState
import com.auralis.music.ui.components.AuralisSkeleton
import com.auralis.music.ui.components.AuralisEmptyState
import com.auralis.music.ui.components.AuralisSongRow
import com.auralis.music.ui.rememberAuralisWindowSpec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val windowSpec = rememberAuralisWindowSpec()
    val isExpanded = windowSpec.widthClass == AuralisWidthClass.EXPANDED
    var query by remember { mutableStateOf("") }
    var searchTarget by remember { mutableStateOf("youtube") } // "youtube", "local", "smb"

    val searchResults by viewModel.searchResults.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val isOffline by viewModel.isEffectivelyOffline.collectAsState()
    val smbEnabled by viewModel.smbEnabled.collectAsState()
    val searchHistory by viewModel.searchHistory.collectAsState()
    
    // Force local search if offline
    LaunchedEffect(isOffline) {
        if (isOffline && searchTarget == "youtube") {
            searchTarget = "local"
        }
    }

    val executeSearch: (String) -> Unit = { targetQuery ->
        val q = targetQuery.trim()
        if (q.isNotBlank()) {
            query = q
            viewModel.recordSearchQuery(q)
            when (searchTarget) {
                "smb" -> viewModel.searchSmb(q)
                "local" -> viewModel.search(q, true)
                else -> viewModel.search(q, false)
            }
        }
    }

    @Composable
    fun SearchControlsPane(paneModifier: Modifier) {
        Column(modifier = paneModifier) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Search",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (isOffline) {
                Text(
                    text = "Offline Mode - Search restricted to local music",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search songs, artists, or albums") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = searchTarget == "youtube",
                    onClick = { if (!isOffline) searchTarget = "youtube" },
                    label = { Text("YouTube") },
                    enabled = !isOffline
                )
                FilterChip(
                    selected = searchTarget == "local",
                    onClick = { searchTarget = "local" },
                    label = { Text("Local") }
                )
                if (smbEnabled) {
                    FilterChip(
                        selected = searchTarget == "smb",
                        onClick = { searchTarget = "smb" },
                        label = { Text("SMB") }
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = { executeSearch(query) },
                    enabled = query.isNotBlank() && !isLoading
                ) {
                    Text("Search")
                }
            }
        }
    }

    @Composable
    fun SearchResultsPane(paneModifier: Modifier) {
        Box(modifier = paneModifier) {
            when {
                isLoading -> AuralisSkeleton()
                error != null -> AuralisErrorState(error = error!!)
                searchResults.isEmpty() && query.isNotEmpty() && !isLoading -> {
                    AuralisEmptyState(message = "No results found for \"$query\"")
                }
                searchResults.isNotEmpty() -> {
                    val playlists by viewModel.playlists.collectAsState()
                    val favorites by viewModel.favorites.collectAsState()
                    var showCreateDialog by remember { mutableStateOf(false) }

                    if (showCreateDialog) {
                        com.auralis.music.ui.components.CreatePlaylistDialog(
                            onDismiss = { showCreateDialog = false },
                            onCreate = { name -> viewModel.createPlaylist(name) }
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        items(searchResults) { song ->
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
                }
                else -> {
                    if (searchHistory.isNotEmpty() && query.isBlank()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Recent Searches", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                TextButton(onClick = { viewModel.clearSearchHistory() }) {
                                    Text("Clear History")
                                }
                            }
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(searchHistory) { item ->
                                    ListItem(
                                        leadingContent = { Icon(Icons.Default.History, contentDescription = null) },
                                        headlineContent = { Text(item.query) },
                                        trailingContent = {
                                            IconButton(onClick = { viewModel.deleteSearchHistory(item.normalizedQuery) }) {
                                                Icon(Icons.Default.Close, contentDescription = "Remove")
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().clickable { executeSearch(item.query) }
                                    )
                                }
                            }
                        }
                    } else {
                        AuralisEmptyState(message = "What do you want to listen to?")
                    }
                }
            }
        }
    }

    if (isExpanded) {
        Row(
            modifier = modifier.fillMaxSize().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            SearchControlsPane(Modifier.weight(0.38f).fillMaxHeight())
            SearchResultsPane(Modifier.weight(0.62f).fillMaxHeight().padding(top = 16.dp))
        }
    } else {
        Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            SearchControlsPane(Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
            SearchResultsPane(Modifier.fillMaxSize())
        }
    }
}
