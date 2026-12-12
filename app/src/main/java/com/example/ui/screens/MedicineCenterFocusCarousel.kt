package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.snapFlingBehavior
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import com.example.data.local.ProductEntity
import com.example.data.supabase.SupabaseCatalogRepository
import com.example.data.supabase.discountPercent
import com.example.data.supabase.oldPriceValue
import com.example.i18n.Strings
import com.example.ui.components.MedicineNoPhotoHeroIllustration
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min

// Default fallback card width and spacing for 3D Center Focus carousel rows (~56-58% of screen width)
private val CarouselCardWidth = 216.dp
private val CarouselCardSpacing = 12.dp
private const val CAROUSEL_CARD_WIDTH_FRACTION = 0.57f

private const val AUTO_PLAY_STEP_INTERVAL_MS = 3000L
private const val AUTO_PLAY_SCROLL_DURATION_MS = 520
private const val USER_INTERACTION_RESUME_DELAY_MS = 4000L
private const val SNAP_DURATION_MS = 480
private const val MIN_ITEMS_FOR_AUTO_PLAY = 2

// Shared Dawak Floating-Price Card palette & geometry
private val HoloCardShape = RoundedCornerShape(20.dp)
private val HoloPhotoFrameShape = RoundedCornerShape(14.dp)
private val FloatingPricePillShape = RoundedCornerShape(14.dp)
private val AddToCartButtonShape = RoundedCornerShape(12.dp)
private val CarouselStockBadgeShape = RoundedCornerShape(10.dp)

private val CarouselHeartPink = Color(0xFFFF5D8F)

private val VolumeSizeRegex = Regex(
    pattern = """(\d+(?:\.\d+)?)\s*(ml|gm|g|gr|mg|mcg|iu|l|kg|tab|tabs|tablet|tablets|cap|caps|capsule|capsules|amp|vial|sachet|مل|ملي|جم|جرام|مجم|ملجم|قرص|أقراص|اقراص|كبسولة|كبسول|امبول|أمبول|كيس)\b""",
    option = RegexOption.IGNORE_CASE
)

internal fun extractProductSizeLabel(product: ProductEntity, language: AppLanguage): String {
    val isAr = language == AppLanguage.AR
    val rawStrength = product.strength.trim()
    val candidates = listOf(rawStrength, product.nameEn, product.nameAr)

    for (source in candidates) {
        if (source.isBlank()) continue
        val match = VolumeSizeRegex.find(source) ?: continue
        val numberPart = match.groupValues[1]
        val rawUnit = match.groupValues[2].lowercase(Locale.ROOT)
        val localizedUnit = when (rawUnit) {
            "ml", "مل", "ملي" -> if (isAr) "مل" else "ml"
            "gm", "g", "gr", "جم", "جرام" -> if (isAr) "جم" else "g"
            "mg", "مجم", "ملجم" -> if (isAr) "مجم" else "mg"
            "mcg" -> if (isAr) "ميكروجرام" else "mcg"
            "iu" -> if (isAr) "وحدة" else "IU"
            "l" -> if (isAr) "لتر" else "L"
            "kg" -> if (isAr) "كجم" else "kg"
            "tab", "tabs", "tablet", "tablets", "قرص", "أقراص", "اقراص" -> if (isAr) "قرص" else "tabs"
            "cap", "caps", "capsule", "capsules", "كبسولة", "كبسول" -> if (isAr) "كبسولة" else "caps"
            "amp", "امبول", "أمبول" -> if (isAr) "أمبول" else "amp"
            "vial" -> if (isAr) "فيال" else "vial"
            "sachet", "كيس" -> if (isAr) "كيس" else "sachet"
            else -> rawUnit
        }
        return "$numberPart $localizedUnit"
    }
    return ""
}

internal fun formatNumericPriceOnly(price: Double): String {
    return if (price % 1.0 == 0.0) {
        String.format(Locale.US, "%.0f", price)
    } else {
        String.format(Locale.US, "%.2f", price).trimEnd('0').trimEnd('.')
    }
}

@Immutable
internal data class MedicineCardUiModel(
    val id: Long,
    val name: String,
    val isEnglishName: Boolean,
    val sizeLabel: String,
    val priceNumberText: String,
    val hasPrice: Boolean = true,
    val isFourOrMoreDigits: Boolean = false,
    val oldPriceNumberText: String? = null,
    val discountPercent: Int? = null,
    val currencyText: String,
    val imageUrl: String,
    val inStock: Boolean,
    val stockText: String,
    val product: ProductEntity? = null
)

