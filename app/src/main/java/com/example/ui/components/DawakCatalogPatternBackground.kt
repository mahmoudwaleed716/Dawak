package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Page-specific accent themes for the shared animated interactive background
 * used across Medicines, Care (Skin, Hair, Body), and Orders pages.
 */
enum class DawakPageBackgroundTheme(
    val primaryTint: Color,
    val secondaryTint: Color,
    val highlightTint: Color,
    val lightPrimaryTint: Color,
    val lightSecondaryTint: Color,
    val lightHighlightTint: Color,
    val seedOffset: Int
) {
    // Medicines: cyan / blue
    MEDICINES(
        primaryTint = Color(0xFF4DD4FF),
        secondaryTint = Color(0xFF2F9BD8),
        highlightTint = Color(0xFFCCF4FF),
        lightPrimaryTint = Color(0xFF1F78D1),
        lightSecondaryTint = Color(0xFF4BA6F5),
        lightHighlightTint = Color(0xFFFFFFFF),
        seedOffset = 17
    ),
    // Skin: soft rose / peach
    SKIN(
        primaryTint = Color(0xFFFF9EBB),
        secondaryTint = Color(0xFFFFB899),
        highlightTint = Color(0xFFFFE6EE),
        lightPrimaryTint = Color(0xFFE05A88),
        lightSecondaryTint = Color(0xFFF28B72),
        lightHighlightTint = Color(0xFFFFFFFF),
        seedOffset = 101
    ),
    // Hair: violet
    HAIR(
        primaryTint = Color(0xFFB07CFF),
        secondaryTint = Color(0xFF8C5BFF),
        highlightTint = Color(0xFFE9DAFF),
        lightPrimaryTint = Color(0xFF7B46E3),
        lightSecondaryTint = Color(0xFF9C6EFF),
        lightHighlightTint = Color(0xFFFFFFFF),
        seedOffset = 211
    ),
    // Body: mint / teal
    BODY(
        primaryTint = Color(0xFF3CE0C6),
        secondaryTint = Color(0xFF20C9B0),
        highlightTint = Color(0xFFD6FFF8),
        lightPrimaryTint = Color(0xFF0E9F8A),
        lightSecondaryTint = Color(0xFF28C2AC),
        lightHighlightTint = Color(0xFFFFFFFF),
        seedOffset = 313
    ),
    // Orders: blue with small box/delivery shapes mixed in
    ORDERS(
        primaryTint = Color(0xFF5AB0FF),
        secondaryTint = Color(0xFF2F8CFF),
        highlightTint = Color(0xFFD8EEFF),
        lightPrimaryTint = Color(0xFF1E6FD9),
        lightSecondaryTint = Color(0xFF4A98F0),
        lightHighlightTint = Color(0xFFFFFFFF),
        seedOffset = 419
    )
}

// Base dark blue gradient (#0d4a86 > #08305d > #03183c)
private val BaseGradientTop = Color(0xFF0D4A86)
private val BaseGradientMid = Color(0xFF08305D)
private val BaseGradientBottom = Color(0xFF03183C)
private val BaseVignetteDark = Color(0xFF020E24)
private val BaseVignetteLight = Color(0xFFB5D4F8)

private const val STANDARD_OBJECT_COUNT = 16 // Within 14–18 floating objects
private const val LOW_END_OBJECT_COUNT = 8   // 8 objects on low-end devices

// Object shape types
private const val SHAPE_CAPSULE = 0
private const val SHAPE_TABLET = 1
private const val SHAPE_BLISTER = 2
private const val SHAPE_BOTTLE = 3
private const val SHAPE_DROPLET = 4
private const val SHAPE_DELIVERY_BOX = 5

/**
 * Immutable per-object specification generated deterministically once per page theme.
 */
