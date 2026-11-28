package com.auralis.music.player

import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.auralis.music.domain.Song
import com.auralis.music.source.YouTubeMusicSource
import kotlinx.coroutines.runBlocking
import android.media.audiofx.Equalizer
import android.util.Log
import com.auralis.music.AuralisApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var sleepTimerJob: Job? = null
    private var equalizer: Equalizer? = null
    private val softwareEqProcessor = SoftwareEqualizerAudioProcessor()
    private var useSoftwareEq: Boolean = false
    private var currentEqBands: String = ""
    private var eqEnabled: Boolean = false

    override fun onCreate() {
        super.onCreate()
        
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()
            
        val databaseProvider = com.auralis.music.data.local.DownloadCacheManager.getDatabaseProvider(this)
        val downloadCache = com.auralis.music.data.local.DownloadCacheManager.getCache(this)
        
        val cacheDataSourceFactory = androidx.media3.datasource.cache.CacheDataSource.Factory()
            .setCache(downloadCache)
            .setUpstreamDataSourceFactory(DefaultDataSource.Factory(this))
            .setFlags(androidx.media3.datasource.cache.CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
            
        val resolvingDataSourceFactory = ResolvingDataSource.Factory(
            cacheDataSourceFactory
        ) { dataSpec ->
            val uri = dataSpec.uri
            if (uri.scheme == "auralis") {
                val sourceId = uri.host ?: "unknown"
                val trackId = uri.getQueryParameter("id") ?: ""
                val customCacheKey = com.auralis.music.data.local.DownloadCacheManager.buildCacheKey(sourceId, trackId)
                
                Log.d("AURALIS_PLAYER", "Resolving URI just-in-time: $uri (cacheKey: $customCacheKey)")
                
                val song = Song(
                    id = trackId,
                    title = "",
                    artist = "",
                    source = sourceId,
                    sourceId = trackId,
                    durationMs = 0L
                )
                
                val streamResult = runBlocking {
                    val app = application as AuralisApplication
                    app.sourceRegistry.getStream(song).getOrNull()
                }
                
                if (streamResult != null) {
                    Log.d("AURALIS_PLAYER", "Resolved to remote: ${streamResult.mediaUri}")
                    return@Factory dataSpec.buildUpon()
                        .setUri(streamResult.mediaUri)
                        .setKey(customCacheKey)
                        .build()
                } else {
                    // Check if stream exists in offline cache
                    if (downloadCache.keys.contains(customCacheKey)) {
                        Log.d("AURALIS_PLAYER", "Resolved to offline stream cache: $customCacheKey")
                        return@Factory dataSpec.buildUpon()
                            .setUri("cache://$customCacheKey")
                            .setKey(customCacheKey)
                            .build()
                    }
                }
            }
            dataSpec
        }

        val mediaSourceFactory = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(resolvingDataSourceFactory)

        val renderersFactory = @OptIn(UnstableApi::class) object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(softwareEqProcessor))
                    .build()
            }
        }

        player = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            
        mediaSession = MediaSession.Builder(this, player).build()
        
        observeSettings()
    }
    
    private fun observeSettings() {
        val app = application as AuralisApplication
        val settings = app.settingsRepository
        
        serviceScope.launch {
            settings.skipSilenceFlow.collect { skip ->
                player.skipSilenceEnabled = skip
            }
        }
        
        serviceScope.launch {
            settings.playbackSpeedFlow.collect { speed ->
                player.setPlaybackSpeed(speed)
            }
        }
        
        serviceScope.launch {
            settings.sleepTimerEndEpochMsFlow.collect { endEpochMs ->
                sleepTimerJob?.cancel()
                if (endEpochMs > 0) {
                    val remainingMs = endEpochMs - System.currentTimeMillis()
                    if (remainingMs > 0) {
                        sleepTimerJob = launch {
                            delay(remainingMs)
                            if (player.isPlaying) {
                                player.pause()
                            }
                            settings.setSleepTimerEndEpochMs(0L)
                        }
                    } else {
                        if (player.isPlaying) {
                            player.pause()
                        }
                        settings.setSleepTimerEndEpochMs(0L)
                    }
                }
            }
        }
        
        serviceScope.launch {
            settings.crossfadeSecondsFlow.collect { seconds ->
                if (seconds > 0) {
                    Log.d("AURALIS_PLAYER", "Crossfade requested: $seconds seconds. Requires custom AudioProcessor or double-player setup.")
                    // Placeholder for future AudioProcessor implementation
                }
            }
        }
        serviceScope.launch {
            settings.equalizerEnabledFlow.collect { enabled ->
                eqEnabled = enabled
                if (useSoftwareEq) {
                    softwareEqProcessor.setEnabled(enabled)
                } else {
                    try { equalizer?.enabled = enabled } catch (e: Exception) { }
                }
            }
        }

        serviceScope.launch {
            settings.equalizerBandsFlow.collect { bands ->
                currentEqBands = bands
                applyEqualizerBands()
            }
        }
        
        player.addListener(object : androidx.media3.common.Player.Listener {
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                super.onMediaItemTransition(mediaItem, reason)
                Log.d("AURALIS_PLAYER", "MEDIA_ITEM_SET: ${mediaItem?.mediaId}")
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                super.onPlayWhenReadyChanged(playWhenReady, reason)
                if (playWhenReady) {
                    Log.d("AURALIS_PLAYER", "PLAY_REQUESTED")
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                super.onPlaybackStateChanged(playbackState)
                when (playbackState) {
                    androidx.media3.common.Player.STATE_BUFFERING -> Log.d("AURALIS_PLAYER", "BUFFERING")
                    androidx.media3.common.Player.STATE_READY -> Log.d("AURALIS_PLAYER", "READY")
                    androidx.media3.common.Player.STATE_ENDED -> Log.d("AURALIS_PLAYER", "ENDED")
                    androidx.media3.common.Player.STATE_IDLE -> Log.d("AURALIS_PLAYER", "IDLE")
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                super.onIsPlayingChanged(isPlaying)
                if (isPlaying) {
                    Log.d("AURALIS_PLAYER", "PLAY_STARTED")
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                super.onPlayerError(error)
                Log.e("AURALIS_ERROR", "PLAY_ERROR: ${error.message}")
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                    try {
                        equalizer?.release()
                        equalizer = Equalizer(0, audioSessionId)
                        useSoftwareEq = false
                        softwareEqProcessor.setEnabled(false)
                        equalizer?.enabled = eqEnabled
                        applyEqualizerBands()
                        Log.d("AURALIS_PLAYER", "Equalizer bound to audio session: $audioSessionId")
                    } catch (e: Exception) {
                        equalizer = null
                        useSoftwareEq = true
                        softwareEqProcessor.setEnabled(eqEnabled)
                        applyEqualizerBands()
                        Log.w("AURALIS_PLAYER", "Hardware Equalizer failed (${e.message}); falling back to Software DSP EQ.")
                    }
                }
            }
        })
    }

    private fun applyEqualizerBands() {
        if (useSoftwareEq) {
            softwareEqProcessor.setBandLevelsFromString(currentEqBands)
            return
        }
        val eq = equalizer ?: return
        if (currentEqBands.isEmpty()) return
        try {
            val levels = currentEqBands.split(",").mapNotNull { it.trim().toShortOrNull() }
            val numBands = eq.numberOfBands.toInt()
            for (i in 0 until minOf(levels.size, numBands)) {
                eq.setBandLevel(i.toShort(), levels[i])
            }
        } catch (e: Exception) {
            Log.e("AURALIS_PLAYER", "Failed to apply EQ bands: ${e.message}")
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player != null && !player.playWhenReady || player?.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        equalizer?.release()
        equalizer = null
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