internal data class CarouselPingPongStep(
    val targetIndex: Int,
    val nextMovingForward: Boolean
)

internal fun nextPingPongStep(
    currentIndex: Int,
    lastIndex: Int,
    movingForward: Boolean,
    canScrollForward: Boolean = currentIndex < lastIndex,
    canScrollBackward: Boolean = currentIndex > 0
): CarouselPingPongStep {
    if (lastIndex <= 0) {
        return CarouselPingPongStep(targetIndex = 0, nextMovingForward = true)
    }
    return if (movingForward) {
        if (currentIndex >= lastIndex || !canScrollForward) {
            CarouselPingPongStep(
                targetIndex = (currentIndex - 1).coerceAtLeast(0),
                nextMovingForward = false
            )
        } else {
            CarouselPingPongStep(
                targetIndex = (currentIndex + 1).coerceAtMost(lastIndex),
                nextMovingForward = true
            )
        }
    } else {
        if (currentIndex <= 0 || !canScrollBackward) {
            CarouselPingPongStep(
                targetIndex = (currentIndex + 1).coerceAtMost(lastIndex),
                nextMovingForward = true
            )
        } else {
            CarouselPingPongStep(
                targetIndex = (currentIndex - 1).coerceAtLeast(0),
                nextMovingForward = false
            )
        }
    }
}

@Composable
private fun rememberCardCenterSnapFlingBehavior(
    lazyListState: LazyListState
): TargetedFlingBehavior {
    val decaySpec = rememberSplineBasedDecay<Float>()
    return remember(lazyListState, decaySpec) {
        val layoutInfoProvider = SnapLayoutInfoProvider(
            lazyListState = lazyListState,
            snapPosition = SnapPosition.Center
        )
        snapFlingBehavior(
            snapLayoutInfoProvider = layoutInfoProvider,
            decayAnimationSpec = decaySpec,
            snapAnimationSpec = tween(
                durationMillis = SNAP_DURATION_MS,
                easing = FastOutSlowInEasing
            )
        )
    }
}

/**
 * Computes the signed normalized distance (in card steps) of [itemIndex] from the viewport center.
 * Called ONLY inside `graphicsLayer`, `layout` placement, or `onDrawBehind` — NEVER in composition.
 */
private fun computeSignedCenterDistance(
    listState: LazyListState,
    itemIndex: Int,
    stepPx: Float
): Float {
    val layoutInfo = listState.layoutInfo
    val visibleItems = layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty()) return 0f
    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) * 0.5f
    val itemInfo = visibleItems.firstOrNull { it.index == itemIndex }
    return if (itemInfo != null) {
        val itemCenter = itemInfo.offset + itemInfo.size * 0.5f
        ((itemCenter - viewportCenter) / stepPx).coerceIn(-1.5f, 1.5f)
    } else {
        val centerItem = visibleItems.minByOrNull {
            abs((it.offset + it.size * 0.5f) - viewportCenter)
        }
        val refIndex = centerItem?.index ?: listState.firstVisibleItemIndex
        (itemIndex - refIndex).toFloat().coerceIn(-1.5f, 1.5f)
    }
}

/**
 * Single shared animation clock for a carousel row (zero per-card infinite transitions).
 */
@Composable
internal fun rememberSharedCardGlowClock(
    isScreenVisible: Boolean,
    reducedMotion: Boolean
): State<Float> {
    if (!isScreenVisible || reducedMotion) {
        return remember { mutableStateOf(0.5f) }
    }
    val transition = rememberInfiniteTransition(label = "shared_card_glow_clock")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shared_card_phase"
    )
}

/**
 * Horizontal center-focused 3D snap carousel row (~10 items per row).
 * Used on both the Medicines screen and all three Care pages (Skin, Hair, Body).
 *
 * Layout & 3D Center Focus:
 * - Card width is ~57% of screen width (within 55–60%), with horizontal `contentPadding` of
 *   `(screenWidth - cardWidth) / 2` so the focused card sits dead-center and adjacent cards peek
 *   at the left and right edges.
 * - Snaps to the center card (`SnapPosition.Center`) after every scroll or swipe.
 * - Visual focus is computed purely from scroll offset inside `graphicsLayer` and placement `layout`
 *   (zero per-frame recomposition):
 *   - Center card: scale 1.0, alpha 1.0, full inner glow, drawn on top (`zIndex`).
 *   - Side cards: scale ~0.85, alpha ~0.60, slightly dimmed glow, gentle `rotationY` (~17.5°)
 *     facing the center (`cameraDistance = 12f * density`).
 * - Every card is strictly clipped to `HoloCardShape` after the transform with no extra overlays
 *   or second border layers.
 * - Keeps the 3-second auto-flip with pause-on-touch and 4-second resume delay.
 */
