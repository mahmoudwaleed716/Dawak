package com.example.ui.screens

import android.app.ActivityManager
import android.content.Context
import android.graphics.Matrix
import android.graphics.SweepGradient as AndroidSweepGradient
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.rememberPrefersReducedMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Stable
object WomenV2Colors {
    val Rose = Color(0xFFFF8FB5)
    val Orchid = Color(0xFFC39BFF)
    val Peach = Color(0xFFFFC9A3)
    val Pearl = Color(0xFFFFE3C2)

    val DarkText = Color(0xFFF7F0FF)
    val DarkMuted = Color(0xFFB9B0D6)
    val DarkBgTop = Color(0xFF120A2E)
    val DarkBgMid = Color(0xFF0A0F2C)
    val DarkBgBottom = Color(0xFF050A20)

    val LightText = Color(0xFF3B1D4F)
    val LightMuted = Color(0xFF7A6693)
    val LightBgTop = Color(0xFFFFF5F9)
    val LightBgMid = Color(0xFFF5EDFF)
    val LightBgBottom = Color(0xFFECE6FF)

    val LightLinkRose = Color(0xFFB0306A)
    val LightChipText = Color(0xFF8A2D5E)
    val DarkCycleLink = Color(0xFFFFB3CC)
    val DarkOvulationLink = Color(0xFFD9C2FF)
    val DarkPregnancyLink = Color(0xFFFFD2B0)

    val HeartBadgeTop = Color(0xFFFF8FB5)
    val HeartBadgeBottom = Color(0xFFE0527A)

    val ActiveRoseIndicator = Color(0xFFFF6B8B)
    val ActiveRoseDarkBottom = Color(0xFFE0405F)
    val NavUnselectedDark = Color(0xFF9AA8D0)
    val NavUnselectedLight = Color(0xFF8A7AA3)
    val NavSelectedTextDark = Color(0xFFFFE3EA)

    val ParticlePaletteDark = listOf(
        Color(0xFFFF8FB5),
        Color(0xFFC39BFF),
        Color(0xFFFFC9A3),
        Color(0xFFFFE3C2),
        Color(0xFFFFC1D8)
    )

    val ParticlePaletteLight = listOf(
        Color(0xFFEE5F94),
        Color(0xFFA97BFF),
        Color(0xFFFF9F6B),
        Color(0xFFE58FB8),
        Color(0xFFC9A2FF)
    )
}

enum class WomenV2NavTab {
    WOMEN,
    PROFILE,
    TRACKING,
    REFILLS,
    MEDICATIONS,
    WATER
}

@Composable
fun WomenHealthV2BackgroundSurface(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val bgColors = if (isDark) {
            listOf(
                0f to WomenV2Colors.DarkBgTop,
                0.55f to WomenV2Colors.DarkBgMid,
                1f to WomenV2Colors.DarkBgBottom
            )
        } else {
            listOf(
                0f to WomenV2Colors.LightBgTop,
                0.55f to WomenV2Colors.LightBgMid,
                1f to WomenV2Colors.LightBgBottom
            )
        }
        drawRect(
            brush = Brush.verticalGradient(colorStops = bgColors.toTypedArray())
        )

        val topRightCenter = Offset(size.width * 0.85f, 0f)
        val topRightRadius = max(size.width * 0.90f, size.height * 0.46f)
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to if (isDark) Color(0x52C39BFF) else Color(0x99FFA8C8),
                    0.62f to Color.Transparent,
                    1f to Color.Transparent
                ),
                center = topRightCenter,
                radius = topRightRadius
            )
        )

        val midLeftCenter = Offset(0f, size.height * 0.45f)
        val midLeftRadius = max(size.width * 0.70f, size.height * 0.40f)
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to if (isDark) Color(0x2EFF8FB5) else Color(0x61C39BFF),
                    0.62f to Color.Transparent,
                    1f to Color.Transparent
                ),
                center = midLeftCenter,
                radius = midLeftRadius
            )
        )

        val bottomRightCenter = Offset(size.width, size.height * 0.90f)
        val bottomRightRadius = max(size.width * 0.70f, size.height * 0.40f)
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to if (isDark) Color(0x1AFFC9A3) else Color(0x59FFC9A3),
                    0.62f to Color.Transparent,
                    1f to Color.Transparent
                ),
                center = bottomRightCenter,
                radius = bottomRightRadius
            )
        )
    }
}

private enum class ParticleGlyphType {
    CAPSULE,
    TABLET,
    FLOWER,
    HEART,
    VENUS,
    DROP,
    BUTTERFLY,
    SPARK
}

private class FloatingParticleState(
    var type: ParticleGlyphType,
    var x: Float,
    var y: Float,
    var z: Float,
    var sizePx: Float,
    var colorIndex: Int,
    var color2Index: Int,
    var rot: Float,
    var vr: Float,
    var vx: Float,
    var vy: Float,
    var phase: Float,
    var sway: Float,
    var ox: Float = 0f,
    var oy: Float = 0f,
    var drawX: Float = x,
    var drawY: Float = y,
    var life: Float = 1f
)

private class TapRippleState(
    val x: Float,
    val y: Float,
    val startNanos: Long
)

@Stable
class WomenParticlesTouchController {
    internal var pointerX by mutableFloatStateOf(-9999f)
    internal var pointerY by mutableFloatStateOf(-9999f)
    internal val pendingBursts = mutableStateListOf<Offset>()

    fun updatePointer(x: Float, y: Float) {
        pointerX = x
        pointerY = y
    }

    fun clearPointer() {
        pointerX = -9999f
        pointerY = -9999f
    }

    fun triggerBurstAt(x: Float, y: Float) {
        pointerX = x
        pointerY = y
        pendingBursts.add(Offset(x, y))
    }
}

@Composable
fun rememberWomenParticlesTouchController(): WomenParticlesTouchController =
    remember { WomenParticlesTouchController() }

private fun isWeakDevice(context: Context): Boolean {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    if (am?.isLowRamDevice == true) return true
    val maxHeapMb = Runtime.getRuntime().maxMemory() / (1024L * 1024L)
    return maxHeapMb in 1..128
}

