package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.Strings
import com.example.ui.components.CatalogCategoryOption
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt

// Phase 2 timing constants:
// - OPEN: 180ms (within 150-200ms) with ease-out curve
// - CLOSE: 140ms (within 120-180ms) with ease-in-out curve
internal const val CAPSULE_OPEN_DURATION_MS = 180
internal const val CAPSULE_CLOSE_DURATION_MS = 140
internal const val CAPSULE_REDUCED_MOTION_DURATION_MS = 90

internal val CapsuleOpenEaseOut = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.0f)
internal val CapsuleCloseEaseInOut = FastOutSlowInEasing

/**
 * Computes the remaining duration for an open/close animation so that a quick second tap
 * mid-animation reverses immediately without waiting for the full duration when only a fraction
 * of the travel distance remains.
 */
internal fun computeReversibleCapsuleDurationMs(
    targetOpen: Boolean,
    currentProgress: Float,
    reducedMotion: Boolean
): Int {
    val clamped = currentProgress.coerceIn(0f, 1f)
    val distance = if (targetOpen) (1f - clamped) else clamped
    if (distance <= 0.001f) return 0
    val baseDuration = when {
        reducedMotion -> CAPSULE_REDUCED_MOTION_DURATION_MS
        targetOpen -> CAPSULE_OPEN_DURATION_MS
        else -> CAPSULE_CLOSE_DURATION_MS
    }
    return (baseDuration * distance).roundToInt().coerceAtLeast(16)
}

// Phase 1 Reference Colors (using existing theme tokens where applicable)
private val NeonSearchGlassTop = Color(0xFF3079F3).copy(alpha = 0.50f)
private val NeonSearchGlassBottom = DawakDarkNavy.copy(alpha = 0.38f) // #08305D / #082B50
private val NeonSearchBorderCyan = Color(0xFF81CEFB)
private val NeonSearchOuterGlow = Color(0xFF3079F3)

private val NeonFilterGlassTop = DawakWhite.copy(alpha = 0.30f)
private val NeonFilterGlassBottom = Color(0xFFDCE9FF).copy(alpha = 0.12f)
private val NeonFilterBorderWhite = DawakWhite

private val CoreRadialInner = Color(0xFFDFF3FF)
private val CoreRadialMid = Color(0xFF5AA8FF)
private val RisingDotFill = Color(0xFFBFE3FF)

// Accent ring on the pill icon: violet #b07cff > blue #4aa3ff > cyan #81cefb
private val RingAccentViolet = Color(0xFFB07CFF)
private val RingAccentBlue = Color(0xFF4AA3FF)
private val RingAccentCyan = Color(0xFF81CEFB)
private val PillBadgeInnerLight = Color(0xFF2B5FB8)
private val PillBadgeInnerDeep = Color(0xFF0C2459)
private val PillStrokeCyan = Color(0xFF9FE0FF)

// Section card & hint strip tokens
private val CardBorderCyan = Color(0xFF81CEFB).copy(alpha = 0.55f)
private val CardGlassTop = DawakWhite.copy(alpha = 0.12f)
private val CardGlassBottom = DawakWhite.copy(alpha = 0.03f)
private val CardBaseTint = Color(0xFF07254E).copy(alpha = 0.52f)
private val CountBadgeBorder = Color(0xFF96C3FF).copy(alpha = 0.50f)
private val CountBadgeText = Color(0xFFCFE6FF)

private val HintStripDivider = Color(0xFF96C3FF).copy(alpha = 0.28f)
private val HintStripTop = Color(0xFF4AA3FF).copy(alpha = 0.18f)
private val HintStripBottom = Color(0xFF4AA3FF).copy(alpha = 0.06f)
private val HintStripText = Color(0xFFDCECFF)

private val MiniCapBlueTop = Color(0xFF6BB8FF)
private val MiniCapBlueBottom = Color(0xFF1F5ED0)
private val MiniCapWhiteTop = DawakWhite
private val MiniCapWhiteBottom = Color(0xFFB9D0F5)

// Search & Category filter panel tokens (Dark Mode)
private val SearchPillBg = Color(0xFF061B38)
private val SearchPlaceholderColor = Color(0xFF7FA3CE)
private val SearchInputTextColor = Color(0xFFEAF2FF)
private val ChipUnselectedBg = Color(0xFF0A2447)
private val ChipUnselectedBorder = Color(0xFF1F5FAE)
private val ChipUnselectedText = Color(0xFFA9C8EE)
private val ChipSelectedBlue = Color(0xFF2F8CFF)

// Light Mode Header, Capsule, Section Card & Search Panel Tokens
private val LightCapsuleSearchTop = Color(0xFF4BA8FF)
private val LightCapsuleSearchBottom = Color(0xFF1E74DC)
private val LightCapsuleSearchBorder = Color(0xFF6BC2FF)
private val LightCapsuleFilterTop = Color(0xFFFFFFFF)
private val LightCapsuleFilterBottom = Color(0xFFDCEBFF)
private val LightCapsuleFilterBorder = Color(0xFFA3C7F2)
private val LightSectionCardTop = Color(0xFFF9FCFF)
private val LightSectionCardBottom = Color(0xFFEAF3FF)
private val LightSectionCardBorder = Color(0xFFB5D4F8)
private val LightCountBadgeBg = Color(0xFFE0EFFD)
private val LightCountBadgeBorder = Color(0xFF96C3FF)
private val LightCountBadgeText = Color(0xFF1264A3)
private val LightHintStripDivider = Color(0xFFC5DDF8)
private val LightHintStripTop = Color(0xFFE3EFFD)
private val LightHintStripBottom = Color(0xFFD6E8FC)
private val LightHintStripText = Color(0xFF0F2F57)
private val LightSearchPillBg = Color(0xFFFFFFFF)
private val LightSearchBorderFocused = Color(0xFF258BE8)
private val LightSearchBorderIdle = Color(0xFF96C3FF)
private val LightSearchInputText = Color(0xFF0F2540)
private val LightSearchPlaceholder = Color(0xFF5A7491)
private val LightChipUnselectedBg = Color(0xFFF3F8FF)
private val LightChipUnselectedBorder = Color(0xFFB5D4F7)
private val LightChipUnselectedText = Color(0xFF0F2540)

