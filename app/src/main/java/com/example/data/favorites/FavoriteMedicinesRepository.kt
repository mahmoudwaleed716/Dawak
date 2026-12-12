package com.example.data.favorites

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.local.ImageStatus
import com.example.data.local.ProductEntity
import com.example.data.repository.OperationType
import com.example.data.repository.handleFirestoreError
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

/**
 * Firestore-backed model for a patient's favorited medicine ("My Medicines / أدويتي").
 * Stored strictly per authenticated user under: users/{uid}/favoriteMedicines/prod_{productId}
 */
@Keep
@IgnoreExtraProperties
data class FavoriteMedicineItem(
    @DocumentId val id: String = "",
    val uid: String = "",
    val productId: Long = 0L,
    val stableKey: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val categoryAr: String = "",
    val categoryEn: String = "",
    val activeIngredient: String = "",
    val dosageForm: String = "",
    val strength: String = "",
    val price: Double = 0.0,
    val imageUrl: String = "",
    val section: String = "medicine",
    val addedAt: Timestamp? = null,
    val addedAtMillis: Long = 0L
) {
    fun toFallbackProductEntity(): ProductEntity = ProductEntity(
        id = productId,
        stableKey = stableKey,
        name = nameEn.ifBlank { nameAr },
        nameEn = nameEn.ifBlank { nameAr },
        nameAr = nameAr.ifBlank { nameEn },
        section = section.ifBlank { "medicine" },
        categoryEn = categoryEn,
        categoryAr = categoryAr,
        activeIngredient = activeIngredient,
        dosageForm = dosageForm,
        strength = strength,
        price = price,
        stock = 1,
        imageUrl = imageUrl,
        imageStatus = if (imageUrl.isNotBlank()) ImageStatus.FOUND else ImageStatus.MISSING,
        imageApproved = imageUrl.isNotBlank()
    )

    companion object {
        fun docIdFor(productId: Long): String = "prod_$productId"

        fun fromProduct(uid: String, product: ProductEntity): FavoriteMedicineItem {
            val resolvedImage = if (product.imageStatus == ImageStatus.FOUND || product.imageApproved) {
                product.imageUrl
            } else {
                ""
            }
            return FavoriteMedicineItem(
                id = docIdFor(product.id),
                uid = uid,
                productId = product.id,
                stableKey = product.stableKey.take(200),
                nameAr = product.nameAr.ifBlank { product.nameEn }.take(200),
                nameEn = product.nameEn.ifBlank { product.nameAr }.take(200),
                categoryAr = product.categoryAr.take(150),
                categoryEn = product.categoryEn.take(150),
                activeIngredient = product.activeIngredient.take(200),
                dosageForm = product.dosageForm.take(100),
                strength = product.strength.take(100),
                price = product.price.coerceAtLeast(0.0),
                imageUrl = resolvedImage.take(2048),
                section = product.section.ifBlank { "medicine" }.take(40),
                addedAt = null,
                addedAtMillis = System.currentTimeMillis()
            )
        }
    }
}