@Composable
fun WomenHealthParticlesCanvas(
    isDark: Boolean,
    controller: WomenParticlesTouchController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = rememberPrefersReducedMotion()
    val particleCount = remember(context) { if (isWeakDevice(context)) 24 else 40 }
    val palette = if (isDark) WomenV2Colors.ParticlePaletteDark else WomenV2Colors.ParticlePaletteLight

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val particles = remember(particleCount) { mutableListOf<FloatingParticleState>() }
    val bursts = remember { mutableListOf<FloatingParticleState>() }
    val ripples = remember { mutableListOf<TapRippleState>() }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var frameCounter by remember { mutableLongStateOf(0L) }

    val cycleTypes = remember {
        listOf(
            ParticleGlyphType.CAPSULE,
            ParticleGlyphType.BUTTERFLY,
            ParticleGlyphType.TABLET,
            ParticleGlyphType.FLOWER,
            ParticleGlyphType.FLOWER,
            ParticleGlyphType.HEART,
            ParticleGlyphType.BUTTERFLY,
            ParticleGlyphType.VENUS,
            ParticleGlyphType.DROP,
            ParticleGlyphType.SPARK,
            ParticleGlyphType.FLOWER,
            ParticleGlyphType.SPARK
        )
    }

    val minSizePx = with(density) { 14.dp.toPx() }
    val maxSizePx = with(density) { 26.dp.toPx() }
    val burstMinPx = with(density) { 14.dp.toPx() }
    val burstMaxPx = with(density) { 22.dp.toPx() }
    val marginPx = with(density) { 40.dp.toPx() }
    val pushRadiusPx = with(density) { 120.dp.toPx() }
    val parallaxMaxPx = with(density) { 28.dp.toPx() }
    val pxScale = density.density.coerceAtLeast(1f)

    fun seedIfNeeded(width: Float, height: Float) {
        if (width <= 0f || height <= 0f || particles.isNotEmpty()) return
        val rng = Random(4279)
        for (i in 0 until particleCount) {
            val z = 0.45f + rng.nextFloat() * 0.75f
            val s = minSizePx + rng.nextFloat() * (maxSizePx - minSizePx)
            val vx = (-0.08f + rng.nextFloat() * 0.16f) * pxScale
            val vy = -(0.10f + rng.nextFloat() * 0.28f) * z * pxScale
            particles.add(
                FloatingParticleState(
                    type = cycleTypes[i % cycleTypes.size],
                    x = rng.nextFloat() * width,
                    y = rng.nextFloat() * height,
                    z = z,
                    sizePx = s,
                    colorIndex = rng.nextInt(5),
                    color2Index = rng.nextInt(5),
                    rot = rng.nextFloat() * (2f * PI.toFloat()),
                    vr = -0.012f + rng.nextFloat() * 0.024f,
                    vx = vx,
                    vy = vy,
                    phase = rng.nextFloat() * (2f * PI.toFloat()),
                    sway = 0.5f + rng.nextFloat() * 0.9f
                )
            )
        }
        particles.sortBy { it.z }
        particles.forEach { p ->
            p.drawX = p.x
            p.drawY = p.y
        }
    }

    fun consumePendingBursts(nowNanos: Long) {
        if (controller.pendingBursts.isEmpty()) return
        val burstPool = arrayOf(
            ParticleGlyphType.FLOWER,
            ParticleGlyphType.HEART,
            ParticleGlyphType.SPARK,
            ParticleGlyphType.DROP
        )
        val items = controller.pendingBursts.toList()
        controller.pendingBursts.clear()
        items.forEach { tap ->
            ripples.add(TapRippleState(tap.x, tap.y, nowNanos))
            for (i in 0 until 12) {
                val angle = Random.nextFloat() * (2f * PI.toFloat())
                val speed = (1.5f + Random.nextFloat() * 2.7f) * pxScale
                val b = FloatingParticleState(
                    type = burstPool[i % burstPool.size],
                    x = tap.x,
                    y = tap.y,
                    z = 0.8f + Random.nextFloat() * 0.4f,
                    sizePx = burstMinPx + Random.nextFloat() * (burstMaxPx - burstMinPx),
                    colorIndex = i % 3,
                    color2Index = (i + 1) % 3,
                    rot = Random.nextFloat() * (2f * PI.toFloat()),
                    vr = -0.10f + Random.nextFloat() * 0.20f,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 1.5f * pxScale,
                    phase = 0f,
                    sway = 1f,
                    life = 1f
                )
                b.drawX = tap.x
                b.drawY = tap.y
                bursts.add(b)
            }
        }
    }

    val perfTier = com.example.ui.perf.DawakPerformanceManager.currentTier
    val isGlobalPaused = com.example.ui.perf.DawakPerformanceManager.shouldPauseBackgroundAnimations

    LaunchedEffect(canvasSize, reducedMotion, isGlobalPaused, perfTier) {
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        if (w <= 0f || h <= 0f) return@LaunchedEffect
        seedIfNeeded(w, h)
        if (reducedMotion || isGlobalPaused) {
            particles.forEach {
                it.drawX = it.x
                it.drawY = it.y
            }
            frameCounter++
            return@LaunchedEffect
        }
        var lastTickNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                val isDirectTouch = controller.pointerX > -900f
                val targetIntervalNs = com.example.ui.perf.DawakPerformanceManager.frameIntervalNanos(
                    tier = perfTier,
                    isDirectTouchActive = isDirectTouch
                )
                if (lastTickNanos != 0L && (nowNanos - lastTickNanos) < targetIntervalNs) {
                    return@withFrameNanos
                }
                val dtScale = if (lastTickNanos == 0L) {
                    2f
                } else {
                    (((nowNanos - lastTickNanos) / 1_000_000f) / 16.6667f).coerceIn(0.4f, 3.0f)
                }
                lastTickNanos = nowNanos
                elapsedSec += 0.016f * dtScale

                consumePendingBursts(nowNanos)

                val px = controller.pointerX
                val py = controller.pointerY
                val hasPointer = px > -900f
                val cx = if (hasPointer) (px - w / 2f) / w else 0f
                val cy = if (hasPointer) (py - h / 2f) / h else 0f

                for (p in particles) {
                    p.x += (p.vx + sin(elapsedSec * p.sway + p.phase) * 0.25f * pxScale) * dtScale
                    p.y += p.vy * dtScale
                    p.rot += p.vr * dtScale

                    if (p.y < -marginPx) {
                        p.y = h + marginPx
                        p.x = Random.nextFloat() * w
                    }
                    if (p.x < -marginPx) p.x = w + marginPx
                    if (p.x > w + marginPx) p.x = -marginPx

                    if (hasPointer) {
                        val dx = p.x + p.ox - px
                        val dy = p.y + p.oy - py
                        val dist = hypot(dx, dy)
                        if (dist < pushRadiusPx && dist > 0.1f) {
                            val push = ((pushRadiusPx - dist) / pushRadiusPx) * 3.2f * pxScale * dtScale
                            p.ox += (dx / dist) * push
                            p.oy += (dy / dist) * push
                            p.vr += (if (dx > 0f) 1f else -1f) * 0.0015f * dtScale
                        }
                    }

                    p.ox *= 0.94f
                    p.oy *= 0.94f
                    p.vr *= 0.995f

                    p.drawX = p.x + p.ox - (if (hasPointer) cx * parallaxMaxPx * p.z else 0f)
                    p.drawY = p.y + p.oy - (if (hasPointer) cy * parallaxMaxPx * p.z else 0f)
                }

                var idx = bursts.size - 1
                while (idx >= 0) {
                    val b = bursts[idx]
                    b.x += b.vx * dtScale
                    b.y += b.vy * dtScale
                    b.vy += 0.06f * pxScale * dtScale
                    b.life -= 0.018f * dtScale
                    b.rot += b.vr * dtScale
                    b.drawX = b.x
                    b.drawY = b.y
                    if (b.life <= 0f) {
                        bursts.removeAt(idx)
                    }
                    idx--
                }

                ripples.removeAll { (nowNanos - it.startNanos) > 820_000_000L }
                frameCounter++
            }
        }
    }

    val reusablePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
    ) {
        // Trigger frame read
        val tick = frameCounter
        val nowNanos = System.nanoTime()
        if (tick < 0L) return@Canvas

        for (p in particles) {
            val zNorm = min(p.z, 1.1f) / 1.1f
            val alpha = if (isDark) 0.28f + 0.50f * zNorm else 0.50f + 0.45f * zNorm
            drawParticleGlyph(
                p = p,
                c1 = palette[p.colorIndex % palette.size],
                c2 = palette[p.color2Index % palette.size],
                alpha = alpha,
                isDark = isDark,
                elapsedSec = elapsedSec,
                path = reusablePath
            )
        }

        for (b in bursts) {
            drawParticleGlyph(
                p = b,
                c1 = palette[b.colorIndex % palette.size],
                c2 = palette[b.color2Index % palette.size],
                alpha = b.life.coerceIn(0f, 1f),
                isDark = isDark,
                elapsedSec = elapsedSec,
                path = reusablePath
            )
        }

        val rippleColor = if (isDark) Color(0xFFFFC1D8) else Color(0xFFE0527A)
        val rippleBaseRadius = 6.dp.toPx()
        val rippleStroke = 2.dp.toPx()
        for (r in ripples) {
            val progress = ((nowNanos - r.startNanos) / 800_000_000f).coerceIn(0f, 1f)
            val eased = 1f - (1f - progress) * (1f - progress)
            val radius = rippleBaseRadius * (1f + eased * 8f)
            val alpha = 0.9f * (1f - eased)
            if (alpha > 0.01f) {
                drawCircle(
                    color = rippleColor.copy(alpha = alpha),
                    radius = radius,
                    center = Offset(r.x, r.y),
                    style = Stroke(width = rippleStroke)
                )
            }
        }
    }
}

