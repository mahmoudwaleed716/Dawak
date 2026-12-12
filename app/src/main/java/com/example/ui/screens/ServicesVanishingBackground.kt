package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private val CAPSULE_PALETTES = listOf(
    Color(0xFF2DD4BF) to Color(0xFFF4F8FF),
    Color(0xFF6EA8FF) to Color(0xFFF4F8FF),
    Color(0xFFF5923E) to Color(0xFFFFF4E8),
    Color(0xFFCFE2FF) to Color(0xFF6EA8FF)
)

private class VanishingMedicineParticle(
    val kind: Int, // 0 = two-tone capsule, 1 = scored tablet, 2 = glossy sphere pill
    var t: Float,
    var theta: Float,
    val speed: Float,
    var rotRad: Float,
    var vr: Float,
    val colors: Pair<Color, Color>,
    var ox: Float = 0f,
    var oy: Float = 0f
)

private fun vanishingPosition(
    p: VanishingMedicineParticle,
    w: Float,
    h: Float
): Offset {
    val rho = p.t.pow(1.5f) * 1.25f
    return Offset(
        x = w * 0.50f + cos(p.theta) * rho * w * 0.62f,
        y = h * 0.22f + sin(p.theta) * rho * h * 0.42f
    )
}

/**
 * Interactive 3D vanishing-point medicines background canvas behind ServicesScreen content.
 * - Up to 22 capsules, scored tablets, and glossy pill spheres expanding radially from behind
 *   the hero card (0.22 -> 1.17 scale), fading smoothly in and out.
 * - Touch pushes nearby pills away and imparts angular spin; tap dispatches a shockwave.
 * - Drops to 10 pills and disables extra glow automatically in lowQuality mode.
 * - Pauses cleanly when lifecycle is not resumed and respects reducedMotion.
 */
