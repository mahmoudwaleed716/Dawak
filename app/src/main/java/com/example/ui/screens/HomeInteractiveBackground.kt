package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.perf.DawakPerformanceManager
import com.example.ui.perf.RememberSharedTiltSensor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Interactive state shared between the Home screen pointer listener, the prescription circle,
 * the glass cards (subtle 3D tilt), and the 3-orbit background Canvas.
 */
@Stable
internal class HomeOrbitBackgroundState {
    var tx by mutableFloatStateOf(0f) // smoothed normalized X tilt (-1..1)
    var ty by mutableFloatStateOf(0f) // smoothed normalized Y tilt (-1..1)
    var gx by mutableFloatStateOf(0f) // target X tilt
    var gy by mutableFloatStateOf(0f) // target Y tilt
    var px by mutableFloatStateOf(-9999f) // touch X in Home container coordinates
    var py by mutableFloatStateOf(-9999f) // touch Y in Home container coordinates
    var lastTouchMillis by mutableLongStateOf(-99999L)
    var boost by mutableFloatStateOf(0f)
    var ringReaction by mutableFloatStateOf(0f) // 0..1 orbit swell/speed boost near scan ring
    var prescriptionCenterY by mutableFloatStateOf(300f)

    // Screen/container bounds for readability fade zones (header & content cards)
    var headerBottomY by mutableFloatStateOf(165f)
    val textReadabilityZones = mutableStateListOf<Rect>()
    val ripples = mutableStateListOf<HomeBackgroundRipple>()

    fun onPointerDown(x: Float, y: Float, width: Float, height: Float) {
        updatePointer(x, y, width, height)
        if (ripples.size < 6) {
            ripples.add(HomeBackgroundRipple(x = x, y = y, radius = 6f, alpha = 0.85f))
        }
        boost = 1f
    }

    fun onPointerMove(x: Float, y: Float, width: Float, height: Float) {
        updatePointer(x, y, width, height)
    }

    fun onPointerUpOrCancel() {
        gx = 0f
        gy = 0f
        px = -9999f
        py = -9999f
    }

    private fun updatePointer(x: Float, y: Float, width: Float, height: Float) {
        px = x
        py = y
        val w = width.coerceAtLeast(1f)
        val h = height.coerceAtLeast(1f)
        gx = ((x / w) - 0.5f) * 2f
        gy = ((y / h) - 0.5f) * 2f
        lastTouchMillis = System.currentTimeMillis()
        // Detect proximity to the central prescription scan ring for live orbit reaction
        val cx = w * 0.5f
        val distToRing = hypot(x - cx, y - prescriptionCenterY)
        val reactThreshold = w * 0.44f
        if (distToRing < reactThreshold) {
            val intensity = (1f - distToRing / reactThreshold.coerceAtLeast(1f)).coerceIn(0f, 1f)
            if (intensity > ringReaction) {
                ringReaction = intensity
            }
            if (boost < intensity * 0.85f) {
                boost = intensity * 0.85f
            }
        }
    }
}

internal data class HomeBackgroundRipple(
    val x: Float,
    val y: Float,
    var radius: Float,
    var alpha: Float
)

private data class OrbitGroupSpec(
    val layerIndex: Int, // 0 = near-ring foreground, 1 = mid depth, 2 = far outer orbit
    val radiusFraction: Float,
    val speedRadPerSec: Float,
    val itemCount: Int,
    val layerSizeBoost: Float,
    val layerAlphaBoost: Float
)

private class OrbitMedicineShape(
    val group: OrbitGroupSpec,
    var angle: Float,
    val kind: Int, // 0 = capsule, 1 = tablet, 2 = syringe, 3 = bottle, 4 = blister pack
    val colorIndex: Int,
    var spinZDeg: Float,
    val spinZSpeedDegPerSec: Float,
    var spinXRad: Float,
    val spinXSpeedRadPerSec: Float,
    var offsetX: Float = 0f,
    var offsetY: Float = 0f,
    var projectedX: Float = 0f,
    var projectedY: Float = 0f,
    var projectedScale: Float = 1f,
    var depthNorm: Float = 0f
)

private data class TwinklingStar(
    val xFraction: Float,
    val yFraction: Float,
    val phase: Float,
    val radiusDp: Float
)

/**
 * Pre-rendered sprite atlas for all 5 medicine shapes (capsule, tablet, syringe, bottle, blister pack)
 * across the 4 orbit colors + soft glow halo sprites + background ambient glow layers.
 * Built ONCE per theme/resolution change; drawn strictly via drawImage with ZERO draw-loop allocations.
 */
