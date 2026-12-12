package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.filled.History
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ProductEntity
import com.example.i18n.Strings
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSubheadingColor
import com.example.util.SearchNormalizer
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

enum class CatalogSortOption {
    DEFAULT,
    NAME_ASC,
    NAME_DESC,
    PRICE_ASC,
    PRICE_DESC
}

data class CatalogFilterState(
    val search: String = "",
    val selectedCategory: String = "",
    val selectedSubType: String = "",
    val inStockOnly: Boolean = false,
    val minPrice: Float? = null,
    val maxPrice: Float? = null,
    val sortOption: CatalogSortOption = CatalogSortOption.DEFAULT,
    val currentPage: Int = 0
) {
    fun secondaryFilterCount(priceBounds: ClosedFloatingPointRange<Float>?): Int {
        var count = 0
        if (inStockOnly) count++
        if (selectedSubType.isNotEmpty()) count++
        if (isPriceFilterActive(priceBounds)) count++
        return count
    }

    fun isPriceFilterActive(priceBounds: ClosedFloatingPointRange<Float>?): Boolean {
        if (priceBounds == null || priceBounds.endInclusive <= priceBounds.start) return false
        val min = minPrice ?: return false
        val max = maxPrice ?: return false
        return min > priceBounds.start + 0.5f || max < priceBounds.endInclusive - 0.5f
    }

    fun hasAnyFilterOrSearch(priceBounds: ClosedFloatingPointRange<Float>?): Boolean =
        search.isNotBlank() ||
            selectedCategory.isNotEmpty() ||
            selectedSubType.isNotEmpty() ||
            inStockOnly ||
            isPriceFilterActive(priceBounds) ||
            sortOption != CatalogSortOption.DEFAULT
}

data class CatalogCategoryOption(
    val keyEn: String,
    val labelEn: String,
    val labelAr: String
)

data class CatalogSubTypeOption(
    val key: String,
    val labelEn: String,
    val labelAr: String,
    val isSubcategoryFallback: Boolean = false
)

fun extractCatalogCategories(sectionProducts: List<ProductEntity>): List<CatalogCategoryOption> =
    sectionProducts
        .filter { it.categoryEn.isNotBlank() || it.categoryAr.isNotBlank() }
        .groupBy { it.categoryEn.ifBlank { it.categoryAr } }
        .entries
        .sortedByDescending { it.value.size }
        .map { (key, items) ->
            val first = items.first()
            CatalogCategoryOption(
                keyEn = key,
                labelEn = first.categoryEn.ifBlank { first.categoryAr },
                labelAr = first.categoryAr.ifBlank { first.categoryEn }
            )
        }

