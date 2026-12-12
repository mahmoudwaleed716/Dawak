package com.example.util

import com.example.data.local.ImageStatus
import com.example.data.local.ProductEntity
import java.util.Locale

data class ProductCleanupReport(
    val totalMedicines: Int = 0,
    val totalSkincare: Int = 0,
    val duplicatesRemoved: Int = 0,
    val missingPriceCount: Int = 0,
    val missingImageCount: Int = 0,
    val missingPriceOrImageCount: Int = 0,
    val sectionsCorrected: Int = 0,
    val namesCleaned: Int = 0,
    val invalidRemoved: Int = 0,
    val lastRunTimestamp: Long = System.currentTimeMillis()
)

data class CatalogCleanupOutcome(
    val canonicalProducts: List<ProductEntity>,
    val idsToDelete: List<Long>,
    val productsToUpdate: List<ProductEntity>,
    val report: ProductCleanupReport
)

object ProductCatalogCleaner {

    private val MULTI_SPACE_REGEX = Regex("\\s+")
    // Strip stray symbols while preserving medical/brand characters (&, ', -, /, +, ., ,, %, (), Arabic/Latin/digits)
    private val STRAY_SYMBOL_REGEX = Regex("[^\\p{L}\\p{N}\\s\\-./,'&+%()]")
    private val LEADING_TRAILING_JUNK_REGEX = Regex("^[\\s\\-.,;:+/*|]+|[\\s\\-.,;:+/*|]+$")
    private val REPEATED_PUNCT_REGEX = Regex("([\\-.,/+&])\\1+")

    // Strength / size pattern: captures numeric + unit like "500 mg", "1g", "75mg/3ml", "200 ml", "30 sachets", "500 مجم"
    private val STRENGTH_PAIR_REGEX = Regex(
        "(\\d+(?:[.,]\\d+)?)\\s*(mg|mcg|ug|g|gm|kg|ml|l|iu|%|w/v|w/w|v/v|tabs?|tablets?|caps?|capsules?|sachets?|vials?|ampoules?|amps?|strips?|مجم|ميكروجرام|جم|غ|مل|لتر|وحدة|اقراص|أقراص|كبسولات|اكياس|أكياس|امبول|أمبول|فيال)(?:\\s*/\\s*(\\d+(?:[.,]\\d+)?)\\s*(mg|mcg|ug|g|gm|ml|l|iu|مجم|جم|مل))?",
        RegexOption.IGNORE_CASE
    )

    private val SKINCARE_KEYWORDS = listOf(
        "skincare", "skin care", "cosmetic", "cosmetics", "hair care", "baby care", "oral care", "personal care",
        "cleanser", "face wash", "foaming gel", "effaclar", "anthelios", "sunscreen", "sunblock", "spf",
        "moistur", "serum", "shampoo", "conditioner", "deodorant", "antiperspirant", "toothpaste",
        "micellar", "toner", "lotion", "lip balm", "body wash", "baby bath", "diaper",
        "la roche", "cerave", "vichy", "sanosan", "sudocrem", "penduline", "l'oreal", "loreal",
        "sensodyne", "rexona", "bioderma", "eucerin", "nivea", "garnier", "mustela", "avene", "uriage",
        "العنايه بالبشره", "العنايه بالشعر", "العنايه بالطفل", "العنايه بالفم", "العنايه الشخصيه",
        "كوزمتكس", "تجميل", "غسول", "مرطب", "واقي شمس", "صن بلوك", "شامبو", "بلسم",
        "سيروم", "مزيل عرق", "معجون اسنان", "لوشن", "تونر", "بشره"
    )

