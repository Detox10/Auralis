package com.auralis.music

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.auralis.music.domain.Song
import com.auralis.music.player.PlayerManager
import com.auralis.music.source.LocalMusicSource
import com.auralis.music.source.YouTubeMusicSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import android.util.Log
import com.auralis.music.data.local.room.entity.Favorite
import com.auralis.music.data.local.room.entity.PlaybackHistory
import com.auralis.music.data.local.room.entity.Playlist
import com.auralis.music.data.local.room.entity.PlaylistSong
import com.auralis.music.data.local.room.entity.QueueItem

class MainViewModel(application: Application) : AndroidViewModel(application) {
    
    val app = application as AuralisApplication
    private val playerManager = PlayerManager(application, app.queueRepository, app.settingsRepository, viewModelScope)
    val scrobblerManager = com.auralis.music.data.remote.ScrobblerManager(application)
    private var lastScrobbledSongId: String? = null
    private val _searchResults = MutableStateFlow<List<Song>>(emptyList())
    val searchResults: StateFlow<List<Song>> = _searchResults.asStateFlow()

    val currentSong = playerManager.currentSong

    private val _localMusic = MutableStateFlow<List<Song>>(emptyList())
    val localMusic: StateFlow<List<Song>> = _localMusic.asStateFlow()

    private val _discoveryMusic = MutableStateFlow<List<Song>>(emptyList())
    val discoveryMusic: StateFlow<List<Song>> = _discoveryMusic.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    private val _discoveryError = MutableStateFlow<String?>(null)
    val discoveryError: StateFlow<String?> = _discoveryError.asStateFlow()

    private val _lyrics = MutableStateFlow<com.auralis.music.data.model.Lyrics?>(null)
    val lyrics: StateFlow<com.auralis.music.data.model.Lyrics?> = _lyrics.asStateFlow()

    private val _lyricsLoading = MutableStateFlow(false)
    val lyricsLoading: StateFlow<Boolean> = _lyricsLoading.asStateFlow()

    val isPlaying = playerManager.isPlaying
    val currentPosition = playerManager.currentPosition
    val audioStats = playerManager.audioStats
    val shuffleModeEnabled = playerManager.shuffleModeEnabled
    val repeatMode = playerManager.repeatMode

    private val _googleAccountStatus = MutableStateFlow(app.googleAuthManager.getAccountStatus())
    val googleAccountStatus: StateFlow<com.auralis.music.data.remote.GoogleAccountStatus> = _googleAccountStatus.asStateFlow()

    private val _isSyncingYouTube = MutableStateFlow(false)
    val isSyncingYouTube: StateFlow<Boolean> = _isSyncingYouTube.asStateFlow()

    private val _youTubeSyncMessage = MutableStateFlow<String?>(null)
    val youTubeSyncMessage: StateFlow<String?> = _youTubeSyncMessage.asStateFlow()

