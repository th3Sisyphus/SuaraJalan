package com.suarajalan.wareader.service

import android.app.Notification
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.suarajalan.wareader.domain.ParsedWaMessage
import com.suarajalan.wareader.domain.WaTitleParser

object WaNotificationParser {

    const val WHATSAPP_PACKAGE = "com.whatsapp"

    fun parse(sbn: StatusBarNotification): ParsedWaMessage? {
        if (sbn.packageName != WHATSAPP_PACKAGE) return null

        val notification = sbn.notification ?: return null
        val flags = notification.flags

        // Ignore summary bundles ("3 pesan dari 2 chat") and ongoing events (calls, backups)
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return null
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return null

        val category = notification.category
        if (category == Notification.CATEGORY_CALL ||
            category == Notification.CATEGORY_PROGRESS ||
            category == Notification.CATEGORY_SERVICE
        ) {
            return null
        }

        val extras = notification.extras ?: return null
        val fallbackKey = sbn.key ?: "${sbn.packageName}:${sbn.id}"

        // 1. Prefer Android MessagingStyle (gives accurate latest message + group vs direct info)
        val messagingStyle = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        if (messagingStyle != null && messagingStyle.messages.isNotEmpty()) {
            val latest = messagingStyle.messages.last()
            val messageText = latest.text?.toString()
            val senderName = latest.person?.name?.toString()
            val conversationTitle = messagingStyle.conversationTitle?.toString()
                ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            val isGroup = messagingStyle.isGroupConversation

            val parsed = WaTitleParser.parseFromMessagingStyle(
                conversationTitle = conversationTitle,
                senderName = senderName,
                messageText = messageText,
                isGroupConversation = isGroup,
                timestampMs = latest.timestamp.takeIf { it > 0L } ?: sbn.postTime,
                fallbackKey = fallbackKey
            )
            if (parsed != null) return parsed
        }

        // 2. Fallback to EXTRA_TITLE and EXTRA_BIG_TEXT / EXTRA_TEXT
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val chosenText = (bigText ?: text)?.takeIf { it.isNotBlank() }

        return WaTitleParser.parseFromTitleAndText(
            rawTitle = title,
            rawText = chosenText,
            timestampMs = sbn.postTime,
            fallbackKey = fallbackKey
        )
    }
}
