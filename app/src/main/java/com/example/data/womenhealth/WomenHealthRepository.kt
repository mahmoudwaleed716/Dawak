package com.example.data.womenhealth

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.repository.OperationType
import com.example.data.repository.handleFirestoreError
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
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

object WomenHealthDocType {
    const val CYCLE_CONFIG = "cycle_config"
    const val PERIOD_CYCLE = "period_cycle"
    const val DAILY_LOG = "daily_log"
    const val OVULATION_LOG = "ovulation_log"
    const val PREGNANCY_CONFIG = "pregnancy_config"
    const val PREGNANCY_APPOINTMENT = "pregnancy_appointment"
    const val PREGNANCY_WEIGHT = "pregnancy_weight"
    const val PREGNANCY_SYMPTOM = "pregnancy_symptom"
    const val PREGNANCY_KICK_SESSION = "pregnancy_kick_session"
}

@Keep
@IgnoreExtraProperties
data class WomenCycleConfig(
    val docType: String = WomenHealthDocType.CYCLE_CONFIG,
    val uid: String = "",
    val setupCompleted: Boolean = false,
    val lastPeriodStartDate: String = "",
    val averageCycleLength: Int = 28,
    val periodLength: Int = 5,
    val reminderEnabled: Boolean = false,
    val fertileReminderEnabled: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PeriodCycleRecord(
    val id: String = "",
    val docType: String = WomenHealthDocType.PERIOD_CYCLE,
    val uid: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val note: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WomenDailyLogRecord(
    val id: String = "",
    val docType: String = WomenHealthDocType.DAILY_LOG,
    val uid: String = "",
    val date: String = "",
    val symptoms: List<String> = emptyList(),
    val note: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WomenOvulationLogRecord(
    val id: String = "",
    val docType: String = WomenHealthDocType.OVULATION_LOG,
    val uid: String = "",
    val date: String = "",
    val lhResult: String = "", // "", "negative", "positive"
    val basalTempC: Double? = null,
    val cervicalMucusNote: String = "",
    val note: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class WomenHealthSnapshot(
    val config: WomenCycleConfig? = null,
    val cycles: List<PeriodCycleRecord> = emptyList(),
    val dailyLogsByDate: Map<String, WomenDailyLogRecord> = emptyMap(),
    val ovulationLogsByDate: Map<String, WomenOvulationLogRecord> = emptyMap(),
    val pregnancyConfig: PregnancyConfigRecord? = null,
    val pregnancyAppointments: List<PregnancyAppointmentRecord> = emptyList(),
    val pregnancyWeights: List<PregnancyWeightRecord> = emptyList(),
    val pregnancySymptoms: List<PregnancySymptomRecord> = emptyList(),
    val pregnancyKickSessions: List<PregnancyKickSessionRecord> = emptyList()
)

data class CyclePredictionInfo(
    val effectiveAverageCycleLength: Int,
    val periodLength: Int,
    val anchorStartDate: String,
    val nextPeriodStartDate: String,
    val daysUntilNextPeriod: Int,
    val recalculatedFromHistory: Boolean
)

enum class TodayFertilityStatus {
    OUTSIDE_FERTILE,
    FERTILE_WINDOW,
    OVULATION_DAY
}

data class OvulationPredictionInfo(
    val nextOvulationDate: String,
    val daysUntilOvulation: Int,
    val fertileWindowStartDate: String,
    val fertileWindowEndDate: String,
    val todayStatus: TodayFertilityStatus,
    val ovulationDates: Set<String>,
    val fertileWindowDates: Set<String>,
    val currentCycleStartDate: String,
    val currentCycleEndDate: String
)

object WomenCycleCalendarMath {
    private val isoPattern = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

    private fun isoFormat(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

    fun isValidIsoDate(dateStr: String): Boolean {
        if (!isoPattern.matches(dateStr)) return false
        return runCatching { isoFormat().parse(dateStr) != null }.getOrDefault(false)
    }

    fun todayIsoDate(): String = millisToIsoDate(System.currentTimeMillis())

    fun millisToIsoDate(millis: Long): String = isoFormat().format(Date(millis))

    fun isoDateToCalendar(dateStr: String): Calendar? {
        if (!isoPattern.matches(dateStr)) return null
        val parsed = runCatching { isoFormat().parse(dateStr) }.getOrNull() ?: return null
        return Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun isoDateToMillis(dateStr: String): Long? = isoDateToCalendar(dateStr)?.timeInMillis

    fun addDays(dateStr: String, days: Int): String {
        val cal = isoDateToCalendar(dateStr) ?: return dateStr
        cal.add(Calendar.DAY_OF_YEAR, days)
        return millisToIsoDate(cal.timeInMillis)
    }

    fun daysBetween(startIso: String, endIso: String): Int? {
        val startCal = isoDateToCalendar(startIso) ?: return null
        val endCal = isoDateToCalendar(endIso) ?: return null
        val diffMs = endCal.timeInMillis - startCal.timeInMillis
        return (diffMs.toDouble() / TimeUnit.DAYS.toMillis(1).toDouble()).roundToInt()
    }

    fun formatDisplayDate(isoDate: String): String {
        val cal = isoDateToCalendar(isoDate) ?: return isoDate
        return SimpleDateFormat("yyyy/MM/dd", Locale.US).format(cal.time)
    }

    /**
     * Computes average cycle length from the last up to 6 consecutive logged cycles
     * whose interval falls within 15..60 days. Returns null if fewer than 2 valid cycles exist.
     */
    fun recalculateAverageFromCycles(cycles: List<PeriodCycleRecord>): Int? {
        val sorted = cycles
            .filter { isValidIsoDate(it.startDate) }
            .sortedBy { it.startDate }
        if (sorted.size < 2) return null

        val intervals = mutableListOf<Int>()
        for (i in 0 until sorted.lastIndex) {
            val diff = daysBetween(sorted[i].startDate, sorted[i + 1].startDate)
            if (diff != null && diff in 15..60) {
                intervals.add(diff)
            }
        }
        if (intervals.isEmpty()) return null
        return intervals.takeLast(6).average().roundToInt().coerceIn(15, 60)
    }

    /**
     * Maps each cycle ID to its calculated cycle length (days until next logged cycle's startDate).
     */
    fun computeCycleLengthsById(cycles: List<PeriodCycleRecord>): Map<String, Int> {
        val sorted = cycles
            .filter { isValidIsoDate(it.startDate) }
            .sortedBy { it.startDate }
        val result = mutableMapOf<String, Int>()
        for (i in 0 until sorted.lastIndex) {
            val diff = daysBetween(sorted[i].startDate, sorted[i + 1].startDate)
            if (diff != null && diff > 0) {
                result[sorted[i].id] = diff
            }
        }
        return result
    }

    fun computePrediction(
        config: WomenCycleConfig?,
        cycles: List<PeriodCycleRecord>,
        todayIso: String = todayIsoDate()
    ): CyclePredictionInfo? {
        if (config == null || !config.setupCompleted) return null
        val latestCycleStart = cycles
            .filter { isValidIsoDate(it.startDate) }
            .maxByOrNull { it.startDate }
            ?.startDate
        val anchor = latestCycleStart
            ?: config.lastPeriodStartDate.takeIf { isValidIsoDate(it) }
            ?: return null

        val recalculated = recalculateAverageFromCycles(cycles)
        val effectiveAvg = (recalculated ?: config.averageCycleLength).coerceIn(15, 60)
        val periodLen = config.periodLength.coerceIn(1, 15)

        val nextStart = addDays(anchor, effectiveAvg)
        val daysUntil = daysBetween(todayIso, nextStart) ?: 0
        return CyclePredictionInfo(
            effectiveAverageCycleLength = effectiveAvg,
            periodLength = periodLen,
            anchorStartDate = anchor,
            nextPeriodStartDate = nextStart,
            daysUntilNextPeriod = daysUntil,
            recalculatedFromHistory = recalculated != null
        )
    }

    /**
     * Returns all ISO dates covered by logged period cycles (using endDate if set, or periodLength fallback if ongoing).
     */
    fun loggedPeriodDates(
        cycles: List<PeriodCycleRecord>,
        fallbackPeriodLength: Int
    ): Set<String> {
        val dates = mutableSetOf<String>()
        val safeLen = fallbackPeriodLength.coerceIn(1, 15)
        cycles.forEach { cycle ->
            if (!isValidIsoDate(cycle.startDate)) return@forEach
            val duration = if (isValidIsoDate(cycle.endDate)) {
                val diff = daysBetween(cycle.startDate, cycle.endDate)
                if (diff != null && diff >= 0) (diff + 1).coerceAtMost(21) else safeLen
            } else {
                safeLen
            }
            for (d in 0 until duration) {
                dates.add(addDays(cycle.startDate, d))
            }
        }
        return dates
    }

    /**
     * Returns predicted period ISO dates for the next 6 projected cycles starting from prediction.nextPeriodStartDate.
     */
    fun predictedPeriodDates(prediction: CyclePredictionInfo?): Set<String> {
        if (prediction == null) return emptySet()
        val dates = mutableSetOf<String>()
        for (cycleIdx in 0 until 6) {
            val cycleStart = addDays(
                prediction.nextPeriodStartDate,
                cycleIdx * prediction.effectiveAverageCycleLength
            )
            for (d in 0 until prediction.periodLength) {
                dates.add(addDays(cycleStart, d))
            }
        }
        return dates
    }

    /**
     * Estimates ovulation day as predictedNextPeriodDate - 14 days, and fertile window as
     * the 5 days before ovulation plus ovulation day itself (6 days total).
     * Projects across previous/current and next 6 cycles for calendar display.
     */
    fun computeOvulationPrediction(
        prediction: CyclePredictionInfo?,
        todayIso: String = todayIsoDate()
    ): OvulationPredictionInfo? {
        if (prediction == null) return null
        val avgLen = prediction.effectiveAverageCycleLength.coerceIn(15, 60)

        val ovulationDates = mutableSetOf<String>()
        val fertileWindowDates = mutableSetOf<String>()

        for (cycleIdx in -1..6) {
            val cycleNextPeriod = addDays(prediction.nextPeriodStartDate, cycleIdx * avgLen)
            val ovulDate = addDays(cycleNextPeriod, -14)
            ovulationDates.add(ovulDate)
            for (offset in -5..0) {
                fertileWindowDates.add(addDays(ovulDate, offset))
            }
        }

        val todayStatus = when {
            todayIso in ovulationDates -> TodayFertilityStatus.OVULATION_DAY
            todayIso in fertileWindowDates -> TodayFertilityStatus.FERTILE_WINDOW
            else -> TodayFertilityStatus.OUTSIDE_FERTILE
        }

        var candidatePeriodStart = prediction.nextPeriodStartDate
        var candidateOvulation = addDays(candidatePeriodStart, -14)
        var guard = 0
        while (candidateOvulation < todayIso && guard < 12) {
            candidatePeriodStart = addDays(candidatePeriodStart, avgLen)
            candidateOvulation = addDays(candidatePeriodStart, -14)
            guard++
        }

        val daysUntilOvulation = (daysBetween(todayIso, candidateOvulation) ?: 0).coerceAtLeast(0)
        val fertileStart = addDays(candidateOvulation, -5)
        val fertileEnd = candidateOvulation

        val cycleEnd = maxOf(addDays(prediction.nextPeriodStartDate, -1), todayIso)

        return OvulationPredictionInfo(
            nextOvulationDate = candidateOvulation,
            daysUntilOvulation = daysUntilOvulation,
            fertileWindowStartDate = fertileStart,
            fertileWindowEndDate = fertileEnd,
            todayStatus = todayStatus,
            ovulationDates = ovulationDates,
            fertileWindowDates = fertileWindowDates,
            currentCycleStartDate = prediction.anchorStartDate,
            currentCycleEndDate = cycleEnd
        )
    }
}

class WomenHealthRepository(
    context: Context,
    private val firestore: FirebaseFirestore? = runCatching {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }.getOrNull()
) {
    private fun userDoc(db: FirebaseFirestore, uid: String) =
        db.collection("users").document(uid)

    private fun womenHealthCollection(db: FirebaseFirestore, uid: String) =
        userDoc(db, uid).collection("womenHealth")

    suspend fun syncUserGenderProfile(uid: String, gender: String): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val normalizedGender = when (gender.trim().lowercase()) {
            "female" -> "female"
            "male" -> "male"
            else -> "unknown"
        }
        val path = "users/$uid"
        return try {
            val payload = mapOf(
                "uid" to uid,
                "gender" to normalizedGender,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(db, uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeWomenHealth(uid: String): Flow<WomenHealthSnapshot> = callbackFlow {
        if (uid.isBlank()) {
            trySend(WomenHealthSnapshot())
            close()
            return@callbackFlow
        }
        val db = firestore
        if (db == null) {
            close(IllegalStateException("Firestore unavailable"))
            return@callbackFlow
        }
        val path = "users/$uid/womenHealth"
        val bgExecutor = Dispatchers.Default.asExecutor()
        val registration = womenHealthCollection(db, uid)
            .limit(200L)
            .addSnapshotListener(bgExecutor) { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val docs = snapshot?.documents.orEmpty()
                var config: WomenCycleConfig? = null
                val cycles = mutableListOf<PeriodCycleRecord>()
                val logs = mutableMapOf<String, WomenDailyLogRecord>()
                val ovulationLogs = mutableMapOf<String, WomenOvulationLogRecord>()
                var pregnancyConfig: PregnancyConfigRecord? = null
                val pregnancyAppointments = mutableListOf<PregnancyAppointmentRecord>()
                val pregnancyWeights = mutableListOf<PregnancyWeightRecord>()
                val pregnancySymptoms = mutableListOf<PregnancySymptomRecord>()
                val pregnancyKickSessions = mutableListOf<PregnancyKickSessionRecord>()

                docs.forEach { doc ->
                    val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@forEach
                    val docType = data["docType"] as? String ?: return@forEach
                    when (docType) {
                        WomenHealthDocType.CYCLE_CONFIG -> {
                            config = WomenCycleConfig(
                                docType = docType,
                                uid = data["uid"] as? String ?: uid,
                                setupCompleted = data["setupCompleted"] as? Boolean ?: false,
                                lastPeriodStartDate = data["lastPeriodStartDate"] as? String ?: "",
                                averageCycleLength = ((data["averageCycleLength"] as? Number)?.toInt() ?: 28).coerceIn(15, 60),
                                periodLength = ((data["periodLength"] as? Number)?.toInt() ?: 5).coerceIn(1, 15),
                                reminderEnabled = data["reminderEnabled"] as? Boolean ?: false,
                                fertileReminderEnabled = data["fertileReminderEnabled"] as? Boolean ?: false,
                                createdAt = data["createdAt"] as? Timestamp,
                                updatedAt = data["updatedAt"] as? Timestamp
                            )
                        }

                        WomenHealthDocType.PERIOD_CYCLE -> {
                            val startDate = data["startDate"] as? String ?: ""
                            if (WomenCycleCalendarMath.isValidIsoDate(startDate)) {
                                cycles.add(
                                    PeriodCycleRecord(
                                        id = doc.id,
                                        docType = docType,
                                        uid = data["uid"] as? String ?: uid,
                                        startDate = startDate,
                                        endDate = data["endDate"] as? String ?: "",
                                        note = data["note"] as? String ?: "",
                                        createdAt = data["createdAt"] as? Timestamp,
                                        updatedAt = data["updatedAt"] as? Timestamp
                                    )
                                )
                            }
                        }

                        WomenHealthDocType.DAILY_LOG -> {
                            val date = data["date"] as? String ?: ""
                            if (WomenCycleCalendarMath.isValidIsoDate(date)) {
                                val rawSymptoms = (data["symptoms"] as? List<*>)
                                    ?.mapNotNull { it as? String }
                                    ?.take(20)
                                    .orEmpty()
                                logs[date] = WomenDailyLogRecord(
                                    id = doc.id,
                                    docType = docType,
                                    uid = data["uid"] as? String ?: uid,
                                    date = date,
                                    symptoms = rawSymptoms,
                                    note = data["note"] as? String ?: "",
                                    createdAt = data["createdAt"] as? Timestamp,
                                    updatedAt = data["updatedAt"] as? Timestamp
                                )
                            }
                        }

                        WomenHealthDocType.OVULATION_LOG -> {
                            val date = data["date"] as? String ?: ""
                            if (WomenCycleCalendarMath.isValidIsoDate(date)) {
                                val rawLh = (data["lhResult"] as? String).orEmpty()
                                    .takeIf { it == "" || it == "negative" || it == "positive" }
                                    ?: ""
                                val rawTemp = (data["basalTempC"] as? Number)?.toDouble()
                                    ?.takeIf { it in 34.0..42.0 }
                                ovulationLogs[date] = WomenOvulationLogRecord(
                                    id = doc.id,
                                    docType = docType,
                                    uid = data["uid"] as? String ?: uid,
                                    date = date,
                                    lhResult = rawLh,
                                    basalTempC = rawTemp,
                                    cervicalMucusNote = data["cervicalMucusNote"] as? String ?: "",
                                    note = data["note"] as? String ?: "",
                                    createdAt = data["createdAt"] as? Timestamp,
                                    updatedAt = data["updatedAt"] as? Timestamp
                                )
                            }
                        }

                        WomenHealthDocType.PREGNANCY_CONFIG -> {
                            val rawMode = (data["entryMode"] as? String).orEmpty()
                                .takeIf { it == "lmp" || it == "due_date" }
                                ?: "lmp"
                            pregnancyConfig = PregnancyConfigRecord(
                                docType = docType,
                                uid = data["uid"] as? String ?: uid,
                                active = data["active"] as? Boolean ?: false,
                                entryMode = rawMode,
                                lmpDate = data["lmpDate"] as? String ?: "",
                                dueDate = data["dueDate"] as? String ?: "",
                                createdAt = data["createdAt"] as? Timestamp,
                                updatedAt = data["updatedAt"] as? Timestamp
                            )
                        }

                        WomenHealthDocType.PREGNANCY_APPOINTMENT -> {
                            val date = data["date"] as? String ?: ""
                            val time = data["time"] as? String ?: ""
                            val place = data["doctorOrPlace"] as? String ?: ""
                            if (WomenCycleCalendarMath.isValidIsoDate(date) && PregnancyMath.isValidTime24h(time) && place.isNotBlank()) {
                                pregnancyAppointments.add(
                                    PregnancyAppointmentRecord(
                                        id = doc.id,
                                        docType = docType,
                                        uid = data["uid"] as? String ?: uid,
                                        date = date,
                                        time = time,
                                        doctorOrPlace = place,
                                        note = data["note"] as? String ?: "",
                                        createdAt = data["createdAt"] as? Timestamp,
                                        updatedAt = data["updatedAt"] as? Timestamp
                                    )
                                )
                            }
                        }

                        WomenHealthDocType.PREGNANCY_WEIGHT -> {
                            val date = data["date"] as? String ?: ""
                            val weight = (data["weightKg"] as? Number)?.toDouble()
                            if (WomenCycleCalendarMath.isValidIsoDate(date) && weight != null && weight in 20.0..300.0) {
                                pregnancyWeights.add(
                                    PregnancyWeightRecord(
                                        id = doc.id,
                                        docType = docType,
                                        uid = data["uid"] as? String ?: uid,
                                        date = date,
                                        weightKg = weight,
                                        note = data["note"] as? String ?: "",
                                        createdAt = data["createdAt"] as? Timestamp,
                                        updatedAt = data["updatedAt"] as? Timestamp
                                    )
                                )
                            }
                        }

                        WomenHealthDocType.PREGNANCY_SYMPTOM -> {
                            val date = data["date"] as? String ?: ""
                            val note = data["note"] as? String ?: ""
                            if (WomenCycleCalendarMath.isValidIsoDate(date) && note.isNotBlank()) {
                                pregnancySymptoms.add(
                                    PregnancySymptomRecord(
                                        id = doc.id,
                                        docType = docType,
                                        uid = data["uid"] as? String ?: uid,
                                        date = date,
                                        note = note,
                                        createdAt = data["createdAt"] as? Timestamp,
                                        updatedAt = data["updatedAt"] as? Timestamp
                                    )
                                )
                            }
                        }

                        WomenHealthDocType.PREGNANCY_KICK_SESSION -> {
                            val date = data["date"] as? String ?: ""
                            if (WomenCycleCalendarMath.isValidIsoDate(date)) {
                                pregnancyKickSessions.add(
                                    PregnancyKickSessionRecord(
                                        id = doc.id,
                                        docType = docType,
                                        uid = data["uid"] as? String ?: uid,
                                        date = date,
                                        startedAtMillis = (data["startedAtMillis"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
                                        durationSeconds = ((data["durationSeconds"] as? Number)?.toInt() ?: 0).coerceIn(0, 86400),
                                        kickCount = ((data["kickCount"] as? Number)?.toInt() ?: 0).coerceIn(0, 500),
                                        createdAt = data["createdAt"] as? Timestamp,
                                        updatedAt = data["updatedAt"] as? Timestamp
                                    )
                                )
                            }
                        }
                    }
                }

                trySend(
                    WomenHealthSnapshot(
                        config = config,
                        cycles = cycles.sortedByDescending { it.startDate },
                        dailyLogsByDate = logs,
                        ovulationLogsByDate = ovulationLogs,
                        pregnancyConfig = pregnancyConfig,
                        pregnancyAppointments = pregnancyAppointments.sortedWith(
                            compareBy<PregnancyAppointmentRecord> { it.date }.thenBy { it.time }
                        ),
                        pregnancyWeights = pregnancyWeights.sortedByDescending { it.date },
                        pregnancySymptoms = pregnancySymptoms.sortedByDescending { it.date },
                        pregnancyKickSessions = pregnancyKickSessions.sortedByDescending { it.startedAtMillis }
                    )
                )
            }

        awaitClose { registration.remove() }
    }

    suspend fun saveInitialSetup(
        uid: String,
        lastPeriodStartDate: String,
        averageCycleLength: Int,
        periodLength: Int,
        reminderEnabled: Boolean,
        existingConfig: WomenCycleConfig?,
        existingCycles: List<PeriodCycleRecord>
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        if (!WomenCycleCalendarMath.isValidIsoDate(lastPeriodStartDate)) {
            return Result.failure(IllegalArgumentException("Invalid date format"))
        }
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val safeAvg = averageCycleLength.coerceIn(15, 60)
        val safeLen = periodLength.coerceIn(1, 15)
        val configPath = "users/$uid/womenHealth/$CONFIG_DOC_ID"

        return try {
            val col = womenHealthCollection(db, uid)
            if (existingConfig == null) {
                col.document(CONFIG_DOC_ID).set(
                    mapOf(
                        "docType" to WomenHealthDocType.CYCLE_CONFIG,
                        "uid" to uid,
                        "setupCompleted" to true,
                        "lastPeriodStartDate" to lastPeriodStartDate,
                        "averageCycleLength" to safeAvg,
                        "periodLength" to safeLen,
                        "reminderEnabled" to reminderEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                col.document(CONFIG_DOC_ID).update(
                    mapOf(
                        "setupCompleted" to true,
                        "lastPeriodStartDate" to lastPeriodStartDate,
                        "averageCycleLength" to safeAvg,
                        "periodLength" to safeLen,
                        "reminderEnabled" to reminderEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Record initial cycle if user hasn't logged any yet
            if (existingCycles.isEmpty()) {
                val estimatedEnd = WomenCycleCalendarMath.addDays(lastPeriodStartDate, safeLen - 1)
                val today = WomenCycleCalendarMath.todayIsoDate()
                val endDate = if (estimatedEnd <= today) estimatedEnd else ""
                val cycleDocId = "cycle_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                col.document(cycleDocId).set(
                    mapOf(
                        "docType" to WomenHealthDocType.PERIOD_CYCLE,
                        "uid" to uid,
                        "startDate" to lastPeriodStartDate,
                        "endDate" to endDate,
                        "note" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, configPath)
            Result.failure(e)
        }
    }

    suspend fun updateCycleSettings(
        uid: String,
        averageCycleLength: Int,
        periodLength: Int,
        reminderEnabled: Boolean,
        existingConfig: WomenCycleConfig?
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val safeAvg = averageCycleLength.coerceIn(15, 60)
        val safeLen = periodLength.coerceIn(1, 15)
        val path = "users/$uid/womenHealth/$CONFIG_DOC_ID"

        return try {
            val docRef = womenHealthCollection(db, uid).document(CONFIG_DOC_ID)
            if (existingConfig == null) {
                docRef.set(
                    mapOf(
                        "docType" to WomenHealthDocType.CYCLE_CONFIG,
                        "uid" to uid,
                        "setupCompleted" to false,
                        "lastPeriodStartDate" to "",
                        "averageCycleLength" to safeAvg,
                        "periodLength" to safeLen,
                        "reminderEnabled" to reminderEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "averageCycleLength" to safeAvg,
                        "periodLength" to safeLen,
                        "reminderEnabled" to reminderEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePeriodCycle(
        uid: String,
        existingCycleId: String?,
        startDate: String,
        endDate: String,
        note: String,
        currentCycles: List<PeriodCycleRecord>,
        currentConfig: WomenCycleConfig?
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        if (!WomenCycleCalendarMath.isValidIsoDate(startDate)) {
            return Result.failure(IllegalArgumentException("Invalid start date"))
        }
        val cleanEnd = endDate.trim()
        if (cleanEnd.isNotEmpty() && (!WomenCycleCalendarMath.isValidIsoDate(cleanEnd) || cleanEnd < startDate)) {
            return Result.failure(IllegalArgumentException("End date must be on or after start date"))
        }
        val cleanNote = note.trim().take(300)
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val docId = existingCycleId ?: "cycle_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$uid/womenHealth/$docId"

        return try {
            val col = womenHealthCollection(db, uid)
            if (existingCycleId == null) {
                col.document(docId).set(
                    mapOf(
                        "docType" to WomenHealthDocType.PERIOD_CYCLE,
                        "uid" to uid,
                        "startDate" to startDate,
                        "endDate" to cleanEnd,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                col.document(docId).update(
                    mapOf(
                        "startDate" to startDate,
                        "endDate" to cleanEnd,
                        "note" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Recalculate average cycle length & latest period start from updated history
            val updatedList = currentCycles.filterNot { it.id == docId } + PeriodCycleRecord(
                id = docId,
                uid = uid,
                startDate = startDate,
                endDate = cleanEnd,
                note = cleanNote
            )
            reconcileConfigFromCycles(col, uid, updatedList, currentConfig)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePeriodCycle(
        uid: String,
        cycleId: String,
        currentCycles: List<PeriodCycleRecord>,
        currentConfig: WomenCycleConfig?
    ): Result<Unit> {
        if (uid.isBlank() || cycleId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid cycle reference"))
        }
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val path = "users/$uid/womenHealth/$cycleId"
        return try {
            val col = womenHealthCollection(db, uid)
            col.document(cycleId).delete().await()
            val remaining = currentCycles.filterNot { it.id == cycleId }
            reconcileConfigFromCycles(col, uid, remaining, currentConfig)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun reconcileConfigFromCycles(
        col: com.google.firebase.firestore.CollectionReference,
        uid: String,
        cycles: List<PeriodCycleRecord>,
        currentConfig: WomenCycleConfig?
    ) {
        val latestStart = cycles.maxByOrNull { it.startDate }?.startDate
            ?: currentConfig?.lastPeriodStartDate.orEmpty()
        val recalculatedAvg = WomenCycleCalendarMath.recalculateAverageFromCycles(cycles)
            ?: currentConfig?.averageCycleLength
            ?: 28
        val safeAvg = recalculatedAvg.coerceIn(15, 60)
        val safeLen = (currentConfig?.periodLength ?: 5).coerceIn(1, 15)

        if (currentConfig == null) {
            col.document(CONFIG_DOC_ID).set(
                mapOf(
                    "docType" to WomenHealthDocType.CYCLE_CONFIG,
                    "uid" to uid,
                    "setupCompleted" to latestStart.isNotBlank(),
                    "lastPeriodStartDate" to latestStart,
                    "averageCycleLength" to safeAvg,
                    "periodLength" to safeLen,
                    "reminderEnabled" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            col.document(CONFIG_DOC_ID).update(
                mapOf(
                    "lastPeriodStartDate" to latestStart,
                    "averageCycleLength" to safeAvg,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun saveDailyLog(
        uid: String,
        date: String,
        symptoms: List<String>,
        note: String,
        existingLog: WomenDailyLogRecord?
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        if (!WomenCycleCalendarMath.isValidIsoDate(date)) {
            return Result.failure(IllegalArgumentException("Invalid log date"))
        }
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val cleanSymptoms = symptoms.distinct().take(20)
        val cleanNote = note.trim().take(500)
        val docId = "log_$date"
        val path = "users/$uid/womenHealth/$docId"

        return try {
            val docRef = womenHealthCollection(db, uid).document(docId)
            if (cleanSymptoms.isEmpty() && cleanNote.isEmpty()) {
                if (existingLog != null) {
                    docRef.delete().await()
                }
            } else if (existingLog == null) {
                docRef.set(
                    mapOf(
                        "docType" to WomenHealthDocType.DAILY_LOG,
                        "uid" to uid,
                        "date" to date,
                        "symptoms" to cleanSymptoms,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "symptoms" to cleanSymptoms,
                        "note" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFertileReminder(
        uid: String,
        enabled: Boolean,
        existingConfig: WomenCycleConfig?
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val path = "users/$uid/womenHealth/$CONFIG_DOC_ID"

        return try {
            val docRef = womenHealthCollection(db, uid).document(CONFIG_DOC_ID)
            if (existingConfig == null) {
                docRef.set(
                    mapOf(
                        "docType" to WomenHealthDocType.CYCLE_CONFIG,
                        "uid" to uid,
                        "setupCompleted" to false,
                        "lastPeriodStartDate" to "",
                        "averageCycleLength" to 28,
                        "periodLength" to 5,
                        "reminderEnabled" to false,
                        "fertileReminderEnabled" to enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "fertileReminderEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOvulationLog(
        uid: String,
        date: String,
        lhResult: String,
        basalTempC: Double?,
        cervicalMucusNote: String,
        note: String,
        existingLog: WomenOvulationLogRecord?
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        if (!WomenCycleCalendarMath.isValidIsoDate(date)) {
            return Result.failure(IllegalArgumentException("Invalid ovulation log date"))
        }
        val cleanLh = when (lhResult.trim().lowercase()) {
            "negative" -> "negative"
            "positive" -> "positive"
            else -> ""
        }
        if (basalTempC != null && (basalTempC.isNaN() || basalTempC < 34.0 || basalTempC > 42.0)) {
            return Result.failure(IllegalArgumentException("Temperature out of range (34.0–42.0 °C)"))
        }
        val cleanTemp = basalTempC?.let { (it * 100.0).roundToInt() / 100.0 }
        val cleanMucus = cervicalMucusNote.trim().take(200)
        val cleanNote = note.trim().take(500)

        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val docId = "ovul_$date"
        val path = "users/$uid/womenHealth/$docId"

        return try {
            val docRef = womenHealthCollection(db, uid).document(docId)
            if (cleanLh.isEmpty() && cleanTemp == null && cleanMucus.isEmpty() && cleanNote.isEmpty()) {
                if (existingLog != null) {
                    docRef.delete().await()
                }
            } else if (existingLog == null) {
                val payload = mutableMapOf<String, Any>(
                    "docType" to WomenHealthDocType.OVULATION_LOG,
                    "uid" to uid,
                    "date" to date,
                    "lhResult" to cleanLh,
                    "cervicalMucusNote" to cleanMucus,
                    "note" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanTemp != null) {
                    payload["basalTempC"] = cleanTemp
                }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "lhResult" to cleanLh,
                    "cervicalMucusNote" to cleanMucus,
                    "note" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["basalTempC"] = cleanTemp ?: FieldValue.delete()
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ==================== Pregnancy CRUD ====================

    suspend fun savePregnancyConfig(
        uid: String,
        entryMode: String,
        lmpDate: String,
        dueDate: String,
        existingConfig: PregnancyConfigRecord?
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        val safeMode = if (entryMode == "due_date") "due_date" else "lmp"
        if (!WomenCycleCalendarMath.isValidIsoDate(lmpDate) || !WomenCycleCalendarMath.isValidIsoDate(dueDate)) {
            return Result.failure(IllegalArgumentException("Invalid pregnancy dates"))
        }
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val path = "users/$uid/womenHealth/$PREGNANCY_CONFIG_DOC_ID"

        return try {
            val docRef = womenHealthCollection(db, uid).document(PREGNANCY_CONFIG_DOC_ID)
            if (existingConfig == null) {
                docRef.set(
                    mapOf(
                        "docType" to WomenHealthDocType.PREGNANCY_CONFIG,
                        "uid" to uid,
                        "active" to true,
                        "entryMode" to safeMode,
                        "lmpDate" to lmpDate,
                        "dueDate" to dueDate,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "active" to true,
                        "entryMode" to safeMode,
                        "lmpDate" to lmpDate,
                        "dueDate" to dueDate,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun endPregnancyTracking(
        uid: String,
        existingConfig: PregnancyConfigRecord?
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        if (existingConfig == null) return Result.success(Unit)
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val path = "users/$uid/womenHealth/$PREGNANCY_CONFIG_DOC_ID"

        return try {
            womenHealthCollection(db, uid).document(PREGNANCY_CONFIG_DOC_ID).update(
                mapOf(
                    "active" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePregnancyAppointment(
        uid: String,
        existingId: String?,
        date: String,
        time: String,
        doctorOrPlace: String,
        note: String
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        val cleanPlace = doctorOrPlace.trim().take(150)
        val cleanNote = note.trim().take(400)
        if (!WomenCycleCalendarMath.isValidIsoDate(date) || !PregnancyMath.isValidTime24h(time) || cleanPlace.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invalid appointment fields"))
        }
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val docId = existingId ?: "preg_appt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$uid/womenHealth/$docId"

        return try {
            val docRef = womenHealthCollection(db, uid).document(docId)
            if (existingId == null) {
                docRef.set(
                    mapOf(
                        "docType" to WomenHealthDocType.PREGNANCY_APPOINTMENT,
                        "uid" to uid,
                        "date" to date,
                        "time" to time,
                        "doctorOrPlace" to cleanPlace,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "date" to date,
                        "time" to time,
                        "doctorOrPlace" to cleanPlace,
                        "note" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePregnancyAppointment(uid: String, appointmentId: String): Result<Unit> =
        deleteWomenHealthDoc(uid, appointmentId)

    suspend fun savePregnancyWeight(
        uid: String,
        existingId: String?,
        date: String,
        weightKg: Double,
        note: String
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        if (!WomenCycleCalendarMath.isValidIsoDate(date) || weightKg.isNaN() || weightKg !in 20.0..300.0) {
            return Result.failure(IllegalArgumentException("Invalid weight entry"))
        }
        val cleanWeight = (weightKg * 10.0).roundToInt() / 10.0
        val cleanNote = note.trim().take(300)
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val docId = existingId ?: "preg_wt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$uid/womenHealth/$docId"

        return try {
            val docRef = womenHealthCollection(db, uid).document(docId)
            if (existingId == null) {
                docRef.set(
                    mapOf(
                        "docType" to WomenHealthDocType.PREGNANCY_WEIGHT,
                        "uid" to uid,
                        "date" to date,
                        "weightKg" to cleanWeight,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "date" to date,
                        "weightKg" to cleanWeight,
                        "note" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePregnancyWeight(uid: String, weightId: String): Result<Unit> =
        deleteWomenHealthDoc(uid, weightId)

    suspend fun savePregnancySymptom(
        uid: String,
        existingId: String?,
        date: String,
        note: String
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        val cleanNote = note.trim().take(500)
        if (!WomenCycleCalendarMath.isValidIsoDate(date) || cleanNote.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invalid symptom note"))
        }
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val docId = existingId ?: "preg_sym_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$uid/womenHealth/$docId"

        return try {
            val docRef = womenHealthCollection(db, uid).document(docId)
            if (existingId == null) {
                docRef.set(
                    mapOf(
                        "docType" to WomenHealthDocType.PREGNANCY_SYMPTOM,
                        "uid" to uid,
                        "date" to date,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "date" to date,
                        "note" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePregnancySymptom(uid: String, symptomId: String): Result<Unit> =
        deleteWomenHealthDoc(uid, symptomId)

    suspend fun savePregnancyKickSession(
        uid: String,
        date: String,
        startedAtMillis: Long,
        durationSeconds: Int,
        kickCount: Int
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Missing authenticated UID"))
        if (!WomenCycleCalendarMath.isValidIsoDate(date)) {
            return Result.failure(IllegalArgumentException("Invalid session date"))
        }
        val safeStart = startedAtMillis.coerceAtLeast(0L)
        val safeDur = durationSeconds.coerceIn(0, 86400)
        val safeKicks = kickCount.coerceIn(0, 500)
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val docId = "preg_kick_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$uid/womenHealth/$docId"

        return try {
            womenHealthCollection(db, uid).document(docId).set(
                mapOf(
                    "docType" to WomenHealthDocType.PREGNANCY_KICK_SESSION,
                    "uid" to uid,
                    "date" to date,
                    "startedAtMillis" to safeStart,
                    "durationSeconds" to safeDur,
                    "kickCount" to safeKicks,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePregnancyKickSession(uid: String, sessionId: String): Result<Unit> =
        deleteWomenHealthDoc(uid, sessionId)

    private suspend fun deleteWomenHealthDoc(uid: String, docId: String): Result<Unit> {
        if (uid.isBlank() || docId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid document reference"))
        }
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val path = "users/$uid/womenHealth/$docId"
        return try {
            womenHealthCollection(db, uid).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val CONFIG_DOC_ID = "cycleConfig"
        const val PREGNANCY_CONFIG_DOC_ID = "pregnancyConfig"
    }
}
