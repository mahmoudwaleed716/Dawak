package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiGroundingProvider"

class GeminiGroundingProvider : ImageSearchProvider {

    override val id: String = "gemini_grounding"

    private val schema = Schema.obj(
        properties = mapOf(
            "image_url" to Schema.string(
                description = "Direct image URL ending in .jpg, .jpeg, .png, or .webp for the exact product packaging, or empty string if unavailable."
            ),
            "source_page" to Schema.string(
                description = "Source webpage URL where this image was found."
            ),
            "confidence" to Schema.double(
                description = "Confidence score between 0.0 and 1.0 that the image accurately shows this exact product."
            )
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            },
            tools = listOf(Tool.googleSearch())
        )
    }

    override fun isConfigured(): Boolean = true

    override suspend fun searchImages(query: String): List<ImageSearchCandidate> {
        val prompt = """
            Find a direct, high-resolution product packaging photo URL for: "$query".
            Return ONLY JSON with keys: {"image_url": "...", "source_page": "...", "confidence": 0-1}.
            Requirements:
            - "image_url" MUST be a direct image file URL ending in .jpg, .jpeg, .png, or .webp (not an HTML webpage and not social media).
            - If no valid direct image URL is found, return {"image_url": "", "source_page": "", "confidence": 0.0}.
        """.trimIndent()

        return try {
            val response = withTimeout(45_000L) {
                model.generateContent(prompt)
            }
            val raw = response.text.orEmpty()
            if (raw.isBlank()) return emptyList()
            val json = JSONObject(raw)
            val imageUrl = json.optString("image_url", "").trim()
            val sourcePage = json.optString("source_page", "").trim()
            val confidence = json.optDouble("confidence", 0.0).coerceIn(0.0, 1.0)
            if (!ImageUrlValidator.isDirectImageExtensionAndSafeHost(imageUrl)) {
                emptyList()
            } else {
                listOf(
                    ImageSearchCandidate(
                        imageUrl = imageUrl,
                        sourcePage = sourcePage,
                        confidence = confidence
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini grounding timed out for query='$query'", e)
            emptyList()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini grounding failed for query='$query'", e)
            emptyList()
        }
    }
}