    private val MEDICINE_KEYWORDS = listOf(
        "paracetamol", "ibuprofen", "diclofenac", "amoxicillin", "clavulanate", "azithromycin",
        "ciprofloxacin", "levofloxacin", "omeprazole", "pantoprazole", "esomeprazole", "metformin",
        "atorvastatin", "rosuvastatin", "amlodipine", "bisoprolol", "losartan", "clopidogrel",
        "rivaroxaban", "levothyroxine", "carbamazepine", "escitalopram", "loratadine", "cetirizine",
        "fexofenadine", "montelukast", "trimebutine", "domperidone", "ceftriaxone", "cefuroxime",
        "antibiotic", "analgesic", "antipyretic", "antihypertensive", "antidiabetic",
        "ampoule", "vials", "vial", "sachets", "tablets", "capsules", "syrup", "suppository",
        "مسكن", "خافض حراره", "مضاد حيوي", "المضادات الحيويه", "ضغط", "سكر", "كوليسترول",
        "معده", "حموضه", "جهاز هضمي", "مخ واعصاب", "غده", "سيوله", "اقراص", "كبسولات", "شراب", "حقن"
    )

    /**
     * Cleans a product name or text field by stripping stray symbols, collapsing spaces,
     * and removing consecutive repeated words (case- and Arabic-insensitive).
     */
    fun cleanProductName(raw: String): String {
        if (raw.isBlank()) return ""
        val sanitized = STRAY_SYMBOL_REGEX.replace(raw, " ")
            .let { REPEATED_PUNCT_REGEX.replace(it, "$1") }
            .let { LEADING_TRAILING_JUNK_REGEX.replace(it, "") }
            .let { MULTI_SPACE_REGEX.replace(it.trim(), " ") }
        if (sanitized.isBlank()) return ""

        val words = sanitized.split(' ')
        val dedupedWords = mutableListOf<String>()
        var prevNorm = ""
        for (word in words) {
            val w = word.trim()
            if (w.isEmpty()) continue
            val norm = SearchNormalizer.normalizeForSearch(w)
            if (norm.isNotEmpty() && norm == prevNorm) {
                continue
            }
            dedupedWords.add(w)
            prevNorm = norm
        }
        return dedupedWords.joinToString(" ").trim()
    }

    /**
     * Normalizes strength/size expressions so variants like "500 mg", "500mg", "500 مجم",
     * "1 g", "1000 mg", "1000mg", "15 gm" normalize to canonical tokens.
     */
    fun normalizeStrengthToken(raw: String): String {
        if (raw.isBlank()) return ""
        val base = SearchNormalizer.normalizeForSearch(raw)
        val matches = STRENGTH_PAIR_REGEX.findAll(base).toList()
        if (matches.isEmpty()) {
            return base
                .replace(Regex("\\s+"), "")
                .replace(Regex("[^a-z0-9\u0600-\u06FF/%.]"), "")
        }
        return matches.joinToString("+") { m ->
            val n1 = m.groupValues[1].replace(',', '.')
            val u1 = canonicalUnit(m.groupValues[2])
            val first = canonicalQuantity(n1, u1)
            val n2 = m.groupValues.getOrNull(3).orEmpty().replace(',', '.')
            val u2 = canonicalUnit(m.groupValues.getOrNull(4).orEmpty())
            if (n2.isNotBlank() && u2.isNotBlank()) {
                "$first/${canonicalQuantity(n2, u2)}"
            } else {
                first
            }
        }
    }

    private fun canonicalUnit(unitRaw: String): String {
        return when (SearchNormalizer.normalizeForSearch(unitRaw)) {
            "mg", "مجم" -> "mg"
            "mcg", "ug", "ميكروجرام" -> "mcg"
            "g", "gm", "جم", "غ" -> "g"
            "kg" -> "kg"
            "ml", "مل" -> "ml"
            "l", "لتر" -> "l"
            "iu", "وحده" -> "iu"
            "tab", "tabs", "tablet", "tablets", "اقراص" -> "tab"
            "cap", "caps", "capsule", "capsules", "كبسولات" -> "cap"
            "sachet", "sachets", "اكياس" -> "sachet"
            "vial", "vials", "فيال" -> "vial"
            "amp", "amps", "ampoule", "ampoules", "امبول" -> "amp"
            "strip", "strips" -> "strip"
            else -> SearchNormalizer.normalizeForSearch(unitRaw)
        }
    }

