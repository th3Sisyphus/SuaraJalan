package com.suarajalan.wareader.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.suarajalan.wareader.SuaraJalanApp
import com.suarajalan.wareader.data.MessageEventLog
import com.suarajalan.wareader.data.MessageOutcome
import com.suarajalan.wareader.domain.FilterDecision
import com.suarajalan.wareader.domain.MessageDeduplicator
import com.suarajalan.wareader.domain.MessageFilterEngine
import com.suarajalan.wareader.domain.MessageSanitizer
import com.suarajalan.wareader.domain.ParsedWaEvent
import com.suarajalan.wareader.domain.ParsedWaMessage
import com.suarajalan.wareader.domain.WaCallState

class WaNotificationListenerService : NotificationListenerService() {

    private val messageDeduplicator = MessageDeduplicator()
    private val callAlertLastSpokenAt = HashMap<String, Long>()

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

        if (!settings.isRidingModeEnabled) return

        when (val event = WaNotificationParser.parseEvent(sbn)) {
            is ParsedWaEvent.CallAlert -> {
                if (isDuplicateCallAlert(event)) return
                handleCallAlert(
                    app = app,
                    call = event,
                    enforceHeadset = true
                )
            }

            is ParsedWaEvent.ChatMessage -> {
                if (messageDeduplicator.isDuplicate(event.message)) return
                handleIncomingMessage(
                    app = app,
                    message = event.message,
                    enforceHeadset = true,
                    sourceNotification = sbn.notification
                )
            }

            null -> Unit
        }
    }

    @Synchronized
    private fun isDuplicateCallAlert(call: ParsedWaEvent.CallAlert): Boolean {
        val now = System.currentTimeMillis()
        // Dedup ongoing call timer updates for 30s, missed call alerts for 10s
        val windowMs = if (call.callState == WaCallState.INCOMING_OR_ONGOING) 30_000L else 10_000L
        val key = "${call.callerName.trim().lowercase()}|${call.callState}|${call.isVideo}"
        val last = callAlertLastSpokenAt[key]
        if (last != null && (now - last) < windowMs) {
            return true
        }
        callAlertLastSpokenAt[key] = now
        if (callAlertLastSpokenAt.size > 32) {
            callAlertLastSpokenAt.entries.removeIf { (now - it.value) > 60_000L }
        }
        return false
    }

    companion object {
        fun handleCallAlert(
            app: SuaraJalanApp,
            call: ParsedWaEvent.CallAlert,
            enforceHeadset: Boolean,
            bypassSavedContactCheck: Boolean = false
        ) {
            val settings = app.currentSettings.value
            if (!settings.announceWaCallsEnabled) return

            val stateLabel = if (call.callState == WaCallState.INCOMING_OR_ONGOING) {
                "Panggilan masuk"
            } else {
                "Panggilan tak terjawab"
            }

            if (enforceHeadset && !app.audioOutputDetector.isHeadsetConnectedNow()) {
                app.historyStore.record(
                    MessageEventLog(
                        senderName = call.callerName,
                        groupName = null,
                        previewText = stateLabel,
                        outcome = MessageOutcome.SKIPPED,
                        reason = "Headset / Bluetooth tidak terhubung"
                    )
                )
                return
            }

            val isKnownCaller = bypassSavedContactCheck ||
                app.savedContactsRepository.isCallerSaved(call.callerName) ||
                settings.allowedContacts.any {
                    MessageFilterEngine.matchesContactOrPhone(call.callerName, it)
                }

            if (!isKnownCaller) {
                val reason = if (app.savedContactsRepository.hasPermission()) {
                    "Penelepon \"${call.callerName}\" tidak tersimpan di kontak"
                } else {
                    "Izin kontak belum aktif & \"${call.callerName}\" tidak ada di daftar"
                }
                app.historyStore.record(
                    MessageEventLog(
                        senderName = call.callerName,
                        groupName = null,
                        previewText = stateLabel,
                        outcome = MessageOutcome.SKIPPED,
                        reason = reason
                    )
                )
                return
            }

            val utterance = MessageSanitizer.prepareCallSpeech(call)
            app.ttsQueueManager.enqueue(
                text = utterance,
                speechRate = settings.speechRate,
                label = "Panggilan WA • ${call.callerName}",
                isRepeatable = true
            )
            app.historyStore.record(
                MessageEventLog(
                    senderName = call.callerName,
                    groupName = null,
                    previewText = utterance,
                    outcome = MessageOutcome.CALL_ALERT,
                    reason = "$stateLabel (Kontak tersimpan)"
                )
            )
        }

        /**
         * Shared pipeline used by both live WhatsApp notifications and the built-in simulator.
         */
        fun handleIncomingMessage(
            app: SuaraJalanApp,
            message: ParsedWaMessage,
            enforceHeadset: Boolean,
            sourceNotification: Notification? = null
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
                    val omitSender = settings.compactConsecutiveMessages &&
                        !decision.isUrgent &&
                        app.consecutiveMessageTracker.shouldOmitSenderPrefix(message)

                    val sanitized = MessageSanitizer.prepareSpeech(
                        message = message,
                        isUrgent = decision.isUrgent,
                        settings = settings,
                        omitSenderPrefix = omitSender
                    )

                    if (decision.isUrgent) {
                        app.ttsQueueManager.enqueueUrgentWithOptionalRepeat(
                            text = sanitized.fullUtterance,
                            speechRate = settings.speechRate,
                            label = message.displaySource,
                            repeatTwice = settings.repeatUrgentMessages
                        )
                    } else {
                        app.ttsQueueManager.enqueue(
                            text = sanitized.fullUtterance,
                            speechRate = settings.speechRate,
                            label = message.displaySource,
                            isRepeatable = true
                        )
                    }

                    // Auto-reply ONLY for direct (non-group) chats with per-contact cooldown
                    var autoReplied = false
                    if (!message.isGroup &&
                        settings.autoReplyEnabled &&
                        sourceNotification != null &&
                        app.autoReplyCooldownTracker.canReply(
                            senderName = message.senderName,
                            cooldownMinutes = settings.autoReplyCooldownMinutes
                        )
                    ) {
                        autoReplied = WaAutoReplyManager.sendReply(
                            context = app,
                            notification = sourceNotification,
                            replyText = settings.autoReplyMessage
                        )
                        if (autoReplied) {
                            app.autoReplyCooldownTracker.markReplied(message.senderName)
                        }
                    }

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
                            reason = decision.reason,
                            autoReplied = autoReplied
                        )
                    )
                }
            }
        }
    }
}
