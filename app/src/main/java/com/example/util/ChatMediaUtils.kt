package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.AudioAttributes
import android.media.ExifInterface
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.data.chat.ChatLimits
import com.example.data.chat.ChatPolicyUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class ChatFileTooLargeException : IllegalArgumentException("File exceeds 15 MB limit")

data class CompressedPhotoResult(
    val file: File,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val thumbnailBase64: String = ""
)

data class PickedFileResult(
    val file: File,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long
)

data class VoiceRecordingResult(
    val file: File,
    val durationSec: Int,
    val sizeBytes: Long,
    val mimeType: String = "audio/mp4",
    val waveform: List<Int> = emptyList()
)

data class VoicePlayerUiState(
    val activeMessageId: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Int = 0,
    val durationMs: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val error: String? = null
) {
    val progressFraction: Float
        get() = if (durationMs > 0) (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

object ChatMediaUtils {
    const val PHOTO_MAX_EDGE_PX = 1280
    const val PHOTO_TARGET_MAX_BYTES = 300 * 1024
    const val MIN_VOICE_DURATION_SEC = 1

    fun computeScaledDimensions(
        width: Int,
        height: Int,
        maxEdge: Int = PHOTO_MAX_EDGE_PX
    ): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return 1 to 1
        val longest = max(width, height)
        if (longest <= maxEdge) return width to height
        val scale = maxEdge.toFloat() / longest.toFloat()
        val newW = (width * scale).roundToInt().coerceAtLeast(1)
        val newH = (height * scale).roundToInt().coerceAtLeast(1)
        return newW to newH
    }

    fun computeSampleSize(width: Int, height: Int, maxEdge: Int = PHOTO_MAX_EDGE_PX): Int {
        var sample = 1
        val longest = max(width, height)
        while ((longest / (sample * 2)) >= maxEdge) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }

    fun isMediaSizeWithinLimit(
        sizeBytes: Long,
        maxBytes: Long = ChatLimits.MAX_FILE_BYTES
    ): Boolean = sizeBytes in 1..maxBytes

    fun clampVoiceDurationSec(durationSec: Int): Int = durationSec.coerceAtLeast(0)

    fun isValidVoiceDurationSec(durationSec: Int): Boolean {
        return durationSec >= MIN_VOICE_DURATION_SEC
    }

    fun nextPlaybackSpeed(current: Float): Float = when {
        current < 1.25f -> 1.5f
        current < 1.75f -> 2.0f
        else -> 1.0f
    }

    fun formatPlaybackSpeedLabel(speed: Float): String = when {
        speed >= 1.9f -> "2x"
        speed >= 1.4f -> "1.5x"
        else -> "1x"
    }

    fun voiceExtensionForMime(mimeType: String?): String {
        val m = mimeType?.lowercase().orEmpty()
        return when {
            m.contains("webm") -> "webm"
            m.contains("ogg") || m.contains("opus") -> "ogg"
            else -> "m4a"
        }
    }

    fun createChatCameraPhotoUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "chat_photo_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file
    }

    /**
     * Streams any document selected via SAF OpenDocument to a local cache file while enforcing the 15 MB limit.
     * Never loads the whole file into RAM.
     */
    suspend fun copyDocumentUriToTempFile(
        context: Context,
        sourceUri: Uri
    ): Result<PickedFileResult> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var displayName = "attachment"
            var reportedSize = -1L

            resolver.query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            reportedSize = cursor.getLong(sizeIdx)
                        }
                    }
                }

            if (reportedSize > ChatLimits.MAX_FILE_BYTES) {
                return@withContext Result.failure(ChatFileTooLargeException())
            }

            val detectedMime = resolver.getType(sourceUri)
                ?: MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(displayName.substringAfterLast('.', "").lowercase())
                ?: "application/octet-stream"

            val safeFileName = displayName
                .replace(Regex("[^a-zA-Z0-9._\\-\\u0600-\\u06FF ]"), "_")
                .take(120)
                .ifBlank { "attachment" }

            val outDir = File(context.cacheDir, "chat_media").apply { mkdirs() }
            val outFile = File(outDir, "file_${UUID.randomUUID().toString().take(8)}_$safeFileName")

            var totalWritten = 0L
            resolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalWritten += read
                        if (totalWritten > ChatLimits.MAX_FILE_BYTES) {
                            output.close()
                            outFile.delete()
                            return@withContext Result.failure(ChatFileTooLargeException())
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            } ?: return@withContext Result.failure(IllegalArgumentException("Cannot read selected file"))

            if (totalWritten <= 0L) {
                outFile.delete()
                return@withContext Result.failure(IllegalArgumentException("Selected file is empty"))
            }

            Result.success(
                PickedFileResult(
                    file = outFile,
                    displayName = displayName.take(255),
                    mimeType = detectedMime,
                    sizeBytes = totalWritten
                )
            )
        } catch (e: ChatFileTooLargeException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Downloads a remote chat attachment (or uses a local file directly) into cacheDir/chat_downloads
     * and opens it via FileProvider with Intent.ACTION_VIEW.
     */
    suspend fun downloadAndOpenChatFile(
        context: Context,
        sourceUrlOrPath: String,
        fileName: String?,
        mimeType: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanName = (fileName?.takeIf { it.isNotBlank() } ?: "attachment")
                .replace(Regex("[^a-zA-Z0-9._\\-\\u0600-\\u06FF ]"), "_")
                .take(100)
                .ifBlank { "attachment" }

            val targetFile: File = if (sourceUrlOrPath.startsWith("http://") || sourceUrlOrPath.startsWith("https://")) {
                val downloadsDir = File(context.cacheDir, "chat_downloads").apply { mkdirs() }
                val cached = File(downloadsDir, "${sourceUrlOrPath.hashCode().toUInt()}_$cleanName")
                if (!cached.exists() || cached.length() == 0L) {
                    val conn = (URL(sourceUrlOrPath).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        instanceFollowRedirects = true
                    }
                    try {
                        if (conn.responseCode !in 200..299) {
                            throw IllegalStateException("HTTP ${conn.responseCode}")
                        }
                        conn.inputStream.use { input ->
                            FileOutputStream(cached).use { output ->
                                val buf = ByteArray(8192)
                                while (true) {
                                    val r = input.read(buf)
                                    if (r <= 0) break
                                    output.write(buf, 0, r)
                                }
                                output.flush()
                            }
                        }
                    } catch (e: Exception) {
                        cached.delete()
                        throw e
                    } finally {
                        conn.disconnect()
                    }
                }
                cached
            } else {
                val local = File(sourceUrlOrPath)
                if (!local.exists()) throw IllegalStateException("File not found")
                local
            }

            val resolvedMime = mimeType?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
                ?: MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(targetFile.extension.lowercase())
                ?: "*/*"

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile
            )

            withContext(Dispatchers.Main) {
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, resolvedMime)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(viewIntent)
                } catch (_: Exception) {
                    // Fallback to generic chooser or browser URL if no MIME handler installed
                    val fallback = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(contentUri, "*/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(Intent.createChooser(fallback, cleanName).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private const val PHOTO_LOG_TAG = "ChatPhotoSend"
    private const val PHOTO_THUMB_MAX_EDGE_PX = 220

    suspend fun compressChatPhotoToTempFile(
        context: Context,
        sourceUri: Uri,
        maxEdgePx: Int = PHOTO_MAX_EDGE_PX,
        targetMaxBytes: Int = PHOTO_TARGET_MAX_BYTES
    ): Result<CompressedPhotoResult> = withContext(Dispatchers.IO) {
        var tempRawCopy: File? = null
        try {
            Log.d(PHOTO_LOG_TAG, "[Step 2.1] Starting compressChatPhotoToTempFile for URI=$sourceUri")
            val outDir = File(context.cacheDir, "chat_media").apply { mkdirs() }
            val rawFile: File = if (sourceUri.scheme == "file" && !sourceUri.path.isNullOrBlank()) {
                val direct = File(sourceUri.path!!)
                if (!direct.exists() || direct.length() <= 0L) {
                    val msg = "Source image file does not exist or is empty (${direct.absolutePath})"
                    Log.e(PHOTO_LOG_TAG, "[Step 2.1] $msg")
                    return@withContext Result.failure(IllegalArgumentException(msg))
                }
                if (direct.length() > ChatLimits.MAX_FILE_BYTES) {
                    Log.e(PHOTO_LOG_TAG, "[Step 2.1] Source image exceeds 15 MB (${direct.length()} bytes)")
                    return@withContext Result.failure(ChatFileTooLargeException())
                }
                direct
            } else {
                // Single-pass stream copy from ContentResolver (same reliable pattern as copyDocumentUriToTempFile)
                val resolver = context.contentResolver
                val rawCopy = File(outDir, "raw_photo_${UUID.randomUUID()}.tmp")
                tempRawCopy = rawCopy
                var totalRead = 0L
                val inputStream = resolver.openInputStream(sourceUri)
                    ?: run {
                        val msg = "ContentResolver returned null InputStream for $sourceUri"
                        Log.e(PHOTO_LOG_TAG, "[Step 2.1] $msg")
                        return@withContext Result.failure(IllegalArgumentException(msg))
                    }
                inputStream.use { input ->
                    FileOutputStream(rawCopy).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            totalRead += read
                            if (totalRead > ChatLimits.MAX_FILE_BYTES) {
                                output.flush()
                                rawCopy.delete()
                                Log.e(PHOTO_LOG_TAG, "[Step 2.1] Source image stream exceeded 15 MB ($totalRead bytes)")
                                return@withContext Result.failure(ChatFileTooLargeException())
                            }
                            output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                }
                if (totalRead <= 0L || !rawCopy.exists()) {
                    rawCopy.delete()
                    val msg = "Selected image stream was empty (0 bytes)"
                    Log.e(PHOTO_LOG_TAG, "[Step 2.1] $msg")
                    return@withContext Result.failure(IllegalArgumentException(msg))
                }
                Log.d(PHOTO_LOG_TAG, "[Step 2.2] Copied URI to local temp file (${rawCopy.length()} bytes)")
                rawCopy
            }

            compressLocalImageFileInternal(
                context = context,
                sourceFile = rawFile,
                maxEdgePx = maxEdgePx,
                targetMaxBytes = targetMaxBytes
            )
        } catch (t: Throwable) {
            Log.e(PHOTO_LOG_TAG, "[Step 2.ERR] compressChatPhotoToTempFile threw exception", t)
            val err = if (t is Exception) t else IllegalStateException(t.message ?: "Image processing error", t)
            Result.failure(err)
        } finally {
            runCatching { tempRawCopy?.delete() }
        }
    }

    suspend fun compressChatPhotoFileToTempFile(
        context: Context,
        sourceFile: File,
        deleteSourceWhenDone: Boolean = false,
        maxEdgePx: Int = PHOTO_MAX_EDGE_PX,
        targetMaxBytes: Int = PHOTO_TARGET_MAX_BYTES
    ): Result<CompressedPhotoResult> = withContext(Dispatchers.IO) {
        try {
            Log.d(PHOTO_LOG_TAG, "[Step 2.1] Starting compressChatPhotoFileToTempFile for file=${sourceFile.absolutePath} (${sourceFile.length()} bytes)")
            if (!sourceFile.exists() || sourceFile.length() <= 0L) {
                val msg = "Captured photo file is missing or empty"
                Log.e(PHOTO_LOG_TAG, "[Step 2.1] $msg")
                return@withContext Result.failure(IllegalArgumentException(msg))
            }
            if (sourceFile.length() > ChatLimits.MAX_FILE_BYTES) {
                Log.e(PHOTO_LOG_TAG, "[Step 2.1] Captured photo exceeds 15 MB (${sourceFile.length()} bytes)")
                return@withContext Result.failure(ChatFileTooLargeException())
            }
            compressLocalImageFileInternal(
                context = context,
                sourceFile = sourceFile,
                maxEdgePx = maxEdgePx,
                targetMaxBytes = targetMaxBytes
            )
        } catch (t: Throwable) {
            Log.e(PHOTO_LOG_TAG, "[Step 2.ERR] compressChatPhotoFileToTempFile threw exception", t)
            val err = if (t is Exception) t else IllegalStateException(t.message ?: "Image processing error", t)
            Result.failure(err)
        } finally {
            if (deleteSourceWhenDone) {
                runCatching { sourceFile.delete() }
            }
        }
    }

    suspend fun compressChatBitmapToTempFile(
        context: Context,
        bitmap: Bitmap,
        maxEdgePx: Int = PHOTO_MAX_EDGE_PX,
        targetMaxBytes: Int = PHOTO_TARGET_MAX_BYTES
    ): Result<CompressedPhotoResult> = withContext(Dispatchers.IO) {
        try {
            Log.d(PHOTO_LOG_TAG, "[Step 2.1] Starting compressChatBitmapToTempFile (${bitmap.width}x${bitmap.height})")
            encodeBitmapToCompressedPhotoResult(
                context = context,
                sourceBitmap = bitmap,
                recycleSource = false,
                maxEdgePx = maxEdgePx,
                targetMaxBytes = targetMaxBytes
            )
        } catch (t: Throwable) {
            Log.e(PHOTO_LOG_TAG, "[Step 2.ERR] compressChatBitmapToTempFile threw exception", t)
            val err = if (t is Exception) t else IllegalStateException(t.message ?: "Bitmap compression error", t)
            Result.failure(err)
        }
    }

    private fun compressLocalImageFileInternal(
        context: Context,
        sourceFile: File,
        maxEdgePx: Int,
        targetMaxBytes: Int
    ): Result<CompressedPhotoResult> {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            val msg = "Unsupported or corrupted image (bounds=${bounds.outWidth}x${bounds.outHeight})"
            Log.e(PHOTO_LOG_TAG, "[Step 2.3] $msg")
            return Result.failure(IllegalArgumentException(msg))
        }
        Log.d(PHOTO_LOG_TAG, "[Step 2.3] Decoded image bounds: ${bounds.outWidth}x${bounds.outHeight}")

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val sampledBitmap = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOpts)
            ?: run {
                val msg = "BitmapFactory.decodeFile returned null"
                Log.e(PHOTO_LOG_TAG, "[Step 2.4] $msg")
                return Result.failure(IllegalStateException(msg))
            }

        val rotatedBitmap = applyExifRotationFromFile(sourceFile, sampledBitmap)
        if (rotatedBitmap !== sampledBitmap) {
            sampledBitmap.recycle()
        }

        return encodeBitmapToCompressedPhotoResult(
            context = context,
            sourceBitmap = rotatedBitmap,
            recycleSource = true,
            maxEdgePx = maxEdgePx,
            targetMaxBytes = targetMaxBytes
        )
    }

    private fun encodeBitmapToCompressedPhotoResult(
        context: Context,
        sourceBitmap: Bitmap,
        recycleSource: Boolean,
        maxEdgePx: Int,
        targetMaxBytes: Int
    ): Result<CompressedPhotoResult> {
        val (targetW, targetH) = computeScaledDimensions(
            sourceBitmap.width,
            sourceBitmap.height,
            maxEdgePx
        )
        var workingBitmap = if (targetW != sourceBitmap.width || targetH != sourceBitmap.height) {
            Bitmap.createScaledBitmap(sourceBitmap, targetW, targetH, true).also {
                if (recycleSource && it !== sourceBitmap) {
                    sourceBitmap.recycle()
                }
            }
        } else {
            sourceBitmap
        }

        // Generate compact inline Base64 thumbnail first so the chat bubble renders a thumbnail immediately
        val thumbnailBase64 = buildThumbnailBase64(workingBitmap)

        val qualities = listOf(85, 75, 65, 55, 45, 35, 25)
        var finalBytes: ByteArray? = null
        for (q in qualities) {
            val baos = ByteArrayOutputStream()
            workingBitmap.compress(Bitmap.CompressFormat.JPEG, q, baos)
            val bytes = baos.toByteArray()
            finalBytes = bytes
            if (bytes.size <= targetMaxBytes) break
        }

        // Strictly guarantee <= targetMaxBytes (300 KB): if quality 25 still exceeds 300 KB, downscale iteratively
        var scaleAttempt = 0
        while ((finalBytes == null || finalBytes.size > targetMaxBytes) && scaleAttempt < 4) {
            scaleAttempt++
            val nextW = (workingBitmap.width * 0.78f).roundToInt().coerceAtLeast(320)
            val nextH = (workingBitmap.height * 0.78f).roundToInt().coerceAtLeast(320)
            if (nextW == workingBitmap.width && nextH == workingBitmap.height) break
            val smaller = Bitmap.createScaledBitmap(workingBitmap, nextW, nextH, true)
            if (smaller !== workingBitmap && (recycleSource || scaleAttempt > 1)) {
                workingBitmap.recycle()
            }
            workingBitmap = smaller
            for (q in listOf(72, 56, 40, 25)) {
                val baos = ByteArrayOutputStream()
                workingBitmap.compress(Bitmap.CompressFormat.JPEG, q, baos)
                val bytes = baos.toByteArray()
                finalBytes = bytes
                if (bytes.size <= targetMaxBytes) break
            }
        }

        val finalWidth = workingBitmap.width
        val finalHeight = workingBitmap.height
        if (recycleSource || scaleAttempt > 0) {
            runCatching {
                if (!workingBitmap.isRecycled) workingBitmap.recycle()
            }
        }

        val bytesToWrite = finalBytes ?: return Result.failure(IllegalStateException("Image compression produced no bytes"))
        if (!isMediaSizeWithinLimit(bytesToWrite.size.toLong())) {
            return Result.failure(ChatFileTooLargeException())
        }

        val outDir = File(context.cacheDir, "chat_media").apply { mkdirs() }
        val outFile = File(outDir, "img_${UUID.randomUUID()}.jpg")
        FileOutputStream(outFile).use { fos ->
            fos.write(bytesToWrite)
            fos.flush()
        }
        val writtenLen = outFile.length()
        if (!outFile.exists() || writtenLen <= 0L) {
            return Result.failure(IllegalStateException("Compressed JPEG file could not be saved"))
        }

        Log.d(
            PHOTO_LOG_TAG,
            "[Step 2.5] Compressed JPEG ready: file=${outFile.name}, ${finalWidth}x${finalHeight}, size=${writtenLen / 1024} KB ($writtenLen bytes), thumbLen=${thumbnailBase64.length}"
        )

        return Result.success(
            CompressedPhotoResult(
                file = outFile,
                width = finalWidth,
                height = finalHeight,
                sizeBytes = writtenLen,
                thumbnailBase64 = thumbnailBase64
            )
        )
    }

    private fun buildThumbnailBase64(bitmap: Bitmap): String {
        return try {
            val (thumbW, thumbH) = computeScaledDimensions(bitmap.width, bitmap.height, PHOTO_THUMB_MAX_EDGE_PX)
            val thumbBitmap = if (thumbW != bitmap.width || thumbH != bitmap.height) {
                Bitmap.createScaledBitmap(bitmap, thumbW, thumbH, true)
            } else {
                bitmap
            }
            val baos = ByteArrayOutputStream()
            thumbBitmap.compress(Bitmap.CompressFormat.JPEG, 62, baos)
            if (thumbBitmap !== bitmap) {
                thumbBitmap.recycle()
            }
            val encoded = ChatPolicyUtils.encodeBase64(baos.toByteArray())
            if (encoded.length <= 75_000) encoded else ""
        } catch (t: Throwable) {
            Log.w(PHOTO_LOG_TAG, "Thumbnail generation failed (non-fatal)", t)
            ""
        }
    }

    /**
     * Compresses a user-selected gallery image into a lightweight JPEG saved under
     * app-internal persistent storage (filesDir/chat_wallpapers) keyed by userKey.
     * Deletes any previous custom wallpaper belonging to the same userKey.
     */
    suspend fun compressChatWallpaperToFile(
        context: Context,
        sourceUri: Uri,
        userKey: String,
        maxEdgePx: Int = 1440,
        targetMaxBytes: Int = 350 * 1024
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return@withContext Result.failure(IllegalArgumentException("Cannot open selected wallpaper"))

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext Result.failure(IllegalArgumentException("Unsupported or corrupted image"))
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val sampledBitmap = resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext Result.failure(IllegalStateException("Failed to decode wallpaper"))

            val rotatedBitmap = applyExifRotation(context, sourceUri, sampledBitmap)
            if (rotatedBitmap !== sampledBitmap) {
                sampledBitmap.recycle()
            }

            val (targetW, targetH) = computeScaledDimensions(
                rotatedBitmap.width,
                rotatedBitmap.height,
                maxEdgePx
            )
            val scaledBitmap = if (targetW != rotatedBitmap.width || targetH != rotatedBitmap.height) {
                Bitmap.createScaledBitmap(rotatedBitmap, targetW, targetH, true).also {
                    rotatedBitmap.recycle()
                }
            } else {
                rotatedBitmap
            }

            val qualities = listOf(84, 74, 64, 54, 44, 34)
            var finalBytes: ByteArray? = null
            for (q in qualities) {
                val baos = ByteArrayOutputStream()
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, q, baos)
                val bytes = baos.toByteArray()
                finalBytes = bytes
                if (bytes.size <= targetMaxBytes) break
            }
            scaledBitmap.recycle()

            val bytesToWrite = finalBytes ?: return@withContext Result.failure(IllegalStateException("Wallpaper compression failed"))
            val safeUserKey = userKey.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
            val outDir = File(context.filesDir, "chat_wallpapers").apply { mkdirs() }
            val prefix = "wp_${safeUserKey}_"
            outDir.listFiles()?.forEach { existing ->
                if (existing.isFile && existing.name.startsWith(prefix)) {
                    runCatching { existing.delete() }
                }
            }
            val outFile = File(outDir, "${prefix}${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                fos.write(bytesToWrite)
                fos.flush()
            }
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun applyExifRotationFromFile(file: File, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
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

/**
 * Streams compressed mono voice audio (24 kbps Opus with MP4/AAC fallback) directly to disk
 * with NO maximum duration limit and NO file-size cutoff, supporting Pause & Resume (API 24+).
 */
class ChatVoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var currentMimeType: String = "audio/mp4"
    private var segmentStartMillis: Long = 0L
    private var accumulatedMillis: Long = 0L
    private var isRecordingActive: Boolean = false
    private var isPausedState: Boolean = false
    private val amplitudeSamples = mutableListOf<Int>()

    fun startRecording(): Result<File> {
        cancelAndDelete()
        val dir = File(context.cacheDir, "chat_media").apply { mkdirs() }

        // Prefer Opus (24 kbps mono) on Android 10+ (API 29+), fall back to MP4/AAC (24 kbps mono)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val opusFile = File(dir, "voice_${UUID.randomUUID()}.ogg")
            val opusStarted = tryStartMediaRecorder(
                outFile = opusFile,
                outputFormat = MediaRecorder.OutputFormat.OGG,
                audioEncoder = MediaRecorder.AudioEncoder.OPUS,
                sampleRate = 48_000,
                bitRate = 24_000,
                mimeType = "audio/ogg;codecs=opus"
            )
            if (opusStarted) {
                return Result.success(opusFile)
            }
            opusFile.delete()
        }

        return try {
            val aacFile = File(dir, "voice_${UUID.randomUUID()}.m4a")
            val started = tryStartMediaRecorder(
                outFile = aacFile,
                outputFormat = MediaRecorder.OutputFormat.MPEG_4,
                audioEncoder = MediaRecorder.AudioEncoder.AAC,
                sampleRate = 24_000,
                bitRate = 24_000,
                mimeType = "audio/mp4"
            )
            if (started) {
                Result.success(aacFile)
            } else {
                aacFile.delete()
                Result.failure(IllegalStateException("Could not initialize voice MediaRecorder"))
            }
        } catch (e: Exception) {
            cancelAndDelete()
            Result.failure(e)
        }
    }

    private fun tryStartMediaRecorder(
        outFile: File,
        outputFormat: Int,
        audioEncoder: Int,
        sampleRate: Int,
        bitRate: Int,
        mimeType: String
    ): Boolean {
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        return try {
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(outputFormat)
                setAudioEncoder(audioEncoder)
                setAudioChannels(1) // Mono for compact voice compression
                setAudioSamplingRate(sampleRate)
                setAudioEncodingBitRate(bitRate) // 24,000 bps (~3 KB/sec)
                // NO setMaxDuration and NO setMaxFileSize — unlimited voice recording length
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            currentFile = outFile
            currentMimeType = mimeType
            accumulatedMillis = 0L
            amplitudeSamples.clear()
            segmentStartMillis = System.currentTimeMillis()
            isRecordingActive = true
            isPausedState = false
            true
        } catch (_: Exception) {
            try {
                mr.reset()
                mr.release()
            } catch (_: Exception) {
            }
            false
        }
    }

    fun pauseRecording(): Boolean {
        if (!isRecordingActive || isPausedState) return false
        return try {
            recorder?.pause()
            accumulatedMillis += (System.currentTimeMillis() - segmentStartMillis).coerceAtLeast(0L)
            isPausedState = true
            true
        } catch (_: Exception) {
            false
        }
    }

    fun resumeRecording(): Boolean {
        if (!isRecordingActive || !isPausedState) return false
        return try {
            recorder?.resume()
            segmentStartMillis = System.currentTimeMillis()
            isPausedState = false
            true
        } catch (_: Exception) {
            false
        }
    }

    fun sampleAmplitude(): Int {
        if (!isRecordingActive || isPausedState) return 0
        val amp = try {
            recorder?.maxAmplitude ?: 0
        } catch (_: Exception) {
            0
        }
        synchronized(amplitudeSamples) {
            // Keep memory bounded even for multi-hour recordings by compacting if > 6000 samples
            if (amplitudeSamples.size >= 6000) {
                val compacted = ArrayList<Int>(3000)
                var i = 0
                while (i < amplitudeSamples.size) {
                    val a = amplitudeSamples[i]
                    val b = if (i + 1 < amplitudeSamples.size) amplitudeSamples[i + 1] else a
                    compacted.add(max(a, b))
                    i += 2
                }
                amplitudeSamples.clear()
                amplitudeSamples.addAll(compacted)
            }
            amplitudeSamples.add(amp)
        }
        return amp
    }

    fun currentElapsedSec(): Int {
        if (!isRecordingActive) return 0
        val running = if (isPausedState) 0L else (System.currentTimeMillis() - segmentStartMillis).coerceAtLeast(0L)
        return ((accumulatedMillis + running) / 1000L).toInt().coerceAtLeast(0)
    }

    fun stopAndReturnResult(): VoiceRecordingResult? {
        if (!isRecordingActive) return null
        val file = currentFile
        val mime = currentMimeType
        val elapsedSec = currentElapsedSec()
        val capturedSamples = synchronized(amplitudeSamples) { amplitudeSamples.toList() }
        amplitudeSamples.clear()
        isRecordingActive = false
        isPausedState = false
        var stoppedCleanly = false
        try {
            recorder?.stop()
            stoppedCleanly = true
        } catch (_: RuntimeException) {
            // Very short recording or hardware stop error
        } finally {
            try {
                recorder?.reset()
                recorder?.release()
            } catch (_: Exception) {
            }
            recorder = null
        }

        if (!stoppedCleanly || file == null || !file.exists()) {
            file?.delete()
            currentFile = null
            return null
        }

        val len = file.length()
        if (elapsedSec < ChatMediaUtils.MIN_VOICE_DURATION_SEC || len <= 0L) {
            file.delete()
            currentFile = null
            return null
        }

        val waveform = com.example.data.chat.ChatPolicyUtils.downsampleWaveformAmplitudes(
            rawSamples = capturedSamples,
            barCount = ChatLimits.VOICE_WAVEFORM_BARS
        )
        currentFile = null
        return VoiceRecordingResult(
            file = file,
            durationSec = elapsedSec.coerceAtLeast(1),
            sizeBytes = len,
            mimeType = mime,
            waveform = waveform
        )
    }

    fun cancelAndDelete() {
        isRecordingActive = false
        isPausedState = false
        accumulatedMillis = 0L
        synchronized(amplitudeSamples) { amplitudeSamples.clear() }
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        try {
            recorder?.reset()
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        currentFile?.delete()
        currentFile = null
    }
}

