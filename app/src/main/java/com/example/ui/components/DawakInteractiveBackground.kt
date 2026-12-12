package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class BackgroundPreset { APP, SPLASH, MY_HEALTH, EMERGENCY }
enum class DepthLayer { FAR, MIDDLE, NEAR }
enum class ObjectType { CAPSULE, TABLET, BLISTER, BOTTLE, SYRINGE, DROP, PLUS, LEAF, MOLECULE, BUBBLE }

private enum class BackgroundQualityTier {
    FULL,     // 16 objects + particles, 30 fps
    REDUCED,  // 10 objects, 20 fps
    STATIC    // Static gradient + calm subtle depth objects
}

private val AccentRoyalCyan = Color(0xFF5EB8FA)
private val AccentRoyalBottle = Color(0xFF7CC6FE)
private val LightBgMidBlue = Color(0xFF8FBCE6)

/**
 * Shared performance & scroll-parallax monitor (automatic fallback, no user setting).
 */
object BackgroundPerfMonitor {
    var isFastScrolling by mutableStateOf(false)
    var nonEssentialEffectsDisabled by mutableStateOf(false)
    var scrollParallaxOffsetY by mutableFloatStateOf(0f)
    var scrollContinuousPx by mutableFloatStateOf(0f)
    var activeTouchOffset: Offset? = null
    var isTouchActive: Boolean = false
}

@Composable
fun ObserveScrollForBackgroundPerf(
    isScrollInProgress: Boolean,
    scrollIndex: Int = 0,
    scrollOffsetPx: Int = 0
) {
    LaunchedEffect(isScrollInProgress) {
        BackgroundPerfMonitor.isFastScrolling = isScrollInProgress
    }
    LaunchedEffect(scrollIndex, scrollOffsetPx) {
        val raw = (scrollIndex * 180f + scrollOffsetPx * 0.25f)
        BackgroundPerfMonitor.scrollContinuousPx = raw
        BackgroundPerfMonitor.scrollParallaxOffsetY = -((raw % 1200f) / 1200f) * 28f
    }
    DisposableEffect(Unit) {
        onDispose {
            BackgroundPerfMonitor.isFastScrolling = false
        }
    }
}

/**
 * Passive global interaction state fed from the root window without consuming touch events.
 */
@Stable
class BackgroundInteractionState {
    var touchOffset by mutableStateOf<Offset?>(null)
    var isTouching by mutableStateOf(false)
    internal val pendingBursts = mutableStateListOf<Offset>()
    internal val pendingRipples = mutableStateListOf<Offset>()
    internal val pendingImpulses = mutableStateListOf<Offset>()
    private var lastRipplePos: Offset? = null
    private var lastRippleNs: Long = 0L

    internal fun onPointerActive(pos: Offset, nowNs: Long) {
        touchOffset = pos
        isTouching = true
        BackgroundPerfMonitor.activeTouchOffset = pos
        BackgroundPerfMonitor.isTouchActive = true
        val prev = lastRipplePos
        val dist = if (prev != null) hypot(pos.x - prev.x, pos.y - prev.y) else 999f
        if (dist > 64f && (nowNs - lastRippleNs) > 95_000_000L) {
            lastRipplePos = pos
            lastRippleNs = nowNs
            if (pendingRipples.size < 12) {
                pendingRipples.add(pos)
            }
        }
    }

    internal fun onPointerReleased() {
        isTouching = false
        touchOffset = null
        BackgroundPerfMonitor.isTouchActive = false
        BackgroundPerfMonitor.activeTouchOffset = null
        lastRipplePos = null
    }

    internal fun onEmptySpaceTap(pos: Offset) {
        if (pendingBursts.size < 8) {
            pendingBursts.add(pos)
        }
        if (pendingRipples.size < 12) {
            pendingRipples.add(pos)
        }
        if (pendingImpulses.size < 8) {
            pendingImpulses.add(pos)
        }
    }
}

@Composable
fun rememberBackgroundInteractionState(): BackgroundInteractionState =
    remember { BackgroundInteractionState() }

/**
 * Global passive pointer observer on the root container.
 * Uses Initial/Final passes and NEVER consumes pointer events so scrolling, buttons,
 * drawers, and cards work seamlessly while the background reacts in real time.
 */
fun Modifier.passiveBackgroundTouchTracker(state: BackgroundInteractionState): Modifier = composed {
    pointerInput(state) {
        val touchSlop = viewConfiguration.touchSlop
        awaitPointerEventScope {
            var downPos: Offset? = null
            var downTimeNs = 0L
            var movedTooFar = false
            var wasConsumedByChild = false

            while (true) {
                val initialEvent = awaitPointerEvent(PointerEventPass.Initial)
                val nowNs = System.nanoTime()
                val activeChanges = initialEvent.changes
                val pressedChange = activeChanges.firstOrNull { it.pressed }

                if (pressedChange != null) {
                    if (downPos == null) {
                        downPos = pressedChange.position
                        downTimeNs = nowNs
                        movedTooFar = false
                        wasConsumedByChild = false
                    } else if (!movedTooFar) {
                        val d = hypot(
                            pressedChange.position.x - downPos.x,
                            pressedChange.position.y - downPos.y
                        )
                        if (d > touchSlop) movedTooFar = true
                    }
                    state.onPointerActive(pressedChange.position, nowNs)
                }

                val finalEvent = awaitPointerEvent(PointerEventPass.Final)
                if (finalEvent.changes.any { it.isConsumed }) {
                    wasConsumedByChild = true
                }

                val stillPressed = finalEvent.changes.any { it.pressed }
                if (!stillPressed && downPos != null) {
                    val elapsedNs = nowNs - downTimeNs
                    val releasedChange = finalEvent.changes.firstOrNull()
                    val tapPos = releasedChange?.position ?: downPos
                    if (!movedTooFar && !wasConsumedByChild && elapsedNs < 280_000_000L) {
                        state.onEmptySpaceTap(tapPos)
                    }
                    downPos = null
                    state.onPointerReleased()
                }
            }
        }
    }
}

data class FloatingObj(
    val id: Int,
    var x: Float,
    var y: Float,
    var layer: DepthLayer,
    val type: ObjectType,
    var size: Float,
    var speedX: Float,
    var speedY: Float,
    val freqX: Float,
    val freqY: Float,
    val phaseX: Float,
    val phaseY: Float,
    val ampX: Float,
    val ampY: Float,
    val breathFreq: Float,
    var rotX: Float,
    var rotY: Float,
    var rotZ: Float,
    val rotSpeedX: Float,
    val rotSpeedY: Float,
    val rotSpeedZ: Float,
    var colorVariant: Int,
    var baseColor: Color,
    var spawnAlpha: Float = 1f,
    var pushX: Float = 0f,
    var pushY: Float = 0f,
    var pushVx: Float = 0f,
    var pushVy: Float = 0f,
    var rotBurst: Float = 0f
)

data class BurstParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var alpha: Float,
    val scale: Float,
    val type: ObjectType
)

private data class SplitHalfParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rotZ: Float,
    var rotSpeed: Float,
    val size: Float,
    var alpha: Float,
    val color: Color,
    val isWhiteHalf: Boolean
)

private data class AmbientParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    val phase: Float,
    val speed: Float,
    val isTeal: Boolean
)

private data class FollowerParticle(
    var x: Float = -100f,
    var y: Float = -100f,
    val followRate: Float,
    val radius: Float,
    val offsetAngle: Float,
    val offsetDist: Float,
    var alpha: Float = 0f
)

private data class TouchRipple(
    val x: Float,
    val y: Float,
    var radius: Float,
    val maxRadius: Float,
    var alpha: Float,
    val strokeWidth: Float
)