@Composable
internal fun MedicineCenterFocusRow(
    rowIndex: Int,
    rowKey: String,
    medicines: List<ProductEntity>,
    isScreenVisible: Boolean,
    isSearchOrFilterActive: Boolean,
    reducedMotion: Boolean,
    language: AppLanguage,
    strings: Strings,
    favoriteProductIds: Set<Long>,
    onOpenProduct: (ProductEntity) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onToggleFavorite: (ProductEntity) -> Unit,
    onHorizontalScrollStateChanged: (Boolean) -> Unit,
    onApproachingEnd: (() -> Unit)? = null,
    isRowVisible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val initialCenterIndex = if (medicines.size >= 3) 1 else 0
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialCenterIndex)
    val snapFlingBehavior = rememberCardCenterSnapFlingBehavior(listState)
    val isGlobalPaused = com.example.ui.perf.DawakPerformanceManager.shouldPauseBackgroundAnimations
    val isRowEffectivelyActive = isScreenVisible && isRowVisible && !isGlobalPaused
    val sharedGlowClockState = rememberSharedCardGlowClock(
        isScreenVisible = isRowEffectivelyActive,
        reducedMotion = reducedMotion
    )

    val latestOnScrollStateChanged by rememberUpdatedState(onHorizontalScrollStateChanged)
    val latestOnApproachingEnd by rememberUpdatedState(onApproachingEnd)

    val isRowScrolling = listState.isScrollInProgress
    LaunchedEffect(isRowScrolling) {
        latestOnScrollStateChanged(isRowScrolling)
    }
    DisposableEffect(Unit) {
        onDispose { latestOnScrollStateChanged(false) }
    }

    var isTouchDown by remember(rowKey) { mutableStateOf(false) }
    var isUserDragging by remember(rowKey) { mutableStateOf(false) }
    var interactionRevision by remember(rowKey) { mutableIntStateOf(0) }
    var isCooldownPaused by remember(rowKey) { mutableStateOf(false) }

    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    isUserDragging = true
                    isCooldownPaused = true
                    interactionRevision++
                }
                is DragInteraction.Stop,
                is DragInteraction.Cancel -> {
                    isUserDragging = false
                    interactionRevision++
                }
                is PressInteraction.Press -> {
                    isCooldownPaused = true
                    interactionRevision++
                }
            }
        }
    }

    // Resume 4 seconds after the last touch or drag ends
    LaunchedEffect(isTouchDown, isUserDragging, interactionRevision) {
        if (interactionRevision == 0) return@LaunchedEffect
        if (isTouchDown || isUserDragging) {
            isCooldownPaused = true
            return@LaunchedEffect
        }
        isCooldownPaused = true
        delay(USER_INTERACTION_RESUME_DELAY_MS)
        isCooldownPaused = false
    }

    val approachingEnd by remember(listState, medicines.size) {
        derivedStateOf {
            if (medicines.size < 3) false
            else {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= (medicines.lastIndex - 2).coerceAtLeast(0)
            }
        }
    }
    LaunchedEffect(approachingEnd) {
        if (approachingEnd) {
            latestOnApproachingEnd?.invoke()
        }
    }

    // Visible range + 1 neighbor on each side for lazy image loading
    val visibleLoadWindow by remember(listState) {
        derivedStateOf {
            val items = listState.layoutInfo.visibleItemsInfo
            if (items.isEmpty()) {
                0..3
            } else {
                val first = (items.first().index - 1).coerceAtLeast(0)
                val last = items.last().index + 1
                first..last
            }
        }
    }

    val isAutoPlayActive = isRowEffectivelyActive &&
        !reducedMotion &&
        medicines.size >= MIN_ITEMS_FOR_AUTO_PLAY &&
        !isTouchDown &&
        !isUserDragging &&
        !isCooldownPaused

    var autoPlayForward by remember(rowKey, medicines.size) { mutableStateOf(true) }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val screenWidth = if (maxWidth > 0.dp && maxWidth < 3000.dp) maxWidth else 380.dp
        val cardWidth = (screenWidth * CAROUSEL_CARD_WIDTH_FRACTION).coerceIn(190.dp, 260.dp)
        val horizontalPad = ((screenWidth - cardWidth) * 0.5f).coerceAtLeast(16.dp)
        val stepPx = with(density) { (cardWidth + CarouselCardSpacing).toPx().coerceAtLeast(1f) }

        LaunchedEffect(isAutoPlayActive, medicines.size, rowKey, stepPx) {
            if (!isAutoPlayActive) return@LaunchedEffect

            while (true) {
                delay(AUTO_PLAY_STEP_INTERVAL_MS)

                if (!isTouchDown && !isUserDragging && !listState.isScrollInProgress && medicines.size >= MIN_ITEMS_FOR_AUTO_PLAY) {
                    val layoutInfo = listState.layoutInfo
                    val visibleItems = layoutInfo.visibleItemsInfo
                    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) * 0.5f

                    // Identify the card currently snapped nearest to the viewport center
                    var centerItem: LazyListItemInfo? = null
                    var minCenterDist = Float.MAX_VALUE
                    for (i in visibleItems.indices) {
                        val info = visibleItems[i]
                        val itemCenter = info.offset + info.size * 0.5f
                        val dist = abs(itemCenter - viewportCenter)
                        if (dist < minCenterDist) {
                            minCenterDist = dist
                            centerItem = info
                        }
                    }

                    val currentIndex = centerItem?.index ?: listState.firstVisibleItemIndex
                    val step = nextPingPongStep(
                        currentIndex = currentIndex,
                        lastIndex = medicines.lastIndex,
                        movingForward = autoPlayForward,
                        canScrollForward = listState.canScrollForward,
                        canScrollBackward = listState.canScrollBackward
                    )
                    autoPlayForward = step.nextMovingForward

                    val targetInfo = visibleItems.firstOrNull { it.index == step.targetIndex }
                    val deltaPx = if (targetInfo != null) {
                        (targetInfo.offset + targetInfo.size * 0.5f) - viewportCenter
                    } else {
                        val currentCenterErr = ((centerItem?.let { it.offset + it.size * 0.5f }) ?: viewportCenter) - viewportCenter
                        currentCenterErr + (step.targetIndex - currentIndex) * stepPx
                    }

                    if (abs(deltaPx) > 1f) {
                        runCatching {
                            listState.animateScrollBy(
                                value = deltaPx,
                                animationSpec = tween(
                                    durationMillis = AUTO_PLAY_SCROLL_DURATION_MS,
                                    easing = FastOutSlowInEasing
                                )
                            )
                        }
                    }
                }
            }
        }

        LazyRow(
            state = listState,
            flingBehavior = snapFlingBehavior,
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = 8.dp,
                bottom = 12.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(CarouselCardSpacing),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("medicine_carousel_row_$rowIndex")
                .pointerInput(rowKey) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val anyPressed = event.changes.any { it.pressed }
                            if (anyPressed) {
                                if (!isTouchDown) {
                                    isTouchDown = true
                                }
                                isCooldownPaused = true
                                interactionRevision++
                            } else if (isTouchDown) {
                                isTouchDown = false
                                interactionRevision++
                            }
                        }
                    }
                }
        ) {
            itemsIndexed(
                items = medicines,
                key = { _, item -> item.id },
                contentType = { _, _ -> "dawak_product_card" }
            ) { index, product ->
                val uiModel = remember(
                    product.id,
                    product.nameAr,
                    product.nameEn,
                    product.strength,
                    product.price,
                    product.stock,
                    product.imageUrl,
                    language,
                    strings.available,
                    strings.outOfStock
                ) {
                    buildMedicineCardUiModel(
                        product = product,
                        language = language,
                        strings = strings
                    )
                }

                // Latch true as soon as card is within visible items +- 1 neighbor
                var shouldLoadPhoto by remember(product.id) { mutableStateOf(false) }
                val inLoadWindow = index in visibleLoadWindow
                if (inLoadWindow && !shouldLoadPhoto) {
                    shouldLoadPhoto = true
                }

                val openItem = remember(product.id) { { onOpenProduct(product) } }
                val addItem = remember(product.id) { { onAddToCart(product) } }
                val toggleFav = remember(product.id) { { onToggleFavorite(product) } }

                MedicineCenterFocusCard(
                    model = uiModel,
                    isFavorite = product.id in favoriteProductIds,
                    reducedMotion = reducedMotion,
                    sharedClockState = sharedGlowClockState,
                    shouldLoadPhoto = shouldLoadPhoto,
                    strings = strings,
                    onOpenDetails = openItem,
                    onAddToCart = addItem,
                    onToggleFavorite = toggleFav,
                    focusProgressProvider = {
                        val signedDist = computeSignedCenterDistance(listState, index, stepPx)
                        (1f - abs(signedDist).coerceIn(0f, 1f))
                    },
                    modifier = Modifier
                        .width(cardWidth)
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            layout(placeable.width, placeable.height) {
                                val signedDist = computeSignedCenterDistance(listState, index, stepPx)
                                val z = (1f - abs(signedDist).coerceIn(0f, 1f)) * 10f
                                placeable.place(0, 0, zIndex = z)
                            }
                        }
                        .graphicsLayer {
                            val signedDist = computeSignedCenterDistance(listState, index, stepPx)
                            val absDist = abs(signedDist).coerceIn(0f, 1f)

                            // Center card: scale 1.0, alpha 1.0
                            // Side cards: scale ~0.85, alpha ~0.60
                            val cardScale = 1f - 0.15f * absDist
                            scaleX = cardScale
                            scaleY = cardScale
                            alpha = 1f - 0.40f * absDist

                            // Gentle rotationY of ~17.5 degrees facing the center (cameraDistance = 12 * density)
                            val screenDirSign = if (isRtl) -1f else 1f
                            val screenSigned = (signedDist * screenDirSign).coerceIn(-1f, 1f)
                            rotationY = if (reducedMotion) 0f else (-screenSigned * 17.5f)
                            cameraDistance = 12f * this.density

                            // Clip every card strictly to its own shape after the 3D transform
                            shape = HoloCardShape
                            clip = true
                        }
                )
            }
        }
    }
}

