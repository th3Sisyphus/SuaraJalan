package com.suarajalan.wareader.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.suarajalan.wareader.SuaraJalanApp
import com.suarajalan.wareader.data.MessageEventLog
import com.suarajalan.wareader.data.MessageOutcome
import com.suarajalan.wareader.domain.FilterDecision
import com.suarajalan.wareader.domain.MessageDeduplicator
import com.suarajalan.wareader.domain.MessageFilterEngine
import com.suarajalan.wareader.domain.MessageSanitizer
import com.suarajalan.wareader.domain.ParsedWaMessage

class WaNotificationListenerService : NotificationListenerService() {

    private val deduplicator = MessageDeduplicator()

    override fun onListenerConnected() {
        super.onListenerConnected()
        (application as? SuaraJalanApp)?.setListenerConnected(true)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        (application as? SuaraJalanApp)?.setListenerConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName != WaNotificationParser.WHATSAPP_PACKAGE) return

        val app = application as? SuaraJalanApp ?: return
        val settings = app.currentSettings.value

        // Fast-exit when Riding Mode is OFF (do not log or process when user isn't riding)
        if (!settings.isRidingModeEnabled) return

        val parsed = WaNotificationParser.parse(sbn) ?: return

        if (deduplicator.isDuplicate(parsed)) return

        handleIncomingMessage(app = app, message = parsed, enforceHeadset = true)
    }

    companion object {
        /**
         * Shared pipeline used by both live WhatsApp notifications and the built-in simulator.
         */
        fun handleIncomingMessage(
            app: SuaraJalanApp,
            message: ParsedWaMessage,
            enforceHeadset: Boolean
        ) {
            val settings = app.currentSettings.value

            if (enforceHeadset && !app.audioOutputDetector.isHeadsetConnectedNow()) {
                app.historyStore.record(
                    MessageEventLog(
                        senderName = message.senderName,
                        groupName = message.groupName,
                        previewText = message.rawText,
                        outcome = MessageOutcome.SKIPPED,
                        reason = "Headset / Bluetooth tidak terhubung"
                    )
                )
                return
            }

            when (val decision = MessageFilterEngine.evaluate(message, settings)) {
                is FilterDecision.Skip -> {
                    app.historyStore.record(
                        MessageEventLog(
                            senderName = message.senderName,
                            groupName = message.groupName,
                            previewText = message.rawText,
                            outcome = MessageOutcome.SKIPPED,
                            reason = decision.reason
                        )
                    )
                }

                is FilterDecision.Allow -> {
                    val sanitized = MessageSanitizer.prepareSpeech(
                        message = message,
                        isUrgent = decision.isUrgent,
                        settings = settings
                    )
                    app.ttsQueueManager.enqueue(
                        text = sanitized.fullUtterance,
                        speechRate = settings.speechRate,
                        label = message.displaySource
                    )
                    app.historyStore.record(
                        MessageEventLog(
                            senderName = message.senderName,
                            groupName = message.groupName,
                            previewText = sanitized.bodyForSpeech,
                            outcome = if (decision.isUrgent) {
                                MessageOutcome.SPOKEN_URGENT
                            } else {
                                MessageOutcome.SPOKEN
                            },
                            reason = decision.reason
                        )
                    )
                }
            }
        }
    }
}
