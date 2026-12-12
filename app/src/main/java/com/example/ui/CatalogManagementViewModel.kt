package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ProductEntity
import com.example.data.supabase.BulkImportPreviewResult
import com.example.data.supabase.CatalogActivityLogEntry
import com.example.data.supabase.CatalogManagementRepository
import com.example.data.supabase.CatalogOverrideRecord
import com.example.data.supabase.CatalogTablesNotProvisionedException
import com.example.data.supabase.CatalogWriteException
import com.example.data.supabase.CustomProductRecord
import com.example.data.supabase.DawakCatalogCategory
import com.example.data.supabase.ManagedCatalogFilter
import com.example.data.supabase.ManagedCatalogItem
import com.example.data.supabase.PharmacistAuthRequiredException
import com.example.data.supabase.PharmacistUnauthorizedException
import com.example.data.supabase.SupabaseCatalogRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.Locale

private const val VM_TAG = "CatalogMgmtVM"

data class CatalogManagementUiState(
    val searchQuery: String = "",
    val activeFilter: ManagedCatalogFilter = ManagedCatalogFilter.ALL,
    val selectedCategory: DawakCatalogCategory? = null,
    val items: List<ManagedCatalogItem> = emptyList(),
    val totalMasterCount: Int = 30_515,
    val modifiedCount: Int = 0,
    val customCount: Int = 0,
    val hiddenCount: Int = 0,
    val isLoadingInitial: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val nextMasterOffset: Int = 0,
    val errorMessage: String? = null,
    val savingRowKeys: Set<String> = emptySet(),
    val imageUploadProgress: Map<String, Float> = emptyMap(),
    val isFirebaseGoogleSignedIn: Boolean = false,
    val firebaseUserEmail: String? = null,
    val firebaseUid: String? = null,
    val needsGoogleAuthPrompt: Boolean = false,
    val activityLog: List<CatalogActivityLogEntry> = emptyList(),
    val isLoadingActivityLog: Boolean = false,
    val activityLogError: String? = null,
    val bulkPreview: BulkImportPreviewResult? = null,
    val isParsingBulkFile: Boolean = false,
    val isApplyingBulkImport: Boolean = false,
    val bulkProgress: Pair<Int, Int>? = null,
    val isApplyingCategoryPrice: Boolean = false,
    val categoryPriceProgress: Pair<Int, Int>? = null,
    val toastEvent: Pair<Long, String>? = null,
    val isErrorToast: Boolean = false
)

