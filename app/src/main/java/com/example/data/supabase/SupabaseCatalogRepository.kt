package com.example.data.supabase

import android.content.Context
import android.util.Log
import com.example.config.PharmacyConfig
import com.example.data.local.ImageStatus
import com.example.data.local.ProductEntity
import com.example.ui.components.CatalogSortOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext
import kotlin.math.abs

private const val TAG = "SupabaseCatalogRepo"

data class SupabaseCatalogPage(
    val items: List<ProductEntity>,
    val totalCount: Int,
    val offset: Int,
    val limit: Int,
    val hasMore: Boolean,
    val isFromFallbackCache: Boolean = false
)

class SupabaseCatalogRepository(context: Context) {

    private val appContext = context.applicationContext
    private val cachePrefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val memoryCache = ConcurrentHashMap<String, SupabaseCatalogPage>()
    private val memoryCountCache = ConcurrentHashMap<String, Int>()

    @Volatile
    private var overridesCache: Map<Long, CatalogOverrideRecord> = emptyMap()

    @Volatile
    private var customProductsCache: List<CustomProductRecord> = emptyList()

    @Volatile
    private var lastOverlaySyncMs: Long = 0L

    fun getCachedOverridesSnapshot(): Map<Long, CatalogOverrideRecord> = overridesCache

    fun getCachedCustomProductsSnapshot(): List<CustomProductRecord> = customProductsCache

    fun invalidateOverlayCache() {
        lastOverlaySyncMs = 0L
        memoryCache.clear()
        memoryCountCache.clear()
    }

    /**
     * Immediately updates local in-memory overlay caches after an optimistic or confirmed write
     * so both the dashboard and the customer app reflect changes instantly without waiting.
     */
    fun applyLocalOverrideUpdate(record: CatalogOverrideRecord) {
        overridesCache = overridesCache + (record.productId to record)
        memoryCache.clear()
        memoryCountCache.clear()
    }

    fun removeLocalOverride(productId: Long) {
        overridesCache = overridesCache - productId
        memoryCache.clear()
        memoryCountCache.clear()
    }

    fun applyLocalCustomProductUpsert(record: CustomProductRecord) {
        customProductsCache = listOf(record) + customProductsCache.filter { it.id != record.id }
        memoryCache.clear()
        memoryCountCache.clear()
    }

    fun removeLocalCustomProduct(customId: Long) {
        customProductsCache = customProductsCache.filter { it.id != customId }
        memoryCache.clear()
        memoryCountCache.clear()
    }

