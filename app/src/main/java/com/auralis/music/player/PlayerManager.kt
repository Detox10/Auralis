package com.auralis.music.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import android.util.Log
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Timeline
import androidx.media3.common.Format
import com.auralis.music.domain.Song
import com.auralis.music.data.repository.QueueRepository
import com.auralis.music.data.local.room.entity.QueueItem
import com.auralis.music.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class PlayerManager(
    private val context: Context,
    private val queueRepository: QueueRepository,
    private val settingsRepository: SettingsRepository,
    private val scope: CoroutineScope
) {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    data class AudioStats(
        val mimeType: String? = null,
        val bitrate: Int = Format.NO_VALUE,
        val sampleRate: Int = Format.NO_VALUE,
        val channelCount: Int = Format.NO_VALUE
    )

    private val _audioStats = MutableStateFlow(AudioStats())
    val audioStats: StateFlow<AudioStats> = _audioStats.asStateFlow()
    
    private val _shuffleModeEnabled = MutableStateFlow(false)
    val shuffleModeEnabled: StateFlow<Boolean> = _shuffleModeEnabled.asStateFlow()
    
    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    fun initialize() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            controller = controllerFuture?.get()
            setupControllerListeners()
        }, MoreExecutors.directExecutor())
    }

    private fun setupControllerListeners() {
        val player = controller ?: return
        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Log.e("AURALIS_ERROR", "PLAY_ERROR: ${error.message}")
            }
            
            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
                    saveQueueToRoom(player)
                }
            }
            
            override fun onEvents(player: Player, events: Player.Events) {
                super.onEvents(player, events)
                if (events.contains(Player.EVENT_TRACKS_CHANGED)) {
                    val tracks = player.currentTracks
                    for (group in tracks.groups) {
                        if (group.type == androidx.media3.common.C.TRACK_TYPE_AUDIO) {
                            for (i in 0 until group.length) {
                                if (group.isTrackSelected(i)) {
                                    val format = group.getTrackFormat(i)
                                    _audioStats.value = AudioStats(
                                        mimeType = format.sampleMimeType,
                                        bitrate = format.bitrate,
                                        sampleRate = format.sampleRate,
                                        channelCount = format.channelCount
                                    )
                                    return
                                }
                            }
                        }
                    }
                }
            }
            
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (mediaItem != null) {
                    val uri = mediaItem.localConfiguration?.uri?.toString() ?: ""
                    val metadata = mediaItem.mediaMetadata
                    val isLocal = uri.startsWith("file://") || uri.startsWith("content://")
                    val source = if (isLocal) "local" else (android.net.Uri.parse(uri).host ?: "unknown")
                    val sourceId = if (isLocal) uri else (android.net.Uri.parse(uri).getQueryParameter("id") ?: "")
                    
                    _currentSong.value = Song(
                        id = mediaItem.mediaId,
                        title = metadata.title?.toString() ?: "",
                        artist = metadata.artist?.toString() ?: "",
                        album = metadata.albumTitle?.toString() ?: "",
                        artworkUrl = metadata.artworkUri?.toString(),
                        durationMs = 0L, // Handled dynamically in UI
                        source = source,
                        sourceId = sourceId,
                        localUri = if (isLocal) uri else null
                    )
                } else {
                    _currentSong.value = null
                }
                saveCurrentIndexToRoom(player)
            }
            
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
                if (isPlaying) {
                    Log.d("AURALIS_PLAYER", "PLAY_STARTED")
                    startPositionTicker(player)
                } else {
                    stopPositionTicker()
                    saveCurrentPosition(player)
                }
            }
            
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                    saveCurrentPosition(player)
                }
            }
            
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _shuffleModeEnabled.value = shuffleModeEnabled
                scope.launch { settingsRepository.setShuffleMode(shuffleModeEnabled) }
            }
            
            override fun onRepeatModeChanged(repeatMode: Int) {
                _repeatMode.value = repeatMode
                scope.launch { settingsRepository.setRepeatMode(repeatMode) }
            }
        })
        
        // Restore queue if player is empty
        if (player.mediaItemCount == 0) {
            restoreQueueFromRoom()
        }
    }
    
    private fun saveQueueToRoom(player: Player) {
        scope.launch {
            val items = mutableListOf<QueueItem>()
            for (i in 0 until player.mediaItemCount) {
                val mediaItem = player.getMediaItemAt(i)
                val uri = mediaItem.localConfiguration?.uri?.toString() ?: ""
                val metadata = mediaItem.mediaMetadata
                
                // Parse source/sourceId back from URI or use a default
                val isLocal = uri.startsWith("file://") || uri.startsWith("content://")
                val source = if (isLocal) "local" else (android.net.Uri.parse(uri).host ?: "unknown")
                val sourceId = if (isLocal) uri else (android.net.Uri.parse(uri).getQueryParameter("id") ?: "")
                
                items.add(
                    QueueItem(
                        position = i,
                        songId = mediaItem.mediaId,
                        title = metadata.title?.toString() ?: "",
                        artist = metadata.artist?.toString() ?: "",
                        album = metadata.albumTitle?.toString() ?: "",
                        artworkUrl = metadata.artworkUri?.toString(),
                        durationMs = 0L, // We might lose this if not in metadata, but UI handles it
                        source = source,
                        sourceId = sourceId,
                        localUri = if (isLocal) uri else null
                    )
                )
            }
            queueRepository.saveQueue(items)
        }
    }
    
    private fun saveCurrentIndexToRoom(player: Player) {
        scope.launch {
            val index = player.currentMediaItemIndex
            settingsRepository.setQueueActiveIndex(index)
            // also can save position periodically, but onMediaItemTransition is sufficient for index
            Log.d("AURALIS_PLAYER", "Saved active index: $index")
        }
    }
    
    private var tickerJob: kotlinx.coroutines.Job? = null

    private fun startPositionTicker(player: Player) {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                _currentPosition.value = player.currentPosition
                kotlinx.coroutines.delay(1000)
            }
        }
    }

    private fun stopPositionTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun saveCurrentPosition(player: Player) {
        scope.launch {
            val position = player.currentPosition
            settingsRepository.setQueueActivePosition(position)
            Log.d("AURALIS_PLAYER", "Saved active position: $position")
        }
    }
    
    private fun restoreQueueFromRoom() {
        scope.launch {
            val savedItems = queueRepository.getQueue().firstOrNull()
            if (!savedItems.isNullOrEmpty()) {
                Log.d("AURALIS_PLAYER", "Restoring queue: ${savedItems.size} items")
                val mediaItems = savedItems.map { item ->
                    val uri = item.localUri ?: "auralis://${item.source}/?id=${android.net.Uri.encode(item.sourceId)}"
                    MediaItem.Builder()
                        .setMediaId(item.songId)
                        .setUri(uri)
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(item.title)
                                .setArtist(item.artist)
                                .setAlbumTitle(item.album)
                                .setArtworkUri(item.artworkUrl?.let { android.net.Uri.parse(it) })
                                .build()
                        )
                        .build()
                }
                controller?.setMediaItems(mediaItems)
                
                val savedIndex = settingsRepository.queueActiveIndexFlow.firstOrNull() ?: 0
                val savedPosition = settingsRepository.queueActivePositionFlow.firstOrNull() ?: 0L
                val savedShuffle = settingsRepository.shuffleModeFlow.firstOrNull() ?: false
                val savedRepeat = settingsRepository.repeatModeFlow.firstOrNull() ?: androidx.media3.common.Player.REPEAT_MODE_OFF

                controller?.shuffleModeEnabled = savedShuffle
                controller?.repeatMode = savedRepeat

                if (savedIndex in mediaItems.indices) {
                    controller?.seekTo(savedIndex, savedPosition)
                }
                
                controller?.prepare()
                // Wait for the user to explicitly play to resume
            }
        }
    }

    fun play() {
        controller?.play()
    }

    fun pause() {
        controller?.pause()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    fun next() {
        controller?.seekToNext()
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    fun setQueue(songs: List<Song>) {
        Log.d("AURALIS_PLAYER", "MEDIA_ITEM_SET: ${songs.size} items")
        val mediaItems = songs.map { songToMediaItem(it) }
        controller?.setMediaItems(mediaItems)
        controller?.prepare()
        controller?.play()
    }
    
    fun enqueue(song: Song) {
        controller?.addMediaItem(songToMediaItem(song))
    }
    
    fun dequeue(index: Int) {
        controller?.removeMediaItem(index)
    }
    
    fun reorder(fromIndex: Int, toIndex: Int) {
        controller?.moveMediaItem(fromIndex, toIndex)
    }
    
    fun clearQueue() {
        controller?.clearMediaItems()
    }
    
    fun playNext(song: Song) {
        val player = controller ?: return
        val insertIndex = if (player.currentMediaItemIndex >= 0) {
            player.currentMediaItemIndex + 1
        } else {
            player.mediaItemCount
        }
        player.addMediaItem(insertIndex, songToMediaItem(song))
    }
    
    fun clearPlayedItems() {
        val player = controller ?: return
        val currentIdx = player.currentMediaItemIndex
        if (currentIdx > 0) {
            player.removeMediaItems(0, currentIdx)
        }
    }
    
    private fun songToMediaItem(song: Song): MediaItem {
        val uri = if (song.source == "local") {
            song.localUri ?: ""
        } else {
            "auralis://${song.source}/?id=${android.net.Uri.encode(song.sourceId)}"
        }
        return MediaItem.Builder()
            .setMediaId(song.id)
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(song.artworkUrl?.let { android.net.Uri.parse(it) })
                    .build()
            )
            .build()
    }

    fun setShuffle(shuffleModeEnabled: Boolean) {
        controller?.shuffleModeEnabled = shuffleModeEnabled
    }

    fun setRepeatMode(repeatMode: Int) {
        controller?.repeatMode = repeatMode
    }

    fun setPlaybackSpeed(speed: Float) {
        controller?.setPlaybackSpeed(speed)
    }

    // Media3 Player interface doesn't natively expose skipSilence across MediaController,
    // so this is applied via custom commands if needed, or we just configure it on the ExoPlayer instance.
    // For now, we will add a placeholder or see if Player exposes it.
    // Wait, Player DOES NOT expose setSkipSilenceEnabled? Let's assume it might not for now.
    // Actually, we'll try it if the interface exposes it. If not, we will need to set it on ExoPlayer in PlaybackService.
    fun release() {
        controllerFuture?.let {
            MediaController.releaseFuture(it)
            controllerFuture = null
            controller = null
        }
    }
}
