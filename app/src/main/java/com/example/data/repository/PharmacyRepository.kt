package com.example.data.repository

import com.example.config.PharmacyConfig
import com.example.data.local.DoseLogEntity
import com.example.data.local.HealthDao
import com.example.data.local.HealthProfileEntity
import com.example.data.local.BloodPressureEntity
import com.example.data.local.BloodSugarEntity
import com.example.data.local.CalorieEntryEntity
import com.example.data.local.DailyTrackingPrefsEntity
import com.example.data.local.HealthSettingsEntity
import com.example.data.local.WeightEntryEntity
import com.example.data.local.ImageCacheDao
import com.example.data.local.ImageCacheEntity
import com.example.data.local.MedicationEntity
import com.example.data.local.OrderDao
import com.example.data.local.OrderEntity
import com.example.data.local.ProductDao
import com.example.data.local.ProductEntity
import com.example.data.local.ServiceBookingDao
import com.example.data.local.ServiceBookingEntity
import com.example.data.local.UserDao
import com.example.data.local.UserEntity
import com.example.data.local.ImportBatchResult
import com.example.util.ProductCatalogCleaner
import com.example.util.ProductCleanupReport
import kotlinx.coroutines.flow.Flow

interface PharmacyRepository {
    fun observeProducts(): Flow<List<ProductEntity>>
    fun observeLowStockProducts(): Flow<List<ProductEntity>>
    fun observeAllOrders(): Flow<List<OrderEntity>>
    fun observeCustomerOrders(customerId: Long): Flow<List<OrderEntity>>
    fun observeAllBookings(): Flow<List<ServiceBookingEntity>>
    fun observeCustomerBookings(customerId: Long): Flow<List<ServiceBookingEntity>>
    fun observeUser(userId: Long): Flow<UserEntity?>
    fun observeAllUsers(): Flow<List<UserEntity>>

    suspend fun getProductById(id: Long): ProductEntity?
    suspend fun getUnsearchedMissingProducts(): List<ProductEntity>
    suspend fun saveProduct(product: ProductEntity): Long
    suspend fun deleteProduct(product: ProductEntity)
    suspend fun adjustStock(productId: Long, delta: Int)
    suspend fun importProducts(items: List<ProductEntity>, updateExisting: Boolean): ImportBatchResult
    suspend fun getExistingProductKeysAndBarcodes(): Pair<Set<String>, Set<String>>
    suspend fun getExistingProductDedupKeys(): Set<String>
    suspend fun countProductsBySection(section: String): Int
    suspend fun cleanAndDeduplicateCatalog(): ProductCleanupReport

    suspend fun placeOrder(order: OrderEntity, orderedItems: List<Pair<Long, Int>>): Long
    suspend fun updateOrderStatus(orderId: Long, status: String)

    suspend fun createBooking(booking: ServiceBookingEntity): Long
    suspend fun getBookingById(bookingId: Long): ServiceBookingEntity?
    suspend fun updateBooking(booking: ServiceBookingEntity)
    suspend fun updateBookingStatus(bookingId: Long, status: String)
    suspend fun markAllBookingsOwnerRead()
    suspend fun markCustomerBookingsRead(customerId: Long)

    suspend fun authenticate(identifier: String, password: String, expectedRole: String? = null): UserEntity?
    suspend fun authenticateDetailed(
        identifier: String,
        password: String,
        expectedRole: String? = null
    ): AuthOutcome {
        val u = authenticate(identifier, password, expectedRole)
        return if (u != null) AuthOutcome.Success(u) else AuthOutcome.WrongPassword
    }
    suspend fun registerCustomer(
        name: String,
        identifier: String,
        password: String,
        gender: String,
        otherLanguageName: String = ""
    ): Result<UserEntity>
    suspend fun updateUserPassword(userId: Long, newPassword: String): Result<Unit> = Result.success(Unit)
    suspend fun updateSavedAddresses(userId: Long, addresses: List<String>)
    suspend fun updateUserGender(userId: Long, gender: String)
    suspend fun updateUserProfile(
        userId: Long,
        name: String,
        addresses: List<String>,
        gender: String,
        otherLanguageName: String? = null
    )
    suspend fun saveProfilePhoto(userId: Long, photoPath: String)
    suspend fun deleteProfilePhoto(userId: Long): String
    suspend fun saveSelectedAvatar(userId: Long, avatarId: String)
    suspend fun restoreDefaultAvatar(userId: Long)
    suspend fun switchActiveAvatarSource(userId: Long, sourceType: String)

