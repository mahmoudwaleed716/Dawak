package com.example

import com.example.data.chat.ChatLimits
import com.example.data.chat.ChatPolicyUtils
import com.example.util.ChatMediaUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatPhase5MediaTest {
    @Test
    fun computeScaledDimensions_clampsLongestEdgeTo1280AndPreservesAspect() {
        val (w1, h1) = ChatMediaUtils.computeScaledDimensions(4000, 3000, 1280)
        assertEquals(1280, w1)
        assertEquals(960, h1)

        val (w2, h2) = ChatMediaUtils.computeScaledDimensions(2400, 4800, 1280)
        assertEquals(640, w2)
        assertEquals(1280, h2)

        // Smaller images stay untouched
        val (w3, h3) = ChatMediaUtils.computeScaledDimensions(800, 600, 1280)
        assertEquals(800, w3)
        assertEquals(600, h3)
    }

    @Test
    fun mediaSizeLimit_enforces50MbHardCap() {
        assertFalse(ChatMediaUtils.isMediaSizeWithinLimit(0L))
        assertTrue(ChatMediaUtils.isMediaSizeWithinLimit(300L * 1024L))
        assertTrue(ChatMediaUtils.isMediaSizeWithinLimit(12L * 1024L * 1024L))
        assertTrue(ChatMediaUtils.isMediaSizeWithinLimit(ChatLimits.MAX_FILE_BYTES))
        assertFalse(ChatMediaUtils.isMediaSizeWithinLimit(ChatLimits.MAX_FILE_BYTES + 1L))
    }

    @Test
    fun voiceDuration_hasNoUpperLimitAndFormatsHours() {
        assertFalse(ChatMediaUtils.isValidVoiceDurationSec(0))
        assertTrue(ChatMediaUtils.isValidVoiceDurationSec(1))
        assertTrue(ChatMediaUtils.isValidVoiceDurationSec(120))
        assertTrue(ChatMediaUtils.isValidVoiceDurationSec(600))
        assertTrue(ChatMediaUtils.isValidVoiceDurationSec(3665))

        assertEquals(600, ChatMediaUtils.clampVoiceDurationSec(600))
        assertEquals(0, ChatMediaUtils.clampVoiceDurationSec(-5))
        assertEquals("0:05", ChatPolicyUtils.formatDurationMmSs(5))
        assertEquals("2:00", ChatPolicyUtils.formatDurationMmSs(120))
        assertEquals("10:00", ChatPolicyUtils.formatDurationMmSs(600))
        assertEquals("1:01:05", ChatPolicyUtils.formatDurationMmSs(3665))
    }

    @Test
    fun playbackSpeedCyclesCleanlyAndFileSizeUsesWesternDigits() {
        assertEquals(1.5f, ChatMediaUtils.nextPlaybackSpeed(1.0f), 0.01f)
        assertEquals(2.0f, ChatMediaUtils.nextPlaybackSpeed(1.5f), 0.01f)
        assertEquals(1.0f, ChatMediaUtils.nextPlaybackSpeed(2.0f), 0.01f)
        assertEquals("1x", ChatMediaUtils.formatPlaybackSpeedLabel(1.0f))
        assertEquals("1.5x", ChatMediaUtils.formatPlaybackSpeedLabel(1.5f))
        assertEquals("2x", ChatMediaUtils.formatPlaybackSpeedLabel(2.0f))

        assertEquals("512 B", ChatPolicyUtils.formatFileSize(512L))
        assertEquals("2.0 KB", ChatPolicyUtils.formatFileSize(2048L))
        assertEquals("1.50 MB", ChatPolicyUtils.formatFileSize(1_572_864L))
        assertEquals("01012345678", ChatPolicyUtils.patientConversationId("٠١٠١٢٣٤٥٦٧٨"))
    }

    @Test
    fun voiceChunking_splitsUnder500KbBase64AndReassemblesLosslessly() {
        // 1.1 MB synthetic voice payload (~6 minutes at 24 kbps mono)
        val raw = ByteArray(1_100_005) { i -> ((i * 31 + 7) and 0xFF).toByte() }
        val chunks = ChatPolicyUtils.splitBytesToBase64Chunks(raw)
        assertEquals(3, chunks.size)
        chunks.forEach { chunk ->
            assertTrue(chunk.isNotEmpty())
            assertTrue(
                "Chunk exceeded 500 KB base64 ceiling: ${chunk.length}",
                chunk.length <= ChatLimits.MAX_VOICE_CHUNK_BASE64_CHARS
            )
        }
        val rebuilt = ChatPolicyUtils.reassembleBase64Chunks(chunks)
        assertEquals(raw.size, rebuilt.size)
        assertTrue(raw.contentEquals(rebuilt))
    }

    @Test
    fun normalizePhoneKey_unifiesEgyptianFormatsAndArabicDigits() {
        assertEquals("01012345678", ChatPolicyUtils.normalizePhoneKey("01012345678"))
        assertEquals("01012345678", ChatPolicyUtils.normalizePhoneKey("+20 101-234-5678"))
        assertEquals("01012345678", ChatPolicyUtils.normalizePhoneKey("00201012345678"))
        assertEquals("01012345678", ChatPolicyUtils.normalizePhoneKey("+2001012345678"))
        assertEquals("01012345678", ChatPolicyUtils.normalizePhoneKey("٢٠١٠١٢٣٤٥٦٧٨"))
        assertEquals("01012345678", ChatPolicyUtils.normalizePhoneKey("010 1234 5678"))
    }

    @Test
    fun groupConversationsByNormalizedPhone_mergesDuplicatesSumsUnreadAndKeepsTimeOrder() {
        val t1 = com.google.firebase.Timestamp(1_700_000_100L, 0)
        val t2 = com.google.firebase.Timestamp(1_700_000_500L, 0)
        val t3 = com.google.firebase.Timestamp(1_700_000_900L, 0)

        val dupOld = com.example.data.chat.ChatConversation(
            id = "+201012345678",
            patientId = "+201012345678",
            patientName = "Old Name",
            patientPhone = "+20 101-234-5678",
            lastMessage = "Earlier msg",
            lastMessageAt = t1,
            unreadForPharmacist = 2L
        )
        val dupNew = com.example.data.chat.ChatConversation(
            id = "01012345678",
            patientId = "01012345678",
            patientName = "Sara Updated",
            patientPhone = "01012345678",
            lastMessage = "Latest from Sara",
            lastMessageAt = t2,
            unreadForPharmacist = 3L
        )
        val newestRead = com.example.data.chat.ChatConversation(
            id = "01198765432",
            patientId = "01198765432",
            patientName = "Omar",
            patientPhone = "01198765432",
            lastMessage = "Thanks!",
            lastMessageAt = t3,
            unreadForPharmacist = 0L
        )

        val grouped = ChatPolicyUtils.groupConversationsByNormalizedPhone(listOf(dupOld, newestRead, dupNew))
        assertEquals(2, grouped.size)
        // Newest row stays first even when read (unread row does NOT jump above newer read row)
        assertEquals("01198765432", grouped[0].patientPhone)
        assertEquals(0L, grouped[0].unreadForPharmacist)

        val sara = grouped[1]
        assertEquals("01012345678", sara.patientPhone)
        assertEquals("Sara Updated", sara.patientName)
        assertEquals("Latest from Sara", sara.lastMessage)
        assertEquals(5L, sara.unreadForPharmacist)
        assertEquals(setOf("01012345678", "+201012345678"), sara.mergedPatientIds.toSet())
    }

    @Test
    fun waveformDownsampling_produces40NormalizedBarsAndPersistsInPendingQueue() {
        val rawAmps = List(320) { idx -> if (idx % 10 == 0) 28000 else (idx * 73) % 16000 }
        val bars = ChatPolicyUtils.downsampleWaveformAmplitudes(rawAmps, ChatLimits.VOICE_WAVEFORM_BARS)
        assertEquals(ChatLimits.VOICE_WAVEFORM_BARS, bars.size)
        assertTrue(bars.all { it in 10..100 })
        assertTrue(bars.max() >= 95)

        val pending = com.example.data.chat.PendingChatMessage(
            clientMessageId = "v1",
            patientId = "01012345678",
            patientName = "Sara",
            patientPhone = "01012345678",
            senderId = "uid1",
            senderRole = "patient",
            type = "voice",
            localFilePath = "/tmp/a.m4a",
            mimeType = "audio/mp4",
            mediaDurationSec = 14,
            waveform = bars,
            status = "failed",
            createdAtMillis = 1_700_000_000_000L
        )
        val encoded = ChatPolicyUtils.encodePendingQueue(listOf(pending))
        val decoded = ChatPolicyUtils.decodePendingQueue(encoded)
        assertEquals(1, decoded.size)
        assertEquals(bars, decoded[0].waveform)
    }

    @Test
    fun hasValidPhone_detectsPhonesAndRejectsEmailsOrBlank() {
        assertTrue(ChatPolicyUtils.hasValidPhone("01012345678"))
        assertTrue(ChatPolicyUtils.hasValidPhone("+20 10-1234-5678"))
        assertTrue(ChatPolicyUtils.hasValidPhone("٠١٠٠٦٥٩٨٢٥٩"))
        assertFalse(ChatPolicyUtils.hasValidPhone(""))
        assertFalse(ChatPolicyUtils.hasValidPhone("   "))
        assertFalse(ChatPolicyUtils.hasValidPhone("sara@example.com"))
        assertFalse(ChatPolicyUtils.hasValidPhone("12345"))
    }
}
