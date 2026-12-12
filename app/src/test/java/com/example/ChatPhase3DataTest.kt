package com.example

import com.example.data.chat.ChatConversation
import com.example.data.chat.ChatConversationStatus
import com.example.data.chat.ChatLimits
import com.example.data.chat.ChatMessage
import com.example.data.chat.ChatMessageStatus
import com.example.data.chat.ChatMessageType
import com.example.data.chat.ChatSenderRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatPhase3DataTest {
    @Test
    fun conversationDefaultsAndCreateMap_matchSecurityRulesSchema() {
        val conv = ChatConversation(
            id = "uid_patient_1",
            patientId = "uid_patient_1",
            patientName = "Sara Ahmed",
            patientPhone = "01012345678",
            lastMessage = "",
            lastMessageType = ChatMessageType.TEXT
        )
        val map = conv.toCreateMap()
        assertEquals(
            setOf(
                "patientId",
                "patientName",
                "patientPhone",
                "lastMessage",
                "lastMessageType",
                "lastMessageAt",
                "unreadForPharmacist",
                "unreadForPatient",
                "status"
            ),
            map.keys
        )
        assertFalse(map.containsKey("id"))
        assertEquals(ChatConversationStatus.OPEN, map["status"])
        assertEquals(0L, map["unreadForPharmacist"])
        assertEquals(0L, map["unreadForPatient"])
    }

    @Test
    fun messageCreateMap_excludesNullOptionalKeysAndDocumentId() {
        val textMsg = ChatMessage(
            id = "msg_123",
            senderId = "uid_patient_1",
            senderRole = ChatSenderRole.PATIENT,
            type = ChatMessageType.TEXT,
            text = "Hello pharmacist",
            status = ChatMessageStatus.SENT
        )
        val textMap = textMsg.toCreateMap()
        assertFalse(textMap.containsKey("id"))
        assertFalse(textMap.containsKey("caption"))
        assertFalse(textMap.containsKey("mediaUrl"))
        assertFalse(textMap.containsKey("mediaDuration"))
        assertTrue(textMap.containsKey("createdAt"))
        assertEquals("Hello pharmacist", textMap["text"])

        val audioMsg = ChatMessage(
            id = "msg_audio_1",
            senderId = "uid_patient_1",
            senderRole = ChatSenderRole.PATIENT,
            type = ChatMessageType.AUDIO,
            mediaUrl = "https://example.com/audio.m4a",
            mediaDuration = 420L,
            status = ChatMessageStatus.SENT
        )
        val audioMap = audioMsg.toCreateMap()
        assertFalse(audioMap.containsKey("text"))
        assertFalse(audioMap.containsKey("caption"))
        assertEquals(420L, audioMap["mediaDuration"])

        val fileMsg = ChatMessage(
            id = "msg_file_1",
            senderId = "uid_patient_1",
            senderRole = ChatSenderRole.PATIENT,
            type = ChatMessageType.FILE,
            mediaUrl = "https://example.com/lab_report.pdf",
            mediaName = "lab_report.pdf",
            mediaSize = 2_450_000L,
            mediaMimeType = "application/pdf",
            status = ChatMessageStatus.SENT
        )
        val fileMap = fileMsg.toCreateMap()
        assertEquals(ChatMessageType.FILE, fileMap["type"])
        assertEquals("lab_report.pdf", fileMap["mediaName"])
        assertEquals(2_450_000L, fileMap["mediaSize"])
        assertEquals("application/pdf", fileMap["mediaMimeType"])
        assertFalse(fileMap.containsKey("text"))
        assertFalse(fileMap.containsKey("mediaDuration"))
    }

    @Test
    fun noArgConstructors_andLimits_areConfiguredCorrectly() {
        val emptyConv = ChatConversation()
        val emptyMsg = ChatMessage()
        assertEquals("", emptyConv.patientId)
        assertNull(emptyConv.lastMessageAt)
        assertNull(emptyMsg.createdAt)
        assertEquals(2000, ChatLimits.MAX_MESSAGE_LENGTH)
        assertEquals(50L * 1024L * 1024L, ChatLimits.MAX_FILE_BYTES)
        assertEquals(50L * 1024L * 1024L, ChatLimits.MAX_MEDIA_BYTES)
        assertEquals(30, ChatLimits.PAGE_SIZE)
    }
}