@Composable
fun DawakInteractiveBackground(
    enabled: Boolean = true,
    preset: BackgroundPreset = BackgroundPreset.APP,
    isExiting: Boolean = false,
    isOverlayOpen: Boolean = false,
    animateObjects: Boolean = true,
    interactionState: BackgroundInteractionState? = null
) {
    val themeIsDark = LocalIsDarkTheme.current
    val isDark = if (preset == BackgroundPreset.SPLASH) true else themeIsDark

    if (!isDark && preset != BackgroundPreset.SPLASH) {
        LightPharmacyBackground(
            enabled = enabled && animateObjects,
            interactionState = interactionState
        )
        return
    }

    val darkBlend by animateFloatAsState(
        targetValue = if (isDark) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "bgThemeCrossFade"
    )
    val reducedMotion = rememberPrefersReducedMotion()
    val currentIsExiting by rememberUpdatedState(isExiting)
    val currentOverlayOpen by rememberUpdatedState(isOverlayOpen)

    val perfTier = com.example.ui.perf.DawakPerformanceManager.currentTier
    val isGlobalPaused = com.example.ui.perf.DawakPerformanceManager.shouldPauseBackgroundAnimations
    val qualityTier = BackgroundQualityTier.FULL

    val objectCount = com.example.ui.perf.DawakPerformanceManager.pillCountForTier(perfTier)
    val particleCount = com.example.ui.perf.DawakPerformanceManager.ambientParticleCountForTier(perfTier)

    val objects = remember(preset, objectCount) {
        val types = objectTypesForPreset(preset)
        val rand = Random(
            when (preset) {
                BackgroundPreset.SPLASH -> 77
                BackgroundPreset.MY_HEALTH -> 91
                BackgroundPreset.EMERGENCY -> 112
                BackgroundPreset.APP -> 42
            }
        )
        MutableList(objectCount) { i ->
            val layer = when {
                i < objectCount / 3 -> DepthLayer.FAR
                i < (objectCount * 2) / 3 -> DepthLayer.MIDDLE
                else -> DepthLayer.NEAR
            }
            var ox = rand.nextFloat()
            var oy = rand.nextFloat()
            if (preset == BackgroundPreset.SPLASH) {
                val dx = ox - 0.5f
                val dy = oy - 0.5f
                if (abs(dx) < 0.27f && abs(dy) < 0.17f) {
                    val angle = rand.nextFloat() * 2f * PI.toFloat()
                    ox = (0.5f + cos(angle) * (0.33f + rand.nextFloat() * 0.15f)).coerceIn(0.05f, 0.95f)
                    oy = (0.5f + sin(angle) * (0.25f + rand.nextFloat() * 0.20f)).coerceIn(0.05f, 0.95f)
                }
            }
            val driftAngle = rand.nextFloat() * 2f * PI.toFloat()
            val speedFactor = when (preset) {
                BackgroundPreset.MY_HEALTH -> 0.78f
                BackgroundPreset.EMERGENCY -> 0.85f
                else -> 1f
            }
            val baseSpeed = baseSpeedForLayer(layer, rand) * speedFactor
            val colorVariant = i % 5
            val itemType = types[i % types.size]
            FloatingObj(
                id = i,
                x = ox,
                y = oy,
                layer = layer,
                type = itemType,
                size = sizeForLayer(layer, rand),
                speedX = cos(driftAngle) * baseSpeed,
                speedY = sin(driftAngle) * baseSpeed,
                freqX = rand.nextFloat() * 0.65f + 0.35f,
                freqY = rand.nextFloat() * 0.60f + 0.32f,
                phaseX = rand.nextFloat() * 6.28f,
                phaseY = rand.nextFloat() * 6.28f,
                ampX = rand.nextFloat() * 0.016f + 0.008f,
                ampY = rand.nextFloat() * 0.016f + 0.008f,
                breathFreq = rand.nextFloat() * 1.1f + 0.7f,
                rotX = rand.nextFloat() * 2f * PI.toFloat(),
                rotY = rand.nextFloat() * 2f * PI.toFloat(),
                rotZ = rand.nextFloat() * 360f,
                rotSpeedX = (rand.nextFloat() - 0.5f) * 1.05f,
                rotSpeedY = (rand.nextFloat() - 0.5f) * 1.15f,
                rotSpeedZ = (rand.nextFloat() - 0.5f) * 24f,
                colorVariant = colorVariant,
                baseColor = colorForLayerAndVariant(layer, colorVariant, isDark, preset, itemType)
            )
        }
    }

    val ambientParticles = remember(particleCount) {
        val rand = Random(108)
        List(particleCount) { i ->
            val a = rand.nextFloat() * 2f * PI.toFloat()
            val spd = rand.nextFloat() * 0.016f + 0.006f
            AmbientParticle(
                x = rand.nextFloat(),
                y = rand.nextFloat(),
                vx = cos(a) * spd,
                vy = sin(a) * spd,
                radius = rand.nextFloat() * 3.5f + 2.2f,
                phase = rand.nextFloat() * 6.28f,
                speed = rand.nextFloat() * 1.6f + 0.9f,
                isTeal = i % 3 == 0
            )
        }
    }

    val followerParticles = remember(qualityTier) {
        val count = if (qualityTier == BackgroundQualityTier.FULL) 8 else 4
        List(count) { i ->
            FollowerParticle(
                followRate = 3.2f + i * 1.15f,
                radius = (4.8f - i * 0.35f).coerceAtLeast(2.0f),
                offsetAngle = i * (2f * PI.toFloat() / count),
                offsetDist = 14f + i * 4.5f
            )
        }
    }

    val burstParticles = remember { mutableStateListOf<BurstParticle>() }
    val splitHalves = remember { mutableStateListOf<SplitHalfParticle>() }
    val touchRipples = remember { mutableStateListOf<TouchRipple>() }
    val leafPath = remember { Path() }

    var timeAnim by remember { mutableFloatStateOf(0f) }
    var renderTick by remember { mutableIntStateOf(0) }
    var canvasWidthPx by remember { mutableFloatStateOf(1080f) }
    var canvasHeightPx by remember { mutableFloatStateOf(2200f) }
    var smoothedScrollParallax by remember { mutableFloatStateOf(0f) }

    val shouldPauseLoop = !enabled ||
        !animateObjects ||
        reducedMotion ||
        (preset != BackgroundPreset.SPLASH && isGlobalPaused) ||
        qualityTier == BackgroundQualityTier.STATIC

    if (shouldPauseLoop) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawBackgroundBase(
                preset = preset,
                darkBlend = darkBlend,
                timeAnim = timeAnim,
                pulseProgress = 1f
            )
            if (enabled && animateObjects && (reducedMotion || isGlobalPaused || qualityTier == BackgroundQualityTier.STATIC)) {
                val w = size.width
                val h = size.height
                drawAmbientLayer(objects, DepthLayer.FAR, 0f, w, h, 0f, 0f, 0f, preset, isDark, darkBlend, 1f, 0f, leafPath)
                drawAmbientLayer(objects, DepthLayer.MIDDLE, 0f, w, h, 0f, 0f, 0f, preset, isDark, darkBlend, 1f, 0f, leafPath)
                drawAmbientLayer(objects, DepthLayer.NEAR, 0f, w, h, 0f, 0f, 0f, preset, isDark, darkBlend, 1f, 0f, leafPath)
            }
        }
        return
    }

    // Shared 30Hz low-pass-filtered tilt sensor (automatically unregisters when paused or hidden)
    com.example.ui.perf.RememberSharedTiltSensor(enabled = !shouldPauseLoop && animateObjects)

    // Single animation loop capped at 30 fps (24 fps on LOW), lifting to 60 fps ONLY during active touch
    LaunchedEffect(preset, perfTier) {
        var lastTickNs = System.nanoTime()
        var nextSplitTimerSec = 5.5f // first capsule split soon, then every 8-12s

        while (true) {
            withFrameNanos { frameTime ->
                val isDirectTouch = interactionState?.isTouching == true ||
                    touchRipples.isNotEmpty() ||
                    burstParticles.isNotEmpty()
                val targetIntervalNs = com.example.ui.perf.DawakPerformanceManager.frameIntervalNanos(
                    tier = perfTier,
                    isDirectTouchActive = isDirectTouch
                )

                val elapsedSinceUpdateNs = frameTime - lastTickNs
                if (elapsedSinceUpdateNs < targetIntervalNs) {
                    return@withFrameNanos
                }
                lastTickNs = frameTime
                val realDt = (elapsedSinceUpdateNs / 1_000_000_000f).coerceIn(0.01f, 0.08f)

                // Pause drifting animation during fast scrolling, keyboard open, or when drawer/dialog is open
                val isPausedByUi = preset != BackgroundPreset.SPLASH &&
                    (currentOverlayOpen || BackgroundPerfMonitor.isFastScrolling || com.example.ui.perf.DawakPerformanceManager.shouldPauseBackgroundAnimations)
                val dt = if (isPausedByUi) 0f else realDt
                timeAnim += dt

                val w = canvasWidthPx.coerceAtLeast(320f)
                val h = canvasHeightPx.coerceAtLeast(640f)

                // Smooth scroll parallax interpolation
                smoothedScrollParallax += (BackgroundPerfMonitor.scrollParallaxOffsetY - smoothedScrollParallax) *
                    (realDt * 8f).coerceIn(0.05f, 1f)

                // Drain pending passive tap bursts & ripples from root window listener
                if (interactionState != null) {
                    while (interactionState.pendingRipples.isNotEmpty()) {
                        val pos = interactionState.pendingRipples.removeAt(0)
                        if (touchRipples.size < 10) {
                            touchRipples.add(
                                TouchRipple(
                                    x = pos.x,
                                    y = pos.y,
                                    radius = 10f,
                                    maxRadius = 190f,
                                    alpha = 0.34f,
                                    strokeWidth = 3.2f
                                )
                            )
                        }
                    }
                    while (interactionState.pendingBursts.isNotEmpty()) {
                        val pos = interactionState.pendingBursts.removeAt(0)
                        for (b in 0 until 7) {
                            val angle = Random.nextFloat() * 2f * PI.toFloat()
                            val speed = Random.nextFloat() * 3.6f + 1.4f
                            if (burstParticles.size < 40) {
                                burstParticles.add(
                                    BurstParticle(
                                        x = pos.x + (Random.nextFloat() - 0.5f) * 14f,
                                        y = pos.y + (Random.nextFloat() - 0.5f) * 14f,
                                        vx = cos(angle) * speed,
                                        vy = sin(angle) * speed - 2.6f,
                                        alpha = 1f,
                                        scale = Random.nextFloat() * 0.6f + 0.55f,
                                        type = if (b % 2 == 0) ObjectType.PLUS else ObjectType.BUBBLE
                                    )
                                )
                            }
                        }
                    }
                    while (interactionState.pendingImpulses.isNotEmpty()) {
                        val tapPos = interactionState.pendingImpulses.removeAt(0)
                        val tapRadius = 340f
                        for (i in objects.indices) {
                            val obj = objects[i]
                            val sx = obj.x * w + obj.pushX
                            val sy = obj.y * h + obj.pushY
                            val dx = sx - tapPos.x
                            val dy = sy - tapPos.y
                            val dist = hypot(dx, dy).coerceAtLeast(1f)
                            if (dist < tapRadius) {
                                val norm = (tapRadius - dist) / tapRadius
                                val layerBoost = when (obj.layer) {
                                    DepthLayer.FAR -> 0.55f
                                    DepthLayer.MIDDLE -> 0.90f
                                    DepthLayer.NEAR -> 1.25f
                                }
                                obj.pushVx += (dx / dist) * norm * 310f * layerBoost
                                obj.pushVy += (dy / dist) * norm * 310f * layerBoost
                                val spinDir = if ((obj.id % 2 == 0) xor (dx < 0f)) 1f else -1f
                                obj.rotBurst = (obj.rotBurst + spinDir * (26f + norm * 44f)).coerceIn(-95f, 95f)
                            }
                        }
                    }
                }

                val activeTouch = interactionState?.touchOffset

                // Update 3D floating pharmaceutical objects
                for (i in objects.indices) {
                    val obj = objects[i]

                    if (obj.spawnAlpha < 1f) {
                        obj.spawnAlpha = (obj.spawnAlpha + realDt * 0.65f).coerceAtMost(1f)
                    }

                    if (preset == BackgroundPreset.SPLASH) {
                        val dx = obj.x - 0.5f
                        val dy = obj.y - 0.5f
                        val radius = hypot(dx, dy).coerceAtLeast(0.08f)
                        val angle = atan2(dy, dx)

                        if (currentIsExiting) {
                            val outSpeed = when (obj.layer) {
                                DepthLayer.FAR -> 0.24f
                                DepthLayer.MIDDLE -> 0.36f
                                DepthLayer.NEAR -> 0.52f
                            }
                            obj.x += cos(angle) * outSpeed * dt
                            obj.y += sin(angle) * outSpeed * dt
                        } else {
                            val angularSpeed = when (obj.layer) {
                                DepthLayer.FAR -> 0.08f
                                DepthLayer.MIDDLE -> 0.13f
                                DepthLayer.NEAR -> 0.19f
                            }
                            val nextAngle = angle + angularSpeed * dt
                            val radialBreath = sin(timeAnim * 0.7f + obj.id) * 0.015f * dt
                            val targetR = (radius + radialBreath).coerceIn(0.24f, 0.68f)
                            obj.x = 0.5f + cos(nextAngle) * targetR
                            obj.y = 0.5f + sin(nextAngle) * targetR
                        }
                    } else {
                        // Organic noise/sine-combination drift in varied directions
                        val weaveX = (sin(timeAnim * obj.freqX + obj.phaseX) * 0.6f +
                            cos(timeAnim * obj.freqX * 1.7f + obj.phaseY) * 0.4f) * obj.ampX
                        val weaveY = (cos(timeAnim * obj.freqY + obj.phaseY) * 0.6f +
                            sin(timeAnim * obj.freqY * 1.5f + obj.phaseX) * 0.4f) * obj.ampY

                        obj.x += (obj.speedX + weaveX) * dt
                        obj.y += (obj.speedY + weaveY) * dt

                        // Re-enter from another side at a random depth when exiting screen
                        if (obj.x < -0.14f || obj.x > 1.14f || obj.y < -0.14f || obj.y > 1.14f) {
                            respawnObjectAtRandomEdge(obj, isDark, preset, Random)
                        }
                    }

                    // Smooth 3-axis rotation
                    obj.rotX += obj.rotSpeedX * dt
                    obj.rotY += obj.rotSpeedY * dt
                    obj.rotZ += obj.rotSpeedZ * dt
                    if (abs(obj.rotBurst) > 0.05f) {
                        obj.rotBurst *= (1f - realDt * 3.2f).coerceIn(0f, 1f)
                    } else {
                        obj.rotBurst = 0f
                    }

                    // Smooth spring repulsion from active finger touch (inside physics loop -> zero jitter!)
                    if (activeTouch != null) {
                        val screenX = obj.x * w + obj.pushX
                        val screenY = obj.y * h + obj.pushY
                        val dx = screenX - activeTouch.x
                        val dy = screenY - activeTouch.y
                        val dist = hypot(dx, dy)
                        val influenceRadius = 250f
                        if (dist in 1f..influenceRadius) {
                            val norm = (influenceRadius - dist) / influenceRadius
                            val layerBoost = when (obj.layer) {
                                DepthLayer.FAR -> 0.55f
                                DepthLayer.MIDDLE -> 0.90f
                                DepthLayer.NEAR -> 1.25f
                            }
                            val impulse = norm * norm * 880f * layerBoost * realDt
                            obj.pushVx += (dx / dist) * impulse
                            obj.pushVy += (dy / dist) * impulse
                        }
                    }

                    if (obj.pushX != 0f || obj.pushY != 0f || obj.pushVx != 0f || obj.pushVy != 0f) {
                        val stiffness = 18f
                        val damping = 5.8f
                        val ax = -stiffness * obj.pushX - damping * obj.pushVx
                        val ay = -stiffness * obj.pushY - damping * obj.pushVy
                        obj.pushVx += ax * realDt
                        obj.pushVy += ay * realDt
                        obj.pushX += obj.pushVx * realDt
                        obj.pushY += obj.pushVy * realDt
                        if (abs(obj.pushX) < 0.08f && abs(obj.pushY) < 0.08f &&
                            abs(obj.pushVx) < 0.25f && abs(obj.pushVy) < 0.25f
                        ) {
                            obj.pushX = 0f
                            obj.pushY = 0f
                            obj.pushVx = 0f
                            obj.pushVy = 0f
                        }
                    }
                }

                // Every 8 to 12 seconds, gently split a capsule into two halves that drift apart and fade
                nextSplitTimerSec -= realDt
                if (nextSplitTimerSec <= 0f) {
                    nextSplitTimerSec = 8f + Random.nextFloat() * 4f
                    val candidate = objects.firstOrNull {
                        it.type == ObjectType.CAPSULE &&
                            it.spawnAlpha >= 0.95f &&
                            it.x in 0.14f..0.86f &&
                            it.y in 0.16f..0.84f
                    }
                    if (candidate != null) {
                        val cx = candidate.x * w + candidate.pushX
                        val cy = candidate.y * h + candidate.pushY
                        val rad = candidate.rotZ * (PI.toFloat() / 180f)
                        val dirX = cos(rad)
                        val dirY = sin(rad)
                        val sepSpeed = 32f
                        splitHalves.add(
                            SplitHalfParticle(
                                x = cx - dirX * candidate.size * 0.22f,
                                y = cy - dirY * candidate.size * 0.22f,
                                vx = -dirX * sepSpeed + (Random.nextFloat() - 0.5f) * 14f,
                                vy = -dirY * sepSpeed - 10f,
                                rotZ = candidate.rotZ,
                                rotSpeed = -26f,
                                size = candidate.size,
                                alpha = candidate.baseColor.alpha.coerceAtLeast(0.45f),
                                color = candidate.baseColor,
                                isWhiteHalf = false
                            )
                        )
                        splitHalves.add(
                            SplitHalfParticle(
                                x = cx + dirX * candidate.size * 0.22f,
                                y = cy + dirY * candidate.size * 0.22f,
                                vx = dirX * sepSpeed + (Random.nextFloat() - 0.5f) * 14f,
                                vy = dirY * sepSpeed - 10f,
                                rotZ = candidate.rotZ,
                                rotSpeed = 26f,
                                size = candidate.size,
                                alpha = candidate.baseColor.alpha.coerceAtLeast(0.45f),
                                color = candidate.baseColor,
                                isWhiteHalf = true
                            )
                        )
                        // Respawn the capsule elsewhere gently fading in
                        candidate.x = 0.12f + Random.nextFloat() * 0.76f
                        candidate.y = 0.15f + Random.nextFloat() * 0.70f
                        candidate.pushX = 0f
                        candidate.pushY = 0f
                        candidate.pushVx = 0f
                        candidate.pushVy = 0f
                        candidate.spawnAlpha = 0f
                    }
                }

                // Update split capsule halves
                if (splitHalves.isNotEmpty()) {
                    val it = splitHalves.iterator()
                    while (it.hasNext()) {
                        val s = it.next()
                        s.x += s.vx * realDt
                        s.y += s.vy * realDt
                        s.vx *= (1f - realDt * 0.55f).coerceIn(0f, 1f)
                        s.vy *= (1f - realDt * 0.55f).coerceIn(0f, 1f)
                        s.rotZ += s.rotSpeed * realDt
                        s.alpha -= realDt * 0.30f
                        if (s.alpha <= 0f) it.remove()
                    }
                }

                // Update autonomous drifting pharmaceutical micro-particles
                for (i in ambientParticles.indices) {
                    val p = ambientParticles[i]
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    if (p.x < -0.05f) p.x = 1.05f
                    if (p.x > 1.05f) p.x = -0.05f
                    if (p.y < -0.05f) p.y = 1.05f
                    if (p.y > 1.05f) p.y = -0.05f
                }

                // Update delayed finger-following glowing particles
                for (i in followerParticles.indices) {
                    val fp = followerParticles[i]
                    if (activeTouch != null) {
                        val targetX = activeTouch.x + cos(fp.offsetAngle + timeAnim * 1.4f) * fp.offsetDist
                        val targetY = activeTouch.y + sin(fp.offsetAngle + timeAnim * 1.4f) * fp.offsetDist
                        if (fp.alpha <= 0.01f && fp.x < 0f) {
                            fp.x = activeTouch.x
                            fp.y = activeTouch.y
                        }
                        val step = (fp.followRate * realDt).coerceIn(0.04f, 0.55f)
                        fp.x += (targetX - fp.x) * step
                        fp.y += (targetY - fp.y) * step
                        fp.alpha = (fp.alpha + realDt * 4.5f).coerceAtMost(0.85f)
                    } else if (fp.alpha > 0f) {
                        fp.y -= 18f * realDt
                        fp.alpha = (fp.alpha - realDt * 1.5f).coerceAtLeast(0f)
                        if (fp.alpha <= 0f) {
                            fp.x = -100f
                            fp.y = -100f
                        }
                    }
                }

                // Update touch ripple rings
                if (touchRipples.isNotEmpty()) {
                    val it = touchRipples.iterator()
                    while (it.hasNext()) {
                        val r = it.next()
                        r.radius += 220f * realDt
                        r.alpha -= 0.42f * realDt
                        if (r.alpha <= 0f || r.radius >= r.maxRadius) it.remove()
                    }
                }

                // Update tap burst particles (mini bubbles and plus signs floating up & fading)
                if (burstParticles.isNotEmpty()) {
                    val it = burstParticles.iterator()
                    while (it.hasNext()) {
                        val b = it.next()
                        b.x += b.vx
                        b.y += b.vy
                        b.vy -= 0.08f
                        b.alpha -= realDt * 0.85f
                        if (b.alpha <= 0f) it.remove()
                    }
                }

                renderTick++
            }
        }
    }

    // Pure visual layer (zero blocking pointerInput — acts as pointer-events: none)
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION")
            renderTick

            val w = size.width
            val h = size.height
            canvasWidthPx = w
            canvasHeightPx = h

            val introFade = if (preset == BackgroundPreset.SPLASH) {
                (0.35f + timeAnim / 0.40f).coerceIn(0f, 1f)
            } else {
                1f
            }

            drawBackgroundBase(
                preset = preset,
                darkBlend = darkBlend,
                timeAnim = timeAnim,
                pulseProgress = introFade
            )

            // Ambient drifting pharmaceutical particles + faint molecular bond lines
            drawAmbientParticlesAndLinks(
                particles = ambientParticles,
                w = w,
                h = h,
                timeAnim = timeAnim,
                introFade = introFade,
                darkBlend = darkBlend,
                preset = preset
            )

            val activeTouch = interactionState?.touchOffset
            val sharedTx = com.example.ui.perf.DawakPerformanceManager.sharedTiltX
            val sharedTy = com.example.ui.perf.DawakPerformanceManager.sharedTiltY
            val effectiveTiltX = if (abs(sharedTx) > 0.001f || abs(sharedTy) > 0.001f) {
                sharedTx
            } else {
                activeTouch?.let { ((it.x / w) - 0.5f) * 2f } ?: 0f
            }
            val effectiveTiltY = if (abs(sharedTx) > 0.001f || abs(sharedTy) > 0.001f) {
                sharedTy
            } else {
                activeTouch?.let { ((it.y / h) - 0.5f) * 2f } ?: 0f
            }

            val scrollShift = if (preset == BackgroundPreset.APP || preset == BackgroundPreset.EMERGENCY) {
                smoothedScrollParallax
            } else {
                0f
            }

            // Three depth layers rendered back-to-front with zero per-frame List allocations
            drawAmbientLayer(objects, DepthLayer.FAR, 7.dp.toPx(), w, h, effectiveTiltX, effectiveTiltY, scrollShift * 0.35f, preset, isDark, darkBlend, introFade, timeAnim, leafPath)
            drawAmbientLayer(objects, DepthLayer.MIDDLE, 16.dp.toPx(), w, h, effectiveTiltX, effectiveTiltY, scrollShift * 0.70f, preset, isDark, darkBlend, introFade, timeAnim, leafPath)
            drawAmbientLayer(objects, DepthLayer.NEAR, 28.dp.toPx(), w, h, effectiveTiltX, effectiveTiltY, scrollShift * 1.15f, preset, isDark, darkBlend, introFade, timeAnim, leafPath)

            // Capsule split halves drifting apart and fading
            for (i in splitHalves.indices) {
                val s = splitHalves[i]
                rotate(degrees = s.rotZ, pivot = Offset(s.x, s.y)) {
                    val halfW = s.size * 0.5f
                    val halfH = s.size * 0.5f
                    val color = if (s.isWhiteHalf) {
                        Color.White.copy(alpha = s.alpha.coerceIn(0f, 1f))
                    } else {
                        s.color.copy(alpha = s.alpha.coerceIn(0f, 1f))
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(s.x - halfW * 0.5f, s.y - halfH * 0.5f),
                        size = Size(halfW, halfH),
                        cornerRadius = CornerRadius(halfH * 0.5f)
                    )
                }
            }

            // Touch ripples & light-wave rings
            for (i in touchRipples.indices) {
                val r = touchRipples[i]
                val ringColor = if (isDark) DawakBrightBlue.copy(alpha = r.alpha) else DawakPrimaryBlue.copy(alpha = r.alpha * 0.85f)
                drawCircle(
                    color = ringColor,
                    radius = r.radius,
                    center = Offset(r.x, r.y),
                    style = Stroke(width = r.strokeWidth)
                )
            }

            // Active touch glow wave
            activeTouch?.let { touch ->
                val waveRadius = 46.dp.toPx() + 8.dp.toPx() * sin(timeAnim * 5f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            DawakBrightBlue.copy(alpha = if (isDark) 0.26f else 0.16f),
                            DawakSkyBlue.copy(alpha = if (isDark) 0.10f else 0.06f),
                            Color.Transparent
                        ),
                        center = touch,
                        radius = waveRadius
                    ),
                    radius = waveRadius,
                    center = touch
                )
            }

            // Delayed glowing finger-follower particles
            for (i in followerParticles.indices) {
                val fp = followerParticles[i]
                if (fp.alpha > 0.02f && fp.x >= 0f) {
                    val glowCol = if (isDark) DawakSkyBlue else DawakBrightBlue
                    drawCircle(
                        color = glowCol.copy(alpha = fp.alpha * 0.35f),
                        radius = fp.radius * 2.4f,
                        center = Offset(fp.x, fp.y)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = fp.alpha * 0.90f),
                        radius = fp.radius,
                        center = Offset(fp.x, fp.y)
                    )
                }
            }

            // Tap bursts (mini bubbles & plus signs)
            for (i in burstParticles.indices) {
                val p = burstParticles[i]
                val pColor = if (isDark) DawakSkyBlue.copy(alpha = p.alpha) else DawakPrimaryBlue.copy(alpha = p.alpha)
                if (p.type == ObjectType.PLUS) {
                    drawPlus(Offset(p.x, p.y), 14f * p.scale, pColor)
                } else {
                    drawCircle(color = pColor.copy(alpha = p.alpha * 0.45f), radius = 9.5f * p.scale, center = Offset(p.x, p.y))
                    drawCircle(color = pColor, radius = 9.5f * p.scale, center = Offset(p.x, p.y), style = Stroke(width = 1.6f))
                }
            }
        }
    }
}

