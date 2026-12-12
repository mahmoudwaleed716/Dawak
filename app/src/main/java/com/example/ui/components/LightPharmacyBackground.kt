package com.example.ui.components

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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.example.ui.perf.DawakPerformanceManager
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private enum class LightObjType { CAPSULE, TABLET, CAPLET, BLISTER, BOTTLE }

private data class LightFloatingObj(
    val id: Int,
    var x: Float, // 0..1
    var y: Float, // 0..1
    val type: LightObjType,
    val size: Float,
    val speedX: Float,
    val speedY: Float,
    val rotSpeed: Float,
    val baseColor: Color,
    val secondaryColor: Color,
    val depthLayer: Int // 1 (far), 2 (mid), 3 (near)
)

@Composable
fun LightPharmacyBackground(
    enabled: Boolean = true,
    interactionState: BackgroundInteractionState? = null
) {
    val perfTier = DawakPerformanceManager.currentTier
    val isPaused = !enabled || DawakPerformanceManager.shouldPauseBackgroundAnimations
    val objectCount = DawakPerformanceManager.pillCountForTier(perfTier)

    // Single draw-phase clock (never causes per-frame composition recomposition)
    val timeAnimState = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPaused, perfTier) {
        if (isPaused) return@LaunchedEffect
        var lastTickNs = 0L
        while (true) {
            withFrameNanos { nowNs ->
                val isDirectTouch = interactionState?.isTouching == true
                val targetIntervalNs = DawakPerformanceManager.frameIntervalNanos(
                    tier = perfTier,
                    isDirectTouchActive = isDirectTouch
                )
                if (lastTickNs != 0L && (nowNs - lastTickNs) < targetIntervalNs) {
                    return@withFrameNanos
                }
                val dtSec = if (lastTickNs == 0L) 0.033f else ((nowNs - lastTickNs) / 1_000_000_000f).coerceIn(0.005f, 0.08f)
                lastTickNs = nowNs
                timeAnimState.floatValue = (timeAnimState.floatValue + dtSec * 10f) % 1000f
            }
        }
    }

    val objects = remember(objectCount) {
        val rand = Random(42)
        val palette = listOf(
            Color(0xFF1E6FD9), // Royal blue
            Color(0xFF4C9AFF), // Sky blue
            Color(0xFF2DBFA8), // Teal
            Color(0xFFFF8A7A), // Soft coral
            Color(0xFFFFC25A)  // Warm amber
        )
        MutableList(objectCount) { i ->
            val type = when (i % 5) {
                0 -> LightObjType.CAPSULE
                1 -> LightObjType.TABLET
                2 -> LightObjType.CAPLET
                3 -> LightObjType.BLISTER
                else -> LightObjType.BOTTLE
            }
            // Keep mostly toward edges/corners (x < 0.25 or x > 0.75, or y < 0.25 or y > 0.75)
            val edgeBias = i % 2 == 0
            val ox = if (edgeBias) {
                if (rand.nextBoolean()) rand.nextFloat() * 0.22f else 0.78f + rand.nextFloat() * 0.22f
            } else {
                rand.nextFloat()
            }
            val oy = rand.nextFloat()
            val layer = (i % 3) + 1
            val baseSize = when (layer) {
                1 -> 24f + rand.nextFloat() * 14f // Far (larger, transparent)
                2 -> 34f + rand.nextFloat() * 18f // Mid
                else -> 46f + rand.nextFloat() * 22f // Near (smaller/sharper)
            }
            LightFloatingObj(
                id = i,
                x = ox,
                y = oy,
                type = type,
                size = baseSize,
                speedX = (rand.nextFloat() - 0.5f) * 0.00004f * layer,
                speedY = (rand.nextFloat() - 0.5f) * 0.00004f * layer,
                rotSpeed = (rand.nextFloat() - 0.5f) * 0.4f,
                baseColor = palette[i % palette.size],
                secondaryColor = palette[(i + 2) % palette.size],
                depthLayer = layer
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val baseBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFF4F9FF), Color(0xFFDCEBFF))
                )
                onDrawBehind {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@onDrawBehind

                    // 1. Soft vertical gradient base (#F4F9FF to #DCEBFF)
                    drawRect(brush = baseBrush)
                    if (!enabled) return@onDrawBehind

                    // 2. Floating medicine objects (read clock strictly inside draw phase)
                    val t = timeAnimState.floatValue
                    val touchPos = interactionState?.touchOffset
                    for (i in objects.indices) {
            val obj = objects[i]
            // Drift
            var cx = (obj.x + t * obj.speedX * 10f) % 1.1f
            if (cx < -0.05f) cx += 1.1f
            var cy = (obj.y + t * obj.speedY * 10f) % 1.1f
            if (cy < -0.05f) cy += 1.1f

            val px = cx * w
            val py = cy * h

            // Touch push reaction
            var drawX = px
            var drawY = py
            if (touchPos != null) {
                val dx = drawX - touchPos.x
                val dy = drawY - touchPos.y
                val dist = hypot(dx, dy)
                if (dist < 180f && dist > 1f) {
                    val push = (180f - dist) * 0.35f
                    drawX += (dx / dist) * push
                    drawY += (dy / dist) * push
                }
            }

            val alpha = when (obj.depthLayer) {
                1 -> 0.55f // Far (larger, lighter)
                2 -> 0.68f // Mid
                else -> 0.80f // Near
            }

            val rotZ = t * obj.rotSpeed * 15f
            val rotX = sin(t * 0.02f + obj.id) * 25f
            val rotY = cos(t * 0.02f + obj.id) * 25f

            drawLightMedicineObject(
                type = obj.type,
                cx = drawX,
                cy = drawY,
                size = obj.size,
                baseColor = obj.baseColor,
                secondaryColor = obj.secondaryColor,
                alpha = alpha,
                rotZ = rotZ,
                rotX = rotX,
                rotY = rotY
            )
        }
                }
            }
    )
}

