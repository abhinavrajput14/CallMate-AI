package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.callMateSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "callmate_user_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ASSISTANT_LANGUAGE = stringPreferencesKey("assistant_language")
        val SELECTED_VOICE_NAME = stringPreferencesKey("selected_voice_name")
        val SPEECH_SPEED = floatPreferencesKey("speech_speed")
        val RINGTONE_URI = stringPreferencesKey("ringtone_uri")
        val RINGTONE_TITLE = stringPreferencesKey("ringtone_title")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val CONVERSATIONAL_AI_ENABLED = booleanPreferencesKey("conversational_ai_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TIME_ZONE_OPTION = stringPreferencesKey("time_zone_option")
    }

    val settingsFlow: Flow<UserSettings> = context.callMateSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserSettings(
                assistantLanguage = AssistantLanguage.fromName(prefs[Keys.ASSISTANT_LANGUAGE]),
                selectedVoiceName = prefs[Keys.SELECTED_VOICE_NAME].orEmpty(),
                speechSpeed = (prefs[Keys.SPEECH_SPEED] ?: 1.0f).coerceIn(0.6f, 1.6f),
                ringtoneUri = prefs[Keys.RINGTONE_URI].orEmpty(),
                ringtoneTitle = prefs[Keys.RINGTONE_TITLE] ?: "Default Phone Ringtone",
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                conversationalAiEnabled = prefs[Keys.CONVERSATIONAL_AI_ENABLED] ?: true,
                themeMode = AppThemeMode.fromName(prefs[Keys.THEME_MODE]),
                timeZoneOption = TimeZoneOption.fromName(prefs[Keys.TIME_ZONE_OPTION])
            )
        }

    suspend fun getCurrentSettings(): UserSettings = settingsFlow.first()

    suspend fun setLanguage(language: AssistantLanguage) {
        context.callMateSettingsDataStore.edit { it[Keys.ASSISTANT_LANGUAGE] = language.name }
    }

    suspend fun setVoiceName(voiceName: String) {
        context.callMateSettingsDataStore.edit { it[Keys.SELECTED_VOICE_NAME] = voiceName }
    }

    suspend fun setSpeechSpeed(speed: Float) {
        context.callMateSettingsDataStore.edit { it[Keys.SPEECH_SPEED] = speed.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setRingtone(uri: String, title: String) {
        context.callMateSettingsDataStore.edit {
            it[Keys.RINGTONE_URI] = uri
            it[Keys.RINGTONE_TITLE] = title
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.callMateSettingsDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setConversationalAiEnabled(enabled: Boolean) {
        context.callMateSettingsDataStore.edit { it[Keys.CONVERSATIONAL_AI_ENABLED] = enabled }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.callMateSettingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setTimeZoneOption(option: TimeZoneOption) {
        context.callMateSettingsDataStore.edit { it[Keys.TIME_ZONE_OPTION] = option.name }
    }
}
