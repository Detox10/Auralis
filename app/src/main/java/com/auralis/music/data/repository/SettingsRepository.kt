package com.auralis.music.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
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

class SettingsRepository(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.dataStore)
    
    val themeFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.THEME] ?: "system"
    }
    
    suspend fun setTheme(theme: String) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.THEME] = theme
        }
    }
    
    val crossfadeSecondsFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.CROSSFADE_SECONDS] ?: 0
    }
    
    suspend fun setCrossfadeSeconds(seconds: Int) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.CROSSFADE_SECONDS] = seconds
        }
    }
    
    val playbackSpeedFlow: Flow<Float> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.PLAYBACK_SPEED] ?: 1.0f
    }
    
    suspend fun setPlaybackSpeed(speed: Float) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.PLAYBACK_SPEED] = speed
        }
    }
    
    val skipSilenceFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.SKIP_SILENCE] ?: false
    }
    
    suspend fun setSkipSilence(skip: Boolean) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.SKIP_SILENCE] = skip
        }
    }

    val automixEnabledFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.AUTOMIX_ENABLED] ?: false
    }

    suspend fun setAutomixEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.AUTOMIX_ENABLED] = enabled
        }
    }
    
    val queueActiveIndexFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.QUEUE_ACTIVE_INDEX] ?: 0
    }
    
    suspend fun setQueueActiveIndex(index: Int) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.QUEUE_ACTIVE_INDEX] = index
        }
    }
    
    val queueActivePositionFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.QUEUE_ACTIVE_POSITION] ?: 0L
    }
    
    suspend fun setQueueActivePosition(position: Long) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.QUEUE_ACTIVE_POSITION] = position
        }
    }
    
    val sleepTimerEndEpochMsFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.SLEEP_TIMER_END_EPOCH_MS] ?: 0L
    }
    
    suspend fun setSleepTimerEndEpochMs(epochMs: Long) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.SLEEP_TIMER_END_EPOCH_MS] = epochMs
        }
    }

    val dynamicArtworkFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[booleanPreferencesKey("dynamic_artwork")] ?: true
    }

    suspend fun setDynamicArtwork(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[booleanPreferencesKey("dynamic_artwork")] = enabled
        }
    }

    val youtubeEnabledFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[booleanPreferencesKey("youtube_enabled")] ?: true
    }

    suspend fun setYoutubeEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[booleanPreferencesKey("youtube_enabled")] = enabled
        }
    }

    val localEnabledFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[booleanPreferencesKey("local_enabled")] ?: true
    }

    suspend fun setLocalEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[booleanPreferencesKey("local_enabled")] = enabled
        }
    }

    val offlineModeFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[booleanPreferencesKey("offline_mode")] ?: false
    }

    suspend fun setOfflineMode(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[booleanPreferencesKey("offline_mode")] = enabled
        }
    }

    val wifiCeilingFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[stringPreferencesKey("wifi_ceiling")] ?: "Highest"
    }

    suspend fun setWifiCeiling(ceiling: String) {
        dataStore.edit { preferences ->
            preferences[stringPreferencesKey("wifi_ceiling")] = ceiling
        }
    }

    val mobileCeilingFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[stringPreferencesKey("mobile_ceiling")] ?: "High"
    }

    suspend fun setMobileCeiling(ceiling: String) {
        dataStore.edit { preferences ->
            preferences[stringPreferencesKey("mobile_ceiling")] = ceiling
        }
    }

    val shuffleModeFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.SHUFFLE_MODE] ?: false
    }

    suspend fun setShuffleMode(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.SHUFFLE_MODE] = enabled
        }
    }

    val repeatModeFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.REPEAT_MODE] ?: androidx.media3.common.Player.REPEAT_MODE_OFF
    }

    suspend fun setRepeatMode(mode: Int) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.REPEAT_MODE] = mode
        }
    }

    val equalizerEnabledFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.EQUALIZER_ENABLED] ?: false
    }

    suspend fun setEqualizerEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.EQUALIZER_ENABLED] = enabled
        }
    }

    val equalizerBandsFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.EQUALIZER_BANDS] ?: ""
    }

    suspend fun setEqualizerBands(bands: String) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.EQUALIZER_BANDS] = bands
        }
    }

    val smartPlaylistsEnabledFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.SMART_PLAYLISTS_ENABLED] ?: true
    }

    suspend fun setSmartPlaylistsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.SMART_PLAYLISTS_ENABLED] = enabled
        }
    }

    val lyricsTranslationEnabledFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.LYRICS_TRANSLATION_ENABLED] ?: false
    }

    suspend fun setLyricsTranslationEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.LYRICS_TRANSLATION_ENABLED] = enabled
        }
    }

    val lyricsTargetLangFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.LYRICS_TARGET_LANG] ?: "en"
    }

    suspend fun setLyricsTargetLang(lang: String) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.LYRICS_TARGET_LANG] = lang
        }
    }

    val lyricsTranslateEndpointFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.LYRICS_TRANSLATE_ENDPOINT] ?: ""
    }

    suspend fun setLyricsTranslateEndpoint(endpoint: String) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.LYRICS_TRANSLATE_ENDPOINT] = endpoint.trim()
        }
    }

    val githubUpdateRepoFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.GITHUB_UPDATE_REPO] ?: ""
    }

    suspend fun setGithubUpdateRepo(repo: String) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.GITHUB_UPDATE_REPO] = repo.trim()
        }
    }

    val smbEnabledFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.SMB_ENABLED] ?: false
    }

    suspend fun setSmbEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.SMB_ENABLED] = enabled
        }
    }

    val smbHostFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.SMB_HOST] ?: ""
    }

    val smbShareFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.SMB_SHARE] ?: ""
    }

    val smbBasePathFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.SMB_BASE_PATH] ?: ""
    }

    val smbUsernameFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.SMB_USERNAME] ?: ""
    }

    val smbGuestModeFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[UserPreferencesKeys.SMB_GUEST_MODE] ?: true
    }

    suspend fun saveSmbConfig(
        enabled: Boolean,
        host: String,
        share: String,
        basePath: String,
        username: String,
        guestMode: Boolean
    ) {
        dataStore.edit { preferences ->
            preferences[UserPreferencesKeys.SMB_ENABLED] = enabled
            preferences[UserPreferencesKeys.SMB_HOST] = host.trim()
            preferences[UserPreferencesKeys.SMB_SHARE] = share.trim()
            preferences[UserPreferencesKeys.SMB_BASE_PATH] = basePath.trim().trim('/')
            preferences[UserPreferencesKeys.SMB_USERNAME] = username.trim()
            preferences[UserPreferencesKeys.SMB_GUEST_MODE] = guestMode
        }
    }
}