@Composable
fun ServicesVanishingMedicinesCanvas(
    reducedMotion: Boolean,
    lowQuality: Boolean,
    activeLocalTouch: Offset?,
    shockwaveSignal: Pair<Int, Offset>?,
    onFpsSample: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val particles = remember {
        val rng = Random(4049)
        List(22) { n ->
            VanishingMedicineParticle(
                kind = n % 3,
                t = (n + 0.5f) / 22f,
                theta = rng.nextFloat() * (2f * PI.toFloat()),
                speed = 0.035f + rng.nextFloat() * 0.04f,
                rotRad = rng.nextFloat() * (2f * PI.toFloat()),
                vr = (rng.nextFloat() - 0.5f) * 1.4f,
                colors = CAPSULE_PALETTES[n % CAPSULE_PALETTES.size]
            )
        }
    }

    var canvasW by remember { mutableFloatStateOf(1080f) }
    var canvasH by remember { mutableFloatStateOf(2000f) }
    var frameTick by remember { mutableIntStateOf(0) }
    var lastHandledWaveId by remember { mutableIntStateOf(0) }

    // Dispatch outward shockwave on tap
    LaunchedEffect(shockwaveSignal) {
        val signal = shockwaveSignal ?: return@LaunchedEffect
        if (signal.first == lastHandledWaveId || reducedMotion) return@LaunchedEffect
        lastHandledWaveId = signal.first
        val tapPos = signal.second
        val w = canvasW.coerceAtLeast(320f)
        val h = canvasH.coerceAtLeast(640f)
        val waveRadius = (min(w, h) * 0.62f).coerceAtLeast(240f)

        for (i in particles.indices) {
            val p = particles[i]
            val q = vanishingPosition(p, w, h)
            val dx = q.x - tapPos.x
            val dy = q.y - tapPos.y
            val d = hypot(dx, dy) + 0.01f
            val f = max(0f, 1f - d / waveRadius) * 95f
            if (f > 0f) {
                p.ox += (dx / d) * f
                p.oy += (dy / d) * f
                p.vr += (Random.nextFloat() - 0.5f) * 0.12f * f
            }
        }
    }

    val perfTier = com.example.ui.perf.DawakPerformanceManager.currentTier
    val isGlobalPaused = com.example.ui.perf.DawakPerformanceManager.shouldPauseBackgroundAnimations
    val effectiveLowQuality = lowQuality || perfTier == com.example.ui.perf.PerformanceTier.LOW
    val activeParticleCap = com.example.ui.perf.DawakPerformanceManager.pillCountForTier(perfTier)
        .let { if (effectiveLowQuality) min(it, 8) else it }
        .coerceAtMost(particles.size)

    LaunchedEffect(reducedMotion, isResumed, isGlobalPaused, effectiveLowQuality, perfTier, activeParticleCap) {
        if (reducedMotion || !isResumed || isGlobalPaused) return@LaunchedEffect
        var lastTickNs = System.nanoTime()
        var fpsAccumTime = 0f
        var fpsFrames = 0

        while (true) {
            withFrameNanos { nowNs ->
                val touch = activeLocalTouch
                val targetIntervalNs = com.example.ui.perf.DawakPerformanceManager.frameIntervalNanos(
                    tier = perfTier,
                    isDirectTouchActive = touch != null
                )
                val elapsedNs = nowNs - lastTickNs
                if (elapsedNs < targetIntervalNs) return@withFrameNanos
                val rawDt = elapsedNs / 1_000_000_000f
                lastTickNs = nowNs
                val dt = rawDt.coerceIn(0.005f, 0.08f)

                if (rawDt in 0.004f..0.25f) {
                    fpsAccumTime += rawDt
                    fpsFrames++
                    if (fpsAccumTime >= 1.0f) {
                        val measuredFps = fpsFrames / fpsAccumTime
                        onFpsSample(measuredFps)
                        fpsAccumTime = 0f
                        fpsFrames = 0
                    }
                }

                val w = canvasW.coerceAtLeast(320f)
                val h = canvasH.coerceAtLeast(640f)
                val dampOffset = 0.94f.pow(dt * 60f)
                val dampSpin = 0.995f.pow(dt * 60f)

                for (i in 0 until activeParticleCap) {
                    val p = particles[i]
                    p.t += p.speed * dt
                    if (p.t > 1f) {
                        p.t = 0f
                        p.theta = Random.nextFloat() * (2f * PI.toFloat())
                        p.ox = 0f
                        p.oy = 0f
                    }
                    p.rotRad += p.vr * dt

                    if (touch != null) {
                        val q = vanishingPosition(p, w, h)
                        val px = q.x + (touch.x - w * 0.5f) * p.t * 0.06f
                        val py = q.y + (touch.y - h * 0.5f) * p.t * 0.04f
                        val s = 0.22f + p.t * 0.95f
                        val dx = (px + p.ox) - touch.x
                        val dy = (py + p.oy) - touch.y
                        val d = hypot(dx, dy) + 0.01f
                        val repulseR = (min(w, h) * 0.24f) * (s + 0.4f)
                        if (d < repulseR) {
                            val push = (1f - d / repulseR) * 14f * (dt * 60f).coerceAtMost(2f)
                            p.ox += (dx / d) * push
                            p.oy += (dy / d) * push
                            p.vr += push * 0.015f * (if (dx > 0f) 1f else -1f)
                        }
                    }

                    p.ox *= dampOffset
                    p.oy *= dampOffset
                    p.vr *= dampSpin
                }
                frameTick++
            }
        }
    }

    val radialVignetteColor = if (isDark) {
        Color(0x5212346B)
    } else {
        Color(0x286EA8FF)
    }
    val orderedBuffer = remember(particles) { particles.toMutableList() }
    val reusablePillPath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("services_vanishing_medicines_canvas")
    ) {
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        canvasW = size.width
        canvasH = size.height
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Soft top-center glow anchoring the vanishing point seamlessly over root background
        if (!effectiveLowQuality) {
            val glowR = max(w, h) * 0.68f
            drawCircle(
                brush = Brush.radialGradient(
                    0f to radialVignetteColor,
                    0.6f to radialVignetteColor.copy(alpha = radialVignetteColor.alpha * 0.35f),
                    1f to Color.Transparent,
                    center = Offset(w * 0.50f, h * 0.22f),
                    radius = glowR
                ),
                radius = glowR,
                center = Offset(w * 0.50f, h * 0.22f)
            )
        }

        orderedBuffer.clear()
        for (i in 0 until activeParticleCap) {
            orderedBuffer.add(particles[i])
        }
        orderedBuffer.sortBy { it.t }

        val touch = activeLocalTouch
        val maxAlpha = if (isDark) 0.90f else 0.58f

        for (i in 0 until orderedBuffer.size) {
            val p = orderedBuffer[i]
            val q = vanishingPosition(p, w, h)
            val parallaxX = if (touch != null && !reducedMotion) (touch.x - w * 0.5f) * p.t * 0.06f else 0f
            val parallaxY = if (touch != null && !reducedMotion) (touch.y - h * 0.5f) * p.t * 0.04f else 0f
            val drawX = q.x + parallaxX + p.ox
            val drawY = q.y + parallaxY + p.oy

            val scaleVal = 0.22f + p.t * 0.95f
            val fadeIn = min(1f, p.t * 5f)
            val fadeOut = 1f - max(0f, (p.t - 0.82f) / 0.18f)
            val alpha = (fadeIn * fadeOut * maxAlpha).coerceIn(0f, 1f)
            if (alpha <= 0.015f) continue

            drawVanishingMedicineShape(
                p = p,
                x = drawX,
                y = drawY,
                scaleVal = scaleVal,
                alpha = alpha,
                isDark = isDark,
                lowQuality = effectiveLowQuality,
                reusablePath = reusablePillPath
            )
        }
    }
}

