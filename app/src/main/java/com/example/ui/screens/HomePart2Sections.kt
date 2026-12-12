package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import kotlin.math.min
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.DoseLogEntity
import com.example.data.local.MedicationEntity
import com.example.data.local.ProductEntity
import com.example.data.promotions.PromotionItem
import com.example.data.promotions.PromotionsRepository
import com.example.i18n.Strings
import com.example.ui.components.PromotionArtworkBox
import com.example.ui.components.formatPrice
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalSeniorMode
import com.example.util.DoseSchedulerEngine
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Applies the Home glass card surface, border, and subtle 3D tilt driven by finger movement.
 */
internal fun Modifier.homeGlassCardSurface(
    tokens: HomeDesignTokens,
    orbitState: HomeOrbitBackgroundState? = null,
    reducedMotion: Boolean = false,
    cornerRadius: androidx.compose.ui.unit.Dp = tokens.glassCardRadius
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .graphicsLayer {
            if (orbitState != null && !reducedMotion) {
                rotationY = (orbitState.tx * 5.5f).coerceIn(-6f, 6f)
                rotationX = (-orbitState.ty * 4.5f).coerceIn(-5f, 5f)
                cameraDistance = 16f * density
            }
        }
        .shadow(
            elevation = if (tokens.isDark) 10.dp else 4.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.45f),
            spotColor = Color.Black.copy(alpha = 0.45f)
        )
        .clip(shape)
        .background(tokens.glassCardBrush)
        .border(
            width = tokens.glassCardBorderWidth,
            color = tokens.glassCardBorderColor,
            shape = shape
        )
}

/**
 * 2) "NEXT DOSE" CARD (below the prescription circle)
 * - Amber circular progress ring (#FFC83D) with a capsule icon inside, animated fill on appear.
 * - Text: "جرعتك الجاية" (white, bold) + a cream badge "جديد" (dark text), and below it
 *   "{medicine name}. بعد {time}" in secondary text color.
 * - Data comes from the dose schedule in "صحتي". Shown only if there is an upcoming dose.
 */
