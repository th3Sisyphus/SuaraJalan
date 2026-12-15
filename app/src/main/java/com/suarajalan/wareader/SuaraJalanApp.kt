package com.suarajalan.wareader

import android.app.Application
import com.suarajalan.wareader.audio.AudioOutputDetector
import com.suarajalan.wareader.audio.TtsQueueManager
import com.suarajalan.wareader.data.AppSettings
import com.suarajalan.wareader.data.ReadingHistoryStore
import com.suarajalan.wareader.data.SettingsRepository
import com.suarajalan.wareader.domain.AutoReplyCooldownTracker
import com.suarajalan.wareader.domain.BluetoothTriggerAction
import com.suarajalan.wareader.domain.BluetoothTriggerMatcher
import com.suarajalan.wareader.domain.ConsecutiveMessageTracker
import com.suarajalan.wareader.service.RidingStatusNotifier
import com.suarajalan.wareader.service.SavedContactsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SuaraJalanApp : Application() {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var audioOutputDetector: AudioOutputDetector
        private set
    lateinit var ttsQueueManager: TtsQueueManager
        private set
    lateinit var historyStore: ReadingHistoryStore
        private set
    lateinit var ridingStatusNotifier: RidingStatusNotifier
        private set
    lateinit var savedContactsRepository: SavedContactsRepository
        private set

    val consecutiveMessageTracker = ConsecutiveMessageTracker()
    val autoReplyCooldownTracker = AutoReplyCooldownTracker()
    private val bluetoothTriggerMatcher = BluetoothTriggerMatcher()

    lateinit var currentSettings: StateFlow<AppSettings>
        private set

    private val _isListenerConnected = MutableStateFlow(false)
    val isListenerConnected: StateFlow<Boolean> = _isListenerConnected.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        audioOutputDetector = AudioOutputDetector(this)
        ttsQueueManager = TtsQueueManager(this)
        historyStore = ReadingHistoryStore()
        ridingStatusNotifier = RidingStatusNotifier(this)
        savedContactsRepository = SavedContactsRepository(this)

        currentSettings = settingsRepository.settingsFlow.stateIn(
            scope = appScope,
            started = SharingStarted.Eagerly,
            initialValue = AppSettings()
        )

        appScope.launch {
            combine(currentSettings, audioOutputDetector.status) { settings, audioStatus ->
                settings.isRidingModeEnabled to audioStatus
            }.collect { (isRiding, audioStatus) ->
                ridingStatusNotifier.update(isRiding, audioStatus)
            }
        }

        // Reset session trackers whenever Riding Mode turns OFF
        appScope.launch {
            currentSettings
                .map { it.isRidingModeEnabled }
                .distinctUntilChanged()
                .collect { isRiding ->
                    if (!isRiding) {
                        consecutiveMessageTracker.reset()
                        autoReplyCooldownTracker.clearSession()
                    }
                }
        }

        // Auto-activate / auto-deactivate Riding Mode when trigger Bluetooth devices connect/disconnect
        appScope.launch {
            combine(currentSettings, audioOutputDetector.status) { settings, audioStatus ->
                settings to audioStatus
            }.collect { (settings, audioStatus) ->
                val action = bluetoothTriggerMatcher.onAudioDevicesChanged(
                    autoEnabled = settings.autoRidingByBluetoothEnabled,
                    autoDisableOnDisconnect = settings.autoDisableOnBluetoothDisconnect,
                    triggerDevices = settings.autoRidingBluetoothDevices,
                    connectedBluetoothNames = audioStatus.connectedBluetoothNames,
                    isCurrentlyRiding = settings.isRidingModeEnabled
                )
                when (action) {
                    BluetoothTriggerAction.ENABLE_RIDING_MODE -> {
                        settingsRepository.setRidingMode(true)
                        if (settings.announceAutoRidingActivation) {
                            ttsQueueManager.enqueue(
                                text = "Mode berkendara aktif.",
                                speechRate = settings.speechRate,
                                label = "Bluetooth Otomatis",
                                isRepeatable = false
                            )
                        }
                    }
                    BluetoothTriggerAction.DISABLE_RIDING_MODE -> {
                        ttsQueueManager.stopAndClear()
                        settingsRepository.setRidingMode(false)
                    }
                    BluetoothTriggerAction.NONE -> Unit
                }
            }
        }
    }

    fun setListenerConnected(connected: Boolean) {
        _isListenerConnected.value = connected
    }
}
