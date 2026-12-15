package com.suarajalan.wareader.domain

object WaTitleParser {

    private val UNREAD_SUFFIX_REGEX =
        Regex("\\s*\\(\\d+\\s+(pesan(\\s+baru)?|messages?|new\\s+messages?|chats?|obrolan)\\)\\s*$", RegexOption.IGNORE_CASE)

    private val SUMMARY_TEXT_PATTERNS = listOf(
        Regex("^\\d+\\s+(pesan|messages?)(\\s+(baru|new))?(\\s+(dari|from)\\s+\\d+\\s+(chat|chats|obrolan))?$", RegexOption.IGNORE_CASE),
        Regex("^(memeriksa|checking\\s+for)\\s+(pesan|new\\s+messages).*$", RegexOption.IGNORE_CASE),
        Regex("^(mencadangkan|backing\\s+up|mengunggah|uploading|mengunduh|downloading).*$", RegexOption.IGNORE_CASE),
        Regex("^(anda\\s+mungkin\\s+memiliki\\s+pesan\\s+baru|you\\s+may\\s+have\\s+new\\s+messages)$", RegexOption.IGNORE_CASE),
        Regex("^(panggilan|incoming|missed|ongoing)\\s+(suara|video|voice|call).*$", RegexOption.IGNORE_CASE),
        Regex("^.*(panggilan\\s+tak\\s+terjawab|missed\\s+(voice|video)\\s+call).*$", RegexOption.IGNORE_CASE)
    )

    private val MISSED_CALL_REGEX = Regex(
        "^.*(panggilan(\\s+(suara|video))?\\s+tak\\s+terjawab|missed(\\s+(voice|video))?\\s+call).*$",
        RegexOption.IGNORE_CASE
    )
    private val INCOMING_OR_ONGOING_CALL_REGEX = Regex(
        "^(?:panggilan(\\s+(suara|video))?(\\s+(masuk|berlangsung|whatsapp))?|(?:incoming|ongoing|whatsapp)(\\s+(voice|video))?\\s+call|ringing|berdering|\\d{1,2}:\\d{2}(?::\\d{2})?)(?:.*)?$",
        RegexOption.IGNORE_CASE
    )
    private val VIDEO_CALL_HINT_REGEX = Regex(".*\\b(video)\\b.*", RegexOption.IGNORE_CASE)

    private val IGNORED_TITLES = setOf(
        "whatsapp",
        "whatsapp web",
        "backup in progress",
        "cadangan sedang berlangsung"
    )

    fun stripUnreadCount(raw: String): String {
        return raw.replace(UNREAD_SUFFIX_REGEX, "").trim()
    }

    fun isSystemOrSummaryNotification(title: String?, text: String?): Boolean {
        val cleanTitle = title?.trim().orEmpty()
        val cleanText = text?.trim().orEmpty()
        if (cleanTitle.isEmpty() || cleanText.isEmpty()) return true
        if (cleanTitle.lowercase() in IGNORED_TITLES) return true
        if (SUMMARY_TEXT_PATTERNS.any { it.matches(cleanText) }) return true
        return false
    }

    /**
     * Parses a WhatsApp notification from MessagingStyle fields when available.
     */
    fun parseFromMessagingStyle(
        conversationTitle: String?,
        senderName: String?,
        messageText: String?,
        isGroupConversation: Boolean,
        timestampMs: Long,
        fallbackKey: String
    ): ParsedWaMessage? {
        val text = messageText?.trim().orEmpty()
        if (text.isEmpty()) return null

        val cleanConversation = conversationTitle?.let { stripUnreadCount(it) }?.takeIf { it.isNotBlank() }
        val cleanSender = senderName?.let { stripUnreadCount(it) }?.takeIf { it.isNotBlank() }

        if (isGroupConversation) {
            val group = cleanConversation ?: return null
            val sender = cleanSender ?: "Anggota grup"
            if (isSystemOrSummaryNotification(group, text)) return null
            return ParsedWaMessage(
                senderName = sender,
                groupName = group,
                rawText = text,
                isGroup = true,
                timestampMs = timestampMs,
                conversationKey = "$fallbackKey|$group"
            )
        } else {
            val sender = cleanSender ?: cleanConversation ?: return null
            if (isSystemOrSummaryNotification(sender, text)) return null
            return ParsedWaMessage(
                senderName = sender,
                groupName = null,
                rawText = text,
                isGroup = false,
                timestampMs = timestampMs,
                conversationKey = "$fallbackKey|$sender"
            )
        }
    }

