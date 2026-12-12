package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import com.example.notifications.HealthTipLibrary
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.SENIOR_FONT_SCALE_MULTIPLIER
import com.example.ui.theme.buildPharmacyTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class WellnessNotificationsAndSeniorModeTest {

    @Test
    fun tipLibraryHas60SafeTipsUnder120Chars() {
        assertEquals(60, HealthTipLibrary.tips.size)
        val forbiddenDosingRegex = Regex("\\b(\\d+\\s?(mg|ml|mcg|iu)|ملجم|ملغم)\\b", RegexOption.IGNORE_CASE)
        HealthTipLibrary.tips.forEach { tip ->
            assertTrue("Arabic tip ${tip.id} must not be blank", tip.ar.isNotBlank())
            assertTrue("English tip ${tip.id} must not be blank", tip.en.isNotBlank())
            assertTrue("Arabic tip ${tip.id} exceeds 120 chars (${tip.ar.length})", tip.ar.length <= 120)
            assertTrue("English tip ${tip.id} exceeds 120 chars (${tip.en.length})", tip.en.length <= 120)
            assertFalse("Tip ${tip.id} AR must not contain dosing advice", forbiddenDosingRegex.containsMatchIn(tip.ar))
            assertFalse("Tip ${tip.id} EN must not contain dosing advice", forbiddenDosingRegex.containsMatchIn(tip.en))
        }
        assertEquals(60, HealthTipLibrary.tips.map { it.id }.toSet().size)
    }

    @Test
    fun tipRotationVisitsAll60BeforeRepeating() {
        val random = Random(42)
        var order = emptyList<Int>()
        var pointer = 0
        val seenCycle1 = mutableListOf<Int>()

        repeat(60) {
            val step = HealthTipLibrary.nextTipRotationStep(order, pointer, 60, random)
            seenCycle1.add(step.tipIndex)
            order = step.nextOrder
            pointer = step.nextPointer
        }

        assertEquals(60, seenCycle1.toSet().size)
        assertEquals(0, pointer)

        val firstOfCycle2 = HealthTipLibrary.nextTipRotationStep(order, pointer, 60, random)
        assertNotEquals(seenCycle1.last(), firstOfCycle2.tipIndex)
    }

    @Test
    fun waterSlotsStayStrictlyWithinDaytimeWindow() {
        assertEquals(listOf(8, 14, 20), HealthTipLibrary.computeWaterReminderSlots(8, 22))
        assertEquals(listOf(9, 15, 21), HealthTipLibrary.computeWaterReminderSlots(9, 22))
        val defaultSlots = HealthTipLibrary.computeWaterReminderSlots(8, 22)
        assertFalse(defaultSlots.contains(2))
        assertFalse(defaultSlots.contains(3))
        assertTrue(defaultSlots.all { it in 8..22 })
        assertEquals("حان وقت كوب ماء 💧", HealthTipLibrary.waterMessages.first().ar)
    }

    @Test
    fun nextTriggerSchedulesTodayOrTomorrowAccurately() {
        val tz = TimeZone.getTimeZone("Africa/Cairo")
        val morning = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 27, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val tipToday = HealthTipLibrary.computeNextDailyTipTriggerMillis(morning.timeInMillis, 10, 0, tz)
        val tipCal = Calendar.getInstance(tz).apply { timeInMillis = tipToday }
        assertEquals(27, tipCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(10, tipCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, tipCal.get(Calendar.MINUTE))

        val lateNight = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 27, 21, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val waterTomorrow = HealthTipLibrary.computeNextWaterTriggerMillis(lateNight.timeInMillis, 8, 22, tz)
        val waterCal = Calendar.getInstance(tz).apply { timeInMillis = waterTomorrow }
        assertEquals(28, waterCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, waterCal.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun seniorTypographyMeetsMinimumSizesAndWeightsWhilePreservingNormalMode() {
        listOf(true, false).forEach { isArabic ->
            val normal = buildPharmacyTypography(isArabic = isArabic, seniorMode = false)
            assertEquals(15f, normal.bodyLarge.fontSize.value, 0.01f)
            assertEquals(13f, normal.bodyMedium.fontSize.value, 0.01f)
            assertEquals(12f, normal.bodySmall.fontSize.value, 0.01f)
            assertEquals(FontWeight.Normal, normal.bodyLarge.fontWeight)

            val senior = buildPharmacyTypography(isArabic = isArabic, seniorMode = true)
            assertTrue(senior.bodySmall.fontSize.value * SENIOR_FONT_SCALE_MULTIPLIER >= 18f)
            assertTrue(senior.bodyMedium.fontSize.value * SENIOR_FONT_SCALE_MULTIPLIER >= 18f)
            assertTrue(senior.bodyLarge.fontSize.value * SENIOR_FONT_SCALE_MULTIPLIER >= 18f)
            assertTrue(senior.titleMedium.fontSize.value * SENIOR_FONT_SCALE_MULTIPLIER >= 24f)
            assertTrue(senior.titleLarge.fontSize.value * SENIOR_FONT_SCALE_MULTIPLIER >= 24f)
            assertTrue(senior.headlineMedium.fontSize.value * SENIOR_FONT_SCALE_MULTIPLIER >= 24f)

            assertTrue(senior.bodyLarge.fontWeight!! >= FontWeight.Medium)
            assertTrue(senior.bodyMedium.fontWeight!! >= FontWeight.Medium)
            assertTrue(senior.bodySmall.fontWeight!! >= FontWeight.Medium)
            assertEquals(FontWeight.Bold, senior.titleLarge.fontWeight)
            assertEquals(FontWeight.Bold, senior.titleMedium.fontWeight)
        }
    }

    @Test
    fun seniorModeColorsAchieveWcagAaaContrast() {
        fun contrastRatio(fg: Color, bg: Color): Double {
            val l1 = fg.luminance().toDouble()
            val l2 = bg.luminance().toDouble()
            return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
        }

        // Dark mode Senior AAA (>= 7.0:1)
        assertTrue(contrastRatio(DawakTokens.SeniorDarkHeadingText, DawakTokens.SeniorDarkSurface) >= 7.0)
        assertTrue(contrastRatio(DawakTokens.SeniorDarkPrimaryText, DawakTokens.SeniorDarkSurface) >= 7.0)
        assertTrue(contrastRatio(DawakTokens.SeniorDarkSecondaryText, DawakTokens.SeniorDarkSurface) >= 7.0)
        assertTrue(contrastRatio(DawakTokens.SeniorDarkSubheadingText, DawakTokens.SeniorDarkSurface) >= 7.0)

        // Light mode Senior AAA (>= 7.0:1)
        assertTrue(contrastRatio(DawakTokens.SeniorLightHeadingText, DawakTokens.SeniorLightSurface) >= 7.0)
        assertTrue(contrastRatio(DawakTokens.SeniorLightPrimaryText, DawakTokens.SeniorLightSurface) >= 7.0)
        assertTrue(contrastRatio(DawakTokens.SeniorLightSecondaryText, DawakTokens.SeniorLightSurface) >= 7.0)
        assertTrue(contrastRatio(DawakTokens.SeniorLightSubheadingText, DawakTokens.SeniorLightSurface) >= 7.0)
    }
}