private fun DrawScope.drawParticleGlyph(
    p: FloatingParticleState,
    c1: Color,
    c2: Color,
    alpha: Float,
    isDark: Boolean,
    elapsedSec: Float,
    path: Path
) {
    val s = p.sizePx * p.z
    val deg = p.rot * (180f / PI.toFloat())
    val strokeW = max(1.2.dp.toPx(), s * 0.09f)

    translate(left = p.drawX, top = p.drawY) {
        if (p.z > 0.95f && isDark) {
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to c1.copy(alpha = (alpha * 0.34f).coerceIn(0f, 1f)),
                        0.55f to c1.copy(alpha = (alpha * 0.12f).coerceIn(0f, 1f)),
                        1f to Color.Transparent
                    ),
                    center = Offset.Zero,
                    radius = s * 1.15f
                ),
                radius = s * 1.15f,
                center = Offset.Zero
            )
        }
        rotate(degrees = deg, pivot = Offset.Zero) {
            val main = c1.copy(alpha = alpha)
            val sec = c2.copy(alpha = alpha)
            when (p.type) {
                ParticleGlyphType.CAPSULE -> {
                    val w = s * 1.7f
                    val h = s * 0.7f
                    val r = CornerRadius(h / 2f, h / 2f)
                    path.reset()
                    path.addRoundRect(
                        RoundRect(
                            left = -w / 2f,
                            top = -h / 2f,
                            right = 0f,
                            bottom = h / 2f,
                            topLeftCornerRadius = r,
                            bottomLeftCornerRadius = r
                        )
                    )
                    drawPath(path, color = main)
                    path.reset()
                    path.addRoundRect(
                        RoundRect(
                            left = 0f,
                            top = -h / 2f,
                            right = w / 2f,
                            bottom = h / 2f,
                            topRightCornerRadius = r,
                            bottomRightCornerRadius = r
                        )
                    )
                    drawPath(path, color = sec)
                    drawRect(
                        color = Color.White.copy(alpha = alpha * 0.35f),
                        topLeft = Offset(-w / 2f + h * 0.3f, -h / 2f + 2f),
                        size = Size((w - h * 0.6f).coerceAtLeast(1f), 2.dp.toPx().coerceAtLeast(1.5f))
                    )
                }

                ParticleGlyphType.TABLET -> {
                    drawCircle(color = main, radius = s * 0.55f, center = Offset.Zero)
                    drawLine(
                        color = Color(0xFF0A1432).copy(alpha = alpha * 0.45f),
                        start = Offset(-s * 0.50f, 0f),
                        end = Offset(s * 0.50f, 0f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }

                ParticleGlyphType.FLOWER -> {
                    val petalSize = Size(s * 0.48f, s * 0.84f)
                    val petalTopLeft = Offset(-s * 0.24f, -s * 0.84f)
                    for (i in 0 until 5) {
                        rotate(degrees = i * 72f, pivot = Offset.Zero) {
                            drawOval(color = main, topLeft = petalTopLeft, size = petalSize)
                        }
                    }
                    drawCircle(
                        color = Color(0xFFFFF7D6).copy(alpha = alpha),
                        radius = s * 0.17f,
                        center = Offset.Zero
                    )
                }

                ParticleGlyphType.HEART -> {
                    val k = s * 0.05f
                    path.reset()
                    path.moveTo(0f, k * 8f)
                    path.cubicTo(-k * 14f, -k * 2f, -k * 7f, -k * 12f, 0f, -k * 4f)
                    path.cubicTo(k * 7f, -k * 12f, k * 14f, -k * 2f, 0f, k * 8f)
                    path.close()
                    drawPath(path, color = main)
                }

                ParticleGlyphType.VENUS -> {
                    drawCircle(
                        color = main,
                        radius = s * 0.30f,
                        center = Offset(0f, -s * 0.18f),
                        style = Stroke(width = strokeW)
                    )
                    drawLine(
                        color = main,
                        start = Offset(0f, s * 0.12f),
                        end = Offset(0f, s * 0.62f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = main,
                        start = Offset(-s * 0.20f, s * 0.38f),
                        end = Offset(s * 0.20f, s * 0.38f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }

                ParticleGlyphType.DROP -> {
                    path.reset()
                    path.moveTo(0f, -s * 0.55f)
                    path.cubicTo(s * 0.50f, -s * 0.05f, s * 0.42f, s * 0.50f, 0f, s * 0.50f)
                    path.cubicTo(-s * 0.42f, s * 0.50f, -s * 0.50f, -s * 0.05f, 0f, -s * 0.55f)
                    path.close()
                    drawPath(path, color = main)
                }

                ParticleGlyphType.BUTTERFLY -> {
                    val flap = 0.35f + 0.65f * abs(sin(elapsedSec * 7f + p.phase))
                    for (sg in intArrayOf(-1, 1)) {
                        scale(scaleX = sg * flap, scaleY = 1f, pivot = Offset.Zero) {
                            rotate(degrees = -28.6f, pivot = Offset(s * 0.38f, -s * 0.22f)) {
                                drawOval(
                                    color = main,
                                    topLeft = Offset(s * 0.38f - s * 0.40f, -s * 0.22f - s * 0.30f),
                                    size = Size(s * 0.80f, s * 0.60f)
                                )
                            }
                            rotate(degrees = 28.6f, pivot = Offset(s * 0.30f, s * 0.26f)) {
                                drawOval(
                                    color = sec,
                                    topLeft = Offset(s * 0.30f - s * 0.28f, s * 0.26f - s * 0.22f),
                                    size = Size(s * 0.56f, s * 0.44f)
                                )
                            }
                        }
                    }
                    drawRect(
                        color = Color(0xFFFFF7D6).copy(alpha = alpha),
                        topLeft = Offset(-s * 0.04f, -s * 0.36f),
                        size = Size(s * 0.08f, s * 0.80f)
                    )
                }

                ParticleGlyphType.SPARK -> {
                    val arm = s * 0.60f
                    path.reset()
                    path.moveTo(0f, -arm)
                    path.quadraticTo(0f, 0f, arm, 0f)
                    path.quadraticTo(0f, 0f, 0f, arm)
                    path.quadraticTo(0f, 0f, -arm, 0f)
                    path.quadraticTo(0f, 0f, 0f, -arm)
                    path.close()
                    drawPath(path, color = main)
                }
            }
        }
    }
}

@Composable
fun WomenGlassCard(
    isDark: Boolean,
    isHero: Boolean = false,
    onClick: (() -> Unit)? = null,
    onTapPoint: ((Offset) -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    var targetTiltX by remember { mutableFloatStateOf(0f) }
    var targetTiltY by remember { mutableFloatStateOf(0f) }
    var touchFracX by remember { mutableFloatStateOf(0.30f) }
    var touchFracY by remember { mutableFloatStateOf(0.20f) }
    var isTouching by remember { mutableStateOf(false) }

    val tiltX by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else targetTiltX,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "cardTiltX"
    )
    val tiltY by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else targetTiltY,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "cardTiltY"
    )

    val borderRotation = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "cardBorderSpin")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cardBorderAngle"
        )
        angle
    }

    val heroSweepPhase = if (isHero && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "heroSweepInternal")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "heroSweepInternalPhase"
        ).value
    } else {
        1f
    }

    val shape = RoundedCornerShape(26.dp)
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.55f) else Color(0xFFBE5A96).copy(alpha = 0.35f)

    val baseBrushDark = remember {
        Brush.linearGradient(
            colors = listOf(Color(0x29FF96C3), Color(0x2E825AD7))
        )
    }
    val basePlumDark = Color(0x8C180C34)
    val baseBrushLight = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xD1FFFFFF), Color(0xB3FFECF6))
        )
    }
    val heroTintDark = remember {
        Brush.linearGradient(
            colorStops = arrayOf(
                0f to Color(0x33FF8FB5),
                0.55f to Color(0x1FC39BFF),
                1f to Color(0x12FFC9A3)
            )
        )
    }
    val heroTintLight = remember {
        Brush.linearGradient(
            colorStops = arrayOf(
                0f to Color(0x4DFF8FB5),
                0.55f to Color(0x38C39BFF),
                1f to Color(0x33FFC9A3)
            )
        )
    }

    val sweepColors = remember {
        intArrayOf(
            Color(0xBFFF8FB5).toArgb(),
            Color(0xBFC39BFF).toArgb(),
            Color(0xBFFFC9A3).toArgb(),
            Color(0xBFFFE3C2).toArgb(),
            Color(0xBFFF8FB5).toArgb()
        )
    }
    val sweepMatrix = remember { Matrix() }

    val density = LocalDensity.current

    Box(
        modifier = modifier
            .onSizeChanged { cardSize = it }
            .graphicsLayer {
                rotationX = tiltX
                rotationY = tiltY
                cameraDistance = 14f * density.density
            }
            .shadow(
                elevation = if (isDark) 14.dp else 12.dp,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .pointerInput(onClick, onTapPoint) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull() ?: continue
                        val w = cardSize.width.toFloat().coerceAtLeast(1f)
                        val h = cardSize.height.toFloat().coerceAtLeast(1f)
                        val fx = (change.position.x / w).coerceIn(0f, 1f)
                        val fy = (change.position.y / h).coerceIn(0f, 1f)
                        if (change.pressed) {
                            isTouching = true
                            touchFracX = fx
                            touchFracY = fy
                            targetTiltY = (fx - 0.5f) * 14f
                            targetTiltX = (0.5f - fy) * 14f
                        } else if (isTouching) {
                            isTouching = false
                            targetTiltX = 0f
                            targetTiltY = 0f
                        }
                    }
                }
            }
            .then(
                if (onClick != null || onTapPoint != null) {
                    Modifier.pointerInput(onClick, onTapPoint) {
                        detectTapGestures(
                            onTap = { pos ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTapPoint?.invoke(pos)
                                onClick?.invoke()
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
            .drawBehind {
                if (isDark) {
                    drawRect(color = basePlumDark)
                    drawRect(brush = baseBrushDark)
                    if (isHero) drawRect(brush = heroTintDark)
                } else {
                    drawRect(brush = baseBrushLight)
                    if (isHero) drawRect(brush = heroTintLight)
                }
            }
            .drawWithContent {
                drawContent()

                // Hero soft vertical light band sweep (46dp tall every 5s)
                if (isHero && !reducedMotion && heroSweepPhase <= 0.65f) {
                    val bandH = 46.dp.toPx()
                    val bandFrac = (heroSweepPhase / 0.6f).coerceIn(0f, 1f)
                    val bandY = -bandH + bandFrac * (size.height + bandH * 1.3f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            startY = bandY,
                            endY = bandY + bandH
                        ),
                        topLeft = Offset(0f, bandY),
                        size = Size(size.width, bandH)
                    )
                }

                // Finger-following radial sheen highlight
                val sheenCenter = Offset(size.width * touchFracX, size.height * touchFracY)
                val sheenRadius = max(size.width, size.height) * 0.46f
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to Color.White.copy(alpha = if (isDark) 0.24f else 0.65f),
                            1f to Color.Transparent
                        ),
                        center = sheenCenter,
                        radius = sheenRadius.coerceAtLeast(1f)
                    )
                )

                // Animated 9s sweep-gradient border (1.2.dp at 75% opacity)
                val strokePx = 1.2.dp.toPx()
                val half = strokePx / 2f
                val cornerPx = 26.dp.toPx() - half
                val shader = AndroidSweepGradient(
                    size.width / 2f,
                    size.height / 2f,
                    sweepColors,
                    null
                )
                sweepMatrix.reset()
                sweepMatrix.setRotate(borderRotation, size.width / 2f, size.height / 2f)
                shader.setLocalMatrix(sweepMatrix)

                drawRoundRect(
                    brush = ShaderBrush(shader),
                    topLeft = Offset(half, half),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = strokePx)
                )
            }
            .padding(16.dp),
        content = content
    )
}

