package com.suarajalan.wareader.domain

/**
 * Prevents reading duplicate WhatsApp notification refreshes (e.g. when WA re-posts
 * an active notification to update a thumbnail or summary) within a sliding time window.
 */
class MessageDeduplicator(
    private val windowMs: Long = 10_000L,
    private val maxEntries: Int = 64
) {
    private val seen = LinkedHashMap<String, Long>()

    @Synchronized
    fun isDuplicate(message: ParsedWaMessage, nowMs: Long = System.currentTimeMillis()): Boolean {
        evictExpired(nowMs)
        val fingerprint = "${message.conversationKey}|${message.senderName.trim().lowercase()}|${message.rawText.trim()}"
        val previous = seen[fingerprint]
        if (previous != null && (nowMs - previous) <= windowMs) {
            return true
        }
        seen[fingerprint] = nowMs
        while (seen.size > maxEntries) {
            val oldestKey = seen.entries.firstOrNull()?.key ?: break
            seen.remove(oldestKey)
        }
        return false
    }

    @Synchronized
    fun clear() {
        seen.clear()
    }

    private fun evictExpired(nowMs: Long) {
        val iterator = seen.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if ((nowMs - entry.value) > windowMs) {
                iterator.remove()
            }
        }
    }
}
