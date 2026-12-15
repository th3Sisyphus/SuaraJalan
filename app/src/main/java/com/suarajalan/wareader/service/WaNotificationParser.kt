package com.suarajalan.wareader.service

import android.app.Notification
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.suarajalan.wareader.domain.ParsedWaEvent
import com.suarajalan.wareader.domain.WaTitleParser

object WaNotificationParser {

    const val WHATSAPP_PACKAGE = "com.whatsapp"

    fun parseEvent(sbn: StatusBarNotification): ParsedWaEvent? {
        if (sbn.packageName != WHATSAPP_PACKAGE) return null

        val notification = sbn.notification ?: return null
        val flags = notification.flags

        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return null

        val category = notification.category
        if (category == Notification.CATEGORY_PROGRESS || category == Notification.CATEGORY_SERVICE) {
            return null
        }

        val extras = notification.extras ?: return null
        val fallbackKey = sbn.key ?: "${sbn.packageName}:${sbn.id}"

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val chosenText = (bigText ?: text)?.takeIf { it.isNotBlank() }

        val isCallCategory = category == Notification.CATEGORY_CALL
        val isOngoing = (flags and Notification.FLAG_ONGOING_EVENT) != 0

        // 1. Check WhatsApp call notifications (incoming/ongoing or missed)
        val callAlert = WaTitleParser.parseCallNotification(
            rawTitle = title,
            rawText = chosenText,
            isCallCategory = isCallCategory,
            isOngoing = isOngoing,
            timestampMs = sbn.postTime,
            fallbackKey = fallbackKey
        )
        if (callAlert != null) return callAlert

        // Ignore other ongoing or call notifications that aren't recognized as chat messages
        if (isOngoing || isCallCategory) return null

        // 2. Prefer Android MessagingStyle for chat messages
        val messagingStyle = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        if (messagingStyle != null && messagingStyle.messages.isNotEmpty()) {
            val latest = messagingStyle.messages.last()
            val latestPerson = latest.person
            val selfUser = messagingStyle.user

            // Ignore self-sent messages (e.g. echoed after RemoteInput auto-reply)
            val isFromSelf = latestPerson == null ||
                (latestPerson.key != null && latestPerson.key == selfUser.key) ||
                (!selfUser.name.isNullOrBlank() && latestPerson.name == selfUser.name)
            if (isFromSelf) return null

            val parsed = WaTitleParser.parseFromMessagingStyle(
                conversationTitle = messagingStyle.conversationTitle?.toString() ?: title,
                senderName = latestPerson?.name?.toString(),
                messageText = latest.text?.toString(),
                isGroupConversation = messagingStyle.isGroupConversation,
                timestampMs = latest.timestamp.takeIf { it > 0L } ?: sbn.postTime,
                fallbackKey = fallbackKey
            )
            if (parsed != null) return ParsedWaEvent.ChatMessage(parsed)
        }

        // 3. Fallback to EXTRA_TITLE and EXTRA_BIG_TEXT / EXTRA_TEXT
        val fallbackMsg = WaTitleParser.parseFromTitleAndText(
            rawTitle = title,
            rawText = chosenText,
            timestampMs = sbn.postTime,
            fallbackKey = fallbackKey
        ) ?: return null

        return ParsedWaEvent.ChatMessage(fallbackMsg)
    }
}
