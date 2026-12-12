package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ProductEntity
import com.example.i18n.Strings
import com.example.ui.CatalogSectionPageState
import com.example.ui.components.CatalogCategoryOption
import com.example.ui.components.CatalogFilterBottomSheet
import com.example.ui.components.CatalogFilterCard
import com.example.ui.components.CatalogFilterState
import com.example.ui.components.CatalogSortBottomSheet
import com.example.ui.components.DawakEmptyState
import com.example.ui.components.LocalBottomNavContentPadding
import com.example.ui.components.ObserveScrollForBackgroundPerf
import com.example.ui.components.PillLoader
import com.example.ui.components.PillLoaderSize
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.computeCatalogPriceBounds
import com.example.ui.components.extractCatalogCategories
import com.example.ui.components.extractCatalogSubTypes
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlinx.coroutines.delay

private const val MEDICINES_PER_ROW = 10
private const val INITIAL_VISIBLE_ROWS = 3

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    section: String, // "medicine"
    products: List<ProductEntity>,
    initialCategory: String?,
    language: AppLanguage,
    strings: Strings,
    isProductsLoading: Boolean = false,
    scrollToTopTrigger: Int = 0,
    filterState: CatalogFilterState? = null,
    onFilterStateChange: ((CatalogFilterState) -> Unit)? = null,
    onOpenProduct: (ProductEntity) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    favoriteProductIds: Set<Long> = emptySet(),
    onToggleFavorite: (ProductEntity) -> Unit = {},
    sectionCatalogState: CatalogSectionPageState? = null,
    onLoadMore: () -> Unit = {},
    onRetry: () -> Unit = {},
    medicinesPaginatedItems: List<ProductEntity>? = null,
    medicinesSearchResults: List<ProductEntity>? = null,
    isMedicinesPageLoading: Boolean = false,
    isLoadingMoreMedicines: Boolean = false,
    hasMoreMedicines: Boolean = false,
    onLoadMoreMedicines: () -> Unit = {},
    onSearchMedicinesPrefix: (String) -> Unit = {},
    topBarInset: androidx.compose.ui.unit.Dp = 0.dp
) {
    val isDark = LocalIsDarkTheme.current
    val reducedMotion = rememberPrefersReducedMotion()
    val lifecycleOwner = LocalLifecycleOwner.current

    var isScreenVisible by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isScreenVisible = true
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> isScreenVisible = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var localState by remember(section) {
        mutableStateOf(
            filterState ?: CatalogFilterState(
                selectedCategory = if (section == "skincare") initialCategory.orEmpty() else ""
            )
        )
    }
    val effectiveState = filterState ?: localState

    fun updateFilterState(transform: (CatalogFilterState) -> CatalogFilterState) {
        val next = transform(effectiveState)
        if (onFilterStateChange != null) {
            onFilterStateChange(next)
        } else {
            localState = next
        }
    }

    var debouncedSearch by remember(section) { mutableStateOf(effectiveState.search) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val columnState = rememberLazyListState()
    ObserveScrollForBackgroundPerf(
        isScrollInProgress = columnState.isScrollInProgress,
        scrollIndex = columnState.firstVisibleItemIndex,
        scrollOffsetPx = columnState.firstVisibleItemScrollOffset
    )
    var isRetryingAfterError by remember { mutableStateOf(false) }
    var hasCompletedFirstLoad by remember { mutableStateOf(false) }

    LaunchedEffect(effectiveState.search) {
        if (effectiveState.search.isBlank()) {
            debouncedSearch = ""
        } else if (debouncedSearch != effectiveState.search) {
            delay(300)
            debouncedSearch = effectiveState.search
        }
    }

    val effectiveItems = sectionCatalogState?.items
        ?: medicinesPaginatedItems
        ?: products.filter { it.section == section }
    val effectiveIsLoadingInitial = sectionCatalogState?.isLoadingInitial
        ?: (isProductsLoading || isMedicinesPageLoading)
    val effectiveIsLoadingMore = sectionCatalogState?.isLoadingMore ?: isLoadingMoreMedicines
    val effectiveHasMore = sectionCatalogState?.hasMore ?: hasMoreMedicines
    val effectiveErrorAr = sectionCatalogState?.errorAr
    val effectiveIsFromCache = sectionCatalogState?.isFromCache ?: false
    val effectiveTotalCount = sectionCatalogState?.totalCount?.takeIf { it > 0 } ?: effectiveItems.size

    LaunchedEffect(effectiveIsLoadingInitial, effectiveItems.isNotEmpty()) {
        if (!effectiveIsLoadingInitial) {
            isRetryingAfterError = false
            if (effectiveItems.isNotEmpty()) {
                hasCompletedFirstLoad = true
            }
        }
    }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            columnState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(initialCategory, section) {
        if (section == "medicine" && effectiveState.selectedCategory.isNotEmpty()) {
            updateFilterState {
                it.copy(selectedCategory = "", currentPage = 0)
            }
        }
    }

    val categories = remember(effectiveItems) {
        extractCatalogCategories(effectiveItems)
    }

    val subTypeOptions = remember(section, effectiveItems, strings) {
        extractCatalogSubTypes(section, effectiveItems, strings)
    }

    val priceBounds = remember(effectiveItems) {
        computeCatalogPriceBounds(effectiveItems)
    }

    val displayedItems = remember(
        effectiveItems,
        effectiveState.selectedSubType,
        subTypeOptions,
        section
    ) {
        if (effectiveState.selectedSubType.isBlank()) {
            effectiveItems
        } else {
            val subTypeIsSubcat = subTypeOptions.firstOrNull { it.key == effectiveState.selectedSubType }?.isSubcategoryFallback == true
            effectiveItems.filter { p ->
                if (subTypeIsSubcat) {
                    p.subcategoryEn.equals(effectiveState.selectedSubType, ignoreCase = true) ||
                        p.subcategoryAr == effectiveState.selectedSubType
                } else if (section == "skincare") {
                    p.skinType.equals(effectiveState.selectedSubType, ignoreCase = true)
                } else {
                    p.dosageForm.equals(effectiveState.selectedSubType, ignoreCase = true)
                }
            }
        }
    }

    // Group ordered medicines into horizontal carousel rows of exactly 10 medicines each.
    val allMedicineRows = remember(displayedItems) {
        displayedItems.chunked(MEDICINES_PER_ROW)
    }

    // Show only the first 3 rows at start; reveal 1 additional row (10 medicines) when scrolling near the bottom.
    var visibleRowCount by remember(section) { mutableIntStateOf(INITIAL_VISIBLE_ROWS) }
    var pendingRevealNextRow by remember(section) { mutableStateOf(false) }

    LaunchedEffect(
        effectiveState.search,
        effectiveState.sortOption,
        effectiveState.inStockOnly,
        effectiveState.selectedSubType,
        effectiveState.minPrice,
        effectiveState.maxPrice
    ) {
        visibleRowCount = INITIAL_VISIBLE_ROWS
        pendingRevealNextRow = false
    }

    val visibleMedicineRows = remember(allMedicineRows, visibleRowCount) {
        allMedicineRows.take(visibleRowCount)
    }

    val nearBottomOfRows by remember {
        derivedStateOf {
            val layoutInfo = columnState.layoutInfo
            val totalCount = layoutInfo.totalItemsCount
            val lastVisibleIdx = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val hasScrolledDown = columnState.firstVisibleItemIndex > 0 || columnState.firstVisibleItemScrollOffset > 0
            hasScrolledDown && totalCount > 1 && lastVisibleIdx >= (totalCount - 1).coerceAtLeast(1)
        }
    }

    // When a network page arrives after reaching the bottom, reveal the next single row of 10.
    LaunchedEffect(allMedicineRows.size, pendingRevealNextRow) {
        if (pendingRevealNextRow && allMedicineRows.size > visibleRowCount) {
            visibleRowCount += 1
            pendingRevealNextRow = false
        }
    }

    LaunchedEffect(
        nearBottomOfRows,
        allMedicineRows.size,
        visibleRowCount,
        effectiveHasMore,
        effectiveIsLoadingMore,
        effectiveIsLoadingInitial
    ) {
        if (!nearBottomOfRows || effectiveIsLoadingInitial || displayedItems.isEmpty()) return@LaunchedEffect

        if (allMedicineRows.size > visibleRowCount) {
            visibleRowCount += 1
        } else if (effectiveHasMore && !effectiveIsLoadingMore) {
            pendingRevealNextRow = true
            if (sectionCatalogState != null) {
                onLoadMore()
            } else {
                onLoadMoreMedicines()
            }
        }
    }


    val activeFilterCount = effectiveState.secondaryFilterCount(priceBounds)
    val isPriceFilterActive = effectiveState.isPriceFilterActive(priceBounds)
    val isSearchingActive = effectiveState.search.isNotBlank() &&
        (effectiveIsLoadingInitial || effectiveState.search != debouncedSearch)

    val turquoiseRetryBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF19F0D0), Color(0xFF1AA7F0))
        )
    }
    val turquoiseRetryTextColor = Color(0xFF03154D)
    val bottomNavPadding = LocalBottomNavContentPadding.current
    com.example.ui.perf.ReportListScrollingToPerf(ownerKey = "catalog_$section", listState = columnState)
    val visibleRowKeys by remember(columnState) {
        derivedStateOf {
            columnState.layoutInfo.visibleItemsInfo.mapTo(HashSet()) { it.key }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        com.example.ui.components.DawakCatalogPatternBackground(
            pageTheme = if (section == "medicine") {
                com.example.ui.components.DawakPageBackgroundTheme.MEDICINES
            } else {
                com.example.ui.components.DawakPageBackgroundTheme.BODY
            },
            isScreenVisible = isScreenVisible,
            reducedMotion = reducedMotion
        )
        // Soft top-edge veil so the elevated TopAppBar blends seamlessly into the Medicines background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            if (isDark) DawakTokens.DarkBgTop.copy(alpha = 0.80f)
                            else DawakTokens.LightBgTop.copy(alpha = 0.72f),
                            Color.Transparent
                        )
                    )
                )
        )
        LazyColumn(
            state = columnState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("medicines_carousel_screen"),
            contentPadding = PaddingValues(
                top = topBarInset + 10.dp,
                bottom = maxOf(bottomNavPadding, 16.dp)
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "catalog_filter_header", contentType = "catalog_header") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    val liveCount = if (effectiveState.selectedSubType.isNotBlank()) {
                        displayedItems.size
                    } else {
                        effectiveTotalCount
                    }
                    if (section == "medicine") {
                        MedicinesOpeningCapsuleHeader(
                            search = effectiveState.search,
                            onSearchChange = { query ->
                                updateFilterState { it.copy(search = query, currentPage = 0) }
                            },
                            selectedCategory = effectiveState.selectedCategory,
                            categories = categories,
                            onSelectCategory = { cat ->
                                updateFilterState { it.copy(selectedCategory = cat, currentPage = 0) }
                            },
                            totalResultCount = liveCount,
                            isScreenVisible = isScreenVisible,
                            reducedMotion = reducedMotion,
                            language = language,
                            strings = strings
                        )
                    } else {
                        CatalogFilterCard(
                            section = section,
                            search = effectiveState.search,
                            onSearchChange = { query ->
                                updateFilterState { it.copy(search = query, currentPage = 0) }
                            },
                            selectedCategory = effectiveState.selectedCategory,
                            categories = categories,
                            onSelectCategory = { cat ->
                                updateFilterState { it.copy(selectedCategory = cat, currentPage = 0) }
                            },
                            totalResultCount = liveCount,
                            sortOption = effectiveState.sortOption,
                            onOpenSortSheet = { showSortSheet = true },
                            activeFilterCount = activeFilterCount,
                            onOpenFilterSheet = { showFilterSheet = true },
                            inStockOnly = effectiveState.inStockOnly,
                            onClearInStock = {
                                updateFilterState { it.copy(inStockOnly = false, currentPage = 0) }
                            },
                            selectedSubType = effectiveState.selectedSubType,
                            subTypeOptions = subTypeOptions,
                            onClearSubType = {
                                updateFilterState { it.copy(selectedSubType = "", currentPage = 0) }
                            },
                            isPriceFilterActive = isPriceFilterActive,
                            activeMinPrice = effectiveState.minPrice,
                            activeMaxPrice = effectiveState.maxPrice,
                            onClearPriceFilter = {
                                updateFilterState { it.copy(minPrice = null, maxPrice = null, currentPage = 0) }
                            },
                            language = language,
                            strings = strings,
                            products = if (effectiveItems.isNotEmpty()) effectiveItems else products
                        )
                    }
                }
            }

            // Small PillLoader directly under search bar while searching
            if (isSearchingActive) {
                item(key = "catalog_searching_pill_loader") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PillLoader(
                            size = PillLoaderSize.Small,
                            language = language
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (language == AppLanguage.AR) "جاري التحميل..." else "Loading...",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }
                }
            }

            // Network error / cached page fallback banner
            if (effectiveErrorAr != null && displayedItems.isNotEmpty() && !effectiveIsLoadingInitial) {
                item(key = "catalog_error_cache_banner") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        RoyalGlassCard(
                            cornerRadius = 18.dp,
                            isHighlighted = true,
                            accentColor = StatusError,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("catalog_cached_error_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "تعذّر التحميل، تحقق من الاتصال",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark)
                                    )
                                    if (effectiveIsFromCache) {
                                        Text(
                                            text = "يتم عرض آخر صفحة محفوظة مؤقتاً",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = dawakSecondaryTextColor(isDark)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(turquoiseRetryBrush)
                                        .clickable {
                                            isRetryingAfterError = true
                                            onRetry()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                        .testTag("catalog_banner_retry_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "إعادة المحاولة",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = turquoiseRetryTextColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (effectiveIsLoadingInitial && displayedItems.isEmpty()) {
                if (!isSearchingActive) {
                    item(key = "catalog_loading_pill_state") {
                        val loaderSize = if (isRetryingAfterError || hasCompletedFirstLoad) {
                            PillLoaderSize.Medium
                        } else {
                            PillLoaderSize.Large
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PillLoader(
                                size = loaderSize,
                                language = language
                            )
                            Text(
                                text = if (language == AppLanguage.AR) "جاري التحميل" else "Loading",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }
                    }
                }
            } else if (effectiveErrorAr != null && displayedItems.isEmpty()) {
                item(key = "catalog_error_empty_state") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        RoyalGlassCard(
                            cornerRadius = 20.dp,
                            isHighlighted = true,
                            accentColor = StatusError,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("catalog_error_state")
                        ) {
                            DawakEmptyState(
                                title = "تعذّر التحميل، تحقق من الاتصال",
                                modifier = Modifier.fillMaxWidth(),
                                action = {
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(turquoiseRetryBrush)
                                            .clickable {
                                                isRetryingAfterError = true
                                                onRetry()
                                            }
                                            .padding(horizontal = 22.dp, vertical = 11.dp)
                                            .testTag("catalog_error_retry_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "إعادة المحاولة",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = turquoiseRetryTextColor
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            } else if (displayedItems.isEmpty()) {
                item(key = "catalog_empty_state", contentType = "catalog_empty") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        RoyalGlassCard(
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("catalog_empty_state")
                        ) {
                            DawakEmptyState(
                                title = if (language == AppLanguage.AR) "لا توجد منتجات مطابقة لبحثك" else strings.noProductsMatchChoices,
                                modifier = Modifier.fillMaxWidth(),
                                action = {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (effectiveState.hasAnyFilterOrSearch(priceBounds)) {
                                            RoyalGradientButton(
                                                onClick = {
                                                    debouncedSearch = ""
                                                    updateFilterState { CatalogFilterState() }
                                                },
                                                cornerRadius = 14.dp,
                                                modifier = Modifier.testTag("catalog_empty_reset_button")
                                            ) {
                                                Text(
                                                    text = strings.resetFiltersAction,
                                                    fontWeight = FontWeight.Bold,
                                                    color = DawakWhite
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 44.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(turquoiseRetryBrush)
                                                .clickable {
                                                    isRetryingAfterError = true
                                                    onRetry()
                                                }
                                                .padding(horizontal = 18.dp, vertical = 10.dp)
                                                .testTag("catalog_empty_retry_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "إعادة المحاولة",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = turquoiseRetryTextColor
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                // Vertical stacked Center Focus 3D carousel rows (10 medicines per row, uniform simple title)
                itemsIndexed(
                    items = visibleMedicineRows,
                    key = { rowIdx, rowItems -> "med_carousel_row_${rowIdx}_${rowItems.firstOrNull()?.id ?: 0L}" },
                    contentType = { _, _ -> "catalog_carousel_row" }
                ) { rowIdx, rowMedicines ->
                    val rowKey = "med_carousel_row_${rowIdx}_${rowMedicines.firstOrNull()?.id ?: 0L}"
                    MedicineCenterFocusRow(
                        rowIndex = rowIdx,
                        rowKey = rowKey,
                        medicines = rowMedicines,
                        isScreenVisible = isScreenVisible,
                        isRowVisible = rowKey in visibleRowKeys,
                        isSearchOrFilterActive = effectiveState.hasAnyFilterOrSearch(priceBounds),
                        reducedMotion = reducedMotion,
                        language = language,
                        strings = strings,
                        favoriteProductIds = favoriteProductIds,
                        onOpenProduct = onOpenProduct,
                        onAddToCart = onAddToCart,
                        onToggleFavorite = onToggleFavorite,
                        onHorizontalScrollStateChanged = { _ -> },
                        onApproachingEnd = {
                            if (rowIdx >= visibleMedicineRows.lastIndex - 1) {
                                if (allMedicineRows.size > visibleRowCount) {
                                    visibleRowCount += 1
                                } else if (effectiveHasMore && !effectiveIsLoadingMore) {
                                    pendingRevealNextRow = true
                                    if (sectionCatalogState != null) {
                                        onLoadMore()
                                    } else {
                                        onLoadMoreMedicines()
                                    }
                                }
                            }
                        }
                    )
                }

                if (effectiveIsLoadingMore) {
                    item(key = "catalog_load_more_spinner", contentType = "catalog_spinner") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            PillLoader(
                                size = PillLoaderSize.Small,
                                language = language
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        CatalogSortBottomSheet(
            currentSort = effectiveState.sortOption,
            strings = strings,
            onSelectSort = { opt ->
                updateFilterState { it.copy(sortOption = opt, currentPage = 0) }
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false }
        )
    }

    if (showFilterSheet) {
        CatalogFilterBottomSheet(
            section = section,
            sectionProducts = effectiveItems,
            debouncedSearch = debouncedSearch,
            selectedCategory = effectiveState.selectedCategory,
            initialInStockOnly = effectiveState.inStockOnly,
            initialSubType = effectiveState.selectedSubType,
            initialMinPrice = effectiveState.minPrice,
            initialMaxPrice = effectiveState.maxPrice,
            priceBounds = priceBounds,
            subTypeOptions = subTypeOptions,
            language = language,
            strings = strings,
            onApply = { inStock, subType, minP, maxP ->
                updateFilterState {
                    it.copy(
                        inStockOnly = inStock,
                        selectedSubType = subType,
                        minPrice = minP,
                        maxPrice = maxP,
                        currentPage = 0
                    )
                }
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }
}
