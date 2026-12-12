package com.example.data.womenhealth

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class PregnancyConfigRecord(
    val docType: String = WomenHealthDocType.PREGNANCY_CONFIG,
    val uid: String = "",
    val active: Boolean = false,
    val entryMode: String = "lmp", // "lmp" or "due_date"
    val lmpDate: String = "",
    val dueDate: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PregnancyAppointmentRecord(
    val id: String = "",
    val docType: String = WomenHealthDocType.PREGNANCY_APPOINTMENT,
    val uid: String = "",
    val date: String = "",
    val time: String = "",
    val doctorOrPlace: String = "",
    val note: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PregnancyWeightRecord(
    val id: String = "",
    val docType: String = WomenHealthDocType.PREGNANCY_WEIGHT,
    val uid: String = "",
    val date: String = "",
    val weightKg: Double = 0.0,
    val note: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PregnancySymptomRecord(
    val id: String = "",
    val docType: String = WomenHealthDocType.PREGNANCY_SYMPTOM,
    val uid: String = "",
    val date: String = "",
    val note: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PregnancyKickSessionRecord(
    val id: String = "",
    val docType: String = WomenHealthDocType.PREGNANCY_KICK_SESSION,
    val uid: String = "",
    val date: String = "",
    val startedAtMillis: Long = 0L,
    val durationSeconds: Int = 0,
    val kickCount: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class PregnancyProgressInfo(
    val currentWeek: Int,
    val currentDay: Int,
    val trimester: Int, // 1, 2, or 3
    val lmpDate: String,
    val dueDate: String,
    val elapsedDays: Int,
    val daysLeft: Int,
    val progressFraction: Float
)

object PregnancyMath {
    const val GESTATION_DAYS = 280
    private val time24Regex = Regex("^[0-2][0-9]:[0-5][0-9]$")

    fun computeDueDateFromLmp(lmpIso: String): String =
        WomenCycleCalendarMath.addDays(lmpIso, GESTATION_DAYS)

    fun computeLmpFromDueDate(dueIso: String): String =
        WomenCycleCalendarMath.addDays(dueIso, -GESTATION_DAYS)

    fun isValidTime24h(timeStr: String): Boolean {
        if (!time24Regex.matches(timeStr)) return false
        val hour = timeStr.substring(0, 2).toIntOrNull() ?: return false
        return hour in 0..23
    }

    fun computeProgress(
        config: PregnancyConfigRecord?,
        todayIso: String = WomenCycleCalendarMath.todayIsoDate()
    ): PregnancyProgressInfo? {
        if (config == null || !config.active) return null
        val dueIso = when {
            WomenCycleCalendarMath.isValidIsoDate(config.dueDate) -> config.dueDate
            WomenCycleCalendarMath.isValidIsoDate(config.lmpDate) -> computeDueDateFromLmp(config.lmpDate)
            else -> return null
        }
        val lmpIso = when {
            WomenCycleCalendarMath.isValidIsoDate(config.lmpDate) -> config.lmpDate
            else -> computeLmpFromDueDate(dueIso)
        }

        val rawElapsed = WomenCycleCalendarMath.daysBetween(lmpIso, todayIso) ?: 0
        val elapsedDays = rawElapsed.coerceAtLeast(0)
        val currentWeek = (elapsedDays / 7).coerceAtLeast(0)
        val currentDay = (elapsedDays % 7).coerceAtLeast(0)
        val daysLeft = WomenCycleCalendarMath.daysBetween(todayIso, dueIso) ?: 0
        val progress = (elapsedDays.toFloat() / GESTATION_DAYS.toFloat()).coerceIn(0f, 1f)

        val trimester = when {
            elapsedDays < 91 -> 1   // Weeks 0..12
            elapsedDays < 189 -> 2  // Weeks 13..26
            else -> 3               // Weeks 27+
        }

        return PregnancyProgressInfo(
            currentWeek = currentWeek,
            currentDay = currentDay,
            trimester = trimester,
            lmpDate = lmpIso,
            dueDate = dueIso,
            elapsedDays = elapsedDays,
            daysLeft = daysLeft,
            progressFraction = progress
        )
    }

    fun formatDurationMmSs(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
