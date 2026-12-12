package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.favorites.FavoriteMedicineItem
import com.example.data.local.ImageStatus
import com.example.data.local.ProductEntity
import com.example.i18n.Strings
import com.example.ui.components.Drawer3DSquircleIcon
import com.example.ui.components.Drawer3DTokens
import com.example.ui.components.ObserveScrollForBackgroundPerf
import com.example.ui.components.ProductImageBox
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.formatPrice
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakPriceColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSubheadingColor
import com.example.util.SearchNormalizer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val RoseAccent = Color(0xFFF43F5E)
private val RoseDeep = Color(0xFFE11D48)

/**
 * Modern glass "My Medicines / أدويتي" screen for the patient's favorited medicines.
 * Dedicated strictly to favorite medicines for fast reordering — separate from Sehhaty dose tracking.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoriteMedicinesScreen(
    favorites: List<FavoriteMedicineItem>,
    allProducts: List<ProductEntity>,
    isLoading: Boolean,
    language: AppLanguage,
    strings: Strings,
    onBack: () -> Unit,
    onOpenProduct: (ProductEntity) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onRemoveFavorite: (Long) -> Unit,
    onBrowseMedicines: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val lifecycleOwner = LocalLifecycleOwner.current
    var isScreenResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) isScreenResumed = true
            else if (event == Lifecycle.Event.ON_PAUSE) isScreenResumed = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var searchQuery by remember { mutableStateOf("") }

    val productsById = remember(allProducts) {
        allProducts.associateBy { it.id }
    }

    val resolvedFavorites by remember(favorites, productsById, searchQuery) {
        derivedStateOf {
            val normalizedQuery = SearchNormalizer.normalizeForSearch(searchQuery)
            favorites.map { fav ->
                val liveProduct = productsById[fav.productId] ?: fav.toFallbackProductEntity()
                fav to liveProduct
            }.filter { (fav, prod) ->
                if (normalizedQuery.isBlank()) {
                    true
                } else {
                    val haystack = SearchNormalizer.normalizeForSearch(
                        "${prod.nameAr} ${prod.nameEn} ${fav.nameAr} ${fav.nameEn} ${prod.activeIngredient} ${prod.categoryAr} ${prod.categoryEn}"
                    )
                    haystack.contains(normalizedQuery)
                }
            }
        }
    }

    val listState = rememberLazyListState()
    ObserveScrollForBackgroundPerf(
        isScrollInProgress = listState.isScrollInProgress,
        scrollIndex = listState.firstVisibleItemIndex,
        scrollOffsetPx = listState.firstVisibleItemScrollOffset
    )

    val entryAlpha = remember { Animatable(0f) }
    val entryShiftPx = remember { Animatable(if (reducedMotion) 0f else with(density) { 14.dp.toPx() }) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            entryShiftPx.snapTo(0f)
            entryAlpha.animateTo(1f, tween(160))
        } else {
            launch { entryAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
            launch { entryShiftPx.animateTo(0f, tween(240, easing = FastOutSlowInEasing)) }
        }
    }

    val headerBg = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
        seniorMode -> DawakTokens.SeniorLightSurfaceElevated
        isDark -> DawakTokens.DarkGlassElevated
        else -> DawakTokens.LightGlassElevated
    }
    val headerBorder = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkBorder
        seniorMode -> DawakTokens.SeniorLightBorder
        isDark -> DawakTokens.DarkGlassBorder
        else -> DawakTokens.LightGlassBorder
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = entryAlpha.value
                translationY = entryShiftPx.value
            }
            .testTag("favorite_medicines_screen")
    ) {
        // Frosted Glass Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("my_medicines_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.searchBack,
                        tint = if (isDark) DawakWhite else DawakPrimaryBlue
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Drawer3DSquircleIcon(
                    topColor = Drawer3DTokens.CalmTealTop,
                    bottomColor = Drawer3DTokens.CalmTealBottom,
                    icon = Icons.Filled.Medication,
                    size = 40.dp,
                    cornerRadius = 13.dp
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.myMedicinesMenu,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.myMedicinesSubtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = dawakSecondaryTextColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (favorites.isNotEmpty()) {
                    Surface(
                        color = RoseAccent.copy(alpha = if (isDark) 0.22f else 0.12f),
                        border = BorderStroke(1.dp, RoseAccent.copy(alpha = 0.42f)),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = RoseAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = String.format(strings.myMedicinesCountFormat, favorites.size),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFFFB4C2) else RoseDeep
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(headerBorder)
            )
        }

        // Main Scrollable Content
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Search Field at top
            item(key = "favorites_search_bar") {
                FavoriteSearchGlassBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    hint = strings.myMedicinesSearchHint,
                    isDark = isDark
                )
            }

            if (isLoading && favorites.isEmpty()) {
                item(key = "favorites_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = RoseAccent)
                    }
                }
            } else if (favorites.isEmpty()) {
                item(key = "favorites_empty_state") {
                    AnimatedFavoritesEmptyState(
                        isDark = isDark,
                        reducedMotion = reducedMotion || !isScreenResumed,
                        strings = strings,
                        onBrowseMedicines = onBrowseMedicines
                    )
                }
            } else if (resolvedFavorites.isEmpty()) {
                item(key = "favorites_search_empty") {
                    RoyalGlassCard(
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("my_medicines_search_empty")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SearchOff,
                                contentDescription = null,
                                tint = dawakSecondaryTextColor(isDark),
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = strings.myMedicinesNoSearchResults,
                                style = MaterialTheme.typography.bodyLarge,
                                color = dawakHeadingColor(isDark),
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            RoyalGradientButton(
                                onClick = { searchQuery = "" },
                                cornerRadius = 14.dp,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = strings.resetFiltersAction,
                                    color = DawakWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                items(
                    items = resolvedFavorites,
                    key = { (fav, _) -> fav.productId }
                ) { (fav, product) ->
                    SwipeableFavoriteMedicineCard(
                        favorite = fav,
                        product = product,
                        language = language,
                        strings = strings,
                        isDark = isDark,
                        onOpenProduct = { onOpenProduct(product) },
                        onAddToCart = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAddToCart(product)
                        },
                        onRemove = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRemoveFavorite(fav.productId)
                        },
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(220),
                            fadeOutSpec = tween(200),
                            placementSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteSearchGlassBar(
    query: String,
    onQueryChange: (String) -> Unit,
    hint: String,
    isDark: Boolean
) {
    val shape = RoundedCornerShape(18.dp)
    val bgColor = if (isDark) DawakTokens.DarkGlassElevated else DawakTokens.LightGlassElevated
    val borderColor = if (query.isNotBlank()) {
        RoseAccent.copy(alpha = 0.50f)
    } else if (isDark) {
        DawakTokens.DarkGlassBorder
    } else {
        DawakTokens.LightGlassBorder
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag("my_medicines_search_input"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = if (query.isNotBlank()) RoseAccent else dawakSecondaryTextColor(isDark),
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 11.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = dawakSecondaryTextColor(isDark),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = dawakHeadingColor(isDark)
                ),
                cursorBrush = SolidColor(RoseAccent),
                modifier = Modifier.fillMaxWidth()
            )
        }
        AnimatedVisibility(
            visible = query.isNotEmpty(),
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120))
        ) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier
                    .size(40.dp)
                    .testTag("my_medicines_search_clear")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                    tint = dawakSecondaryTextColor(isDark),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableFavoriteMedicineCard(
    favorite: FavoriteMedicineItem,
    product: ProductEntity,
    language: AppLanguage,
    strings: Strings,
    isDark: Boolean,
    onOpenProduct: () -> Unit,
    onAddToCart: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onRemove()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        modifier = modifier,
        backgroundContent = {
            val isTriggered = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
            val bgColor by animateColorAsState(
                targetValue = if (isTriggered) StatusError.copy(alpha = 0.88f) else StatusError.copy(alpha = 0.28f),
                animationSpec = tween(180),
                label = "swipeRemoveBg"
            )
            val iconScale by animateFloatAsState(
                targetValue = if (isTriggered) 1.18f else 0.92f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "swipeRemoveIconScale"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(bgColor)
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
                ) {
                    Text(
                        text = strings.myMedicinesRemoveAction,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite
                    )
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = strings.myMedicinesRemoveAction,
                        tint = DawakWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    ) {
        FavoriteMedicineGlassCard(
            favorite = favorite,
            product = product,
            language = language,
            strings = strings,
            isDark = isDark,
            onOpenProduct = onOpenProduct,
            onAddToCart = onAddToCart,
            onRemove = onRemove
        )
    }
}

@Composable
private fun FavoriteMedicineGlassCard(
    favorite: FavoriteMedicineItem,
    product: ProductEntity,
    language: AppLanguage,
    strings: Strings,
    isDark: Boolean,
    onOpenProduct: () -> Unit,
    onAddToCart: () -> Unit,
    onRemove: () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val name = if (language == AppLanguage.AR) {
        product.nameAr.ifBlank { favorite.nameAr.ifBlank { product.nameEn } }
    } else {
        product.nameEn.ifBlank { favorite.nameEn.ifBlank { product.nameAr } }
    }
    val subtitle = product.activeIngredient.ifBlank {
        if (language == AppLanguage.AR) product.categoryAr.ifBlank { favorite.categoryAr }
        else product.categoryEn.ifBlank { favorite.categoryEn }
    }
    val displayImageUrl = when {
        product.imageStatus == ImageStatus.FOUND || product.imageApproved -> product.imageUrl
        favorite.imageUrl.isNotBlank() -> favorite.imageUrl
        else -> ""
    }

    var justAdded by remember(product.id) { mutableStateOf(false) }
    LaunchedEffect(justAdded) {
        if (justAdded) {
            delay(950L)
            justAdded = false
        }
    }
    val addScale by animateFloatAsState(
        targetValue = if (justAdded && !reducedMotion) 1.07f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "favAddScale"
    )
    val inStock = product.stock > 0

    RoyalGlassCard(
        cornerRadius = 22.dp,
        isHighlighted = justAdded,
        accentColor = if (justAdded) StatusSuccess else RoseAccent,
        contentPadding = PaddingValues(12.dp),
        onClick = onOpenProduct,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("favorite_medicine_card_${product.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Product Image
            Box(
                modifier = Modifier
                    .size(82.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                ProductImageBox(
                    imageUrl = displayImageUrl,
                    section = product.section,
                    contentDescription = name,
                    product = product,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Details & Actions
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = dawakSecondaryTextColor(isDark),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Explicit remove button (48dp touch target)
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("favorite_remove_button_${product.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(RoseAccent.copy(alpha = if (isDark) 0.18f else 0.10f))
                                .border(0.8.dp, RoseAccent.copy(alpha = 0.36f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = strings.myMedicinesUnfavoriteDesc,
                                tint = RoseAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = formatPrice(product.price, strings),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakPriceColor(isDark)
                        )
                        if (!inStock) {
                            Text(
                                text = strings.outOfStock,
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusError,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    val btnBrush = when {
                        justAdded -> Brush.horizontalGradient(listOf(StatusSuccess, AccentTurquoise))
                        inStock -> Brush.horizontalGradient(listOf(DawakBrightBlue, DawakPrimaryBlue))
                        else -> Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceVariant,
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    }

                    Row(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = addScale
                                scaleY = addScale
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(btnBrush)
                            .clickable(enabled = inStock) {
                                justAdded = true
                                onAddToCart()
                            }
                            .padding(horizontal = 13.dp, vertical = 10.dp)
                            .testTag("favorite_add_to_cart_${product.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (justAdded) Icons.Filled.Check else Icons.Filled.AddShoppingCart,
                            contentDescription = null,
                            tint = if (inStock) DawakWhite else dawakSecondaryTextColor(isDark),
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = if (justAdded) strings.addedToCart else strings.addToCart,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (inStock) DawakWhite else dawakSecondaryTextColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedFavoritesEmptyState(
    isDark: Boolean,
    reducedMotion: Boolean,
    strings: Strings,
    onBrowseMedicines: () -> Unit
) {
    val pulseScale = if (!reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "emptyFavoritesPulse")
        val value by infiniteTransition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "heartPulseScale"
        )
        value
    } else {
        1f
    }

    val floatOffsetY = if (!reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "emptyFavoritesFloat")
        val value by infiniteTransition.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "heartFloatY"
        )
        value
    } else {
        0f
    }

    RoyalGlassCard(
        cornerRadius = 26.dp,
        accentColor = RoseAccent,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .testTag("my_medicines_empty_state")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer {
                        translationY = floatOffsetY
                    }
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    RoseAccent.copy(alpha = if (isDark) 0.34f else 0.22f),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension * 0.68f
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer {
                            scaleX = pulseScale
                            scaleY = pulseScale
                        }
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Drawer3DTokens.PinkCoralTop,
                                    Drawer3DTokens.PinkCoralBottom
                                )
                            )
                        )
                        .border(1.2.dp, DawakWhite.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = DawakWhite,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Text(
                text = strings.myMedicinesEmptyTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                textAlign = TextAlign.Center
            )

            Text(
                text = strings.myMedicinesEmptySub,
                style = MaterialTheme.typography.bodyMedium,
                color = dawakSubheadingColor(isDark),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            RoyalGradientButton(
                onClick = onBrowseMedicines,
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 13.dp),
                modifier = Modifier.testTag("my_medicines_browse_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Medication,
                    contentDescription = null,
                    tint = DawakWhite,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.myMedicinesBrowseAction,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = DawakWhite
                )
            }
        }
    }
}
