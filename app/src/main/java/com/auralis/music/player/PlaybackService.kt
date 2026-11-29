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
    private lateinit var fadeOutPlayer: ExoPlayer
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var sleepTimerJob: Job? = null
    private var crossfadeMonitorJob: Job? = null
    private var crossfadeTransitionJob: Job? = null
    private var crossfadeSeconds: Int = 0
    private var automixEnabled: Boolean = false
    private var isCrossfading: Boolean = false
    private var ignoreNextTransitionCancel: Boolean = false
    private var equalizer: Equalizer? = null
    private val softwareEqProcessor = SoftwareEqualizerAudioProcessor()
    private val automixProcessor = AutomixAudioProcessor()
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

        val app = application as AuralisApplication
        val routingDataSourceFactory = androidx.media3.datasource.DataSource.Factory {
            SmbRoutingDataSource(
                smbDataSource = SmbDataSource(app.smbMusicSource),
                fallbackDataSource = resolvingDataSourceFactory.createDataSource()
            )
        }

        val mediaSourceFactory = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(routingDataSourceFactory)

        val primaryRenderersFactory = @OptIn(UnstableApi::class) object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(softwareEqProcessor, automixProcessor))
                    .build()
            }
        }

        val fadeOutRenderersFactory = @OptIn(UnstableApi::class) object : DefaultRenderersFactory(this) {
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

        player = ExoPlayer.Builder(this, primaryRenderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()

        // Secondary player for overlapping outgoing crossfade; must not request audio focus.
        fadeOutPlayer = ExoPlayer.Builder(this, fadeOutRenderersFactory)
            .setAudioAttributes(audioAttributes, false)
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
                crossfadeSeconds = CrossfadeCalculator.clampCrossfadeSeconds(seconds)
                syncEqualizerMode()
                if (crossfadeSeconds <= 0 && !automixEnabled) {
                    cancelCrossfade()
                    crossfadeMonitorJob?.cancel()
                    crossfadeMonitorJob = null
                } else {
                    Log.d("AURALIS_PLAYER", "Crossfade updated: ${crossfadeSeconds}s (automix=$automixEnabled)")
                    if (player.isPlaying) {
                        startCrossfadeMonitor()
                    }
                }
            }
        }

        serviceScope.launch {
            settings.automixEnabledFlow.collect { enabled ->
                automixEnabled = enabled
                syncEqualizerMode()
                if (!enabled && crossfadeSeconds <= 0) {
                    cancelCrossfade()
                    crossfadeMonitorJob?.cancel()
                    crossfadeMonitorJob = null
                } else if (enabled) {
                    Log.d("AURALIS_PLAYER", "Automix enabled")
                    if (player.isPlaying) {
                        startCrossfadeMonitor()
                    }
                }
            }
        }
        serviceScope.launch {
            settings.equalizerEnabledFlow.collect { enabled ->
                eqEnabled = enabled
                syncEqualizerMode()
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
                automixProcessor.resetAnalysis()
                if (ignoreNextTransitionCancel) {
                    ignoreNextTransitionCancel = false
                } else if (isCrossfading) {
                    cancelCrossfade()
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: androidx.media3.common.Player.PositionInfo,
                newPosition: androidx.media3.common.Player.PositionInfo,
                reason: Int
            ) {
                super.onPositionDiscontinuity(oldPosition, newPosition, reason)
                if (reason == androidx.media3.common.Player.DISCONTINUITY_REASON_SEEK && isCrossfading) {
                    cancelCrossfade()
                }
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
                    if (crossfadeSeconds > 0 || automixEnabled) {
                        startCrossfadeMonitor()
                    }
                } else {
                    crossfadeMonitorJob?.cancel()
                    crossfadeMonitorJob = null
                    if (isCrossfading) {
                        cancelCrossfade()
                    }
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
                        syncEqualizerMode()
                        Log.d("AURALIS_PLAYER", "Equalizer bound to audio session: $audioSessionId (software=$useSoftwareEq)")
                    } catch (e: Exception) {
                        equalizer = null
                        syncEqualizerMode()
                        Log.w("AURALIS_PLAYER", "Hardware Equalizer failed (${e.message}); falling back to Software DSP EQ.")
                    }
                }
            }
        })
    }

    private fun syncEqualizerMode() {
        val preferSoftware = CrossfadeCalculator.shouldUseSoftwareEq(
            hardwareEqAvailable = equalizer != null,
            eqEnabled = eqEnabled,
            crossfadeSeconds = crossfadeSeconds,
            automixEnabled = automixEnabled
        )
        useSoftwareEq = preferSoftware
        if (preferSoftware) {
            try { equalizer?.enabled = false } catch (_: Exception) { }
            softwareEqProcessor.setEnabled(eqEnabled)
        } else {
            softwareEqProcessor.setEnabled(false)
            try { equalizer?.enabled = eqEnabled } catch (_: Exception) { }
        }
        applyEqualizerBands()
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

    private fun startCrossfadeMonitor() {
        if (crossfadeMonitorJob?.isActive == true) return
        crossfadeMonitorJob = serviceScope.launch {
            while (true) {
                val duration = player.duration
                val position = player.currentPosition
                val hasNext = player.hasNextMediaItem()
                val repeatOne = player.repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE

                if (automixEnabled) {
                    val decision = AutomixEngine.evaluateTransition(
                        isPlaying = player.isPlaying,
                        automixEnabled = true,
                        configuredCrossfadeSeconds = crossfadeSeconds,
                        durationMs = duration,
                        positionMs = position,
                        hasNextItem = hasNext,
                        repeatModeOne = repeatOne,
                        isAlreadyCrossfading = isCrossfading,
                        recentRmsDb = automixProcessor.recentRmsDb,
                        consecutiveQuietWindows = automixProcessor.consecutiveQuietWindows,
                        estimatedBeatIntervalMs = automixProcessor.estimatedBeatIntervalMs
                    )
                    if (decision.shouldTrigger && decision.fadeDurationMs > 0L) {
                        Log.d("AURALIS_PLAYER", "AUTOMIX_TRIGGER reason=${decision.reason} fadeMs=${decision.fadeDurationMs}")
                        startCrossfadeTransition(decision.fadeDurationMs)
                    }
                } else if (crossfadeSeconds > 0) {
                    val shouldTrigger = CrossfadeCalculator.shouldTriggerCrossfade(
                        isPlaying = player.isPlaying,
                        crossfadeSeconds = crossfadeSeconds,
                        durationMs = duration,
                        positionMs = position,
                        hasNextItem = hasNext,
                        repeatModeOne = repeatOne,
                        isAlreadyCrossfading = isCrossfading
                    )
                    if (shouldTrigger) {
                        val fadeMs = CrossfadeCalculator.effectiveCrossfadeMs(crossfadeSeconds, duration)
                        if (fadeMs > 0L) {
                            startCrossfadeTransition(fadeMs)
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    private fun startCrossfadeTransition(fadeDurationMs: Long) {
        val outgoingItem = player.currentMediaItem ?: return
        val outgoingPos = player.currentPosition
        val speed = player.playbackParameters.speed

        isCrossfading = true
        ignoreNextTransitionCancel = true
        syncEqualizerMode()
        Log.d("AURALIS_PLAYER", "CROSSFADE_START durationMs=$fadeDurationMs outgoing=${outgoingItem.mediaId}")

        fadeOutPlayer.stop()
        fadeOutPlayer.setMediaItem(outgoingItem, outgoingPos)
        fadeOutPlayer.setPlaybackSpeed(speed)
        fadeOutPlayer.volume = 1f
        fadeOutPlayer.prepare()
        fadeOutPlayer.play()

        player.volume = 0f
        player.seekToNextMediaItem()
        player.play()

        crossfadeTransitionJob?.cancel()
        crossfadeTransitionJob = serviceScope.launch {
            val waitStart = System.currentTimeMillis()
            try {
                // Wait for incoming stream readiness while holding outgoing track at full volume
                while (true) {
                    val incomingReady = player.playbackState == androidx.media3.common.Player.STATE_READY
                    val waitedMs = System.currentTimeMillis() - waitStart
                    val outDuration = fadeOutPlayer.duration
                    val remainingOut = if (outDuration > 0L) (outDuration - fadeOutPlayer.currentPosition).coerceAtLeast(0L) else fadeDurationMs
                    when (CrossfadeCalculator.evaluateIncomingReadiness(
                        incomingReady = incomingReady,
                        waitedMs = waitedMs,
                        remainingOutgoingMs = remainingOut
                    )) {
                        CrossfadeCalculator.CrossfadeReadinessAction.PROCEED_CROSSFADE -> break
                        CrossfadeCalculator.CrossfadeReadinessAction.FALLBACK_STANDARD_TRANSITION -> {
                            Log.w("AURALIS_PLAYER", "CROSSFADE_FALLBACK_STANDARD waitedMs=$waitedMs")
                            return@launch
                        }
                        CrossfadeCalculator.CrossfadeReadinessAction.HOLD_OUTGOING_WAIT -> delay(50L)
                    }
                }

                val outDuration = fadeOutPlayer.duration
                val remainingOut = if (outDuration > 0L) (outDuration - fadeOutPlayer.currentPosition).coerceAtLeast(500L) else fadeDurationMs
                val actualFadeMs = minOf(fadeDurationMs, remainingOut)
                val startTime = System.currentTimeMillis()
                while (true) {
                    val elapsed = System.currentTimeMillis() - startTime
                    val progress = (elapsed.toFloat() / actualFadeMs.toFloat()).coerceIn(0f, 1f)
                    val gains = CrossfadeCalculator.computeFadeGains(progress)
                    fadeOutPlayer.volume = gains.fadeOutVolume
                    player.volume = gains.fadeInVolume
                    if (progress >= 1f) break
                    delay(30L)
                }
            } finally {
                fadeOutPlayer.stop()
                fadeOutPlayer.clearMediaItems()
                player.volume = 1f
                isCrossfading = false
                Log.d("AURALIS_PLAYER", "CROSSFADE_END")
            }
        }
    }

    private fun cancelCrossfade() {
        crossfadeTransitionJob?.cancel()
        crossfadeTransitionJob = null
        if (::fadeOutPlayer.isInitialized) {
            fadeOutPlayer.stop()
            fadeOutPlayer.clearMediaItems()
        }
        if (::player.isInitialized) {
            player.volume = 1f
        }
        isCrossfading = false
    }

    override fun onDestroy() {
        cancelCrossfade()
        crossfadeMonitorJob?.cancel()
        if (::fadeOutPlayer.isInitialized) {
            fadeOutPlayer.release()
        }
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
