package com.example.ui.perf

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.view.Choreographer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * User-selectable visual quality mode in Settings ("Visual quality" / "جودة العرض").
 * - AUTO: detects device tier and steps down at most once per sustained jank window (~5s >20ms).
 * - HIGH / MEDIUM / LOW: locks the fps cap and invisible savings to that tier and completely
 *   disables Auto detection and automatic downgrading.
 */
enum class VisualQualityMode {
    AUTO,
    HIGH,
    MEDIUM,
    LOW;

    companion object {
        fun fromStored(raw: String?): VisualQualityMode = when (raw?.trim()?.uppercase()) {
            HIGH.name -> HIGH
            MEDIUM.name -> MEDIUM
            LOW.name -> LOW
            else -> AUTO
        }
    }
}

/**
 * Active animation performance tier.
 * All visible elements (18 home medicines, 260 heart dots, colors, glass styling) are IDENTICAL
 * across all tiers. Tiers differ ONLY in animation fps cap (60 / 40 / 30, rising to 60 during touch)
 * and invisible savings (glow layer internal resolution, tilt sensor update rate, shimmer cadence).
 */
enum class PerformanceTier {
    HIGH,
    MEDIUM,
    LOW
}

/**
 * Pure classification helper (unit-testable without Android framework mocks).
 * - LOW: ONLY when Battery Saver is on, isLowRamDevice, or < 3 GB physical RAM (~2600 MB usable).
 * - HIGH: >= 4 CPU cores AND >= 4 GB physical RAM (~3400 MB kernel-visible RAM).
 * - MEDIUM: everything in between (e.g., 3 GB RAM or < 4 cores).
 */
internal fun resolveInitialPerformanceTier(
    isLowRamDevice: Boolean,
    totalRamMb: Long,
    cpuCores: Int,
    isPowerSaveMode: Boolean
): PerformanceTier {
    if (isPowerSaveMode || isLowRamDevice || totalRamMb < 2_600L) {
        return PerformanceTier.LOW
    }
    if (cpuCores >= 4 && totalRamMb >= 3_400L) {
        return PerformanceTier.HIGH
    }
    return PerformanceTier.MEDIUM
}

/**
 * One-way downgrade transition. Never steps back up within the same session.
 */
internal fun stepDownPerformanceTier(current: PerformanceTier): PerformanceTier = when (current) {
    PerformanceTier.HIGH -> PerformanceTier.MEDIUM
    PerformanceTier.MEDIUM -> PerformanceTier.LOW
    PerformanceTier.LOW -> PerformanceTier.LOW
}

/**
 * Tracks sustained frame durations from Choreographer and signals a one-way step-down
 * ONLY when average frame time exceeds [frameThresholdMs] (>25ms) over [sustainedWindowMs] (~8s),
 * ignoring isolated resume/navigation/loading stalls (> [maxSingleFrameSpikeMs]).
 */
internal class SustainedJankDetector(
    private val frameThresholdMs: Double = 25.0,
    private val sustainedWindowMs: Long = 8_000L,
    private val minSamples: Int = 60,
    private val maxSingleFrameSpikeMs: Double = 120.0
) {
    private var windowStartMs: Long = -1L
    private var accumulatedMs: Double = 0.0
    private var sampleCount: Int = 0

    fun reset() {
        windowStartMs = -1L
        accumulatedMs = 0.0
        sampleCount = 0
    }

    /**
     * Feed a frame interval in nanoseconds and wall-clock/uptime millis.
     * Returns true when sustained jank is confirmed and quality should step down once.
     */
    fun onFrameDeltaNanos(deltaNanos: Long, nowMs: Long): Boolean {
        val deltaMs = deltaNanos / 1_000_000.0
        if (deltaMs <= 0.5 || deltaMs > maxSingleFrameSpikeMs) {
            return false
        }
        if (windowStartMs < 0L) {
            windowStartMs = nowMs
        }
        accumulatedMs += deltaMs
        sampleCount++

        val elapsed = nowMs - windowStartMs
        if (elapsed >= sustainedWindowMs) {
            val triggered = sampleCount >= minSamples && (accumulatedMs / sampleCount) > frameThresholdMs
            reset()
            return triggered
        }
        return false
    }
}

