package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ProductImageResolver
import com.example.ai.buildProductImageQuery
import com.example.config.PharmacyConfig
import com.example.data.local.AvatarSourceType
import com.example.data.local.BookingStatus
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.data.local.HealthProfileEntity
import com.example.data.local.HealthSettingsEntity
import com.example.data.local.ImageCacheEntity
import com.example.data.local.ImageStatus
import com.example.data.local.MedFrequency
import com.example.data.local.MedStatus
import com.example.data.local.MedicationEntity
import com.example.data.local.OrderEntity
import com.example.data.local.PharmacyDatabase
import com.example.data.local.ProductEntity
import com.example.data.local.ServiceBookingEntity
import com.example.data.local.UserEntity
import com.example.data.local.BloodSugarEntity
import com.example.data.local.BloodPressureEntity
import com.example.data.local.CalorieEntryEntity
import com.example.data.local.DailyTrackingPrefsEntity
import com.example.data.local.WeightEntryEntity
import com.example.data.preferences.CartEntryPref
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.WellnessNotificationSettings
import com.example.data.prescriptions.PrescriptionFileTooLargeException
import com.example.data.prescriptions.PrescriptionItem
import com.example.data.prescriptions.PrescriptionStatus
import com.example.data.prescriptions.PrescriptionsRepository
import com.example.data.favorites.FavoriteMedicineItem
import com.example.data.favorites.FavoriteMedicinesRepository
import com.example.data.orders.FirestoreOrderItem
import com.example.data.orders.OrderCloudStatus
import com.example.data.orders.OrderFulfillment
import com.example.data.orders.OrdersRepository
import com.example.data.promotions.PromotionItem
import com.example.data.promotions.PromotionsRepository
import com.example.data.repository.LocalPharmacyRepository
import com.example.data.repository.PharmacyRepository
import com.example.data.seed.SampleDataSeeder
import com.example.data.supabase.SupabaseCatalogRepository
import com.example.util.authStateFlow
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.example.i18n.AppStrings
import com.example.importer.BulkMedicinesImportState
import com.example.ui.screens.ProductDetailUiState
import com.example.importer.ImportField
import com.example.importer.MappedPreviewRow
import com.example.importer.ParsedSpreadsheet
import com.example.importer.SpreadsheetParser
import com.example.notifications.HealthTipLibrary
import com.example.notifications.HealthWellnessScheduler
import com.example.notifications.MedAlarmScheduler
import com.example.notifications.NotificationHelper
import com.example.ui.components.CatalogFilterState
import com.example.ui.components.CatalogSortOption
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.ThemeMode
import com.example.util.BookingDateTimeUtils
import com.example.util.BookingValidationError
import com.example.util.DoseSchedulerEngine
import com.example.util.PhotoSaveResult
import com.example.util.ProductCatalogCleaner
import com.example.util.ProductCleanupReport
import com.example.util.ProfilePhotoStorage
import com.example.util.RefillStatusInfo
import com.example.util.SearchNormalizer
import com.example.util.TodayAdherenceSummary
import com.example.util.WeeklyAdherenceSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val TAG = "PharmacyViewModel"

@Immutable
data class CatalogSectionPageState(
    val items: List<ProductEntity> = emptyList(),
    val totalCount: Int = 0,
    val isLoadingInitial: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val errorAr: String? = null,
    val isFromCache: Boolean = false,
    val nextOffset: Int = 0
)

@Immutable
data class CareScrollPosition(
    val index: Int = 0,
    val offset: Int = 0
)

@Immutable
data class PrescriptionUploadUiState(
    val isSubmitting: Boolean = false,
    val progress: Float = 0f,
    val errorMessage: String? = null,
    val isFileTooLarge: Boolean = false
)

@Immutable
data class CartItemUi(
    val product: ProductEntity,
    val quantity: Int
)

enum class ImportPreviewFilter {
    ALL,
    NEW_ONLY,
    DUPLICATES_ONLY,
    INVALID_ONLY
}

@Immutable
data class LoadedImportFile(
    val fileName: String,
    val sheetNames: List<String> = emptyList(),
    val headers: List<String> = emptyList(),
    val rawRows: List<List<String>> = emptyList(),
    val mapping: Map<Int, ImportField> = emptyMap(),
    val mappedRows: List<MappedPreviewRow> = emptyList(),
    val newCount: Int = 0,
    val duplicateOrExistingCount: Int = 0,
    val invalidCount: Int = 0
)

@Immutable
data class FailedImportRow(
    val rowIndex: Int,
    val name: String,
    val reasonAr: String
)

@Immutable
data class ExcelImportState(
    val files: List<LoadedImportFile> = emptyList(),
    val selectedFileIndex: Int = 0,
    val previewFilter: ImportPreviewFilter = ImportPreviewFilter.ALL,
    val existingKeysInDb: Set<String> = emptySet(),
    val existingBarcodesInDb: Set<String> = emptySet(),
    val existingDedupKeysInDb: Set<String> = emptySet(),
    val updateExisting: Boolean = true,
    val isParsing: Boolean = false,
    val isImporting: Boolean = false,
    val processedRows: Int = 0,
    val totalToImport: Int = 0,
    val currentBatch: Int = 0,
    val totalBatches: Int = 0,
    val failedBatchIndex: Int? = null,
    val pendingBatches: List<List<ProductEntity>> = emptyList(),
    val importedAdded: Int = 0,
    val importedUpdated: Int = 0,
    val importedSkipped: Int = 0,
    val medicineDbCount: Int = 0,
    val skincareDbCount: Int = 0,
    val lastImportSummary: String? = null,
    val error: String? = null
) {
    val activeFile: LoadedImportFile?
        get() = files.getOrNull(selectedFileIndex.coerceIn(0, (files.size - 1).coerceAtLeast(0)))

    val totalParsedRows: Int get() = files.sumOf { it.mappedRows.size }
    val validCount: Int get() = files.sumOf { it.newCount + it.duplicateOrExistingCount }
    val newCount: Int get() = files.sumOf { it.newCount }
    val duplicateOrExistingCount: Int get() = files.sumOf { it.duplicateOrExistingCount }
    val invalidCount: Int get() = files.sumOf { it.invalidCount }
    val failedRows: List<FailedImportRow>
        get() = files.flatMap { file ->
            file.mappedRows.filter { !it.isValid }.map {
                FailedImportRow(
                    rowIndex = it.rowIndex,
                    name = it.rawName.ifBlank { "—" },
                    reasonAr = it.errorReasonAr.ifBlank { "خطأ غير معروف" }
                )
            }
        }
}

@Immutable
data class ProductImageBatchState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val processed: Int = 0,
    val totalTargets: Int = 0,
    val currentProductName: String = "",
    val searchingSingleId: Long? = null,
    val errorMessage: String? = null
)

@Immutable
data class MyHealthUiState(
    val userId: Long? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val medications: List<MedicationEntity> = emptyList(),
    val doseLogs: List<DoseLogEntity> = emptyList(),
    val healthProfile: HealthProfileEntity? = null,
    val healthSettings: HealthSettingsEntity? = null,
    val todaySummary: TodayAdherenceSummary = TodayAdherenceSummary(0, 0, 0, null, null, 0f),
    val weeklyAdherence: WeeklyAdherenceSummary = WeeklyAdherenceSummary(0, emptyList()),
    val refillInfos: List<RefillStatusInfo> = emptyList(),
    val lowStockCount: Int = 0,
    val activeCount: Int = 0,
    val dueOrOverdueCount: Int = 0
)

