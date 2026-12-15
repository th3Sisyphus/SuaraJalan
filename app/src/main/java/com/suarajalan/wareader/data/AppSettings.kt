package com.suarajalan.wareader.data

data class AppSettings(
    val isRidingModeEnabled: Boolean = false,
    val allowedContacts: Set<String> = emptySet(),
    val allowedGroups: Set<String> = emptySet(),
    val urgentKeywordsEnabled: Boolean = true,
    val urgentKeywords: Set<String> = DEFAULT_URGENT_KEYWORDS,
    val maxMessageLength: Int = DEFAULT_MAX_MESSAGE_LENGTH,
    val summarizeMedia: Boolean = true,
    val speechRate: Float = DEFAULT_SPEECH_RATE,
    val announceSenderAndGroup: Boolean = true,
    // v1.1: Bluetooth Auto-Riding
    val autoRidingByBluetoothEnabled: Boolean = false,
    val autoRidingBluetoothDevices: Set<String> = emptySet(),
    val autoDisableOnBluetoothDisconnect: Boolean = true,
    val announceAutoRidingActivation: Boolean = true,
    // v1.1: Anti-spam burst & urgent repeat
    val compactConsecutiveMessages: Boolean = true,
    val repeatUrgentMessages: Boolean = true,
    // v1.1: Auto-reply
    val autoReplyEnabled: Boolean = false,
    val autoReplyMessage: String = DEFAULT_AUTO_REPLY_MESSAGE,
    val autoReplyCooldownMinutes: Int = DEFAULT_AUTO_REPLY_COOLDOWN_MINUTES,
    // v1.1: WhatsApp Call alerts
    val announceWaCallsEnabled: Boolean = true
) {
    companion object {
        const val DEFAULT_MAX_MESSAGE_LENGTH = 200
        const val MIN_MESSAGE_LENGTH = 60
        const val MAX_MESSAGE_LENGTH = 400
        const val DEFAULT_SPEECH_RATE = 1.0f
        const val DEFAULT_AUTO_REPLY_COOLDOWN_MINUTES = 30
        const val DEFAULT_AUTO_REPLY_MESSAGE =
            "Maaf, saya sedang berkendara motor. Pesan Anda sudah saya dengar, nanti saya balas setelah berhenti."

        val DEFAULT_URGENT_KEYWORDS = setOf(
            "penting",
            "darurat",
            "urgent",
            "telepon",
            "tolong",
            "segera",
            "kecelakaan",
            "rumah sakit"
        )
    }
}
