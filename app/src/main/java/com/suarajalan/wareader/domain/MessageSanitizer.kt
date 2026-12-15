package com.suarajalan.wareader.domain

import com.suarajalan.wareader.data.AppSettings

data class SanitizedSpeech(
    val bodyForSpeech: String,
    val fullUtterance: String,
    val isMediaSummary: Boolean,
    val wasTruncated: Boolean
)

object MessageSanitizer {

    private val URL_REGEX = Regex("(?i)(https?://\\S+|www\\.\\S+)")
    private val MULTI_SPACE_REGEX = Regex("\\s+")
    private val REPEATED_PUNCT_REGEX = Regex("([!?.,])\\1{2,}")

    private data class MediaRule(
        val regex: Regex,
        val spokenAction: String,
        val captionPrefix: String? = null
    )

    // Covers common WhatsApp Indonesian & English notification formats (with or without leading emoji)
    private val MEDIA_RULES = listOf(
        MediaRule(
            regex = Regex("^(?:\\uD83D\\uDCF7|📷)\\s*(foto|photo|image|gambar)?\\s*$", RegexOption.IGNORE_CASE),
            spokenAction = "mengirim foto"
        ),
        MediaRule(
            regex = Regex("^(?:\\uD83D\\uDCF7|📷)\\s+(.+)$", RegexOption.DOT_MATCHES_ALL),
            spokenAction = "mengirim foto",
            captionPrefix = "mengirim foto dengan keterangan"
        ),
        MediaRule(
            regex = Regex("^(foto|photo|image)$", RegexOption.IGNORE_CASE),
            spokenAction = "mengirim foto"
        ),
        MediaRule(
            regex = Regex("^(?:\\uD83C\\uDFA5|🎥|📹)\\s*(video)?(?:\\s*\\([^)]*\\))?\\s*$", RegexOption.IGNORE_CASE),
            spokenAction = "mengirim video"
        ),
        MediaRule(
            regex = Regex("^(?:\\uD83C\\uDFA5|🎥|📹)\\s+(.+)$", RegexOption.DOT_MATCHES_ALL),
            spokenAction = "mengirim video",
            captionPrefix = "mengirim video dengan keterangan"
        ),
        MediaRule(
            regex = Regex("^video(?:\\s*\\([^)]*\\))?$", RegexOption.IGNORE_CASE),
            spokenAction = "mengirim video"
        ),
        MediaRule(
            regex = Regex("^(?:\\uD83C\\uDFA4|🎤|🎵|🎧)\\s*(pesan\\s+suara|voice\\s+message|audio)(?:\\s*\\([^)]*\\))?\\s*$", RegexOption.IGNORE_CASE),
            spokenAction = "mengirim pesan suara"
        ),
        MediaRule(
            regex = Regex("^(pesan\\s+suara|voice\\s+message|audio)(?:\\s*\\([^)]*\\))?$", RegexOption.IGNORE_CASE),
            spokenAction = "mengirim pesan suara"
        ),
        MediaRule(
            regex = Regex("^(?:\\uD83D\\uDDBC\\uFE0F?|🖼️|💟|✨)?\\s*(stiker|sticker)\\s*$", RegexOption.IGNORE_CASE),
            spokenAction = "mengirim stiker"
        ),
        MediaRule(
            regex = Regex("^(?:\\uD83D\\uDC7E|👾)?\\s*gif\\s*$", RegexOption.IGNORE_CASE),
            spokenAction = "mengirim gambar bergerak"
        ),
        MediaRule(
            regex = Regex("^(?:\\uD83D\\uDCC4|📄|📎)\\s*(dokumen|document)?.*$", RegexOption.IGNORE_CASE),
            spokenAction = "mengirim dokumen"
        ),
        MediaRule(
            regex = Regex("^(?:\\uD83D\\uDCCD|📍)\\s*(lokasi|location|live\\s+location|lokasi\\s+terkini).*$", RegexOption.IGNORE_CASE),
            spokenAction = "mengirim lokasi"
        ),
        MediaRule(
            regex = Regex("^(?:\\uD83D\\uDC64|👤)\\s*(kontak|contact).*$", RegexOption.IGNORE_CASE),
            spokenAction = "mengirim kontak"
        ),
        MediaRule(
            regex = Regex("^(?:\\uD83D\\uDCCA|📊)\\s*(polling|poll).*$", RegexOption.IGNORE_CASE),
            spokenAction = "mengirim polling"
        ),
        MediaRule(
            regex = Regex("^(pesan\\s+ini\\s+telah\\s+dihapus|this\\s+message\\s+was\\s+deleted|anda\\s+menghapus\\s+pesan\\s+ini)$", RegexOption.IGNORE_CASE),
            spokenAction = "menghapus pesan"
        )
    )