    private fun canonicalQuantity(numStr: String, unit: String): String {
        val num = numStr.toDoubleOrNull() ?: return "$numStr$unit"
        // Convert 1 g -> 1000 mg so "1 g" and "1000 mg" match when comparing drug strengths;
        // wait: keep grams < 10g as mg? Careful: topical creams use "15 gm" or "50 gm", whereas
        // injectable/oral strengths use "1 g" == "1000 mg". Convert <= 2.5g when unit is "g" ONLY if exact 0.5/1/1.5/2g?
        // Actually converting all g -> mg (1g -> 1000mg, 50g -> 50000mg) works uniformly for both!
        // Because "50 gm" == "50 g" == "50000mg" and "1 g" == "1000 mg" == "1000mg"!
        val (scaledNum, scaledUnit) = when (unit) {
            "g" -> (num * 1000.0) to "mg"
            "kg" -> (num * 1_000_000.0) to "mg"
            "l" -> (num * 1000.0) to "ml"
            else -> num to unit
        }
        val formattedNum = if (scaledNum % 1.0 == 0.0) {
            scaledNum.toLong().toString()
        } else {
            String.format(Locale.US, "%.3f", scaledNum).trimEnd('0').trimEnd('.')
        }
        return "$formattedNum$scaledUnit"
    }

    /**
     * Strips strength tokens from a name so "Panadol 500 mg" + strength="" and
     * "Panadol" + strength="500mg" share the exact same base name.
     */
    fun stripStrengthTokens(raw: String): String {
        if (raw.isBlank()) return ""
        val norm = SearchNormalizer.normalizeForSearch(raw)
        val stripped = STRENGTH_PAIR_REGEX.replace(norm, " ")
        return MULTI_SPACE_REGEX.replace(stripped, " ")
            .replace(Regex("[^a-z0-9\u0600-\u06FF\\s]"), " ")
            .let { MULTI_SPACE_REGEX.replace(it.trim(), " ") }
    }

    /**
     * Produces canonical dedup keys for a product:
     * - primaryKey: based on normalized Latin base name (or Arabic if no Latin name) + canonical strength
     * - allMatchKeys: includes both Latin key, Arabic key, and phonetic transliteration key for cross-script matches
     */
    fun computeDedupKeys(
        nameEn: String,
        nameAr: String,
        strength: String
    ): List<String> {
        val cleanedEn = cleanProductName(nameEn)
        val cleanedAr = cleanProductName(nameAr)
        val combinedStrengthSource = listOf(strength, cleanedEn, cleanedAr)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val canonicalStrength = normalizeStrengthToken(
            strength.ifBlank { extractFirstStrength(cleanedEn, cleanedAr) }
        ).ifBlank {
            normalizeStrengthToken(combinedStrengthSource)
        }

        val baseEn = stripStrengthTokens(cleanedEn)
        val baseAr = stripStrengthTokens(cleanedAr)

        val keys = linkedSetOf<String>()
        if (baseEn.isNotBlank() && containsLatin(baseEn)) {
            keys.add("en:${baseEn.replace(" ", "")}|$canonicalStrength")
        }
        if (baseAr.isNotBlank() && containsArabic(baseAr)) {
            keys.add("ar:${baseAr.replace(" ", "")}|$canonicalStrength")
        }
        // Fallback if nameEn had Arabic text or non-Latin digits only
        if (keys.isEmpty()) {
            val fallback = (baseEn.ifBlank { baseAr }).replace(" ", "")
            if (fallback.isNotBlank()) {
                keys.add("any:$fallback|$canonicalStrength")
            }
        }
        return keys.toList()
    }