private fun DrawScope.drawLightMedicineObject(
    type: LightObjType,
    cx: Float,
    cy: Float,
    size: Float,
    baseColor: Color,
    secondaryColor: Color,
    alpha: Float,
    rotZ: Float,
    rotX: Float,
    rotY: Float
) {
    val scaleX = 0.6f + 0.4f * abs(cos(rotY * Math.PI.toFloat() / 180f))
    val scaleY = 0.6f + 0.4f * abs(cos(rotX * Math.PI.toFloat() / 180f))
    val shadowColor = Color(0xFF1E6FD9).copy(alpha = 0.22f * alpha)

    // Soft 3D blue-tinted shadow
    drawCircle(
        color = shadowColor,
        radius = size * 0.48f,
        center = Offset(cx + 3.dp.toPx(), cy + 5.dp.toPx())
    )

    rotate(degrees = rotZ, pivot = Offset(cx, cy)) {
        scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset(cx, cy)) {
            when (type) {
                LightObjType.CAPSULE -> {
                    val capW = size * 1.4f
                    val capH = size * 0.65f
                    // Left half (baseColor)
                    drawRoundRect(
                        color = baseColor.copy(alpha = alpha),
                        topLeft = Offset(cx - capW * 0.5f, cy - capH * 0.5f),
                        size = Size(capW * 0.5f, capH),
                        cornerRadius = CornerRadius(capH * 0.5f)
                    )
                    // Right half (secondaryColor or white/sky)
                    drawRoundRect(
                        color = Color.White.copy(alpha = (alpha * 1.25f).coerceAtMost(0.92f)),
                        topLeft = Offset(cx, cy - capH * 0.5f),
                        size = Size(capW * 0.5f, capH),
                        cornerRadius = CornerRadius(capH * 0.5f)
                    )
                    // Gloss highlight
                    drawCircle(
                        color = Color.White.copy(alpha = 0.7f * alpha),
                        radius = size * 0.12f,
                        center = Offset(cx - capW * 0.22f, cy - capH * 0.18f)
                    )
                }
                LightObjType.TABLET -> {
                    val rad = size * 0.45f
                    drawCircle(
                        color = baseColor.copy(alpha = alpha),
                        radius = rad,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.5f * alpha),
                        radius = rad * 0.88f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5f)
                    )
                    // Score line
                    drawLine(
                        color = Color(0xFF0F2540).copy(alpha = 0.45f * alpha),
                        start = Offset(cx - rad * 0.5f, cy),
                        end = Offset(cx + rad * 0.5f, cy),
                        strokeWidth = 1.8f
                    )
                }
                LightObjType.CAPLET -> {
                    val capW = size * 1.2f
                    val capH = size * 0.55f
                    drawRoundRect(
                        color = secondaryColor.copy(alpha = alpha),
                        topLeft = Offset(cx - capW * 0.5f, cy - capH * 0.5f),
                        size = Size(capW, capH),
                        cornerRadius = CornerRadius(capH * 0.5f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.6f * alpha),
                        start = Offset(cx - capW * 0.3f, cy - capH * 0.2f),
                        end = Offset(cx + capW * 0.3f, cy - capH * 0.2f),
                        strokeWidth = 2f,
                        cap = StrokeCap.Round
                    )
                }
                LightObjType.BLISTER -> {
                    drawRoundRect(
                        color = baseColor.copy(alpha = alpha * 0.5f),
                        topLeft = Offset(cx - size * 0.5f, cy - size * 0.35f),
                        size = Size(size, size * 0.7f),
                        cornerRadius = CornerRadius(size * 0.15f),
                        style = Stroke(width = 1.5f)
                    )
                    drawCircle(color = baseColor.copy(alpha = alpha), radius = size * 0.18f, center = Offset(cx - size * 0.22f, cy))
                    drawCircle(color = baseColor.copy(alpha = alpha), radius = size * 0.18f, center = Offset(cx + size * 0.22f, cy))
                }
                LightObjType.BOTTLE -> {
                    drawRoundRect(
                        color = baseColor.copy(alpha = alpha * 0.7f),
                        topLeft = Offset(cx - size * 0.25f, cy - size * 0.35f),
                        size = Size(size * 0.5f, size * 0.7f),
                        cornerRadius = CornerRadius(size * 0.1f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = (alpha * 1.3f).coerceAtMost(0.9f)),
                        topLeft = Offset(cx - size * 0.15f, cy - size * 0.48f),
                        size = Size(size * 0.3f, size * 0.15f),
                        cornerRadius = CornerRadius(size * 0.05f)
                    )
                }
            }
        }
    }
}
