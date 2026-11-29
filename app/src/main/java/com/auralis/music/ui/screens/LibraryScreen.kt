package com.auralis.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.auralis.music.MainViewModel
import com.auralis.music.data.local.room.entity.Playlist
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import com.auralis.music.domain.Song
import com.auralis.music.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Songs", "Albums", "Artists", "Playlists", "Favorites", "History", "Downloads")
    
    val localMusic by viewModel.localMusic.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val history by viewModel.history.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val syncedPlaylists by viewModel.syncedYouTubePlaylists.collectAsState()
    val isSyncingYouTube by viewModel.isSyncingYouTube.collectAsState()
    val youTubeSyncMessage by viewModel.youTubeSyncMessage.collectAsState()
    val googleStatus by viewModel.googleAccountStatus.collectAsState()
    val smartPlaylistsEnabled by viewModel.smartPlaylistsEnabled.collectAsState()

    val smartPlaylists = remember(history, localMusic, smartPlaylistsEnabled) {
        if (smartPlaylistsEnabled) {
            com.auralis.music.data.repository.SmartPlaylistEngine.generateSmartPlaylists(
                history = history,
                localSongs = localMusic,
                cachedPredicate = { viewModel.isSongCached(it) }
            )
        } else {
            emptyList()
        }
    }
    
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var selectedSyncedPlaylist by remember { mutableStateOf<com.auralis.music.data.local.room.entity.SyncedYouTubePlaylistEntity?>(null) }
    var selectedSmartPlaylist by remember { mutableStateOf<com.auralis.music.data.repository.SmartPlaylist?>(null) }
    var selectedAlbum by remember { mutableStateOf<String?>(null) }
    var selectedArtist by remember { mutableStateOf<String?>(null) }

    val albums = remember(localMusic) { localMusic.groupBy { it.album }.filterKeys { it.isNotBlank() } }
    val artists = remember(localMusic) { localMusic.groupBy { it.artist }.filterKeys { it.isNotBlank() } }

    @Composable
    fun SongRowWithMenu(song: Song, subtitle: String? = null) {
        AuralisSongRow(
            song = song,
            subtitle = subtitle,
            onClick = { viewModel.playSong(song) },
            trailingIcon = {
                SongContextMenu(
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

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = "Your Library",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(16.dp)
        )

        ScrollableTabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            edgePadding = 16.dp
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { 
                        selectedTabIndex = index
                        selectedAlbum = null
                        selectedArtist = null
                        selectedPlaylist = null
                        selectedSyncedPlaylist = null
                        selectedSmartPlaylist = null
                    },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTabIndex) {
            0 -> {
                // Songs Tab
                var sortOption by remember { mutableStateOf("Title (A-Z)") }
                
                if (localMusic.isNotEmpty()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sort by: $sortOption", style = MaterialTheme.typography.bodyMedium)
                            IconButton(onClick = {
                                sortOption = if (sortOption == "Title (A-Z)") "Artist (A-Z)" else "Title (A-Z)"
                            }) {
                                Icon(Icons.Default.Add, contentDescription = "Sort") // Stub icon for sort
                            }
                        }
                        
                        val sortedSongs = remember(localMusic, sortOption) {
                            when (sortOption) {
                                "Title (A-Z)" -> localMusic.sortedBy { it.title }
                                "Artist (A-Z)" -> localMusic.sortedBy { it.artist }
                                else -> localMusic
                            }
                        }

                        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
                            items(sortedSongs) { song ->
                                SongRowWithMenu(song)
                            }
                        }
                    }
                } else {
                    AuralisEmptyState(
                        message = "No songs found on your device.",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            1 -> {
                // Albums Tab
                if (selectedAlbum != null) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            IconButton(onClick = { selectedAlbum = null }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                            Text(selectedAlbum!!, style = MaterialTheme.typography.titleLarge)
                        }
                        val albumSongs = albums[selectedAlbum] ?: emptyList()
                        val albumArtist = albumSongs.firstOrNull()?.artist ?: "Unknown Artist"
                        val totalDurationMs = albumSongs.sumOf { it.durationMs }
                        val albumArtwork = albumSongs.firstOrNull { it.artworkUrl != null }?.artworkUrl
                        
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                            item {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(120.dp)
                                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (albumArtwork != null) {
                                            coil.compose.AsyncImage(
                                                model = albumArtwork,
                                                contentDescription = "Album Art",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                            )
                                        } else {
                                            Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(48.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column {
                                        Text(albumArtist, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                                        Text("${albumSongs.size} tracks", style = MaterialTheme.typography.bodyMedium)
                                        val minutes = totalDurationMs / 60000
                                        Text("$minutes min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row {
                                            Button(onClick = { 
                                                viewModel.clearQueue()
                                                if (albumSongs.isNotEmpty()) {
                                                    viewModel.playSong(albumSongs.first())
                                                    albumSongs.drop(1).forEach { viewModel.enqueue(it) }
                                                }
                                            }) {
                                                Text("Play")
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            OutlinedButton(onClick = {
                                                val shuffled = albumSongs.shuffled()
                                                viewModel.clearQueue()
                                                if (shuffled.isNotEmpty()) {
                                                    viewModel.playSong(shuffled.first())
                                                    shuffled.drop(1).forEach { viewModel.enqueue(it) }
                                                }
                                            }) {
                                                Text("Shuffle")
                                            }
                                        }
                                    }
                                }
                            }
                            items(albumSongs) { song -> SongRowWithMenu(song) }
                        }
                    }
                } else {
                    if (albums.isNotEmpty()) {
                        LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 8.dp)) {
                            items(albums.keys.sorted()) { album ->
                                ListItem(
                                    headlineContent = { Text(album) },
                                    modifier = Modifier.clickable { selectedAlbum = album }
                                )
                            }
                        }
                    } else {
                        AuralisEmptyState(message = "No albums found.", modifier = Modifier.weight(1f))
                    }
                }
            }
            2 -> {
                // Artists Tab
                if (selectedArtist != null) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            IconButton(onClick = { selectedArtist = null }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                            Text(selectedArtist!!, style = MaterialTheme.typography.titleLarge)
                        }
                        val artistSongs = artists[selectedArtist] ?: emptyList()
                        val totalDurationMs = artistSongs.sumOf { it.durationMs }
                        val artistAlbums = artistSongs.map { it.album }.distinct().filter { it.isNotBlank() }
                        val artwork = artistSongs.firstOrNull { it.artworkUrl != null }?.artworkUrl

                        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                            item {
                                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(140.dp)
                                            .clip(androidx.compose.foundation.shape.CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (artwork != null) {
                                            coil.compose.AsyncImage(
                                                model = artwork,
                                                contentDescription = "Artist Art",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                            )
                                        } else {
                                            Icon(androidx.compose.material.icons.Icons.Default.Person, contentDescription = null, modifier = Modifier.size(64.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(selectedArtist!!, style = MaterialTheme.typography.headlineMedium)
                                    Text("${artistSongs.size} songs • ${artistAlbums.size} albums", style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row {
                                        Button(onClick = { 
                                            viewModel.clearQueue()
                                            if (artistSongs.isNotEmpty()) {
                                                viewModel.playSong(artistSongs.first())
                                                artistSongs.drop(1).forEach { viewModel.enqueue(it) }
                                            }
                                        }) {
                                            Text("Play All")
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        OutlinedButton(onClick = {
                                            val shuffled = artistSongs.shuffled()
                                            viewModel.clearQueue()
                                            if (shuffled.isNotEmpty()) {
                                                viewModel.playSong(shuffled.first())
                                                shuffled.drop(1).forEach { viewModel.enqueue(it) }
                                            }
                                        }) {
                                            Text("Shuffle")
                                        }
                                    }
                                }
                            }
                            items(artistSongs) { song -> SongRowWithMenu(song) }
                        }
                    }
                } else {
                    if (artists.isNotEmpty()) {
                        LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 8.dp)) {
                            items(artists.keys.sorted()) { artist ->
                                ListItem(
                                    headlineContent = { Text(artist) },
                                    modifier = Modifier.clickable { selectedArtist = artist }
                                )
                            }
                        }
                    } else {
                        AuralisEmptyState(message = "No artists found.", modifier = Modifier.weight(1f))
                    }
                }
            }
            3 -> {
                // Playlists Tab (Smart Playlists + Synced YouTube + Local Playlists)
                val activeSynced = selectedSyncedPlaylist
                val activeSmart = selectedSmartPlaylist
                if (activeSmart != null) {
                    Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { selectedSmartPlaylist = null }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                            Text(activeSmart.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        }
                        if (activeSmart.songs.isNotEmpty()) {
                            Row(modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    viewModel.clearQueue()
                                    viewModel.playSong(activeSmart.songs.first())
                                    activeSmart.songs.drop(1).forEach { viewModel.enqueue(it) }
                                }) { Text("Play All") }
                                TextButton(onClick = {
                                    val shuffled = activeSmart.songs.shuffled()
                                    viewModel.clearQueue()
                                    viewModel.playSong(shuffled.first())
                                    shuffled.drop(1).forEach { viewModel.enqueue(it) }
                                }) { Text("Shuffle") }
                                TextButton(onClick = {
                                    activeSmart.songs.forEach { viewModel.enqueue(it) }
                                }) { Text("Queue") }
                            }
                            LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                                items(activeSmart.songs) { song -> SongRowWithMenu(song) }
                            }
                        } else {
                            AuralisEmptyState(message = "No tracks match ${activeSmart.title} yet.", modifier = Modifier.weight(1f))
                        }
                    }
                } else if (activeSynced != null) {
                    val syncedTracks by viewModel.getSyncedYouTubeTracks(activeSynced.playlistId).collectAsState(initial = emptyList())
                    Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { selectedSyncedPlaylist = null }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                            Text(activeSynced.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                viewModel.importYouTubePlaylistToLocal(activeSynced.playlistId, activeSynced.title)
                            }) {
                                Text("Import Local")
                            }
                        }
                        if (youTubeSyncMessage != null) {
                            Text(
                                text = youTubeSyncMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                        if (syncedTracks.isNotEmpty()) {
                            val songs = syncedTracks.map { t ->
                                Song(
                                    id = t.songId,
                                    title = t.title,
                                    artist = t.artist,
                                    artworkUrl = t.artworkUrl,
                                    durationMs = t.durationMs,
                                    source = t.source,
                                    sourceId = t.sourceId
                                )
                            }
                            Row(modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    viewModel.clearQueue()
                                    viewModel.playSong(songs.first())
                                    songs.drop(1).forEach { viewModel.enqueue(it) }
                                }) { Text("Play All") }
                                TextButton(onClick = {
                                    val shuffled = songs.shuffled()
                                    viewModel.clearQueue()
                                    viewModel.playSong(shuffled.first())
                                    shuffled.drop(1).forEach { viewModel.enqueue(it) }
                                }) { Text("Shuffle") }
                            }
                            LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                                items(songs) { song -> SongRowWithMenu(song) }
                            }
                        } else {
                            AuralisEmptyState(message = "No tracks in this synced playlist.", modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
                            if (googleStatus.isConnected || syncedPlaylists.isNotEmpty()) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "YouTube Synced",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        TextButton(
                                            onClick = { viewModel.syncYouTubeAccount() },
                                            enabled = !isSyncingYouTube
                                        ) {
                                            Text(if (isSyncingYouTube) "Syncing..." else "Refresh")
                                        }
                                    }
                                }
                                if (youTubeSyncMessage != null) {
                                    item {
                                        Text(
                                            text = youTubeSyncMessage!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(bottom = 8.dp)
                                        )
                                    }
                                }
                                items(syncedPlaylists) { ytPlaylist ->
                                    ListItem(
                                        headlineContent = { Text(ytPlaylist.title) },
                                        supportingContent = { Text("${ytPlaylist.itemCount} tracks • YouTube") },
                                        trailingContent = {
                                            TextButton(onClick = {
                                                viewModel.importYouTubePlaylistToLocal(ytPlaylist.playlistId, ytPlaylist.title)
                                            }) {
                                                Text("Import")
                                            }
                                        },
                                        modifier = Modifier.clickable { selectedSyncedPlaylist = ytPlaylist }
                                    )
                                }
                                item { HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp)) }
                            }

                            if (smartPlaylistsEnabled && smartPlaylists.isNotEmpty()) {
                                item {
                                    Text(
                                        "Smart Playlists",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                items(smartPlaylists) { sp ->
                                    ListItem(
                                        headlineContent = { Text(sp.title) },
                                        supportingContent = { Text(sp.subtitle) },
                                        modifier = Modifier.clickable { selectedSmartPlaylist = sp }
                                    )
                                }
                                item { HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp)) }
                            }

                            item {
                                Text(
                                    "Local Playlists",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }

                            if (playlists.isNotEmpty()) {
                                items(playlists) { playlist ->
                                    ListItem(
                                        headlineContent = { Text(playlist.name) },
                                        modifier = Modifier.clickable {
                                            selectedPlaylist = playlist
                                        }
                                    )
                                }
                            } else {
                                item {
                                    AuralisEmptyState(
                                        message = "No local playlists found.",
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                                    )
                                }
                            }
                        }
                        FloatingActionButton(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Create Playlist")
                        }
                    }
                }
            }
            4 -> {
                // Favorites Tab
                if (favorites.isNotEmpty()) {
                    Column(modifier = Modifier.weight(1f)) {
                        TextButton(
                            onClick = {
                                viewModel.clearQueue()
                                if (favorites.isNotEmpty()) {
                                    val first = favorites.first()
                                    val firstSong = Song(first.songId, first.title, first.artist, first.album, first.artworkUrl, first.durationMs, first.source, first.sourceId, first.localUri)
                                    viewModel.playSong(firstSong)
                                    favorites.drop(1).forEach { fav ->
                                        viewModel.enqueue(Song(fav.songId, fav.title, fav.artist, fav.album, fav.artworkUrl, fav.durationMs, fav.source, fav.sourceId, fav.localUri))
                                    }
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text("Play All")
                        }
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                            items(favorites) { fav ->
                                val song = Song(
                                    id = fav.songId,
                                    title = fav.title,
                                    artist = fav.artist,
                                    album = fav.album,
                                    artworkUrl = fav.artworkUrl,
                                    durationMs = fav.durationMs,
                                    source = fav.source,
                                    sourceId = fav.sourceId,
                                    localUri = fav.localUri
                                )
                                SongRowWithMenu(song)
                            }
                        }
                    }
                } else {
                    AuralisEmptyState(
                        message = "Your favorite songs will appear here.",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            5 -> {
                // History Tab
                val mostPlayedHistory by viewModel.mostPlayedHistory.collectAsState()
                var historySortOption by remember { mutableStateOf("Recently Played") }
                val currentHistory = if (historySortOption == "Most Played") mostPlayedHistory else history

                if (currentHistory.isNotEmpty()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                historySortOption = if (historySortOption == "Recently Played") "Most Played" else "Recently Played"
                            }) {
                                Text("Sort: $historySortOption")
                            }
                            
                            Row {
                                TextButton(onClick = {
                                    viewModel.clearQueue()
                                    if (currentHistory.isNotEmpty()) {
                                        val first = currentHistory.first()
                                        val firstSong = Song(first.songId, first.title, first.artist, first.album, first.artworkUrl, first.durationMs, first.source, first.sourceId, first.localUri)
                                        viewModel.playSong(firstSong)
                                        currentHistory.drop(1).forEach { hist ->
                                            viewModel.enqueue(Song(hist.songId, hist.title, hist.artist, hist.album, hist.artworkUrl, hist.durationMs, hist.source, hist.sourceId, hist.localUri))
                                        }
                                    }
                                }) {
                                    Text("Play All")
                                }
                                
                                TextButton(onClick = {
                                    viewModel.clearHistory()
                                }) {
                                    Text("Clear")
                                }
                            }
                        }
                        
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                            items(currentHistory) { historyItem ->
                                val song = Song(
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
                                val subtitle = if (historySortOption == "Most Played") "${historyItem.playCount} plays" else null
                                SongRowWithMenu(song, subtitle = subtitle)
                            }
                        }
                    }
                } else {
                    AuralisEmptyState(
                        message = "Your listening history will appear here.",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            6 -> {
                // Downloads Tab
                val downloadedSongs by viewModel.downloadedSongs.collectAsState()
                if (downloadedSongs.isNotEmpty()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                viewModel.clearQueue()
                                if (downloadedSongs.isNotEmpty()) {
                                    viewModel.playSong(downloadedSongs.first())
                                    downloadedSongs.drop(1).forEach { viewModel.enqueue(it) }
                                }
                            }) {
                                Text("Play All")
                            }
                        }
                        
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                            items(downloadedSongs) { song ->
                                SongRowWithMenu(song)
                            }
                        }
                    }
                } else {
                    AuralisEmptyState(
                        message = "Downloaded songs will appear here.",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
    
    if (showCreateDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name ->
                viewModel.createPlaylist(name)
            }
        )
    }

    selectedPlaylist?.let { playlist ->
        val pSongs by viewModel.getPlaylistSongs(playlist.id).collectAsState(initial = emptyList())
        PlaylistDetailSheet(
            playlist = playlist,
            songs = pSongs,
            playlists = playlists,
            favorites = favorites,
            onDismiss = { selectedPlaylist = null },
            onPlayAll = { songsToPlay ->
                viewModel.clearQueue()
                if (songsToPlay.isNotEmpty()) {
                    viewModel.playSong(songsToPlay.first())
                    songsToPlay.drop(1).forEach { viewModel.enqueue(it) }
                }
            },
            onPlaySong = { song -> viewModel.playSong(song) },
            onPlayNext = { viewModel.playNext(it) },
            onAddToQueue = { viewModel.enqueue(it) },
            onAddToPlaylist = { playlistId, song -> viewModel.addSongToPlaylist(playlistId, song) },
            onCreatePlaylist = { showCreateDialog = true },
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onRemoveSong = { pSong -> viewModel.removeSongFromPlaylist(pSong.id) },
            onDeletePlaylist = {
                viewModel.deletePlaylist(playlist)
                selectedPlaylist = null
            },
            canDownload = { viewModel.canDownload(it) },
            onDownload = { viewModel.downloadSong(it) }
        )
    }
}