val DefaultMedicineCategoryChips = listOf(
    CatalogCategoryOption(keyEn = "Painkillers", labelEn = "Painkillers", labelAr = "مسكنات"),
    CatalogCategoryOption(keyEn = "Vitamins", labelEn = "Vitamins", labelAr = "فيتامينات"),
    CatalogCategoryOption(keyEn = "Kids", labelEn = "Kids", labelAr = "أطفال"),
    CatalogCategoryOption(keyEn = "Antibiotics", labelEn = "Antibiotics", labelAr = "مضادات حيوية"),
    CatalogCategoryOption(keyEn = "Cold & Cough", labelEn = "Cold & Cough", labelAr = "البرد والكحة"),
    CatalogCategoryOption(keyEn = "Digestive", labelEn = "Digestive", labelAr = "الجهاز الهضمي")
)

private data class RisingDotSpec(
    val xFraction: Float,
    val sizeDp: Float,
    val delaySec: Float
)

private val CapsuleRisingDots = listOf(
    RisingDotSpec(xFraction = 0.46f, sizeDp = 6f, delaySec = 0.0f),
    RisingDotSpec(xFraction = 0.52f, sizeDp = 9f, delaySec = 0.5f),
    RisingDotSpec(xFraction = 0.49f, sizeDp = 5f, delaySec = 1.0f),
    RisingDotSpec(xFraction = 0.55f, sizeDp = 7f, delaySec = 1.4f)
)

/**
 * Top area of the Medicines screen implementing the Neon Glass Opening Capsule + Section Card
 * with the merged tappable Hint Strip, faithfully matching `dawak-medicines-header.html`
 * and `dawak-medicines-header.png`.
 *
 * Phase 2 Optimization:
 * - Immediate first-frame tap response via `CoroutineStart.UNDISPATCHED` on `Animatable`.
 * - Short 180ms ease-out OPEN and 140ms ease-in-out CLOSE animations.
 * - Instant mid-animation reversal with proportional remaining duration (no queueing, no stuck state).
 * - Animates ONLY transform and alpha (`translationX`, `translationY`, `rotationZ`, `scaleX`, `scaleY`, `alpha`)
 *   inside `graphicsLayer` and `drawBehind` lambdas — zero per-frame width/height/padding layout changes
 *   and zero per-frame recompositions.
 */