@Composable
internal fun HomeNextDoseCard(
    nextDueLog: DoseLogEntity,
    nextDueMedication: MedicationEntity,
    progressFraction: Float,
    language: AppLanguage,
    tokens: HomeDesignTokens,
    orbitState: HomeOrbitBackgroundState,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetSweepFraction = remember(progressFraction, nextDueLog.id) {
        // Default to ~0.75 ring fill if adherence is 0% on the first dose of the day, matching mockup (.pg stroke-dashoffset:38/151)
        if (progressFraction > 0.05f) progressFraction.coerceIn(0.18f, 0.92f) else 0.75f
    }
    val animatedProgress = remember { Animatable(if (reducedMotion) targetSweepFraction else 0f) }

    LaunchedEffect(targetSweepFraction, reducedMotion) {
        if (reducedMotion) {
            animatedProgress.snapTo(targetSweepFraction)
        } else {
            delay(250)
            animatedProgress.animateTo(
                targetValue = targetSweepFraction,
                animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing)
            )
        }
    }

    val subtitleText = remember(nextDueLog, nextDueMedication, language) {
        val medName = nextDueMedication.name.trim().ifBlank {
            if (language == AppLanguage.AR) "الدواء" else "Medication"
        }
        val nowMs = System.currentTimeMillis()
        val dueMs = DoseSchedulerEngine.effectiveScheduleMillis(nextDueLog)
        val diffMinutes = ((dueMs - nowMs) / 60_000L).toInt()
        when {
            diffMinutes <= 0 -> {
                if (language == AppLanguage.AR) {
                    "$medName. حان موعد الجرعة الآن"
                } else {
                    "$medName. Due now"
                }
            }
            diffMinutes < 60 -> {
                val mins = max(1, diffMinutes)
                if (language == AppLanguage.AR) {
                    "$medName. بعد $mins دقيقة"
                } else {
                    "$medName. in $mins min"
                }
            }
            else -> {
                val hours = diffMinutes / 60
                val remMins = diffMinutes % 60
                if (language == AppLanguage.AR) {
                    if (remMins > 0) {
                        "$medName. بعد $hours س و $remMins د"
                    } else {
                        "$medName. بعد $hours ساعة"
                    }
                } else {
                    if (remMins > 0) {
                        "$medName. in ${hours}h ${remMins}m"
                    } else {
                        "$medName. in ${hours}h"
                    }
                }
            }
        }
    }

    val titleText = if (language == AppLanguage.AR) "جرعتك الجاية" else "Your Next Dose"
    val badgeText = if (language == AppLanguage.AR) "جديد" else "NEW"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .homeGlassCardSurface(
                tokens = tokens,
                orbitState = orbitState,
                reducedMotion = reducedMotion
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("home_next_dose_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Amber circular progress ring (#FFC83D) with a capsule icon inside
            Box(
                modifier = Modifier.size(58.dp),
                contentAlignment = Alignment.Center
            ) {
                val amberColor = tokens.amberRingColor
                val trackColor = tokens.amberRingTrackColor
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 5.dp.toPx()
                    val diameter = size.minDimension - strokePx
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val arcSize = Size(diameter, diameter)

                    // Background track circle
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    // Animated amber progress arc
                    drawArc(
                        color = amberColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress.value,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                NextDoseCapsuleIcon(
                    tint = amberColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = tokens.titleTextColor
                    )
                    // Cream badge "جديد" (dark text)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.newBadgeBackgroundColor)
                            .padding(horizontal = 8.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = tokens.newBadgeTextColor
                        )
                    }
                }

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = tokens.secondaryTextColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NextDoseCapsuleIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeWidth = 1.85f * minOf(sx, sy)
        val center = Offset(12f * sx, 12f * sy)
        // <rect x="3" y="8" width="18" height="8" rx="4" transform="rotate(-35 12 12)"/>
        // <path d="M9.6 8.6l5.8 6.8"/>
        rotate(degrees = -35f, pivot = center) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(3f * sx, 8f * sy),
                size = Size(18f * sx, 8f * sy),
                cornerRadius = CornerRadius(4f * sx, 4f * sy),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawLine(
                color = tint,
                start = Offset(12f * sx, 8f * sy),
                end = Offset(12f * sx, 16f * sy),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * 3) FEATURED OFFERS ("عروض مميزة")
 * - Section title "عروض مميزة", then a horizontal slider auto-advancing every 3.8s with indicator dots.
 * - Dark blue 3D-lipped outer card (kept in both dark and light themes) with:
 *   - Square 110dp dark navy image tile (Start/Right in RTL) with centered vector placeholder + soft pulsing glow,
 *     gentle shimmer while loading, and ContentScale.Crop once a real photo is loaded.
 *   - Deep blue-teal to black-navy inner text panel (End/Left in RTL) with cyan tag, white title,
 *     cyan current price + muted struck-through old price, and plain "عرض التفاصيل" text.
 */
private data class HomeFeaturedOfferSlideData(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val price: Double,
    val oldPrice: Double?,
    val discountPercent: Int,
    val badgeOverride: String = "",
    val imageUrl: String = "",
    val imageBase64: String = "",
    val placeholderType: String = "lotion",
    val linkedProduct: ProductEntity? = null,
    val targetSection: String = "skincare",
    val targetSubcat: String? = "skin"
)

@Composable
internal fun HomeFeaturedOffersSection(
    promotions: List<PromotionItem>,
    products: List<ProductEntity>,
    language: AppLanguage,
    strings: Strings,
    tokens: HomeDesignTokens,
    orbitState: HomeOrbitBackgroundState,
    reducedMotion: Boolean,
    onOpenProduct: (ProductEntity) -> Unit,
    onNavigateCatalog: (section: String, category: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val slides = remember(promotions, products) {
        if (promotions.isNotEmpty()) {
            promotions.map { promo ->
                val linkedProd = promo.productId?.let { id -> products.firstOrNull { it.id == id } }
                    ?: products.firstOrNull { prod ->
                        val titleLower = promo.title.lowercase()
                        (prod.nameAr.isNotBlank() && titleLower.contains(prod.nameAr.lowercase())) ||
                            (prod.nameEn.isNotBlank() && titleLower.contains(prod.nameEn.lowercase()))
                    }
                val lower = promo.title.lowercase()
                val inferredSec = when {
                    linkedProd != null -> linkedProd.section
                    promo.placeholderType.equals("medicine", ignoreCase = true) -> "medicine"
                    promo.placeholderType in setOf("sunscreen", "shampoo", "cream", "serum", "set", "lotion") -> "skincare"
                    lower.contains("spf") || lower.contains("شمس") || lower.contains("غسول") ||
                        lower.contains("بشرة") || lower.contains("سيروم") || lower.contains("كريم") ||
                        lower.contains("شعر") || lower.contains("شامبو") || lower.contains("جسم") ||
                        lower.contains("cerave") || lower.contains("roche") || lower.contains("vichy") -> "skincare"
                    else -> "medicine"
                }

                val inferredSub = if (inferredSec != "skincare") null else when {
                    lower.contains("شعر") || lower.contains("شامبو") || lower.contains("hair") -> "hair"
                    lower.contains("بشرة") || lower.contains("spf") || lower.contains("شمس") || lower.contains("skin") -> "skin"
                    lower.contains("جسم") || lower.contains("body") -> "body"
                    else -> null
                }

                val pct = if (promo.oldPrice != null && promo.oldPrice > promo.price && promo.oldPrice > 0.0) {
                    (((promo.oldPrice - promo.price) / promo.oldPrice) * 100.0).roundToInt().coerceIn(1, 95)
                } else 0

                HomeFeaturedOfferSlideData(
                    id = promo.id.ifBlank { promo.title },
                    titleAr = promo.title,
                    titleEn = promo.title,
                    price = promo.price,
                    oldPrice = promo.oldPrice,
                    discountPercent = pct,
                    badgeOverride = promo.label,
                    imageUrl = promo.imageUrl.ifBlank { linkedProd?.imageUrl.orEmpty() },
                    imageBase64 = promo.imageBase64,
                    placeholderType = promo.placeholderType,
                    linkedProduct = linkedProd,
                    targetSection = inferredSec,
                    targetSubcat = inferredSub
                )
            }
        } else {
            emptyList()
        }
    }
    if (slides.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { slides.size })
    var isUserTouching by remember { mutableStateOf(false) }
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    val isInteracting = isUserTouching || isDragged

    LaunchedEffect(slides.size) {
        if (pagerState.currentPage >= slides.size && slides.isNotEmpty()) {
            pagerState.scrollToPage(0)
        }
    }

    // Auto-advancing every 3.8s (3800ms) with ping-pong (no wrap-around)
    var autoPlayForward by remember(slides.size) { mutableStateOf(true) }
    LaunchedEffect(isInteracting, slides.size, reducedMotion) {
        if (slides.size <= 1 || isInteracting || reducedMotion) return@LaunchedEffect
        while (true) {
            delay(3800L)
            if (!pagerState.isScrollInProgress && slides.size > 1) {
                val step = nextPingPongStep(
                    currentIndex = pagerState.currentPage,
                    lastIndex = slides.lastIndex,
                    movingForward = autoPlayForward,
                    canScrollForward = pagerState.currentPage < slides.lastIndex,
                    canScrollBackward = pagerState.currentPage > 0
                )
                autoPlayForward = step.nextMovingForward
                pagerState.animateScrollToPage(
                    page = step.targetIndex,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val sectionTitle = if (language == AppLanguage.AR) "عروض مميزة" else "Featured Offers"
    val detailsLabel = if (language == AppLanguage.AR) "عرض التفاصيل" else "View Details"
    val seniorMode = LocalSeniorMode.current
    val fontScale = LocalDensity.current.fontScale

    // Theme-driven palette from HomeDesignTokens (Dark mode 100% unchanged; Light mode uses white -> pale-blue tokens)
    val outerCardBrush = remember(tokens.offerCardFillColors) {
        Brush.verticalGradient(colors = tokens.offerCardFillColors)
    }
    val outerBorderColor = tokens.offerCardBorderColor
    val outerBorderWidth = tokens.offerCardBorderWidth
    val bottomLipFill = tokens.offerCardShadowOrLipColor
    val bottomLipBorder = tokens.offerCardLipBorderColor
    val textPanelBrush = remember(tokens.offerInnerPanelFillColors) {
        Brush.verticalGradient(colors = tokens.offerInnerPanelFillColors)
    }
    val imageTileBrush = remember(tokens.offerProductTileFillColors) {
        Brush.verticalGradient(colors = tokens.offerProductTileFillColors)
    }
    val imageTileBorder = tokens.offerProductTileBorderColor
    val tagCyanColor = tokens.offerBadgeBgColor
    val tagTextColor = tokens.offerBadgeTextColor
    val titleTextColor = tokens.offerTitleTextColor
    val priceCyanColor = tokens.offerNewPriceTextColor
    val oldPriceMutedColor = tokens.offerOldPriceTextColor
    val detailsTextColor = tokens.offerDetailsTextColor
    val inactiveDotColor = tokens.offerInactiveDotColor
    val activeDotBrush = remember(tokens.offerActiveDotColors) {
        Brush.horizontalGradient(colors = tokens.offerActiveDotColors)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_promotions_section")
    ) {
        HomeSectionTitle(
            title = sectionTitle,
            tokens = tokens
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Outer card + bottom 3D offset lip / soft blue shadow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    if (!reducedMotion) {
                        rotationY = (orbitState.tx * 5.5f).coerceIn(-6f, 6f)
                        rotationX = (-orbitState.ty * 4.5f).coerceIn(-5f, 5f)
                        cameraDistance = 16f * density
                    }
                }
                .padding(bottom = 5.dp)
        ) {
            // Bottom 3D lip / soft blue shadow offset slightly downward
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { translationY = 5.dp.toPx() }
                    .clip(RoundedCornerShape(28.dp))
                    .background(bottomLipFill)
                    .border(
                        width = 1.5.dp,
                        color = bottomLipBorder.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(28.dp)
                    )
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(outerCardBrush)
                    .border(
                        width = outerBorderWidth,
                        color = outerBorderColor,
                        shape = RoundedCornerShape(28.dp)
                    )
            ) {
                val cardWidth = maxWidth
                val tileSize = if (cardWidth < 325.dp) 100.dp else 110.dp
                val unifiedCardHeight = (176.dp * fontScale.coerceAtLeast(1f))
                    .coerceAtLeast(if (seniorMode) 206.dp else 176.dp)

                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    userScrollEnabled = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offers_pager")
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    isUserTouching = event.changes.any { it.pressed }
                                }
                            }
                        }
                ) { page ->
                    val slide = slides.getOrNull(page) ?: return@HorizontalPager
                    val badgeText = remember(slide.badgeOverride, slide.discountPercent, language) {
                        val raw = slide.badgeOverride.trim()
                        when {
                            raw.isNotBlank() -> {
                                if (language == AppLanguage.EN && raw == "عرض مميز") {
                                    "Featured Offer"
                                } else {
                                    raw
                                }
                            }
                            slide.discountPercent > 0 -> {
                                if (language == AppLanguage.AR) "خصم ${slide.discountPercent}%"
                                else "${slide.discountPercent}% OFF"
                            }
                            else -> {
                                if (language == AppLanguage.AR) "عرض مميز" else "Featured Offer"
                            }
                        }
                    }
                    val title = if (language == AppLanguage.AR) slide.titleAr else slide.titleEn
                    val decodedBitmap by produceState<ImageBitmap?>(initialValue = null, slide.imageBase64) {
                        value = if (slide.imageBase64.isBlank()) {
                            null
                        } else {
                            withContext(Dispatchers.Default) {
                                PromotionsRepository.decodeBase64ToBitmap(slide.imageBase64)?.asImageBitmap()
                            }
                        }
                    }
                    val isMedicineOffer = slide.placeholderType.equals("medicine", ignoreCase = true) ||
                        slide.linkedProduct?.section.equals("medicine", ignoreCase = true) ||
                        (slide.placeholderType.isBlank() && slide.targetSection == "medicine")

                    val onSlideClick = {
                        if (slide.linkedProduct != null) {
                            onOpenProduct(slide.linkedProduct)
                        } else {
                            onNavigateCatalog(slide.targetSection, slide.targetSubcat)
                        }
                    }

                    // In RTL: first item is on the RIGHT (Image tile), second item is on the LEFT (Text panel).
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(unifiedCardHeight)
                            .clickable(onClick = onSlideClick)
                            .padding(14.dp)
                            .testTag("promotion_slide_${slide.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1) Square 110dp image tile (22dp corners, theme-driven glass fill & border)
                        Box(
                            modifier = Modifier
                                .size(tileSize)
                                .clip(RoundedCornerShape(22.dp))
                                .background(imageTileBrush)
                                .border(
                                    width = 1.2.dp,
                                    color = imageTileBorder,
                                    shape = RoundedCornerShape(22.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (slide.imageUrl.isNotBlank() || decodedBitmap != null) {
                                PromotionArtworkBox(
                                    title = title,
                                    placeholderType = slide.placeholderType,
                                    imageUrl = slide.imageUrl,
                                    decodedBitmap = decodedBitmap,
                                    cornerRadius = 22.dp,
                                    contentScale = ContentScale.Crop,
                                    showShimmerOnLoad = true,
                                    fallbackContent = {
                                        FeaturedOfferPlaceholderTileContent(
                                            isMedicine = isMedicineOffer,
                                            reducedMotion = reducedMotion,
                                            showLoadingShimmer = false
                                        )
                                    },
                                    loadingContent = {
                                        FeaturedOfferPlaceholderTileContent(
                                            isMedicine = isMedicineOffer,
                                            reducedMotion = reducedMotion,
                                            showLoadingShimmer = true
                                        )
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                FeaturedOfferPlaceholderTileContent(
                                    isMedicine = isMedicineOffer,
                                    reducedMotion = reducedMotion,
                                    showLoadingShimmer = false
                                )
                            }
                        }

                        // 2) Inner text panel (22dp corners, theme-driven vertical gradient)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(22.dp))
                                .background(textPanelBrush)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Colored pill tag (#0ABDFF, white text, fully rounded)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(tagCyanColor)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = tagTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Product name (white in dark mode, dark navy #0B2A5B in light mode)
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = if (cardWidth < 330.dp) 14.sp else 15.5.sp,
                                    lineHeight = if (cardWidth < 330.dp) 19.sp else 21.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = titleTextColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            // Price row: current price large accent blue/cyan + old price smaller struck through
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = formatPrice(slide.price, strings),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = if (cardWidth < 330.dp) 18.sp else 20.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = priceCyanColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (slide.oldPrice != null && slide.oldPrice > 0.0) {
                                    Text(
                                        text = formatPrice(slide.oldPrice, strings),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = TextDecoration.LineThrough
                                        ),
                                        color = oldPriceMutedColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // "عرض التفاصيل" link (light sky in dark mode, royal/navy blue in light mode)
                            Text(
                                text = detailsLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = detailsTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Indicator dots under the card
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_promotions_dots"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(slides.size) { i ->
                val selected = pagerState.currentPage == i
                val dotWidth by animateDpAsState(
                    targetValue = if (selected) 22.dp else 7.dp,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    label = "offerDotWidth_$i"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(7.dp)
                        .width(dotWidth)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) {
                                activeDotBrush
                            } else {
                                SolidColor(inactiveDotColor)
                            }
                        )
                        .testTag("offers_dot_$i")
                )
            }
        }
    }
}

@Composable
private fun FeaturedOfferPlaceholderTileContent(
    isMedicine: Boolean,
    reducedMotion: Boolean,
    showLoadingShimmer: Boolean
) {
    val glowAlpha = if (reducedMotion) {
        0.16f
    } else {
        val pulseTransition = rememberInfiniteTransition(label = "offerPlaceholderPulse")
        val animatedAlpha by pulseTransition.animateFloat(
            initialValue = 0.10f,
            targetValue = 0.24f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "offerPlaceholderGlowAlpha"
        )
        animatedAlpha
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Very soft pulsing glow behind the vector illustration
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.44f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF28E7D1).copy(alpha = glowAlpha),
                        Color(0xFF1CA0E8).copy(alpha = glowAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = radius
                ),
                radius = radius,
                center = Offset(size.width / 2f, size.height / 2f)
            )
        }

        // Centered vector illustration at ~70% of the tile size
        Image(
            painter = painterResource(
                id = if (isMedicine) {
                    R.drawable.offer_placeholder_medicine
                } else {
                    R.drawable.offer_placeholder_bottle
                }
            ),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(0.70f)
        )

        // Gentle translucent shimmer sweep over the placeholder while a real image is loading
        if (showLoadingShimmer && !reducedMotion) {
            val shimmerTransition = rememberInfiniteTransition(label = "offerTileLoadingShimmer")
            val shimmerShift by shimmerTransition.animateFloat(
                initialValue = -1.1f,
                targetValue = 2.1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "offerTileShimmerShift"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF8BE9FF).copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            start = Offset(shimmerShift * 240f, 0f),
                            end = Offset((shimmerShift + 0.9f) * 240f, 240f)
                        )
                    )
            )
        }
    }
}

/**
 * 4) DAILY PHARMACY TIPS ("نصائح صيدلانية يومية")
 * - Section title "نصائح صيدلانية يومية", then a large card with the tip image
 *   (the 7 attached tip images, edges blended into the card), the title in turquoise (dark) / blue (light),
 *   the tip text in body color, and "نصيحة X من 7" in secondary color.
 * - Auto-changes every 5 seconds with a soft cross-fade; dots below, tapping a dot jumps to that tip.
 * - Exact order:
 *   1. water (اشرب مياه كفاية)
 *   2. sleep (اهتم بنومك)
 *   3. nutrition (اجعل غذاءك متوازنًا)
 *   4. movement (تحرّك كل يوم)
 *   5. handwashing (اغسل يديك باستمرار)
 *   6. "لا تتناول الدواء من نفسك"
 *   7. persistent symptoms (لا تتجاهل الأعراض المستمرة)
 */
private data class DailyPharmacyTipItem(
    val drawableRes: Int,
    val titleAr: String,
    val bodyAr: String,
    val titleEn: String,
    val bodyEn: String
)

@Composable
internal fun HomeDailyPharmacyTipsSection(
    language: AppLanguage,
    tokens: HomeDesignTokens,
    orbitState: HomeOrbitBackgroundState,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val tips = remember {
        listOf(
            DailyPharmacyTipItem(
                drawableRes = R.drawable.img_tip_1_water,
                titleAr = "اشرب مياه كفاية",
                bodyAr = "احرص على شرب كمية كافية من الماء يوميًا، خاصة في الجو الحار.",
                titleEn = "Drink Enough Water",
                bodyEn = "Make sure to drink plenty of water daily, especially in hot weather or during exercise."
            ),
            DailyPharmacyTipItem(
                drawableRes = R.drawable.img_tip_2_sleep,
                titleAr = "اهتم بنومك",
                bodyAr = "حاول الحصول على 7 إلى 9 ساعات نوم يوميًا بمواعيد منتظمة.",
                titleEn = "Prioritize Your Sleep",
                bodyEn = "Aim for 7 to 9 hours of sleep daily with a consistent sleep and wake schedule."
            ),
            DailyPharmacyTipItem(
                drawableRes = R.drawable.img_tip_3_nutrition,
                titleAr = "اجعل غذاءك متوازنًا",
                bodyAr = "أكثر من الخضروات والفواكه وقلل من السكر والملح.",
                titleEn = "Eat a Balanced Diet",
                bodyEn = "Eat plenty of vegetables, fruits, and whole grains while limiting sugar and salt."
            ),
            DailyPharmacyTipItem(
                drawableRes = R.drawable.img_tip_4_movement,
                titleAr = "تحرّك كل يوم",
                bodyAr = "30 دقيقة نشاط في معظم أيام الأسبوع تصنع فرقًا كبيرًا.",
                titleEn = "Move Every Day",
                bodyEn = "30 minutes of physical activity on most days of the week makes a big difference."
            ),
            DailyPharmacyTipItem(
                drawableRes = R.drawable.img_tip_5_handwash,
                titleAr = "اغسل يديك باستمرار",
                bodyAr = "20 ثانية بالماء والصابون قبل الأكل وبعد الحمام.",
                titleEn = "Wash Your Hands Regularly",
                bodyEn = "Wash with soap and water for at least 20 seconds before eating and after using the restroom."
            ),
            DailyPharmacyTipItem(
                drawableRes = R.drawable.img_tip_6_meds,
                titleAr = "لا تتناول الدواء من نفسك",
                bodyAr = "لا تبدأ أو توقف أي دواء دون استشارة الطبيب أو الصيدلي.",
                titleEn = "Do Not Self-Medicate",
                bodyEn = "Never start, stop, or change the dose of any medication without consulting your doctor or pharmacist."
            ),
            DailyPharmacyTipItem(
                drawableRes = R.drawable.img_tip_7_symptoms,
                titleAr = "لا تتجاهل الأعراض المستمرة",
                bodyAr = "الاكتشاف المبكر يساعد على التعامل مع المشكلات الصحية.",
                titleEn = "Do Not Ignore Persistent Symptoms",
                bodyEn = "Early detection and consulting a specialist help manage health conditions effectively."
            )
        )
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var interactionTick by remember { mutableIntStateOf(0) }

    // Auto-changes every 5 seconds with a soft cross-fade; resets timer when user taps a dot
    LaunchedEffect(interactionTick, reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        while (true) {
            delay(5000L)
            currentIndex = (currentIndex + 1) % tips.size
        }
    }

    val sectionTitle = if (language == AppLanguage.AR) "نصائح صيدلانية يومية" else "Daily Pharmacy Tips"
    val tipTitleColor = tokens.tipTitleColor
    val tipBodyColor = tokens.tipBodyTextColor
    val tipCounterColor = tokens.tipCounterTextColor
    val solidTextPanelColor = if (tokens.isDark) tokens.tipSolidPanelColor else Color.Transparent
    val tipActiveDotBrush = remember(tokens.pagerActiveDotColors) {
        Brush.horizontalGradient(colors = tokens.pagerActiveDotColors)
    }
    val tipImageContainerBrush = remember(tokens.tipImageContainerFillColors) {
        Brush.verticalGradient(colors = tokens.tipImageContainerFillColors)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_daily_tips_section")
    ) {
        HomeSectionTitle(
            title = sectionTitle,
            tokens = tokens
        )
        Spacer(modifier = Modifier.height(10.dp))

        val cardModifier = if (tokens.isDark) {
            Modifier
                .fillMaxWidth()
                .homeGlassCardSurface(
                    tokens = tokens,
                    orbitState = orbitState,
                    reducedMotion = reducedMotion
                )
        } else {
            val cardShape = RoundedCornerShape(tokens.glassCardRadius)
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    if (!reducedMotion) {
                        rotationY = (orbitState.tx * 5.5f).coerceIn(-6f, 6f)
                        rotationX = (-orbitState.ty * 4.5f).coerceIn(-5f, 5f)
                        cameraDistance = 16f * density
                    }
                }
                .drawBehind {
                    // Soft light-blue shadow under the white card
                    val cornerPx = tokens.glassCardRadius.toPx()
                    drawRoundRect(
                        color = tokens.tipCardShadowColor,
                        topLeft = Offset(0f, 3.dp.toPx()),
                        size = size,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx)
                    )
                }
                .clip(cardShape)
                .background(Brush.verticalGradient(colors = tokens.tipCardFillColors))
                .border(
                    width = 1.dp,
                    color = tokens.tipCardBorderColor,
                    shape = cardShape
                )
        }

        Box(
            modifier = cardModifier.testTag("home_daily_tip_card")
        ) {
            AnimatedContent(
                targetState = currentIndex,
                transitionSpec = {
                    val duration = if (reducedMotion) 1 else 360
                    fadeIn(animationSpec = tween(duration, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(animationSpec = tween(duration, easing = FastOutSlowInEasing))
                },
                label = "dailyTipCrossFade"
            ) { tipIdx ->
                val tip = tips[tipIdx]
                val tipTitle = if (language == AppLanguage.AR) tip.titleAr else tip.titleEn
                val tipBody = if (language == AppLanguage.AR) tip.bodyAr else tip.bodyEn
                val counterText = if (language == AppLanguage.AR) {
                    "نصيحة ${tipIdx + 1} من ${tips.size}"
                } else {
                    "Tip ${tipIdx + 1} of ${tips.size}"
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (tokens.isDark) {
                        // Dark mode (100% unchanged): Tip image with edges blended into the dark card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(420f / 286f)
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                }
                                .drawWithContent {
                                    drawContent()
                                    val radius = max(size.width, size.height) * 0.56f
                                    drawRect(
                                        brush = Brush.radialGradient(
                                            0.00f to Color.Black,
                                            0.62f to Color.Black,
                                            0.98f to Color.Transparent,
                                            center = Offset(size.width * 0.5f, size.height * 0.48f),
                                            radius = radius
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                        ) {
                            Image(
                                painter = painterResource(id = tip.drawableRes),
                                contentDescription = tipTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        // Light mode: Rounded container with light blue gradient (#DFF0FF > #F4F9FF)
                        // and soft radial mask fading out the baked-in dark navy edges
                        val imageBoxShape = RoundedCornerShape(18.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 2.dp)
                                .aspectRatio(420f / 264f)
                                .clip(imageBoxShape)
                                .background(tipImageContainerBrush)
                                .border(
                                    width = 1.dp,
                                    color = tokens.tipImageContainerBorderColor,
                                    shape = imageBoxShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = tip.drawableRes),
                                contentDescription = tipTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = 1.18f
                                        scaleY = 1.18f
                                        compositingStrategy = CompositingStrategy.Offscreen
                                    }
                                    .drawWithContent {
                                        drawContent()
                                        val radius = min(size.width, size.height) * 0.54f
                                        drawRect(
                                            brush = Brush.radialGradient(
                                                0.00f to Color.Black,
                                                0.48f to Color.Black,
                                                0.74f to Color.Black.copy(alpha = 0.32f),
                                                0.94f to Color.Transparent,
                                                center = Offset(size.width * 0.5f, size.height * 0.50f),
                                                radius = radius
                                            ),
                                            blendMode = BlendMode.DstIn
                                        )
                                    }
                            )
                        }
                    }

                    // Text panel (Dark mode: solid rgba(3,21,77,.92); Light mode: clean white card background)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(solidTextPanelColor)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = tipTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = tipTitleColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = tipBody,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = tipBodyColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = counterText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = tipCounterColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        // 7 interactive dots below; tapping a dot jumps to that tip
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_daily_tips_dots"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(tips.size) { i ->
                val selected = currentIndex == i
                val dotWidth by animateDpAsState(
                    targetValue = if (selected) 20.dp else 7.dp,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    label = "dailyTipDotWidth_$i"
                )
                Box(
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                currentIndex = i
                                interactionTick++
                            }
                        )
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("daily_tip_dot_$i"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(dotWidth)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (selected) {
                                    tipActiveDotBrush
                                } else {
                                    SolidColor(tokens.pagerInactiveDotColor)
                                }
                            )
                    )
                }
            }
        }
    }
}