internal fun buildMedicineCardUiModel(
    product: ProductEntity,
    language: AppLanguage,
    strings: Strings
): MedicineCardUiModel {
    val enName = product.nameEn.trim()
    val arName = product.nameAr.trim()
    val localizedName = enName.ifBlank { arName.ifBlank { "Product #${product.id}" } }
    val hasArabicChars = localizedName.any { it in '\u0600'..'\u06FF' }
    val isEnglish = !hasArabicChars
    val cleanImage = SupabaseCatalogRepository.sanitizeImageUrl(product.imageUrl)
    val inStock = product.stock > 0
    val stockLabel = if (inStock) {
        if (language == AppLanguage.AR) "متوفر" else strings.available
    } else {
        if (language == AppLanguage.AR) "غير متوفر" else strings.outOfStock
    }
    val currencyLabel = if (language == AppLanguage.AR) "ج.م" else strings.currency
    val hasPrice = product.price > 0.0 && product.price.isFinite()
    val priceText = if (hasPrice) formatNumericPriceOnly(product.price) else ""
    val fourOrMoreDigits = hasPrice && (product.price >= 1000.0 || priceText.count { it.isDigit() } >= 4)

    val oldPriceVal = product.oldPriceValue()
    return MedicineCardUiModel(
        id = product.id,
        name = localizedName,
        isEnglishName = isEnglish,
        sizeLabel = extractProductSizeLabel(product, language),
        priceNumberText = priceText,
        hasPrice = hasPrice,
        isFourOrMoreDigits = fourOrMoreDigits,
        oldPriceNumberText = oldPriceVal?.let { formatNumericPriceOnly(it) },
        discountPercent = product.discountPercent(),
        currencyText = currencyLabel,
        imageUrl = cleanImage,
        inStock = inStock,
        stockText = stockLabel,
        product = product
    )
}