    fun computePrimaryDedupKey(product: ProductEntity): String =
        computeDedupKeys(product.nameEn, product.nameAr, product.strength).firstOrNull().orEmpty()

    fun computePrimaryDedupKey(nameEn: String, nameAr: String, strength: String): String =
        computeDedupKeys(nameEn, nameAr, strength).firstOrNull().orEmpty()

    private fun extractFirstStrength(nameEn: String, nameAr: String): String {
        val mEn = STRENGTH_PAIR_REGEX.find(SearchNormalizer.normalizeForSearch(nameEn))
        if (mEn != null) return mEn.value
        val mAr = STRENGTH_PAIR_REGEX.find(SearchNormalizer.normalizeForSearch(nameAr))
        return mAr?.value.orEmpty()
    }

    private fun containsLatin(s: String): Boolean = s.any { it in 'a'..'z' || it in 'A'..'Z' }
    private fun containsArabic(s: String): Boolean = s.any { it in '\u0600'..'\u06FF' }

    /**
     * Verifies and corrects section ("medicine" vs "skincare") based on all available metadata.
     */
    fun resolveVerifiedSection(product: ProductEntity): String {
        val blob = SearchNormalizer.normalizeForSearch(
            "${product.nameEn} ${product.nameAr} ${product.manufacturer} ${product.categoryEn} ${product.categoryAr} ${product.subcategoryEn} ${product.subcategoryAr} ${product.dosageForm} ${product.activeIngredient}"
        )
        val skinScore = SKINCARE_KEYWORDS.count { blob.contains(it) }
        val medScore = MEDICINE_KEYWORDS.count { blob.contains(it) } +
            (if (product.activeIngredient.isNotBlank()) 2 else 0)

        return when {
            skinScore > 0 && medScore == 0 -> "skincare"
            medScore > 0 && skinScore == 0 -> "medicine"
            skinScore >= 2 && skinScore > medScore -> "skincare"
            medScore > skinScore -> "medicine"
            product.section == "skincare" || product.section == "medicine" -> product.section
            else -> "medicine"
        }
    }

    fun cleanSingleProduct(raw: ProductEntity): ProductEntity {
        val cleanedEn = cleanProductName(raw.nameEn).ifBlank { cleanProductName(raw.nameAr) }
        val cleanedAr = cleanProductName(raw.nameAr).ifBlank { cleanedEn }
        val verifiedSection = resolveVerifiedSection(raw.copy(nameEn = cleanedEn, nameAr = cleanedAr))

        val (catEn, catAr) = if (verifiedSection != raw.section) {
            if (verifiedSection == "skincare") {
                "Skincare & Personal Care" to "العناية بالبشرة والتجميل"
            } else {
                "General Medicine" to "أدوية عامة"
            }
        } else {
            cleanProductName(raw.categoryEn).ifBlank {
                if (verifiedSection == "skincare") "Skincare & Personal Care" else "General Medicine"
            } to cleanProductName(raw.categoryAr).ifBlank {
                if (verifiedSection == "skincare") "العناية بالبشرة والتجميل" else "أدوية عامة"
            }
        }

        return raw.copy(
            barcode = SearchNormalizer.normalizeDigits(raw.barcode).trim(),
            nameEn = cleanedEn,
            nameAr = cleanedAr,
            section = verifiedSection,
            categoryEn = catEn,
            categoryAr = catAr,
            subcategoryEn = cleanProductName(raw.subcategoryEn),
            subcategoryAr = cleanProductName(raw.subcategoryAr),
            activeIngredient = cleanProductName(raw.activeIngredient),
            dosageForm = cleanProductName(raw.dosageForm),
            strength = cleanProductName(raw.strength),
            manufacturer = cleanProductName(raw.manufacturer),
            descriptionEn = raw.descriptionEn.trim(),
            descriptionAr = raw.descriptionAr.trim(),
            usageInstructionsEn = raw.usageInstructionsEn.trim(),
            usageInstructionsAr = raw.usageInstructionsAr.trim(),
            stock = raw.stock.coerceAtLeast(0),
            price = if (raw.price.isFinite() && raw.price > 0.0) raw.price else 0.0
        )
    }