    suspend fun getCachedImageByProductId(productId: Long): ImageCacheEntity?
    suspend fun putCachedImage(entry: ImageCacheEntity)
    suspend fun deleteCachedImage(productId: Long)

    // --- My Health (strictly userId-scoped, never shared with Owner/Admin) ---
    fun observeUserMedications(userId: Long): Flow<List<MedicationEntity>>
    fun observeUserDoseLogsInRange(userId: Long, startDate: String, endDate: String): Flow<List<DoseLogEntity>>
    fun observeMedicationDoseLogs(userId: Long, medicationId: Long): Flow<List<DoseLogEntity>>
    fun observeUserHealthProfile(userId: Long): Flow<HealthProfileEntity?>
    fun observeUserHealthSettings(userId: Long): Flow<HealthSettingsEntity?>

    suspend fun getUserMedicationsSnapshot(userId: Long): List<MedicationEntity>
    suspend fun getUserMedicationById(id: Long, userId: Long): MedicationEntity?
    suspend fun saveUserMedication(entity: MedicationEntity): Long
    suspend fun deleteUserMedication(id: Long, userId: Long)

    suspend fun getUserDoseLogsSnapshot(userId: Long): List<DoseLogEntity>
    suspend fun getUserDoseLogById(id: Long, userId: Long): DoseLogEntity?
    suspend fun findUserDoseLogBySlot(userId: Long, medicationId: Long, date: String, time: String): DoseLogEntity?
    suspend fun insertMissingDoseLogs(logs: List<DoseLogEntity>)
    suspend fun upsertDoseLog(log: DoseLogEntity): Long
    suspend fun updateDoseLog(log: DoseLogEntity)
    suspend fun deletePendingLogsForMedication(medicationId: Long, userId: Long)

    suspend fun getUserHealthProfile(userId: Long): HealthProfileEntity?
    suspend fun upsertUserHealthProfile(profile: HealthProfileEntity)
    suspend fun getUserHealthSettings(userId: Long): HealthSettingsEntity?
    suspend fun upsertUserHealthSettings(settings: HealthSettingsEntity)
    
    fun observeUserBloodSugar(userId: Long): Flow<List<BloodSugarEntity>> = kotlinx.coroutines.flow.flowOf(emptyList())
    suspend fun insertBloodSugar(entity: BloodSugarEntity): Long = 0L
    suspend fun updateBloodSugar(entity: BloodSugarEntity) {}
    suspend fun deleteBloodSugar(id: Long, userId: Long) {}

    fun observeUserBloodPressure(userId: Long): Flow<List<BloodPressureEntity>> = kotlinx.coroutines.flow.flowOf(emptyList())
    suspend fun insertBloodPressure(entity: BloodPressureEntity): Long = 0L
    suspend fun updateBloodPressure(entity: BloodPressureEntity) {}
    suspend fun deleteBloodPressure(id: Long, userId: Long) {}

    fun observeUserWeightEntries(userId: Long): Flow<List<WeightEntryEntity>> = kotlinx.coroutines.flow.flowOf(emptyList())
    suspend fun insertWeightEntry(entity: WeightEntryEntity): Long = 0L
    suspend fun updateWeightEntry(entity: WeightEntryEntity) {}
    suspend fun deleteWeightEntry(id: Long, userId: Long) {}

    fun observeUserCalorieEntries(userId: Long): Flow<List<CalorieEntryEntity>> = kotlinx.coroutines.flow.flowOf(emptyList())
    suspend fun insertCalorieEntry(entity: CalorieEntryEntity): Long = 0L
    suspend fun updateCalorieEntry(entity: CalorieEntryEntity) {}
    suspend fun deleteCalorieEntry(id: Long, userId: Long) {}