private fun baseSpeedForLayer(layer: DepthLayer, rand: Random): Float = when (layer) {
    DepthLayer.FAR -> rand.nextFloat() * 0.012f + 0.008f
    DepthLayer.MIDDLE -> rand.nextFloat() * 0.018f + 0.014f
    DepthLayer.NEAR -> rand.nextFloat() * 0.024f + 0.018f
}

private fun sizeForLayer(layer: DepthLayer, rand: Random): Float = when (layer) {
    DepthLayer.FAR -> rand.nextFloat() * 14f + 18f
    DepthLayer.MIDDLE -> rand.nextFloat() * 18f + 30f
    DepthLayer.NEAR -> rand.nextFloat() * 24f + 44f
}

internal fun objectTypesForPreset(preset: BackgroundPreset): Array<ObjectType> = when (preset) {
    BackgroundPreset.MY_HEALTH -> arrayOf(
        ObjectType.CAPSULE,
        ObjectType.PLUS,
        ObjectType.TABLET,
        ObjectType.LEAF,
        ObjectType.BLISTER,
        ObjectType.BOTTLE,
        ObjectType.MOLECULE,
        ObjectType.DROP,
        ObjectType.CAPSULE,
        ObjectType.PLUS,
        ObjectType.BUBBLE,
        ObjectType.LEAF,
        ObjectType.TABLET,
        ObjectType.BOTTLE,
        ObjectType.DROP,
        ObjectType.MOLECULE
    )
    BackgroundPreset.EMERGENCY -> arrayOf(
        ObjectType.CAPSULE,
        ObjectType.PLUS,
        ObjectType.TABLET,
        ObjectType.BOTTLE,
        ObjectType.SYRINGE,
        ObjectType.BLISTER,
        ObjectType.CAPSULE,
        ObjectType.PLUS,
        ObjectType.MOLECULE,
        ObjectType.DROP,
        ObjectType.TABLET,
        ObjectType.BOTTLE,
        ObjectType.SYRINGE,
        ObjectType.PLUS,
        ObjectType.BLISTER,
        ObjectType.BUBBLE
    )
    else -> arrayOf(
        ObjectType.CAPSULE,
        ObjectType.TABLET,
        ObjectType.MOLECULE,
        ObjectType.SYRINGE,
        ObjectType.BOTTLE,
        ObjectType.BLISTER,
        ObjectType.DROP,
        ObjectType.LEAF,
        ObjectType.BUBBLE,
        ObjectType.CAPSULE,
        ObjectType.TABLET,
        ObjectType.MOLECULE,
        ObjectType.SYRINGE,
        ObjectType.DROP,
        ObjectType.BOTTLE,
        ObjectType.LEAF
    )
}

