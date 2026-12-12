package com.example.data.prescriptions

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.R
import com.example.config.PharmacyConfig
import com.example.data.chat.ChatConversation
import com.example.data.chat.ChatConversationStatus
import com.example.data.chat.ChatLimits
import com.example.data.chat.ChatMessage
import com.example.data.chat.ChatMessageStatus
import com.example.data.chat.ChatMessageType
import com.example.data.chat.ChatPolicyUtils
import com.example.data.chat.ChatSenderRole
import com.example.data.repository.OperationType
import com.example.data.repository.extractFirestoreErrorCode
import com.example.data.repository.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Date
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "PrescriptionsRepository"

object PrescriptionStatus {
    const val NEW = "new"                 // جديد
    const val REVIEWING = "reviewing"     // قيد المراجعة
    const val READY = "ready"             // جاهزة
    const val DELIVERED = "delivered"     // اتسلّمت

    val ALL = listOf(NEW, REVIEWING, READY, DELIVERED)

    fun normalize(raw: String?): String {
        return when (raw?.trim()?.lowercase()) {
            "new", "جديد", "received", "pending" -> NEW
            "reviewing", "قيد المراجعة", "preparing", "under_review" -> REVIEWING
            "ready", "جاهزة", "out_for_delivery" -> READY
            "delivered", "اتسلّمت", "اتسلمت", "completed" -> DELIVERED
            else -> NEW
        }
    }
}

class PrescriptionFileTooLargeException :
    IllegalArgumentException("Original prescription image exceeds 5 MB limit")

class PrescriptionSubmitException(
    val errorCode: String,
    message: String?,
    cause: Throwable? = null
) : IllegalStateException(message ?: "Prescription upload failed ($errorCode)", cause)

data class CompressedPrescriptionPhoto(
    val jpegBytes: ByteArray,
    val thumbnailBase64: String,
    val width: Int,
    val height: Int
)

