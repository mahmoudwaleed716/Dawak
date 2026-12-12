package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ProductEntity
import com.example.i18n.Strings
import com.example.ui.CareScrollPosition
import com.example.ui.CatalogSectionPageState
import com.example.ui.components.CareCategoryTuckedSearchSection
import com.example.ui.components.CatalogFilterBottomSheet
import com.example.ui.components.CatalogFilterState
import com.example.ui.components.CatalogSortBottomSheet
import com.example.ui.components.DawakEmptyState
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.LocalBottomNavContentPadding
import com.example.ui.components.ObserveScrollForBackgroundPerf
import com.example.ui.components.PillLoader
import com.example.ui.components.PillLoaderSize
import com.example.ui.components.ProductCard
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalSkeletonCard
import com.example.ui.components.computeCatalogPriceBounds
import com.example.ui.components.extractCatalogSubTypes
import com.example.ui.components.formatPrice
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.components.royalStaggeredEntrance
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class CareCategorySpec(
    val subcategory: String, // Exact Supabase subcategory value: "hair" | "skin" | "body"
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val icon: ImageVector,
    val accentColor: Color
)

val CARE_CATEGORIES: List<CareCategorySpec> = listOf(
    CareCategorySpec(
        subcategory = "hair",
        titleAr = "العناية بالشعر",
        titleEn = "Hair Care",
        subtitleAr = "شامبو · زيوت · سيروم",
        subtitleEn = "Shampoo · Oils · Serum",
        icon = Icons.Filled.ContentCut,
        accentColor = Color(0xFF38A8FF)
    ),
    CareCategorySpec(
        subcategory = "skin",
        titleAr = "العناية بالبشرة",
        titleEn = "Skin Care",
        subtitleAr = "غسول · مرطب · واقي شمس",
        subtitleEn = "Cleanser · Moisturizer · SPF",
        icon = Icons.Filled.Spa,
        accentColor = Color(0xFFF4C66A)
    ),
    CareCategorySpec(
        subcategory = "body",
        titleAr = "العناية بالجسم",
        titleEn = "Body Care",
        subtitleAr = "لوشن · كريمات",
        subtitleEn = "Lotion · Creams",
        icon = Icons.Filled.SelfImprovement,
        accentColor = Color(0xFF20C9B0)
    )
)

/**
 * Phase 1 Theme specification for the 3 Care Category pages (Hair / Skin / Body),
 * matching the attached HTML mockup (`care-header-mockup`).
 */
data class CareCategoryHeaderTheme(
    val subcategory: String,
    val categoryColor: Color, // hex: #6EA8FF | #E6B85C | #3CC9B0
    val orbLight: Color,      // a: #CFE2FF | #FFF0C9 | #C8F5EC
    val orbMid: Color,        // b: #3E78D6 | #D9A441 | #22A58E
    val orbDark: Color        // c: #12306A | #6B4A12 | #0B4A40
)

fun careHeaderThemeFor(subcategory: String): CareCategoryHeaderTheme = when (subcategory) {
    "hair" -> CareCategoryHeaderTheme(
        subcategory = "hair",
        categoryColor = Color(0xFF6EA8FF),
        orbLight = Color(0xFFCFE2FF),
        orbMid = Color(0xFF3E78D6),
        orbDark = Color(0xFF12306A)
    )
    "skin" -> CareCategoryHeaderTheme(
        subcategory = "skin",
        categoryColor = Color(0xFFE6B85C),
        orbLight = Color(0xFFFFF0C9),
        orbMid = Color(0xFFD9A441),
        orbDark = Color(0xFF6B4A12)
    )
    else -> CareCategoryHeaderTheme(
        subcategory = "body",
        categoryColor = Color(0xFF3CC9B0),
        orbLight = Color(0xFFC8F5EC),
        orbMid = Color(0xFF22A58E),
        orbDark = Color(0xFF0B4A40)
    )
}

@Composable
fun CareSectionScreen(
    selectedCategory: String?, // "hair" | "skin" | "body" | null (landing page)
    isOwner: Boolean = false,
    categoryCounts: Map<String, Int>,
    categoryCatalogStates: Map<String, CatalogSectionPageState>,
    catalogFilterStates: Map<String, CatalogFilterState>,
    careScrollPositions: Map<String, CareScrollPosition>,
    language: AppLanguage,
    strings: Strings,
    scrollToTopTrigger: Int = 0,
    favoriteProductIds: Set<Long> = emptySet(),
    onEnsureCountsLoaded: () -> Unit,
    onSelectCategory: (String?) -> Unit,
    onUpdateFilterState: (subcategory: String, CatalogFilterState) -> Unit,
    onUpdateScrollPosition: (subcategory: String, index: Int, offset: Int) -> Unit,
    onLoadMore: (subcategory: String) -> Unit,
    onRetry: (subcategory: String) -> Unit,
    onOpenProduct: (ProductEntity) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onToggleFavorite: (ProductEntity) -> Unit
) {
    // Only query subcategory counts for the pharmacist (owner) role
    LaunchedEffect(isOwner) {
        if (isOwner) {
            onEnsureCountsLoaded()
        }
    }

    val activeSpec = remember(selectedCategory) {
        CARE_CATEGORIES.firstOrNull { it.subcategory == selectedCategory }
    }

    BackHandler(enabled = activeSpec != null) {
        onSelectCategory(null)
    }

    AnimatedContent(
        targetState = activeSpec,
        transitionSpec = {
            fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(170, easing = FastOutSlowInEasing))
        },
        modifier = Modifier.fillMaxSize(),
        label = "careSectionTransition"
    ) { currentSpec ->
        if (currentSpec == null) {
            CareLandingPage(
                isOwner = isOwner,
                categoryCounts = categoryCounts,
                language = language,
                strings = strings,
                onSelectCategory = { subcat -> onSelectCategory(subcat) }
            )
        } else {
            val subcat = currentSpec.subcategory
            val filterState = catalogFilterStates["care_$subcat"] ?: CatalogFilterState()
            val pageState = categoryCatalogStates[subcat] ?: CatalogSectionPageState()
            val savedScroll = careScrollPositions[subcat] ?: CareScrollPosition()

            CareCategoryProductsPage(
                spec = currentSpec,
                pageState = pageState,
                filterState = filterState,
                savedScroll = savedScroll,
                language = language,
                strings = strings,
                scrollToTopTrigger = scrollToTopTrigger,
                favoriteProductIds = favoriteProductIds,
                onBackToLanding = { onSelectCategory(null) },
                onFilterStateChange = { next -> onUpdateFilterState(subcat, next) },
                onScrollPositionChanged = { idx, off -> onUpdateScrollPosition(subcat, idx, off) },
                onLoadMore = { onLoadMore(subcat) },
                onRetry = { onRetry(subcat) },
                onOpenProduct = onOpenProduct,
                onAddToCart = onAddToCart,
                onToggleFavorite = onToggleFavorite
            )
        }
    }
}

@Composable
private fun CareLandingPage(
    isOwner: Boolean,
    categoryCounts: Map<String, Int>,
    language: AppLanguage,
    strings: Strings,
    onSelectCategory: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    val reducedMotion = rememberPrefersReducedMotion()
    val isDark = LocalIsDarkTheme.current
    var activeTouchPoint by remember { mutableStateOf<Offset?>(null) }

    ObserveScrollForBackgroundPerf(
        isScrollInProgress = scrollState.isScrollInProgress,
        scrollIndex = 0,
        scrollOffsetPx = scrollState.value
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.firstOrNull { it.pressed }
                        activeTouchPoint = pressed?.position
                    }
                }
            }
            .testTag("care_landing_page")
    ) {
        // 11 floating, rotating 3D capsules/tablets background on a single Canvas layer
        CareFloating3DCapsulesCanvas(
            isDark = isDark,
            reducedMotion = reducedMotion,
            activeTouch = activeTouchPoint,
            modifier = Modifier.fillMaxSize()
        )

        val bottomNavPadding = LocalBottomNavContentPadding.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = maxOf(bottomNavPadding, 28.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Centered Page Header: Title "العناية" (30sp, ExtraBold) + Subtitle "اختر عالمك والمس الكرة"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = strings.careLandingTitle,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 30.sp,
                        lineHeight = 36.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) DawakWhite else DawakDarkNavy,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("care_landing_title")
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.careLandingSubtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    ),
                    fontWeight = FontWeight.Medium,
                    color = if (isDark) Color(0xFFB9D2EE) else Color(0xFF1E4976),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("care_landing_subtitle")
                )
            }

            // Three Zig-Zag Rows (padding: 6dp 22dp 0, each row 186dp tall)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, start = 22.dp, end = 22.dp)
            ) {
                CARE_CATEGORIES.forEachIndexed { idx, spec ->
                    val count = if (isOwner) categoryCounts[spec.subcategory] else null
                    val isMirroredRow = idx == 1 // Row 1 (idx 0) & Row 3 (idx 2): Orb at Start (Right in AR); Row 2 (idx 1): Mirrored
                    val rowTitle = when (spec.subcategory) {
                        "hair" -> strings.careHairTitle
                        "skin" -> strings.careSkinTitle
                        else -> strings.careBodyTitle
                    }
                    val rowSubtitle = when (spec.subcategory) {
                        "hair" -> strings.careHairSubtitle
                        "skin" -> strings.careSkinSubtitle
                        else -> strings.careBodySubtitle
                    }
                    CareZigZagRow(
                        spec = spec,
                        titleText = rowTitle,
                        subtitleText = rowSubtitle,
                        shopNowText = strings.careShopNow,
                        isOwner = isOwner,
                        productCount = count,
                        isMirroredRow = isMirroredRow,
                        reducedMotion = reducedMotion,
                        onClick = { onSelectCategory(spec.subcategory) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(186.dp)
                            .royalStaggeredEntrance(idx, reducedMotion)
                            .testTag("care_row_${spec.subcategory}")
                    )
                }
            }
        }
    }
}

