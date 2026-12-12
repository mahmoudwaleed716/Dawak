package com.example.data.supabase

import com.example.data.local.ImageStatus
import com.example.data.local.ProductEntity
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Real Dawak catalog categories matching the Supabase `products` table & customer app tabs.
 */
enum class DawakCatalogCategory(
    val key: String,
    val section: String,
    val subcategory: String,
    val labelAr: String,
    val labelEn: String
) {
    MEDICINE(
        key = "medicine",
        section = "medicine",
        subcategory = "",
        labelAr = "أدوية",
        labelEn = "Medicines"
    ),
    SKIN(
        key = "skin",
        section = "skincare",
        subcategory = "skin",
        labelAr = "العناية بالبشرة",
        labelEn = "Skin Care"
    ),
    HAIR(
        key = "hair",
        section = "skincare",
        subcategory = "hair",
        labelAr = "العناية بالشعر",
        labelEn = "Hair Care"
    ),
    BODY(
        key = "body",
        section = "skincare",
        subcategory = "body",
        labelAr = "العناية بالجسم",
        labelEn = "Body Care"
    ),
    COSMETIC(
        key = "cosmetic",
        section = "skincare",
        subcategory = "",
        labelAr = "مستحضرات تجميل",
        labelEn = "Cosmetics"
    );

    companion object {
        fun fromRaw(rawCategory: String?, rawSubcategory: String? = null): DawakCatalogCategory {
            val cat = rawCategory?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val sub = rawSubcategory?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return when {
                sub == "skin" || cat in setOf("skin", "skincare", "skin care", "بشرة", "العناية بالبشرة") -> SKIN
                sub == "hair" || cat in setOf("hair", "hair care", "شعر", "العناية بالشعر") -> HAIR
                sub == "body" || cat in setOf("body", "body care", "جسم", "العناية بالجسم") -> BODY
                cat in setOf("cosmetic", "cosmetics", "تجميل", "مستحضرات تجميل", "عناية") -> COSMETIC
                else -> MEDICINE
            }
        }
    }
}

data class CatalogOverrideRecord(
    val productId: Long,
    val price: Double? = null,
    val oldPrice: Double? = null,
    val available: Boolean? = null,
    val hidden: Boolean = false,
    val imageUrl: String? = null, // null = inherit master; "" = explicitly removed; non-empty = override URL
    val updatedAt: String = "",
    val updatedBy: String = ""
)

data class CustomProductRecord(
    val id: Long,
    val nameAr: String,
    val nameEn: String = "",
    val concentrationForm: String = "",
    val category: String = DawakCatalogCategory.MEDICINE.key,
    val packageType: String = "",
    val strengthCode: String = "",
    val price: Double = 0.0,
    val oldPrice: Double? = null,
    val available: Boolean = true,
    val uses: List<String> = emptyList(),
    val imageUrl: String? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    val updatedBy: String = ""
) {
    companion object {
        const val CUSTOM_ID_BASE = 100_000_000L
    }

    fun toProductEntity(): ProductEntity {
        val resolvedCat = DawakCatalogCategory.fromRaw(category)
        val displayAr = nameAr.trim().ifBlank { nameEn.trim() }
        val displayEn = nameEn.trim().ifBlank { displayAr }
        val cleanImage = imageUrl?.trim().orEmpty()
        val resolvedCode = strengthCode.trim().ifBlank { "C-$id" }
        val searchBlob = buildString {
            append(displayAr)
            append(' ')
            append(displayEn)
            append(' ')
            append(concentrationForm)
            append(' ')
            append(packageType)
            append(' ')
            append(resolvedCode)
            if (uses.isNotEmpty()) {
                append(' ')
                append(uses.joinToString(" "))
            }
        }
        val metaJson = CatalogProductMeta.encode(
            oldPrice = oldPrice,
            packageType = packageType,
            uses = uses,
            isCustomProduct = true,
            hasOverride = false,
            isHidden = false,
            concentrationForm = concentrationForm
        )
        return ProductEntity(
            id = id,
            stableKey = "custom_$id",
            barcode = strengthCode.trim(),
            name = nameEn.trim(),
            normalizedName = SupabaseCatalogRepository.normalizeSearchTerm(searchBlob),
            nameEn = displayEn,
            nameAr = displayAr,
            section = resolvedCat.section,
            categoryEn = resolvedCat.labelEn,
            categoryAr = resolvedCat.labelAr,
            subcategoryEn = resolvedCat.subcategory,
            subcategoryAr = when (resolvedCat) {
                DawakCatalogCategory.SKIN -> "بشرة"
                DawakCatalogCategory.HAIR -> "شعر"
                DawakCatalogCategory.BODY -> "جسم"
                else -> ""
            },
            dosageForm = concentrationForm.trim(),
            strength = strengthCode.trim().ifBlank { concentrationForm.trim() },
            descriptionAr = buildString {
                if (concentrationForm.isNotBlank()) append(concentrationForm.trim())
                if (packageType.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(packageType.trim())
                }
                if (uses.isNotEmpty()) {
                    if (isNotEmpty()) append("\n")
                    append(uses.joinToString("، "))
                }
            },
            descriptionEn = buildString {
                if (concentrationForm.isNotBlank()) append(concentrationForm.trim())
                if (packageType.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(packageType.trim())
                }
                if (uses.isNotEmpty()) {
                    if (isNotEmpty()) append("\n")
                    append(uses.joinToString(", "))
                }
            },
            extraFieldsJson = metaJson,
            price = price.coerceAtLeast(0.0),
            stock = if (available) 50 else 0,
            imageUrl = cleanImage,
            imageStatus = if (cleanImage.isNotBlank()) ImageStatus.FOUND else ImageStatus.MISSING,
            imageApproved = cleanImage.isNotBlank()
        )
    }
}