private class FloatingBgObjectSpec(
    val shapeType: Int,
    val baseXNorm: Float,        // 0f..1f normalized horizontal position
    val baseYNorm: Float,        // 0f..1f normalized vertical position
    val depth: Float,            // 0.22f (far) .. 1.0f (near)
    val sizeDp: Float,           // 20dp (far) .. 54dp (near)
    val baseAlpha: Float,        // 0.11f (far) .. 0.33f (near, max ~35% alpha)
    val upwardSpeedNorm: Float,  // Normalized upward drift speed per second
    val sidewaysSpeedNorm: Float,// Normalized sideways drift speed per second
    val swayAmpDp: Float,        // Horizontal sinusoidal sway amplitude in dp
    val swayFreqRad: Float,      // Horizontal sway frequency in rad/s
    val swayPhaseRad: Float,     // Initial sway phase
    val baseRotationDeg: Float,  // Initial 2D angle
    val rotationSpeedDeg: Float, // 2D rotation speed in deg/s
    val spinPhaseRad: Float,     // Initial 3D spin phase
    val spinSpeedRad: Float      // 3D-looking tumble speed in rad/s
)

/**
 * Pre-built unit paths in a 64x64 local coordinate space centered at (0, 0),
 * created once in `drawWithCache` so zero Paths are allocated per frame.
 */
private class PrebuiltBgPaths {
    val capsuleOuterPath = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(-11f, -23f, 11f, 23f),
                cornerRadius = CornerRadius(11f, 11f)
            )
        )
    }
    val capsuleTopHalfPath = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(-11f, -23f, 11f, 0f),
                topLeft = CornerRadius(11f, 11f),
                topRight = CornerRadius(11f, 11f),
                bottomLeft = CornerRadius.Zero,
                bottomRight = CornerRadius.Zero
            )
        )
    }
    val capsuleHighlightPath = Path().apply {
        moveTo(-6f, -10f)
        quadraticTo(-6f, -18f, 0f, -18f)
    }

    val blisterCardPath = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(-16f, -22f, 16f, 22f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        )
    }

    val bottleCapPath = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(-7.5f, -23f, 7.5f, -16.5f),
                cornerRadius = CornerRadius(2.5f, 2.5f)
            )
        )
    }
    val bottleBodyPath = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(-14f, -13.5f, 14f, 22f),
                cornerRadius = CornerRadius(7f, 7f)
            )
        )
    }
    val bottleLabelPath = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(-9.5f, -4f, 9.5f, 12f),
                cornerRadius = CornerRadius(3f, 3f)
            )
        )
    }

    val dropletBodyPath = Path().apply {
        moveTo(0f, -22f)
        cubicTo(9f, -11f, 15.5f, -2f, 15.5f, 6.5f)
        arcTo(
            rect = Rect(-15.5f, -9f, 15.5f, 22f),
            startAngleDegrees = 0f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false
        )
        cubicTo(-15.5f, -2f, -9f, -11f, 0f, -22f)
        close()
    }
    val dropletHighlightPath = Path().apply {
        moveTo(-8.5f, 8.5f)
        quadraticTo(-9.5f, 1f, -3.5f, -7.5f)
    }

    // Isometric / 3D delivery parcel box for the Orders page
    val boxOutlinePath = Path().apply {
        moveTo(0f, -21f)
        lineTo(18f, -11f)
        lineTo(18f, 11f)
        lineTo(0f, 21f)
        lineTo(-18f, 11f)
        lineTo(-18f, -11f)
        close()
    }
    val boxTopFacePath = Path().apply {
        moveTo(0f, -21f)
        lineTo(18f, -11f)
        lineTo(0f, -1f)
        lineTo(-18f, -11f)
        close()
    }
    val boxLeftFacePath = Path().apply {
        moveTo(-18f, -11f)
        lineTo(0f, -1f)
        lineTo(0f, 21f)
        lineTo(-18f, 11f)
        close()
    }
    val boxTapePath = Path().apply {
        moveTo(-9f, -16f)
        lineTo(9f, -6f)
        lineTo(9f, 1f)
    }
}

/**
 * Backward-compatible overload for callers passing `isCarePage`.
 */
@Composable
fun DawakCatalogPatternBackground(
    isCarePage: Boolean,
    isScreenVisible: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    DawakCatalogPatternBackground(
        pageTheme = if (isCarePage) DawakPageBackgroundTheme.BODY else DawakPageBackgroundTheme.MEDICINES,
        isScreenVisible = isScreenVisible,
        reducedMotion = reducedMotion,
        modifier = modifier
    )
}