@Composable
fun WomenHeroLightSweepOverlay(
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()
    if (reducedMotion) return

    val transition = rememberInfiniteTransition(label = "heroLightSweep")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "heroSweepPhase"
    )
    val bandFrac = (phase / 0.6f).coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        if (phase <= 0.65f) {
            val bandH = 46.dp.toPx()
            val y = -bandH + bandFrac * (size.height + bandH * 1.4f)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    startY = y,
                    endY = y + bandH
                ),
                topLeft = Offset(0f, y),
                size = Size(size.width, bandH)
            )
        }
    }
}

@Composable
fun WomenHealthHeaderRow(
    title: String,
    isDark: Boolean,
    backContentDescription: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutDirection = LocalLayoutDirection.current
    val btnBg = if (isDark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.70f)
    val btnBorder = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0x40B0306A)
    val iconColor = if (isDark) Color.White else WomenV2Colors.LightChipText
    val titleColor = if (isDark) WomenV2Colors.DarkText else WomenV2Colors.LightText

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Back button (36dp visual inside >=44dp touch box)
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onBack)
                .testTag("women_v2_back_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(btnBg)
                    .border(1.dp, btnBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(18.dp)
                        .semantics { contentDescription = backContentDescription }
                ) {
                    val isRtl = layoutDirection == LayoutDirection.Rtl
                    val strokePx = 2.dp.toPx()
                    val sx = { x: Float -> if (isRtl) size.width - x else x }
                    val w = size.width
                    val h = size.height
                    // Back arrow: points right in RTL (toward edge), left in LTR
                    drawLine(
                        color = iconColor,
                        start = Offset(sx(w * 0.79f), h * 0.50f),
                        end = Offset(sx(w * 0.21f), h * 0.50f),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = iconColor,
                        start = Offset(sx(w * 0.46f), h * 0.25f),
                        end = Offset(sx(w * 0.21f), h * 0.50f),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = iconColor,
                        start = Offset(sx(w * 0.46f), h * 0.75f),
                        end = Offset(sx(w * 0.21f), h * 0.50f),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        // Pink heart badge (34dp, 11dp corners, soft pink glow)
        Box(
            modifier = Modifier
                .size(34.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(11.dp),
                    ambientColor = WomenV2Colors.Rose.copy(alpha = 0.65f),
                    spotColor = WomenV2Colors.Rose.copy(alpha = 0.65f)
                )
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(WomenV2Colors.HeartBadgeTop, WomenV2Colors.HeartBadgeBottom)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                val u = size.width / 24f
                val heart = Path().apply {
                    moveTo(12f * u, 21f * u)
                    cubicTo(6.5f * u, 17.3f * u, 4f * u, 13.8f * u, 4f * u, 10f * u)
                    cubicTo(4f * u, 6.9f * u, 6.6f * u, 4.8f * u, 9.4f * u, 5.2f * u)
                    cubicTo(10.7f * u, 5.4f * u, 11.5f * u, 6.2f * u, 12f * u, 7f * u)
                    cubicTo(12.5f * u, 6.2f * u, 13.3f * u, 5.4f * u, 14.6f * u, 5.2f * u)
                    cubicTo(17.4f * u, 4.8f * u, 20f * u, 6.9f * u, 20f * u, 10f * u)
                    cubicTo(20f * u, 13.8f * u, 17.5f * u, 17.3f * u, 12f * u, 21f * u)
                    close()
                }
                drawPath(heart, color = Color.White)
            }
        }
    }
}