    /**
     * Deduplicates, cleans, and validates a list of products (for both live DB cleanup and import batches).
     */
    fun cleanAndDeduplicate(existingProducts: List<ProductEntity>): CatalogCleanupOutcome {
        var invalidRemoved = 0
        var sectionsCorrected = 0
        var namesCleaned = 0

        val validCleaned = mutableListOf<ProductEntity>()
        val idsToDelete = mutableListOf<Long>()

        for (raw in existingProducts) {
            val cleaned = cleanSingleProduct(raw)
            if (cleaned.nameEn.isBlank() && cleaned.nameAr.isBlank()) {
                invalidRemoved++
                if (raw.id > 0L) idsToDelete.add(raw.id)
                continue
            }
            if (cleaned.section != raw.section) sectionsCorrected++
            if (cleaned.nameEn != raw.nameEn || cleaned.nameAr != raw.nameAr) namesCleaned++
            validCleaned.add(cleaned)
        }

        // Union-find / key-map grouping so products matching on ANY normalized dedup key (EN or AR) merge together
        val groups = mutableListOf<MutableList<ProductEntity>>()
        val keyToGroupIndex = HashMap<String, Int>()

        for (prod in validCleaned) {
            val keys = computeDedupKeys(prod.nameEn, prod.nameAr, prod.strength)
            val matchedGroupIdx = keys.firstNotNullOfOrNull { keyToGroupIndex[it] }
            if (matchedGroupIdx != null) {
                groups[matchedGroupIdx].add(prod)
                keys.forEach { k -> keyToGroupIndex.putIfAbsent(k, matchedGroupIdx) }
            } else {
                val newIdx = groups.size
                groups.add(mutableListOf(prod))
                keys.forEach { k -> keyToGroupIndex[k] = newIdx }
            }
        }

        var duplicatesRemoved = 0
        val canonicalProducts = mutableListOf<ProductEntity>()
        val productsToUpdate = mutableListOf<ProductEntity>()
        val originalById = existingProducts.associateBy { it.id }

        for (group in groups) {
            val merged = mergeDuplicateGroup(group)
            canonicalProducts.add(merged)

            // Mark non-surviving DB records for deletion
            if (group.size > 1) {
                duplicatesRemoved += (group.size - 1)
                for (item in group) {
                    if (item.id > 0L && item.id != merged.id) {
                        idsToDelete.add(item.id)
                    }
                }
            }
            if (merged.id > 0L) {
                val orig = originalById[merged.id]
                if (orig == null || orig != merged) {
                    productsToUpdate.add(merged)
                }
            }
        }

        val totalMedicines = canonicalProducts.count { it.section == "medicine" }
        val totalSkincare = canonicalProducts.count { it.section == "skincare" }
        val missingPriceCount = canonicalProducts.count { it.price <= 0.0 }
        val missingImageCount = canonicalProducts.count { it.imageUrl.isBlank() }
        val missingPriceOrImageCount = canonicalProducts.count { it.price <= 0.0 || it.imageUrl.isBlank() }

        return CatalogCleanupOutcome(
            canonicalProducts = canonicalProducts,
            idsToDelete = idsToDelete.distinct(),
            productsToUpdate = productsToUpdate,
            report = ProductCleanupReport(
                totalMedicines = totalMedicines,
                totalSkincare = totalSkincare,
                duplicatesRemoved = duplicatesRemoved,
                missingPriceCount = missingPriceCount,
                missingImageCount = missingImageCount,
                missingPriceOrImageCount = missingPriceOrImageCount,
                sectionsCorrected = sectionsCorrected,
                namesCleaned = namesCleaned,
                invalidRemoved = invalidRemoved
            )
        )
    }