@Composable
fun MedicinesOpeningCapsuleHeader(
    search: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: String,
    categories: List<CatalogCategoryOption>,
    onSelectCategory: (String) -> Unit,
    totalResultCount: Int,
    isScreenVisible: Boolean,
    reducedMotion: Boolean,
    language: AppLanguage,
    strings: Strings,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val isAr = language == AppLanguage.AR
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val animScope = rememberCoroutineScope()

    // Remember open/closed state across navigation and scrolling within the screen
    var isCapsuleOpen by rememberSaveable { mutableStateOf(false) }

    // Single Animatable driving all open/close transforms and alpha in graphicsLayer/drawBehind
    val openAnim = remember { Animatable(if (isCapsuleOpen) 1f else 0f) }

    // Keep Animatable synced if restored from saved state
    LaunchedEffect(Unit) {
        val target = if (isCapsuleOpen) 1f else 0f
        if (openAnim.value != target && !openAnim.isRunning) {
            openAnim.snapTo(target)
        }
    }

    // Discrete boolean indicating whether the search panel occupies its constant layout slot.
    // Flips at most twice (start of open, end of close) — never changes on intermediate frames!
    val isPanelSlotActive by remember {
        derivedStateOf { isCapsuleOpen || openAnim.value > 0.001f }
    }

    // Cached measured height of the search panel so the section card can glide smoothly via GPU translationY
    // during the 180ms open / 140ms close without any per-frame re-layout.
    val panelMeasuredHeightPx = remember { mutableFloatStateOf(0f) }

    // Single shared animation clock (36s master cycle -> clean multiples of 4s, 6s, 1.8s)
    val runIdleClock = isScreenVisible && !reducedMotion
    val sharedPhaseState: State<Float> = if (runIdleClock) {
        val infiniteTransition = rememberInfiniteTransition(label = "medicines_top_shared_clock")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 36_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shared_master_phase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    // Touch-driven subtle 3D tilt (max ~6 degrees on capsule, half on section card)
    var targetTiltX by remember { mutableFloatStateOf(0f) }
    var targetTiltY by remember { mutableFloatStateOf(0f) }

    val smoothTiltXState = animateFloatAsState(
        targetValue = if (reducedMotion) 0f else targetTiltX,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "header_tilt_x"
    )
    val smoothTiltYState = animateFloatAsState(
        targetValue = if (reducedMotion) 0f else targetTiltY,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "header_tilt_y"
    )

    val effectiveCategories = remember(categories) {
        val nonGeneric = categories.filterNot {
            it.keyEn.equals("Medicines", ignoreCase = true) ||
                it.keyEn.equals("General Medicine", ignoreCase = true) ||
                it.labelAr == "أدوية" ||
                it.labelAr == "أدوية عامة"
        }
        nonGeneric.ifEmpty { DefaultMedicineCategoryChips }
    }

    // Responds on the very first frame of tap; immediately interrupts and reverses any in-flight animation
    val onToggleCapsule: () -> Unit = {
        val nextOpen = !isCapsuleOpen
        isCapsuleOpen = nextOpen
        val targetValue = if (nextOpen) 1f else 0f
        val durationMs = computeReversibleCapsuleDurationMs(
            targetOpen = nextOpen,
            currentProgress = openAnim.value,
            reducedMotion = reducedMotion
        )
        val easing = if (nextOpen) CapsuleOpenEaseOut else CapsuleCloseEaseInOut
        animScope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (durationMs <= 0) {
                openAnim.snapTo(targetValue)
            } else {
                openAnim.animateTo(
                    targetValue = targetValue,
                    animationSpec = tween(durationMillis = durationMs, easing = easing)
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(reducedMotion) {
                if (reducedMotion) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull()
                        if (change != null && change.pressed) {
                            val w = size.width.coerceAtLeast(1).toFloat()
                            val h = size.height.coerceAtLeast(1).toFloat()
                            val normX = (change.position.x / w).coerceIn(0f, 1f) - 0.5f
                            val normY = (change.position.y / h).coerceIn(0f, 1f) - 0.5f
                            targetTiltX = (-normY * 12f).coerceIn(-6f, 6f)
                            targetTiltY = (normX * 12f).coerceIn(-6f, 6f)
                        } else {
                            targetTiltX = 0f
                            targetTiltY = 0f
                        }
                    }
                }
            }
            .testTag("catalog_filter_card")
    ) {
        // 1. NEON GLASS SEARCH / FILTER CAPSULE (84.dp height)
        NeonGlassCapsuleStage(
            isDark = isDark,
            isOpen = isCapsuleOpen,
            openProgressState = openAnim.asState(),
            sharedPhaseState = sharedPhaseState,
            runIdleClock = runIdleClock,
            tiltXState = smoothTiltXState,
            tiltYState = smoothTiltYState,
            isAr = isAr,
            isRtl = isRtl,
            onToggleOpen = onToggleCapsule
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 2. PRE-COMPOSED SEARCH + CATEGORY CHIPS PANEL
        // Stays composed so tapping never triggers composition work.
        // Layout height only toggles between 0 and full height once per open/close (never per frame).
        // Visual reveal is animated purely via transform & alpha in graphicsLayer.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    panelMeasuredHeightPx.floatValue = placeable.height.toFloat()
                    if (isPanelSlotActive) {
                        layout(placeable.width, placeable.height) {
                            placeable.placeRelative(0, 0)
                        }
                    } else {
                        layout(placeable.width, 0) {}
                    }
                }
                .graphicsLayer {
                    val p = openAnim.value.coerceIn(0f, 1f)
                    alpha = p
                    translationY = (1f - p) * -10.dp.toPx()
                    scaleY = 0.92f + 0.08f * p
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    clip = true
                }
        ) {
            ExpandingSearchAndCategoriesPanel(
                isDark = isDark,
                isOpen = isCapsuleOpen,
                search = search,
                onSearchChange = onSearchChange,
                selectedCategory = selectedCategory,
                categories = effectiveCategories,
                onSelectCategory = onSelectCategory,
                sharedPhaseState = sharedPhaseState,
                runIdleClock = runIdleClock,
                isAr = isAr,
                strings = strings,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        // 3. MEDICINES SECTION CARD WITH MERGED TAPPABLE HINT STRIP
        // Glides smoothly via GPU translationY while the panel opens/closes, with zero per-frame re-layouts.
        MedicinesSectionCardWithHintStrip(
            isDark = isDark,
            totalResultCount = totalResultCount,
            isOpen = isCapsuleOpen,
            isPanelSlotActive = isPanelSlotActive,
            panelHeightPxState = panelMeasuredHeightPx,
            openProgressState = openAnim.asState(),
            sharedPhaseState = sharedPhaseState,
            runIdleClock = runIdleClock,
            tiltXState = smoothTiltXState,
            tiltYState = smoothTiltYState,
            isAr = isAr,
            isRtl = isRtl,
            onToggleOpen = onToggleCapsule
        )
    }
}

@Composable
private fun NeonGlassCapsuleStage(
    isDark: Boolean,
    isOpen: Boolean,
    openProgressState: State<Float>,
    sharedPhaseState: State<Float>,
    runIdleClock: Boolean,
    tiltXState: State<Float>,
    tiltYState: State<Float>,
    isAr: Boolean,
    isRtl: Boolean,
    onToggleOpen: () -> Unit
) {
    val capsuleInteraction = remember { MutableInteractionSource() }
    val stateDesc = if (isOpen) {
        if (isAr) "مفتوحة" else "Expanded"
    } else {
        if (isAr) "مغلقة" else "Collapsed"
    }
    val a11yLabel = if (isAr) {
        "كبسولة البحث والفلتر"
    } else {
        "Search and filter capsule"
    }

    // In RTL: Start is on the right (+1f outward, -9deg rotationZ), End is on the left (-1f outward, +9deg rotationZ)
    val startOutwardSign = if (isRtl) 1f else -1f
    val endOutwardSign = -startOutwardSign

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .graphicsLayer {
                val floatCycle = if (runIdleClock) (sharedPhaseState.value * (36_000f / 4_000f)) % 1f else 0f
                val floatWave = if (runIdleClock) (1f - cos(floatCycle * 2f * PI.toFloat())) * 0.5f else 0f
                translationY = (-5f * floatWave).dp.toPx()
                rotationX = tiltXState.value
                rotationY = tiltYState.value
                cameraDistance = 14f * density
                clip = false
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                stateDescription = stateDesc
                contentDescription = a11yLabel
            }
            .clickable(
                interactionSource = capsuleInteraction,
                indication = null,
                onClick = onToggleOpen
            )
            .testTag("medicines_opening_capsule"),
        contentAlignment = Alignment.Center
    ) {
        // Center radial glow core (46x70dp) + 4 rising glowing dots when capsule is open
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = openProgressState.value.coerceIn(0f, 1f)
                    alpha = p
                    val coreScale = 0.3f + 0.7f * p
                    scaleX = coreScale
                    scaleY = coreScale
                    clip = false
                }
        ) {
            val p = openProgressState.value.coerceIn(0f, 1f)
            if (p > 0.005f) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val coreW = 46.dp.toPx()
                val coreH = 70.dp.toPx()
                val coreRadius = max(coreW, coreH) * 0.65f

                drawRoundRect(
                    brush = Brush.radialGradient(
                        0.00f to CoreRadialInner,
                        0.45f to CoreRadialMid.copy(alpha = 0.78f),
                        0.72f to Color.Transparent,
                        center = Offset(cx, cy),
                        radius = coreRadius
                    ),
                    topLeft = Offset(cx - coreW * 0.5f, cy - coreH * 0.5f),
                    size = Size(coreW, coreH),
                    cornerRadius = CornerRadius(24.dp.toPx())
                )

                // 4 rising dots (.dt: animation: rise 1.8s ease-out infinite)
                if (runIdleClock) {
                    val masterSec = sharedPhaseState.value * 36f
                    val baseBottomY = size.height - 34.dp.toPx()
                    for (dot in CapsuleRisingDots) {
                        val cycle = ((masterSec + dot.delaySec) / 1.8f) % 1f
                        val eased = 1f - (1f - cycle) * (1f - cycle)
                        val translateY = (30f * (1f - eased) - 38f * eased).dp.toPx()
                        val dotScale = 0.4f + 0.6f * eased
                        val dotAlpha = (if (cycle < 0.3f) (cycle / 0.3f) else ((1f - cycle) / 0.7f))
                            .coerceIn(0f, 1f)

                        val dotX = size.width * dot.xFraction
                        val dotY = baseBottomY + translateY
                        val rPx = (dot.sizeDp * 0.5f).dp.toPx() * dotScale

                        drawCircle(
                            color = NeonSearchBorderCyan.copy(alpha = dotAlpha * 0.45f),
                            radius = rPx + 4.dp.toPx(),
                            center = Offset(dotX, dotY)
                        )
                        drawCircle(
                            color = RisingDotFill.copy(alpha = dotAlpha),
                            radius = rPx,
                            center = Offset(dotX, dotY)
                        )
                    }
                }
            }
        }

        // The 84dp Neon Glass Two-Half Capsule
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .graphicsLayer { clip = false },
            verticalAlignment = Alignment.CenterVertically
        ) {
            // START HALF (Right side in RTL): Glass Blue "بحث"
            NeonCapsuleHalfSurface(
                isDark = isDark,
                isSearchHalf = true,
                isStartHalf = true,
                isRtl = isRtl,
                openProgressState = openProgressState,
                outwardSign = startOutwardSign,
                sharedPhaseState = sharedPhaseState,
                runIdleClock = runIdleClock,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("capsule_half_search")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CapsuleMagnifierIcon(modifier = Modifier.size(19.dp))
                    Text(
                        text = if (isAr) "بحث" else "Search",
                        color = DawakWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            // END HALF (Left side in RTL): White Glass "فلتر" with 4s light sweep
            val filterContentColor = if (isDark) DawakWhite else DawakDarkNavy
            NeonCapsuleHalfSurface(
                isDark = isDark,
                isSearchHalf = false,
                isStartHalf = false,
                isRtl = isRtl,
                openProgressState = openProgressState,
                outwardSign = endOutwardSign,
                sharedPhaseState = sharedPhaseState,
                runIdleClock = runIdleClock,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("capsule_half_filter")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isAr) "فلتر" else "Filter",
                        color = filterContentColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    CapsuleFilterBarsIcon(
                        color = filterContentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NeonCapsuleHalfSurface(
    isDark: Boolean,
    isSearchHalf: Boolean,
    isStartHalf: Boolean,
    isRtl: Boolean,
    openProgressState: State<Float>,
    outwardSign: Float,
    sharedPhaseState: State<Float>,
    runIdleClock: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val outerLeft = (isStartHalf && !isRtl) || (!isStartHalf && isRtl)
    val outerRight = (isStartHalf && isRtl) || (!isStartHalf && !isRtl)

    Box(
        modifier = modifier
            .graphicsLayer {
                val p = openProgressState.value.coerceIn(0f, 1f)
                translationX = (outwardSign * 18f * p).dp.toPx()
                rotationZ = -outwardSign * 9f * p
                clip = false
            }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val outerRadiusPx = 42.dp.toPx().coerceAtMost(h * 0.5f)
                val glowPad = 11.dp.toPx()
                val shineTop = 7.dp.toPx()
                val shineInset = 16.dp.toPx()
                val shineH = 16.dp.toPx()
                val shineW = (w - shineInset * 2f).coerceAtLeast(0f)
                val shineCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                val borderStrokePx = 1.5.dp.toPx()
                val insetGlowStrokePx = 7.dp.toPx()
                val sweepWidth = 42.dp.toPx()
                val skewOffset = h * 0.36f

                val outerGlowBrush = if (isDark) {
                    if (isSearchHalf) {
                        Brush.radialGradient(
                            0.00f to NeonSearchOuterGlow.copy(alpha = 0.52f),
                            0.62f to NeonSearchOuterGlow.copy(alpha = 0.24f),
                            1.00f to Color.Transparent,
                            center = Offset(w * 0.5f, h * 0.5f),
                            radius = max(w, h) * 0.82f
                        )
                    } else {
                        Brush.radialGradient(
                            0.00f to DawakWhite.copy(alpha = 0.34f),
                            0.62f to DawakWhite.copy(alpha = 0.14f),
                            1.00f to Color.Transparent,
                            center = Offset(w * 0.5f, h * 0.5f),
                            radius = max(w, h) * 0.82f
                        )
                    }
                } else {
                    Brush.radialGradient(
                        0.00f to Color(0xFF258BE8).copy(alpha = if (isSearchHalf) 0.24f else 0.14f),
                        0.62f to Color(0xFF258BE8).copy(alpha = if (isSearchHalf) 0.08f else 0.04f),
                        1.00f to Color.Transparent,
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = max(w, h) * 0.82f
                    )
                }

                val bodyBrush = if (isDark) {
                    if (isSearchHalf) {
                        Brush.linearGradient(
                            0.0f to NeonSearchGlassTop,
                            1.0f to NeonSearchGlassBottom,
                            start = Offset(w * 0.35f, 0f),
                            end = Offset(w * 0.65f, h)
                        )
                    } else {
                        Brush.linearGradient(
                            0.0f to NeonFilterGlassTop,
                            1.0f to NeonFilterGlassBottom,
                            start = Offset(w * 0.35f, 0f),
                            end = Offset(w * 0.65f, h)
                        )
                    }
                } else {
                    if (isSearchHalf) {
                        Brush.linearGradient(
                            0.0f to LightCapsuleSearchTop,
                            1.0f to LightCapsuleSearchBottom,
                            start = Offset(w * 0.35f, 0f),
                            end = Offset(w * 0.65f, h)
                        )
                    } else {
                        Brush.linearGradient(
                            0.0f to LightCapsuleFilterTop,
                            1.0f to LightCapsuleFilterBottom,
                            start = Offset(w * 0.35f, 0f),
                            end = Offset(w * 0.65f, h)
                        )
                    }
                }

                val shineBrush = Brush.verticalGradient(
                    0.0f to DawakWhite.copy(alpha = if (isSearchHalf) 0.60f else 0.95f),
                    1.0f to Color.Transparent,
                    startY = shineTop,
                    endY = shineTop + shineH
                )

                val insetGlowColor = if (isDark) {
                    if (isSearchHalf) {
                        NeonSearchBorderCyan.copy(alpha = 0.28f)
                    } else {
                        DawakWhite.copy(alpha = 0.22f)
                    }
                } else {
                    if (isSearchHalf) {
                        DawakWhite.copy(alpha = 0.28f)
                    } else {
                        Color(0xFF96C3FF).copy(alpha = 0.25f)
                    }
                }
                val borderColor = if (isDark) {
                    if (isSearchHalf) NeonSearchBorderCyan else NeonFilterBorderWhite
                } else {
                    if (isSearchHalf) LightCapsuleSearchBorder else LightCapsuleFilterBorder
                }

                val halfPath = Path()
                val glowPath = Path()

                onDrawBehind {
                    val p = openProgressState.value.coerceIn(0f, 1f)
                    val innerRadiusPx = outerRadiusPx * p
                    val leftRadius = if (outerLeft) outerRadiusPx else innerRadiusPx
                    val rightRadius = if (outerRight) outerRadiusPx else innerRadiusPx
                    val leftCorner = CornerRadius(leftRadius, leftRadius)
                    val rightCorner = CornerRadius(rightRadius, rightRadius)

                    halfPath.reset()
                    halfPath.addRoundRect(
                        RoundRect(
                            rect = Rect(0f, 0f, w, h),
                            topLeft = leftCorner,
                            bottomLeft = leftCorner,
                            topRight = rightCorner,
                            bottomRight = rightCorner
                        )
                    )

                    val glowLeftCorner = CornerRadius(leftRadius + glowPad, leftRadius + glowPad)
                    val glowRightCorner = CornerRadius(rightRadius + glowPad, rightRadius + glowPad)
                    glowPath.reset()
                    glowPath.addRoundRect(
                        RoundRect(
                            rect = Rect(-glowPad * 0.55f, -glowPad * 0.55f, w + glowPad * 0.55f, h + glowPad * 0.65f),
                            topLeft = glowLeftCorner,
                            bottomLeft = glowLeftCorner,
                            topRight = glowRightCorner,
                            bottomRight = glowRightCorner
                        )
                    )

                    // 1) Cached outer neon glow
                    drawPath(path = glowPath, brush = outerGlowBrush)

                    // 2) Clipped glass body + inset glow + top glossy highlight + 4s light sweep on Filter half
                    clipPath(halfPath) {
                        drawRect(brush = bodyBrush)

                        drawPath(
                            path = halfPath,
                            color = insetGlowColor,
                            style = Stroke(width = insetGlowStrokePx)
                        )

                        if (shineW > 4f) {
                            drawRoundRect(
                                brush = shineBrush,
                                topLeft = Offset(shineInset, shineTop),
                                size = Size(shineW, shineH),
                                cornerRadius = shineCorner
                            )
                        }

                        if (!isSearchHalf && runIdleClock) {
                            val sweepCycle = (sharedPhaseState.value * (36_000f / 4_000f)) % 1f
                            val sweepCenterX = w * (1.45f - 2.0f * sweepCycle)

                            withTransform({
                                rotate(degrees = -20f, pivot = Offset(sweepCenterX, h * 0.5f))
                            }) {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        0.0f to Color.Transparent,
                                        0.5f to DawakWhite.copy(alpha = 0.78f),
                                        1.0f to Color.Transparent,
                                        startX = sweepCenterX - sweepWidth * 0.5f,
                                        endX = sweepCenterX + sweepWidth * 0.5f
                                    ),
                                    topLeft = Offset(sweepCenterX - sweepWidth * 0.5f, -skewOffset),
                                    size = Size(sweepWidth, h + skewOffset * 2f)
                                )
                            }
                        }
                    }

                    // 3) Crisp 1.5dp neon border
                    drawPath(
                        path = halfPath,
                        color = borderColor,
                        style = Stroke(width = borderStrokePx)
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun CapsuleMagnifierIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokePx = 2.6f * sx
        drawCircle(
            color = DawakWhite,
            radius = 7f * sx,
            center = Offset(11f * sx, 11f * sy),
            style = Stroke(width = strokePx)
        )
        drawLine(
            color = DawakWhite,
            start = Offset(20f * sx, 20f * sy),
            end = Offset(16f * sx, 16f * sy),
            strokeWidth = strokePx,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
}

@Composable
private fun CapsuleFilterBarsIcon(
    color: Color = DawakWhite,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokePx = 2.6f * sx
        val cap = androidx.compose.ui.graphics.StrokeCap.Round
        drawLine(
            color = color,
            start = Offset(4f * sx, 7f * sy),
            end = Offset(20f * sx, 7f * sy),
            strokeWidth = strokePx,
            cap = cap
        )
        drawLine(
            color = color,
            start = Offset(7f * sx, 12f * sy),
            end = Offset(17f * sx, 12f * sy),
            strokeWidth = strokePx,
            cap = cap
        )
        drawLine(
            color = color,
            start = Offset(10f * sx, 17f * sy),
            end = Offset(14f * sx, 17f * sy),
            strokeWidth = strokePx,
            cap = cap
        )
    }
}

@Composable
private fun MedicinesSectionCardWithHintStrip(
    isDark: Boolean,
    totalResultCount: Int,
    isOpen: Boolean,
    isPanelSlotActive: Boolean,
    panelHeightPxState: State<Float>,
    openProgressState: State<Float>,
    sharedPhaseState: State<Float>,
    runIdleClock: Boolean,
    tiltXState: State<Float>,
    tiltYState: State<Float>,
    isAr: Boolean,
    isRtl: Boolean,
    onToggleOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(26.dp)
    val hintText = if (isOpen) {
        if (isAr) "اضغط مرة تانية لإغلاق الكبسولة" else "Tap again to close the capsule"
    } else {
        if (isAr) "اضغط على الكبسولة لفتحها" else "Tap the capsule to open"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                // Smoothly glide the section card using pure GPU translationY while the panel slot is active
                val p = openProgressState.value.coerceIn(0f, 1f)
                val slideOffsetPx = if (isPanelSlotActive) {
                    -(1f - p) * panelHeightPxState.value
                } else {
                    0f
                }
                translationY = slideOffsetPx
                rotationX = tiltXState.value * 0.5f
                rotationY = tiltYState.value * 0.5f
                cameraDistance = 16f * density
            }
            .drawWithCache {
                val cornerPx = 26.dp.toPx()
                val w = size.width
                val h = size.height
                val glassBrush = if (isDark) {
                    Brush.linearGradient(
                        0.0f to CardGlassTop,
                        1.0f to CardGlassBottom,
                        start = Offset(w * 0.25f, 0f),
                        end = Offset(w * 0.75f, h)
                    )
                } else {
                    Brush.linearGradient(
                        0.0f to LightSectionCardTop,
                        1.0f to LightSectionCardBottom,
                        start = Offset(w * 0.25f, 0f),
                        end = Offset(w * 0.75f, h)
                    )
                }
                val shadowColor = if (isDark) {
                    Color(0xFF000A28).copy(alpha = 0.42f)
                } else {
                    Color(0xFF1E6FD9).copy(alpha = 0.12f)
                }
                val baseFillColor = if (isDark) CardBaseTint else LightSectionCardTop
                val topHighlightColor = if (isDark) DawakWhite.copy(alpha = 0.25f) else DawakWhite
                val cardBorderColor = if (isDark) CardBorderCyan else LightSectionCardBorder
                val shadowOffsetY = 8.dp.toPx()
                val topHighlightY = 1.dp.toPx()
                val borderStroke = Stroke(width = 1.dp.toPx())

                onDrawBehind {
                    drawRoundRect(
                        color = shadowColor,
                        topLeft = Offset(0f, shadowOffsetY),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                    drawRoundRect(
                        color = baseFillColor,
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                    drawRoundRect(
                        brush = glassBrush,
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                    drawLine(
                        color = topHighlightColor,
                        start = Offset(cornerPx * 0.65f, topHighlightY),
                        end = Offset(w - cornerPx * 0.65f, topHighlightY),
                        strokeWidth = topHighlightY
                    )
                    drawRoundRect(
                        color = cardBorderColor,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = borderStroke
                    )
                }
            }
            .clip(cardShape)
            .testTag("medicines_holographic_header_card")
    ) {
        // Upper section: 60dp Pill Icon with rotating ring + Large "الأدوية" title + "19408 منتج" pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            RotatingAccentRingPillBadge(
                sharedPhaseState = sharedPhaseState,
                runIdleClock = runIdleClock,
                modifier = Modifier.size(60.dp)
            )

            Text(
                text = if (isAr) "الأدوية" else "Medicines",
                color = if (isDark) DawakWhite else DawakDarkNavy,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 36.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            val formattedPillCount = remember(totalResultCount, isAr) {
                val formattedNum = NumberFormat.getNumberInstance(Locale.US).format(totalResultCount)
                if (isAr) "$formattedNum منتج" else "$formattedNum products"
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isDark) Color(0xFF0A2754).copy(alpha = 0.55f) else LightCountBadgeBg)
                    .border(
                        width = 1.dp,
                        color = if (isDark) CountBadgeBorder else LightCountBadgeBorder,
                        shape = RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("medicines_header_count_badge"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = formattedPillCount,
                    color = if (isDark) CountBadgeText else LightCountBadgeText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Thin divider separating upper card from merged hint strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(if (isDark) HintStripDivider else LightHintStripDivider)
        )

        // Merged full-width tappable Hint Strip at the bottom of the card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to (if (isDark) HintStripTop else LightHintStripTop),
                        1.0f to (if (isDark) HintStripBottom else LightHintStripBottom)
                    )
                )
                .clickable(onClick = onToggleOpen)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("medicines_capsule_hint"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniPulsingCapsuleIcon(
                openProgressState = openProgressState,
                sharedPhaseState = sharedPhaseState,
                runIdleClock = runIdleClock,
                isRtl = isRtl
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = hintText,
                color = if (isDark) HintStripText else LightHintStripText,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RotatingAccentRingPillBadge(
    sharedPhaseState: State<Float>,
    runIdleClock: Boolean,
    modifier: Modifier = Modifier
) {
    val ringColors = remember {
        listOf(
            RingAccentViolet,
            RingAccentBlue,
            RingAccentCyan,
            RingAccentViolet
        )
    }

    Canvas(modifier = modifier) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val outerRadius = size.minDimension * 0.5f
        val ringStrokePx = 2.2.dp.toPx()
        val ringRadius = outerRadius - ringStrokePx * 0.5f

        val rotationDeg = if (runIdleClock) {
            ((sharedPhaseState.value * (36_000f / 6_000f)) % 1f) * 360f
        } else {
            0f
        }
        rotate(degrees = rotationDeg, pivot = center) {
            drawCircle(
                brush = Brush.sweepGradient(colors = ringColors, center = center),
                radius = ringRadius,
                center = center,
                style = Stroke(width = ringStrokePx)
            )
        }

        val innerInset = 8.dp.toPx()
        val innerRadius = (outerRadius - innerInset).coerceAtLeast(1f)
        val highlightCenter = Offset(
            center.x - innerRadius * 0.30f,
            center.y - innerRadius * 0.40f
        )
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to PillBadgeInnerLight,
                1.0f to PillBadgeInnerDeep,
                center = highlightCenter,
                radius = innerRadius * 1.65f
            ),
            radius = innerRadius,
            center = center
        )

        val iconScale = 26.dp.toPx() / 24f
        val pillW = 18f * iconScale
        val pillH = 7f * iconScale
        val pillR = 3.5f * iconScale
        val strokePx = 2.2f * iconScale

        rotate(degrees = -35f, pivot = center) {
            drawRoundRect(
                color = PillStrokeCyan,
                topLeft = Offset(center.x - pillW * 0.5f, center.y - pillH * 0.5f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillR, pillR),
                style = Stroke(width = strokePx)
            )
            drawLine(
                color = PillStrokeCyan,
                start = Offset(center.x, center.y - pillH * 0.5f),
                end = Offset(center.x, center.y + pillH * 0.5f),
                strokeWidth = strokePx
            )
        }
    }
}

@Composable
private fun MiniPulsingCapsuleIcon(
    openProgressState: State<Float>,
    sharedPhaseState: State<Float>,
    runIdleClock: Boolean,
    isRtl: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(width = 48.dp, height = 28.dp)
            .graphicsLayer { clip = false }
    ) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val capW = 38.dp.toPx()
        val capH = 20.dp.toPx()
        val halfW = capW * 0.5f
        val rPx = capH * 0.5f

        val p = openProgressState.value.coerceIn(0f, 1f)
        val splitOffsetPx = 3.dp.toPx() * p // 0dp closed -> 6dp total gap open

        val ringBaseW = capW + 8.dp.toPx()
        val ringBaseH = capH + 8.dp.toPx()
        val ringCorner = 14.dp.toPx()

        drawRoundRect(
            color = NeonSearchBorderCyan.copy(alpha = 0.35f),
            topLeft = Offset(cx - ringBaseW * 0.5f, cy - ringBaseH * 0.5f),
            size = Size(ringBaseW, ringBaseH),
            cornerRadius = CornerRadius(ringCorner, ringCorner),
            style = Stroke(width = 1.4.dp.toPx())
        )

        if (runIdleClock) {
            val pulseCycle = ((sharedPhaseState.value * (36_000f / 1_800f)) % 1f)
            val eased = 1f - (1f - pulseCycle) * (1f - pulseCycle)
            val pulseScale = 0.6f + (1.9f - 0.6f) * eased
            val pulseAlpha = (0.9f * (1f - eased)).coerceIn(0f, 1f)
            val pw = ringBaseW * pulseScale
            val ph = ringBaseH * pulseScale
            val pr = ringCorner * pulseScale

            drawRoundRect(
                color = NeonSearchBorderCyan.copy(alpha = pulseAlpha),
                topLeft = Offset(cx - pw * 0.5f, cy - ph * 0.5f),
                size = Size(pw, ph),
                cornerRadius = CornerRadius(pr, pr),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        val topY = cy - capH * 0.5f

        // Left half (White gradient: #fff -> #b9d0f5, rounded on left)
        val leftHalfLeftX = cx - halfW - splitOffsetPx
        val leftHalfPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(leftHalfLeftX, topY, leftHalfLeftX + halfW, topY + capH),
                    topLeft = CornerRadius(rPx, rPx),
                    bottomLeft = CornerRadius(rPx, rPx),
                    topRight = CornerRadius.Zero,
                    bottomRight = CornerRadius.Zero
                )
            )
        }
        drawPath(
            path = leftHalfPath,
            brush = Brush.verticalGradient(
                0.0f to MiniCapWhiteTop,
                1.0f to MiniCapWhiteBottom,
                startY = topY,
                endY = topY + capH
            )
        )

        // Right half (Blue gradient: #6bb8ff -> #1f5ed0, rounded on right)
        val rightHalfLeftX = cx + splitOffsetPx
        val rightHalfPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(rightHalfLeftX, topY, rightHalfLeftX + halfW, topY + capH),
                    topLeft = CornerRadius.Zero,
                    bottomLeft = CornerRadius.Zero,
                    topRight = CornerRadius(rPx, rPx),
                    bottomRight = CornerRadius(rPx, rPx)
                )
            )
        }
        drawPath(
            path = rightHalfPath,
            brush = Brush.verticalGradient(
                0.0f to MiniCapBlueTop,
                1.0f to MiniCapBlueBottom,
                startY = topY,
                endY = topY + capH
            )
        )
    }
}