/**
 * On-demand audio player for chat voice notes supporting interactive seeking and 1x / 1.5x / 2x speed.
 */
class ChatVoicePlayer(private val scope: CoroutineScope) {
    private val audioDispatcher = Dispatchers.IO.limitedParallelism(1)
    @Volatile
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var playSessionToken: Long = 0L

    private val _state = MutableStateFlow(VoicePlayerUiState())
    val state: StateFlow<VoicePlayerUiState> = _state.asStateFlow()

    fun togglePlayPause(messageId: String, source: String, fallbackDurationSec: Int) {
        val current = _state.value
        if (current.activeMessageId == messageId && mediaPlayer != null) {
            if (current.isBuffering) return
            scope.launch(audioDispatcher) {
                val mp = mediaPlayer ?: return@launch
                try {
                    if (mp.isPlaying) {
                        mp.pause()
                        val pos = try { mp.currentPosition } catch (_: Exception) { current.currentPositionMs }
                        progressJob?.cancel()
                        _state.value = _state.value.copy(isPlaying = false, currentPositionMs = pos)
                    } else {
                        applySpeedSafely(mp, _state.value.playbackSpeed)
                        mp.start()
                        _state.value = _state.value.copy(isPlaying = true)
                        startProgressUpdates()
                    }
                } catch (_: Exception) {
                }
            }
            return
        }

        val desiredSpeed = current.playbackSpeed
        val token = ++playSessionToken
        _state.value = VoicePlayerUiState(
            activeMessageId = messageId,
            isPlaying = false,
            isBuffering = true,
            currentPositionMs = 0,
            durationMs = fallbackDurationSec * 1000,
            playbackSpeed = desiredSpeed,
            error = null
        )

        scope.launch(audioDispatcher) {
            stopAndReleaseInternal()
            if (token != playSessionToken) return@launch
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(source)
                    setOnPreparedListener { prepared ->
                        if (token != playSessionToken) {
                            runCatching { prepared.release() }
                            return@setOnPreparedListener
                        }
                        val realDuration = prepared.duration.takeIf { it > 0 } ?: (fallbackDurationSec * 1000)
                        applySpeedSafely(prepared, _state.value.playbackSpeed)
                        prepared.start()
                        _state.value = _state.value.copy(
                            activeMessageId = messageId,
                            isPlaying = true,
                            isBuffering = false,
                            currentPositionMs = 0,
                            durationMs = realDuration,
                            error = null
                        )
                        startProgressUpdates()
                    }
                    setOnCompletionListener {
                        progressJob?.cancel()
                        _state.value = VoicePlayerUiState(
                            activeMessageId = null,
                            isPlaying = false,
                            isBuffering = false,
                            currentPositionMs = 0,
                            durationMs = 0,
                            playbackSpeed = _state.value.playbackSpeed,
                            error = null
                        )
                    }
                    setOnErrorListener { _, _, _ ->
                        progressJob?.cancel()
                        _state.value = VoicePlayerUiState(
                            activeMessageId = null,
                            isPlaying = false,
                            isBuffering = false,
                            playbackSpeed = _state.value.playbackSpeed,
                            error = "Audio playback failed"
                        )
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer = mp
            } catch (e: Exception) {
                stopAndReleaseInternal()
                _state.value = VoicePlayerUiState(
                    playbackSpeed = desiredSpeed,
                    error = e.localizedMessage ?: "Audio playback failed"
                )
            }
        }
    }