/**
 * Throttles gyroscope/accelerometer updates according to tier and smooths with a low-pass filter.
 */
internal class ThrottledLowPassTiltFilter(
    private var minIntervalMs: Long = 33L,
    private val alpha: Float = 0.14f
) {
    private var lastAcceptedMs: Long = Long.MIN_VALUE
    var smoothedX: Float = 0f
        private set
    var smoothedY: Float = 0f
        private set

    fun setMinIntervalMs(intervalMs: Long) {
        minIntervalMs = intervalMs.coerceAtLeast(16L)
    }

    fun reset() {
        lastAcceptedMs = Long.MIN_VALUE
        smoothedX = 0f
        smoothedY = 0f
    }

    /**
     * Feeds raw normalized target tilt values in [-1f, 1f].
     * Returns true if the sample was accepted (not throttled).
     */
    fun update(rawTargetX: Float, rawTargetY: Float, nowMs: Long): Boolean {
        if (lastAcceptedMs != Long.MIN_VALUE && (nowMs - lastAcceptedMs) < minIntervalMs) {
            return false
        }
        lastAcceptedMs = nowMs
        val clampedX = rawTargetX.coerceIn(-1f, 1f)
        val clampedY = rawTargetY.coerceIn(-1f, 1f)
        smoothedX += (clampedX - smoothedX) * alpha
        smoothedY += (clampedY - smoothedY) * alpha
        return true
    }
}

/**
 * Central performance & visual quality coordinator for DAWAK:
 * - Supports user-chosen [VisualQualityMode] (AUTO default, HIGH, MEDIUM, LOW) persisted locally.
 * - All 4 modes render identical visible elements (18 home medicines, 260 heart dots, same colors & glass).
 * - Differs ONLY in animation fps cap (HIGH 60, MEDIUM 40, LOW 30; touch temporarily raises to 60)
 *   and invisible savings (glow internal resolution, tilt-sensor update rate, shimmer cadence).
 * - In AUTO mode: detects device tier, monitors Choreographer for sustained >20ms frames over ~5s
 *   (strictly ignoring loading & screen transitions), steps down at most one tier at a time, never upgrades in-session.
 * - In manual HIGH / MEDIUM / LOW mode: Auto detection and automatic downgrading are completely disabled.
 */
object DawakPerformanceManager {
    private const val PREFS_NAME = "dawak_visual_quality_prefs"
    private const val KEY_VISUAL_QUALITY_MODE = "visual_quality_mode"

    private var initialized = false
    private val jankDetector = SustainedJankDetector(
        frameThresholdMs = 25.0,
        sustainedWindowMs = 8_000L,
        minSamples = 60
    )

    private val _modeFlow = MutableStateFlow(VisualQualityMode.AUTO)
    val modeFlow: StateFlow<VisualQualityMode> = _modeFlow.asStateFlow()

    var selectedMode by mutableStateOf(VisualQualityMode.AUTO)
        private set

    private val _tierFlow = MutableStateFlow(PerformanceTier.HIGH)
    val tierFlow: StateFlow<PerformanceTier> = _tierFlow.asStateFlow()

    var currentTier by mutableStateOf(PerformanceTier.HIGH)
        private set

    // Device-detected tier and session-monotonic Auto tier (session-only, never persisted across launches)
    var autoDetectedTier by mutableStateOf(PerformanceTier.HIGH)
        private set
    private var autoSessionTier: PerformanceTier = PerformanceTier.HIGH

    private val _isAppInForegroundState = mutableStateOf(true)
    val isAppInForeground: Boolean
        get() = _isAppInForegroundState.value

    private val _isKeyboardVisibleState = mutableStateOf(false)
    val isKeyboardVisible: Boolean
        get() = _isKeyboardVisibleState.value

    private val activeScrollOwners = LinkedHashSet<String>()
    var isFastScrolling by mutableStateOf(false)
        private set

