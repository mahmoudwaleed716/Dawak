package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val TWO_PI = (PI * 2.0).toFloat()

/**
 * Shared motion, pointer, tilt, and heartbeat controller for the Product Detail screen.
 * Keeps per-frame simulation outside Compose recomposition for smooth 60fps/30fps performance.
 */
@Stable
internal class ProductDetailMotionController {
    var pointerNormX: Float = 0.5f
    var pointerNormY: Float = 0.4f

    var currentTiltX by mutableFloatStateOf(0f)
        private set
    var currentTiltY by mutableFloatStateOf(0f)
        private set
    var heartPulse by mutableFloatStateOf(0f)
        private set
    var currentBpm by mutableFloatStateOf(72f)
        private set

    var heartPhase: Float = 0f
        private set
    var heartYaw: Float = 0f
        private set

    private var lastBeatFloor: Int = 0
    internal var pendingWaveCount: Int = 0
    internal var pendingBurstNormX: Float? = null
    internal var pendingBurstNormY: Float? = null

    fun onPointerMoved(normX: Float, normY: Float) {
        pointerNormX = normX.coerceIn(0f, 1f)
        pointerNormY = normY.coerceIn(0f, 1f)
    }

    fun resetPointer() {
        pointerNormX = 0.5f
        pointerNormY = 0.4f
    }

    fun boostBpm(targetBpm: Float) {
        currentBpm = max(currentBpm, targetBpm)
    }

    fun triggerBurst(normX: Float = 0.5f, normY: Float = 0.5f) {
        pendingBurstNormX = normX.coerceIn(0f, 1f)
        pendingBurstNormY = normY.coerceIn(0f, 1f)
    }

    fun stepCommon(dtSec: Float, isMedsTheme: Boolean, reducedMotion: Boolean) {
        val targetTy = (pointerNormX - 0.5f) * 30f
        val targetTx = -(pointerNormY - 0.5f) * 30f
        val lerpRate = if (reducedMotion) 0.05f else 0.085f
        currentTiltX += (targetTx - currentTiltX) * lerpRate
        currentTiltY += (targetTy - currentTiltY) * lerpRate

        if (isMedsTheme) {
            currentBpm += (72f - currentBpm) * (0.012f * (dtSec * 60f).coerceIn(0.2f, 2f))
            heartPhase += (currentBpm / 60f) * dtSec
            val u = heartPhase - floor(heartPhase)
            val lub = exp(-((u - 0.05f) / 0.05f) * ((u - 0.05f) / 0.05f))
            val dub = 0.65f * exp(-((u - 0.30f) / 0.05f) * ((u - 0.30f) / 0.05f))
            heartPulse = max(lub, dub)

            val beatFloor = floor(heartPhase).toInt()
            if (beatFloor != lastBeatFloor) {
                lastBeatFloor = beatFloor
                pendingWaveCount++
            }
            val speedScale = if (reducedMotion) 0.35f else 1f
            heartYaw += (dtSec * 0.35f + (pointerNormX - 0.5f) * 0.008f) * speedScale
        } else {
            heartPulse = 0f
            pendingWaveCount = 0
        }
    }
}

private data class FloatingItem(
    var x: Float,
    var y: Float,
    val z: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var angle: Float,
    var rotSpeed: Float,
    val type: Int,
    val seed: Int
)

private data class SerumDrop(
    var x: Float,
    var y: Float,
    val vy: Float,
    val size: Float
)

private data class SerumRipple(
    val x: Float,
    val y: Float,
    var r: Float,
    var alpha: Float
)

private data class SerumSplash(
    var x: Float,
    var y: Float,
    val vx: Float,
    var vy: Float,
    var alpha: Float,
    val size: Float
)

private data class HeartRing(
    var r: Float,
    var alpha: Float
)

private data class HeartPoint3D(
    val x: Float,
    val y: Float,
    val z: Float
)