/**
 * Shared animated & interactive background composable for:
 * - Medicines (`DawakPageBackgroundTheme.MEDICINES` — cyan/blue)
 * - Care: Skin (`DawakPageBackgroundTheme.SKIN` — soft rose/peach)
 * - Care: Hair (`DawakPageBackgroundTheme.HAIR` — violet)
 * - Care: Body (`DawakPageBackgroundTheme.BODY` — mint/teal)
 * - Orders (`DawakPageBackgroundTheme.ORDERS` — blue + box/delivery shapes)
 *
 * Performance & architecture:
 * - Keeps the app's dark blue gradient (#0d4a86 > #08305d > #03183c) as the base.
 * - Draws 16 floating objects (8 on low-end devices) in a single `drawWithCache` (`onDrawBehind`)
 *   driven by one frame clock (`frameTimeSec`), with zero per-object composables and zero
 *   recomposition per frame.
 * - Pre-builds all shapes/paths once in `drawWithCache`.
 * - Gently pushes objects away from the user's finger on touch/drag and eases them back smoothly.
 * - Shifts objects with depth-weighted scroll parallax when scrolling the list.
 * - Pauses when `!isScreenVisible` and renders static objects when `reducedMotion` or system
 *   animator scale is 0.
 */
@Composable
fun DawakCatalogPatternBackground(
    pageTheme: DawakPageBackgroundTheme,
    isScreenVisible: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val context = LocalContext.current
    val systemAnimDisabled = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) <= 0.01f
        } catch (_: Throwable) {
            false
        }
    }
    val perfTier = com.example.ui.perf.DawakPerformanceManager.currentTier
    val isGlobalPaused = com.example.ui.perf.DawakPerformanceManager.shouldPauseBackgroundAnimations
    val isStaticMode = reducedMotion || systemAnimDisabled
    val objectCount = com.example.ui.perf.DawakPerformanceManager.pillCountForTier(perfTier)

    val objectSpecs = remember(pageTheme, objectCount) {
        buildFloatingObjectSpecs(pageTheme = pageTheme, count = objectCount)
    }

    // Mutable per-object touch repulsion displacements (x, y in px) and current screen positions (x, y in px)
    // Stored in primitive FloatArrays so zero objects are allocated per frame.
    val repelOffsetX = remember(objectCount) { FloatArray(objectCount) }
    val repelOffsetY = remember(objectCount) { FloatArray(objectCount) }
    val currentPosX = remember(objectCount) { FloatArray(objectCount) }
    val currentPosY = remember(objectCount) { FloatArray(objectCount) }

    // Root offset of this background box in window/root coordinates so global touch positions align accurately
    val rootOffsetState = remember { arrayOf(Offset.Zero) }

    // Single animation clock state read ONLY inside onDrawBehind (invalidates draw phase only, zero recomposition)
    val frameTimeSec = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isScreenVisible, isStaticMode, isGlobalPaused, objectCount, perfTier) {
        if (!isScreenVisible || isStaticMode || isGlobalPaused) return@LaunchedEffect
        var lastTickNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                val touchRoot = BackgroundPerfMonitor.activeTouchOffset
                val touchActive = BackgroundPerfMonitor.isTouchActive && touchRoot != null
                val targetIntervalNs = com.example.ui.perf.DawakPerformanceManager.frameIntervalNanos(
                    tier = perfTier,
                    isDirectTouchActive = touchActive
                )
                if (lastTickNanos != 0L && (nowNanos - lastTickNanos) < targetIntervalNs) {
                    return@withFrameNanos
                }
                val dtSec = if (lastTickNanos == 0L) {
                    0.033f
                } else {
                    ((nowNanos - lastTickNanos) / 1_000_000_000f).coerceIn(0.005f, 0.08f)
                }
                lastTickNanos = nowNanos

                // Update touch repulsion & smooth ease-back
                val localTouchX = if (touchRoot != null) touchRoot.x - rootOffsetState[0].x else 0f
                val localTouchY = if (touchRoot != null) touchRoot.y - rootOffsetState[0].y else 0f

                for (i in 0 until objectCount) {
                    var rx = repelOffsetX[i]
                    var ry = repelOffsetY[i]

                    if (touchActive) {
                        val ox = currentPosX[i]
                        val oy = currentPosY[i]
                        val dx = ox - localTouchX
                        val dy = oy - localTouchY
                        val dist = hypot(dx, dy)
                        val repelRadiusPx = 360f
                        if (dist in 1f..repelRadiusPx) {
                            val falloff = (1f - dist / repelRadiusPx)
                            val depthBoost = 0.55f + objectSpecs[i].depth * 0.75f
                            val pushStrength = falloff * falloff * 520f * depthBoost * dtSec
                            rx += (dx / dist) * pushStrength
                            ry += (dy / dist) * pushStrength
                            val maxRepelPx = 95f * depthBoost
                            val mag = hypot(rx, ry)
                            if (mag > maxRepelPx) {
                                val scale = maxRepelPx / mag
                                rx *= scale
                                ry *= scale
                            }
                        }
                    }

                    // Smooth exponential ease-back toward rest position
                    val decay = (1f - 3.6f * dtSec).coerceIn(0.76f, 0.98f)
                    repelOffsetX[i] = if (abs(rx) < 0.05f) 0f else rx * decay
                    repelOffsetY[i] = if (abs(ry) < 0.05f) 0f else ry * decay
                }

                frameTimeSec.floatValue += dtSec
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootOffsetState[0] = coords.positionInRoot()
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.firstOrNull { it.pressed }
                        if (pressed != null) {
                            BackgroundPerfMonitor.activeTouchOffset =
                                rootOffsetState[0] + pressed.position
                            BackgroundPerfMonitor.isTouchActive = true
                        } else if (event.changes.none { it.pressed }) {
                            BackgroundPerfMonitor.isTouchActive = false
                        }
                    }
                }
            }
            .drawWithCache {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)
                val paths = PrebuiltBgPaths()

                // Base gradient: dark blue (#0d4a86 > #08305d > #03183c) in dark mode,
                // pale sky-blue/white (#F4F9FF > #EAF3FF > #DCEBFF) in light mode
                val baseVerticalBrush = if (isDark) {
                    Brush.verticalGradient(
                        0.00f to BaseGradientTop,
                        0.52f to BaseGradientMid,
                        1.00f to BaseGradientBottom,
                        startY = 0f,
                        endY = h
                    )
                } else {
                    Brush.verticalGradient(
                        0.00f to DawakTokens.LightPatternBgTop,
                        0.52f to DawakTokens.LightPatternBgMid,
                        1.00f to DawakTokens.LightPatternBgBottom,
                        startY = 0f,
                        endY = h
                    )
                }

                // Subtle top-center ambient wash tinted with the page's accent color
                val topAmbientBrush = if (isDark) {
                    Brush.radialGradient(
                        0.00f to pageTheme.primaryTint.copy(alpha = 0.14f),
                        0.55f to BaseGradientTop.copy(alpha = 0.22f),
                        1.00f to Color.Transparent,
                        center = Offset(w * 0.5f, h * 0.06f),
                        radius = max(w * 0.95f, h * 0.60f)
                    )
                } else {
                    Brush.radialGradient(
                        0.00f to pageTheme.lightPrimaryTint.copy(alpha = 0.11f),
                        0.55f to Color(0xFFD0E7FF).copy(alpha = 0.22f),
                        1.00f to Color.Transparent,
                        center = Offset(w * 0.5f, h * 0.06f),
                        radius = max(w * 0.95f, h * 0.60f)
                    )
                }

                val edgeVignetteBrush = if (isDark) {
                    Brush.radialGradient(
                        0.00f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1.00f to BaseVignetteDark.copy(alpha = 0.42f),
                        center = Offset(w * 0.5f, h * 0.50f),
                        radius = max(w, h) * 0.82f
                    )
                } else {
                    Brush.radialGradient(
                        0.00f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1.00f to BaseVignetteLight.copy(alpha = 0.22f),
                        center = Offset(w * 0.5f, h * 0.50f),
                        radius = max(w, h) * 0.82f
                    )
                }

                val strokeThin = Stroke(
                    width = 1.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val strokeMed = Stroke(
                    width = 1.75.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                val activePrimaryTint = if (isDark) pageTheme.primaryTint else pageTheme.lightPrimaryTint
                val activeSecondaryTint = if (isDark) pageTheme.secondaryTint else pageTheme.lightSecondaryTint
                val activeHighlightTint = if (isDark) pageTheme.highlightTint else pageTheme.lightHighlightTint

                onDrawBehind {
                    // 1) Base theme gradient + subtle top ambient wash
                    drawRect(brush = baseVerticalBrush)
                    drawRect(brush = topAmbientBrush)

                    // 2) Floating depth-sorted medical / care / delivery objects
                    val tSec = if (isStaticMode) 0f else frameTimeSec.floatValue
                    val scrollPx = BackgroundPerfMonitor.scrollContinuousPx
                    val marginPx = 68.dp.toPx()
                    val spanW = w + marginPx * 2f
                    val spanH = h + marginPx * 2f

                    for (i in 0 until objectCount) {
                        val spec = objectSpecs[i]
                        val iconSizePx = spec.sizeDp.dp.toPx()

                        // Continuous upward & sideways drift + sinusoidal sway
                        val driftedXNorm = positiveMod(
                            spec.baseXNorm + tSec * spec.sidewaysSpeedNorm,
                            1f
                        )
                        val driftedYNorm = positiveMod(
                            spec.baseYNorm - tSec * spec.upwardSpeedNorm,
                            1f
                        )

                        val swayPx = if (isStaticMode) {
                            0f
                        } else {
                            sin(tSec * spec.swayFreqRad + spec.swayPhaseRad) * spec.swayAmpDp.dp.toPx()
                        }

                        // Depth-weighted scroll parallax (near objects move more than far ones)
                        val parallaxFactor = 0.22f + spec.depth * 0.68f
                        val rawY = -marginPx + driftedYNorm * spanH - scrollPx * parallaxFactor
                        val wrappedY = -marginPx + positiveMod(rawY + marginPx, spanH)
                        val wrappedX = -marginPx + positiveMod(
                            driftedXNorm * spanW + swayPx,
                            spanW
                        )

                        val finalX = wrappedX + repelOffsetX[i]
                        val finalY = wrappedY + repelOffsetY[i]

                        currentPosX[i] = finalX
                        currentPosY[i] = finalY

                        // 2D rotation + 3D-looking tumble spin (foreshortening along local X axis)
                        val rotDeg = spec.baseRotationDeg + tSec * spec.rotationSpeedDeg
                        val spinAngle = spec.spinPhaseRad + tSec * spec.spinSpeedRad
                        val spinCos = cos(spinAngle)
                        val scale3DX = 0.42f + 0.58f * abs(spinCos)
                        val scaleFactor = iconSizePx / 64f

                        // Semi-transparent page accent colors (capped <= 0.34f in dark, <= 0.24f in light)
                        val lightingBoost = 0.85f + 0.15f * abs(spinCos)
                        val objAlpha = if (isDark) {
                            (spec.baseAlpha * lightingBoost).coerceIn(0.08f, 0.34f)
                        } else {
                            (spec.baseAlpha * lightingBoost * 0.72f).coerceIn(0.07f, 0.24f)
                        }
                        val strokeColor = activePrimaryTint.copy(alpha = objAlpha)
                        val fillTint = activeSecondaryTint.copy(alpha = objAlpha * 0.36f)
                        val accentFillTint = activePrimaryTint.copy(alpha = objAlpha * 0.52f)
                        val highlightColor = activeHighlightTint.copy(alpha = (objAlpha * 1.15f).coerceAtMost(0.35f))
                        val stroke = if (spec.depth >= 0.62f) strokeMed else strokeThin

                        withTransform({
                            translate(left = finalX, top = finalY)
                            rotate(degrees = rotDeg, pivot = Offset.Zero)
                            scale(
                                scaleX = scaleFactor * scale3DX,
                                scaleY = scaleFactor,
                                pivot = Offset.Zero
                            )
                        }) {
                            drawFloatingObjectShape64(
                                shapeType = spec.shapeType,
                                paths = paths,
                                strokeColor = strokeColor,
                                fillTint = fillTint,
                                accentFillTint = accentFillTint,
                                highlightColor = highlightColor,
                                stroke = stroke
                            )
                        }
                    }

                    // 3) Subtle outer edge vignette so cards & text pop cleanly
                    drawRect(brush = edgeVignetteBrush)
                }
            }
    )
}

