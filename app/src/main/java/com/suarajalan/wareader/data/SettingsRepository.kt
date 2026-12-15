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
        val AUTO_RIDING_BT_ENABLED = booleanPreferencesKey("auto_riding_bt_enabled")
        val AUTO_RIDING_BT_DEVICES = stringSetPreferencesKey("auto_riding_bt_devices")
        val AUTO_DISABLE_ON_BT_DISCONNECT = booleanPreferencesKey("auto_disable_on_bt_disconnect")
        val ANNOUNCE_AUTO_RIDING = booleanPreferencesKey("announce_auto_riding")
        val COMPACT_CONSECUTIVE = booleanPreferencesKey("compact_consecutive_messages")
        val REPEAT_URGENT = booleanPreferencesKey("repeat_urgent_messages")
        val AUTO_REPLY_ENABLED = booleanPreferencesKey("auto_reply_enabled")
        val AUTO_REPLY_MESSAGE = androidx.datastore.preferences.core.stringPreferencesKey("auto_reply_message")
        val AUTO_REPLY_COOLDOWN_MINUTES = intPreferencesKey("auto_reply_cooldown_minutes")
        val ANNOUNCE_WA_CALLS = booleanPreferencesKey("announce_wa_calls_enabled")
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
            announceSenderAndGroup = prefs[Keys.ANNOUNCE_SENDER_AND_GROUP] ?: true,
            autoRidingByBluetoothEnabled = prefs[Keys.AUTO_RIDING_BT_ENABLED] ?: false,
            autoRidingBluetoothDevices = prefs[Keys.AUTO_RIDING_BT_DEVICES] ?: emptySet(),
            autoDisableOnBluetoothDisconnect = prefs[Keys.AUTO_DISABLE_ON_BT_DISCONNECT] ?: true,
            announceAutoRidingActivation = prefs[Keys.ANNOUNCE_AUTO_RIDING] ?: true,
            compactConsecutiveMessages = prefs[Keys.COMPACT_CONSECUTIVE] ?: true,
            repeatUrgentMessages = prefs[Keys.REPEAT_URGENT] ?: true,
            autoReplyEnabled = prefs[Keys.AUTO_REPLY_ENABLED] ?: false,
            autoReplyMessage = prefs[Keys.AUTO_REPLY_MESSAGE] ?: AppSettings.DEFAULT_AUTO_REPLY_MESSAGE,
            autoReplyCooldownMinutes = prefs[Keys.AUTO_REPLY_COOLDOWN_MINUTES]
                ?: AppSettings.DEFAULT_AUTO_REPLY_COOLDOWN_MINUTES,
            announceWaCallsEnabled = prefs[Keys.ANNOUNCE_WA_CALLS] ?: true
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

    suspend fun setAutoRidingByBluetoothEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_RIDING_BT_ENABLED] = enabled }
    }

    suspend fun addAutoRidingDevice(deviceName: String) {
        addIgnoreCase(Keys.AUTO_RIDING_BT_DEVICES, deviceName)
    }

    suspend fun removeAutoRidingDevice(deviceName: String) {
        removeIgnoreCase(Keys.AUTO_RIDING_BT_DEVICES, deviceName)
    }

    suspend fun setAutoDisableOnBluetoothDisconnect(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_DISABLE_ON_BT_DISCONNECT] = enabled }
    }

    suspend fun setAnnounceAutoRidingActivation(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.ANNOUNCE_AUTO_RIDING] = enabled }
    }

    suspend fun setCompactConsecutiveMessages(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.COMPACT_CONSECUTIVE] = enabled }
    }

    suspend fun setRepeatUrgentMessages(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.REPEAT_URGENT] = enabled }
    }

    suspend fun setAutoReplyEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_REPLY_ENABLED] = enabled }
    }

    suspend fun setAutoReplyMessage(message: String) {
        val cleaned = message.trim().ifEmpty { AppSettings.DEFAULT_AUTO_REPLY_MESSAGE }
        context.settingsDataStore.edit { it[Keys.AUTO_REPLY_MESSAGE] = cleaned }
    }

    suspend fun setAutoReplyCooldownMinutes(minutes: Int) {
        context.settingsDataStore.edit { it[Keys.AUTO_REPLY_COOLDOWN_MINUTES] = minutes.coerceAtLeast(0) }
    }

    suspend fun setAnnounceWaCallsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.ANNOUNCE_WA_CALLS] = enabled }
    }

    private suspend fun addIgnoreCase(key: Preferences.Key<Set<String>>, value: String) {
        val cleaned = value.trim()
        if (cleaned.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[key].orEmpty().toMutableSet()
            if (current.none { it.equals(cleaned, ignoreCase = true) }) {
                current.add(cleaned)
                prefs[key] = current
            }
        }
    }

    private suspend fun removeIgnoreCase(key: Preferences.Key<Set<String>>, value: String) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[key].orEmpty().toMutableSet()
            current.removeAll { it.equals(value, ignoreCase = true) }
            prefs[key] = current
        }
    }
}