/**
 * Clipped Dawak Glass Card Shell:
 * - Strictly clipped to `HoloCardShape` (20.dp rounded corners) with a 0.5.dp royal-blue glass border
 *   (#5D8BE0 in dark mode, #C9D8F5 in light mode) and royal-blue glass fill anchored at #0F2A5C.
 * - Center card receives full inner bottom glow and border brightness (`focusProgressProvider() == 1f`),
 *   smoothly dimming as a card recedes to the side (`focusProgressProvider() == 0f`).
 */
internal fun Modifier.dawakHoloCardShell(
    isDark: Boolean = true,
    focusProgressProvider: () -> Float = { 1f }
): Modifier = this
    .clip(HoloCardShape)
    .drawWithCache {
        val w = size.width
        val h = size.height
        val cornerPx = 20.dp.toPx()
        val strokePx = 0.5.dp.toPx().coerceAtLeast(1f)
        val halfStroke = strokePx * 0.5f

        val glassBgBrush = if (isDark) {
            Brush.verticalGradient(
                0.00f to DawakTokens.DarkProductCardTop,
                0.45f to DawakTokens.DarkProductCardMid,
                1.00f to DawakTokens.DarkProductCardBottom,
                startY = 0f,
                endY = h
            )
        } else {
            Brush.verticalGradient(
                0.00f to DawakTokens.LightProductCardTop,
                0.50f to DawakTokens.LightProductCardMid,
                1.00f to DawakTokens.LightProductCardBottom,
                startY = 0f,
                endY = h
            )
        }

        val glowBandHeight = 140.dp.toPx().coerceAtMost(h * 0.55f)
        val glowBandStartY = (h - glowBandHeight).coerceAtLeast(0f)
        val bottomFocusGlowBrush = if (isDark) {
            Brush.verticalGradient(
                0.00f to Color.Transparent,
                0.55f to DawakTokens.DarkProductCardGlowMid.copy(alpha = 0.16f),
                0.85f to DawakTokens.DarkProductCardGlowMid.copy(alpha = 0.34f),
                1.00f to DawakTokens.DarkProductCardGlowBottom.copy(alpha = 0.44f),
                startY = glowBandStartY,
                endY = h
            )
        } else {
            Brush.verticalGradient(
                0.00f to Color.Transparent,
                0.55f to DawakTokens.LightProductCardGlowMid.copy(alpha = 0.18f),
                0.85f to DawakTokens.LightProductCardGlowMid.copy(alpha = 0.36f),
                1.00f to DawakTokens.LightProductCardGlowBottom.copy(alpha = 0.50f),
                startY = glowBandStartY,
                endY = h
            )
        }

        val borderColor = if (isDark) DawakTokens.DarkProductCardBorderMid else DawakTokens.LightProductCardBorderMid

        onDrawBehind {
            val focus = focusProgressProvider().coerceIn(0f, 1f)
            drawRect(brush = glassBgBrush)
            drawRect(
                brush = bottomFocusGlowBrush,
                topLeft = Offset(0f, glowBandStartY),
                size = Size(w, glowBandHeight),
                alpha = 0.35f + 0.65f * focus
            )
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(halfStroke, halfStroke),
                size = Size(w - strokePx, h - strokePx),
                cornerRadius = CornerRadius(cornerPx - halfStroke, cornerPx - halfStroke),
                style = Stroke(width = strokePx),
                alpha = if (isDark) (0.72f + 0.28f * focus) else 1f
            )
        }
    }

