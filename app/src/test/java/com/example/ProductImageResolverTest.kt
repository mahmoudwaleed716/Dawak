package com.example

import com.example.ai.ImageSearchApiProvider
import com.example.ai.ImageSearchCandidate
import com.example.ai.ImageSearchProvider
import com.example.ai.ImageUrlValidator
import com.example.ai.ProductImageResolver
import com.example.ai.buildProductImageQuery
import com.example.data.local.DoseLogEntity
import com.example.data.local.HealthProfileEntity
import com.example.data.local.HealthSettingsEntity
import com.example.data.local.ImageCacheEntity
import com.example.data.local.ImageStatus
import com.example.data.local.ImportBatchResult
import com.example.data.local.MedicationEntity
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.ServiceBookingEntity
import com.example.data.local.UserEntity
import com.example.data.repository.PharmacyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProductImageResolverTest {

    private fun sampleProduct(
        id: Long = 42L,
        nameEn: String = "Panadol Extra",
        nameAr: String = "بانادول إكسترا",
        section: String = "medicine",
        dosageForm: String = "tablets",
        strength: String = "500mg",
        manufacturer: String = "GSK"
    ) = ProductEntity(
        id = id,
        nameEn = nameEn,
        nameAr = nameAr,
        section = section,
        categoryEn = "Pain",
        categoryAr = "مسكن",
        dosageForm = dosageForm,
        strength = strength,
        manufacturer = manufacturer,
        price = 45.0,
        stock = 20
    )

    @Test
    fun buildsSearchQueryPreferringEnglishAndFallbackArabic() {
        val med = sampleProduct()
        assertEquals("Panadol Extra 500mg tablets GSK box", buildProductImageQuery(med))

        val arOnly = sampleProduct(nameEn = "", section = "skincare", dosageForm = "Cream", strength = "50ml", manufacturer = "La Roche")
        assertEquals("بانادول إكسترا 50ml Cream La Roche", buildProductImageQuery(arOnly))

        assertEquals("Custom Panadol photo", buildProductImageQuery(med, "  Custom Panadol photo  "))
    }

    @Test
    fun validatorRejectsNonDirectUrlsAndSocialMediaHosts() {
        assertTrue(ImageUrlValidator.validateWithReason("https://cdn.pharmacy.example/images/panadol.jpg").isValid)
        assertTrue(ImageUrlValidator.validateWithReason("https://assets.example.com/item.webp?w=600").isValid)
        assertTrue(ImageUrlValidator.validateWithReason("http://images.example.org/box.PNG").isValid)

        assertFalse(ImageUrlValidator.validateWithReason("https://pharmacy.example/product/panadol-500mg").isValid)
        assertFalse(ImageUrlValidator.validateWithReason("https://example.com/page.html").isValid)
        assertFalse(ImageUrlValidator.validateWithReason("https://scontent.fbcdn.net/v/photo.jpg").isValid)
        assertFalse(ImageUrlValidator.validateWithReason("https://i.pinimg.com/originals/123.jpg").isValid)
        assertFalse(ImageUrlValidator.validateWithReason("https://pbs.twimg.com/media/abc.png").isValid)
        assertFalse(ImageUrlValidator.validateWithReason("https://instagram.com/p/photo.jpg").isValid)
    }

    @Test
    fun restApiProviderParsesSerperAndBraveResponsesAndFiltersInvalid() {
        val provider = ImageSearchApiProvider(
            baseUrlProvider = { "https://google.serper.dev/images" },
            apiKeyProvider = { "test-key" }
        )
        val serperJson = JSONObject(
            """
            {
              "images": [
                {"imageUrl": "https://cdn.example.com/panadol.jpg", "link": "https://pharmacy.example/panadol"},
                {"imageUrl": "https://i.pinimg.com/bad.jpg", "link": "https://pinterest.com/pin/1"},
                {"imageUrl": "https://site.example/no-extension", "link": "https://site.example"}
              ]
            }
            """.trimIndent()
        )
        val parsed = provider.parseCandidates(serperJson)
        assertEquals(1, parsed.size)
        assertEquals("https://cdn.example.com/panadol.jpg", parsed.first().imageUrl)
        assertEquals("https://pharmacy.example/panadol", parsed.first().sourcePage)

        val braveJson = JSONObject(
            """
            {
              "results": [
                {"url": "https://store.example/item", "properties": {"url": "https://cdn.store.example/cream.webp"}}
              ]
            }
            """.trimIndent()
        )
        val braveParsed = provider.parseCandidates(braveJson)
        assertEquals(1, braveParsed.size)
        assertEquals("https://cdn.store.example/cream.webp", braveParsed.first().imageUrl)
    }

    @Test
    fun resolverFallsBackMarksNeedsReviewAndCachesPermanentlyByProductId() = runBlocking {
        val repo = InMemoryImageRepo()
        var primaryCalls = 0
        var secondaryCalls = 0

        val primary = object : ImageSearchProvider {
            override val id = "primary"
            override fun isConfigured() = true
            override suspend fun searchImages(query: String): List<ImageSearchCandidate> {
                primaryCalls++
                return listOf(ImageSearchCandidate("https://broken.example/404.jpg", "https://broken.example", 0.9))
            }
        }
        val secondary = object : ImageSearchProvider {
            override val id = "secondary"
            override fun isConfigured() = true
            override suspend fun searchImages(query: String): List<ImageSearchCandidate> {
                secondaryCalls++
                return listOf(ImageSearchCandidate("https://valid.example/lowconf.png", "https://valid.example/page", 0.45))
            }
        }

        val resolver = ProductImageResolver(
            repository = repo,
            geminiProvider = primary,
            restApiProvider = secondary,
            validatorWithReason = { url -> com.example.ai.ValidationResult(url == "https://valid.example/lowconf.png") }
        )

        val product = sampleProduct(id = 77L)
        val first = resolver.resolveForProduct(product)
        assertFalse(first.fromCache)
        assertEquals("https://valid.example/lowconf.png", first.imageUrl)
        assertEquals(ImageStatus.NEEDS_REVIEW, first.status)
        assertEquals(0.45, first.confidence, 0.001)
        assertEquals(1, primaryCalls)
        assertEquals(1, secondaryCalls)

        // Second lookup uses permanent productId cache without re-querying providers
        val second = resolver.resolveForProduct(product)
        assertTrue(second.fromCache)
        assertEquals("https://valid.example/lowconf.png", second.imageUrl)
        assertEquals(1, primaryCalls)
        assertEquals(1, secondaryCalls)

        // Empty/failing resolution still succeeds non-blockingly as MISSING
        val resolverFailing = ProductImageResolver(
            repository = repo,
            geminiProvider = primary,
            restApiProvider = object : ImageSearchProvider {
                override val id = "none"
                override fun isConfigured() = false
                override suspend fun searchImages(query: String) = emptyList<ImageSearchCandidate>()
            },
            validatorWithReason = { com.example.ai.ValidationResult(false) }
        )
        val missingRes = resolverFailing.resolveForProduct(sampleProduct(id = 88L))
        assertEquals("", missingRes.imageUrl)
        assertEquals(ImageStatus.MISSING, missingRes.status)
    }

    private class InMemoryImageRepo : PharmacyRepository {
        private val cache = mutableMapOf<Long, ImageCacheEntity>()

        override suspend fun getCachedImageByProductId(productId: Long): ImageCacheEntity? = cache[productId]
        override suspend fun putCachedImage(entry: ImageCacheEntity) { cache[entry.productId] = entry }
        override suspend fun deleteCachedImage(productId: Long) { cache.remove(productId) }

        override fun observeProducts(): Flow<List<ProductEntity>> = emptyFlow()
        override fun observeLowStockProducts(): Flow<List<ProductEntity>> = emptyFlow()
        override fun observeAllOrders(): Flow<List<OrderEntity>> = emptyFlow()
        override fun observeCustomerOrders(customerId: Long): Flow<List<OrderEntity>> = emptyFlow()
        override fun observeAllBookings(): Flow<List<ServiceBookingEntity>> = emptyFlow()
        override fun observeCustomerBookings(customerId: Long): Flow<List<ServiceBookingEntity>> = emptyFlow()
        override fun observeUser(userId: Long): Flow<UserEntity?> = emptyFlow()
        override fun observeAllUsers(): Flow<List<UserEntity>> = emptyFlow()
        override suspend fun getProductById(id: Long): ProductEntity? = null
        override suspend fun getUnsearchedMissingProducts(): List<ProductEntity> = emptyList()
        override suspend fun saveProduct(product: ProductEntity): Long = product.id
        override suspend fun deleteProduct(product: ProductEntity) {}
        override suspend fun adjustStock(productId: Long, delta: Int) {}
        override suspend fun importProducts(items: List<ProductEntity>, updateExisting: Boolean) = ImportBatchResult(0, 0, 0)
        override suspend fun getExistingProductKeysAndBarcodes(): Pair<Set<String>, Set<String>> = emptySet<String>() to emptySet()
        override suspend fun getExistingProductDedupKeys(): Set<String> = emptySet()
        override suspend fun cleanAndDeduplicateCatalog() = com.example.util.ProductCleanupReport()
        override suspend fun countProductsBySection(section: String): Int = 0
        override suspend fun placeOrder(order: OrderEntity, orderedItems: List<Pair<Long, Int>>) = 0L
        override suspend fun updateOrderStatus(orderId: Long, status: String) {}
        override suspend fun createBooking(booking: ServiceBookingEntity) = 0L
        override suspend fun getBookingById(bookingId: Long): ServiceBookingEntity? = null
        override suspend fun updateBooking(booking: ServiceBookingEntity) {}
        override suspend fun updateBookingStatus(bookingId: Long, status: String) {}
        override suspend fun markAllBookingsOwnerRead() {}
        override suspend fun markCustomerBookingsRead(customerId: Long) {}
        override suspend fun authenticate(identifier: String, password: String, expectedRole: String?) = null
        override suspend fun registerCustomer(name: String, identifier: String, password: String) =
            Result.failure<UserEntity>(UnsupportedOperationException())
        override suspend fun updateSavedAddresses(userId: Long, addresses: List<String>) {}
        override suspend fun updateUserProfile(userId: Long, name: String, addresses: List<String>) {}
        override suspend fun saveProfilePhoto(userId: Long, photoPath: String) {}
        override suspend fun deleteProfilePhoto(userId: Long): String = ""
        override suspend fun saveSelectedAvatar(userId: Long, avatarId: String) {}
        override suspend fun restoreDefaultAvatar(userId: Long) {}
        override suspend fun switchActiveAvatarSource(userId: Long, sourceType: String) {}
        override fun observeUserMedications(userId: Long): Flow<List<MedicationEntity>> = emptyFlow()
        override fun observeUserDoseLogsInRange(userId: Long, startDate: String, endDate: String): Flow<List<DoseLogEntity>> = emptyFlow()
        override fun observeMedicationDoseLogs(userId: Long, medicationId: Long): Flow<List<DoseLogEntity>> = emptyFlow()
        override fun observeUserHealthProfile(userId: Long): Flow<HealthProfileEntity?> = emptyFlow()
        override fun observeUserHealthSettings(userId: Long): Flow<HealthSettingsEntity?> = emptyFlow()
        override suspend fun getUserMedicationsSnapshot(userId: Long): List<MedicationEntity> = emptyList()
        override suspend fun getUserMedicationById(id: Long, userId: Long): MedicationEntity? = null
        override suspend fun saveUserMedication(entity: MedicationEntity): Long = 0L
        override suspend fun deleteUserMedication(id: Long, userId: Long) {}
        override suspend fun getUserDoseLogsSnapshot(userId: Long): List<DoseLogEntity> = emptyList()
        override suspend fun getUserDoseLogById(id: Long, userId: Long): DoseLogEntity? = null
        override suspend fun findUserDoseLogBySlot(userId: Long, medicationId: Long, date: String, time: String): DoseLogEntity? = null
        override suspend fun insertMissingDoseLogs(logs: List<DoseLogEntity>) {}
        override suspend fun upsertDoseLog(log: DoseLogEntity): Long = 0L
        override suspend fun updateDoseLog(log: DoseLogEntity) {}
        override suspend fun deletePendingLogsForMedication(medicationId: Long, userId: Long) {}
        override suspend fun getUserHealthProfile(userId: Long): HealthProfileEntity? = null
        override suspend fun upsertUserHealthProfile(profile: HealthProfileEntity) {}
        override suspend fun getUserHealthSettings(userId: Long): HealthSettingsEntity? = null
        override suspend fun upsertUserHealthSettings(settings: HealthSettingsEntity) {}
        override suspend fun deleteAllUserHealthData(userId: Long) {}
    }
}