    /**
     * Fallback parser when MessagingStyle is unavailable, using EXTRA_TITLE and EXTRA_TEXT.
     * Handles standard WhatsApp group formats such as:
     * - "Keluarga Besar (3 pesan): Ibu"
     * - "Keluarga Besar: Ibu"
     * And direct chat formats such as:
     * - "Budi (2 pesan)"
     * - "Budi"
     */
    fun parseFromTitleAndText(
        rawTitle: String?,
        rawText: String?,
        timestampMs: Long,
        fallbackKey: String
    ): ParsedWaMessage? {
        val title = rawTitle?.trim().orEmpty()
        val text = rawText?.trim().orEmpty()
        if (isSystemOrSummaryNotification(title, text)) return null

        // Check for "Group Name (N pesan): Sender" or "Group Name: Sender"
        val colonIndex = title.indexOf(':')
        if (colonIndex > 0 && colonIndex < title.length - 1) {
            val rawGroup = title.substring(0, colonIndex).trim()
            val rawSender = title.substring(colonIndex + 1).trim()
            val cleanGroup = stripUnreadCount(rawGroup)
            val cleanSender = stripUnreadCount(rawSender)
            if (cleanGroup.isNotEmpty() && cleanSender.isNotEmpty()) {
                return ParsedWaMessage(
                    senderName = cleanSender,
                    groupName = cleanGroup,
                    rawText = text,
                    isGroup = true,
                    timestampMs = timestampMs,
                    conversationKey = "$fallbackKey|$cleanGroup"
                )
            }
        }

        val cleanSender = stripUnreadCount(title)
        if (cleanSender.isEmpty() || cleanSender.lowercase() in IGNORED_TITLES) return null

        return ParsedWaMessage(
            senderName = cleanSender,
            groupName = null,
            rawText = text,
            isGroup = false,
            timestampMs = timestampMs,
            conversationKey = "$fallbackKey|$cleanSender"
        )
    }

    /**
     * Parses incoming/ongoing or missed WhatsApp call notifications.
     */
    fun parseCallNotification(
        rawTitle: String?,
        rawText: String?,
        isCallCategory: Boolean,
        isOngoing: Boolean,
        timestampMs: Long,
        fallbackKey: String
    ): ParsedWaEvent.CallAlert? {
        val title = rawTitle?.let { stripUnreadCount(it) }.orEmpty()
        val text = rawText?.trim().orEmpty()
        if (title.isEmpty() || title.lowercase() in IGNORED_TITLES) return null

        val isMissed = MISSED_CALL_REGEX.matches(text) || MISSED_CALL_REGEX.matches(title)
        val isIncomingOrOngoing = !isMissed && (
            isCallCategory ||
                INCOMING_OR_ONGOING_CALL_REGEX.matches(text) ||
                (isOngoing && text.contains("panggilan", ignoreCase = true)) ||
                (isOngoing && text.contains("call", ignoreCase = true))
            )

        if (!isMissed && !isIncomingOrOngoing) return null

        val isVideo = VIDEO_CALL_HINT_REGEX.matches(text) || VIDEO_CALL_HINT_REGEX.matches(title)
        val state = if (isMissed) WaCallState.MISSED else WaCallState.INCOMING_OR_ONGOING

        return ParsedWaEvent.CallAlert(
            callerName = title,
            callState = state,
            isVideo = isVideo,
            timestampMs = timestampMs,
            callKey = "$fallbackKey|$title|$state"
        )
    }
}
