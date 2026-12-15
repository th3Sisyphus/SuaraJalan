package com.suarajalan.wareader.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.suarajalan.wareader.SuaraJalanApp
import kotlinx.coroutines.launch

class RidingModeActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? SuaraJalanApp ?: return
        when (intent.action) {
            ACTION_DISABLE_RIDING_MODE -> {
                app.ttsQueueManager.stopAndClear()
                val pendingResult = goAsync()
                app.appScope.launch {
                    try {
                        app.settingsRepository.setRidingMode(false)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            ACTION_STOP_SPEAKING -> {
                app.ttsQueueManager.stopAndClear()
            }
            ACTION_REPEAT_LAST_MESSAGE -> {
                app.ttsQueueManager.repeatLastMessage()
            }
        }
    }

    companion object {
        const val ACTION_DISABLE_RIDING_MODE = "com.suarajalan.wareader.ACTION_DISABLE_RIDING_MODE"
        const val ACTION_STOP_SPEAKING = "com.suarajalan.wareader.ACTION_STOP_SPEAKING"
        const val ACTION_REPEAT_LAST_MESSAGE = "com.suarajalan.wareader.ACTION_REPEAT_LAST_MESSAGE"
    }
}
