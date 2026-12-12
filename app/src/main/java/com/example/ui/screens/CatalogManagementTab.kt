package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.credentials.CredentialManager
import com.example.data.staff.StaffPermissions
import com.example.data.supabase.DawakCatalogCategory
import com.example.data.supabase.ManagedCatalogFilter
import com.example.data.supabase.ManagedCatalogItem
import com.example.i18n.Strings
import com.example.ui.CatalogManagementUiState
import com.example.ui.CatalogManagementViewModel
import com.example.ui.components.DawakEmptyState
import com.example.ui.components.DawakTextField
import com.example.ui.components.ProductImageBox
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalStatusBadge
import com.example.ui.components.formatPrice
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentPurpleTop
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakPriceColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.util.onInteractiveGoogleSignInClicked
import java.io.File
import java.util.Locale

@Composable
fun CatalogManagementTab(
    uiState: CatalogManagementUiState,
    viewModel: CatalogManagementViewModel,
    actorName: String,
    isOwnerRole: Boolean,
    language: AppLanguage,
    strings: Strings,
    staffPermissions: StaffPermissions? = null
) {
    // TODO(Phase-Supabase-Staff-RLS): Server-side Supabase RLS policies for per-staff writes to
    // catalog_overrides, custom_products, and product-images will be added in a later phase.
    val canEditProducts = isOwnerRole || (staffPermissions?.productsEdit == true)
    val canDeleteProducts = isOwnerRole || (staffPermissions?.productsDelete == true)
    val canEditPrices = isOwnerRole || (staffPermissions?.prices == true)
    val canToggleAvailability = isOwnerRole || (staffPermissions?.availability == true)
    val canBulkImport = isOwnerRole || (staffPermissions?.importCatalog == true)

    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val isArabic = language == AppLanguage.AR
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val listState = rememberLazyListState()

    // Dialog states
    var priceEditTarget by remember { mutableStateOf<ManagedCatalogItem?>(null) }
    var photoEditTarget by remember { mutableStateOf<ManagedCatalogItem?>(null) }
    var showAddForm by remember { mutableStateOf(false) }
    var editingCustomItem by remember { mutableStateOf<ManagedCatalogItem?>(null) }
    var showBulkImportDialog by remember { mutableStateOf(false) }
    var showCategoryPriceDialog by remember { mutableStateOf(false) }
    var showActivityLogDialog by remember { mutableStateOf(false) }
    var pendingDeleteOrHideTarget by remember { mutableStateOf<ManagedCatalogItem?>(null) }

    // Form photo upload state
    var formImageUrlCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }

    // Camera / Gallery target state surviving configuration changes
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingImageTargetMode by rememberSaveable { mutableStateOf("") } // "row" or "form"
    var pendingImageTargetRowKey by rememberSaveable { mutableStateOf<String?>(null) }

    // Initial load when entering the tab
    LaunchedEffect(Unit) {
        viewModel.loadInitial(forceRefreshOverlays = true)
    }

    // Show toast events cleanly
    LaunchedEffect(uiState.toastEvent) {
        val event = uiState.toastEvent ?: return@LaunchedEffect
        Toast.makeText(context, event.second, if (uiState.isErrorToast) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
        viewModel.consumeToast()
    }

    // Infinite scroll trigger for master catalog pagination
    val shouldLoadMore by remember(listState, uiState.items.size, uiState.hasMore) {
        derivedStateOf {
            if (!uiState.hasMore || uiState.items.isEmpty()) false
            else {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= (uiState.items.size - 5).coerceAtLeast(0)
            }
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            viewModel.loadMore()
        }
    }

    fun dispatchPickedImageUri(uri: Uri) {
        if (pendingImageTargetMode == "form") {
            val cb = formImageUrlCallback
            viewModel.uploadImageForForm(context, uri, isArabic) { uploadedUrl ->
                cb?.invoke(uploadedUrl)
            }
        } else {
            val targetKey = pendingImageTargetRowKey
            val targetItem = uiState.items.firstOrNull { it.stableRowKey == targetKey } ?: photoEditTarget
            if (targetItem != null) {
                viewModel.uploadProductImageForRow(context, targetItem, uri, actorName, isArabic)
            }
        }
        photoEditTarget = null
    }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            dispatchPickedImageUri(uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uriStr = pendingCameraUriString
        pendingCameraUriString = null
        if (success && !uriStr.isNullOrBlank()) {
            dispatchPickedImageUri(Uri.parse(uriStr))
        }
    }

    fun launchCameraNow() {
        runCatching {
            val dir = File(context.cacheDir, "chat_media").apply { mkdirs() }
            val photoFile = File(dir, "dawak_product_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            pendingCameraUriString = uri.toString()
            takePictureLauncher.launch(uri)
        }.onFailure { err ->
            Toast.makeText(
                context,
                if (isArabic) "تعذّر فتح الكاميرا: ${err.message}" else "Could not open camera: ${err.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraNow()
        } else {
            Toast.makeText(
                context,
                if (isArabic) "إذن الكاميرا مطلوب لالتقاط صورة المنتج" else "Camera permission is required to capture photos",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun startGalleryPick(mode: String, rowKey: String?) {
        pendingImageTargetMode = mode
        pendingImageTargetRowKey = rowKey
        runCatching {
            galleryPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.onFailure {
            Toast.makeText(
                context,
                if (isArabic) "تعذّر فتح معرض الصور" else "Could not open gallery",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun startCameraCapture(mode: String, rowKey: String?) {
        pendingImageTargetMode = mode
        pendingImageTargetRowKey = rowKey
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraNow()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // SAF launchers for Bulk CSV template download & Excel/CSV file import
    val templateExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val csv = viewModel.generateBulkTemplateCsv()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(
                    context,
                    if (isArabic) "تم حفظ نموذج CSV بنجاح" else "CSV template saved successfully",
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure {
                Toast.makeText(
                    context,
                    if (isArabic) "تعذّر حفظ النموذج" else "Failed to save template",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val bulkFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = resolveFileNameFromUri(context, uri)
            viewModel.parseBulkImportUri(context, uri, fileName, isArabic)
        }
    }

    val launchGooglePharmacistSignIn: () -> Unit = {
        onInteractiveGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = coroutineScope,
            onAuthSuccess = {
                viewModel.refreshFirebaseAuthStatus()
                viewModel.loadInitial(forceRefreshOverlays = true)
                Toast.makeText(
                    context,
                    if (isArabic) "تم ربط حساب الصيدلي السحابي بنجاح" else "Pharmacist cloud account linked",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onAuthError = { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("catalog_management_list"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Hero Royal Blue Glass Summary + KPI Strip
        item(key = "catalog_mgmt_hero") {
            CatalogManagementHeroCard(
                uiState = uiState,
                isDark = isDark,
                isArabic = isArabic,
                strings = strings,
                onRefresh = { viewModel.loadInitial(forceRefreshOverlays = true) }
            )
        }

        // 2. Cloud Authorization Banner (Firebase Third-Party Auth for Supabase RLS)
        item(key = "catalog_mgmt_auth") {
            PharmacistCloudAuthBanner(
                uiState = uiState,
                isDark = isDark,
                isArabic = isArabic,
                strings = strings,
                onLinkGoogle = launchGooglePharmacistSignIn
            )
        }

        // 3. Quick Actions Strip (gated by owner / staff permissions)
        if (canEditProducts || canBulkImport || isOwnerRole) {
            item(key = "catalog_mgmt_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canEditProducts) {
                        RoyalGradientButton(
                            onClick = {
                                editingCustomItem = null
                                showAddForm = true
                            },
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("catalog_add_new_medicine_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = DawakWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.addNewMedicineAction,
                                color = DawakWhite,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (canBulkImport) {
                        CatalogQuickActionGlassChip(
                            label = strings.bulkImportAction,
                            icon = Icons.Filled.UploadFile,
                            accent = AccentTurquoise,
                            isDark = isDark,
                            testTag = "catalog_bulk_import_btn",
                            onClick = { showBulkImportDialog = true }
                        )

                        CatalogQuickActionGlassChip(
                            label = strings.categoryPriceAdjustAction,
                            icon = Icons.Filled.Percent,
                            accent = AccentGold,
                            isDark = isDark,
                            testTag = "catalog_category_percent_btn",
                            onClick = { showCategoryPriceDialog = true }
                        )
                    }

                    if (isOwnerRole) {
                        CatalogQuickActionGlassChip(
                            label = strings.activityLogAction,
                            icon = Icons.Filled.History,
                            accent = AccentPurpleTop,
                            isDark = isDark,
                            testTag = "catalog_activity_log_btn",
                            onClick = {
                                showActivityLogDialog = true
                                viewModel.loadActivityLog(isArabic)
                            }
                        )
                    }
                }
            }
        }

        // 4. Search Bar + Filter Chips + Category Chips
        item(key = "catalog_mgmt_search_filters") {
            RoyalGlassCard(
                cornerRadius = 20.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DawakTextField(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.onSearchQueryChanged(it) },
                        placeholder = strings.catalogSearchPlaceholder,
                        leadingIcon = Icons.Filled.Search,
                        inputTestTag = "catalog_mgmt_search_input",
                        trailingContent = if (uiState.searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { viewModel.onSearchQueryChanged("") },
                                    modifier = Modifier.testTag("catalog_mgmt_clear_search")
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = strings.cancel)
                                }
                            }
                        } else null,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Status filter chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val filters = listOf(
                            ManagedCatalogFilter.ALL to strings.filterAll,
                            ManagedCatalogFilter.MODIFIED to "${strings.filterModifiedLabel} (${uiState.modifiedCount})",
                            ManagedCatalogFilter.CUSTOM to "${strings.filterCustomLabel} (${uiState.customCount})",
                            ManagedCatalogFilter.OUT_OF_STOCK to strings.filterOutOfStockLabel,
                            ManagedCatalogFilter.HIDDEN to "${strings.filterHiddenLabel} (${uiState.hiddenCount})"
                        )
                        filters.forEach { (filter, label) ->
                            val selected = uiState.activeFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.onFilterSelected(filter) },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DawakBrightBlue.copy(alpha = if (isDark) 0.34f else 0.18f),
                                    selectedLabelColor = if (isDark) DawakWhite else DawakPrimaryBlue,
                                    containerColor = Color.Transparent
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = DawakBrightBlue.copy(alpha = 0.24f),
                                    selectedBorderColor = DawakBrightBlue
                                ),
                                modifier = Modifier.testTag("catalog_filter_${filter.name.lowercase(Locale.ROOT)}")
                            )
                        }
                    }

                    // Category filter chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = uiState.selectedCategory == null,
                            onClick = { viewModel.onCategorySelected(null) },
                            label = {
                                Text(
                                    text = strings.allCategories,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                        DawakCatalogCategory.entries.forEach { cat ->
                            val selected = uiState.selectedCategory == cat
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.onCategorySelected(if (selected) null else cat) },
                                label = {
                                    Text(
                                        text = if (isArabic) cat.labelAr else cat.labelEn,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // 5. Loading Skeletons / Offline Error / Empty State / Product Rows
        if (uiState.isLoadingInitial && uiState.items.isEmpty()) {
            items(6, key = { "skeleton_$it" }) {
                CatalogSkeletonRow(isDark = isDark)
            }
        } else if (!uiState.errorMessage.isNullOrBlank() && uiState.items.isEmpty()) {
            item(key = "catalog_error_state") {
                RoyalGlassCard(
                    cornerRadius = 22.dp,
                    accentColor = StatusError,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = StatusError,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = if (isArabic) "تعذّر تحميل الكتالوج السحابي" else "Could not load cloud catalog",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                        RoyalGradientButton(
                            onClick = { viewModel.loadInitial(forceRefreshOverlays = true) },
                            cornerRadius = 14.dp,
                            modifier = Modifier.testTag("catalog_retry_btn")
                        ) {
                            Text(strings.retryLoadingAction, color = DawakWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (uiState.items.isEmpty()) {
            item(key = "catalog_empty_state") {
                DawakEmptyState(
                    title = strings.noProductsFound,
                    subtitle = if (isArabic) {
                        "جرّب تعديل البحث أو الفلتر، أو أضف دواءً جديداً مباشرة من الزر بالأعلى."
                    } else {
                        "Try adjusting your search or filter, or add a new medicine directly above."
                    }
                )
            }
        } else {
            items(
                items = uiState.items,
                key = { it.stableRowKey }
            ) { item ->
                ManagedProductGlassRow(
                    item = item,
                    isSaving = item.stableRowKey in uiState.savingRowKeys,
                    uploadProgress = uiState.imageUploadProgress[item.stableRowKey],
                    isDark = isDark,
                    isArabic = isArabic,
                    strings = strings,
                    canEditPrices = canEditPrices,
                    canEditProducts = canEditProducts,
                    canToggleAvailability = canToggleAvailability,
                    canDeleteProducts = canDeleteProducts,
                    onTapPrice = { if (canEditPrices) priceEditTarget = item },
                    onTapPhoto = { if (canEditProducts) photoEditTarget = item },
                    onToggleAvailable = { avail ->
                        if (canToggleAvailability) {
                            viewModel.toggleAvailability(item, avail, actorName, isArabic)
                        }
                    },
                    onEditCustom = {
                        if (canEditProducts) {
                            editingCustomItem = item
                            showAddForm = true
                        }
                    },
                    onResetOriginal = {
                        if (canEditProducts || canEditPrices) {
                            viewModel.resetMasterToOriginal(item, actorName, isArabic)
                        }
                    },
                    onHideOrDelete = {
                        if (canDeleteProducts) {
                            pendingDeleteOrHideTarget = item
                        }
                    }
                )
            }

            if (uiState.isLoadingMore) {
                item(key = "catalog_loading_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = DawakBrightBlue,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Dialogs & Sheets
    // -------------------------------------------------------------------------

    priceEditTarget?.let { target ->
        InlinePriceEditDialog(
            item = target,
            isArabic = isArabic,
            strings = strings,
            onDismiss = { priceEditTarget = null },
            onConfirm = { newPrice, newOldPrice ->
                viewModel.saveInlinePrice(target, newPrice, newOldPrice, actorName, isArabic)
                priceEditTarget = null
            }
        )
    }

    photoEditTarget?.let { target ->
        ProductPhotoActionDialog(
            item = target,
            uploadProgress = uiState.imageUploadProgress[target.stableRowKey],
            isArabic = isArabic,
            strings = strings,
            onDismiss = { photoEditTarget = null },
            onPickGallery = { startGalleryPick("row", target.stableRowKey) },
            onTakeCamera = { startCameraCapture("row", target.stableRowKey) },
            onRemovePhoto = {
                viewModel.removeProductImageForRow(target, actorName, isArabic)
                photoEditTarget = null
            }
        )
    }

    if (showAddForm) {
        CustomProductFormDialog(
            editingItem = editingCustomItem,
            formUploadProgress = uiState.imageUploadProgress[CatalogManagementViewModel.FORM_UPLOAD_KEY],
            isArabic = isArabic,
            strings = strings,
            onPickGalleryForForm = { onUrlReady ->
                formImageUrlCallback = onUrlReady
                startGalleryPick("form", null)
            },
            onTakeCameraForForm = { onUrlReady ->
                formImageUrlCallback = onUrlReady
                startCameraCapture("form", null)
            },
            onDismiss = {
                showAddForm = false
                editingCustomItem = null
            },
            onSave = { record, isEdit ->
                viewModel.saveCustomProduct(
                    draft = record,
                    isEdit = isEdit,
                    actorName = actorName,
                    isArabic = isArabic
                ) {
                    showAddForm = false
                    editingCustomItem = null
                }
            }
        )
    }

    pendingDeleteOrHideTarget?.let { target ->
        ConfirmHideOrDeleteDialog(
            item = target,
            isArabic = isArabic,
            strings = strings,
            onDismiss = { pendingDeleteOrHideTarget = null },
            onConfirm = {
                viewModel.toggleHideMasterOrDeleteCustom(target, actorName, isArabic)
                pendingDeleteOrHideTarget = null
            }
        )
    }

    if (showBulkImportDialog) {
        BulkImportDialog(
            uiState = uiState,
            isArabic = isArabic,
            strings = strings,
            onDownloadTemplate = {
                templateExportLauncher.launch("dawak_catalog_template.csv")
            },
            onPickFile = {
                bulkFilePickerLauncher.launch(
                    arrayOf(
                        "text/csv",
                        "text/comma-separated-values",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/vnd.ms-excel",
                        "*/*"
                    )
                )
            },
            onApply = {
                viewModel.applyBulkImport(actorName, isArabic) {
                    showBulkImportDialog = false
                }
            },
            onDismiss = {
                viewModel.clearBulkPreview()
                showBulkImportDialog = false
            }
        )
    }

    if (showCategoryPriceDialog) {
        CategoryPercentagePriceDialog(
            isApplying = uiState.isApplyingCategoryPrice,
            progress = uiState.categoryPriceProgress,
            isArabic = isArabic,
            strings = strings,
            onDismiss = { if (!uiState.isApplyingCategoryPrice) showCategoryPriceDialog = false },
            onApply = { cat, pct ->
                viewModel.applyCategoryPricePercentage(cat, pct, actorName, isArabic) {
                    showCategoryPriceDialog = false
                }
            }
        )
    }

    if (showActivityLogDialog) {
        CatalogActivityLogDialog(
            entries = uiState.activityLog,
            isLoading = uiState.isLoadingActivityLog,
            error = uiState.activityLogError,
            isArabic = isArabic,
            strings = strings,
            onRefresh = { viewModel.loadActivityLog(isArabic) },
            onDismiss = { showActivityLogDialog = false }
        )
    }
}

@Composable
private fun CatalogManagementHeroCard(
    uiState: CatalogManagementUiState,
    isDark: Boolean,
    isArabic: Boolean,
    strings: Strings,
    onRefresh: () -> Unit
) {
    RoyalGlassCard(
        cornerRadius = 24.dp,
        isHighlighted = true,
        accentColor = DawakBrightBlue,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.manageMedicinesTab,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = dawakHeadingColor(isDark)
                    )
                    Text(
                        text = strings.manageMedicinesSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(DawakBrightBlue.copy(alpha = if (isDark) 0.24f else 0.12f))
                        .testTag("catalog_mgmt_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = strings.retryLoadingAction,
                        tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CatalogKpiTile(
                    label = if (isArabic) "الكتالوج" else "Catalog",
                    value = String.format(Locale.US, "%,d", uiState.totalMasterCount),
                    accent = DawakBrightBlue,
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                CatalogKpiTile(
                    label = strings.badgeModified,
                    value = uiState.modifiedCount.toString(),
                    accent = AccentCyan,
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                CatalogKpiTile(
                    label = strings.badgeCustom,
                    value = uiState.customCount.toString(),
                    accent = AccentPurpleTop,
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                CatalogKpiTile(
                    label = strings.badgeHidden,
                    value = uiState.hiddenCount.toString(),
                    accent = StatusWarning,
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CatalogKpiTile(
    label: String,
    value: String,
    accent: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = if (isDark) 0.16f else 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.34f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (isDark) DawakWhite else DawakDarkNavy,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PharmacistCloudAuthBanner(
    uiState: CatalogManagementUiState,
    isDark: Boolean,
    isArabic: Boolean,
    strings: Strings,
    onLinkGoogle: () -> Unit
) {
    if (uiState.isFirebaseGoogleSignedIn) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = StatusSuccess.copy(alpha = if (isDark) 0.14f else 0.10f),
            border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = StatusSuccess,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${strings.linkedAsLabel} ${uiState.firebaseUserEmail ?: uiState.firebaseUid.orEmpty()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = dawakHeadingColor(isDark),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    } else {
        RoyalGlassCard(
            cornerRadius = 20.dp,
            isHighlighted = true,
            accentColor = AccentGold,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = AccentGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = strings.linkPharmacistGoogleTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                }
                Text(
                    text = strings.linkPharmacistGoogleSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark)
                )
                RoyalGradientButton(
                    onClick = onLinkGoogle,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_link_google_btn")
                ) {
                    Text(
                        text = strings.linkGoogleAccountButton,
                        color = DawakWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogQuickActionGlassChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) DawakDarkNavy.copy(alpha = 0.72f) else DawakWhite.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = dawakHeadingColor(isDark)
            )
        }
    }
}

@Composable
private fun ManagedProductGlassRow(
    item: ManagedCatalogItem,
    isSaving: Boolean,
    uploadProgress: Float?,
    isDark: Boolean,
    isArabic: Boolean,
    strings: Strings,
    canEditPrices: Boolean = true,
    canEditProducts: Boolean = true,
    canToggleAvailability: Boolean = true,
    canDeleteProducts: Boolean = true,
    onTapPrice: () -> Unit,
    onTapPhoto: () -> Unit,
    onToggleAvailable: (Boolean) -> Unit,
    onEditCustom: () -> Unit,
    onResetOriginal: () -> Unit,
    onHideOrDelete: () -> Unit
) {
    val cardAccent = when {
        item.hidden -> StatusWarning
        item.isCustom -> AccentPurpleTop
        item.hasOverride -> AccentCyan
        else -> DawakBrightBlue
    }
    val rowAlpha = if (item.hidden) 0.76f else 1f

    RoyalGlassCard(
        cornerRadius = 22.dp,
        isHighlighted = item.hasOverride || item.isCustom,
        accentColor = cardAccent,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(rowAlpha)
            .testTag("managed_product_card_${item.stableRowKey}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Tappable Product Thumbnail + Camera Badge + Upload Progress
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isDark) DawakDarkNavy.copy(alpha = 0.7f) else DawakSkyBlue.copy(alpha = 0.45f))
                        .border(1.dp, cardAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .then(if (canEditProducts) Modifier.clickable(onClick = onTapPhoto) else Modifier)
                        .testTag("managed_product_photo_${item.stableRowKey}"),
                    contentAlignment = Alignment.Center
                ) {
                    ProductImageBox(
                        imageUrl = item.imageUrl,
                        section = item.category.section,
                        contentDescription = item.nameAr.ifBlank { item.nameEn },
                        product = item.masterProduct,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (uploadProgress != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(DawakDarkNavy.copy(alpha = 0.74f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                progress = { uploadProgress.coerceIn(0.05f, 1f) },
                                color = AccentCyan,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    } else if (canEditProducts) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(DawakPrimaryBlue.copy(alpha = 0.92f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddAPhoto,
                                contentDescription = strings.productPhotoAction,
                                tint = DawakWhite,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                // Name, Form, Category & Status Badges
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.isCustom) {
                            RoyalStatusBadge(label = strings.badgeCustom, color = AccentPurpleTop)
                        } else if (item.hasOverride && !item.hidden) {
                            RoyalStatusBadge(label = strings.badgeModified, color = AccentCyan)
                        }
                        if (item.hidden) {
                            RoyalStatusBadge(label = strings.badgeHidden, color = StatusWarning)
                        }
                        Text(
                            text = "#${item.id}",
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }

                    Text(
                        text = item.nameAr.ifBlank { item.nameEn },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.nameEn.isNotBlank() && item.nameEn != item.nameAr) {
                        Text(
                            text = item.nameEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = dawakSecondaryTextColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val subtitleMeta = buildString {
                        append(if (isArabic) item.category.labelAr else item.category.labelEn)
                        if (item.concentrationForm.isNotBlank()) {
                            append(" • ")
                            append(item.concentrationForm)
                        }
                    }
                    Text(
                        text = subtitleMeta,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDark) DawakSkyBlue.copy(alpha = 0.8f) else DawakPrimaryBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isSaving && uploadProgress == null) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = DawakBrightBlue
                )
            }

            // Bottom Control Bar: Tappable Price + Availability Switch + Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Price Chip (tappable only when prices permission is granted)
                Surface(
                    onClick = onTapPrice,
                    enabled = canEditPrices,
                    shape = RoundedCornerShape(14.dp),
                    color = DawakBrightBlue.copy(alpha = if (isDark) 0.22f else 0.11f),
                    border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.36f)),
                    modifier = Modifier.testTag("managed_product_price_${item.stableRowKey}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = formatPrice(item.price, strings),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = dawakPriceColor(isDark)
                        )
                        item.oldPrice?.let { oldP ->
                            Text(
                                text = formatPrice(oldP, strings),
                                style = MaterialTheme.typography.labelSmall,
                                color = dawakSecondaryTextColor(isDark),
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                        if (canEditPrices) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = strings.editPriceDialogTitle,
                                tint = DawakBrightBlue,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Availability Toggle + Action Buttons (hidden when permission is absent)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (item.available) strings.available else strings.outOfStock,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (item.available) StatusSuccess else StatusError
                    )
                    if (canToggleAvailability) {
                        Spacer(Modifier.width(4.dp))
                        Switch(
                            checked = item.available,
                            onCheckedChange = onToggleAvailable,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DawakWhite,
                                checkedTrackColor = StatusSuccess,
                                uncheckedThumbColor = DawakWhite,
                                uncheckedTrackColor = StatusError.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.testTag("managed_product_avail_${item.stableRowKey}")
                        )
                    }

                    if (item.isCustom && canEditProducts) {
                        IconButton(
                            onClick = onEditCustom,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("managed_product_edit_${item.stableRowKey}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoFixHigh,
                                contentDescription = strings.editCustomMedicineTitle,
                                tint = AccentPurpleTop,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    } else if (!item.isCustom && item.hasOverride && (canEditProducts || canEditPrices)) {
                        IconButton(
                            onClick = onResetOriginal,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("managed_product_reset_${item.stableRowKey}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Restore,
                                contentDescription = strings.resetToOriginalAction,
                                tint = AccentCyan,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    if (canDeleteProducts) {
                        IconButton(
                            onClick = onHideOrDelete,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("managed_product_delete_${item.stableRowKey}")
                        ) {
                            Icon(
                                imageVector = when {
                                    item.isCustom -> Icons.Filled.DeleteOutline
                                    item.hidden -> Icons.Filled.Visibility
                                    else -> Icons.Filled.VisibilityOff
                                },
                                contentDescription = when {
                                    item.isCustom -> strings.deleteCustomProductAction
                                    item.hidden -> strings.showToCustomersAction
                                    else -> strings.hideFromCustomersAction
                                },
                                tint = when {
                                    item.isCustom -> StatusError
                                    item.hidden -> StatusSuccess
                                    else -> StatusWarning
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogSkeletonRow(isDark: Boolean) {
    val transition = rememberInfiniteTransition(label = "CatalogSkeletonShimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SkeletonAlpha"
    )
    val shimmerColor = if (isDark) DawakBrightBlue.copy(alpha = alpha * 0.4f) else DawakPrimaryBlue.copy(alpha = alpha * 0.25f)

    RoyalGlassCard(
        cornerRadius = 22.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(shimmerColor)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.35f)
                        .height(22.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(shimmerColor)
                )
            }
        }
    }
}

private fun resolveFileNameFromUri(context: android.content.Context, uri: Uri): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "catalog_import.csv" } ?: "catalog_import.csv"
}
