package com.suarajalan.wareader.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "suara_jalan_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val RIDING_MODE = booleanPreferencesKey("riding_mode_enabled")
        val ALLOWED_CONTACTS = stringSetPreferencesKey("allowed_contacts")
        val ALLOWED_GROUPS = stringSetPreferencesKey("allowed_groups")
        val URGENT_KEYWORDS_ENABLED = booleanPreferencesKey("urgent_keywords_enabled")
        val URGENT_KEYWORDS = stringSetPreferencesKey("urgent_keywords")
        val MAX_MESSAGE_LENGTH = intPreferencesKey("max_message_length")
        val SUMMARIZE_MEDIA = booleanPreferencesKey("summarize_media")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val ANNOUNCE_SENDER_AND_GROUP = booleanPreferencesKey("announce_sender_and_group")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            isRidingModeEnabled = prefs[Keys.RIDING_MODE] ?: false,
            allowedContacts = prefs[Keys.ALLOWED_CONTACTS] ?: emptySet(),
            allowedGroups = prefs[Keys.ALLOWED_GROUPS] ?: emptySet(),
            urgentKeywordsEnabled = prefs[Keys.URGENT_KEYWORDS_ENABLED] ?: true,
            urgentKeywords = prefs[Keys.URGENT_KEYWORDS] ?: AppSettings.DEFAULT_URGENT_KEYWORDS,
            maxMessageLength = prefs[Keys.MAX_MESSAGE_LENGTH] ?: AppSettings.DEFAULT_MAX_MESSAGE_LENGTH,
            summarizeMedia = prefs[Keys.SUMMARIZE_MEDIA] ?: true,
            speechRate = prefs[Keys.SPEECH_RATE] ?: AppSettings.DEFAULT_SPEECH_RATE,
            announceSenderAndGroup = prefs[Keys.ANNOUNCE_SENDER_AND_GROUP] ?: true
        )
    }

    suspend fun getCurrentSettings(): AppSettings = settingsFlow.first()

    suspend fun setRidingMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.RIDING_MODE] = enabled }
    }

    suspend fun addContact(name: String) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.ALLOWED_CONTACTS].orEmpty().toMutableSet()
            if (current.none { it.equals(cleaned, ignoreCase = true) }) {
                current.add(cleaned)
                prefs[Keys.ALLOWED_CONTACTS] = current
            }
        }
    }

    suspend fun removeContact(name: String) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.ALLOWED_CONTACTS].orEmpty().toMutableSet()
            current.removeAll { it.equals(name, ignoreCase = true) }
            prefs[Keys.ALLOWED_CONTACTS] = current
        }
    }

    suspend fun addGroup(name: String) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.ALLOWED_GROUPS].orEmpty().toMutableSet()
            if (current.none { it.equals(cleaned, ignoreCase = true) }) {
                current.add(cleaned)
                prefs[Keys.ALLOWED_GROUPS] = current
            }
        }
    }

    suspend fun removeGroup(name: String) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.ALLOWED_GROUPS].orEmpty().toMutableSet()
            current.removeAll { it.equals(name, ignoreCase = true) }
            prefs[Keys.ALLOWED_GROUPS] = current
        }
    }

    suspend fun setUrgentKeywordsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.URGENT_KEYWORDS_ENABLED] = enabled }
    }

    suspend fun addUrgentKeyword(keyword: String) {
        val cleaned = keyword.trim().lowercase()
        if (cleaned.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = (prefs[Keys.URGENT_KEYWORDS] ?: AppSettings.DEFAULT_URGENT_KEYWORDS).toMutableSet()
            current.add(cleaned)
            prefs[Keys.URGENT_KEYWORDS] = current
        }
    }

    suspend fun removeUrgentKeyword(keyword: String) {
        context.settingsDataStore.edit { prefs ->
            val current = (prefs[Keys.URGENT_KEYWORDS] ?: AppSettings.DEFAULT_URGENT_KEYWORDS).toMutableSet()
            current.removeAll { it.equals(keyword, ignoreCase = true) }
            prefs[Keys.URGENT_KEYWORDS] = current
        }
    }

    suspend fun resetUrgentKeywords() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.URGENT_KEYWORDS] = AppSettings.DEFAULT_URGENT_KEYWORDS
        }
    }

    suspend fun setMaxMessageLength(length: Int) {
        val clamped = length.coerceIn(AppSettings.MIN_MESSAGE_LENGTH, AppSettings.MAX_MESSAGE_LENGTH)
        context.settingsDataStore.edit { it[Keys.MAX_MESSAGE_LENGTH] = clamped }
    }

    suspend fun setSummarizeMedia(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SUMMARIZE_MEDIA] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.7f, 1.5f)
        context.settingsDataStore.edit { it[Keys.SPEECH_RATE] = clamped }
    }

    suspend fun setAnnounceSenderAndGroup(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.ANNOUNCE_SENDER_AND_GROUP] = enabled }
    }
}
