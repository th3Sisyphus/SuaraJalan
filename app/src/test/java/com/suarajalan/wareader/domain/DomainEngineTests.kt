package com.suarajalan.wareader.domain

import com.suarajalan.wareader.data.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaTitleParserTest {

    @Test
    fun parsesDirectChatAndStripsUnreadCount() {
        val parsed = WaTitleParser.parseFromTitleAndText(
            rawTitle = "Istri (3 pesan)",
            rawText = "Jangan lupa beli susu",
            timestampMs = 1000L,
            fallbackKey = "k1"
        )
        assertNotNull(parsed)
        assertFalse(parsed!!.isGroup)
        assertEquals("Istri", parsed.senderName)
        assertNull(parsed.groupName)
        assertEquals("Jangan lupa beli susu", parsed.rawText)
    }

    @Test
    fun parsesGroupChatWithUnreadCount() {
        val parsed = WaTitleParser.parseFromTitleAndText(
            rawTitle = "Keluarga Besar (5 pesan): Ibu",
            rawText = "Kapan pulang ke rumah?",
            timestampMs = 1000L,
            fallbackKey = "k2"
        )
        assertNotNull(parsed)
        assertTrue(parsed!!.isGroup)
        assertEquals("Keluarga Besar", parsed.groupName)
        assertEquals("Ibu", parsed.senderName)
    }

    @Test
    fun ignoresWhatsAppSummaryAndCallNotifications() {
        assertNull(
            WaTitleParser.parseFromTitleAndText(
                rawTitle = "WhatsApp",
                rawText = "4 pesan dari 2 obrolan",
                timestampMs = 1000L,
                fallbackKey = "k3"
            )
        )
        assertNull(
            WaTitleParser.parseFromTitleAndText(
                rawTitle = "Budi",
                rawText = "Panggilan suara masuk",
                timestampMs = 1000L,
                fallbackKey = "k4"
            )
        )
        assertNull(
            WaTitleParser.parseFromTitleAndText(
                rawTitle = "WhatsApp",
                rawText = "Memeriksa pesan baru...",
                timestampMs = 1000L,
                fallbackKey = "k5"
            )
        )
    }

    @Test
    fun parsesMessagingStyleGroupMessage() {
        val parsed = WaTitleParser.parseFromMessagingStyle(
            conversationTitle = "Tim Kantor (2 messages)",
            senderName = "Andi",
            messageText = "Rapat dimajukan jam 2",
            isGroupConversation = true,
            timestampMs = 2000L,
            fallbackKey = "k6"
        )
        assertNotNull(parsed)
        assertTrue(parsed!!.isGroup)
        assertEquals("Tim Kantor", parsed.groupName)
        assertEquals("Andi", parsed.senderName)
        assertEquals("Rapat dimajukan jam 2", parsed.rawText)
    }
}

class MessageFilterEngineTest {

    private val baseSettings = AppSettings(
        isRidingModeEnabled = true,
        allowedContacts = setOf("Istri", "0812-3456-7890"),
        allowedGroups = setOf("Keluarga Besar"),
        urgentKeywordsEnabled = true,
        urgentKeywords = setOf("penting", "darurat", "urgent", "telepon")
    )

    @Test
    fun allowsWhitelistedContactCaseInsensitively() {
        val msg = ParsedWaMessage("istri", null, "Hati-hati di jalan", false, 1L, "c1")
        val decision = MessageFilterEngine.evaluate(msg, baseSettings)
        assertTrue(decision is FilterDecision.Allow)
        assertFalse((decision as FilterDecision.Allow).isUrgent)
    }

    @Test
    fun allowsWhitelistedIndonesianPhoneWithDifferentFormatting() {
        val msg = ParsedWaMessage("+62 812 3456 7890", null, "Sudah sampai mana?", false, 1L, "c2")
        val decision = MessageFilterEngine.evaluate(msg, baseSettings)
        assertTrue(decision is FilterDecision.Allow)
    }

    @Test
    fun skipsUnlistedContactWithoutUrgentKeyword() {
        val msg = ParsedWaMessage("Promo Toko", null, "Diskon 50 persen hari ini!", false, 1L, "c3")
        val decision = MessageFilterEngine.evaluate(msg, baseSettings)
        assertTrue(decision is FilterDecision.Skip)
    }

    @Test
    fun allowsWhitelistedGroupAndSkipsOtherGroups() {
        val allowedMsg = ParsedWaMessage("Ibu", "Keluarga Besar", "Makan malam jam 7", true, 1L, "g1")
        val skippedMsg = ParsedWaMessage("Rudi", "Grup Alumni", "Ayo nongkrong", true, 1L, "g2")

        assertTrue(MessageFilterEngine.evaluate(allowedMsg, baseSettings) is FilterDecision.Allow)
        assertTrue(MessageFilterEngine.evaluate(skippedMsg, baseSettings) is FilterDecision.Skip)
    }

