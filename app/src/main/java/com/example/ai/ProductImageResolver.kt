package com.example.ai

import com.example.config.ImageProviderKind
import com.example.config.PharmacyConfig
import com.example.data.local.ImageCacheEntity
import com.example.data.local.ImageStatus
import com.example.data.local.ProductEntity
import com.example.data.repository.PharmacyRepository
import kotlinx.coroutines.CancellationException

class ProductImageResolver(
    private val repository: PharmacyRepository,
    private val geminiProvider: ImageSearchProvider = GeminiGroundingProvider(),
    private val restApiProvider: ImageSearchProvider = ImageSearchApiProvider(),
    private val validatorWithReason: suspend (String) -> ValidationResult = { url -> ImageUrlValidator.verifyLoadsAsValidImageWithReason(url) }
) {
    private fun orderedProviders(activeKind: ImageProviderKind = PharmacyConfig.ACTIVE_IMAGE_PROVIDER): List<ImageSearchProvider> {
        val list = when (activeKind) {
            ImageProviderKind.GEMINI_GROUNDING -> listOf(geminiProvider, restApiProvider)
            ImageProviderKind.REST_IMAGE_API -> listOf(restApiProvider, geminiProvider)
        }
        return list.filter { it.isConfigured() }
    }

    suspend fun resolveForProduct(
        product: ProductEntity,
        customQuery: String? = null,
        bypassCache: Boolean = false
    ): ResolvedProductImage {
        if (!bypassCache) {
            val cached = repository.getCachedImageByProductId(product.id)
            if (cached != null) {
                return ResolvedProductImage(
                    productId = product.id,
                    queryUsed = cached.queryUsed,
                    imageUrl = cached.imageUrl,
                    sourcePage = cached.sourcePage,
                    confidence = cached.confidence,
                    status = cached.status,
                    failureReason = cached.failureReason,
                    fromCache = true
                )
            }
        }

        val query = buildProductImageQuery(product, customQuery)
        var verifiedResult: ResolvedProductImage? = null
        var lastFailureReason = "No matching search results found"

        for (provider in orderedProviders()) {
            val candidates = try {
                provider.searchImages(query)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }

            if (candidates.isEmpty()) {
                lastFailureReason = "Provider '${provider.id}' returned no candidates for query '$query'"
                continue
            }

            for (candidate in candidates) {
                val validation = try {
                    validatorWithReason(candidate.imageUrl)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ValidationResult(false, "Exception: ${e.localizedMessage}")
                }
                if (validation.isValid) {
                    val status = if (candidate.confidence >= PharmacyConfig.NEEDS_REVIEW_CONFIDENCE_THRESHOLD) {
                        ImageStatus.FOUND
                    } else {
                        ImageStatus.NEEDS_REVIEW
                    }
                    verifiedResult = ResolvedProductImage(
                        productId = product.id,
                        queryUsed = query,
                        imageUrl = candidate.imageUrl,
                        sourcePage = candidate.sourcePage,
                        confidence = candidate.confidence,
                        status = status,
                        failureReason = "",
                        fromCache = false
                    )
                    break
                } else {
                    lastFailureReason = validation.reason
                }
            }
            if (verifiedResult != null) break
        }

        val finalResult = verifiedResult ?: ResolvedProductImage(
            productId = product.id,
            queryUsed = query,
            imageUrl = "",
            sourcePage = "",
            confidence = 0.0,
            status = ImageStatus.MISSING,
            failureReason = lastFailureReason,
            fromCache = false
        )

        repository.putCachedImage(
            ImageCacheEntity(
                productId = product.id,
                queryUsed = finalResult.queryUsed,
                imageUrl = finalResult.imageUrl,
                sourcePage = finalResult.sourcePage,
                confidence = finalResult.confidence,
                status = finalResult.status,
                failureReason = finalResult.failureReason
            )
        )

        return finalResult
    }

    suspend fun validateManualImageUrl(url: String): ValidationResult {
        val clean = url.trim()
        if (clean.startsWith("content://") || clean.startsWith("file://")) return ValidationResult(true)
        return validatorWithReason(clean)
    }
}
