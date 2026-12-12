package com.example.ai

import android.graphics.BitmapFactory
import android.util.Log
import com.example.config.PharmacyConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit

private const val TAG = "ImageUrlValidator"

data class ValidationResult(
    val isValid: Boolean,
    val reason: String = ""
)

object ImageUrlValidator {

    private val ALLOWED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")

    private val BLOCKED_SOCIAL_HOSTS = listOf(
        "facebook.com", "fbcdn.net", "fbsbx.com",
        "instagram.com", "cdninstagram.com",
        "tiktok.com", "tiktokcdn.com",
        "twitter.com", "x.com", "twimg.com",
        "pinterest.com", "pinimg.com",
        "reddit.com", "redd.it", "redditmedia.com",
        "youtube.com", "youtu.be", "ytimg.com",
        "linkedin.com", "licdn.com",
        "snapchat.com", "threads.net"
    )

    private val defaultClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun validateWithReason(rawUrl: String): ValidationResult {
        val url = rawUrl.trim()
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            return ValidationResult(false, "Invalid URL schema (must be http/https)")
        }
        return try {
            val uri = URI(url)
            val host = uri.host?.lowercase()?.trim().orEmpty()
            if (host.isBlank()) return ValidationResult(false, "Blank URL host")
            if (BLOCKED_SOCIAL_HOSTS.any { blocked -> host == blocked || host.endsWith(".$blocked") }) {
                return ValidationResult(false, "Blocked social media host: $host")
            }
            val path = uri.path?.lowercase().orEmpty()
            val dotIdx = path.lastIndexOf('.')
            if (dotIdx < 0 || dotIdx == path.lastIndex) {
                return ValidationResult(false, "Missing direct image extension (.jpg/.png/.webp)")
            }
            val ext = path.substring(dotIdx + 1)
            if (ext !in ALLOWED_EXTENSIONS) {
                return ValidationResult(false, "Unsupported file extension: .$ext")
            }
            ValidationResult(true)
        } catch (e: Exception) {
            ValidationResult(false, "Malformed URL: ${e.localizedMessage}")
        }
    }

    suspend fun verifyLoadsAsValidImageWithReason(
        rawUrl: String,
        client: OkHttpClient = defaultClient,
        minWidth: Int = PharmacyConfig.MIN_IMAGE_WIDTH_PX,
        minHeight: Int = PharmacyConfig.MIN_IMAGE_HEIGHT_PX
    ): ValidationResult = withContext(Dispatchers.IO) {
        val basicCheck = validateWithReason(rawUrl)
        if (!basicCheck.isValid) return@withContext basicCheck

        val request = Request.Builder()
            .url(rawUrl.trim())
            .get()
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36"
            )
            .header("Accept", "image/webp,image/png,image/jpeg,image/*;q=0.8")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (response.code != 200) {
                    return@withContext ValidationResult(false, "HTTP ${response.code} error")
                }
                val contentType = response.header("Content-Type")?.lowercase().orEmpty()
                val mediaType = response.body?.contentType()?.toString()?.lowercase().orEmpty()
                val effectiveType = contentType.ifBlank { mediaType }
                if (!effectiveType.startsWith("image/")) {
                    return@withContext ValidationResult(false, "Non-image Content-Type: $effectiveType")
                }
                val body = response.body ?: return@withContext ValidationResult(false, "Empty response body")
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                body.byteStream().use { stream ->
                    BitmapFactory.decodeStream(stream, null, options)
                }
                val validBounds = options.outWidth >= minWidth && options.outHeight >= minHeight
                if (!validBounds) {
                    return@withContext ValidationResult(
                        false,
                        "Resolution ${options.outWidth}x${options.outHeight} below minimum ${minWidth}x${minHeight}"
                    )
                }
                ValidationResult(true)
            }
        } catch (e: Exception) {
            ValidationResult(false, "Network error: ${e.javaClass.simpleName} - ${e.message}")
        }
    }

    suspend fun isDirectImageExtensionAndSafeHost(rawUrl: String): Boolean =
        validateWithReason(rawUrl).isValid

    suspend fun verifyLoadsAsValidImage(
        rawUrl: String,
        client: OkHttpClient = defaultClient,
        minWidth: Int = PharmacyConfig.MIN_IMAGE_WIDTH_PX,
        minHeight: Int = PharmacyConfig.MIN_IMAGE_HEIGHT_PX
    ): Boolean = verifyLoadsAsValidImageWithReason(rawUrl, client, minWidth, minHeight).isValid
}
