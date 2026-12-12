package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object MedFrequency {
    const val ONCE_DAILY = "once_daily"
    const val TWICE_DAILY = "twice_daily"
    const val THREE_TIMES = "three_times"
    const val EVERY_X_HOURS = "every_x_hours"
    const val SPECIFIC_DAYS = "specific_days"
    const val AS_NEEDED = "as_needed"
}

object MedStatus {
    const val ACTIVE = "active"
    const val PAUSED = "paused"
}

object DoseStatus {
    const val UPCOMING = "upcoming"
    const val TAKEN = "taken"
    const val MISSED = "missed"
    const val SKIPPED = "skipped"
    const val SNOOZED = "snoozed"
}

object MealRelation {
    const val BEFORE_MEAL = "before_meal"
    const val WITH_MEAL = "with_meal"
    const val AFTER_MEAL = "after_meal"
    const val EMPTY_STOMACH = "empty_stomach"
    const val ANYTIME = "anytime"
}

@Entity(
    tableName = "health_medications",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["userId", "status"])
    ]
)
data class MedicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val catalogProductId: Long? = null,
    val name: String,
    val strength: String = "",
    val dosageForm: String = "tablet", // tablet | capsule | syrup | injection | drops | cream | inhaler | other
    val activeIngredient: String = "",
    val doseAmount: Double = 1.0,
    val doseUnit: String = "tablet",   // tablet | capsule | ml | drop | puff | unit | application
    val frequencyType: String = MedFrequency.ONCE_DAILY,
    val everyXHours: Int = 8,
    val specificDaysCsv: String = "1,2,3,4,5,6,7", // ISO weekdays 1=Mon..7=Sun
    val timesCsv: String = "08:00",                // Comma-separated HH:mm (LTR 24h)
    val mealRelation: String = MealRelation.ANYTIME,
    val notes: String = "",
    val remainingQuantity: Double = 30.0,
    val packQuantity: Double = 30.0,
    val lowStockAlertDays: Int = 3,
    val alertTriggeredForThreshold: Boolean = false,
    val startDate: String, // yyyy-MM-dd
    val endDate: String = "", // optional yyyy-MM-dd
    val remindersEnabled: Boolean = true,
    val status: String = MedStatus.ACTIVE,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "health_dose_logs",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["medicationId"]),
        Index(value = ["userId", "scheduledDate"]),
        Index(value = ["userId", "medicationId", "scheduledDate", "scheduledTime"], unique = true)
    ]
)
data class DoseLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val medicationId: Long,
    val scheduledDate: String, // yyyy-MM-dd
    val scheduledTime: String, // HH:mm
    val scheduledAtMillis: Long,
    val status: String = DoseStatus.UPCOMING,
    val snoozedUntilMillis: Long? = null,
    val actedAtMillis: Long? = null,
    val followUpSent: Boolean = false,
    val stockDeducted: Boolean = false
)

@Entity(tableName = "health_profiles")
data class HealthProfileEntity(
    @PrimaryKey val userId: Long,
    val chronicConditionsCsv: String = "",
    val allergiesCsv: String = "",
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "health_settings")
data class HealthSettingsEntity(
    @PrimaryKey val userId: Long,
    val consentAccepted: Boolean = false,
    val consentAcceptedAt: Long? = null,
    val remindersEnabled: Boolean = true,
    val followUpEnabled: Boolean = true,
    val defaultSnoozeMinutes: Int = 15,
    val quietHoursEnabled: Boolean = false,
    val quietStartHHmm: String = "23:00",
    val quietEndHHmm: String = "07:00",
    val missedGraceMinutes: Int = 120,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val privateNotificationMode: Boolean = false
)

object BloodSugarContext {
    const val FASTING = "fasting"
    const val POST_MEAL = "post_meal"
    const val BEDTIME = "bedtime"
    const val RANDOM = "random"
}

object CalorieMealType {
    const val BREAKFAST = "breakfast"
    const val LUNCH = "lunch"
    const val DINNER = "dinner"
    const val SNACK = "snack"
}

@Entity(
    tableName = "blood_sugar_readings",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["userId", "timestampMillis"])
    ]
)
data class BloodSugarEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val valueMgDl: Double,
    val context: String = BloodSugarContext.FASTING, // fasting | post_meal | bedtime | random
    val timestampMillis: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(
    tableName = "blood_pressure_readings",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["userId", "timestampMillis"])
    ]
)
data class BloodPressureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val systolic: Int,
    val diastolic: Int,
    val pulse: Int? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(
    tableName = "weight_entries",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["userId", "dateMillis"])
    ]
)
data class WeightEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val weightKg: Double,
    val dateMillis: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(
    tableName = "calorie_entries",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["userId", "dateStr"]),
        Index(value = ["userId", "timestampMillis"])
    ]
)
data class CalorieEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val mealType: String = CalorieMealType.BREAKFAST, // breakfast | lunch | dinner | snack
    val foodName: String,
    val calories: Int,
    val dateStr: String, // yyyy-MM-dd
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_tracking_prefs")
data class DailyTrackingPrefsEntity(
    @PrimaryKey val userId: Long,
    val heightCm: Double? = null,
    val goalWeightKg: Double? = null,
    val dailyCalorieGoal: Int? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
