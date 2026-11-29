package com.auralis.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.auralis.music.MainViewModel
import com.auralis.music.data.local.room.entity.Favorite
import com.auralis.music.data.local.room.entity.PlaybackHistory
import com.auralis.music.data.local.room.entity.Playlist
import com.auralis.music.data.local.room.entity.SyncedYouTubePlaylistEntity
import com.auralis.music.data.repository.SmartPlaylist
import com.auralis.music.data.repository.SmartPlaylistEngine
import com.auralis.music.domain.Song
import com.auralis.music.ui.AuralisWidthClass
import com.auralis.music.ui.WindowLayoutClassifier
import com.auralis.music.ui.components.*
import com.auralis.music.ui.rememberAuralisWindowSpec

private data class LibraryCategoryItem(
    val title: String,
    val icon: ImageVector,
    val count: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }

    val localMusic by viewModel.localMusic.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val history by viewModel.history.collectAsState()
    val mostPlayedHistory by viewModel.mostPlayedHistory.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val syncedPlaylists by viewModel.syncedYouTubePlaylists.collectAsState()
    val downloadedSongs by viewModel.downloadedSongs.collectAsState()
    val isSyncingYouTube by viewModel.isSyncingYouTube.collectAsState()
    val youTubeSyncMessage by viewModel.youTubeSyncMessage.collectAsState()
    val googleStatus by viewModel.googleAccountStatus.collectAsState()
    val smartPlaylistsEnabled by viewModel.smartPlaylistsEnabled.collectAsState()

    val smartPlaylists = remember(history, localMusic, smartPlaylistsEnabled) {
        if (smartPlaylistsEnabled) {
            SmartPlaylistEngine.generateSmartPlaylists(
                history = history,
                localSongs = localMusic,
                cachedPredicate = { viewModel.isSongCached(it) }
            )
        } else {
            emptyList()
        }
    }

    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var selectedPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedSyncedPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSmartPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedAlbum by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedArtist by rememberSaveable { mutableStateOf<String?>(null) }
    var sortOption by rememberSaveable { mutableStateOf("Title (A-Z)") }
    var historySortOption by rememberSaveable { mutableStateOf("Recently Played") }

    val albums = remember(localMusic) { localMusic.groupBy { it.album }.filterKeys { it.isNotBlank() } }
    val artists = remember(localMusic) { localMusic.groupBy { it.artist }.filterKeys { it.isNotBlank() } }

    val selectedPlaylist = remember(playlists, selectedPlaylistId) {
        selectedPlaylistId?.let { id -> playlists.find { it.id == id } }
    }
    val selectedSyncedPlaylist = remember(syncedPlaylists, selectedSyncedPlaylistId) {
        selectedSyncedPlaylistId?.let { id -> syncedPlaylists.find { it.playlistId == id } }
    }
    val selectedSmartPlaylist = remember(smartPlaylists, selectedSmartPlaylistId) {
        selectedSmartPlaylistId?.let { id -> smartPlaylists.find { it.id == id } }
    }

    val categories = remember(
        localMusic.size,
        albums.size,
        artists.size,
        playlists.size,
        smartPlaylists.size,
        syncedPlaylists.size,
        favorites.size,
        history.size,
        downloadedSongs.size
    ) {
        listOf(
            LibraryCategoryItem("Songs", Icons.Default.MusicNote, localMusic.size),
            LibraryCategoryItem("Albums", Icons.Default.Album, albums.size),
            LibraryCategoryItem("Artists", Icons.Default.Person, artists.size),
            LibraryCategoryItem(
                "Playlists",
                Icons.AutoMirrored.Filled.QueueMusic,
                playlists.size + smartPlaylists.size + syncedPlaylists.size
            ),
            LibraryCategoryItem("Favorites", Icons.Default.Favorite, favorites.size),
            LibraryCategoryItem("History", Icons.Default.History, history.size),
            LibraryCategoryItem("Downloads", Icons.Default.Download, downloadedSongs.size)
        )
    }

    val selectCategory: (Int) -> Unit = { index ->
        selectedTabIndex = index
        selectedAlbum = null
        selectedArtist = null
        selectedPlaylistId = null
        selectedSyncedPlaylistId = null
        selectedSmartPlaylistId = null
    }

    val windowSpec = rememberAuralisWindowSpec()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= WindowLayoutClassifier.EXPANDED_MIN_DP.dp ||
            (windowSpec.widthClass == AuralisWidthClass.EXPANDED && maxWidth >= 700.dp)

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left master pane (260dp)
                Column(
                    modifier = Modifier
                        .width(260.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .testTag("library_master_pane")
                ) {
                    Text(
                        text = "Your Library",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(categories.size) { index ->
                            val item = categories[index]
                            val isSelected = selectedTabIndex == index
                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = item.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                icon = { Icon(item.icon, contentDescription = null) },
                                badge = {
                                    Text(
                                        text = item.count.toString(),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                selected = isSelected,
                                onClick = { selectCategory(index) },
                                modifier = Modifier.testTag("library_category_${item.title}")
                            )
                        }
                    }
                }

                VerticalDivider()

                // Right detail pane
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("library_detail_pane")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = categories[selectedTabIndex].title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("library_detail_title")
                        )
                        Text(
                            text = "${categories[selectedTabIndex].count} items",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider()
                    LibraryCategoryContent(
                        selectedTabIndex = selectedTabIndex,
                        isExpanded = true,
                        viewModel = viewModel,
                        localMusic = localMusic,
                        albums = albums,
                        artists = artists,
                        playlists = playlists,
                        syncedPlaylists = syncedPlaylists,
                        smartPlaylists = smartPlaylists,
                        smartPlaylistsEnabled = smartPlaylistsEnabled,
                        favorites = favorites,
                        history = history,
                        mostPlayedHistory = mostPlayedHistory,
                        downloadedSongs = downloadedSongs,
                        googleConnected = googleStatus.isConnected,
                        isSyncingYouTube = isSyncingYouTube,
                        youTubeSyncMessage = youTubeSyncMessage,
                        sortOption = sortOption,
                        onToggleSortOption = {
                            sortOption = if (sortOption == "Title (A-Z)") "Artist (A-Z)" else "Title (A-Z)"
                        },
                        historySortOption = historySortOption,
                        onToggleHistorySortOption = {
                            historySortOption = if (historySortOption == "Recently Played") "Most Played" else "Recently Played"
                        },
                        selectedAlbum = selectedAlbum,
                        onSelectAlbum = { selectedAlbum = it },
                        selectedArtist = selectedArtist,
                        onSelectArtist = { selectedArtist = it },
                        selectedSmartPlaylist = selectedSmartPlaylist,
                        onSelectSmartPlaylist = { selectedSmartPlaylistId = it?.id },
                        selectedSyncedPlaylist = selectedSyncedPlaylist,
                        onSelectSyncedPlaylist = { selectedSyncedPlaylistId = it?.playlistId },
                        onSelectPlaylist = { selectedPlaylistId = it.id },
                        onOpenCreatePlaylist = { showCreateDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            // Compact / Medium single-pane layout
            Column(modifier = Modifier.fillMaxSize()) {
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
                    categories.forEachIndexed { index, item ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectCategory(index) },
                            text = { Text(item.title) },
                            modifier = Modifier.testTag("library_tab_${item.title}")
                        )
                    }
                }

                LibraryCategoryContent(
                    selectedTabIndex = selectedTabIndex,
                    isExpanded = false,
                    viewModel = viewModel,
                    localMusic = localMusic,
                    albums = albums,
                    artists = artists,
                    playlists = playlists,
                    syncedPlaylists = syncedPlaylists,
                    smartPlaylists = smartPlaylists,
                    smartPlaylistsEnabled = smartPlaylistsEnabled,
                    favorites = favorites,
                    history = history,
                    mostPlayedHistory = mostPlayedHistory,
                    downloadedSongs = downloadedSongs,
                    googleConnected = googleStatus.isConnected,
                    isSyncingYouTube = isSyncingYouTube,
                    youTubeSyncMessage = youTubeSyncMessage,
                    sortOption = sortOption,
                    onToggleSortOption = {
                        sortOption = if (sortOption == "Title (A-Z)") "Artist (A-Z)" else "Title (A-Z)"
                    },
                    historySortOption = historySortOption,
                    onToggleHistorySortOption = {
                        historySortOption = if (historySortOption == "Recently Played") "Most Played" else "Recently Played"
                    },
                    selectedAlbum = selectedAlbum,
                    onSelectAlbum = { selectedAlbum = it },
                    selectedArtist = selectedArtist,
                    onSelectArtist = { selectedArtist = it },
                    selectedSmartPlaylist = selectedSmartPlaylist,
                    onSelectSmartPlaylist = { selectedSmartPlaylistId = it?.id },
                    selectedSyncedPlaylist = selectedSyncedPlaylist,
                    onSelectSyncedPlaylist = { selectedSyncedPlaylistId = it?.playlistId },
                    onSelectPlaylist = { selectedPlaylistId = it.id },
                    onOpenCreatePlaylist = { showCreateDialog = true },
                    modifier = Modifier.weight(1f)
                )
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
            onDismiss = { selectedPlaylistId = null },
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
                selectedPlaylistId = null
            },
            canDownload = { viewModel.canDownload(it) },
            onDownload = { viewModel.downloadSong(it) }
        )
    }
}