data class PrescriptionItem(
    val id: String,
    val uid: String,
    val patientId: String,
    val name: String,
    val phone: String,
    val address: String,
    val notes: String,
    val status: String,
    val chunksPath: String,
    val chunkCount: Int,
    val thumbnailBase64: String = "",
    val imageMimeType: String = "image/jpeg",
    val imageSize: Long = 0L,
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
    val chatMessageId: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

class PrescriptionsRepository(
    context: Context,
    private val firestore: FirebaseFirestore? = runCatching {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }.getOrNull(),
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val appContext = context.applicationContext

    private val _allPrescriptions = MutableStateFlow<List<PrescriptionItem>>(emptyList())
    val allPrescriptions: StateFlow<List<PrescriptionItem>> = _allPrescriptions.asStateFlow()

    private val _patientPrescriptions = MutableStateFlow<List<PrescriptionItem>>(emptyList())
    val patientPrescriptions: StateFlow<List<PrescriptionItem>> = _patientPrescriptions.asStateFlow()

    private val _hasMorePharmacistPrescriptions = MutableStateFlow(false)
    val hasMorePharmacistPrescriptions: StateFlow<Boolean> = _hasMorePharmacistPrescriptions.asStateFlow()

    private var currentPharmacistLimit: Long = DEFAULT_PHARMACIST_LIMIT
    private var pharmacistListener: ListenerRegistration? = null
    private var patientListener: ListenerRegistration? = null
    private var activePatientListenerId: String? = null

    private fun sessionsCollection(db: FirebaseFirestore) = db.collection("chatSessions")
    private fun prescriptionsCollection(db: FirebaseFirestore) = db.collection(COLLECTION_PRESCRIPTIONS)
    private fun chatsCollection(db: FirebaseFirestore) = db.collection("chats")

    /**
     * Ensures silent Firebase Anonymous Auth and registers /chatSessions/{uid}
     * so Firestore rules recognize the logged-in Dawak patient or pharmacist.
     */
    suspend fun ensureSession(phone: String, name: String, isPharmacist: Boolean = false): Result<String> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore is not available"))
        val normalizedPhone = if (isPharmacist) {
            PharmacyConfig.OWNER_PHONE
        } else {
            ChatPolicyUtils.patientConversationId(phone)
        }
        if (normalizedPhone.length < 3) {
            return Result.failure(IllegalArgumentException("Invalid phone number"))
        }
        return try {
            val uid = auth.currentUser?.uid ?: run {
                val res = auth.signInAnonymously().await()
                res.user?.uid ?: throw IllegalStateException("Anonymous sign-in returned null user")
            }
            val safeName = name.trim().ifBlank { if (isPharmacist) PharmacyConfig.PHARMACY_NAME_EN else "Patient" }.take(120)
            val role = if (isPharmacist || normalizedPhone == PharmacyConfig.OWNER_PHONE) {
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
            sessionsCollection(db).document(uid).set(payload).await()
            Result.success(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chatSessions/${auth.currentUser?.uid ?: "anon"}")
            Result.failure(e)
        }
    }

    /**
     * Starts real-time listener for the pharmacist on `prescriptions` ordered by `createdAt` DESC.
     * Any malformed legacy documents are safely skipped without crashing.
     */
    fun startPharmacistListener(limitCount: Long = currentPharmacistLimit) {
        val db = firestore ?: return
        val effectiveLimit = limitCount.coerceAtLeast(DEFAULT_PHARMACIST_LIMIT)
        if (pharmacistListener != null && currentPharmacistLimit == effectiveLimit) return
        pharmacistListener?.remove()
        pharmacistListener = null
        currentPharmacistLimit = effectiveLimit
        try {
            val bgExecutor = kotlinx.coroutines.Dispatchers.Default.asExecutor()
            pharmacistListener = prescriptionsCollection(db)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(effectiveLimit)
                .addSnapshotListener(bgExecutor) { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Pharmacist prescriptions listener warning: ${error.message}")
                        pharmacistListener?.remove()
                        pharmacistListener = null
                        return@addSnapshotListener
                    }
                    if (snapshot == null) return@addSnapshotListener
                    _hasMorePharmacistPrescriptions.value = snapshot.documents.size >= effectiveLimit
                    val parsed = snapshot.documents.mapNotNull { doc ->
                        parsePrescriptionDocSafely(doc)
                    }.sortedByDescending { it.createdAtMillis }
                    _allPrescriptions.value = parsed
                }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to start pharmacist prescriptions listener: ${t.message}")
        }
    }

    fun loadMorePharmacistPrescriptions(step: Long = PHARMACIST_PAGE_STEP) {
        val nextLimit = (currentPharmacistLimit + step).coerceAtMost(MAX_PHARMACIST_LIMIT)
        if (nextLimit > currentPharmacistLimit) {
            startPharmacistListener(limitCount = nextLimit)
        }
    }

    fun stopPharmacistListener() {
        pharmacistListener?.remove()
        pharmacistListener = null
    }

    /**
     * Starts real-time listener for a logged-in patient's own prescriptions (`patientId == normalizedPhone`).
     */
    fun startPatientListener(rawPhone: String, limitCount: Long = 40L) {
        val db = firestore ?: return
        val patientId = ChatPolicyUtils.patientConversationId(rawPhone)
        if (patientId.length < 3) {
            stopPatientListener()
            _patientPrescriptions.value = emptyList()
            return
        }
        if (patientListener != null && activePatientListenerId == patientId) return
        stopPatientListener()
        activePatientListenerId = patientId
        try {
            val bgExecutor = kotlinx.coroutines.Dispatchers.Default.asExecutor()
            patientListener = prescriptionsCollection(db)
                .whereEqualTo("patientId", patientId)
                .limit(limitCount)
                .addSnapshotListener(bgExecutor) { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Patient prescriptions listener warning: ${error.message}")
                        patientListener?.remove()
                        patientListener = null
                        activePatientListenerId = null
                        return@addSnapshotListener
                    }
                    if (snapshot == null) return@addSnapshotListener
                    val parsed = snapshot.documents.mapNotNull { doc ->
                        parsePrescriptionDocSafely(doc)
                    }.sortedByDescending { it.createdAtMillis }
                    _patientPrescriptions.value = parsed
                }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to start patient prescriptions listener: ${t.message}")
        }
    }

    fun stopPatientListener() {
        patientListener?.remove()
        patientListener = null
        activePatientListenerId = null
    }

    /**
     * Validates original file size (<= 5 MB), compresses image to max dimension 1600px at JPEG quality 0.7 (70),
     * splits it into <= 500 KB Base64 chunks in Firestore `prescriptions/{id}/chunks/{index}`,
     * writes the main document in `prescriptions/{id}`, and posts a rich Prescription Card message
     * in the patient's chat with the pharmacist (`chats/{patientId}/messages/{chatMsgId}`).
     * Does NOT use Firebase Storage at all.
     */
    suspend fun submitPrescription(
        imageUri: Uri,
        customerName: String,
        customerPhone: String,
        customerAddress: String,
        notes: String,
        prescriptionCardTitle: String,
        onProgress: (Float) -> Unit = {}
    ): Result<PrescriptionItem> {
        val db = firestore ?: return Result.failure(
            PrescriptionSubmitException("offline", "Firestore is not initialized")
        )
        val prescriptionId = "rx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val chatMessageId = "rxmsg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docPath = "$COLLECTION_PRESCRIPTIONS/$prescriptionId"

        return try {
            val patientId = ChatPolicyUtils.patientConversationId(customerPhone)
            require(patientId.length >= 3) { "Invalid account phone number" }
            val safeName = customerName.trim().ifBlank { "Patient" }.take(120)
            val safePhone = ChatPolicyUtils.normalizeDigitsToWestern(customerPhone.trim()).ifBlank { patientId }.take(40)
            val safeAddress = customerAddress.trim().take(300)
            val safeNotes = notes.trim().take(MAX_NOTES_LENGTH)

            onProgress(0.05f)

            // 1. Compress image (max 5 MB original file, max 1600px edge, JPEG quality 70)
            val compressed = compressPrescriptionPhoto(appContext, imageUri).getOrThrow()
            onProgress(0.18f)

            // 2. Ensure Firebase session
            val uid = ensureSession(
                phone = patientId,
                name = safeName,
                isPharmacist = false
            ).getOrThrow()
            onProgress(0.26f)

            // 3. Split compressed JPEG into <= 360 KB raw chunks (<= 480 KB Base64)
            val base64Chunks = ChatPolicyUtils.splitBytesToBase64Chunks(
                bytes = compressed.jpegBytes,
                rawChunkSize = ChatLimits.VOICE_CHUNK_RAW_BYTES
            )
            check(base64Chunks.isNotEmpty() && base64Chunks.size <= 40) {
                "Invalid prescription chunk count: ${base64Chunks.size}"
            }

            // 4. Write all image chunks to prescriptions/{prescriptionId}/chunks/{index} and await each
            val rxRef = prescriptionsCollection(db).document(prescriptionId)
            val chunksCollection = rxRef.collection(SUBCOLLECTION_CHUNKS)
            base64Chunks.forEachIndexed { index, b64Data ->
                val chunkPayload = mapOf(
                    "index" to index,
                    "data" to b64Data,
                    "senderId" to uid,
                    "patientId" to patientId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                chunksCollection.document(index.toString()).set(chunkPayload).await()
                val chunkProgress = 0.28f + 0.44f * ((index + 1).toFloat() / base64Chunks.size.toFloat())
                onProgress(chunkProgress.coerceIn(0.28f, 0.72f))
            }

            // 5. Write main prescription document to prescriptions/{prescriptionId} and await confirmation
            val chunksPath = "$COLLECTION_PRESCRIPTIONS/$prescriptionId/$SUBCOLLECTION_CHUNKS"
            val rxPayload = mapOf(
                "uid" to uid,
                "patientId" to patientId,
                "name" to safeName,
                "phone" to safePhone,
                "address" to safeAddress,
                "notes" to safeNotes,
                "status" to PrescriptionStatus.NEW,
                "chunksPath" to chunksPath,
                "chunkCount" to base64Chunks.size,
                "thumbnailBase64" to compressed.thumbnailBase64,
                "imageMimeType" to "image/jpeg",
                "imageSize" to compressed.jpegBytes.size.toLong(),
                "imageWidth" to compressed.width,
                "imageHeight" to compressed.height,
                "chatMessageId" to chatMessageId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            rxRef.set(rxPayload).await()
            onProgress(0.85f)

            // Cache compressed image locally so viewing it on this device is instant
            withContext(Dispatchers.IO) {
                runCatching {
                    val cacheDir = File(appContext.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
                    val cachedFile = File(cacheDir, "$prescriptionId.jpg")
                    FileOutputStream(cachedFile).use { fos ->
                        fos.write(compressed.jpegBytes)
                        fos.flush()
                    }
                }
            }

            // 6. Send a clean Prescription Card message in patient's chat with the pharmacist
            sendPrescriptionChatCard(
                db = db,
                uid = uid,
                patientId = patientId,
                patientName = safeName,
                patientPhone = safePhone,
                prescriptionId = prescriptionId,
                chatMessageId = chatMessageId,
                notes = safeNotes,
                thumbnailBase64 = compressed.thumbnailBase64,
                chunkCount = base64Chunks.size,
                cardTitle = prescriptionCardTitle
            )

            onProgress(1.0f)

            val nowMillis = System.currentTimeMillis()
            val createdItem = PrescriptionItem(
                id = prescriptionId,
                uid = uid,
                patientId = patientId,
                name = safeName,
                phone = safePhone,
                address = safeAddress,
                notes = safeNotes,
                status = PrescriptionStatus.NEW,
                chunksPath = chunksPath,
                chunkCount = base64Chunks.size,
                thumbnailBase64 = compressed.thumbnailBase64,
                imageMimeType = "image/jpeg",
                imageSize = compressed.jpegBytes.size.toLong(),
                imageWidth = compressed.width,
                imageHeight = compressed.height,
                chatMessageId = chatMessageId,
                createdAtMillis = nowMillis,
                updatedAtMillis = nowMillis
            )
            Result.success(createdItem)
        } catch (e: CancellationException) {
            throw e
        } catch (e: PrescriptionFileTooLargeException) {
            Result.failure(e)
        } catch (e: Exception) {
            val code = extractFirestoreErrorCode(e)
            Log.e(TAG, "Prescription submit failed [code=$code] at $docPath: ${e.message}", e)
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(PrescriptionSubmitException(code, e.message, e))
        }
    }

    private suspend fun sendPrescriptionChatCard(
        db: FirebaseFirestore,
        uid: String,
        patientId: String,
        patientName: String,
        patientPhone: String,
        prescriptionId: String,
        chatMessageId: String,
        notes: String,
        thumbnailBase64: String,
        chunkCount: Int,
        cardTitle: String
    ) {
        val convRef = chatsCollection(db).document(patientId)
        val convSnap = convRef.get().await()
        val summaryText = if (notes.isNotBlank()) {
            "$cardTitle • ${notes.take(120)}"
        } else {
            cardTitle
        }.take(200)

        if (!convSnap.exists()) {
            val newConv = ChatConversation(
                id = patientId,
                patientId = patientId,
                patientName = patientName,
                patientPhone = patientPhone,
                lastMessage = summaryText,
                lastMessageType = ChatMessageType.PRESCRIPTION,
                unreadForPharmacist = 0L,
                unreadForPatient = 0L,
                status = ChatConversationStatus.OPEN
            )
            convRef.set(newConv.toCreateMap()).await()
        }

        val message = ChatMessage(
            id = chatMessageId,
            senderId = uid,
            senderRole = ChatSenderRole.PATIENT,
            type = ChatMessageType.PRESCRIPTION,
            text = cardTitle.take(200),
            caption = notes.takeIf { it.isNotBlank() },
            mediaMimeType = "image/jpeg",
            chunkCount = chunkCount,
            prescriptionId = prescriptionId,
            prescriptionStatus = PrescriptionStatus.NEW,
            thumbnailBase64 = thumbnailBase64,
            status = ChatMessageStatus.SENT
        )
        convRef.collection("messages")
            .document(chatMessageId)
            .set(message.toCreateMap())
            .await()

        val updateMap = mapOf(
            "lastMessage" to summaryText,
            "lastMessageType" to ChatMessageType.PRESCRIPTION,
            "lastMessageAt" to FieldValue.serverTimestamp(),
            "unreadForPharmacist" to FieldValue.increment(1L),
            "status" to ChatConversationStatus.OPEN
        )
        convRef.update(updateMap).await()
    }

    /**
     * Pharmacist updates prescription status in `prescriptions/{id}` and syncs the status badge
     * on the corresponding chat message card if present.
     */
    suspend fun updatePrescriptionStatus(
        prescription: PrescriptionItem,
        newStatus: String
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val normalizedStatus = PrescriptionStatus.normalize(newStatus)
        val docPath = "$COLLECTION_PRESCRIPTIONS/${prescription.id}"
        return try {
            ensureSession(
                phone = PharmacyConfig.OWNER_PHONE,
                name = PharmacyConfig.PHARMACY_NAME_EN,
                isPharmacist = true
            ).getOrThrow()

            prescriptionsCollection(db)
                .document(prescription.id)
                .update(
                    mapOf(
                        "status" to normalizedStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            // Optimistically update local state flow immediately
            _allPrescriptions.value = _allPrescriptions.value.map {
                if (it.id == prescription.id) {
                    it.copy(status = normalizedStatus, updatedAtMillis = System.currentTimeMillis())
                } else it
            }

            // Also update the prescription card inside the patient's chat thread (best-effort)
            if (prescription.patientId.isNotBlank() && prescription.chatMessageId.isNotBlank()) {
                runCatching {
                    chatsCollection(db)
                        .document(prescription.patientId)
                        .collection("messages")
                        .document(prescription.chatMessageId)
                        .update("prescriptionStatus", normalizedStatus)
                        .await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Reassembles all Base64 image chunks from `prescriptions/{prescriptionId}/chunks` into
     * a local cached JPEG file for full-screen zoom viewing.
     */
    suspend fun loadFullPrescriptionImageToCacheFile(
        prescriptionId: String,
        expectedChunkCount: Int = 0,
        fallbackThumbnailBase64: String? = null
    ): Result<File> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val chunksPath = "$COLLECTION_PRESCRIPTIONS/$prescriptionId/$SUBCOLLECTION_CHUNKS"
        return try {
            val cacheDir = File(appContext.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
            val finalFile = File(cacheDir, "$prescriptionId.jpg")
            if (finalFile.exists() && finalFile.length() > 0L) {
                return Result.success(finalFile)
            }

            val snapshot = prescriptionsCollection(db)
                .document(prescriptionId)
                .collection(SUBCOLLECTION_CHUNKS)
                .orderBy("index", Query.Direction.ASCENDING)
                .get()
                .await()

            val docs = snapshot.documents
            if (docs.isEmpty() || (expectedChunkCount > 0 && docs.size < expectedChunkCount)) {
                // Fallback to thumbnail if chunks are missing on a legacy prescription
                val thumbB64 = fallbackThumbnailBase64?.trim().orEmpty()
                if (thumbB64.isNotEmpty()) {
                    val thumbBytes = ChatPolicyUtils.decodeBase64(thumbB64)
                    if (thumbBytes.isNotEmpty()) {
                        val thumbFile = File(cacheDir, "${prescriptionId}_thumb.jpg")
                        withContext(Dispatchers.IO) {
                            FileOutputStream(thumbFile).use { fos ->
                                fos.write(thumbBytes)
                                fos.flush()
                            }
                        }
                        return Result.success(thumbFile)
                    }
                }
                throw IllegalStateException("Incomplete prescription image chunks (${docs.size}/$expectedChunkCount)")
            }

            val tempFile = File(cacheDir, "${prescriptionId}_tmp_${UUID.randomUUID()}.jpg")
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
                        throw IllegalStateException("Reassembled prescription image is empty")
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
            Log.w(TAG, "Failed to load prescription chunks at $chunksPath: ${e.message}")
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_PRESCRIPTIONS = "prescriptions"
        const val SUBCOLLECTION_CHUNKS = "chunks"
        const val CACHE_DIR_NAME = "prescriptions_cache"
        const val DEFAULT_PHARMACIST_LIMIT = 200L
        const val PHARMACIST_PAGE_STEP = 100L
        const val MAX_PHARMACIST_LIMIT = 1000L
        const val MAX_ORIGINAL_FILE_BYTES: Long = 5L * 1024L * 1024L // 5 MB max original file size
        const val MAX_IMAGE_EDGE_PX: Int = 1280
        const val JPEG_QUALITY: Int = 80 // 0.8 quality
        const val TARGET_MAX_COMPRESSED_BYTES: Int = 450 * 1024 // <= 450 KB target for fast Firestore upload
        const val THUMBNAIL_MAX_EDGE_PX: Int = 240
        const val THUMBNAIL_JPEG_QUALITY: Int = 58
        const val MAX_THUMBNAIL_BASE64_CHARS: Int = 75_000
        const val MAX_NOTES_LENGTH: Int = 250

        /**
         * Safely parses a Firestore document from `prescriptions` without ever throwing or crashing
         * on malformed/corrupted legacy records. Returns `null` if a record is corrupted so the UI skips it cleanly.
         */
        fun parsePrescriptionDocSafely(doc: DocumentSnapshot): PrescriptionItem? {
            return try {
                val data = doc.data ?: return null
                parsePrescriptionMapSafely(doc.id, data)
            } catch (t: Throwable) {
                Log.w(TAG, "Skipping malformed prescription document ${doc.id}: ${t.message}")
                null
            }
        }

        fun parsePrescriptionMapSafely(docId: String, data: Map<String, Any>?): PrescriptionItem? {
            if (data == null || docId.isBlank()) return null
            return try {
                val uid = (data["uid"] as? String)?.trim().orEmpty()
                val rawPhone = (data["phone"] as? String)?.trim().orEmpty()
                val rawPatientId = (data["patientId"] as? String)?.trim().orEmpty()
                val patientId = rawPatientId.ifBlank { ChatPolicyUtils.patientConversationId(rawPhone) }
                val name = (data["name"] as? String)?.trim().orEmpty()
                val phone = rawPhone.ifBlank { patientId }

                // Skip broken/empty records that have no identifiable customer or image data
                val chunkCount = (data["chunkCount"] as? Number)?.toInt() ?: 0
                val thumbnailBase64 = (data["thumbnailBase64"] as? String)?.trim().orEmpty()
                if ((name.isBlank() && phone.isBlank()) || (chunkCount <= 0 && thumbnailBase64.isBlank())) {
                    return null
                }

                val address = (data["address"] as? String)?.trim().orEmpty()
                val notes = (data["notes"] as? String)?.trim().orEmpty().take(MAX_NOTES_LENGTH)
                val status = PrescriptionStatus.normalize(data["status"] as? String)
                val chunksPath = (data["chunksPath"] as? String)?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: "$COLLECTION_PRESCRIPTIONS/$docId/$SUBCOLLECTION_CHUNKS"
                val imageMimeType = (data["imageMimeType"] as? String)?.trim()?.ifBlank { "image/jpeg" } ?: "image/jpeg"
                val imageSize = (data["imageSize"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
                val imageWidth = (data["imageWidth"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                val imageHeight = (data["imageHeight"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                val chatMessageId = (data["chatMessageId"] as? String)?.trim().orEmpty()

                val createdAtMillis = when (val ts = data["createdAt"]) {
                    is Timestamp -> ts.toDate().time
                    is Date -> ts.time
                    is Number -> ts.toLong()
                    else -> System.currentTimeMillis()
                }
                val updatedAtMillis = when (val ts = data["updatedAt"]) {
                    is Timestamp -> ts.toDate().time
                    is Date -> ts.time
                    is Number -> ts.toLong()
                    else -> createdAtMillis
                }

                PrescriptionItem(
                    id = docId,
                    uid = uid,
                    patientId = patientId,
                    name = name.ifBlank { phone },
                    phone = phone,
                    address = address,
                    notes = notes,
                    status = status,
                    chunksPath = chunksPath,
                    chunkCount = chunkCount.coerceAtLeast(1),
                    thumbnailBase64 = thumbnailBase64,
                    imageMimeType = imageMimeType,
                    imageSize = imageSize,
                    imageWidth = imageWidth,
                    imageHeight = imageHeight,
                    chatMessageId = chatMessageId,
                    createdAtMillis = createdAtMillis,
                    updatedAtMillis = updatedAtMillis
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Skipping corrupted prescription map $docId: ${t.message}")
                null
            }
        }

        /**
         * Checks if the original URI file size is <= 5 MB.
         */
        fun isOriginalFileSizeValid(context: Context, uri: Uri): Boolean {
            return try {
                val resolver = context.contentResolver
                var reportedSize = -1L
                resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx >= 0 && !cursor.isNull(idx)) {
                            reportedSize = cursor.getLong(idx)
                        }
                    }
                }
                if (reportedSize > MAX_ORIGINAL_FILE_BYTES) {
                    return false
                }
                if (reportedSize in 1..MAX_ORIGINAL_FILE_BYTES) {
                    return true
                }
                // Stream count fallback when OpenableColumns.SIZE is unknown
                var total = 0L
                resolver.openInputStream(uri)?.use { input ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val r = input.read(buf)
                        if (r <= 0) break
                        total += r
                        if (total > MAX_ORIGINAL_FILE_BYTES) return false
                    }
                } ?: return false
                total in 1..MAX_ORIGINAL_FILE_BYTES
            } catch (_: Exception) {
                false
            }
        }

        /**
         * Compresses the prescription image:
         * - Enforces <= 5 MB original file size
         * - Max dimension 1600px
         * - JPEG quality 0.7 (70)
         * - Generates a compact Base64 thumbnail for instant card preview
         */
        suspend fun compressPrescriptionPhoto(
            context: Context,
            sourceUri: Uri
        ): Result<CompressedPrescriptionPhoto> = withContext(Dispatchers.IO) {
            try {
                if (!isOriginalFileSizeValid(context, sourceUri)) {
                    return@withContext Result.failure(PrescriptionFileTooLargeException())
                }

                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                } ?: return@withContext Result.failure(IllegalArgumentException("Cannot open selected image"))

                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    return@withContext Result.failure(IllegalArgumentException("Unsupported or corrupted image"))
                }

                var sampleSize = 1
                val longestSrc = max(bounds.outWidth, bounds.outHeight)
                while ((longestSrc / (sampleSize * 2)) >= MAX_IMAGE_EDGE_PX) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize.coerceAtLeast(1)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val sampledBitmap = resolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext Result.failure(IllegalStateException("Failed to decode image"))

                val rotatedBitmap = applyExifRotation(context, sourceUri, sampledBitmap)
                if (rotatedBitmap !== sampledBitmap) {
                    sampledBitmap.recycle()
                }

                val (targetW, targetH) = computeScaledDimensions(
                    rotatedBitmap.width,
                    rotatedBitmap.height,
                    MAX_IMAGE_EDGE_PX
                )
                val scaledBitmap = if (targetW != rotatedBitmap.width || targetH != rotatedBitmap.height) {
                    Bitmap.createScaledBitmap(rotatedBitmap, targetW, targetH, true).also {
                        rotatedBitmap.recycle()
                    }
                } else {
                    rotatedBitmap
                }

                // Main compressed image: max 1280px, JPEG quality 80 stepped down if needed to stay <= 450 KB
                var mainBytes = ByteArray(0)
                for (q in intArrayOf(JPEG_QUALITY, 72, 64, 54, 44)) {
                    val mainOut = ByteArrayOutputStream()
                    scaledBitmap.compress(Bitmap.CompressFormat.JPEG, q, mainOut)
                    mainBytes = mainOut.toByteArray()
                    if (mainBytes.size <= TARGET_MAX_COMPRESSED_BYTES) break
                }

                // Compact thumbnail for chat card & list preview
                val (thumbW, thumbH) = computeScaledDimensions(
                    scaledBitmap.width,
                    scaledBitmap.height,
                    THUMBNAIL_MAX_EDGE_PX
                )
                val thumbBitmap = if (thumbW != scaledBitmap.width || thumbH != scaledBitmap.height) {
                    Bitmap.createScaledBitmap(scaledBitmap, thumbW, thumbH, true)
                } else {
                    scaledBitmap
                }
                val thumbOut = ByteArrayOutputStream()
                thumbBitmap.compress(Bitmap.CompressFormat.JPEG, THUMBNAIL_JPEG_QUALITY, thumbOut)
                val thumbB64 = ChatPolicyUtils.encodeBase64(thumbOut.toByteArray())
                    .takeIf { it.length <= MAX_THUMBNAIL_BASE64_CHARS }
                    .orEmpty()

                val finalW = scaledBitmap.width
                val finalH = scaledBitmap.height
                if (thumbBitmap !== scaledBitmap) {
                    thumbBitmap.recycle()
                }
                scaledBitmap.recycle()

                if (mainBytes.isEmpty()) {
                    return@withContext Result.failure(IllegalStateException("Compressed prescription image is empty"))
                }

                Result.success(
                    CompressedPrescriptionPhoto(
                        jpegBytes = mainBytes,
                        thumbnailBase64 = thumbB64,
                        width = finalW,
                        height = finalH
                    )
                )
            } catch (e: PrescriptionFileTooLargeException) {
                Result.failure(e)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        private fun computeScaledDimensions(width: Int, height: Int, maxEdge: Int): Pair<Int, Int> {
            if (width <= 0 || height <= 0) return 1 to 1
            val longest = max(width, height)
            if (longest <= maxEdge) return width to height
            val scale = maxEdge.toFloat() / longest.toFloat()
            val newW = (width * scale).roundToInt().coerceAtLeast(1)
            val newH = (height * scale).roundToInt().coerceAtLeast(1)
            return newW to newH
        }

        private fun applyExifRotation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
            return try {
                val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL

                val degrees = when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
                if (degrees == 0f) {
                    bitmap
                } else {
                    val matrix = Matrix().apply { postRotate(degrees) }
                    Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                }
            } catch (_: Exception) {
                bitmap
            }
        }
    }
}