/**
 * Builds deterministic depth-sorted specs (far objects drawn first, near objects drawn after).
 */
private fun buildFloatingObjectSpecs(
    pageTheme: DawakPageBackgroundTheme,
    count: Int
): List<FloatingBgObjectSpec> {
    val ordersShapes = intArrayOf(
        SHAPE_CAPSULE,
        SHAPE_DELIVERY_BOX,
        SHAPE_TABLET,
        SHAPE_BLISTER,
        SHAPE_DELIVERY_BOX,
        SHAPE_BOTTLE,
        SHAPE_DROPLET,
        SHAPE_DELIVERY_BOX
    )
    val standardShapes = intArrayOf(
        SHAPE_CAPSULE,
        SHAPE_TABLET,
        SHAPE_BLISTER,
        SHAPE_BOTTLE,
        SHAPE_DROPLET
    )

    // Stratified golden-ratio placement across the screen so objects are evenly distributed
    val specs = ArrayList<FloatingBgObjectSpec>(count)
    val cols = 4
    val rows = (count + cols - 1) / cols

    for (i in 0 until count) {
        val hash = deterministicHash(i * 79 + pageTheme.seedOffset * 31 + 19)
        val col = i % cols
        val row = i / cols

        val cellX = (col + 0.18f + hashFloat(hash, 1) * 0.64f) / cols.toFloat()
        val cellY = (row + 0.16f + hashFloat(hash, 2) * 0.68f) / rows.toFloat()

        // Depth stratified from 0.24f (far) to 1.0f (near)
        val depthFraction = (i.toFloat() + hashFloat(hash, 3) * 0.45f) / count.toFloat()
        val depth = (0.24f + depthFraction * 0.76f).coerceIn(0.24f, 1.0f)

        // Near objects are bigger, brighter (up to ~0.33f alpha), and faster; far ones smaller & softer
        val sizeDp = 21f + depth * 31f // 28dp (far) .. 52dp (near)
        val baseAlpha = (0.11f + depth * 0.22f).coerceIn(0.11f, 0.33f)

        val upwardSpeedNorm = (0.008f + depth * 0.015f) * (0.85f + hashFloat(hash, 4) * 0.35f)
        val dirSign = if ((i and 1) == 0) 1f else -1f
        val sidewaysSpeedNorm = dirSign * (0.003f + depth * 0.007f) * (0.7f + hashFloat(hash, 5) * 0.6f)

        val swayAmpDp = 6f + depth * 12f
        val swayFreqRad = 0.45f + hashFloat(hash, 6) * 0.55f
        val swayPhaseRad = hashFloat(hash, 7) * (2f * PI.toFloat())

        val baseRotationDeg = (hashFloat(hash, 8) - 0.5f) * 320f
        val rotSign = if (((i + pageTheme.seedOffset) and 1) == 0) 1f else -1f
        val rotationSpeedDeg = rotSign * (4.5f + depth * 9.5f)

        val spinPhaseRad = hashFloat(hash, 9) * (2f * PI.toFloat())
        val spinSpeedRad = (0.55f + depth * 0.75f) * (if ((i % 3) == 0) -1f else 1f)

        val shapeType = if (pageTheme == DawakPageBackgroundTheme.ORDERS) {
            ordersShapes[i % ordersShapes.size]
        } else {
            standardShapes[(i + pageTheme.ordinal) % standardShapes.size]
        }

        specs.add(
            FloatingBgObjectSpec(
                shapeType = shapeType,
                baseXNorm = cellX.coerceIn(0.02f, 0.98f),
                baseYNorm = cellY.coerceIn(0.02f, 0.98f),
                depth = depth,
                sizeDp = sizeDp,
                baseAlpha = baseAlpha,
                upwardSpeedNorm = upwardSpeedNorm,
                sidewaysSpeedNorm = sidewaysSpeedNorm,
                swayAmpDp = swayAmpDp,
                swayFreqRad = swayFreqRad,
                swayPhaseRad = swayPhaseRad,
                baseRotationDeg = baseRotationDeg,
                rotationSpeedDeg = rotationSpeedDeg,
                spinPhaseRad = spinPhaseRad,
                spinSpeedRad = spinSpeedRad
            )
        )
    }

    return specs.sortedBy { it.depth }
}

