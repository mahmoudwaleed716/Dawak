package com.example.data.water

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

object WaterTrackerConstants {
    const val COLLECTION_WATER_TRACKER = "waterTracker"
    const val DOC_CONFIG = "config"
    const val DOC_TYPE_CONFIG = "water_config"
    const val DOC_TYPE_DAILY_LOG = "water_daily_log"

    const val MIN_DAILY_GOAL_LITERS = 3.0
    const val DEFAULT_DAILY_GOAL_LITERS = 3.0
    const val MAX_DAILY_GOAL_LITERS = 10.0
    const val GOAL_STEP_LITERS = 0.5
    const val INTAKE_EXTRA_MARGIN_LITERS = 2.0
    const val MAX_ENTRIES_PER_DAY = 30

    val DEFAULT_REMINDER_TIMES: List<String> = listOf("09:00", "14:00", "20:00")
    val TIME_REGEX = Regex("^(0[0-9]|1[0-9]|2[0-3]):[0-5][0-9]$")
    val ISO_DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

    fun clampGoal(liters: Double): Double {
        val snapped = (liters * 2.0).roundToInt() / 2.0
        return snapped.coerceIn(MIN_DAILY_GOAL_LITERS, MAX_DAILY_GOAL_LITERS)
    }

    fun maxAllowedIntake(goalLiters: Double): Double =
        round2(clampGoal(goalLiters) + INTAKE_EXTRA_MARGIN_LITERS)

    fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0

    fun sanitizeReminderTimes(times: List<String>): List<String> {
        return List(3) { idx ->
            val candidate = times.getOrNull(idx)?.trim().orEmpty()
            if (TIME_REGEX.matches(candidate)) candidate else DEFAULT_REMINDER_TIMES[idx]
        }
    }