@Composable
private fun CareZigZagRow(
    spec: CareCategorySpec,
    titleText: String,
    subtitleText: String,
    shopNowText: String,
    isOwner: Boolean,
    productCount: Int?,
    isMirroredRow: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    var isPressed by remember { mutableStateOf(false) }
    var targetTiltX by remember { mutableFloatStateOf(0f) }
    var targetTiltY by remember { mutableFloatStateOf(0f) }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "orbPressScale"
    )

    val animatedTiltX by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) targetTiltX else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "orbTiltX"
    )

    val animatedTiltY by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) targetTiltY else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "orbTiltY"
    )

    val orbComposable: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(176.dp)
                .graphicsLayer {
                    clip = false
                    scaleX = pressScale
                    scaleY = pressScale
                    rotationX = animatedTiltX
                    rotationY = animatedTiltY
                    cameraDistance = 14f * density
                }
                .semantics {
                    role = Role.Button
                    contentDescription = titleText
                    onClick {
                        onClick()
                        true
                    }
                }
                .pointerInput(spec.subcategory) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val orbRadiusPx = (size.width / 2f).coerceAtLeast(1f)
                        val center = Offset(size.width / 2f, size.height / 2f)

                        fun updateTiltFromPos(pos: Offset) {
                            val nx = ((pos.x - center.x) / orbRadiusPx).coerceIn(-1f, 1f)
                            val ny = ((pos.y - center.y) / orbRadiusPx).coerceIn(-1f, 1f)
                            targetTiltX = (-ny * 8f).coerceIn(-8f, 8f)
                            targetTiltY = (nx * 8f).coerceIn(-8f, 8f)
                        }

                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isPressed = true
                        updateTiltFromPos(down.position)

                        var upWithinBounds = true
                        var pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) {
                                break
                            }
                            pointerId = change.id
                            val pos = change.position
                            if (pos.x < -24f || pos.x > size.width + 24f ||
                                pos.y < -24f || pos.y > size.height + 24f
                            ) {
                                upWithinBounds = false
                            } else {
                                updateTiltFromPos(pos)
                            }
                        }

                        isPressed = false
                        targetTiltX = 0f
                        targetTiltY = 0f
                        if (upWithinBounds) {
                            onClick()
                        }
                    }
                }
                .testTag("care_card_${spec.subcategory}"),
            contentAlignment = Alignment.Center
        ) {
            GlassOrb4D(
                spec = spec,
                isOwner = isOwner,
                productCount = productCount,
                reducedMotion = reducedMotion
            )
        }
    }

    val textComposable: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = if (isMirroredRow) Alignment.End else Alignment.Start
        ) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 22.sp,
                    lineHeight = 28.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = if (isDark) DawakWhite else DawakDarkNavy,
                textAlign = if (isMirroredRow) TextAlign.End else TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                ),
                fontWeight = FontWeight.Medium,
                color = if (isDark) Color(0xFFB9D2EE) else Color(0xFF285580),
                textAlign = if (isMirroredRow) TextAlign.End else TextAlign.Start,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Pill button "تسوق الآن ‹" / "Shop Now ›" in accent color
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = spec.accentColor.copy(alpha = if (isDark) 0.165f else 0.18f),
                border = BorderStroke(
                    width = 1.dp,
                    color = spec.accentColor.copy(alpha = if (isDark) 0.53f else 0.72f)
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onClick)
                    .testTag("care_shop_button_${spec.subcategory}")
            ) {
                Text(
                    text = shopNowText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = 16.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) DawakWhite else DawakDarkNavy,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }

    // In Arabic RTL: Start is RIGHT, End is LEFT.
    // Row 1 & Row 3 (!isMirroredRow): Orb first (on the RIGHT in Arabic RTL), Text second (on the LEFT in Arabic RTL).
    // Row 2 (isMirroredRow): Text first (aligned toward the orb), Orb second (on the LEFT in Arabic RTL).
    // In English LTR, Compose automatically mirrors Start/End!
    Row(
        modifier = modifier.graphicsLayer { clip = false },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!isMirroredRow) {
            orbComposable()
            Box(modifier = Modifier.weight(1f)) {
                textComposable()
            }
        } else {
            Box(modifier = Modifier.weight(1f)) {
                textComposable()
            }
            orbComposable()
        }
    }
}