    @Test
    fun urgentKeywordOverridesNonWhitelistedSenderWhenEnabled() {
        val msg = ParsedWaMessage("Tetangga", null, "Mas PENTING! Tolong segera telepon rumah.", false, 1L, "u1")
        val decision = MessageFilterEngine.evaluate(msg, baseSettings)
        assertTrue(decision is FilterDecision.Allow)
        assertTrue((decision as FilterDecision.Allow).isUrgent)

        val disabledDecision = MessageFilterEngine.evaluate(
            msg,
            baseSettings.copy(urgentKeywordsEnabled = false)
        )
        assertTrue(disabledDecision is FilterDecision.Skip)
    }
}

class MessageSanitizerTest {

    private val settings = AppSettings(
        maxMessageLength = 60,
        summarizeMedia = true,
        announceSenderAndGroup = true
    )

    @Test
    fun summarizesPhotoStickerAndVoiceNote() {
        val photo = ParsedWaMessage("Istri", null, "📷 Foto", false, 1L, "m1")
        val sticker = ParsedWaMessage("Istri", null, "🖼️ Stiker", false, 1L, "m2")
        val voice = ParsedWaMessage("Budi", "Keluarga", "🎤 Pesan suara (0:12)", true, 1L, "m3")

        val sPhoto = MessageSanitizer.prepareSpeech(photo, isUrgent = false, settings = settings)
        val sSticker = MessageSanitizer.prepareSpeech(sticker, isUrgent = false, settings = settings)
        val sVoice = MessageSanitizer.prepareSpeech(voice, isUrgent = false, settings = settings)

        assertTrue(sPhoto.isMediaSummary)
        assertEquals("Istri mengirim foto.", sPhoto.fullUtterance)
        assertEquals("Istri mengirim stiker.", sSticker.fullUtterance)
        assertEquals("Di grup Keluarga, Budi mengirim pesan suara.", sVoice.fullUtterance)
    }

    @Test
    fun preservesPhotoCaptionAndReplacesUrls() {
        val msg = ParsedWaMessage(
            "Istri",
            null,
            "📷 Lokasi apotek https://maps.google.com/abc",
            false,
            1L,
            "m4"
        )
        val speech = MessageSanitizer.prepareSpeech(
            msg,
            isUrgent = false,
            settings = settings.copy(maxMessageLength = 200)
        )
        assertTrue(speech.bodyForSpeech.contains("mengirim foto dengan keterangan"))
        assertTrue(speech.bodyForSpeech.contains("tautan"))
        assertFalse(speech.bodyForSpeech.contains("https://"))
    }

    @Test
    fun truncatesLongMessageAtWordBoundary() {
        val longText = "Ini adalah pesan yang sangat panjang sekali supaya kita bisa memastikan bahwa pemotongan kalimat bekerja dengan rapi pada batas karakter"
        val msg = ParsedWaMessage("Istri", null, longText, false, 1L, "m5")
        val speech = MessageSanitizer.prepareSpeech(msg, isUrgent = false, settings = settings)

        assertTrue(speech.wasTruncated)
        assertTrue(speech.bodyForSpeech.endsWith(", pesan dipersingkat."))
        assertTrue(speech.bodyForSpeech.length < longText.length)
    }

    @Test
    fun formatsUrgentPrefixClearly() {
        val msg = ParsedWaMessage("Mama", null, "Darurat, tolong telepon sekarang", false, 1L, "m6")
        val speech = MessageSanitizer.prepareSpeech(
            msg,
            isUrgent = true,
            settings = settings.copy(maxMessageLength = 200)
        )
        assertTrue(speech.fullUtterance.startsWith("Perhatian, pesan darurat dari Mama."))
    }
}

class MessageDeduplicatorTest {

    @Test
    fun deduplicatesRepeatedPostsWithinWindowAndAllowsAfterWindow() {
        val dedup = MessageDeduplicator(windowMs = 5_000L)
        val msg = ParsedWaMessage("Istri", null, "Sudah sampai?", false, 1000L, "k1")

        assertFalse(dedup.isDuplicate(msg, nowMs = 1_000L))
        assertTrue(dedup.isDuplicate(msg, nowMs = 3_000L))
        assertFalse(dedup.isDuplicate(msg, nowMs = 7_000L))
    }
}

class V11FeaturesTest {

