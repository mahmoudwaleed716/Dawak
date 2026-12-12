package com.example.ai

import com.example.data.local.ImageStatus
import com.example.data.local.ProductEntity

data class ImageSearchCandidate(
    val imageUrl: String,
    val sourcePage: String = "",
    val confidence: Double = 0.75
)

interface ImageSearchProvider {
    val id: String
    fun isConfigured(): Boolean
    suspend fun searchImages(query: String): List<ImageSearchCandidate>
}

data class ResolvedProductImage(
    val productId: Long,
    val queryUsed: String,
    val imageUrl: String,
    val sourcePage: String,
    val confidence: Double,
    val status: String = ImageStatus.MISSING,
    val failureReason: String = "",
    val fromCache: Boolean = false
)

fun buildProductImageQuery(product: ProductEntity, customQuery: String? = null): String {
    if (!customQuery.isNullOrBlank()) return customQuery.trim()
    val baseName = product.nameEn.trim().ifBlank { product.nameAr.trim() }
    val normalizedBase = baseName.lowercase()
    val parts = mutableListOf(baseName)
    if (product.strength.isNotBlank() && !normalizedBase.contains(product.strength.trim().lowercase())) {
        parts.add(product.strength.trim())
    }
    if (product.dosageForm.isNotBlank() && !normalizedBase.contains(product.dosageForm.trim().lowercase())) {
        parts.add(product.dosageForm.trim())
    }
    if (product.manufacturer.isNotBlank() && !normalizedBase.contains(product.manufacturer.trim().lowercase())) {
        parts.add(product.manufacturer.trim())
    }
    if (product.section == "medicine" && !normalizedBase.contains("box")) {
        parts.add("box")
    }
    return parts.joinToString(" ").replace(Regex("\\s+"), " ").trim()
}
