package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class EcgSparkRing(
    val colX: Float,
    var ageSec: Float = 0f
)

private fun gaussianPulse(x: Float, center: Float, width: Float, amp: Float): Float {
    val d = x - center
    return amp * exp(-(d * d) / (2f * width * width))
}

private fun cardiacWaveform(phase: Float): Float {
    return gaussianPulse(phase, 0.15f, 0.035f, 0.14f) +
        gaussianPulse(phase, 0.27f, 0.012f, -0.14f) +
        gaussianPulse(phase, 0.30f, 0.010f, 1.00f) +
        gaussianPulse(phase, 0.33f, 0.014f, -0.26f) +
        gaussianPulse(phase, 0.55f, 0.050f, 0.24f)
}

/**
 * Interactive 3-depth-layer 4D Holographic ECG canvas.
 * - Sweeps left-to-right (~3.4s cycle) with P-QRS-T cardiac waveform, glowing gold/white head,
 *   fading tail, and expanding R-peak gold ring pulses.
 * - Perspective cyan/teal horizon grid underneath.
 * - Passive finger touch shifts depth layers in parallax and ramps BPM toward ~90;
 *   tap/press injects an extra R-spike at the tapped X column and raises BPM toward ~108.
 * - Pauses frame loop when lifecycle is not resumed and respects reducedMotion & lowQuality tiers.
 */