fun extractCatalogSubTypes(
    section: String,
    sectionProducts: List<ProductEntity>,
    strings: Strings
): List<CatalogSubTypeOption> {
    if (section == "skincare") {
        val presentSkinTypes = sectionProducts
            .map { it.skinType.trim().lowercase(Locale.US) }
            .filter { it.isNotBlank() && it != "all" }
            .distinct()
        if (presentSkinTypes.isNotEmpty()) {
            val preferredOrder = listOf("oily", "dry", "sensitive", "combination", "acne")
            val ordered = preferredOrder.filter { it in presentSkinTypes } +
                presentSkinTypes.filterNot { it in preferredOrder }.sorted()
            return ordered.map { key ->
                val (en, ar) = when (key) {
                    "oily" -> "Oily" to "دهنية"
                    "dry" -> "Dry" to "جافة"
                    "sensitive" -> "Sensitive" to "حساسة"
                    "combination" -> "Combination" to "مختلطة"
                    "acne" -> "Acne-Prone" to "معرضة للحبوب"
                    else -> key.replaceFirstChar { it.uppercase() } to key
                }
                CatalogSubTypeOption(
                    key = key,
                    labelEn = if (key == "oily") strings.skinOily else en,
                    labelAr = ar,
                    isSubcategoryFallback = false
                )
            }
        }
        return sectionProducts
            .filter { it.subcategoryEn.isNotBlank() || it.subcategoryAr.isNotBlank() }
            .groupBy { it.subcategoryEn.ifBlank { it.subcategoryAr } }
            .entries
            .sortedByDescending { it.value.size }
            .map { (key, items) ->
                val first = items.first()
                CatalogSubTypeOption(
                    key = key,
                    labelEn = first.subcategoryEn.ifBlank { first.subcategoryAr },
                    labelAr = first.subcategoryAr.ifBlank { first.subcategoryEn },
                    isSubcategoryFallback = true
                )
            }
    } else {
        val forms = sectionProducts
            .map { it.dosageForm.trim() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
        if (forms.isNotEmpty()) {
            return forms.map { raw ->
                val (arLabel, enLabel) = splitBilingualForm(raw)
                CatalogSubTypeOption(
                    key = raw,
                    labelEn = enLabel,
                    labelAr = arLabel,
                    isSubcategoryFallback = false
                )
            }
        }
        return sectionProducts
            .filter { it.subcategoryEn.isNotBlank() || it.subcategoryAr.isNotBlank() }
            .groupBy { it.subcategoryEn.ifBlank { it.subcategoryAr } }
            .entries
            .sortedByDescending { it.value.size }
            .map { (key, items) ->
                val first = items.first()
                CatalogSubTypeOption(
                    key = key,
                    labelEn = first.subcategoryEn.ifBlank { first.subcategoryAr },
                    labelAr = first.subcategoryAr.ifBlank { first.subcategoryEn },
                    isSubcategoryFallback = true
                )
            }
    }
}

private fun splitBilingualForm(raw: String): Pair<String, String> {
    val paren = Regex("^(.+?)\\(([^)]+)\\)\\s*$").find(raw.trim())
    return if (paren != null) {
        val first = paren.groupValues[1].trim()
        val inside = paren.groupValues[2].trim()
        val firstHasArabic = first.any { it in '\u0600'..'\u06FF' }
        if (firstHasArabic) {
            first to inside
        } else {
            inside to first
        }
    } else {
        raw.trim() to raw.trim()
    }
}

fun computeCatalogPriceBounds(sectionProducts: List<ProductEntity>): ClosedFloatingPointRange<Float>? {
    val priced = sectionProducts.map { it.price }.filter { it > 0.0 && it.isFinite() }
    if (priced.isEmpty()) return null
    val min = floor(priced.min()).toFloat().coerceAtLeast(0f)
    val max = ceil(priced.max()).toFloat()
    return if (max > min) min..max else null
}

fun applyCatalogFiltersAndSort(
    sectionProducts: List<ProductEntity>,
    section: String,
    debouncedSearch: String,
    selectedCategory: String,
    selectedSubType: String,
    subTypeOptions: List<CatalogSubTypeOption>,
    inStockOnly: Boolean,
    minPrice: Float?,
    maxPrice: Float?,
    priceBounds: ClosedFloatingPointRange<Float>?,
    sortOption: CatalogSortOption,
    language: AppLanguage
): List<ProductEntity> {
    val normQuery = SearchNormalizer.normalizeForSearch(debouncedSearch)
    val subTypeIsSubcat = subTypeOptions.firstOrNull { it.key == selectedSubType }?.isSubcategoryFallback == true
    val priceActive = priceBounds != null &&
        minPrice != null &&
        maxPrice != null &&
        (minPrice > priceBounds.start + 0.5f || maxPrice < priceBounds.endInclusive - 0.5f)

    val filtered = sectionProducts.filter { p ->
        val matchesQuery = SearchNormalizer.matchesSearch(p, normQuery, alreadyNormalized = true)
        val matchesCat = selectedCategory.isEmpty() ||
            p.categoryEn.equals(selectedCategory, ignoreCase = true) ||
            p.categoryAr == selectedCategory
        val matchesSubType = if (selectedSubType.isEmpty()) {
            true
        } else if (subTypeIsSubcat) {
            p.subcategoryEn.equals(selectedSubType, ignoreCase = true) ||
                p.subcategoryAr == selectedSubType
        } else if (section == "skincare") {
            p.skinType.equals(selectedSubType, ignoreCase = true)
        } else {
            p.dosageForm.equals(selectedSubType, ignoreCase = true)
        }
        val matchesStock = !inStockOnly || p.stock > 0
        val matchesPrice = if (!priceActive) {
            true
        } else {
            p.price >= minPrice!!.toDouble() && p.price <= maxPrice!!.toDouble()
        }
        matchesQuery && matchesCat && matchesSubType && matchesStock && matchesPrice
    }

    return when (sortOption) {
        CatalogSortOption.DEFAULT -> filtered
        CatalogSortOption.NAME_ASC -> filtered.sortedBy {
            SearchNormalizer.normalizeForSearch(if (language == AppLanguage.AR) it.nameAr else it.nameEn)
        }
        CatalogSortOption.NAME_DESC -> filtered.sortedByDescending {
            SearchNormalizer.normalizeForSearch(if (language == AppLanguage.AR) it.nameAr else it.nameEn)
        }
        CatalogSortOption.PRICE_ASC -> filtered.sortedBy { it.price }
        CatalogSortOption.PRICE_DESC -> filtered.sortedByDescending { it.price }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogFilterCard(
    section: String,
    search: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: String,
    categories: List<CatalogCategoryOption>,
    onSelectCategory: (String) -> Unit,
    totalResultCount: Int,
    sortOption: CatalogSortOption,
    onOpenSortSheet: () -> Unit,
    activeFilterCount: Int,
    onOpenFilterSheet: () -> Unit,
    inStockOnly: Boolean,
    onClearInStock: () -> Unit,
    selectedSubType: String,
    subTypeOptions: List<CatalogSubTypeOption>,
    onClearSubType: () -> Unit,
    isPriceFilterActive: Boolean,
    activeMinPrice: Float?,
    activeMaxPrice: Float?,
    onClearPriceFilter: () -> Unit,
    language: AppLanguage,
    strings: Strings,
    products: List<ProductEntity> = emptyList(),
    showCategoryChips: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val chipRowState = rememberLazyListState()
    val layoutDirection = LocalLayoutDirection.current
    val context = LocalContext.current
    val uid = remember(context) { Firebase.auth.currentUser?.uid ?: "guest" }

    var isFocused by remember { mutableStateOf(false) }
    var recentSearches by remember { mutableStateOf(loadRecentSearches(context, uid)) }

    LaunchedEffect(search) {
        if (search.isNotBlank() && search.length >= 2) {
            saveRecentSearch(context, uid, search)
            recentSearches = loadRecentSearches(context, uid)
        }
    }

    val sectionProducts = remember(products, section) {
        products.filter { it.section == section }
    }

    val liveSuggestions = remember(sectionProducts, search) {
        if (search.isBlank()) emptyList()
        else {
            sectionProducts.filter { matchesSmartSearch(it, search) }.take(6)
        }
    }

    RoyalGlassCard(
        cornerRadius = 20.dp,
        isHighlighted = false,
        accentColor = DawakBrightBlue,
        modifier = modifier
            .fillMaxWidth()
            .testTag("catalog_filter_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1) Full-width search field with far-end filter sliders icon + active badge
            DawakTextField(
                value = search,
                onValueChange = onSearchChange,
                placeholder = if (section == "skincare") strings.searchSkincareHint else strings.searchMedicinesHint,
                leadingIcon = Icons.Filled.Search,
                leadingIconContentDescription = strings.searchHint,
                singleLine = true,
                inputTestTag = "catalog_search_input",
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (search.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.testTag("catalog_search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = strings.cancel,
                                    tint = dawakSecondaryTextColor(isDark)
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenFilterSheet,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("catalog_filter_button")
                        ) {
                            if (activeFilterCount > 0) {
                                Box(
                                    modifier = Modifier.size(34.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = strings.filterAction,
                                        tint = DawakBrightBlue
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = DawakBrightBlue,
                                        contentColor = DawakWhite,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                            .testTag("catalog_filter_badge")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "$activeFilterCount",
                                                fontSize = 10.sp,
                                                lineHeight = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = DawakWhite
                                            )
                                        }
                                    }
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = strings.filterAction,
                                    tint = dawakSecondaryTextColor(isDark)
                                )
                            }
                        }
                    }
                }
            )

            // Smart Search Dropdown Panel (Recent Searches when empty & focused; Live Suggestions when typing & focused)
            AnimatedVisibility(
                visible = isFocused && (search.isEmpty() && recentSearches.isNotEmpty() || search.isNotBlank() && liveSuggestions.isNotEmpty()),
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
            ) {
                RoyalGlassCard(
                    cornerRadius = 16.dp,
                    isHighlighted = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                        .testTag("smart_search_panel")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (search.isEmpty() && recentSearches.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (language == AppLanguage.AR) "عمليات البحث الأخيرة" else "Recent Searches",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark)
                                )
                                Text(
                                    text = if (language == AppLanguage.AR) "مسح الكل" else "Clear All",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DawakBrightBlue,
                                    modifier = Modifier
                                        .clickable {
                                            clearRecentSearches(context, uid)
                                            recentSearches = emptyList()
                                        }
                                        .testTag("clear_recent_searches")
                                        .padding(4.dp)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                recentSearches.forEach { term ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                onSearchChange(term)
                                                isFocused = false
                                            }
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.History,
                                            contentDescription = null,
                                            tint = dawakSecondaryTextColor(isDark),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = term,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = dawakHeadingColor(isDark),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        } else if (search.isNotBlank() && liveSuggestions.isNotEmpty()) {
                            Text(
                                text = if (language == AppLanguage.AR) "اقتراحات الأدوية الذكية" else "Smart Medicine Suggestions",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark),
                                modifier = Modifier.padding(bottom = 2.dp)
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                liveSuggestions.forEach { product ->
                                    val pName = if (language == AppLanguage.AR) product.nameAr else product.nameEn
                                    val pSub = if (language == AppLanguage.AR) product.categoryAr else product.categoryEn
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                onSearchChange(pName)
                                                saveRecentSearch(context, uid, pName)
                                                recentSearches = loadRecentSearches(context, uid)
                                                isFocused = false
                                            }
                                            .background(DawakBrightBlue.copy(alpha = if (isDark) 0.12f else 0.06f))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = null,
                                            tint = DawakBrightBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pName,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = dawakHeadingColor(isDark),
                                                maxLines = 1
                                            )
                                            if (pSub.isNotBlank()) {
                                                Text(
                                                    text = pSub,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = dawakSecondaryTextColor(isDark),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${product.price} EGP",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DawakBrightBlue
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2) Single scrollable row of category chips with soft edge fade & transform/opacity animation
            if (showCategoryChips) {
                LazyRow(
                    state = chipRowState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalEdgeFade(chipRowState, layoutDirection)
                        .testTag("catalog_category_row")
                ) {
                    item(key = "cat_all") {
                        CatalogCategoryChip(
                            label = strings.allCategories,
                            selected = selectedCategory.isEmpty(),
                            isDark = isDark,
                            onClick = { onSelectCategory("") },
                            modifier = Modifier.testTag("catalog_category_chip_all")
                        )
                    }
                    itemsIndexed(categories, key = { _, cat -> cat.keyEn }) { idx, cat ->
                        val isSelected = selectedCategory.equals(cat.keyEn, ignoreCase = true) ||
                            selectedCategory == cat.labelAr
                        CatalogCategoryChip(
                            label = if (language == AppLanguage.AR) cat.labelAr else cat.labelEn,
                            selected = isSelected,
                            isDark = isDark,
                            onClick = {
                                onSelectCategory(if (isSelected) "" else cat.keyEn)
                            },
                            modifier = Modifier.testTag("catalog_category_chip_$idx")
                        )
                    }
                }
            }

            // 3) Info row: product count at one end, Sort button at the other end
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val countText = if (totalResultCount == 1) {
                    strings.singleProductCount
                } else {
                    String.format(Locale.US, strings.productCountFormat, totalResultCount)
                }
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = dawakSecondaryTextColor(isDark),
                    modifier = Modifier.testTag("catalog_total_count")
                )

                val isSorted = sortOption != CatalogSortOption.DEFAULT
                val sortLabel = if (isSorted) {
                    sortOptionLabel(sortOption, strings)
                } else {
                    strings.sortLabel
                }
                Surface(
                    onClick = onOpenSortSheet,
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSorted) {
                        DawakBrightBlue.copy(alpha = if (isDark) 0.20f else 0.12f)
                    } else {
                        Color.Transparent
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSorted) {
                            DawakBrightBlue.copy(alpha = 0.70f)
                        } else if (isDark) {
                            DawakTokens.DarkGlassBorder
                        } else {
                            DawakTokens.LightGlassBorder
                        }
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("catalog_sort_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapVert,
                            contentDescription = null,
                            tint = if (isSorted) DawakBrightBlue else dawakSubheadingColor(isDark),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = sortLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSorted) {
                                if (isDark) DawakSkyBlue else DawakPrimaryBlue
                            } else {
                                dawakBodyColor(isDark)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 4) Removable active filter chips (shown ONLY when secondary filters are applied)
            if (inStockOnly || selectedSubType.isNotEmpty() || isPriceFilterActive) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_active_filters_row")
                ) {
                    if (inStockOnly) {
                        item(key = "active_instock") {
                            RemovableActiveFilterChip(
                                label = strings.availableOnlyLabel,
                                isDark = isDark,
                                removeDesc = strings.removeFilterDesc,
                                onRemove = onClearInStock,
                                modifier = Modifier.testTag("active_filter_chip_instock")
                            )
                        }
                    }
                    if (selectedSubType.isNotEmpty()) {
                        item(key = "active_subtype") {
                            val opt = subTypeOptions.firstOrNull { it.key.equals(selectedSubType, ignoreCase = true) }
                            val subLabel = if (opt != null) {
                                if (language == AppLanguage.AR) opt.labelAr else opt.labelEn
                            } else {
                                selectedSubType
                            }
                            RemovableActiveFilterChip(
                                label = subLabel,
                                isDark = isDark,
                                removeDesc = strings.removeFilterDesc,
                                onRemove = onClearSubType,
                                modifier = Modifier.testTag("active_filter_chip_subtype")
                            )
                        }
                    }
                    if (isPriceFilterActive && activeMinPrice != null && activeMaxPrice != null) {
                        item(key = "active_price") {
                            val priceText = "${activeMinPrice.roundToInt()}–${activeMaxPrice.roundToInt()} ${strings.currency}"
                            RemovableActiveFilterChip(
                                label = priceText,
                                isDark = isDark,
                                removeDesc = strings.removeFilterDesc,
                                onRemove = onClearPriceFilter,
                                modifier = Modifier.testTag("active_filter_chip_price")
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * PHASE 2: Tucked glass search panel (.srch) that slides out from ~8dp under the Care category glass header,
 * with no top border, 18dp bottom corners, 12dp horizontal inset, 40dp search field (.in),
 * 40dp category-tinted filter button (.fb), and the count + sort row (.meta) below it.
 */
@Composable
fun CareCategoryTuckedSearchSection(
    categoryColor: Color,
    searchPlaceholder: String,
    search: String,
    onSearchChange: (String) -> Unit,
    totalResultCount: Int,
    sortOption: CatalogSortOption,
    onOpenSortSheet: () -> Unit,
    activeFilterCount: Int,
    onOpenFilterSheet: () -> Unit,
    inStockOnly: Boolean,
    onClearInStock: () -> Unit,
    selectedSubType: String,
    subTypeOptions: List<CatalogSubTypeOption>,
    onClearSubType: () -> Unit,
    isPriceFilterActive: Boolean,
    activeMinPrice: Float?,
    activeMaxPrice: Float?,
    onClearPriceFilter: () -> Unit,
    language: AppLanguage,
    strings: Strings,
    products: List<ProductEntity> = emptyList(),
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val context = LocalContext.current
    val uid = remember(context) { Firebase.auth.currentUser?.uid ?: "guest" }

    var isFocused by remember { mutableStateOf(false) }
    var recentSearches by remember { mutableStateOf(loadRecentSearches(context, uid)) }

    LaunchedEffect(search) {
        if (search.isNotBlank() && search.length >= 2) {
            saveRecentSearch(context, uid, search)
            recentSearches = loadRecentSearches(context, uid)
        }
    }

    val liveSuggestions = remember(products, search) {
        if (search.isBlank()) emptyList()
        else {
            products.filter { matchesSmartSearch(it, search) }.take(6)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("catalog_filter_card")
    ) {
        // 1) Tucked Glass Search Panel (.srch): inset 12dp from both sides,
        // top corners 0dp, bottom corners 18dp, NO top border, 1dp border on left/right/bottom in categoryColor (30% alpha)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .graphicsLayer { clip = false }
        ) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { clip = false }
            ) {
                val w = size.width
                val h = size.height
                val botR = 18.dp.toPx()
                val strokePx = 1.dp.toPx()
                val halfStroke = strokePx * 0.5f

                // Soft drop shadow beneath the tucked panel: box-shadow: 0 12px 24px -10px rgba(0,0,0,.55)
                val shadowHeight = 14.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = if (isDark) 0.42f else 0.14f),
                        1.0f to Color.Transparent,
                        startY = h - 2.dp.toPx(),
                        endY = h + shadowHeight
                    ),
                    topLeft = Offset(8.dp.toPx(), h - 2.dp.toPx()),
                    size = Size((w - 16.dp.toPx()).coerceAtLeast(0f), shadowHeight),
                    cornerRadius = CornerRadius(botR, botR)
                )

                val panelPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            rect = Rect(0f, 0f, w, h),
                            topLeft = CornerRadius.Zero,
                            topRight = CornerRadius.Zero,
                            bottomRight = CornerRadius(botR, botR),
                            bottomLeft = CornerRadius(botR, botR)
                        )
                    )
                }

                // Panel fill: rgba(17,40,82,.85) in dark mode, light glass in light mode
                clipPath(panelPath) {
                    drawRect(
                        color = if (isDark) {
                            Color(0xFF112852).copy(alpha = 0.85f)
                        } else {
                            Color(0xFFEAF3FF).copy(alpha = 0.94f)
                        }
                    )
                    if (!isDark) {
                        drawRect(color = categoryColor.copy(alpha = 0.05f))
                    }
                }

                // 3-sided U-shaped border (left, rounded bottom corners, right) — NO top border (border-top: none)
                val uBorderPath = Path().apply {
                    moveTo(halfStroke, 0f)
                    lineTo(halfStroke, (h - botR).coerceAtLeast(0f))
                    arcTo(
                        rect = Rect(
                            left = halfStroke,
                            top = (h - 2f * botR + halfStroke).coerceAtLeast(0f),
                            right = (2f * botR - halfStroke).coerceAtMost(w),
                            bottom = h - halfStroke
                        ),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = -90f,
                        forceMoveTo = false
                    )
                    lineTo((w - botR).coerceAtLeast(0f), h - halfStroke)
                    arcTo(
                        rect = Rect(
                            left = (w - 2f * botR + halfStroke).coerceAtLeast(0f),
                            top = (h - 2f * botR + halfStroke).coerceAtLeast(0f),
                            right = w - halfStroke,
                            bottom = h - halfStroke
                        ),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = -90f,
                        forceMoveTo = false
                    )
                    lineTo(w - halfStroke, 0f)
                }

                drawPath(
                    path = uBorderPath,
                    color = categoryColor.copy(alpha = 0.30f),
                    style = Stroke(width = strokePx)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, start = 10.dp, end = 10.dp, bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Search Field (.in): 40dp tall, 12dp radius, 6% white fill, 1dp category border (35% alpha)
                    val inputShape = RoundedCornerShape(12.dp)
                    Surface(
                        shape = inputShape,
                        color = if (isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.90f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = categoryColor.copy(alpha = if (isFocused) 0.58f else 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = strings.searchHint,
                                tint = categoryColor,
                                modifier = Modifier.size(18.dp)
                            )

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (search.isEmpty()) {
                                    Text(
                                        text = searchPlaceholder,
                                        fontSize = 13.sp,
                                        lineHeight = 17.sp,
                                        color = if (isDark) Color(0xFF8FA6CC) else Color(0xFF5A7196),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = search,
                                    onValueChange = onSearchChange,
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = if (isDark) DawakWhite else DawakDarkNavy,
                                        fontSize = 13.sp,
                                        lineHeight = 17.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    cursorBrush = SolidColor(categoryColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { isFocused = it.isFocused }
                                        .testTag("catalog_search_input")
                                )
                            }

                            if (search.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .clickable { onSearchChange("") }
                                        .testTag("catalog_search_clear_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = strings.cancel,
                                        tint = if (isDark) Color(0xFF8FA6CC) else Color(0xFF5A7196),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Filter Button (.fb): 40x40dp, 12dp radius, categoryColor @ 18% fill, 1dp categoryColor @ 40% border
                    Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            onClick = onOpenFilterSheet,
                            shape = RoundedCornerShape(12.dp),
                            color = categoryColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.40f)),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("catalog_filter_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(40.dp)
                            ) {
                                // Exact 20dp 3-line filter sliders icon matching HTML #adj SVG
                                Canvas(modifier = Modifier.size(20.dp)) {
                                    val s = size.width / 24f
                                    val strokeW = 2f * s
                                    val knobR = 2f * s
                                    val rows = listOf(6f to 9f, 12f to 15f, 18f to 11f)
                                    for ((yGrid, cxGrid) in rows) {
                                        val y = yGrid * s
                                        val cx = cxGrid * s
                                        // Left segment before knob
                                        if (cx - knobR > 4f * s) {
                                            drawLine(
                                                color = categoryColor,
                                                start = Offset(4f * s, y),
                                                end = Offset(cx - knobR, y),
                                                strokeWidth = strokeW,
                                                cap = StrokeCap.Round
                                            )
                                        }
                                        // Right segment after knob
                                        if (cx + knobR < 20f * s) {
                                            drawLine(
                                                color = categoryColor,
                                                start = Offset(cx + knobR, y),
                                                end = Offset(20f * s, y),
                                                strokeWidth = strokeW,
                                                cap = StrokeCap.Round
                                            )
                                        }
                                        // Slider knob circle
                                        drawCircle(
                                            color = categoryColor,
                                            radius = knobR,
                                            center = Offset(cx, y),
                                            style = Stroke(width = strokeW)
                                        )
                                    }
                                }
                            }
                        }

                        if (activeFilterCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = categoryColor,
                                contentColor = DawakDarkNavy,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp)
                                    .testTag("catalog_filter_badge")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "$activeFilterCount",
                                        fontSize = 9.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DawakDarkNavy
                                    )
                                }
                            }
                        }
                    }
                }

                // Smart Search Dropdown Panel (Recent Searches / Live Suggestions)
                AnimatedVisibility(
                    visible = isFocused && (search.isEmpty() && recentSearches.isNotEmpty() || search.isNotBlank() && liveSuggestions.isNotEmpty()),
                    enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
                ) {
                    RoyalGlassCard(
                        cornerRadius = 14.dp,
                        isHighlighted = true,
                        accentColor = categoryColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .testTag("smart_search_panel")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (search.isEmpty() && recentSearches.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (language == AppLanguage.AR) "عمليات البحث الأخيرة" else "Recent Searches",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark)
                                    )
                                    Text(
                                        text = if (language == AppLanguage.AR) "مسح الكل" else "Clear All",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = categoryColor,
                                        modifier = Modifier
                                            .clickable {
                                                clearRecentSearches(context, uid)
                                                recentSearches = emptyList()
                                            }
                                            .testTag("clear_recent_searches")
                                            .padding(4.dp)
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    recentSearches.forEach { term ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    onSearchChange(term)
                                                    isFocused = false
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.History,
                                                contentDescription = null,
                                                tint = categoryColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = term,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = dawakHeadingColor(isDark),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            } else if (search.isNotBlank() && liveSuggestions.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    liveSuggestions.forEach { product ->
                                        val pName = if (language == AppLanguage.AR) product.nameAr else product.nameEn
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    onSearchChange(pName)
                                                    saveRecentSearch(context, uid, pName)
                                                    recentSearches = loadRecentSearches(context, uid)
                                                    isFocused = false
                                                }
                                                .background(categoryColor.copy(alpha = if (isDark) 0.12f else 0.08f))
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Search,
                                                contentDescription = null,
                                                tint = categoryColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = pName,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = dawakHeadingColor(isDark),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${product.price} ${strings.currency}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = categoryColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2) Sort Row (.meta) under the search bar: sort button alone, aligned to start, reduced vertical spacing
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, start = 14.dp, end = 14.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isSorted = sortOption != CatalogSortOption.DEFAULT
            val sortLabel = if (isSorted) {
                sortOptionLabel(sortOption, strings)
            } else {
                strings.sortLabel
            }
            val sortTextColor = if (isDark) Color(0xFFBCD7FF) else DawakPrimaryBlue

            Surface(
                onClick = onOpenSortSheet,
                shape = RoundedCornerShape(999.dp),
                color = if (isSorted) {
                    categoryColor.copy(alpha = if (isDark) 0.22f else 0.14f)
                } else if (isDark) {
                    Color.White.copy(alpha = 0.05f)
                } else {
                    Color.White.copy(alpha = 0.82f)
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = categoryColor.copy(alpha = if (isSorted) 0.65f else 0.35f)
                ),
                modifier = Modifier.testTag("catalog_sort_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapVert,
                        contentDescription = null,
                        tint = if (isSorted) categoryColor else sortTextColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = sortLabel,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = sortTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3) Removable active filter chips (shown when secondary filters are applied)
        if (inStockOnly || selectedSubType.isNotEmpty() || isPriceFilterActive) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .testTag("catalog_active_filters_row")
            ) {
                if (inStockOnly) {
                    item(key = "active_instock") {
                        RemovableActiveFilterChip(
                            label = strings.availableOnlyLabel,
                            isDark = isDark,
                            removeDesc = strings.removeFilterDesc,
                            onRemove = onClearInStock,
                            accentColor = categoryColor,
                            modifier = Modifier.testTag("active_filter_chip_instock")
                        )
                    }
                }
                if (selectedSubType.isNotEmpty()) {
                    item(key = "active_subtype") {
                        val opt = subTypeOptions.firstOrNull { it.key.equals(selectedSubType, ignoreCase = true) }
                        val subLabel = if (opt != null) {
                            if (language == AppLanguage.AR) opt.labelAr else opt.labelEn
                        } else {
                            selectedSubType
                        }
                        RemovableActiveFilterChip(
                            label = subLabel,
                            isDark = isDark,
                            removeDesc = strings.removeFilterDesc,
                            onRemove = onClearSubType,
                            accentColor = categoryColor,
                            modifier = Modifier.testTag("active_filter_chip_subtype")
                        )
                    }
                }
                if (isPriceFilterActive && activeMinPrice != null && activeMaxPrice != null) {
                    item(key = "active_price") {
                        val priceText = "${activeMinPrice.roundToInt()}–${activeMaxPrice.roundToInt()} ${strings.currency}"
                        RemovableActiveFilterChip(
                            label = priceText,
                            isDark = isDark,
                            removeDesc = strings.removeFilterDesc,
                            onRemove = onClearPriceFilter,
                            accentColor = categoryColor,
                            modifier = Modifier.testTag("active_filter_chip_price")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogCategoryChip(
    label: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.96f
            selected -> 1.0f
            else -> 0.99f
        },
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "chipScale"
    )
    val chipAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0.90f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "chipAlpha"
    )
    val shape = RoundedCornerShape(999.dp)

    Surface(
        shape = shape,
        color = if (selected) DawakBrightBlue else Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                DawakBrightBlue
            } else if (isDark) {
                DawakTokens.DarkGlassBorder
            } else {
                DawakTokens.LightGlassBorder
            }
        ),
        modifier = modifier
            .height(40.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = chipAlpha
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = DawakBrightBlue),
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) DawakWhite else dawakBodyColor(isDark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RemovableActiveFilterChip(
    label: String,
    isDark: Boolean,
    removeDesc: String,
    onRemove: () -> Unit,
    accentColor: Color = DawakBrightBlue,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onRemove,
        shape = RoundedCornerShape(999.dp),
        color = accentColor.copy(alpha = if (isDark) 0.22f else 0.12f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
        modifier = modifier.height(34.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) accentColor else DawakPrimaryBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = removeDesc,
                tint = if (isDark) accentColor else DawakPrimaryBlue,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

private fun Modifier.horizontalEdgeFade(
    listState: LazyListState,
    layoutDirection: LayoutDirection
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val fadeLeft = if (isRtl) listState.canScrollForward else listState.canScrollBackward
        val fadeRight = if (isRtl) listState.canScrollBackward else listState.canScrollForward
        if ((fadeLeft || fadeRight) && size.width > 0f) {
            val fadeRatio = (22.dp.toPx() / size.width).coerceIn(0.03f, 0.16f)
            val stops = mutableListOf<Pair<Float, Color>>()
            if (fadeLeft) {
                stops.add(0f to Color.Transparent)
                stops.add(fadeRatio to Color.Black)
            } else {
                stops.add(0f to Color.Black)
            }
            if (fadeRight) {
                stops.add((1f - fadeRatio) to Color.Black)
                stops.add(1f to Color.Transparent)
            } else {
                stops.add(1f to Color.Black)
            }
            drawRect(
                brush = Brush.horizontalGradient(colorStops = stops.toTypedArray()),
                blendMode = BlendMode.DstIn
            )
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogSortBottomSheet(
    currentSort: CatalogSortOption,
    strings: Strings,
    onSelectSort: (CatalogSortOption) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = if (isDark) DawakDarkNavy else DawakWhite,
        modifier = Modifier.testTag("catalog_sort_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = strings.sortByTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                modifier = Modifier.padding(bottom = 4.dp)
            )
            RoyalSectionDivider()

            val options = listOf(
                CatalogSortOption.DEFAULT to strings.sortDefault,
                CatalogSortOption.NAME_ASC to strings.sortNameAsc,
                CatalogSortOption.NAME_DESC to strings.sortNameDesc,
                CatalogSortOption.PRICE_ASC to strings.sortPriceAsc,
                CatalogSortOption.PRICE_DESC to strings.sortPriceDesc
            )
            options.forEach { (option, label) ->
                val selected = option == currentSort
                Surface(
                    onClick = { onSelectSort(option) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                        DawakBrightBlue.copy(alpha = if (isDark) 0.22f else 0.12f)
                    } else {
                        Color.Transparent
                    },
                    border = if (selected) BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.65f)) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("catalog_sort_${option.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) {
                                if (isDark) DawakWhite else DawakPrimaryBlue
                            } else {
                                dawakBodyColor(isDark)
                            }
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = DawakBrightBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CatalogFilterBottomSheet(
    section: String,
    sectionProducts: List<ProductEntity>,
    debouncedSearch: String,
    selectedCategory: String,
    initialInStockOnly: Boolean,
    initialSubType: String,
    initialMinPrice: Float?,
    initialMaxPrice: Float?,
    priceBounds: ClosedFloatingPointRange<Float>?,
    subTypeOptions: List<CatalogSubTypeOption>,
    language: AppLanguage,
    strings: Strings,
    onApply: (inStockOnly: Boolean, subType: String, minPrice: Float?, maxPrice: Float?) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var draftInStockOnly by remember { mutableStateOf(initialInStockOnly) }
    var draftSubType by remember { mutableStateOf(initialSubType) }
    var draftRange by remember(priceBounds) {
        val full = priceBounds ?: 0f..0f
        val start = (initialMinPrice ?: full.start).coerceIn(full.start, full.endInclusive)
        val end = (initialMaxPrice ?: full.endInclusive).coerceIn(start, full.endInclusive)
        mutableStateOf(start..end)
    }

    val liveResultCount = remember(
        sectionProducts,
        debouncedSearch,
        selectedCategory,
        draftInStockOnly,
        draftSubType,
        draftRange,
        priceBounds,
        language
    ) {
        val minArg = priceBounds?.let { draftRange.start }
        val maxArg = priceBounds?.let { draftRange.endInclusive }
        applyCatalogFiltersAndSort(
            sectionProducts = sectionProducts,
            section = section,
            debouncedSearch = debouncedSearch,
            selectedCategory = selectedCategory,
            selectedSubType = draftSubType,
            subTypeOptions = subTypeOptions,
            inStockOnly = draftInStockOnly,
            minPrice = minArg,
            maxPrice = maxArg,
            priceBounds = priceBounds,
            sortOption = CatalogSortOption.DEFAULT,
            language = language
        ).size
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = if (isDark) DawakDarkNavy else DawakWhite,
        modifier = Modifier.testTag("catalog_filter_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.filterAction,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )
            RoyalSectionDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1) Available only toggle
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) DawakBrightBlue.copy(alpha = 0.12f) else DawakSkyBlue.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.availableOnlyLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = dawakHeadingColor(isDark)
                        )
                        Switch(
                            checked = draftInStockOnly,
                            onCheckedChange = { draftInStockOnly = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DawakWhite,
                                checkedTrackColor = DawakBrightBlue
                            ),
                            modifier = Modifier.testTag("filter_sheet_instock_switch")
                        )
                    }
                }

                // 2) Sub-type (real skin types for Skincare; real dosage forms for Medicines)
                if (subTypeOptions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val subTypeTitle = when {
                            subTypeOptions.first().isSubcategoryFallback -> strings.subTypeLabel
                            section == "skincare" -> strings.skinTypeLabel
                            else -> strings.dosageFormFilterLabel
                        }
                        Text(
                            text = subTypeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CatalogCategoryChip(
                                label = strings.allCategories,
                                selected = draftSubType.isEmpty(),
                                isDark = isDark,
                                onClick = { draftSubType = "" },
                                modifier = Modifier.testTag("filter_sheet_subtype_all")
                            )
                            subTypeOptions.forEach { opt ->
                                val isSelected = draftSubType.equals(opt.key, ignoreCase = true)
                                CatalogCategoryChip(
                                    label = if (language == AppLanguage.AR) opt.labelAr else opt.labelEn,
                                    selected = isSelected,
                                    isDark = isDark,
                                    onClick = {
                                        draftSubType = if (isSelected) "" else opt.key
                                    },
                                    modifier = Modifier.testTag("filter_sheet_subtype_${opt.key}")
                                )
                            }
                        }
                    }
                }

                // 3) Price range slider
                if (priceBounds != null && priceBounds.endInclusive > priceBounds.start) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.priceRangeLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                            Text(
                                text = "${draftRange.start.roundToInt()} – ${draftRange.endInclusive.roundToInt()} ${strings.currency}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = DawakBrightBlue,
                                modifier = Modifier.testTag("filter_sheet_price_label")
                            )
                        }
                        RangeSlider(
                            value = draftRange,
                            onValueChange = { draftRange = it },
                            valueRange = priceBounds,
                            colors = SliderDefaults.colors(
                                thumbColor = DawakBrightBlue,
                                activeTrackColor = DawakBrightBlue,
                                inactiveTrackColor = DawakBrightBlue.copy(alpha = 0.24f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("filter_sheet_price_slider")
                        )
                    }
                }
            }

            RoyalSectionDivider()

            // Bottom buttons: Reset + Show results (N)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        draftInStockOnly = false
                        draftSubType = ""
                        if (priceBounds != null) {
                            draftRange = priceBounds
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("filter_sheet_reset_button")
                ) {
                    Text(
                        text = strings.resetFiltersAction,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                    )
                }
                RoyalGradientButton(
                    onClick = {
                        val isDefaultPrice = priceBounds == null ||
                            (draftRange.start <= priceBounds.start + 0.5f && draftRange.endInclusive >= priceBounds.endInclusive - 0.5f)
                        onApply(
                            draftInStockOnly,
                            draftSubType,
                            if (isDefaultPrice) null else draftRange.start,
                            if (isDefaultPrice) null else draftRange.endInclusive
                        )
                    },
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1.6f)
                        .testTag("filter_sheet_apply_button")
                ) {
                    Text(
                        text = String.format(Locale.US, strings.showResultsFormat, liveResultCount),
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun sortOptionLabel(option: CatalogSortOption, strings: Strings): String = when (option) {
    CatalogSortOption.DEFAULT -> strings.sortDefault
    CatalogSortOption.NAME_ASC -> strings.sortNameAsc
    CatalogSortOption.NAME_DESC -> strings.sortNameDesc
    CatalogSortOption.PRICE_ASC -> strings.sortPriceAsc
    CatalogSortOption.PRICE_DESC -> strings.sortPriceDesc
}

private fun loadRecentSearches(context: Context, uid: String): List<String> {
    val prefs = context.getSharedPreferences("dawak_smart_search_prefs", Context.MODE_PRIVATE)
    val raw = prefs.getString("recent_searches_$uid", "").orEmpty()
    return if (raw.isBlank()) emptyList() else raw.split("|||").filter { it.isNotBlank() }
}

private fun saveRecentSearch(context: Context, uid: String, query: String) {
    val trimmed = query.trim()
    if (trimmed.length < 2) return
    val current = loadRecentSearches(context, uid).toMutableList()
    current.remove(trimmed)
    current.add(0, trimmed)
    val capped = current.take(8)
    val prefs = context.getSharedPreferences("dawak_smart_search_prefs", Context.MODE_PRIVATE)
    prefs.edit().putString("recent_searches_$uid", capped.joinToString("|||")).apply()
}

private fun clearRecentSearches(context: Context, uid: String) {
    val prefs = context.getSharedPreferences("dawak_smart_search_prefs", Context.MODE_PRIVATE)
    prefs.edit().remove("recent_searches_$uid").apply()
}

private fun levenshteinDistance(lhs: CharSequence, rhs: CharSequence): Int {
    val len0 = lhs.length + 1
    val len1 = rhs.length + 1
    var cost = IntArray(len0)
    var newCost = IntArray(len0)

    for (i in 0 until len0) cost[i] = i

    for (j in 1 until len1) {
        newCost[0] = j
        for (i in 1 until len0) {
            val match = if (lhs[i - 1] == rhs[j - 1]) 0 else 1
            newCost[i] = minOf(
                cost[i] + 1,
                newCost[i - 1] + 1,
                cost[i - 1] + match
            )
        }
        val swap = cost
        cost = newCost
        newCost = swap
    }
    return cost[len0 - 1]
}

private fun isFuzzyMatch(haystackNormalized: String, queryToken: String): Boolean {
    if (haystackNormalized.contains(queryToken)) return true
    if (queryToken.length < 3) return false
    val words = haystackNormalized.split(' ')
    for (word in words) {
        if (word.length >= 3 && Math.abs(word.length - queryToken.length) <= 2) {
            val maxAllowedDistance = if (queryToken.length >= 7) 2 else 1
            if (levenshteinDistance(word, queryToken) <= maxAllowedDistance) {
                return true
            }
        }
    }
    return false
}

private fun matchesSmartSearch(product: ProductEntity, query: String): Boolean {
    val normQ = SearchNormalizer.normalizeForSearch(query)
    if (normQ.isBlank()) return true
    val tokens = normQ.split(' ').filter { it.isNotBlank() }
    val nameArNorm = SearchNormalizer.normalizeForSearch(product.nameAr)
    val nameEnNorm = SearchNormalizer.normalizeForSearch(product.nameEn)
    val activeNorm = SearchNormalizer.normalizeForSearch(product.activeIngredient)
    val haystack = "$nameArNorm $nameEnNorm $activeNorm"

    return tokens.all { token -> isFuzzyMatch(haystack, token) }
}