    fun mergeDuplicateGroup(group: List<ProductEntity>): ProductEntity {
        if (group.size == 1) return group.first()

        val sorted = group.sortedWith(
            compareByDescending<ProductEntity> { it.imageApproved && it.imageUrl.isNotBlank() }
                .thenByDescending { it.imageUrl.isNotBlank() }
                .thenByDescending { it.price > 0.0 }
                .thenByDescending { richnessScore(it) }
                .thenByDescending { it.id > 0L }
                .thenBy { it.id }
        )
        val primary = sorted.first()

        fun bestText(selector: (ProductEntity) -> String): String =
            sorted.map(selector).firstOrNull { it.isNotBlank() }.orEmpty()

        val bestLatinEn = sorted.map { it.nameEn }.firstOrNull { it.isNotBlank() && containsLatin(it) }
            ?: bestText { it.nameEn }
        val bestArabicAr = sorted.map { it.nameAr }.firstOrNull { it.isNotBlank() && containsArabic(it) }
            ?: bestText { it.nameAr }

        val bestImageHolder = sorted.firstOrNull { it.imageApproved && it.imageUrl.isNotBlank() }
            ?: sorted.firstOrNull { it.imageUrl.isNotBlank() }
            ?: primary

        val validPrice = sorted.firstOrNull { it.price > 0.0 }?.price ?: primary.price
        val bestStock = sorted.maxOf { it.stock }
        val totalSales = sorted.sumOf { it.salesCount }
        val anyFeatured = sorted.any { it.isFeatured }

        return primary.copy(
            barcode = bestText { it.barcode },
            nameEn = bestLatinEn,
            nameAr = bestArabicAr,
            section = primary.section,
            categoryEn = bestText { it.categoryEn },
            categoryAr = bestText { it.categoryAr },
            subcategoryEn = bestText { it.subcategoryEn },
            subcategoryAr = bestText { it.subcategoryAr },
            skinType = sorted.map { it.skinType }.firstOrNull { it.isNotBlank() && it != "all" } ?: primary.skinType,
            activeIngredient = bestText { it.activeIngredient },
            dosageForm = bestText { it.dosageForm },
            strength = bestText { it.strength },
            manufacturer = bestText { it.manufacturer },
            descriptionEn = bestText { it.descriptionEn },
            descriptionAr = bestText { it.descriptionAr },
            usageInstructionsEn = bestText { it.usageInstructionsEn },
            usageInstructionsAr = bestText { it.usageInstructionsAr },
            extraFieldsJson = bestText { it.extraFieldsJson },
            price = validPrice,
            stock = bestStock,
            salesCount = totalSales,
            isFeatured = anyFeatured,
            imageUrl = bestImageHolder.imageUrl,
            imageSourcePage = bestImageHolder.imageSourcePage,
            imageConfidence = bestImageHolder.imageConfidence,
            imageStatus = bestImageHolder.imageStatus,
            imageFailureReason = bestImageHolder.imageFailureReason,
            imageApproved = bestImageHolder.imageApproved,
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun richnessScore(p: ProductEntity): Int {
        var score = 0
        if (p.nameEn.isNotBlank() && containsLatin(p.nameEn)) score += 2
        if (p.nameAr.isNotBlank() && containsArabic(p.nameAr)) score += 2
        if (p.activeIngredient.isNotBlank()) score++
        if (p.dosageForm.isNotBlank()) score++
        if (p.strength.isNotBlank()) score++
        if (p.manufacturer.isNotBlank()) score++
        if (p.descriptionEn.isNotBlank()) score++
        if (p.usageInstructionsEn.isNotBlank()) score++
        if (p.barcode.isNotBlank()) score++
        if (p.extraFieldsJson.isNotBlank()) score++
        return score
    }
}