internal fun colorForLayerAndVariant(
    layer: DepthLayer,
    variant: Int,
    isDark: Boolean,
    preset: BackgroundPreset = BackgroundPreset.APP,
    type: ObjectType = ObjectType.CAPSULE
): Color {
    if (preset == BackgroundPreset.EMERGENCY && (variant % 5 == 4 || (type == ObjectType.PLUS && variant % 2 == 1))) {
        val redAlpha = if (isDark) {
            when (layer) {
                DepthLayer.FAR -> 0.14f
                DepthLayer.MIDDLE -> 0.24f
                DepthLayer.NEAR -> 0.34f
            }
        } else {
            when (layer) {
                DepthLayer.FAR -> 0.12f
                DepthLayer.MIDDLE -> 0.19f
                DepthLayer.NEAR -> 0.26f
            }
        }
        return StatusError.copy(alpha = redAlpha)
    }
    return if (isDark) {
        val layerAlpha = when (layer) {
            DepthLayer.FAR -> 0.16f
            DepthLayer.MIDDLE -> 0.32f
            DepthLayer.NEAR -> 0.50f
        }
        when (variant % 5) {
            0 -> DawakBrightBlue.copy(alpha = layerAlpha)
            1 -> DawakSkyBlue.copy(alpha = layerAlpha * 0.90f)
            2 -> Color.White.copy(alpha = layerAlpha * 0.85f)
            3 -> AccentRoyalCyan.copy(alpha = layerAlpha * 0.85f)
            else -> DawakPrimaryBlue.copy(alpha = (layerAlpha * 1.15f).coerceAtMost(0.62f))
        }
    } else {
        // Light mode: #258BE8, #1264A3, #8FBCE6, white, turquoise at calm 15–35% opacity
        val layerAlpha = when (layer) {
            DepthLayer.FAR -> 0.16f
            DepthLayer.MIDDLE -> 0.24f
            DepthLayer.NEAR -> 0.34f
        }
        when (variant % 5) {
            0 -> DawakBrightBlue.copy(alpha = layerAlpha)                // #258BE8
            1 -> DawakPrimaryBlue.copy(alpha = layerAlpha * 0.92f)       // #1264A3
            2 -> LightBgMidBlue.copy(alpha = (layerAlpha * 1.02f).coerceAtMost(0.35f)) // #8FBCE6
            3 -> AccentTurquoise.copy(alpha = layerAlpha * 0.95f)        // Turquoise
            else -> Color.White.copy(alpha = (layerAlpha * 1.02f).coerceAtMost(0.35f)) // Crisp White
        }
    }
}