@Composable
fun WomenHealthHeroOrb(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val transition = rememberInfiniteTransition(label = "heroOrbLoops")

    val bobDp = if (reducedMotion) {
        0f
    } else {
        val bob by transition.animateFloat(
            initialValue = 0f,
            targetValue = -5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orbBob"
        )
        bob
    }

    val spinR1 = if (reducedMotion) 0f else transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart),
        label = "r1"
    ).value

    val spinR2 = if (reducedMotion) 0f else transition.animateFloat(
        initialValue = 0f,
        targetValue = -360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "r2"
    ).value

    val spinR3 = if (reducedMotion) 0f else transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Restart),
        label = "r3"
    ).value

    Box(
        modifier = modifier.size(112.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(104.dp)
                .offset(y = bobDp.dp)
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r1 = size.width * 0.50f
            val r2 = size.width * 0.44f
            val r3 = size.width * 0.52f
            val sphereRadius = size.width * 0.25f

            val ringStroke = 1.6.dp.toPx()

            fun projectAndSplitRing(
                radius: Float,
                spinDeg: Float,
                tiltMode: Int
            ): Pair<List<Offset>, List<Offset>> {
                val front = mutableListOf<Offset>()
                val back = mutableListOf<Offset>()
                val steps = 72
                val spinRad = spinDeg * (PI / 180.0)
                val tilt1 = 68.0 * (PI / 180.0)
                val tilt3 = 60.0 * (PI / 180.0)
                val persp = 420f * density

                for (i in 0..steps) {
                    val theta = (i.toDouble() / steps) * (2.0 * PI) + spinRad
                    var x = radius * cos(theta)
                    var y = radius * sin(theta)
                    var z = 0.0

                    when (tiltMode) {
                        1 -> { // rotateX(68deg)
                            val ny = y * cos(tilt1) - z * sin(tilt1)
                            val nz = y * sin(tilt1) + z * cos(tilt1)
                            y = ny
                            z = nz
                        }
                        2 -> { // rotateY(68deg)
                            val nx = x * cos(tilt1) + z * sin(tilt1)
                            val nz = -x * sin(tilt1) + z * cos(tilt1)
                            x = nx
                            z = nz
                        }
                        else -> { // rotate3d(1,1,0, 60deg)
                            val k = 1.0 / kotlin.math.sqrt(2.0)
                            val c = cos(tilt3)
                            val s = sin(tilt3)
                            val ux = k
                            val uy = k
                            val dot = ux * x + uy * y
                            val nx = x * c + (ux * dot) * (1 - c) + (uy * z) * s
                            val ny = y * c + (uy * dot) * (1 - c) + (-ux * z) * s
                            val nz = z * c + (ux * y - uy * x) * s
                            x = nx
                            y = ny
                            z = nz
                        }
                    }

                    val factor = (persp / (persp - z)).toFloat().coerceIn(0.6f, 1.5f)
                    val pt = Offset(cx + (x * factor).toFloat(), cy + (y * factor).toFloat())
                    if (z >= 0.0) front.add(pt) else back.add(pt)
                }
                return back to front
            }

            fun DrawScope.drawSegments(pts: List<Offset>, color: Color, dashed: Boolean) {
                if (pts.size < 2) return
                val p = Path()
                for (i in pts.indices) {
                    val cur = pts[i]
                    if (i == 0) {
                        p.moveTo(cur.x, cur.y)
                    } else {
                        val prev = pts[i - 1]
                        if (hypot(cur.x - prev.x, cur.y - prev.y) < size.width * 0.28f) {
                            p.lineTo(cur.x, cur.y)
                        } else {
                            p.moveTo(cur.x, cur.y)
                        }
                    }
                }
                val effect = if (dashed) {
                    PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()), 0f)
                } else {
                    null
                }
                drawPath(
                    path = p,
                    color = color.copy(alpha = if (isDark) 0.30f else 0.22f),
                    style = Stroke(width = ringStroke * 3.2f, cap = StrokeCap.Round, pathEffect = effect)
                )
                drawPath(
                    path = p,
                    color = color,
                    style = Stroke(width = ringStroke, cap = StrokeCap.Round, pathEffect = effect)
                )
            }

            val (back3, front3) = projectAndSplitRing(r3, spinR3, 3)
            val (back2, front2) = projectAndSplitRing(r2, spinR2, 2)
            val (back1, front1) = projectAndSplitRing(r1, spinR1, 1)

            // Back halves pass behind the pink core
            drawSegments(back3, WomenV2Colors.Peach.copy(alpha = if (isDark) 0.72f else 0.85f), dashed = true)
            drawSegments(back2, WomenV2Colors.Orchid.copy(alpha = if (isDark) 0.72f else 0.85f), dashed = false)
            drawSegments(back1, WomenV2Colors.Rose.copy(alpha = if (isDark) 0.72f else 0.85f), dashed = false)

            // Sphere pink glow
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to WomenV2Colors.Rose.copy(alpha = if (isDark) 0.65f else 0.40f),
                        0.65f to WomenV2Colors.Rose.copy(alpha = if (isDark) 0.18f else 0.10f),
                        1f to Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = sphereRadius * 1.95f
                ),
                radius = sphereRadius * 1.95f,
                center = Offset(cx, cy)
            )

            // Pink glossy sphere core
            val highlightCenter = Offset(cx - sphereRadius * 0.30f, cy - sphereRadius * 0.40f)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to Color.White,
                        0.28f to Color(0xFFFFD0E2),
                        0.70f to Color(0xFFE07AA6),
                        1f to Color(0xFF9A4A86)
                    ),
                    center = highlightCenter,
                    radius = sphereRadius * 1.65f
                ),
                radius = sphereRadius,
                center = Offset(cx, cy)
            )

            // Venus symbol inside sphere
            val vRadius = 5.dp.toPx() * (size.width / 104.dp.toPx())
            val vCenterY = cy - 3.5.dp.toPx()
            val vStroke = 2.2.dp.toPx()
            drawCircle(
                color = Color.White,
                radius = vRadius,
                center = Offset(cx, vCenterY),
                style = Stroke(width = vStroke)
            )
            drawLine(
                color = Color.White,
                start = Offset(cx, vCenterY + vRadius),
                end = Offset(cx, vCenterY + vRadius + 9.dp.toPx()),
                strokeWidth = vStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(cx - 4.dp.toPx(), vCenterY + vRadius + 5.dp.toPx()),
                end = Offset(cx + 4.dp.toPx(), vCenterY + vRadius + 5.dp.toPx()),
                strokeWidth = vStroke,
                cap = StrokeCap.Round
            )

            // Front halves pass over the pink core
            drawSegments(front3, WomenV2Colors.Peach, dashed = true)
            drawSegments(front2, WomenV2Colors.Orchid, dashed = false)
            drawSegments(front1, WomenV2Colors.Rose, dashed = false)
        }
    }
}