/**
 * Shared Floating-Price Product Card used everywhere:
 * Home rows, Medicines, Skin, Body, Hair, and Search results.
 */
@Composable
internal fun MedicineCenterFocusCard(
    model: MedicineCardUiModel,
    isFavorite: Boolean,
    reducedMotion: Boolean,
    strings: Strings,
    onOpenDetails: () -> Unit,
    onAddToCart: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    sharedClockState: State<Float> = remember { mutableStateOf(0.5f) },
    distanceFromCenterState: State<Float> = remember { mutableStateOf(0f) },
    focusProgressProvider: () -> Float = { 1f },
    shouldLoadPhoto: Boolean = true
) {
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val addBtnScale = remember(model.id) { Animatable(1f) }
    val cardCutoutColor = if (isDark) DawakTokens.DarkProductCardMid else DawakTokens.LightProductCardMid
    val badgeBgColor = when {
        isDark && model.inStock -> DawakTokens.DarkProductBadgeAvailBg
        isDark -> DawakTokens.DarkProductBadgeUnavailBg
        model.inStock -> DawakTokens.LightProductBadgeAvailBg
        else -> DawakTokens.LightProductBadgeUnavailBg
    }
    val badgeTextColor = when {
        isDark && model.inStock -> DawakTokens.DarkProductBadgeAvailText
        isDark -> DawakTokens.DarkProductBadgeUnavailText
        model.inStock -> DawakTokens.LightProductBadgeAvailText
        else -> DawakTokens.LightProductBadgeUnavailText
    }
    val heartBgColor = if (isFavorite) {
        CarouselHeartPink.copy(alpha = 0.24f)
    } else if (isDark) {
        DawakTokens.DarkProductHeartBg
    } else {
        DawakTokens.LightProductHeartBg
    }
    val heartIconTint = if (isFavorite) {
        CarouselHeartPink
    } else if (isDark) {
        Color.White
    } else {
        DawakTokens.LightProductNameText
    }
    val nameTextColor = if (isDark) DawakTokens.DarkProductNameText else DawakTokens.LightProductNameText
    val sizeTextColor = if (isDark) DawakTokens.DarkProductSizeText else DawakTokens.LightProductSizeText
    val addBtnBg = if (isDark) Color.White else DawakTokens.LightProductNameText
    val addBtnContentColor = if (isDark) DawakTokens.DarkProductCardMid else Color.White

    val nameReservedHeight = with(density) { (15f * 1.35f * 2f).sp.toDp() }
    val sizeReservedHeight = with(density) { 16.sp.toDp() }

    Box(
        modifier = modifier
            .dawakHoloCardShell(isDark = isDark, focusProgressProvider = focusProgressProvider)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenDetails()
            }
            .padding(10.dp)
            .testTag("product_card_${model.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1) PHOTO PLATE + TOP OVERLAY ROW + FLOATING PRICE PILL
            // Fixed minHeight (115.dp = 100.dp plate + 15.dp overhang) keeps height uniform even when pill is hidden.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 115.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                val hasValidUrl = model.imageUrl.isNotBlank()
                var photoLoadFailed by remember(model.imageUrl) { mutableStateOf(false) }

                val photoAreaModifier = if (hasValidUrl && !photoLoadFailed) {
                    Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(HoloPhotoFrameShape)
                        .background(DawakTokens.ProductPhotoPlateBg)
                        .then(
                            if (!isDark) {
                                Modifier.border(1.dp, DawakTokens.ProductPhotoPlateLightBorder, HoloPhotoFrameShape)
                            } else {
                                Modifier
                            }
                        )
                } else {
                    val glassFallbackBg = if (isDark) {
                        Color.White.copy(alpha = 0.06f)
                    } else {
                        Color(0xFFD6E4FA).copy(alpha = 0.45f)
                    }
                    val glassFallbackBorder = if (isDark) {
                        DawakTokens.DarkProductCardBorderMid.copy(alpha = 0.35f)
                    } else {
                        DawakTokens.LightProductCardBorderMid
                    }
                    Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(HoloPhotoFrameShape)
                        .background(glassFallbackBg)
                        .border(1.dp, glassFallbackBorder, HoloPhotoFrameShape)
                }

                Box(
                    modifier = photoAreaModifier,
                    contentAlignment = Alignment.Center
                ) {
                    if (hasValidUrl && !photoLoadFailed) {
                        if (shouldLoadPhoto) {
                            val context = LocalContext.current
                            val density = androidx.compose.ui.platform.LocalDensity.current
                            val targetW = remember(density) { with(density) { 180.dp.roundToPx().coerceIn(180, 420) } }
                            val targetH = remember(density) { with(density) { 110.dp.roundToPx().coerceIn(120, 320) } }
                            val imageRequest = remember(model.imageUrl, context, targetW, targetH) {
                                ImageRequest.Builder(context)
                                    .data(model.imageUrl)
                                    .size(targetW, targetH)
                                    .scale(Scale.FIT)
                                    .precision(Precision.INEXACT)
                                    .crossfade(160)
                                    .memoryCacheKey("${model.imageUrl}_${targetW}x${targetH}")
                                    .diskCacheKey(model.imageUrl)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .build()
                            }
                            SubcomposeAsyncImage(
                                model = imageRequest,
                                contentDescription = model.name,
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.Center,
                                filterQuality = FilterQuality.Medium,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                            ) {
                                when (painter.state) {
                                    is AsyncImagePainter.State.Loading,
                                    is AsyncImagePainter.State.Empty -> {
                                        PhotoFrameLoadingShimmer(
                                            sharedClockState = sharedClockState,
                                            isDark = isDark
                                        )
                                    }
                                    is AsyncImagePainter.State.Error -> {
                                        LaunchedEffect(model.imageUrl) {
                                            photoLoadFailed = true
                                        }
                                    }
                                    is AsyncImagePainter.State.Success -> {
                                        SubcomposeAsyncImageContent()
                                    }
                                }
                            }
                        } else {
                            PhotoFrameLoadingShimmer(
                                sharedClockState = sharedClockState,
                                isDark = isDark
                            )
                        }
                    } else {
                        // No image_url or load failed: existing capsule/3D fallback on the glass background (no white plate)
                        MedicineNoPhotoHeroIllustration(
                            product = model.product,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Top row over the photo area: availability badge on physical LEFT, heart button on physical RIGHT
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CarouselStockBadgeShape)
                                    .background(badgeBgColor, CarouselStockBadgeShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .testTag("product_stock_badge_${model.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = model.stockText,
                                    fontFamily = CairoFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeTextColor,
                                    maxLines = 1
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(color = heartBgColor, shape = CircleShape)
                                    .then(
                                        if (isFavorite) {
                                            Modifier.border(1.dp, CarouselHeartPink.copy(alpha = 0.75f), CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleFavorite()
                                    }
                                    .testTag("favorite_heart_${model.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = if (isFavorite) strings.myMedicinesUnfavoriteDesc else strings.myMedicinesFavoriteDesc,
                                    tint = heartIconTint,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Floating Price Pill overlapping the bottom edge of the photo plate
                if (model.hasPrice) {
                    val priceNumberSize = if (model.isFourOrMoreDigits) 15.sp else 17.sp
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 86.dp)
                            .clip(FloatingPricePillShape)
                            .background(DawakTokens.DarkProductPriceBarFill, FloatingPricePillShape)
                            .border(2.dp, cardCutoutColor, FloatingPricePillShape)
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                            .testTag("floating_price_pill_${model.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = model.priceNumberText,
                            fontFamily = CairoFontFamily,
                            fontSize = priceNumberSize,
                            lineHeight = priceNumberSize,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.alignByBaseline()
                        )
                        Text(
                            text = model.currencyText,
                            fontFamily = CairoFontFamily,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = DawakTokens.DarkProductCurrencyText,
                            maxLines = 1,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                }
            }

            // 2) TEXT BELOW (centered, Cairo font, 6dp below pill, reserved 2-line name height)
            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = nameReservedHeight),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = model.name,
                    color = nameTextColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontFamily = CairoFontFamily,
                        fontSize = 15.sp,
                        lineHeight = 20.25.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDirection = if (model.isEnglishName) TextDirection.Ltr else TextDirection.Rtl,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .defaultMinSize(minHeight = sizeReservedHeight),
                contentAlignment = Alignment.Center
            ) {
                if (model.sizeLabel.isNotEmpty()) {
                    Text(
                        text = model.sizeLabel,
                        fontFamily = CairoFontFamily,
                        color = sizeTextColor,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 3) ADD-TO-CART BUTTON (full-width, 36dp height, 12dp radius, white bg + navy text in dark; navy bg + white text in light)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .graphicsLayer {
                        scaleX = addBtnScale.value
                        scaleY = addBtnScale.value
                        alpha = if (model.inStock) 1f else 0.55f
                        clip = false
                    }
                    .clip(AddToCartButtonShape)
                    .background(color = addBtnBg, shape = AddToCartButtonShape)
                    .clickable(
                        enabled = model.inStock,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAddToCart()
                        if (!reducedMotion) {
                            scope.launch {
                                addBtnScale.snapTo(1f)
                                addBtnScale.animateTo(
                                    targetValue = 1.04f,
                                    animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                                )
                                addBtnScale.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                    .padding(horizontal = 10.dp)
                    .testTag("carousel_add_to_cart_${model.id}"),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.AddShoppingCart,
                    contentDescription = null,
                    tint = addBtnContentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = strings.addToCart,
                    fontFamily = CairoFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = addBtnContentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PhotoFrameLoadingShimmer(
    sharedClockState: State<Float>,
    isDark: Boolean
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val phase = sharedClockState.value
        val bandW = size.width * 0.55f
        val startX = -bandW + phase * (size.width + bandW * 2f)
        val peakColor = Color(0xFF258BE8).copy(alpha = if (isDark) 0.12f else 0.10f)
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    peakColor,
                    Color.Transparent
                ),
                startX = startX,
                endX = startX + bandW
            )
        )
    }
}

/**
 * Exact shopping-cart vector icon from Main.dc.html:
 * `<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="#06223f" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round">`
 * `<circle cx="9" cy="20" r="1.4"/><circle cx="18" cy="20" r="1.4"/>`
 * `<path d="M2.5 3.5h3l2.4 11.2a1.5 1.5 0 0 0 1.5 1.2h8.2a1.5 1.5 0 0 0 1.5-1.1L21 8H6.2"/>`
 */
@Composable
internal fun DawakCartStrokeIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokePx = 2.3f * sx

        val strokeStyle = Stroke(
            width = strokePx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        val cartPath = Path().apply {
            moveTo(2.5f * sx, 3.5f * sy)
            lineTo(5.5f * sx, 3.5f * sy)
            lineTo(7.9f * sx, 14.7f * sy)
            quadraticTo(8.15f * sx, 15.9f * sy, 9.4f * sx, 15.9f * sy)
            lineTo(17.6f * sx, 15.9f * sy)
            quadraticTo(18.8f * sx, 15.9f * sy, 19.1f * sx, 14.8f * sy)
            lineTo(21.0f * sx, 8.0f * sy)
            lineTo(6.2f * sx, 8.0f * sy)
        }

        drawPath(
            path = cartPath,
            color = color,
            style = strokeStyle
        )

        drawCircle(
            color = color,
            radius = 1.4f * sx,
            center = Offset(9f * sx, 20f * sy),
            style = strokeStyle
        )
        drawCircle(
            color = color,
            radius = 1.4f * sx,
            center = Offset(18f * sx, 20f * sy),
            style = strokeStyle
        )
    }
}
