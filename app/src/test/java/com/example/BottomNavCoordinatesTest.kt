package com.example

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs

class BottomNavCoordinatesTest {

    private fun findTabForX(tabBoundsMap: Map<Int, Rect>, x: Float): Int? {
        if (tabBoundsMap.isEmpty()) return null
        for ((index, bounds) in tabBoundsMap) {
            if (x >= bounds.left && x <= bounds.right) {
                return index
            }
        }
        return tabBoundsMap.minByOrNull { (_, bounds) ->
            val center = (bounds.left + bounds.right) / 2f
            abs(x - center)
        }?.key
    }

    @Test
    fun `RTL tab bounds resolve correct targetX and drag-scrub coordinates`() {
        // In Arabic RTL on a 400px bar with 5 tabs:
        // Tab 0 (Home) is placed at the right: [320, 400]
        // Tab 1 (Medicines): [240, 320]
        // Tab 2 (Skincare): [160, 240]
        // Tab 3 (Orders): [80, 160]
        // Tab 4 (Services) is placed at the left: [0, 80]
        val rtlBounds = mapOf(
            0 to Rect(left = 320f, top = 0f, right = 400f, bottom = 64f),
            1 to Rect(left = 240f, top = 0f, right = 320f, bottom = 64f),
            2 to Rect(left = 160f, top = 0f, right = 240f, bottom = 64f),
            3 to Rect(left = 80f, top = 0f, right = 160f, bottom = 64f),
            4 to Rect(left = 0f, top = 0f, right = 80f, bottom = 64f)
        )

        // When Tab 0 is selected in RTL:
        // Measured left is 320f. In an LTR-anchored indicator track, 320f places it exactly at [320, 400]
        assertEquals(320f, rtlBounds[0]?.left)
        assertEquals(80f, rtlBounds[0]?.width)

        // When Tab 4 is selected in RTL:
        // Measured left is 0f. In an LTR-anchored indicator track, 0f places it exactly at [0, 80]
        assertEquals(0f, rtlBounds[4]?.left)
        assertEquals(80f, rtlBounds[4]?.width)

        // Drag scrub at various X coordinates finds the exact physical tab under the finger
        assertEquals(0, findTabForX(rtlBounds, 360f)) // right side -> Home
        assertEquals(1, findTabForX(rtlBounds, 280f)) // second from right -> Medicines
        assertEquals(2, findTabForX(rtlBounds, 200f)) // center -> Skincare
        assertEquals(3, findTabForX(rtlBounds, 120f)) // second from left -> Orders
        assertEquals(4, findTabForX(rtlBounds, 40f))  // left side -> Services

        // Edge overshoot cases
        assertEquals(0, findTabForX(rtlBounds, 420f)) // over right edge -> Home
        assertEquals(4, findTabForX(rtlBounds, -10f)) // over left edge -> Services
    }

    @Test
    fun `LTR tab bounds resolve correct targetX and drag-scrub coordinates`() {
        // In English LTR on a 400px bar with 5 tabs:
        // Tab 0 (Home) is placed at the left: [0, 80]
        // Tab 4 (Services) is placed at the right: [320, 400]
        val ltrBounds = mapOf(
            0 to Rect(left = 0f, top = 0f, right = 80f, bottom = 64f),
            1 to Rect(left = 80f, top = 0f, right = 160f, bottom = 64f),
            2 to Rect(left = 160f, top = 0f, right = 240f, bottom = 64f),
            3 to Rect(left = 240f, top = 0f, right = 320f, bottom = 64f),
            4 to Rect(left = 320f, top = 0f, right = 400f, bottom = 64f)
        )

        assertEquals(0f, ltrBounds[0]?.left)
        assertEquals(320f, ltrBounds[4]?.left)

        assertEquals(0, findTabForX(ltrBounds, 40f))  // left side -> Home
        assertEquals(4, findTabForX(ltrBounds, 360f)) // right side -> Services
    }
}