@Composable
fun WomenCycleMiniGraphic(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val orbitDeg = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "cycleOrbit")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
            label = "cycleOrbitDeg"
        ).value
    }

    Canvas(modifier = modifier.size(58.dp)) {
        val u = size.width / 60f
        val center = Offset(30f * u, 30f * u)
        val radius = 23f * u
        val strokeW = 4f * u

        drawCircle(
            color = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0x33965AAA),
            radius = radius,
            center = center,
            style = Stroke(width = strokeW)
        )

        drawArc(
            brush = Brush.linearGradient(
                colors = listOf(WomenV2Colors.Rose, WomenV2Colors.Orchid),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            ),
            startAngle = -90f,
            sweepAngle = 230.4f, // ~64%
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        val rad = (orbitDeg - 90f) * (PI / 180f)
        val dotCenter = Offset(
            center.x + (radius * cos(rad)).toFloat(),
            center.y + (radius * sin(rad)).toFloat()
        )
        drawCircle(color = Color.White, radius = 3.6f * u, center = dotCenter)

        // Rose water drop in center
        val dropPath = Path().apply {
            moveTo(30f * u, 22f * u)
            cubicTo(26f * u, 27f * u, 24f * u, 30f * u, 24f * u, 33f * u)
            cubicTo(24f * u, 36.3f * u, 26.7f * u, 39f * u, 30f * u, 39f * u)
            cubicTo(33.3f * u, 39f * u, 36f * u, 36.3f * u, 36f * u, 33f * u)
            cubicTo(36f * u, 30f * u, 34f * u, 27f * u, 30f * u, 22f * u)
            close()
        }
        drawPath(dropPath, color = WomenV2Colors.Rose)
    }
}

