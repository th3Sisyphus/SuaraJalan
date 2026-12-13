package com.suarajalan.wareader.domain

data class ParsedWaMessage(
    val senderName: String,
    val groupName: String?,
    val rawText: String,
    val isGroup: Boolean,
    val timestampMs: Long,
    val conversationKey: String
) {
    val displaySource: String
        get() = if (isGroup && !groupName.isNullOrBlank()) {
            "$groupName • $senderName"
        } else {
            senderName
        }
}