@Composable
private fun LibraryCategoryContent(
    selectedTabIndex: Int,
    isExpanded: Boolean,
    viewModel: MainViewModel,
    localMusic: List<Song>,
    albums: Map<String, List<Song>>,
    artists: Map<String, List<Song>>,
    playlists: List<Playlist>,
    syncedPlaylists: List<SyncedYouTubePlaylistEntity>,
    smartPlaylists: List<SmartPlaylist>,
    smartPlaylistsEnabled: Boolean,
    favorites: List<Favorite>,
    history: List<PlaybackHistory>,
    mostPlayedHistory: List<PlaybackHistory>,
    downloadedSongs: List<Song>,
    googleConnected: Boolean,
    isSyncingYouTube: Boolean,
    youTubeSyncMessage: String?,
    sortOption: String,
    onToggleSortOption: () -> Unit,
    historySortOption: String,
    onToggleHistorySortOption: () -> Unit,
    selectedAlbum: String?,
    onSelectAlbum: (String?) -> Unit,
    selectedArtist: String?,
    onSelectArtist: (String?) -> Unit,
    selectedSmartPlaylist: SmartPlaylist?,
    onSelectSmartPlaylist: (SmartPlaylist?) -> Unit,
    selectedSyncedPlaylist: SyncedYouTubePlaylistEntity?,
    onSelectSyncedPlaylist: (SyncedYouTubePlaylistEntity?) -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onOpenCreatePlaylist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val horizontalPad = if (isExpanded) 24.dp else 16.dp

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
                    onCreatePlaylist = onOpenCreatePlaylist,
                    onToggleFavorite = { viewModel.toggleFavorite(song) },
                    canDownload = viewModel.canDownload(song),
                    onDownload = { viewModel.downloadSong(song) }
                )
            }
        )
    }

    when (selectedTabIndex) {
        0 -> {
            // Songs
            if (localMusic.isNotEmpty()) {
                Column(modifier = modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPad, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Sort by: $sortOption", style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = onToggleSortOption) {
                            Icon(Icons.Default.Add, contentDescription = "Sort")
                        }
                    }

                    val sortedSongs = remember(localMusic, sortOption) {
                        when (sortOption) {
                            "Title (A-Z)" -> localMusic.sortedBy { it.title }
                            "Artist (A-Z)" -> localMusic.sortedBy { it.artist }
                            else -> localMusic
                        }
                    }

                    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPad, vertical = 8.dp)) {
                        items(sortedSongs) { song ->
                            SongRowWithMenu(song)
                        }
                    }
                }
            } else {
                AuralisEmptyState(
                    message = "No songs found on your device.",
                    modifier = modifier.fillMaxSize()
                )
            }
        }
        1 -> {
            // Albums
            if (selectedAlbum != null) {
                Column(modifier = modifier.fillMaxSize()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPad, vertical = 12.dp)
                    ) {
                        IconButton(onClick = { onSelectAlbum(null) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(selectedAlbum, style = MaterialTheme.typography.titleLarge)
                    }
                    val albumSongs = albums[selectedAlbum] ?: emptyList()
                    val albumArtist = albumSongs.firstOrNull()?.artist ?: "Unknown Artist"
                    val totalDurationMs = albumSongs.sumOf { it.durationMs }
                    val albumArtwork = albumSongs.firstOrNull { it.artworkUrl != null }?.artworkUrl

                    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPad)) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(120.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (albumArtwork != null) {
                                        AsyncImage(
                                            model = albumArtwork,
                                            contentDescription = "Album Art",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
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
            } else if (albums.isNotEmpty()) {
                val sortedAlbums = remember(albums) { albums.keys.sorted() }
                if (isExpanded) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        modifier = modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(sortedAlbums) { album ->
                            val albumSongs = albums[album] ?: emptyList()
                            val artwork = albumSongs.firstOrNull { it.artworkUrl != null }?.artworkUrl
                            val artist = albumSongs.firstOrNull()?.artist ?: "Unknown Artist"
                            LibraryGridCard(
                                title = album,
                                subtitle = "$artist • ${albumSongs.size} tracks",
                                artworkUrl = artwork,
                                fallbackIcon = Icons.Default.Album,
                                onClick = { onSelectAlbum(album) }
                            )
                        }
                    }
                } else {
                    LazyColumn(modifier = modifier.fillMaxSize().padding(horizontal = horizontalPad, vertical = 8.dp)) {
                        items(sortedAlbums) { album ->
                            ListItem(
                                headlineContent = { Text(album) },
                                modifier = Modifier.clickable { onSelectAlbum(album) }
                            )
                        }
                    }
                }
            } else {
                AuralisEmptyState(message = "No albums found.", modifier = modifier.fillMaxSize())
            }
        }
        2 -> {
            // Artists
            if (selectedArtist != null) {
                Column(modifier = modifier.fillMaxSize()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPad, vertical = 12.dp)
                    ) {
                        IconButton(onClick = { onSelectArtist(null) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(selectedArtist, style = MaterialTheme.typography.titleLarge)
                    }
                    val artistSongs = artists[selectedArtist] ?: emptyList()
                    val artistAlbums = artistSongs.map { it.album }.distinct().filter { it.isNotBlank() }
                    val artwork = artistSongs.firstOrNull { it.artworkUrl != null }?.artworkUrl

                    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPad)) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(140.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (artwork != null) {
                                        AsyncImage(
                                            model = artwork,
                                            contentDescription = "Artist Art",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(64.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(selectedArtist, style = MaterialTheme.typography.headlineMedium)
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
            } else if (artists.isNotEmpty()) {
                val sortedArtists = remember(artists) { artists.keys.sorted() }
                if (isExpanded) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        modifier = modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(sortedArtists) { artist ->
                            val artistSongs = artists[artist] ?: emptyList()
                            val artwork = artistSongs.firstOrNull { it.artworkUrl != null }?.artworkUrl
                            LibraryGridCard(
                                title = artist,
                                subtitle = "${artistSongs.size} songs",
                                artworkUrl = artwork,
                                fallbackIcon = Icons.Default.Person,
                                onClick = { onSelectArtist(artist) }
                            )
                        }
                    }
                } else {
                    LazyColumn(modifier = modifier.fillMaxSize().padding(horizontal = horizontalPad, vertical = 8.dp)) {
                        items(sortedArtists) { artist ->
                            ListItem(
                                headlineContent = { Text(artist) },
                                modifier = Modifier.clickable { onSelectArtist(artist) }
                            )
                        }
                    }
                }
            } else {
                AuralisEmptyState(message = "No artists found.", modifier = modifier.fillMaxSize())
            }
        }
        3 -> {
            // Playlists (Smart + Synced YouTube + Local)
            if (selectedSmartPlaylist != null) {
                Column(modifier = modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onSelectSmartPlaylist(null) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(selectedSmartPlaylist.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    }
                    if (selectedSmartPlaylist.songs.isNotEmpty()) {
                        Row(modifier = Modifier.padding(horizontal = horizontalPad), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                viewModel.clearQueue()
                                viewModel.playSong(selectedSmartPlaylist.songs.first())
                                selectedSmartPlaylist.songs.drop(1).forEach { viewModel.enqueue(it) }
                            }) { Text("Play All") }
                            TextButton(onClick = {
                                val shuffled = selectedSmartPlaylist.songs.shuffled()
                                viewModel.clearQueue()
                                viewModel.playSong(shuffled.first())
                                shuffled.drop(1).forEach { viewModel.enqueue(it) }
                            }) { Text("Shuffle") }
                            TextButton(onClick = {
                                selectedSmartPlaylist.songs.forEach { viewModel.enqueue(it) }
                            }) { Text("Queue") }
                        }
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPad)) {
                            items(selectedSmartPlaylist.songs) { song -> SongRowWithMenu(song) }
                        }
                    } else {
                        AuralisEmptyState(message = "No tracks match ${selectedSmartPlaylist.title} yet.", modifier = Modifier.weight(1f))
                    }
                }
            } else if (selectedSyncedPlaylist != null) {
                val syncedTracks by viewModel.getSyncedYouTubeTracks(selectedSyncedPlaylist.playlistId).collectAsState(initial = emptyList())
                Column(modifier = modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onSelectSyncedPlaylist(null) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(selectedSyncedPlaylist.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            viewModel.importYouTubePlaylistToLocal(selectedSyncedPlaylist.playlistId, selectedSyncedPlaylist.title)
                        }) {
                            Text("Import Local")
                        }
                    }
                    if (youTubeSyncMessage != null) {
                        Text(
                            text = youTubeSyncMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = horizontalPad, vertical = 4.dp)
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
                        Row(modifier = Modifier.padding(horizontal = horizontalPad), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPad)) {
                            items(songs) { song -> SongRowWithMenu(song) }
                        }
                    } else {
                        AuralisEmptyState(message = "No tracks in this synced playlist.", modifier = Modifier.weight(1f))
                    }
                }
            } else {
                Box(modifier = modifier.fillMaxSize()) {
                    if (isExpanded) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 200.dp),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (googleConnected || syncedPlaylists.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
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
                                items(syncedPlaylists) { ytPlaylist ->
                                    LibraryGridCard(
                                        title = ytPlaylist.title,
                                        subtitle = "${ytPlaylist.itemCount} tracks • YouTube",
                                        artworkUrl = ytPlaylist.artworkUrl,
                                        fallbackIcon = Icons.AutoMirrored.Filled.QueueMusic,
                                        onClick = { onSelectSyncedPlaylist(ytPlaylist) }
                                    )
                                }
                            }

                            if (smartPlaylistsEnabled && smartPlaylists.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Text(
                                        "Smart Playlists",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                items(smartPlaylists) { sp ->
                                    LibraryGridCard(
                                        title = sp.title,
                                        subtitle = sp.subtitle,
                                        artworkUrl = sp.songs.firstOrNull { it.artworkUrl != null }?.artworkUrl,
                                        fallbackIcon = Icons.AutoMirrored.Filled.QueueMusic,
                                        onClick = { onSelectSmartPlaylist(sp) }
                                    )
                                }
                            }

                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    "Local Playlists",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }

                            if (playlists.isNotEmpty()) {
                                items(playlists) { playlist ->
                                    LibraryGridCard(
                                        title = playlist.name,
                                        subtitle = "Local Playlist",
                                        artworkUrl = null,
                                        fallbackIcon = Icons.AutoMirrored.Filled.QueueMusic,
                                        onClick = { onSelectPlaylist(playlist) }
                                    )
                                }
                            } else {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    AuralisEmptyState(
                                        message = "No local playlists found.",
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPad, vertical = 8.dp)) {
                            if (googleConnected || syncedPlaylists.isNotEmpty()) {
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
                                            text = youTubeSyncMessage,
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
                                        modifier = Modifier.clickable { onSelectSyncedPlaylist(ytPlaylist) }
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
                                        modifier = Modifier.clickable { onSelectSmartPlaylist(sp) }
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
                                        modifier = Modifier.clickable { onSelectPlaylist(playlist) }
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
                    }

                    FloatingActionButton(
                        onClick = onOpenCreatePlaylist,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Create Playlist")
                    }
                }
            }
        }
        4 -> {
            // Favorites
            if (favorites.isNotEmpty()) {
                Column(modifier = modifier.fillMaxSize()) {
                    TextButton(
                        onClick = {
                            viewModel.clearQueue()
                            val first = favorites.first()
                            val firstSong = Song(first.songId, first.title, first.artist, first.album, first.artworkUrl, first.durationMs, first.source, first.sourceId, first.localUri)
                            viewModel.playSong(firstSong)
                            favorites.drop(1).forEach { fav ->
                                viewModel.enqueue(Song(fav.songId, fav.title, fav.artist, fav.album, fav.artworkUrl, fav.durationMs, fav.source, fav.sourceId, fav.localUri))
                            }
                        },
                        modifier = Modifier.padding(horizontal = horizontalPad)
                    ) {
                        Text("Play All")
                    }
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(start = horizontalPad, end = horizontalPad, bottom = 8.dp)) {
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
                    modifier = modifier.fillMaxSize()
                )
            }
        }
        5 -> {
            // History
            val currentHistory = if (historySortOption == "Most Played") mostPlayedHistory else history
            if (currentHistory.isNotEmpty()) {
                Column(modifier = modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPad),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onToggleHistorySortOption) {
                            Text("Sort: $historySortOption")
                        }
                        Row {
                            TextButton(onClick = {
                                viewModel.clearQueue()
                                val first = currentHistory.first()
                                val firstSong = Song(first.songId, first.title, first.artist, first.album, first.artworkUrl, first.durationMs, first.source, first.sourceId, first.localUri)
                                viewModel.playSong(firstSong)
                                currentHistory.drop(1).forEach { hist ->
                                    viewModel.enqueue(Song(hist.songId, hist.title, hist.artist, hist.album, hist.artworkUrl, hist.durationMs, hist.source, hist.sourceId, hist.localUri))
                                }
                            }) {
                                Text("Play All")
                            }
                            TextButton(onClick = { viewModel.clearHistory() }) {
                                Text("Clear")
                            }
                        }
                    }

                    LazyColumn(modifier = Modifier.fillMaxSize().padding(start = horizontalPad, end = horizontalPad, bottom = 8.dp)) {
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
                    modifier = modifier.fillMaxSize()
                )
            }
        }
        6 -> {
            // Downloads
            if (downloadedSongs.isNotEmpty()) {
                Column(modifier = modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPad),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = {
                            viewModel.clearQueue()
                            viewModel.playSong(downloadedSongs.first())
                            downloadedSongs.drop(1).forEach { viewModel.enqueue(it) }
                        }) {
                            Text("Play All")
                        }
                    }

                    LazyColumn(modifier = Modifier.fillMaxSize().padding(start = horizontalPad, end = horizontalPad, bottom = 8.dp)) {
                        items(downloadedSongs) { song ->
                            SongRowWithMenu(song)
                        }
                    }
                }
            } else {
                AuralisEmptyState(
                    message = "Downloaded songs will appear here.",
                    modifier = modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun LibraryGridCard(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    fallbackIcon: ImageVector,
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (artworkUrl != null) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