@Composable
fun WomenOvulationMiniGraphic(
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val transition = rememberInfiniteTransition(label = "ovulPulse")

    val p1 = if (reducedMotion) 0f else transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "p1"
    ).value

    val p2 = if (reducedMotion) 0.34f else (p1 + 0.346f) % 1f
    val p3 = if (reducedMotion) 0.69f else (p1 + 0.692f) % 1f

    Canvas(modifier = modifier.size(58.dp)) {
        val u = size.width / 60f
        val center = Offset(30f * u, 30f * u)
        val baseR = 14f * u
        val ringStroke = 2f * u

        listOf(p1, p2, p3).forEach { t ->
            val scale = 0.5f + t * 1.0f // 0.5 -> 1.5
            val alpha = if (reducedMotion) 0.35f else (0.9f * (1f - t)).coerceIn(0f, 1f)
            drawCircle(
                color = WomenV2Colors.Orchid.copy(alpha = alpha),
                radius = baseR * scale,
                center = center,
                style = Stroke(width = ringStroke)
            )
        }

        drawCircle(color = WomenV2Colors.Orchid, radius = 10f * u, center = center)
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = 3.4f * u,
            center = Offset(27f * u, 27f * u)
        )
    }
}

@Composable
fun WomenPregnancyOrbitGraphic(
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val transition = rememberInfiniteTransition(label = "pregOrbits")

    val pearlDeg = if (reducedMotion) 0f else transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "pearlOrbit"
    ).value

    val roseDeg = if (reducedMotion) 0f else transition.animateFloat(
        initialValue = 0f,
        targetValue = -360f,
        animationSpec = infiniteRepeatable(tween(5000, easing = LinearEasing), RepeatMode.Restart),
        label = "roseOrbit"
    ).value

    Canvas(modifier = modifier.size(76.dp)) {
        val u = size.width / 80f
        val center = Offset(40f * u, 40f * u)

        // Tilted peach ellipse orbit (-24 deg)
        rotate(degrees = -24f, pivot = center) {
            drawOval(
                color = WomenV2Colors.Peach.copy(alpha = 0.35f),
                topLeft = Offset(center.x - 34f * u, center.y - 13f * u),
                size = Size(68f * u, 26f * u),
                style = Stroke(width = 1.4f * u)
            )
        }

        // Orbiting pearl dot (top at 0deg -> -90 deg standard)
        val pearlRad = (pearlDeg - 90f) * (PI / 180f)
        drawCircle(
            color = WomenV2Colors.Pearl,
            radius = 3f * u,
            center = Offset(
                center.x + (35f * u * cos(pearlRad)).toFloat(),
                center.y + (35f * u * sin(pearlRad)).toFloat()
            )
        )

        // Orbiting rose dot (right at 0deg, reverse)
        val roseRad = roseDeg * (PI / 180f)
        drawCircle(
            color = WomenV2Colors.Rose,
            radius = 2.4f * u,
            center = Offset(
                center.x + (35f * u * cos(roseRad)).toFloat(),
                center.y + (35f * u * sin(roseRad)).toFloat()
            )
        )

        // Pearl-pink planet sphere
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to Color.White,
                    0.35f to Color(0xFFFFE9DC),
                    1f to Color(0xFFE58FB0)
                ),
                center = Offset(center.x - 5.1f * u, center.y - 6.8f * u),
                radius = 27.2f * u
            ),
            radius = 17f * u,
            center = center
        )

        // Four-point sparkle star
        val sx = 64f * u
        val syTop = 18f * u
        val syMid = 23.6f * u
        val syBot = 29f * u
        val sparkPath = Path().apply {
            moveTo(sx, syTop)
            lineTo(sx + 1.6f * u, syMid - 1.6f * u)
            lineTo(sx + 5.6f * u, syMid)
            lineTo(sx + 1.6f * u, syMid + 1.6f * u)
            lineTo(sx, syBot)
            lineTo(sx - 1.6f * u, syMid + 1.6f * u)
            lineTo(sx - 5.6f * u, syMid)
            lineTo(sx - 1.6f * u, syMid - 1.6f * u)
            close()
        }
        drawPath(sparkPath, color = Color.White.copy(alpha = 0.90f))
    }
}