    val syncedYouTubePlaylists = app.syncedYouTubeRepository.getSyncedPlaylists()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val searchHistory = app.database.searchHistoryDao().getRecentSearches(30)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val smartPlaylistsEnabled = app.settingsRepository.smartPlaylistsEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    val lyricsTranslationEnabled = app.settingsRepository.lyricsTranslationEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)
    val lyricsTargetLang = app.settingsRepository.lyricsTargetLangFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, "en")
    val lyricsTranslateEndpoint = app.settingsRepository.lyricsTranslateEndpointFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    private val translationClient = com.auralis.music.data.remote.LyricsTranslationClient()
    private val _translatedLyrics = MutableStateFlow<List<com.auralis.music.data.model.LyricLine>?>(null)
    val translatedLyrics: StateFlow<List<com.auralis.music.data.model.LyricLine>?> = _translatedLyrics.asStateFlow()
    private val _lyricsTranslating = MutableStateFlow(false)
    val lyricsTranslating: StateFlow<Boolean> = _lyricsTranslating.asStateFlow()
    private val _lyricsTranslationError = MutableStateFlow<String?>(null)
    val lyricsTranslationError: StateFlow<String?> = _lyricsTranslationError.asStateFlow()

    val githubUpdateRepo = app.settingsRepository.githubUpdateRepoFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    val smbEnabled = app.settingsRepository.smbEnabledFlow.stateIn(viewModelScope, SharingStarted.Lazily, false)
    val smbHost = app.settingsRepository.smbHostFlow.stateIn(viewModelScope, SharingStarted.Lazily, "")
    val smbShare = app.settingsRepository.smbShareFlow.stateIn(viewModelScope, SharingStarted.Lazily, "")
    val smbBasePath = app.settingsRepository.smbBasePathFlow.stateIn(viewModelScope, SharingStarted.Lazily, "")
    val smbUsername = app.settingsRepository.smbUsernameFlow.stateIn(viewModelScope, SharingStarted.Lazily, "")
    val smbGuestMode = app.settingsRepository.smbGuestModeFlow.stateIn(viewModelScope, SharingStarted.Lazily, true)

    private val updateChecker = com.auralis.music.data.remote.UpdateChecker()

    fun getSyncedYouTubeTracks(playlistId: String) =
        app.syncedYouTubeRepository.getTracksForPlaylist(playlistId)
    
    val queue = app.queueRepository.getQueue().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val favorites = app.favoriteRepository.getFavorites().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val history = app.historyRepository.getHistory().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val mostPlayedHistory = app.historyRepository.getMostPlayed().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val playlists = app.playlistRepository.getPlaylists().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val theme = app.settingsRepository.themeFlow.stateIn(viewModelScope, SharingStarted.Lazily, "system")
    val dynamicArtwork = app.settingsRepository.dynamicArtworkFlow.stateIn(viewModelScope, SharingStarted.Lazily, true)
    val playbackSpeed = app.settingsRepository.playbackSpeedFlow.stateIn(viewModelScope, SharingStarted.Lazily, 1f)
    val skipSilence = app.settingsRepository.skipSilenceFlow.stateIn(viewModelScope, SharingStarted.Lazily, false)
    val crossfadeSeconds = app.settingsRepository.crossfadeSecondsFlow.stateIn(viewModelScope, SharingStarted.Lazily, 0)
    val automixEnabled = app.settingsRepository.automixEnabledFlow.stateIn(viewModelScope, SharingStarted.Lazily, false)
    val youtubeEnabled = app.settingsRepository.youtubeEnabledFlow.stateIn(viewModelScope, SharingStarted.Lazily, true)
    val localEnabled = app.settingsRepository.localEnabledFlow.stateIn(viewModelScope, SharingStarted.Lazily, true)
    val wifiCeiling = app.settingsRepository.wifiCeilingFlow.stateIn(viewModelScope, SharingStarted.Lazily, "Highest")
    val mobileCeiling = app.settingsRepository.mobileCeilingFlow.stateIn(viewModelScope, SharingStarted.Lazily, "High")
    val equalizerEnabled = app.settingsRepository.equalizerEnabledFlow.stateIn(viewModelScope, SharingStarted.Lazily, false)
    val equalizerBands = app.settingsRepository.equalizerBandsFlow.stateIn(viewModelScope, SharingStarted.Lazily, "")
    val sleepTimerEndEpochMs = app.settingsRepository.sleepTimerEndEpochMsFlow.stateIn(viewModelScope, SharingStarted.Lazily, 0L)
    val isOfflineMode = app.settingsRepository.offlineModeFlow.stateIn(viewModelScope, SharingStarted.Lazily, false)
    val isNetworkAvailable = com.auralis.music.util.NetworkMonitor(app).isOnline.stateIn(viewModelScope, SharingStarted.Lazily, true)
    
    val isEffectivelyOffline = kotlinx.coroutines.flow.combine(isOfflineMode, isNetworkAvailable) { forced, hasNetwork ->
        forced || !hasNetwork
    }.stateIn(viewModelScope, SharingStarted.Lazily, false)
    
    val downloadedSongs = app.downloadRepository.downloadedSongs.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    
    fun canDownload(song: Song): Boolean {
        return app.downloadRepository.canDownload(song)
    }

    fun downloadSong(song: Song) {
        val result = app.downloadRepository.startDownload(song)
        if (result.isFailure) {
            _error.value = result.exceptionOrNull()?.message ?: "Download not supported for this source"
        }
    }

    fun isSongCached(song: Song): Boolean {
        return com.auralis.music.data.local.DownloadCacheManager.isCached(app, song)
    }

    fun getStreamCacheSizeMB(): Long {
        return com.auralis.music.data.local.DownloadCacheManager.getCacheSize(app) / (1024 * 1024)
    }

    fun clearStreamCache() {
        com.auralis.music.data.local.DownloadCacheManager.clearCache(app)
    }
    
    fun removeDownload(songId: String) {
        app.downloadRepository.removeDownload(songId)
    }

    private var lastHistorySongId: String? = null

    init {
        playerManager.initialize()
        loadLocalMusic()
        loadDiscoveryMusic()
        
        viewModelScope.launch {
            playerManager.isPlaying.collectLatest { playing ->
                if (playing) {
                    val current = currentSong.value
                    if (current != null && current.id != lastHistorySongId) {
                        lastHistorySongId = current.id
                        app.historyRepository.addHistory(
                            PlaybackHistory(
                                songId = current.id,
                                title = current.title,
                                artist = current.artist,
                                album = current.album,
                                artworkUrl = current.artworkUrl,
                                durationMs = current.durationMs,
                                source = current.source,
                                sourceId = current.sourceId,
                                localUri = current.localUri,
                                playedAt = System.currentTimeMillis()
                            )
                        )
                    }
                }
            }
        }

        // Scrobble dispatch at 50% duration or 4 minutes playback (isolated background failure)
        viewModelScope.launch {
            playerManager.currentPosition.collectLatest { positionMs ->
                val song = currentSong.value
                if (!isEffectivelyOffline.value &&
                    com.auralis.music.data.remote.ScrobblePolicy.shouldScrobble(song, positionMs, lastScrobbledSongId)
                ) {
                    lastScrobbledSongId = song!!.id
                    scrobblerManager.scrobble(song)
                }
            }
        }
        
        viewModelScope.launch {
            currentSong.collectLatest { song ->
                // If song changes and is playing, the isPlaying collector will catch it.
                // If song changes but is NOT playing, we don't record history until it plays.
                // However, we still want to ensure lastHistorySongId is updated if they skip around quickly,
                // but the isPlaying collectLatest handles it when playback actually begins.
                if (song != null) {
                    fetchLyrics(song)
                } else {
                    _lyrics.value = null
                }
            }
        }
    }

    private fun fetchLyrics(song: Song) {
        viewModelScope.launch {
            _lyricsLoading.value = true
            try {
                _lyrics.value = app.lyricsRepository.getLyrics(song.id, song.title, song.artist)
            } finally {
                _lyricsLoading.value = false
            }
        }
    }

    private fun loadLocalMusic() {
        viewModelScope.launch {
            try {
                val songs = app.sourceRegistry.searchSource("local", "").getOrNull() ?: emptyList()
                _localMusic.value = songs
            } catch (e: Exception) {
                Log.e("AURALIS_ERROR", "Failed to load local music: ${e.message}")
            }
        }
    }

    fun loadDiscoveryMusic() {
        viewModelScope.launch {
            _discoveryError.value = null
            _isLoading.value = true
            try {
                Log.d("AURALIS_YOUTUBE", "DISCOVERY_STARTED")
                val songs = withTimeout(15000) {
                    app.sourceRegistry.searchSource("youtube", "popular new music").getOrNull() ?: emptyList()
                }
                _discoveryMusic.value = songs
                if (songs.isEmpty()) {
                    Log.d("AURALIS_YOUTUBE", "DISCOVERY_EMPTY")
                } else {
                    Log.d("AURALIS_YOUTUBE", "DISCOVERY_SUCCESS count=${songs.size}")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("AURALIS_ERROR", "DISCOVERY_FAILED error=TimeoutCancellationException")
                _discoveryError.value = "Unable to load YouTube content. Check your connection and try again."
            } catch (e: Exception) {
                Log.e("AURALIS_ERROR", "DISCOVERY_FAILED error=${e.javaClass.simpleName}/${e.message}")
                _discoveryError.value = "Unable to load YouTube content. Check your connection and try again."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun search(query: String, useLocal: Boolean = false) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            Log.d("AURALIS_PLAYER", "SEARCH_STARTED: query='$query', useLocal=$useLocal")
            try {
                val results = withTimeout(15000) {
                    if (useLocal) {
                        app.sourceRegistry.searchSource("local", query).getOrNull() ?: emptyList()
                    } else {
                        if (isEffectivelyOffline.value) {
                            throw Exception("Device is currently offline")
                        }
                        app.sourceRegistry.searchSource("youtube", query).getOrNull() ?: emptyList()
                    }
                }
                _searchResults.value = results
                Log.d("AURALIS_PLAYER", "SEARCH_RESULTS_COUNT: ${results.size}")
            } catch (e: TimeoutCancellationException) {
                Log.e("AURALIS_ERROR", "SEARCH_FAILED error=TimeoutCancellationException")
                _error.value = "Unable to load content. Check your connection and try again."
            } catch (e: Exception) {
                Log.e("AURALIS_ERROR", "SEARCH_FAILED error=${e.javaClass.simpleName}/${e.message}")
                _error.value = "Unable to load content. Check your connection and try again."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun playSong(song: Song) {
        viewModelScope.launch {
            Log.d("AURALIS_PLAYER", "ITEM_SELECTED: ${song.title} (${song.id})")
            lastHistorySongId = null // Allow intentional replay to record history
            playerManager.setQueue(listOf(song))
        }
    }

    fun toggleFavorite(song: Song) {
        viewModelScope.launch {
            val favs = favorites.value
            val isFav = favs.any { it.songId == song.id }
            if (isFav) {
                app.favoriteRepository.removeFavorite(song.id)
            } else {
                app.favoriteRepository.addFavorite(
                    Favorite(
                        songId = song.id,
                        title = song.title,
                        artist = song.artist,
                        album = song.album,
                        artworkUrl = song.artworkUrl,
                        durationMs = song.durationMs,
                        source = song.source,
                        sourceId = song.sourceId,
                        localUri = song.localUri,
                        addedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            app.playlistRepository.createPlaylist(
                Playlist(name = name, createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
            )
        }
    }

    fun saveQueueAsPlaylist(name: String) {
        viewModelScope.launch {
            val playlistId = app.playlistRepository.createPlaylist(
                Playlist(name = name, createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
            )
            val q = queue.value
            val time = System.currentTimeMillis()
            q.forEachIndexed { index, song ->
                app.playlistRepository.addSongToPlaylist(
                    PlaylistSong(
                        playlistId = playlistId,
                        songId = song.songId,
                        title = song.title,
                        artist = song.artist,
                        album = song.album,
                        artworkUrl = song.artworkUrl,
                        durationMs = song.durationMs,
                        source = song.source,
                        sourceId = song.sourceId,
                        localUri = song.localUri,
                        position = index,
                        addedAt = time
                    )
                )
            }
        }
    }

    fun addSongToPlaylist(playlistId: Long, song: Song) {
        viewModelScope.launch {
            app.playlistRepository.addSongToPlaylist(
                PlaylistSong(
                    playlistId = playlistId,
                    songId = song.id,
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    artworkUrl = song.artworkUrl,
                    durationMs = song.durationMs,
                    source = song.source,
                    sourceId = song.sourceId,
                    localUri = song.localUri,
                    position = 0,
                    addedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun removeSongFromPlaylist(playlistSongId: Long) {
        viewModelScope.launch {
            app.playlistRepository.removeSongFromPlaylist(playlistSongId)
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            app.playlistRepository.deletePlaylist(playlist)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            app.historyRepository.clearHistory()
        }
    }

    fun removeHistory(songId: String) {
        viewModelScope.launch {
            app.historyRepository.removeHistory(songId)
        }
    }

    fun getPlaylistSongs(playlistId: Long) = app.playlistRepository.getPlaylistSongs(playlistId)

    fun togglePlayPause() {
        if (isPlaying.value) {
            playerManager.pause()
        } else {
            playerManager.play()
        }
    }

    fun next() {
        playerManager.next()
    }

    fun previous() {
        playerManager.previous()
    }

    fun setShuffle(enabled: Boolean) {
        playerManager.setShuffle(enabled)
    }

    fun setRepeatMode(mode: Int) {
        playerManager.setRepeatMode(mode)
    }

    fun seekTo(positionMs: Long) {
        playerManager.seekTo(positionMs)
    }

    fun setPlaybackSpeed(speed: Float) {
        playerManager.setPlaybackSpeed(speed)
    }

    fun enqueue(song: Song) {
        playerManager.enqueue(song)
    }

    fun dequeue(index: Int) {
        playerManager.dequeue(index)
    }

    fun reorderQueue(from: Int, to: Int) {
        playerManager.reorder(from, to)
    }

    fun clearQueue() {
        playerManager.clearQueue()
    }
    
    fun playNext(song: Song) {
        playerManager.playNext(song)
    }
    
    fun clearPlayedItems() {
        playerManager.clearPlayedItems()
    }

    fun setTheme(t: String) { viewModelScope.launch { app.settingsRepository.setTheme(t) } }
    fun setDynamicArtwork(e: Boolean) { viewModelScope.launch { app.settingsRepository.setDynamicArtwork(e) } }
    fun setSkipSilence(e: Boolean) { viewModelScope.launch { app.settingsRepository.setSkipSilence(e) } }
    fun setCrossfadeSeconds(seconds: Int) { viewModelScope.launch { app.settingsRepository.setCrossfadeSeconds(seconds) } }
    fun setAutomixEnabled(enabled: Boolean) { viewModelScope.launch { app.settingsRepository.setAutomixEnabled(enabled) } }

    suspend fun exportBackupJson(): String {
        return com.auralis.music.data.repository.BackupRestoreManager.exportToJson(app.database)
    }

    suspend fun importBackupJson(json: String): Result<com.auralis.music.data.repository.BackupSummary> {
        return com.auralis.music.data.repository.BackupRestoreManager.importFromJson(app.database, json)
    }

    fun clearListeningHistory() {
        viewModelScope.launch { app.historyRepository.clearHistory() }
    }

    fun clearAllUserData() {
        viewModelScope.launch {
            com.auralis.music.data.repository.BackupRestoreManager.clearAllUserData(app, app.database)
        }
    }

    fun recordSearchQuery(query: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            app.database.searchHistoryDao().recordQuery(query)
        }
    }

    fun deleteSearchHistory(normalizedQuery: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            app.database.searchHistoryDao().deleteByNormalizedQuery(normalizedQuery)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            app.database.searchHistoryDao().clearAll()
        }
    }

    fun setSmartPlaylistsEnabled(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setSmartPlaylistsEnabled(enabled) }
    }

    fun setLyricsTranslationEnabled(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setLyricsTranslationEnabled(enabled) }
    }

    fun setLyricsTargetLang(lang: String) {
        viewModelScope.launch {
            app.settingsRepository.setLyricsTargetLang(lang)
            _translatedLyrics.value = null
        }
    }

    fun setLyricsTranslateEndpoint(endpoint: String) {
        viewModelScope.launch {
            app.settingsRepository.setLyricsTranslateEndpoint(endpoint)
            _translatedLyrics.value = null
        }
    }

    fun getLyricsTranslateApiKey(): String =
        scrobblerManager.credentialStore.getSecret(com.auralis.music.data.local.SecureCredentialStore.KEY_TRANSLATE_API_KEY)

    fun saveLyricsTranslateApiKey(key: String) {
        scrobblerManager.credentialStore.putSecret(com.auralis.music.data.local.SecureCredentialStore.KEY_TRANSLATE_API_KEY, key.trim())
    }

    fun translateCurrentLyrics() {
        val current = lyrics.value ?: return
        val song = currentSong.value ?: return
        viewModelScope.launch {
            _lyricsTranslating.value = true
            _lyricsTranslationError.value = null
            val res = translationClient.translateLyrics(
                trackKey = song.id,
                lyrics = current,
                targetLang = lyricsTargetLang.value,
                libreTranslateEndpoint = lyricsTranslateEndpoint.value,
                apiKey = getLyricsTranslateApiKey()
            )
            res.fold(
                onSuccess = { _translatedLyrics.value = it },
                onFailure = { _lyricsTranslationError.value = it.message ?: "Translation failed." }
            )
            _lyricsTranslating.value = false
        }
    }

    fun clearTranslatedLyrics() {
        _translatedLyrics.value = null
        _lyricsTranslationError.value = null
    }

    fun setGithubUpdateRepo(repo: String) {
        viewModelScope.launch { app.settingsRepository.setGithubUpdateRepo(repo) }
    }

    suspend fun checkForUpdates(overrideRepo: String? = null): Result<com.auralis.music.data.remote.ReleaseUpdateInfo> {
        val slug = (overrideRepo ?: githubUpdateRepo.value).trim().ifBlank { BuildConfig.GITHUB_REPO.trim() }
        return updateChecker.checkLatestRelease(slug, BuildConfig.VERSION_NAME)
    }

    fun getSmbPassword(): String =
        scrobblerManager.credentialStore.getSecret(com.auralis.music.data.local.SecureCredentialStore.KEY_SMB_PASSWORD)

    fun saveSmbSettings(
        enabled: Boolean,
        host: String,
        share: String,
        basePath: String,
        username: String,
        password: String,
        guestMode: Boolean
    ) {
        viewModelScope.launch {
            app.settingsRepository.saveSmbConfig(enabled, host, share, basePath, username, guestMode)
            scrobblerManager.credentialStore.putSecret(com.auralis.music.data.local.SecureCredentialStore.KEY_SMB_PASSWORD, password)
        }
    }

    suspend fun testSmbConnection(
        host: String,
        share: String,
        basePath: String,
        username: String,
        password: String,
        guestMode: Boolean
    ): Result<Int> {
        return app.smbMusicSource.testConnection(
            com.auralis.music.source.SmbConnectionConfig(
                enabled = true,
                host = host.trim(),
                shareName = share.trim(),
                basePath = basePath.trim().trim('/'),
                username = username.trim(),
                guestMode = guestMode,
                password = password
            )
        )
    }

    fun searchSmb(query: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val res = app.sourceRegistry.searchSource("smb", query)
                _searchResults.value = res.getOrDefault(emptyList())
                if (res.isFailure) {
                    _error.value = res.exceptionOrNull()?.message ?: "SMB search failed."
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun saveGoogleClientId(clientId: String) {
        app.googleAuthManager.saveCustomClientId(clientId)
        _googleAccountStatus.value = app.googleAuthManager.getAccountStatus()
    }

    fun buildGoogleAuthIntent(): Result<android.content.Intent> =
        app.googleAuthManager.buildAuthIntent()

    fun handleGoogleAuthResult(data: android.content.Intent?) {
        viewModelScope.launch {
            _isSyncingYouTube.value = true
            _youTubeSyncMessage.value = null
            val authRes = app.googleAuthManager.handleAuthResponseIntent(data)
            _googleAccountStatus.value = app.googleAuthManager.getAccountStatus()
            if (authRes.isFailure) {
                _youTubeSyncMessage.value = authRes.exceptionOrNull()?.message ?: "Google sign-in failed."
                _isSyncingYouTube.value = false
                return@launch
            }
            val syncRes = app.syncedYouTubeRepository.syncFromAuthManager(app.googleAuthManager)
            _googleAccountStatus.value = app.googleAuthManager.getAccountStatus()
            _youTubeSyncMessage.value = syncRes.fold(
                onSuccess = { s -> "Synced ${s.likedCount} liked videos and ${s.playlistsCount} playlists." },
                onFailure = { e -> e.message ?: "YouTube sync failed." }
            )
            _isSyncingYouTube.value = false
        }
    }

    fun syncYouTubeAccount() {
        viewModelScope.launch {
            if (_isSyncingYouTube.value) return@launch
            _isSyncingYouTube.value = true
            _youTubeSyncMessage.value = null
            val syncRes = app.syncedYouTubeRepository.syncFromAuthManager(app.googleAuthManager)
            _googleAccountStatus.value = app.googleAuthManager.getAccountStatus()
            _youTubeSyncMessage.value = syncRes.fold(
                onSuccess = { s -> "Synced ${s.likedCount} liked videos and ${s.playlistsCount} playlists." },
                onFailure = { e -> e.message ?: "YouTube sync failed." }
            )
            _isSyncingYouTube.value = false
        }
    }

    fun disconnectGoogleAccount(clearSyncedCache: Boolean = true) {
        viewModelScope.launch {
            app.googleAuthManager.signOutAndRevoke()
            if (clearSyncedCache) {
                app.syncedYouTubeRepository.clearSyncedData()
            }
            _googleAccountStatus.value = app.googleAuthManager.getAccountStatus()
            _youTubeSyncMessage.value = "Google account disconnected."
        }
    }

    fun importYouTubePlaylistToLocal(remotePlaylistId: String, localName: String) {
        viewModelScope.launch {
            val res = app.syncedYouTubeRepository.importToLocalPlaylist(remotePlaylistId, localName)
            _youTubeSyncMessage.value = res.fold(
                onSuccess = { count -> "Imported $count tracks into \"$localName\"." },
                onFailure = { e -> e.message ?: "Import failed." }
            )
        }
    }
    fun setYoutubeEnabled(e: Boolean) { viewModelScope.launch { app.settingsRepository.setYoutubeEnabled(e) } }
    fun setLocalEnabled(e: Boolean) { viewModelScope.launch { app.settingsRepository.setLocalEnabled(e) } }
    fun setOfflineMode(e: Boolean) { viewModelScope.launch { app.settingsRepository.setOfflineMode(e) } }
    fun setWifiCeiling(ceiling: String) { viewModelScope.launch { app.settingsRepository.setWifiCeiling(ceiling) } }
    fun setMobileCeiling(ceiling: String) { viewModelScope.launch { app.settingsRepository.setMobileCeiling(ceiling) } }
    fun setEqualizerEnabled(e: Boolean) { viewModelScope.launch { app.settingsRepository.setEqualizerEnabled(e) } }
    fun setEqualizerBands(b: String) { viewModelScope.launch { app.settingsRepository.setEqualizerBands(b) } }
    fun setSleepTimerEndEpochMs(epochMs: Long) { viewModelScope.launch { app.settingsRepository.setSleepTimerEndEpochMs(epochMs) } }

    override fun onCleared() {
        super.onCleared()
        playerManager.release()
    }
}
