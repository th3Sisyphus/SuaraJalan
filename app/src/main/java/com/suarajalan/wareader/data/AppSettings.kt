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
    val announceSenderAndGroup: Boolean = true
) {
    companion object {
        const val DEFAULT_MAX_MESSAGE_LENGTH = 200
        const val MIN_MESSAGE_LENGTH = 60
        const val MAX_MESSAGE_LENGTH = 400
        const val DEFAULT_SPEECH_RATE = 1.0f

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
