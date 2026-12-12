package com.example.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Bottom content clearance (floating bar height + vertical margins + system nav bar inset + 16.dp)
 * provided by the main Scaffold so scrollable tab screens extend edge-to-edge behind the floating bar
 * while keeping their final item completely visible above it.
 */
val LocalBottomNavContentPadding = compositionLocalOf { 0.dp }

data class BottomNavItemSpec(
    val label: String,
    val filledIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val outlinedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val accentTop: Color,
    val accentBottom: Color
)

@Composable
fun DawakFloatingBottomNav(
    navItems: List<BottomNavItemSpec>,
    activeTab: Int,
    onTabSelected: (Int) -> Unit,
    onTabReselected: (Int) -> Unit,
    isDark: Boolean,
    totalCartCount: Int,
    serviceBadgeCount: Int,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val seniorMode = LocalSeniorMode.current
    val effectiveReducedMotion = reducedMotion || seniorMode

    val itemCount = navItems.size
    if (itemCount == 0) return

    // Pill container glass fill (solid high-contrast in Senior Mode; translucent frosted glass normally)
    val glassFillColor = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSurface
        seniorMode -> DawakWhite
        isDark -> Color(0xFF061A5A).copy(alpha = 0.55f)
        else -> Color.White.copy(alpha = 0.65f)
    }

    val containerBrush = when {
        seniorMode && isDark -> Brush.verticalGradient(
            colors = listOf(DawakTokens.SeniorDarkSurfaceElevated, DawakTokens.SeniorDarkSurface)
        )
        seniorMode -> Brush.verticalGradient(
            colors = listOf(DawakWhite, DawakWhite)
        )
        else -> null
    }

    val borderColor = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkBorder
        seniorMode -> DawakTokens.SeniorLightBorder
        isDark -> Color(0xFFAAF0FF).copy(alpha = 0.45f)
        else -> Color(0xFF1264A3).copy(alpha = 0.30f)
    }

    // Geometry measurement: store real coordinates of container and each tab
    var containerCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val tabCoordinatesMap = remember { mutableMapOf<Int, LayoutCoordinates>() }
    val tabBoundsMap = remember { mutableStateMapOf<Int, Rect>() }

    fun updateAllBounds() {
        val container = containerCoordinates ?: return
        if (!container.isAttached) return
        tabCoordinatesMap.forEach { (index, coords) ->
            if (coords.isAttached) {
                tabBoundsMap[index] = container.localBoundingBoxOf(coords, clipBounds = false)
            }
        }
    }

    // Lookup nearest tab for a given X coordinate inside container
    fun findTabForX(x: Float): Int? {
        if (tabBoundsMap.isEmpty()) return null
        for ((index, bounds) in tabBoundsMap) {
            if (x >= bounds.left && x <= bounds.right) {
                return index
            }
        }
        return tabBoundsMap.minByOrNull { (_, bounds) ->
            val center = (bounds.left + bounds.right) / 2f
            abs(x - center)
        }?.key
    }

    // Target position and size of active tab from true measured bounds
    val activeBounds = tabBoundsMap[activeTab]
    val hasMeasured = activeBounds != null && activeBounds.width > 0f
    val targetX = activeBounds?.left ?: 0f
    val targetWidth = activeBounds?.width ?: 0f

    // Animated position and width of the indicator
    var isInitialPlacement by remember { mutableStateOf(true) }
    val indicatorXAnim = remember { Animatable(0f) }
    val indicatorWAnim = remember { Animatable(0f) }

    LaunchedEffect(targetX, targetWidth, hasMeasured) {
        if (hasMeasured) {
            if (isInitialPlacement) {
                indicatorXAnim.snapTo(targetX)
                indicatorWAnim.snapTo(targetWidth)
                isInitialPlacement = false
            } else {
                if (effectiveReducedMotion) {
                    val dur = if (seniorMode) 320 else 120
                    launch { indicatorXAnim.animateTo(targetX, tween(dur, easing = FastOutSlowInEasing)) }
                    launch { indicatorWAnim.animateTo(targetWidth, tween(dur, easing = FastOutSlowInEasing)) }
                } else {
                    launch {
                        indicatorXAnim.animateTo(
                            targetValue = targetX,
                            animationSpec = spring(
                                dampingRatio = 0.75f,
                                stiffness = 380f
                            )
                        )
                    }
                    launch {
                        indicatorWAnim.animateTo(
                            targetValue = targetWidth,
                            animationSpec = spring(
                                dampingRatio = 0.75f,
                                stiffness = 380f
                            )
                        )
                    }
                }
            }
        }
    }

    val barHeight = if (seniorMode) 82.dp else 68.dp
    val barCornerRadius = if (seniorMode) 28.dp else 34.dp
    val pillCornerRadius = if (seniorMode) 24.dp else 29.dp

    val pillShape = RoundedCornerShape(barCornerRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = if (seniorMode) 10.dp else 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (seniorMode) 560.dp else 460.dp)
                .height(barHeight)
                .then(
                    if (seniorMode) {
                        Modifier
                            .shadow(
                                elevation = 6.dp,
                                shape = pillShape,
                                spotColor = if (isDark) Color(0xFF062055).copy(alpha = 0.35f) else DawakBrightBlue.copy(alpha = 0.22f)
                            )
                            .clip(pillShape)
                            .background(containerBrush!!, pillShape)
                    } else {
                        Modifier
                            // Soft layered outer glow cached in drawWithCache (zero BlurMaskFilter, zero per-frame Paint allocation)
                            .drawWithCache {
                                val cornerPx = barCornerRadius.toPx()
                                val baseColor = if (isDark) Color(0xFF020B2A) else Color(0xFF0B3C6D)
                                val outerAlpha = if (isDark) 0.16f else 0.06f
                                val midAlpha = if (isDark) 0.24f else 0.09f
                                val innerAlpha = if (isDark) 0.30f else 0.12f
                                val o1 = 10.dp.toPx()
                                val o2 = 6.dp.toPx()
                                val o3 = 2.5.dp.toPx()
                                val yOff = 5.dp.toPx()
                                val r1 = CornerRadius(cornerPx + o1, cornerPx + o1)
                                val r2 = CornerRadius(cornerPx + o2, cornerPx + o2)
                                val r3 = CornerRadius(cornerPx + o3, cornerPx + o3)
                                val s1 = Size(size.width + o1 * 2f, size.height + o1 * 2f)
                                val s2 = Size(size.width + o2 * 2f, size.height + o2 * 2f)
                                val s3 = Size(size.width + o3 * 2f, size.height + o3 * 2f)
                                val tl1 = Offset(-o1, yOff - o1 * 0.55f)
                                val tl2 = Offset(-o2, yOff - o2 * 0.45f)
                                val tl3 = Offset(-o3, yOff - o3 * 0.30f)
                                val c1 = baseColor.copy(alpha = outerAlpha)
                                val c2 = baseColor.copy(alpha = midAlpha)
                                val c3 = baseColor.copy(alpha = innerAlpha)
                                onDrawBehind {
                                    drawRoundRect(color = c1, topLeft = tl1, size = s1, cornerRadius = r1)
                                    drawRoundRect(color = c2, topLeft = tl2, size = s2, cornerRadius = r2)
                                    drawRoundRect(color = c3, topLeft = tl3, size = s3, cornerRadius = r3)
                                }
                            }
                            .clip(pillShape)
                    }
                )
                .border(BorderStroke(if (seniorMode) 2.dp else 1.dp, borderColor), pillShape)
                .onGloballyPositioned { coords ->
                    containerCoordinates = coords
                    updateAllBounds()
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val targetIndex = findTabForX(offset.x)
                            if (targetIndex != null && targetIndex != activeTab) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTabSelected(targetIndex)
                            }
                        },
                        onDrag = { change, _ ->
                            val targetIndex = findTabForX(change.position.x)
                            if (targetIndex != null && targetIndex != activeTab) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTabSelected(targetIndex)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            // Pre-tinted frosted glass backdrop layer (cached gradient + subtle sheen, zero real-time blur)
            if (!seniorMode) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(pillShape)
                        .background(glassFillColor)
                        .drawWithCache {
                            val sheenBrush = Brush.verticalGradient(
                                colors = if (isDark) {
                                    listOf(
                                        Color(0xFFAAF0FF).copy(alpha = 0.14f),
                                        Color(0xFF0A245C).copy(alpha = 0.08f),
                                        Color(0xFF020B2A).copy(alpha = 0.22f)
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.42f),
                                        Color(0xFFEAF5FF).copy(alpha = 0.18f),
                                        Color(0xFF1264A3).copy(alpha = 0.08f)
                                    )
                                }
                            )
                            val rimColor = if (isDark) {
                                Color(0xFFAAF0FF).copy(alpha = 0.30f)
                            } else {
                                Color.White.copy(alpha = 0.78f)
                            }
                            val rimInset = 32.dp.toPx()
                            val rimStroke = 1.dp.toPx()
                            onDrawBehind {
                                drawRect(brush = sheenBrush)
                                drawLine(
                                    color = rimColor,
                                    start = Offset(rimInset, 1f),
                                    end = Offset((size.width - rimInset).coerceAtLeast(rimInset), 1f),
                                    strokeWidth = rimStroke
                                )
                            }
                        }
                )
            }

            // Sliding Capsule Indicator (LAYER DIRECTION: LTR, fixed origin at top-left/center-start 0,0)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (hasMeasured && indicatorWAnim.value > 0f) {
                        val currentX = indicatorXAnim.value
                        val currentW = indicatorWAnim.value
                        val widthDp = with(density) { currentW.toDp() }

                        // Liquid stretch calculation during rapid travel
                        val distance = abs(targetX - currentX)
                        val stretchScaleX = if (!effectiveReducedMotion && !isInitialPlacement) {
                            (1f + (distance / 700f).coerceAtMost(0.12f))
                        } else {
                            1f
                        }

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(currentX.roundToInt(), 0) }
                                .padding(horizontal = 3.dp, vertical = 5.dp)
                                .width((widthDp - 6.dp).coerceAtLeast(0.dp))
                                .fillMaxHeight()
                                .graphicsLayer {
                                    scaleX = stretchScaleX
                                }
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = when {
                                            seniorMode && isDark -> listOf(DawakBrightBlue, DawakPrimaryBlue)
                                            seniorMode -> listOf(DawakPrimaryBlue, DawakDarkNavy)
                                            isDark -> listOf(
                                                Color(0xFF258BE8).copy(alpha = 0.48f),
                                                Color(0xFF2FD3C0).copy(alpha = 0.36f)
                                            )
                                            else -> listOf(
                                                DawakBrightBlue,
                                                Color(0xFF1D7BD8)
                                            )
                                        }
                                    ),
                                    shape = RoundedCornerShape(pillCornerRadius)
                                )
                                .border(
                                    BorderStroke(
                                        if (seniorMode) 1.5.dp else 1.dp,
                                        when {
                                            seniorMode && isDark -> DawakSkyBlue
                                            seniorMode -> DawakDarkNavy
                                            isDark -> Color(0xFF2FD3C0).copy(alpha = 0.55f)
                                            else -> DawakBrightBlue
                                        }
                                    ),
                                    RoundedCornerShape(pillCornerRadius)
                                )
                                .drawBehind {
                                    if (!seniorMode) {
                                        // Soft inner highlight on top of capsule
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.40f),
                                            start = Offset(14.dp.toPx(), 1f),
                                            end = Offset(size.width - 14.dp.toPx(), 1f),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                    }
                                }
                        )
                    }
                }
            }

            // Row of Tabs (follows the app's RTL or LTR layout direction naturally)
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEachIndexed { index, spec ->
                    val selected = activeTab == index
                    val isCart = index == 3
                    val isService = index == 4
                    val badgeCount = when {
                        isCart -> totalCartCount
                        isService -> serviceBadgeCount
                        else -> 0
                    }

                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed && !seniorMode) 0.92f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessHigh),
                        label = "tabPressScale"
                    )

                    // Active icon micro-lift animation
                    val liftY by animateFloatAsState(
                        targetValue = if (selected && !effectiveReducedMotion) -1.5f else 0f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
                        label = "iconLiftY"
                    )

                    val activeColor = DawakWhite
                    val inactiveIconColor = when {
                        seniorMode && isDark -> DawakSkyBlue
                        seniorMode -> DawakDarkNavy
                        isDark -> lerp(spec.accentTop, DawakWhite, 0.48f)
                        else -> Color(0xFF0A2B4E)
                    }

                    val iconTint = if (selected) activeColor else inactiveIconColor
                    val labelColor = when {
                        selected -> activeColor
                        seniorMode && isDark -> DawakSkyBlue
                        seniorMode -> DawakDarkNavy
                        isDark -> Color(0xFFEAF4FF)
                        else -> Color(0xFF0A2B4E)
                    }
                    val labelShadow = when {
                        seniorMode -> null
                        isDark -> Shadow(
                            color = Color(0xB8020A2A),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                        selected -> Shadow(
                            color = Color(0x66021B42),
                            offset = Offset(0f, 1f),
                            blurRadius = 3f
                        )
                        else -> Shadow(
                            color = Color(0xAAFFFFFF),
                            offset = Offset(0f, 1f),
                            blurRadius = 3f
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .scale(pressScale)
                            .testTag("nav_tab_$index")
                            .semantics { role = Role.Tab }
                            .onGloballyPositioned { coords ->
                                tabCoordinatesMap[index] = coords
                                val container = containerCoordinates
                                if (container != null && container.isAttached && coords.isAttached) {
                                    tabBoundsMap[index] = container.localBoundingBoxOf(coords, clipBounds = false)
                                }
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (selected) {
                                    onTabReselected(index)
                                } else {
                                    onTabSelected(index)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (selected) spec.filledIcon else spec.outlinedIcon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .size(if (seniorMode) 28.dp else 22.dp)
                                        .graphicsLayer {
                                            translationY = liftY * density.density
                                        }
                                )

                                // Micro sparkle particles when active (paused in reduced motion / Senior Mode)
                                if (selected && !effectiveReducedMotion) {
                                    val particleAnim = rememberInfiniteTransition(label = "particleTransition")
                                    val particleAlpha by particleAnim.animateFloat(
                                        initialValue = 0.8f,
                                        targetValue = 0f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(1200, easing = LinearEasing),
                                            repeatMode = RepeatMode.Restart
                                        ),
                                        label = "particleAlpha"
                                    )
                                    val particleOffset by particleAnim.animateFloat(
                                        initialValue = 0f,
                                        targetValue = -10f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(1200, easing = FastOutSlowInEasing),
                                            repeatMode = RepeatMode.Restart
                                        ),
                                        label = "particleOffset"
                                    )

                                    Canvas(modifier = Modifier.size(22.dp)) {
                                        drawCircle(
                                            color = Color(0xFF2FD3C0).copy(alpha = particleAlpha),
                                            radius = 1.6.dp.toPx(),
                                            center = Offset(size.width * 0.8f, size.height * 0.2f + particleOffset)
                                        )
                                        drawCircle(
                                            color = Color(0xFF5EE6D4).copy(alpha = particleAlpha * 0.7f),
                                            radius = 1.1.dp.toPx(),
                                            center = Offset(size.width * 0.2f, size.height * 0.3f + particleOffset * 0.8f)
                                        )
                                    }
                                }

                                if (badgeCount > 0) {
                                    Badge(
                                        containerColor = if (isService) StatusError else DawakBrightBlue,
                                        contentColor = Color.White,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 8.dp, y = (-4).dp)
                                    ) {
                                        Text("$badgeCount", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(if (seniorMode) 4.dp else 2.dp))

                            Text(
                                text = spec.label,
                                color = labelColor,
                                style = TextStyle(shadow = labelShadow),
                                fontSize = if (seniorMode) 11.5.sp else 11.sp,
                                lineHeight = if (seniorMode) 14.sp else 13.sp,
                                letterSpacing = if (seniorMode) 0.sp else (-0.1).sp,
                                fontWeight = if (selected || seniorMode) FontWeight.Bold else FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = if (seniorMode) TextOverflow.Ellipsis else TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }
    }
}
