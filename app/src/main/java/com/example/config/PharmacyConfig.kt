package com.example.config

import com.example.BuildConfig

enum class ImageProviderKind {
    /** Default: Gemini with Google Search grounding via Firebase AI Logic (no extra API key). */
    GEMINI_GROUNDING,
    /** Optional: Generic REST image search API (Serper.dev, Brave Image Search, etc.). */
    REST_IMAGE_API
}

/**
 * Centralized Pharmacy Configuration for Dawak (دواك).
 * Change pharmacy identity, currency, delivery settings, owner credentials,
 * or active image-search provider in this single file.
 */
object PharmacyConfig {
    const val PHARMACY_NAME_EN = "Dawak"
    const val PHARMACY_NAME_AR = "دواك"
    const val TAGLINE_EN = "Your Pharmacy, One Tap Away."
    const val TAGLINE_AR = "صيدلتك في إيدك"
    const val APP_VERSION = "1.0.0"
    const val ORDER_PREFIX = "DWK"

    const val HOTLINE = "19088"
    const val SUPPORT_EMAIL = "care@dawak-pharmacy.com"
    const val CURRENCY_EN = "EGP"
    const val CURRENCY_AR = "ج.م"
    const val DELIVERY_FEE = 25.0
    const val FREE_DELIVERY_THRESHOLD = 500.0
    const val LOW_STOCK_THRESHOLD = 15

    // Pharmacy Owner Account (Pharmacist)
    const val OWNER_NAME = "Mohamed Walid Haggag"
    const val OWNER_NAME_AR = "محمد وليد حجاج"
    const val OWNER_PHONE = "01006598259"
    const val OWNER_INITIAL_PASSWORD = "mo259"
    const val PHARMACY_ADDRESS_EN = "Shebin El Kom - Kafr El Maslaha"
    const val PHARMACY_ADDRESS_AR = "شبين الكوم - كفر المصلحة"
    const val PHARMACY_GEO_URI = "geo:30.555,31.010?q=Shebin+El+Kom+Kafr+El+Maslaha"

    // --- Pluggable Product Image Search Config ---
    // Switch between ImageProviderKind.GEMINI_GROUNDING (default) and ImageProviderKind.REST_IMAGE_API.
    // If the active provider returns nothing, the resolver automatically tries the other provider if configured.
    val ACTIVE_IMAGE_PROVIDER = ImageProviderKind.GEMINI_GROUNDING

    // Optional REST Image Search API (e.g. Serper.dev: https://google.serper.dev/images
    // or Brave Search API: https://api.search.brave.com/res/v1/images/search).
    // Paste your key in AI Studio Secrets panel under IMAGE_SEARCH_API_KEY (or in .env),
    // never hardcode API keys directly in UI code.
    val IMAGE_SEARCH_API_BASE_URL: String = BuildConfig.IMAGE_SEARCH_API_BASE_URL
        .ifBlank { "https://google.serper.dev/images" }
    val IMAGE_SEARCH_API_KEY: String = BuildConfig.IMAGE_SEARCH_API_KEY
        .trim()
        .takeIf { it.isNotEmpty() && it != "MY_IMAGE_SEARCH_API_KEY" }
        .orEmpty()

    const val IMAGE_BATCH_SIZE = 5
    const val IMAGE_BATCH_DELAY_MS = 350L
    const val MIN_IMAGE_WIDTH_PX = 300
    const val MIN_IMAGE_HEIGHT_PX = 300
    const val NEEDS_REVIEW_CONFIDENCE_THRESHOLD = 0.6

    // --- Supabase Catalog Configuration (Read-Only RLS via Publishable Key) ---
    // Sent ONLY in the `apikey` header; never in `Authorization: Bearer`.
    val SUPABASE_URL: String = BuildConfig.SUPABASE_URL
        .trim()
        .removeSuffix("/")
        .ifBlank { "https://tvzlkamwdxtjespmoteg.supabase.co" }

    val SUPABASE_ANON_KEY: String = BuildConfig.SUPABASE_ANON_KEY
        .trim()
        .ifBlank { "sb_publishable_C2ll8oB09Y8kq2MMkNnUfg_adgeKPFc" }
}