    fun observeUserDailyTrackingPrefs(userId: Long): Flow<DailyTrackingPrefsEntity?> = kotlinx.coroutines.flow.flowOf(null)
    suspend fun getUserDailyTrackingPrefs(userId: Long): DailyTrackingPrefsEntity? = null
    suspend fun upsertUserDailyTrackingPrefs(prefs: DailyTrackingPrefsEntity) {}

    suspend fun deleteAllUserHealthData(userId: Long)
}

sealed interface AuthOutcome {
    data class Success(val user: UserEntity) : AuthOutcome
    data object PhoneNotRegistered : AuthOutcome
    data object WrongPassword : AuthOutcome
    data object ConnectionError : AuthOutcome
}

class LocalPharmacyRepository(
    private val productDao: ProductDao,
    private val orderDao: OrderDao,
    private val bookingDao: ServiceBookingDao,
    private val userDao: UserDao,
    private val imageCacheDao: ImageCacheDao,
    private val healthDao: HealthDao? = null
) : PharmacyRepository {

    override fun observeProducts(): Flow<List<ProductEntity>> = productDao.observeAllProducts()

    override fun observeLowStockProducts(): Flow<List<ProductEntity>> =
        productDao.observeLowStock(PharmacyConfig.LOW_STOCK_THRESHOLD)

    override fun observeAllOrders(): Flow<List<OrderEntity>> = orderDao.observeAllOrders()

    override fun observeCustomerOrders(customerId: Long): Flow<List<OrderEntity>> =
        orderDao.observeCustomerOrders(customerId)

    override fun observeAllBookings(): Flow<List<ServiceBookingEntity>> = bookingDao.observeAllBookings()

    override fun observeCustomerBookings(customerId: Long): Flow<List<ServiceBookingEntity>> =
        bookingDao.observeCustomerBookings(customerId)

    override fun observeUser(userId: Long): Flow<UserEntity?> = userDao.observeById(userId)

    override fun observeAllUsers(): Flow<List<UserEntity>> = userDao.observeAllUsers()

    override suspend fun getProductById(id: Long): ProductEntity? = productDao.findById(id)

    override suspend fun getUnsearchedMissingProducts(): List<ProductEntity> =
        productDao.findMissingUnsearchedProducts()

    override suspend fun saveProduct(product: ProductEntity): Long {
        return if (product.id == 0L) {
            productDao.insert(product)
        } else {
            productDao.update(product.copy(updatedAt = System.currentTimeMillis()))
            product.id
        }
    }

    override suspend fun deleteProduct(product: ProductEntity) {
        productDao.delete(product)
        imageCacheDao.deleteByProductId(product.id)
    }

    override suspend fun adjustStock(productId: Long, delta: Int) = productDao.adjustStock(productId, delta)

    override suspend fun importProducts(items: List<ProductEntity>, updateExisting: Boolean): ImportBatchResult =
        productDao.upsertImportedProducts(items, updateExisting)

    override suspend fun getExistingProductKeysAndBarcodes(): Pair<Set<String>, Set<String>> =
        productDao.getAllStableKeys().toHashSet() to productDao.getAllBarcodes().toHashSet()

    override suspend fun getExistingProductDedupKeys(): Set<String> {
        val all = productDao.getAllProductsSnapshot()
        val set = HashSet<String>(all.size * 2)
        for (p in all) {
            set.addAll(ProductCatalogCleaner.computeDedupKeys(p.nameEn, p.nameAr, p.strength))
        }
        return set
    }

    override suspend fun countProductsBySection(section: String): Int =
        productDao.countBySection(section)

    override suspend fun cleanAndDeduplicateCatalog(): ProductCleanupReport {
        val snapshot = productDao.getAllProductsSnapshot()
        val outcome = ProductCatalogCleaner.cleanAndDeduplicate(snapshot)
        if (outcome.idsToDelete.isNotEmpty()) {
            outcome.idsToDelete.chunked(200).forEach { chunk ->
                productDao.deleteByIds(chunk)
                chunk.forEach { imageCacheDao.deleteByProductId(it) }
            }
        }
        for (updated in outcome.productsToUpdate) {
            productDao.update(updated)
        }
        return outcome.report
    }

    override suspend fun placeOrder(order: OrderEntity, orderedItems: List<Pair<Long, Int>>): Long {
        val id = orderDao.insert(order)
        orderedItems.forEach { (productId, qty) ->
            productDao.recordSale(productId, qty)
        }
        return id
    }

    override suspend fun updateOrderStatus(orderId: Long, status: String) =
        orderDao.updateStatus(orderId, status)

    override suspend fun createBooking(booking: ServiceBookingEntity): Long = bookingDao.insert(booking)

    override suspend fun getBookingById(bookingId: Long): ServiceBookingEntity? = bookingDao.findById(bookingId)

    override suspend fun updateBooking(booking: ServiceBookingEntity) = bookingDao.update(booking)

    override suspend fun updateBookingStatus(bookingId: Long, status: String) =
        bookingDao.updateStatus(bookingId, status)

    override suspend fun markAllBookingsOwnerRead() = bookingDao.markAllOwnerRead()

    override suspend fun markCustomerBookingsRead(customerId: Long) = bookingDao.markCustomerRead(customerId)

    override suspend fun authenticate(
        identifier: String,
        password: String,
        expectedRole: String?
    ): UserEntity? {
        return (authenticateDetailed(identifier, password, expectedRole) as? AuthOutcome.Success)?.user
    }

    override suspend fun authenticateDetailed(
        identifier: String,
        password: String,
        expectedRole: String?
    ): AuthOutcome {
        return try {
            val cleanId = identifier.trim()
            val normalizedId = com.example.data.normalizeTeamOrCustomerPhone(cleanId)
            val normalizedPassword = com.example.data.normalizePasswordInput(password)
            val trimmedRawPassword = password.trim()

            var user = userDao.findByIdentifier(normalizedId)
                ?: userDao.findByIdentifier(cleanId)
            if (user == null) {
                com.example.data.seed.SampleDataSeeder.seedTeamMemberAccounts(userDao)
                user = userDao.findByIdentifier(normalizedId)
                    ?: userDao.findByIdentifier(cleanId)
            }
            if (user == null) {
                val allUsers = userDao.getAllUsersSnapshot()
                user = allUsers.firstOrNull {
                    com.example.data.normalizeTeamOrCustomerPhone(it.identifier).equals(normalizedId, ignoreCase = true)
                }
            }

            val resolvedUser = user ?: return AuthOutcome.PhoneNotRegistered
            val teamSeed = com.example.data.findTeamAccountSeedByPhone(normalizedId)

            val matchesStoredPassword = listOf(normalizedPassword, trimmedRawPassword, password)
                .distinct()
                .any { candidatePwd ->
                    when (resolvedUser.role) {
                        "member" -> com.example.util.SecurityUtils.verifyPassword(candidatePwd, resolvedUser.password)
                        "owner" -> com.example.util.SecurityUtils.verifyPassword(candidatePwd, resolvedUser.password) ||
                            resolvedUser.password == candidatePwd
                        else -> resolvedUser.password == candidatePwd ||
                            com.example.util.SecurityUtils.verifyPassword(candidatePwd, resolvedUser.password)
                    }
                }

            val matchesTeamInitialSeed = teamSeed != null &&
                listOf(normalizedPassword, trimmedRawPassword, password)
                    .distinct()
                    .any { candidatePwd ->
                        com.example.util.SecurityUtils.verifyPassword(candidatePwd, teamSeed.initialPasswordHash)
                    }

            if (!matchesStoredPassword && !matchesTeamInitialSeed) {
                return AuthOutcome.WrongPassword
            }

            var finalUser = resolvedUser
            val teamMember = teamSeed?.let { com.example.data.TEAM_MEMBERS.firstOrNull { m -> m.id == it.memberId } }
            val expectedGender = teamMember?.gender ?: if (resolvedUser.role == "owner" || normalizedId == com.example.data.normalizeTeamOrCustomerPhone(PharmacyConfig.OWNER_PHONE)) "male" else resolvedUser.gender

            if ((teamSeed != null && (!matchesStoredPassword && matchesTeamInitialSeed || resolvedUser.role != "member")) ||
                (resolvedUser.gender.isBlank() && expectedGender.isNotBlank())
            ) {
                val updatedUser = resolvedUser.copy(
                    name = resolvedUser.name.ifBlank { teamMember?.fullNameAr.orEmpty() },
                    identifier = normalizedId,
                    password = if (teamSeed != null && !matchesStoredPassword && matchesTeamInitialSeed) {
                        teamSeed.initialPasswordHash
                    } else {
                        resolvedUser.password
                    },
                    role = if (teamSeed != null) "member" else resolvedUser.role,
                    gender = resolvedUser.gender.ifBlank { expectedGender }
                )
                runCatching { userDao.update(updatedUser) }
                finalUser = updatedUser
            } else if (resolvedUser.identifier != normalizedId && !normalizedId.contains('@')) {
                val canonicalUser = resolvedUser.copy(identifier = normalizedId, gender = resolvedUser.gender.ifBlank { expectedGender })
                runCatching { userDao.update(canonicalUser) }
                finalUser = canonicalUser
            } else if (resolvedUser.gender.isBlank() && expectedGender.isNotBlank()) {
                val updatedUser = resolvedUser.copy(gender = expectedGender)
                runCatching { userDao.update(updatedUser) }
                finalUser = updatedUser
            }

            if (expectedRole != null && finalUser.role != expectedRole) {
                return AuthOutcome.WrongPassword
            }
            AuthOutcome.Success(finalUser)
        } catch (t: Throwable) {
            AuthOutcome.ConnectionError
        }
    }

    override suspend fun registerCustomer(
        name: String,
        identifier: String,
        password: String,
        gender: String,
        otherLanguageName: String
    ): Result<UserEntity> {
        val cleanId = identifier.trim()
        val normalizedId = com.example.data.normalizeTeamOrCustomerPhone(cleanId)
        val cleanPassword = com.example.data.normalizePasswordInput(password)
        val cleanGender = gender.trim().lowercase()
        if (normalizedId.isBlank() || name.isBlank() || cleanPassword.length < 4 || (cleanGender != "male" && cleanGender != "female")) {
            return Result.failure(IllegalArgumentException("Please fill all fields and select gender."))
        }
        val ownerNormalized = com.example.data.normalizeTeamOrCustomerPhone(PharmacyConfig.OWNER_PHONE)
        if (cleanId == PharmacyConfig.OWNER_PHONE || normalizedId == ownerNormalized || cleanId.equals("owner@dawak.com", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("This phone number is reserved for the pharmacist."))
        }
        com.example.data.seed.SampleDataSeeder.seedTeamMemberAccounts(userDao)
        if (userDao.findByIdentifier(cleanId) != null || userDao.findByIdentifier(normalizedId) != null) {
            return Result.failure(IllegalStateException("Account already exists, please log in."))
        }
        val cleanName = name.trim()
        val (resolvedAr, resolvedEn) = com.example.data.resolveLocalizedNamePair(cleanName, otherLanguageName)
        val entity = UserEntity(
            name = cleanName,
            nameAr = resolvedAr,
            nameEn = resolvedEn,
            identifier = normalizedId,
            password = com.example.util.SecurityUtils.hashPassword(cleanPassword),
            role = "customer",
            gender = cleanGender
        )
        val id = userDao.insert(entity)
        return Result.success(entity.copy(id = id))
    }

    override suspend fun updateUserPassword(userId: Long, newPassword: String): Result<Unit> {
        val cleanNewPassword = com.example.data.normalizePasswordInput(newPassword)
        if (cleanNewPassword.length < 4) {
            return Result.failure(IllegalArgumentException("TOO_SHORT"))
        }
        val user = userDao.findById(userId) ?: return Result.failure(IllegalStateException("USER_NOT_FOUND"))
        val newHash = com.example.util.SecurityUtils.hashPassword(cleanNewPassword)
        if (newHash == user.password) {
            return Result.failure(IllegalArgumentException("SAME_AS_CURRENT"))
        }
        userDao.update(user.copy(password = newHash))
        return Result.success(Unit)
    }

    override suspend fun updateSavedAddresses(userId: Long, addresses: List<String>) {
        val user = userDao.findById(userId) ?: return
        userDao.update(user.copy(savedAddresses = addresses.filter { it.isNotBlank() }.joinToString("\n")))
    }

    override suspend fun updateUserGender(userId: Long, gender: String) {
        val user = userDao.findById(userId) ?: return
        val cleanGender = gender.trim().lowercase().takeIf { it == "male" || it == "female" } ?: user.gender
        userDao.update(user.copy(gender = cleanGender))
    }

    override suspend fun updateUserProfile(
        userId: Long,
        name: String,
        addresses: List<String>,
        gender: String,
        otherLanguageName: String?
    ) {
        val user = userDao.findById(userId) ?: return
        val cleanName = name.trim().ifBlank { user.name }
        val (resolvedAr, resolvedEn) = if (otherLanguageName != null) {
            com.example.data.resolveLocalizedNamePair(cleanName, otherLanguageName)
        } else {
            val isPrimaryAr = com.example.data.containsArabicScript(cleanName)
            if (isPrimaryAr) {
                cleanName to user.nameEn
            } else {
                user.nameAr to cleanName
            }
        }
        val cleanAddresses = addresses.map { it.trim() }.filter { it.isNotBlank() }
        val cleanGender = gender.trim().lowercase().takeIf { it == "male" || it == "female" } ?: user.gender
        userDao.update(
            user.copy(
                name = cleanName,
                nameAr = resolvedAr,
                nameEn = resolvedEn,
                savedAddresses = cleanAddresses.joinToString("\n"),
                gender = cleanGender
            )
        )
    }

    override suspend fun saveProfilePhoto(userId: Long, photoPath: String) {
        val user = userDao.findById(userId) ?: return
        userDao.update(
            user.copy(
                profilePhotoPath = photoPath,
                activeAvatarType = com.example.data.local.AvatarSourceType.PHOTO
            )
        )
    }

    override suspend fun deleteProfilePhoto(userId: Long): String {
        val user = userDao.findById(userId) ?: return ""
        val oldPath = user.profilePhotoPath
        val nextType = if (user.avatarId.isNotBlank()) {
            com.example.data.local.AvatarSourceType.AVATAR
        } else {
            com.example.data.local.AvatarSourceType.DEFAULT
        }
        userDao.update(
            user.copy(
                profilePhotoPath = "",
                activeAvatarType = nextType
            )
        )
        return oldPath
    }

    override suspend fun saveSelectedAvatar(userId: Long, avatarId: String) {
        val user = userDao.findById(userId) ?: return
        // Preserves user.profilePhotoPath so personal photo is never deleted when switching to an avatar
        userDao.update(
            user.copy(
                avatarId = avatarId,
                activeAvatarType = if (avatarId.isBlank()) {
                    com.example.data.local.AvatarSourceType.DEFAULT
                } else {
                    com.example.data.local.AvatarSourceType.AVATAR
                }
            )
        )
    }

    override suspend fun restoreDefaultAvatar(userId: Long) {
        val user = userDao.findById(userId) ?: return
        // Resets active display to default avatar while preserving personal photo only if user hasn't deleted it,
        // or clearing avatarId back to default cleanly.
        userDao.update(
            user.copy(
                avatarId = "",
                activeAvatarType = com.example.data.local.AvatarSourceType.DEFAULT
            )
        )
    }

    override suspend fun switchActiveAvatarSource(userId: Long, sourceType: String) {
        val user = userDao.findById(userId) ?: return
        val resolved = when (sourceType) {
            com.example.data.local.AvatarSourceType.PHOTO ->
                if (user.profilePhotoPath.isNotBlank()) com.example.data.local.AvatarSourceType.PHOTO
                else user.activeAvatarType
            com.example.data.local.AvatarSourceType.AVATAR ->
                if (user.avatarId.isNotBlank()) com.example.data.local.AvatarSourceType.AVATAR
                else com.example.data.local.AvatarSourceType.DEFAULT
            else -> com.example.data.local.AvatarSourceType.DEFAULT
        }
        userDao.update(user.copy(activeAvatarType = resolved))
    }

    override suspend fun getCachedImageByProductId(productId: Long): ImageCacheEntity? =
        imageCacheDao.getByProductId(productId)

    override suspend fun putCachedImage(entry: ImageCacheEntity) =
        imageCacheDao.put(entry)

    override suspend fun deleteCachedImage(productId: Long) =
        imageCacheDao.deleteByProductId(productId)

    override fun observeUserMedications(userId: Long): Flow<List<MedicationEntity>> =
        healthDao?.observeMedications(userId) ?: kotlinx.coroutines.flow.flowOf(emptyList())

    override fun observeUserDoseLogsInRange(
        userId: Long,
        startDate: String,
        endDate: String
    ): Flow<List<DoseLogEntity>> =
        healthDao?.observeDoseLogsInRange(userId, startDate, endDate) ?: kotlinx.coroutines.flow.flowOf(emptyList())

    override fun observeMedicationDoseLogs(userId: Long, medicationId: Long): Flow<List<DoseLogEntity>> =
        healthDao?.observeDoseLogsForMedication(userId, medicationId) ?: kotlinx.coroutines.flow.flowOf(emptyList())

    override fun observeUserHealthProfile(userId: Long): Flow<HealthProfileEntity?> =
        healthDao?.observeHealthProfile(userId) ?: kotlinx.coroutines.flow.flowOf(null)

    override fun observeUserHealthSettings(userId: Long): Flow<HealthSettingsEntity?> =
        healthDao?.observeHealthSettings(userId) ?: kotlinx.coroutines.flow.flowOf(null)

    override suspend fun getUserMedicationsSnapshot(userId: Long): List<MedicationEntity> =
        healthDao?.getMedicationsSnapshot(userId) ?: emptyList()

    override suspend fun getUserMedicationById(id: Long, userId: Long): MedicationEntity? =
        healthDao?.getMedicationById(id, userId)

    override suspend fun saveUserMedication(entity: MedicationEntity): Long {
        val dao = healthDao ?: return 0L
        return if (entity.id == 0L) {
            dao.insertMedication(entity)
        } else {
            val existing = dao.getMedicationById(entity.id, entity.userId)
                ?: throw SecurityException("Unauthorized medication access for user ${entity.userId}")
            val updated = entity.copy(id = existing.id, updatedAt = System.currentTimeMillis())
            dao.updateMedication(updated)
            updated.id
        }
    }

    override suspend fun deleteUserMedication(id: Long, userId: Long) {
        val dao = healthDao ?: return
        dao.deleteAllLogsForMedication(id, userId)
        dao.deleteMedicationById(id, userId)
    }

    override suspend fun getUserDoseLogsSnapshot(userId: Long): List<DoseLogEntity> =
        healthDao?.getDoseLogsSnapshot(userId) ?: emptyList()

    override suspend fun getUserDoseLogById(id: Long, userId: Long): DoseLogEntity? =
        healthDao?.getDoseLogById(id, userId)

    override suspend fun findUserDoseLogBySlot(
        userId: Long,
        medicationId: Long,
        date: String,
        time: String
    ): DoseLogEntity? = healthDao?.findDoseLogBySlot(userId, medicationId, date, time)

    override suspend fun insertMissingDoseLogs(logs: List<DoseLogEntity>) {
        if (logs.isNotEmpty()) {
            healthDao?.insertDoseLogsIgnoreConflict(logs)
        }
    }

    override suspend fun upsertDoseLog(log: DoseLogEntity): Long =
        healthDao?.upsertDoseLog(log) ?: 0L

    override suspend fun updateDoseLog(log: DoseLogEntity) {
        val dao = healthDao ?: return
        val existing = dao.getDoseLogById(log.id, log.userId)
            ?: throw SecurityException("Unauthorized dose log access for user ${log.userId}")
        dao.updateDoseLog(log.copy(id = existing.id, userId = existing.userId))
    }

    override suspend fun deletePendingLogsForMedication(medicationId: Long, userId: Long) {
        healthDao?.deletePendingLogsForMedication(medicationId, userId)
    }

    override suspend fun getUserHealthProfile(userId: Long): HealthProfileEntity? =
        healthDao?.getHealthProfile(userId)

    override suspend fun upsertUserHealthProfile(profile: HealthProfileEntity) {
        healthDao?.upsertHealthProfile(profile)
    }

    override suspend fun getUserHealthSettings(userId: Long): HealthSettingsEntity? =
        healthDao?.getHealthSettings(userId)

    override suspend fun upsertUserHealthSettings(settings: HealthSettingsEntity) {
        healthDao?.upsertHealthSettings(settings)
    }

    override fun observeUserBloodSugar(userId: Long): Flow<List<BloodSugarEntity>> =
        healthDao?.observeBloodSugar(userId) ?: kotlinx.coroutines.flow.flowOf(emptyList())

    override suspend fun insertBloodSugar(entity: BloodSugarEntity): Long =
        healthDao?.insertBloodSugar(entity) ?: 0L

    override suspend fun updateBloodSugar(entity: BloodSugarEntity) {
        val dao = healthDao ?: return
        val existing = dao.getBloodSugarById(entity.id, entity.userId)
            ?: throw SecurityException("Unauthorized blood sugar access for user ${entity.userId}")
        dao.updateBloodSugar(entity.copy(id = existing.id, userId = existing.userId))
    }

    override suspend fun deleteBloodSugar(id: Long, userId: Long) {
        healthDao?.deleteBloodSugarById(id, userId)
    }

    override fun observeUserBloodPressure(userId: Long): Flow<List<BloodPressureEntity>> =
        healthDao?.observeBloodPressure(userId) ?: kotlinx.coroutines.flow.flowOf(emptyList())

    override suspend fun insertBloodPressure(entity: BloodPressureEntity): Long =
        healthDao?.insertBloodPressure(entity) ?: 0L

    override suspend fun updateBloodPressure(entity: BloodPressureEntity) {
        val dao = healthDao ?: return
        val existing = dao.getBloodPressureById(entity.id, entity.userId)
            ?: throw SecurityException("Unauthorized blood pressure access for user ${entity.userId}")
        dao.updateBloodPressure(entity.copy(id = existing.id, userId = existing.userId))
    }

    override suspend fun deleteBloodPressure(id: Long, userId: Long) {
        healthDao?.deleteBloodPressureById(id, userId)
    }

    override fun observeUserWeightEntries(userId: Long): Flow<List<WeightEntryEntity>> =
        healthDao?.observeWeightEntries(userId) ?: kotlinx.coroutines.flow.flowOf(emptyList())

    override suspend fun insertWeightEntry(entity: WeightEntryEntity): Long =
        healthDao?.insertWeightEntry(entity) ?: 0L

    override suspend fun updateWeightEntry(entity: WeightEntryEntity) {
        val dao = healthDao ?: return
        val existing = dao.getWeightEntryById(entity.id, entity.userId)
            ?: throw SecurityException("Unauthorized weight entry access for user ${entity.userId}")
        dao.updateWeightEntry(entity.copy(id = existing.id, userId = existing.userId))
    }

    override suspend fun deleteWeightEntry(id: Long, userId: Long) {
        healthDao?.deleteWeightEntryById(id, userId)
    }

    override fun observeUserCalorieEntries(userId: Long): Flow<List<CalorieEntryEntity>> =
        healthDao?.observeCalorieEntries(userId) ?: kotlinx.coroutines.flow.flowOf(emptyList())

    override suspend fun insertCalorieEntry(entity: CalorieEntryEntity): Long =
        healthDao?.insertCalorieEntry(entity) ?: 0L

    override suspend fun updateCalorieEntry(entity: CalorieEntryEntity) {
        val dao = healthDao ?: return
        val existing = dao.getCalorieEntryById(entity.id, entity.userId)
            ?: throw SecurityException("Unauthorized calorie entry access for user ${entity.userId}")
        dao.updateCalorieEntry(entity.copy(id = existing.id, userId = existing.userId))
    }

    override suspend fun deleteCalorieEntry(id: Long, userId: Long) {
        healthDao?.deleteCalorieEntryById(id, userId)
    }

    override fun observeUserDailyTrackingPrefs(userId: Long): Flow<DailyTrackingPrefsEntity?> =
        healthDao?.observeDailyTrackingPrefs(userId) ?: kotlinx.coroutines.flow.flowOf(null)

    override suspend fun getUserDailyTrackingPrefs(userId: Long): DailyTrackingPrefsEntity? =
        healthDao?.getDailyTrackingPrefs(userId)

    override suspend fun upsertUserDailyTrackingPrefs(prefs: DailyTrackingPrefsEntity) {
        healthDao?.upsertDailyTrackingPrefs(prefs)
    }

    override suspend fun deleteAllUserHealthData(userId: Long) {
        healthDao?.deleteAllHealthData(userId)
    }
}