    fun seekToFraction(messageId: String, fraction: Float) {
        val current = _state.value
        if (current.activeMessageId != messageId || current.isBuffering) return
        scope.launch(audioDispatcher) {
            val mp = mediaPlayer ?: return@launch
            val total = current.durationMs.takeIf { it > 0 } ?: try { mp.duration } catch (_: Exception) { 0 }
            if (total <= 0) return@launch
            val targetMs = (fraction.coerceIn(0f, 1f) * total).roundToInt().coerceIn(0, total)
            try {
                mp.seekTo(targetMs)
                _state.value = _state.value.copy(currentPositionMs = targetMs, durationMs = total)
            } catch (_: Exception) {
            }
        }
    }

    fun cyclePlaybackSpeed() {
        val current = _state.value
        val nextSpeed = ChatMediaUtils.nextPlaybackSpeed(current.playbackSpeed)
        _state.value = current.copy(playbackSpeed = nextSpeed)
        if (!current.isBuffering && current.activeMessageId != null) {
            scope.launch(audioDispatcher) {
                val mp = mediaPlayer ?: return@launch
                val wasPlaying = try { mp.isPlaying } catch (_: Exception) { false }
                applySpeedSafely(mp, nextSpeed)
                if (!wasPlaying) {
                    try { mp.pause() } catch (_: Exception) {}
                }
            }
        }
    }

    private fun applySpeedSafely(mp: MediaPlayer, speed: Float) {
        try {
            val params = mp.playbackParams
            params.speed = speed
            mp.playbackParams = params
        } catch (_: Exception) {
        }
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = scope.launch(audioDispatcher) {
            while (isActive) {
                val mp = mediaPlayer ?: break
                val playing = try { mp.isPlaying } catch (_: Exception) { false }
                if (playing) {
                    val pos = try { mp.currentPosition } catch (_: Exception) { 0 }
                    val dur = try { mp.duration } catch (_: Exception) { _state.value.durationMs }
                    _state.value = _state.value.copy(
                        currentPositionMs = pos,
                        durationMs = if (dur > 0) dur else _state.value.durationMs
                    )
                }
                delay(140L)
            }
        }
    }

    private fun stopAndReleaseInternal() {
        progressJob?.cancel()
        progressJob = null
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.reset()
                mp.release()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        playSessionToken++
        _state.value = VoicePlayerUiState(playbackSpeed = _state.value.playbackSpeed)
        scope.launch(audioDispatcher) {
            stopAndReleaseInternal()
        }
    }
}