private fun respawnObjectAtRandomEdge(
    obj: FloatingObj,
    isDark: Boolean,
    preset: BackgroundPreset,
    rand: Random
) {
    val newLayer = when (rand.nextInt(3)) {
        0 -> DepthLayer.FAR
        1 -> DepthLayer.MIDDLE
        else -> DepthLayer.NEAR
    }
    obj.layer = newLayer
    obj.size = sizeForLayer(newLayer, rand)
    obj.baseColor = colorForLayerAndVariant(newLayer, obj.colorVariant, isDark, preset, obj.type)
    obj.pushX = 0f
    obj.pushY = 0f
    obj.pushVx = 0f
    obj.pushVy = 0f
    obj.rotBurst = 0f
    obj.spawnAlpha = 0f

    val speedFactor = when (preset) {
        BackgroundPreset.MY_HEALTH -> 0.78f
        BackgroundPreset.EMERGENCY -> 0.85f
        else -> 1f
    }
    val speed = baseSpeedForLayer(newLayer, rand) * speedFactor
    val edge = rand.nextInt(4)
    val inwardAngle = when (edge) {
        0 -> { // bottom -> drift up-ish
            obj.x = 0.08f + rand.nextFloat() * 0.84f
            obj.y = 1.09f
            -PI.toFloat() * 0.5f + (rand.nextFloat() - 0.5f) * 0.9f
        }
        1 -> { // top -> drift down-ish
            obj.x = 0.08f + rand.nextFloat() * 0.84f
            obj.y = -0.09f
            PI.toFloat() * 0.5f + (rand.nextFloat() - 0.5f) * 0.9f
        }
        2 -> { // left -> drift right-ish
            obj.x = -0.09f
            obj.y = 0.10f + rand.nextFloat() * 0.80f
            (rand.nextFloat() - 0.5f) * 0.9f
        }
        else -> { // right -> drift left-ish
            obj.x = 1.09f
            obj.y = 0.10f + rand.nextFloat() * 0.80f
            PI.toFloat() + (rand.nextFloat() - 0.5f) * 0.9f
        }
    }
    obj.speedX = cos(inwardAngle) * speed
    obj.speedY = sin(inwardAngle) * speed
}