@Composable
private fun GlassOrb4D(
    spec: CareCategorySpec,
    isOwner: Boolean,
    productCount: Int?,
    reducedMotion: Boolean
) {
    val isDark = LocalIsDarkTheme.current
    val infiniteTransition = rememberInfiniteTransition(label = "orb4d_${spec.subcategory}")

    // 3s ease-in-out breathing glow animation
    val breathingProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbBreathing"
    )

    // 6s linear 360° ring rotation around Z
    val ringRotationDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringRotationZ"
    )

    // 7s linear 360° small capsule orbit
    val capsuleOrbitDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "capsuleOrbitZ"
    )

    // 3.2s ease-in-out ±7dp icon vertical float
    val iconFloatDp by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "iconFloatY"
    )

    val effectiveBreath = if (reducedMotion) 0.5f else breathingProgress
    val effectiveRingDeg = if (reducedMotion) 25f else ringRotationDeg
    val effectiveCapsuleDeg = if (reducedMotion) 0f else capsuleOrbitDeg
    val effectiveIconFloatDp = if (reducedMotion) 0f else iconFloatDp

    Box(
        modifier = Modifier
            .size(176.dp)
            .graphicsLayer { clip = false },
        contentAlignment = Alignment.Center
    ) {
        // 1) Glass Sphere (140dp) + Unclipped Outer Breathing Glow (46dp spread) + Inner Shadows + Radial Highlight + Border
        Canvas(
            modifier = Modifier
                .size(176.dp)
                .graphicsLayer { clip = false }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val sphereRadius = 70.dp.toPx() // 140dp diameter
            val outerGlowRadius = sphereRadius + 46.dp.toPx() * (0.88f + 0.24f * effectiveBreath)
            val glowAlpha = (0.36f + 0.20f * effectiveBreath) * (if (isDark) 1f else 0.72f)

            // Unclipped outer breathing glow halo (no rectangular box or clipping)
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to spec.accentColor.copy(alpha = glowAlpha),
                    0.50f to spec.accentColor.copy(alpha = glowAlpha * 0.65f),
                    0.78f to spec.accentColor.copy(alpha = glowAlpha * 0.22f),
                    1.0f to Color.Transparent,
                    center = center,
                    radius = outerGlowRadius
                ),
                radius = outerGlowRadius,
                center = center
            )

            // Clip inner sphere shading strictly to the 140dp circle
            val sphereClipPath = Path().apply {
                addOval(
                    Rect(
                        left = center.x - sphereRadius,
                        top = center.y - sphereRadius,
                        right = center.x + sphereRadius,
                        bottom = center.y + sphereRadius
                    )
                )
            }

            clipPath(sphereClipPath) {
                // Base translucent glass tint
                drawCircle(
                    color = if (isDark) {
                        Color(0xFF071E38).copy(alpha = 0.42f)
                    } else {
                        Color.White.copy(alpha = 0.58f)
                    },
                    radius = sphereRadius,
                    center = center
                )

                // Secondary bottom glow: radial-gradient(circle at 50% 120%, <accent>66, transparent 60%)
                val bottomGlowCenter = Offset(
                    x = center.x,
                    y = (center.y - sphereRadius) + (sphereRadius * 2f * 1.20f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to spec.accentColor.copy(alpha = 0.45f),
                        0.60f to Color.Transparent,
                        center = bottomGlowCenter,
                        radius = sphereRadius * 1.35f
                    ),
                    radius = sphereRadius * 1.35f,
                    center = bottomGlowCenter
                )

                // Inset bottom shadow/glow: inset 0 -16px 30px <accent>55
                val insetBottomCenter = Offset(center.x, center.y + sphereRadius * 0.75f)
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to spec.accentColor.copy(alpha = 0.36f + 0.10f * effectiveBreath),
                        1.0f to Color.Transparent,
                        center = insetBottomCenter,
                        radius = sphereRadius * 0.95f
                    ),
                    radius = sphereRadius * 0.95f,
                    center = insetBottomCenter
                )

                // Primary upper-left radial highlight:
                // radial-gradient(circle at 32% 26%, rgba(255,255,255,.6) 0, <accent>99 20%, <accent>33 55%, transparent 74%)
                val highlightCenter = Offset(
                    x = (center.x - sphereRadius) + (sphereRadius * 2f * 0.32f),
                    y = (center.y - sphereRadius) + (sphereRadius * 2f * 0.26f)
                )
                val highlightRadius = sphereRadius * 1.48f
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color.White.copy(alpha = if (isDark) 0.62f else 0.78f),
                        0.20f to spec.accentColor.copy(alpha = 0.60f),
                        0.55f to spec.accentColor.copy(alpha = 0.22f),
                        0.74f to Color.Transparent,
                        center = highlightCenter,
                        radius = highlightRadius
                    ),
                    radius = highlightRadius,
                    center = highlightCenter
                )

                // Inset top specular sheen: inset 0 10px 22px rgba(255,255,255,.18)
                val topSheenCenter = Offset(center.x, center.y - sphereRadius * 0.72f)
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color.White.copy(alpha = 0.24f),
                        1.0f to Color.Transparent,
                        center = topSheenCenter,
                        radius = sphereRadius * 0.75f
                    ),
                    radius = sphereRadius * 0.75f,
                    center = topSheenCenter
                )
            }

            // Crisp 1.5dp accent border (#<accent>cc = 80% alpha)
            drawCircle(
                color = spec.accentColor.copy(alpha = 0.82f),
                radius = sphereRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // 2) Tilted 3D Ring (168dp, rotated ~72° on X axis with cameraDistance, rotating around Z every 6s, bright top and right arcs)
        Box(
            modifier = Modifier
                .size(168.dp)
                .graphicsLayer {
                    clip = false
                    rotationX = 72f
                    cameraDistance = 16f * density
                }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { clip = false }
            ) {
                val r = size.width / 2f
                val strokePx = 2.2.dp.toPx()
                // Base ring: 2px solid <accent>33
                drawCircle(
                    color = spec.accentColor.copy(alpha = 0.22f),
                    radius = r,
                    style = Stroke(width = strokePx)
                )
                // Rotating bright top (<accent>) and right (<accent>99) arcs around Z every 6s
                rotate(degrees = effectiveRingDeg, pivot = Offset(r, r)) {
                    // Top bright arc (centered at -90° = top, spanning 95°)
                    drawArc(
                        color = spec.accentColor,
                        startAngle = -137f,
                        sweepAngle = 95f,
                        useCenter = false,
                        topLeft = Offset.Zero,
                        size = Size(size.width, size.height),
                        style = Stroke(width = strokePx * 1.15f, cap = StrokeCap.Round)
                    )
                    // Right semi-bright arc (centered at 0° = right, spanning 90°)
                    drawArc(
                        color = spec.accentColor.copy(alpha = 0.62f),
                        startAngle = -42f,
                        sweepAngle = 88f,
                        useCenter = false,
                        topLeft = Offset.Zero,
                        size = Size(size.width, size.height),
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
        }

        // 3) Glossy Gradient Vector Icon (72dp, floating ±7dp with soft drop shadow)
        Box(
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer {
                    clip = false
                    translationY = effectiveIconFloatDp.dp.toPx()
                },
            contentAlignment = Alignment.Center
        ) {
            CareGlossyVectorIcon(
                subcategory = spec.subcategory,
                accentColor = spec.accentColor
            )
        }

        // 4) Small Orbiting Capsule (22x10dp, half white / half accent, with glow, orbiting every 7s)
        Canvas(
            modifier = Modifier
                .size(176.dp)
                .graphicsLayer { clip = false }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            rotate(degrees = effectiveCapsuleDeg, pivot = center) {
                // HTML position: left: 78px, top: -2px, width: 22px, height: 10px, border-radius: 6px
                val capW = 22.dp.toPx()
                val capH = 10.dp.toPx()
                val capLeft = 78.dp.toPx()
                val capTop = (-2).dp.toPx()
                val capCenter = Offset(capLeft + capW / 2f, capTop + capH / 2f)
                val capCorner = 5.dp.toPx()

                // Soft 10dp accent glow around the orbiting capsule (box-shadow: 0 0 10px <accent>)
                val capGlowR = 16.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to spec.accentColor.copy(alpha = 0.75f),
                        0.55f to spec.accentColor.copy(alpha = 0.28f),
                        1.0f to Color.Transparent,
                        center = capCenter,
                        radius = capGlowR
                    ),
                    radius = capGlowR,
                    center = capCenter
                )

                // Clip to the rounded pill capsule shape and draw exact 50% white / 50% accent split
                val pillPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = capLeft,
                            top = capTop,
                            right = capLeft + capW,
                            bottom = capTop + capH,
                            cornerRadius = CornerRadius(capCorner, capCorner)
                        )
                    )
                }
                clipPath(pillPath) {
                    // Left 50%: #FFFFFF
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(capLeft, capTop),
                        size = Size(capW * 0.5f, capH)
                    )
                    // Right 50%: accentColor
                    drawRect(
                        color = spec.accentColor,
                        topLeft = Offset(capLeft + capW * 0.5f, capTop),
                        size = Size(capW * 0.5f, capH)
                    )
                }
            }
        }

        // 5) Pharmacist-only small count badge on each orb (hidden for customers)
        if (isOwner && productCount != null && productCount > 0) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) Color(0xFF082B50).copy(alpha = 0.92f) else DawakWhite.copy(alpha = 0.95f),
                border = BorderStroke(1.2.dp, spec.accentColor),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .testTag("care_orb_count_badge_${spec.subcategory}")
            ) {
                Text(
                    text = "$productCount",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) spec.accentColor else DawakDarkNavy,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/**
 * Renders the 3 glossy gradient vector icons from the exact 24x24 SVG viewBox coordinates
 * in the E – Orbs 4D mockup, with a soft drop shadow.
 */
@Composable
private fun CareGlossyVectorIcon(
    subcategory: String,
    accentColor: Color
) {
    Canvas(
        modifier = Modifier
            .size(72.dp)
            .graphicsLayer { clip = false }
    ) {
        val s = size.width / 24f // Scale factor from 24x24 viewBox to 72dp Canvas
        val shadowOffsetY = 3.5.dp.toPx()
        val shadowColor = Color(0xFF031124).copy(alpha = 0.36f)

        when (subcategory) {
            "hair" -> {
                // Three flowing wavy strands:
                // M6 3c-3 4 3 6 0 9s3 6 0 9
                // M11 3c-3 4 3 6 0 9s3 6 0 9
                // M16 3c-3 4 3 6 0 9s3 6 0 9
                fun buildStrandPath(x0: Float, dyOffset: Float = 0f): Path = Path().apply {
                    moveTo(x0 * s, 3f * s + dyOffset)
                    cubicTo(
                        (x0 - 3f) * s, 7f * s + dyOffset,
                        (x0 + 3f) * s, 9f * s + dyOffset,
                        x0 * s, 12f * s + dyOffset
                    )
                    cubicTo(
                        (x0 - 3f) * s, 15f * s + dyOffset,
                        (x0 + 3f) * s, 18f * s + dyOffset,
                        x0 * s, 21f * s + dyOffset
                    )
                }

                val strandXs = floatArrayOf(6f, 11f, 16f)
                val strokeWidthPx = 2.35f * s

                // Soft shadow behind strands
                for (x0 in strandXs) {
                    drawPath(
                        path = buildStrandPath(x0, shadowOffsetY),
                        color = shadowColor,
                        style = Stroke(width = strokeWidthPx * 1.15f, cap = StrokeCap.Round)
                    )
                }

                // White -> Light-Blue (#FFFFFF -> #7CC4FF) glossy gradient stroke
                val hairBrush = Brush.linearGradient(
                    colors = listOf(Color.White, Color(0xFF7CC4FF)),
                    start = Offset(3f * s, 3f * s),
                    end = Offset(19f * s, 21f * s)
                )
                for (x0 in strandXs) {
                    drawPath(
                        path = buildStrandPath(x0),
                        brush = hairBrush,
                        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                    )
                }

                // 4-point star sparkle: M20 2l.8 1.9L22.7 5l-1.9.8L20 7.7l-.8-1.9L17.3 5l1.9-1.1z
                val sparklePath = Path().apply {
                    moveTo(20f * s, 2f * s)
                    lineTo(20.8f * s, 3.9f * s)
                    lineTo(22.7f * s, 5f * s)
                    lineTo(20.8f * s, 5.8f * s)
                    lineTo(20f * s, 7.7f * s)
                    lineTo(19.2f * s, 5.8f * s)
                    lineTo(17.3f * s, 5f * s)
                    lineTo(19.2f * s, 3.9f * s)
                    close()
                }
                drawPath(path = sparklePath, color = Color.White)
            }

            "skin" -> {
                // Droplet path: M12 2.5c3.8 4.6 6.5 7.8 6.5 11.3a6.5 6.5 0 0 1-13 0C5.5 10.3 8.2 7.1 12 2.5z
                fun buildDropletPath(dyOffset: Float = 0f): Path = Path().apply {
                    moveTo(12f * s, 2.5f * s + dyOffset)
                    cubicTo(
                        15.8f * s, 7.1f * s + dyOffset,
                        18.5f * s, 10.3f * s + dyOffset,
                        18.5f * s, 13.8f * s + dyOffset
                    )
                    arcTo(
                        rect = Rect(
                            left = 5.5f * s,
                            top = (13.8f - 6.5f) * s + dyOffset,
                            right = 18.5f * s,
                            bottom = (13.8f + 6.5f) * s + dyOffset
                        ),
                        startAngleDegrees = 0f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false
                    )
                    cubicTo(
                        5.5f * s, 10.3f * s + dyOffset,
                        8.2f * s, 7.1f * s + dyOffset,
                        12f * s, 2.5f * s + dyOffset
                    )
                    close()
                }

                // Soft shadow behind droplet
                drawPath(
                    path = buildDropletPath(shadowOffsetY),
                    color = shadowColor
                )

                // Gold gradient fill (#FFF6D6 -> #F4B740)
                val dropletBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFF6D6), Color(0xFFF4B740)),
                    start = Offset(5.5f * s, 2.5f * s),
                    end = Offset(18.5f * s, 20.3f * s)
                )
                drawPath(
                    path = buildDropletPath(),
                    brush = dropletBrush
                )

                // White curved highlight: M8.8 14.5c0-1.6.8-3 1.8-4.2
                val highlightPath = Path().apply {
                    moveTo(8.8f * s, 14.5f * s)
                    cubicTo(
                        8.8f * s, 12.9f * s,
                        9.6f * s, 11.5f * s,
                        10.6f * s, 10.3f * s
                    )
                }
                drawPath(
                    path = highlightPath,
                    color = Color.White.copy(alpha = 0.90f),
                    style = Stroke(width = 1.5f * s, cap = StrokeCap.Round)
                )

                // 4-point star sparkle: M19.5 3l.7 1.6 1.6.7-1.6.7-.7 1.6-.7-1.6-1.6-.7 1.6-.7z
                val sparklePath = Path().apply {
                    moveTo(19.5f * s, 3f * s)
                    lineTo(20.2f * s, 4.6f * s)
                    lineTo(21.8f * s, 5.3f * s)
                    lineTo(20.2f * s, 6.0f * s)
                    lineTo(19.5f * s, 7.6f * s)
                    lineTo(18.8f * s, 6.0f * s)
                    lineTo(17.2f * s, 5.3f * s)
                    lineTo(18.8f * s, 4.6f * s)
                    close()
                }
                drawPath(path = sparklePath, color = Color.White)
            }

            "body" -> {
                // LOTION bottle with white pump head, mint->turquoise body (#E4FFF9 -> #20C9B0),
                // semi-transparent white label, and small plus mark:
                // Soft drop shadow under bottle body
                drawRoundRect(
                    color = shadowColor,
                    topLeft = Offset(6.5f * s, 6.5f * s + shadowOffsetY),
                    size = Size(11f * s, 15f * s),
                    cornerRadius = CornerRadius(3.3f * s, 3.3f * s)
                )

                // 1) White pump head cap: <rect x="10.2" y="2.5" width="3.6" height="2" rx="1" fill="#fff"/>
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(10.2f * s, 2.5f * s),
                    size = Size(3.6f * s, 2.0f * s),
                    cornerRadius = CornerRadius(1.0f * s, 1.0f * s)
                )

                // 2) White pump nozzle spout: <path d="M13.8 3.5h3" stroke="#fff" stroke-width="1.6" stroke-linecap="round"/>
                drawLine(
                    color = Color.White,
                    start = Offset(13.8f * s, 3.5f * s),
                    end = Offset(16.8f * s, 3.5f * s),
                    strokeWidth = 1.6f * s,
                    cap = StrokeCap.Round
                )

                // 3) Mint bottle neck collar: <rect x="10" y="4.5" width="4" height="2.2" fill="#BFF3EA"/>
                drawRect(
                    color = Color(0xFFBFF3EA),
                    topLeft = Offset(10f * s, 4.5f * s),
                    size = Size(4f * s, 2.2f * s)
                )

                // 4) Mint -> Turquoise lotion bottle body (#E4FFF9 -> #20C9B0):
                // <rect x="6.5" y="6.5" width="11" height="15" rx="3.3" fill="url(#gb)"/>
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFE4FFF9), Color(0xFF20C9B0)),
                        start = Offset(6.5f * s, 6.5f * s),
                        end = Offset(17.5f * s, 21.5f * s)
                    ),
                    topLeft = Offset(6.5f * s, 6.5f * s),
                    size = Size(11f * s, 15f * s),
                    cornerRadius = CornerRadius(3.3f * s, 3.3f * s)
                )

                // 5) Semi-transparent white label: <rect x="9" y="11" width="6" height="5.5" rx="1.5" fill="#fff" opacity=".6"/>
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.62f),
                    topLeft = Offset(9f * s, 11f * s),
                    size = Size(6f * s, 5.5f * s),
                    cornerRadius = CornerRadius(1.5f * s, 1.5f * s)
                )

                // 6) Small turquoise plus mark on label:
                // <path d="M12 12.2v3.1M10.45 13.75h3.1" stroke="#20C9B0" stroke-width="1.2" stroke-linecap="round"/>
                drawLine(
                    color = Color(0xFF20C9B0),
                    start = Offset(12f * s, 12.2f * s),
                    end = Offset(12f * s, 15.3f * s),
                    strokeWidth = 1.25f * s,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF20C9B0),
                    start = Offset(10.45f * s, 13.75f * s),
                    end = Offset(13.55f * s, 13.75f * s),
                    strokeWidth = 1.25f * s,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private data class CareBgCapsuleSpec(
    val id: Int,
    val isTablet: Boolean,
    val baseNormX: Float,
    val baseNormY: Float,
    val sizeDp: Float, // ~28–70dp
    val color: Color,  // #38A8FF, #F4C66A, #20C9B0, #FFFFFF, #7C9CFF
    val isFarDepth: Boolean,
    val parallaxFactor: Float,
    val floatSpeedX: Float,
    val floatSpeedY: Float,
    val phaseX: Float,
    val phaseY: Float,
    val baseAngleDeg: Float,
    val rotSpeedZ: Float,
    val rotSpeed3D: Float,
    var scatterX: Float = 0f,
    var scatterY: Float = 0f,
    var scatterVx: Float = 0f,
    var scatterVy: Float = 0f
)

