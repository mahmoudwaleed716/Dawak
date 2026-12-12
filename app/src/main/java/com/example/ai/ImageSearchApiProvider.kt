package com.example.ai

import android.util.Log
import com.example.config.PharmacyConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "ImageSearchApiProvider"

/**
 * Optional generic REST Image Search API implementation (supports Serper.dev, Brave Search API, etc.).
 * Base URL and API key are configured in PharmacyConfig / .env / AI Studio Secrets panel.
 */
class ImageSearchApiProvider(
    private val baseUrlProvider: () -> String = { PharmacyConfig.IMAGE_SEARCH_API_BASE_URL },
    private val apiKeyProvider: () -> String = { PharmacyConfig.IMAGE_SEARCH_API_KEY },
    private val client: OkHttpClient = defaultClient
) : ImageSearchProvider {

    companion object {
        private val defaultClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()
        }
    }

    override val id: String = "rest_image_api"

    override fun isConfigured(): Boolean =
        baseUrlProvider().trim().isNotBlank() && apiKeyProvider().trim().isNotBlank()

    override suspend fun searchImages(query: String): List<ImageSearchCandidate> {
        if (!isConfigured()) return emptyList()
        val baseUrl = baseUrlProvider().trim()
        val apiKey = apiKeyProvider().trim()

        return withContext(Dispatchers.IO) {
            try {
                val request = buildRequest(baseUrl, apiKey, query) ?: return@withContext emptyList()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.w(TAG, "Image API HTTP ${response.code} for '$query'")
                        return@withContext emptyList()
                    }
                    val bodyStr = response.body?.string().orEmpty()
                    if (bodyStr.isBlank()) return@withContext emptyList()
                    parseCandidates(JSONObject(bodyStr))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "REST image search error for '$query'", e)
                emptyList()
            }
        }
    }

    private fun buildRequest(baseUrl: String, apiKey: String, query: String): Request? {
        val lower = baseUrl.lowercase()
        return when {
            lower.contains("serper.dev") -> {
                val payload = JSONObject().apply {
                    put("q", query)
                    put("num", 8)
                }.toString()
                Request.Builder()
                    .url(baseUrl)
                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .header("X-API-KEY", apiKey)
                    .header("Content-Type", "application/json")
                    .build()
            }
            lower.contains("brave.com") -> {
                val url = baseUrl.toHttpUrlOrNull()?.newBuilder()
                    ?.addQueryParameter("q", query)
                    ?.addQueryParameter("count", "8")
                    ?.build() ?: return null
                Request.Builder()
                    .url(url)
                    .get()
                    .header("X-Subscription-Token", apiKey)
                    .header("Accept", "application/json")
                    .build()
            }
            else -> {
                val url = baseUrl.toHttpUrlOrNull()?.newBuilder()
                    ?.addQueryParameter("q", query)
                    ?.addQueryParameter("count", "8")
                    ?.build() ?: return null
                Request.Builder()
                    .url(url)
                    .get()
                    .header("Authorization", "Bearer $apiKey")
                    .header("X-API-Key", apiKey)
                    .header("Accept", "application/json")
                    .build()
            }
        }
    }

    internal fun parseCandidates(root: JSONObject): List<ImageSearchCandidate> {
        val results = mutableListOf<ImageSearchCandidate>()
        // Serper.dev -> images[]
        extractArray(root.optJSONArray("images"), results, isSerper = true)
        // Brave Search -> results[]
        extractArray(root.optJSONArray("results"), results, isSerper = false)
        // Generic -> items[] / data[]
        extractArray(root.optJSONArray("items"), results, isSerper = false)
        extractArray(root.optJSONArray("data"), results, isSerper = false)

        return results.filter { ImageUrlValidator.validateWithReason(it.imageUrl).isValid }
    }

    private fun extractArray(
        arr: JSONArray?,
        out: MutableList<ImageSearchCandidate>,
        isSerper: Boolean
    ) {
        if (arr == null) return
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val props = obj.optJSONObject("properties")
            val imageUrl = obj.optString("imageUrl")
                .ifBlank { obj.optString("image_url") }
                .ifBlank { props?.optString("url").orEmpty() }
                .ifBlank { obj.optString("thumbnailUrl") }
                .ifBlank { obj.optString("link") }
                .trim()
            val sourcePage = obj.optString("link")
                .ifBlank { obj.optString("source_page") }
                .ifBlank { obj.optString("url") }
                .ifBlank { obj.optString("source") }
                .trim()
            val rankConfidence = (0.85 - (i * 0.08)).coerceIn(0.45, 0.90)
            val confidence = if (obj.has("confidence")) {
                obj.optDouble("confidence", rankConfidence).coerceIn(0.0, 1.0)
            } else {
                if (isSerper || props != null) rankConfidence else 0.70
            }
            if (imageUrl.isNotBlank()) {
                out.add(ImageSearchCandidate(imageUrl, sourcePage, confidence))
            }
        }
    }
}
