package com.example

import com.example.config.EmergencyConfig
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.data.local.HealthSettingsEntity
import com.example.data.local.MedFrequency
import com.example.data.local.MedStatus
import com.example.data.local.MedicationEntity
import com.example.util.BookingDateTimeUtils
import com.example.util.DoseSchedulerEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DoseSchedulerAndPhoneTest {

    @Test
    fun egyptianPhoneValidation_accepts11DigitsWithArabicNumeralsAndRejectsInvalid() {
        assertTrue(BookingDateTimeUtils.isValidEgyptianPhone("01012345678"))
        assertTrue(BookingDateTimeUtils.isValidEgyptianPhone("011-9876-5432"))
        assertTrue(BookingDateTimeUtils.isValidEgyptianPhone("012 3456 7890"))
        assertTrue(BookingDateTimeUtils.isValidEgyptianPhone("٠١٥١٢٣٤٥٦٧٨"))

        assertFalse(BookingDateTimeUtils.isValidEgyptianPhone("0101234567")) // 10 digits
        assertFalse(BookingDateTimeUtils.isValidEgyptianPhone("010123456789")) // 12 digits
        assertFalse(BookingDateTimeUtils.isValidEgyptianPhone("02234567890")) // not starting with 01
        assertFalse(BookingDateTimeUtils.isValidEgyptianPhone("12345678901")) // missing leading 0
    }

    @Test
    fun emergencyConfig_hasExactSixEgyptianNumbersInExpectedOrder() {
        val items = EmergencyConfig.EMERGENCY_NUMBERS
        assertEquals(6, items.size)
        assertEquals(listOf("123", "105", "180", "16474", "16000", "122"), items.map { it.number })
        assertTrue(items.all { it.titleEn.isNotBlank() && it.titleAr.isNotBlank() && it.descEn.isNotBlank() && it.descAr.isNotBlank() })
    }

    @Test
    fun generateDoseLogsForWindow_respectsStatusFrequencyAndDateBounds() {
        val nowMillis = DoseSchedulerEngine.parseDateAndTimeToMillis("2026-11-20", "07:00")!!
        val dailyMed = MedicationEntity(
            id = 1L,
            userId = 10L,
            name = "Metformin",
            doseAmount = 1.0,
            frequencyType = MedFrequency.TWICE_DAILY,
            timesCsv = "08:00,20:00",
            startDate = "2026-11-20",
            endDate = "2026-11-22",
            status = MedStatus.ACTIVE
        )
        val pausedMed = dailyMed.copy(id = 2L, status = MedStatus.PAUSED)
        val prnMed = dailyMed.copy(id = 3L, frequencyType = MedFrequency.AS_NEEDED, timesCsv = "")

        val logs = DoseSchedulerEngine.generateDoseLogsForWindow(
            medications = listOf(dailyMed, pausedMed, prnMed),
            nowMillis = nowMillis,
            daysAhead = 7
        )

        // 3 days inclusive (20, 21, 22) * 2 times/day = 6 slots, none from paused or PRN meds
        assertEquals(6, logs.size)
        assertTrue(logs.all { it.medicationId == 1L && it.userId == 10L })
        assertEquals(listOf("2026-11-20", "2026-11-21", "2026-11-22"), logs.map { it.scheduledDate }.distinct())
    }

    @Test
    fun overdueTransitionAndWeeklyAdherence_calculateAccurately() {
        val scheduledMillis = DoseSchedulerEngine.parseDateAndTimeToMillis("2026-11-20", "08:00")!!
        val beforeGraceMillis = scheduledMillis + 60 * 60_000L // +1h (< 2h grace)
        val afterGraceMillis = scheduledMillis + 125 * 60_000L // +2h05m (> 2h grace)

        val upcomingLog = DoseLogEntity(
            id = 11L,
            userId = 10L,
            medicationId = 1L,
            scheduledDate = "2026-11-20",
            scheduledTime = "08:00",
            scheduledAtMillis = scheduledMillis,
            status = DoseStatus.UPCOMING
        )
        val takenLog = upcomingLog.copy(
            id = 12L,
            scheduledTime = "20:00",
            scheduledAtMillis = DoseSchedulerEngine.parseDateAndTimeToMillis("2026-11-20", "20:00")!!,
            status = DoseStatus.TAKEN
        )

        assertEquals(DoseStatus.UPCOMING, DoseSchedulerEngine.effectiveStatus(upcomingLog, beforeGraceMillis, 120))
        assertEquals(DoseStatus.MISSED, DoseSchedulerEngine.effectiveStatus(upcomingLog, afterGraceMillis, 120))

        val evalNow = DoseSchedulerEngine.parseDateAndTimeToMillis("2026-11-20", "21:00")!!
        val weekly = DoseSchedulerEngine.computeWeeklyAdherence(listOf(upcomingLog, takenLog), evalNow, 120)
        assertEquals(7, weekly.days.size)
        assertEquals(50, weekly.overallPercent)
    }

    @Test
    fun refillCalculationsAndAllergyConflicts_detectStockAndPenicillinNsaidMatches() {
        val med = MedicationEntity(
            id = 5L,
            userId = 1L,
            name = "Augmentin",
            strength = "1g",
            activeIngredient = "Amoxicillin / Clavulanate",
            doseAmount = 1.0,
            frequencyType = MedFrequency.TWICE_DAILY,
            timesCsv = "08:00,20:00",
            remainingQuantity = 4.0,
            packQuantity = 14.0,
            lowStockAlertDays = 3,
            startDate = "2026-11-20"
        )
        val refill = DoseSchedulerEngine.computeRefillInfo(med)
        assertEquals(2.0, refill.dailyConsumption, 0.001)
        assertEquals(2, refill.daysRemaining)
        assertTrue(refill.isLowStock)
        assertEquals(60, refill.recommendedOrderQuantity)

        val conflicts = DoseSchedulerEngine.detectAllergyConflicts(
            medicationName = "أوجمنتين 1 جم",
            activeIngredient = "Amoxicillin",
            allergiesCsv = "penicillin,sulfa"
        )
        assertEquals(1, conflicts.size)
        assertEquals("penicillin", conflicts.first().id)

        val noConflict = DoseSchedulerEngine.detectAllergyConflicts(
            medicationName = "Panadol Extra",
            activeIngredient = "Paracetamol",
            allergiesCsv = "penicillin,nsaid"
        )
        assertTrue(noConflict.isEmpty())
    }

    @Test
    fun quietHours_handlesOvernightRange() {
        val settings = HealthSettingsEntity(
            userId = 1L,
            quietHoursEnabled = true,
            quietStartHHmm = "23:00",
            quietEndHHmm = "07:00"
        )
        val lateNight = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 20, 23, 30, 0)
        }.timeInMillis
        val earlyMorning = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 21, 5, 15, 0)
        }.timeInMillis
        val afternoon = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 21, 14, 0, 0)
        }.timeInMillis

        assertTrue(DoseSchedulerEngine.isInsideQuietHours(lateNight, settings))
        assertTrue(DoseSchedulerEngine.isInsideQuietHours(earlyMorning, settings))
        assertFalse(DoseSchedulerEngine.isInsideQuietHours(afternoon, settings))
    }

    @Test
    fun emergencyBackgroundPreset_includesMedicalItemsAndRestrainedRedAccent() {
        val types = com.example.ui.components.objectTypesForPreset(com.example.ui.components.BackgroundPreset.EMERGENCY)
        assertTrue(types.contains(com.example.ui.components.ObjectType.CAPSULE))
        assertTrue(types.contains(com.example.ui.components.ObjectType.TABLET))
        assertTrue(types.contains(com.example.ui.components.ObjectType.BOTTLE))
        assertTrue(types.contains(com.example.ui.components.ObjectType.SYRINGE))
        assertTrue(types.contains(com.example.ui.components.ObjectType.PLUS))

        val darkRedAccent = com.example.ui.components.colorForLayerAndVariant(
            layer = com.example.ui.components.DepthLayer.NEAR,
            variant = 4,
            isDark = true,
            preset = com.example.ui.components.BackgroundPreset.EMERGENCY,
            type = com.example.ui.components.ObjectType.PLUS
        )
        val lightRedAccent = com.example.ui.components.colorForLayerAndVariant(
            layer = com.example.ui.components.DepthLayer.NEAR,
            variant = 4,
            isDark = false,
            preset = com.example.ui.components.BackgroundPreset.EMERGENCY,
            type = com.example.ui.components.ObjectType.PLUS
        )
        assertTrue(darkRedAccent.red > darkRedAccent.blue)
        assertTrue(darkRedAccent.alpha in 0.2f..0.4f)
        assertTrue(lightRedAccent.red > lightRedAccent.blue)
        assertTrue(lightRedAccent.alpha in 0.15f..0.3f)
    }
}
