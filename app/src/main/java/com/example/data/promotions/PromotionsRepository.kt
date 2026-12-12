package com.example.data.promotions

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.Log
import android.util.LruCache
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Date
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val TAG = "PromotionsRepository"
private const val PREFS_NAME = "dawak_promotions_store"
private const val KEY_PROMOTIONS_JSON = "promotions_json"
private const val KEY_SEEDED_ONCE = "promotions_seeded_v1"
private const val KEY_DELETED_IDS = "promotions_deleted_ids_v1"
private const val MAX_BASE64_CHAR_LEN = 360_000 // ~270 KB raw bytes, safely under ~300 KB

data class PromotionItem(
    val id: String,
    val title: String,
    val imageUrl: String = "",
    val imageBase64: String = "",
    val placeholderType: String = "",
    val price: Double,
    val oldPrice: Double? = null,
    val label: String = "",
    val productId: Long? = null,
    val order: Int = 0,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

class PromotionsRepository(
    context: Context,
    private val firestore: FirebaseFirestore? = null
) {
    private val appContext = context.applicationContext
    private val sharedPrefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _promotions = MutableStateFlow<List<PromotionItem>>(emptyList())
    val promotions: StateFlow<List<PromotionItem>> = _promotions.asStateFlow()

    private var listenerRegistration: ListenerRegistration? = null
    private var lastKnownRemoteIds: Set<String> = emptySet()

    init {
        scope.launch {
            loadInitialPromotions()
            kotlinx.coroutines.delay(900L)
            startRealtimeListener()
        }
    }

    private fun loadInitialPromotions() {
        val seededOnce = sharedPrefs.getBoolean(KEY_SEEDED_ONCE, false)
        val rawJson = sharedPrefs.getString(KEY_PROMOTIONS_JSON, null)
        if (!seededOnce && rawJson.isNullOrBlank()) {
            val defaults = defaultSamplePromotions()
            saveLocalPromotions(defaults)
            sharedPrefs.edit().putBoolean(KEY_SEEDED_ONCE, true).apply()
            _promotions.value = defaults.sortedBy { it.order }
        } else {
            val loaded = decodePromotionsJson(rawJson.orEmpty())
            var anyMigrated = false
            val migrated = loaded.map { item ->
                val (updated, changed) = migrateLegacySeededPromotionIfUntouched(item)
                if (changed) anyMigrated = true
                updated
            }
            if (anyMigrated) {
                saveLocalPromotions(migrated)
            }
            _promotions.value = migrated.sortedWith(compareBy<PromotionItem> { it.order }.thenByDescending { it.createdAt })
        }
    }

    fun startRealtimeListener() {
        val db = firestore ?: return
        if (listenerRegistration != null) return
        try {
            listenerRegistration = db.collection(COLLECTION_PROMOTIONS)
                .limit(30L)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Promotions listener warning: ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot == null) return@addSnapshotListener
                    val docsSnapshot = snapshot.documents
                    scope.launch {
                        val remoteItems = docsSnapshot
                            .filterNot { it.id.startsWith("__sys_") }
                            .mapNotNull { doc ->
                                parseFirestoreDoc(doc.id, doc.data)
                            }
                        lastKnownRemoteIds = remoteItems.map { it.id }.toSet()
                        if (remoteItems.isNotEmpty()) {
                            val deletedIds = getDeletedIds()
                            val filtered = remoteItems
                                .filterNot { it.id in deletedIds }
                                .map { item -> migrateLegacySeededPromotionIfUntouched(item).first }
                                .sortedWith(compareBy<PromotionItem> { it.order }.thenByDescending { it.createdAt })
                            saveLocalPromotions(filtered)
                            sharedPrefs.edit().putBoolean(KEY_SEEDED_ONCE, true).apply()
                            _promotions.value = filtered
                        }
                    }
                }
        } catch (t: Throwable) {
            Log.w(TAG, "Could not attach Firestore promotions listener: ${t.message}")
        }
    }

    fun stopRealtimeListener() {
        listenerRegistration?.remove()
        listenerRegistration = null
    }

    /**
     * Called when the pharmacist session becomes ready so that any locally seeded or edited
     * promotions are pushed to Firestore `promotions` collection for live customer updates,
     * and any existing seeded promotions in Firestore without an uploaded image have their
     * `placeholderType` updated (without overwriting any promotion the pharmacist edited or
     * any with an uploaded image).
     */
    fun syncLocalToFirestoreIfPharmacist() {
        val db = firestore ?: return
        scope.launch {
            try {
                val snap = db.collection(COLLECTION_PROMOTIONS).get().await()
                val promoDocs = snap.documents.filterNot { it.id.startsWith("__sys_") }
                val remoteIds = promoDocs.map { it.id }.toSet()
                val deletedIds = getDeletedIds()
                // Delete any remote doc that was deleted locally
                for (delId in deletedIds) {
                    if (delId in remoteIds) {
                        runCatching { db.collection(COLLECTION_PROMOTIONS).document(delId).delete().await() }
                    }
                }
                val localItems = _promotions.value
                if (promoDocs.isEmpty() && localItems.isNotEmpty()) {
                    for (item in localItems) {
                        runCatching {
                            db.collection(COLLECTION_PROMOTIONS)
                                .document(item.id)
                                .set(toFirestoreMap(item))
                                .await()
                        }
                    }
                } else if (promoDocs.isNotEmpty()) {
                    // Update existing seeded promotions in Firestore that have no image by setting their placeholderType
                    for (doc in promoDocs) {
                        val data = doc.data ?: continue
                        val parsed = parseFirestoreDoc(doc.id, data) ?: continue
                        if (parsed.id in deletedIds) continue
                        val hasUploadedOrCustomImage = parsed.imageUrl.isNotBlank() || parsed.imageBase64.isNotBlank()
                        if (!hasUploadedOrCustomImage) {
                            val rawPlaceholder = (data["placeholderType"] as? String)?.trim().orEmpty()
                            val (migrated, changed) = migrateLegacySeededPromotionIfUntouched(parsed)
                            if (changed || rawPlaceholder.isBlank()) {
                                runCatching {
                                    db.collection(COLLECTION_PROMOTIONS)
                                        .document(migrated.id)
                                        .set(toFirestoreMap(migrated))
                                        .await()
                                }
                            }
                        }
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Initial pharmacist promotion sync skipped: ${t.message}")
            }
        }
    }

    fun upsertPromotion(
        item: PromotionItem,
        onRemoteError: ((Throwable) -> Unit)? = null
    ) {
        val resolvedTitle = item.title.trim()
        val resolvedPlaceholder = inferPlaceholderType(item.placeholderType, resolvedTitle)
        val normalized = item.copy(
            id = item.id.ifBlank { "promo_${UUID.randomUUID().toString().replace("-", "").take(12)}" },
            title = resolvedTitle,
            imageUrl = item.imageUrl.trim(),
            imageBase64 = item.imageBase64.trim(),
            placeholderType = resolvedPlaceholder,
            price = item.price.coerceAtLeast(0.0),
            oldPrice = item.oldPrice?.takeIf { it > 0.0 },
            label = item.label.trim()
        )
        removeDeletedId(normalized.id)
        val current = _promotions.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.id == normalized.id }
        if (existingIdx >= 0) {
            current[existingIdx] = normalized
        } else {
            val nextOrder = (current.maxOfOrNull { it.order } ?: -1) + 1
            current.add(normalized.copy(order = nextOrder))
        }
        val reindexed = current
            .sortedWith(compareBy<PromotionItem> { it.order }.thenBy { it.createdAt })
            .mapIndexed { index, promo -> promo.copy(order = index) }

        saveLocalPromotions(reindexed)
        _promotions.value = reindexed

        val savedTarget = reindexed.firstOrNull { it.id == normalized.id } ?: normalized
        pushUpsertToFirestore(savedTarget, onRemoteError)
    }

    fun deletePromotion(promotionId: String) {
        addDeletedId(promotionId)
        val remaining = _promotions.value
            .filterNot { it.id == promotionId }
            .sortedBy { it.order }
            .mapIndexed { index, promo -> promo.copy(order = index) }
        saveLocalPromotions(remaining)
        _promotions.value = remaining

        val db = firestore ?: return
        scope.launch {
            try {
                db.collection(COLLECTION_PROMOTIONS).document(promotionId).delete().await()
                for (item in remaining) {
                    runCatching {
                        db.collection(COLLECTION_PROMOTIONS).document(item.id).set(toFirestoreMap(item)).await()
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to delete promotion in Firestore: ${t.message}")
            }
        }
    }

    fun setPromotionActive(promotionId: String, active: Boolean) {
        val target = _promotions.value.firstOrNull { it.id == promotionId } ?: return
        upsertPromotion(target.copy(active = active))
    }

    fun movePromotionOrder(promotionId: String, moveUp: Boolean) {
        val current = _promotions.value.sortedBy { it.order }.toMutableList()
        val idx = current.indexOfFirst { it.id == promotionId }
        if (idx < 0) return
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (swapIdx !in current.indices) return

        val temp = current[idx]
        current[idx] = current[swapIdx]
        current[swapIdx] = temp

        val reindexed = current.mapIndexed { index, promo -> promo.copy(order = index) }
        saveLocalPromotions(reindexed)
        _promotions.value = reindexed

        val db = firestore ?: return
        scope.launch {
            for (item in reindexed) {
                runCatching {
                    db.collection(COLLECTION_PROMOTIONS).document(item.id).set(toFirestoreMap(item)).await()
                }
            }
        }
    }

    private fun pushUpsertToFirestore(
        item: PromotionItem,
        onRemoteError: ((Throwable) -> Unit)? = null
    ) {
        val db = firestore ?: return
        scope.launch {
            try {
                db.collection(COLLECTION_PROMOTIONS)
                    .document(item.id)
                    .set(toFirestoreMap(item))
                    .await()
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to write promotion ${item.id} to Firestore: ${t.message}")
                onRemoteError?.invoke(t)
            }
        }
    }

    private fun saveLocalPromotions(items: List<PromotionItem>) {
        val arr = JSONArray()
        for (item in items) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("imageUrl", item.imageUrl)
                put("imageBase64", item.imageBase64)
                put("placeholderType", inferPlaceholderType(item.placeholderType, item.title))
                put("price", item.price)
                if (item.oldPrice != null && item.oldPrice > 0.0) {
                    put("oldPrice", item.oldPrice)
                }
                put("label", item.label)
                if (item.productId != null && item.productId > 0L) {
                    put("productId", item.productId)
                }
                put("order", item.order)
                put("active", item.active)
                put("createdAt", item.createdAt)
            }
            arr.put(obj)
        }
        sharedPrefs.edit()
            .putString(KEY_PROMOTIONS_JSON, arr.toString())
            .putBoolean(KEY_SEEDED_ONCE, true)
            .apply()
    }

    private fun decodePromotionsJson(raw: String): List<PromotionItem> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val title = obj.optString("title").trim()
                    if (id.isBlank() || title.isBlank()) continue
                    val oldPriceVal = if (obj.has("oldPrice") && !obj.isNull("oldPrice")) {
                        obj.optDouble("oldPrice", 0.0).takeIf { it > 0.0 }
                    } else null
                    val productIdVal = if (obj.has("productId") && !obj.isNull("productId")) {
                        obj.optLong("productId", 0L).takeIf { it > 0L }
                    } else null
                    val rawPlaceholder = obj.optString("placeholderType", "").trim()
                    add(
                        PromotionItem(
                            id = id,
                            title = title,
                            imageUrl = obj.optString("imageUrl", ""),
                            imageBase64 = obj.optString("imageBase64", ""),
                            placeholderType = rawPlaceholder,
                            price = obj.optDouble("price", 0.0).coerceAtLeast(0.0),
                            oldPrice = oldPriceVal,
                            label = obj.optString("label", ""),
                            productId = productIdVal,
                            order = obj.optInt("order", i),
                            active = obj.optBoolean("active", true),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (t: Throwable) {
            emptyList()
        }
    }

    private fun getDeletedIds(): Set<String> {
        return sharedPrefs.getStringSet(KEY_DELETED_IDS, emptySet()) ?: emptySet()
    }

    private fun addDeletedId(id: String) {
        val updated = getDeletedIds().toMutableSet().apply { add(id) }
        sharedPrefs.edit().putStringSet(KEY_DELETED_IDS, updated).apply()
    }

    private fun removeDeletedId(id: String) {
        val current = getDeletedIds()
        if (id in current) {
            val updated = current.toMutableSet().apply { remove(id) }
            sharedPrefs.edit().putStringSet(KEY_DELETED_IDS, updated).apply()
        }
    }

    companion object {
        const val COLLECTION_PROMOTIONS = "promotions"

        val VALID_PLACEHOLDER_TYPES = setOf(
            "sunscreen",
            "shampoo",
            "cream",
            "serum",
            "set",
            "medicine"
        )

        /**
         * Resolves `placeholderType`:
         * - If `rawPlaceholderType` is a valid known type, returns it.
         * - Otherwise guesses from keywords in `title`:
         *   - شمس / SPF -> sunscreen
         *   - شامبو -> shampoo
         *   - كريم / مرطب -> cream
         *   - سيروم -> serum
         *   - مجموعة / set -> set
         *   - fallback -> medicine
         */
        fun inferPlaceholderType(rawPlaceholderType: String?, title: String): String {
            val cleaned = rawPlaceholderType?.trim()?.lowercase().orEmpty()
            if (cleaned in VALID_PLACEHOLDER_TYPES) return cleaned

            val lower = title.lowercase()
            return when {
                lower.contains("شمس") || lower.contains("spf") || lower.contains("sun") ||
                    lower.contains("أنثيليوس") || lower.contains("anthelios") -> "sunscreen"
                lower.contains("شامبو") || lower.contains("shampoo") -> "shampoo"
                lower.contains("مجموعة") || lower.contains("set") || lower.contains("كوزمو") ||
                    lower.contains("روتين") || lower.contains("باكج") -> "set"
                lower.contains("سيروم") || lower.contains("serum") -> "serum"
                lower.contains("كريم") || lower.contains("مرطب") || lower.contains("cream") ||
                    lower.contains("moistur") -> "cream"
                else -> "medicine"
            }
        }

        /**
         * Updates the 3 seeded sample promotions out of the box:
         * 1) La Roche-Posay Anthelios SPF 50+ style offer -> sunscreen (same title/price/oldPrice/label)
         * 2) A shampoo offer -> shampoo
         * 3) A skincare set offer -> set
         */
        fun defaultSamplePromotions(): List<PromotionItem> {
            val now = System.currentTimeMillis()
            return listOf(
                PromotionItem(
                    id = "seed_promo_1",
                    title = "لاروش بوزيه أنثيليوس واقي شمس +SPF 50",
                    imageUrl = "",
                    imageBase64 = "",
                    placeholderType = "sunscreen",
                    price = 680.0,
                    oldPrice = 850.0,
                    label = "خصم 20%",
                    productId = null,
                    order = 0,
                    active = true,
                    createdAt = now - 30_000L
                ),
                PromotionItem(
                    id = "seed_promo_2",
                    title = "شامبو طبي للعناية بالشعر وتقوية البصيلات",
                    imageUrl = "",
                    imageBase64 = "",
                    placeholderType = "shampoo",
                    price = 320.0,
                    oldPrice = 395.0,
                    label = "عرض مميز",
                    productId = null,
                    order = 1,
                    active = true,
                    createdAt = now - 20_000L
                ),
                PromotionItem(
                    id = "seed_promo_3",
                    title = "مجموعة العناية المتكاملة بالبشرة والترطيب اليومي",
                    imageUrl = "",
                    imageBase64 = "",
                    placeholderType = "set",
                    price = 790.0,
                    oldPrice = 980.0,
                    label = "مجموعة التوفير",
                    productId = null,
                    order = 2,
                    active = true,
                    createdAt = now - 10_000L
                )
            )
        }

        /**
         * Upgrades already-existing seeded promotions that have no image (`imageUrl` and `imageBase64` blank)
         * without overwriting any promotion the pharmacist edited or any promotion with an uploaded image.
         */
        fun migrateLegacySeededPromotionIfUntouched(item: PromotionItem): Pair<PromotionItem, Boolean> {
            if (item.imageUrl.isNotBlank() || item.imageBase64.isNotBlank()) {
                return item to false
            }
            // Untouched legacy seed_promo_1
            if (item.id == "seed_promo_1" &&
                item.title == "لاروش بوزيه أنثيليوس واقي شمس +SPF 50" &&
                item.placeholderType != "sunscreen"
            ) {
                return item.copy(placeholderType = "sunscreen") to true
            }
            // Untouched legacy seed_promo_2 (before shampoo seed update)
            if (item.id == "seed_promo_2" &&
                item.title == "سيرافي غسول مرطب للبشرة العادية والجافة" &&
                item.price == 490.0 &&
                item.oldPrice == 590.0 &&
                item.label == "عرض مميز" &&
                item.productId == null
            ) {
                return item.copy(
                    title = "شامبو طبي للعناية بالشعر وتقوية البصيلات",
                    price = 320.0,
                    oldPrice = 395.0,
                    label = "عرض مميز",
                    placeholderType = "shampoo"
                ) to true
            }
            // Untouched legacy seed_promo_3 (before skincare set seed update)
            if (item.id == "seed_promo_3" &&
                item.title == "سنتروم ملتي فيتامين ومعادن للبالغين" &&
                item.price == 295.0 &&
                item.oldPrice == 345.0 &&
                item.label == "جديد" &&
                item.productId == null
            ) {
                return item.copy(
                    title = "مجموعة العناية المتكاملة بالبشرة والترطيب اليومي",
                    price = 790.0,
                    oldPrice = 980.0,
                    label = "مجموعة التوفير",
                    placeholderType = "set"
                ) to true
            }
            // Any other promotion without an image that is missing a valid placeholderType
            val resolvedType = inferPlaceholderType(item.placeholderType, item.title)
            if (item.placeholderType != resolvedType) {
                return item.copy(placeholderType = resolvedType) to true
            }
            return item to false
        }

        fun toFirestoreMap(item: PromotionItem): Map<String, Any?> {
            val map = HashMap<String, Any?>()
            map["id"] = item.id
            map["title"] = item.title
            map["imageUrl"] = item.imageUrl
            map["imageBase64"] = item.imageBase64.take(MAX_BASE64_CHAR_LEN)
            map["placeholderType"] = inferPlaceholderType(item.placeholderType, item.title)
            map["price"] = item.price
            map["oldPrice"] = item.oldPrice ?: 0.0
            map["label"] = item.label
            map["productId"] = item.productId ?: 0L
            map["order"] = item.order
            map["active"] = item.active
            map["createdAt"] = Timestamp(Date(item.createdAt))
            return map
        }

        fun parseFirestoreDoc(docId: String, data: Map<String, Any>?): PromotionItem? {
            if (data == null) return null
            val id = (data["id"] as? String)?.ifBlank { docId } ?: docId
            val title = (data["title"] as? String)?.trim().orEmpty()
            if (title.isBlank()) return null
            val price = (data["price"] as? Number)?.toDouble()?.coerceAtLeast(0.0) ?: 0.0
            val rawOldPrice = (data["oldPrice"] as? Number)?.toDouble()
            val oldPrice = rawOldPrice?.takeIf { it > 0.0 }
            val label = (data["label"] as? String)?.trim().orEmpty()
            val imageUrl = (data["imageUrl"] as? String)?.trim().orEmpty()
            val imageBase64 = (data["imageBase64"] as? String)?.trim().orEmpty()
            val rawPlaceholderType = (data["placeholderType"] as? String)?.trim().orEmpty()
            val rawProductId = when (val pid = data["productId"]) {
                is Number -> pid.toLong()
                is String -> pid.toLongOrNull() ?: 0L
                else -> 0L
            }
            val productId = rawProductId.takeIf { it > 0L }
            val order = (data["order"] as? Number)?.toInt() ?: 0
            val active = (data["active"] as? Boolean) ?: true
            val createdAt = when (val ts = data["createdAt"]) {
                is Timestamp -> ts.toDate().time
                is Date -> ts.time
                is Number -> ts.toLong()
                else -> System.currentTimeMillis()
            }
            return PromotionItem(
                id = id,
                title = title,
                imageUrl = imageUrl,
                imageBase64 = imageBase64,
                placeholderType = rawPlaceholderType,
                price = price,
                oldPrice = oldPrice,
                label = label,
                productId = productId,
                order = order,
                active = active,
                createdAt = createdAt
            )
        }

        private val decodedBitmapCache = LruCache<String, Bitmap>(16)

        private fun bitmapCacheKey(base64Str: String): String {
            return "${base64Str.length}_${base64Str.hashCode()}_${base64Str.takeLast(16)}"
        }

        private fun applyExifOrientation(bitmap: Bitmap, bytes: ByteArray): Bitmap {
            val orientation = runCatching {
                ByteArrayInputStream(bytes).use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.preScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.preScale(-1f, 1f)
                }
                else -> return bitmap
            }

            return runCatching {
                val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                if (transformed != bitmap) bitmap.recycle()
                transformed
            }.getOrDefault(bitmap)
        }

        /**
         * Decodes a Gallery/Camera image Uri into an EXIF-oriented Bitmap suitable for the 1:1 square crop UI.
         */
        suspend fun decodeImageUriForCrop(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
            try {
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext null
                if (rawBytes.isEmpty()) return@withContext null

                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
                val srcW = boundsOpts.outWidth
                val srcH = boundsOpts.outHeight
                if (srcW <= 0 || srcH <= 0) return@withContext null

                var sampleSize = 1
                val maxDecodeEdge = 1600
                while (srcW / (sampleSize * 2) >= maxDecodeEdge || srcH / (sampleSize * 2) >= maxDecodeEdge) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                    ?: return@withContext null
                applyExifOrientation(decoded, rawBytes)
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to decode promotion image for crop: ${t.message}")
                null
            }
        }

        /**
         * Crops the given bitmap to a 1:1 square from the crop dialog transform, scales to max 800px side,
         * and compresses to JPEG (~80% quality) as Base64 safely under Firestore's 1MB doc cap.
         */
        suspend fun cropAndCompressOfferBitmap(
            source: Bitmap,
            offsetX: Float,
            offsetY: Float,
            zoom: Float,
            viewportSizePx: Float
        ): String? = withContext(Dispatchers.IO) {
            var cropped: Bitmap? = null
            try {
                val safeViewport = max(1f, viewportSizePx)
                val imgW = source.width.toFloat().coerceAtLeast(1f)
                val imgH = source.height.toFloat().coerceAtLeast(1f)
                val baseScale = max(safeViewport / imgW, safeViewport / imgH)
                val totalScale = baseScale * zoom.coerceIn(1f, 4f)

                val maxOffsetX = max(0f, (imgW * totalScale - safeViewport) / 2f)
                val maxOffsetY = max(0f, (imgH * totalScale - safeViewport) / 2f)
                val clampedX = offsetX.coerceIn(-maxOffsetX, maxOffsetX)
                val clampedY = offsetY.coerceIn(-maxOffsetY, maxOffsetY)

                val srcCenterX = imgW / 2f - clampedX / totalScale
                val srcCenterY = imgH / 2f - clampedY / totalScale
                val halfCropSrc = (safeViewport / 2f) / totalScale

                val srcLeft = (srcCenterX - halfCropSrc).coerceIn(0f, max(0f, imgW - 1f))
                val srcTop = (srcCenterY - halfCropSrc).coerceIn(0f, max(0f, imgH - 1f))
                val srcRight = (srcCenterX + halfCropSrc).coerceIn(srcLeft + 1f, imgW)
                val srcBottom = (srcCenterY + halfCropSrc).coerceIn(srcTop + 1f, imgH)

                val cropW = (srcRight - srcLeft).roundToInt().coerceAtLeast(1)
                val cropH = (srcBottom - srcTop).roundToInt().coerceAtLeast(1)
                val outputSide = min(800, max(cropW, cropH)).coerceAtLeast(1)

                val srcRect = Rect(
                    srcLeft.roundToInt(),
                    srcTop.roundToInt(),
                    srcRight.roundToInt().coerceAtLeast(srcLeft.roundToInt() + 1),
                    srcBottom.roundToInt().coerceAtLeast(srcTop.roundToInt() + 1)
                )
                val dstRect = RectF(0f, 0f, outputSide.toFloat(), outputSide.toFloat())

                cropped = Bitmap.createBitmap(outputSide, outputSide, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(cropped)
                canvas.drawColor(android.graphics.Color.WHITE)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(source, srcRect, dstRect, paint)

                compressBitmapToBase64(cropped)
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to crop and compress promotion image: ${t.message}")
                null
            } finally {
                cropped?.recycle()
            }
        }

        private fun compressBitmapToBase64(bitmap: Bitmap): String? {
            var quality = 80
            var encodedBase64: String
            do {
                val out = ByteArrayOutputStream()
                val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                if (!ok) return null
                val jpegBytes = out.toByteArray()
                encodedBase64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
                quality -= 10
            } while (encodedBase64.length > MAX_BASE64_CHAR_LEN && quality >= 30)

            return encodedBase64.takeIf { it.length <= MAX_BASE64_CHAR_LEN }
        }

        /**
         * Compresses a Gallery/Camera image Uri to a compact Base64 JPEG string (max 800px side, ~80% quality)
         * so it can be stored directly inside a Firestore `promotions` document without Firebase Storage.
         */
        suspend fun compressImageUriToBase64(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
            try {
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext null
                if (rawBytes.isEmpty()) return@withContext null

                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
                val srcW = boundsOpts.outWidth
                val srcH = boundsOpts.outHeight
                if (srcW <= 0 || srcH <= 0) return@withContext null

                var sampleSize = 1
                val maxTargetSide = 800
                while (srcW / (sampleSize * 2) >= maxTargetSide || srcH / (sampleSize * 2) >= maxTargetSide) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decodedRaw = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                    ?: return@withContext null
                val decoded = applyExifOrientation(decodedRaw, rawBytes)

                val longest = maxOf(decoded.width, decoded.height)
                val scaled = if (longest > maxTargetSide) {
                    val ratio = maxTargetSide.toFloat() / longest.toFloat()
                    val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                    val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it != decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                compressBitmapToBase64(scaled).also {
                    scaled.recycle()
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to compress promotion image: ${t.message}")
                null
            }
        }

        fun decodeBase64ToBitmap(base64Str: String): Bitmap? {
            if (base64Str.isBlank()) return null
            val key = bitmapCacheKey(base64Str)
            decodedBitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
            return try {
                val clean = base64Str.substringAfter("base64,", base64Str)
                val bytes = Base64.decode(clean, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also { bmp ->
                    decodedBitmapCache.put(key, bmp)
                }
            } catch (t: Throwable) {
                null
            }
        }
    }
}
