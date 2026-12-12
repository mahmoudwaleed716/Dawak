package com.example

import com.example.ui.perf.DawakPerformanceManager
import com.example.ui.perf.PerformanceTier
import com.example.ui.perf.SustainedJankDetector
import com.example.ui.perf.ThrottledLowPassTiltFilter
import com.example.ui.perf.resolveInitialPerformanceTier
import com.example.ui.perf.stepDownPerformanceTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformanceOptimizationTest {

    @Test
    fun resolveInitialTier_classifiesHighMediumLowAndBatterySaver() {
        // >= 4 cores AND >= 4 GB RAM -> HIGH
        assertEquals(
            PerformanceTier.HIGH,
            resolveInitialPerformanceTier(
                isLowRamDevice = false,
                totalRamMb = 3_800L,
                cpuCores = 4,
                isPowerSaveMode = false
            )
        )
        // 3 GB RAM -> MEDIUM
        assertEquals(
            PerformanceTier.MEDIUM,
            resolveInitialPerformanceTier(
                isLowRamDevice = false,
                totalRamMb = 2_900L,
                cpuCores = 8,
                isPowerSaveMode = false
            )
        )
        // < 3 GB RAM -> LOW
        assertEquals(
            PerformanceTier.LOW,
            resolveInitialPerformanceTier(
                isLowRamDevice = false,
                totalRamMb = 2_000L,
                cpuCores = 4,
                isPowerSaveMode = false
            )
        )
        // Low-RAM device -> LOW
        assertEquals(
            PerformanceTier.LOW,
            resolveInitialPerformanceTier(
                isLowRamDevice = true,
                totalRamMb = 4_096L,
                cpuCores = 8,
                isPowerSaveMode = false
            )
        )
        // Battery Saver immediately forces LOW even on flagship hardware
        assertEquals(
            PerformanceTier.LOW,
            resolveInitialPerformanceTier(
                isLowRamDevice = false,
                totalRamMb = 8_192L,
                cpuCores = 8,
                isPowerSaveMode = true
            )
        )
    }

    @Test
    fun stepDownPerformanceTier_isStrictlyOneWay() {
        val medium = stepDownPerformanceTier(PerformanceTier.HIGH)
        assertEquals(PerformanceTier.MEDIUM, medium)
        val low = stepDownPerformanceTier(medium)
        assertEquals(PerformanceTier.LOW, low)
        assertEquals(PerformanceTier.LOW, stepDownPerformanceTier(low))
    }

    @Test
    fun sustainedJankDetector_ignoresSmoothFramesAndSingleSpikes_triggersOnSustainedLag() {
        val detector = SustainedJankDetector(
            frameThresholdMs = 25.0,
            sustainedWindowMs = 8_000L,
            minSamples = 60
        )

        // 1) Smooth 60fps (16.6ms) + one cold-resume spike (250ms) should NOT downgrade
        var nowMs = 1_000L
        var triggered = false
        for (i in 0 until 520) {
            val deltaNs = if (i == 50) 250_000_000L else 16_600_000L
            nowMs += 17L
            if (detector.onFrameDeltaNanos(deltaNs, nowMs)) {
                triggered = true
            }
        }
        assertFalse("Smooth 60fps with an isolated spike must not trigger downgrade", triggered)

        // 2) Sustained 30ms frames over ~8s MUST trigger downgrade
        for (i in 0 until 320) {
            nowMs += 30L
            if (detector.onFrameDeltaNanos(30_000_000L, nowMs)) {
                triggered = true
                break
            }
        }
        assertTrue("Sustained >25ms frames over 8s should trigger downgrade", triggered)
    }

    @Test
    fun throttledLowPassTiltFilter_enforces30HzThrottleAndSmoothsValues() {
        val filter = ThrottledLowPassTiltFilter(minIntervalMs = 33L, alpha = 0.2f)
        assertTrue(filter.update(1.0f, -1.0f, nowMs = 100L))
        assertEquals(0.2f, filter.smoothedX, 0.001f)
        assertEquals(-0.2f, filter.smoothedY, 0.001f)

        // Sample arriving 10ms later must be throttled
        assertFalse(filter.update(1.0f, -1.0f, nowMs = 110L))
        assertEquals(0.2f, filter.smoothedX, 0.001f)

        // Sample arriving 34ms later is accepted and smoothed
        assertTrue(filter.update(1.0f, -1.0f, nowMs = 134L))
        assertEquals(0.36f, filter.smoothedX, 0.001f)
    }

    @Test
    fun particleAndFrameBudgets_keepVisibleElementsIdenticalAndScaleFpsCaps() {
        assertEquals(18, DawakPerformanceManager.pillCountForTier(PerformanceTier.HIGH))
        assertEquals(18, DawakPerformanceManager.pillCountForTier(PerformanceTier.MEDIUM))
        assertEquals(18, DawakPerformanceManager.pillCountForTier(PerformanceTier.LOW))

        assertEquals(260, DawakPerformanceManager.heartPointCountForTier(PerformanceTier.HIGH))
        assertEquals(260, DawakPerformanceManager.heartPointCountForTier(PerformanceTier.MEDIUM))
        assertEquals(260, DawakPerformanceManager.heartPointCountForTier(PerformanceTier.LOW))

        // HIGH=60fps, MEDIUM=40fps, LOW=30fps; direct touch lifts to 60fps on every tier
        assertEquals(16_666_667L, DawakPerformanceManager.frameIntervalNanos(PerformanceTier.HIGH, isDirectTouchActive = false))
        assertEquals(25_000_000L, DawakPerformanceManager.frameIntervalNanos(PerformanceTier.MEDIUM, isDirectTouchActive = false))
        assertEquals(33_333_333L, DawakPerformanceManager.frameIntervalNanos(PerformanceTier.LOW, isDirectTouchActive = false))
        assertEquals(16_666_667L, DawakPerformanceManager.frameIntervalNanos(PerformanceTier.LOW, isDirectTouchActive = true))
    }
}
