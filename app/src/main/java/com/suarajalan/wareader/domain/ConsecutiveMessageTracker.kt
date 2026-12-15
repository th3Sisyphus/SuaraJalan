package com.suarajalan.wareader.domain

/**
 * Omits repeating the sender name when consecutive messages arrive from the same
 * sender in the same conversation within [windowMs] (default 30 seconds).
 */
class ConsecutiveMessageTracker(
    private val windowMs: Long = 30_000L
) {
    private var lastConversationKey: String? = null
    private var lastSenderLower: String? = null
    private var lastTimestampMs: Long = 0L

    @Synchronized
    fun shouldOmitSenderPrefix(
        message: ParsedWaMessage,
        nowMs: Long = message.timestampMs
    ): Boolean {
        val senderLower = message.senderName.trim().lowercase()
        val isSameBurst = lastConversationKey == message.conversationKey &&
            lastSenderLower == senderLower &&
            (nowMs - lastTimestampMs) in 0L..windowMs

        lastConversationKey = message.conversationKey
        lastSenderLower = senderLower
        lastTimestampMs = nowMs
        return isSameBurst
    }

    @Synchronized
    fun reset() {
        lastConversationKey = null
        lastSenderLower = null
        lastTimestampMs = 0L
    }
}