enum class ManagedCatalogFilter {
    ALL,
    MODIFIED,
    CUSTOM,
    OUT_OF_STOCK,
    HIDDEN
}

/**
 * Unified row model rendered in the pharmacist "إدارة الأدوية" dashboard.
 * Wraps either a master item (with optional override) or a custom product.
 */
data class ManagedCatalogItem(
    val id: Long,
    val isCustom: Boolean,
    val nameAr: String,
    val nameEn: String,
    val concentrationForm: String,
    val category: DawakCatalogCategory,
    val packageType: String,
    val strengthCode: String,
    val price: Double,
    val oldPrice: Double?,
    val masterOriginalPrice: Double?,
    val available: Boolean,
    val hidden: Boolean,
    val hasOverride: Boolean,
    val imageUrl: String,
    val uses: List<String>,
    val updatedAt: String = "",
    val updatedBy: String = "",
    val masterProduct: ProductEntity? = null,
    val overrideRecord: CatalogOverrideRecord? = null,
    val customRecord: CustomProductRecord? = null
) {
    val stableRowKey: String
        get() = if (isCustom) "custom_$id" else "master_$id"
}

data class CatalogActivityLogEntry(
    val id: Long,
    val action: String,
    val targetType: String,
    val targetId: String,
    val targetName: String,
    val summary: String,
    val actorUid: String,
    val actorName: String,
    val createdAt: String
)

enum class BulkImportRowAction {
    UPDATE_MASTER_OVERRIDE,
    CREATE_CUSTOM_PRODUCT,
    INVALID
}

data class BulkCatalogImportRow(
    val rowNumber: Int,
    val rawId: String,
    val matchedMasterId: Long? = null,
    val matchedMasterName: String = "",
    val nameAr: String,
    val nameEn: String,
    val concentrationForm: String,
    val category: DawakCatalogCategory,
    val packageType: String,
    val strengthCode: String,
    val price: Double?,
    val oldPrice: Double?,
    val available: Boolean,
    val uses: List<String>,
    val imageUrl: String,
    val action: BulkImportRowAction,
    val errorAr: String = "",
    val errorEn: String = ""
) {
    val isValid: Boolean get() = action != BulkImportRowAction.INVALID && errorAr.isBlank()
}

data class BulkImportPreviewResult(
    val fileName: String,
    val rows: List<BulkCatalogImportRow>,
    val parseError: String? = null
) {
    val validCount: Int get() = rows.count { it.isValid }
    val invalidCount: Int get() = rows.count { !it.isValid }
    val overrideCount: Int get() = rows.count { it.action == BulkImportRowAction.UPDATE_MASTER_OVERRIDE }
    val customCreateCount: Int get() = rows.count { it.action == BulkImportRowAction.CREATE_CUSTOM_PRODUCT }
}