/**
 * Requirement 7:
 * 11 floating, rotating 3D capsules/tablets in sizes ~28–70dp
 * (colors #38A8FF, #F4C66A, #20C9B0, #FFFFFF, #7C9CFF), with depth blur on the far ones,
 * on a single Canvas layer; gyroscope parallax and soft scatter on touch;
 * paused when not visible; respects reduce-motion.
 */
@Composable
internal fun CareFloating3DCapsulesCanvas(
    isDark: Boolean,
    reducedMotion: Boolean,
    activeTouch: Offset?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isVisible by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isVisible = event != Lifecycle.Event.ON_PAUSE && event != Lifecycle.Event.ON_STOP
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val items = remember {
        val cBlue = Color(0xFF38A8FF)
        val cGold = Color(0xFFF4C66A)
        val cTeal = Color(0xFF20C9B0)
        val cWhite = Color(0xFFFFFFFF)
        val cPeriwinkle = Color(0xFF7C9CFF)

        listOf(
            // Far depth (with depth blur, sizes 28–38dp)
            CareBgCapsuleSpec(0, isTablet = false, baseNormX = 0.14f, baseNormY = 0.11f, sizeDp = 30f, color = cBlue, isFarDepth = true, parallaxFactor = 10f, floatSpeedX = 0.38f, floatSpeedY = 0.46f, phaseX = 0.4f, phaseY = 1.2f, baseAngleDeg = -28f, rotSpeedZ = 14f, rotSpeed3D = 0.55f),
            CareBgCapsuleSpec(1, isTablet = true,  baseNormX = 0.84f, baseNormY = 0.16f, sizeDp = 28f, color = cGold, isFarDepth = true, parallaxFactor = 11f, floatSpeedX = 0.42f, floatSpeedY = 0.35f, phaseX = 2.1f, phaseY = 0.8f, baseAngleDeg = 34f, rotSpeedZ = -12f, rotSpeed3D = 0.48f),
            CareBgCapsuleSpec(2, isTablet = false, baseNormX = 0.22f, baseNormY = 0.48f, sizeDp = 34f, color = cTeal, isFarDepth = true, parallaxFactor = 12f, floatSpeedX = 0.33f, floatSpeedY = 0.50f, phaseX = 3.5f, phaseY = 2.4f, baseAngleDeg = 52f, rotSpeedZ = 16f, rotSpeed3D = 0.62f),
            CareBgCapsuleSpec(3, isTablet = true,  baseNormX = 0.78f, baseNormY = 0.74f, sizeDp = 32f, color = cPeriwinkle, isFarDepth = true, parallaxFactor = 10f, floatSpeedX = 0.45f, floatSpeedY = 0.40f, phaseX = 1.7f, phaseY = 4.1f, baseAngleDeg = -40f, rotSpeedZ = -15f, rotSpeed3D = 0.50f),

            // Mid depth (sizes 42–54dp)
            CareBgCapsuleSpec(4, isTablet = false, baseNormX = 0.88f, baseNormY = 0.38f, sizeDp = 46f, color = cBlue, isFarDepth = false, parallaxFactor = 20f, floatSpeedX = 0.52f, floatSpeedY = 0.44f, phaseX = 0.9f, phaseY = 3.0f, baseAngleDeg = 22f, rotSpeedZ = 19f, rotSpeed3D = 0.72f),
            CareBgCapsuleSpec(5, isTablet = false, baseNormX = 0.10f, baseNormY = 0.66f, sizeDp = 50f, color = cGold, isFarDepth = false, parallaxFactor = 22f, floatSpeedX = 0.48f, floatSpeedY = 0.56f, phaseX = 4.2f, phaseY = 1.5f, baseAngleDeg = -36f, rotSpeedZ = -18f, rotSpeed3D = 0.68f),
            CareBgCapsuleSpec(6, isTablet = true,  baseNormX = 0.52f, baseNormY = 0.26f, sizeDp = 42f, color = cWhite, isFarDepth = false, parallaxFactor = 18f, floatSpeedX = 0.40f, floatSpeedY = 0.48f, phaseX = 2.8f, phaseY = 5.0f, baseAngleDeg = 15f, rotSpeedZ = 14f, rotSpeed3D = 0.60f),
            CareBgCapsuleSpec(7, isTablet = false, baseNormX = 0.46f, baseNormY = 0.86f, sizeDp = 52f, color = cTeal, isFarDepth = false, parallaxFactor = 21f, floatSpeedX = 0.55f, floatSpeedY = 0.42f, phaseX = 5.1f, phaseY = 2.2f, baseAngleDeg = -18f, rotSpeedZ = 21f, rotSpeed3D = 0.75f),

            // Near depth (sizes 58–70dp)
            CareBgCapsuleSpec(8,  isTablet = false, baseNormX = 0.08f, baseNormY = 0.28f, sizeDp = 64f, color = cPeriwinkle, isFarDepth = false, parallaxFactor = 30f, floatSpeedX = 0.60f, floatSpeedY = 0.50f, phaseX = 1.1f, phaseY = 3.7f, baseAngleDeg = 42f, rotSpeedZ = -22f, rotSpeed3D = 0.82f),
            CareBgCapsuleSpec(9,  isTablet = false, baseNormX = 0.90f, baseNormY = 0.60f, sizeDp = 70f, color = cGold, isFarDepth = false, parallaxFactor = 32f, floatSpeedX = 0.50f, floatSpeedY = 0.62f, phaseX = 3.9f, phaseY = 0.6f, baseAngleDeg = -48f, rotSpeedZ = 24f, rotSpeed3D = 0.88f),
            CareBgCapsuleSpec(10, isTablet = true,  baseNormX = 0.16f, baseNormY = 0.90f, sizeDp = 58f, color = cWhite, isFarDepth = false, parallaxFactor = 28f, floatSpeedX = 0.56f, floatSpeedY = 0.46f, phaseX = 2.3f, phaseY = 4.6f, baseAngleDeg = 28f, rotSpeedZ = -19f, rotSpeed3D = 0.78f)
        )
    }

    val perfTier = com.example.ui.perf.DawakPerformanceManager.currentTier
    val isGlobalPaused = com.example.ui.perf.DawakPerformanceManager.shouldPauseBackgroundAnimations
    val activeItemCount = com.example.ui.perf.DawakPerformanceManager.pillCountForTier(perfTier).coerceAtMost(items.size)
    com.example.ui.perf.RememberSharedTiltSensor(enabled = isVisible && !reducedMotion && !isGlobalPaused)

    var timeSec by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableIntStateOf(0) }
    var canvasW by remember { mutableFloatStateOf(1080f) }
    var canvasH by remember { mutableFloatStateOf(2200f) }

    val currentActiveTouch by rememberUpdatedState(activeTouch)

    // Physics & float loop (paused when hidden/backgrounded/scrolling/IME open; 30fps cap, 60fps on direct touch)
    LaunchedEffect(isVisible, reducedMotion, isGlobalPaused, perfTier) {
        if (!isVisible || reducedMotion || isGlobalPaused) return@LaunchedEffect
        var lastNs = System.nanoTime()
        while (true) {
            withFrameNanos { nowNs ->
                val touch = currentActiveTouch
                val targetFrameIntervalNs = com.example.ui.perf.DawakPerformanceManager.frameIntervalNanos(
                    tier = perfTier,
                    isDirectTouchActive = touch != null
                )
                val elapsedNs = nowNs - lastNs
                if (elapsedNs < targetFrameIntervalNs) return@withFrameNanos
                val dt = (elapsedNs / 1_000_000_000f).coerceIn(0.005f, 0.08f)
                lastNs = nowNs
                timeSec += dt

                val w = canvasW.coerceAtLeast(320f)
                val h = canvasH.coerceAtLeast(640f)

                for (i in 0 until activeItemCount) {
                    val item = items[i]
                    if (touch != null) {
                        val itemX = item.baseNormX * w + item.scatterX
                        val itemY = item.baseNormY * h + item.scatterY
                        val dx = itemX - touch.x
                        val dy = itemY - touch.y
                        val dist = hypot(dx, dy)
                        val scatterRadius = 260f
                        if (dist in 1f..scatterRadius) {
                            val norm = (scatterRadius - dist) / scatterRadius
                            val push = norm * norm * 920f * dt
                            item.scatterVx += (dx / dist) * push
                            item.scatterVy += (dy / dist) * push
                        }
                    }

                    if (item.scatterX != 0f || item.scatterY != 0f || item.scatterVx != 0f || item.scatterVy != 0f) {
                        val ax = -16f * item.scatterX - 5.5f * item.scatterVx
                        val ay = -16f * item.scatterY - 5.5f * item.scatterVy
                        item.scatterVx += ax * dt
                        item.scatterVy += ay * dt
                        item.scatterX += item.scatterVx * dt
                        item.scatterY += item.scatterVy * dt
                        if (abs(item.scatterX) < 0.1f && abs(item.scatterY) < 0.1f &&
                            abs(item.scatterVx) < 0.2f && abs(item.scatterVy) < 0.2f
                        ) {
                            item.scatterX = 0f
                            item.scatterY = 0f
                            item.scatterVx = 0f
                            item.scatterVy = 0f
                        }
                    }
                }
                frameTick++
            }
        }
    }

    // Single Canvas layer rendering 3D capsules/tablets (zero BlurMaskFilter)
    Canvas(
        modifier = modifier.testTag("care_capsules_3d_canvas")
    ) {
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        canvasW = size.width
        canvasH = size.height
        val sharedTx = com.example.ui.perf.DawakPerformanceManager.sharedTiltX
        val sharedTy = com.example.ui.perf.DawakPerformanceManager.sharedTiltY

        for (i in 0 until activeItemCount) {
            val item = items[i]
            val floatOffsetX = if (reducedMotion) 0f else sin(timeSec * item.floatSpeedX + item.phaseX) * 14.dp.toPx()
            val floatOffsetY = if (reducedMotion) 0f else cos(timeSec * item.floatSpeedY + item.phaseY) * 18.dp.toPx()
            val parallaxX = if (reducedMotion) 0f else sharedTx * item.parallaxFactor.dp.toPx()
            val parallaxY = if (reducedMotion) 0f else sharedTy * item.parallaxFactor.dp.toPx()

            val cx = item.baseNormX * size.width + floatOffsetX + parallaxX + item.scatterX
            val cy = item.baseNormY * size.height + floatOffsetY + parallaxY + item.scatterY
            val sizePx = item.sizeDp.dp.toPx()
            val angleDeg = item.baseAngleDeg + if (reducedMotion) 0f else (timeSec * item.rotSpeedZ)
            val rot3DPhase = if (reducedMotion) 0.4f else (timeSec * item.rotSpeed3D + item.phaseX)
            val foreshortenX = 0.68f + 0.32f * abs(cos(rot3DPhase))

            val baseAlpha = when {
                item.isFarDepth && isDark -> 0.20f
                item.isFarDepth && !isDark -> 0.18f
                isDark -> 0.36f
                else -> 0.28f
            }

            drawCare3DCapsuleOrTablet(
                item = item,
                cx = cx,
                cy = cy,
                sizePx = sizePx,
                angleDeg = angleDeg,
                foreshortenX = foreshortenX,
                baseAlpha = baseAlpha,
                isDark = isDark
            )
        }
    }
}

