package com.example

import com.example.config.EmergencyConfig
import com.example.ui.components.BackgroundInteractionState
import com.example.ui.components.BackgroundPreset
import com.example.ui.components.DepthLayer
import com.example.ui.components.ObjectType
import com.example.ui.components.colorForLayerAndVariant
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.StatusError
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Emergency4DBackgroundTest {

    @Test
    fun emergencyPreset_hasAllRequiredEmergencyNumbers() {
        val numbers = EmergencyConfig.EMERGENCY_NUMBERS
        assertEquals("Must contain 6 emergency numbers", 6, numbers.size)

        assertEquals("123", numbers[0].number)
        assertEquals("105", numbers[1].number)
        assertEquals("180", numbers[2].number)
        assertEquals("16474", numbers[3].number)
        assertEquals("16000", numbers[4].number)
        assertEquals("122", numbers[5].number)
    }

    @Test
    fun emergencyBackground_usesRestrainedRedAccentsAndRoyalBlue() {
        // Red accent on emergency medical cross
        val redPlusDark = colorForLayerAndVariant(
            layer = DepthLayer.NEAR,
            variant = 1,
            isDark = true,
            preset = BackgroundPreset.EMERGENCY,
            type = ObjectType.PLUS
        )
        // Red accent uses StatusError color with controlled alpha (0.34f for NEAR)
        assertEquals(StatusError.copy(alpha = 0.34f), redPlusDark)

        // Non-red variant uses Royal Medical Blue palette
        val blueCapsuleDark = colorForLayerAndVariant(
            layer = DepthLayer.NEAR,
            variant = 0,
            isDark = true,
            preset = BackgroundPreset.EMERGENCY,
            type = ObjectType.CAPSULE
        )
        assertEquals(com.example.ui.theme.DawakBrightBlue.copy(alpha = 0.50f), blueCapsuleDark)
    }

    @Test
    fun backgroundInteractionState_processesEmptySpaceTaps() {
        val state = BackgroundInteractionState()
        val tapPos = Offset(300f, 600f)

        state.onEmptySpaceTap(tapPos)

        // Verifies empty space tap registers pending impulse and burst
        assertTrue(state.pendingImpulses.contains(tapPos))
        assertTrue(state.pendingBursts.contains(tapPos))
        assertTrue(state.pendingRipples.contains(tapPos))

        // Releasing pointer resets touchOffset cleanly
        state.onPointerReleased()
        assertFalse(state.isTouching)
        assertEquals(null, state.touchOffset)
    }
}
