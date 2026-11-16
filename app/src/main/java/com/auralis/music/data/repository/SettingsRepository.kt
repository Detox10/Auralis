package com.auralis.music.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import com.auralis.music.data.local.datastore.UserPreferencesKeys
import com.auralis.music.data.local.datastore.dataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepository(private val context: Context) {
    
    val themeFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.THEME] ?: "system"
    }
    
    suspend fun setTheme(theme: String) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.THEME] = theme
        }
    }
    
    val crossfadeSecondsFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.CROSSFADE_SECONDS] ?: 0
    }
    
    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.CROSSFADE_SECONDS] = seconds
        }
    }
    
    val playbackSpeedFlow: Flow<Float> = context.dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.PLAYBACK_SPEED] ?: 1.0f
    }
    
    suspend fun setPlaybackSpeed(speed: Float) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.PLAYBACK_SPEED] = speed
        }
    }
    
    val skipSilenceFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.SKIP_SILENCE] ?: false
    }
    
    suspend fun setSkipSilence(skip: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.SKIP_SILENCE] = skip
        }
    }

    val automixEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.AUTOMIX_ENABLED] ?: false
    }

    suspend fun setAutomixEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.AUTOMIX_ENABLED] = enabled
        }
    }
    
    val queueActiveIndexFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.QUEUE_ACTIVE_INDEX] ?: 0
    }
    
    suspend fun setQueueActiveIndex(index: Int) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.QUEUE_ACTIVE_INDEX] = index
        }
    }
    
    val queueActivePositionFlow: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.QUEUE_ACTIVE_POSITION] ?: 0L
    }
    
    suspend fun setQueueActivePosition(position: Long) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.QUEUE_ACTIVE_POSITION] = position
        }
    }
    
    val sleepTimerEndEpochMsFlow: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.SLEEP_TIMER_END_EPOCH_MS] ?: 0L
    }
    
    suspend fun setSleepTimerEndEpochMs(epochMs: Long) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.SLEEP_TIMER_END_EPOCH_MS] = epochMs
        }
    }

    val dynamicArtworkFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[booleanPreferencesKey("dynamic_artwork")] ?: true
    }

    suspend fun setDynamicArtwork(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[booleanPreferencesKey("dynamic_artwork")] = enabled
        }
    }

    val youtubeEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[booleanPreferencesKey("youtube_enabled")] ?: true
    }

    suspend fun setYoutubeEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[booleanPreferencesKey("youtube_enabled")] = enabled
        }
    }

    val localEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[booleanPreferencesKey("local_enabled")] ?: true
    }

    suspend fun setLocalEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[booleanPreferencesKey("local_enabled")] = enabled
        }
    }

    val offlineModeFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[booleanPreferencesKey("offline_mode")] ?: false
    }

    suspend fun setOfflineMode(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[booleanPreferencesKey("offline_mode")] = enabled
        }
    }

    val wifiCeilingFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[stringPreferencesKey("wifi_ceiling")] ?: "Highest"
    }

    suspend fun setWifiCeiling(ceiling: String) {
        context.dataStore.edit { preferences ->
            preferences[stringPreferencesKey("wifi_ceiling")] = ceiling
        }
    }

    val mobileCeilingFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[stringPreferencesKey("mobile_ceiling")] ?: "High"
    }

    suspend fun setMobileCeiling(ceiling: String) {
        context.dataStore.edit { preferences ->
            preferences[stringPreferencesKey("mobile_ceiling")] = ceiling
        }
    }

    val shuffleModeFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.SHUFFLE_MODE] ?: false
    }

    suspend fun setShuffleMode(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.SHUFFLE_MODE] = enabled
        }
    }

    val repeatModeFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.REPEAT_MODE] ?: androidx.media3.common.Player.REPEAT_MODE_OFF
    }

    suspend fun setRepeatMode(mode: Int) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.REPEAT_MODE] = mode
        }
    }

    val equalizerEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.EQUALIZER_ENABLED] ?: false
    }

    suspend fun setEqualizerEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.EQUALIZER_ENABLED] = enabled
        }
    }

    val equalizerBandsFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.EQUALIZER_BANDS] ?: ""
    }

    suspend fun setEqualizerBands(bands: String) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.EQUALIZER_BANDS] = bands
        }
    }
}
