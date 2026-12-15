package com.suarajalan.wareader.domain

/**
 * Enforces per-contact cooldown for WhatsApp auto-replies so we never spam a sender.
 * When [cooldownMinutes] == 0, each contact is replied to at most once per riding session.
 */
class AutoReplyCooldownTracker {

    private val repliedAtByContact = HashMap<String, Long>()

    @Synchronized
    fun canReply(
        senderName: String,
        cooldownMinutes: Int,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val key = normalizeKey(senderName)
        if (key.isEmpty()) return false
        val lastReplied = repliedAtByContact[key] ?: return true
        if (cooldownMinutes <= 0) return false
        val cooldownMs = cooldownMinutes * 60_000L
        return (nowMs - lastReplied) >= cooldownMs
    }

    @Synchronized
    fun markReplied(senderName: String, nowMs: Long = System.currentTimeMillis()) {
        val key = normalizeKey(senderName)
        if (key.isNotEmpty()) {
            repliedAtByContact[key] = nowMs
        }
    }

    @Synchronized
    fun clearSession() {
        repliedAtByContact.clear()
    }

    private fun normalizeKey(senderName: String): String =
        senderName.trim().lowercase()
}