@Composable
fun HolographicEcgCanvas(
    reducedMotion: Boolean,
    lowQuality: Boolean = false,
    onBpmChange: (Int) -> Unit,
    onEcgTouchParallax: (Offset?) -> Unit = {},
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

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var isTouching by remember { mutableStateOf(false) }
    var isPressing by remember { mutableStateOf(false) }
    var touchNorm by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    var pendingSpikeX by remember { mutableStateOf<Float?>(null) }

    val colsCount = remember(canvasSize.width) {
        val w = canvasSize.width.coerceAtLeast(300)
        // Roughly ~130-160 columns across phone width for crisp segmented fading
        (w / 6).coerceIn(72, 160)
    }

    val waveBuffer = remember(colsCount) {
        FloatArray(colsCount) { idx ->
            if (reducedMotion) {
                val ph = ((idx.toFloat() / colsCount) * 2.2f) % 1f
                cardiacWaveform(ph)
            } else {
                0f
            }
        }
    }

    var headPos by remember(colsCount) { mutableFloatStateOf(if (reducedMotion) colsCount * 0.72f else 0f) }
    var cardiacPhase by remember { mutableFloatStateOf(0f) }
    var prevPhase by remember { mutableFloatStateOf(0f) }
    var currentBpm by remember { mutableFloatStateOf(72f) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableIntStateOf(0) }
    val sparks = remember { mutableStateListOf<EcgSparkRing>() }

    fun injectSpike(col: Int, amp: Float) {
        for (d in -6..6) {
            val i = col + d
            if (i in waveBuffer.indices) {
                waveBuffer[i] += amp * exp(-(d * d).toFloat() / 10f)
            }
        }
    }

    LaunchedEffect(reducedMotion, isResumed, colsCount) {
        if (reducedMotion) {
            onBpmChange(72)
            return@LaunchedEffect
        }
        if (!isResumed) return@LaunchedEffect

        var lastNs = System.nanoTime()
        var lastBpmEmitMs = 0L

        while (true) {
            withFrameNanos { nowNs ->
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNs = nowNs
                elapsedSec += dt

                val targetBpm = when {
                    isPressing -> 108f
                    isTouching -> 90f
                    else -> 72f
                }
                currentBpm += (targetBpm - currentBpm) * min(1f, dt * 1.6f)

                val sweepSec = 3.4f
                val colsPerSec = colsCount.toFloat() / sweepSec
                var remainingSteps = colsPerSec * dt
                val dPhasePerStep = (currentBpm / 60f) * (sweepSec / colsCount.toFloat())

                while (remainingSteps > 0f) {
                    val step = min(1f, remainingSteps)
                    headPos = (headPos + step) % colsCount.toFloat()
                    cardiacPhase += dPhasePerStep * step
                    if (cardiacPhase >= 1f) cardiacPhase -= 1f

                    val colIdx = floor(headPos).toInt().coerceIn(0, colsCount - 1)
                    val jitter = (Random.nextFloat() - 0.5f) * 0.012f
                    waveBuffer[colIdx] = cardiacWaveform(cardiacPhase) + jitter

                    if (prevPhase < 0.30f && cardiacPhase >= 0.30f && !lowQuality) {
                        sparks.add(EcgSparkRing(colX = headPos, ageSec = 0f))
                    }
                    prevPhase = cardiacPhase
                    remainingSteps -= step
                }

                val spikeX = pendingSpikeX
                if (spikeX != null && canvasSize.width > 0) {
                    val col = floor((spikeX / canvasSize.width.toFloat()) * colsCount).toInt()
                    injectSpike(col, 1.15f)
                    if (!lowQuality) {
                        sparks.add(EcgSparkRing(colX = col.toFloat().coerceIn(0f, colsCount - 1f), ageSec = 0f))
                    }
                    pendingSpikeX = null
                }

                for (k in sparks.indices.reversed()) {
                    val sk = sparks[k]
                    sk.ageSec += dt
                    if (sk.ageSec > 0.70f) {
                        sparks.removeAt(k)
                    }
                }

                val nowMs = nowNs / 1_000_000L
                if (nowMs - lastBpmEmitMs > 220L) {
                    val displayed = (currentBpm + sin(elapsedSec * 1.1f) * 1.4f).roundToInt()
                    onBpmChange(displayed)
                    lastBpmEmitMs = nowMs
                }

                frameTick++
            }
        }
    }

    val gridColor = if (isDark) Color(0x292DD4BF) else Color(0x280D9488)
    val tealColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    val blueColor = if (isDark) Color(0xFF6EA8FF) else Color(0xFF1D6FD9)
    val frontCoreColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF0F2540)
    val goldColor = if (isDark) Color(0xFFE6C170) else Color(0xFF8F5E00)

    val lowLayers = remember { intArrayOf(0) }
    val fullLayers = remember { intArrayOf(2, 1, 0) }
    val frontPassesFull = remember(isDark) {
        listOf(
            Triple(-1.6f, blueColor, if (isDark) 0.70f else 0.52f),
            Triple(1.6f, tealColor, if (isDark) 0.70f else 0.52f),
            Triple(0f, frontCoreColor, if (isDark) 1.0f else 0.96f)
        )
    }
    val frontPassSingle = remember(frontCoreColor) { listOf(Triple(0f, frontCoreColor, 1.0f)) }
    val midPass = remember(blueColor) { listOf(Triple(0f, blueColor, 0.50f)) }
    val backPass = remember(tealColor) { listOf(Triple(0f, tealColor, 0.30f)) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .pointerInput(reducedMotion) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val active = event.changes.firstOrNull { it.pressed }
                        if (active != null && canvasSize.width > 0 && canvasSize.height > 0) {
                            val nx = (active.position.x / canvasSize.width.toFloat()).coerceIn(0f, 1f)
                            val ny = (active.position.y / canvasSize.height.toFloat()).coerceIn(0f, 1f)
                            if (!isPressing) {
                                pendingSpikeX = active.position.x
                            }
                            isPressing = true
                            isTouching = true
                            touchNorm = Offset(nx, ny)
                            onEcgTouchParallax(touchNorm)
                        } else {
                            if (isPressing || isTouching) {
                                isPressing = false
                                isTouching = false
                                onEcgTouchParallax(null)
                            }
                        }
                    }
                }
            }
            .testTag("services_ecg_canvas")
    ) {
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        val ew = size.width
        val eh = size.height
        if (ew <= 1f || eh <= 1f) return@Canvas

        val px = if (isTouching && !reducedMotion) touchNorm.x - 0.5f else 0f
        val py = if (isTouching && !reducedMotion) touchNorm.y - 0.5f else 0f
        val base = eh * 0.62f
        val amp = eh * 0.42f

        // 1) Perspective horizon grid
        val hz = eh * 0.34f
        val vx = ew * 0.5f + px * 20.dp.toPx()
        val gridStroke = 1.dp.toPx()
        for (g in 0..6) {
            val yy = hz + (g / 6f).pow(1.7f) * (eh - hz)
            drawLine(
                color = gridColor,
                start = Offset(0f, yy),
                end = Offset(ew, yy),
                strokeWidth = gridStroke
            )
        }
        for (v in -8..8) {
            drawLine(
                color = gridColor,
                start = Offset(vx + v * 6.dp.toPx(), hz),
                end = Offset(vx + v * (ew / 10f), eh),
                strokeWidth = gridStroke
            )
        }

        // 2) 3 Depth layers (or single crisp front layer in low-quality / static mode)
        val layerIds = if (lowQuality) lowLayers else fullLayers
        val parallaxUnitX = 12.dp.toPx()
        val parallaxUnitY = 6.dp.toPx()
        val zLiftPx = 6.dp.toPx()

        for (zIdx in layerIds.indices) {
            val z = layerIds[zIdx]
            val scaleVal = when (z) {
                2 -> 0.78f
                1 -> 0.90f
                else -> 1.00f
            }
            val strokeWidthPx = when (z) {
                2 -> 1.0.dp.toPx()
                1 -> 1.2.dp.toPx()
                else -> 1.8.dp.toPx()
            }
            val offX = px * (z * -parallaxUnitX)
            val offY = py * (z * -parallaxUnitY) - z * zLiftPx
            val b2 = base + offY

            val passes = when {
                z == 0 && !lowQuality -> frontPassesFull
                z == 0 -> frontPassSingle
                z == 1 -> midPass
                else -> backPass
            }

            for (pIdx in passes.indices) {
                val (shiftDp, passColor, passAlpha) = passes[pIdx]
                val xShift = shiftDp.dp.toPx()
                for (c in 1 until colsCount) {
                    val fa = if (reducedMotion) {
                        0.92f
                    } else {
                        val dist = (headPos - c + colsCount) % colsCount
                        if (dist < 1.5f) continue
                        max(0f, 1f - dist / (colsCount * 0.78f))
                    }
                    if (fa <= 0.02f) continue

                    val segAlpha = (fa * passAlpha).coerceIn(0f, 1f)
                    val x0 = ((c - 1).toFloat() / colsCount) * ew + offX + xShift
                    val x1 = (c.toFloat() / colsCount) * ew + offX + xShift
                    val y0 = b2 - waveBuffer[c - 1] * amp * scaleVal
                    val y1 = b2 - waveBuffer[c] * amp * scaleVal

                    drawLine(
                        color = passColor.copy(alpha = segAlpha),
                        start = Offset(x0, y0),
                        end = Offset(x1, y1),
                        strokeWidth = strokeWidthPx,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        if (!reducedMotion) {
            // 3) Glowing radial head
            val headIdx = floor(headPos).toInt().coerceIn(0, colsCount - 1)
            val hx = (headPos / colsCount.toFloat()) * ew
            val hy = base - waveBuffer[headIdx] * amp
            if (!lowQuality) {
                val glowRadius = 16.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to (if (isDark) Color.White.copy(alpha = 0.95f) else frontCoreColor.copy(alpha = 0.85f)),
                        0.30f to goldColor.copy(alpha = 0.70f),
                        1.0f to Color.Transparent,
                        center = Offset(hx, hy),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(hx, hy)
                )
            } else {
                drawCircle(
                    color = goldColor,
                    radius = 4.dp.toPx(),
                    center = Offset(hx, hy)
                )
            }

            // 4) Expanding gold R-peak ring pulses
            for (k in sparks.indices) {
                val sk = sparks[k]
                val sIdx = floor(sk.colX).toInt().coerceIn(0, colsCount - 1)
                val sx = (sk.colX / colsCount.toFloat()) * ew
                val sy = base - waveBuffer[sIdx] * amp
                val ringRad = 4.dp.toPx() + sk.ageSec * 46.dp.toPx()
                val ringAlpha = ((1f - sk.ageSec / 0.70f) * 0.60f).coerceIn(0f, 1f)
                drawCircle(
                    color = goldColor.copy(alpha = ringAlpha),
                    radius = ringRad,
                    center = Offset(sx, sy),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                )
            }
        }
    }
}
