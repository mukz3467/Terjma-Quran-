package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "tarjuma_preferences")

data class StudioPreferences(
    val themeMode: String = "dark",
    val exportPreset: String = "720p", // "720p" (4GB RAM friendly) or "1080p"
    val defaultUrduFontId: String = "noto_nastaliq",
    val authorizedBaseAudioUrl: String = "",
    val offlineDownloadPermitted: Boolean = false,
    val selfHostedWhisperUrl: String = "",
    val lastSurahNumber: Int = 1,
    val playbackSpeed: Float = 1.0f
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val EXPORT_PRESET = stringPreferencesKey("export_preset")
        val DEFAULT_URDU_FONT = stringPreferencesKey("default_urdu_font")
        val AUTH_BASE_AUDIO_URL = stringPreferencesKey("auth_base_audio_url")
        val OFFLINE_PERMITTED = booleanPreferencesKey("offline_permitted")
        val WHISPER_SERVER_URL = stringPreferencesKey("whisper_server_url")
        val LAST_SURAH_NUMBER = intPreferencesKey("last_surah_number")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
    }

    val preferences: Flow<StudioPreferences> = context.dataStore.data.map { prefs ->
        StudioPreferences(
            themeMode = prefs[Keys.THEME_MODE] ?: "dark",
            exportPreset = prefs[Keys.EXPORT_PRESET] ?: "720p",
            defaultUrduFontId = prefs[Keys.DEFAULT_URDU_FONT] ?: "noto_nastaliq",
            authorizedBaseAudioUrl = prefs[Keys.AUTH_BASE_AUDIO_URL] ?: "",
            offlineDownloadPermitted = prefs[Keys.OFFLINE_PERMITTED] ?: false,
            selfHostedWhisperUrl = prefs[Keys.WHISPER_SERVER_URL] ?: "",
            lastSurahNumber = prefs[Keys.LAST_SURAH_NUMBER] ?: 1,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f
        )
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setExportPreset(preset: String) {
        context.dataStore.edit { it[Keys.EXPORT_PRESET] = preset }
    }

    suspend fun setDefaultUrduFont(fontId: String) {
        context.dataStore.edit { it[Keys.DEFAULT_URDU_FONT] = fontId }
    }

    suspend fun setAuthorizedBaseAudioUrl(url: String, offlinePermitted: Boolean) {
        context.dataStore.edit {
            it[Keys.AUTH_BASE_AUDIO_URL] = url.trim()
            it[Keys.OFFLINE_PERMITTED] = offlinePermitted
        }
    }

    suspend fun setSelfHostedWhisperUrl(url: String) {
        context.dataStore.edit { it[Keys.WHISPER_SERVER_URL] = url.trim() }
    }

    suspend fun setLastSurahNumber(surahNumber: Int) {
        context.dataStore.edit { it[Keys.LAST_SURAH_NUMBER] = surahNumber }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.PLAYBACK_SPEED] = speed }
    }
}