@Immutable
data class DailyTrackingUiState(
    val userId: Long? = null,
    val bloodSugarReadings: List<BloodSugarEntity> = emptyList(),
    val bloodPressureReadings: List<BloodPressureEntity> = emptyList(),
    val weightEntries: List<WeightEntryEntity> = emptyList(),
    val calorieEntries: List<CalorieEntryEntity> = emptyList(),
    val prefs: DailyTrackingPrefsEntity? = null
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PharmacyViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferences(application)
    private val db = PharmacyDatabase.getInstance(application)
    private val repository: PharmacyRepository = LocalPharmacyRepository(
        productDao = db.productDao(),
        orderDao = db.orderDao(),
        bookingDao = db.bookingDao(),
        userDao = db.userDao(),
        imageCacheDao = db.imageCacheDao(),
        healthDao = db.healthDao()
    )
    private val productImageResolver = ProductImageResolver(repository)
    private val firestoreInstance: FirebaseFirestore? = runCatching {
        val dbId = application.getString(com.example.R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }.getOrNull()

    private val promotionsRepository: PromotionsRepository = PromotionsRepository(
        context = application,
        firestore = firestoreInstance
    )
    private val prescriptionsRepository: PrescriptionsRepository = PrescriptionsRepository(
        context = application,
        firestore = firestoreInstance
    )
    private val favoritesRepository: FavoriteMedicinesRepository = FavoriteMedicinesRepository(
        context = application,
        firestore = firestoreInstance
    )
    private val ordersRepository: OrdersRepository = OrdersRepository(
        context = application,
        firestore = firestoreInstance
    )

    val firestoreAllOrders: StateFlow<List<FirestoreOrderItem>> = ordersRepository.allOrders
    val firestoreCustomerOrders: StateFlow<List<FirestoreOrderItem>> = ordersRepository.customerOrders
    val hasMorePharmacistOrders: StateFlow<Boolean> = ordersRepository.hasMorePharmacistOrders
    val pendingPharmacistOrderCount: StateFlow<Int> = ordersRepository.allOrders
        .map { list -> list.count { !OrderCloudStatus.isTerminal(it.status) && !OrdersRepository.isTestOrderRecord(it) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun loadMorePharmacistOrders() {
        ordersRepository.loadMorePharmacistOrders()
    }

    private val _isPlacingOrder = MutableStateFlow(false)
    val isPlacingOrder: StateFlow<Boolean> = _isPlacingOrder.asStateFlow()

    private val _updatingOrderIds = MutableStateFlow<Set<String>>(emptySet())
    val updatingOrderIds: StateFlow<Set<String>> = _updatingOrderIds.asStateFlow()

    private val _firebaseUid = MutableStateFlow(Firebase.auth.currentUser?.uid)
    val firebaseUid: StateFlow<String?> = _firebaseUid.asStateFlow()

    private val _favoriteMedicines = MutableStateFlow<List<FavoriteMedicineItem>>(emptyList())
    val favoriteMedicines: StateFlow<List<FavoriteMedicineItem>> = _favoriteMedicines.asStateFlow()

    val favoriteProductIds: StateFlow<Set<Long>> = _favoriteMedicines
        .map { list -> list.mapTo(HashSet(list.size)) { it.productId } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val _favoritesLoading = MutableStateFlow(false)
    val favoritesLoading: StateFlow<Boolean> = _favoritesLoading.asStateFlow()

    private var favoritesObserverJob: Job? = null
    private var activeFavoritesOwnerKey: String? = null
    private var favoritesChatSessionReady: Boolean = false

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val cachedFavorites = runCatching { favoritesRepository.loadLocalFavorites() }.getOrDefault(emptyList())
            if (cachedFavorites.isNotEmpty() && _favoriteMedicines.value.isEmpty()) {
                _favoriteMedicines.value = cachedFavorites
            }
        }
        startFavoritesAuthSync()
    }

    val promotions: StateFlow<List<PromotionItem>> = promotionsRepository.promotions
    val activePromotions: StateFlow<List<PromotionItem>> = promotionsRepository.promotions
        .map { list -> list.filter { it.active }.sortedBy { it.order } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, promotionsRepository.promotions.value.filter { it.active }.sortedBy { it.order })

    val allPrescriptions: StateFlow<List<PrescriptionItem>> = prescriptionsRepository.allPrescriptions
    val hasMorePharmacistPrescriptions: StateFlow<Boolean> = prescriptionsRepository.hasMorePharmacistPrescriptions
    val newPrescriptionCount: StateFlow<Int> = prescriptionsRepository.allPrescriptions
        .map { list -> list.count { it.status == PrescriptionStatus.NEW } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun loadMorePharmacistPrescriptions() {
        prescriptionsRepository.loadMorePharmacistPrescriptions()
    }

    private val _prescriptionUploadState = MutableStateFlow(PrescriptionUploadUiState())
    val prescriptionUploadState: StateFlow<PrescriptionUploadUiState> = _prescriptionUploadState.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val language: StateFlow<AppLanguage> = prefs.language
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppLanguage.AR)

    val wellnessNotificationSettings: StateFlow<WellnessNotificationSettings> = prefs.wellnessNotificationSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, WellnessNotificationSettings())

    val seniorModeEnabled: StateFlow<Boolean> = prefs.seniorModeEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val visualQualityMode: StateFlow<com.example.ui.perf.VisualQualityMode> = prefs.visualQualityMode
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            com.example.ui.perf.DawakPerformanceManager.selectedMode
        )

    val batteryOptPromptShown: StateFlow<Boolean> = prefs.batteryOptPromptShown
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setVisualQualityMode(mode: com.example.ui.perf.VisualQualityMode) {
        // Apply immediately without restarting, and persist in both SharedPreferences & DataStore
        com.example.ui.perf.DawakPerformanceManager.setVisualQualityMode(getApplication(), mode)
        viewModelScope.launch {
            prefs.setVisualQualityMode(mode)
        }
    }

    fun markBatteryOptPromptShown() {
        viewModelScope.launch {
            prefs.markBatteryOptPromptShown()
        }
    }

    private val _backgroundEffectsEnabled = MutableStateFlow(true)
    val backgroundEffectsEnabled: StateFlow<Boolean> = _backgroundEffectsEnabled.asStateFlow()

    fun toggleBackgroundEffects(enabled: Boolean) {
        _backgroundEffectsEnabled.value = enabled
    }

    fun setSeniorModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setSeniorModeEnabled(enabled)
        }
    }

    fun setDailyTipEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.setDailyTipEnabled(enabled)
            val current = prefs.wellnessNotificationSettings.first()
            if (enabled) {
                HealthWellnessScheduler.scheduleDailyTip(getApplication(), current.dailyTipHour, current.dailyTipMinute)
            } else {
                HealthWellnessScheduler.cancelDailyTip(getApplication())
            }
        }
    }

    fun setDailyTipTime(hour: Int, minute: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.setDailyTipTime(hour, minute)
            val current = prefs.wellnessNotificationSettings.first()
            if (current.dailyTipEnabled) {
                HealthWellnessScheduler.scheduleDailyTip(getApplication(), current.dailyTipHour, current.dailyTipMinute)
            }
        }
    }

    fun setWaterReminderEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.setWaterReminderEnabled(enabled)
            val current = prefs.wellnessNotificationSettings.first()
            if (enabled) {
                if (current.waterCustomTimes.size == 3) {
                    HealthWellnessScheduler.scheduleWaterReminderSlots(getApplication(), current.waterCustomTimes)
                } else {
                    HealthWellnessScheduler.scheduleWaterReminder(getApplication(), current.waterStartHour, current.waterEndHour)
                }
            } else {
                HealthWellnessScheduler.cancelWaterReminder(getApplication())
            }
        }
    }

    fun setWaterWindowHours(startHour: Int, endHour: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val (safeStart, safeEnd) = HealthTipLibrary.sanitizeWaterWindow(startHour, endHour)
            prefs.setWaterWindowHours(safeStart, safeEnd)
            val current = prefs.wellnessNotificationSettings.first()
            if (current.waterReminderEnabled) {
                HealthWellnessScheduler.scheduleWaterReminder(getApplication(), safeStart, safeEnd)
            }
        }
    }

    fun setMedicationRemindersFromDrawer(enabled: Boolean) {
        val uid = currentUser.value?.id
        if (uid != null) {
            updateHealthSettings { it.copy(remindersEnabled = enabled) }
        } else {
            if (!enabled) {
                MedAlarmScheduler.cancelAllScheduledReminders(getApplication())
            } else {
                showToast(AppStrings.get(language.value).notifMedLoginRequired)
            }
        }
    }

    val currentUser: StateFlow<UserEntity?> = prefs.currentUserId
        .flatMapLatest { id -> if (id != null) repository.observeUser(id) else flowOf(null) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val allUsers: StateFlow<List<UserEntity>> = repository.observeAllUsers()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val usersById: StateFlow<Map<Long, UserEntity>> = allUsers
        .map { users -> users.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val ownerUser: StateFlow<UserEntity?> = allUsers
        .map { users -> users.firstOrNull { it.role == "owner" } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    internal val supabaseCatalogRepository = SupabaseCatalogRepository(application)

    private val _cachedSupabaseProductsById = MutableStateFlow<Map<Long, ProductEntity>>(emptyMap())

    val allProducts: StateFlow<List<ProductEntity>> = _cachedSupabaseProductsById
        .map { map -> map.values.toList() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val lowStockProducts: StateFlow<List<ProductEntity>> = allProducts
        .map { list -> list.filter { it.stock <= 0 } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOrders: StateFlow<List<OrderEntity>> = repository.observeAllOrders()
        .map { list ->
            list.map { order ->
                val isPickup = order.notes.contains("fulfillment:pickup", ignoreCase = true)
                val normalizedStatus = when (order.status.trim().lowercase()) {
                    "delivered", "completed", "cancelled", "canceled" -> OrderCloudStatus.DELIVERED
                    OrderCloudStatus.READY_FOR_PICKUP -> OrderCloudStatus.READY_FOR_PICKUP
                    OrderCloudStatus.ON_THE_WAY -> OrderCloudStatus.ON_THE_WAY
                    else -> if (isPickup) OrderCloudStatus.READY_FOR_PICKUP else OrderCloudStatus.ON_THE_WAY
                }
                if (normalizedStatus != order.status) order.copy(status = normalizedStatus) else order
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _guestOrderIds = MutableStateFlow<Set<Long>>(emptySet())

    val customerOrders: StateFlow<List<OrderEntity>> =
        combine(currentUser, allOrders, _guestOrderIds) { user, orders, guestIds ->
            when {
                user == null -> orders.filter { it.id in guestIds }
                user.role == "owner" -> orders.filter {
                    it.customerId == user.id || (user.identifier.isNotBlank() && it.phone == user.identifier)
                }
                else -> orders.filter {
                    it.customerId == user.id || (user.identifier.isNotBlank() && it.phone == user.identifier)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _guestBookingIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _lastSubmittedBooking = MutableStateFlow<ServiceBookingEntity?>(null)
    val lastSubmittedBooking: StateFlow<ServiceBookingEntity?> = _lastSubmittedBooking.asStateFlow()

    val allBookings: StateFlow<List<ServiceBookingEntity>> = repository.observeAllBookings()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customerBookings: StateFlow<List<ServiceBookingEntity>> =
        combine(currentUser, allBookings, _guestBookingIds) { user, bookings, guestIds ->
            when {
                user == null -> bookings.filter { it.id in guestIds }
                user.role == "owner" -> emptyList()
                else -> bookings.filter {
                    it.customerId == user.id || (user.identifier.isNotBlank() && it.phone == user.identifier)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pendingOwnerBookingCount: StateFlow<Int> =
        combine(currentUser, allBookings) { user, bookings ->
            if (user?.role != "owner") 0
            else bookings.count {
                BookingStatus.normalize(it.status) == BookingStatus.PENDING || it.ownerUnread
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val unreadCustomerBookingCount: StateFlow<Int> =
        combine(currentUser, customerBookings) { user, bookings ->
            if (user == null || user.role == "owner") 0
            else bookings.count { it.customerUnread }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val cartItems: StateFlow<List<CartItemUi>> = combine(
        prefs.cartItems,
        _cachedSupabaseProductsById
    ) { entries, cachedMap ->
        entries.mapNotNull { entry ->
            val snapshotProduct = entry.toProductEntity().takeIf {
                it.nameAr.isNotBlank() || it.nameEn.isNotBlank()
            }
            val latestProduct = cachedMap[entry.productId] ?: snapshotProduct
            latestProduct?.let { CartItemUi(it, entry.quantity) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _bulkImportState = MutableStateFlow(BulkMedicinesImportState())
    val bulkImportState: StateFlow<BulkMedicinesImportState> = _bulkImportState.asStateFlow()

    private val _medicineCatalogState = MutableStateFlow(CatalogSectionPageState())
    val medicineCatalogState: StateFlow<CatalogSectionPageState> = _medicineCatalogState.asStateFlow()

    private val _selectedCareCategory = MutableStateFlow<String?>(null)
    val selectedCareCategory: StateFlow<String?> = _selectedCareCategory.asStateFlow()

    private val _careCategoryCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val careCategoryCounts: StateFlow<Map<String, Int>> = _careCategoryCounts.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val cachedCounts = buildMap {
                for (sub in listOf("hair", "skin", "body")) {
                    supabaseCatalogRepository.getCachedSubcategoryCount(sub)?.let { put(sub, it) }
                }
            }
            if (cachedCounts.isNotEmpty()) {
                _careCategoryCounts.update { current -> cachedCounts + current }
            }
        }
    }

    private val _careCategoryCatalogStates = MutableStateFlow<Map<String, CatalogSectionPageState>>(
        mapOf(
            "hair" to CatalogSectionPageState(isLoadingInitial = false),
            "skin" to CatalogSectionPageState(isLoadingInitial = false),
            "body" to CatalogSectionPageState(isLoadingInitial = false)
        )
    )
    val careCategoryCatalogStates: StateFlow<Map<String, CatalogSectionPageState>> =
        _careCategoryCatalogStates.asStateFlow()

    private val _careScrollPositions = MutableStateFlow<Map<String, CareScrollPosition>>(emptyMap())
    val careScrollPositions: StateFlow<Map<String, CareScrollPosition>> = _careScrollPositions.asStateFlow()

    private val _homeSearchResults = MutableStateFlow<List<ProductEntity>>(emptyList())
    val homeSearchResults: StateFlow<List<ProductEntity>> = _homeSearchResults.asStateFlow()

    private val _isHomeSearchLoading = MutableStateFlow(false)
    val isHomeSearchLoading: StateFlow<Boolean> = _isHomeSearchLoading.asStateFlow()

    val medicinesPaginatedItems: StateFlow<List<ProductEntity>> = _medicineCatalogState
        .map { it.items }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val medicinesSearchResults: StateFlow<List<ProductEntity>> = _medicineCatalogState
        .map { it.items }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val isMedicinesPageLoading: StateFlow<Boolean> = _medicineCatalogState
        .map { it.isLoadingInitial }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val isLoadingMoreMedicines: StateFlow<Boolean> = _medicineCatalogState
        .map { it.isLoadingMore }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val hasMoreMedicines: StateFlow<Boolean> = _medicineCatalogState
        .map { it.hasMore }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val sectionFetchJobs = HashMap<String, Job>()
    private val careCountFetchJobs = HashMap<String, Job>()
    private var homeSearchJob: Job? = null

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _excelState = MutableStateFlow(ExcelImportState())
    val excelState: StateFlow<ExcelImportState> = _excelState.asStateFlow()

    private val _imageBatchState = MutableStateFlow(ProductImageBatchState())
    val imageBatchState: StateFlow<ProductImageBatchState> = _imageBatchState.asStateFlow()

    private val _isImageFetchPaused = MutableStateFlow(false)
    private var imageFetchJob: Job? = null

    private val _isProductsLoading = MutableStateFlow(false)
    val isProductsLoading: StateFlow<Boolean> = _isProductsLoading.asStateFlow()

    private val _isPreferencesReady = MutableStateFlow(false)
    val isStartupReady: StateFlow<Boolean> = combine(
        _isPreferencesReady,
        _isProductsLoading
    ) { prefsReady, productsLoading ->
        prefsReady && !productsLoading
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _catalogCleanupReport = MutableStateFlow<ProductCleanupReport?>(null)
    val catalogCleanupReport: StateFlow<ProductCleanupReport?> = _catalogCleanupReport.asStateFlow()

    private val _catalogFilterStates = MutableStateFlow<Map<String, CatalogFilterState>>(emptyMap())
    val catalogFilterStates: StateFlow<Map<String, CatalogFilterState>> = _catalogFilterStates.asStateFlow()

    fun updateCatalogFilterState(section: String, state: CatalogFilterState) {
        if (section.startsWith("care_")) {
            val subcat = section.removePrefix("care_")
            updateCareCategoryFilterState(subcat, state)
            return
        }
        val prev = _catalogFilterStates.value[section] ?: CatalogFilterState()
        _catalogFilterStates.update { it + (section to state) }

        val searchChanged = prev.search.trim() != state.search.trim()
        val nonSearchQueryChanged =
            prev.selectedCategory != state.selectedCategory ||
                prev.sortOption != state.sortOption ||
                prev.inStockOnly != state.inStockOnly ||
                prev.minPrice != state.minPrice ||
                prev.maxPrice != state.maxPrice

        if (searchChanged) {
            scheduleCatalogFetch(section = section, debounceMs = 300L)
        } else if (nonSearchQueryChanged) {
            scheduleCatalogFetch(section = section, debounceMs = 0L)
        }
    }

    fun selectCatalogCategory(section: String, category: String) {
        if (section == "skincare" || section == "cosmetic") {
            openCareSection(category)
            return
        }
        val prev = _catalogFilterStates.value[section] ?: CatalogFilterState()
        val updated = prev.copy(selectedCategory = category, currentPage = 0)
        _catalogFilterStates.update { current -> current + (section to updated) }
        if (prev.selectedCategory != category) {
            scheduleCatalogFetch(section = section, debounceMs = 0L)
        }
    }

    private val _healthLoading = MutableStateFlow(false)
    private val _healthError = MutableStateFlow<String?>(null)

    val myHealthUiState: StateFlow<MyHealthUiState> =
        combine(
            currentUser,
            _healthLoading,
            _healthError
        ) { user, loading, error ->
            Triple(user?.id, loading, error)
        }.flatMapLatest { (uid, loading, error) ->
            if (uid == null) {
                flowOf(MyHealthUiState(userId = null, isLoading = false, error = null))
            } else {
                val now = System.currentTimeMillis()
                val startRange = DoseSchedulerEngine.formatDateYyyyMmDd(
                    DoseSchedulerEngine.addDaysToDateMillis(now, -7)
                )
                val endRange = DoseSchedulerEngine.formatDateYyyyMmDd(
                    DoseSchedulerEngine.addDaysToDateMillis(now, 7)
                )
                combine(
                    repository.observeUserMedications(uid),
                    repository.observeUserDoseLogsInRange(uid, startRange, endRange),
                    repository.observeUserHealthProfile(uid),
                    repository.observeUserHealthSettings(uid)
                ) { meds, logs, profile, settings ->
                    val currentNow = System.currentTimeMillis()
                    val todayStr = DoseSchedulerEngine.todayDateStr(currentNow)
                    val graceMin = settings?.missedGraceMinutes ?: 120
                    val todaySummary = DoseSchedulerEngine.computeTodayAdherence(
                        medications = meds,
                        logs = logs,
                        todayDate = todayStr,
                        nowMillis = currentNow,
                        missedGraceMinutes = graceMin
                    )
                    val weekly = DoseSchedulerEngine.computeWeeklyAdherence(
                        logs = logs,
                        nowMillis = currentNow,
                        missedGraceMinutes = graceMin
                    )
                    val activeMeds = meds.filter { it.status == MedStatus.ACTIVE }
                    val refills = activeMeds
                        .map { DoseSchedulerEngine.computeRefillInfo(it) }
                        .sortedWith(
                            compareBy<RefillStatusInfo>(
                                { !it.isLowStock },
                                { it.daysRemaining ?: Int.MAX_VALUE }
                            )
                        )
                    MyHealthUiState(
                        userId = uid,
                        isLoading = loading,
                        error = error,
                        medications = meds,
                        doseLogs = logs,
                        healthProfile = profile,
                        healthSettings = settings,
                        todaySummary = todaySummary,
                        weeklyAdherence = weekly,
                        refillInfos = refills,
                        lowStockCount = refills.count { it.isLowStock },
                        activeCount = activeMeds.size,
                        dueOrOverdueCount = todaySummary.dueOrOverdueCount
                    )
                }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, MyHealthUiState())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                prefs.themeMode.first()
                prefs.language.first()
                prefs.currentUserId.first()
                prefs.seniorModeEnabled.first()
                val savedQuality = prefs.visualQualityMode.first()
                com.example.ui.perf.DawakPerformanceManager.setVisualQualityMode(getApplication(), savedQuality)
            } catch (_: Exception) {
            } finally {
                _isPreferencesReady.value = true
            }
            // Defer non-critical background alarm sync slightly so cold-start frame #0 & splash never contend
            delay(450L)
            runCatching { HealthWellnessScheduler.syncAllSchedules(getApplication()) }
        }
        // Keep customer order-status local notifications active even while the app is in background
        viewModelScope.launch(Dispatchers.IO) {
            val appCtx = getApplication<Application>()
            val notifPrefs = appCtx.getSharedPreferences("dawak_order_status_notifs", Context.MODE_PRIVATE)
            ordersRepository.customerOrders.collect { orders ->
                val user = currentUser.value
                if (user == null || user.role == "owner" || orders.isEmpty()) return@collect
                val alreadyNotified = notifPrefs.getStringSet("notified_keys", emptySet())?.toMutableSet()
                    ?: mutableSetOf()
                var changed = false
                val lang = language.value
                val strings = AppStrings.get(lang)
                orders.forEach { order ->
                    if (OrdersRepository.isTestOrderRecord(order)) return@forEach
                    val normStatus = OrderCloudStatus.normalize(order.status)
                    val isTargetStatus = normStatus == OrderCloudStatus.PREPARING ||
                        normStatus == OrderCloudStatus.ON_THE_WAY ||
                        normStatus == OrderCloudStatus.READY_FOR_PICKUP
                    val notifKey = "${order.id}:$normStatus"
                    if (isTargetStatus && notifKey !in alreadyNotified) {
                        alreadyNotified.add(notifKey)
                        changed = true
                        val bodyMessage = when (normStatus) {
                            OrderCloudStatus.PREPARING ->
                                if (lang == AppLanguage.AR) "جاري تجهيز طلبك" else "Preparing your order"
                            OrderCloudStatus.READY_FOR_PICKUP -> strings.orderStatusReadyForPickup
                            else -> strings.orderStatusOnTheWay
                        }
                        NotificationHelper.showPharmacyNotification(
                            context = appCtx,
                            notificationId = 1010 + (order.id.hashCode() and 0x7F),
                            title = "${strings.orderNotifTitle} • #${order.orderNumber}",
                            body = bodyMessage,
                            openTarget = NotificationHelper.TARGET_CUSTOMER_ORDERS
                        )
                        if (com.example.ui.perf.DawakPerformanceManager.isAppInForeground) {
                            showToast("#${order.orderNumber} — $bodyMessage")
                        }
                    }
                }
                if (changed) {
                    notifPrefs.edit().putStringSet("notified_keys", alreadyNotified).apply()
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            // Let the first splash frame render immediately before Room seeding & Supabase warm-up
            delay(300L)
            try {
                SampleDataSeeder.seedIfEmpty(
                    productDao = db.productDao(),
                    orderDao = db.orderDao(),
                    bookingDao = db.bookingDao(),
                    userDao = db.userDao()
                )
                // Remove any legacy local 60-item Room fallback products; catalog now comes exclusively from Supabase.
                val legacyIds = db.productDao().getAllProductsSnapshot().map { it.id }
                if (legacyIds.isNotEmpty()) {
                    db.productDao().deleteByIds(legacyIds)
                }
            } catch (_: Exception) {
            } finally {
                _isProductsLoading.value = false
            }
            scheduleCatalogFetch(section = "medicine", debounceMs = 0L)
            ensureCareCategoryCountsLoaded()
        }
        viewModelScope.launch(Dispatchers.IO) {
            currentUser.collect { user ->
                if (user != null) {
                    syncMyHealthScheduleAndAlarms(user.id)
                } else {
                    MedAlarmScheduler.cancelAllScheduledReminders(getApplication())
                }
            }
        }
    }

    fun runCatalogCleanup(showFeedback: Boolean = true) {
        retryCatalogSection("medicine")
        ensureCareCategoryCountsLoaded(forceRefresh = true)
        _selectedCareCategory.value?.let { retryCareCategory(it) }
        if (showFeedback) {
            showToast(AppStrings.get(language.value).cleanupCompleteToast)
        }
    }

    private suspend fun refreshDbSectionCounts() {
        val medTotal = _medicineCatalogState.value.totalCount
        val skinTotal = _careCategoryCounts.value.values.sum()
        _excelState.update { it.copy(medicineDbCount = medTotal, skincareDbCount = skinTotal) }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun cycleThemeMode() {
        val next = when (themeMode.value) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        viewModelScope.launch { prefs.setThemeMode(next) }
    }

    fun toggleTheme(isCurrentlyDark: Boolean) {
        val next = if (isCurrentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        viewModelScope.launch { prefs.setThemeMode(next) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun toggleLanguage() {
        val next = if (language.value == AppLanguage.EN) AppLanguage.AR else AppLanguage.EN
        viewModelScope.launch { prefs.setLanguage(next) }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(lang) }
    }

    // Cart operations (backed by product snapshots in UserPreferences; independent of Room/Firestore products)
    fun addToCart(product: ProductEntity, qty: Int = 1) {
        if (product.stock <= 0) return
        cacheSupabaseProducts(listOf(product))
        viewModelScope.launch {
            val current = prefs.cartItems.first().toMutableList()
            val idx = current.indexOfFirst { it.productId == product.id }
            val maxAllowed = product.stock.coerceAtLeast(1)
            if (idx >= 0) {
                val updatedQty = (current[idx].quantity + qty).coerceAtMost(maxAllowed)
                current[idx] = CartEntryPref.fromProduct(product, updatedQty)
            } else {
                current.add(CartEntryPref.fromProduct(product, qty.coerceAtMost(maxAllowed)))
            }
            prefs.saveCart(current)
            val s = AppStrings.get(language.value)
            val displayName = if (language.value == AppLanguage.AR) {
                product.nameAr.ifBlank { product.nameEn }
            } else {
                product.nameEn.ifBlank { product.nameAr }
            }
            showToast("${s.addedToCart}: $displayName")
        }
    }

    fun updateCartQuantity(productId: Long, delta: Int) {
        viewModelScope.launch {
            val current = prefs.cartItems.first().toMutableList()
            val idx = current.indexOfFirst { it.productId == productId }
            if (idx >= 0) {
                val latestProd = _cachedSupabaseProductsById.value[productId]
                val maxStock = latestProd?.stock?.takeIf { it > 0 } ?: 99
                val newQty = current[idx].quantity + delta
                if (newQty <= 0) {
                    current.removeAt(idx)
                } else {
                    val updatedEntry = if (latestProd != null) {
                        CartEntryPref.fromProduct(latestProd, newQty.coerceAtMost(maxStock))
                    } else {
                        current[idx].copy(quantity = newQty.coerceAtMost(maxStock))
                    }
                    current[idx] = updatedEntry
                }
                prefs.saveCart(current)
            }
        }
    }

    fun clearCart() {
        viewModelScope.launch { prefs.saveCart(emptyList()) }
    }

    private fun buildOrderItemsSnapshotJsonArray(items: List<CartItemUi>): JSONArray {
        return JSONArray().apply {
            items.forEach { item ->
                val p = item.product
                val isCosmetic = p.section.equals("skincare", ignoreCase = true) ||
                    p.section.equals("cosmetic", ignoreCase = true)
                val categoryValue = if (isCosmetic) "cosmetic" else "medicine"
                val codeValue = p.barcode.ifBlank { p.id.toString() }
                val nameArValue = p.nameAr.ifBlank { p.nameEn }
                val nameEnValue = p.nameEn
                put(JSONObject().apply {
                    put("productId", p.id)
                    put("code", codeValue)
                    put("name_ar", nameArValue)
                    put("name_en", nameEnValue)
                    put("name", nameEnValue.ifBlank { nameArValue })
                    put("nameAr", nameArValue)
                    put("price", p.price)
                    put("category", categoryValue)
                    put("quantity", item.quantity)
                })
            }
        }
    }

    fun placeOrder(
        customerName: String,
        phone: String,
        address: String,
        paymentMethod: String,
        prescriptionUri: String = "",
        notes: String = ""
    ) {
        val items = cartItems.value
        if (items.isEmpty()) return
        val subtotal = items.sumOf { it.product.price * it.quantity }
        val deliveryFee = if (subtotal >= PharmacyConfig.FREE_DELIVERY_THRESHOLD) 0.0 else PharmacyConfig.DELIVERY_FEE
        val total = subtotal + deliveryFee
        val itemsArr = buildOrderItemsSnapshotJsonArray(items)
        viewModelScope.launch {
            val user = currentUser.value
            val uid = user?.id ?: 0L
            val insertedId = repository.placeOrder(
                order = OrderEntity(
                    customerId = uid,
                    customerName = customerName.trim(),
                    phone = phone.trim(),
                    address = address.trim(),
                    paymentMethod = paymentMethod,
                    status = OrderCloudStatus.ON_THE_WAY,
                    totalAmount = total,
                    itemsJson = itemsArr.toString(),
                    prescriptionUri = prescriptionUri,
                    notes = notes
                ),
                orderedItems = emptyList()
            )
            if (user == null) {
                _guestOrderIds.update { it + insertedId }
            }
            prefs.saveCart(emptyList())
            showToast(AppStrings.get(language.value).orderPlacedToast)
        }
    }

    fun submitPrescriptionRequest(
        customerName: String,
        phone: String,
        address: String,
        rxUri: String,
        notes: String
    ) {
        viewModelScope.launch {
            val user = currentUser.value
            val uid = user?.id ?: 0L
            val itemsArr = JSONArray().apply {
                put(JSONObject().apply {
                    put("productId", 0L)
                    put("code", "RX")
                    put("name_ar", "طلب روشتة طبية (مراجعة الصيدلي)")
                    put("name_en", "Prescription Order (Pharmacist Review)")
                    put("name", "Prescription Order (Pharmacist Review)")
                    put("nameAr", "طلب روشتة طبية (مراجعة الصيدلي)")
                    put("quantity", 1)
                    put("price", 0.0)
                    put("category", "medicine")
                })
            }
            val insertedId = repository.placeOrder(
                order = OrderEntity(
                    customerId = uid,
                    customerName = customerName.ifBlank { "Customer" },
                    phone = phone.ifBlank { "Pending call" },
                    address = address.ifBlank { "Address on confirmation" },
                    paymentMethod = "cod",
                    status = "received",
                    totalAmount = 0.0,
                    itemsJson = itemsArr.toString(),
                    prescriptionUri = rxUri,
                    notes = notes
                ),
                orderedItems = emptyList()
            )
            if (user == null) {
                _guestOrderIds.update { it + insertedId }
            }
            showToast(AppStrings.get(language.value).rxSubmittedToast)
        }
    }

    fun reorderFromOrder(order: OrderEntity) {
        reorderFromItemsJson(order.itemsJson)
    }

    fun reorderFromItemsJson(itemsJson: String) {
        viewModelScope.launch {
            val arr = try { JSONArray(itemsJson) } catch (_: Exception) { JSONArray() }
            val current = prefs.cartItems.first().toMutableList()
            val cachedById = _cachedSupabaseProductsById.value
            var addedCount = 0
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val code = obj.optString("code", "").trim()
                val rawPid = obj.optLong("productId", -1L)
                val pid = when {
                    rawPid > 0L -> rawPid
                    code.toLongOrNull() != null -> code.toLong()
                    code.isNotBlank() -> (code.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
                    else -> -1L
                }
                if (pid <= 0L) continue
                val qty = obj.optInt("quantity", 1).coerceAtLeast(1)
                val cachedProd = cachedById[pid]
                if (cachedProd != null && cachedProd.stock <= 0) continue

                val snapshotNameAr = obj.optString("name_ar", "").ifBlank {
                    obj.optString("nameAr", "").ifBlank { obj.optString("name", "") }
                }
                val snapshotNameEn = obj.optString("name_en", "").ifBlank {
                    obj.optString("name", "")
                }
                val snapshotPrice = obj.optDouble("price", cachedProd?.price ?: 0.0)
                val snapshotCat = obj.optString("category", if (cachedProd?.section == "skincare") "cosmetic" else "medicine")

                val idx = current.indexOfFirst { it.productId == pid }
                if (idx >= 0) {
                    val newQty = (current[idx].quantity + qty).coerceAtMost(99)
                    current[idx] = current[idx].copy(quantity = newQty)
                    addedCount++
                } else if (cachedProd != null) {
                    current.add(CartEntryPref.fromProduct(cachedProd, qty.coerceAtMost(99)))
                    addedCount++
                } else if (snapshotNameAr.isNotBlank() || snapshotNameEn.isNotBlank()) {
                    val entry = CartEntryPref(
                        productId = pid,
                        quantity = qty.coerceAtMost(99),
                        code = code.ifBlank { pid.toString() },
                        nameAr = snapshotNameAr.ifBlank { snapshotNameEn },
                        nameEn = snapshotNameEn,
                        price = snapshotPrice,
                        category = snapshotCat,
                        inStock = true
                    )
                    current.add(entry)
                    cacheSupabaseProducts(listOf(entry.toProductEntity()))
                    addedCount++
                }
            }
            prefs.saveCart(current)
            if (addedCount > 0) {
                showToast(AppStrings.get(language.value).addedToCart)
            }
        }
    }

    fun updateOrderStatus(orderId: Long, nextStatus: String) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, nextStatus)
        }
    }

    fun syncOrdersListener(isOwner: Boolean, chatSessionReady: Boolean, userPhone: String?) {
        val currentUid = Firebase.auth.currentUser?.uid
        if (isOwner) {
            ordersRepository.stopCustomerListener()
            if (chatSessionReady) {
                ordersRepository.startPharmacistListener()
            }
            return
        }
        ordersRepository.stopPharmacistListener()
        if (chatSessionReady && !userPhone.isNullOrBlank()) {
            ordersRepository.startCustomerListener(rawPhone = userPhone, uid = currentUid)
        } else if (!currentUid.isNullOrBlank()) {
            ordersRepository.startCustomerListener(rawPhone = null, uid = currentUid)
        } else {
            ordersRepository.stopCustomerListener()
        }
    }

    fun placeOrderWithFulfillment(
        customerName: String,
        phone: String,
        address: String,
        paymentMethod: String,
        fulfillment: String,
        onConfirmed: (FirestoreOrderItem) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val items = cartItems.value
        if (items.isEmpty() || _isPlacingOrder.value) return

        val strings = AppStrings.get(language.value)
        val normalizedFulfillment = OrderFulfillment.normalize(fulfillment)
        val cleanName = customerName.trim()
        val cleanPhone = phone.trim()
        val cleanAddress = if (normalizedFulfillment == OrderFulfillment.PICKUP) "" else address.trim()
        val subtotal = items.sumOf { it.product.price * it.quantity }
        val deliveryFee = when {
            normalizedFulfillment == OrderFulfillment.PICKUP -> 0.0
            subtotal >= PharmacyConfig.FREE_DELIVERY_THRESHOLD -> 0.0
            else -> PharmacyConfig.DELIVERY_FEE
        }
        val total = subtotal + deliveryFee
        val itemsArr = buildOrderItemsSnapshotJsonArray(items)
        val itemsJson = itemsArr.toString()

        _isPlacingOrder.value = true
        viewModelScope.launch {
            try {
                val user = currentUser.value
                val sessionResult = prescriptionsRepository.ensureSession(
                    phone = cleanPhone,
                    name = cleanName,
                    isPharmacist = false
                )
                if (sessionResult.isFailure) {
                    val errMsg = strings.orderPlaceFailedToast
                    showToast(errMsg)
                    onError(errMsg)
                    return@launch
                }

                // Save delivery address to user profile if missing so it is remembered next time
                if (user != null && normalizedFulfillment == OrderFulfillment.DELIVERY && cleanAddress.isNotBlank()) {
                    val existingAddresses = user.savedAddresses.lines().map { it.trim() }.filter { it.isNotBlank() }
                    if (existingAddresses.none { it.equals(cleanAddress, ignoreCase = true) }) {
                        runCatching { repository.updateSavedAddresses(user.id, listOf(cleanAddress) + existingAddresses) }
                    }
                }

                val localUid = user?.id ?: 0L
                val insertedLocalId = runCatching {
                    repository.placeOrder(
                        order = OrderEntity(
                            customerId = localUid,
                            customerName = cleanName,
                            phone = cleanPhone,
                            address = if (normalizedFulfillment == OrderFulfillment.PICKUP) {
                                strings.fulfillmentPharmacyPickup
                            } else {
                                cleanAddress
                            },
                            paymentMethod = paymentMethod,
                            status = OrderCloudStatus.RECEIVED,
                            totalAmount = total,
                            itemsJson = itemsJson,
                            notes = "fulfillment:$normalizedFulfillment"
                        ),
                        orderedItems = items.map { it.product.id to it.quantity }
                    )
                }.getOrDefault(0L)

                val cloudResult = ordersRepository.createOrder(
                    customerName = cleanName,
                    phone = cleanPhone,
                    address = cleanAddress,
                    paymentMethod = paymentMethod,
                    fulfillment = normalizedFulfillment,
                    subtotal = subtotal,
                    deliveryFee = deliveryFee,
                    totalAmount = total,
                    itemsJson = itemsJson,
                    localOrderId = insertedLocalId
                )

                cloudResult.fold(
                    onSuccess = { created ->
                        if (user == null && insertedLocalId > 0L) {
                            _guestOrderIds.update { it + insertedLocalId }
                        }
                        prefs.saveCart(emptyList())
                        ordersRepository.startCustomerListener(
                            rawPhone = cleanPhone,
                            uid = Firebase.auth.currentUser?.uid
                        )
                        showToast(strings.orderPlacedToast)
                        onConfirmed(created)
                    },
                    onFailure = {
                        val errMsg = strings.orderPlaceFailedToast
                        showToast(errMsg)
                        onError(errMsg)
                    }
                )
            } finally {
                _isPlacingOrder.value = false
            }
        }
    }

    fun fulfillOrderAsPharmacist(order: FirestoreOrderItem) {
        val nextTarget = when (OrderCloudStatus.normalize(order.status)) {
            OrderCloudStatus.RECEIVED -> OrderCloudStatus.PREPARING
            OrderCloudStatus.PREPARING -> OrderCloudStatus.targetStatusForFulfillment(order.fulfillment)
            OrderCloudStatus.ON_THE_WAY, OrderCloudStatus.READY_FOR_PICKUP -> OrderCloudStatus.DELIVERED
            else -> OrderCloudStatus.DELIVERED
        }
        setOrderStatusAsPharmacist(order, nextTarget)
    }

    fun setOrderStatusAsPharmacist(order: FirestoreOrderItem, targetStatus: String) {
        val strings = AppStrings.get(language.value)
        if (currentUser.value?.role != "owner") {
            showToast(strings.errUnauthorizedOwnerAction)
            return
        }
        if (order.id in _updatingOrderIds.value) return

        _updatingOrderIds.update { it + order.id }
        viewModelScope.launch {
            try {
                val res = ordersRepository.updateOrderStatusByPharmacist(
                    orderId = order.id,
                    fulfillment = order.fulfillment,
                    targetStatus = targetStatus
                )
                res.fold(
                    onSuccess = { newStatus ->
                        if (order.localOrderId > 0L) {
                            runCatching { repository.updateOrderStatus(order.localOrderId, newStatus) }
                        }
                        val statusToast = when (OrderCloudStatus.normalize(newStatus)) {
                            OrderCloudStatus.RECEIVED -> if (language.value == AppLanguage.AR) "تم تحديث حالة الطلب: تم استلام طلبك" else "Order marked as received"
                            OrderCloudStatus.PREPARING -> if (language.value == AppLanguage.AR) "تم تحديث حالة الطلب: جاري تجهيز طلبك" else "Order marked as preparing"
                            OrderCloudStatus.READY_FOR_PICKUP -> if (language.value == AppLanguage.AR) "تم تحديث حالة الطلب: جاهز للاستلام" else "Order marked as ready for pickup"
                            OrderCloudStatus.ON_THE_WAY -> if (language.value == AppLanguage.AR) "تم تحديث حالة الطلب: في الطريق" else "Order marked as on the way"
                            OrderCloudStatus.DELIVERED -> if (language.value == AppLanguage.AR) "تم تحديث حالة الطلب: تم التسليم" else "Order marked as delivered"
                            OrderCloudStatus.CANCELLED -> if (language.value == AppLanguage.AR) "تم تحديث حالة الطلب: ملغي" else "Order marked as cancelled"
                            else -> if (language.value == AppLanguage.AR) "تم تحديث حالة الطلب" else "Order status updated"
                        }
                        showToast(statusToast)
                    },
                    onFailure = {
                        showToast(strings.orderPlaceFailedToast)
                    }
                )
            } finally {
                _updatingOrderIds.update { it - order.id }
            }
        }
    }

    // Medical Service Bookings
    fun clearLastSubmittedBooking() {
        _lastSubmittedBooking.value = null
    }

    fun bookMedicalService(
        serviceType: String,
        customerName: String,
        phone: String,
        date: String,
        time: String,
        notes: String,
        alternativeDate: String = "",
        alternativeTime: String = ""
    ) {
        val strings = AppStrings.get(language.value)
        val validation = BookingDateTimeUtils.validateBookingInputs(
            name = customerName,
            phone = phone,
            dateStr = date,
            timeStr = time,
            alternativeDate = alternativeDate,
            alternativeTime = alternativeTime
        )
        if (!validation.isValid) {
            val errMsg = when (validation.errorKey) {
                BookingValidationError.INVALID_NAME -> strings.errInvalidName
                BookingValidationError.INVALID_PHONE -> strings.errInvalidPhone
                BookingValidationError.PAST_ALTERNATIVE_TIME -> strings.errPastAltTime
                else -> strings.errPastDateTime
            }
            showToast(errMsg)
            return
        }

        val altCombined = if (alternativeDate.isNotBlank() && alternativeTime.isNotBlank()) {
            "${alternativeDate.trim()} ${alternativeTime.trim()}"
        } else {
            ""
        }

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val user = currentUser.value
            val entity = ServiceBookingEntity(
                customerId = user?.id ?: 0L,
                customerName = customerName.trim(),
                phone = phone.trim(),
                serviceType = serviceType,
                scheduledDate = date.trim(),
                scheduledTime = time.trim(),
                alternativeDateTime = altCombined,
                notes = notes.trim(),
                status = BookingStatus.PENDING,
                lastActionBy = "customer",
                ownerUnread = true,
                customerUnread = false,
                createdAt = now,
                updatedAt = now
            )
            val insertedId = repository.createBooking(entity)
            if (user == null) {
                _guestBookingIds.update { it + insertedId }
            }
            val savedEntity = entity.copy(id = insertedId)
            _lastSubmittedBooking.value = savedEntity

            val online = BookingDateTimeUtils.isNetworkAvailable(getApplication())
            showToast(if (online) strings.bookingConfirmedToast else "${strings.bookingConfirmedToast} (${strings.offlineSavedNote})")
        }
    }

    fun updateBookingStatus(bookingId: Long, status: String) {
        val strings = AppStrings.get(language.value)
        if (currentUser.value?.role != "owner") {
            showToast(strings.errUnauthorizedOwnerAction)
            return
        }
        viewModelScope.launch {
            repository.updateBookingStatus(bookingId, BookingStatus.normalize(status))
        }
    }

    fun ownerAcceptBooking(bookingId: Long, message: String = "") {
        val strings = AppStrings.get(language.value)
        if (currentUser.value?.role != "owner") {
            showToast(strings.errUnauthorizedOwnerAction)
            return
        }
        viewModelScope.launch {
            val existing = repository.getBookingById(bookingId) ?: return@launch
            val currentStatus = BookingStatus.normalize(existing.status)
            if (currentStatus !in listOf(BookingStatus.PENDING, BookingStatus.PROPOSED)) return@launch
            if (BookingDateTimeUtils.isDateTimeInPast(existing.scheduledDate, existing.scheduledTime)) {
                showToast(strings.errPastDateTime)
                return@launch
            }
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                status = BookingStatus.ACCEPTED,
                proposedDate = "",
                proposedTime = "",
                pharmacistMessage = message.trim(),
                lastActionBy = "owner",
                ownerUnread = false,
                customerUnread = true,
                updatedAt = now
            )
            repository.updateBooking(updated)
            scheduleReminderForBooking(updated)
            showToast(strings.bookingAcceptedToast)
        }
    }

    fun ownerProposeNewTime(
        bookingId: Long,
        proposedDate: String,
        proposedTime: String,
        message: String = ""
    ) {
        val strings = AppStrings.get(language.value)
        if (currentUser.value?.role != "owner") {
            showToast(strings.errUnauthorizedOwnerAction)
            return
        }
        if (BookingDateTimeUtils.isDateTimeInPast(proposedDate, proposedTime)) {
            showToast(strings.errPastDateTime)
            return
        }
        viewModelScope.launch {
            val existing = repository.getBookingById(bookingId) ?: return@launch
            val currentStatus = BookingStatus.normalize(existing.status)
            if (currentStatus !in listOf(BookingStatus.PENDING, BookingStatus.PROPOSED, BookingStatus.ACCEPTED)) return@launch
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                status = BookingStatus.PROPOSED,
                proposedDate = proposedDate.trim(),
                proposedTime = proposedTime.trim(),
                pharmacistMessage = message.trim(),
                lastActionBy = "owner",
                ownerUnread = false,
                customerUnread = true,
                updatedAt = now
            )
            repository.updateBooking(updated)
            NotificationHelper.cancelBookingReminder(getApplication(), bookingId)
            showToast(strings.proposedTimeToast)
        }
    }

    fun ownerDeclineBooking(bookingId: Long, reason: String = "") {
        val strings = AppStrings.get(language.value)
        if (currentUser.value?.role != "owner") {
            showToast(strings.errUnauthorizedOwnerAction)
            return
        }
        viewModelScope.launch {
            val existing = repository.getBookingById(bookingId) ?: return@launch
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                status = BookingStatus.DECLINED,
                pharmacistMessage = reason.trim(),
                lastActionBy = "owner",
                ownerUnread = false,
                customerUnread = true,
                updatedAt = now
            )
            repository.updateBooking(updated)
            NotificationHelper.cancelBookingReminder(getApplication(), bookingId)
            showToast(strings.bookingDeclinedToast)
        }
    }

    fun ownerUpdateAcceptedBookingStatus(bookingId: Long, targetStatus: String) {
        val strings = AppStrings.get(language.value)
        if (currentUser.value?.role != "owner") {
            showToast(strings.errUnauthorizedOwnerAction)
            return
        }
        val normalized = BookingStatus.normalize(targetStatus)
        if (normalized !in listOf(BookingStatus.COMPLETED, BookingStatus.CANCELLED)) return
        viewModelScope.launch {
            val existing = repository.getBookingById(bookingId) ?: return@launch
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                status = normalized,
                lastActionBy = "owner",
                ownerUnread = false,
                customerUnread = true,
                updatedAt = now
            )
            repository.updateBooking(updated)
            if (normalized == BookingStatus.CANCELLED) {
                NotificationHelper.cancelBookingReminder(getApplication(), bookingId)
            }
            showToast(if (normalized == BookingStatus.CANCELLED) strings.bookingCancelledToast else strings.statusCompleted)
        }
    }

    fun markOwnerBookingsRead() {
        if (currentUser.value?.role != "owner") return
        viewModelScope.launch {
            repository.markAllBookingsOwnerRead()
        }
    }

    fun customerAcceptProposedTime(bookingId: Long) {
        val strings = AppStrings.get(language.value)
        viewModelScope.launch {
            val existing = repository.getBookingById(bookingId) ?: return@launch
            if (!isCustomerOwnerOf(existing)) return@launch
            if (BookingStatus.normalize(existing.status) != BookingStatus.PROPOSED) return@launch
            if (existing.proposedDate.isBlank() || existing.proposedTime.isBlank()) return@launch
            if (BookingDateTimeUtils.isDateTimeInPast(existing.proposedDate, existing.proposedTime)) {
                showToast(strings.errPastDateTime)
                return@launch
            }
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                scheduledDate = existing.proposedDate,
                scheduledTime = existing.proposedTime,
                proposedDate = "",
                proposedTime = "",
                status = BookingStatus.ACCEPTED,
                lastActionBy = "customer",
                ownerUnread = true,
                customerUnread = false,
                updatedAt = now
            )
            repository.updateBooking(updated)
            scheduleReminderForBooking(updated)
            showToast(strings.bookingAcceptedToast)
        }
    }

    fun customerCounterProposeTime(
        bookingId: Long,
        newDate: String,
        newTime: String,
        customerNote: String = ""
    ) {
        val strings = AppStrings.get(language.value)
        if (BookingDateTimeUtils.isDateTimeInPast(newDate, newTime)) {
            showToast(strings.errPastDateTime)
            return
        }
        viewModelScope.launch {
            val existing = repository.getBookingById(bookingId) ?: return@launch
            if (!isCustomerOwnerOf(existing)) return@launch
            val currentStatus = BookingStatus.normalize(existing.status)
            if (currentStatus !in listOf(BookingStatus.PENDING, BookingStatus.PROPOSED)) return@launch
            val now = System.currentTimeMillis()
            val updatedNotes = if (customerNote.isNotBlank()) customerNote.trim() else existing.notes
            val updated = existing.copy(
                scheduledDate = newDate.trim(),
                scheduledTime = newTime.trim(),
                proposedDate = "",
                proposedTime = "",
                notes = updatedNotes,
                status = BookingStatus.PENDING,
                lastActionBy = "customer",
                ownerUnread = true,
                customerUnread = false,
                updatedAt = now
            )
            repository.updateBooking(updated)
            showToast(strings.bookingConfirmedToast)
        }
    }

    fun customerCancelBooking(bookingId: Long) {
        val strings = AppStrings.get(language.value)
        viewModelScope.launch {
            val existing = repository.getBookingById(bookingId) ?: return@launch
            if (!isCustomerOwnerOf(existing)) return@launch
            val currentStatus = BookingStatus.normalize(existing.status)
            if (currentStatus !in listOf(BookingStatus.PENDING, BookingStatus.PROPOSED, BookingStatus.ACCEPTED)) return@launch
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                status = BookingStatus.CANCELLED,
                lastActionBy = "customer",
                ownerUnread = true,
                customerUnread = false,
                updatedAt = now
            )
            repository.updateBooking(updated)
            NotificationHelper.cancelBookingReminder(getApplication(), bookingId)
            showToast(strings.bookingCancelledToast)
        }
    }

    fun markCustomerBookingsRead() {
        val user = currentUser.value ?: return
        if (user.role == "owner") return
        viewModelScope.launch {
            repository.markCustomerBookingsRead(user.id)
        }
    }

    private fun isCustomerOwnerOf(booking: ServiceBookingEntity): Boolean {
        val user = currentUser.value
        if (user == null) {
            return booking.id in _guestBookingIds.value
        }
        if (user.role == "owner") return false
        return booking.customerId == user.id || (user.identifier.isNotBlank() && booking.phone == user.identifier)
    }

    private fun scheduleReminderForBooking(booking: ServiceBookingEntity) {
        val lang = language.value
        val strings = AppStrings.get(lang)
        val serviceTitle = com.example.ui.screens.ALL_MEDICAL_SERVICES
            .firstOrNull { it.type == booking.serviceType }
            ?.let { if (lang == AppLanguage.AR) it.titleAr else it.titleEn }
            ?: booking.serviceType
        val formattedTime = BookingDateTimeUtils.formatCombinedDateTime(
            booking.scheduledDate,
            booking.scheduledTime,
            lang
        )
        NotificationHelper.scheduleBookingReminder(
            context = getApplication(),
            bookingId = booking.id,
            title = "${strings.pharmacyName} — $serviceTitle",
            body = "${strings.confirmedDateTime}: $formattedTime",
            dateStr = booking.scheduledDate,
            timeStr = booking.scheduledTime
        )
    }

    // Auth & Profile (all hashing, team seeding, and Room auth queries run strictly off Main Thread)
    fun login(identifier: String, password: String) {
        _authError.value = null
        viewModelScope.launch(Dispatchers.IO) {
            val strings = AppStrings.get(language.value)
            val outcome = try {
                repository.authenticateDetailed(identifier, password, null)
            } catch (t: Throwable) {
                com.example.data.repository.AuthOutcome.ConnectionError
            }
            when (outcome) {
                is com.example.data.repository.AuthOutcome.Success -> {
                    _authError.value = null
                    prefs.setCurrentUserId(outcome.user.id)
                }
                com.example.data.repository.AuthOutcome.PhoneNotRegistered -> {
                    _authError.value = strings.authPhoneNotRegistered
                }
                com.example.data.repository.AuthOutcome.WrongPassword -> {
                    _authError.value = strings.authWrongPassword
                }
                com.example.data.repository.AuthOutcome.ConnectionError -> {
                    _authError.value = strings.authConnectionError
                }
            }
        }
    }

    fun registerCustomer(
        name: String,
        identifier: String,
        password: String,
        gender: String,
        otherLanguageName: String = ""
    ) {
        if (gender.isBlank()) {
            val strings = AppStrings.get(language.value)
            _authError.value = strings.errSelectGender
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.registerCustomer(name, identifier, password, gender, otherLanguageName)
            result.onSuccess { user ->
                _authError.value = null
                prefs.setCurrentUserId(user.id)
            }.onFailure { err ->
                val strings = AppStrings.get(language.value)
                _authError.value = if (err is IllegalStateException) {
                    strings.accountAlreadyExistsError
                } else {
                    err.message ?: strings.invalidCredentials
                }
            }
        }
    }

    fun completeFirstLoginPasswordChange(newPassword: String, confirmPassword: String) {
        val user = currentUser.value ?: return
        val strings = AppStrings.get(language.value)
        if (newPassword.length < 4) {
            _authError.value = strings.errPasswordTooShort
            return
        }
        if (newPassword != confirmPassword) {
            _authError.value = strings.errPasswordMismatch
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.updateUserPassword(user.id, newPassword)
            result.onSuccess {
                _authError.value = null
                showToast(strings.passwordChangedSuccessToast)
            }.onFailure { err ->
                _authError.value = when (err.message) {
                    "TOO_SHORT" -> strings.errPasswordTooShort
                    "SAME_AS_CURRENT" -> strings.errNewPasswordSameAsTemp
                    else -> strings.invalidCredentials
                }
            }
        }
    }

    fun logout() {
        MedAlarmScheduler.cancelAllScheduledReminders(getApplication())
        com.example.notifications.PharmacistOrderForegroundService.stop(getApplication())
        favoritesObserverJob?.cancel()
        favoritesObserverJob = null
        activeFavoritesOwnerKey = null
        favoritesChatSessionReady = false
        favoritesRepository.clearLocalFavorites()
        _favoriteMedicines.value = emptyList()
        ordersRepository.stopPharmacistListener()
        ordersRepository.stopCustomerListener()
        prescriptionsRepository.stopPharmacistListener()
        prescriptionsRepository.stopPatientListener()
        viewModelScope.launch { prefs.setCurrentUserId(null) }
    }

    fun addSavedAddress(address: String) {
        val user = currentUser.value ?: return
        if (address.isBlank()) return
        val existing = user.savedAddresses.lines().filter { it.isNotBlank() }
        viewModelScope.launch {
            repository.updateSavedAddresses(user.id, existing + address.trim())
        }
    }

    fun removeSavedAddress(address: String) {
        val user = currentUser.value ?: return
        val updated = user.savedAddresses.lines().filter { it.isNotBlank() && it != address }
        viewModelScope.launch {
            repository.updateSavedAddresses(user.id, updated)
        }
    }

    fun updateUserGender(gender: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.updateUserGender(user.id, gender)
            showToast(AppStrings.get(language.value).profileUpdatedToast)
        }
    }

    fun updateProfileDetails(
        name: String,
        addresses: List<String>,
        gender: String,
        otherLanguageName: String? = null
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.updateUserProfile(user.id, name, addresses, gender, otherLanguageName)
            showToast(AppStrings.get(language.value).profileUpdatedToast)
        }
    }

    fun updateCurrentUserNameIfMissing(name: String) {
        val user = currentUser.value ?: return
        val cleanName = name.trim()
        if (cleanName.isBlank() || user.name.isNotBlank()) return
        val addresses = user.savedAddresses.lines().filter { it.isNotBlank() }
        viewModelScope.launch {
            repository.updateUserProfile(user.id, cleanName, addresses, user.gender)
        }
    }

    // Profile Photo & Pharmacy Avatar Management
    fun uploadAndSaveCroppedProfilePhoto(
        context: Context,
        source: Bitmap,
        offsetX: Float,
        offsetY: Float,
        zoom: Float,
        viewportSizePx: Float,
        onComplete: (Boolean) -> Unit
    ) {
        val user = currentUser.value
        if (user == null) {
            onComplete(false)
            return
        }
        viewModelScope.launch {
            val saveResult = ProfilePhotoStorage.cropCompressAndSave(
                context = context,
                userId = user.id,
                source = source,
                offsetX = offsetX,
                offsetY = offsetY,
                zoom = zoom,
                viewportSizePx = viewportSizePx,
                previousPhotoPath = user.profilePhotoPath
            )
            when (saveResult) {
                is PhotoSaveResult.Success -> {
                    repository.saveProfilePhoto(user.id, saveResult.filePath)
                    ProfilePhotoStorage.cleanupCameraCache(context)
                    showToast(AppStrings.get(language.value).photoSavedToast)
                    onComplete(true)
                }
                is PhotoSaveResult.WriteFailed -> {
                    onComplete(false)
                }
            }
        }
    }

    fun deletePersonalProfilePhoto(context: Context) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val oldPath = repository.deleteProfilePhoto(user.id)
            if (oldPath.isNotBlank()) {
                withContext(Dispatchers.IO) {
                    ProfilePhotoStorage.deleteStoredPhoto(context, oldPath)
                }
            }
            showToast(AppStrings.get(language.value).photoDeletedToast)
        }
    }

    fun saveSelectedAvatar(avatarId: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.saveSelectedAvatar(user.id, avatarId)
            showToast(AppStrings.get(language.value).avatarSavedToast)
        }
    }

    fun restoreDefaultAvatar() {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.restoreDefaultAvatar(user.id)
            showToast(AppStrings.get(language.value).defaultAvatarRestoredToast)
        }
    }

    fun switchActiveAvatarSource(sourceType: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.switchActiveAvatarSource(user.id, sourceType)
        }
    }

    // Owner Product CRUD
    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.saveProduct(product)
            showToast(AppStrings.get(language.value).save)
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    fun restockProduct(productId: Long, delta: Int = 20) {
        viewModelScope.launch {
            repository.adjustStock(productId, delta)
        }
    }

    // Excel / CSV Import
    fun loadSpreadsheetUris(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _excelState.update { it.copy(isParsing = true, error = null, lastImportSummary = null) }
            try {
                val parsedFiles = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri ->
                        val name = resolveFileName(context, uri)
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: return@mapNotNull null
                        SpreadsheetParser.parse(name, bytes)
                    }
                }
                applyParsedSpreadsheets(parsedFiles)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse spreadsheets", e)
                _excelState.update { it.copy(isParsing = false, error = e.localizedMessage ?: "Parse error") }
            }
        }
    }

    fun loadBundledAssetCSVs(context: Context) {
        viewModelScope.launch {
            _excelState.update { it.copy(isParsing = true, error = null, lastImportSummary = null) }
            try {
                val parsed = withContext(Dispatchers.IO) {
                    listOf("medicines_db.csv", "skincare_db.csv").map { assetName ->
                        val bytes = context.assets.open(assetName).use { it.readBytes() }
                        SpreadsheetParser.parse(assetName, bytes)
                    }
                }
                applyParsedSpreadsheets(parsed)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read bundled CSV assets", e)
                _excelState.update { it.copy(isParsing = false, error = e.localizedMessage) }
            }
        }
    }

    private suspend fun applyParsedSpreadsheets(parsedList: List<ParsedSpreadsheet>) {
        val errorFiles = parsedList.mapNotNull { sheet -> sheet.parseError?.let { "${sheet.fileName}: $it" } }
        val validFiles = parsedList.filter { it.headers.isNotEmpty() && it.parseError == null }
        if (validFiles.isEmpty()) {
            _excelState.update {
                it.copy(
                    isParsing = false,
                    error = errorFiles.firstOrNull() ?: "No valid rows found in selected files."
                )
            }
            return
        }

        val (existingKeys, existingBarcodes) = withContext(Dispatchers.IO) {
            repository.getExistingProductKeysAndBarcodes()
        }
        val existingDedupKeys = withContext(Dispatchers.IO) {
            repository.getExistingProductDedupKeys()
        }
        val medCount = withContext(Dispatchers.IO) { repository.countProductsBySection("medicine") }
        val skinCount = withContext(Dispatchers.IO) { repository.countProductsBySection("skincare") }

        val loadedFiles = buildLoadedImportFiles(
            parsedWithMappings = validFiles.map { it to it.autoMapping },
            existingKeysInDb = existingKeys,
            existingBarcodesInDb = existingBarcodes,
            existingDedupKeysInDb = existingDedupKeys
        )

        _excelState.update {
            it.copy(
                isParsing = false,
                files = loadedFiles,
                selectedFileIndex = 0,
                previewFilter = ImportPreviewFilter.ALL,
                existingKeysInDb = existingKeys,
                existingBarcodesInDb = existingBarcodes,
                existingDedupKeysInDb = existingDedupKeys,
                failedBatchIndex = null,
                pendingBatches = emptyList(),
                processedRows = 0,
                totalToImport = 0,
                currentBatch = 0,
                totalBatches = 0,
                importedAdded = 0,
                importedUpdated = 0,
                importedSkipped = 0,
                medicineDbCount = medCount,
                skincareDbCount = skinCount,
                error = errorFiles.takeIf { errs -> errs.isNotEmpty() }?.joinToString("\n")
            )
        }
    }

    private fun buildLoadedImportFiles(
        parsedWithMappings: List<Pair<ParsedSpreadsheet, Map<Int, ImportField>>>,
        existingKeysInDb: Set<String>,
        existingBarcodesInDb: Set<String>,
        existingDedupKeysInDb: Set<String>
    ): List<LoadedImportFile> {
        val seenAcrossFiles = HashSet<String>()
        val seenDedupAcrossFiles = HashSet<String>()
        return parsedWithMappings.map { (parsed, mapping) ->
            val mapped = SpreadsheetParser.mapRows(
                headers = parsed.headers,
                rows = parsed.rows,
                mapping = mapping,
                fileName = parsed.fileName
            )
            var newCount = 0
            var dupCount = 0
            var invalidCount = 0
            for (row in mapped) {
                val prod = row.product
                if (!row.isValid || prod == null) {
                    invalidCount++
                } else {
                    val rowDedupKeys = ProductCatalogCleaner.computeDedupKeys(prod.nameEn, prod.nameAr, prod.strength)
                    val existsInDb = row.stableKey in existingKeysInDb ||
                        (prod.barcode.isNotBlank() && prod.barcode in existingBarcodesInDb) ||
                        rowDedupKeys.any { it in existingDedupKeysInDb }
                    val dupAcrossFiles = (!seenAcrossFiles.add(row.stableKey)) ||
                        rowDedupKeys.any { !seenDedupAcrossFiles.add(it) }
                    if (row.isDuplicateInFile || dupAcrossFiles || existsInDb) {
                        dupCount++
                    } else {
                        newCount++
                    }
                }
            }
            LoadedImportFile(
                fileName = parsed.fileName,
                sheetNames = parsed.sheetNames,
                headers = parsed.headers,
                rawRows = parsed.rows,
                mapping = mapping,
                mappedRows = mapped,
                newCount = newCount,
                duplicateOrExistingCount = dupCount,
                invalidCount = invalidCount
            )
        }
    }

    fun selectImportFile(index: Int) {
        _excelState.update { state ->
            if (state.files.isEmpty()) state
            else state.copy(selectedFileIndex = index.coerceIn(0, state.files.lastIndex))
        }
    }

    fun setImportPreviewFilter(filter: ImportPreviewFilter) {
        _excelState.update { it.copy(previewFilter = filter) }
    }

    fun updateColumnMapping(fileIndex: Int, colIndex: Int, field: ImportField) {
        val current = _excelState.value
        val targetFile = current.files.getOrNull(fileIndex) ?: return
        val newMapping = targetFile.mapping.toMutableMap().apply {
            if (field != ImportField.UNMAPPED) {
                entries.filter { it.value == field && it.key != colIndex }.forEach { this[it.key] = ImportField.UNMAPPED }
            }
            this[colIndex] = field
        }

        val rebuilt = buildLoadedImportFiles(
            parsedWithMappings = current.files.mapIndexed { idx, file ->
                val pseudoParsed = ParsedSpreadsheet(
                    fileName = file.fileName,
                    headers = file.headers,
                    rows = file.rawRows,
                    autoMapping = file.mapping,
                    sheetNames = file.sheetNames
                )
                pseudoParsed to (if (idx == fileIndex) newMapping else file.mapping)
            },
            existingKeysInDb = current.existingKeysInDb,
            existingBarcodesInDb = current.existingBarcodesInDb,
            existingDedupKeysInDb = current.existingDedupKeysInDb
        )
        _excelState.update {
            it.copy(
                files = rebuilt,
                failedBatchIndex = null,
                pendingBatches = emptyList()
            )
        }
    }

    fun updateColumnMapping(colIndex: Int, field: ImportField) {
        updateColumnMapping(_excelState.value.selectedFileIndex, colIndex, field)
    }

    fun toggleUpdateExisting(enabled: Boolean) {
        _excelState.update { it.copy(updateExisting = enabled) }
    }

    fun executeImport() {
        val state = _excelState.value
        if (state.files.isEmpty() || state.isImporting) return
        val rawValidEntities = state.files.flatMap { file ->
            file.mappedRows.mapNotNull { it.product }
        }
        if (rawValidEntities.isEmpty()) return

        // Pre-deduplicate and clean the imported batch by normalized name + strength
        val cleanedOutcome = ProductCatalogCleaner.cleanAndDeduplicate(rawValidEntities)
        val batches = cleanedOutcome.canonicalProducts.chunked(400)
        runBatchedImport(
            batches = batches,
            startBatchIndex = 0,
            initialAdded = 0,
            initialUpdated = 0,
            initialSkipped = 0,
            totalEntities = cleanedOutcome.canonicalProducts.size,
            updateExisting = state.updateExisting,
            batchDuplicatesCollapsed = cleanedOutcome.report.duplicatesRemoved
        )
    }

    fun resumeImport() {
        val state = _excelState.value
        val failedIdx = state.failedBatchIndex ?: return
        if (state.pendingBatches.isEmpty() || state.isImporting) return
        runBatchedImport(
            batches = state.pendingBatches,
            startBatchIndex = failedIdx,
            initialAdded = state.importedAdded,
            initialUpdated = state.importedUpdated,
            initialSkipped = state.importedSkipped,
            totalEntities = state.totalToImport,
            updateExisting = state.updateExisting
        )
    }

    private fun runBatchedImport(
        batches: List<List<ProductEntity>>,
        startBatchIndex: Int,
        initialAdded: Int,
        initialUpdated: Int,
        initialSkipped: Int,
        totalEntities: Int,
        updateExisting: Boolean,
        batchDuplicatesCollapsed: Int = 0
    ) {
        viewModelScope.launch {
            var added = initialAdded
            var updated = initialUpdated
            var skippedExisting = initialSkipped
            var processedSoFar = batches.take(startBatchIndex).sumOf { it.size }

            _excelState.update {
                it.copy(
                    isImporting = true,
                    error = null,
                    failedBatchIndex = null,
                    pendingBatches = batches,
                    totalToImport = totalEntities,
                    totalBatches = batches.size,
                    currentBatch = startBatchIndex,
                    processedRows = processedSoFar,
                    lastImportSummary = null
                )
            }

            var currentIdx = startBatchIndex
            try {
                while (currentIdx < batches.size) {
                    val batch = batches[currentIdx]
                    var batchSuccess = false
                    var retryCount = 0
                    while (!batchSuccess && retryCount < 2) {
                        try {
                            val result = withContext(Dispatchers.IO) {
                                repository.importProducts(batch, updateExisting)
                            }
                            added += result.added
                            updated += result.updated
                            skippedExisting += result.skippedExisting
                            batchSuccess = true
                        } catch (e: Exception) {
                            retryCount++
                            if (retryCount >= 2) {
                                Log.e(TAG, "Batch ${currentIdx + 1} failed after retries, skipping batch", e)
                                batchSuccess = true // skip batch without failing whole import
                            } else {
                                delay(300L)
                            }
                        }
                    }
                    processedSoFar += batch.size
                    currentIdx++

                    _excelState.update {
                        it.copy(
                            processedRows = processedSoFar,
                            currentBatch = currentIdx,
                            importedAdded = added,
                            importedUpdated = updated,
                            importedSkipped = skippedExisting
                        )
                    }
                }

                val cleanupReport = withContext(Dispatchers.IO) { repository.cleanAndDeduplicateCatalog() }
                _catalogCleanupReport.value = cleanupReport.copy(
                    duplicatesRemoved = cleanupReport.duplicatesRemoved + batchDuplicatesCollapsed
                )

                val (existingKeys, existingBarcodes) = withContext(Dispatchers.IO) {
                    repository.getExistingProductKeysAndBarcodes()
                }
                val existingDedupKeys = withContext(Dispatchers.IO) {
                    repository.getExistingProductDedupKeys()
                }
                val medCount = withContext(Dispatchers.IO) { repository.countProductsBySection("medicine") }
                val skinCount = withContext(Dispatchers.IO) { repository.countProductsBySection("skincare") }
                val invalidTotal = _excelState.value.invalidCount

                val summary = if (language.value == AppLanguage.AR) {
                    "اكتمل الاستيراد: $added جديد، $updated محدث، $skippedExisting متطابق، $invalidTotal مرفوض. قاعدة البيانات الآن: $medCount دواء + $skinCount عناية."
                } else {
                    "Import complete: $added new, $updated updated, $skippedExisting skipped, $invalidTotal invalid. DB now has $medCount medicines + $skinCount skincare (${medCount + skinCount} total)."
                }

                _excelState.update {
                    it.copy(
                        isImporting = false,
                        failedBatchIndex = null,
                        pendingBatches = emptyList(),
                        existingKeysInDb = existingKeys,
                        existingBarcodesInDb = existingBarcodes,
                        existingDedupKeysInDb = existingDedupKeys,
                        medicineDbCount = medCount,
                        skincareDbCount = skinCount,
                        lastImportSummary = summary
                    )
                }
                showToast(summary)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Excel batched import failed at batch ${currentIdx + 1}", e)
                val errMsg = e.localizedMessage?.lowercase().orEmpty()
                val isQuotaOrPerm = errMsg.contains("quota") || errMsg.contains("permission") || errMsg.contains("resource-exhausted") || errMsg.contains("permission-denied")
                val errText = if (isQuotaOrPerm) {
                    AppStrings.get(language.value).quotaOrPermissionError
                } else {
                    String.format(
                        AppStrings.get(language.value).importBatchErrorFormat,
                        currentIdx + 1,
                        e.localizedMessage ?: "Write error"
                    )
                }
                _excelState.update {
                    it.copy(
                        isImporting = false,
                        failedBatchIndex = currentIdx,
                        pendingBatches = batches,
                        importedAdded = added,
                        importedUpdated = updated,
                        importedSkipped = skippedExisting,
                        error = errText
                    )
                }
            }
        }
    }

    fun downloadFailedRowsCsv(context: Context) {
        val failed = _excelState.value.failedRows
        if (failed.isEmpty()) return
        val csvBuilder = StringBuilder("RowNumber,Name,ReasonAr\n")
        for (f in failed) {
            csvBuilder.append("${f.rowIndex},\"${f.name.replace("\"", "\"\"")}\",\"${f.reasonAr.replace("\"", "\"\"")}\"\n")
        }
        val file = File(context.cacheDir, "failed_import_rows.csv")
        file.writeText(csvBuilder.toString(), Charsets.UTF_8)
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = android.content.Intent.createChooser(intent, AppStrings.get(language.value).downloadFailedCsv)
        chooser.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun clearExcelImport() {
        _excelState.value = ExcelImportState(
            medicineDbCount = _excelState.value.medicineDbCount,
            skincareDbCount = _excelState.value.skincareDbCount
        )
    }

    // Automatic Product Image Fetching (Batches of 5, Pause/Resume, Cached per product ID)
    fun startFetchMissingImages() {
        if (_imageBatchState.value.isRunning) {
            resumeImageFetching()
            return
        }
        _isImageFetchPaused.value = false
        imageFetchJob?.cancel()
        imageFetchJob = viewModelScope.launch {
            val targets = withContext(Dispatchers.IO) {
                repository.getUnsearchedMissingProducts()
            }
            if (targets.isEmpty()) {
                showToast(
                    if (language.value == AppLanguage.AR) "تم البحث عن جميع المنتجات غير المخزنة مسبقاً."
                    else "All unsearched products have already been checked."
                )
                return@launch
            }
            _imageBatchState.update {
                it.copy(
                    isRunning = true,
                    isPaused = false,
                    processed = 0,
                    totalTargets = targets.size,
                    currentProductName = "",
                    errorMessage = null
                )
            }
            var processedCount = 0
            try {
                val chunks = targets.chunked(PharmacyConfig.IMAGE_BATCH_SIZE)
                for (chunk in chunks) {
                    for (product in chunk) {
                        while (_isImageFetchPaused.value) {
                            delay(250L)
                        }
                        val displayName = if (language.value == AppLanguage.AR) product.nameAr else product.nameEn
                        _imageBatchState.update { it.copy(currentProductName = displayName) }

                        val resolved = withContext(Dispatchers.IO) {
                            productImageResolver.resolveForProduct(product)
                        }
                        withContext(Dispatchers.IO) {
                            repository.saveProduct(
                                product.copy(
                                    imageUrl = resolved.imageUrl,
                                    imageSourcePage = resolved.sourcePage,
                                    imageConfidence = resolved.confidence,
                                    imageStatus = resolved.status,
                                    imageApproved = resolved.status == ImageStatus.FOUND
                                )
                            )
                        }
                        processedCount++
                        _imageBatchState.update { it.copy(processed = processedCount) }
                        delay(PharmacyConfig.IMAGE_BATCH_DELAY_MS)
                    }
                    // Brief pause between batches of 5
                    delay(PharmacyConfig.IMAGE_BATCH_DELAY_MS * 2)
                }
                _imageBatchState.update {
                    it.copy(isRunning = false, isPaused = false, currentProductName = "")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Product image batch runner stopped", e)
                _imageBatchState.update {
                    it.copy(
                        isRunning = false,
                        isPaused = false,
                        currentProductName = "",
                        errorMessage = e.localizedMessage ?: "Image fetch error"
                    )
                }
            }
        }
    }

    fun pauseImageFetching() {
        _isImageFetchPaused.value = true
        _imageBatchState.update { it.copy(isPaused = true) }
    }

    fun resumeImageFetching() {
        _isImageFetchPaused.value = false
        _imageBatchState.update { it.copy(isPaused = false) }
    }

    fun approveProductImage(product: ProductEntity) {
        if (product.imageUrl.isBlank()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.saveProduct(
                    product.copy(
                        imageStatus = ImageStatus.FOUND,
                        imageApproved = true
                    )
                )
                repository.putCachedImage(
                    ImageCacheEntity(
                        productId = product.id,
                        queryUsed = buildProductImageQuery(product),
                        imageUrl = product.imageUrl,
                        sourcePage = product.imageSourcePage,
                        confidence = product.imageConfidence.coerceAtLeast(PharmacyConfig.NEEDS_REVIEW_CONFIDENCE_THRESHOLD),
                        status = ImageStatus.FOUND
                    )
                )
            }
            showToast(AppStrings.get(language.value).approveImage)
        }
    }

    fun removeProductImage(product: ProductEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.saveProduct(
                    product.copy(
                        imageUrl = "",
                        imageSourcePage = "",
                        imageConfidence = 0.0,
                        imageStatus = ImageStatus.MISSING,
                        imageApproved = false
                    )
                )
                repository.deleteCachedImage(product.id)
            }
        }
    }

    fun reSearchProductImage(product: ProductEntity, customQuery: String) {
        viewModelScope.launch {
            _imageBatchState.update { it.copy(searchingSingleId = product.id, errorMessage = null) }
            try {
                val resolved = withContext(Dispatchers.IO) {
                    productImageResolver.resolveForProduct(
                        product = product,
                        customQuery = customQuery,
                        bypassCache = true
                    )
                }
                withContext(Dispatchers.IO) {
                    repository.saveProduct(
                        product.copy(
                            imageUrl = resolved.imageUrl,
                            imageSourcePage = resolved.sourcePage,
                            imageConfidence = resolved.confidence,
                            imageStatus = resolved.status,
                            imageApproved = resolved.status == ImageStatus.FOUND
                        )
                    )
                }
                if (resolved.imageUrl.isBlank()) {
                    showToast(
                        if (language.value == AppLanguage.AR) "لم يتم العثور على صورة مطابقة لهذا البحث."
                        else "No valid product image found for that query."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Re-search failed for product ${product.id}", e)
                showToast(e.localizedMessage ?: "Search failed")
            } finally {
                _imageBatchState.update { it.copy(searchingSingleId = null) }
            }
        }
    }

    fun setManualProductImageUrl(product: ProductEntity, rawUrl: String) {
        val cleanUrl = rawUrl.trim()
        if (cleanUrl.isBlank()) return
        viewModelScope.launch {
            _imageBatchState.update { it.copy(searchingSingleId = product.id) }
            val validation = withContext(Dispatchers.IO) {
                productImageResolver.validateManualImageUrl(cleanUrl)
            }
            if (!validation.isValid) {
                _imageBatchState.update { it.copy(searchingSingleId = null) }
                showToast(AppStrings.get(language.value).invalidImageUrlToast)
                return@launch
            }
            val sourcePage = if (cleanUrl.startsWith("content://") || cleanUrl.startsWith("file://")) {
                "Gallery upload"
            } else {
                cleanUrl
            }
            withContext(Dispatchers.IO) {
                repository.saveProduct(
                    product.copy(
                        imageUrl = cleanUrl,
                        imageSourcePage = sourcePage,
                        imageConfidence = 1.0,
                        imageStatus = ImageStatus.FOUND,
                        imageApproved = true
                    )
                )
                repository.putCachedImage(
                    ImageCacheEntity(
                        productId = product.id,
                        queryUsed = "manual",
                        imageUrl = cleanUrl,
                        sourcePage = sourcePage,
                        confidence = 1.0,
                        status = ImageStatus.FOUND
                    )
                )
            }
            _imageBatchState.update { it.copy(searchingSingleId = null) }
            showToast(AppStrings.get(language.value).save)
        }
    }

    // =====================================================================
    // My Health | صحتي Module Actions (strictly scoped to currentUser.id)
    // =====================================================================

    fun retryMyHealthSync() {
        val uid = currentUser.value?.id ?: return
        syncMyHealthScheduleAndAlarms(uid)
    }

    private fun syncMyHealthScheduleAndAlarms(userId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            _healthLoading.value = true
            _healthError.value = null
            try {
                val meds = repository.getUserMedicationsSnapshot(userId)
                val settings = repository.getUserHealthSettings(userId)
                    ?: HealthSettingsEntity(userId = userId).also { repository.upsertUserHealthSettings(it) }
                val now = System.currentTimeMillis()
                val generated = DoseSchedulerEngine.generateDoseLogsForWindow(
                    medications = meds,
                    nowMillis = now,
                    daysAhead = 7
                )
                if (generated.isNotEmpty()) {
                    repository.insertMissingDoseLogs(generated)
                }
                val logs = repository.getUserDoseLogsSnapshot(userId)
                for (log in logs) {
                    if (DoseSchedulerEngine.isLogOverdue(log, now, settings.missedGraceMinutes)) {
                        repository.updateDoseLog(log.copy(status = DoseStatus.MISSED))
                    }
                }
                MedAlarmScheduler.rescheduleAllForUser(getApplication(), userId)
            } catch (e: Exception) {
                Log.e(TAG, "syncMyHealthScheduleAndAlarms failed", e)
                _healthError.value = e.localizedMessage ?: "Health sync failed"
            } finally {
                _healthLoading.value = false
            }
        }
    }

    fun acceptMyHealthConsent() {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val current = repository.getUserHealthSettings(uid) ?: HealthSettingsEntity(userId = uid)
            repository.upsertUserHealthSettings(
                current.copy(consentAccepted = true, consentAcceptedAt = System.currentTimeMillis())
            )
        }
    }

    fun saveMedication(entity: MedicationEntity, onSaved: (Long) -> Unit = {}) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val isEdit = entity.id > 0L
                val existing = if (isEdit) {
                    withContext(Dispatchers.IO) { repository.getUserMedicationById(entity.id, uid) }
                } else null
                val refillInfoPreview = DoseSchedulerEngine.computeRefillInfo(entity)
                val resetAlertFlag = if (!refillInfoPreview.isLowStock) false else (existing?.alertTriggeredForThreshold ?: false)
                val toSave = entity.copy(
                    userId = uid,
                    alertTriggeredForThreshold = resetAlertFlag,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now
                )
                val savedId = withContext(Dispatchers.IO) {
                    val id = repository.saveUserMedication(toSave)
                    if (isEdit) {
                        repository.deletePendingLogsForMedication(id, uid)
                    }
                    val savedMed = toSave.copy(id = id)
                    val logs = DoseSchedulerEngine.generateDoseLogsForWindow(listOf(savedMed), nowMillis = now, daysAhead = 7)
                    repository.insertMissingDoseLogs(logs)
                    MedAlarmScheduler.rescheduleAllForUser(getApplication(), uid)
                    id
                }
                showToast(AppStrings.get(language.value).medicationSavedToast)
                onSaved(savedId)
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving medication", e)
                showToast(e.localizedMessage ?: "Save failed")
            }
        }
    }

    fun toggleMedicationPaused(med: MedicationEntity) {
        val uid = currentUser.value?.id ?: return
        if (med.userId != uid) return
        viewModelScope.launch {
            val nextStatus = if (med.status == MedStatus.ACTIVE) MedStatus.PAUSED else MedStatus.ACTIVE
            withContext(Dispatchers.IO) {
                repository.saveUserMedication(med.copy(status = nextStatus, updatedAt = System.currentTimeMillis()))
                if (nextStatus == MedStatus.PAUSED) {
                    repository.deletePendingLogsForMedication(med.id, uid)
                } else {
                    val logs = DoseSchedulerEngine.generateDoseLogsForWindow(
                        listOf(med.copy(status = MedStatus.ACTIVE)),
                        daysAhead = 7
                    )
                    repository.insertMissingDoseLogs(logs)
                }
                MedAlarmScheduler.rescheduleAllForUser(getApplication(), uid)
            }
            val s = AppStrings.get(language.value)
            showToast(if (nextStatus == MedStatus.PAUSED) s.medicationPausedToast else s.medicationResumedToast)
        }
    }

    fun deleteMedication(med: MedicationEntity, onDeleted: () -> Unit = {}) {
        val uid = currentUser.value?.id ?: return
        if (med.userId != uid) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.deleteUserMedication(med.id, uid)
                MedAlarmScheduler.rescheduleAllForUser(getApplication(), uid)
            }
            showToast(AppStrings.get(language.value).medicationDeletedToast)
            onDeleted()
        }
    }

    fun markDoseTaken(log: DoseLogEntity) {
        val uid = currentUser.value?.id ?: return
        if (log.userId != uid) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val isArabic = language.value == AppLanguage.AR
            withContext(Dispatchers.IO) {
                val med = repository.getUserMedicationById(log.medicationId, uid)
                val shouldDeduct = !log.stockDeducted && med != null
                repository.updateDoseLog(
                    log.copy(
                        status = DoseStatus.TAKEN,
                        actedAtMillis = now,
                        stockDeducted = true
                    )
                )
                if (shouldDeduct && med != null) {
                    val nextQty = (med.remainingQuantity - med.doseAmount).coerceAtLeast(0.0)
                    var updatedMed = med.copy(remainingQuantity = nextQty, updatedAt = now)
                    val refillInfo = DoseSchedulerEngine.computeRefillInfo(updatedMed)
                    if (refillInfo.isLowStock && !updatedMed.alertTriggeredForThreshold) {
                        updatedMed = updatedMed.copy(alertTriggeredForThreshold = true)
                        MedAlarmScheduler.showLowStockRefillNotification(
                            context = getApplication(),
                            med = updatedMed,
                            daysLeft = refillInfo.daysRemaining ?: 0,
                            isArabic = isArabic
                        )
                    }
                    repository.saveUserMedication(updatedMed)
                }
                MedAlarmScheduler.rescheduleAllForUser(getApplication(), uid)
            }
            showToast(AppStrings.get(language.value).doseMarkedTakenToast)
        }
    }

    fun logAsNeededDoseTaken(med: MedicationEntity) {
        val uid = currentUser.value?.id ?: return
        if (med.userId != uid) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US)
            val dateStr = sdfDate.format(now)
            val timeStr = sdfTime.format(now)
            val isArabic = language.value == AppLanguage.AR
            withContext(Dispatchers.IO) {
                repository.upsertDoseLog(
                    DoseLogEntity(
                        userId = uid,
                        medicationId = med.id,
                        scheduledDate = dateStr,
                        scheduledTime = timeStr,
                        scheduledAtMillis = now,
                        status = DoseStatus.TAKEN,
                        actedAtMillis = now,
                        stockDeducted = true
                    )
                )
                val nextQty = (med.remainingQuantity - med.doseAmount).coerceAtLeast(0.0)
                var updatedMed = med.copy(remainingQuantity = nextQty, updatedAt = now)
                val refillInfo = DoseSchedulerEngine.computeRefillInfo(updatedMed)
                if (refillInfo.isLowStock && !updatedMed.alertTriggeredForThreshold) {
                    updatedMed = updatedMed.copy(alertTriggeredForThreshold = true)
                    MedAlarmScheduler.showLowStockRefillNotification(
                        context = getApplication(),
                        med = updatedMed,
                        daysLeft = refillInfo.daysRemaining ?: 0,
                        isArabic = isArabic
                    )
                }
                repository.saveUserMedication(updatedMed)
            }
            showToast(AppStrings.get(language.value).doseMarkedTakenToast)
        }
    }

    fun skipDose(log: DoseLogEntity) {
        val uid = currentUser.value?.id ?: return
        if (log.userId != uid) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.updateDoseLog(
                    log.copy(
                        status = DoseStatus.SKIPPED,
                        actedAtMillis = System.currentTimeMillis()
                    )
                )
                MedAlarmScheduler.rescheduleAllForUser(getApplication(), uid)
            }
            showToast(AppStrings.get(language.value).doseSkippedToast)
        }
    }

    fun snoozeDose(log: DoseLogEntity, minutes: Int) {
        val uid = currentUser.value?.id ?: return
        if (log.userId != uid) return
        val safeMinutes = minutes.coerceIn(5, 180)
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            withContext(Dispatchers.IO) {
                repository.updateDoseLog(
                    log.copy(
                        status = DoseStatus.SNOOZED,
                        snoozedUntilMillis = now + safeMinutes * 60_000L,
                        actedAtMillis = now
                    )
                )
                MedAlarmScheduler.rescheduleAllForUser(getApplication(), uid)
            }
            showToast("${AppStrings.get(language.value).doseSnoozedToast} ($safeMinutes min)")
        }
    }

    fun markRefillReceived(med: MedicationEntity, addedUnits: Double) {
        val uid = currentUser.value?.id ?: return
        if (med.userId != uid) return
        val add = addedUnits.coerceAtLeast(1.0)
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val updated = med.copy(
                    remainingQuantity = med.remainingQuantity + add,
                    alertTriggeredForThreshold = false,
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveUserMedication(updated)
            }
            showToast(AppStrings.get(language.value).refillReceivedToast)
        }
    }

    fun reorderMedicationToCart(med: MedicationEntity, onOpenedCart: () -> Unit) {
        val products = allProducts.value
        val byId = products.associateBy { it.id }
        val directMatch = med.catalogProductId?.let { byId[it] }
        val normalizedMed = SearchNormalizer.normalizeForSearch(med.name)
        val matched = directMatch ?: products.firstOrNull { p ->
            p.section == "medicine" &&
                (SearchNormalizer.normalizeForSearch(p.nameEn).contains(normalizedMed) ||
                    SearchNormalizer.normalizeForSearch(p.nameAr).contains(normalizedMed) ||
                    normalizedMed.contains(SearchNormalizer.normalizeForSearch(p.nameEn)))
        }
        val strings = AppStrings.get(language.value)
        if (matched == null || matched.stock <= 0) {
            showToast(strings.productNotInCatalogForReorder)
            return
        }
        val refillInfo = DoseSchedulerEngine.computeRefillInfo(med)
        // Compute packs/boxes reasonably bounded by available store stock
        val qtyToAdd = 1.coerceAtMost(matched.stock)
        val packsEstimate = kotlin.math.ceil(refillInfo.recommendedOrderQuantity.toDouble() / med.packQuantity.coerceAtLeast(1.0)).toInt()
            .coerceIn(1, matched.stock.coerceAtMost(6))
        addToCart(matched, maxOf(qtyToAdd, packsEstimate))
        showToast(strings.reorderAddedToCartToast)
        onOpenedCart()
    }

    fun saveHealthProfile(conditionsCsv: String, allergiesCsv: String, notes: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.upsertUserHealthProfile(
                    HealthProfileEntity(
                        userId = uid,
                        chronicConditionsCsv = conditionsCsv.trim(),
                        allergiesCsv = allergiesCsv.trim(),
                        notes = notes.trim(),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun updateHealthSettings(transform: (HealthSettingsEntity) -> HealthSettingsEntity) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getUserHealthSettings(uid) ?: HealthSettingsEntity(userId = uid)
            val next = transform(existing).copy(userId = uid)
            repository.upsertUserHealthSettings(next)
            MedAlarmScheduler.rescheduleAllForUser(getApplication(), uid)
        }
    }

    fun deleteAllMyHealthData(onResult: (Boolean) -> Unit = {}) {
        val uid = currentUser.value?.id
        if (uid == null) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val success = try {
                withContext(Dispatchers.IO) {
                    MedAlarmScheduler.cancelAllScheduledReminders(getApplication())
                    repository.deleteAllUserHealthData(uid)
                }
                true
            } catch (_: Throwable) {
                false
            }
            onResult(success)
        }
    }

    fun syncPromotionsIfPharmacist() {
        if (currentUser.value?.role == "owner") {
            promotionsRepository.syncLocalToFirestoreIfPharmacist()
        }
    }

    fun savePromotion(item: PromotionItem) {
        val strings = AppStrings.get(language.value)
        if (currentUser.value?.role != "owner") {
            showToast(strings.errUnauthorizedOwnerAction)
            return
        }
        promotionsRepository.upsertPromotion(item) {
            showToast(
                if (language.value == AppLanguage.AR) {
                    "تعذّر مزامنة صورة العرض مع الخادم، تأكد من الاتصال وحاول مجدداً."
                } else {
                    "Could not sync offer to server. Please check connection and try again."
                }
            )
        }
        showToast(strings.promotionSavedToast)
    }

    fun deletePromotion(promotionId: String) {
        val strings = AppStrings.get(language.value)
        if (currentUser.value?.role != "owner") {
            showToast(strings.errUnauthorizedOwnerAction)
            return
        }
        promotionsRepository.deletePromotion(promotionId)
        showToast(strings.promotionDeletedToast)
    }

    fun setPromotionActive(promotionId: String, active: Boolean) {
        if (currentUser.value?.role != "owner") {
            showToast(AppStrings.get(language.value).errUnauthorizedOwnerAction)
            return
        }
        promotionsRepository.setPromotionActive(promotionId, active)
    }

    fun movePromotionOrder(promotionId: String, moveUp: Boolean) {
        if (currentUser.value?.role != "owner") {
            showToast(AppStrings.get(language.value).errUnauthorizedOwnerAction)
            return
        }
        promotionsRepository.movePromotionOrder(promotionId, moveUp)
    }

    fun syncPrescriptionsListener(isOwner: Boolean, chatSessionReady: Boolean, userPhone: String?) {
        if (!chatSessionReady) {
            if (userPhone.isNullOrBlank()) {
                prescriptionsRepository.stopPharmacistListener()
                prescriptionsRepository.stopPatientListener()
            }
            return
        }
        if (isOwner) {
            prescriptionsRepository.stopPatientListener()
            prescriptionsRepository.startPharmacistListener()
        } else if (!userPhone.isNullOrBlank()) {
            prescriptionsRepository.stopPharmacistListener()
            prescriptionsRepository.startPatientListener(userPhone)
        } else {
            prescriptionsRepository.stopPharmacistListener()
            prescriptionsRepository.stopPatientListener()
        }
    }

    fun clearPrescriptionUploadError() {
        _prescriptionUploadState.update {
            it.copy(errorMessage = null, isFileTooLarge = false)
        }
    }

    fun reportPrescriptionFileTooLarge() {
        val strings = AppStrings.get(language.value)
        _prescriptionUploadState.update {
            it.copy(
                isSubmitting = false,
                progress = 0f,
                errorMessage = strings.rxFileTooLargeError,
                isFileTooLarge = true
            )
        }
    }

    /**
     * Submits the prescription to Firestore `prescriptions/{id}` + `prescriptions/{id}/chunks/{i}`
     * and posts a Prescription Card to the patient's chat with the pharmacist.
     * Takes name, phone, and address automatically from `currentUser`.
     * Only invokes [onConfirmedSuccess] AFTER Firestore confirms all writes.
     */
    fun submitPrescriptionToFirestore(
        imageUri: Uri,
        notes: String,
        onConfirmedSuccess: () -> Unit
    ) {
        val user = currentUser.value
        val strings = AppStrings.get(language.value)
        if (user == null) {
            _prescriptionUploadState.update {
                it.copy(isSubmitting = false, errorMessage = strings.rxLoginRequiredMessage)
            }
            return
        }
        if (_prescriptionUploadState.value.isSubmitting) return

        val customerName = user.name.trim().ifBlank { "Patient" }
        val customerPhone = user.identifier.trim()
        val customerAddress = user.savedAddresses
            .lines()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            .orEmpty()
        val cleanNotes = notes.trim().take(PrescriptionsRepository.MAX_NOTES_LENGTH)

        _prescriptionUploadState.value = PrescriptionUploadUiState(
            isSubmitting = true,
            progress = 0.04f,
            errorMessage = null,
            isFileTooLarge = false
        )

        viewModelScope.launch {
            val result = prescriptionsRepository.submitPrescription(
                imageUri = imageUri,
                customerName = customerName,
                customerPhone = customerPhone,
                customerAddress = customerAddress,
                notes = cleanNotes,
                prescriptionCardTitle = strings.rxCardTitle,
                onProgress = { prog ->
                    _prescriptionUploadState.update {
                        it.copy(progress = prog.coerceIn(0.04f, 0.99f))
                    }
                }
            )

            result.fold(
                onSuccess = {
                    // Also record locally in Room orders table so patient's local Orders tab stays in sync
                    runCatching {
                        val itemsArr = JSONArray().apply {
                            put(JSONObject().apply {
                                put("productId", 0L)
                                put("name", "Prescription Order (Pharmacist Review)")
                                put("nameAr", "طلب روشتة طبية (مراجعة الصيدلي)")
                                put("quantity", 1)
                                put("price", 0.0)
                            })
                        }
                        repository.placeOrder(
                            order = OrderEntity(
                                customerId = user.id,
                                customerName = customerName,
                                phone = customerPhone,
                                address = customerAddress,
                                paymentMethod = "cod",
                                status = "received",
                                totalAmount = 0.0,
                                itemsJson = itemsArr.toString(),
                                prescriptionUri = imageUri.toString(),
                                notes = cleanNotes
                            ),
                            orderedItems = emptyList()
                        )
                    }

                    _prescriptionUploadState.value = PrescriptionUploadUiState(
                        isSubmitting = false,
                        progress = 1f,
                        errorMessage = null,
                        isFileTooLarge = false
                    )
                    showToast(strings.rxSubmittedToast)
                    onConfirmedSuccess()
                },
                onFailure = { err ->
                    val isTooLarge = err is PrescriptionFileTooLargeException ||
                        err.cause is PrescriptionFileTooLargeException
                    val msg = if (isTooLarge) {
                        strings.rxFileTooLargeError
                    } else {
                        strings.rxSubmitFailedError
                    }
                    _prescriptionUploadState.value = PrescriptionUploadUiState(
                        isSubmitting = false,
                        progress = 0f,
                        errorMessage = msg,
                        isFileTooLarge = isTooLarge
                    )
                }
            )
        }
    }

    fun updatePrescriptionStatus(prescription: PrescriptionItem, newStatus: String) {
        val strings = AppStrings.get(language.value)
        if (currentUser.value?.role != "owner") {
            showToast(strings.errUnauthorizedOwnerAction)
            return
        }
        viewModelScope.launch {
            val res = prescriptionsRepository.updatePrescriptionStatus(prescription, newStatus)
            if (res.isSuccess) {
                showToast(strings.rxStatusUpdatedToast)
            }
        }
    }

    suspend fun loadPrescriptionImageFile(prescription: PrescriptionItem): Result<File> {
        return prescriptionsRepository.loadFullPrescriptionImageToCacheFile(
            prescriptionId = prescription.id,
            expectedChunkCount = prescription.chunkCount,
            fallbackThumbnailBase64 = prescription.thumbnailBase64
        )
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment ?: "catalog.csv"
    }

    // --- Daily Tracking (strictly scoped by currentUser.id, private per user) ---
    val dailyTrackingUiState: StateFlow<DailyTrackingUiState> =
        currentUser.flatMapLatest { user ->
            if (user == null) {
                flowOf(DailyTrackingUiState(userId = null))
            } else {
                val uid = user.id
                combine(
                    repository.observeUserBloodSugar(uid),
                    repository.observeUserBloodPressure(uid),
                    repository.observeUserWeightEntries(uid),
                    repository.observeUserCalorieEntries(uid),
                    repository.observeUserDailyTrackingPrefs(uid)
                ) { sugar, bp, weight, calories, trackingPrefs ->
                    DailyTrackingUiState(
                        userId = uid,
                        bloodSugarReadings = sugar,
                        bloodPressureReadings = bp,
                        weightEntries = weight,
                        calorieEntries = calories,
                        prefs = trackingPrefs
                    )
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyTrackingUiState())

    fun insertBloodSugar(valueMgDl: Double, context: String, timestampMillis: Long, note: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertBloodSugar(
                BloodSugarEntity(
                    userId = uid,
                    valueMgDl = valueMgDl,
                    context = context,
                    timestampMillis = timestampMillis,
                    note = note.trim()
                )
            )
        }
    }

    fun updateBloodSugar(entity: BloodSugarEntity) {
        val uid = currentUser.value?.id ?: return
        if (entity.userId != uid) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateBloodSugar(entity.copy(userId = uid, note = entity.note.trim()))
        }
    }

    fun deleteBloodSugar(id: Long) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteBloodSugar(id, uid)
        }
    }

    fun insertBloodPressure(systolic: Int, diastolic: Int, pulse: Int?, timestampMillis: Long, note: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertBloodPressure(
                BloodPressureEntity(
                    userId = uid,
                    systolic = systolic,
                    diastolic = diastolic,
                    pulse = pulse,
                    timestampMillis = timestampMillis,
                    note = note.trim()
                )
            )
        }
    }

    fun updateBloodPressure(entity: BloodPressureEntity) {
        val uid = currentUser.value?.id ?: return
        if (entity.userId != uid) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateBloodPressure(entity.copy(userId = uid, note = entity.note.trim()))
        }
    }

    fun deleteBloodPressure(id: Long) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteBloodPressure(id, uid)
        }
    }

    fun insertWeightEntry(weightKg: Double, dateMillis: Long, note: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertWeightEntry(
                WeightEntryEntity(
                    userId = uid,
                    weightKg = weightKg,
                    dateMillis = dateMillis,
                    note = note.trim()
                )
            )
        }
    }

    fun updateWeightEntry(entity: WeightEntryEntity) {
        val uid = currentUser.value?.id ?: return
        if (entity.userId != uid) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateWeightEntry(entity.copy(userId = uid, note = entity.note.trim()))
        }
    }

    fun deleteWeightEntry(id: Long) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteWeightEntry(id, uid)
        }
    }

    fun saveUserHeightCm(heightCm: Double?) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val current = repository.getUserDailyTrackingPrefs(uid) ?: DailyTrackingPrefsEntity(userId = uid)
            repository.upsertUserDailyTrackingPrefs(
                current.copy(
                    userId = uid,
                    heightCm = heightCm,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun saveUserGoalWeightKg(goalWeightKg: Double?) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val current = repository.getUserDailyTrackingPrefs(uid) ?: DailyTrackingPrefsEntity(userId = uid)
            repository.upsertUserDailyTrackingPrefs(
                current.copy(
                    userId = uid,
                    goalWeightKg = goalWeightKg,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun saveUserDailyCalorieGoal(goal: Int?) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val current = repository.getUserDailyTrackingPrefs(uid) ?: DailyTrackingPrefsEntity(userId = uid)
            repository.upsertUserDailyTrackingPrefs(
                current.copy(
                    userId = uid,
                    dailyCalorieGoal = goal,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun insertCalorieEntry(mealType: String, foodName: String, calories: Int, dateStr: String, timestampMillis: Long) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertCalorieEntry(
                CalorieEntryEntity(
                    userId = uid,
                    mealType = mealType,
                    foodName = foodName.trim(),
                    calories = calories,
                    dateStr = dateStr,
                    timestampMillis = timestampMillis
                )
            )
        }
    }

    fun updateCalorieEntry(entity: CalorieEntryEntity) {
        val uid = currentUser.value?.id ?: return
        if (entity.userId != uid) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateCalorieEntry(entity.copy(userId = uid, foodName = entity.foodName.trim()))
        }
    }

    fun deleteCalorieEntry(id: Long) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCalorieEntry(id, uid)
        }
    }

    // --- My Medicines (أدويتي) Favorite Medicines — Firestore synced to logged-in app account ---

    private fun startFavoritesAuthSync() {
        viewModelScope.launch {
            Firebase.auth.authStateFlow().collect { firebaseUser ->
                val uid = firebaseUser?.uid?.takeIf { it.isNotBlank() }
                _firebaseUid.value = uid
                syncFavoritesListener(currentUser.value, favoritesChatSessionReady)
            }
        }
    }

    private fun resolveFavoritesOwnerKey(user: UserEntity?, chatSessionReady: Boolean): String? {
        val firebaseUid = Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return null
        if (user == null) return null
        val normalizedPhone = com.example.data.chat.ChatPolicyUtils.patientConversationId(user.identifier)
        return when {
            chatSessionReady && normalizedPhone.length >= 3 -> normalizedPhone
            normalizedPhone.length < 3 -> firebaseUid
            else -> null
        }
    }

    fun syncFavoritesListener(user: UserEntity?, chatSessionReady: Boolean) {
        favoritesChatSessionReady = chatSessionReady
        if (user == null) {
            favoritesObserverJob?.cancel()
            favoritesObserverJob = null
            activeFavoritesOwnerKey = null
            _favoritesLoading.value = false
            _favoriteMedicines.value = favoritesRepository.loadLocalFavorites()
            return
        }

        val ownerKey = resolveFavoritesOwnerKey(user, chatSessionReady)
        if (ownerKey == null) {
            // Account session is still initializing; keep local state until chatSessionReady flips true.
            if (activeFavoritesOwnerKey == null) {
                _favoritesLoading.value = false
                if (_favoriteMedicines.value.isEmpty()) {
                    _favoriteMedicines.value = favoritesRepository.loadLocalFavorites()
                }
            }
            return
        }

        if (activeFavoritesOwnerKey == ownerKey && favoritesObserverJob?.isActive == true) {
            return
        }

        favoritesObserverJob?.cancel()
        activeFavoritesOwnerKey = ownerKey
        _favoritesLoading.value = true

        // Upload any pending locally-favorited items into the logged-in account's Firestore subcollection
        val pendingLocal = favoritesRepository.loadLocalFavorites()
        if (pendingLocal.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) {
                var allSynced = true
                for (item in pendingLocal) {
                    val res = favoritesRepository.addFavorite(ownerKey, item.copy(uid = ownerKey))
                    if (res.isFailure) allSynced = false
                }
                if (allSynced) {
                    favoritesRepository.clearLocalFavorites()
                }
            }
        }

        favoritesObserverJob = viewModelScope.launch {
            favoritesRepository.observeFavorites(ownerKey)
                .catch { err ->
                    val firestoreErr = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreErr == null && err is CancellationException) throw err
                    Log.w(TAG, "Favorites listener error for ownerKey=$ownerKey", firestoreErr ?: err)
                    activeFavoritesOwnerKey = null
                    _favoritesLoading.value = false
                }
                .collect { items ->
                    _favoriteMedicines.value = items
                    _favoritesLoading.value = false
                }
        }
    }

    fun toggleFavoriteMedicine(product: ProductEntity) {
        if (product.id <= 0L) return
        val strings = AppStrings.get(language.value)
        val currentlyFavorite = _favoriteMedicines.value.any { it.productId == product.id }
        val ownerKey = resolveFavoritesOwnerKey(currentUser.value, favoritesChatSessionReady)

        if (currentlyFavorite) {
            val previous = _favoriteMedicines.value
            val updated = previous.filterNot { it.productId == product.id }
            _favoriteMedicines.value = updated
            showToast(strings.myMedicinesRemovedToast)
            if (ownerKey != null) {
                viewModelScope.launch(Dispatchers.IO) {
                    val result = favoritesRepository.removeFavorite(ownerKey, product.id)
                    if (result.isFailure) {
                        _favoriteMedicines.value = previous
                    }
                }
            } else {
                favoritesRepository.saveLocalFavorites(updated)
            }
        } else {
            val newItem = FavoriteMedicineItem.fromProduct(uid = ownerKey.orEmpty(), product = product)
            val previous = _favoriteMedicines.value
            val updated = listOf(newItem) + previous.filterNot { it.productId == product.id }
            _favoriteMedicines.value = updated
            showToast(strings.myMedicinesAddedToast)
            if (ownerKey != null) {
                viewModelScope.launch(Dispatchers.IO) {
                    val result = favoritesRepository.addFavorite(ownerKey, newItem)
                    if (result.isFailure) {
                        _favoriteMedicines.value = previous
                    }
                }
            } else {
                favoritesRepository.saveLocalFavorites(updated)
            }
        }
    }

    fun removeFavoriteMedicine(productId: Long) {
        if (productId <= 0L) return
        val strings = AppStrings.get(language.value)
        val ownerKey = resolveFavoritesOwnerKey(currentUser.value, favoritesChatSessionReady)
        val previous = _favoriteMedicines.value
        val updated = previous.filterNot { it.productId == productId }
        if (updated.size == previous.size) return
        _favoriteMedicines.value = updated
        showToast(strings.myMedicinesRemovedToast)
        if (ownerKey != null) {
            viewModelScope.launch(Dispatchers.IO) {
                val result = favoritesRepository.removeFavorite(ownerKey, productId)
                if (result.isFailure) {
                    _favoriteMedicines.value = previous
                }
            }
        } else {
            favoritesRepository.saveLocalFavorites(updated)
        }
    }

    // =========================================================================
    // Supabase PostgREST Catalog Pagination, Debounced Search & Short-Cache Fallback
    // =========================================================================

    fun selectBulkImportCsvFile(fileName: String) {
        // Legacy CSV import UI is hidden now that catalog is served from Supabase.
    }

    fun startBulkMedicinesImport() {}
    fun pauseBulkMedicinesImport() {}
    fun resumeBulkMedicinesImport() {}
    fun resetBulkMedicinesImportProgress() {}

    private fun cacheSupabaseProducts(items: List<ProductEntity>) {
        if (items.isEmpty()) return
        _cachedSupabaseProductsById.update { existing ->
            val next = LinkedHashMap<Long, ProductEntity>(existing.size + items.size)
            next.putAll(existing)
            items.forEach { next[it.id] = it }
            next
        }
    }

    private fun normalizeCareSubcategory(raw: String?): String? {
        return when (raw?.trim()?.lowercase()) {
            "hair", "شعر", "العناية بالشعر", "hair care" -> "hair"
            "skin", "بشرة", "العناية بالبشرة", "skin care", "skincare" -> "skin"
            "body", "جسم", "العناية بالجسم", "body care" -> "body"
            else -> null
        }
    }

    fun ensureCareCategoryCountsLoaded(forceRefresh: Boolean = false) {
        for (sub in listOf("hair", "skin", "body")) {
            val currentCount = _careCategoryCounts.value[sub] ?: 0
            if (!forceRefresh && currentCount > 0) continue
            if (careCountFetchJobs[sub]?.isActive == true && !forceRefresh) continue

            careCountFetchJobs[sub]?.cancel()
            careCountFetchJobs[sub] = viewModelScope.launch(Dispatchers.IO) {
                supabaseCatalogRepository.fetchCosmeticSubcategoryCount(
                    subcategory = sub,
                    forceRefresh = forceRefresh
                ).onSuccess { count ->
                    _careCategoryCounts.update { prev -> prev + (sub to count) }
                    refreshDbSectionCounts()
                }
            }
        }
    }

    fun openCareSection(targetCategory: String? = null) {
        ensureCareCategoryCountsLoaded()
        val mapped = normalizeCareSubcategory(targetCategory)
        selectCareCategory(mapped)
    }

    fun selectCareCategory(subcategory: String?) {
        val cleanSubcat = normalizeCareSubcategory(subcategory)
        _selectedCareCategory.value = cleanSubcat
        if (cleanSubcat != null) {
            val current = _careCategoryCatalogStates.value[cleanSubcat]
            if (current == null || (current.items.isEmpty() && !current.isLoadingInitial)) {
                scheduleCareCategoryFetch(cleanSubcat, debounceMs = 0L)
            }
        }
    }

    fun updateCareScrollPosition(subcategory: String, index: Int, offset: Int) {
        val cleanSubcat = normalizeCareSubcategory(subcategory) ?: return
        _careScrollPositions.update { prev ->
            prev + (cleanSubcat to CareScrollPosition(index = index.coerceAtLeast(0), offset = offset.coerceAtLeast(0)))
        }
    }

    fun updateCareCategoryFilterState(subcategory: String, state: CatalogFilterState) {
        val cleanSubcat = normalizeCareSubcategory(subcategory) ?: return
        val filterKey = "care_$cleanSubcat"
        val prev = _catalogFilterStates.value[filterKey] ?: CatalogFilterState()
        _catalogFilterStates.update { it + (filterKey to state) }

        val searchChanged = prev.search.trim() != state.search.trim()
        val nonSearchQueryChanged =
            prev.sortOption != state.sortOption ||
                prev.inStockOnly != state.inStockOnly ||
                prev.minPrice != state.minPrice ||
                prev.maxPrice != state.maxPrice

        if (searchChanged) {
            updateCareScrollPosition(cleanSubcat, 0, 0)
            scheduleCareCategoryFetch(cleanSubcat, debounceMs = 300L)
        } else if (nonSearchQueryChanged) {
            updateCareScrollPosition(cleanSubcat, 0, 0)
            scheduleCareCategoryFetch(cleanSubcat, debounceMs = 0L)
        }
    }

    fun retryCareCategory(subcategory: String) {
        val cleanSubcat = normalizeCareSubcategory(subcategory) ?: return
        scheduleCareCategoryFetch(cleanSubcat, debounceMs = 0L)
    }

    fun loadMoreCareCategory(subcategory: String) {
        val cleanSubcat = normalizeCareSubcategory(subcategory) ?: return
        val current = _careCategoryCatalogStates.value[cleanSubcat] ?: return
        if (current.isLoadingInitial || current.isLoadingMore || !current.hasMore) return

        val jobKey = "care_$cleanSubcat"
        sectionFetchJobs[jobKey]?.cancel()
        _careCategoryCatalogStates.update { map ->
            val prev = map[cleanSubcat] ?: CatalogSectionPageState()
            map + (cleanSubcat to prev.copy(isLoadingMore = true, errorAr = null))
        }
        sectionFetchJobs[jobKey] = viewModelScope.launch(Dispatchers.IO) {
            fetchCareCategoryPageInternal(subcategory = cleanSubcat, reset = false)
        }
    }

    private fun scheduleCareCategoryFetch(subcategory: String, debounceMs: Long) {
        val cleanSubcat = normalizeCareSubcategory(subcategory) ?: return
        val jobKey = "care_$cleanSubcat"
        sectionFetchJobs[jobKey]?.cancel()
        _careCategoryCatalogStates.update { map ->
            val prev = map[cleanSubcat] ?: CatalogSectionPageState()
            map + (cleanSubcat to prev.copy(isLoadingInitial = true, errorAr = null))
        }
        sectionFetchJobs[jobKey] = viewModelScope.launch(Dispatchers.IO) {
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            fetchCareCategoryPageInternal(subcategory = cleanSubcat, reset = true)
        }
    }

    private suspend fun fetchCareCategoryPageInternal(subcategory: String, reset: Boolean) {
        val filterKey = "care_$subcategory"
        val filter = _catalogFilterStates.value[filterKey] ?: CatalogFilterState()
        val currentPageState = _careCategoryCatalogStates.value[subcategory] ?: CatalogSectionPageState()
        val offset = if (reset) 0 else currentPageState.nextOffset
        val minPriceVal = filter.minPrice?.takeIf { it >= 0f }
        val maxPriceVal = filter.maxPrice?.takeIf { it > 0f }

        val result = supabaseCatalogRepository.fetchProductsPage(
            section = "skincare",
            subcategory = subcategory,
            searchQuery = filter.search,
            sortOption = filter.sortOption,
            inStockOnly = filter.inStockOnly,
            minPrice = minPriceVal,
            maxPrice = maxPriceVal,
            limit = SUPABASE_PAGE_SIZE,
            offset = offset
        )

        result.fold(
            onSuccess = { page ->
                cacheSupabaseProducts(page.items)
                if (reset && filter.search.isBlank() && !filter.inStockOnly && minPriceVal == null && maxPriceVal == null && page.totalCount > 0) {
                    _careCategoryCounts.update { prev -> prev + (subcategory to page.totalCount) }
                }
                _careCategoryCatalogStates.update { map ->
                    if (reset) {
                        map + (
                            subcategory to CatalogSectionPageState(
                                items = page.items,
                                totalCount = page.totalCount,
                                isLoadingInitial = false,
                                isLoadingMore = false,
                                hasMore = page.hasMore,
                                errorAr = null,
                                isFromCache = page.isFromFallbackCache,
                                nextOffset = page.items.size
                            )
                        )
                    } else {
                        val prev = map[subcategory] ?: CatalogSectionPageState()
                        val existingIds = prev.items.mapTo(HashSet()) { it.id }
                        val newUnique = page.items.filter { it.id !in existingIds }
                        val merged = prev.items + newUnique
                        map + (
                            subcategory to prev.copy(
                                items = merged,
                                totalCount = page.totalCount.coerceAtLeast(merged.size),
                                isLoadingInitial = false,
                                isLoadingMore = false,
                                hasMore = page.hasMore && page.items.isNotEmpty(),
                                errorAr = null,
                                isFromCache = false,
                                nextOffset = offset + page.items.size
                            )
                        )
                    }
                }
                refreshDbSectionCounts()
            },
            onFailure = { err ->
                val errorMessageAr = "تعذّر التحميل، تحقق من الاتصال"
                Log.w(TAG, "Care category fetch failed for $subcategory: ${err.message}")
                if (reset) {
                    val cachedPage = supabaseCatalogRepository.getCachedPage(
                        section = "skincare",
                        subcategory = subcategory,
                        sortOption = filter.sortOption
                    )
                    if (cachedPage != null && cachedPage.items.isNotEmpty()) {
                        cacheSupabaseProducts(cachedPage.items)
                        _careCategoryCatalogStates.update { map ->
                            map + (
                                subcategory to CatalogSectionPageState(
                                    items = cachedPage.items,
                                    totalCount = cachedPage.totalCount,
                                    isLoadingInitial = false,
                                    isLoadingMore = false,
                                    hasMore = false,
                                    errorAr = errorMessageAr,
                                    isFromCache = true,
                                    nextOffset = cachedPage.items.size
                                )
                            )
                        }
                    } else {
                        _careCategoryCatalogStates.update { map ->
                            val prev = map[subcategory] ?: CatalogSectionPageState()
                            map + (
                                subcategory to prev.copy(
                                    items = if (prev.items.isNotEmpty()) prev.items else emptyList(),
                                    isLoadingInitial = false,
                                    isLoadingMore = false,
                                    hasMore = false,
                                    errorAr = errorMessageAr,
                                    isFromCache = prev.items.isNotEmpty()
                                )
                            )
                        }
                    }
                } else {
                    _careCategoryCatalogStates.update { map ->
                        val prev = map[subcategory] ?: CatalogSectionPageState()
                        map + (
                            subcategory to prev.copy(
                                isLoadingInitial = false,
                                isLoadingMore = false,
                                errorAr = errorMessageAr
                            )
                        )
                    }
                }
            }
        )
    }

    /**
     * Resets Care section state (selected category, per-category search text, sort option,
     * filters, and scroll positions) when the user leaves the Care section.
     */
    fun resetCareSectionState() {
        for (sub in listOf("hair", "skin", "body")) {
            sectionFetchJobs["care_$sub"]?.cancel()
            sectionFetchJobs.remove("care_$sub")
        }
        _selectedCareCategory.value = null
        _careScrollPositions.value = emptyMap()
        _catalogFilterStates.update { prev ->
            prev - "care_hair" - "care_skin" - "care_body" - "skincare"
        }
        _careCategoryCatalogStates.value = mapOf(
            "hair" to CatalogSectionPageState(isLoadingInitial = false),
            "skin" to CatalogSectionPageState(isLoadingInitial = false),
            "body" to CatalogSectionPageState(isLoadingInitial = false)
        )
    }

    private fun scheduleCatalogFetch(section: String, debounceMs: Long) {
        if (section.startsWith("care_")) {
            scheduleCareCategoryFetch(section.removePrefix("care_"), debounceMs)
            return
        }
        sectionFetchJobs[section]?.cancel()
        _medicineCatalogState.update { current ->
            current.copy(isLoadingInitial = true, errorAr = null)
        }
        sectionFetchJobs[section] = viewModelScope.launch(Dispatchers.IO) {
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            fetchCatalogSectionPageInternal(section = section, reset = true)
        }
    }

    fun retryCatalogSection(section: String) {
        if (section.startsWith("care_")) {
            retryCareCategory(section.removePrefix("care_"))
            return
        }
        scheduleCatalogFetch(section = section, debounceMs = 0L)
    }

    fun loadInitialMedicinesPage() {
        scheduleCatalogFetch(section = "medicine", debounceMs = 0L)
    }

    fun loadMoreMedicinesPage() {
        loadMoreCatalogSection("medicine")
    }

    fun searchMedicinesPrefix(rawQuery: String) {
        val current = _catalogFilterStates.value["medicine"] ?: CatalogFilterState()
        if (current.search != rawQuery) {
            updateCatalogFilterState("medicine", current.copy(search = rawQuery, currentPage = 0))
        }
    }

    fun loadMoreCatalogSection(section: String) {
        if (section.startsWith("care_")) {
            loadMoreCareCategory(section.removePrefix("care_"))
            return
        }
        val current = _medicineCatalogState.value
        if (current.isLoadingInitial || current.isLoadingMore || !current.hasMore) return

        sectionFetchJobs[section]?.cancel()
        _medicineCatalogState.update { it.copy(isLoadingMore = true, errorAr = null) }
        sectionFetchJobs[section] = viewModelScope.launch(Dispatchers.IO) {
            fetchCatalogSectionPageInternal(section = section, reset = false)
        }
    }

    private suspend fun fetchCatalogSectionPageInternal(section: String, reset: Boolean) {
        val filter = _catalogFilterStates.value[section] ?: CatalogFilterState()
        val offset = if (reset) 0 else _medicineCatalogState.value.nextOffset
        val minPriceVal = filter.minPrice?.takeIf { it >= 0f }
        val maxPriceVal = filter.maxPrice?.takeIf { it > 0f }

        val result = supabaseCatalogRepository.fetchProductsPage(
            section = "medicine",
            subcategory = null,
            searchQuery = filter.search,
            sortOption = filter.sortOption,
            inStockOnly = filter.inStockOnly,
            minPrice = minPriceVal,
            maxPrice = maxPriceVal,
            limit = SUPABASE_PAGE_SIZE,
            offset = offset
        )

        result.fold(
            onSuccess = { page ->
                cacheSupabaseProducts(page.items)
                if (reset) {
                    _medicineCatalogState.value = CatalogSectionPageState(
                        items = page.items,
                        totalCount = page.totalCount,
                        isLoadingInitial = false,
                        isLoadingMore = false,
                        hasMore = page.hasMore,
                        errorAr = null,
                        isFromCache = page.isFromFallbackCache,
                        nextOffset = page.items.size
                    )
                } else {
                    val existingIds = _medicineCatalogState.value.items.mapTo(HashSet()) { it.id }
                    val newUnique = page.items.filter { it.id !in existingIds }
                    val merged = _medicineCatalogState.value.items + newUnique
                    _medicineCatalogState.value = _medicineCatalogState.value.copy(
                        items = merged,
                        totalCount = page.totalCount.coerceAtLeast(merged.size),
                        isLoadingInitial = false,
                        isLoadingMore = false,
                        hasMore = page.hasMore && page.items.isNotEmpty(),
                        errorAr = null,
                        isFromCache = false,
                        nextOffset = offset + page.items.size
                    )
                }
                refreshDbSectionCounts()
            },
            onFailure = { err ->
                val errorMessageAr = "تعذّر التحميل، تحقق من الاتصال"
                Log.w(TAG, "Catalog section fetch failed for $section: ${err.message}")
                if (reset) {
                    val cachedPage = supabaseCatalogRepository.getCachedPage(
                        section = "medicine",
                        subcategory = null,
                        sortOption = filter.sortOption
                    )
                    if (cachedPage != null && cachedPage.items.isNotEmpty()) {
                        cacheSupabaseProducts(cachedPage.items)
                        _medicineCatalogState.value = CatalogSectionPageState(
                            items = cachedPage.items,
                            totalCount = cachedPage.totalCount,
                            isLoadingInitial = false,
                            isLoadingMore = false,
                            hasMore = false,
                            errorAr = errorMessageAr,
                            isFromCache = true,
                            nextOffset = cachedPage.items.size
                        )
                    } else {
                        _medicineCatalogState.update { prev ->
                            prev.copy(
                                items = if (prev.items.isNotEmpty()) prev.items else emptyList(),
                                isLoadingInitial = false,
                                isLoadingMore = false,
                                hasMore = false,
                                errorAr = errorMessageAr,
                                isFromCache = prev.items.isNotEmpty()
                            )
                        }
                    }
                } else {
                    _medicineCatalogState.update { prev ->
                        prev.copy(
                            isLoadingInitial = false,
                            isLoadingMore = false,
                            errorAr = errorMessageAr
                        )
                    }
                }
            }
        )
    }

    fun searchHomeCatalog(rawQuery: String) {
        val trimmed = rawQuery.trim()
        homeSearchJob?.cancel()
        if (trimmed.isEmpty()) {
            _homeSearchResults.value = emptyList()
            _isHomeSearchLoading.value = false
            return
        }
        _isHomeSearchLoading.value = true
        homeSearchJob = viewModelScope.launch(Dispatchers.IO) {
            delay(300L)
            val result = supabaseCatalogRepository.fetchProductsPage(
                section = null,
                subcategory = null,
                searchQuery = trimmed,
                sortOption = CatalogSortOption.NAME_ASC,
                limit = SUPABASE_PAGE_SIZE,
                offset = 0
            )
            result.fold(
                onSuccess = { page ->
                    cacheSupabaseProducts(page.items)
                    _homeSearchResults.value = page.items
                    _isHomeSearchLoading.value = false
                },
                onFailure = {
                    val normQ = SupabaseCatalogRepository.normalizeSearchTerm(trimmed)
                    val fallback = _cachedSupabaseProductsById.value.values.filter { p ->
                        SupabaseCatalogRepository.normalizeSearchTerm("${p.nameAr} ${p.nameEn} ${p.barcode}").contains(normQ)
                    }.take(10)
                    _homeSearchResults.value = fallback
                    _isHomeSearchLoading.value = false
                }
            )
        }
    }

    @Volatile
    private var lastLiveCatalogFocusRefreshMs: Long = 0L

    /**
     * Called when the app resumes/returns to foreground so customer prices, availability,
     * images, and custom products reflect the latest Supabase `catalog_overrides` & `custom_products`.
     */
    fun refreshLiveCatalogOnFocus(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && (now - lastLiveCatalogFocusRefreshMs) < 18_000L) return
        lastLiveCatalogFocusRefreshMs = now
        viewModelScope.launch(Dispatchers.IO) {
            if (force) {
                supabaseCatalogRepository.invalidateOverlayCache()
            }
            supabaseCatalogRepository.ensureOverlaySynced(forceRefresh = force)
            reapplyLiveOverlaysToCachedCustomerState(refetchActiveSections = force)
        }
    }

    /**
     * Called immediately after any pharmacist dashboard write (price, availability, image,
     * custom product, hide/restore, bulk import) so customer screens & cart update live.
     */
    fun onCatalogMutated() {
        lastLiveCatalogFocusRefreshMs = System.currentTimeMillis()
        viewModelScope.launch(Dispatchers.IO) {
            reapplyLiveOverlaysToCachedCustomerState(refetchActiveSections = true)
        }
    }

    private fun reapplyLiveOverlaysToCachedCustomerState(refetchActiveSections: Boolean) {
        val customEntities = supabaseCatalogRepository.getCachedCustomProductsSnapshot()
            .associate { it.id to it.toProductEntity() }

        // 1. Update shared product cache map (automatically updates cartItems & open ProductDetailScreen)
        _cachedSupabaseProductsById.update { existing ->
            val updated = LinkedHashMap<Long, ProductEntity>(existing.size + customEntities.size)
            for ((id, prod) in existing) {
                val merged = supabaseCatalogRepository.applyLiveOverlayToProduct(prod)
                if (merged != null) {
                    updated[id] = merged
                }
            }
            updated.putAll(customEntities)
            updated
        }

        // 2. Patch currently loaded medicine & care lists immediately for zero flicker
        _medicineCatalogState.update { state ->
            if (state.items.isEmpty()) state
            else state.copy(items = state.items.mapNotNull { supabaseCatalogRepository.applyLiveOverlayToProduct(it) })
        }
        _careCategoryCatalogStates.update { map ->
            map.mapValues { (_, state) ->
                if (state.items.isEmpty()) state
                else state.copy(items = state.items.mapNotNull { supabaseCatalogRepository.applyLiveOverlayToProduct(it) })
            }
        }
        _homeSearchResults.update { list ->
            if (list.isEmpty()) list
            else list.mapNotNull { supabaseCatalogRepository.applyLiveOverlayToProduct(it) }
        }

        // 3. Refresh active server pages & counts so newly added custom products / unhidden items appear
        if (refetchActiveSections) {
            if (_medicineCatalogState.value.items.isNotEmpty()) {
                scheduleCatalogFetch(section = "medicine", debounceMs = 0L)
            }
            val activeCare = _selectedCareCategory.value
            if (activeCare != null) {
                scheduleCareCategoryFetch(activeCare, debounceMs = 0L)
            }
            ensureCareCategoryCountsLoaded(forceRefresh = true)
        }
    }

    private val _productDetailState = MutableStateFlow(ProductDetailUiState())
    val productDetailState: StateFlow<ProductDetailUiState> = _productDetailState.asStateFlow()
    private var productDetailAddedResetJob: Job? = null

    fun bindProductDetail(productId: Long, stock: Int) {
        val maxQty = stock.coerceAtLeast(1)
        val current = _productDetailState.value
        if (current.productId != productId) {
            productDetailAddedResetJob?.cancel()
            _productDetailState.value = ProductDetailUiState(
                productId = productId,
                quantity = 1,
                addedConfirmationQty = null
            )
        } else if (current.quantity > maxQty) {
            _productDetailState.update { it.copy(quantity = maxQty) }
        }
    }

    fun updateProductDetailQuantity(newQty: Int, maxStock: Int, triggerBurst: Boolean = false) {
        val clamped = newQty.coerceIn(1, maxStock.coerceAtLeast(1))
        _productDetailState.update { state ->
            state.copy(
                quantity = clamped,
                bpmBoostEventId = state.bpmBoostEventId + 1L,
                bpmBoostTarget = 110f,
                burstEventId = if (triggerBurst) state.burstEventId + 1L else state.burstEventId
            )
        }
    }

    fun notifyProductDetailFavoritePulse() {
        _productDetailState.update { state ->
            state.copy(
                bpmBoostEventId = state.bpmBoostEventId + 1L,
                bpmBoostTarget = 130f,
                burstEventId = state.burstEventId + 1L
            )
        }
    }

    fun notifyProductDetailAddedToCart(qty: Int) {
        productDetailAddedResetJob?.cancel()
        _productDetailState.update { state ->
            state.copy(
                addedConfirmationQty = qty,
                bpmBoostEventId = state.bpmBoostEventId + 1L,
                bpmBoostTarget = 160f,
                burstEventId = state.burstEventId + 1L
            )
        }
        productDetailAddedResetJob = viewModelScope.launch {
            delay(1800L)
            _productDetailState.update { it.copy(addedConfirmationQty = null) }
        }
    }

    /**
     * Ensures a product opened in ProductDetailScreen has the latest merged fields
     * (including `image_url`) from Supabase, failing silently if offline.
     */
    fun ensureProductDetailsLoaded(productId: Long) {
        if (productId <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            val fetched = supabaseCatalogRepository.fetchProductByIdMerged(productId) ?: return@launch
            cacheSupabaseProducts(listOf(fetched))
        }
    }

    fun pauseFirestoreListenersForBackground(isPharmacistOrStaff: Boolean = false) {
        if (isPharmacistOrStaff) {
            // Pharmacist / team accounts: NEVER stop orders, prescriptions, chats, or offers listeners in background.
            return
        }
        // Customer accounts: stop non-essential listeners (favorites, prescriptions, promotions, pharmacist streams),
        // while keeping ONLY their own bounded orders listener (limit 25) and own single-doc chat listener active.
        ordersRepository.stopPharmacistListener()
        prescriptionsRepository.stopPharmacistListener()
        prescriptionsRepository.stopPatientListener()
        promotionsRepository.stopRealtimeListener()
        favoritesObserverJob?.cancel()
        favoritesObserverJob = null
        activeFavoritesOwnerKey = null
    }

    fun resumePromotionsListenerForForeground() {
        promotionsRepository.startRealtimeListener()
    }

    override fun onCleared() {
        productDetailAddedResetJob?.cancel()
        sectionFetchJobs.values.forEach { it.cancel() }
        careCountFetchJobs.values.forEach { it.cancel() }
        homeSearchJob?.cancel()
        ordersRepository.clearAll()
        prescriptionsRepository.stopPharmacistListener()
        prescriptionsRepository.stopPatientListener()
        promotionsRepository.stopRealtimeListener()
        super.onCleared()
    }
}

private const val SUPABASE_PAGE_SIZE = 30


