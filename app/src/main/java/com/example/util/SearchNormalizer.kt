package com.example.util

import com.example.data.local.ProductEntity
import java.security.MessageDigest

object SearchNormalizer {

    private val DIACRITICS_REGEX = Regex("[\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    /**
     * Converts Arabic-Indic (٠-٩) and Eastern Arabic/Persian (۰-۹) digits to ASCII 0-9,
     * and normalizes Arabic decimal (٫) / thousands (٬) separators.
     */
    fun normalizeDigits(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - 0x0660)).toChar())
                in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - 0x06F0)).toChar())
                '\u066B' -> sb.append('.')
                '\u066C' -> sb.append(',')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Parses numeric prices including Arabic digits and decimal commas (e.g. "١٢٨٫٥٠", "128,86", "1,250.50 EGP").
     * Returns null for blank, non-numeric, negative, or zero prices.
     */
    fun parseFlexiblePrice(raw: String): Double? {
        val cleaned = normalizeDigits(raw)
            .replace(Regex("[\\u200E\\u200F\\u00A0\\s]"), "")
            .replace(Regex("[^0-9.,-]"), "")
        if (cleaned.isBlank() || cleaned.startsWith("-")) return null

        val lastDot = cleaned.lastIndexOf('.')
        val lastComma = cleaned.lastIndexOf(',')

        val numericString = when {
            lastDot >= 0 && lastComma >= 0 -> {
                // Both separators present: the right-most one is decimal if followed by 1..3 digits
                if (lastComma > lastDot) {
                    cleaned.replace(".", "").replace(',', '.')
                } else {
                    cleaned.replace(",", "")
                }
            }
            lastComma >= 0 -> {
                val commaCount = cleaned.count { it == ',' }
                val afterComma = cleaned.substring(lastComma + 1)
                if (commaCount == 1 && afterComma.length in 1..2) {
                    // Treat single comma with 1-2 trailing digits as decimal comma ("128,86")
                    cleaned.replace(',', '.')
                } else if (commaCount == 1 && afterComma.length == 3) {
                    // "1,250" -> thousands separator
                    cleaned.replace(",", "")
                } else if (commaCount > 1) {
                    // "1,250,000" -> thousands separators
                    cleaned.replace(",", "")
                } else {
                    cleaned.replace(',', '.')
                }
            }
            else -> cleaned
        }

        val value = numericString.toDoubleOrNull() ?: return null
        return if (value.isFinite() && value > 0.0) value else null
    }

    fun parseFlexibleStock(raw: String, defaultWhenBlank: Int = 25): Int? {
        val trimmed = normalizeDigits(raw).trim()
        if (trimmed.isBlank()) return defaultWhenBlank
        val digitsOnly = trimmed.replace(Regex("[^0-9]"), "")
        if (digitsOnly.isEmpty()) return null
        return digitsOnly.toIntOrNull()?.coerceAtLeast(0)
    }

    /**
     * Normalizes Arabic & Latin text for forgiving search:
     * - Strips Arabic tashkeel diacritics & tatweel
     * - Unifies أ/إ/آ/ٱ -> ا, ى -> ي, ة -> ه, ؤ -> و, ئ -> ي
     * - Normalizes Arabic/Persian digits to ASCII
     * - Lowercases & trims whitespace
     */
    fun normalizeForSearch(text: String): String {
        if (text.isBlank()) return ""
        val digitsNormalized = normalizeDigits(text)
        val noDiacritics = DIACRITICS_REGEX.replace(digitsNormalized, "")
        val sb = StringBuilder(noDiacritics.length)
        for (ch in noDiacritics) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return MULTI_SPACE_REGEX.replace(sb.toString().trim(), " ")
    }

    fun matchesSearch(product: ProductEntity, rawOrNormalizedQuery: String, alreadyNormalized: Boolean = false): Boolean {
        val q = if (alreadyNormalized) rawOrNormalizedQuery else normalizeForSearch(rawOrNormalizedQuery)
        if (q.isEmpty()) return true
        val tokens = q.split(' ').filter { it.isNotEmpty() }
        val haystack = buildString {
            append(normalizeForSearch(product.nameEn)).append(' ')
            append(normalizeForSearch(product.nameAr)).append(' ')
            append(normalizeForSearch(product.activeIngredient)).append(' ')
            append(normalizeForSearch(product.categoryEn)).append(' ')
            append(normalizeForSearch(product.categoryAr)).append(' ')
            append(normalizeForSearch(product.subcategoryEn)).append(' ')
            append(normalizeForSearch(product.subcategoryAr)).append(' ')
            append(normalizeForSearch(product.manufacturer)).append(' ')
            append(normalizeForSearch(product.dosageForm)).append(' ')
            append(normalizeForSearch(product.strength)).append(' ')
            append(normalizeForSearch(product.barcode)).append(' ')
            if (product.extraFieldsJson.isNotBlank()) {
                append(normalizeForSearch(product.extraFieldsJson))
            }
        }
        return tokens.all { token -> haystack.contains(token) }
    }

    fun computeStableKey(
        barcode: String,
        nameEn: String,
        nameAr: String,
        strength: String,
        manufacturer: String
    ): String {
        val cleanBarcode = normalizeDigits(barcode).trim()
        if (cleanBarcode.isNotBlank()) {
            return "bc:$cleanBarcode"
        }
        val signature = listOf(
            normalizeForSearch(nameEn),
            normalizeForSearch(nameAr),
            normalizeForSearch(strength),
            normalizeForSearch(manufacturer)
        ).joinToString("|")
        return "nk:${sha256Hex(signature).take(24)}"
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        val hex = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            hex.append(Character.forDigit(v ushr 4, 16))
            hex.append(Character.forDigit(v and 0x0F, 16))
        }
        return hex.toString()
    }
}
