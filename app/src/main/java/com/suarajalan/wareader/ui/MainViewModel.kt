package com.suarajalan.wareader.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.suarajalan.wareader.SuaraJalanApp
import com.suarajalan.wareader.audio.AudioOutputDetector
import com.suarajalan.wareader.audio.AudioOutputStatus
import com.suarajalan.wareader.audio.TtsPlaybackState
import com.suarajalan.wareader.data.AppSettings
import com.suarajalan.wareader.data.MessageEventLog
import com.suarajalan.wareader.domain.ParsedWaEvent
import com.suarajalan.wareader.domain.ParsedWaMessage
import com.suarajalan.wareader.domain.WaCallState
import com.suarajalan.wareader.service.PermissionHelper
import com.suarajalan.wareader.service.WaNotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SystemStatusState(
    val hasNotificationAccess: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val hasContactsPermission: Boolean = false
)

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val audioStatus: AudioOutputStatus = AudioOutputStatus(),
    val ttsState: TtsPlaybackState = TtsPlaybackState(),
    val history: List<MessageEventLog> = emptyList(),
    val hasNotificationAccess: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val hasContactsPermission: Boolean = false,
    val isListenerConnected: Boolean = false
) {
    val isReadyToRead: Boolean
        get() = settings.isRidingModeEnabled && hasNotificationAccess && audioStatus.isHeadsetConnected
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SuaraJalanApp
    private val systemStatus = MutableStateFlow(readSystemStatus())

    val uiState: StateFlow<MainUiState> = combine(
        app.currentSettings,
        app.audioOutputDetector.status,
        app.ttsQueueManager.state,
        app.historyStore.events,
        combine(systemStatus, app.isListenerConnected) { sys, connected -> sys to connected }
    ) { settings, audio, tts, history, (sys, connected) ->
        MainUiState(
            settings = settings,
            audioStatus = audio,
            ttsState = tts,
            history = history,
            hasNotificationAccess = sys.hasNotificationAccess,
            isIgnoringBatteryOptimizations = sys.isIgnoringBatteryOptimizations,
            hasContactsPermission = sys.hasContactsPermission,
            isListenerConnected = connected
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(
            settings = app.currentSettings.value,
            audioStatus = app.audioOutputDetector.status.value,
            ttsState = app.ttsQueueManager.state.value,
            history = app.historyStore.events.value,
            hasNotificationAccess = systemStatus.value.hasNotificationAccess,
            isIgnoringBatteryOptimizations = systemStatus.value.isIgnoringBatteryOptimizations,
            hasContactsPermission = systemStatus.value.hasContactsPermission,
            isListenerConnected = app.isListenerConnected.value
        )
    )

    private fun readSystemStatus(): SystemStatusState = SystemStatusState(
        hasNotificationAccess = PermissionHelper.isNotificationListenerEnabled(app),
        isIgnoringBatteryOptimizations = PermissionHelper.isIgnoringBatteryOptimizations(app),
        hasContactsPermission = app.savedContactsRepository.hasPermission()
    )

    fun refreshSystemStatus() {
        app.savedContactsRepository.invalidateCache()
        systemStatus.value = readSystemStatus()
        app.audioOutputDetector.refresh()
    }

    fun setRidingMode(enabled: Boolean) {
        viewModelScope.launch {
            if (!enabled) {
                app.ttsQueueManager.stopAndClear()
            }
            app.settingsRepository.setRidingMode(enabled)
        }
    }

    fun addContact(name: String) {
        viewModelScope.launch { app.settingsRepository.addContact(name) }
    }

    fun removeContact(name: String) {
        viewModelScope.launch { app.settingsRepository.removeContact(name) }
    }

    fun addGroup(name: String) {
        viewModelScope.launch { app.settingsRepository.addGroup(name) }
    }

    fun removeGroup(name: String) {
        viewModelScope.launch { app.settingsRepository.removeGroup(name) }
    }

    fun setUrgentKeywordsEnabled(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setUrgentKeywordsEnabled(enabled) }
    }

    fun addUrgentKeyword(keyword: String) {
        viewModelScope.launch { app.settingsRepository.addUrgentKeyword(keyword) }
    }

    fun removeUrgentKeyword(keyword: String) {
        viewModelScope.launch { app.settingsRepository.removeUrgentKeyword(keyword) }
    }

    fun resetUrgentKeywords() {
        viewModelScope.launch { app.settingsRepository.resetUrgentKeywords() }
    }

    fun setMaxMessageLength(length: Int) {
        viewModelScope.launch { app.settingsRepository.setMaxMessageLength(length) }
    }

    fun setSummarizeMedia(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setSummarizeMedia(enabled) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { app.settingsRepository.setSpeechRate(rate) }
    }

    fun setAnnounceSenderAndGroup(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setAnnounceSenderAndGroup(enabled) }
    }

    fun setAutoRidingByBluetoothEnabled(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setAutoRidingByBluetoothEnabled(enabled) }
    }

    fun addAutoRidingDevice(name: String) {
        viewModelScope.launch { app.settingsRepository.addAutoRidingDevice(name) }
    }

    fun removeAutoRidingDevice(name: String) {
        viewModelScope.launch { app.settingsRepository.removeAutoRidingDevice(name) }
    }

    fun setAutoDisableOnDisconnect(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setAutoDisableOnBluetoothDisconnect(enabled) }
    }

    fun setAnnounceAutoRiding(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setAnnounceAutoRidingActivation(enabled) }
    }

    fun setCompactConsecutiveMessages(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setCompactConsecutiveMessages(enabled) }
    }

    fun setRepeatUrgentMessages(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setRepeatUrgentMessages(enabled) }
    }

    fun setAutoReplyEnabled(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setAutoReplyEnabled(enabled) }
    }

    fun setAutoReplyMessage(message: String) {
        viewModelScope.launch { app.settingsRepository.setAutoReplyMessage(message) }
    }

    fun setAutoReplyCooldownMinutes(minutes: Int) {
        viewModelScope.launch { app.settingsRepository.setAutoReplyCooldownMinutes(minutes) }
    }

    fun setAnnounceWaCallsEnabled(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setAnnounceWaCallsEnabled(enabled) }
    }

    fun getPairedBluetoothDevices(): List<String> =
        AudioOutputDetector.getPairedBluetoothDeviceNames(app)

    fun repeatLastMessage() {
        app.ttsQueueManager.repeatLastMessage()
    }

    fun stopSpeaking() {
        app.ttsQueueManager.stopAndClear()
    }

    fun clearHistory() {
        app.historyStore.clear()
    }

    fun speakTestVoice() {
        val rate = uiState.value.settings.speechRate
        app.ttsQueueManager.enqueue(
            text = "Halo, ini adalah tes suara SuaraJalan. Mode berkendara siap membacakan pesan WhatsApp Anda.",
            speechRate = rate,
            label = "Tes Suara"
        )
    }

    fun simulateMessage(
        senderName: String,
        groupName: String?,
        text: String,
        enforceHeadset: Boolean
    ) {
        val cleanGroup = groupName?.trim()?.takeIf { it.isNotEmpty() }
        val message = ParsedWaMessage(
            senderName = senderName.trim().ifEmpty { "Pengirim" },
            groupName = cleanGroup,
            rawText = text.trim(),
            isGroup = cleanGroup != null,
            timestampMs = System.currentTimeMillis(),
            conversationKey = "sim:${cleanGroup ?: senderName}:${System.nanoTime()}"
        )
        WaNotificationListenerService.handleIncomingMessage(
            app = app,
            message = message,
            enforceHeadset = enforceHeadset
        )
    }

    fun simulateQueueBurst(enforceHeadset: Boolean) {
        val firstContact = uiState.value.settings.allowedContacts.firstOrNull() ?: "Istri"
        val samples = listOf(
            ParsedWaMessage(
                senderName = firstContact,
                groupName = null,
                rawText = "Mas hati-hati di jalan ya, nanti mampir beli obat di apotek depan.",
                isGroup = false,
                timestampMs = System.currentTimeMillis(),
                conversationKey = "sim:burst:1"
            ),
            ParsedWaMessage(
                senderName = firstContact,
                groupName = null,
                rawText = "📷 Foto",
                isGroup = false,
                timestampMs = System.currentTimeMillis() + 1,
                conversationKey = "sim:burst:2"
            ),
            ParsedWaMessage(
                senderName = "Nomor Tidak Dikenal",
                groupName = null,
                rawText = "Penting! Tolong segera telepon balik kalau sudah sampai.",
                isGroup = false,
                timestampMs = System.currentTimeMillis() + 2,
                conversationKey = "sim:burst:3"
            )
        )
        samples.forEach { msg ->
            WaNotificationListenerService.handleIncomingMessage(
                app = app,
                message = msg,
                enforceHeadset = enforceHeadset
            )
        }
    }

    fun simulateConsecutiveBurst(enforceHeadset: Boolean) {
        val firstContact = uiState.value.settings.allowedContacts.firstOrNull() ?: "Istri"
        val now = System.currentTimeMillis()
        val key = "sim:consecutive:$firstContact"
        val messages = listOf(
            "Mas sudah sampai mana?",
            "Kalau lewat minimarket",
            "Tolong sekalian beli air mineral ya"
        )
        messages.forEachIndexed { idx, body ->
            WaNotificationListenerService.handleIncomingMessage(
                app = app,
                message = ParsedWaMessage(
                    senderName = firstContact,
                    groupName = null,
                    rawText = body,
                    isGroup = false,
                    timestampMs = now + idx * 1000L,
                    conversationKey = key
                ),
                enforceHeadset = enforceHeadset
            )
        }
    }

    fun simulateCallAlert(
        callerName: String,
        callState: WaCallState,
        isVideo: Boolean,
        enforceHeadset: Boolean
    ) {
        WaNotificationListenerService.handleCallAlert(
            app = app,
            call = ParsedWaEvent.CallAlert(
                callerName = callerName.trim().ifEmpty { "Istri" },
                callState = callState,
                isVideo = isVideo,
                timestampMs = System.currentTimeMillis(),
                callKey = "sim:call:${System.nanoTime()}"
            ),
            enforceHeadset = enforceHeadset,
            bypassSavedContactCheck = true
        )
    }
}
