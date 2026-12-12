package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class ImportBatchResult(
    val added: Int,
    val updated: Int,
    val skippedExisting: Int
)

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY isFeatured DESC, salesCount DESC, id ASC LIMIT 200")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE section = :section ORDER BY isFeatured DESC, salesCount DESC, id ASC LIMIT 200")
    fun observeBySection(section: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE section = 'medicine' ORDER BY nameAr ASC, id ASC LIMIT :limit OFFSET :offset")
    suspend fun getMedicinesPage(limit: Int, offset: Int): List<ProductEntity>

    @Query(
        """
        SELECT * FROM products
        WHERE section = 'medicine'
          AND (nameAr LIKE :prefix || '%' OR LOWER(nameEn) LIKE LOWER(:prefix) || '%')
        ORDER BY nameAr ASC, id ASC
        LIMIT :limit
        """
    )
    suspend fun searchMedicinesByPrefix(prefix: String, limit: Int): List<ProductEntity>

    @Query("SELECT * FROM products WHERE stock <= :threshold ORDER BY stock ASC LIMIT 100")
    fun observeLowStock(threshold: Int): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun countProducts(): Int

    @Query("SELECT COUNT(*) FROM products WHERE section = :section")
    suspend fun countBySection(section: String): Int

    @Query("SELECT * FROM products WHERE stableKey = :stableKey LIMIT 1")
    suspend fun findByStableKey(stableKey: String): ProductEntity?

    @Query("SELECT stableKey FROM products WHERE stableKey != ''")
    suspend fun getAllStableKeys(): List<String>

    @Query("SELECT barcode FROM products WHERE barcode != ''")
    suspend fun getAllBarcodes(): List<String>

    @Query("DELETE FROM products WHERE barcode IN (:barcodes)")
    suspend fun deleteByBarcodes(barcodes: List<String>): Int

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): ProductEntity?

    @Query("SELECT * FROM products WHERE LOWER(nameEn) = LOWER(:name) OR nameAr = :name LIMIT 1")
    suspend fun findByName(name: String): ProductEntity?

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): ProductEntity?

    @Query(
        """
        SELECT p.* FROM products p
        LEFT JOIN image_cache c ON c.productId = p.id
        WHERE p.imageUrl = ''
          AND p.imageStatus = 'missing'
          AND c.productId IS NULL
        ORDER BY p.isFeatured DESC, p.salesCount DESC, p.id ASC
        LIMIT 200
        """
    )
    suspend fun findMissingUnsearchedProducts(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(products: List<ProductEntity>)

    @Update
    suspend fun update(product: ProductEntity)

    @Delete
    suspend fun delete(product: ProductEntity)

    @Query("SELECT * FROM products ORDER BY isFeatured DESC, salesCount DESC, id ASC")
    suspend fun getAllProductsSnapshot(): List<ProductEntity>

    @Query("DELETE FROM products WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>): Int

    @Query("UPDATE products SET stock = stock + :delta, updatedAt = :now WHERE id = :id")
    suspend fun adjustStock(id: Long, delta: Int, now: Long = System.currentTimeMillis())

    @Query("UPDATE products SET salesCount = salesCount + :qty, stock = MAX(0, stock - :qty) WHERE id = :id")
    suspend fun recordSale(id: Long, qty: Int)

    @Transaction
    suspend fun upsertImportedProducts(
        items: List<ProductEntity>,
        updateExisting: Boolean
    ): ImportBatchResult {
        var added = 0
        var updated = 0
        var skippedExisting = 0

        val existingAll = getAllProductsSnapshot()
        val byDedupKey = HashMap<String, ProductEntity>()
        val byStableKey = HashMap<String, ProductEntity>()
        val byBarcode = HashMap<String, ProductEntity>()

        fun indexEntity(entity: ProductEntity) {
            if (entity.stableKey.isNotBlank()) byStableKey[entity.stableKey] = entity
            if (entity.barcode.isNotBlank()) byBarcode[entity.barcode] = entity
            com.example.util.ProductCatalogCleaner
                .computeDedupKeys(entity.nameEn, entity.nameAr, entity.strength)
                .forEach { byDedupKey[it] = entity }
        }

        existingAll.forEach(::indexEntity)

        for (rawItem in items) {
            val cleanedItem = com.example.util.ProductCatalogCleaner.cleanSingleProduct(rawItem)
            if (cleanedItem.nameEn.isBlank() && cleanedItem.nameAr.isBlank()) {
                continue
            }

            val resolvedKey = cleanedItem.stableKey.ifBlank {
                com.example.util.SearchNormalizer.computeStableKey(
                    barcode = cleanedItem.barcode,
                    nameEn = cleanedItem.nameEn,
                    nameAr = cleanedItem.nameAr,
                    strength = cleanedItem.strength,
                    manufacturer = cleanedItem.manufacturer
                )
            }
            val item = if (cleanedItem.imageUrl.isNotBlank()) {
                cleanedItem.copy(
                    stableKey = resolvedKey,
                    imageStatus = ImageStatus.FOUND,
                    imageConfidence = 1.0,
                    imageApproved = true
                )
            } else {
                cleanedItem.copy(stableKey = resolvedKey)
            }

            val dedupKeys = com.example.util.ProductCatalogCleaner
                .computeDedupKeys(item.nameEn, item.nameAr, item.strength)

            // Match by normalized name + strength first, then stableKey, then barcode.
            val existing = dedupKeys.firstNotNullOfOrNull { byDedupKey[it] }
                ?: byStableKey[resolvedKey]
                ?: if (item.barcode.isNotBlank()) byBarcode[item.barcode] else null

            if (existing != null) {
                if (updateExisting) {
                    val keepExistingImage = existing.imageUrl.isNotBlank() || existing.imageStatus != ImageStatus.MISSING
                    val updatedEntity = existing.copy(
                        stableKey = resolvedKey,
                        barcode = item.barcode.ifBlank { existing.barcode },
                        nameEn = item.nameEn.ifBlank { existing.nameEn },
                        nameAr = item.nameAr.ifBlank { existing.nameAr },
                        section = item.section.ifBlank { existing.section },
                        categoryEn = item.categoryEn.ifBlank { existing.categoryEn },
                        categoryAr = item.categoryAr.ifBlank { existing.categoryAr },
                        subcategoryEn = item.subcategoryEn.ifBlank { existing.subcategoryEn },
                        subcategoryAr = item.subcategoryAr.ifBlank { existing.subcategoryAr },
                        skinType = item.skinType.ifBlank { existing.skinType },
                        activeIngredient = item.activeIngredient.ifBlank { existing.activeIngredient },
                        dosageForm = item.dosageForm.ifBlank { existing.dosageForm },
                        strength = item.strength.ifBlank { existing.strength },
                        manufacturer = item.manufacturer.ifBlank { existing.manufacturer },
                        descriptionEn = item.descriptionEn.ifBlank { existing.descriptionEn },
                        descriptionAr = item.descriptionAr.ifBlank { existing.descriptionAr },
                        usageInstructionsEn = item.usageInstructionsEn.ifBlank { existing.usageInstructionsEn },
                        usageInstructionsAr = item.usageInstructionsAr.ifBlank { existing.usageInstructionsAr },
                        extraFieldsJson = item.extraFieldsJson.ifBlank { existing.extraFieldsJson },
                        price = if (item.price > 0.0) item.price else existing.price,
                        stock = item.stock,
                        imageUrl = if (keepExistingImage) existing.imageUrl else item.imageUrl,
                        imageSourcePage = if (keepExistingImage) existing.imageSourcePage else item.imageSourcePage,
                        imageConfidence = if (keepExistingImage) existing.imageConfidence else item.imageConfidence,
                        imageStatus = if (keepExistingImage) existing.imageStatus else item.imageStatus,
                        imageApproved = if (keepExistingImage) existing.imageApproved else item.imageApproved,
                        updatedAt = System.currentTimeMillis()
                    )
                    update(updatedEntity)
                    indexEntity(updatedEntity)
                    updated++
                } else {
                    skippedExisting++
                }
            } else {
                val insertedId = insert(item)
                indexEntity(item.copy(id = insertedId))
                added++
            }
        }
        return ImportBatchResult(added = added, updated = updated, skippedExisting = skippedExisting)
    }
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeAllOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE customerId = :customerId ORDER BY createdAt DESC")
    fun observeCustomerOrders(customerId: Long): Flow<List<OrderEntity>>

    @Query("SELECT COUNT(*) FROM orders")
    suspend fun countOrders(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: OrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(orders: List<OrderEntity>)

    @Query("UPDATE orders SET status = :status WHERE id = :orderId")
    suspend fun updateStatus(orderId: Long, status: String)

    @Query(
        """
        DELETE FROM orders
        WHERE customerName = :customerName
          AND phone = :phone
          AND address = :address
          AND paymentMethod = :paymentMethod
          AND totalAmount = :totalAmount
          AND itemsJson = :itemsJson
        """
    )
    suspend fun deleteByExactSeedSignature(
        customerName: String,
        phone: String,
        address: String,
        paymentMethod: String,
        totalAmount: Double,
        itemsJson: String
    ): Int
}

@Dao
interface ServiceBookingDao {
    @Query("SELECT * FROM service_bookings ORDER BY updatedAt DESC, createdAt DESC")
    fun observeAllBookings(): Flow<List<ServiceBookingEntity>>

    @Query("SELECT * FROM service_bookings WHERE customerId = :customerId ORDER BY updatedAt DESC, createdAt DESC")
    fun observeCustomerBookings(customerId: Long): Flow<List<ServiceBookingEntity>>

    @Query("SELECT * FROM service_bookings WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): ServiceBookingEntity?

    @Query("SELECT COUNT(*) FROM service_bookings")
    suspend fun countBookings(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(booking: ServiceBookingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(bookings: List<ServiceBookingEntity>)

    @Update
    suspend fun update(booking: ServiceBookingEntity)

    @Query("UPDATE service_bookings SET status = :status, updatedAt = :now WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE service_bookings SET ownerUnread = 0 WHERE ownerUnread = 1")
    suspend fun markAllOwnerRead()

    @Query("UPDATE service_bookings SET customerUnread = 0 WHERE customerId = :customerId AND customerUnread = 1")
    suspend fun markCustomerRead(customerId: Long)
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE LOWER(identifier) = LOWER(:identifier) LIMIT 1")
    suspend fun findByIdentifier(identifier: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users")
    suspend fun getAllUsersSnapshot(): List<UserEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Update
    suspend fun update(user: UserEntity)
}

@Dao
interface ImageCacheDao {
    @Query("SELECT * FROM image_cache WHERE productId = :productId LIMIT 1")
    suspend fun getByProductId(productId: Long): ImageCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entry: ImageCacheEntity)

    @Query("DELETE FROM image_cache WHERE productId = :productId")
    suspend fun deleteByProductId(productId: Long)
}