private fun DrawScope.drawAmbientParticlesAndLinks(
    particles: List<AmbientParticle>,
    w: Float,
    h: Float,
    timeAnim: Float,
    introFade: Float,
    darkBlend: Float,
    preset: BackgroundPreset
) {
    if (particles.isEmpty()) return
    val maxDistPx = 110.dp.toPx()
    val linkBase = lerp(DawakPrimaryBlue, DawakSkyBlue, darkBlend)
    for (i in particles.indices) {
        val p = particles[i]
        val px = p.x * w
        val py = p.y * h
        if (preset == BackgroundPreset.SPLASH && abs(p.x - 0.5f) < 0.25f && abs(p.y - 0.5f) < 0.16f) {
            continue
        }
        val calmFactor = if (preset == BackgroundPreset.APP || preset == BackgroundPreset.EMERGENCY) {
            calmZoneMultiplier(p.x, p.y)
        } else {
            1f
        }
        val pulse = (0.45f + 0.55f * ((sin(timeAnim * p.speed + p.phase) + 1f) * 0.5f)) * introFade * calmFactor
        val lightDot = if (preset == BackgroundPreset.EMERGENCY && p.isTeal) {
            StatusError.copy(alpha = 0.20f * pulse)
        } else if (p.isTeal) {
            AccentTurquoise.copy(alpha = 0.28f * pulse)
        } else {
            DawakBrightBlue.copy(alpha = 0.24f * pulse)
        }
        val darkDot = if (preset == BackgroundPreset.EMERGENCY && p.isTeal) {
            StatusError.copy(alpha = 0.30f * pulse)
        } else if (p.isTeal) {
            AccentRoyalCyan.copy(alpha = 0.44f * pulse)
        } else {
            DawakSkyBlue.copy(alpha = 0.45f * pulse)
        }
        val dotColor = lerp(lightDot, darkDot, darkBlend)
        drawCircle(
            color = dotColor.copy(alpha = dotColor.alpha * 0.35f),
            radius = p.radius * 2.5f,
            center = Offset(px, py)
        )
        drawCircle(
            color = dotColor,
            radius = p.radius,
            center = Offset(px, py)
        )

        // Subtle molecular lines between nearby particles
        for (j in i + 1 until particles.size) {
            val q = particles[j]
            val qx = q.x * w
            val qy = q.y * h
            val d = hypot(px - qx, py - qy)
            if (d < maxDistPx) {
                val linkAlpha = (1f - d / maxDistPx) * 0.16f * introFade * calmFactor
                drawLine(
                    color = linkBase.copy(alpha = linkAlpha),
                    start = Offset(px, py),
                    end = Offset(qx, qy),
                    strokeWidth = 1.2f
                )
            }
        }
    }
}

/**
 * Calm reading zone in center of the screen (~44% strength) with fuller ambient depth around edges.
 */
private fun calmZoneMultiplier(normX: Float, normY: Float): Float {
    val verticalEdgeCalm = when {
        normY < 0.09f -> 0.45f + (normY / 0.09f).coerceIn(0f, 1f) * 0.55f
        normY > 0.90f -> 0.45f + ((1f - normY) / 0.10f).coerceIn(0f, 1f) * 0.55f
        else -> 1f
    }
    val distFromCenter = hypot((normX - 0.5f) / 0.5f, (normY - 0.5f) / 0.5f).coerceIn(0f, 1.4f)
    val centerCalm = (0.44f + 0.56f * (distFromCenter / 0.95f).coerceIn(0f, 1f))
    return (verticalEdgeCalm * centerCalm).coerceIn(0.28f, 1f)
}

private fun DrawScope.drawAmbientLayer(
    allObjects: List<FloatingObj>,
    targetLayer: DepthLayer,
    parallaxAmp: Float,
    w: Float,
    h: Float,
    effectiveTiltX: Float,
    effectiveTiltY: Float,
    scrollShiftPx: Float,
    preset: BackgroundPreset,
    isDark: Boolean,
    darkBlend: Float,
    introFade: Float,
    timeAnim: Float,
    leafPath: Path
) {
    for (i in allObjects.indices) {
        val obj = allObjects[i]
        if (obj.layer != targetLayer) continue

        var cx = obj.x * w + effectiveTiltX * parallaxAmp
        var cy = obj.y * h + effectiveTiltY * parallaxAmp + scrollShiftPx

        if (preset == BackgroundPreset.SPLASH) {
            val dxCenter = cx - w * 0.5f
            val dyCenter = cy - h * 0.5f
            val clearRx = w * 0.28f
            val clearRy = h * 0.17f
            val normDist = hypot(dxCenter / clearRx, dyCenter / clearRy)
            if (normDist < 1f) {
                val angle = atan2(dyCenter, dxCenter)
                cx = w * 0.5f + cos(angle) * clearRx
                cy = h * 0.5f + sin(angle) * clearRy
            }
        }

        cx += obj.pushX
        cy += obj.pushY

        val calmAlpha = if (preset == BackgroundPreset.APP || preset == BackgroundPreset.EMERGENCY) {
            calmZoneMultiplier(cx / w, cy / h)
        } else {
            1f
        }
        val effectiveAlpha = introFade * obj.spawnAlpha * calmAlpha
        val blendedColor = lerp(
            colorForLayerAndVariant(obj.layer, obj.colorVariant, isDark = false, preset = preset, type = obj.type),
            colorForLayerAndVariant(obj.layer, obj.colorVariant, isDark = true, preset = preset, type = obj.type),
            darkBlend
        )

        drawObject(
            obj = obj,
            cx = cx,
            cy = cy,
            isDark = isDark,
            resolvedColor = blendedColor,
            alphaMultiplier = effectiveAlpha,
            breathPhase = timeAnim * obj.breathFreq + obj.id,
            leafPath = leafPath
        )
    }
}

