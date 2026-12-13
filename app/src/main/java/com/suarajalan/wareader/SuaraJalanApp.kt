package com.suarajalan.wareader

import android.app.Application
import com.suarajalan.wareader.audio.AudioOutputDetector
import com.suarajalan.wareader.audio.TtsQueueManager
import com.suarajalan.wareader.data.AppSettings
import com.suarajalan.wareader.data.ReadingHistoryStore
import com.suarajalan.wareader.data.SettingsRepository
import com.suarajalan.wareader.service.RidingStatusNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
    }

    fun setListenerConnected(connected: Boolean) {
        _isListenerConnected.value = connected
    }
}
