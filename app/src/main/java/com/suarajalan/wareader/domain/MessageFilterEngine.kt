package com.suarajalan.wareader.domain

import com.suarajalan.wareader.data.AppSettings

sealed interface FilterDecision {
    data class Allow(
        val isUrgent: Boolean,
        val reason: String
    ) : FilterDecision

    data class Skip(
        val reason: String
    ) : FilterDecision
}

object MessageFilterEngine {

    private val MULTI_SPACE_REGEX = Regex("\\s+")
    private val NON_DIGIT_REGEX = Regex("[^0-9]")

    fun evaluate(message: ParsedWaMessage, settings: AppSettings): FilterDecision {
        // 1. Check urgent keywords first (overrides whitelist if enabled)
        if (settings.urgentKeywordsEnabled && settings.urgentKeywords.isNotEmpty()) {
            val matchedKeyword = findMatchingUrgentKeyword(message.rawText, settings.urgentKeywords)
            if (matchedKeyword != null) {
                return FilterDecision.Allow(
                    isUrgent = true,
                    reason = "Kata kunci darurat: \"$matchedKeyword\""
                )
            }
        }

        // 2. Check group whitelist vs contact whitelist
        if (message.isGroup) {
            val groupName = message.groupName.orEmpty()
            val matchedGroup = settings.allowedGroups.firstOrNull { allowed ->
                matchesName(groupName, allowed)
            }
            return if (matchedGroup != null) {
                FilterDecision.Allow(
                    isUrgent = false,
                    reason = "Grup terpilih: $matchedGroup"
                )
            } else {
                FilterDecision.Skip(reason = "Grup \"$groupName\" tidak ada di daftar")
            }
        } else {
            val matchedContact = settings.allowedContacts.firstOrNull { allowed ->
                matchesContactOrPhone(message.senderName, allowed)
            }
            return if (matchedContact != null) {
                FilterDecision.Allow(
                    isUrgent = false,
                    reason = "Kontak terpilih: $matchedContact"
                )
            } else {
                FilterDecision.Skip(reason = "Kontak \"${message.senderName}\" tidak ada di daftar")
            }
        }
    }

    internal fun findMatchingUrgentKeyword(text: String, keywords: Set<String>): String? {
        val normalizedText = text.replace(MULTI_SPACE_REGEX, " ").trim()
        if (normalizedText.isEmpty()) return null

        for (rawKeyword in keywords) {
            val keyword = rawKeyword.replace(MULTI_SPACE_REGEX, " ").trim()
            if (keyword.isEmpty()) continue
            val pattern = Regex("(?i)(?:^|[^\\p{L}\\p{N}])" + Regex.escape(keyword))
            if (pattern.containsMatchIn(normalizedText)) {
                return keyword
            }
        }
        return null
    }

    internal fun matchesName(actual: String, allowed: String): Boolean {
        val a = normalizeText(actual)
        val b = normalizeText(allowed)
        if (a.isEmpty() || b.isEmpty()) return false
        return a == b
    }

    internal fun matchesContactOrPhone(actual: String, allowed: String): Boolean {
        if (matchesName(actual, allowed)) return true

        // Support matching Indonesian or international phone numbers formatted differently
        val actualPhone = normalizePhoneDigits(actual)
        val allowedPhone = normalizePhoneDigits(allowed)
        if (actualPhone != null && allowedPhone != null) {
            return actualPhone == allowedPhone
        }
        return false
    }

    private fun normalizeText(input: String): String {
        return input.replace(MULTI_SPACE_REGEX, " ").trim().lowercase()
    }

    private fun normalizePhoneDigits(input: String): String? {
        // Only treat as phone number if most non-space characters are digits or + - ( )
        val compact = input.replace(MULTI_SPACE_REGEX, "")
        if (compact.any { it.isLetter() }) return null
        val digits = compact.replace(NON_DIGIT_REGEX, "")
        if (digits.length < 8) return null
        return when {
            digits.startsWith("0") -> "62" + digits.drop(1)
            else -> digits
        }
    }
}
