package com.example

import com.example.data.chat.ChatLimits
import com.example.data.chat.ChatMessage
import com.example.data.chat.ChatMessageStatus
import com.example.data.chat.ChatMessageType
import com.example.data.chat.ChatPolicyUtils
import com.example.data.chat.ChatRateLimiter
import com.example.data.chat.ChatSenderRole
import com.example.data.chat.PendingChatMessage
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ChatPhase4LogicTest {
    @Test
    fun rateLimiter_blocks21stMessageWithinOneMinute_andAllowsAfterWindow() {
        val limiter = ChatRateLimiter(maxMessagesPerWindow = 20, windowMillis = 60_000L)
        val baseTime = 1_700_000_000_000L
        repeat(20) { idx ->
            assertTrue("Message ${idx + 1} should be allowed", limiter.tryAcquire(baseTime + idx * 1000L))
        }
        assertFalse("21st message inside 60s must be rejected", limiter.tryAcquire(baseTime + 30_000L))
        assertTrue("Message after 60s window expires must be allowed", limiter.tryAcquire(baseTime + 61_000L))
    }

    @Test
    fun textValidation_rejectsBlankAndOver2000Chars() {
        assertNull(ChatPolicyUtils.validateTextMessage("   "))
        assertNull(ChatPolicyUtils.validateTextMessage("a".repeat(ChatLimits.MAX_MESSAGE_LENGTH + 1)))
        assertEquals("Hello", ChatPolicyUtils.validateTextMessage("  Hello  "))
        assertNotNull(ChatPolicyUtils.validateTextMessage("a".repeat(ChatLimits.MAX_MESSAGE_LENGTH)))
    }

    @Test
    fun offlineQueueCodecAndMerge_preventsDuplicatesOnReconnect() {
        val pending1 = PendingChatMessage(
            clientMessageId = "client_id_1",
            patientId = "pat_1",
            patientName = "Sara",
            patientPhone = "01012345678",
            senderId = "pat_1",
            senderRole = ChatSenderRole.PATIENT,
            type = ChatMessageType.TEXT,
            text = "First offline message",
            status = ChatMessageStatus.SENDING,
            createdAtMillis = 1_700_000_001_000L
        )
        val pending2 = pending1.copy(
            clientMessageId = "client_id_2",
            text = "Second offline message",
            status = ChatMessageStatus.FAILED,
            createdAtMillis = 1_700_000_002_000L
        )

        val encoded = ChatPolicyUtils.encodePendingQueue(listOf(pending1, pending2))
        val decoded = ChatPolicyUtils.decodePendingQueue(encoded)
        assertEquals(2, decoded.size)
        assertEquals("client_id_1", decoded[0].clientMessageId)

        // Simulate client_id_1 now confirmed in Firestore remote snapshot
        val remote = listOf(
            ChatMessage(
                id = "client_id_1",
                senderId = "pat_1",
                senderRole = ChatSenderRole.PATIENT,
                type = ChatMessageType.TEXT,
                text = "First offline message",
                status = ChatMessageStatus.SENT,
                createdAt = Timestamp(Date(1_700_000_001_000L))
            )
        )
        val merged = ChatPolicyUtils.mergeWithoutDuplicates(remote, decoded, "pat_1")
        assertEquals(2, merged.size)
        assertEquals(1, merged.count { it.id == "client_id_1" })
        assertFalse(merged.first { it.id == "client_id_1" }.isLocalPending)
        assertTrue(merged.first { it.id == "client_id_2" }.isLocalPending)
    }

    @Test
    fun dateSeparators_formatTodayYesterdayAndOlderInWesternDigits() {
        val now = 1_730_000_000_000L
        val yesterday = now - 86_400_000L
        val older = now - 86_400_000L * 5
        assertEquals("Today", ChatPolicyUtils.formatDateSeparator(now, "Today", "Yesterday", now))
        assertEquals("Yesterday", ChatPolicyUtils.formatDateSeparator(yesterday, "Today", "Yesterday", now))
        val olderLabel = ChatPolicyUtils.formatDateSeparator(older, "Today", "Yesterday", now)
        assertTrue(olderLabel.matches(Regex("\\d{2}/\\d{2}/\\d{4}")))
    }
}