@Composable
fun WomenSmallChevron(
    tint: Color,
    modifier: Modifier = Modifier
) {
    val layoutDirection = LocalLayoutDirection.current
    Canvas(modifier = modifier.size(12.dp)) {
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val sx = { x: Float -> if (isRtl) x else size.width - x }
        val u = size.width / 24f
        val strokePx = 2.4f * u
        // In RTL points left (15 -> 9 -> 15); mirrored in LTR
        val chevron = Path().apply {
            moveTo(sx(15f * u), 6f * u)
            lineTo(sx(9f * u), 12f * u)
            lineTo(sx(15f * u), 18f * u)
        }
        drawPath(
            path = chevron,
            color = tint,
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun WomenLockSmallIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(12.dp)) {
        val u = size.width / 24f
        val strokePx = 2.2f * u
        drawRoundRect(
            color = tint,
            topLeft = Offset(5f * u, 11f * u),
            size = Size(14f * u, 9f * u),
            cornerRadius = CornerRadius(2f * u, 2f * u),
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(8f * u, 4f * u),
            size = Size(8f * u, 8f * u),
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun WomenInfoNoteIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(16.dp)) {
        val u = size.width / 24f
        val strokePx = 2f * u
        drawCircle(
            color = tint,
            radius = 9f * u,
            center = Offset(12f * u, 12f * u),
            style = Stroke(width = strokePx)
        )
        drawCircle(
            color = tint,
            radius = 1.1f * u,
            center = Offset(12f * u, 8f * u)
        )
        drawLine(
            color = tint,
            start = Offset(12f * u, 11.5f * u),
            end = Offset(12f * u, 17f * u),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun WomenHealthV2BottomBar(
    selectedTab: WomenV2NavTab,
    isDark: Boolean,
    isArabic: Boolean,
    onSelectTab: (WomenV2NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current

    val tabs = remember(isArabic) {
        listOf(
            WomenV2NavTab.WOMEN to (if (isArabic) "المرأة" else "Women"),
            WomenV2NavTab.PROFILE to (if (isArabic) "ملفي" else "Profile"),
            WomenV2NavTab.TRACKING to (if (isArabic) "متابعتي" else "Tracking"),
            WomenV2NavTab.REFILLS to (if (isArabic) "التعبئة" else "Refills"),
            WomenV2NavTab.MEDICATIONS to (if (isArabic) "أدويتي" else "Meds"),
            WomenV2NavTab.WATER to (if (isArabic) "الماء" else "Water")
        )
    }

    val shape = RoundedCornerShape(26.dp)
    val borderColor = if (isDark) Color(0x40FF8CAA) else Color(0x47E0527A)
    val shadowColor = if (isDark) Color(0x73000000) else Color(0x40BE5A96)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = shape,
                    ambientColor = if (isDark) WomenV2Colors.ActiveRoseIndicator.copy(alpha = 0.22f) else shadowColor,
                    spotColor = shadowColor
                )
                .clip(shape)
                .background(
                    brush = if (isDark) {
                        Brush.verticalGradient(
                            colors = listOf(Color(0xCC28143C), Color(0xD90C2044))
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(Color(0xD1FFFFFF), Color(0xD1FFFFFF))
                        )
                    }
                )
                .border(1.dp, borderColor, shape)
                .padding(6.dp)
                .testTag("women_v2_bottom_bar")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { (tab, label) ->
                    val selected = tab == selectedTab
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed && !reducedMotion) 0.96f else 1f,
                        animationSpec = tween(durationMillis = 120),
                        label = "navPressScale"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1f,
                        animationSpec = if (reducedMotion) tween(1) else tween(250, easing = FastOutSlowInEasing),
                        label = "navIconScale"
                    )
                    val iconOffsetY by animateDpAsState(
                        targetValue = if (selected) (-1).dp else 0.dp,
                        animationSpec = if (reducedMotion) tween(1) else tween(250, easing = FastOutSlowInEasing),
                        label = "navIconLift"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = when {
                            selected && isDark -> WomenV2Colors.NavSelectedTextDark
                            selected && !isDark -> WomenV2Colors.LightLinkRose
                            isDark -> WomenV2Colors.NavUnselectedDark
                            else -> WomenV2Colors.NavUnselectedLight
                        },
                        animationSpec = if (reducedMotion) tween(1) else tween(250, easing = FastOutSlowInEasing),
                        label = "navTextColor"
                    )
                    val pillTopAlpha by animateFloatAsState(
                        targetValue = if (selected) (if (isDark) 0.38f else 0.30f) else 0f,
                        animationSpec = if (reducedMotion) tween(1) else tween(250, easing = FastOutSlowInEasing),
                        label = "navPillTopAlpha"
                    )
                    val pillBotAlpha by animateFloatAsState(
                        targetValue = if (selected) (if (isDark) 0.14f else 0.08f) else 0f,
                        animationSpec = if (reducedMotion) tween(1) else tween(250, easing = FastOutSlowInEasing),
                        label = "navPillBotAlpha"
                    )

                    val tabShape = RoundedCornerShape(20.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(tabShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        WomenV2Colors.ActiveRoseIndicator.copy(alpha = pillTopAlpha),
                                        (if (isDark) WomenV2Colors.ActiveRoseDarkBottom else WomenV2Colors.ActiveRoseIndicator)
                                            .copy(alpha = pillBotAlpha)
                                    )
                                )
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                            .testTag("women_v2_nav_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        // Top 2.5dp rose glowing indicator line (26% inset from each edge)
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth(0.48f)
                                    .height(2.5.dp)
                                    .shadow(
                                        elevation = 6.dp,
                                        shape = RoundedCornerShape(3.dp),
                                        ambientColor = WomenV2Colors.ActiveRoseIndicator,
                                        spotColor = WomenV2Colors.ActiveRoseIndicator
                                    )
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(WomenV2Colors.ActiveRoseIndicator)
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .offset(y = iconOffsetY)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                WomenV2TabIconCanvas(
                                    tab = tab,
                                    tint = contentColor,
                                    glowRose = selected
                                )
                            }
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WomenV2TabIconCanvas(
    tab: WomenV2NavTab,
    tint: Color,
    glowRose: Boolean
) {
    val barTab = when (tab) {
        WomenV2NavTab.WOMEN -> HealthBarTab.WOMEN
        WomenV2NavTab.PROFILE -> HealthBarTab.PROFILE
        WomenV2NavTab.TRACKING -> HealthBarTab.TRACKING
        WomenV2NavTab.REFILLS -> HealthBarTab.REFILLS
        WomenV2NavTab.MEDICATIONS -> HealthBarTab.MEDICATIONS
        WomenV2NavTab.WATER -> HealthBarTab.WATER
    }
    HealthTabIconCanvas(
        tab = barTab,
        tint = tint,
        glowColor = if (glowRose) WomenV2Colors.ActiveRoseIndicator else null
    )
}