    // Guards so Auto Choreographer ignores the first 6s after launch, loading, transitions, scroll, and IME
    @Volatile
    private var launchIgnoreUntilMs: Long = 0L

    @Volatile
    private var transitionIgnoreUntilMs: Long = 0L

    @Volatile
    private var isLoadingInProgress: Boolean = false

    /**
     * True whenever background loops and non-essential card animations should pause.
     */
    val shouldPauseBackgroundAnimations: Boolean
        get() = !isAppInForeground || isKeyboardVisible || isFastScrolling

    // Shared throttled low-pass-filtered device tilt (plain volatile floats — NEVER triggers recomposition!)
    @Volatile
    var sharedTiltX: Float = 0f
        private set

    @Volatile
    var sharedTiltY: Float = 0f
        private set

    private val tiltFilter = ThrottledLowPassTiltFilter(minIntervalMs = 33L, alpha = 0.14f)
    private var sensorManager: SensorManager? = null
    private var sensorListener: SensorEventListener? = null
    private var sensorRefCount: Int = 0
    private var sensorRegistered: Boolean = false
    private var registeredSamplingPeriodUs: Int = 33_333
    private var basePitch: Float? = null
    private var baseRoll: Float? = null
    private val rotMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    // Choreographer jank monitor (active ONLY in AUTO mode when tier > LOW)
    private var choreographerRunning = false
    private var lastFrameNanos = 0L
    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!choreographerRunning) return
            val nowMs = SystemClock.uptimeMillis()

            if (lastFrameNanos > 0L && selectedMode == VisualQualityMode.AUTO && autoSessionTier != PerformanceTier.LOW) {
                val ignoreForLaunchLoadOrMotion =
                    isLoadingInProgress ||
                    nowMs < launchIgnoreUntilMs ||
                    nowMs < transitionIgnoreUntilMs ||
                    shouldPauseBackgroundAnimations
                if (ignoreForLaunchLoadOrMotion) {
                    jankDetector.reset()
                } else {
                    val delta = frameTimeNanos - lastFrameNanos
                    val shouldDowngrade = jankDetector.onFrameDeltaNanos(
                        deltaNanos = delta,
                        nowMs = nowMs
                    )
                    if (shouldDowngrade) {
                        applyOneWayAutoDowngrade()
                    }
                }
            }
            lastFrameNanos = frameTimeNanos

            val needsChoreographer = choreographerRunning &&
                selectedMode == VisualQualityMode.AUTO &&
                autoSessionTier != PerformanceTier.LOW
            if (needsChoreographer) {
                Choreographer.getInstance().postFrameCallback(this)
            } else {
                choreographerRunning = false
            }
        }
    }

    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        if (initialized) {
            if (selectedMode == VisualQualityMode.AUTO) {
                refreshPowerSaveState(appCtx)
            }
            return
        }
        val am = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = if (memInfo.totalMem > 0L) memInfo.totalMem / (1024L * 1024L) else 4_096L
        val initialDetected = resolveInitialPerformanceTier(
            isLowRamDevice = am?.isLowRamDevice == true,
            totalRamMb = totalRamMb,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            isPowerSaveMode = pm?.isPowerSaveMode == true
        )
        autoDetectedTier = initialDetected
        autoSessionTier = initialDetected

        val storedMode = runCatching {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            VisualQualityMode.fromStored(prefs.getString(KEY_VISUAL_QUALITY_MODE, VisualQualityMode.AUTO.name))
        }.getOrDefault(VisualQualityMode.AUTO)

        initialized = true
        // Ignore the first 6s after cold launch in Auto jank detection
        val nowMs = SystemClock.uptimeMillis()
        launchIgnoreUntilMs = nowMs + 6_000L
        transitionIgnoreUntilMs = nowMs + 6_000L
        applyModeInternal(storedMode)
    }

    /**
     * Applies and persists the user's Visual Quality selection immediately with zero restart.
     */
    fun setVisualQualityMode(context: Context, mode: VisualQualityMode) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_VISUAL_QUALITY_MODE, mode.name)
                .apply()
        }
        applyModeInternal(mode)
    }

    /**
     * Synchronizes mode loaded from DataStore without redundant SharedPreferences writes.
     */
    fun syncVisualQualityModeFromPreferences(mode: VisualQualityMode) {
        if (selectedMode != mode) {
            applyModeInternal(mode)
        }
    }

    private fun applyModeInternal(mode: VisualQualityMode) {
        selectedMode = mode
        _modeFlow.value = mode

        val resolvedTier = when (mode) {
            VisualQualityMode.AUTO -> autoSessionTier
            VisualQualityMode.HIGH -> PerformanceTier.HIGH
            VisualQualityMode.MEDIUM -> PerformanceTier.MEDIUM
            VisualQualityMode.LOW -> PerformanceTier.LOW
        }

        currentTier = resolvedTier
        _tierFlow.value = resolvedTier
        tiltFilter.setMinIntervalMs(tiltSensorMinIntervalMs(resolvedTier))

        if (sensorRegistered) {
            // Re-register sensor at the new tier's sampling period
            unregisterSensorInternal()
            syncSensorRegistration()
        }

        jankDetector.reset()
        if (mode != VisualQualityMode.AUTO) {
            stopJankMonitor()
        } else {
            startJankMonitorIfNeeded()
        }
    }

    fun refreshPowerSaveState(context: Context) {
        // When the user picks High, Medium, or Low manually, disable Auto detection/downgrading completely
        if (selectedMode != VisualQualityMode.AUTO) return
        val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (pm?.isPowerSaveMode == true) {
            setAutoTierMonotonic(PerformanceTier.LOW)
        }
    }

    /**
     * Call during screen/tab transitions so Auto mode never downgrades because of navigation animations.
     */
    fun notifyScreenTransition(durationMs: Long = 800L) {
        val until = SystemClock.uptimeMillis() + durationMs.coerceIn(200L, 4_000L)
        if (until > transitionIgnoreUntilMs) {
            transitionIgnoreUntilMs = until
        }
        jankDetector.reset()
    }

    /**
     * Call while data loading / initial fetch is in progress so Auto mode never downgrades during loading.
     */
    fun setLoadingActive(loading: Boolean) {
        if (isLoadingInProgress != loading) {
            isLoadingInProgress = loading
            if (loading) {
                jankDetector.reset()
            } else {
                notifyScreenTransition(450L)
            }
        }
    }

    private fun applyOneWayAutoDowngrade() {
        if (selectedMode != VisualQualityMode.AUTO) return
        setAutoTierMonotonic(stepDownPerformanceTier(autoSessionTier))
    }

    private fun setAutoTierMonotonic(candidate: PerformanceTier) {
        if (selectedMode != VisualQualityMode.AUTO) return
        // Strictly monotonic downward within a session (HIGH=0 < MEDIUM=1 < LOW=2), never upgrades
        if (candidate.ordinal > autoSessionTier.ordinal) {
            autoSessionTier = candidate
            currentTier = candidate
            _tierFlow.value = candidate
            tiltFilter.setMinIntervalMs(tiltSensorMinIntervalMs(candidate))
            if (sensorRegistered) {
                unregisterSensorInternal()
                syncSensorRegistration()
            }
            if (candidate == PerformanceTier.LOW) {
                stopJankMonitor()
            }
        }
    }

    fun setAppInForeground(foreground: Boolean) {
        if (_isAppInForegroundState.value == foreground) return
        _isAppInForegroundState.value = foreground
        if (foreground) {
            notifyScreenTransition(700L)
            startJankMonitorIfNeeded()
            syncSensorRegistration()
        } else {
            stopJankMonitor()
            unregisterSensorInternal()
        }
    }

    fun setKeyboardVisible(visible: Boolean) {
        if (_isKeyboardVisibleState.value != visible) {
            _isKeyboardVisibleState.value = visible
            if (!visible) {
                notifyScreenTransition(350L)
            }
        }
    }

    fun setFastScrolling(ownerKey: String, scrolling: Boolean) {
        val changed = if (scrolling) {
            activeScrollOwners.add(ownerKey)
        } else {
            activeScrollOwners.remove(ownerKey)
        }
        if (changed) {
            isFastScrolling = activeScrollOwners.isNotEmpty()
        }
    }

    private fun startJankMonitorIfNeeded() {
        if (!isAppInForeground || choreographerRunning) return
        val needsAutoMonitor = selectedMode == VisualQualityMode.AUTO && autoSessionTier != PerformanceTier.LOW
        if (!needsAutoMonitor) return

        jankDetector.reset()
        lastFrameNanos = 0L
        choreographerRunning = true
        runCatching {
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }.onFailure {
            choreographerRunning = false
        }
    }

    private fun stopJankMonitor() {
        if (!choreographerRunning) return
        choreographerRunning = false
        lastFrameNanos = 0L
        jankDetector.reset()
        runCatching {
            Choreographer.getInstance().removeFrameCallback(frameCallback)
        }
    }

    fun acquireTiltSensor(context: Context) {
        if (sensorManager == null) {
            sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        }
        sensorRefCount++
        syncSensorRegistration()
    }

    fun releaseTiltSensor() {
        sensorRefCount = (sensorRefCount - 1).coerceAtLeast(0)
        if (sensorRefCount == 0) {
            unregisterSensorInternal()
        }
    }

    private fun syncSensorRegistration() {
        if (sensorRefCount <= 0 || !isAppInForeground || sensorRegistered) return
        val sm = sensorManager ?: return
        val sensor = sm.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return

        val intervalMs = tiltSensorMinIntervalMs(currentTier)
        registeredSamplingPeriodUs = (intervalMs * 1000L).toInt()
        basePitch = null
        baseRoll = null
        tiltFilter.setMinIntervalMs(intervalMs)
        tiltFilter.reset()

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val nowMs = event.timestamp / 1_000_000L
                val rawX: Float
                val rawY: Float
                if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    rawX = (-event.values[0] / 9.81f).coerceIn(-1f, 1f)
                    rawY = ((event.values[1] - 4.5f) / 9.81f).coerceIn(-1f, 1f)
                } else {
                    SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                    SensorManager.getOrientation(rotMatrix, orientation)
                    val pitch = orientation[1]
                    val roll = orientation[2]
                    if (basePitch == null || baseRoll == null) {
                        basePitch = pitch
                        baseRoll = roll
                    }
                    rawX = ((roll - (baseRoll ?: roll)) * 2.0f).coerceIn(-1f, 1f)
                    rawY = ((pitch - (basePitch ?: pitch)) * 2.0f).coerceIn(-1f, 1f)
                }
                if (tiltFilter.update(rawX, rawY, nowMs)) {
                    sharedTiltX = tiltFilter.smoothedX
                    sharedTiltY = tiltFilter.smoothedY
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val registered = runCatching {
            sm.registerListener(listener, sensor, registeredSamplingPeriodUs)
        }.getOrDefault(false)

        if (registered) {
            sensorListener = listener
            sensorRegistered = true
        }
    }

    private fun unregisterSensorInternal() {
        if (!sensorRegistered) return
        val sm = sensorManager
        val listener = sensorListener
        if (sm != null && listener != null) {
            runCatching { sm.unregisterListener(listener) }
        }
        sensorListener = null
        sensorRegistered = false
    }

    // --- Visible element counts: STRICTLY IDENTICAL across all tiers ---

    fun pillCountForTier(tier: PerformanceTier = currentTier): Int = 18

    fun ambientParticleCountForTier(tier: PerformanceTier = currentTier): Int = 12

    fun heartPointCountForTier(tier: PerformanceTier = currentTier): Int = 260

    // --- Animation FPS cap & invisible savings ---

    fun targetFpsForTier(tier: PerformanceTier = currentTier): Int = when (tier) {
        PerformanceTier.HIGH -> 60
        PerformanceTier.MEDIUM -> 40
        PerformanceTier.LOW -> 30
    }

    /**
     * Exact fps caps: HIGH = 60fps, MEDIUM = 40fps, LOW = 30fps.
     * During direct touch, temporarily raises to 60fps on ALL tiers.
     */
    fun frameIntervalNanos(
        tier: PerformanceTier = currentTier,
        isDirectTouchActive: Boolean = false
    ): Long {
        if (isDirectTouchActive) {
            return 16_666_667L // 60 fps during touch on every tier
        }
        return when (tier) {
            PerformanceTier.HIGH -> 16_666_667L   // 60 fps
            PerformanceTier.MEDIUM -> 25_000_000L // 40 fps
            PerformanceTier.LOW -> 33_333_333L    // 30 fps
        }
    }

    /**
     * Invisible saving #1: internal resolution multiplier for soft glow / offscreen backing layers.
     */
    fun glowResolutionScale(tier: PerformanceTier = currentTier): Float = when (tier) {
        PerformanceTier.HIGH -> 1.0f
        PerformanceTier.MEDIUM -> 0.72f
        PerformanceTier.LOW -> 0.50f
    }

    /**
     * Invisible saving #2: tilt sensor update cadence (fewer sensor wakes on Medium / Low).
     */
    fun tiltSensorMinIntervalMs(tier: PerformanceTier = currentTier): Long = when (tier) {
        PerformanceTier.HIGH -> 33L   // ~30 Hz
        PerformanceTier.MEDIUM -> 50L // 20 Hz
        PerformanceTier.LOW -> 80L    // ~12.5 Hz
    }

    /**
     * Invisible saving #3: shimmer sweep period multiplier (fewer shimmer sweeps on Medium / Low).
     */
    fun shimmerSweepPeriodScale(tier: PerformanceTier = currentTier): Float = when (tier) {
        PerformanceTier.HIGH -> 1.0f
        PerformanceTier.MEDIUM -> 1.4f
        PerformanceTier.LOW -> 1.9f
    }
}