class CatalogManagementViewModel(
    application: Application,
    private val catalogRepo: SupabaseCatalogRepository,
    private val onCatalogMutated: () -> Unit
) : AndroidViewModel(application) {

    private val managementRepo = CatalogManagementRepository(catalogRepo)

    private val _uiState = MutableStateFlow(CatalogManagementUiState())
    val uiState: StateFlow<CatalogManagementUiState> = _uiState.asStateFlow()

    private var listFetchJob: Job? = null
    private var bulkJob: Job? = null
    private var categoryPriceJob: Job? = null

    init {
        refreshFirebaseAuthStatus()
    }

    fun refreshFirebaseAuthStatus() {
        val user = FirebaseAuth.getInstance().currentUser
        val signedIn = user != null && !user.isAnonymous
        _uiState.update {
            it.copy(
                isFirebaseGoogleSignedIn = signedIn,
                firebaseUserEmail = user?.email,
                firebaseUid = user?.uid,
                needsGoogleAuthPrompt = if (signedIn) false else it.needsGoogleAuthPrompt
            )
        }
    }

    fun dismissGoogleAuthPrompt() {
        _uiState.update { it.copy(needsGoogleAuthPrompt = false) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastEvent = null) }
    }

    private fun emitToast(message: String, isError: Boolean = false) {
        _uiState.update {
            it.copy(
                toastEvent = System.currentTimeMillis() to message,
                isErrorToast = isError
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        if (_uiState.value.searchQuery == query) return
        _uiState.update { it.copy(searchQuery = query) }
        loadInitial(forceRefreshOverlays = false, debounceMs = 280L)
    }

    fun onFilterSelected(filter: ManagedCatalogFilter) {
        if (_uiState.value.activeFilter == filter) return
        _uiState.update { it.copy(activeFilter = filter) }
        loadInitial(forceRefreshOverlays = false, debounceMs = 0L)
    }

    fun onCategorySelected(category: DawakCatalogCategory?) {
        if (_uiState.value.selectedCategory == category) return
        _uiState.update { it.copy(selectedCategory = category) }
        loadInitial(forceRefreshOverlays = false, debounceMs = 0L)
    }

    fun loadInitial(forceRefreshOverlays: Boolean = false, debounceMs: Long = 0L) {
        refreshFirebaseAuthStatus()
        listFetchJob?.cancel()
        _uiState.update { it.copy(isLoadingInitial = true, errorMessage = null) }
        listFetchJob = viewModelScope.launch(Dispatchers.IO) {
            if (debounceMs > 0L) delay(debounceMs)
            try {
                catalogRepo.ensureOverlaySynced(forceRefresh = forceRefreshOverlays)
                val overrides = catalogRepo.getCachedOverridesSnapshot()
                val customs = catalogRepo.getCachedCustomProductsSnapshot()
                val modifiedCount = overrides.values.count { !it.hidden }
                val hiddenCount = overrides.values.count { it.hidden }
                val customCount = customs.size

                val state = _uiState.value
                val query = state.searchQuery.trim()
                val normQ = SupabaseCatalogRepository.normalizeSearchTerm(query)
                val catFilter = state.selectedCategory

                val matchingCustomItems = customs
                    .filter { rec -> matchesCustomFilter(rec, catFilter, normQ) }
                    .map { it.toManagedItem() }

                when (state.activeFilter) {
                    ManagedCatalogFilter.CUSTOM -> {
                        _uiState.update {
                            it.copy(
                                items = matchingCustomItems,
                                modifiedCount = modifiedCount,
                                customCount = customCount,
                                hiddenCount = hiddenCount,
                                isLoadingInitial = false,
                                isLoadingMore = false,
                                hasMore = false,
                                nextMasterOffset = 0,
                                errorMessage = null
                            )
                        }
                    }

                    ManagedCatalogFilter.MODIFIED -> {
                        val ids = overrides.values.filter { !it.hidden }.map { it.productId }
                        val masters: List<ProductEntity> = if (ids.isEmpty()) emptyList()
                        else catalogRepo.fetchMasterProductsByIds(ids).getOrDefault(emptyList())
                        val rows = masters.mapNotNull { m ->
                            val ov = overrides[m.id] ?: return@mapNotNull null
                            val item = buildManagedMasterItem(m, ov)
                            item.takeIf { matchesManagedFilter(it, catFilter, normQ) }
                        }.sortedByDescending { it.updatedAt }
                        _uiState.update {
                            it.copy(
                                items = rows,
                                modifiedCount = modifiedCount,
                                customCount = customCount,
                                hiddenCount = hiddenCount,
                                isLoadingInitial = false,
                                isLoadingMore = false,
                                hasMore = false,
                                nextMasterOffset = 0,
                                errorMessage = null
                            )
                        }
                    }

                    ManagedCatalogFilter.HIDDEN -> {
                        val ids = overrides.values.filter { it.hidden }.map { it.productId }
                        val masters: List<ProductEntity> = if (ids.isEmpty()) emptyList()
                        else catalogRepo.fetchMasterProductsByIds(ids).getOrDefault(emptyList())
                        val rows = masters.mapNotNull { m ->
                            val ov = overrides[m.id] ?: return@mapNotNull null
                            val item = buildManagedMasterItem(m, ov)
                            item.takeIf { matchesManagedFilter(it, catFilter, normQ) }
                        }.sortedByDescending { it.updatedAt }
                        _uiState.update {
                            it.copy(
                                items = rows,
                                modifiedCount = modifiedCount,
                                customCount = customCount,
                                hiddenCount = hiddenCount,
                                isLoadingInitial = false,
                                isLoadingMore = false,
                                hasMore = false,
                                nextMasterOffset = 0,
                                errorMessage = null
                            )
                        }
                    }

                    ManagedCatalogFilter.OUT_OF_STOCK -> {
                        val unavailableCustom = matchingCustomItems.filter { !it.available }
                        val unavailableOverrideIds = overrides.values
                            .filter { !it.hidden && it.available == false }
                            .map { it.productId }
                        val unavailableOverrideMasters: List<ProductEntity> = if (unavailableOverrideIds.isEmpty()) {
                            emptyList()
                        } else {
                            catalogRepo.fetchMasterProductsByIds(unavailableOverrideIds).getOrDefault(emptyList())
                        }
                        val overrideRows = unavailableOverrideMasters.map { m ->
                            buildManagedMasterItem(m, overrides[m.id])
                        }.filter { !it.available && matchesManagedFilter(it, catFilter, normQ) }

                        _uiState.update {
                            it.copy(
                                items = unavailableCustom + overrideRows,
                                modifiedCount = modifiedCount,
                                customCount = customCount,
                                hiddenCount = hiddenCount,
                                isLoadingInitial = false,
                                isLoadingMore = false,
                                hasMore = false,
                                nextMasterOffset = 0,
                                errorMessage = null
                            )
                        }
                    }

                    ManagedCatalogFilter.ALL -> {
                        val pageRes = catalogRepo.fetchRawMasterPage(
                            searchQuery = query,
                            categoryFilter = catFilter,
                            limit = PAGE_SIZE,
                            offset = 0
                        )
                        pageRes.fold(
                            onSuccess = { page ->
                                val masterRows = page.items.map { m ->
                                    buildManagedMasterItem(m, overrides[m.id])
                                }
                                val merged = matchingCustomItems + masterRows
                                _uiState.update {
                                    it.copy(
                                        items = merged,
                                        totalMasterCount = if (query.isBlank() && catFilter == null && page.totalCount > 0) {
                                            page.totalCount
                                        } else it.totalMasterCount,
                                        modifiedCount = modifiedCount,
                                        customCount = customCount,
                                        hiddenCount = hiddenCount,
                                        isLoadingInitial = false,
                                        isLoadingMore = false,
                                        hasMore = page.hasMore,
                                        nextMasterOffset = page.items.size,
                                        errorMessage = null
                                    )
                                }
                            },
                            onFailure = { err ->
                                _uiState.update {
                                    it.copy(
                                        items = matchingCustomItems,
                                        modifiedCount = modifiedCount,
                                        customCount = customCount,
                                        hiddenCount = hiddenCount,
                                        isLoadingInitial = false,
                                        isLoadingMore = false,
                                        hasMore = false,
                                        errorMessage = err.message ?: "Network error"
                                    )
                                }
                            }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(VM_TAG, "loadInitial failed: ${e.message}")
                _uiState.update {
                    it.copy(
                        isLoadingInitial = false,
                        isLoadingMore = false,
                        errorMessage = e.message ?: "Error loading catalog"
                    )
                }
            }
        }
    }

    fun loadMore() {
        val cur = _uiState.value
        if (cur.activeFilter != ManagedCatalogFilter.ALL || cur.isLoadingInitial || cur.isLoadingMore || !cur.hasMore) {
            return
        }
        _uiState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val overrides = catalogRepo.getCachedOverridesSnapshot()
            val pageRes = catalogRepo.fetchRawMasterPage(
                searchQuery = cur.searchQuery.trim(),
                categoryFilter = cur.selectedCategory,
                limit = PAGE_SIZE,
                offset = cur.nextMasterOffset
            )
            pageRes.fold(
                onSuccess = { page ->
                    val newRows = page.items.map { buildManagedMasterItem(it, overrides[it.id]) }
                    _uiState.update { prev ->
                        val seenKeys = prev.items.mapTo(HashSet()) { it.stableRowKey }
                        val unique = newRows.filter { it.stableRowKey !in seenKeys }
                        prev.copy(
                            items = prev.items + unique,
                            isLoadingMore = false,
                            hasMore = page.hasMore && page.items.isNotEmpty(),
                            nextMasterOffset = prev.nextMasterOffset + page.items.size
                        )
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(isLoadingMore = false) }
                }
            )
        }
    }

    // -------------------------------------------------------------------------
    // Optimistic Mutations with Rollback
    // -------------------------------------------------------------------------

    fun saveInlinePrice(
        item: ManagedCatalogItem,
        newPrice: Double,
        newOldPrice: Double?,
        actorName: String,
        isArabic: Boolean
    ) {
        if (newPrice < 0.0) return
        val normalizedOld = newOldPrice?.takeIf { it > newPrice + 0.009 }
        val snapshotItems = _uiState.value.items
        val optimisticItem = item.copy(
            price = newPrice,
            oldPrice = normalizedOld,
            hasOverride = if (!item.isCustom) true else item.hasOverride
        )
        applyOptimisticRowUpdate(item.stableRowKey, optimisticItem)

        viewModelScope.launch(Dispatchers.IO) {
            val summary = buildString {
                append("Price ${formatNum(item.price)} -> ${formatNum(newPrice)}")
                if (normalizedOld != null) append(" (old ${formatNum(normalizedOld)})")
            }
            val result = if (item.isCustom) {
                val base = item.customRecord ?: CustomProductRecord(
                    id = item.id,
                    nameAr = item.nameAr,
                    nameEn = item.nameEn,
                    concentrationForm = item.concentrationForm,
                    category = item.category.key,
                    packageType = item.packageType,
                    strengthCode = item.strengthCode,
                    price = item.price,
                    oldPrice = item.oldPrice,
                    available = item.available,
                    uses = item.uses,
                    imageUrl = item.imageUrl
                )
                managementRepo.updateCustomProduct(
                    record = base.copy(price = newPrice, oldPrice = normalizedOld),
                    actorDisplayName = actorName,
                    action = "price_update",
                    summary = summary
                ).map { it.toManagedItem() }
            } else {
                val prev = item.overrideRecord
                val overrideRec = CatalogOverrideRecord(
                    productId = item.id,
                    price = newPrice,
                    oldPrice = normalizedOld,
                    available = prev?.available,
                    hidden = prev?.hidden ?: false,
                    imageUrl = prev?.imageUrl
                )
                managementRepo.upsertOverride(
                    record = overrideRec,
                    actorDisplayName = actorName,
                    productNameForLog = item.nameAr.ifBlank { item.nameEn },
                    action = "price_update",
                    summary = summary
                ).map { savedOv ->
                    item.masterProduct?.let { buildManagedMasterItem(it, savedOv) }
                        ?: optimisticItem.copy(overrideRecord = savedOv)
                }
            }

            result.fold(
                onSuccess = { confirmed ->
                    finishRowUpdate(item.stableRowKey, confirmed)
                    onCatalogMutated()
                    emitToast(
                        if (isArabic) "تم تحديث السعر بنجاح" else "Price updated live",
                        isError = false
                    )
                },
                onFailure = { err ->
                    rollbackRowUpdate(item.stableRowKey, snapshotItems, err, isArabic)
                }
            )
        }
    }

    fun toggleAvailability(
        item: ManagedCatalogItem,
        newAvailable: Boolean,
        actorName: String,
        isArabic: Boolean
    ) {
        val snapshotItems = _uiState.value.items
        val optimisticItem = item.copy(
            available = newAvailable,
            hasOverride = if (!item.isCustom) true else item.hasOverride
        )
        applyOptimisticRowUpdate(item.stableRowKey, optimisticItem)

        viewModelScope.launch(Dispatchers.IO) {
            val summary = if (newAvailable) "Marked available" else "Marked out of stock"
            val result = if (item.isCustom) {
                val base = item.customRecord ?: return@launch
                managementRepo.updateCustomProduct(
                    record = base.copy(available = newAvailable),
                    actorDisplayName = actorName,
                    action = "availability_toggle",
                    summary = summary
                ).map { it.toManagedItem() }
            } else {
                val prev = item.overrideRecord
                val overrideRec = CatalogOverrideRecord(
                    productId = item.id,
                    price = prev?.price,
                    oldPrice = prev?.oldPrice,
                    available = newAvailable,
                    hidden = prev?.hidden ?: false,
                    imageUrl = prev?.imageUrl
                )
                managementRepo.upsertOverride(
                    record = overrideRec,
                    actorDisplayName = actorName,
                    productNameForLog = item.nameAr.ifBlank { item.nameEn },
                    action = "availability_toggle",
                    summary = summary
                ).map { savedOv ->
                    item.masterProduct?.let { buildManagedMasterItem(it, savedOv) }
                        ?: optimisticItem.copy(overrideRecord = savedOv)
                }
            }

            result.fold(
                onSuccess = { confirmed ->
                    finishRowUpdate(item.stableRowKey, confirmed)
                    onCatalogMutated()
                    emitToast(
                        if (isArabic) {
                            if (newAvailable) "تم تفعيل التوفر" else "تم تعيين المنتج غير متوفر"
                        } else {
                            if (newAvailable) "Marked available" else "Marked unavailable"
                        },
                        isError = false
                    )
                },
                onFailure = { err ->
                    rollbackRowUpdate(item.stableRowKey, snapshotItems, err, isArabic)
                }
            )
        }
    }

    fun uploadProductImageForRow(
        context: Context,
        item: ManagedCatalogItem,
        sourceUri: Uri,
        actorName: String,
        isArabic: Boolean
    ) {
        val key = item.stableRowKey
        val oldImageUrl = item.imageUrl
        _uiState.update {
            it.copy(
                savingRowKeys = it.savingRowKeys + key,
                imageUploadProgress = it.imageUploadProgress + (key to 0.05f)
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val uploadRes = managementRepo.compressAndUploadProductImage(
                context = context,
                sourceUri = sourceUri,
                targetType = if (item.isCustom) "custom" else "master",
                targetId = item.id,
                onProgress = { progress ->
                    _uiState.update { st ->
                        st.copy(imageUploadProgress = st.imageUploadProgress + (key to progress))
                    }
                }
            )
            uploadRes.fold(
                onSuccess = { publicUrl ->
                    val saveRes = if (item.isCustom) {
                        val base = item.customRecord ?: return@fold
                        managementRepo.updateCustomProduct(
                            record = base.copy(imageUrl = publicUrl),
                            actorDisplayName = actorName,
                            action = "image_update",
                            summary = "Updated product photo"
                        ).map { it.toManagedItem() }
                    } else {
                        val prev = item.overrideRecord
                        val overrideRec = CatalogOverrideRecord(
                            productId = item.id,
                            price = prev?.price,
                            oldPrice = prev?.oldPrice,
                            available = prev?.available,
                            hidden = prev?.hidden ?: false,
                            imageUrl = publicUrl
                        )
                        managementRepo.upsertOverride(
                            record = overrideRec,
                            actorDisplayName = actorName,
                            productNameForLog = item.nameAr.ifBlank { item.nameEn },
                            action = "image_update",
                            summary = "Updated product photo"
                        ).map { savedOv ->
                            item.masterProduct?.let { buildManagedMasterItem(it, savedOv) }
                                ?: item.copy(imageUrl = publicUrl, hasOverride = true, overrideRecord = savedOv)
                        }
                    }
                    saveRes.fold(
                        onSuccess = { confirmed ->
                            if (oldImageUrl.isNotBlank() && oldImageUrl != publicUrl) {
                                managementRepo.deleteProductImageIfOwned(oldImageUrl)
                            }
                            _uiState.update { st ->
                                st.copy(imageUploadProgress = st.imageUploadProgress - key)
                            }
                            finishRowUpdate(key, confirmed)
                            onCatalogMutated()
                            emitToast(
                                if (isArabic) "تم رفع وحفظ صورة المنتج" else "Product image saved",
                                isError = false
                            )
                        },
                        onFailure = { err ->
                            _uiState.update { st ->
                                st.copy(
                                    savingRowKeys = st.savingRowKeys - key,
                                    imageUploadProgress = st.imageUploadProgress - key
                                )
                            }
                            handleMutationError(err, isArabic)
                        }
                    )
                },
                onFailure = { err ->
                    _uiState.update { st ->
                        st.copy(
                            savingRowKeys = st.savingRowKeys - key,
                            imageUploadProgress = st.imageUploadProgress - key
                        )
                    }
                    handleMutationError(err, isArabic)
                }
            )
        }
    }

    fun removeProductImageForRow(
        item: ManagedCatalogItem,
        actorName: String,
        isArabic: Boolean
    ) {
        val snapshotItems = _uiState.value.items
        val oldImageUrl = item.imageUrl
        val optimistic = item.copy(
            imageUrl = "",
            hasOverride = if (!item.isCustom) true else item.hasOverride
        )
        applyOptimisticRowUpdate(item.stableRowKey, optimistic)

        viewModelScope.launch(Dispatchers.IO) {
            val result = if (item.isCustom) {
                val base = item.customRecord ?: return@launch
                managementRepo.updateCustomProduct(
                    record = base.copy(imageUrl = ""),
                    actorDisplayName = actorName,
                    action = "image_remove",
                    summary = "Removed product photo"
                ).map { it.toManagedItem() }
            } else {
                val prev = item.overrideRecord
                val overrideRec = CatalogOverrideRecord(
                    productId = item.id,
                    price = prev?.price,
                    oldPrice = prev?.oldPrice,
                    available = prev?.available,
                    hidden = prev?.hidden ?: false,
                    imageUrl = "" // explicit removal
                )
                managementRepo.upsertOverride(
                    record = overrideRec,
                    actorDisplayName = actorName,
                    productNameForLog = item.nameAr.ifBlank { item.nameEn },
                    action = "image_remove",
                    summary = "Removed product photo"
                ).map { savedOv ->
                    item.masterProduct?.let { buildManagedMasterItem(it, savedOv) }
                        ?: optimistic.copy(overrideRecord = savedOv)
                }
            }

            result.fold(
                onSuccess = { confirmed ->
                    if (oldImageUrl.isNotBlank()) {
                        managementRepo.deleteProductImageIfOwned(oldImageUrl)
                    }
                    finishRowUpdate(item.stableRowKey, confirmed)
                    onCatalogMutated()
                    emitToast(
                        if (isArabic) "تم إزالة الصورة" else "Image removed",
                        isError = false
                    )
                },
                onFailure = { err ->
                    rollbackRowUpdate(item.stableRowKey, snapshotItems, err, isArabic)
                }
            )
        }
    }

    fun uploadImageForForm(
        context: Context,
        sourceUri: Uri,
        isArabic: Boolean,
        onUploaded: (String) -> Unit
    ) {
        val key = FORM_UPLOAD_KEY
        _uiState.update { it.copy(imageUploadProgress = it.imageUploadProgress + (key to 0.05f)) }
        viewModelScope.launch(Dispatchers.IO) {
            val res = managementRepo.compressAndUploadProductImage(
                context = context,
                sourceUri = sourceUri,
                targetType = "custom",
                targetId = (System.currentTimeMillis() % 1_000_000L),
                onProgress = { p ->
                    _uiState.update { st -> st.copy(imageUploadProgress = st.imageUploadProgress + (key to p)) }
                }
            )
            _uiState.update { st -> st.copy(imageUploadProgress = st.imageUploadProgress - key) }
            res.fold(
                onSuccess = { url ->
                    onUploaded(url)
                    emitToast(
                        if (isArabic) "تم رفع الصورة بنجاح" else "Image uploaded",
                        isError = false
                    )
                },
                onFailure = { err -> handleMutationError(err, isArabic) }
            )
        }
    }

    fun toggleHideMasterOrDeleteCustom(
        item: ManagedCatalogItem,
        actorName: String,
        isArabic: Boolean
    ) {
        val snapshotItems = _uiState.value.items
        if (item.isCustom) {
            _uiState.update { st ->
                st.copy(
                    items = st.items.filterNot { it.stableRowKey == item.stableRowKey },
                    savingRowKeys = st.savingRowKeys + item.stableRowKey
                )
            }
            viewModelScope.launch(Dispatchers.IO) {
                val res = managementRepo.deleteCustomProduct(
                    customId = item.id,
                    productNameForLog = item.nameAr.ifBlank { item.nameEn },
                    actorDisplayName = actorName
                )
                res.fold(
                    onSuccess = {
                        if (item.imageUrl.isNotBlank()) {
                            managementRepo.deleteProductImageIfOwned(item.imageUrl)
                        }
                        _uiState.update { st ->
                            st.copy(
                                savingRowKeys = st.savingRowKeys - item.stableRowKey,
                                customCount = catalogRepo.getCachedCustomProductsSnapshot().size
                            )
                        }
                        onCatalogMutated()
                        emitToast(
                            if (isArabic) "تم حذف المنتج المضاف" else "Custom product deleted",
                            isError = false
                        )
                    },
                    onFailure = { err ->
                        rollbackRowUpdate(item.stableRowKey, snapshotItems, err, isArabic)
                    }
                )
            }
        } else {
            val newHidden = !item.hidden
            val optimistic = item.copy(hidden = newHidden, hasOverride = true)
            applyOptimisticRowUpdate(item.stableRowKey, optimistic)
            viewModelScope.launch(Dispatchers.IO) {
                val prev = item.overrideRecord
                val overrideRec = CatalogOverrideRecord(
                    productId = item.id,
                    price = prev?.price,
                    oldPrice = prev?.oldPrice,
                    available = prev?.available,
                    hidden = newHidden,
                    imageUrl = prev?.imageUrl
                )
                val res = managementRepo.upsertOverride(
                    record = overrideRec,
                    actorDisplayName = actorName,
                    productNameForLog = item.nameAr.ifBlank { item.nameEn },
                    action = if (newHidden) "hide_master" else "unhide_master",
                    summary = if (newHidden) "Hidden from customers" else "Restored visibility to customers"
                )
                res.fold(
                    onSuccess = { savedOv ->
                        val confirmed = item.masterProduct?.let { buildManagedMasterItem(it, savedOv) }
                            ?: optimistic.copy(overrideRecord = savedOv)
                        finishRowUpdate(item.stableRowKey, confirmed)
                        onCatalogMutated()
                        emitToast(
                            if (isArabic) {
                                if (newHidden) "تم إخفاء المنتج من تطبيق العملاء" else "تم إظهار المنتج للعملاء"
                            } else {
                                if (newHidden) "Hidden from customer app" else "Visible to customers again"
                            },
                            isError = false
                        )
                    },
                    onFailure = { err ->
                        rollbackRowUpdate(item.stableRowKey, snapshotItems, err, isArabic)
                    }
                )
            }
        }
    }

    fun resetMasterToOriginal(
        item: ManagedCatalogItem,
        actorName: String,
        isArabic: Boolean
    ) {
        if (item.isCustom || !item.hasOverride) return
        val snapshotItems = _uiState.value.items
        val original = item.masterProduct
        if (original != null) {
            applyOptimisticRowUpdate(item.stableRowKey, buildManagedMasterItem(original, null))
        }
        viewModelScope.launch(Dispatchers.IO) {
            val res = managementRepo.resetOverride(
                productId = item.id,
                productNameForLog = item.nameAr.ifBlank { item.nameEn },
                actorDisplayName = actorName
            )
            res.fold(
                onSuccess = {
                    val confirmed = original?.let { buildManagedMasterItem(it, null) }
                        ?: item.copy(hasOverride = false, hidden = false, oldPrice = null, overrideRecord = null)
                    finishRowUpdate(item.stableRowKey, confirmed)
                    onCatalogMutated()
                    emitToast(
                        if (isArabic) "تم استعادة بيانات الدواء الأصلية" else "Restored original catalog data",
                        isError = false
                    )
                },
                onFailure = { err ->
                    rollbackRowUpdate(item.stableRowKey, snapshotItems, err, isArabic)
                }
            )
        }
    }

    fun saveCustomProduct(
        draft: CustomProductRecord,
        isEdit: Boolean,
        actorName: String,
        isArabic: Boolean,
        onSuccessDone: () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = if (isEdit) {
                managementRepo.updateCustomProduct(draft, actorName)
            } else {
                managementRepo.createCustomProduct(draft, actorName)
            }
            res.fold(
                onSuccess = {
                    onCatalogMutated()
                    emitToast(
                        if (isArabic) {
                            if (isEdit) "تم حفظ تعديلات المنتج" else "تم إضافة الدواء الجديد بنجاح"
                        } else {
                            if (isEdit) "Product updated" else "New medicine added live"
                        },
                        isError = false
                    )
                    loadInitial(forceRefreshOverlays = false, debounceMs = 0L)
                    onSuccessDone()
                },
                onFailure = { err ->
                    handleMutationError(err, isArabic)
                }
            )
        }
    }

    // -------------------------------------------------------------------------
    // Activity Log, Bulk Import & Category % Pricing
    // -------------------------------------------------------------------------

    fun loadActivityLog(isArabic: Boolean) {
        _uiState.update { it.copy(isLoadingActivityLog = true, activityLogError = null) }
        viewModelScope.launch(Dispatchers.IO) {
            managementRepo.fetchActivityLog(limit = 60).fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            activityLog = list,
                            isLoadingActivityLog = false,
                            activityLogError = null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingActivityLog = false,
                            activityLogError = friendlyErrorMessage(err, isArabic)
                        )
                    }
                    if (err is PharmacistAuthRequiredException) {
                        _uiState.update { it.copy(needsGoogleAuthPrompt = true) }
                    }
                }
            )
        }
    }

    fun generateBulkTemplateCsv(): String = managementRepo.generateBulkTemplateCsv()

    fun clearBulkPreview() {
        _uiState.update { it.copy(bulkPreview = null, bulkProgress = null) }
    }

    fun parseBulkImportUri(context: Context, uri: Uri, fileName: String, isArabic: Boolean) {
        bulkJob?.cancel()
        _uiState.update { it.copy(isParsingBulkFile = true, bulkPreview = null) }
        bulkJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IOException("Unable to read selected file.")
                val preview = managementRepo.parseAndValidateBulkFile(fileName, bytes)
                _uiState.update { it.copy(isParsingBulkFile = false, bulkPreview = preview) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isParsingBulkFile = false,
                        bulkPreview = BulkImportPreviewResult(
                            fileName = fileName,
                            rows = emptyList(),
                            parseError = e.message ?: if (isArabic) "فشل قراءة الملف" else "Failed to parse file"
                        )
                    )
                }
            }
        }
    }

    fun applyBulkImport(actorName: String, isArabic: Boolean, onCompleted: () -> Unit) {
        val rows = _uiState.value.bulkPreview?.rows ?: return
        if (rows.none { it.isValid }) return
        bulkJob?.cancel()
        _uiState.update { it.copy(isApplyingBulkImport = true, bulkProgress = 0 to rows.count { r -> r.isValid }) }
        bulkJob = viewModelScope.launch(Dispatchers.IO) {
            val res = managementRepo.applyBulkImport(
                rows = rows,
                actorDisplayName = actorName,
                onProgress = { done, total ->
                    _uiState.update { it.copy(bulkProgress = done to total) }
                }
            )
            _uiState.update { it.copy(isApplyingBulkImport = false, bulkProgress = null) }
            res.fold(
                onSuccess = { (overridesCount, customsCount) ->
                    onCatalogMutated()
                    emitToast(
                        if (isArabic) {
                            "تم الاستيراد: تعديل $overridesCount وإضافة $customsCount"
                        } else {
                            "Imported: $overridesCount overrides, $customsCount new products"
                        },
                        isError = false
                    )
                    clearBulkPreview()
                    loadInitial(forceRefreshOverlays = false, debounceMs = 0L)
                    onCompleted()
                },
                onFailure = { err -> handleMutationError(err, isArabic) }
            )
        }
    }

    fun applyCategoryPricePercentage(
        category: DawakCatalogCategory,
        percentDelta: Double,
        actorName: String,
        isArabic: Boolean,
        onCompleted: () -> Unit
    ) {
        categoryPriceJob?.cancel()
        _uiState.update { it.copy(isApplyingCategoryPrice = true, categoryPriceProgress = 0 to 1) }
        categoryPriceJob = viewModelScope.launch(Dispatchers.IO) {
            val res = managementRepo.applyCategoryPricePercentage(
                category = category,
                percentDelta = percentDelta,
                actorDisplayName = actorName,
                onProgress = { done, total ->
                    _uiState.update { it.copy(categoryPriceProgress = done to total) }
                }
            )
            _uiState.update { it.copy(isApplyingCategoryPrice = false, categoryPriceProgress = null) }
            res.fold(
                onSuccess = { count ->
                    onCatalogMutated()
                    emitToast(
                        if (isArabic) {
                            "تم تحديث أسعار $count منتج في قسم ${category.labelAr}"
                        } else {
                            "Updated prices for $count items in ${category.labelEn}"
                        },
                        isError = false
                    )
                    loadInitial(forceRefreshOverlays = false, debounceMs = 0L)
                    onCompleted()
                },
                onFailure = { err -> handleMutationError(err, isArabic) }
            )
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun applyOptimisticRowUpdate(rowKey: String, updated: ManagedCatalogItem) {
        _uiState.update { st ->
            st.copy(
                items = st.items.map { if (it.stableRowKey == rowKey) updated else it },
                savingRowKeys = st.savingRowKeys + rowKey
            )
        }
    }

    private fun finishRowUpdate(rowKey: String, confirmed: ManagedCatalogItem) {
        val overrides = catalogRepo.getCachedOverridesSnapshot()
        val customs = catalogRepo.getCachedCustomProductsSnapshot()
        _uiState.update { st ->
            val updatedList = when (st.activeFilter) {
                ManagedCatalogFilter.MODIFIED -> {
                    if (confirmed.hasOverride && !confirmed.hidden) {
                        st.items.map { if (it.stableRowKey == rowKey) confirmed else it }
                    } else {
                        st.items.filterNot { it.stableRowKey == rowKey }
                    }
                }
                ManagedCatalogFilter.HIDDEN -> {
                    if (confirmed.hidden) {
                        st.items.map { if (it.stableRowKey == rowKey) confirmed else it }
                    } else {
                        st.items.filterNot { it.stableRowKey == rowKey }
                    }
                }
                else -> st.items.map { if (it.stableRowKey == rowKey) confirmed else it }
            }
            st.copy(
                items = updatedList,
                savingRowKeys = st.savingRowKeys - rowKey,
                modifiedCount = overrides.values.count { !it.hidden },
                hiddenCount = overrides.values.count { it.hidden },
                customCount = customs.size
            )
        }
    }

    private fun rollbackRowUpdate(
        rowKey: String,
        previousItems: List<ManagedCatalogItem>,
        error: Throwable,
        isArabic: Boolean
    ) {
        _uiState.update { st ->
            st.copy(
                items = previousItems,
                savingRowKeys = st.savingRowKeys - rowKey
            )
        }
        handleMutationError(error, isArabic)
    }

    private fun handleMutationError(error: Throwable, isArabic: Boolean) {
        Log.e(VM_TAG, "Catalog write error: ${error.javaClass.simpleName}: ${error.message}")
        if (error is PharmacistAuthRequiredException) {
            _uiState.update { it.copy(needsGoogleAuthPrompt = true) }
        }
        emitToast(friendlyErrorMessage(error, isArabic), isError = true)
    }

    private fun friendlyErrorMessage(error: Throwable, isArabic: Boolean): String = when (error) {
        is PharmacistAuthRequiredException -> if (isArabic) {
            "يرجى ربط حساب الصيدلي بـ Google أولاً لحفظ التعديلات بأمان"
        } else {
            "Please link your Pharmacist Google account first to save changes securely"
        }
        is PharmacistUnauthorizedException -> if (isArabic) {
            "هذا الحساب غير مصرح له بالتعديل (${error.statusCode}). تأكد من إضافة إيميلك في جدول الصيادلة وتفعيل Firebase Auth في Supabase"
        } else {
            "Account not authorized to edit (${error.statusCode}). Check pharmacist allowlist & Supabase Firebase Auth setup"
        }
        is CatalogTablesNotProvisionedException -> if (isArabic) {
            "جداول إدارة الأدوية غير مفعّلة بعد في Supabase — نفّذ كود SQL لمرة واحدة"
        } else {
            "Catalog management tables are not yet set up in Supabase — run the one-time SQL script"
        }
        is CatalogWriteException -> if (isArabic) {
            "تعذّر الحفظ (خطأ ${error.statusCode}). حاول مرة أخرى"
        } else {
            "Save failed (HTTP ${error.statusCode}). Please try again"
        }
        is IOException -> if (isArabic) {
            "تحقق من اتصال الإنترنت وحاول مرة أخرى"
        } else {
            "Check your internet connection and try again"
        }
        else -> if (isArabic) {
            "حدث خطأ أثناء الحفظ: ${error.message.orEmpty().take(80)}"
        } else {
            "Error saving changes: ${error.message.orEmpty().take(80)}"
        }
    }

    private fun buildManagedMasterItem(
        master: ProductEntity,
        override: CatalogOverrideRecord?
    ): ManagedCatalogItem {
        val effPrice = override?.price ?: master.price
        val effOldPrice = override?.oldPrice?.takeIf { it > effPrice + 0.009 }
        val effAvail = override?.available ?: (master.stock > 0)
        val effImage = when {
            override?.imageUrl == null -> master.imageUrl
            override.imageUrl.isBlank() -> ""
            else -> override.imageUrl
        }
        val cat = DawakCatalogCategory.fromRaw(master.categoryEn, master.subcategoryEn)
        return ManagedCatalogItem(
            id = master.id,
            isCustom = false,
            nameAr = master.nameAr,
            nameEn = master.nameEn,
            concentrationForm = master.dosageForm.ifBlank { master.strength },
            category = cat,
            packageType = "",
            strengthCode = master.barcode.ifBlank { master.stableKey },
            price = effPrice,
            oldPrice = effOldPrice,
            masterOriginalPrice = master.price,
            available = effAvail,
            hidden = override?.hidden ?: false,
            hasOverride = override != null,
            imageUrl = effImage,
            uses = emptyList(),
            updatedAt = override?.updatedAt.orEmpty(),
            updatedBy = override?.updatedBy.orEmpty(),
            masterProduct = master,
            overrideRecord = override,
            customRecord = null
        )
    }

    private fun CustomProductRecord.toManagedItem(): ManagedCatalogItem = ManagedCatalogItem(
        id = id,
        isCustom = true,
        nameAr = nameAr,
        nameEn = nameEn,
        concentrationForm = concentrationForm,
        category = DawakCatalogCategory.fromRaw(category),
        packageType = packageType,
        strengthCode = strengthCode,
        price = price,
        oldPrice = oldPrice?.takeIf { it > price + 0.009 },
        masterOriginalPrice = null,
        available = available,
        hidden = false,
        hasOverride = false,
        imageUrl = imageUrl.orEmpty(),
        uses = uses,
        updatedAt = updatedAt.ifBlank { createdAt },
        updatedBy = updatedBy,
        masterProduct = null,
        overrideRecord = null,
        customRecord = this
    )

    private fun matchesCustomFilter(
        rec: CustomProductRecord,
        category: DawakCatalogCategory?,
        normQuery: String
    ): Boolean {
        if (category != null && DawakCatalogCategory.fromRaw(rec.category) != category) return false
        if (normQuery.isEmpty()) return true
        val blob = SupabaseCatalogRepository.normalizeSearchTerm(
            "${rec.nameAr} ${rec.nameEn} ${rec.concentrationForm} ${rec.strengthCode} ${rec.uses.joinToString(" ")}"
        )
        return blob.contains(normQuery)
    }

    private fun matchesManagedFilter(
        item: ManagedCatalogItem,
        category: DawakCatalogCategory?,
        normQuery: String
    ): Boolean {
        if (category != null && item.category != category) return false
        if (normQuery.isEmpty()) return true
        val blob = SupabaseCatalogRepository.normalizeSearchTerm(
            "${item.nameAr} ${item.nameEn} ${item.concentrationForm} ${item.strengthCode} ${item.id} ${item.uses.joinToString(" ")}"
        )
        return blob.contains(normQuery)
    }

    private fun formatNum(value: Double): String = String.format(Locale.US, "%.2f", value)

    companion object {
        private const val PAGE_SIZE = 30
        const val FORM_UPLOAD_KEY = "form_upload"

        fun factory(
            application: Application,
            catalogRepo: SupabaseCatalogRepository,
            onCatalogMutated: () -> Unit
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CatalogManagementViewModel(application, catalogRepo, onCatalogMutated) as T
            }
        }
    }
}
