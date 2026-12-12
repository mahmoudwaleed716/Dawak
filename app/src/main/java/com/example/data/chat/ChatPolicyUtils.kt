package com.example.data.chat

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ChatRateLimiter(
    private val maxMessagesPerWindow: Int = ChatLimits.MAX_MESSAGES_PER_MINUTE,
    private val windowMillis: Long = 60_000L
) {
    private val timestamps = ArrayDeque<Long>()

    @Synchronized
    fun tryAcquire(nowMillis: Long = System.currentTimeMillis()): Boolean {
        prune(nowMillis)
        if (timestamps.size >= maxMessagesPerWindow) return false
        timestamps.addLast(nowMillis)
        return true
    }

    @Synchronized
    fun remainingInWindow(nowMillis: Long = System.currentTimeMillis()): Int {
        prune(nowMillis)
        return (maxMessagesPerWindow - timestamps.size).coerceAtLeast(0)
    }

    private fun prune(nowMillis: Long) {
        val cutoff = nowMillis - windowMillis
        while (timestamps.isNotEmpty() && timestamps.first() <= cutoff) {
            timestamps.removeFirst()
        }
    }
}

object ChatPolicyUtils {
    private const val NULL_SENTINEL = "\u0000NULL"

    fun validateTextMessage(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.length > ChatLimits.MAX_MESSAGE_LENGTH) return null
        return trimmed
    }

    /**
     * Normalizes a user's phone/account identifier into a deterministic Firestore conversation ID.
     * Strips slashes/spaces and converts Arabic/Persian numerals to Western digits.
     */
    /**
     * Normalizes phone numbers so Egyptian formats match identically:
     * strips Arabic/Persian digits, spaces, dashes, parentheses, and +20 / 0020 / 20 country prefix
     * so "010...", "+20 10...", "0020-10...", and "2010..." all resolve to "010...".
     */
    fun normalizePhoneKey(raw: String): String {
        val western = normalizeDigitsToWestern(raw.trim())
        val digitsOnly = buildString(western.length) {
            for (ch in western) {
                if (ch.isDigit()) append(ch)
            }
        }
        if (digitsOnly.isEmpty()) {
            return western
                .replace(" ", "")
                .replace("-", "")
                .replace("/", "_")
                .replace("\\", "_")
                .take(40)
        }
        val normalized = when {
            digitsOnly.startsWith("0020") && digitsOnly.length >= 14 -> {
                val tail = digitsOnly.substring(4)
                if (tail.startsWith("0")) tail else "0$tail"
            }
            digitsOnly.startsWith("20") && digitsOnly.length in 12..13 -> {
                val tail = digitsOnly.substring(2)
                if (tail.startsWith("0")) tail else "0$tail"
            }
            digitsOnly.length == 10 && digitsOnly.startsWith("1") -> "0$digitsOnly"
            else -> digitsOnly
        }
        return normalized.take(40)
    }

    fun patientConversationId(identifier: String): String {
        val phoneKey = normalizePhoneKey(identifier)
        if (phoneKey.isNotBlank()) return phoneKey
        return normalizeDigitsToWestern(identifier.trim())
            .replace(" ", "")
            .replace("/", "_")
            .replace("\\", "_")
            .take(40)
    }

    /**
     * Returns true when [raw] represents a phone number rather than a blank string or email address.
     */
    fun hasValidPhone(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.contains("@")) return false
        val western = normalizeDigitsToWestern(trimmed)
        var digits = 0
        for (ch in western) {
            if (ch.isDigit()) digits++
        }
        return digits in 7..15
    }

    fun formatWesternTime(millis: Long): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.US)
        return fmt.format(Date(millis))
    }

    fun formatInboxTimestamp(
        messageMillis: Long,
        yesterdayLabel: String,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val msgCal = Calendar.getInstance().apply { timeInMillis = messageMillis }
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val yestCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return when {
            isSameDay(msgCal, nowCal) -> formatWesternTime(messageMillis)
            isSameDay(msgCal, yestCal) -> yesterdayLabel
            else -> SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(messageMillis))
        }
    }

    fun formatDateSeparator(
        messageMillis: Long,
        todayLabel: String,
        yesterdayLabel: String,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val msgCal = Calendar.getInstance().apply { timeInMillis = messageMillis }
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val yestCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return when {
            isSameDay(msgCal, nowCal) -> todayLabel
            isSameDay(msgCal, yestCal) -> yesterdayLabel
            else -> SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(messageMillis))
        }
    }

    fun dayBucketKey(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }

    fun formatDurationMmSs(seconds: Int): String {
        val clamped = seconds.coerceAtLeast(0)
        val hours = clamped / 3600
        val mins = (clamped % 3600) / 60
        val secs = clamped % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }

    fun formatFileSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> String.format(Locale.US, "%d B", safe)
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", safe / (1024.0 * 1024.0))
        }
    }

    private fun escapeField(value: String?): String {
        if (value == null) return NULL_SENTINEL
        return buildString(value.length + 4) {
            for (c in value) {
                when (c) {
                    '\\' -> append("\\\\")
                    '\t' -> append("\\t")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    else -> append(c)
                }
            }
        }
    }

    private fun unescapeField(raw: String): String? {
        if (raw == NULL_SENTINEL) return null
        return buildString(raw.length) {
            var i = 0
            while (i < raw.length) {
                val c = raw[i]
                if (c == '\\' && i + 1 < raw.length) {
                    when (raw[i + 1]) {
                        '\\' -> { append('\\'); i += 2 }
                        't' -> { append('\t'); i += 2 }
                        'n' -> { append('\n'); i += 2 }
                        'r' -> { append('\r'); i += 2 }
                        else -> { append(c); i++ }
                    }
                } else {
                    append(c)
                    i++
                }
            }
        }
    }

    fun encodePendingQueue(items: List<PendingChatMessage>): String {
        if (items.isEmpty()) return ""
        return items.joinToString("\n") { item ->
            val waveformStr = item.waveform?.takeIf { it.isNotEmpty() }?.joinToString(",")
            listOf(
                escapeField(item.clientMessageId),
                escapeField(item.patientId),
                escapeField(item.patientName),
                escapeField(item.patientPhone),
                escapeField(item.senderId),
                escapeField(item.senderRole),
                escapeField(item.type),
                escapeField(item.text),
                escapeField(item.caption),
                escapeField(item.localFilePath),
                escapeField(item.mimeType),
                escapeField(item.mediaDurationSec?.toString()),
                escapeField(item.status),
                escapeField(item.createdAtMillis.toString()),
                escapeField(item.mediaName),
                escapeField(item.mediaSize?.toString()),
                escapeField(waveformStr),
                escapeField(item.replyToMessageId),
                escapeField(item.replyToSenderRole),
                escapeField(item.replyToSenderName),
                escapeField(item.replyToText),
                escapeField(item.replyToType)
            ).joinToString("\t")
        }
    }

    fun decodePendingQueue(raw: String): List<PendingChatMessage> {
        if (raw.isBlank()) return emptyList()
        val seen = mutableSetOf<String>()
        return buildList {
            raw.split("\n").forEach { line ->
                if (line.isBlank()) return@forEach
                val parts = line.split("\t")
                if (parts.size < 14) return@forEach
                val id = unescapeField(parts[0]).orEmpty()
                if (id.isBlank() || !seen.add(id)) return@forEach
                val parsedWaveform = if (parts.size > 16) {
                    unescapeField(parts[16])
                        ?.split(",")
                        ?.mapNotNull { it.trim().toIntOrNull() }
                        ?.takeIf { it.isNotEmpty() }
                } else {
                    null
                }
                add(
                    PendingChatMessage(
                        clientMessageId = id,
                        patientId = unescapeField(parts[1]).orEmpty(),
                        patientName = unescapeField(parts[2]).orEmpty(),
                        patientPhone = unescapeField(parts[3]).orEmpty(),
                        senderId = unescapeField(parts[4]).orEmpty(),
                        senderRole = unescapeField(parts[5]).orEmpty(),
                        type = unescapeField(parts[6]) ?: ChatMessageType.TEXT,
                        text = unescapeField(parts[7]),
                        caption = unescapeField(parts[8]),
                        localFilePath = unescapeField(parts[9]),
                        mimeType = unescapeField(parts[10]),
                        mediaDurationSec = unescapeField(parts[11])?.toIntOrNull(),
                        status = unescapeField(parts[12]) ?: ChatMessageStatus.FAILED,
                        createdAtMillis = unescapeField(parts[13])?.toLongOrNull() ?: System.currentTimeMillis(),
                        mediaName = if (parts.size > 14) unescapeField(parts[14]) else null,
                        mediaSize = if (parts.size > 15) unescapeField(parts[15])?.toLongOrNull() else null,
                        waveform = parsedWaveform,
                        replyToMessageId = if (parts.size > 17) unescapeField(parts[17]) else null,
                        replyToSenderRole = if (parts.size > 18) unescapeField(parts[18]) else null,
                        replyToSenderName = if (parts.size > 19) unescapeField(parts[19]) else null,
                        replyToText = if (parts.size > 20) unescapeField(parts[20]) else null,
                        replyToType = if (parts.size > 21) unescapeField(parts[21]) else null
                    )
                )
            }
        }
    }

    /**
     * Merges remote confirmed messages with local pending/failed messages without duplicates.
     * While a chunked voice message is still in remote 'sending' state, keeps the local pending item
     * so live upload progress and failed-retry state remain visible until all chunks finish and status becomes 'sent'.
     */
    fun mergeWithoutDuplicates(
        remoteMessages: List<ChatMessage>,
        pendingMessages: List<PendingChatMessage>,
        patientId: String
    ): List<ChatDisplayItem> = mergeWithoutDuplicates(
        remoteMessages = remoteMessages,
        pendingMessages = pendingMessages,
        patientIds = setOf(patientId)
    )

    fun mergeWithoutDuplicates(
        remoteMessages: List<ChatMessage>,
        pendingMessages: List<PendingChatMessage>,
        patientIds: Set<String>
    ): List<ChatDisplayItem> {
        val normalizedTargets = patientIds.map { normalizePhoneKey(it) }.toSet()
        val pendingForPatient = pendingMessages.filter {
            it.patientId in patientIds || normalizePhoneKey(it.patientId) in normalizedTargets
        }
        val pendingById = pendingForPatient.associateBy { it.clientMessageId }
        val confirmedRemoteIds = mutableSetOf<String>()

        val remoteItems = remoteMessages.mapNotNull { msg ->
            val hasPending = pendingById.containsKey(msg.id)
            if (hasPending && msg.status == ChatMessageStatus.SENDING) {
                // Keep the local pending entry while chunks are uploading or awaiting Retry
                null
            } else {
                confirmedRemoteIds.add(msg.id)
                ChatDisplayItem(
                    id = msg.id,
                    senderId = msg.senderId,
                    senderRole = msg.senderRole,
                    type = msg.type,
                    text = msg.text,
                    caption = msg.caption,
                    mediaUrl = msg.mediaUrl,
                    localFilePath = null,
                    mediaDurationSec = msg.mediaDuration?.toInt(),
                    mediaName = msg.mediaName,
                    mediaSize = msg.mediaSize,
                    mediaMimeType = msg.mediaMimeType,
                    chunkCount = msg.chunkCount,
                    waveform = msg.waveform,
                    prescriptionId = msg.prescriptionId,
                    prescriptionStatus = msg.prescriptionStatus,
                    thumbnailBase64 = msg.thumbnailBase64,
                    replyToMessageId = msg.replyToMessageId,
                    replyToSenderRole = msg.replyToSenderRole,
                    replyToSenderName = msg.replyToSenderName,
                    replyToText = msg.replyToText,
                    replyToType = msg.replyToType,
                    isDeleted = msg.deleted,
                    status = msg.status,
                    createdAtMillis = msg.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                    isLocalPending = false,
                    uploadProgress = 1f
                )
            }
        }
        val localOnly = pendingForPatient
            .filter { it.clientMessageId !in confirmedRemoteIds }
            .map { pending ->
                ChatDisplayItem(
                    id = pending.clientMessageId,
                    senderId = pending.senderId,
                    senderRole = pending.senderRole,
                    type = pending.type,
                    text = pending.text,
                    caption = pending.caption,
                    mediaUrl = null,
                    localFilePath = pending.localFilePath,
                    mediaDurationSec = pending.mediaDurationSec,
                    mediaName = pending.mediaName,
                    mediaSize = pending.mediaSize,
                    mediaMimeType = pending.mimeType,
                    chunkCount = null,
                    waveform = pending.waveform,
                    prescriptionId = pending.prescriptionId,
                    prescriptionStatus = pending.prescriptionStatus,
                    thumbnailBase64 = pending.thumbnailBase64,
                    replyToMessageId = pending.replyToMessageId,
                    replyToSenderRole = pending.replyToSenderRole,
                    replyToSenderName = pending.replyToSenderName,
                    replyToText = pending.replyToText,
                    replyToType = pending.replyToType,
                    isDeleted = false,
                    status = pending.status,
                    createdAtMillis = pending.createdAtMillis,
                    isLocalPending = true,
                    uploadProgress = pending.uploadProgress,
                    errorReason = pending.errorReason
                )
            }
        return (remoteItems + localOnly).sortedBy { it.createdAtMillis }
    }

    fun buildReplyReference(
        item: ChatDisplayItem,
        senderName: String,
        voiceLabel: String,
        photoLabel: String,
        fileLabel: String,
        prescriptionLabel: String
    ): ChatReplyReference {
        val rawPreview = when {
            ChatMessageType.isVoice(item.type) -> {
                val dur = item.mediaDurationSec?.takeIf { it > 0 }?.let { " ${formatDurationMmSs(it)}" }.orEmpty()
                "$voiceLabel$dur"
            }
            item.type == ChatMessageType.IMAGE -> {
                item.caption?.trim()?.takeIf { it.isNotEmpty() } ?: photoLabel
            }
            item.type == ChatMessageType.FILE -> {
                item.mediaName?.trim()?.takeIf { it.isNotEmpty() } ?: fileLabel
            }
            item.type == ChatMessageType.PRESCRIPTION -> {
                item.caption?.trim()?.takeIf { it.isNotEmpty() } ?: prescriptionLabel
            }
            else -> item.text?.trim().orEmpty()
        }.replace('\n', ' ').trim().take(ChatLimits.MAX_REPLY_TEXT_LENGTH)

        return ChatReplyReference(
            messageId = item.id,
            senderRole = item.senderRole,
            senderName = senderName.trim().take(ChatLimits.MAX_REPLY_SENDER_NAME_LENGTH),
            previewText = rawPreview,
            type = item.type
        )
    }

    private const val BASE64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    private val BASE64_DECODE_TABLE = IntArray(128) { -1 }.apply {
        for (i in BASE64_ALPHABET.indices) {
            this[BASE64_ALPHABET[i].code] = i
        }
    }

    fun encodeBase64(bytes: ByteArray, length: Int = bytes.size): String {
        val len = length.coerceIn(0, bytes.size)
        if (len == 0) return ""
        val outLen = ((len + 2) / 3) * 4
        val sb = StringBuilder(outLen)
        var i = 0
        while (i < len) {
            val b0 = bytes[i++].toInt() and 0xFF
            val hasB1 = i < len
            val b1 = if (hasB1) bytes[i++].toInt() and 0xFF else 0
            val hasB2 = i < len
            val b2 = if (hasB2) bytes[i++].toInt() and 0xFF else 0

            val triple = (b0 shl 16) or (b1 shl 8) or b2
            sb.append(BASE64_ALPHABET[(triple shr 18) and 0x3F])
            sb.append(BASE64_ALPHABET[(triple shr 12) and 0x3F])
            sb.append(if (hasB1) BASE64_ALPHABET[(triple shr 6) and 0x3F] else '=')
            sb.append(if (hasB2) BASE64_ALPHABET[triple and 0x3F] else '=')
        }
        return sb.toString()
    }

    fun decodeBase64(encoded: String): ByteArray {
        val clean = encoded.trim()
        if (clean.isEmpty()) return ByteArray(0)
        val out = java.io.ByteArrayOutputStream((clean.length * 3) / 4)
        var buffer = 0
        var bitsLeft = 0
        for (ch in clean) {
            if (ch == '=') break
            val code = ch.code
            if (code >= 128) continue
            val value = BASE64_DECODE_TABLE[code]
            if (value < 0) continue
            buffer = (buffer shl 6) or value
            bitsLeft += 6
            if (bitsLeft >= 8) {
                bitsLeft -= 8
                out.write((buffer shr bitsLeft) and 0xFF)
            }
        }
        return out.toByteArray()
    }

    fun splitBytesToBase64Chunks(
        bytes: ByteArray,
        rawChunkSize: Int = ChatLimits.VOICE_CHUNK_RAW_BYTES
    ): List<String> {
        if (bytes.isEmpty()) return emptyList()
        val safeChunkSize = rawChunkSize.coerceAtLeast(3)
        val result = mutableListOf<String>()
        var offset = 0
        while (offset < bytes.size) {
            val end = (offset + safeChunkSize).coerceAtMost(bytes.size)
            val slice = bytes.copyOfRange(offset, end)
            result.add(encodeBase64(slice))
            offset = end
        }
        return result
    }

    fun reassembleBase64Chunks(chunks: List<String>): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        for (chunk in chunks) {
            out.write(decodeBase64(chunk))
        }
        return out.toByteArray()
    }

    fun normalizeDigitsToWestern(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Groups multiple Firestore conversation docs belonging to the same normalized patient phone
     * (e.g. "01012345678", "+20 101-234-5678", "00201012345678") into ONE conversation row.
     * - Uses the most recent message, timestamp, and non-blank patient name.
     * - Sums unreadForPharmacist across all merged docs.
     * - Preserves all underlying doc IDs in mergedPatientIds so opening merges their timelines.
     * - Sorts strictly by lastMessageAt descending (no jumping for unread rows).
     */
    fun groupConversationsByNormalizedPhone(
        conversations: List<ChatConversation>
    ): List<ChatConversation> {
        if (conversations.isEmpty()) return emptyList()
        val grouped = linkedMapOf<String, MutableList<ChatConversation>>()
        for (conv in conversations) {
            val rawKey = conv.patientPhone.ifBlank { conv.patientId.ifBlank { conv.id } }
            val normalizedKey = normalizePhoneKey(rawKey).ifBlank { conv.id.ifBlank { conv.patientId } }
            grouped.getOrPut(normalizedKey) { mutableListOf() }.add(conv)
        }
        return grouped.map { (normalizedPhone, list) ->
            val sortedNewestFirst = list.sortedByDescending { it.lastMessageAt?.toDate()?.time ?: 0L }
            val latest = sortedNewestFirst.first()
            val mostRecentName = sortedNewestFirst
                .firstOrNull { it.patientName.isNotBlank() && !it.patientName.equals("Patient", ignoreCase = true) }
                ?.patientName
                ?: latest.patientName.ifBlank { "Patient" }
            val totalUnreadForPharmacist = sortedNewestFirst.sumOf { it.unreadForPharmacist.coerceAtLeast(0L) }
            val totalUnreadForPatient = sortedNewestFirst.sumOf { it.unreadForPatient.coerceAtLeast(0L) }
            val mergedStatus = if (sortedNewestFirst.all { it.status == ChatConversationStatus.RESOLVED }) {
                ChatConversationStatus.RESOLVED
            } else {
                ChatConversationStatus.OPEN
            }
            val rawDocIds = sortedNewestFirst
                .map { it.patientId.ifBlank { it.id } }
                .filter { it.isNotBlank() }
                .distinct()
            val primaryDocId = rawDocIds.firstOrNull() ?: normalizedPhone
            latest.copy(
                id = primaryDocId,
                patientId = primaryDocId,
                patientName = mostRecentName,
                patientPhone = normalizedPhone.ifBlank { normalizeDigitsToWestern(latest.patientPhone) },
                unreadForPharmacist = totalUnreadForPharmacist,
                unreadForPatient = totalUnreadForPatient,
                status = mergedStatus,
                mergedPatientIds = rawDocIds.ifEmpty { listOf(primaryDocId) }
            )
        }.sortedByDescending { it.lastMessageAt?.toDate()?.time ?: 0L }
    }

    /**
     * Downsamples raw MediaRecorder amplitude samples (0..32767) into [barCount] normalized bars (8..100).
     */
    fun downsampleWaveformAmplitudes(
        rawSamples: List<Int>,
        barCount: Int = ChatLimits.VOICE_WAVEFORM_BARS
    ): List<Int> {
        val count = barCount.coerceAtLeast(8)
        if (rawSamples.isEmpty()) {
            return List(count) { 18 }
        }
        val peak = rawSamples.maxOrNull()?.coerceAtLeast(1200) ?: 1200
        return List(count) { barIdx ->
            val start = (barIdx * rawSamples.size) / count
            val end = (((barIdx + 1) * rawSamples.size) / count).coerceAtLeast(start + 1).coerceAtMost(rawSamples.size)
            var maxInBucket = 0
            for (i in start until end) {
                val v = rawSamples[i].coerceAtLeast(0)
                if (v > maxInBucket) maxInBucket = v
            }
            val ratio = (maxInBucket.toFloat() / peak.toFloat()).coerceIn(0f, 1f)
            // Gentle perceptual curve so quiet speech stays clearly visible
            val curved = kotlin.math.sqrt(ratio.toDouble()).toFloat()
            (10 + (curved * 90f).toInt()).coerceIn(10, 100)
        }
    }

    /**
     * Deterministic fallback waveform for legacy voice notes recorded before waveform capture existed.
     */
    fun fallbackWaveformForId(seedId: String, barCount: Int = ChatLimits.VOICE_WAVEFORM_BARS): List<Int> {
        val count = barCount.coerceAtLeast(8)
        var hash = seedId.hashCode().toLong() and 0xFFFFFFFFL
        return List(count) { idx ->
            hash = (hash * 1664525L + 1013904223L + idx * 31L) and 0xFFFFFFFFL
            val envelope = kotlin.math.sin((idx.toFloat() / count.toFloat()) * Math.PI).toFloat().coerceIn(0.25f, 1f)
            val wave = ((hash % 75L).toInt() + 18) * envelope
            wave.toInt().coerceIn(14, 96)
        }
    }

    fun filterAndSortPharmacistConversations(
        conversations: List<ChatConversation>,
        query: String,
        filter: PharmacistChatFilter
    ): List<ChatConversation> {
        val trimmedQuery = query.trim()
        val normalizedPhoneQuery = normalizePhoneKey(trimmedQuery)
        val rawWesternQuery = normalizeDigitsToWestern(trimmedQuery)
        return conversations
            .asSequence()
            .filter { conv ->
                when (filter) {
                    PharmacistChatFilter.ALL -> true
                    PharmacistChatFilter.UNREAD -> conv.unreadForPharmacist > 0
                    PharmacistChatFilter.RESOLVED -> conv.status == ChatConversationStatus.RESOLVED
                }
            }
            .filter { conv ->
                if (trimmedQuery.isEmpty()) {
                    true
                } else {
                    val convPhoneNorm = normalizePhoneKey(conv.patientPhone)
                    val convPhoneRaw = normalizeDigitsToWestern(conv.patientPhone)
                    conv.patientName.contains(trimmedQuery, ignoreCase = true) ||
                        convPhoneRaw.contains(rawWesternQuery, ignoreCase = true) ||
                        (normalizedPhoneQuery.isNotBlank() && convPhoneNorm.contains(normalizedPhoneQuery, ignoreCase = true))
                }
            }
            .sortedByDescending { it.lastMessageAt?.toDate()?.time ?: 0L }
            .toList()
    }

    fun computeTotalUnreadForPharmacist(conversations: List<ChatConversation>): Int {
        return conversations.sumOf { it.unreadForPharmacist.coerceAtLeast(0L) }.toInt()
    }

    fun computeServicesTabBadgeCount(
        isOwner: Boolean,
        pendingOwnerBookingCount: Int,
        unreadCustomerBookingCount: Int,
        unreadPatientChatCount: Int
    ): Int {
        return if (isOwner) {
            pendingOwnerBookingCount.coerceAtLeast(0)
        } else {
            unreadCustomerBookingCount.coerceAtLeast(0) + unreadPatientChatCount.coerceAtLeast(0)
        }
    }
}

enum class PharmacistChatFilter {
    ALL,
    UNREAD,
    RESOLVED
}

data class ChatDisplayItem(
    val id: String,
    val senderId: String,
    val senderRole: String,
    val type: String,
    val text: String?,
    val caption: String?,
    val mediaUrl: String?,
    val localFilePath: String?,
    val mediaDurationSec: Int?,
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
    val isDeleted: Boolean = false,
    val status: String,
    val createdAtMillis: Long,
    val isLocalPending: Boolean = false,
    val uploadProgress: Float = 1f,
    val errorReason: String? = null
)