    /**
     * Refreshes `catalog_overrides` and `custom_products` from Supabase (read-only via publishable key).
     * Gracefully degrades to empty maps if tables are not yet provisioned so master catalog reads never break.
     */
    suspend fun ensureOverlaySynced(forceRefresh: Boolean = false) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!forceRefresh && lastOverlaySyncMs > 0L && (now - lastOverlaySyncMs) < OVERLAY_TTL_MS) {
            return@withContext
        }
        val baseUrl = normalizedBaseUrl()
        val (fetchedOverrides, fetchedCustom) = coroutineScope {
            val overridesDeferred = async {
                fetchJsonArrayReadOnly("$baseUrl/rest/v1/catalog_overrides?select=*&limit=5000")
            }
            val customDeferred = async {
                fetchJsonArrayReadOnly("$baseUrl/rest/v1/custom_products?select=*&order=created_at.desc&limit=5000")
            }
            overridesDeferred.await() to customDeferred.await()
        }

        var anySuccess = false
        if (fetchedOverrides != null) {
            overridesCache = parseOverridesJsonArray(fetchedOverrides)
            anySuccess = true
        }
        if (fetchedCustom != null) {
            customProductsCache = parseCustomProductsJsonArray(fetchedCustom)
            anySuccess = true
        }
        if (anySuccess) {
            lastOverlaySyncMs = System.currentTimeMillis()
        }
    }

    private fun normalizedBaseUrl(): String = PharmacyConfig.SUPABASE_URL.trim().removeSuffix("/").let { url ->
        if (url.startsWith("http://")) "https://" + url.removePrefix("http://") else url
    }

    private suspend fun fetchJsonArrayReadOnly(requestUrl: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            coroutineContext.ensureActive()
            connection = (URL(requestUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("apikey", PharmacyConfig.SUPABASE_ANON_KEY)
                setRequestProperty("Accept", "application/json")
            }
            val code = connection.responseCode
            if (code in 200..299) {
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                // Table may not exist yet before the owner runs the one-time SQL setup
                Log.d(TAG, "Read-only overlay endpoint returned HTTP $code for $requestUrl")
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Read-only overlay fetch skipped ($requestUrl): ${e.message}")
            null
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Merges a master ProductEntity with its `catalog_overrides` record (if any).
     * Returns null when `forCustomer == true` and the override marks the product hidden.
     */
    fun mergeMasterWithOverride(
        master: ProductEntity,
        override: CatalogOverrideRecord? = overridesCache[master.id],
        forCustomer: Boolean = true
    ): ProductEntity? {
        if (override == null) return master
        if (forCustomer && override.hidden) return null

        val effectivePrice = override.price?.coerceAtLeast(0.0) ?: master.price
        val effectiveStock = when (override.available) {
            true -> if (master.stock > 0) master.stock else 50
            false -> 0
            null -> master.stock
        }
        val effectiveImageUrl = when {
            override.imageUrl == null -> sanitizeImageUrl(master.imageUrl)
            else -> sanitizeImageUrl(override.imageUrl)
        }
        val metaJson = CatalogProductMeta.encode(
            oldPrice = override.oldPrice,
            isCustomProduct = false,
            hasOverride = true,
            isHidden = override.hidden,
            existingJson = master.extraFieldsJson
        )
        return master.copy(
            price = effectivePrice,
            stock = effectiveStock,
            imageUrl = effectiveImageUrl,
            imageStatus = if (effectiveImageUrl.isNotBlank()) ImageStatus.FOUND else ImageStatus.MISSING,
            imageApproved = effectiveImageUrl.isNotBlank(),
            extraFieldsJson = metaJson
        )
    }

    /**
     * Fetches master products matching specific IDs (used for bulk import matching and dashboard filters).
     */
    suspend fun fetchMasterProductsByIds(ids: List<Long>): Result<List<ProductEntity>> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext Result.success(emptyList())
        val baseUrl = normalizedBaseUrl()
        val allFetched = mutableListOf<ProductEntity>()
        try {
            for (chunk in ids.distinct().chunked(80)) {
                coroutineContext.ensureActive()
                val inClause = chunk.joinToString(",")
                val url = "$baseUrl/rest/v1/products?select=id,code,name_ar,name_en,price,category,subcategory,image_url,in_stock&id=in.($inClause)&limit=100"
                val json = fetchJsonArrayReadOnly(url) ?: continue
                allFetched.addAll(parseProductsJsonArray(json))
            }
            Result.success(allFetched)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Fetches a single customer-facing product by ID (custom or master + override),
     * ensuring `image_url` is selected directly from Supabase `products`.
     * Returns null safely when offline or not found.
     */
    suspend fun fetchProductByIdMerged(productId: Long): ProductEntity? = withContext(Dispatchers.IO) {
        if (productId <= 0L) return@withContext null
        ensureOverlaySynced(forceRefresh = false)
        if (productId >= CustomProductRecord.CUSTOM_ID_BASE) {
            return@withContext customProductsCache.firstOrNull { it.id == productId }?.toProductEntity()
        }
        val baseUrl = normalizedBaseUrl()
        val url = "$baseUrl/rest/v1/products?select=*&id=eq.$productId&limit=1"
        val json = fetchJsonArrayReadOnly(url) ?: return@withContext null
        val master = runCatching { parseProductsJsonArray(json).firstOrNull() }.getOrNull() ?: return@withContext null
        mergeMasterWithOverride(master, forCustomer = true)
    }

    /**
     * Searches master products by exact Arabic or English name (case-insensitive) for bulk CSV/Excel matching.
     */
    suspend fun findMasterProductByName(nameAr: String, nameEn: String): ProductEntity? = withContext(Dispatchers.IO) {
        val searchCandidate = nameAr.trim().ifBlank { nameEn.trim() }
        val normalized = normalizeSearchTerm(searchCandidate)
        if (normalized.isBlank()) return@withContext null
        val baseUrl = normalizedBaseUrl()
        val encoded = URLEncoder.encode("*$normalized*", "UTF-8")
        val url = "$baseUrl/rest/v1/products?select=id,code,name_ar,name_en,price,category,subcategory,image_url,in_stock&search_text=ilike.$encoded&limit=15"
        val json = fetchJsonArrayReadOnly(url) ?: return@withContext null
        val candidates = parseProductsJsonArray(json)
        val normAr = normalizeSearchTerm(nameAr)
        val normEn = normalizeSearchTerm(nameEn)
        candidates.firstOrNull { p ->
            (normAr.isNotBlank() && normalizeSearchTerm(p.nameAr) == normAr) ||
                (normEn.isNotBlank() && normalizeSearchTerm(p.nameEn) == normEn)
        }
    }

    /**
     * Fetches a raw page of master `products` (without hiding overridden rows) for the pharmacist dashboard.
     */
    suspend fun fetchRawMasterPage(
        searchQuery: String = "",
        categoryFilter: DawakCatalogCategory? = null,
        limit: Int = PAGE_SIZE,
        offset: Int = 0
    ): Result<SupabaseCatalogPage> = withContext(Dispatchers.IO) {
        coroutineContext.ensureActive()
        val normalizedSearch = normalizeSearchTerm(searchQuery)
        val queryParams = mutableListOf<String>()
        queryParams.add("select=id,code,name_ar,name_en,price,category,subcategory,image_url,in_stock")
        when (categoryFilter) {
            DawakCatalogCategory.MEDICINE -> queryParams.add("category=eq.medicine")
            DawakCatalogCategory.COSMETIC -> queryParams.add("category=eq.cosmetic")
            DawakCatalogCategory.SKIN -> {
                queryParams.add("category=eq.cosmetic")
                queryParams.add("subcategory=eq.skin")
            }
            DawakCatalogCategory.HAIR -> {
                queryParams.add("category=eq.cosmetic")
                queryParams.add("subcategory=eq.hair")
            }
            DawakCatalogCategory.BODY -> {
                queryParams.add("category=eq.cosmetic")
                queryParams.add("subcategory=eq.body")
            }
            null -> Unit
        }
        if (normalizedSearch.isNotEmpty()) {
            val numericId = normalizedSearch.toLongOrNull()
            val encodedPattern = URLEncoder.encode("*$normalizedSearch*", "UTF-8")
            if (numericId != null) {
                queryParams.add("or=(id.eq.$numericId,search_text.ilike.$encodedPattern)")
            } else {
                queryParams.add("search_text=ilike.$encodedPattern")
            }
        }
        queryParams.add("order=id.asc")
        queryParams.add("limit=${limit.coerceIn(1, 1000)}")
        queryParams.add("offset=${offset.coerceAtLeast(0)}")

        val requestUrl = "${normalizedBaseUrl()}/rest/v1/products?${queryParams.joinToString("&")}"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(requestUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("apikey", PharmacyConfig.SUPABASE_ANON_KEY)
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Prefer", "count=exact")
            }
            coroutineContext.ensureActive()
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                val errBody = runCatching {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull().orEmpty()
                throw IOException("HTTP $statusCode: ${errBody.ifBlank { connection.responseMessage.orEmpty() }}")
            }
            val contentRange = connection.getHeaderField("Content-Range")
                ?: connection.getHeaderField("content-range")
            val bodyText = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val items = parseProductsJsonArray(bodyText)
            val parsedTotal = parseContentRangeTotal(contentRange)
            val totalCount = parsedTotal ?: (offset + items.size)
            val hasMore = if (parsedTotal != null) {
                (offset + items.size) < parsedTotal && items.isNotEmpty()
            } else {
                items.size >= limit
            }
            Result.success(
                SupabaseCatalogPage(
                    items = items,
                    totalCount = totalCount,
                    offset = offset,
                    limit = limit,
                    hasMore = hasMore
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Fetches the exact product count for a cosmetic subcategory ("hair" | "skin" | "body")
     * using a lightweight count-only query (`select=id&limit=1` with `Prefer: count=exact`).
     * Cached in memory and SharedPreferences so it does not re-query on every visit.
     */
    suspend fun fetchCosmeticSubcategoryCount(
        subcategory: String,
        forceRefresh: Boolean = false
    ): Result<Int> = withContext(Dispatchers.IO) {
        coroutineContext.ensureActive()
        val cleanSubcat = subcategory.trim().lowercase(Locale.ROOT)
            .takeIf { it in VALID_SUBCATEGORIES }
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid subcategory: $subcategory"))

        if (!forceRefresh) {
            memoryCountCache[cleanSubcat]?.let { cached ->
                if (cached > 0) return@withContext Result.success(cached)
            }
        }

        ensureOverlaySynced(forceRefresh = forceRefresh)
        val baseUrl = normalizedBaseUrl()
        val requestUrl = "$baseUrl/rest/v1/products?select=id&category=eq.cosmetic&subcategory=eq.$cleanSubcat&limit=1"

        var connection: HttpURLConnection? = null
        try {
            val url = URL(requestUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
                // Send publishable key ONLY in `apikey` header; NEVER in `Authorization: Bearer`.
                setRequestProperty("apikey", PharmacyConfig.SUPABASE_ANON_KEY)
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Prefer", "count=exact")
            }

            coroutineContext.ensureActive()
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                val errBody = runCatching {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull().orEmpty()
                throw IOException("HTTP $statusCode: ${errBody.ifBlank { connection.responseMessage.orEmpty() }}")
            }

            val contentRange = connection.getHeaderField("Content-Range")
                ?: connection.getHeaderField("content-range")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            coroutineContext.ensureActive()

            val masterTotal = parseContentRangeTotal(contentRange)
                ?: throw IOException("Missing Content-Range count for subcategory=$cleanSubcat")
            val customExtra = customProductsCache.count {
                DawakCatalogCategory.fromRaw(it.category).subcategory == cleanSubcat
            }
            val total = (masterTotal + customExtra).coerceAtLeast(0)

            memoryCountCache[cleanSubcat] = total
            saveSubcategoryCountToPrefs(cleanSubcat, total)
            Result.success(total)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Supabase subcategory count query failed ($requestUrl): ${e.message}")
            val fallback = getCachedSubcategoryCount(cleanSubcat)
            if (fallback != null && fallback > 0) {
                Result.success(fallback)
            } else {
                Result.failure(e)
            }
        } finally {
            connection?.disconnect()
        }
    }

    fun getCachedSubcategoryCount(subcategory: String): Int? {
        val cleanSubcat = subcategory.trim().lowercase(Locale.ROOT)
            .takeIf { it in VALID_SUBCATEGORIES } ?: return null
        memoryCountCache[cleanSubcat]?.let { if (it > 0) return it }
        val stored = cachePrefs.getInt("count_cosmetic_$cleanSubcat", -1)
        if (stored > 0) {
            memoryCountCache[cleanSubcat] = stored
            return stored
        }
        return null
    }

    private fun saveSubcategoryCountToPrefs(subcategory: String, count: Int) {
        if (count > 0) {
            runCatching {
                cachePrefs.edit().putInt("count_cosmetic_$subcategory", count).apply()
            }
        }
    }

    /**
     * Fetches a merged page of customer products from Supabase:
     *   master `products` + `catalog_overrides` (overrides winning, hidden excluded) + `custom_products`
     *   (including smart medical search over `uses`).
     */
    suspend fun fetchProductsPage(
        section: String?, // "medicine" | "skincare" | null (all)
        subcategory: String? = null, // "skin" | "body" | "hair" | null
        searchQuery: String = "",
        sortOption: CatalogSortOption = CatalogSortOption.DEFAULT,
        inStockOnly: Boolean = false,
        minPrice: Float? = null,
        maxPrice: Float? = null,
        limit: Int = PAGE_SIZE,
        offset: Int = 0,
        forceRefreshOverlay: Boolean = false
    ): Result<SupabaseCatalogPage> = withContext(Dispatchers.IO) {
        coroutineContext.ensureActive()

        ensureOverlaySynced(forceRefresh = forceRefreshOverlay)

        val dbCategory = when (section?.lowercase(Locale.ROOT)) {
            "medicine", "medicines" -> "medicine"
            "skincare", "cosmetic", "cosmetics" -> "cosmetic"
            else -> null
        }
        val cleanSubcat = subcategory?.trim()?.lowercase(Locale.ROOT)
            ?.takeIf { it in VALID_SUBCATEGORIES }
        val normalizedSearch = normalizeSearchTerm(searchQuery)

        val queryParams = mutableListOf<String>()
        queryParams.add("select=id,code,name_ar,name_en,price,category,subcategory,image_url,in_stock")

        if (dbCategory != null) {
            queryParams.add("category=eq.$dbCategory")
        }
        if (dbCategory == "cosmetic" && cleanSubcat != null) {
            queryParams.add("subcategory=eq.$cleanSubcat")
        }
        if (normalizedSearch.isNotEmpty()) {
            val encodedPattern = URLEncoder.encode("*$normalizedSearch*", "UTF-8")
            queryParams.add("search_text=ilike.$encodedPattern")
        }
        if (inStockOnly) {
            queryParams.add("in_stock=eq.true")
        }
        if (minPrice != null && minPrice > 0f) {
            queryParams.add("price=gte.$minPrice")
        }
        if (maxPrice != null && maxPrice > 0f) {
            queryParams.add("price=lte.$maxPrice")
        }

        val orderClause = when (sortOption) {
            CatalogSortOption.DEFAULT -> "id.asc"
            CatalogSortOption.NAME_ASC -> "name_ar.asc,id.asc"
            CatalogSortOption.NAME_DESC -> "name_ar.desc,id.asc"
            CatalogSortOption.PRICE_ASC -> "price.asc,id.asc"
            CatalogSortOption.PRICE_DESC -> "price.desc,id.asc"
        }
        queryParams.add("order=$orderClause")
        queryParams.add("limit=${limit.coerceIn(1, 100)}")
        queryParams.add("offset=${offset.coerceAtLeast(0)}")

        val baseUrl = normalizedBaseUrl()
        val requestUrl = "$baseUrl/rest/v1/products?${queryParams.joinToString("&")}"

        var connection: HttpURLConnection? = null
        try {
            val url = URL(requestUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
                // Send publishable key ONLY in `apikey` header; NEVER in `Authorization: Bearer`.
                setRequestProperty("apikey", PharmacyConfig.SUPABASE_ANON_KEY)
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Prefer", "count=exact")
            }

            coroutineContext.ensureActive()
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                val errBody = runCatching {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull().orEmpty()
                throw IOException("HTTP $statusCode: ${errBody.ifBlank { connection.responseMessage.orEmpty() }}")
            }

            val contentRange = connection.getHeaderField("Content-Range")
                ?: connection.getHeaderField("content-range")
            val bodyText = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            coroutineContext.ensureActive()

            val rawMasterItems = parseProductsJsonArray(bodyText)
            val mergedMasterItems = rawMasterItems.mapNotNull { master ->
                val merged = mergeMasterWithOverride(master, forCustomer = true) ?: return@mapNotNull null
                if (inStockOnly && merged.stock <= 0) return@mapNotNull null
                if (minPrice != null && minPrice > 0f && merged.price < minPrice.toDouble()) return@mapNotNull null
                if (maxPrice != null && maxPrice > 0f && merged.price > maxPrice.toDouble()) return@mapNotNull null
                merged
            }

            val matchingCustomItems = if (offset == 0) {
                filterCustomProductsForCustomer(
                    dbCategory = dbCategory,
                    cleanSubcat = cleanSubcat,
                    normalizedSearch = normalizedSearch,
                    inStockOnly = inStockOnly,
                    minPrice = minPrice,
                    maxPrice = maxPrice
                )
            } else {
                emptyList()
            }

            val combined = if (matchingCustomItems.isNotEmpty()) {
                val all = matchingCustomItems + mergedMasterItems
                when (sortOption) {
                    CatalogSortOption.DEFAULT -> all
                    CatalogSortOption.NAME_ASC -> all.sortedBy { it.nameAr.ifBlank { it.nameEn }.lowercase(Locale.ROOT) }
                    CatalogSortOption.NAME_DESC -> all.sortedByDescending { it.nameAr.ifBlank { it.nameEn }.lowercase(Locale.ROOT) }
                    CatalogSortOption.PRICE_ASC -> all.sortedBy { it.price }
                    CatalogSortOption.PRICE_DESC -> all.sortedByDescending { it.price }
                }
            } else {
                mergedMasterItems
            }

            val parsedTotal = parseContentRangeTotal(contentRange)
            val customTotalForQuery = if (offset == 0) {
                matchingCustomItems.size
            } else {
                filterCustomProductsForCustomer(
                    dbCategory = dbCategory,
                    cleanSubcat = cleanSubcat,
                    normalizedSearch = normalizedSearch,
                    inStockOnly = inStockOnly,
                    minPrice = minPrice,
                    maxPrice = maxPrice
                ).size
            }
            val totalCount = ((parsedTotal ?: (offset + rawMasterItems.size)) + customTotalForQuery)
                .coerceAtLeast(combined.size)
            val hasMore = if (parsedTotal != null) {
                (offset + rawMasterItems.size) < parsedTotal && rawMasterItems.isNotEmpty()
            } else {
                rawMasterItems.size >= limit
            }

            val page = SupabaseCatalogPage(
                items = combined,
                totalCount = totalCount,
                offset = offset,
                limit = limit,
                hasMore = hasMore,
                isFromFallbackCache = false
            )

            // Cache the first page when not searching so we have a short fallback cache if network fails later
            if (offset == 0 && normalizedSearch.isEmpty() && combined.isNotEmpty()) {
                val cacheKey = buildCacheKey(dbCategory, cleanSubcat, sortOption)
                memoryCache[cacheKey] = page
                savePageToPrefsCache(cacheKey, bodyText, totalCount, limit)
                if (dbCategory == "cosmetic" && cleanSubcat != null && !inStockOnly && minPrice == null && maxPrice == null && parsedTotal != null) {
                    val adjTotal = parsedTotal + customTotalForQuery
                    memoryCountCache[cleanSubcat] = adjTotal
                    saveSubcategoryCountToPrefs(cleanSubcat, adjTotal)
                }
            }

            Result.success(page)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Supabase catalog request failed ($requestUrl): ${e.message}")
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    private fun filterCustomProductsForCustomer(
        dbCategory: String?,
        cleanSubcat: String?,
        normalizedSearch: String,
        inStockOnly: Boolean,
        minPrice: Float?,
        maxPrice: Float?
    ): List<ProductEntity> {
        if (customProductsCache.isEmpty()) return emptyList()
        return customProductsCache.mapNotNull { custom ->
            val cat = DawakCatalogCategory.fromRaw(custom.category)
            if (dbCategory == "medicine" && cat.section != "medicine") return@mapNotNull null
            if (dbCategory == "cosmetic" && cat.section != "skincare") return@mapNotNull null
            if (dbCategory == "cosmetic" && cleanSubcat != null && cat.subcategory != cleanSubcat) return@mapNotNull null
            if (inStockOnly && !custom.available) return@mapNotNull null
            if (minPrice != null && minPrice > 0f && custom.price < minPrice.toDouble()) return@mapNotNull null
            if (maxPrice != null && maxPrice > 0f && custom.price > maxPrice.toDouble()) return@mapNotNull null

            val entity = custom.toProductEntity()
            if (normalizedSearch.isNotEmpty()) {
                val matchText = entity.normalizedName
                val usesMatched = custom.uses.any { normalizeSearchTerm(it).contains(normalizedSearch) }
                if (!matchText.contains(normalizedSearch) && !usesMatched) {
                    return@mapNotNull null
                }
            }
            entity
        }
    }

    /**
     * Returns the last cached successful first page for the given section/subcategory if available.
     */
    fun getCachedPage(
        section: String?,
        subcategory: String? = null,
        sortOption: CatalogSortOption = CatalogSortOption.DEFAULT
    ): SupabaseCatalogPage? {
        val dbCategory = when (section?.lowercase(Locale.ROOT)) {
            "medicine", "medicines" -> "medicine"
            "skincare", "cosmetic", "cosmetics" -> "cosmetic"
            else -> null
        }
        val cleanSubcat = subcategory?.trim()?.lowercase(Locale.ROOT)
            ?.takeIf { it in VALID_SUBCATEGORIES }
        val primaryKey = buildCacheKey(dbCategory, cleanSubcat, sortOption)
        memoryCache[primaryKey]?.let { return it.copy(isFromFallbackCache = true) }
        loadPageFromPrefsCache(primaryKey)?.let {
            memoryCache[primaryKey] = it
            return it.copy(isFromFallbackCache = true)
        }

        // Fall back to default-sort cache for the same category/subcategory
        val defaultSortKey = buildCacheKey(dbCategory, cleanSubcat, CatalogSortOption.DEFAULT)
        memoryCache[defaultSortKey]?.let { return it.copy(isFromFallbackCache = true) }
        loadPageFromPrefsCache(defaultSortKey)?.let {
            memoryCache[defaultSortKey] = it
            return it.copy(isFromFallbackCache = true)
        }
        return null
    }

    private fun buildCacheKey(
        dbCategory: String?,
        subcategory: String?,
        sortOption: CatalogSortOption
    ): String = "${dbCategory ?: "all"}_${subcategory ?: "all"}_${sortOption.name}"

    private fun savePageToPrefsCache(
        cacheKey: String,
        rawJson: String,
        totalCount: Int,
        limit: Int
    ) {
        runCatching {
            val wrapper = JSONObject().apply {
                put("totalCount", totalCount)
                put("limit", limit)
                put("rawJson", rawJson)
                put("savedAt", System.currentTimeMillis())
            }
            cachePrefs.edit().putString("page_$cacheKey", wrapper.toString()).apply()
        }
    }

    private fun loadPageFromPrefsCache(cacheKey: String): SupabaseCatalogPage? {
        val raw = cachePrefs.getString("page_$cacheKey", null) ?: return null
        return runCatching {
            val wrapper = JSONObject(raw)
            val totalCount = wrapper.optInt("totalCount", 0)
            val limit = wrapper.optInt("limit", PAGE_SIZE)
            val rawJson = wrapper.optString("rawJson", "[]")
            val rawItems = parseProductsJsonArray(rawJson)
            val items = rawItems.mapNotNull { mergeMasterWithOverride(it, forCustomer = true) }
            if (items.isEmpty()) return null
            SupabaseCatalogPage(
                items = items,
                totalCount = totalCount.coerceAtLeast(items.size),
                offset = 0,
                limit = limit,
                hasMore = items.size < totalCount,
                isFromFallbackCache = true
            )
        }.getOrNull()
    }

    /**
     * Re-applies the latest in-memory `catalog_overrides` and `custom_products` snapshot
     * to a cached ProductEntity (used for live cart, open detail screens, and search lists).
     * Returns null if a custom product was deleted or a master product was hidden.
     */
    fun applyLiveOverlayToProduct(product: ProductEntity): ProductEntity? {
        if (product.id >= CustomProductRecord.CUSTOM_ID_BASE) {
            val freshCustom = customProductsCache.firstOrNull { it.id == product.id } ?: return null
            return freshCustom.toProductEntity()
        }
        return mergeMasterWithOverride(product, overridesCache[product.id], forCustomer = true)
    }

    /**
     * Paginates through all master catalog products matching a DawakCatalogCategory
     * (used by the pharmacist bulk category percentage pricing tool).
     */
    suspend fun fetchAllMasterProductsInCategory(
        category: DawakCatalogCategory,
        onPageFetched: (Int) -> Unit = {}
    ): Result<List<ProductEntity>> = withContext(Dispatchers.IO) {
        val result = mutableListOf<ProductEntity>()
        val pageSize = 1000
        var offset = 0
        try {
            while (true) {
                coroutineContext.ensureActive()
                val pageResult = fetchRawMasterPage(
                    searchQuery = "",
                    categoryFilter = category,
                    limit = pageSize,
                    offset = offset
                )
                val page = pageResult.getOrElse { return@withContext Result.failure(it) }
                result.addAll(page.items)
                onPageFetched(result.size)
                if (page.items.size < pageSize || !page.hasMore) break
                offset += pageSize
                if (offset > 50_000) break
            }
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        const val PAGE_SIZE = 30
        private const val OVERLAY_TTL_MS = 20_000L
        private const val PREFS_NAME = "dawak_supabase_catalog_cache"
        val VALID_SUBCATEGORIES = setOf("skin", "body", "hair")
        private val DIACRITICS_REGEX = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
        private val MULTI_SPACE_REGEX = Regex("\\s+")

        /**
         * Normalizes user search text identically to the Supabase `search_text` column:
         * - lowercase
         * - strip Arabic diacritics / tatweel
         * - replace أ إ آ ٱ with ا
         * - replace ة with ه
         * - replace ى with ي
         * - collapse whitespace and trim
         */
        fun normalizeSearchTerm(raw: String): String {
            if (raw.isBlank()) return ""
            val lower = raw.lowercase(Locale.ROOT)
            val noDiacritics = DIACRITICS_REGEX.replace(lower, "")
            val sb = StringBuilder(noDiacritics.length)
            for (ch in noDiacritics) {
                when (ch) {
                    'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                    'ة' -> sb.append('ه')
                    'ى' -> sb.append('ي')
                    else -> sb.append(ch)
                }
            }
            return MULTI_SPACE_REGEX.replace(sb.toString(), " ").trim()
        }

        fun parseContentRangeTotal(contentRange: String?): Int? {
            if (contentRange.isNullOrBlank()) return null
            val slashIdx = contentRange.lastIndexOf('/')
            if (slashIdx < 0 || slashIdx >= contentRange.lastIndex) return null
            val totalPart = contentRange.substring(slashIdx + 1).trim()
            return totalPart.toIntOrNull()
        }

        fun parseOverridesJsonArray(jsonText: String): Map<Long, CatalogOverrideRecord> {
            val arr = JSONArray(jsonText)
            val map = LinkedHashMap<Long, CatalogOverrideRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val record = parseOverrideObject(obj) ?: continue
                map[record.productId] = record
            }
            return map
        }

        fun parseOverrideObject(obj: JSONObject): CatalogOverrideRecord? {
            val productId = obj.optLong("product_id", 0L)
            if (productId <= 0L) return null
            val price = if (obj.has("price") && !obj.isNull("price")) {
                obj.optDouble("price", Double.NaN).takeIf { !it.isNaN() && it >= 0.0 }
            } else null
            val oldPrice = if (obj.has("old_price") && !obj.isNull("old_price")) {
                obj.optDouble("old_price", Double.NaN).takeIf { !it.isNaN() && it >= 0.0 }
            } else null
            val available = if (obj.has("available") && !obj.isNull("available")) {
                obj.optBoolean("available", true)
            } else null
            val hidden = if (obj.has("hidden") && !obj.isNull("hidden")) {
                obj.optBoolean("hidden", false)
            } else false
            val imageUrl = if (obj.has("image_url") && !obj.isNull("image_url")) {
                val raw = obj.optString("image_url", "").trim()
                when {
                    raw.equals("null", ignoreCase = true) ||
                        raw.equals("none", ignoreCase = true) ||
                        raw.equals("undefined", ignoreCase = true) -> null
                    else -> raw
                }
            } else null
            val updatedAt = if (obj.isNull("updated_at")) "" else obj.optString("updated_at", "")
            val updatedBy = if (obj.isNull("updated_by")) "" else obj.optString("updated_by", "")
            return CatalogOverrideRecord(
                productId = productId,
                price = price,
                oldPrice = oldPrice,
                available = available,
                hidden = hidden,
                imageUrl = imageUrl,
                updatedAt = updatedAt,
                updatedBy = updatedBy
            )
        }

        fun parseCustomProductsJsonArray(jsonText: String): List<CustomProductRecord> {
            val arr = JSONArray(jsonText)
            return buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    parseCustomProductObject(obj)?.let { add(it) }
                }
            }
        }

        fun parseCustomProductObject(obj: JSONObject): CustomProductRecord? {
            val id = obj.optLong("id", 0L)
            val nameAr = if (obj.isNull("name_ar")) "" else obj.optString("name_ar", "").trim()
            val nameEn = if (obj.isNull("name_en")) "" else obj.optString("name_en", "").trim()
            if (id <= 0L || (nameAr.isBlank() && nameEn.isBlank())) return null
            val concentrationForm = if (obj.isNull("concentration_form")) "" else obj.optString("concentration_form", "").trim()
            val category = if (obj.isNull("category")) "medicine" else obj.optString("category", "medicine").trim()
            val packageType = if (obj.isNull("package_type")) "" else obj.optString("package_type", "").trim()
            val strengthCode = if (obj.isNull("strength_code")) "" else obj.optString("strength_code", "").trim()
            val price = obj.optDouble("price", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
            val oldPrice = if (obj.has("old_price") && !obj.isNull("old_price")) {
                obj.optDouble("old_price", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
            } else null
            val available = if (obj.has("available") && !obj.isNull("available")) {
                obj.optBoolean("available", true)
            } else true
            val uses = buildList {
                val arr = obj.optJSONArray("uses")
                if (arr != null) {
                    for (j in 0 until arr.length()) {
                        val s = arr.optString(j, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }
            val imageUrl = sanitizeImageUrl(
                if (obj.isNull("image_url")) "" else obj.optString("image_url", "")
            )
            val createdAt = if (obj.isNull("created_at")) "" else obj.optString("created_at", "")
            val updatedAt = if (obj.isNull("updated_at")) "" else obj.optString("updated_at", "")
            val updatedBy = if (obj.isNull("updated_by")) "" else obj.optString("updated_by", "")
            return CustomProductRecord(
                id = id,
                nameAr = nameAr,
                nameEn = nameEn,
                concentrationForm = concentrationForm,
                category = category,
                packageType = packageType,
                strengthCode = strengthCode,
                price = price,
                oldPrice = oldPrice,
                available = available,
                uses = uses,
                imageUrl = imageUrl,
                createdAt = createdAt,
                updatedAt = updatedAt,
                updatedBy = updatedBy
            )
        }

        fun parseProductsJsonArray(jsonText: String): List<ProductEntity> {
            val arr = JSONArray(jsonText)
            return buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    parseProductObject(obj)?.let { add(it) }
                }
            }
        }

        fun parseProductObject(obj: JSONObject): ProductEntity? {
            val rawId = obj.optLong("id", 0L)
            val code = if (obj.isNull("code")) "" else obj.optString("code", "").trim()
            val id = if (rawId > 0L) rawId else stableIdFromCode(code)
            val nameAr = if (obj.isNull("name_ar")) "" else obj.optString("name_ar", "").trim()
            val rawNameEn = if (obj.isNull("name_en")) "" else obj.optString("name_en", "").trim()
            if (nameAr.isBlank() && rawNameEn.isBlank()) return null

            val resolvedNameAr = nameAr.ifBlank { rawNameEn }
            val resolvedNameEn = rawNameEn.ifBlank { resolvedNameAr }

            val price = obj.optDouble("price", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
            val rawCategory = if (obj.isNull("category")) "medicine" else obj.optString("category", "medicine").trim().lowercase(Locale.ROOT)
            val isCosmetic = rawCategory == "cosmetic" || rawCategory == "skincare"
            val section = if (isCosmetic) "skincare" else "medicine"

            val subcat = if (obj.isNull("subcategory")) {
                ""
            } else {
                obj.optString("subcategory", "").trim().lowercase(Locale.ROOT)
            }

            val (categoryEn, categoryAr) = if (isCosmetic) {
                when (subcat) {
                    "skin" -> "Skin" to "بشرة"
                    "body" -> "Body" to "جسم"
                    "hair" -> "Hair" to "شعر"
                    else -> "Cosmetics" to "مستحضرات تجميل"
                }
            } else {
                "Medicines" to "أدوية"
            }

            val (subcatEn, subcatAr) = when (subcat) {
                "skin" -> "skin" to "بشرة"
                "body" -> "body" to "جسم"
                "hair" -> "hair" to "شعر"
                else -> "" to ""
            }

            val imageUrl = sanitizeImageUrl(
                if (obj.isNull("image_url")) "" else obj.optString("image_url", "")
            )
            val inStock = if (obj.has("in_stock") && !obj.isNull("in_stock")) {
                obj.optBoolean("in_stock", true)
            } else {
                true
            }

            val resolvedCode = code.ifBlank { id.toString() }
            val rawBarcode = if (obj.has("barcode") && !obj.isNull("barcode")) {
                obj.optString("barcode", "").trim().let { value ->
                    if (value.equals("null", ignoreCase = true) ||
                        value.equals("none", ignoreCase = true) ||
                        value.equals("undefined", ignoreCase = true) ||
                        value.equals("n/a", ignoreCase = true)
                    ) "" else value
                }
            } else {
                ""
            }

            return ProductEntity(
                id = id,
                stableKey = resolvedCode,
                barcode = rawBarcode,
                // Store raw name_en (can be empty) in `name` so snapshots know if name_en was empty,
                // while `nameEn` always falls back to `nameAr` for display.
                name = rawNameEn,
                normalizedName = normalizeSearchTerm(
                    if (rawBarcode.isNotBlank()) "$resolvedNameAr $rawNameEn $resolvedCode $rawBarcode"
                    else "$resolvedNameAr $rawNameEn $resolvedCode"
                ),
                nameEn = resolvedNameEn,
                nameAr = resolvedNameAr,
                section = section,
                categoryEn = categoryEn,
                categoryAr = categoryAr,
                subcategoryEn = subcatEn,
                subcategoryAr = subcatAr,
                price = price,
                stock = if (inStock) 50 else 0,
                imageUrl = imageUrl,
                imageStatus = if (imageUrl.isNotBlank()) ImageStatus.FOUND else ImageStatus.MISSING,
                imageApproved = imageUrl.isNotBlank()
            )
        }

        fun sanitizeImageUrl(raw: String?): String {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return ""
            return if (
                trimmed.equals("null", ignoreCase = true) ||
                trimmed.equals("none", ignoreCase = true) ||
                trimmed.equals("undefined", ignoreCase = true) ||
                trimmed.equals("n/a", ignoreCase = true)
            ) {
                ""
            } else {
                trimmed
            }
        }

        fun stableIdFromCode(code: String): Long {
            val clean = code.trim()
            val numeric = clean.toLongOrNull()
            if (numeric != null && numeric > 0L) return numeric
            var h = 1125899906842597L
            for (ch in clean) {
                h = 31L * h + ch.code.toLong()
            }
            return (abs(h) % 900_000_000_000_000L) + 1_000_000L
        }
    }
}
