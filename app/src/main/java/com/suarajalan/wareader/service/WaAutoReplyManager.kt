package com.suarajalan.wareader.service

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput

object WaAutoReplyManager {

    fun sendReply(
        context: Context,
        notification: Notification,
        replyText: String
    ): Boolean {
        val trimmed = replyText.trim()
        if (trimmed.isEmpty()) return false

        val replyAction = findReplyAction(notification) ?: return false
        val remoteInputs = replyAction.remoteInputs ?: return false
        if (remoteInputs.isEmpty()) return false
        val pendingIntent = replyAction.actionIntent ?: return false

        return try {
            val fillInIntent = Intent()
            val results = Bundle()
            for (input in remoteInputs) {
                results.putCharSequence(input.resultKey, trimmed)
            }
            RemoteInput.addResultsToIntent(remoteInputs, fillInIntent, results)
            pendingIntent.send(context, 0, fillInIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun findReplyAction(notification: Notification): NotificationCompat.Action? {
        val count = NotificationCompat.getActionCount(notification)
        var fallback: NotificationCompat.Action? = null
        for (i in 0 until count) {
            val action = NotificationCompat.getAction(notification, i) ?: continue
            val inputs = action.remoteInputs
            if (!inputs.isNullOrEmpty()) {
                if (action.semanticAction == NotificationCompat.Action.SEMANTIC_ACTION_REPLY) {
                    return action
                }
                if (fallback == null) {
                    fallback = action
                }
            }
        }
        return fallback
    }
}