private class BackgroundSimulation(
    private val reducedMotion: Boolean
) {
    private val rng = Random(202604)
    private var initializedWidth = 0f
    private var initializedHeight = 0f

    val items = mutableListOf<FloatingItem>()
    val drops = mutableListOf<SerumDrop>()
    val ripples = mutableListOf<SerumRipple>()
    val splashes = mutableListOf<SerumSplash>()

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val reusablePath = Path()
    private val reusableRect = RectF()
    private val ribbonTopX = FloatArray(96)
    private val ribbonTopY = FloatArray(96)
    private val ribbonBotX = FloatArray(96)
    private val ribbonBotY = FloatArray(96)

    private var cachedBgW = 0f
    private var cachedBgH = 0f
    private var cachedBgTheme: ProductDetailCategoryTheme? = null
    private var cachedBgShader: RadialGradient? = null

    fun ensureInitialized(w: Float, h: Float, targetPillCount: Int) {
        if (w <= 1f || h <= 1f) return
        if (items.size == targetPillCount && abs(initializedWidth - w) < 2f && abs(initializedHeight - h) < 2f) {
            return
        }
        initializedWidth = w
        initializedHeight = h
        items.clear()
        val count = if (reducedMotion) min(targetPillCount, 8) else targetPillCount
        for (i in 0 until count) {
            items.add(
                FloatingItem(
                    x = rng.nextFloat() * w,
                    y = rng.nextFloat() * h,
                    z = rng.nextFloat(),
                    angle = rng.nextFloat() * TWO_PI,
                    rotSpeed = (rng.nextFloat() - 0.5f) * 0.03f,
                    type = i % 3,
                    seed = i
                )
            )
        }
        drops.clear()
        ripples.clear()
        splashes.clear()
        val dropCount = if (reducedMotion) 5 else (targetPillCount * 0.7f).roundToInt().coerceIn(5, 10)
        for (i in 0 until dropCount) {
            drops.add(
                SerumDrop(
                    x = rng.nextFloat() * w,
                    y = -rng.nextFloat() * h,
                    vy = 1.6f + rng.nextFloat() * 2.0f,
                    size = 5f + rng.nextFloat() * 5f
                )
            )
        }
    }

    fun applyBurst(cx: Float, cy: Float) {
        for (i in items.indices) {
            val p = items[i]
            val dx = p.x - cx
            val dy = p.y - cy
            val d = hypot(dx, dy) + 30f
            val f = (260f / d) * (0.5f + p.z)
            p.vx += (dx / d) * f * 3f
            p.vy += (dy / d) * f * 3f
            p.rotSpeed += (rng.nextFloat() - 0.5f) * 0.16f
        }
    }

    fun applyHeartWave(wx: Float, wy: Float) {
        for (i in items.indices) {
            val p = items[i]
            val dx = p.x - wx
            val dy = p.y - wy
            val d = hypot(dx, dy) + 40f
            val f = (90f / d) * (0.4f + p.z)
            p.vx += (dx / d) * f
            p.vy += (dy / d) * f
        }
    }

    fun render(
        canvas: android.graphics.Canvas,
        w: Float,
        h: Float,
        nowMs: Float,
        dtSec: Float,
        theme: ProductDetailCategoryTheme,
        palette: ProductDetailPalette,
        controller: ProductDetailMotionController,
        targetPillCount: Int = 14
    ) {
        ensureInitialized(w, h, targetPillCount)
        val kSpeed = if (reducedMotion) 0.3f else 1f
        val frameScale = (dtSec * 60f).coerceIn(0.25f, 2.5f)
        val px = controller.pointerNormX * w
        val py = controller.pointerNormY * h

        // Consume burst impulse
        val bxNorm = controller.pendingBurstNormX
        val byNorm = controller.pendingBurstNormY
        if (bxNorm != null && byNorm != null) {
            controller.pendingBurstNormX = null
            controller.pendingBurstNormY = null
            applyBurst(bxNorm * w, byNorm * h)
        }
        // Consume heartbeat shockwave push for Meds pills
        if (theme == ProductDetailCategoryTheme.MEDS && controller.pendingWaveCount > 0) {
            controller.pendingWaveCount = 0
            applyHeartWave(w * 0.5f, h * 0.22f)
        }

        // 1) Cached base radial gradient backdrop (zero allocation per frame)
        if (cachedBgShader == null || cachedBgTheme != theme || abs(cachedBgW - w) > 1f || abs(cachedBgH - h) > 1f) {
            cachedBgW = w
            cachedBgH = h
            cachedBgTheme = theme
            cachedBgShader = RadialGradient(
                w * 0.5f,
                h * 0.20f,
                max(w, h) * 0.92f,
                intArrayOf(palette.bgTop.toArgb(), palette.bgMid.toArgb(), palette.bgBottom.toArgb()),
                floatArrayOf(0f, 0.50f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        fillPaint.shader = cachedBgShader
        fillPaint.alpha = 255
        canvas.drawRect(0f, 0f, w, h, fillPaint)
        fillPaint.shader = null

        // 2) Update floating items for Meds (30 pills) and Body (15 aloe leaves)
        if (theme == ProductDetailCategoryTheme.MEDS || theme == ProductDetailCategoryTheme.BODY) {
            for (i in items.indices) {
                val p = items[i]
                p.y -= (0.3f + p.z * 0.7f) * kSpeed * frameScale
                p.x += sin(nowMs * 0.0008f + p.seed) * 0.35f * kSpeed * frameScale
                p.angle += p.rotSpeed * kSpeed * frameScale

                val dx = p.x - px
                val dy = p.y - py
                val d = hypot(dx, dy)
                if (d in 0.5f..130f) {
                    p.vx += (dx / d) * 0.9f * frameScale
                    p.vy += (dy / d) * 0.9f * frameScale
                }
                p.x += p.vx * frameScale
                p.y += p.vy * frameScale
                p.vx *= 0.95f
                p.vy *= 0.95f

                if (p.y < -60f) {
                    p.y = h + 60f
                    p.x = rng.nextFloat() * w
                }
                if (p.y > h + 120f) p.y = h + 60f
                if (p.x < -60f) p.x = w + 40f
                if (p.x > w + 60f) p.x = -40f
            }
        }

        when (theme) {
            ProductDetailCategoryTheme.MEDS -> drawMedsPills(canvas, w, px)
            ProductDetailCategoryTheme.HAIR -> drawHairTheme(canvas, w, h, nowMs, px)
            ProductDetailCategoryTheme.SKIN -> drawSkinTheme(canvas, w, h, nowMs, px, kSpeed, frameScale)
            ProductDetailCategoryTheme.BODY -> {
                drawBodyRibbons(canvas, w, h, nowMs, py)
                drawBodyLeaves(canvas, w, px)
            }
        }
    }

    private fun drawMedsPills(canvas: android.graphics.Canvas, w: Float, px: Float) {
        val normShift = (px / max(w, 1f) - 0.5f) * -50f
        for (i in items.indices) {
            val p = items[i]
            val ox = normShift * p.z
            val s = 10f + p.z * 26f
            val pillW = s * 0.85f
            val alpha = ((0.25f + p.z * 0.65f) * 255f).roundToInt().coerceIn(20, 255)

            canvas.save()
            canvas.translate(p.x + ox, p.y)
            canvas.rotate(Math.toDegrees(p.angle.toDouble()).toFloat())

            // Lightweight soft glow halo for near pills (avoids GPU shadowBlur lag)
            if (p.z > 0.5f) {
                fillPaint.shader = RadialGradient(
                    0f, 0f, s * 1.45f,
                    intArrayOf(AndroidColor.argb((alpha * 0.42f).roundToInt(), 79, 139, 255), AndroidColor.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(0f, 0f, s * 1.45f, fillPaint)
                fillPaint.shader = null
            }

            when (p.type) {
                0 -> {
                    // Two-tone capsule
                    reusableRect.set(-s, -pillW * 0.5f, s, pillW * 0.5f)
                    reusablePath.reset()
                    reusablePath.addRoundRect(reusableRect, pillW * 0.5f, pillW * 0.5f, Path.Direction.CW)

                    fillPaint.color = AndroidColor.argb(alpha, 232, 241, 255)
                    canvas.drawPath(reusablePath, fillPaint)

                    canvas.save()
                    canvas.clipPath(reusablePath)
                    fillPaint.color = AndroidColor.argb(alpha, 47, 107, 255)
                    canvas.drawRect(-s, -pillW, 0f, pillW, fillPaint)
                    fillPaint.color = AndroidColor.argb((alpha * 0.5f).roundToInt(), 255, 255, 255)
                    canvas.drawRect(-s, -pillW * 0.5f + 3f, s, -pillW * 0.5f + 6f, fillPaint)
                    canvas.restore()
                }
                1 -> {
                    // Round scored tablet
                    val rad = s * 0.7f
                    fillPaint.shader = RadialGradient(
                        -s * 0.2f, -s * 0.2f, rad,
                        intArrayOf(
                            AndroidColor.argb(alpha, 255, 255, 255),
                            AndroidColor.argb(alpha, 111, 168, 255)
                        ),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(0f, 0f, rad, fillPaint)
                    fillPaint.shader = null

                    strokePaint.color = AndroidColor.argb(alpha, 47, 107, 255)
                    strokePaint.strokeWidth = 2f
                    canvas.drawLine(-s * 0.6f, 0f, s * 0.6f, 0f, strokePaint)
                }
                else -> {
                    // Royal blue "+" pill
                    val rad = s * 0.6f
                    fillPaint.color = AndroidColor.argb(alpha, 47, 107, 255)
                    canvas.drawCircle(0f, 0f, rad, fillPaint)

                    strokePaint.color = AndroidColor.argb(alpha, 191, 224, 255)
                    strokePaint.strokeWidth = 2.5f
                    canvas.drawLine(-s * 0.3f, 0f, s * 0.3f, 0f, strokePaint)
                    canvas.drawLine(0f, -s * 0.3f, 0f, s * 0.3f, strokePaint)
                }
            }

            canvas.restore()
        }
    }

    private fun drawHairTheme(
        canvas: android.graphics.Canvas,
        w: Float,
        h: Float,
        nowMs: Float,
        px: Float
    ) {
        val wx = (px / max(w, 1f) - 0.5f) * -50f
        val t = nowMs * (if (reducedMotion) 0.00025f else 0.0007f)
        val lockCount = if (reducedMotion) 5 else 8

        // 8 silky locks, each with 5 parallel blue strands flowing in S-curves
        for (i in 0 until lockCount) {
            val x0 = ((i + 0.5f) / lockCount.toFloat()) * w
            val f = i * 1.3f
            for (j in 0 until 5) {
                val o = (j - 2) * 5f
                val alphaFrac = 0.14f + 0.14f * (1f - abs(j - 2) / 2f)
                strokePaint.color = AndroidColor.argb(
                    (alphaFrac * 255f).roundToInt(),
                    110 + j * 20,
                    170 + j * 15,
                    255
                )
                strokePaint.strokeWidth = if (j == 2) 2.4f else 1.4f
                reusablePath.reset()
                reusablePath.moveTo(x0 + o + wx * 0.3f + sin(t + f) * 20f, -20f)
                reusablePath.cubicTo(
                    x0 + o + sin(t * 1.3f + f) * 80f + wx, h * 0.28f,
                    x0 + o - sin(t * 1.1f + f * 2f) * 80f + wx, h * 0.62f,
                    x0 + o + sin(t + f + 1f) * 50f + wx * 0.6f, h + 20f
                )
                canvas.drawPath(reusablePath, strokePaint)
            }
        }

        // Twinkling 4-point sparkles drifting down
        val sparkleCount = if (reducedMotion) 5 else 9
        strokePaint.strokeWidth = 1.6f
        for (s in 0 until sparkleCount) {
            val sx = ((s * 97.3f + nowMs * 0.02f * (1f + (s % 3) * 0.3f)) % w + w) % w
            val sy = ((s * 173.7f + nowMs * 0.03f) % h + h) % h
            val a = 0.5f + 0.5f * sin(nowMs * 0.003f + s * 2f)
            val r = 3f + a * 4f
            strokePaint.color = AndroidColor.argb((a * 0.8f * 255f).roundToInt(), 220, 240, 255)
            canvas.drawLine(sx - r, sy, sx + r, sy, strokePaint)
            canvas.drawLine(sx, sy - r, sx, sy + r, strokePaint)
        }
    }

    private fun drawSkinTheme(
        canvas: android.graphics.Canvas,
        w: Float,
        h: Float,
        nowMs: Float,
        px: Float,
        kSpeed: Float,
        frameScale: Float
    ) {
        // 1) Pulsing warm golden glow behind the card following the finger
        val gx = w * 0.5f + (px / max(w, 1f) - 0.5f) * -60f
        val gy = h * 0.38f
        val gr = max(h * 0.42f * (1f + 0.05f * sin(nowMs * 0.0015f)), 40f)
        fillPaint.shader = RadialGradient(
            gx, gy, gr,
            intArrayOf(AndroidColor.argb(56, 255, 200, 80), AndroidColor.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, fillPaint)
        fillPaint.shader = null

        // 2) 10 realistic golden serum drops falling with fading vertical trail
        val impactY = h * 0.88f
        for (i in drops.indices) {
            val d = drops[i]
            d.y += d.vy * kSpeed * frameScale
            if (d.y > impactY) {
                ripples.add(SerumRipple(x = d.x, y = impactY, r = 4f, alpha = 0.7f))
                val splashCount = if (reducedMotion) 3 else 6
                for (k in 0 until splashCount) {
                    splashes.add(
                        SerumSplash(
                            x = d.x,
                            y = impactY,
                            vx = (rng.nextFloat() - 0.5f) * 3f,
                            vy = -2f - rng.nextFloat() * 3f,
                            alpha = 1f,
                            size = 1.5f + rng.nextFloat() * 2f
                        )
                    )
                }
                d.y = -30f
                d.x = rng.nextFloat() * w
            }

            // Fading trail
            strokePaint.shader = LinearGradient(
                0f, d.y - d.size * 7f, 0f, d.y,
                AndroidColor.TRANSPARENT,
                AndroidColor.argb(140, 255, 215, 110),
                Shader.TileMode.CLAMP
            )
            strokePaint.strokeWidth = d.size * 0.35f
            canvas.drawLine(d.x, d.y - d.size * 7f, d.x, d.y - d.size, strokePaint)
            strokePaint.shader = null

            drawGoldenTeardrop(canvas, d.x, d.y, d.size)
        }

        // 3) Impact elliptical ripples
        strokePaint.strokeWidth = 1.5f
        val ripIter = ripples.iterator()
        while (ripIter.hasNext()) {
            val r = ripIter.next()
            r.r += 1.8f * frameScale
            r.alpha *= 0.95f
            if (r.alpha < 0.03f) {
                ripIter.remove()
            } else {
                strokePaint.color = AndroidColor.argb((r.alpha * 255f).roundToInt(), 255, 215, 120)
                reusableRect.set(r.x - r.r, r.y - r.r * 0.3f, r.x + r.r, r.y + r.r * 0.3f)
                canvas.drawOval(reusableRect, strokePaint)
            }
        }

        // 4) Gravity splash droplets
        val spIter = splashes.iterator()
        while (spIter.hasNext()) {
            val o = spIter.next()
            o.x += o.vx * frameScale
            o.y += o.vy * frameScale
            o.vy += 0.22f * frameScale
            o.alpha *= 0.95f
            if (o.alpha < 0.05f) {
                spIter.remove()
            } else {
                fillPaint.color = AndroidColor.argb((o.alpha * 255f).roundToInt(), 255, 215, 110)
                canvas.drawCircle(o.x, o.y, o.size, fillPaint)
            }
        }

        // 5) Twinkling golden glitter dots
        val glitterCount = if (reducedMotion) 7 else 14
        for (s in 0 until glitterCount) {
            val sx = ((s * 131.7f + sin(nowMs * 0.0004f + s) * 30f) % w + w) % w
            val sy = ((s * 89.3f + nowMs * 0.012f * (1f + (s % 3) * 0.3f)) % h + h) % h
            val a = 0.5f + 0.5f * sin(nowMs * 0.004f + s * 3f)
            fillPaint.color = AndroidColor.argb((a * 0.8f * 255f).roundToInt(), 255, 236, 170)
            canvas.drawCircle(sx, sy, 1f + a * 1.8f, fillPaint)
        }
    }

    private fun drawGoldenTeardrop(canvas: android.graphics.Canvas, x: Float, y: Float, s: Float) {
        // Soft golden glow halo
        fillPaint.shader = RadialGradient(
            x, y, s * 3.2f,
            intArrayOf(AndroidColor.argb(72, 255, 210, 100), AndroidColor.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x, y, s * 3.2f, fillPaint)

        // Realistic teardrop cubic path (pointed top, round bottom)
        reusablePath.reset()
        reusablePath.moveTo(x, y - s * 1.9f)
        reusablePath.cubicTo(x + s * 0.15f, y - s * 1.1f, x + s, y - s * 0.5f, x + s, y + s * 0.3f)
        reusablePath.cubicTo(x + s, y + s * 1.05f, x - s, y + s * 1.05f, x - s, y + s * 0.3f)
        reusablePath.cubicTo(x - s, y - s * 0.5f, x - s * 0.15f, y - s * 1.1f, x, y - s * 1.9f)
        reusablePath.close()

        fillPaint.shader = RadialGradient(
            x - s * 0.35f, y - s * 0.1f, s * 1.25f,
            intArrayOf(0xFFFFF6CF.toInt(), 0xFFFFCD5A.toInt(), 0xFFC9780F.toInt()),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(reusablePath, fillPaint)
        fillPaint.shader = null

        // Rim line
        strokePaint.color = AndroidColor.argb(204, 255, 240, 180)
        strokePaint.strokeWidth = 1f
        canvas.drawPath(reusablePath, strokePaint)

        // Two white specular highlights
        fillPaint.color = AndroidColor.argb(217, 255, 255, 255)
        canvas.save()
        canvas.translate(x - s * 0.4f, y - s * 0.1f)
        canvas.rotate(17f)
        reusableRect.set(-s * 0.16f, -s * 0.30f, s * 0.16f, s * 0.30f)
        canvas.drawOval(reusableRect, fillPaint)
        canvas.restore()

        canvas.drawCircle(x + s * 0.4f, y + s * 0.55f, s * 0.10f, fillPaint)
    }

    private fun drawBodyRibbons(
        canvas: android.graphics.Canvas,
        w: Float,
        h: Float,
        nowMs: Float,
        py: Float
    ) {
        val t = nowMs * (if (reducedMotion) 0.00022f else 0.0006f)
        val wy = (py / max(h, 1f) - 0.5f) * -30f

        // Soft mint glow rising from the bottom
        fillPaint.shader = RadialGradient(
            w * 0.5f, h * 0.85f, max(h * 0.5f, 40f),
            intArrayOf(AndroidColor.argb(52, 80, 230, 180), AndroidColor.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, fillPaint)
        fillPaint.shader = null

        val steps = 40
        for (k in 0 until 3) {
            val base = h * (0.30f + k * 0.22f)
            val amp = 50f + k * 14f
            val freq = 0.007f + k * 0.002f
            val midAlpha = ((0.30f - k * 0.04f) * 255f).roundToInt().coerceIn(30, 255)

            for (idx in 0..steps) {
                val x = (idx.toFloat() / steps.toFloat()) * (w + 20f) - 10f
                val centerY = base + sin(x * freq + t * (1f + k * 0.4f) + k * 2f) * amp + wy * (k + 1) * 0.4f
                val thickness = 16f + 12f * sin(x * 0.01f + t * 1.2f + k)
                ribbonTopX[idx] = x
                ribbonTopY[idx] = centerY - thickness
                ribbonBotX[idx] = x
                ribbonBotY[idx] = centerY + thickness
            }

            reusablePath.reset()
            reusablePath.moveTo(ribbonTopX[0], ribbonTopY[0])
            for (idx in 1..steps) {
                reusablePath.lineTo(ribbonTopX[idx], ribbonTopY[idx])
            }
            for (idx in steps downTo 0) {
                reusablePath.lineTo(ribbonBotX[idx], ribbonBotY[idx])
            }
            reusablePath.close()

            fillPaint.shader = LinearGradient(
                0f, 0f, w, 0f,
                intArrayOf(
                    AndroidColor.argb(0, 95, 240, 190),
                    AndroidColor.argb(midAlpha, 130, 255, 215),
                    AndroidColor.argb(0, 95, 240, 190)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(reusablePath, fillPaint)
            fillPaint.shader = null

            // Bright top edge line
            reusablePath.reset()
            reusablePath.moveTo(ribbonTopX[0], ribbonTopY[0])
            for (idx in 1..steps) {
                reusablePath.lineTo(ribbonTopX[idx], ribbonTopY[idx])
            }
            strokePaint.color = AndroidColor.argb(115, 210, 255, 240)
            strokePaint.strokeWidth = 1.4f
            canvas.drawPath(reusablePath, strokePaint)
        }
    }

    private fun drawBodyLeaves(canvas: android.graphics.Canvas, w: Float, px: Float) {
        val normShift = (px / max(w, 1f) - 0.5f) * -50f
        for (i in items.indices) {
            val p = items[i]
            // Roughly half of 30 items = 15 aloe/leaf shapes drifting upward
            if (p.seed % 2 != 0) continue
            val ox = normShift * p.z
            val s = 14f + p.z * 22f
            val alpha = ((0.25f + p.z * 0.60f) * 255f).roundToInt().coerceIn(30, 240)

            canvas.save()
            canvas.translate(p.x + ox, p.y)
            canvas.rotate(Math.toDegrees(p.angle.toDouble()).toFloat())

            reusablePath.reset()
            reusablePath.moveTo(0f, -s)
            reusablePath.quadTo(s * 0.8f, -s * 0.2f, 0f, s)
            reusablePath.quadTo(-s * 0.8f, -s * 0.2f, 0f, -s)
            reusablePath.close()

            fillPaint.shader = LinearGradient(
                0f, -s, 0f, s,
                AndroidColor.argb(alpha, 181, 255, 227),
                AndroidColor.argb(alpha, 20, 165, 119),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(reusablePath, fillPaint)
            fillPaint.shader = null

            strokePaint.color = AndroidColor.argb((alpha * 0.7f).roundToInt(), 230, 255, 245)
            strokePaint.strokeWidth = 1.2f
            canvas.drawLine(0f, -s * 0.8f, 0f, s * 0.8f, strokePaint)

            canvas.restore()
        }
    }
}

/**
 * Full-screen live Canvas background capped at <= 2x density with lifecycle-aware pausing
 * and reduced-motion support.
 */
@Composable
internal fun ProductDetailLiveBackground(
    theme: ProductDetailCategoryTheme,
    palette: ProductDetailPalette,
    controller: ProductDetailMotionController,
    isVisible: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val perfTier = com.example.ui.perf.DawakPerformanceManager.currentTier
    val glowScale = com.example.ui.perf.DawakPerformanceManager.glowResolutionScale(perfTier)
    val cappedScale = (min(density, 2f) * (0.65f + 0.35f * glowScale)).coerceAtLeast(1f)
    val simulation = remember(reducedMotion) { BackgroundSimulation(reducedMotion) }

    var viewSize by remember { mutableIntStateOf(0) }
    var viewWidthPx by remember { mutableIntStateOf(0) }
    var viewHeightPx by remember { mutableIntStateOf(0) }
    var frameTick by remember { mutableIntStateOf(0) }

    var backingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var backingCanvas by remember { mutableStateOf<android.graphics.Canvas?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            backingBitmap?.recycle()
            backingBitmap = null
            backingCanvas = null
        }
    }

    val isGlobalPaused = com.example.ui.perf.DawakPerformanceManager.shouldPauseBackgroundAnimations
    val targetPillCount = com.example.ui.perf.DawakPerformanceManager.pillCountForTier(perfTier)

    LaunchedEffect(viewWidthPx, viewHeightPx, cappedScale, theme, palette, targetPillCount) {
        if (viewWidthPx <= 0 || viewHeightPx <= 0) return@LaunchedEffect
        val logicalW = (viewWidthPx / density).coerceAtLeast(1f)
        val logicalH = (viewHeightPx / density).coerceAtLeast(1f)
        val bmpW = (logicalW * cappedScale).roundToInt().coerceAtLeast(1)
        val bmpH = (logicalH * cappedScale).roundToInt().coerceAtLeast(1)
        val existing = backingBitmap
        val targetCanvas = if (existing == null || existing.width != bmpW || existing.height != bmpH) {
            existing?.recycle()
            val newBmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
            val newCanvas = android.graphics.Canvas(newBmp)
            backingBitmap = newBmp
            backingCanvas = newCanvas
            newCanvas
        } else {
            backingCanvas
        }
        if (targetCanvas != null) {
            // Render an immediate initial frame so there is no blank flash
            targetCanvas.save()
            targetCanvas.scale(cappedScale, cappedScale)
            simulation.render(targetCanvas, logicalW, logicalH, 0f, 0.033f, theme, palette, controller, targetPillCount)
            targetCanvas.restore()
            frameTick++
        }
    }

    LaunchedEffect(isVisible, isGlobalPaused, theme, palette, reducedMotion, viewSize, perfTier, targetPillCount) {
        if (!isVisible || isGlobalPaused) return@LaunchedEffect
        val startNanos = withFrameNanos { it }
        var lastTickNanos = startNanos

        while (true) {
            withFrameNanos { nowNanos ->
                val isDirectTouch = controller.pendingBurstNormX != null ||
                    abs(controller.pointerNormX - 0.5f) > 0.04f ||
                    abs(controller.pointerNormY - 0.4f) > 0.04f
                val targetIntervalNs = com.example.ui.perf.DawakPerformanceManager.frameIntervalNanos(
                    tier = perfTier,
                    isDirectTouchActive = isDirectTouch
                )
                val elapsed = nowNanos - lastTickNanos
                if (elapsed < targetIntervalNs) return@withFrameNanos

                val dtSec = (elapsed / 1_000_000_000f).coerceIn(0.005f, 0.08f)
                lastTickNanos = nowNanos
                val nowMs = (nowNanos - startNanos) / 1_000_000f

                controller.stepCommon(
                    dtSec = dtSec,
                    isMedsTheme = theme == ProductDetailCategoryTheme.MEDS,
                    reducedMotion = reducedMotion
                )

                val canvas = backingCanvas
                if (canvas != null && viewWidthPx > 0 && viewHeightPx > 0) {
                    val logicalW = (viewWidthPx / density).coerceAtLeast(1f)
                    val logicalH = (viewHeightPx / density).coerceAtLeast(1f)
                    canvas.save()
                    canvas.scale(cappedScale, cappedScale)
                    simulation.render(canvas, logicalW, logicalH, nowMs, dtSec, theme, palette, controller, targetPillCount)
                    canvas.restore()
                    frameTick++
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                if (size.width != viewWidthPx || size.height != viewHeightPx) {
                    viewWidthPx = size.width
                    viewHeightPx = size.height
                    viewSize = size.width * 31 + size.height
                }
            }
    ) {
        // Read frameTick to trigger invalidation only when bitmap updates
        val tick = frameTick
        val bmp = backingBitmap
        if (bmp != null && !bmp.isRecycled && tick >= 0) {
            drawImage(
                image = bmp.asImageBitmap(),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
            )
        }
    }
}

private fun ecgWaveform(t: Float): Float = when {
    t < 0.12f -> 0.12f * sin(t / 0.12f * PI.toFloat())
    t in 0.20f..0.24f -> -0.15f * sin((t - 0.20f) / 0.04f * PI.toFloat())
    t in 0.24f..0.30f -> sin((t - 0.24f) / 0.06f * PI.toFloat())
    t in 0.30f..0.34f -> -0.30f * sin((t - 0.30f) / 0.04f * PI.toFloat())
    t in 0.50f..0.66f -> 0.22f * sin((t - 0.50f) / 0.16f * PI.toFloat())
    else -> 0f
}

private fun hslToArgb(hDeg: Float, s: Float, l: Float, alpha: Float): Int {
    val hue = ((hDeg % 360f) + 360f) % 360f
    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((hue / 60f) % 2f - 1f))
    val m = l - c * 0.5f
    val (r1, g1, b1) = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return AndroidColor.argb(
        (alpha.coerceIn(0f, 1f) * 255f).roundToInt(),
        ((r1 + m).coerceIn(0f, 1f) * 255f).roundToInt(),
        ((g1 + m).coerceIn(0f, 1f) * 255f).roundToInt(),
        ((b1 + m).coerceIn(0f, 1f) * 255f).roundToInt()
    )
}

/**
 * 3D rotating point-cloud heart (~260 points) + orbiting ECG pulse ring + shockwave rings + "♥ 72 BPM".
 *
 * Performance guarantees:
 * - Rendered ONLY when the active theme is MEDS (الأدوية).
 * - Offscreen bitmap rendered strictly at 1x logical density (1px == 1dp) with ZERO blur/shadow.
 * - Updates at 30 fps (33ms cadence) and pauses completely when screen is not visible.
 */
@Composable
internal fun MedsHeartEcgCanvas(
    controller: ProductDetailMotionController,
    isVisible: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val perfTier = com.example.ui.perf.DawakPerformanceManager.currentTier
    val isGlobalPaused = com.example.ui.perf.DawakPerformanceManager.shouldPauseBackgroundAnimations
    val heartPointCount = if (reducedMotion) 140 else com.example.ui.perf.DawakPerformanceManager.heartPointCountForTier(perfTier)
    val heartPoints = remember(heartPointCount) {
        val rng = Random(7272)
        List(heartPointCount) { i ->
            val t = rng.nextFloat() * TWO_PI
            val r = if (i % 4 != 0) sqrt(rng.nextFloat()) else 1f
            val sign = if (rng.nextBoolean()) 1f else -1f
            val sinT = sin(t)
            val x = r * 16f * sinT * sinT * sinT
            val y = -r * (13f * cos(t) - 5f * cos(2f * t) - 2f * cos(3f * t) - cos(4f * t))
            val z = sign * sqrt(max(0f, 1f - r * r)) * 8f + (rng.nextFloat() - 0.5f) * 1.4f
            HeartPoint3D(x, y, z)
        }
    }

    val rings = remember { mutableListOf<HeartRing>() }
    val pointPaint = remember { Paint().apply { isAntiAlias = false; style = Paint.Style.FILL } }
    val linePaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE } }
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF8FD8FF.toInt()
            textAlign = Paint.Align.CENTER
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
        }
    }
    val ringRect = remember { RectF() }

    var widthPx by remember { mutableIntStateOf(0) }
    var frameTick by remember { mutableIntStateOf(0) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var canvas by remember { mutableStateOf<android.graphics.Canvas?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            bitmap?.recycle()
            bitmap = null
            canvas = null
        }
    }

    fun renderHeartFrame(dtSec: Float, targetBmp: Bitmap, targetCanvas: android.graphics.Canvas) {
        val w = targetBmp.width.toFloat()
        val h = targetBmp.height.toFloat()
        targetCanvas.drawColor(AndroidColor.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)

        val cxp = w * 0.5f
        val cyp = 66f
        val pu = controller.heartPulse
        val sc = 4.3f * (1f + 0.10f * pu)
        val co = cos(controller.heartYaw)
        val si = sin(controller.heartYaw)

        // 1) Shockwave ellipses
        val ringIter = rings.iterator()
        linePaint.strokeWidth = 2f
        while (ringIter.hasNext()) {
            val g = ringIter.next()
            g.r += dtSec * 420f
            g.alpha *= kotlin.math.exp(-5.2f * dtSec)
            if (g.alpha < 0.02f) {
                ringIter.remove()
            } else {
                linePaint.color = AndroidColor.argb((g.alpha * 0.7f * 255f).roundToInt(), 111, 200, 255)
                ringRect.set(cxp - g.r, cyp + 36f - g.r * 0.26f, cxp + g.r, cyp + 36f + g.r * 0.26f)
                targetCanvas.drawOval(ringRect, linePaint)
            }
        }

        // 2) ~260 glowing 3D heart points (no blur/shadow)
        for (i in heartPoints.indices) {
            val q = heartPoints[i]
            val rx = q.x * co + q.z * si
            val rz = -q.x * si + q.z * co
            val f = 1f / (1f + rz * 0.012f)
            val sx = cxp + rx * sc * f
            val sy = cyp + q.y * sc * f
            val a = (0.25f + 0.60f * (f - 0.85f) * 3.5f).coerceIn(0.12f, 1f)
            val lightness = ((62f + rz * 1.5f) / 100f).coerceIn(0.35f, 0.90f)
            pointPaint.color = hslToArgb(200f + rz * 3f, 1f, lightness, a)
            val dotSize = 2.1f * f + pu * 0.6f
            targetCanvas.drawRect(sx, sy, sx + dotSize, sy + dotSize, pointPaint)
        }

        // 3) Orbiting 3D ECG pulse ring (60 segments)
        linePaint.strokeWidth = 2.2f
        var prevX = 0f
        var prevY = 0f
        var hasPrev = false
        val ph = controller.heartPhase
        for (i in 0..60) {
            val angle = (i / 60f) * TWO_PI
            val tWave = ((i / 60f) + ph) - floor((i / 60f) + ph)
            val v = ecgWaveform(tWave)
            val ex = 28f * cos(angle)
            val ey = 2f - v * 11f
            val ez = 28f * sin(angle)
            val rx = ex * co + ez * si
            val rz = -ex * si + ez * co
            val f = 1f / (1f + rz * 0.012f)
            val sx = cxp + rx * sc * f
            val sy = cyp + ey * sc * f
            if (hasPrev) {
                val segAlpha = 0.25f + 0.75f * ((f - 0.80f) * 4f).coerceIn(0f, 1f)
                linePaint.color = AndroidColor.argb((segAlpha * 255f).roundToInt(), 150, 225, 255)
                targetCanvas.drawLine(prevX, prevY, sx, sy, linePaint)
            }
            prevX = sx
            prevY = sy
            hasPrev = true
        }

        // 4) Live BPM caption underneath the heart (LTR)
        val bpmText = "♥ ${controller.currentBpm.roundToInt()} BPM"
        targetCanvas.drawText(bpmText, cxp, min(144f, h - 4f), textPaint)
    }

    LaunchedEffect(widthPx, density) {
        if (widthPx <= 0) return@LaunchedEffect
        // Strictly 1x logical density (1 bitmap pixel per 1 dp)
        val bmpW = (widthPx / density).roundToInt().coerceAtLeast(64)
        val bmpH = 150
        val existing = bitmap
        if (existing == null || existing.width != bmpW || existing.height != bmpH) {
            existing?.recycle()
            val newBmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
            val newCanvas = android.graphics.Canvas(newBmp)
            bitmap = newBmp
            canvas = newCanvas
            renderHeartFrame(0.033f, newBmp, newCanvas)
            frameTick++
        }
    }

    // 30 fps render loop (~33ms cadence, 24fps on LOW), lifecycle/IME/scroll-aware
    LaunchedEffect(isVisible, isGlobalPaused, reducedMotion, widthPx, perfTier) {
        if (!isVisible || isGlobalPaused) return@LaunchedEffect
        var lastRenderNanos = withFrameNanos { it }
        var lastSeenPhaseFloor = floor(controller.heartPhase).toInt()
        val targetFrameIntervalNanos = if (reducedMotion) {
            50_000_000L
        } else {
            com.example.ui.perf.DawakPerformanceManager.frameIntervalNanos(perfTier, isDirectTouchActive = false)
        }

        while (true) {
            withFrameNanos { nowNanos ->
                val elapsed = nowNanos - lastRenderNanos
                if (elapsed >= targetFrameIntervalNanos) {
                    val dtSec = (elapsed / 1_000_000_000f).coerceIn(0.01f, 0.08f)
                    lastRenderNanos = nowNanos

                    val currentFloor = floor(controller.heartPhase).toInt()
                    if (currentFloor != lastSeenPhaseFloor) {
                        lastSeenPhaseFloor = currentFloor
                        rings.add(HeartRing(r = 30f, alpha = 1f))
                    }

                    val bmp = bitmap
                    val c = canvas
                    if (bmp != null && c != null && !bmp.isRecycled) {
                        renderHeartFrame(dtSec, bmp, c)
                        frameTick++
                    }
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .onSizeChanged { size ->
                if (size.width != widthPx) {
                    widthPx = size.width
                }
            }
    ) {
        val tick = frameTick
        val bmp = bitmap
        if (bmp != null && !bmp.isRecycled && tick >= 0) {
            drawImage(
                image = bmp.asImageBitmap(),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
            )
        }
    }
}