private fun DrawScope.drawBackgroundBase(
    preset: BackgroundPreset,
    darkBlend: Float,
    timeAnim: Float,
    pulseProgress: Float
) {
    val w = size.width
    val h = size.height

    if (preset == BackgroundPreset.SPLASH) {
        // Splash: vertical gradient #082B50 -> #1264A3 with glowing center halo
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(DawakDarkNavy, DawakPrimaryBlue)
            )
        )
        val iconGlowCenter = Offset(w * 0.5f, h * 0.44f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(DawakBrightBlue.copy(alpha = 0.34f), Color.Transparent),
                center = iconGlowCenter,
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = iconGlowCenter
        )
        if (pulseProgress < 1f) {
            val pulseRadius = w * (0.12f + 0.68f * pulseProgress)
            val pulseAlpha = (1f - pulseProgress) * 0.24f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(DawakSkyBlue.copy(alpha = pulseAlpha), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = pulseRadius
                ),
                radius = pulseRadius,
                center = Offset(w * 0.5f, h * 0.5f)
            )
        }
    } else {
        // Light Mode: #F4F9FF to #E3EFFF gradient cross-faded with Dark (#082B50 -> #041A33)
        val lightTop = Color(0xFFF4F9FF)
        val lightBottom = Color(0xFFE3EFFF)
        val topColor = lerp(lightTop, DawakDarkNavy, darkBlend)
        val bottomColor = lerp(lightBottom, DawakDeepestNavy, darkBlend)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(topColor, bottomColor)
            )
        )
        // Decorative soft 3D pharmacy shapes in Light Mode near screen edges at 8-12% alpha
        if (darkBlend < 0.9f) {
            val decoAlpha = (0.10f * (1f - darkBlend))
            // Top-left soft cross/pill shape
            drawCircle(
                color = DawakPrimaryBlue.copy(alpha = decoAlpha),
                radius = w * 0.22f,
                center = Offset(w * 0.08f, h * 0.12f)
            )
            // Top-right soft bottle shape
            drawCircle(
                color = DawakBrightBlue.copy(alpha = decoAlpha * 0.9f),
                radius = w * 0.25f,
                center = Offset(w * 0.92f, h * 0.22f)
            )
            // Bottom-left soft capsule shape
            drawCircle(
                color = DawakPrimaryBlue.copy(alpha = decoAlpha * 0.85f),
                radius = w * 0.28f,
                center = Offset(w * 0.12f, h * 0.85f)
            )
            // Bottom-right soft cross
            drawCircle(
                color = DawakBrightBlue.copy(alpha = decoAlpha),
                radius = w * 0.24f,
                center = Offset(w * 0.88f, h * 0.82f)
            )
        }
        val blob1X = w * (0.50f + 0.20f * sin(timeAnim * 0.20f))
        val blob1Y = h * (0.30f + 0.16f * cos(timeAnim * 0.16f))
        val blob1Alpha = 0.12f + 0.08f * darkBlend
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(DawakBrightBlue.copy(alpha = blob1Alpha), Color.Transparent),
                center = Offset(blob1X, blob1Y),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(blob1X, blob1Y)
        )
        val blob2X = w * (0.45f + 0.20f * cos(timeAnim * 0.15f))
        val blob2Y = h * (0.74f + 0.14f * sin(timeAnim * 0.18f))
        val blob2Color = lerp(LightBgMidBlue, DawakPrimaryBlue, darkBlend)
        val blob2Alpha = 0.14f + 0.12f * darkBlend
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(blob2Color.copy(alpha = blob2Alpha), Color.Transparent),
                center = Offset(blob2X, blob2Y),
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = Offset(blob2X, blob2Y)
        )
        if (preset == BackgroundPreset.EMERGENCY) {
            val emCenter = Offset(w * 0.82f, h * 0.18f)
            val emAlpha = (0.045f + 0.018f * sin(timeAnim * 0.85f)) * (0.72f + 0.28f * darkBlend)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(StatusError.copy(alpha = emAlpha), Color.Transparent),
                    center = emCenter,
                    radius = w * 0.56f
                ),
                radius = w * 0.56f,
                center = emCenter
            )
        }
    }
}

