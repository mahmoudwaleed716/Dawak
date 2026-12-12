package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthDao {
    // --- Medications (strictly scoped by userId) ---
    @Query("SELECT * FROM health_medications WHERE userId = :userId ORDER BY CASE WHEN status = 'active' THEN 0 ELSE 1 END, updatedAt DESC, id DESC")
    fun observeMedications(userId: Long): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM health_medications WHERE userId = :userId ORDER BY id DESC")
    suspend fun getMedicationsSnapshot(userId: Long): List<MedicationEntity>

    @Query("SELECT * FROM health_medications WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getMedicationById(id: Long, userId: Long): MedicationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedication(entity: MedicationEntity): Long

    @Update
    suspend fun updateMedication(entity: MedicationEntity)

    @Query("DELETE FROM health_medications WHERE id = :id AND userId = :userId")
    suspend fun deleteMedicationById(id: Long, userId: Long)

    @Query("DELETE FROM health_medications WHERE userId = :userId")
    suspend fun deleteAllMedicationsForUser(userId: Long)

    // --- Dose Logs (strictly scoped by userId) ---
    @Query(
        """
        SELECT * FROM health_dose_logs
        WHERE userId = :userId AND scheduledDate BETWEEN :startDate AND :endDate
        ORDER BY scheduledAtMillis ASC, id ASC
        """
    )
    fun observeDoseLogsInRange(userId: Long, startDate: String, endDate: String): Flow<List<DoseLogEntity>>

    @Query("SELECT * FROM health_dose_logs WHERE userId = :userId AND medicationId = :medicationId ORDER BY scheduledAtMillis DESC LIMIT 60")
    fun observeDoseLogsForMedication(userId: Long, medicationId: Long): Flow<List<DoseLogEntity>>

    @Query("SELECT * FROM health_dose_logs WHERE userId = :userId ORDER BY scheduledAtMillis ASC")
    suspend fun getDoseLogsSnapshot(userId: Long): List<DoseLogEntity>

    @Query("SELECT * FROM health_dose_logs WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getDoseLogById(id: Long, userId: Long): DoseLogEntity?

    @Query(
        """
        SELECT * FROM health_dose_logs
        WHERE userId = :userId AND medicationId = :medicationId
          AND scheduledDate = :scheduledDate AND scheduledTime = :scheduledTime
        LIMIT 1
        """
    )
    suspend fun findDoseLogBySlot(
        userId: Long,
        medicationId: Long,
        scheduledDate: String,
        scheduledTime: String
    ): DoseLogEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDoseLogsIgnoreConflict(logs: List<DoseLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDoseLog(log: DoseLogEntity): Long

    @Update
    suspend fun updateDoseLog(log: DoseLogEntity)

    @Query("DELETE FROM health_dose_logs WHERE medicationId = :medicationId AND userId = :userId AND status IN ('upcoming', 'snoozed')")
    suspend fun deletePendingLogsForMedication(medicationId: Long, userId: Long)

    @Query("DELETE FROM health_dose_logs WHERE medicationId = :medicationId AND userId = :userId")
    suspend fun deleteAllLogsForMedication(medicationId: Long, userId: Long)

    @Query("DELETE FROM health_dose_logs WHERE userId = :userId")
    suspend fun deleteAllDoseLogsForUser(userId: Long)

    // --- Health Profile (strictly scoped by userId) ---
    @Query("SELECT * FROM health_profiles WHERE userId = :userId LIMIT 1")
    fun observeHealthProfile(userId: Long): Flow<HealthProfileEntity?>

    @Query("SELECT * FROM health_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getHealthProfile(userId: Long): HealthProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHealthProfile(profile: HealthProfileEntity)

    @Query("DELETE FROM health_profiles WHERE userId = :userId")
    suspend fun deleteHealthProfileForUser(userId: Long)

    // --- Health Settings (strictly scoped by userId) ---
    @Query("SELECT * FROM health_settings WHERE userId = :userId LIMIT 1")
    fun observeHealthSettings(userId: Long): Flow<HealthSettingsEntity?>

    @Query("SELECT * FROM health_settings WHERE userId = :userId LIMIT 1")
    suspend fun getHealthSettings(userId: Long): HealthSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHealthSettings(settings: HealthSettingsEntity)

    @Query("DELETE FROM health_settings WHERE userId = :userId")
    suspend fun deleteHealthSettingsForUser(userId: Long)


    // --- Blood Sugar Readings (strictly scoped by userId) ---
    @Query("SELECT * FROM blood_sugar_readings WHERE userId = :userId ORDER BY timestampMillis DESC, id DESC")
    fun observeBloodSugar(userId: Long): Flow<List<BloodSugarEntity>>

    @Query("SELECT * FROM blood_sugar_readings WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getBloodSugarById(id: Long, userId: Long): BloodSugarEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBloodSugar(entity: BloodSugarEntity): Long

    @Update
    suspend fun updateBloodSugar(entity: BloodSugarEntity)

    @Query("DELETE FROM blood_sugar_readings WHERE id = :id AND userId = :userId")
    suspend fun deleteBloodSugarById(id: Long, userId: Long)

    @Query("DELETE FROM blood_sugar_readings WHERE userId = :userId")
    suspend fun deleteAllBloodSugarForUser(userId: Long)

    // --- Blood Pressure Readings (strictly scoped by userId) ---
    @Query("SELECT * FROM blood_pressure_readings WHERE userId = :userId ORDER BY timestampMillis DESC, id DESC")
    fun observeBloodPressure(userId: Long): Flow<List<BloodPressureEntity>>

    @Query("SELECT * FROM blood_pressure_readings WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getBloodPressureById(id: Long, userId: Long): BloodPressureEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBloodPressure(entity: BloodPressureEntity): Long

    @Update
    suspend fun updateBloodPressure(entity: BloodPressureEntity)

    @Query("DELETE FROM blood_pressure_readings WHERE id = :id AND userId = :userId")
    suspend fun deleteBloodPressureById(id: Long, userId: Long)

    @Query("DELETE FROM blood_pressure_readings WHERE userId = :userId")
    suspend fun deleteAllBloodPressureForUser(userId: Long)

    // --- Weight Entries (strictly scoped by userId) ---
    @Query("SELECT * FROM weight_entries WHERE userId = :userId ORDER BY dateMillis DESC, id DESC")
    fun observeWeightEntries(userId: Long): Flow<List<WeightEntryEntity>>

    @Query("SELECT * FROM weight_entries WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getWeightEntryById(id: Long, userId: Long): WeightEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightEntry(entity: WeightEntryEntity): Long

    @Update
    suspend fun updateWeightEntry(entity: WeightEntryEntity)

    @Query("DELETE FROM weight_entries WHERE id = :id AND userId = :userId")
    suspend fun deleteWeightEntryById(id: Long, userId: Long)

    @Query("DELETE FROM weight_entries WHERE userId = :userId")
    suspend fun deleteAllWeightEntriesForUser(userId: Long)

    // --- Calorie Entries (strictly scoped by userId) ---
    @Query("SELECT * FROM calorie_entries WHERE userId = :userId ORDER BY dateStr DESC, timestampMillis DESC, id DESC")
    fun observeCalorieEntries(userId: Long): Flow<List<CalorieEntryEntity>>

    @Query("SELECT * FROM calorie_entries WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getCalorieEntryById(id: Long, userId: Long): CalorieEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalorieEntry(entity: CalorieEntryEntity): Long

    @Update
    suspend fun updateCalorieEntry(entity: CalorieEntryEntity)

    @Query("DELETE FROM calorie_entries WHERE id = :id AND userId = :userId")
    suspend fun deleteCalorieEntryById(id: Long, userId: Long)

    @Query("DELETE FROM calorie_entries WHERE userId = :userId")
    suspend fun deleteAllCalorieEntriesForUser(userId: Long)

    // --- Daily Tracking Prefs (strictly scoped by userId) ---
    @Query("SELECT * FROM daily_tracking_prefs WHERE userId = :userId LIMIT 1")
    fun observeDailyTrackingPrefs(userId: Long): Flow<DailyTrackingPrefsEntity?>

    @Query("SELECT * FROM daily_tracking_prefs WHERE userId = :userId LIMIT 1")
    suspend fun getDailyTrackingPrefs(userId: Long): DailyTrackingPrefsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyTrackingPrefs(prefs: DailyTrackingPrefsEntity)

    @Query("DELETE FROM daily_tracking_prefs WHERE userId = :userId")
    suspend fun deleteDailyTrackingPrefsForUser(userId: Long)

    @Transaction
    suspend fun deleteAllHealthData(userId: Long) {
        val existingSettings = getHealthSettings(userId)
        deleteAllDoseLogsForUser(userId)
        deleteAllMedicationsForUser(userId)
        deleteHealthProfileForUser(userId)
        deleteHealthSettingsForUser(userId)
        deleteAllBloodSugarForUser(userId)
        deleteAllBloodPressureForUser(userId)
        deleteAllWeightEntriesForUser(userId)
        deleteAllCalorieEntriesForUser(userId)
        deleteDailyTrackingPrefsForUser(userId)
        if (existingSettings?.consentAccepted == true) {
            upsertHealthSettings(
                HealthSettingsEntity(
                    userId = userId,
                    consentAccepted = true,
                    consentAcceptedAt = existingSettings.consentAcceptedAt
                )
            )
        }
    }
}
