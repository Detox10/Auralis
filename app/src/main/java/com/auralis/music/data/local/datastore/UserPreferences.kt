package com.auralis.music.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

object UserPreferencesKeys {
    val THEME = stringPreferencesKey("theme") // e.g. "system", "light", "dark"
    val CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
    val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
    val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
    val WIFI_QUALITY_CEILING = stringPreferencesKey("wifi_quality_ceiling")
    val MOBILE_QUALITY_CEILING = stringPreferencesKey("mobile_quality_ceiling")
    val AUTOMIX_ENABLED = booleanPreferencesKey("automix_enabled")
    val QUEUE_ACTIVE_INDEX = intPreferencesKey("queue_active_index")
    val QUEUE_ACTIVE_POSITION = androidx.datastore.preferences.core.longPreferencesKey("queue_active_position")
    val SLEEP_TIMER_END_EPOCH_MS = androidx.datastore.preferences.core.longPreferencesKey("sleep_timer_end_epoch_ms")
    val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
    
    val SHUFFLE_MODE = booleanPreferencesKey("shuffle_mode")
    val REPEAT_MODE = intPreferencesKey("repeat_mode")
    val EQUALIZER_ENABLED = booleanPreferencesKey("equalizer_enabled")
    val EQUALIZER_BANDS = stringPreferencesKey("equalizer_bands")

    val SMART_PLAYLISTS_ENABLED = booleanPreferencesKey("smart_playlists_enabled")
    val LYRICS_TRANSLATION_ENABLED = booleanPreferencesKey("lyrics_translation_enabled")
    val LYRICS_TARGET_LANG = stringPreferencesKey("lyrics_target_lang")
    val LYRICS_TRANSLATE_ENDPOINT = stringPreferencesKey("lyrics_translate_endpoint")
    val GITHUB_UPDATE_REPO = stringPreferencesKey("github_update_repo")

    val SMB_ENABLED = booleanPreferencesKey("smb_enabled")
    val SMB_HOST = stringPreferencesKey("smb_host")
    val SMB_SHARE = stringPreferencesKey("smb_share")
    val SMB_BASE_PATH = stringPreferencesKey("smb_base_path")
    val SMB_USERNAME = stringPreferencesKey("smb_username")
    val SMB_GUEST_MODE = booleanPreferencesKey("smb_guest_mode")
}