    fun formatTime(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun parseTime(time: String, fallback: Pair<Int, Int> = 9 to 0): Pair<Int, Int> {
        if (!TIME_REGEX.matches(time.trim())) return fallback
        val parts = time.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: fallback.first
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: fallback.second
        return h to m
    }

    fun todayIsoDate(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(nowMillis)
    }

    fun last7DaysIsoDates(nowMillis: Long = System.currentTimeMillis()): List<String> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val result = ArrayList<String>(7)
        cal.add(Calendar.DAY_OF_YEAR, -6)
        repeat(7) {
            result.add(sdf.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }

    fun dayLogDocId(isoDate: String): String = "day_$isoDate"
}

@Keep
@IgnoreExtraProperties
data class WaterTrackerConfig(
    val docType: String = WaterTrackerConstants.DOC_TYPE_CONFIG,
    val uid: String = "",
    val dailyGoalLiters: Double = WaterTrackerConstants.DEFAULT_DAILY_GOAL_LITERS,
    val remindersEnabled: Boolean = true,
    val reminderTimes: List<String> = WaterTrackerConstants.DEFAULT_REMINDER_TIMES,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WaterDailyLog(
    val docType: String = WaterTrackerConstants.DOC_TYPE_DAILY_LOG,
    val uid: String = "",
    val date: String = "",
    val goalLiters: Double = WaterTrackerConstants.DEFAULT_DAILY_GOAL_LITERS,
    val intakeLiters: Double = 0.0,
    val entries: List<Double> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class WaterTrackerSnapshot(
    val config: WaterTrackerConfig = WaterTrackerConfig(),
    val hasSavedConfig: Boolean = false,
    val logsByDate: Map<String, WaterDailyLog> = emptyMap()
) {
    fun todayLog(todayIso: String = WaterTrackerConstants.todayIsoDate()): WaterDailyLog {
        return logsByDate[todayIso] ?: WaterDailyLog(
            uid = config.uid,
            date = todayIso,
            goalLiters = config.dailyGoalLiters,
            intakeLiters = 0.0,
            entries = emptyList()
        )
    }
}

sealed class WaterAddResult {
    data class Added(val addedLiters: Double, val newTotalLiters: Double, val capped: Boolean) : WaterAddResult()
    data class AlreadyAtCap(val maxLiters: Double) : WaterAddResult()
    data class EntryLimitReached(val maxEntries: Int) : WaterAddResult()
}

class WaterTrackerRepository(
    context: Context,
    private val firestore: FirebaseFirestore? = runCatching {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }.getOrNull()
) {
    private fun waterCollection(db: FirebaseFirestore, uid: String) =
        db.collection("users").document(uid).collection(WaterTrackerConstants.COLLECTION_WATER_TRACKER)

    fun observeWaterTracker(uid: String): Flow<WaterTrackerSnapshot> = callbackFlow {
        if (uid.isBlank()) {
            trySend(WaterTrackerSnapshot())
            close()
            return@callbackFlow
        }
        val db = firestore
        if (db == null) {
            close(IllegalStateException("Firestore unavailable"))
            return@callbackFlow
        }
        val bgExecutor = Dispatchers.Default.asExecutor()
        val registration = waterCollection(db, uid)
            .limit(120L)
            .addSnapshotListener(bgExecutor) { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "observeWaterTracker error for users/$uid/waterTracker", error)
                    close(error)
                    return@addSnapshotListener
                }
                var parsedConfig: WaterTrackerConfig? = null
                val parsedLogs = LinkedHashMap<String, WaterDailyLog>()

                snapshot?.documents.orEmpty().forEach { doc ->
                    val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@forEach
                    val docType = data["docType"] as? String ?: return@forEach
                    when (docType) {
                        WaterTrackerConstants.DOC_TYPE_CONFIG -> {
                            val rawGoal = (data["dailyGoalLiters"] as? Number)?.toDouble()
                                ?: WaterTrackerConstants.DEFAULT_DAILY_GOAL_LITERS
                            val rawTimes = (data["reminderTimes"] as? List<*>)
                                ?.mapNotNull { it as? String }
                                .orEmpty()
                            parsedConfig = WaterTrackerConfig(
                                docType = docType,
                                uid = data["uid"] as? String ?: uid,
                                dailyGoalLiters = WaterTrackerConstants.clampGoal(rawGoal),
                                remindersEnabled = data["remindersEnabled"] as? Boolean ?: true,
                                reminderTimes = WaterTrackerConstants.sanitizeReminderTimes(rawTimes),
                                createdAt = data["createdAt"] as? Timestamp,
                                updatedAt = data["updatedAt"] as? Timestamp
                            )
                        }

                        WaterTrackerConstants.DOC_TYPE_DAILY_LOG -> {
                            val date = data["date"] as? String ?: ""
                            if (WaterTrackerConstants.ISO_DATE_REGEX.matches(date)) {
                                val rawGoal = (data["goalLiters"] as? Number)?.toDouble()
                                    ?: WaterTrackerConstants.DEFAULT_DAILY_GOAL_LITERS
                                val safeGoal = WaterTrackerConstants.clampGoal(rawGoal)
                                val rawIntake = (data["intakeLiters"] as? Number)?.toDouble() ?: 0.0
                                val safeIntake = WaterTrackerConstants.round2(
                                    rawIntake.coerceIn(0.0, WaterTrackerConstants.maxAllowedIntake(safeGoal))
                                )
                                val rawEntries = (data["entries"] as? List<*>)
                                    ?.mapNotNull { (it as? Number)?.toDouble() }
                                    ?.filter { it > 0.0 && it <= 3.0 }
                                    ?.take(WaterTrackerConstants.MAX_ENTRIES_PER_DAY)
                                    .orEmpty()
                                parsedLogs[date] = WaterDailyLog(
                                    docType = docType,
                                    uid = data["uid"] as? String ?: uid,
                                    date = date,
                                    goalLiters = safeGoal,
                                    intakeLiters = safeIntake,
                                    entries = rawEntries,
                                    createdAt = data["createdAt"] as? Timestamp,
                                    updatedAt = data["updatedAt"] as? Timestamp
                                )
                            }
                        }
                    }
                }

                trySend(
                    WaterTrackerSnapshot(
                        config = parsedConfig ?: WaterTrackerConfig(uid = uid),
                        hasSavedConfig = parsedConfig != null,
                        logsByDate = parsedLogs
                    )
                )
            }

        awaitClose { registration.remove() }
    }

    suspend fun saveConfig(
        uid: String,
        hasExistingConfig: Boolean,
        dailyGoalLiters: Double,
        remindersEnabled: Boolean,
        reminderTimes: List<String>
    ): Result<WaterTrackerConfig> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val safeGoal = WaterTrackerConstants.clampGoal(dailyGoalLiters)
        val safeTimes = WaterTrackerConstants.sanitizeReminderTimes(reminderTimes)
        val docRef = waterCollection(db, uid).document(WaterTrackerConstants.DOC_CONFIG)
        return try {
            if (hasExistingConfig) {
                docRef.update(
                    mapOf(
                        "dailyGoalLiters" to safeGoal,
                        "remindersEnabled" to remindersEnabled,
                        "reminderTimes" to safeTimes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "docType" to WaterTrackerConstants.DOC_TYPE_CONFIG,
                        "uid" to uid,
                        "dailyGoalLiters" to safeGoal,
                        "remindersEnabled" to remindersEnabled,
                        "reminderTimes" to safeTimes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(
                WaterTrackerConfig(
                    uid = uid,
                    dailyGoalLiters = safeGoal,
                    remindersEnabled = remindersEnabled,
                    reminderTimes = safeTimes
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "saveConfig failed for users/$uid/waterTracker/config", e)
            Result.failure(e)
        }
    }

    suspend fun addWaterIntake(
        uid: String,
        snapshot: WaterTrackerSnapshot,
        deltaLiters: Double,
        todayIso: String = WaterTrackerConstants.todayIsoDate()
    ): Result<WaterAddResult> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        if (!WaterTrackerConstants.ISO_DATE_REGEX.matches(todayIso)) {
            return Result.failure(IllegalArgumentException("Invalid ISO date"))
        }

        val currentGoal = WaterTrackerConstants.clampGoal(snapshot.config.dailyGoalLiters)
        val maxCap = WaterTrackerConstants.maxAllowedIntake(currentGoal)
        val existingLog = snapshot.logsByDate[todayIso]
        val currentIntake = existingLog?.intakeLiters ?: 0.0
        val currentEntries = existingLog?.entries.orEmpty()

        if (currentEntries.size >= WaterTrackerConstants.MAX_ENTRIES_PER_DAY) {
            return Result.success(WaterAddResult.EntryLimitReached(WaterTrackerConstants.MAX_ENTRIES_PER_DAY))
        }
        val remainingRoom = WaterTrackerConstants.round2(maxCap - currentIntake)
        if (remainingRoom <= 0.009) {
            return Result.success(WaterAddResult.AlreadyAtCap(maxCap))
        }

        val safeDelta = WaterTrackerConstants.round2(deltaLiters.coerceIn(0.1, 3.0))
        val actualAdded = WaterTrackerConstants.round2(minOf(safeDelta, remainingRoom))
        val capped = actualAdded < safeDelta - 0.009
        val newTotal = WaterTrackerConstants.round2((currentIntake + actualAdded).coerceAtMost(maxCap))
        val newEntries = currentEntries + actualAdded

        val docId = WaterTrackerConstants.dayLogDocId(todayIso)
        val docRef = waterCollection(db, uid).document(docId)
        return try {
            if (existingLog != null) {
                docRef.update(
                    mapOf(
                        "goalLiters" to currentGoal,
                        "intakeLiters" to newTotal,
                        "entries" to newEntries,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "docType" to WaterTrackerConstants.DOC_TYPE_DAILY_LOG,
                        "uid" to uid,
                        "date" to todayIso,
                        "goalLiters" to currentGoal,
                        "intakeLiters" to newTotal,
                        "entries" to newEntries,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(
                WaterAddResult.Added(
                    addedLiters = actualAdded,
                    newTotalLiters = newTotal,
                    capped = capped
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "addWaterIntake failed for users/$uid/waterTracker/$docId", e)
            Result.failure(e)
        }
    }

    suspend fun undoLastEntry(
        uid: String,
        snapshot: WaterTrackerSnapshot,
        todayIso: String = WaterTrackerConstants.todayIsoDate()
    ): Result<Double?> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val existingLog = snapshot.logsByDate[todayIso] ?: return Result.success(null)
        if (existingLog.entries.isEmpty()) return Result.success(null)

        val removedAmount = existingLog.entries.last()
        val updatedEntries = existingLog.entries.dropLast(1)
        val recomputedTotal = WaterTrackerConstants.round2(
            if (updatedEntries.isEmpty()) 0.0 else updatedEntries.sum()
        ).coerceAtLeast(0.0)
        val configGoal = WaterTrackerConstants.clampGoal(snapshot.config.dailyGoalLiters)
        // Ensure stored goalLiters keeps intakeLiters <= goalLiters + 2.0 even if user lowered goal earlier
        val safeGoalForRule = WaterTrackerConstants.clampGoal(
            maxOf(configGoal, recomputedTotal - WaterTrackerConstants.INTAKE_EXTRA_MARGIN_LITERS)
        )
        val docId = WaterTrackerConstants.dayLogDocId(todayIso)
        val docRef = waterCollection(db, uid).document(docId)
        return try {
            docRef.update(
                mapOf(
                    "goalLiters" to safeGoalForRule,
                    "intakeLiters" to recomputedTotal,
                    "entries" to updatedEntries,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(removedAmount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "undoLastEntry failed for users/$uid/waterTracker/$docId", e)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "WaterTrackerRepository"
    }
}