private fun DrawScope.drawObject(
    obj: FloatingObj,
    cx: Float,
    cy: Float,
    isDark: Boolean,
    resolvedColor: Color,
    alphaMultiplier: Float,
    breathPhase: Float,
    leafPath: Path
) {
    val breathScale = 1f + 0.05f * sin(breathPhase)
    val scale3DX = (0.54f + 0.46f * abs(cos(obj.rotY))) * breathScale
    val scale3DY = (0.54f + 0.46f * abs(cos(obj.rotX))) * breathScale
    val drawColor = resolvedColor.copy(alpha = (resolvedColor.alpha * alphaMultiplier).coerceIn(0f, 1f))
    if (drawColor.alpha <= 0.01f) return

    val glossShiftX = sin(obj.rotY) * obj.size * 0.16f
    val glossShiftY = sin(obj.rotX) * obj.size * 0.12f

    if (obj.layer == DepthLayer.FAR) {
        drawCircle(
            color = drawColor.copy(alpha = drawColor.alpha * 0.28f),
            radius = obj.size * 0.56f,
            center = Offset(cx, cy)
        )
    }

    if (obj.layer == DepthLayer.NEAR) {
        val shadowColor = if (isDark) Color(0xFF020D1C).copy(alpha = drawColor.alpha * 0.42f)
        else DawakPrimaryBlue.copy(alpha = drawColor.alpha * 0.16f)
        drawCircle(
            color = shadowColor,
            radius = obj.size * 0.44f,
            center = Offset(cx + 4.dp.toPx(), cy + 6.dp.toPx())
        )
    }

    rotate(degrees = obj.rotZ + obj.rotBurst, pivot = Offset(cx, cy)) {
        scale(scaleX = scale3DX, scaleY = scale3DY, pivot = Offset(cx, cy)) {
            when (obj.type) {
                ObjectType.CAPSULE -> {
                    val leftColor = drawColor
                    val rightColor = if (isDark) {
                        Color.White.copy(alpha = (drawColor.alpha * 1.45f).coerceAtMost(0.88f))
                    } else {
                        DawakSkyBlue.copy(alpha = (drawColor.alpha * 1.35f).coerceAtMost(0.86f))
                    }
                    drawRoundRect(
                        color = leftColor,
                        topLeft = Offset(cx - obj.size * 0.5f, cy - obj.size * 0.25f),
                        size = Size(obj.size, obj.size * 0.5f),
                        cornerRadius = CornerRadius(obj.size * 0.25f)
                    )
                    drawRoundRect(
                        color = rightColor,
                        topLeft = Offset(cx, cy - obj.size * 0.25f),
                        size = Size(obj.size * 0.5f, obj.size * 0.5f),
                        cornerRadius = CornerRadius(obj.size * 0.25f)
                    )
                    drawLine(
                        color = DawakDarkNavy.copy(alpha = drawColor.alpha * 0.45f),
                        start = Offset(cx, cy - obj.size * 0.24f),
                        end = Offset(cx, cy + obj.size * 0.24f),
                        strokeWidth = 1.6f
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = (drawColor.alpha * 0.90f).coerceAtMost(0.55f)),
                        radius = obj.size * 0.11f,
                        center = Offset(cx - obj.size * 0.20f + glossShiftX, cy - obj.size * 0.08f + glossShiftY)
                    )
                }

                ObjectType.TABLET -> {
                    drawCircle(color = drawColor, radius = obj.size * 0.40f, center = Offset(cx, cy))
                    drawCircle(
                        color = Color.White.copy(alpha = (drawColor.alpha * 0.55f).coerceAtMost(0.45f)),
                        radius = obj.size * 0.37f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.6f)
                    )
                    drawLine(
                        color = if (isDark) Color.White.copy(alpha = drawColor.alpha * 1.25f)
                        else DawakDarkNavy.copy(alpha = drawColor.alpha * 0.78f),
                        start = Offset(cx - obj.size * 0.25f, cy),
                        end = Offset(cx + obj.size * 0.25f, cy),
                        strokeWidth = 2.2f
                    )
                    if (obj.layer == DepthLayer.NEAR) {
                        drawCircle(
                            color = Color.White.copy(alpha = (drawColor.alpha * 0.65f).coerceAtMost(0.42f)),
                            radius = obj.size * 0.09f,
                            center = Offset(cx - obj.size * 0.14f + glossShiftX, cy - obj.size * 0.14f + glossShiftY)
                        )
                    }
                }

                ObjectType.BLISTER -> {
                    drawRoundRect(
                        color = drawColor.copy(alpha = drawColor.alpha * 0.50f),
                        topLeft = Offset(cx - obj.size * 0.52f, cy - obj.size * 0.34f),
                        size = Size(obj.size * 1.04f, obj.size * 0.68f),
                        cornerRadius = CornerRadius(obj.size * 0.14f),
                        style = Stroke(width = 1.8f)
                    )
                    for (ix in -1..1) {
                        drawCircle(
                            color = drawColor,
                            radius = obj.size * 0.11f,
                            center = Offset(cx + ix * obj.size * 0.28f, cy - 0.14f * obj.size)
                        )
                        drawCircle(
                            color = drawColor,
                            radius = obj.size * 0.11f,
                            center = Offset(cx + ix * obj.size * 0.28f, cy + 0.14f * obj.size)
                        )
                    }
                }

                ObjectType.BOTTLE -> {
                    val bottleTint = AccentRoyalBottle.copy(alpha = (drawColor.alpha * 0.85f).coerceAtMost(0.52f))
                    drawRoundRect(
                        color = bottleTint,
                        topLeft = Offset(cx - obj.size * 0.26f, cy - obj.size * 0.34f),
                        size = Size(obj.size * 0.52f, obj.size * 0.72f),
                        cornerRadius = CornerRadius(obj.size * 0.10f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = (drawColor.alpha * 1.45f).coerceAtMost(0.84f)),
                        topLeft = Offset(cx - obj.size * 0.16f, cy - obj.size * 0.51f),
                        size = Size(obj.size * 0.32f, obj.size * 0.20f),
                        cornerRadius = CornerRadius(obj.size * 0.05f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = (drawColor.alpha * 0.65f).coerceAtMost(0.45f)),
                        topLeft = Offset(cx - obj.size * 0.20f, cy - obj.size * 0.12f),
                        size = Size(obj.size * 0.40f, obj.size * 0.28f),
                        cornerRadius = CornerRadius(obj.size * 0.04f)
                    )
                }

                ObjectType.SYRINGE -> {
                    val barrelLen = obj.size * 0.66f
                    val barrelH = obj.size * 0.24f
                    val barrelLeft = cx - obj.size * 0.22f
                    // Plunger shaft
                    drawLine(
                        color = drawColor.copy(alpha = (drawColor.alpha * 1.1f).coerceAtMost(0.75f)),
                        start = Offset(barrelLeft - obj.size * 0.22f, cy),
                        end = Offset(barrelLeft, cy),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = drawColor,
                        start = Offset(barrelLeft - obj.size * 0.22f, cy - barrelH * 0.55f),
                        end = Offset(barrelLeft - obj.size * 0.22f, cy + barrelH * 0.55f),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round
                    )
                    // Barrel body
                    drawRoundRect(
                        color = drawColor.copy(alpha = drawColor.alpha * 0.72f),
                        topLeft = Offset(barrelLeft, cy - barrelH * 0.5f),
                        size = Size(barrelLen, barrelH),
                        cornerRadius = CornerRadius(barrelH * 0.25f)
                    )
                    // Medicine fill + graduation ticks
                    drawRoundRect(
                        color = AccentTurquoise.copy(alpha = (drawColor.alpha * 0.95f).coerceAtMost(0.55f)),
                        topLeft = Offset(barrelLeft + barrelLen * 0.28f, cy - barrelH * 0.38f),
                        size = Size(barrelLen * 0.62f, barrelH * 0.76f),
                        cornerRadius = CornerRadius(barrelH * 0.18f)
                    )
                    // Needle
                    drawLine(
                        color = drawColor.copy(alpha = (drawColor.alpha * 1.15f).coerceAtMost(0.80f)),
                        start = Offset(barrelLeft + barrelLen, cy),
                        end = Offset(barrelLeft + barrelLen + obj.size * 0.28f, cy),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                }

                ObjectType.DROP -> {
                    leafPath.reset()
                    val r = obj.size * 0.36f
                    leafPath.moveTo(cx, cy - r * 1.25f)
                    leafPath.cubicTo(
                        cx + r * 0.95f, cy - r * 0.15f,
                        cx + r, cy + r * 0.95f,
                        cx, cy + r
                    )
                    leafPath.cubicTo(
                        cx - r, cy + r * 0.95f,
                        cx - r * 0.95f, cy - r * 0.15f,
                        cx, cy - r * 1.25f
                    )
                    drawPath(path = leafPath, color = drawColor)
                    drawCircle(
                        color = Color.White.copy(alpha = (drawColor.alpha * 1.25f).coerceAtMost(0.65f)),
                        radius = obj.size * 0.08f,
                        center = Offset(cx - r * 0.28f + glossShiftX * 0.4f, cy + r * 0.18f + glossShiftY * 0.4f)
                    )
                }

                ObjectType.PLUS -> {
                    drawPlus(Offset(cx, cy), obj.size * 0.64f, drawColor)
                }

                ObjectType.LEAF -> {
                    leafPath.reset()
                    leafPath.moveTo(cx, cy - obj.size * 0.42f)
                    leafPath.quadraticTo(cx + obj.size * 0.40f, cy, cx, cy + obj.size * 0.42f)
                    leafPath.quadraticTo(cx - obj.size * 0.40f, cy, cx, cy - obj.size * 0.42f)
                    drawPath(path = leafPath, color = drawColor)
                    drawLine(
                        color = Color.White.copy(alpha = drawColor.alpha * 0.55f),
                        start = Offset(cx, cy - obj.size * 0.28f),
                        end = Offset(cx, cy + obj.size * 0.28f),
                        strokeWidth = 1.5f
                    )
                }

                ObjectType.MOLECULE -> {
                    val p1 = Offset(cx - obj.size * 0.28f, cy - obj.size * 0.10f)
                    val p2 = Offset(cx + obj.size * 0.26f, cy - obj.size * 0.14f)
                    val p3 = Offset(cx, cy + obj.size * 0.24f)
                    val p4 = Offset(cx + obj.size * 0.36f, cy + obj.size * 0.22f)
                    drawLine(color = drawColor.copy(alpha = drawColor.alpha * 0.72f), start = p1, end = p2, strokeWidth = 1.8f)
                    drawLine(color = drawColor.copy(alpha = drawColor.alpha * 0.72f), start = p2, end = p3, strokeWidth = 1.8f)
                    drawLine(color = drawColor.copy(alpha = drawColor.alpha * 0.72f), start = p3, end = p1, strokeWidth = 1.8f)
                    drawLine(color = drawColor.copy(alpha = drawColor.alpha * 0.60f), start = p2, end = p4, strokeWidth = 1.5f)
                    drawCircle(color = drawColor, radius = obj.size * 0.13f, center = p1)
                    drawCircle(color = drawColor, radius = obj.size * 0.11f, center = p2)
                    drawCircle(color = drawColor, radius = obj.size * 0.12f, center = p3)
                    drawCircle(color = AccentRoyalCyan.copy(alpha = drawColor.alpha), radius = obj.size * 0.09f, center = p4)
                }

                ObjectType.BUBBLE -> {
                    drawCircle(
                        color = DawakSkyBlue.copy(alpha = drawColor.alpha * 0.45f),
                        radius = obj.size * 0.36f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = (drawColor.alpha * 0.85f).coerceAtMost(0.58f)),
                        radius = obj.size * 0.36f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.6f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = (drawColor.alpha * 0.90f).coerceAtMost(0.60f)),
                        radius = obj.size * 0.09f,
                        center = Offset(cx - obj.size * 0.14f + glossShiftX * 0.5f, cy - obj.size * 0.14f + glossShiftY * 0.5f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawPlus(center: Offset, size: Float, color: Color) {
    val thickness = size * 0.28f
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - thickness * 0.5f, center.y - size * 0.5f),
        size = Size(thickness, size),
        cornerRadius = CornerRadius(thickness * 0.45f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - size * 0.5f, center.y - thickness * 0.5f),
        size = Size(size, thickness),
        cornerRadius = CornerRadius(thickness * 0.45f)
    )
    val rimColor = Color.White.copy(alpha = (color.alpha * 0.55f).coerceAtMost(0.42f))
    drawRoundRect(
        color = rimColor,
        topLeft = Offset(center.x - thickness * 0.36f, center.y - size * 0.36f),
        size = Size(thickness * 0.72f, size * 0.26f),
        cornerRadius = CornerRadius(thickness * 0.3f)
    )
}