private fun DrawScope.drawCare3DCapsuleOrTablet(
    item: CareBgCapsuleSpec,
    cx: Float,
    cy: Float,
    sizePx: Float,
    angleDeg: Float,
    foreshortenX: Float,
    baseAlpha: Float,
    isDark: Boolean
) {
    rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
        scale(scaleX = foreshortenX, scaleY = 1f, pivot = Offset(cx, cy)) {
            if (item.isFarDepth) {
                // Soft depth-of-field appearance via layered translucent fill (replaces expensive BlurMaskFilter)
                if (item.isTablet) {
                    val r = sizePx * 0.42f
                    drawCircle(
                        color = item.color.copy(alpha = baseAlpha * 0.38f),
                        radius = r * 1.24f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = item.color.copy(alpha = baseAlpha * 0.72f),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                } else {
                    val halfW = sizePx * 0.5f
                    val halfH = sizePx * 0.23f
                    val haloPad = sizePx * 0.08f
                    drawRoundRect(
                        color = item.color.copy(alpha = baseAlpha * 0.36f),
                        topLeft = Offset(cx - halfW - haloPad, cy - halfH - haloPad),
                        size = Size((halfW + haloPad) * 2f, (halfH + haloPad) * 2f),
                        cornerRadius = CornerRadius(halfH + haloPad, halfH + haloPad)
                    )
                    drawRoundRect(
                        color = item.color.copy(alpha = baseAlpha * 0.72f),
                        topLeft = Offset(cx - halfW, cy - halfH),
                        size = Size(halfW * 2f, halfH * 2f),
                        cornerRadius = CornerRadius(halfH, halfH)
                    )
                }
            } else if (item.isTablet) {
                // 3D Round Tablet with rim highlight and center score line
                val r = sizePx * 0.38f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (baseAlpha * 1.25f).coerceAtMost(0.65f)),
                            item.color.copy(alpha = baseAlpha),
                            item.color.copy(alpha = baseAlpha * 0.65f)
                        ),
                        center = Offset(cx - r * 0.28f, cy - r * 0.28f),
                        radius = r * 1.35f
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = baseAlpha * 0.55f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawLine(
                    color = if (isDark) Color.White.copy(alpha = baseAlpha * 0.6f) else DawakDarkNavy.copy(alpha = baseAlpha * 0.45f),
                    start = Offset(cx - r * 0.58f, cy),
                    end = Offset(cx + r * 0.58f, cy),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            } else {
                // Two-tone 3D Medicine Capsule (half white, half accent color) with specular highlight
                val capW = sizePx
                val capH = sizePx * 0.44f
                val left = cx - capW * 0.5f
                val top = cy - capH * 0.5f
                val corner = capH * 0.5f

                // Ambient glow behind near/mid capsule
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            item.color.copy(alpha = baseAlpha * 0.38f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = capW * 0.65f
                    ),
                    radius = capW * 0.65f,
                    center = Offset(cx, cy)
                )

                val pillClip = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = left,
                            top = top,
                            right = left + capW,
                            bottom = top + capH,
                            cornerRadius = CornerRadius(corner, corner)
                        )
                    )
                }
                clipPath(pillClip) {
                    // Left half: White with subtle 3D shading
                    drawRect(
                        color = Color.White.copy(alpha = (baseAlpha * 1.15f).coerceAtMost(0.58f)),
                        topLeft = Offset(left, top),
                        size = Size(capW * 0.5f, capH)
                    )
                    // Right half: Accent color
                    drawRect(
                        color = item.color.copy(alpha = (baseAlpha * 1.2f).coerceAtMost(0.62f)),
                        topLeft = Offset(cx, top),
                        size = Size(capW * 0.5f, capH)
                    )
                    // Top glossy 3D highlight streak
                    drawRoundRect(
                        color = Color.White.copy(alpha = (baseAlpha * 0.85f).coerceAtMost(0.45f)),
                        topLeft = Offset(left + capW * 0.14f, top + capH * 0.18f),
                        size = Size(capW * 0.72f, capH * 0.22f),
                        cornerRadius = CornerRadius(capH * 0.11f, capH * 0.11f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CareCategoryProductsPage(
    spec: CareCategorySpec,
    pageState: CatalogSectionPageState,
    filterState: CatalogFilterState,
    savedScroll: CareScrollPosition,
    language: AppLanguage,
    strings: Strings,
    scrollToTopTrigger: Int,
    favoriteProductIds: Set<Long>,
    onBackToLanding: () -> Unit,
    onFilterStateChange: (CatalogFilterState) -> Unit,
    onScrollPositionChanged: (index: Int, offset: Int) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpenProduct: (ProductEntity) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onToggleFavorite: (ProductEntity) -> Unit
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

    var showSortSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var debouncedSearch by remember(spec.subcategory) { mutableStateOf(filterState.search) }

    val columnState = rememberLazyListState()

    LaunchedEffect(columnState, spec.subcategory) {
        snapshotFlow {
            columnState.firstVisibleItemIndex to columnState.firstVisibleItemScrollOffset
        }
            .distinctUntilChanged()
            .collect { (idx, off) ->
                onScrollPositionChanged(idx, off)
            }
    }

    ObserveScrollForBackgroundPerf(
        isScrollInProgress = columnState.isScrollInProgress,
        scrollIndex = columnState.firstVisibleItemIndex,
        scrollOffsetPx = columnState.firstVisibleItemScrollOffset
    )

    var isRetryingAfterError by remember(spec.subcategory) { mutableStateOf(false) }
    var hasCompletedFirstLoad by remember(spec.subcategory) { mutableStateOf(false) }

    LaunchedEffect(filterState.search) {
        if (filterState.search.isBlank()) {
            debouncedSearch = ""
        } else if (debouncedSearch != filterState.search) {
            delay(300)
            debouncedSearch = filterState.search
        }
    }

    val effectiveItems = pageState.items
    val effectiveIsLoadingInitial = pageState.isLoadingInitial
    val effectiveIsLoadingMore = pageState.isLoadingMore
    val effectiveHasMore = pageState.hasMore
    val effectiveErrorAr = pageState.errorAr
    val effectiveIsFromCache = pageState.isFromCache
    val effectiveTotalCount = pageState.totalCount.takeIf { it > 0 } ?: effectiveItems.size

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

    val subTypeOptions = remember(effectiveItems, strings) {
        extractCatalogSubTypes("skincare", effectiveItems, strings)
    }

    val priceBounds = remember(effectiveItems) {
        computeCatalogPriceBounds(effectiveItems)
    }

    val displayedItems = remember(
        effectiveItems,
        filterState.selectedSubType,
        subTypeOptions
    ) {
        if (filterState.selectedSubType.isBlank()) {
            effectiveItems
        } else {
            val subTypeIsSubcat = subTypeOptions.firstOrNull { it.key == filterState.selectedSubType }?.isSubcategoryFallback == true
            effectiveItems.filter { p ->
                if (subTypeIsSubcat) {
                    p.subcategoryEn.equals(filterState.selectedSubType, ignoreCase = true) ||
                        p.subcategoryAr == filterState.selectedSubType
                } else {
                    p.skinType.equals(filterState.selectedSubType, ignoreCase = true)
                }
            }
        }
    }

    val allCareRows = remember(displayedItems) {
        displayedItems.chunked(10)
    }

    var visibleRowCount by remember(spec.subcategory) { mutableIntStateOf(3) }
    var pendingRevealNextRow by remember(spec.subcategory) { mutableStateOf(false) }

    LaunchedEffect(
        filterState.search,
        filterState.sortOption,
        filterState.inStockOnly,
        filterState.selectedSubType,
        filterState.minPrice,
        filterState.maxPrice
    ) {
        visibleRowCount = 3
        pendingRevealNextRow = false
    }

    val visibleCareRows = remember(allCareRows, visibleRowCount) {
        allCareRows.take(visibleRowCount)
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

    LaunchedEffect(allCareRows.size, pendingRevealNextRow) {
        if (pendingRevealNextRow && allCareRows.size > visibleRowCount) {
            visibleRowCount += 1
            pendingRevealNextRow = false
        }
    }

    LaunchedEffect(
        nearBottomOfRows,
        allCareRows.size,
        visibleRowCount,
        effectiveHasMore,
        effectiveIsLoadingMore,
        effectiveIsLoadingInitial
    ) {
        if (!nearBottomOfRows || effectiveIsLoadingInitial || displayedItems.isEmpty()) return@LaunchedEffect

        if (allCareRows.size > visibleRowCount) {
            visibleRowCount += 1
        } else if (effectiveHasMore && !effectiveIsLoadingMore) {
            pendingRevealNextRow = true
            onLoadMore()
        }
    }

    val activeFilterCount = filterState.secondaryFilterCount(priceBounds)
    val isPriceFilterActive = filterState.isPriceFilterActive(priceBounds)
    val isSearchingActive = filterState.search.isNotBlank() &&
        (effectiveIsLoadingInitial || filterState.search != debouncedSearch)

    val turquoiseRetryBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF19F0D0), Color(0xFF1AA7F0))
        )
    }
    val turquoiseRetryTextColor = Color(0xFF03154D)

    val bottomNavPadding = LocalBottomNavContentPadding.current
    com.example.ui.perf.ReportListScrollingToPerf(ownerKey = "care_${spec.subcategory}", listState = columnState)
    val visibleRowKeys by remember(columnState) {
        derivedStateOf {
            columnState.layoutInfo.visibleItemsInfo.mapTo(HashSet()) { it.key }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("care_category_page_${spec.subcategory}")
    ) {
        val careBgTheme = when (spec.subcategory) {
            "skin" -> com.example.ui.components.DawakPageBackgroundTheme.SKIN
            "hair" -> com.example.ui.components.DawakPageBackgroundTheme.HAIR
            else -> com.example.ui.components.DawakPageBackgroundTheme.BODY
        }
        com.example.ui.components.DawakCatalogPatternBackground(
            pageTheme = careBgTheme,
            isScreenVisible = isScreenVisible,
            reducedMotion = reducedMotion
        )
        LazyColumn(
            state = columnState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 16.dp,
                bottom = maxOf(bottomNavPadding + 24.dp, 56.dp)
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "care_category_header_and_search", contentType = "care_header") {
                val headerTheme = remember(spec.subcategory) {
                    careHeaderThemeFor(spec.subcategory)
                }
                val shortTitle = when (spec.subcategory) {
                    "hair" -> strings.careShortHair
                    "skin" -> strings.careShortSkin
                    else -> strings.careShortBody
                }
                val searchPlaceholder = when (spec.subcategory) {
                    "hair" -> strings.careSearchHairHint
                    "skin" -> strings.careSearchSkinHint
                    else -> strings.careSearchBodyHint
                }
                val totalResultCount = if (filterState.selectedSubType.isNotBlank()) {
                    displayedItems.size
                } else {
                    effectiveTotalCount
                }
                val countText = if (totalResultCount == 1) {
                    strings.singleProductCount
                } else {
                    String.format(Locale.US, strings.productCountFormat, totalResultCount)
                }
                CareCategoryHeaderWithTuckedSearch(
                    header = {
                        CareCategoryGlassHeader(
                            theme = headerTheme,
                            sectionLabel = strings.careSectionLabel,
                            shortTitle = shortTitle,
                            countText = countText,
                            backContentDescription = strings.searchBack,
                            onBackClick = onBackToLanding,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    tuckedSearch = {
                        CareCategoryTuckedSearchSection(
                            categoryColor = headerTheme.categoryColor,
                            searchPlaceholder = searchPlaceholder,
                            search = filterState.search,
                            onSearchChange = { query ->
                                onFilterStateChange(filterState.copy(search = query, currentPage = 0))
                            },
                            totalResultCount = totalResultCount,
                            sortOption = filterState.sortOption,
                            onOpenSortSheet = { showSortSheet = true },
                            activeFilterCount = activeFilterCount,
                            onOpenFilterSheet = { showFilterSheet = true },
                            inStockOnly = filterState.inStockOnly,
                            onClearInStock = {
                                onFilterStateChange(filterState.copy(inStockOnly = false, currentPage = 0))
                            },
                            selectedSubType = filterState.selectedSubType,
                            subTypeOptions = subTypeOptions,
                            onClearSubType = {
                                onFilterStateChange(filterState.copy(selectedSubType = "", currentPage = 0))
                            },
                            isPriceFilterActive = isPriceFilterActive,
                            activeMinPrice = filterState.minPrice,
                            activeMaxPrice = filterState.maxPrice,
                            onClearPriceFilter = {
                                onFilterStateChange(filterState.copy(minPrice = null, maxPrice = null, currentPage = 0))
                            },
                            language = language,
                            strings = strings,
                            products = effectiveItems,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )
            }

            if (isSearchingActive) {
                item(key = "care_searching_pill_loader") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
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

            if (effectiveErrorAr != null && displayedItems.isNotEmpty() && !effectiveIsLoadingInitial) {
                item(key = "care_error_cache_banner") {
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

            if (effectiveIsLoadingInitial && displayedItems.isEmpty()) {
                if (!isSearchingActive) {
                    item(key = "care_loading_pill_state") {
                        val loaderSize = if (isRetryingAfterError || hasCompletedFirstLoad) {
                            PillLoaderSize.Medium
                        } else {
                            PillLoaderSize.Large
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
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
                item(key = "care_error_empty_state") {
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
            } else if (displayedItems.isEmpty()) {
                item(key = "care_empty_state") {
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
                                    if (filterState.hasAnyFilterOrSearch(priceBounds)) {
                                        RoyalGradientButton(
                                            onClick = {
                                                debouncedSearch = ""
                                                onFilterStateChange(CatalogFilterState())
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
            } else {
                itemsIndexed(
                    items = visibleCareRows,
                    key = { rowIdx, rowItems -> "care_carousel_row_${spec.subcategory}_${rowIdx}_${rowItems.firstOrNull()?.id ?: 0L}" },
                    contentType = { _, _ -> "care_carousel_row" }
                ) { rowIdx, rowMedicines ->
                    val rowKey = "care_carousel_row_${spec.subcategory}_${rowIdx}_${rowMedicines.firstOrNull()?.id ?: 0L}"
                    MedicineCenterFocusRow(
                        rowIndex = rowIdx,
                        rowKey = rowKey,
                        medicines = rowMedicines,
                        isScreenVisible = isScreenVisible,
                        isRowVisible = rowKey in visibleRowKeys,
                        isSearchOrFilterActive = filterState.hasAnyFilterOrSearch(priceBounds),
                        reducedMotion = reducedMotion,
                        language = language,
                        strings = strings,
                        favoriteProductIds = favoriteProductIds,
                        onOpenProduct = onOpenProduct,
                        onAddToCart = onAddToCart,
                        onToggleFavorite = onToggleFavorite,
                        onHorizontalScrollStateChanged = { _ -> },
                        onApproachingEnd = {
                            if (rowIdx >= visibleCareRows.lastIndex - 1) {
                                if (allCareRows.size > visibleRowCount) {
                                    visibleRowCount += 1
                                } else if (effectiveHasMore && !effectiveIsLoadingMore) {
                                    pendingRevealNextRow = true
                                    onLoadMore()
                                }
                            }
                        }
                    )
                }

                if (effectiveIsLoadingMore) {
                    item(key = "care_load_more_spinner", contentType = "care_spinner") {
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
            currentSort = filterState.sortOption,
            strings = strings,
            onSelectSort = { opt ->
                onFilterStateChange(filterState.copy(sortOption = opt, currentPage = 0))
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false }
        )
    }

    if (showFilterSheet) {
        CatalogFilterBottomSheet(
            section = "skincare",
            sectionProducts = effectiveItems,
            debouncedSearch = debouncedSearch,
            selectedCategory = spec.subcategory,
            initialInStockOnly = filterState.inStockOnly,
            initialSubType = filterState.selectedSubType,
            initialMinPrice = filterState.minPrice,
            initialMaxPrice = filterState.maxPrice,
            priceBounds = priceBounds,
            subTypeOptions = subTypeOptions,
            language = language,
            strings = strings,
            onApply = { inStock, subType, minP, maxP ->
                onFilterStateChange(
                    filterState.copy(
                        inStockOnly = inStock,
                        selectedSubType = subType,
                        minPrice = minP,
                        maxPrice = maxP,
                        currentPage = 0
                    )
                )
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }
}

/**
 * Deterministic layout that places the Phase 1 Glass Header (z-index 2) above
 * the Phase 2 Tucked Search Section (z-index 1) with an exact 8dp vertical overlap
 * so the search panel slides out from under the header with zero scroll jump.
 */
@Composable
private fun CareCategoryHeaderWithTuckedSearch(
    header: @Composable () -> Unit,
    tuckedSearch: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Layout(
        content = {
            header()
            tuckedSearch()
        },
        modifier = modifier.fillMaxWidth()
    ) { measurables, constraints ->
        val looseConstraints = constraints.copy(minHeight = 0)
        val headerPlaceable = measurables[0].measure(looseConstraints)
        val searchPlaceable = measurables[1].measure(looseConstraints)
        val overlapPx = 8.dp.roundToPx()
        val searchTopY = (headerPlaceable.height - overlapPx).coerceAtLeast(0)
        val totalHeight = searchTopY + searchPlaceable.height

        layout(constraints.maxWidth, totalHeight) {
            // Tucked search panel drawn underneath (zIndex = 1f)
            searchPlaceable.placeRelative(x = 0, y = searchTopY, zIndex = 1f)
            // Glass header bar + protruding 3D orb drawn above (zIndex = 2f)
            headerPlaceable.placeRelative(x = 0, y = 0, zIndex = 2f)
        }
    }
}

/**
 * PHASE 1: Reusable glass header bar component with 3 color themes (Hair #6EA8FF, Skin #E6B85C, Body #3CC9B0)
 * and a 68dp 3D orb sticking out of the start edge (top-right in Arabic RTL, mirrored in English LTR).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareCategoryGlassHeader(
    theme: CareCategoryHeaderTheme,
    sectionLabel: String,
    shortTitle: String,
    countText: String,
    backContentDescription: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    var isOrbPressed by remember { mutableStateOf(false) }

    val orbPressScale by animateFloatAsState(
        targetValue = if (isOrbPressed && !reducedMotion) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "headerOrbPressScale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "careHeaderOrb_${theme.subcategory}")
    val orbitPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "headerCapsuleOrbit"
    )
    val ringBreathDeg by infiniteTransition.animateFloat(
        initialValue = -23.5f,
        targetValue = -20.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "headerRingTilt"
    )

    // Top 22dp padding accommodates the 68dp orb protruding 22dp above the 54dp header bar
    Box(
        modifier = modifier
            .padding(top = 22.dp)
            .graphicsLayer { clip = false }
    ) {
        // Ambient background glow on the opposite/end side (.glow: 110x110dp radial gradient at 20% alpha)
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { clip = false }
        ) {
            val glowRadius = 55.dp.toPx()
            val glowX = if (isRtl) 65.dp.toPx() else (size.width - 65.dp.toPx())
            val glowCenter = Offset(x = glowX, y = 18.dp.toPx())
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to theme.categoryColor.copy(alpha = if (isDark) 0.22f else 0.16f),
                    0.70f to Color.Transparent,
                    center = glowCenter,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = glowCenter
            )
        }

        // Glass Header Bar (.hdr: height ~54dp, top corners 18dp, bottom corners 8dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 54.dp)
                .graphicsLayer { clip = false }
        ) {
            // Custom Canvas drawing the exact vertical gradient (26% -> 7% alpha),
            // 1dp border (45% alpha), top inner highlight (22% white),
            // 2dp solid bottom line in full category color, and soft glow beneath it.
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { clip = false }
            ) {
                val w = size.width
                val h = size.height
                val topR = 18.dp.toPx()
                val botR = 8.dp.toPx()

                val barPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            rect = Rect(0f, 0f, w, h),
                            topLeft = CornerRadius(topR, topR),
                            topRight = CornerRadius(topR, topR),
                            bottomRight = CornerRadius(botR, botR),
                            bottomLeft = CornerRadius(botR, botR)
                        )
                    )
                }

                // Soft glow beneath the 2dp bottom line (box-shadow: 0 10px 20px -8px rgba(r, .65))
                val glowHeight = 16.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to theme.categoryColor.copy(alpha = if (isDark) 0.52f else 0.36f),
                        0.55f to theme.categoryColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                        1.0f to Color.Transparent,
                        startY = h - 2.dp.toPx(),
                        endY = h + glowHeight
                    ),
                    topLeft = Offset(6.dp.toPx(), h - 2.dp.toPx()),
                    size = Size((w - 12.dp.toPx()).coerceAtLeast(0f), glowHeight),
                    cornerRadius = CornerRadius(botR, botR)
                )

                // Dark/light glass base + vertical gradient of category color (26% to 7% alpha)
                clipPath(barPath) {
                    drawRect(
                        color = if (isDark) Color(0xFF0A1A33).copy(alpha = 0.86f) else Color(0xFFF2F7FF).copy(alpha = 0.92f)
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to theme.categoryColor.copy(alpha = 0.26f),
                            1.0f to theme.categoryColor.copy(alpha = 0.07f)
                        )
                    )
                    // Top inner 1dp specular highlight: inset 0 1px 0 rgba(255,255,255,.22)
                    drawLine(
                        color = Color.White.copy(alpha = if (isDark) 0.22f else 0.65f),
                        start = Offset(topR * 0.6f, 1.dp.toPx()),
                        end = Offset(w - topR * 0.6f, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                    // 2dp solid bottom line in full category color
                    val bottomStroke = 2.dp.toPx()
                    drawLine(
                        color = theme.categoryColor,
                        start = Offset(0f, h - bottomStroke * 0.5f),
                        end = Offset(w, h - bottomStroke * 0.5f),
                        strokeWidth = bottomStroke
                    )
                }

                // 1dp border of category color (45% alpha)
                drawPath(
                    path = barPath,
                    color = theme.categoryColor.copy(alpha = 0.45f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Header Content: start padding 96dp reserves room for the 68dp orb at start=12dp (no overlap on small phones)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 54.dp)
                    .padding(start = 96.dp, end = 6.dp, top = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = sectionLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        ),
                        fontWeight = FontWeight.Medium,
                        color = theme.categoryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("care_category_header_label")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = shortTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                lineHeight = 22.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) DawakWhite else DawakDarkNavy,
                            maxLines = 1,
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .testTag("care_category_header_title")
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = theme.categoryColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, theme.categoryColor.copy(alpha = 0.40f)),
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            Text(
                                text = countText,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.categoryColor,
                                maxLines = 1,
                                modifier = Modifier
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                                    .testTag("catalog_total_count")
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("care_category_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = backContentDescription,
                        tint = if (isDark) DawakWhite else DawakDarkNavy,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 3D Orb sticking out of the bar's start edge (right: 12dp in AR RTL, left: 12dp in EN LTR, top: -22dp)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp)
                .graphicsLayer {
                    clip = false
                    translationY = (-22).dp.toPx()
                    scaleX = orbPressScale
                    scaleY = orbPressScale
                }
                .size(68.dp)
                .pointerInput(theme.subcategory) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isOrbPressed = true
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.none { it.pressed }) break
                        }
                        isOrbPressed = false
                    }
                }
                .testTag("care_category_header_orb"),
            contentAlignment = Alignment.Center
        ) {
            CareHeader3DOrbCanvas(
                theme = theme,
                isRtl = isRtl,
                orbitPhase = if (reducedMotion) 0.5f else orbitPhase,
                ringTiltDeg = if (reducedMotion) -22f else ringBreathDeg
            )
        }
    }
}

@Composable
private fun CareHeader3DOrbCanvas(
    theme: CareCategoryHeaderTheme,
    isRtl: Boolean,
    orbitPhase: Float,
    ringTiltDeg: Float
) {
    Canvas(
        modifier = Modifier
            .size(68.dp)
            .graphicsLayer { clip = false }
    ) {
        val orbW = size.width
        val orbH = size.height
        val center = Offset(orbW / 2f, orbH / 2f)
        val sphereRadius = orbW / 2f // 34dp
        val effectiveRingTilt = if (isRtl) ringTiltDeg else -ringTiltDeg

        // 0) Drop shadow beneath sphere: box-shadow: 0 8px 16px rgba(0,0,0,.5)
        val shadowCenter = Offset(center.x, center.y + 7.dp.toPx())
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to Color.Black.copy(alpha = 0.46f),
                0.65f to Color.Black.copy(alpha = 0.22f),
                1.0f to Color.Transparent,
                center = shadowCenter,
                radius = sphereRadius * 1.18f
            ),
            radius = sphereRadius * 1.18f,
            center = shadowCenter
        )

        // 1) Back arc of the tilted ring (-22deg in RTL, +22deg in LTR, 88x20dp ellipse) behind the sphere
        val ringRx = 44.dp.toPx()
        val ringRy = 10.dp.toPx()
        val ringRect = Rect(
            left = center.x - ringRx,
            top = center.y - ringRy,
            right = center.x + ringRx,
            bottom = center.y + ringRy
        )
        rotate(degrees = effectiveRingTilt, pivot = center) {
            drawArc(
                color = theme.orbLight.copy(alpha = 0.45f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = ringRect.topLeft,
                size = ringRect.size,
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 2) 68dp Sphere: radial-gradient(circle at 30% 28%, a, b 55%, c)
        val gradCenter = Offset(
            x = if (isRtl) orbW * 0.30f else orbW * 0.70f,
            y = orbH * 0.28f
        )
        val gradRadius = orbW * 0.82f
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to theme.orbLight,
                0.55f to theme.orbMid,
                1.0f to theme.orbDark,
                center = gradCenter,
                radius = gradRadius
            ),
            radius = sphereRadius,
            center = center
        )

        // 3) Centered White Vector Icon (30dp: scissors / droplet / user)
        drawHeaderOrbWhiteIcon(
            subcategory = theme.subcategory,
            center = center,
            iconSizePx = 30.dp.toPx()
        )

        // 4) Front arc of the tilted ring + small capsule on the ring
        rotate(degrees = effectiveRingTilt, pivot = center) {
            drawArc(
                color = theme.orbLight.copy(alpha = 0.88f),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = ringRect.topLeft,
                size = ringRect.size,
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Small capsule on the ring (.orb .cap: 16x7dp, radius 4dp, background: theme.orbLight, rotated -30deg in RTL / +30deg in LTR)
        val baseAngle = if (isRtl) PI.toFloat() else 0f
        val angleRad = baseAngle + sin(orbitPhase * 2f * PI.toFloat()) * 0.32f
        val localX = cos(angleRad) * ringRx
        val localY = sin(angleRad) * ringRy
        val tiltRad = effectiveRingTilt * (PI.toFloat() / 180f)
        val capCx = center.x + (localX * cos(tiltRad) - localY * sin(tiltRad))
        val capCy = center.y + (localX * sin(tiltRad) + localY * cos(tiltRad))
        val capW = 16.dp.toPx()
        val capH = 7.dp.toPx()

        rotate(degrees = if (isRtl) -30f else 30f, pivot = Offset(capCx, capCy)) {
            drawRoundRect(
                color = theme.orbLight,
                topLeft = Offset(capCx - capW / 2f, capCy - capH / 2f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawHeaderOrbWhiteIcon(
    subcategory: String,
    center: Offset,
    iconSizePx: Float
) {
    val s = iconSizePx / 24f
    val ox = center.x - iconSizePx / 2f
    val oy = center.y - iconSizePx / 2f
    val stroke = Stroke(
        width = 2f * s,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )

    when (subcategory) {
        "hair" -> {
            // Scissors SVG:
            // <circle cx="6" cy="7" r="3"/><circle cx="6" cy="17" r="3"/>
            // <path d="M8.6 8.6l10.4 10.4M8.6 15.4l10.4-10.4"/>
            drawCircle(
                color = Color.White,
                radius = 3f * s,
                center = Offset(ox + 6f * s, oy + 7f * s),
                style = stroke
            )
            drawCircle(
                color = Color.White,
                radius = 3f * s,
                center = Offset(ox + 6f * s, oy + 17f * s),
                style = stroke
            )
            drawLine(
                color = Color.White,
                start = Offset(ox + 8.6f * s, oy + 8.6f * s),
                end = Offset(ox + 19.0f * s, oy + 19.0f * s),
                strokeWidth = 2f * s,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(ox + 8.6f * s, oy + 15.4f * s),
                end = Offset(ox + 19.0f * s, oy + 5.0f * s),
                strokeWidth = 2f * s,
                cap = StrokeCap.Round
            )
        }
        "skin" -> {
            // Droplet SVG:
            // <path d="M12 3.2 L16.9 10.5 C18.6 13.3 17.9 16.9 15.3 19.0 C12.7 21.1 8.9 21.1 6.3 19.0 C3.8 16.9 3.1 13.3 4.8 10.5 Z"/>
            val path = Path().apply {
                moveTo(ox + 12f * s, oy + 3.2f * s)
                lineTo(ox + 17.1f * s, oy + 10.8f * s)
                cubicTo(
                    ox + 18.8f * s, oy + 13.6f * s,
                    ox + 18.1f * s, oy + 17.3f * s,
                    ox + 15.5f * s, oy + 19.4f * s
                )
                cubicTo(
                    ox + 12.9f * s, oy + 21.5f * s,
                    ox + 9.1f * s, oy + 21.5f * s,
                    ox + 6.5f * s, oy + 19.4f * s
                )
                cubicTo(
                    ox + 4.0f * s, oy + 17.3f * s,
                    ox + 3.3f * s, oy + 13.6f * s,
                    ox + 5.0f * s, oy + 10.8f * s
                )
                close()
            }
            drawPath(
                path = path,
                color = Color.White,
                style = stroke
            )
        }
        else -> {
            // Person / user SVG:
            // <circle cx="12" cy="7" r="4"/><path d="M6 21v-2a4 4 0 0 1 4-4h4a4 4 0 0 1 4 4v2"/>
            drawCircle(
                color = Color.White,
                radius = 4f * s,
                center = Offset(ox + 12f * s, oy + 7f * s),
                style = stroke
            )
            val bodyPath = Path().apply {
                moveTo(ox + 6f * s, oy + 21f * s)
                lineTo(ox + 6f * s, oy + 19f * s)
                arcTo(
                    rect = Rect(
                        left = ox + 6f * s,
                        top = oy + 15f * s,
                        right = ox + 14f * s,
                        bottom = oy + 23f * s
                    ),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(ox + 14f * s, oy + 15f * s)
                arcTo(
                    rect = Rect(
                        left = ox + 10f * s,
                        top = oy + 15f * s,
                        right = ox + 18f * s,
                        bottom = oy + 23f * s
                    ),
                    startAngleDegrees = 270f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(ox + 18f * s, oy + 21f * s)
            }
            drawPath(
                path = bodyPath,
                color = Color.White,
                style = stroke
            )
        }
    }
}