private fun DrawScope.drawFloatingObjectShape64(
    shapeType: Int,
    paths: PrebuiltBgPaths,
    strokeColor: Color,
    fillTint: Color,
    accentFillTint: Color,
    highlightColor: Color,
    stroke: Stroke
) {
    when (shapeType) {
        SHAPE_CAPSULE -> {
            drawPath(path = paths.capsuleOuterPath, color = fillTint)
            drawPath(path = paths.capsuleTopHalfPath, color = accentFillTint)
            drawPath(path = paths.capsuleOuterPath, color = strokeColor, style = stroke)
            drawLine(
                color = strokeColor,
                start = Offset(-11f, 0f),
                end = Offset(11f, 0f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
            drawPath(path = paths.capsuleHighlightPath, color = highlightColor, style = stroke)
        }

        SHAPE_TABLET -> {
            drawCircle(
                color = fillTint,
                radius = 19f,
                center = Offset.Zero
            )
            drawCircle(
                color = strokeColor,
                radius = 19f,
                center = Offset.Zero,
                style = stroke
            )
            drawArc(
                color = highlightColor,
                startAngle = 205f,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(-14.5f, -14.5f),
                size = Size(29f, 29f),
                style = stroke
            )
            drawLine(
                color = strokeColor,
                start = Offset(-13f, -13f),
                end = Offset(13f, 13f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
        }

        SHAPE_BLISTER -> {
            drawPath(path = paths.blisterCardPath, color = fillTint)
            drawPath(path = paths.blisterCardPath, color = strokeColor, style = stroke)
            val cols = floatArrayOf(-7.2f, 7.2f)
            val rows = floatArrayOf(-12.5f, 0f, 12.5f)
            for (ry in rows) {
                for (cx in cols) {
                    drawCircle(
                        color = accentFillTint,
                        radius = 3.8f,
                        center = Offset(cx, ry)
                    )
                    drawCircle(
                        color = highlightColor,
                        radius = 3.8f,
                        center = Offset(cx, ry),
                        style = stroke
                    )
                }
            }
        }

        SHAPE_BOTTLE -> {
            drawPath(path = paths.bottleCapPath, color = accentFillTint)
            drawPath(path = paths.bottleCapPath, color = strokeColor, style = stroke)
            drawPath(path = paths.bottleBodyPath, color = fillTint)
            drawPath(path = paths.bottleBodyPath, color = strokeColor, style = stroke)
            drawPath(path = paths.bottleLabelPath, color = accentFillTint)
            drawPath(path = paths.bottleLabelPath, color = highlightColor, style = stroke)
            drawLine(
                color = highlightColor,
                start = Offset(-5.5f, 2f),
                end = Offset(5.5f, 2f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
            drawLine(
                color = strokeColor,
                start = Offset(-5.5f, 7f),
                end = Offset(2.5f, 7f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
        }

        SHAPE_DROPLET -> {
            drawPath(path = paths.dropletBodyPath, color = fillTint)
            drawPath(path = paths.dropletBodyPath, color = strokeColor, style = stroke)
            drawPath(path = paths.dropletHighlightPath, color = highlightColor, style = stroke)
        }

        else -> {
            // SHAPE_DELIVERY_BOX (3D isometric delivery parcel box on Orders page)
            drawPath(path = paths.boxOutlinePath, color = fillTint)
            drawPath(path = paths.boxTopFacePath, color = accentFillTint)
            drawPath(path = paths.boxLeftFacePath, color = fillTint)
            drawPath(path = paths.boxOutlinePath, color = strokeColor, style = stroke)
            // Inner isometric edges
            drawLine(
                color = strokeColor,
                start = Offset(-18f, -11f),
                end = Offset(0f, -1f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
            drawLine(
                color = strokeColor,
                start = Offset(18f, -11f),
                end = Offset(0f, -1f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
            drawLine(
                color = strokeColor,
                start = Offset(0f, -1f),
                end = Offset(0f, 21f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
            // Center parcel tape strip
            drawPath(path = paths.boxTapePath, color = highlightColor, style = stroke)
        }
    }
}

private fun positiveMod(value: Float, modulus: Float): Float {
    val r = value % modulus
    return if (r < 0f) r + modulus else r
}

private fun deterministicHash(seed: Int): Int {
    var x = seed * 0x45d9f3b
    x = ((x ushr 16) xor x) * 0x45d9f3b
    x = (x ushr 16) xor x
    return x and 0x7fffffff
}

private fun hashFloat(hash: Int, channel: Int): Float {
    val shifted = deterministicHash(hash xor (channel * 0x27d4eb2d))
    return (shifted % 10000) / 10000f
}