@Composable
private fun ExpandingSearchAndCategoriesPanel(
    isDark: Boolean,
    isOpen: Boolean,
    search: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: String,
    categories: List<CatalogCategoryOption>,
    onSelectCategory: (String) -> Unit,
    sharedPhaseState: State<Float>,
    runIdleClock: Boolean,
    isAr: Boolean,
    strings: Strings,
    modifier: Modifier = Modifier
) {
    var isSearchFocused by remember { mutableStateOf(false) }
    val pillShape = RoundedCornerShape(999.dp)
    val chipsListState = rememberLazyListState()
    val chipScrollScope = rememberCoroutineScope()

    val borderColor = if (isDark) {
        if (isSearchFocused) {
            NeonSearchBorderCyan
        } else {
            NeonSearchBorderCyan.copy(alpha = 0.42f)
        }
    } else {
        if (isSearchFocused) {
            LightSearchBorderFocused
        } else {
            LightSearchBorderIdle
        }
    }

    val pillBgColor = if (isDark) SearchPillBg else LightSearchPillBg
    val searchIconTint = if (isDark) NeonSearchBorderCyan else Color(0xFF1E6FD9)
    val placeholderColor = if (isDark) SearchPlaceholderColor else LightSearchPlaceholder
    val inputTextColor = if (isDark) SearchInputTextColor else LightSearchInputText
    val cursorColor = if (isDark) NeonSearchBorderCyan else LightSearchBorderFocused
    val focusGlowColor = if (isDark) {
        NeonSearchBorderCyan.copy(alpha = 0.28f)
    } else {
        Color(0xFF258BE8).copy(alpha = 0.16f)
    }
    val beamHighlightColor = if (isDark) {
        NeonSearchBorderCyan.copy(alpha = 0.32f)
    } else {
        Color(0xFF258BE8).copy(alpha = 0.14f)
    }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        // 1) Pill Search Field with scanning cyan light beam drawn directly in drawBehind (zero SubcomposeLayout)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .drawBehind {
                    if (isSearchFocused) {
                        val glowPad = 4.dp.toPx()
                        drawRoundRect(
                            color = focusGlowColor,
                            topLeft = Offset(-glowPad, -glowPad),
                            size = Size(size.width + glowPad * 2f, size.height + glowPad * 2f),
                            cornerRadius = CornerRadius(size.height, size.height)
                        )
                    }
                }
                .clip(pillShape)
                .background(pillBgColor)
                .drawBehind {
                    if (runIdleClock && isOpen) {
                        val beamProgress = (sharedPhaseState.value * (36_000f / 3_400f)) % 1f
                        val beamWidth = 46.dp.toPx()
                        val travelSpan = size.width + 96.dp.toPx()
                        val startX = -48.dp.toPx() + travelSpan * beamProgress
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0.0f to Color.Transparent,
                                0.5f to beamHighlightColor,
                                1.0f to Color.Transparent,
                                startX = startX,
                                endX = startX + beamWidth
                            ),
                            topLeft = Offset(startX, 0f),
                            size = Size(beamWidth, size.height)
                        )
                    }
                }
                .border(width = 1.5.dp, color = borderColor, shape = pillShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = strings.searchHint,
                    tint = searchIconTint,
                    modifier = Modifier.size(18.dp)
                )

                val placeholderText = if (isAr) {
                    "اكتب اسم الدواء أو المادة الفعالة"
                } else {
                    "Type a medicine or active ingredient"
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (search.isEmpty()) {
                        Text(
                            text = placeholderText,
                            color = placeholderColor,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    BasicTextField(
                        value = search,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = inputTextColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(cursorColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isSearchFocused = it.isFocused }
                            .testTag("catalog_search_input")
                    )
                }

                if (search.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("catalog_search_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = strings.cancel,
                            tint = placeholderColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Exact 12dp spacing between search field and category chips row
        Spacer(modifier = Modifier.height(12.dp))

        // 2) Horizontal scrolling row of Category Chips (RTL: first chip "الكل" on the right,
        // 8dp gap, 16dp content padding at both ends, soft fade at both edges, smooth scroll-to-center)
        LazyRow(
            state = chipsListState,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val fadeWidthPx = 16.dp.toPx().coerceAtMost(size.width * 0.14f)
                    if (fadeWidthPx > 1f) {
                        // Left edge soft fade
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0.0f to Color.Transparent,
                                1.0f to Color.Black,
                                startX = 0f,
                                endX = fadeWidthPx
                            ),
                            topLeft = Offset.Zero,
                            size = Size(fadeWidthPx, size.height),
                            blendMode = BlendMode.DstIn
                        )
                        // Right edge soft fade
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0.0f to Color.Black,
                                1.0f to Color.Transparent,
                                startX = size.width - fadeWidthPx,
                                endX = size.width
                            ),
                            topLeft = Offset(size.width - fadeWidthPx, 0f),
                            size = Size(fadeWidthPx, size.height),
                            blendMode = BlendMode.DstIn
                        )
                    }
                }
                .testTag("catalog_category_row")
        ) {
            item(key = "cat_all") {
                CapsuleCategoryChip(
                    isDark = isDark,
                    label = if (isAr) "الكل" else strings.allCategories,
                    selected = selectedCategory.isEmpty(),
                    onClick = {
                        onSelectCategory("")
                        chipScrollScope.launch {
                            chipsListState.animateScrollChipToCenter(targetIndex = 0)
                        }
                    },
                    modifier = Modifier.testTag("catalog_category_chip_all")
                )
            }

            itemsIndexed(categories, key = { _, cat -> cat.keyEn }) { idx, cat ->
                val isSelected = selectedCategory.equals(cat.keyEn, ignoreCase = true) ||
                    selectedCategory == cat.labelAr
                CapsuleCategoryChip(
                    isDark = isDark,
                    label = if (isAr) cat.labelAr else cat.labelEn,
                    selected = isSelected,
                    onClick = {
                        if (isSelected) {
                            onSelectCategory("")
                            chipScrollScope.launch {
                                chipsListState.animateScrollChipToCenter(targetIndex = 0)
                            }
                        } else {
                            onSelectCategory(cat.keyEn)
                            chipScrollScope.launch {
                                chipsListState.animateScrollChipToCenter(targetIndex = idx + 1)
                            }
                        }
                    },
                    modifier = Modifier.testTag("catalog_category_chip_$idx")
                )
            }
        }
    }
}