/**
 * Lightweight JSON metadata stored inside `ProductEntity.extraFieldsJson` so the customer app
 * can display old prices (discounts), package type, and smart-search uses without any Room schema migration.
 */
object CatalogProductMeta {
    private const val KEY_OLD_PRICE = "old_price"
    private const val KEY_PACKAGE_TYPE = "package_type"
    private const val KEY_USES = "uses"
    private const val KEY_IS_CUSTOM = "is_custom"
    private const val KEY_HAS_OVERRIDE = "has_override"
    private const val KEY_IS_HIDDEN = "is_hidden"
    private const val KEY_CONCENTRATION_FORM = "concentration_form"

    fun encode(
        oldPrice: Double? = null,
        packageType: String = "",
        uses: List<String> = emptyList(),
        isCustomProduct: Boolean = false,
        hasOverride: Boolean = false,
        isHidden: Boolean = false,
        concentrationForm: String = "",
        existingJson: String = ""
    ): String {
        val obj = runCatching {
            if (existingJson.isNotBlank()) JSONObject(existingJson) else JSONObject()
        }.getOrElse { JSONObject() }

        if (oldPrice != null && oldPrice > 0.0) {
            obj.put(KEY_OLD_PRICE, oldPrice)
        } else {
            obj.remove(KEY_OLD_PRICE)
        }
        if (packageType.isNotBlank()) obj.put(KEY_PACKAGE_TYPE, packageType.trim())
        if (concentrationForm.isNotBlank()) obj.put(KEY_CONCENTRATION_FORM, concentrationForm.trim())
        if (uses.isNotEmpty()) {
            obj.put(KEY_USES, JSONArray(uses))
        }
        if (isCustomProduct) obj.put(KEY_IS_CUSTOM, true) else obj.remove(KEY_IS_CUSTOM)
        if (hasOverride) obj.put(KEY_HAS_OVERRIDE, true) else obj.remove(KEY_HAS_OVERRIDE)
        if (isHidden) obj.put(KEY_IS_HIDDEN, true) else obj.remove(KEY_IS_HIDDEN)
        return if (obj.length() == 0) "" else obj.toString()
    }

    fun oldPrice(extraFieldsJson: String): Double? {
        if (extraFieldsJson.isBlank() || !extraFieldsJson.contains(KEY_OLD_PRICE)) return null
        return runCatching {
            val obj = JSONObject(extraFieldsJson)
            if (obj.has(KEY_OLD_PRICE) && !obj.isNull(KEY_OLD_PRICE)) {
                obj.optDouble(KEY_OLD_PRICE, -1.0).takeIf { !it.isNaN() && it > 0.0 }
            } else {
                null
            }
        }.getOrNull()
    }

    fun packageType(extraFieldsJson: String): String {
        if (extraFieldsJson.isBlank() || !extraFieldsJson.contains(KEY_PACKAGE_TYPE)) return ""
        return runCatching { JSONObject(extraFieldsJson).optString(KEY_PACKAGE_TYPE, "") }.getOrDefault("")
    }

    fun uses(extraFieldsJson: String): List<String> {
        if (extraFieldsJson.isBlank() || !extraFieldsJson.contains(KEY_USES)) return emptyList()
        return runCatching {
            val arr = JSONObject(extraFieldsJson).optJSONArray(KEY_USES) ?: return emptyList()
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    arr.optString(i, "").trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }
}

fun ProductEntity.oldPriceValue(): Double? {
    val old = CatalogProductMeta.oldPrice(extraFieldsJson) ?: return null
    return old.takeIf { it > price + 0.009 }
}

fun ProductEntity.discountPercent(): Int? {
    val old = oldPriceValue() ?: return null
    if (old <= 0.0 || price >= old) return null
    val pct = (((old - price) / old) * 100.0).toInt()
    return pct.takeIf { it in 1..99 }
}

fun ProductEntity.usesList(): List<String> = CatalogProductMeta.uses(extraFieldsJson)

fun ProductEntity.packageTypeLabel(): String = CatalogProductMeta.packageType(extraFieldsJson)