class FavoriteMedicinesRepository(
    context: Context,
    private val firestore: FirebaseFirestore? = runCatching {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }.getOrNull()
) {
    private val appContext = context.applicationContext
    private val localPrefs by lazy {
        appContext.getSharedPreferences(LOCAL_PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun favoritesCollection(db: FirebaseFirestore, uid: String) =
        db.collection("users").document(uid).collection(SUBCOLLECTION_FAVORITES)

    fun observeFavorites(uid: String): Flow<List<FavoriteMedicineItem>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val db = firestore
        if (db == null) {
            close(IllegalStateException("Firestore unavailable"))
            return@callbackFlow
        }
        val path = "users/$uid/$SUBCOLLECTION_FAVORITES"
        val bgExecutor = kotlinx.coroutines.Dispatchers.Default.asExecutor()
        val registration = favoritesCollection(db, uid)
            .orderBy("addedAt", Query.Direction.DESCENDING)
            .limit(100L)
            .addSnapshotListener(bgExecutor) { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val parsed = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    parseDoc(doc, uid)
                }
                trySend(parsed)
            }
        awaitClose { registration.remove() }
    }

    suspend fun addFavorite(uid: String, item: FavoriteMedicineItem): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("User not signed in"))
        if (item.productId <= 0L) return Result.failure(IllegalArgumentException("Invalid productId"))
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val docId = FavoriteMedicineItem.docIdFor(item.productId)
        val path = "users/$uid/$SUBCOLLECTION_FAVORITES/$docId"
        return try {
            val payload = hashMapOf<String, Any>(
                "uid" to uid,
                "productId" to item.productId,
                "stableKey" to item.stableKey.take(200),
                "nameAr" to item.nameAr.ifBlank { item.nameEn }.take(200),
                "nameEn" to item.nameEn.ifBlank { item.nameAr }.take(200),
                "categoryAr" to item.categoryAr.take(150),
                "categoryEn" to item.categoryEn.take(150),
                "activeIngredient" to item.activeIngredient.take(200),
                "dosageForm" to item.dosageForm.take(100),
                "strength" to item.strength.take(100),
                "price" to item.price.coerceAtLeast(0.0),
                "imageUrl" to item.imageUrl.take(2048),
                "section" to item.section.ifBlank { "medicine" }.take(40),
                "addedAt" to FieldValue.serverTimestamp()
            )
            favoritesCollection(db, uid).document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFavorite(uid: String, productId: Long): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("User not signed in"))
        if (productId <= 0L) return Result.failure(IllegalArgumentException("Invalid productId"))
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val docId = FavoriteMedicineItem.docIdFor(productId)
        val path = "users/$uid/$SUBCOLLECTION_FAVORITES/$docId"
        return try {
            favoritesCollection(db, uid).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Lightweight local pending cache used only before Google Sign-In, synced once authenticated ---

    fun loadLocalFavorites(): List<FavoriteMedicineItem> {
        val raw = localPrefs.getString(KEY_LOCAL_FAVORITES, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val pid = obj.optLong("productId", 0L)
                    if (pid <= 0L) continue
                    add(
                        FavoriteMedicineItem(
                            id = FavoriteMedicineItem.docIdFor(pid),
                            uid = "",
                            productId = pid,
                            stableKey = obj.optString("stableKey", ""),
                            nameAr = obj.optString("nameAr", ""),
                            nameEn = obj.optString("nameEn", ""),
                            categoryAr = obj.optString("categoryAr", ""),
                            categoryEn = obj.optString("categoryEn", ""),
                            activeIngredient = obj.optString("activeIngredient", ""),
                            dosageForm = obj.optString("dosageForm", ""),
                            strength = obj.optString("strength", ""),
                            price = obj.optDouble("price", 0.0).coerceAtLeast(0.0),
                            imageUrl = obj.optString("imageUrl", ""),
                            section = obj.optString("section", "medicine"),
                            addedAtMillis = obj.optLong("addedAtMillis", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.addedAtMillis }
        }.getOrDefault(emptyList())
    }

    fun saveLocalFavorites(items: List<FavoriteMedicineItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("productId", item.productId)
                    put("stableKey", item.stableKey)
                    put("nameAr", item.nameAr)
                    put("nameEn", item.nameEn)
                    put("categoryAr", item.categoryAr)
                    put("categoryEn", item.categoryEn)
                    put("activeIngredient", item.activeIngredient)
                    put("dosageForm", item.dosageForm)
                    put("strength", item.strength)
                    put("price", item.price)
                    put("imageUrl", item.imageUrl)
                    put("section", item.section)
                    put("addedAtMillis", item.addedAtMillis)
                }
            )
        }
        localPrefs.edit().putString(KEY_LOCAL_FAVORITES, arr.toString()).apply()
    }

    fun clearLocalFavorites() {
        localPrefs.edit().remove(KEY_LOCAL_FAVORITES).apply()
    }

    private fun parseDoc(doc: DocumentSnapshot, fallbackUid: String): FavoriteMedicineItem? {
        val data = doc.data ?: return null
        val pid = (data["productId"] as? Number)?.toLong() ?: return null
        if (pid <= 0L) return null
        val ts = doc.getTimestamp("addedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return FavoriteMedicineItem(
            id = doc.id,
            uid = (data["uid"] as? String)?.ifBlank { fallbackUid } ?: fallbackUid,
            productId = pid,
            stableKey = data["stableKey"] as? String ?: "",
            nameAr = data["nameAr"] as? String ?: "",
            nameEn = data["nameEn"] as? String ?: "",
            categoryAr = data["categoryAr"] as? String ?: "",
            categoryEn = data["categoryEn"] as? String ?: "",
            activeIngredient = data["activeIngredient"] as? String ?: "",
            dosageForm = data["dosageForm"] as? String ?: "",
            strength = data["strength"] as? String ?: "",
            price = (data["price"] as? Number)?.toDouble()?.coerceAtLeast(0.0) ?: 0.0,
            imageUrl = data["imageUrl"] as? String ?: "",
            section = data["section"] as? String ?: "medicine",
            addedAt = ts,
            addedAtMillis = ts?.toDate()?.time ?: 0L
        )
    }

    companion object {
        const val SUBCOLLECTION_FAVORITES = "favoriteMedicines"
        private const val LOCAL_PREFS_NAME = "dawak_favorite_medicines_cache"
        private const val KEY_LOCAL_FAVORITES = "pending_favorites_json"
    }
}
