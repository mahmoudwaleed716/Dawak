package com.example.util

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

sealed class PhotoValidationResult {
    data class Valid(
        val bitmap: Bitmap,
        val mimeType: String,
        val byteSize: Long
    ) : PhotoValidationResult()

    data class Invalid(val reason: PhotoValidationError) : PhotoValidationResult()
}

enum class PhotoValidationError {
    UNSUPPORTED_FORMAT,
    FILE_TOO_LARGE,
    READ_FAILED
}

sealed class PhotoSaveResult {
    data class Success(val filePath: String, val byteSize: Long) : PhotoSaveResult()
    data object WriteFailed : PhotoSaveResult()
}

object ProfilePhotoStorage {
    const val MAX_FILE_BYTES: Long = 8L * 1024L * 1024L // 8 MB
    const val OUTPUT_DIMENSION_PX = 512
    const val COMPRESSION_QUALITY = 82 // ~0.8
    private const val MAX_DECODE_EDGE_PX = 1600
    private const val PROFILE_PHOTOS_DIR = "profile_photos"
    private const val CAMERA_CACHE_DIR = "camera"

    private val ALLOWED_MIME_TYPES = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp"
    )

    private val ALLOWED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")

    fun createTempCameraUri(context: Context): Uri {
        val cameraDir = File(context.cacheDir, CAMERA_CACHE_DIR).apply { mkdirs() }
        val captureFile = File(cameraDir, "avatar_capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            captureFile
        )
    }

    fun cleanupCameraCache(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, CAMERA_CACHE_DIR)
            if (dir.exists()) {
                dir.listFiles()?.forEach { file ->
                    if (System.currentTimeMillis() - file.lastModified() > 3_600_000L) {
                        file.delete()
                    }
                }
            }
        }
    }

    suspend fun loadAndValidatePhoto(
        context: Context,
        uri: Uri
    ): PhotoValidationResult = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val reportedSize = queryUriSize(resolver, uri)
            if (reportedSize != null && reportedSize > MAX_FILE_BYTES) {
                return@withContext PhotoValidationResult.Invalid(PhotoValidationError.FILE_TOO_LARGE)
            }

            val bytes = readBytesWithCap(resolver, uri, MAX_FILE_BYTES)
                ?: return@withContext PhotoValidationResult.Invalid(PhotoValidationError.READ_FAILED)

            if (bytes.size.toLong() > MAX_FILE_BYTES) {
                return@withContext PhotoValidationResult.Invalid(PhotoValidationError.FILE_TOO_LARGE)
            }

            val detectedFormat = detectSupportedFormat(resolver, uri, bytes)
                ?: return@withContext PhotoValidationResult.Invalid(PhotoValidationError.UNSUPPORTED_FORMAT)

            val decoded = decodeSubsampledBitmap(bytes)
                ?: return@withContext PhotoValidationResult.Invalid(PhotoValidationError.READ_FAILED)

            val oriented = applyExifOrientation(decoded, bytes)
            PhotoValidationResult.Valid(
                bitmap = oriented,
                mimeType = detectedFormat,
                byteSize = bytes.size.toLong()
            )
        } catch (_: OutOfMemoryError) {
            PhotoValidationResult.Invalid(PhotoValidationError.READ_FAILED)
        } catch (_: Exception) {
            PhotoValidationResult.Invalid(PhotoValidationError.READ_FAILED)
        }
    }

    /**
     * Validates MIME type / extension AND inspects file magic bytes so only JPG, JPEG, PNG, and WEBP pass.
     */
    internal fun detectSupportedFormat(
        resolver: ContentResolver?,
        uri: Uri?,
        bytes: ByteArray
    ): String? {
        val magicMime = detectMagicMime(bytes)
        if (magicMime != null) return magicMime

        val resolverMime = uri?.let { resolver?.getType(it)?.lowercase() }
        if (resolverMime in ALLOWED_MIME_TYPES) return resolverMime

        val pathExt = uri?.lastPathSegment?.substringAfterLast('.', "")?.lowercase().orEmpty()
        if (pathExt in ALLOWED_EXTENSIONS) {
            return when (pathExt) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                else -> "image/jpeg"
            }
        }
        return null
    }

    internal fun detectMagicMime(bytes: ByteArray): String? {
        if (bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        ) {
            return "image/jpeg"
        }
        if (bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() &&
            bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() &&
            bytes[7] == 0x0A.toByte()
        ) {
            return "image/png"
        }
        if (bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() &&
            bytes[11] == 'P'.code.toByte()
        ) {
            return "image/webp"
        }
        return null
    }

    suspend fun cropCompressAndSave(
        context: Context,
        userId: Long,
        source: Bitmap,
        offsetX: Float,
        offsetY: Float,
        zoom: Float,
        viewportSizePx: Float,
        previousPhotoPath: String = ""
    ): PhotoSaveResult = withContext(Dispatchers.IO) {
        var cropped: Bitmap? = null
        try {
            cropped = cropSquareForCircularViewport(
                source = source,
                offsetX = offsetX,
                offsetY = offsetY,
                zoom = zoom,
                viewportSizePx = viewportSizePx,
                outputSizePx = OUTPUT_DIMENSION_PX
            )

            val dir = File(context.filesDir, PROFILE_PHOTOS_DIR).apply { mkdirs() }
            val file = File(dir, "user_${userId}_${System.currentTimeMillis()}.webp")

            val compressedBytes = compressBitmap(cropped)
                ?: return@withContext PhotoSaveResult.WriteFailed

            FileOutputStream(file).use { out ->
                out.write(compressedBytes)
                out.flush()
            }

            if (previousPhotoPath.isNotBlank() && previousPhotoPath != file.absolutePath) {
                deleteStoredPhoto(context, previousPhotoPath)
            }

            PhotoSaveResult.Success(
                filePath = file.absolutePath,
                byteSize = file.length()
            )
        } catch (_: Exception) {
            PhotoSaveResult.WriteFailed
        } finally {
            cropped?.recycle()
        }
    }

    fun cropSquareForCircularViewport(
        source: Bitmap,
        offsetX: Float,
        offsetY: Float,
        zoom: Float,
        viewportSizePx: Float,
        outputSizePx: Int = OUTPUT_DIMENSION_PX
    ): Bitmap {
        val safeViewport = max(1f, viewportSizePx)
        val imgW = source.width.toFloat().coerceAtLeast(1f)
        val imgH = source.height.toFloat().coerceAtLeast(1f)
        val baseScale = max(safeViewport / imgW, safeViewport / imgH)
        val totalScale = baseScale * zoom.coerceIn(1f, 4f)

        val maxOffsetX = max(0f, (imgW * totalScale - safeViewport) / 2f)
        val maxOffsetY = max(0f, (imgH * totalScale - safeViewport) / 2f)
        val clampedX = offsetX.coerceIn(-maxOffsetX, maxOffsetX)
        val clampedY = offsetY.coerceIn(-maxOffsetY, maxOffsetY)

        val srcCenterX = imgW / 2f - clampedX / totalScale
        val srcCenterY = imgH / 2f - clampedY / totalScale
        val halfCropSrc = (safeViewport / 2f) / totalScale

        val srcLeft = (srcCenterX - halfCropSrc).coerceIn(0f, max(0f, imgW - 1f))
        val srcTop = (srcCenterY - halfCropSrc).coerceIn(0f, max(0f, imgH - 1f))
        val srcRight = (srcCenterX + halfCropSrc).coerceIn(srcLeft + 1f, imgW)
        val srcBottom = (srcCenterY + halfCropSrc).coerceIn(srcTop + 1f, imgH)

        val srcRect = Rect(
            srcLeft.roundToInt(),
            srcTop.roundToInt(),
            srcRight.roundToInt().coerceAtLeast(srcLeft.roundToInt() + 1),
            srcBottom.roundToInt().coerceAtLeast(srcTop.roundToInt() + 1)
        )
        val dstRect = RectF(0f, 0f, outputSizePx.toFloat(), outputSizePx.toFloat())

        val output = Bitmap.createBitmap(outputSizePx, outputSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return output
    }

    fun deleteStoredPhoto(context: Context, photoPath: String): Boolean {
        if (photoPath.isBlank()) return false
        return runCatching {
            val target = File(photoPath).canonicalFile
            val allowedRoot = File(context.filesDir, PROFILE_PHOTOS_DIR).canonicalFile
            if (target.path.startsWith(allowedRoot.path) && target.exists()) {
                target.delete()
            } else {
                false
            }
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun compressBitmap(bitmap: Bitmap): ByteArray? {
        val baos = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }
        val ok = runCatching {
            bitmap.compress(format, COMPRESSION_QUALITY, baos)
        }.getOrDefault(false)

        if (ok && baos.size() > 0) {
            return baos.toByteArray()
        }
        baos.reset()
        val jpegOk = bitmap.compress(Bitmap.CompressFormat.JPEG, COMPRESSION_QUALITY, baos)
        return if (jpegOk && baos.size() > 0) baos.toByteArray() else null
    }

    private fun queryUriSize(resolver: ContentResolver, uri: Uri): Long? {
        if (uri.scheme == ContentResolver.SCHEME_FILE) {
            val f = uri.path?.let { File(it) }
            if (f != null && f.exists()) return f.length()
        }
        return runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && cursor.moveToFirst() && !cursor.isNull(idx)) {
                    cursor.getLong(idx)
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun readBytesWithCap(resolver: ContentResolver, uri: Uri, maxBytes: Long): ByteArray? {
        resolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(16 * 1024)
            val out = ByteArrayOutputStream()
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    // Return oversized array indicator so caller returns FILE_TOO_LARGE
                    out.write(buffer, 0, min(read, 64))
                    return ByteArray(maxBytes.toInt() + 1)
                }
                out.write(buffer, 0, read)
            }
            return out.toByteArray()
        }
        return null
    }

    private fun decodeSubsampledBitmap(bytes: ByteArray): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sampleSize = 1
        while (rawW / sampleSize > MAX_DECODE_EDGE_PX || rawH / sampleSize > MAX_DECODE_EDGE_PX) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    private fun applyExifOrientation(bitmap: Bitmap, bytes: ByteArray): Bitmap {
        val orientation = runCatching {
            ByteArrayInputStream(bytes).use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }

        return runCatching {
            val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (transformed != bitmap) bitmap.recycle()
            transformed
        }.getOrDefault(bitmap)
    }
}