private class HomeOrbitSpriteAtlas(
    val shapeSprites: Array<Array<ImageBitmap>>, // [kind 0..4][colorIndex 0..3]
    val glowSprites: Array<ImageBitmap>,         // [colorIndex 0..3]
    val topGlowBitmap: ImageBitmap,
    val sideGlowBitmap: ImageBitmap,
    val spriteSizePx: Int
)

private fun buildHomeOrbitSpriteAtlas(
    colors: List<Color>,
    topGlowColor: Color,
    sideGlowColor: Color,
    baseSizePx: Float,
    glowResolutionScale: Float
): HomeOrbitSpriteAtlas {
    val paletteColors = if (colors.size >= 4) colors else List(4) { idx ->
        colors.getOrElse(idx % colors.size.coerceAtLeast(1)) { Color(0xFF42A5FF) }
    }
    // High-clarity sprite backing (large enough for nearest foreground medicines without blur)
    val spritePx = (baseSizePx * 3.1f).roundToInt().coerceIn(72, 168)
    val half = spritePx * 0.5f
    val strokeW = (spritePx * 0.028f).coerceAtLeast(1.8f)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokeW
        strokeCap = Paint.Cap.ROUND
    }
    val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = android.graphics.Color.argb(120, 255, 255, 255)
    }

    val shapeSprites = Array(5) { kind ->
        Array(4) { colorIdx ->
            val bmp = Bitmap.createBitmap(spritePx, spritePx, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            val mainArgb = paletteColors[colorIdx].toArgb()
            val outlineArgb = android.graphics.Color.argb(235, 200, 248, 255)
            val whiteGlassArgb = android.graphics.Color.argb(245, 246, 252, 255)

            when (kind) {
                0 -> {
                    // 0: Two-tone glowing medical capsule (half colored, half bright white + glossy specular)
                    val w = spritePx * 0.82f
                    val h = spritePx * 0.38f
                    val left = half - w * 0.5f
                    val top = half - h * 0.5f
                    val right = half + w * 0.5f
                    val bottom = half + h * 0.5f
                    val radius = h * 0.5f
                    val rect = RectF(left, top, right, bottom)

                    canvas.save()
                    canvas.clipRect(left - 2f, top - 2f, half, bottom + 2f)
                    fillPaint.color = mainArgb
                    canvas.drawRoundRect(rect, radius, radius, fillPaint)
                    canvas.restore()

                    canvas.save()
                    canvas.clipRect(half, top - 2f, right + 2f, bottom + 2f)
                    fillPaint.color = whiteGlassArgb
                    canvas.drawRoundRect(rect, radius, radius, fillPaint)
                    canvas.restore()

                    val glossRect = RectF(
                        left + h * 0.28f,
                        top + h * 0.14f,
                        right - h * 0.28f,
                        top + h * 0.36f
                    )
                    canvas.drawRoundRect(glossRect, h * 0.12f, h * 0.12f, highlightPaint)

                    strokePaint.color = outlineArgb
                    canvas.drawRoundRect(rect, radius, radius, strokePaint)
                    strokePaint.color = android.graphics.Color.argb(175, 190, 244, 255)
                    canvas.drawLine(half, top + strokeW * 0.5f, half, bottom - strokeW * 0.5f, strokePaint)
                }

                1 -> {
                    // 1: Bright circular scored medical tablet
                    val r = spritePx * 0.34f
                    fillPaint.color = mainArgb
                    canvas.drawCircle(half, half, r, fillPaint)

                    val specRect = RectF(half - r * 0.62f, half - r * 0.68f, half + r * 0.62f, half - r * 0.22f)
                    canvas.drawOval(specRect, highlightPaint)

                    strokePaint.color = outlineArgb
                    canvas.drawCircle(half, half, r, strokePaint)
                    canvas.drawLine(half - r * 0.62f, half, half + r * 0.62f, half, strokePaint)
                }

                2 -> {
                    // 2: Medical syringe (plunger + translucent barrel with colored dose + needle)
                    canvas.save()
                    canvas.rotate(-35f, half, half)
                    val barrelL = spritePx * 0.30f
                    val barrelR = spritePx * 0.68f
                    val barrelH = spritePx * 0.20f
                    val barrelTop = half - barrelH * 0.5f
                    val barrelBottom = half + barrelH * 0.5f
                    val barrelRect = RectF(barrelL, barrelTop, barrelR, barrelBottom)

                    // Plunger shaft & thumb flange on left
                    strokePaint.color = whiteGlassArgb
                    canvas.drawLine(spritePx * 0.14f, half, barrelL, half, strokePaint)
                    canvas.drawLine(spritePx * 0.14f, half - barrelH * 0.55f, spritePx * 0.14f, half + barrelH * 0.55f, strokePaint)
                    // Barrel flange
                    canvas.drawLine(barrelL, barrelTop - barrelH * 0.30f, barrelL, barrelBottom + barrelH * 0.30f, strokePaint)

                    // Glass barrel backing
                    fillPaint.color = android.graphics.Color.argb(110, 225, 245, 255)
                    canvas.drawRoundRect(barrelRect, barrelH * 0.22f, barrelH * 0.22f, fillPaint)

                    // Colored dose fluid inside barrel
                    val doseRect = RectF(barrelL + strokeW * 1.4f, barrelTop + strokeW * 0.8f, spritePx * 0.56f, barrelBottom - strokeW * 0.8f)
                    fillPaint.color = mainArgb
                    canvas.drawRoundRect(doseRect, barrelH * 0.14f, barrelH * 0.14f, fillPaint)

                    // Barrel outline & tick marks
                    strokePaint.color = outlineArgb
                    canvas.drawRoundRect(barrelRect, barrelH * 0.22f, barrelH * 0.22f, strokePaint)
                    for (t in 1..3) {
                        val tx = barrelL + (barrelR - barrelL) * (t * 0.24f)
                        canvas.drawLine(tx, barrelTop, tx, barrelTop + barrelH * 0.35f, strokePaint)
                    }

                    // Needle hub + crisp needle tip on right
                    val hubRect = RectF(barrelR, half - barrelH * 0.22f, spritePx * 0.74f, half + barrelH * 0.22f)
                    fillPaint.color = whiteGlassArgb
                    canvas.drawRoundRect(hubRect, 3f, 3f, fillPaint)
                    strokePaint.color = whiteGlassArgb
                    canvas.drawLine(spritePx * 0.74f, half, spritePx * 0.90f, half, strokePaint)
                    canvas.restore()
                }

                3 -> {
                    // 3: Pharmacy medicine bottle (colored glass body + neck/cap + white label with medical cross)
                    val bodyW = spritePx * 0.48f
                    val bodyH = spritePx * 0.54f
                    val bodyLeft = half - bodyW * 0.5f
                    val bodyRight = half + bodyW * 0.5f
                    val bodyTop = spritePx * 0.32f
                    val bodyBottom = bodyTop + bodyH
                    val bodyRect = RectF(bodyLeft, bodyTop, bodyRight, bodyBottom)

                    fillPaint.color = mainArgb
                    canvas.drawRoundRect(bodyRect, spritePx * 0.10f, spritePx * 0.10f, fillPaint)

                    // Glass specular stripe on left side
                    val shineRect = RectF(bodyLeft + bodyW * 0.12f, bodyTop + bodyH * 0.12f, bodyLeft + bodyW * 0.26f, bodyBottom - bodyH * 0.12f)
                    canvas.drawRoundRect(shineRect, bodyW * 0.06f, bodyW * 0.06f, highlightPaint)

                    // Neck & screw cap
                    val neckRect = RectF(half - bodyW * 0.28f, spritePx * 0.23f, half + bodyW * 0.28f, bodyTop + 2f)
                    fillPaint.color = android.graphics.Color.argb(210, 210, 240, 255)
                    canvas.drawRect(neckRect, fillPaint)

                    val capW = bodyW * 0.66f
                    val capRect = RectF(half - capW * 0.5f, spritePx * 0.13f, half + capW * 0.5f, spritePx * 0.25f)
                    fillPaint.color = whiteGlassArgb
                    canvas.drawRoundRect(capRect, spritePx * 0.04f, spritePx * 0.04f, fillPaint)

                    // White front label + medical cross
                    val labelRect = RectF(bodyLeft + bodyW * 0.14f, bodyTop + bodyH * 0.26f, bodyRight - bodyW * 0.14f, bodyBottom - bodyH * 0.18f)
                    fillPaint.color = whiteGlassArgb
                    canvas.drawRoundRect(labelRect, spritePx * 0.04f, spritePx * 0.04f, fillPaint)
                    val labelCy = (labelRect.top + labelRect.bottom) * 0.5f
                    val plusArm = bodyW * 0.16f
                    val plusThick = strokeW * 1.15f
                    fillPaint.color = mainArgb
                    canvas.drawRect(half - plusArm, labelCy - plusThick * 0.5f, half + plusArm, labelCy + plusThick * 0.5f, fillPaint)
                    canvas.drawRect(half - plusThick * 0.5f, labelCy - plusArm, half + plusThick * 0.5f, labelCy + plusArm, fillPaint)

                    strokePaint.color = outlineArgb
                    canvas.drawRoundRect(bodyRect, spritePx * 0.10f, spritePx * 0.10f, strokePaint)
                    canvas.drawRoundRect(capRect, spritePx * 0.04f, spritePx * 0.04f, strokePaint)
                }

                else -> {
                    // 4: Foil/glass blister pack with 2x2 raised pill domes
                    val packW = spritePx * 0.58f
                    val packH = spritePx * 0.72f
                    val packLeft = half - packW * 0.5f
                    val packTop = half - packH * 0.5f
                    val packRight = half + packW * 0.5f
                    val packBottom = half + packH * 0.5f
                    val packRect = RectF(packLeft, packTop, packRight, packBottom)

                    fillPaint.color = android.graphics.Color.argb(145, 215, 238, 255)
                    canvas.drawRoundRect(packRect, spritePx * 0.10f, spritePx * 0.10f, fillPaint)
                    strokePaint.color = outlineArgb
                    canvas.drawRoundRect(packRect, spritePx * 0.10f, spritePx * 0.10f, strokePaint)

                    val pillR = spritePx * 0.092f
                    val colOffsets = floatArrayOf(-packW * 0.21f, packW * 0.21f)
                    val rowOffsets = floatArrayOf(-packH * 0.22f, packH * 0.22f)
                    for (cxOff in colOffsets) {
                        for (cyOff in rowOffsets) {
                            val px = half + cxOff
                            val py = half + cyOff
                            fillPaint.color = mainArgb
                            canvas.drawCircle(px, py, pillR, fillPaint)
                            fillPaint.color = whiteGlassArgb
                            canvas.drawCircle(px - pillR * 0.26f, py - pillR * 0.26f, pillR * 0.34f, fillPaint)
                            strokePaint.color = whiteGlassArgb
                            canvas.drawCircle(px, py, pillR, strokePaint)
                        }
                    }
                }
            }
            bmp.asImageBitmap()
        }
    }

    // Invisible resolution saving: soft glow halos scale down internally on Medium/Low
    val glowPx = (96f * glowResolutionScale).roundToInt().coerceIn(36, 112)
    val glowHalf = glowPx * 0.5f
    val glowSprites = Array(4) { colorIdx ->
        val bmp = Bitmap.createBitmap(glowPx, glowPx, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val c = paletteColors[colorIdx]
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                glowHalf,
                glowHalf,
                glowHalf,
                intArrayOf(
                    c.copy(alpha = 0.58f).toArgb(),
                    c.copy(alpha = 0.22f).toArgb(),
                    android.graphics.Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.50f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(glowHalf, glowHalf, glowHalf, paint)
        bmp.asImageBitmap()
    }

    // Pre-rendered ambient top & side glow bitmaps at tier glowResolutionScale (zero live shader cost)
    val ambientGlowPx = (160f * glowResolutionScale).roundToInt().coerceIn(64, 160)
    val ambHalf = ambientGlowPx * 0.5f
    fun makeRadialGlowBitmap(centerColor: Color): ImageBitmap {
        val bmp = Bitmap.createBitmap(ambientGlowPx, ambientGlowPx, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                ambHalf,
                ambHalf,
                ambHalf,
                intArrayOf(centerColor.toArgb(), android.graphics.Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(ambHalf, ambHalf, ambHalf, paint)
        return bmp.asImageBitmap()
    }

    return HomeOrbitSpriteAtlas(
        shapeSprites = shapeSprites,
        glowSprites = glowSprites,
        topGlowBitmap = makeRadialGlowBitmap(topGlowColor),
        sideGlowBitmap = makeRadialGlowBitmap(sideGlowColor),
        spriteSizePx = spritePx
    )
}

@Composable
internal fun rememberHomeOrbitBackgroundState(): HomeOrbitBackgroundState {
    return remember { HomeOrbitBackgroundState() }
}

@Composable
internal fun HomeInteractiveOrbitBackground(
    state: HomeOrbitBackgroundState,
    tokens: HomeDesignTokens,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val perfTier = DawakPerformanceManager.currentTier
    val isPaused = DawakPerformanceManager.shouldPauseBackgroundAnimations
    val glowScale = DawakPerformanceManager.glowResolutionScale(perfTier)

    // Share the single throttled tilt sensor while the home orbit canvas is active
    RememberSharedTiltSensor(enabled = !isPaused && !reducedMotion)

    // Strictly IDENTICAL 18 medicines across 3 distinct depth layers on ALL tiers (5 + 6 + 7 = 18)
    // Driven purely in radians/second (delta time), never frame count!
    val orbitGroups = remember {
        listOf(
            OrbitGroupSpec(
                layerIndex = 0,
                radiusFraction = 0.35f,
                speedRadPerSec = 0.46f,
                itemCount = 5,
                layerSizeBoost = 1.15f,
                layerAlphaBoost = 1.00f
            ),
            OrbitGroupSpec(
                layerIndex = 1,
                radiusFraction = 0.51f,
                speedRadPerSec = -0.32f,
                itemCount = 6,
                layerSizeBoost = 0.98f,
                layerAlphaBoost = 0.85f
            ),
            OrbitGroupSpec(
                layerIndex = 2,
                radiusFraction = 0.68f,
                speedRadPerSec = 0.22f,
                itemCount = 7,
                layerSizeBoost = 0.82f,
                layerAlphaBoost = 0.70f
            )
        )
    }

    val shapes = remember(orbitGroups) {
        val rng = Random(4207)
        var runningIndex = 0
        buildList(18) {
            orbitGroups.forEachIndexed { gi, g ->
                for (i in 0 until g.itemCount) {
                    val shapeIdx = runningIndex++
                    add(
                        OrbitMedicineShape(
                            group = g,
                            angle = (i.toFloat() / g.itemCount.toFloat()) * (2f * PI.toFloat()) + gi * 0.9f,
                            kind = shapeIdx % 5,
                            colorIndex = (i + gi) % 4,
                            spinZDeg = rng.nextFloat() * 360f,
                            spinZSpeedDegPerSec = (rng.nextFloat() - 0.5f) * 105f,
                            spinXRad = rng.nextFloat() * 6.28f,
                            spinXSpeedRadPerSec = 0.90f + rng.nextFloat() * 1.15f
                        )
                    )
                }
            }
        }
    }
    // Reusable buffer for in-place depth sorting (zero allocation per frame)
    val sortedBuffer = remember(shapes) { ArrayList(shapes) }

    // Always 30 twinkling stars on ALL tiers
    val stars = remember {
        val rng = Random(1337)
        List(30) {
            TwinklingStar(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                phase = rng.nextFloat() * 6.283f,
                radiusDp = 0.8f + rng.nextFloat() * 1.35f
            )
        }
    }

    val pushRadiusPx = with(density) { 138.dp.toPx() }
    val baseSizePx = with(density) { 23.5.dp.toPx() }
    val minOrbitCenterYPx = with(density) { 150.dp.toPx() }
    val maxOrbitCenterYOffsetPx = with(density) { 120.dp.toPx() }
    val dashOnPx = with(density) { 3.dp.toPx() }
    val dashOffPx = with(density) { 7.dp.toPx() }
    val rippleStrokePx = with(density) { 2.dp.toPx() }
    val rxCoreReadabilityRadiusPx = with(density) { 74.dp.toPx() }
    val belowRxCardOffsetPx = with(density) { 112.dp.toPx() }

    // Pre-rendered sprite atlas (rebuilt only on theme/density/glowScale change)
    val spriteAtlas = remember(tokens.isDark, tokens.orbitShapeColors, density.density, glowScale) {
        buildHomeOrbitSpriteAtlas(
            colors = tokens.orbitShapeColors,
            topGlowColor = tokens.topGlowColor,
            sideGlowColor = tokens.sideGlowColor,
            baseSizePx = baseSizePx,
            glowResolutionScale = glowScale
        )
    }

    // Draw-phase clock + delta time read ONLY inside onDrawBehind (zero recomposition per frame)
    val frameTimeSecState = remember { mutableFloatStateOf(0f) }
    val lastStepDtSecState = remember { mutableFloatStateOf(0.016f) }

    LaunchedEffect(reducedMotion, isPaused, perfTier) {
        if (isPaused) return@LaunchedEffect
        var lastTickNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val nowMs = System.currentTimeMillis()
                val isDirectTouch = (nowMs - state.lastTouchMillis) < 750L ||
                    state.boost > 0.04f ||
                    state.ringReaction > 0.04f ||
                    state.ripples.isNotEmpty()
                val targetIntervalNs = DawakPerformanceManager.frameIntervalNanos(
                    tier = perfTier,
                    isDirectTouchActive = isDirectTouch
                )
                if (lastTickNanos != 0L && (nanos - lastTickNanos) < targetIntervalNs) {
                    return@withFrameNanos
                }
                val dtSec = if (lastTickNanos == 0L) {
                    0.016f
                } else {
                    ((nanos - lastTickNanos) / 1_000_000_000f).coerceIn(0.004f, 0.08f)
                }
                lastTickNanos = nanos
                val nowSec = (nanos % 3_600_000_000_000L) / 1_000_000_000f

                val idleFor2200ms = (nowMs - state.lastTouchMillis) > 2200L
                if (idleFor2200ms && !reducedMotion) {
                    val sensorX = DawakPerformanceManager.sharedTiltX
                    val sensorY = DawakPerformanceManager.sharedTiltY
                    state.gx = (sin(nowSec * 0.52f) * 0.45f + sensorX * 0.45f).coerceIn(-1f, 1f)
                    state.gy = (cos(nowSec * 0.42f) * 0.28f + sensorY * 0.35f).coerceIn(-1f, 1f)
                }

                // Pure delta-time exponential easing (identical feel at 60 / 40 / 30 fps)
                val tiltEase = 1f - exp(-4.5f * dtSec)
                state.tx += (state.gx - state.tx) * tiltEase
                state.ty += (state.gy - state.ty) * tiltEase

                val boostDecay = exp(-3.5f * dtSec)
                state.boost *= boostDecay
                state.ringReaction *= exp(-2.8f * dtSec)
                if (state.boost < 0.002f) state.boost = 0f
                if (state.ringReaction < 0.002f) state.ringReaction = 0f

                if (!reducedMotion) {
                    val speedMul = 1f + state.boost * 4.5f + state.ringReaction * 2.2f
                    for (idx in shapes.indices) {
                        val s = shapes[idx]
                        s.angle += s.group.speedRadPerSec * speedMul * dtSec
                        s.spinZDeg = (s.spinZDeg + s.spinZSpeedDegPerSec * dtSec) % 360f
                        s.spinXRad += s.spinXSpeedRadPerSec * dtSec
                    }
                }

                // Update expanding turquoise ripples strictly by delta time
                val iterator = state.ripples.listIterator()
                while (iterator.hasNext()) {
                    val r = iterator.next()
                    r.radius += 250f * dtSec
                    r.alpha -= 1.08f * dtSec
                    if (r.alpha <= 0f) {
                        iterator.remove()
                    }
                }

                lastStepDtSecState.floatValue = dtSec
                frameTimeSecState.floatValue = nowSec
            }
        }
    }

    androidx.compose.foundation.layout.Box(
        modifier = modifier.then(
            Modifier.drawWithCache {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)
                val topGlowRadius = w * 0.90f
                val topGlowDstOffset = IntOffset(
                    x = (w * 0.5f - topGlowRadius).roundToInt(),
                    y = (-topGlowRadius).roundToInt()
                )
                val topGlowDstSize = IntSize(
                    width = (topGlowRadius * 2f).roundToInt().coerceAtLeast(1),
                    height = (topGlowRadius * 2f).roundToInt().coerceAtLeast(1)
                )
                val sideGlowRadius = w * 0.62f
                val sideGlowDstOffset = IntOffset(
                    x = (w - sideGlowRadius).roundToInt(),
                    y = (h * 0.62f - sideGlowRadius).roundToInt()
                )
                val sideGlowDstSize = IntSize(
                    width = (sideGlowRadius * 2f).roundToInt().coerceAtLeast(1),
                    height = (sideGlowRadius * 2f).roundToInt().coerceAtLeast(1)
                )

                val orbitDashEffect = PathEffect.dashPathEffect(floatArrayOf(dashOnPx, dashOffPx), 0f)
                val rippleStroke = Stroke(width = rippleStrokePx)
                val starBaseColor = if (tokens.isDark) Color(0xFFCBE9FF) else Color(0xFF258BE8)
                val starThemeMul = if (tokens.isDark) 1f else 0.42f
                val orbitLineBaseColor = if (tokens.isDark) Color(0xFF82D2FF) else Color(0xFF1264A3)
                val themeOpacityMultiplier = if (tokens.isDark) 1f else 0.60f
                val projBuf = FloatArray(4)
                val orbitSegments = 44

                onDrawBehind {
                    val frameTimeSec = frameTimeSecState.floatValue
                    val dtSec = lastStepDtSecState.floatValue

                    // 1) Royal-blue background gradient + pre-rendered ambient glow bitmaps
                    drawRect(brush = tokens.backgroundBrush, size = size)
                    drawImage(
                        image = spriteAtlas.topGlowBitmap,
                        dstOffset = topGlowDstOffset,
                        dstSize = topGlowDstSize
                    )
                    drawImage(
                        image = spriteAtlas.sideGlowBitmap,
                        dstOffset = sideGlowDstOffset,
                        dstSize = sideGlowDstSize
                    )

                    // 2) 30 slowly twinkling stars (identical on all tiers)
                    for (i in stars.indices) {
                        val st = stars[i]
                        val twinkle = 0.22f + 0.32f * (0.5f + 0.5f * sin(frameTimeSec * 1.2f + st.phase))
                        drawCircle(
                            color = starBaseColor.copy(alpha = (twinkle * starThemeMul).coerceIn(0f, 1f)),
                            radius = st.radiusDp * density.density,
                            center = Offset(st.xFraction * w, st.yFraction * h)
                        )
                    }

                    // 3) Orbit center follows the prescription scan ring
                    val cx = w * 0.5f
                    val maxCy = (h - maxOrbitCenterYOffsetPx).coerceAtLeast(minOrbitCenterYPx + 40f)
                    val cy = state.prescriptionCenterY.coerceIn(minOrbitCenterYPx, maxCy)

                    val yaw = (state.tx * 0.52f).coerceIn(-0.52f, 0.52f)
                    val pitch = 1.05f + (state.ty * 0.24f).coerceIn(-0.24f, 0.24f)
                    val cosY = cos(yaw)
                    val sinY = sin(yaw)
                    val cosP = cos(pitch)
                    val sinP = sin(pitch)
                    val isTouchActive = (System.currentTimeMillis() - state.lastTouchMillis) < 750L
                    val ringSwell = 1f + state.ringReaction * 0.085f

                    // 4) Luminous dotted 3-orbit paths (react subtly when touching near scan ring)
                    val orbitAlpha = if (tokens.isDark) {
                        (0.16f + state.ringReaction * 0.16f).coerceIn(0.14f, 0.34f)
                    } else {
                        (0.12f + state.ringReaction * 0.12f).coerceIn(0.10f, 0.26f)
                    }
                    val orbitLineColor = orbitLineBaseColor.copy(alpha = orbitAlpha)

                    for (gi in orbitGroups.indices) {
                        val g = orbitGroups[gi]
                        val orbitRadius = g.radiusFraction * w * ringSwell
                        var prevX = 0f
                        var prevY = 0f
                        for (step in 0..orbitSegments) {
                            val a = (step.toFloat() / orbitSegments.toFloat()) * (2f * PI.toFloat())
                            projectOrbitInto(orbitRadius, a, cx, cy, cosY, sinY, cosP, sinP, projBuf)
                            val pxNow = projBuf[0]
                            val pyNow = projBuf[1]
                            if (step > 0) {
                                drawLine(
                                    color = orbitLineColor,
                                    start = Offset(prevX, prevY),
                                    end = Offset(pxNow, pyNow),
                                    strokeWidth = density.density * (1f + state.ringReaction * 0.35f),
                                    pathEffect = orbitDashEffect
                                )
                            }
                            prevX = pxNow
                            prevY = pyNow
                        }
                    }

                    // 5) Project all 18 medicines, apply delta-time "run away from finger" repulsion, & depth-sort
                    val repelDecay = exp(-4.2f * dtSec)
                    val repelStrength = (4.6f * dtSec).coerceIn(0.05f, 0.35f)
                    for (i in shapes.indices) {
                        val s = shapes[i]
                        val orbitRadius = s.group.radiusFraction * w * ringSwell
                        projectOrbitInto(orbitRadius, s.angle, cx, cy, cosY, sinY, cosP, sinP, projBuf)
                        var x = projBuf[0] + s.offsetX
                        var y = projBuf[1] + s.offsetY
                        if (isTouchActive && state.px > -1000f) {
                            val dx = x - state.px
                            val dy = y - state.py
                            val dist = hypot(dx, dy).coerceAtLeast(1f)
                            if (dist < pushRadiusPx) {
                                val push = (pushRadiusPx - dist) * repelStrength
                                s.offsetX = (s.offsetX + (dx / dist) * push).coerceIn(-pushRadiusPx * 1.15f, pushRadiusPx * 1.15f)
                                s.offsetY = (s.offsetY + (dy / dist) * push).coerceIn(-pushRadiusPx * 1.15f, pushRadiusPx * 1.15f)
                                x = projBuf[0] + s.offsetX
                                y = projBuf[1] + s.offsetY
                            }
                        }
                        s.offsetX *= repelDecay
                        s.offsetY *= repelDecay
                        s.projectedX = x
                        s.projectedY = y
                        s.projectedScale = projBuf[2] * s.group.layerSizeBoost
                        s.depthNorm = projBuf[3]
                    }

                    // In-place insertion sort back-to-front by 3D depth (zero allocations)
                    for (i in 1 until sortedBuffer.size) {
                        val key = sortedBuffer[i]
                        var j = i - 1
                        while (j >= 0 && sortedBuffer[j].depthNorm > key.depthNorm) {
                            sortedBuffer[j + 1] = sortedBuffer[j]
                            j--
                        }
                        sortedBuffer[j + 1] = key
                    }

                    val belowRxCardZoneStartY = cy + belowRxCardOffsetPx
                    val zones = state.textReadabilityZones

                    // 6) Draw all 18 pre-rendered medicine sprites + soft pre-rendered glow halos (zero draw allocations!)
                    for (i in sortedBuffer.indices) {
                        val s = sortedBuffer[i]
                        val depthT = (s.depthNorm + 1f) * 0.5f // 0 (far) .. 1 (near)
                        // Near = bigger & brighter, far = smaller & dimmer across the 3 depth layers
                        val baseAlpha = (0.44f + 0.52f * depthT) * s.group.layerAlphaBoost * themeOpacityMultiplier

                        val inHeaderZone = s.projectedY < state.headerBottomY
                        val inRxCoreTextZone = hypot(s.projectedX - cx, s.projectedY - cy) < rxCoreReadabilityRadiusPx
                        val inBelowRxCardsZone = s.projectedY > belowRxCardZoneStartY
                        var inExplicitZone = false
                        for (zi in zones.indices) {
                            val rect = zones[zi]
                            if (s.projectedX >= rect.left - 16f &&
                                s.projectedX <= rect.right + 16f &&
                                s.projectedY >= rect.top - 12f &&
                                s.projectedY <= rect.bottom + 12f
                            ) {
                                inExplicitZone = true
                                break
                            }
                        }
                        val inCardOrTextZone = inHeaderZone || inRxCoreTextZone || inBelowRxCardsZone || inExplicitZone

                        val effectiveAlpha = when {
                            inHeaderZone -> min(baseAlpha * 0.48f, 0.36f)
                            inCardOrTextZone -> min(baseAlpha * 0.68f, 0.52f)
                            else -> baseAlpha
                        }.coerceIn(0.14f, 0.98f)

                        val drawDiameter = (baseSizePx * 2.55f * s.projectedScale).roundToInt().coerceAtLeast(16)
                        val halfDraw = drawDiameter / 2
                        val squashY = 0.42f + 0.58f * abs(cos(s.spinXRad))
                        val colorIdx = s.colorIndex and 3
                        val sprite = spriteAtlas.shapeSprites[s.kind % 5][colorIdx]

                        // Foreground & near-ring medicines get a luminous pre-rendered glow halo
                        if (depthT > 0.38f || state.ringReaction > 0.1f) {
                            val glowDiameter = (drawDiameter * 1.48f).roundToInt().coerceAtLeast(24)
                            val glowHalf = glowDiameter / 2
                            val glowAlpha = (effectiveAlpha * (0.48f + 0.22f * depthT + state.ringReaction * 0.2f))
                                .coerceIn(0f, 0.78f)
                            drawImage(
                                image = spriteAtlas.glowSprites[colorIdx],
                                dstOffset = IntOffset(
                                    x = s.projectedX.roundToInt() - glowHalf,
                                    y = s.projectedY.roundToInt() - glowHalf
                                ),
                                dstSize = IntSize(glowDiameter, glowDiameter),
                                alpha = glowAlpha
                            )
                        }

                        withTransform({
                            translate(left = s.projectedX, top = s.projectedY)
                            rotate(degrees = s.spinZDeg, pivot = Offset.Zero)
                            scale(scaleX = 1f, scaleY = squashY, pivot = Offset.Zero)
                        }) {
                            drawImage(
                                image = sprite,
                                dstOffset = IntOffset(-halfDraw, -halfDraw),
                                dstSize = IntSize(drawDiameter, drawDiameter),
                                alpha = effectiveAlpha
                            )
                        }
                    }

                    // 7) Expanding turquoise ripples on tap
                    val rippleBaseColor = tokens.rxBaseEllipseColor
                    for (i in state.ripples.indices) {
                        val r = state.ripples[i]
                        val a = r.alpha.coerceIn(0f, 1f)
                        if (a > 0.01f) {
                            drawCircle(
                                color = rippleBaseColor.copy(alpha = a),
                                radius = r.radius,
                                center = Offset(r.x, r.y),
                                style = rippleStroke
                            )
                        }
                    }
                }
            }
        )
    )
}

private inline fun projectOrbitInto(
    radius: Float,
    angle: Float,
    cx: Float,
    cy: Float,
    cosY: Float,
    sinY: Float,
    cosP: Float,
    sinP: Float,
    out: FloatArray
) {
    val ox = cos(angle) * radius
    val oy = sin(angle) * radius
    val x1 = ox * cosY
    val z1 = ox * sinY
    val y2 = oy * cosP - z1 * sinP
    val z2 = oy * sinP + z1 * cosP
    val depthNorm = (z2 / radius.coerceAtLeast(1f)).coerceIn(-1f, 1f)
    // Stronger 3D depth separation across the 3 orbit layers
    val scale = (0.76f + 0.44f * ((depthNorm + 1f) * 0.5f)).coerceIn(0.74f, 1.24f)
    out[0] = cx + x1
    out[1] = cy + y2
    out[2] = scale
    out[3] = depthNorm
}