private suspend fun LazyListState.animateScrollChipToCenter(targetIndex: Int) {
    var targetItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
    if (targetItem == null) {
        animateScrollToItem(targetIndex)
        targetItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
    }
    if (targetItem != null) {
        val currentInfo = layoutInfo
        val viewportCenter = (currentInfo.viewportStartOffset + currentInfo.viewportEndOffset) * 0.5f
        val itemCenter = targetItem.offset + targetItem.size * 0.5f
        val delta = itemCenter - viewportCenter
        if (kotlin.math.abs(delta) > 1f) {
            animateScrollBy(
                value = delta,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }
    }
}

@Composable
private fun CapsuleCategoryChip(
    isDark: Boolean,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipShape = RoundedCornerShape(999.dp)
    val bgColor = when {
        selected -> ChipSelectedBlue
        isDark -> ChipUnselectedBg.copy(alpha = 0.65f)
        else -> LightChipUnselectedBg
    }
    val borderColor = when {
        selected && isDark -> NeonSearchBorderCyan
        selected -> Color(0xFF1E6FD9)
        isDark -> ChipUnselectedBorder
        else -> LightChipUnselectedBorder
    }
    val textColor = when {
        selected -> DawakWhite
        isDark -> ChipUnselectedText
        else -> LightChipUnselectedText
    }
    val selectedGlowColor = if (isDark) {
        ChipSelectedBlue.copy(alpha = 0.45f)
    } else {
        ChipSelectedBlue.copy(alpha = 0.22f)
    }

    Surface(
        onClick = onClick,
        shape = chipShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(36.dp)
            .drawBehind {
                if (selected) {
                    val pad = 3.dp.toPx()
                    drawRoundRect(
                        color = selectedGlowColor,
                        topLeft = Offset(-pad, -pad),
                        size = Size(size.width + pad * 2f, size.height + pad * 2f),
                        cornerRadius = CornerRadius(size.height, size.height)
                    )
                }
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = label,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
