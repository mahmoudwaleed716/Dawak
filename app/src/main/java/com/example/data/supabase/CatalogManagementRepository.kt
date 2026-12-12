package com.example.data.supabase

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.config.PharmacyConfig
import com.example.importer.SpreadsheetParser
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.roundToInt

private const val MGMT_TAG = "CatalogMgmtRepo"

class PharmacistAuthRequiredException(message: String) : IllegalStateException(message)

class PharmacistUnauthorizedException(
    val statusCode: Int,
    val rawMessage: String
) : SecurityException("HTTP $statusCode: $rawMessage")

class CatalogTablesNotProvisionedException(
    val statusCode: Int,
    val rawMessage: String
) : IllegalStateException("HTTP $statusCode: $rawMessage")

class CatalogWriteException(
    val statusCode: Int,
    val rawMessage: String
) : IOException("HTTP $statusCode: $rawMessage")

/**
 * Authenticated Supabase write repository for Dawak Pharmacist/Owner product management.
 *
 * Security invariants:
 * 1. Never stores or sends any Supabase `service_role` / `sb_secret_*` key.
 * 2. Sends ONLY the public publishable key in `apikey` + the real Firebase ID token in
 *    `Authorization: Bearer <firebase_id_token>`, verified server-side by Supabase Third-Party Auth
 *    and PostgreSQL RLS (`public.is_dawak_pharmacist()`).
 * 3. Master `products` table is strictly READ-ONLY; all edits go to `catalog_overrides` or `custom_products`.
 */
