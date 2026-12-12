package com.example.data.chat

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object ChatMessageType {
    const val TEXT = "text"
    const val IMAGE = "image"
    const val AUDIO = "audio"
    const val VOICE = "voice"
    const val FILE = "file"
    const val PRESCRIPTION = "prescription"

    fun isVoice(type: String): Boolean = type == VOICE || type == AUDIO
}

object ChatMessageStatus {
    const val SENDING = "sending"
    const val SENT = "sent"
    const val READ = "read"
    const val FAILED = "failed"
}

object ChatConversationStatus {
    const val OPEN = "open"
    const val RESOLVED = "resolved"
}

object ChatSenderRole {
    const val PATIENT = "patient"
    const val PHARMACIST = "pharmacist"
}

object ChatLimits {
    const val MAX_MESSAGE_LENGTH = 2000
    const val MAX_FILE_BYTES: Long = 15L * 1024L * 1024L // 15 MB for files & images (Supabase chat-attachments limit)
    const val MAX_MEDIA_BYTES: Long = MAX_FILE_BYTES
    const val VOICE_CHUNK_RAW_BYTES: Int = 360 * 1024 // 368,640 raw bytes (divisible by 3) -> 480 KB base64 (< 500 KB)
    const val MAX_VOICE_CHUNK_BASE64_CHARS: Int = 500 * 1024 // 500 KB max base64 per chunk doc
    const val VOICE_WAVEFORM_BARS: Int = 40
    const val PAGE_SIZE = 30
    const val MAX_MESSAGES_PER_MINUTE = 20
    const val MAX_IMAGE_EDGE_PX = 1280
    const val TARGET_IMAGE_BYTES = 300 * 1024
    const val MAX_REPLY_TEXT_LENGTH = 240
    const val MAX_REPLY_SENDER_NAME_LENGTH = 120
}

data class ChatReplyReference(
    val messageId: String,
    val senderRole: String,
    val senderName: String,
    val previewText: String,
    val type: String
)

@Keep
@IgnoreExtraProperties
data class ChatConversation(
    @DocumentId val id: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val patientPhone: String = "",
    val lastMessage: String = "",
    val lastMessageType: String = ChatMessageType.TEXT,
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val unreadForPharmacist: Long = 0L,
    val unreadForPatient: Long = 0L,
    val status: String = ChatConversationStatus.OPEN,
    @get:Exclude val mergedPatientIds: List<String> = emptyList()
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "patientId" to patientId,
        "patientName" to patientName,
        "patientPhone" to patientPhone,
        "lastMessage" to lastMessage,
        "lastMessageType" to lastMessageType,
        "lastMessageAt" to FieldValue.serverTimestamp(),
        "unreadForPharmacist" to unreadForPharmacist,
        "unreadForPatient" to unreadForPatient,
        "status" to status
    )
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderRole: String = ChatSenderRole.PATIENT,
    val type: String = ChatMessageType.TEXT,
    val text: String? = null,
    val caption: String? = null,
    val mediaUrl: String? = null,
    val mediaDuration: Long? = null,
    val mediaName: String? = null,
    val mediaSize: Long? = null,
    val mediaMimeType: String? = null,
    val chunkCount: Int? = null,
    val waveform: List<Int>? = null,
    val prescriptionId: String? = null,
    val prescriptionStatus: String? = null,
    val thumbnailBase64: String? = null,
    val replyToMessageId: String? = null,
    val replyToSenderRole: String? = null,
    val replyToSenderName: String? = null,
    val replyToText: String? = null,
    val replyToType: String? = null,
    val deleted: Boolean = false,
    val deletedAt: Timestamp? = null,
    val status: String = ChatMessageStatus.SENT,
    val repliedBy: String? = null,
    val repliedByName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "senderId" to senderId,
        "senderRole" to senderRole,
        "type" to type,
        "text" to text,
        "caption" to caption,
        "mediaUrl" to mediaUrl,
        "mediaDuration" to mediaDuration,
        "mediaName" to mediaName,
        "mediaSize" to mediaSize,
        "mediaMimeType" to mediaMimeType,
        "chunkCount" to chunkCount,
        "waveform" to waveform?.takeIf { it.isNotEmpty() },
        "prescriptionId" to prescriptionId?.takeIf { it.isNotBlank() },
        "prescriptionStatus" to prescriptionStatus?.takeIf { it.isNotBlank() },
        "thumbnailBase64" to thumbnailBase64?.takeIf { it.isNotBlank() },
        "replyToMessageId" to replyToMessageId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
        "replyToSenderRole" to replyToSenderRole?.takeIf {
            it == ChatSenderRole.PATIENT || it == ChatSenderRole.PHARMACIST
        },
        "replyToSenderName" to replyToSenderName?.trim()?.take(ChatLimits.MAX_REPLY_SENDER_NAME_LENGTH)?.takeIf { it.isNotEmpty() },
        "replyToText" to replyToText?.trim()?.take(ChatLimits.MAX_REPLY_TEXT_LENGTH)?.takeIf { it.isNotEmpty() },
        "replyToType" to replyToType?.takeIf { it.isNotBlank() },
        "status" to status,
        "repliedBy" to repliedBy?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
        "repliedByName" to repliedByName?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
        "createdAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

data class PendingChatMessage(
    val clientMessageId: String,
    val patientId: String,
    val patientName: String,
    val patientPhone: String,
    val senderId: String,
    val senderRole: String,
    val type: String = ChatMessageType.TEXT,
    val text: String? = null,
    val caption: String? = null,
    val localFilePath: String? = null,
    val mimeType: String? = null,
    val mediaDurationSec: Int? = null,
    val mediaName: String? = null,
    val mediaSize: Long? = null,
    val waveform: List<Int>? = null,
    val prescriptionId: String? = null,
    val prescriptionStatus: String? = null,
    val thumbnailBase64: String? = null,
    val replyToMessageId: String? = null,
    val replyToSenderRole: String? = null,
    val replyToSenderName: String? = null,
    val replyToText: String? = null,
    val replyToType: String? = null,
    val status: String = ChatMessageStatus.SENDING,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val uploadProgress: Float = 0f,
    val errorReason: String? = null,
    val repliedBy: String? = null,
    val repliedByName: String? = null
)

