package com.example.data.repository

import android.content.Context
import android.util.Log
import android.webkit.MimeTypeMap
import com.example.R
import com.example.config.PharmacyConfig
import com.example.data.chat.ChatConversation
import com.example.data.chat.ChatConversationStatus
import com.example.data.chat.ChatLimits
import com.example.data.chat.ChatMessage
import com.example.data.chat.ChatMessageStatus
import com.example.data.chat.ChatMessageType
import com.example.data.chat.ChatPolicyUtils
import com.example.data.chat.ChatReplyReference
import com.example.data.chat.ChatSenderRole
import com.example.util.BookingDateTimeUtils
import com.example.util.ChatFileTooLargeException
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownHostException
import java.util.UUID

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("isAnonymous", currentUser?.isAnonymous)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class ChatStorageNotProvisionedException(
    val bucket: String,
    val httpStatusCode: Int = 404,
    val supabaseMessage: String = "",
    cause: Throwable? = null
) : IllegalStateException(
    "Supabase Storage bucket '$bucket' is not available (HTTP $httpStatusCode${if (supabaseMessage.isNotBlank()) ": $supabaseMessage" else ""}).",
    cause
)

class ChatStoragePermissionDeniedException(
    val httpStatusCode: Int = 403,
    val supabaseMessage: String = "",
    cause: Throwable? = null
) : IllegalStateException(
    "Supabase Storage upload blocked by permissions/RLS (HTTP $httpStatusCode${if (supabaseMessage.isNotBlank()) ": $supabaseMessage" else ""}).",
    cause
)

class ChatStorageClientRejectedException(
    val httpStatusCode: Int,
    val supabaseMessage: String = "",
    cause: Throwable? = null
) : IllegalStateException(
    "Supabase Storage rejected upload (HTTP $httpStatusCode${if (supabaseMessage.isNotBlank()) ": $supabaseMessage" else ""}).",
    cause
)

class ChatStorageTemporaryException(
    val httpStatusCode: Int,
    val supabaseMessage: String = "",
    cause: Throwable? = null
) : IOException(
    "Temporary Supabase Storage error (HTTP $httpStatusCode${if (supabaseMessage.isNotBlank()) ": $supabaseMessage" else ""}).",
    cause
)

class ChatVoiceSendException(
    val errorCode: String,
    message: String?,
    cause: Throwable? = null
) : IllegalStateException(message ?: "Voice message failed ($errorCode)", cause)

fun extractFirestoreErrorCode(throwable: Throwable): String {
    val causes = generateSequence(throwable) { it.cause }.toList()
    val fsErr = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    if (fsErr != null) {
        return when (fsErr.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> "permission-denied"
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED -> "resource-exhausted"
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "offline"
            FirebaseFirestoreException.Code.UNAUTHENTICATED -> "unauthenticated"
            FirebaseFirestoreException.Code.INVALID_ARGUMENT -> {
                val msg = fsErr.message?.lowercase().orEmpty()
                if (msg.contains("1048576") || msg.contains("size") || msg.contains("too large") || msg.contains("maximum")) {
                    "document-too-large"
                } else {
                    "invalid-argument"
                }
            }
            else -> fsErr.code.name.lowercase().replace('_', '-')
        }
    }
    if (causes.any { it is UnknownHostException || it is IOException }) {
        val msg = throwable.message?.lowercase().orEmpty()
        return if (msg.contains("file") || msg.contains("no such")) "file-missing" else "offline"
    }
    val msg = throwable.message?.lowercase().orEmpty()
    return when {
        msg.contains("permission") -> "permission-denied"
        msg.contains("offline") || msg.contains("network") || msg.contains("timeout") -> "offline"
        msg.contains("quota") || msg.contains("exhausted") -> "resource-exhausted"
        msg.contains("too large") || msg.contains("1048576") -> "document-too-large"
        msg.contains("auth") || msg.contains("sign") -> "unauthenticated"
        else -> "unknown"
    }
}

private const val SUPABASE_CHAT_BUCKET = "chat-attachments"

class ChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun sessionsCollection() = db.collection("chatSessions")

    private fun chatsCollection() = db.collection("chats")

    private fun conversationRef(patientId: String) = chatsCollection().document(patientId)

    private fun messagesCollection(patientId: String) =
        conversationRef(patientId).collection("messages")

    private fun voiceChunksCollection(patientId: String, messageId: String) =
        messagesCollection(patientId).document(messageId).collection("chunks")

    private fun requireSignedInUid(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Chat background session is not initialized.")
    }

    /**
     * Silently authenticates via Firebase Anonymous Auth (no UI, no Google Sign-In)
     * and binds the anonymous UID to the logged-in Dawak account phone/role in /chatSessions/{uid}.
     */
    suspend fun ensureAnonymousSession(
        phone: String,
        name: String
    ): Result<String> {
        val normalizedPhone = ChatPolicyUtils.patientConversationId(phone)
        if (normalizedPhone.length < 3) {
            return Result.failure(IllegalArgumentException("Invalid account identifier"))
        }
        return try {
            val uid = auth.currentUser?.uid ?: run {
                val res = auth.signInAnonymously().await()
                res.user?.uid ?: throw IllegalStateException("Anonymous sign-in returned null user")
            }
            val safeName = name.trim().ifBlank { "Patient" }.take(120)
            val currentEmail = auth.currentUser?.email.orEmpty()
            val isStaffAuth = currentEmail.endsWith("@staff.dawak.app", ignoreCase = true)
            val role = if (isStaffAuth || normalizedPhone == PharmacyConfig.OWNER_PHONE) {
                ChatSenderRole.PHARMACIST
            } else {
                ChatSenderRole.PATIENT
            }
            val payload = mapOf(
                "uid" to uid,
                "phone" to normalizedPhone,
                "name" to safeName,
                "role" to role,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            sessionsCollection().document(uid).set(payload).await()
            Result.success(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chatSessions/${auth.currentUser?.uid ?: "anon"}")
            Result.failure(e)
        }
    }

    suspend fun getOrCreateConversation(
        patientId: String,
        patientName: String,
        patientPhone: String
    ): Result<ChatConversation> {
        val docPath = "chats/$patientId"
        return try {
            requireSignedInUid()
            require(patientId.isNotBlank()) { "patientId cannot be blank" }
            val ref = conversationRef(patientId)
            val snap = ref.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    ChatConversation::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: ChatConversation(id = patientId, patientId = patientId)
                Result.success(existing)
            } else {
                val safeName = patientName.trim().ifBlank { "Patient" }.take(120)
                val safePhone = BookingDateTimeUtils.normalizeWesternDigits(patientPhone.trim()).take(40)
                val conversation = ChatConversation(
                    id = patientId,
                    patientId = patientId,
                    patientName = safeName,
                    patientPhone = safePhone,
                    lastMessage = "",
                    lastMessageType = ChatMessageType.TEXT,
                    unreadForPharmacist = 0L,
                    unreadForPatient = 0L,
                    status = ChatConversationStatus.OPEN
                )
                ref.set(conversation.toCreateMap()).await()
                Result.success(conversation.copy(lastMessageAt = Timestamp.now()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeConversation(patientId: String): Flow<ChatConversation?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || patientId.isBlank()) {
            emit(null)
            return@flow
        }
        val docPath = "chats/$patientId"
        emitAll(
            conversationRef(patientId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        ChatConversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docPath)
                    }
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    fun observeAllConversations(limitCount: Long = 100L): Flow<List<ChatConversation>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "chats"
        emitAll(
            chatsCollection()
                .orderBy("lastMessageAt", Query.Direction.DESCENDING)
                .limit(limitCount)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatConversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    fun observeMessages(
        patientId: String,
        limitCount: Int = ChatLimits.PAGE_SIZE
    ): Flow<List<ChatMessage>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || patientId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "chats/$patientId/messages"
        emitAll(
            messagesCollection(patientId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limitCount.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).reversed()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    /**
     * Merges live message streams across multiple conversation document IDs belonging to the same
     * normalized patient phone number into a single deduplicated chronological timeline.
     */
    fun observeMessagesForPatientIds(
        patientIds: List<String>,
        limitCount: Int = ChatLimits.PAGE_SIZE
    ): Flow<List<ChatMessage>> {
        val cleanIds = patientIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return flowOf(emptyList())
        if (cleanIds.size == 1) return observeMessages(cleanIds.first(), limitCount)
        val flows = cleanIds.map { id ->
            observeMessages(id, limitCount).catch { emit(emptyList()) }
        }
        return combine(flows) { arrays ->
            val seen = LinkedHashMap<String, ChatMessage>()
            for (list in arrays) {
                for (msg in list) {
                    val key = msg.id.ifBlank { "${msg.senderId}_${msg.createdAt?.seconds}_${msg.createdAt?.nanoseconds}" }
                    if (!seen.containsKey(key)) {
                        seen[key] = msg
                    }
                }
            }
            seen.values.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        }.flowOn(Dispatchers.Default)
    }

    suspend fun loadOlderMessages(
        patientId: String,
        beforeTimestamp: Timestamp,
        limitCount: Int = ChatLimits.PAGE_SIZE
    ): Result<List<ChatMessage>> {
        val path = "chats/$patientId/messages"
        return try {
            requireSignedInUid()
            val snapshot = messagesCollection(patientId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .whereLessThan("createdAt", beforeTimestamp)
                .limit(limitCount.toLong())
                .get()
                .await()
            val older = snapshot.toObjects(
                ChatMessage::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).reversed()
            Result.success(older)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun sendTextMessage(
        patientId: String,
        patientName: String,
        patientPhone: String,
        senderId: String,
        senderRole: String,
        text: String,
        clientMessageId: String? = null,
        replyTo: ChatReplyReference? = null,
        repliedBy: String? = null,
        repliedByName: String? = null
    ): Result<String> {
        val trimmed = text.trim()
        val msgId = clientMessageId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val path = "chats/$patientId/messages/$msgId"
        return try {
            val uid = requireSignedInUid()
            require(senderId == uid) { "Sender ID mismatch" }
            require(trimmed.isNotEmpty()) { "Message cannot be empty" }
            require(trimmed.length <= ChatLimits.MAX_MESSAGE_LENGTH) {
                "Message exceeds ${ChatLimits.MAX_MESSAGE_LENGTH} characters"
            }
            require(senderRole == ChatSenderRole.PATIENT || senderRole == ChatSenderRole.PHARMACIST) {
                "Invalid sender role"
            }

            if (senderRole == ChatSenderRole.PATIENT) {
                getOrCreateConversation(patientId, patientName, patientPhone).getOrThrow()
            }

            val message = ChatMessage(
                id = msgId,
                senderId = senderId,
                senderRole = senderRole,
                type = ChatMessageType.TEXT,
                text = trimmed,
                replyToMessageId = replyTo?.messageId?.takeIf { it.isNotBlank() },
                replyToSenderRole = replyTo?.senderRole?.takeIf { it.isNotBlank() },
                replyToSenderName = replyTo?.senderName?.takeIf { it.isNotBlank() },
                replyToText = replyTo?.previewText?.takeIf { it.isNotBlank() },
                replyToType = replyTo?.type?.takeIf { it.isNotBlank() },
                status = ChatMessageStatus.SENT,
                repliedBy = repliedBy?.takeIf { it.isNotBlank() },
                repliedByName = repliedByName?.takeIf { it.isNotBlank() }
            )
            messagesCollection(patientId).document(msgId).set(message.toCreateMap()).await()

            val updatePayload = mutableMapOf<String, Any>(
                "lastMessage" to trimmed.take(200),
                "lastMessageType" to ChatMessageType.TEXT,
                "lastMessageAt" to FieldValue.serverTimestamp()
            )
            if (senderRole == ChatSenderRole.PATIENT) {
                updatePayload["unreadForPharmacist"] = FieldValue.increment(1L)
                updatePayload["status"] = ChatConversationStatus.OPEN
            } else {
                updatePayload["unreadForPatient"] = FieldValue.increment(1L)
            }
            conversationRef(patientId).update(updatePayload).await()
            Result.success(msgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Streams local chat images and files (up to 15 MB) directly to Supabase Storage:
     *   POST ${SUPABASE_URL}/storage/v1/object/chat-attachments/{chatId}/{uuid}.{ext}
     * Reports real upload progress while streaming and returns the public URL:
     *   ${SUPABASE_URL}/storage/v1/object/public/chat-attachments/{chatId}/{uuid}.{ext}
     * Voice notes remain on Firestore chunks (see sendChunkedVoiceMessage).
     */
    suspend fun uploadMediaFile(
        patientId: String,
        file: File,
        mimeType: String,
        mediaType: String,
        originalFileName: String? = null,
        onProgress: (Float) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            requireSignedInUid()
            require(patientId.isNotBlank()) { "patientId cannot be blank" }
            require(file.exists()) { "Local media file does not exist" }
            require(mediaType == ChatMessageType.IMAGE || mediaType == ChatMessageType.FILE) {
                "Supabase Storage upload only supports chat images and files (got: $mediaType)"
            }
            if (mediaType == ChatMessageType.IMAGE) {
                require(mimeType.startsWith("image/")) { "Invalid image MIME type" }
            }

            val fileSize = file.length()
            if (fileSize <= 0L) {
                throw IllegalArgumentException("Selected file is empty")
            }
            if (fileSize > ChatLimits.MAX_FILE_BYTES) {
                throw ChatFileTooLargeException()
            }

            val baseUrl = PharmacyConfig.SUPABASE_URL.trim().removeSuffix("/").let { raw ->
                if (raw.startsWith("http://")) "https://" + raw.removePrefix("http://") else raw
            }
            val apiKey = PharmacyConfig.SUPABASE_ANON_KEY.trim()
            if (baseUrl.isBlank() || apiKey.isBlank()) {
                throw ChatStorageNotProvisionedException(SUPABASE_CHAT_BUCKET, 404, "Missing Supabase configuration")
            }
            // Security guard: client must ONLY ever use an anon/publishable key, never a secret/service_role key
            if (apiKey.startsWith("sb_secret_")) {
                Log.e("ChatSupabaseUpload", "Blocked upload attempt: non-public key detected in client config")
                throw ChatStoragePermissionDeniedException(403, "Invalid client API key type")
            }

            val safeChatId = patientId.trim()
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .trim('_')
                .take(80)
                .ifBlank { "chat" }

            val ext = if (mediaType == ChatMessageType.IMAGE) {
                "jpg"
            } else {
                originalFileName
                    ?.substringAfterLast('.', "")
                    ?.lowercase()
                    ?.filter { it.isLetterOrDigit() }
                    ?.take(10)
                    ?.takeIf { it.isNotBlank() }
                    ?: file.extension.lowercase().filter { it.isLetterOrDigit() }.take(10).ifBlank { "bin" }
            }

            val objectPath = "$safeChatId/${UUID.randomUUID()}.$ext"
            val uploadUrl = "$baseUrl/storage/v1/object/$SUPABASE_CHAT_BUCKET/$objectPath"
            val publicUrl = "$baseUrl/storage/v1/object/public/$SUPABASE_CHAT_BUCKET/$objectPath"
            val cleanedMime = mimeType.trim()
            val contentType = when {
                mediaType == ChatMessageType.IMAGE -> "image/jpeg"
                cleanedMime.isNotBlank() && cleanedMime != "application/octet-stream" -> cleanedMime
                else -> MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(ext)
                    ?.takeIf { it.isNotBlank() }
                    ?: "application/octet-stream"
            }

            Log.d(
                "ChatPhotoSend",
                "[Step 4.1.1] Supabase POST -> $uploadUrl (mediaType=$mediaType, contentType=$contentType, size=$fileSize bytes)"
            )

            conn = (URL(uploadUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                doInput = true
                useCaches = false
                connectTimeout = 20_000
                readTimeout = 60_000
                setFixedLengthStreamingMode(fileSize)
                // Always send the anon/publishable key in `apikey`. Only include `Authorization: Bearer`
                // if the key is a legacy 3-part JWT; never put sb_publishable_... in Authorization.
                setRequestProperty("apikey", apiKey)
                if (apiKey.count { it == '.' } == 2) {
                    setRequestProperty("Authorization", "Bearer $apiKey")
                }
                setRequestProperty("Content-Type", contentType)
                setRequestProperty("x-upsert", "false")
            }

            onProgress(0.02f)
            var bytesSent = 0L
            var lastReportedProgress = 0.02f
            val buffer = ByteArray(16 * 1024)

            FileInputStream(file).use { input ->
                conn.outputStream.use { output ->
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        bytesSent += read
                        val progress = (bytesSent.toFloat() / fileSize.toFloat()).coerceIn(0.02f, 0.95f)
                        if (progress - lastReportedProgress >= 0.02f || bytesSent >= fileSize) {
                            lastReportedProgress = progress
                            onProgress(progress)
                        }
                    }
                    output.flush()
                }
            }

            coroutineContext.ensureActive()
            val statusCode = conn.responseCode
            if (statusCode in 200..299) {
                runCatching { conn.inputStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } }
                onProgress(1f)
                Result.success(publicUrl)
            } else {
                val errBody = runCatching {
                    conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull().orEmpty()
                val (parsedError, parsedMessage) = parseSupabaseStorageError(errBody, conn.responseMessage.orEmpty())
                val combinedLower = "$parsedError $parsedMessage $errBody".lowercase()
                Log.e(
                    "ChatSupabaseUpload",
                    "Supabase Storage upload failed [HTTP $statusCode] bucket=$SUPABASE_CHAT_BUCKET path=$objectPath " +
                        "contentType=$contentType size=$fileSize | error=$parsedError | message=$parsedMessage | raw=$errBody"
                )
                val cause = IOException("HTTP $statusCode ($parsedError): $parsedMessage")
                when {
                    statusCode == 413 ||
                        combinedLower.contains("exceeded the maximum allowed size") ||
                        combinedLower.contains("payload too large") ->
                        throw ChatFileTooLargeException()
                    statusCode == 401 ||
                        statusCode == 403 ||
                        combinedLower.contains("row-level security") ||
                        combinedLower.contains("violates row-level security") ||
                        combinedLower.contains("unauthorized") ||
                        combinedLower.contains("permission denied") ->
                        throw ChatStoragePermissionDeniedException(statusCode, parsedMessage, cause)
                    statusCode == 404 || combinedLower.contains("bucket not found") ->
                        throw ChatStorageNotProvisionedException(SUPABASE_CHAT_BUCKET, statusCode, parsedMessage, cause)
                    statusCode == 408 || statusCode == 429 || statusCode in 500..599 ->
                        throw ChatStorageTemporaryException(statusCode, parsedMessage, cause)
                    statusCode in 400..499 ->
                        throw ChatStorageClientRejectedException(statusCode, parsedMessage, cause)
                    else ->
                        throw ChatStorageTemporaryException(statusCode, parsedMessage, cause)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ChatFileTooLargeException) {
            Log.e("ChatSupabaseUpload", "Upload blocked (>15 MB limit) for chats/$patientId: ${e.message}")
            Result.failure(e)
        } catch (e: ChatStorageNotProvisionedException) {
            Log.e("ChatSupabaseUpload", "Upload failed [bucket unavailable HTTP ${e.httpStatusCode}] for chats/$patientId: ${e.supabaseMessage}")
            Result.failure(e)
        } catch (e: ChatStoragePermissionDeniedException) {
            Log.e("ChatSupabaseUpload", "Upload blocked [RLS/permission HTTP ${e.httpStatusCode}] for chats/$patientId: ${e.supabaseMessage}")
            Result.failure(e)
        } catch (e: ChatStorageClientRejectedException) {
            Log.e("ChatSupabaseUpload", "Upload rejected [client HTTP ${e.httpStatusCode}] for chats/$patientId: ${e.supabaseMessage}")
            Result.failure(e)
        } catch (e: ChatStorageTemporaryException) {
            Log.e("ChatSupabaseUpload", "Upload temporary failure [HTTP ${e.httpStatusCode}] for chats/$patientId: ${e.supabaseMessage}")
            Result.failure(e)
        } catch (e: Exception) {
            Log.e("ChatSupabaseUpload", "Upload network/IO error for chats/$patientId: ${e.javaClass.simpleName}: ${e.message}", e)
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseSupabaseStorageError(rawBody: String, fallbackReason: String): Pair<String, String> {
        val trimmed = rawBody.trim()
        if (trimmed.startsWith("{")) {
            val parsed = runCatching {
                val json = JSONObject(trimmed)
                val err = json.optString("error").trim()
                val msg = json.optString("message").trim()
                    .ifBlank { json.optString("msg").trim() }
                    .ifBlank { err }
                Pair(err.ifBlank { "storage_error" }, msg.ifBlank { fallbackReason })
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return Pair(fallbackReason.ifBlank { "storage_error" }, trimmed.ifBlank { fallbackReason })
    }

    /**
     * Uploads a voice recording directly to Firestore in <= 500 KB base64 chunks under:
     *   chats/{patientId}/messages/{msgId}/chunks/{index}
     * Does NOT use Firebase Storage (works on Firebase Spark free plan).
     * Creates the main message document with status = "sending" first, writes all chunks,
     * and sets status = "sent" ONLY after every chunk has succeeded.
     */
    suspend fun sendChunkedVoiceMessage(
        patientId: String,
        patientName: String,
        patientPhone: String,
        senderRole: String,
        file: File,
        durationSec: Int,
        mimeType: String,
        previewLabel: String,
        waveform: List<Int>? = null,
        clientMessageId: String? = null,
        replyTo: ChatReplyReference? = null,
        repliedBy: String? = null,
        repliedByName: String? = null,
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        val msgId = clientMessageId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val msgPath = "chats/$patientId/messages/$msgId"
        return try {
            require(patientId.isNotBlank()) { "patientId cannot be blank" }
            require(file.exists() && file.length() > 0L) { "Local voice file missing or empty" }
            require(senderRole == ChatSenderRole.PATIENT || senderRole == ChatSenderRole.PHARMACIST) {
                "Invalid sender role"
            }

            // Ensure Firebase Auth is signed in silently (anonymous auth) and session doc exists BEFORE writing
            val sessionPhone = if (senderRole == ChatSenderRole.PHARMACIST) {
                PharmacyConfig.OWNER_PHONE
            } else {
                patientId
            }
            val sessionName = if (senderRole == ChatSenderRole.PHARMACIST) {
                PharmacyConfig.PHARMACY_NAME_EN
            } else {
                patientName
            }
            val uid = auth.currentUser?.uid ?: ensureAnonymousSession(sessionPhone, sessionName).getOrThrow()

            if (senderRole == ChatSenderRole.PATIENT) {
                getOrCreateConversation(patientId, patientName, patientPhone).getOrThrow()
            }

            val fileSize = file.length()
            val rawChunkSize = ChatLimits.VOICE_CHUNK_RAW_BYTES
            val totalChunks = ((fileSize + rawChunkSize - 1L) / rawChunkSize).toInt().coerceAtLeast(1)
            val safeMime = mimeType.trim().ifBlank { "audio/mp4" }.take(128)
            val safeDuration = durationSec.coerceAtLeast(1).toLong()
            val safeWaveform = waveform
                ?.takeIf { it.isNotEmpty() }
                ?.take(64)
                ?.map { it.coerceIn(6, 100) }

            onProgress(0.05f)

            // 1. Write main message document with status = "sending" (no base64 data inside main doc)
            val msgRef = messagesCollection(patientId).document(msgId)
            val initialMsg = ChatMessage(
                id = msgId,
                senderId = uid,
                senderRole = senderRole,
                type = ChatMessageType.VOICE,
                mediaDuration = safeDuration,
                mediaMimeType = safeMime,
                mediaSize = fileSize,
                chunkCount = totalChunks,
                waveform = safeWaveform,
                replyToMessageId = replyTo?.messageId?.takeIf { it.isNotBlank() },
                replyToSenderRole = replyTo?.senderRole?.takeIf { it.isNotBlank() },
                replyToSenderName = replyTo?.senderName?.takeIf { it.isNotBlank() },
                replyToText = replyTo?.previewText?.takeIf { it.isNotBlank() },
                replyToType = replyTo?.type?.takeIf { it.isNotBlank() },
                status = ChatMessageStatus.SENDING,
                repliedBy = repliedBy?.takeIf { it.isNotBlank() },
                repliedByName = repliedByName?.takeIf { it.isNotBlank() }
            )
            msgRef.set(initialMsg.toCreateMap()).await()

            // 2. Stream local recording slice-by-slice and write each <= 500 KB base64 chunk to chunks/{index}
            val chunksRef = voiceChunksCollection(patientId, msgId)
            val buffer = ByteArray(rawChunkSize)
            var chunkIndex = 0
            withContext(Dispatchers.IO) {
                FileInputStream(file).use { fis ->
                    while (true) {
                        var readTotal = 0
                        while (readTotal < rawChunkSize) {
                            val r = fis.read(buffer, readTotal, rawChunkSize - readTotal)
                            if (r <= 0) break
                            readTotal += r
                        }
                        if (readTotal <= 0) break

                        val base64Chunk = ChatPolicyUtils.encodeBase64(buffer, readTotal)
                        check(base64Chunk.length <= ChatLimits.MAX_VOICE_CHUNK_BASE64_CHARS) {
                            "Chunk $chunkIndex exceeded 500 KB base64 limit (${base64Chunk.length} chars)"
                        }
                        val chunkPayload = mapOf(
                            "index" to chunkIndex,
                            "data" to base64Chunk,
                            "senderId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        chunksRef.document(chunkIndex.toString()).set(chunkPayload).await()
                        chunkIndex++
                        val progress = (0.08f + 0.84f * (chunkIndex.toFloat() / totalChunks.toFloat())).coerceIn(0.08f, 0.92f)
                        onProgress(progress)
                    }
                }
            }

            check(chunkIndex == totalChunks) {
                "Voice chunk count mismatch: wrote $chunkIndex of $totalChunks"
            }

            // 3. ONLY after ALL chunks are written, flip main message status from "sending" -> "sent"
            msgRef.update("status", ChatMessageStatus.SENT).await()

            // 4. Update parent conversation summary & unread counter (include formatted duration for inbox preview)
            val durationFormatted = ChatPolicyUtils.formatDurationMmSs(safeDuration.toInt())
            val voicePreviewSummary = "${previewLabel.trim().ifBlank { "Voice message" }} $durationFormatted".take(200)
            val updatePayload = mutableMapOf<String, Any>(
                "lastMessage" to voicePreviewSummary,
                "lastMessageType" to ChatMessageType.VOICE,
                "lastMessageAt" to FieldValue.serverTimestamp()
            )
            if (senderRole == ChatSenderRole.PATIENT) {
                updatePayload["unreadForPharmacist"] = FieldValue.increment(1L)
                updatePayload["status"] = ChatConversationStatus.OPEN
            } else {
                updatePayload["unreadForPatient"] = FieldValue.increment(1L)
            }
            conversationRef(patientId).update(updatePayload).await()

            onProgress(1f)
            Result.success(msgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val code = extractFirestoreErrorCode(e)
            Log.e("ChatVoiceSend", "Voice send failed [code=$code] at $msgPath: ${e.message}", e)
            handleFirestoreError(e, OperationType.WRITE, msgPath)
            Result.failure(ChatVoiceSendException(code, e.message, e))
        }
    }

    /**
     * Reads all ordered Base64 chunks from chats/{patientId}/messages/{messageId}/chunks,
     * decodes and reassembles them into a cached local audio file for MediaPlayer playback.
     */
    suspend fun loadVoiceAudioToCacheFile(
        context: Context,
        patientId: String,
        messageId: String,
        expectedChunkCount: Int,
        mimeType: String?,
        fallbackPatientIds: List<String> = emptyList()
    ): Result<File> {
        val candidateIds = (listOf(patientId) + fallbackPatientIds)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        val chunksPath = "chats/$patientId/messages/$messageId/chunks"
        return try {
            requireSignedInUid()
            val cacheDir = File(context.cacheDir, "chat_voice_cache").apply { mkdirs() }
            val ext = com.example.util.ChatMediaUtils.voiceExtensionForMime(mimeType)
            val finalFile = File(cacheDir, "${messageId}.$ext")
            if (finalFile.exists() && finalFile.length() > 0L) {
                return Result.success(finalFile)
            }

            var docs: List<DocumentSnapshot> = emptyList()
            for (candId in candidateIds) {
                val snapshot = voiceChunksCollection(candId, messageId)
                    .orderBy("index", Query.Direction.ASCENDING)
                    .get()
                    .await()
                if (snapshot.documents.isNotEmpty()) {
                    docs = snapshot.documents
                    break
                }
            }
            if (docs.isEmpty() || (expectedChunkCount > 0 && docs.size < expectedChunkCount)) {
                throw IllegalStateException("Incomplete voice chunks (${docs.size}/$expectedChunkCount)")
            }

            val tempFile = File(cacheDir, "${messageId}_tmp_${UUID.randomUUID()}.$ext")
            withContext(Dispatchers.IO) {
                try {
                    FileOutputStream(tempFile).use { fos ->
                        for (doc in docs) {
                            val b64 = doc.getString("data").orEmpty()
                            if (b64.isNotEmpty()) {
                                val decoded = ChatPolicyUtils.decodeBase64(b64)
                                fos.write(decoded)
                            }
                        }
                        fos.flush()
                    }
                    if (!tempFile.exists() || tempFile.length() <= 0L) {
                        throw IllegalStateException("Rebuilt audio file is empty")
                    }
                    if (finalFile.exists()) finalFile.delete()
                    if (!tempFile.renameTo(finalFile)) {
                        tempFile.copyTo(finalFile, overwrite = true)
                        tempFile.delete()
                    }
                } catch (e: Exception) {
                    tempFile.delete()
                    throw e
                }
            }
            Result.success(finalFile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val code = extractFirestoreErrorCode(e)
            Log.e("ChatVoicePlay", "Voice chunk playback load failed [code=$code] at $chunksPath: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun sendMediaMessage(
        patientId: String,
        patientName: String,
        patientPhone: String,
        senderId: String,
        senderRole: String,
        type: String,
        mediaUrl: String,
        caption: String? = null,
        mediaDurationSec: Int? = null,
        mediaName: String? = null,
        mediaSize: Long? = null,
        mediaMimeType: String? = null,
        thumbnailBase64: String? = null,
        previewLabel: String,
        clientMessageId: String? = null,
        replyTo: ChatReplyReference? = null,
        repliedBy: String? = null,
        repliedByName: String? = null
    ): Result<String> {
        val msgId = clientMessageId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val path = "chats/$patientId/messages/$msgId"
        return try {
            val uid = requireSignedInUid()
            require(senderId == uid) { "Sender ID mismatch" }
            require(
                type == ChatMessageType.IMAGE ||
                    type == ChatMessageType.AUDIO ||
                    type == ChatMessageType.FILE
            ) {
                "Invalid media message type"
            }
            require(mediaUrl.isNotBlank() && !mediaUrl.startsWith("data:", ignoreCase = true)) {
                "mediaUrl must be a valid storage download URL"
            }
            val cleanCaption = caption?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanCaption != null) {
                require(cleanCaption.length <= ChatLimits.MAX_MESSAGE_LENGTH) {
                    "Caption exceeds ${ChatLimits.MAX_MESSAGE_LENGTH} characters"
                }
            }
            val safeDuration = if (type == ChatMessageType.AUDIO) {
                (mediaDurationSec ?: 1).coerceAtLeast(0).toLong()
            } else {
                null
            }
            val safeName = mediaName?.trim()?.take(255)?.takeIf { it.isNotEmpty() }
            val safeSize = mediaSize?.coerceIn(0L, ChatLimits.MAX_FILE_BYTES)
            val safeMime = mediaMimeType?.trim()?.take(128)?.takeIf { it.isNotEmpty() }
            val safeThumb = if (type == ChatMessageType.IMAGE) {
                thumbnailBase64?.trim()?.takeIf { it.isNotEmpty() && it.length <= 75_000 }
            } else {
                null
            }

            if (senderRole == ChatSenderRole.PATIENT) {
                getOrCreateConversation(patientId, patientName, patientPhone).getOrThrow()
            }

            val message = ChatMessage(
                id = msgId,
                senderId = senderId,
                senderRole = senderRole,
                type = type,
                caption = cleanCaption,
                mediaUrl = mediaUrl,
                mediaDuration = safeDuration,
                mediaName = safeName,
                mediaSize = safeSize,
                mediaMimeType = safeMime,
                thumbnailBase64 = safeThumb,
                replyToMessageId = replyTo?.messageId?.takeIf { it.isNotBlank() },
                replyToSenderRole = replyTo?.senderRole?.takeIf { it.isNotBlank() },
                replyToSenderName = replyTo?.senderName?.takeIf { it.isNotBlank() },
                replyToText = replyTo?.previewText?.takeIf { it.isNotBlank() },
                replyToType = replyTo?.type?.takeIf { it.isNotBlank() },
                status = ChatMessageStatus.SENT,
                repliedBy = repliedBy?.takeIf { it.isNotBlank() },
                repliedByName = repliedByName?.takeIf { it.isNotBlank() }
            )
            messagesCollection(patientId).document(msgId).set(message.toCreateMap()).await()

            val lastMsgSummary = cleanCaption?.take(200)
                ?: safeName?.take(200)
                ?: previewLabel.take(200)
            val updatePayload = mutableMapOf<String, Any>(
                "lastMessage" to lastMsgSummary,
                "lastMessageType" to type,
                "lastMessageAt" to FieldValue.serverTimestamp()
            )
            if (senderRole == ChatSenderRole.PATIENT) {
                updatePayload["unreadForPharmacist"] = FieldValue.increment(1L)
                updatePayload["status"] = ChatConversationStatus.OPEN
            } else {
                updatePayload["unreadForPatient"] = FieldValue.increment(1L)
            }
            conversationRef(patientId).update(updatePayload).await()
            Result.success(msgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markAsRead(patientId: String, viewerRole: String): Result<Unit> {
        val convPath = "chats/$patientId"
        return try {
            requireSignedInUid()
            if (patientId.isBlank()) return Result.success(Unit)
            val convSnap = conversationRef(patientId).get().await()
            if (!convSnap.exists()) return Result.success(Unit)

            val unreadField = if (viewerRole == ChatSenderRole.PHARMACIST) {
                "unreadForPharmacist"
            } else {
                "unreadForPatient"
            }
            val otherRole = if (viewerRole == ChatSenderRole.PHARMACIST) {
                ChatSenderRole.PATIENT
            } else {
                ChatSenderRole.PHARMACIST
            }

            val currentUnread = convSnap.getLong(unreadField) ?: 0L
            if (currentUnread > 0L) {
                conversationRef(patientId).update(unreadField, 0L).await()
            }

            val unreadMessages = messagesCollection(patientId)
                .whereEqualTo("senderRole", otherRole)
                .whereEqualTo("status", ChatMessageStatus.SENT)
                .get()
                .await()

            if (!unreadMessages.isEmpty) {
                unreadMessages.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc ->
                        batch.update(doc.reference, "status", ChatMessageStatus.READ)
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, convPath)
            Result.failure(e)
        }
    }

    suspend fun markAsUnreadForPharmacist(patientId: String): Result<Unit> {
        val convPath = "chats/$patientId"
        return try {
            requireSignedInUid()
            if (patientId.isBlank()) return Result.success(Unit)
            conversationRef(patientId).update("unreadForPharmacist", 1L).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, convPath)
            Result.failure(e)
        }
    }

    suspend fun setConversationStatus(patientId: String, status: String): Result<Unit> {
        val path = "chats/$patientId"
        return try {
            requireSignedInUid()
            require(status == ChatConversationStatus.OPEN || status == ChatConversationStatus.RESOLVED) {
                "Invalid status: $status"
            }
            conversationRef(patientId).update("status", status).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Soft-deletes a sender's own message ("Delete for everyone"), removing its content
     * and marking `deleted = true` so both participants see "This message was deleted".
     * Enforced in firestore.rules so users can only delete their own messages.
     */
    suspend fun deleteMessageForEveryone(
        patientId: String,
        messageId: String,
        deletedPreviewLabel: String,
        fallbackPatientIds: List<String> = emptyList()
    ): Result<Unit> {
        val candidateIds = (listOf(patientId) + fallbackPatientIds)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        val logPath = "chats/$patientId/messages/$messageId"
        return try {
            requireSignedInUid()
            require(messageId.isNotBlank()) { "messageId cannot be blank" }

            var targetPatientId: String? = null
            var targetSnap: DocumentSnapshot? = null
            for (candId in candidateIds) {
                val snap = messagesCollection(candId).document(messageId).get().await()
                if (snap.exists()) {
                    targetPatientId = candId
                    targetSnap = snap
                    break
                }
            }
            val resolvedPatientId = targetPatientId ?: return Result.failure(
                IllegalStateException("Message not found")
            )
            val snap = targetSnap!!
            if (snap.getBoolean("deleted") == true) {
                return Result.success(Unit)
            }

            val msgRef = messagesCollection(resolvedPatientId).document(messageId)
            val chunkCount = snap.getLong("chunkCount") ?: 0L
            val msgType = snap.getString("type").orEmpty()

            // Clean up any chunked voice subcollection docs before clearing metadata
            if (chunkCount > 0L || ChatMessageType.isVoice(msgType)) {
                try {
                    while (true) {
                        val chunkDocs = msgRef.collection("chunks").limit(400).get().await()
                        if (chunkDocs.isEmpty) break
                        val batch = db.batch()
                        chunkDocs.documents.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                } catch (_: Exception) {
                }
            }

            val softDeletePayload = mapOf<String, Any>(
                "deleted" to true,
                "deletedAt" to FieldValue.serverTimestamp(),
                "text" to FieldValue.delete(),
                "caption" to FieldValue.delete(),
                "mediaUrl" to FieldValue.delete(),
                "mediaName" to FieldValue.delete(),
                "mediaSize" to FieldValue.delete(),
                "mediaMimeType" to FieldValue.delete(),
                "mediaDuration" to FieldValue.delete(),
                "chunkCount" to FieldValue.delete(),
                "waveform" to FieldValue.delete(),
                "thumbnailBase64" to FieldValue.delete(),
                "prescriptionId" to FieldValue.delete(),
                "prescriptionStatus" to FieldValue.delete(),
                "replyToMessageId" to FieldValue.delete(),
                "replyToSenderRole" to FieldValue.delete(),
                "replyToSenderName" to FieldValue.delete(),
                "replyToText" to FieldValue.delete(),
                "replyToType" to FieldValue.delete(),
                "repliedBy" to FieldValue.delete(),
                "repliedByName" to FieldValue.delete()
            )
            msgRef.update(softDeletePayload).await()

            // Best-effort update conversation preview if this was the latest message
            try {
                val latest = messagesCollection(resolvedPatientId)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(1)
                    .get()
                    .await()
                    .documents
                    .firstOrNull()
                if (latest?.id == messageId) {
                    conversationRef(resolvedPatientId).update(
                        mapOf(
                            "lastMessage" to deletedPreviewLabel.trim().ifBlank { "This message was deleted" }.take(200),
                            "lastMessageType" to ChatMessageType.TEXT
                        )
                    ).await()
                }
            } catch (_: Exception) {
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, logPath)
            Result.failure(e)
        }
    }

    suspend fun deleteConversationWithMedia(patientId: String): Result<Unit> {
        val path = "chats/$patientId"
        return try {
            requireSignedInUid()
            require(patientId.isNotBlank()) { "patientId cannot be blank" }

            // 1. Delete conversation header first so subcollection purge rules recognize deleted conversation
            val convRef = conversationRef(patientId)
            if (convRef.get().await().exists()) {
                convRef.delete().await()
            }

            // 2. Delete all voice chunks & message documents in batches
            // (Supabase chat-attachments bucket is insert+public-read only; no remote delete/list calls.)
            while (true) {
                val batchDocs = messagesCollection(patientId).limit(400).get().await()
                if (batchDocs.isEmpty) break
                for (msgDoc in batchDocs.documents) {
                    val chunkCount = msgDoc.getLong("chunkCount") ?: 0L
                    if (chunkCount > 0L || ChatMessageType.isVoice(msgDoc.getString("type").orEmpty())) {
                        try {
                            while (true) {
                                val chunkDocs = msgDoc.reference.collection("chunks").limit(400).get().await()
                                if (chunkDocs.isEmpty) break
                                val chunkBatch = db.batch()
                                chunkDocs.documents.forEach { chunkBatch.delete(it.reference) }
                                chunkBatch.commit().await()
                            }
                        } catch (_: Exception) {
                        }
                    }
                }
                val batch = db.batch()
                batchDocs.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConversationContactInfo(
        patientId: String,
        patientName: String,
        patientPhone: String
    ): Result<Unit> {
        val path = "chats/$patientId"
        return try {
            requireSignedInUid()
            if (patientId.isBlank()) return Result.success(Unit)
            val convRef = conversationRef(patientId)
            val snap = convRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val cleanName = patientName.trim().ifBlank { snap.getString("patientName").orEmpty().ifBlank { "Patient" } }.take(120)
            val cleanPhone = BookingDateTimeUtils.normalizeWesternDigits(patientPhone.trim())
                .ifBlank { snap.getString("patientPhone").orEmpty() }
                .take(40)
            convRef.update(
                mapOf(
                    "patientName" to cleanName,
                    "patientPhone" to cleanPhone
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