class CatalogManagementRepository(
    private val catalogRepo: SupabaseCatalogRepository
) {
    private fun normalizedBaseUrl(): String =
        PharmacyConfig.SUPABASE_URL.trim().removeSuffix("/").let { url ->
            if (url.startsWith("http://")) "https://" + url.removePrefix("http://") else url
        }

    private fun validatedPublishableKey(): String {
        val key = PharmacyConfig.SUPABASE_ANON_KEY.trim()
        require(key.isNotEmpty() && !key.startsWith("sb_secret_") && !key.contains("service_role", ignoreCase = true)) {
            "Invalid Supabase client key configuration."
        }
        return key
    }

    /**
     * Fetches the currently signed-in Firebase user's real ID token for Supabase Third-Party Auth.
     * Anonymous or unauthenticated sessions are explicitly rejected.
     */
    private suspend fun requireFirebaseIdToken(forceRefresh: Boolean = false): Pair<String, String> {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null || user.isAnonymous) {
            throw PharmacistAuthRequiredException("Pharmacist Google account sign-in is required.")
        }
        val tokenResult = user.getIdToken(forceRefresh).await()
        val token = tokenResult?.token?.trim().orEmpty()
        if (token.isEmpty()) {
            throw PharmacistAuthRequiredException("Unable to acquire Firebase ID token.")
        }
        val actorIdentity = user.email?.takeIf { it.isNotBlank() } ?: user.uid
        return token to actorIdentity
    }

    private data class HttpResponse(val code: Int, val body: String)

    private suspend fun executeAuthenticatedJsonRequest(
        method: String,
        pathWithQuery: String,
        jsonBody: String? = null,
        preferHeader: String? = null
    ): HttpResponse = withContext(Dispatchers.IO) {
        val apiKey = validatedPublishableKey()
        val fullUrl = "${normalizedBaseUrl()}$pathWithQuery"

        suspend fun attempt(forceRefreshToken: Boolean): HttpResponse {
            coroutineContext.ensureActive()
            val (token, _) = requireFirebaseIdToken(forceRefresh = forceRefreshToken)
            var conn: HttpURLConnection? = null
            return try {
                conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = 12_000
                    readTimeout = 20_000
                    setRequestProperty("apikey", apiKey)
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Accept", "application/json")
                    if (!preferHeader.isNullOrBlank()) {
                        setRequestProperty("Prefer", preferHeader)
                    }
                    if (jsonBody != null) {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    }
                }
                if (jsonBody != null) {
                    val bytes = jsonBody.toByteArray(Charsets.UTF_8)
                    conn.setFixedLengthStreamingMode(bytes.size)
                    conn.outputStream.use { it.write(bytes) }
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                HttpResponse(code, body)
            } finally {
                conn?.disconnect()
            }
        }

        var response = attempt(forceRefreshToken = false)
        if (response.code == 401) {
            Log.w(MGMT_TAG, "HTTP 401 on $method $pathWithQuery; retrying with force-refreshed Firebase token")
            response = attempt(forceRefreshToken = true)
        }
        if (response.code !in 200..299) {
            Log.e(MGMT_TAG, "Supabase write failed ($method $pathWithQuery) HTTP ${response.code}: ${response.body}")
            throw classifyHttpError(response.code, response.body)
        }
        response
    }

    private fun classifyHttpError(code: Int, rawBody: String): Exception {
        val lower = rawBody.lowercase(Locale.ROOT)
        return when {
            code == 404 || lower.contains("pgrst205") || lower.contains("could not find the table") || lower.contains("does not exist") ->
                CatalogTablesNotProvisionedException(code, rawBody)
            code == 401 || code == 403 || lower.contains("row-level security") || lower.contains("42501") || lower.contains("jwt") ->
                PharmacistUnauthorizedException(code, rawBody)
            else ->
                CatalogWriteException(code, rawBody)
        }
    }

    // -------------------------------------------------------------------------
    // 1. Master Catalog Overrides (`catalog_overrides`)
    // -------------------------------------------------------------------------

    suspend fun upsertOverride(
        record: CatalogOverrideRecord,
        actorDisplayName: String,
        productNameForLog: String,
        action: String,
        summary: String
    ): Result<CatalogOverrideRecord> = runCatching {
        val (_, actorEmailOrUid) = requireFirebaseIdToken(false)
        val payload = JSONObject().apply {
            put("product_id", record.productId)
            put("price", record.price ?: JSONObject.NULL)
            put("old_price", record.oldPrice ?: JSONObject.NULL)
            put("available", record.available ?: JSONObject.NULL)
            put("hidden", record.hidden)
            put("image_url", record.imageUrl ?: JSONObject.NULL)
            put("updated_by", actorDisplayName.ifBlank { actorEmailOrUid })
        }

        val resp = executeAuthenticatedJsonRequest(
            method = "POST",
            pathWithQuery = "/rest/v1/catalog_overrides?on_conflict=product_id",
            jsonBody = payload.toString(),
            preferHeader = "resolution=merge-duplicates,return=representation"
        )
        val saved = parseFirstOverride(resp.body) ?: record.copy(
            updatedBy = actorDisplayName.ifBlank { actorEmailOrUid }
        )
        catalogRepo.applyLocalOverrideUpdate(saved)
        logActivityBestEffort(
            action = action,
            targetType = "master",
            targetId = record.productId.toString(),
            targetName = productNameForLog,
            summary = summary,
            actorName = actorDisplayName
        )
        saved
    }

    suspend fun resetOverride(
        productId: Long,
        productNameForLog: String,
        actorDisplayName: String
    ): Result<Unit> = runCatching {
        executeAuthenticatedJsonRequest(
            method = "DELETE",
            pathWithQuery = "/rest/v1/catalog_overrides?product_id=eq.$productId"
        )
        catalogRepo.removeLocalOverride(productId)
        logActivityBestEffort(
            action = "reset_override",
            targetType = "master",
            targetId = productId.toString(),
            targetName = productNameForLog,
            summary = "Restored original catalog values",
            actorName = actorDisplayName
        )
    }

    // -------------------------------------------------------------------------
    // 2. Custom Products (`custom_products`)
    // -------------------------------------------------------------------------

    suspend fun createCustomProduct(
        record: CustomProductRecord,
        actorDisplayName: String
    ): Result<CustomProductRecord> = runCatching {
        val (_, actorEmailOrUid) = requireFirebaseIdToken(false)
        val payload = buildCustomProductPayload(
            record = record,
            updatedBy = actorDisplayName.ifBlank { actorEmailOrUid }
        )
        val resp = executeAuthenticatedJsonRequest(
            method = "POST",
            pathWithQuery = "/rest/v1/custom_products",
            jsonBody = payload.toString(),
            preferHeader = "return=representation"
        )
        val saved = parseFirstCustomProduct(resp.body)
            ?: throw CatalogWriteException(resp.code, "Empty response when creating custom product.")
        catalogRepo.applyLocalCustomProductUpsert(saved)
        logActivityBestEffort(
            action = "create_custom",
            targetType = "custom",
            targetId = saved.id.toString(),
            targetName = saved.nameAr.ifBlank { saved.nameEn },
            summary = "Added product at ${formatSimplePrice(saved.price)} EGP",
            actorName = actorDisplayName
        )
        saved
    }

    suspend fun updateCustomProduct(
        record: CustomProductRecord,
        actorDisplayName: String,
        action: String = "update_custom",
        summary: String = "Updated product details"
    ): Result<CustomProductRecord> = runCatching {
        require(record.id > 0L) { "Custom product ID is required for update." }
        val (_, actorEmailOrUid) = requireFirebaseIdToken(false)
        val payload = buildCustomProductPayload(
            record = record,
            updatedBy = actorDisplayName.ifBlank { actorEmailOrUid }
        )
        val resp = executeAuthenticatedJsonRequest(
            method = "PATCH",
            pathWithQuery = "/rest/v1/custom_products?id=eq.${record.id}",
            jsonBody = payload.toString(),
            preferHeader = "return=representation"
        )
        val saved = parseFirstCustomProduct(resp.body) ?: record.copy(
            updatedBy = actorDisplayName.ifBlank { actorEmailOrUid }
        )
        catalogRepo.applyLocalCustomProductUpsert(saved)
        logActivityBestEffort(
            action = action,
            targetType = "custom",
            targetId = saved.id.toString(),
            targetName = saved.nameAr.ifBlank { saved.nameEn },
            summary = summary,
            actorName = actorDisplayName
        )
        saved
    }

    suspend fun deleteCustomProduct(
        customId: Long,
        productNameForLog: String,
        actorDisplayName: String
    ): Result<Unit> = runCatching {
        executeAuthenticatedJsonRequest(
            method = "DELETE",
            pathWithQuery = "/rest/v1/custom_products?id=eq.$customId"
        )
        catalogRepo.removeLocalCustomProduct(customId)
        logActivityBestEffort(
            action = "delete_custom",
            targetType = "custom",
            targetId = customId.toString(),
            targetName = productNameForLog,
            summary = "Deleted custom product",
            actorName = actorDisplayName
        )
    }

    private fun buildCustomProductPayload(
        record: CustomProductRecord,
        updatedBy: String
    ): JSONObject = JSONObject().apply {
        put("name_ar", record.nameAr.trim())
        put("name_en", record.nameEn.trim())
        put("concentration_form", record.concentrationForm.trim())
        put("category", DawakCatalogCategory.fromRaw(record.category).key)
        put("package_type", record.packageType.trim())
        put("strength_code", record.strengthCode.trim())
        put("price", record.price)
        put("old_price", record.oldPrice ?: JSONObject.NULL)
        put("available", record.available)
        put("uses", JSONArray(record.uses.map { it.trim() }.filter { it.isNotEmpty() }))
        put("image_url", record.imageUrl?.trim().orEmpty())
        put("updated_by", updatedBy)
    }

    // -------------------------------------------------------------------------
    // 3. Product Image Compression & Streaming Upload (`product-images` bucket)
    // -------------------------------------------------------------------------

    suspend fun compressAndUploadProductImage(
        context: Context,
        sourceUri: Uri,
        targetType: String,
        targetId: Long,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.05f)
            val compressed = compressImageForProductCatalog(context, sourceUri)
            onProgress(0.22f)

            val safeFolder = if (targetType == "custom") "custom" else "master"
            val objectPath = "$safeFolder/${targetId}_${UUID.randomUUID().toString().take(10)}.${compressed.extension}"
            val uploadUrl = "${normalizedBaseUrl()}/storage/v1/object/$PRODUCT_IMAGES_BUCKET/$objectPath"
            val apiKey = validatedPublishableKey()

            suspend fun uploadAttempt(forceRefreshToken: Boolean): HttpResponse {
                coroutineContext.ensureActive()
                val (token, _) = requireFirebaseIdToken(forceRefresh = forceRefreshToken)
                var conn: HttpURLConnection? = null
                return try {
                    conn = (URL(uploadUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        setFixedLengthStreamingMode(compressed.bytes.size)
                        setRequestProperty("apikey", apiKey)
                        setRequestProperty("Authorization", "Bearer $token")
                        setRequestProperty("Content-Type", compressed.mimeType)
                        setRequestProperty("x-upsert", "false")
                    }
                    val total = compressed.bytes.size.coerceAtLeast(1)
                    var written = 0
                    conn.outputStream.use { out ->
                        var offset = 0
                        while (offset < compressed.bytes.size) {
                            coroutineContext.ensureActive()
                            val chunkSize = minOf(16 * 1024, compressed.bytes.size - offset)
                            out.write(compressed.bytes, offset, chunkSize)
                            offset += chunkSize
                            written += chunkSize
                            val uploadFraction = written.toFloat() / total.toFloat()
                            onProgress((0.22f + uploadFraction * 0.74f).coerceIn(0.22f, 0.96f))
                        }
                        out.flush()
                    }
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                    HttpResponse(code, body)
                } finally {
                    conn?.disconnect()
                }
            }

            var resp = uploadAttempt(forceRefreshToken = false)
            if (resp.code == 401) {
                resp = uploadAttempt(forceRefreshToken = true)
            }
            if (resp.code !in 200..299) {
                Log.e(MGMT_TAG, "Product image upload failed HTTP ${resp.code}: ${resp.body}")
                throw classifyHttpError(resp.code, resp.body)
            }

            onProgress(1f)
            "${normalizedBaseUrl()}/storage/v1/object/public/$PRODUCT_IMAGES_BUCKET/$objectPath"
        }
    }

    /**
     * Best-effort deletion of an old product image stored inside `product-images` only.
     * Never touches `chat-attachments` or external URLs.
     */
    suspend fun deleteProductImageIfOwned(publicUrl: String) = withContext(Dispatchers.IO) {
        val marker = "/storage/v1/object/public/$PRODUCT_IMAGES_BUCKET/"
        val idx = publicUrl.indexOf(marker)
        if (idx < 0) return@withContext
        val objectPath = publicUrl.substring(idx + marker.length).trim().trimStart('/')
        if (objectPath.isEmpty() || objectPath.contains("..")) return@withContext
        runCatching {
            val encodedPath = objectPath.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8") }
            executeAuthenticatedJsonRequest(
                method = "DELETE",
                pathWithQuery = "/storage/v1/object/$PRODUCT_IMAGES_BUCKET/$encodedPath"
            )
        }.onFailure {
            Log.d(MGMT_TAG, "Best-effort delete old product image skipped: ${it.message}")
        }
    }

    private data class CompressedProductImage(
        val bytes: ByteArray,
        val mimeType: String,
        val extension: String
    )

    private fun compressImageForProductCatalog(
        context: Context,
        sourceUri: Uri
    ): CompressedProductImage {
        val tempInput = File(context.cacheDir, "dawak_prod_img_${System.currentTimeMillis()}.tmp")
        try {
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: throw IOException("Unable to read selected image.")
            input.use { src ->
                tempInput.outputStream().use { dst -> src.copyTo(dst) }
            }
            if (!tempInput.exists() || tempInput.length() == 0L) {
                throw IOException("Selected image file is empty.")
            }

            val rotationDegrees = runCatching {
                when (ExifInterface(tempInput.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }.getOrDefault(0f)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tempInput.absolutePath, bounds)
            val rawW = bounds.outWidth
            val rawH = bounds.outHeight
            if (rawW <= 0 || rawH <= 0) {
                throw IOException("Unsupported or corrupted image format.")
            }

            var sampleSize = 1
            while ((rawW / sampleSize) > MAX_IMAGE_DIMENSION * 2 || (rawH / sampleSize) > MAX_IMAGE_DIMENSION * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(tempInput.absolutePath, decodeOpts)
                ?: throw IOException("Failed to decode image.")

            val oriented = if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else decoded

            var working = scaleDownIfNeeded(oriented, MAX_IMAGE_DIMENSION)
            if (working !== oriented) oriented.recycle()

            val useWebp = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
            val format = if (useWebp) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.JPEG
            val mime = if (useWebp) "image/webp" else "image/jpeg"
            val ext = if (useWebp) "webp" else "jpg"

            try {
                var quality = 86
                var outputBytes = compressBitmap(working, format, quality)
                while (outputBytes.size > MAX_IMAGE_BYTES && quality > 42) {
                    quality -= 10
                    outputBytes = compressBitmap(working, format, quality)
                }
                if (outputBytes.size > MAX_IMAGE_BYTES) {
                    val smaller = scaleDownIfNeeded(working, 720)
                    if (smaller !== working) {
                        working.recycle()
                        working = smaller
                    }
                    quality = 74
                    outputBytes = compressBitmap(working, format, quality)
                    while (outputBytes.size > MAX_IMAGE_BYTES && quality > 36) {
                        quality -= 10
                        outputBytes = compressBitmap(working, format, quality)
                    }
                }
                Log.i(
                    MGMT_TAG,
                    "Compressed product image: ${working.width}x${working.height}, ${outputBytes.size / 1024} KB ($mime)"
                )
                return CompressedProductImage(outputBytes, mime, ext)
            } finally {
                working.recycle()
            }
        } finally {
            runCatching { tempInput.delete() }
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / longest.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun compressBitmap(bitmap: Bitmap, format: Bitmap.CompressFormat, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        bitmap.compress(format, quality, baos)
        return baos.toByteArray()
    }

    // -------------------------------------------------------------------------
    // 4. Activity Log (Owner-only audit trail)
    // -------------------------------------------------------------------------

    suspend fun fetchActivityLog(limit: Int = 60): Result<List<CatalogActivityLogEntry>> = runCatching {
        val resp = executeAuthenticatedJsonRequest(
            method = "GET",
            pathWithQuery = "/rest/v1/catalog_activity_log?select=*&order=created_at.desc&limit=$limit"
        )
        val arr = JSONArray(resp.body)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    CatalogActivityLogEntry(
                        id = obj.optLong("id", 0L),
                        action = obj.optString("action", ""),
                        targetType = obj.optString("target_type", ""),
                        targetId = obj.optString("target_id", ""),
                        targetName = obj.optString("target_name", ""),
                        summary = obj.optString("summary", ""),
                        actorUid = obj.optString("actor_uid", ""),
                        actorName = obj.optString("actor_name", ""),
                        createdAt = obj.optString("created_at", "")
                    )
                )
            }
        }
    }

    private suspend fun logActivityBestEffort(
        action: String,
        targetType: String,
        targetId: String,
        targetName: String,
        summary: String,
        actorName: String
    ) {
        runCatching {
            val user = FirebaseAuth.getInstance().currentUser ?: return
            val payload = JSONObject().apply {
                put("action", action)
                put("target_type", targetType)
                put("target_id", targetId)
                put("target_name", targetName.take(180))
                put("summary", summary.take(260))
                put("actor_uid", user.uid)
                put("actor_name", actorName.ifBlank { user.email ?: user.displayName ?: "Pharmacist" })
            }
            executeAuthenticatedJsonRequest(
                method = "POST",
                pathWithQuery = "/rest/v1/catalog_activity_log",
                jsonBody = payload.toString(),
                preferHeader = "return=minimal"
            )
        }.onFailure {
            Log.d(MGMT_TAG, "Activity log skipped: ${it.message}")
        }
    }

    // -------------------------------------------------------------------------
    // 5. Bulk Excel/CSV Import & Template Export
    // -------------------------------------------------------------------------

    fun generateBulkTemplateCsv(): String = buildString {
        append('\uFEFF') // UTF-8 BOM for clean Arabic display in Excel
        appendLine("id,name_ar,name_en,concentration_form,category,package_type,strength_code,price,old_price,available,uses,image_url")
        appendLine("1,بانادول اكسترا,Panadol Extra,500mg Tablets,medicine,24 Tablets,500mg,48.50,55.00,true,\"صداع,مسكن,خافض حرارة\",")
        appendLine(",كريم دواءك المرطب,Dawak Moisturizing Cream,50ml Cream,skin,Tube 50ml,50ml,145.00,175.00,true,\"ترطيب البشرة,البشرة الجافة\",")
    }

    suspend fun parseAndValidateBulkFile(
        fileName: String,
        bytes: ByteArray
    ): BulkImportPreviewResult = withContext(Dispatchers.IO) {
        val parsed = SpreadsheetParser.parse(fileName, bytes)
        val headers = parsed.headers.map { it.trim().lowercase(Locale.ROOT) }

        fun findCol(vararg aliases: String): Int {
            for (alias in aliases) {
                val idx = headers.indexOfFirst { h ->
                    h == alias || h.replace("_", " ") == alias.replace("_", " ")
                }
                if (idx >= 0) return idx
            }
            return -1
        }

        val colId = findCol("id", "product_id", "code", "كود", "الكود", "رقم")
        val colNameAr = findCol("name_ar", "arabic_name", "الاسم بالعربي", "الاسم العربي", "الاسم", "name")
        val colNameEn = findCol("name_en", "english_name", "الاسم بالانجليزي", "الاسم الانجليزي", "english")
        val colForm = findCol("concentration_form", "dosage_form", "form", "التركيز والشكل", "الشكل الدوائي")
        val colCategory = findCol("category", "section", "القسم", "الفئة")
        val colPackage = findCol("package_type", "pack", "العبوة", "نوع العبوة")
        val colStrength = findCol("strength_code", "strength", "التركيز")
        val colPrice = findCol("price", "السعر", "سعر")
        val colOldPrice = findCol("old_price", "السعر القديم", "سعر قبل الخصم")
        val colAvailable = findCol("available", "in_stock", "متوفر", "الحالة")
        val colUses = findCol("uses", "indications", "الاستخدامات", "دواعي الاستعمال")
        val colImage = findCol("image_url", "image", "رابط الصورة", "الصورة")

        fun cell(row: List<String>, idx: Int): String =
            if (idx in row.indices) row[idx].trim() else ""

        // Batch-lookup numeric master IDs referenced in the sheet
        val candidateIds = parsed.rows.mapNotNull { row ->
            cell(row, colId).toLongOrNull()?.takeIf { it in 1L until CustomProductRecord.CUSTOM_ID_BASE }
        }.distinct()
        val masterById: Map<Long, com.example.data.local.ProductEntity> = if (candidateIds.isNotEmpty()) {
            catalogRepo.fetchMasterProductsByIds(candidateIds).getOrDefault(emptyList()).associateBy { it.id }
        } else emptyMap()

        val previewRows = mutableListOf<BulkCatalogImportRow>()
        val nameLookupCache = HashMap<String, Long?>()

        parsed.rows.forEachIndexed { index, rawRow ->
            coroutineContext.ensureActive()
            val rowNumber = index + 2 // 1-based + header row
            if (rawRow.all { it.isBlank() }) return@forEachIndexed

            val rawId = cell(rawRow, colId)
            val idLong = rawId.toLongOrNull()
            val nameAr = cell(rawRow, colNameAr)
            val nameEn = cell(rawRow, colNameEn)
            val form = cell(rawRow, colForm)
            val category = DawakCatalogCategory.fromRaw(cell(rawRow, colCategory))
            val packageType = cell(rawRow, colPackage)
            val strengthCode = cell(rawRow, colStrength)
            val priceStr = cell(rawRow, colPrice).replace(",", ".")
            val oldPriceStr = cell(rawRow, colOldPrice).replace(",", ".")
            val availStr = cell(rawRow, colAvailable)
            val usesRaw = cell(rawRow, colUses)
            val imageUrl = cell(rawRow, colImage)

            val parsedPrice = if (priceStr.isBlank()) null else priceStr.toDoubleOrNull()
            val parsedOldPrice = if (oldPriceStr.isBlank()) null else oldPriceStr.toDoubleOrNull()
            val parsedAvailable = parseBooleanLoose(availStr)
            val uses = usesRaw.split(',', '،', ';', '|').map { it.trim() }.filter { it.isNotEmpty() }

            var errorAr = ""
            var errorEn = ""
            if (priceStr.isNotBlank() && (parsedPrice == null || parsedPrice < 0.0)) {
                errorAr = "سعر غير صالح: \"$priceStr\""
                errorEn = "Invalid price: \"$priceStr\""
            } else if (oldPriceStr.isNotBlank() && (parsedOldPrice == null || parsedOldPrice < 0.0)) {
                errorAr = "سعر قديم غير صالح: \"$oldPriceStr\""
                errorEn = "Invalid old_price: \"$oldPriceStr\""
            } else if (parsedPrice != null && parsedOldPrice != null && parsedOldPrice <= parsedPrice) {
                errorAr = "السعر القديم يجب أن يكون أكبر من السعر الحالي"
                errorEn = "old_price must be greater than price"
            } else if (imageUrl.isNotBlank() && !imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
                errorAr = "رابط الصورة يجب أن يبدأ بـ https://"
                errorEn = "image_url must start with https://"
            }

            // Match existing master product by ID or exact name
            var matchedMasterId: Long? = null
            var matchedMasterName = ""
            if (idLong != null && idLong in masterById) {
                matchedMasterId = idLong
                matchedMasterName = masterById[idLong]?.nameAr?.ifBlank { masterById[idLong]?.nameEn.orEmpty() }.orEmpty()
            } else if (idLong == null && (nameAr.isNotBlank() || nameEn.isNotBlank())) {
                val lookupKey = (nameAr.ifBlank { nameEn }).lowercase(Locale.ROOT)
                matchedMasterId = if (nameLookupCache.containsKey(lookupKey)) {
                    nameLookupCache[lookupKey]
                } else {
                    val found = catalogRepo.findMasterProductByName(nameAr, nameEn)
                    if (found != null) {
                        matchedMasterName = found.nameAr.ifBlank { found.nameEn }
                    }
                    nameLookupCache[lookupKey] = found?.id
                    found?.id
                }
            }

            val action = when {
                errorEn.isNotEmpty() -> BulkImportRowAction.INVALID
                matchedMasterId != null -> {
                    val hasAnyOverrideField = parsedPrice != null || parsedOldPrice != null || parsedAvailable != null || imageUrl.isNotBlank()
                    if (!hasAnyOverrideField) {
                        errorAr = "لا توجد حقول قابلة للتعديل (السعر / التوفر / الصورة)"
                        errorEn = "No updatable fields (price, old_price, available, image_url)"
                        BulkImportRowAction.INVALID
                    } else {
                        BulkImportRowAction.UPDATE_MASTER_OVERRIDE
                    }
                }
                else -> {
                    if (nameAr.isBlank() && nameEn.isBlank()) {
                        errorAr = "الاسم بالعربية أو الإنجليزية مطلوب لإضافة منتج جديد"
                        errorEn = "Arabic or English name is required for new product"
                        BulkImportRowAction.INVALID
                    } else if (parsedPrice == null || parsedPrice <= 0.0) {
                        errorAr = "يجب إدخال سعر أكبر من صفر للمنتج الجديد"
                        errorEn = "Valid price > 0 is required for new product"
                        BulkImportRowAction.INVALID
                    } else {
                        BulkImportRowAction.CREATE_CUSTOM_PRODUCT
                    }
                }
            }

            previewRows.add(
                BulkCatalogImportRow(
                    rowNumber = rowNumber,
                    rawId = rawId,
                    matchedMasterId = matchedMasterId,
                    matchedMasterName = matchedMasterName,
                    nameAr = nameAr.ifBlank { masterById[matchedMasterId]?.nameAr.orEmpty() },
                    nameEn = nameEn.ifBlank { masterById[matchedMasterId]?.nameEn.orEmpty() },
                    concentrationForm = form,
                    category = category,
                    packageType = packageType,
                    strengthCode = strengthCode,
                    price = parsedPrice,
                    oldPrice = parsedOldPrice,
                    available = parsedAvailable ?: true,
                    uses = uses,
                    imageUrl = imageUrl,
                    action = action,
                    errorAr = errorAr,
                    errorEn = errorEn
                )
            )
        }

        BulkImportPreviewResult(
            fileName = fileName,
            rows = previewRows
        )
    }

    suspend fun applyBulkImport(
        rows: List<BulkCatalogImportRow>,
        actorDisplayName: String,
        onProgress: (processed: Int, total: Int) -> Unit
    ): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val validRows = rows.filter { it.isValid }
            require(validRows.isNotEmpty()) { "No valid rows to import." }
            val (_, actorEmailOrUid) = requireFirebaseIdToken(false)
            val actor = actorDisplayName.ifBlank { actorEmailOrUid }

            val overrideRows = validRows.filter { it.action == BulkImportRowAction.UPDATE_MASTER_OVERRIDE && it.matchedMasterId != null }
            val customRows = validRows.filter { it.action == BulkImportRowAction.CREATE_CUSTOM_PRODUCT }
            val total = overrideRows.size + customRows.size
            var processed = 0
            var overridesApplied = 0
            var customsCreated = 0

            val existingOverrides = catalogRepo.getCachedOverridesSnapshot()

            // Batch upsert overrides (50 per request)
            overrideRows.chunked(50).forEach { chunk ->
                coroutineContext.ensureActive()
                val arr = JSONArray()
                chunk.forEach { row ->
                    val pid = row.matchedMasterId ?: return@forEach
                    val prev = existingOverrides[pid]
                    val mergedPrice = row.price ?: prev?.price
                    val mergedOldPrice = row.oldPrice ?: prev?.oldPrice
                    val mergedAvail = row.available
                    val mergedImage = row.imageUrl.takeIf { it.isNotBlank() } ?: prev?.imageUrl
                    arr.put(
                        JSONObject().apply {
                            put("product_id", pid)
                            put("price", mergedPrice ?: JSONObject.NULL)
                            put("old_price", mergedOldPrice ?: JSONObject.NULL)
                            put("available", mergedAvail)
                            put("hidden", prev?.hidden ?: false)
                            put("image_url", mergedImage ?: JSONObject.NULL)
                            put("updated_by", actor)
                        }
                    )
                }
                if (arr.length() > 0) {
                    val resp = executeAuthenticatedJsonRequest(
                        method = "POST",
                        pathWithQuery = "/rest/v1/catalog_overrides?on_conflict=product_id",
                        jsonBody = arr.toString(),
                        preferHeader = "resolution=merge-duplicates,return=representation"
                    )
                    val savedMap = SupabaseCatalogRepository.parseOverridesJsonArray(resp.body)
                    savedMap.values.forEach { catalogRepo.applyLocalOverrideUpdate(it) }
                    overridesApplied += chunk.size
                }
                processed += chunk.size
                onProgress(processed, total)
            }

            // Batch insert custom products (40 per request)
            customRows.chunked(40).forEach { chunk ->
                coroutineContext.ensureActive()
                val arr = JSONArray()
                chunk.forEach { row ->
                    val record = CustomProductRecord(
                        id = 0L,
                        nameAr = row.nameAr.ifBlank { row.nameEn },
                        nameEn = row.nameEn.ifBlank { row.nameAr },
                        concentrationForm = row.concentrationForm,
                        category = row.category.key,
                        packageType = row.packageType,
                        strengthCode = row.strengthCode,
                        price = row.price ?: 0.0,
                        oldPrice = row.oldPrice,
                        available = row.available,
                        uses = row.uses,
                        imageUrl = row.imageUrl,
                        updatedBy = actor
                    )
                    arr.put(buildCustomProductPayload(record, actor))
                }
                if (arr.length() > 0) {
                    val resp = executeAuthenticatedJsonRequest(
                        method = "POST",
                        pathWithQuery = "/rest/v1/custom_products",
                        jsonBody = arr.toString(),
                        preferHeader = "return=representation"
                    )
                    val createdList = SupabaseCatalogRepository.parseCustomProductsJsonArray(resp.body)
                    createdList.forEach { catalogRepo.applyLocalCustomProductUpsert(it) }
                    customsCreated += createdList.size.coerceAtLeast(chunk.size)
                }
                processed += chunk.size
                onProgress(processed, total)
            }

            logActivityBestEffort(
                action = "bulk_import",
                targetType = "bulk",
                targetId = "import",
                targetName = "${overridesApplied + customsCreated} products",
                summary = "Updated $overridesApplied overrides, added $customsCreated custom products",
                actorName = actorDisplayName
            )
            overridesApplied to customsCreated
        }
    }

    // -------------------------------------------------------------------------
    // 6. Bulk Category Price Percentage Adjustment
    // -------------------------------------------------------------------------

    suspend fun applyCategoryPricePercentage(
        category: DawakCatalogCategory,
        percentDelta: Double,
        actorDisplayName: String,
        onProgress: (processed: Int, total: Int) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(percentDelta != 0.0 && percentDelta in -80.0..200.0) {
                "Percentage must be between -80% and +200% (non-zero)."
            }
            val (_, actorEmailOrUid) = requireFirebaseIdToken(false)
            val actor = actorDisplayName.ifBlank { actorEmailOrUid }
            catalogRepo.ensureOverlaySynced(forceRefresh = true)

            val masterItems = catalogRepo.fetchAllMasterProductsInCategory(category).getOrThrow()
            val existingOverrides = catalogRepo.getCachedOverridesSnapshot()
            val matchingCustom = catalogRepo.getCachedCustomProductsSnapshot().filter {
                DawakCatalogCategory.fromRaw(it.category) == category
            }

            val eligibleMaster = masterItems.filter { item ->
                val ov = existingOverrides[item.id]
                ov?.hidden != true && (ov?.price ?: item.price) > 0.0
            }
            val total = eligibleMaster.size + matchingCustom.size
            if (total == 0) return@runCatching 0

            val multiplier = 1.0 + (percentDelta / 100.0)
            var processed = 0
            var updatedCount = 0

            eligibleMaster.chunked(100).forEach { chunk ->
                coroutineContext.ensureActive()
                val arr = JSONArray()
                chunk.forEach { master ->
                    val prev = existingOverrides[master.id]
                    val currentPrice = prev?.price ?: master.price
                    val newPrice = roundPharmacyPrice(currentPrice * multiplier)
                    val newOldPrice = when {
                        percentDelta < 0.0 -> max(prev?.oldPrice ?: 0.0, currentPrice).takeIf { it > newPrice }
                        else -> prev?.oldPrice?.takeIf { it > newPrice }
                    }
                    arr.put(
                        JSONObject().apply {
                            put("product_id", master.id)
                            put("price", newPrice)
                            put("old_price", newOldPrice ?: JSONObject.NULL)
                            put("available", prev?.available ?: JSONObject.NULL)
                            put("hidden", false)
                            put("image_url", prev?.imageUrl ?: JSONObject.NULL)
                            put("updated_by", actor)
                        }
                    )
                }
                val resp = executeAuthenticatedJsonRequest(
                    method = "POST",
                    pathWithQuery = "/rest/v1/catalog_overrides?on_conflict=product_id",
                    jsonBody = arr.toString(),
                    preferHeader = "resolution=merge-duplicates,return=representation"
                )
                SupabaseCatalogRepository.parseOverridesJsonArray(resp.body).values.forEach {
                    catalogRepo.applyLocalOverrideUpdate(it)
                }
                processed += chunk.size
                updatedCount += chunk.size
                onProgress(processed, total)
            }

            matchingCustom.forEach { custom ->
                coroutineContext.ensureActive()
                if (custom.price > 0.0) {
                    val newPrice = roundPharmacyPrice(custom.price * multiplier)
                    val newOldPrice = when {
                        percentDelta < 0.0 -> max(custom.oldPrice ?: 0.0, custom.price).takeIf { it > newPrice }
                        else -> custom.oldPrice?.takeIf { it > newPrice }
                    }
                    val updated = custom.copy(price = newPrice, oldPrice = newOldPrice)
                    updateCustomProduct(
                        record = updated,
                        actorDisplayName = actor,
                        action = "bulk_price_percent",
                        summary = "Bulk ${if (percentDelta > 0) "+" else ""}${percentDelta}% price update"
                    ).getOrThrow()
                    updatedCount += 1
                }
                processed += 1
                onProgress(processed, total)
            }

            logActivityBestEffort(
                action = "bulk_price_percent",
                targetType = "category",
                targetId = category.key,
                targetName = "${category.labelAr} (${category.labelEn})",
                summary = "${if (percentDelta > 0) "+" else ""}${percentDelta}% applied to $updatedCount items",
                actorName = actorDisplayName
            )
            updatedCount
        }
    }

    private fun roundPharmacyPrice(raw: Double): Double {
        val clamped = raw.coerceAtLeast(0.5)
        return (clamped * 2.0).roundToInt() / 2.0
    }

    private fun parseFirstOverride(body: String): CatalogOverrideRecord? {
        if (body.isBlank()) return null
        return runCatching {
            val trimmed = body.trim()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                if (arr.length() > 0) SupabaseCatalogRepository.parseOverrideObject(arr.getJSONObject(0)) else null
            } else {
                SupabaseCatalogRepository.parseOverrideObject(JSONObject(trimmed))
            }
        }.getOrNull()
    }

    private fun parseFirstCustomProduct(body: String): CustomProductRecord? {
        if (body.isBlank()) return null
        return runCatching {
            val trimmed = body.trim()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                if (arr.length() > 0) SupabaseCatalogRepository.parseCustomProductObject(arr.getJSONObject(0)) else null
            } else {
                SupabaseCatalogRepository.parseCustomProductObject(JSONObject(trimmed))
            }
        }.getOrNull()
    }

    private fun parseBooleanLoose(raw: String): Boolean? {
        val clean = raw.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return null
        return when (clean) {
            "true", "1", "yes", "y", "available", "in stock", "متوفر", "نعم" -> true
            "false", "0", "no", "n", "unavailable", "out of stock", "غير متوفر", "لا" -> false
            else -> null
        }
    }

    private fun formatSimplePrice(price: Double): String =
        String.format(Locale.US, "%.2f", price)

    companion object {
        const val PRODUCT_IMAGES_BUCKET = "product-images"
        private const val MAX_IMAGE_DIMENSION = 1000
        private const val MAX_IMAGE_BYTES = 300 * 1024
    }
}
