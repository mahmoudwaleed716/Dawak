package com.example.ui.screens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.data.local.ProductEntity
import java.util.Locale

/**
 * The 4 automatic product-detail visual themes mapped from the product's category/section:
 * - MEDS (الأدوية)
 * - HAIR (الشعر)
 * - SKIN (البشرة)
 * - BODY (الجسم)
 */
enum class ProductDetailCategoryTheme {
    MEDS,
    HAIR,
    SKIN,
    BODY
}

@Immutable
data class ProductDetailPalette(
    val theme: ProductDetailCategoryTheme,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val accent: Color,
    val accent2: Color,
    val lineBorder: Color,
    val mutedText: Color,
    val textPrimary: Color,
    val gradStart: Color,
    val tileBg: Color,
    val glow: Color,
    val ctaTextColor: Color,
    val caption: String
)

/**
 * ViewModel-backed state for the Product Detail screen so quantity, confirmation banner,
 * and heartbeat/particle triggers survive recompositions cleanly without local storage hacks.
 */
@Immutable
data class ProductDetailUiState(
    val productId: Long = -1L,
    val quantity: Int = 1,
    val addedConfirmationQty: Int? = null,
    val bpmBoostEventId: Long = 0L,
    val bpmBoostTarget: Float = 72f,
    val burstEventId: Long = 0L
)

private val MedsPalette = ProductDetailPalette(
    theme = ProductDetailCategoryTheme.MEDS,
    bgTop = Color(0xFF0E2A6B),
    bgMid = Color(0xFF07163D),
    bgBottom = Color(0xFF030A1D),
    accent = Color(0xFF5B9BFF),
    accent2 = Color(0xFF6FF3FF),
    lineBorder = Color(0xFF3F78F0),
    mutedText = Color(0xFFA9C0F0),
    textPrimary = Color(0xFFEAF1FF),
    gradStart = Color(0xFF2A62F5),
    tileBg = Color(0x242F6BFF),
    glow = Color(0xA63F78F0),
    ctaTextColor = Color.White,
    caption = "HOLO • SCAN"
)

private val HairPalette = ProductDetailPalette(
    theme = ProductDetailCategoryTheme.HAIR,
    bgTop = Color(0xFF0E2F78),
    bgMid = Color(0xFF08183F),
    bgBottom = Color(0xFF030A1D),
    accent = Color(0xFF6CB4FF),
    accent2 = Color(0xFFBFE0FF),
    lineBorder = Color(0xFF3F8CF0),
    mutedText = Color(0xFFA9C8F5),
    textPrimary = Color(0xFFEAF1FF),
    gradStart = Color(0xFF2A6AF0),
    tileBg = Color(0x265096FF),
    glow = Color(0x99468CFF),
    ctaTextColor = Color(0xFF04101F),
    caption = "HAIR • CARE"
)

private val SkinPalette = ProductDetailPalette(
    theme = ProductDetailCategoryTheme.SKIN,
    bgTop = Color(0xFF1A2A5A),
    bgMid = Color(0xFF0A1636),
    bgBottom = Color(0xFF040A1C),
    accent = Color(0xFFFFC94D),
    accent2 = Color(0xFFFFE9A8),
    lineBorder = Color(0xFFD9A32E),
    mutedText = Color(0xFFF0DCAA),
    textPrimary = Color(0xFFEAF1FF),
    gradStart = Color(0xFFE0A020),
    tileBg = Color(0x24FFC850),
    glow = Color(0x8CFFBE46),
    ctaTextColor = Color(0xFF04101F),
    caption = "SKIN • CARE"
)

private val BodyPalette = ProductDetailPalette(
    theme = ProductDetailCategoryTheme.BODY,
    bgTop = Color(0xFF0D3A5C),
    bgMid = Color(0xFF07203A),
    bgBottom = Color(0xFF030C18),
    accent = Color(0xFF4FE3B0),
    accent2 = Color(0xFFB5FFE3),
    lineBorder = Color(0xFF2FBF8C),
    mutedText = Color(0xFFA8E8D0),
    textPrimary = Color(0xFFEAF1FF),
    gradStart = Color(0xFF14A577),
    tileBg = Color(0x243CE1AA),
    glow = Color(0x8C32DCA0),
    ctaTextColor = Color(0xFF04101F),
    caption = "BODY • CARE"
)

fun productDetailPaletteFor(theme: ProductDetailCategoryTheme): ProductDetailPalette = when (theme) {
    ProductDetailCategoryTheme.MEDS -> MedsPalette
    ProductDetailCategoryTheme.HAIR -> HairPalette
    ProductDetailCategoryTheme.SKIN -> SkinPalette
    ProductDetailCategoryTheme.BODY -> BodyPalette
}

/**
 * Resolves the product-detail theme automatically from the product's section, subcategory, and category.
 * Matches Supabase values ("medicine", "skincare"/"cosmetic" + "hair"/"skin"/"body") and Arabic labels.
 */
fun resolveProductDetailTheme(product: ProductEntity): ProductDetailCategoryTheme {
    val subEn = product.subcategoryEn.trim().lowercase(Locale.ROOT)
    val subAr = product.subcategoryAr.trim()
    val catEn = product.categoryEn.trim().lowercase(Locale.ROOT)
    val catAr = product.categoryAr.trim()
    val sec = product.section.trim().lowercase(Locale.ROOT)

    fun matchesAny(vararg tokens: String): Boolean {
        val enHaystack = "$subEn $catEn $sec"
        val arHaystack = "$subAr $catAr"
        return tokens.any { token ->
            enHaystack.contains(token) || arHaystack.contains(token)
        }
    }

    return when {
        subEn == "hair" || subAr.contains("شعر") || matchesAny("hair", "الشعر", "شعر") ->
            ProductDetailCategoryTheme.HAIR
        subEn == "body" || subAr.contains("جسم") || matchesAny("body", "الجسم", "جسم") ->
            ProductDetailCategoryTheme.BODY
        subEn == "skin" || subAr.contains("بشر") || matchesAny("skin", "face", "البشرة", "بشرة", "بشره", "وجه") ->
            ProductDetailCategoryTheme.SKIN
        sec == "skincare" || sec == "cosmetic" || sec == "care" ->
            ProductDetailCategoryTheme.SKIN
        else ->
            ProductDetailCategoryTheme.MEDS
    }
}