/**
 * Mount ONCE near the root of MainActivity to wire lifecycle, Battery Saver,
 * Choreographer jank monitoring, and IME/keyboard visibility into [DawakPerformanceManager].
 */
@Composable
fun ObserveAppPerformanceSignals() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    // Initialize tier once and listen to Power Saver broadcasts
    DisposableEffect(context) {
        DawakPerformanceManager.initialize(context)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (ctx != null) {
                    DawakPerformanceManager.refreshPowerSaveState(ctx)
                }
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(receiver, filter)
            }
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    // Track foreground/background lifecycle
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    DawakPerformanceManager.refreshPowerSaveState(context)
                    DawakPerformanceManager.setAppInForeground(true)
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    DawakPerformanceManager.setAppInForeground(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            DawakPerformanceManager.setAppInForeground(false)
        }
    }

    // Track soft keyboard (IME) opening or visible so heavy backgrounds pause while typing
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isImeOpen = imeBottomPx > 0
    LaunchedEffect(isImeOpen) {
        DawakPerformanceManager.setKeyboardVisible(isImeOpen)
    }
}

/**
 * Acquires the single shared throttled low-pass-filtered tilt sensor while [enabled] is true,
 * and releases it automatically when the screen leaves composition or is hidden.
 */
@Composable
fun RememberSharedTiltSensor(enabled: Boolean) {
    val context = LocalContext.current
    DisposableEffect(context, enabled) {
        if (enabled) {
            DawakPerformanceManager.acquireTiltSensor(context)
            onDispose {
                DawakPerformanceManager.releaseTiltSensor()
            }
        } else {
            onDispose { }
        }
    }
}

/**
 * Reports active list scrolling to [DawakPerformanceManager] so heavy 4D backgrounds pause
 * smoothly while the user scrolls, then resume after a short settle delay.
 */
@Composable
fun ReportListScrollingToPerf(
    ownerKey: String,
    listState: LazyListState
) {
    val stableKey = remember(ownerKey) { ownerKey }
    LaunchedEffect(listState, stableKey) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling) {
                    DawakPerformanceManager.setFastScrolling(stableKey, true)
                } else {
                    delay(140L)
                    DawakPerformanceManager.setFastScrolling(stableKey, false)
                }
            }
    }
    DisposableEffect(stableKey) {
        onDispose {
            DawakPerformanceManager.setFastScrolling(stableKey, false)
        }
    }
}