private fun DrawScope.drawVanishingMedicineShape(
    p: VanishingMedicineParticle,
    x: Float,
    y: Float,
    scaleVal: Float,
    alpha: Float,
    isDark: Boolean,
    lowQuality: Boolean,
    reusablePath: Path
) {
    val deg = p.rotRad * 180f / PI.toFloat()
    rotate(degrees = deg, pivot = Offset(x, y)) {
        scale(scaleX = scaleVal, scaleY = scaleVal, pivot = Offset(x, y)) {
            when (p.kind) {
                0 -> {
                    // Two-tone 3D capsule (40dp x 16dp)
                    val wPx = 40.dp.toPx()
                    val hPx = 16.dp.toPx()
                    val left = x - wPx * 0.5f
                    val top = y - hPx * 0.5f
                    val rad = hPx * 0.5f

                    reusablePath.reset()
                    reusablePath.addRoundRect(
                        RoundRect(
                            left = left,
                            top = top,
                            right = left + wPx,
                            bottom = top + hPx,
                            cornerRadius = CornerRadius(rad, rad)
                        )
                    )
                    clipPath(reusablePath) {
                        drawRect(
                            color = p.colors.first.copy(alpha = alpha),
                            topLeft = Offset(left, top),
                            size = Size(wPx * 0.5f, hPx)
                        )
                        drawRect(
                            color = p.colors.second.copy(alpha = alpha),
                            topLeft = Offset(x, top),
                            size = Size(wPx * 0.5f, hPx)
                        )
                        if (!lowQuality) {
                            drawRect(
                                color = Color.White.copy(alpha = alpha * 0.35f),
                                topLeft = Offset(left + 4.dp.toPx(), top + 2.5.dp.toPx()),
                                size = Size(wPx - 8.dp.toPx(), 3.dp.toPx())
                            )
                            drawRect(
                                color = Color(0xFF000014).copy(alpha = alpha * 0.18f),
                                topLeft = Offset(left, y + hPx * 0.5f - 4.dp.toPx()),
                                size = Size(wPx, 4.dp.toPx())
                            )
                        }
                    }
                    drawRoundRect(
                        color = if (isDark) Color.White.copy(alpha = alpha * 0.40f) else Color(0xFF1E3A5F).copy(alpha = alpha * 0.28f),
                        topLeft = Offset(left, top),
                        size = Size(wPx, hPx),
                        cornerRadius = CornerRadius(rad, rad),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                1 -> {
                    // Scored round tablet (11dp radius)
                    val r = 11.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to Color.White.copy(alpha = alpha),
                            1f to Color(0xFFB9CFEE).copy(alpha = alpha),
                            center = Offset(x - r * 0.35f, y - r * 0.35f),
                            radius = r * 1.25f
                        ),
                        radius = r,
                        center = Offset(x, y)
                    )
                    drawLine(
                        color = Color(0xFF3C5A8C).copy(alpha = alpha * 0.50f),
                        start = Offset(x - r * 0.7f, y),
                        end = Offset(x + r * 0.7f, y),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                else -> {
                    // Glossy 3D spherical pill (8dp radius)
                    val r = 8.dp.toPx()
                    val edgeColor = if (isDark) Color(0xFF0A1A33) else Color(0xFF1D4E89)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to Color.White.copy(alpha = alpha),
                            0.35f to p.colors.first.copy(alpha = alpha),
                            1.0f to edgeColor.copy(alpha = alpha * 0.90f),
                            center = Offset(x - r * 0.35f, y - r * 0.35f),
                            radius = r * 1.25f
                        ),
                        radius = r,
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}

/**
 * Applies subtle 3D perspective tilt (±6° X / ±8° Y, 800dp cameraDistance) toward the active finger.
 */
fun Modifier.dawakCardFingerTilt(
    windowTouch: Offset?,
    reducedMotion: Boolean
): Modifier = composed {
    var boundsInWin by remember { mutableStateOf<Rect?>(null) }

    val (targetRotX, targetRotY) = remember(windowTouch, boundsInWin, reducedMotion) {
        val touch = windowTouch
        val b = boundsInWin
        if (touch == null || b == null || b.width <= 1f || b.height <= 1f || reducedMotion) {
            0f to 0f
        } else {
            val px = (touch.x - b.left) / b.width
            val py = (touch.y - b.top) / b.height
            if (px in -0.4f..1.4f && py in -1.0f..2.0f) {
                val cx = px.coerceIn(0f, 1f)
                val cy = py.coerceIn(0f, 1f)
                ((0.5f - cy) * 6f) to ((cx - 0.5f) * 8f)
            } else {
                0f to 0f
            }
        }
    }

    val rotX by animateFloatAsState(
        targetValue = targetRotX,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.85f),
        label = "card_tilt_x"
    )
    val rotY by animateFloatAsState(
        targetValue = targetRotY,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.85f),
        label = "card_tilt_y"
    )

    this
        .onGloballyPositioned { coords ->
            boundsInWin = coords.boundsInWindow()
        }
        .graphicsLayer {
            rotationX = rotX
            rotationY = rotY
            cameraDistance = 800f * density
        }
}