    @Test
    fun parsesIncomingOngoingAndMissedWaCalls() {
        val incoming = WaTitleParser.parseCallNotification(
            rawTitle = "Istri",
            rawText = "Panggilan suara masuk",
            isCallCategory = true,
            isOngoing = true,
            timestampMs = 1000L,
            fallbackKey = "c1"
        )
        assertNotNull(incoming)
        assertEquals(WaCallState.INCOMING_OR_ONGOING, incoming!!.callState)
        assertFalse(incoming.isVideo)

        val ongoingVideo = WaTitleParser.parseCallNotification(
            rawTitle = "Budi",
            rawText = "00:14",
            isCallCategory = true,
            isOngoing = true,
            timestampMs = 1000L,
            fallbackKey = "c2"
        )
        assertNotNull(ongoingVideo)
        assertEquals(WaCallState.INCOMING_OR_ONGOING, ongoingVideo!!.callState)

        val missedVideo = WaTitleParser.parseCallNotification(
            rawTitle = "Mama",
            rawText = "Panggilan video tak terjawab",
            isCallCategory = false,
            isOngoing = false,
            timestampMs = 2000L,
            fallbackKey = "c3"
        )
        assertNotNull(missedVideo)
        assertEquals(WaCallState.MISSED, missedVideo!!.callState)
        assertTrue(missedVideo.isVideo)
        assertEquals(
            "Panggilan video WhatsApp tak terjawab dari Mama.",
            MessageSanitizer.prepareCallSpeech(missedVideo)
        )
    }

    @Test
    fun consecutiveTrackerOmitsPrefixWithinWindowAndRestoresAfterwards() {
        val tracker = ConsecutiveMessageTracker(windowMs = 30_000L)
        val first = ParsedWaMessage("Istri", null, "Mas", false, 10_000L, "chat1")
        val second = ParsedWaMessage("Istri", null, "Jangan lupa obat", false, 20_000L, "chat1")
        val later = ParsedWaMessage("Istri", null, "Sudah beli?", false, 60_000L, "chat1")

        assertFalse(tracker.shouldOmitSenderPrefix(first))
        assertTrue(tracker.shouldOmitSenderPrefix(second))
        assertFalse(tracker.shouldOmitSenderPrefix(later))

        val compactSpeech = MessageSanitizer.prepareSpeech(
            message = second,
            isUrgent = false,
            settings = AppSettings(),
            omitSenderPrefix = true
        )
        assertEquals("Jangan lupa obat", compactSpeech.fullUtterance)
    }

    @Test
    fun autoReplyCooldownEnforcesMinutesAndSessionReset() {
        val tracker = AutoReplyCooldownTracker()
        assertTrue(tracker.canReply("Istri", cooldownMinutes = 30, nowMs = 0L))
        tracker.markReplied("Istri", nowMs = 0L)

        assertFalse(tracker.canReply("istri", cooldownMinutes = 30, nowMs = 10 * 60_000L))
        assertTrue(tracker.canReply("istri", cooldownMinutes = 30, nowMs = 31 * 60_000L))

        // Session-only mode (0 minutes)
        tracker.markReplied("Budi", nowMs = 100L)
        assertFalse(tracker.canReply("Budi", cooldownMinutes = 0, nowMs = 999_999L))
        tracker.clearSession()
        assertTrue(tracker.canReply("Budi", cooldownMinutes = 0, nowMs = 1_000_000L))
    }

    @Test
    fun bluetoothTriggerMatcherFiresOnlyOnTransitions() {
        val matcher = BluetoothTriggerMatcher()
        val triggers = setOf("Interkom Helm")

        // Initial connect -> ENABLE
        assertEquals(
            BluetoothTriggerAction.ENABLE_RIDING_MODE,
            matcher.onAudioDevicesChanged(
                autoEnabled = true,
                autoDisableOnDisconnect = true,
                triggerDevices = triggers,
                connectedBluetoothNames = setOf("Interkom Helm"),
                isCurrentlyRiding = false
            )
        )
        // User manually turned off Riding Mode while still connected -> NONE (don't override)
        assertEquals(
            BluetoothTriggerAction.NONE,
            matcher.onAudioDevicesChanged(
                autoEnabled = true,
                autoDisableOnDisconnect = true,
                triggerDevices = triggers,
                connectedBluetoothNames = setOf("Interkom Helm"),
                isCurrentlyRiding = false
            )
        )
        // Disconnect while riding -> DISABLE
        matcher.onAudioDevicesChanged(
            autoEnabled = true,
            autoDisableOnDisconnect = true,
            triggerDevices = triggers,
            connectedBluetoothNames = setOf("Interkom Helm"),
            isCurrentlyRiding = true
        )
        assertEquals(
            BluetoothTriggerAction.DISABLE_RIDING_MODE,
            matcher.onAudioDevicesChanged(
                autoEnabled = true,
                autoDisableOnDisconnect = true,
                triggerDevices = triggers,
                connectedBluetoothNames = emptySet(),
                isCurrentlyRiding = true
            )
        )
    }
}