    fun prepareSpeech(
        message: ParsedWaMessage,
        isUrgent: Boolean,
        settings: AppSettings,
        omitSenderPrefix: Boolean = false
    ): SanitizedSpeech {
        val raw = message.rawText.trim()

        if (settings.summarizeMedia) {
            val mediaResult = detectMedia(raw, settings.maxMessageLength)
            if (mediaResult != null) {
                val (mediaBody, truncated) = mediaResult
                val full = buildFullUtterance(
                    message = message,
                    body = mediaBody,
                    isUrgent = isUrgent,
                    isActionPhrase = true,
                    announceSenderAndGroup = settings.announceSenderAndGroup
                )
                return SanitizedSpeech(
                    bodyForSpeech = mediaBody,
                    fullUtterance = full,
                    isMediaSummary = true,
                    wasTruncated = truncated
                )
            }
        }

        val cleanedText = cleanForTts(raw)
        if (cleanedText.isEmpty()) {
            val emojiBody = "mengirim emoji"
            val full = buildFullUtterance(
                message = message,
                body = emojiBody,
                isUrgent = isUrgent,
                isActionPhrase = true,
                announceSenderAndGroup = settings.announceSenderAndGroup
            )
            return SanitizedSpeech(
                bodyForSpeech = emojiBody,
                fullUtterance = full,
                isMediaSummary = true,
                wasTruncated = false
            )
        }

        val (truncatedBody, wasTruncated) = truncateCleanly(cleanedText, settings.maxMessageLength)
        val full = buildFullUtterance(
            message = message,
            body = truncatedBody,
            isUrgent = isUrgent,
            isActionPhrase = false,
            announceSenderAndGroup = settings.announceSenderAndGroup && !omitSenderPrefix
        )
        return SanitizedSpeech(
            bodyForSpeech = truncatedBody,
            fullUtterance = full,
            isMediaSummary = false,
            wasTruncated = wasTruncated
        )
    }

    private fun detectMedia(raw: String, maxLength: Int): Pair<String, Boolean>? {
        for (rule in MEDIA_RULES) {
            val match = rule.regex.matchEntire(raw) ?: continue
            if (rule.captionPrefix != null && match.groupValues.size > 1) {
                val rawCaption = match.groupValues[1].trim()
                // If the captured text is just "Foto" or "Video" with optional duration, treat as plain media
                if (rawCaption.equals("foto", ignoreCase = true) ||
                    rawCaption.equals("photo", ignoreCase = true) ||
                    rawCaption.equals("video", ignoreCase = true)
                ) {
                    return rule.spokenAction to false
                }
                val cleanedCaption = cleanForTts(rawCaption)
                if (cleanedCaption.isEmpty()) {
                    return rule.spokenAction to false
                }
                val (shortCaption, truncated) = truncateCleanly(cleanedCaption, maxLength)
                return "${rule.captionPrefix}: $shortCaption" to truncated
            }
            return rule.spokenAction to false
        }
        return null
    }

    internal fun cleanForTts(input: String): String {
        val noUrls = input.replace(URL_REGEX, "tautan")
        val noEmojis = stripEmojisAndSymbols(noUrls)
        val normalizedPunct = noEmojis.replace(REPEATED_PUNCT_REGEX, "$1")
        return normalizedPunct.replace(MULTI_SPACE_REGEX, " ").trim()
    }

    internal fun truncateCleanly(text: String, maxLength: Int): Pair<String, Boolean> {
        if (text.length <= maxLength) return text to false
        val slice = text.substring(0, maxLength)
        val lastSpace = slice.lastIndexOf(' ')
        val cut = if (lastSpace > maxLength / 2) {
            slice.substring(0, lastSpace)
        } else {
            slice
        }.trimEnd(',', ';', ':', '-', ' ')
        return "$cut, pesan dipersingkat." to true
    }

    fun prepareCallSpeech(call: ParsedWaEvent.CallAlert): String {
        val cleanCaller = cleanForTts(call.callerName).ifEmpty { call.callerName }
        val kind = if (call.isVideo) "video" else "suara"
        return when (call.callState) {
            WaCallState.INCOMING_OR_ONGOING -> "Panggilan $kind WhatsApp dari $cleanCaller."
            WaCallState.MISSED -> "Panggilan $kind WhatsApp tak terjawab dari $cleanCaller."
        }
    }

    private fun buildFullUtterance(
        message: ParsedWaMessage,
        body: String,
        isUrgent: Boolean,
        isActionPhrase: Boolean,
        announceSenderAndGroup: Boolean
    ): String {
        val cleanSender = cleanForTts(message.senderName).ifEmpty { message.senderName }
        val cleanGroup = message.groupName?.let { cleanForTts(it).ifEmpty { it } }

        if (!announceSenderAndGroup) {
            return if (isUrgent) "Perhatian, pesan darurat. $body" else body
        }

        return when {
            isUrgent && message.isGroup && !cleanGroup.isNullOrBlank() -> {
                if (isActionPhrase) {
                    "Perhatian, pesan darurat di grup $cleanGroup. $cleanSender $body."
                } else {
                    "Perhatian, pesan darurat di grup $cleanGroup, dari $cleanSender. $body"
                }
            }
            isUrgent -> {
                if (isActionPhrase) {
                    "Perhatian, pesan darurat. $cleanSender $body."
                } else {
                    "Perhatian, pesan darurat dari $cleanSender. $body"
                }
            }
            message.isGroup && !cleanGroup.isNullOrBlank() -> {
                if (isActionPhrase) {
                    "Di grup $cleanGroup, $cleanSender $body."
                } else {
                    "Pesan di grup $cleanGroup, dari $cleanSender. $body"
                }
            }
            else -> {
                if (isActionPhrase) {
                    "$cleanSender $body."
                } else {
                    "Pesan dari $cleanSender. $body"
                }
            }
        }
    }

    private fun stripEmojisAndSymbols(text: String): String {
        val sb = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            val charCount = Character.charCount(cp)
            val type = Character.getType(cp)
            val isEmojiOrSymbol =
                type == Character.OTHER_SYMBOL.toInt() ||
                    type == Character.MODIFIER_SYMBOL.toInt() ||
                    type == Character.FORMAT.toInt() || // ZWJ, direction marks
                    cp == 0xFE0F || cp == 0xFE0E || // variation selectors
                    cp in 0x1F000..0x1FAFF ||
                    cp in 0x2600..0x27BF
            if (!isEmojiOrSymbol) {
                sb.appendCodePoint(cp)
            } else {
                sb.append(' ')
            }
            i += charCount
        }
        return sb.toString()
    }
}
