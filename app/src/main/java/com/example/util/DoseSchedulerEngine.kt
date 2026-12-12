package com.example.util

import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.data.local.HealthSettingsEntity
import com.example.data.local.MedFrequency
import com.example.data.local.MedStatus
import com.example.data.local.MedicationEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

data class AllergyClassDefinition(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val keywords: List<String>
)

data class TodayAdherenceSummary(
    val takenCount: Int,
    val totalCount: Int,
    val dueOrOverdueCount: Int,
    val nextDueLog: DoseLogEntity?,
    val nextDueMedication: MedicationEntity?,
    val progressFraction: Float
)

data class AdherenceDayPoint(
    val dateStr: String,
    val isoDayOfWeek: Int, // 1=Mon..7=Sun
    val takenCount: Int,
    val scheduledCount: Int,
    val percent: Int
)

data class WeeklyAdherenceSummary(
    val overallPercent: Int,
    val days: List<AdherenceDayPoint>
)

data class RefillStatusInfo(
    val medication: MedicationEntity,
    val dailyConsumption: Double,
    val daysRemaining: Int?,
    val isLowStock: Boolean,
    val recommendedOrderQuantity: Int
)

object DoseSchedulerEngine {

    val COMMON_CHRONIC_CONDITIONS: List<Triple<String, String, String>> = listOf(
        Triple("hypertension", "Hypertension", "ارتفاع ضغط الدم"),
        Triple("diabetes", "Diabetes", "السكري"),
        Triple("asthma", "Asthma", "الربو"),
        Triple("heart_disease", "Heart condition", "أمراض القلب"),
        Triple("thyroid", "Thyroid condition", "الغدة الدرقية"),
        Triple("kidney", "Kidney care", "الكلى"),
        Triple("cholesterol", "High cholesterol", "ارتفاع الكوليسترول"),
        Triple("pregnant_breastfeeding", "Pregnancy / Breastfeeding", "حمل / رضاعة")
    )

    val DRUG_ALLERGY_CLASSES: List<AllergyClassDefinition> = listOf(
        AllergyClassDefinition(
            id = "penicillin",
            labelEn = "Penicillins (Amoxicillin, Augmentin)",
            labelAr = "البنسلين (أموكسيسيلين، أوجمنتين)",
            keywords = listOf("penicillin", "amoxicillin", "ampicillin", "augmentin", "amoxiclav", "clavulanate", "بنسلين", "اموكسيسيلين", "اوجمنتين", "هايبيوتك", "كيورام", "فلوموكس")
        ),
        AllergyClassDefinition(
            id = "sulfa",
            labelEn = "Sulfonamides (Sulfa / Septrin)",
            labelAr = "السلفا (سبترين، سوتريم)",
            keywords = listOf("sulfa", "sulfamethoxazole", "trimethoprim", "septrin", "sutrim", "celecoxib", "سلفا", "سبترين", "سوتريم")
        ),
        AllergyClassDefinition(
            id = "nsaid",
            labelEn = "NSAIDs (Ibuprofen, Diclofenac, Ketoprofen)",
            labelAr = "المسكنات المضادة للالتهاب (بروفين، فولتارين، كتافلام)",
            keywords = listOf("nsaid", "ibuprofen", "brufen", "diclofenac", "cataflam", "voltaren", "ketoprofen", "ketorolac", "ketolac", "naproxen", "meloxicam", "piroxicam", "ايبوبروفين", "بروفين", "ديكلوفيناك", "كتافلام", "فولتارين", "كيتولاك")
        ),
        AllergyClassDefinition(
            id = "aspirin",
            labelEn = "Aspirin / Salicylates",
            labelAr = "الأسبرين والساليسيلات",
            keywords = listOf("aspirin", "acetylsalicylic", "aspocid", "jusprin", "salicylate", "اسبرين", "اسبوسيد", "جوسبرين")
        ),
        AllergyClassDefinition(
            id = "cephalosporin",
            labelEn = "Cephalosporins (Cefixime, Ceftriaxone)",
            labelAr = "السيفالوسبورين (سيفيكسيم، سيفترياكسون، زينات)",
            keywords = listOf("cephalosporin", "cefixime", "ceftriaxone", "cefuroxime", "cepodem", "cefadroxil", "zinnat", "suprax", "curisafe", "سيفالوسبورين", "سيفترياكسون", "زينات", "سوبراكس", "كيوريسيف")
        ),
        AllergyClassDefinition(
            id = "macrolide",
            labelEn = "Macrolides (Azithromycin, Clarithromycin)",
            labelAr = "الماكروليد (أزيثرومايسين، زيثروماكس)",
            keywords = listOf("azithromycin", "clarithromycin", "erythromycin", "zithromax", "zithrokan", "klacid", "ازيثرومايسين", "زيثروماكس", "كلاسيد")
        ),
        AllergyClassDefinition(
            id = "fluoroquinolone",
            labelEn = "Fluoroquinolones (Ciprofloxacin, Levofloxacin)",
            labelAr = "الفلوروكينولون (سيبروفلوكساسين، ليفوفلوكساسين)",
            keywords = listOf("ciprofloxacin", "levofloxacin", "moxifloxacin", "ciprobay", "tavanic", "tavacin", "سيبروفلوكساسين", "ليفوفلوكساسين", "تافانيك", "سيبروباي")
        ),
        AllergyClassDefinition(
            id = "statin",
            labelEn = "Statins (Atorvastatin, Rosuvastatin)",
            labelAr = "الستاتينات (أتورفاستاتين، ليبيتور، كريستور)",
            keywords = listOf("atorvastatin", "rosuvastatin", "simvastatin", "lipitor", "crestor", "ator", "اتورفاستاتين", "ليبيتور", "كريستور")
        ),
        AllergyClassDefinition(
            id = "ace_inhibitor",
            labelEn = "ACE Inhibitors (Captopril, Enalapril, Ramipril)",
            labelAr = "مثبطات ACE للضغط (كابتوبريل، تريتاس)",
            keywords = listOf("captopril", "enalapril", "ramipril", "lisinopril", "capoten", "tritace", "كابتوبريل", "كابوتين", "تريتاس")
        ),
        AllergyClassDefinition(
            id = "corticosteroid",
            labelEn = "Corticosteroids (Prednisolone, Dexamethasone)",
            labelAr = "الكورتيزون (بريدنيزولون، ديكساميثازون)",
            keywords = listOf("prednisolone", "prednisone", "dexamethasone", "hydrocortisone", "betamethasone", "solupred", "كورتيزون", "سولوبريد", "ديكساميثازون")
        )
    )

    fun formatDateYyyyMmDd(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(millis)
    }

    fun todayDateStr(nowMillis: Long = System.currentTimeMillis()): String =
        formatDateYyyyMmDd(nowMillis)

    fun addDaysToDateMillis(baseMillis: Long, days: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = baseMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, days)
        return cal.timeInMillis
    }

    fun parseDateAndTimeToMillis(dateStr: String, timeHHmm: String): Long? {
        val dateParts = dateStr.trim().split("-")
        val timeParts = timeHHmm.trim().split(":")
        if (dateParts.size != 3 || timeParts.size != 2) return null
        val year = dateParts[0].toIntOrNull() ?: return null
        val month = dateParts[1].toIntOrNull() ?: return null
        val day = dateParts[2].toIntOrNull() ?: return null
        val hour = timeParts[0].toIntOrNull() ?: return null
        val minute = timeParts[1].toIntOrNull() ?: return null
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
        cal.set(Calendar.DAY_OF_MONTH, day.coerceIn(1, 31))
        cal.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        cal.set(Calendar.MINUTE, minute.coerceIn(0, 59))
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun isoDayOfWeekFromDateStr(dateStr: String): Int {
        val millis = parseDateAndTimeToMillis(dateStr, "12:00") ?: return 1
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun defaultTimesForFrequency(frequencyType: String, everyXHours: Int = 8, startHourMin: String = "08:00"): List<String> {
        return when (frequencyType) {
            MedFrequency.ONCE_DAILY -> listOf("08:00")
            MedFrequency.TWICE_DAILY -> listOf("08:00", "20:00")
            MedFrequency.THREE_TIMES -> listOf("08:00", "14:00", "20:00")
            MedFrequency.EVERY_X_HOURS -> computeEveryXHoursTimes(startHourMin, everyXHours)
            MedFrequency.SPECIFIC_DAYS -> listOf("08:00")
            MedFrequency.AS_NEEDED -> emptyList()
            else -> listOf("08:00")
        }
    }

    fun computeEveryXHoursTimes(firstTimeHHmm: String, everyXHours: Int): List<String> {
        val step = everyXHours.coerceIn(2, 24)
        val parts = firstTimeHHmm.split(":")
        val startMinTotal = ((parts.getOrNull(0)?.toIntOrNull() ?: 8).coerceIn(0, 23) * 60) +
            (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)
        val result = mutableListOf<String>()
        var current = startMinTotal
        val stepMin = step * 60
        while (current < 24 * 60 && result.size < 12) {
            val h = current / 60
            val m = current % 60
            result += String.format(Locale.US, "%02d:%02d", h, m)
            current += stepMin
        }
        return if (result.isEmpty()) listOf("08:00") else result
    }

    fun parseTimesList(timesCsv: String, frequencyType: String, everyXHours: Int): List<String> {
        if (frequencyType == MedFrequency.AS_NEEDED) return emptyList()
        val raw = timesCsv.split(",")
            .map { SearchNormalizer.normalizeDigits(it).trim() }
            .filter { Regex("^\\d{2}:\\d{2}$").matches(it) }
            .distinct()
            .sorted()
        if (frequencyType == MedFrequency.EVERY_X_HOURS) {
            val anchor = raw.firstOrNull() ?: "08:00"
            return computeEveryXHoursTimes(anchor, everyXHours)
        }
        return if (raw.isNotEmpty()) raw else defaultTimesForFrequency(frequencyType, everyXHours)
    }

    fun parseSpecificDaysSet(csv: String): Set<Int> {
        val parsed = csv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
        return parsed.ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }
    }

    /**
     * Generates DoseLogEntity slots over [todayMillis .. todayMillis + daysAhead - 1]
     * for active medications within their [startDate .. endDate] range.
     */
    fun generateDoseLogsForWindow(
        medications: List<MedicationEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        daysAhead: Int = 7
    ): List<DoseLogEntity> {
        val generated = mutableListOf<DoseLogEntity>()
        val day0Millis = addDaysToDateMillis(nowMillis, 0)
        for (med in medications) {
            if (med.status != MedStatus.ACTIVE) continue
            if (med.frequencyType == MedFrequency.AS_NEEDED) continue
            val times = parseTimesList(med.timesCsv, med.frequencyType, med.everyXHours)
            if (times.isEmpty()) continue
            val allowedDays = parseSpecificDaysSet(med.specificDaysCsv)

            for (offset in 0 until daysAhead) {
                val dayMillis = addDaysToDateMillis(day0Millis, offset)
                val dateStr = formatDateYyyyMmDd(dayMillis)
                if (med.startDate.isNotBlank() && dateStr < med.startDate) continue
                if (med.endDate.isNotBlank() && dateStr > med.endDate) continue
                if (med.frequencyType == MedFrequency.SPECIFIC_DAYS) {
                    val isoDay = isoDayOfWeekFromDateStr(dateStr)
                    if (isoDay !in allowedDays) continue
                }
                for (timeStr in times) {
                    val slotMillis = parseDateAndTimeToMillis(dateStr, timeStr) ?: continue
                    generated += DoseLogEntity(
                        userId = med.userId,
                        medicationId = med.id,
                        scheduledDate = dateStr,
                        scheduledTime = timeStr,
                        scheduledAtMillis = slotMillis,
                        status = DoseStatus.UPCOMING
                    )
                }
            }
        }
        return generated
    }

    fun effectiveScheduleMillis(log: DoseLogEntity): Long =
        if (log.status == DoseStatus.SNOOZED && log.snoozedUntilMillis != null) {
            log.snoozedUntilMillis
        } else {
            log.scheduledAtMillis
        }

    fun isLogOverdue(
        log: DoseLogEntity,
        nowMillis: Long = System.currentTimeMillis(),
        missedGraceMinutes: Int = 120
    ): Boolean {
        if (log.status != DoseStatus.UPCOMING && log.status != DoseStatus.SNOOZED) return false
        val graceMs = missedGraceMinutes.coerceAtLeast(15) * 60_000L
        return effectiveScheduleMillis(log) + graceMs < nowMillis
    }

    fun effectiveStatus(
        log: DoseLogEntity,
        nowMillis: Long = System.currentTimeMillis(),
        missedGraceMinutes: Int = 120
    ): String {
        return if (isLogOverdue(log, nowMillis, missedGraceMinutes)) {
            DoseStatus.MISSED
        } else {
            log.status
        }
    }

    fun computeTodayAdherence(
        medications: List<MedicationEntity>,
        logs: List<DoseLogEntity>,
        todayDate: String = todayDateStr(),
        nowMillis: Long = System.currentTimeMillis(),
        missedGraceMinutes: Int = 120
    ): TodayAdherenceSummary {
        val medsById = medications.associateBy { it.id }
        val activeMedIds = medications.filter { it.status == MedStatus.ACTIVE }.map { it.id }.toSet()
        val todayLogs = logs.filter { log ->
            log.scheduledDate == todayDate &&
                (log.medicationId in activeMedIds || log.status == DoseStatus.TAKEN || log.status == DoseStatus.SKIPPED)
        }
        val takenCount = todayLogs.count { it.status == DoseStatus.TAKEN }
        val totalCount = todayLogs.size

        val dueOrOverdueCount = todayLogs.count { log ->
            val st = effectiveStatus(log, nowMillis, missedGraceMinutes)
            val effMillis = effectiveScheduleMillis(log)
            (st == DoseStatus.UPCOMING || st == DoseStatus.SNOOZED) && effMillis <= nowMillis + 15 * 60_000L
        }

        // Next due dose: prioritize earliest upcoming/snoozed dose today (or next active within window)
        val candidateLogs = logs
            .filter { log ->
                log.medicationId in activeMedIds &&
                    medsById[log.medicationId]?.frequencyType != MedFrequency.AS_NEEDED &&
                    effectiveStatus(log, nowMillis, missedGraceMinutes) in setOf(DoseStatus.UPCOMING, DoseStatus.SNOOZED)
            }
            .sortedBy { effectiveScheduleMillis(it) }

        val nextLog = candidateLogs.firstOrNull()
        val nextMed = nextLog?.let { medsById[it.medicationId] }
        val progress = if (totalCount > 0) (takenCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f

        return TodayAdherenceSummary(
            takenCount = takenCount,
            totalCount = totalCount,
            dueOrOverdueCount = dueOrOverdueCount,
            nextDueLog = nextLog,
            nextDueMedication = nextMed,
            progressFraction = progress
        )
    }

    fun computeWeeklyAdherence(
        logs: List<DoseLogEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        missedGraceMinutes: Int = 120
    ): WeeklyAdherenceSummary {
        val days = mutableListOf<AdherenceDayPoint>()
        var sumTaken = 0
        var sumScheduled = 0
        for (offset in -6..0) {
            val dayMillis = addDaysToDateMillis(nowMillis, offset)
            val dateStr = formatDateYyyyMmDd(dayMillis)
            val isoDay = isoDayOfWeekFromDateStr(dateStr)
            val dayLogs = logs.filter { it.scheduledDate == dateStr }
            val taken = dayLogs.count { it.status == DoseStatus.TAKEN }
            // Denominator: count taken + missed + skipped + due-today upcoming slots
            val countedLogs = dayLogs.count {
                val eff = effectiveStatus(it, nowMillis, missedGraceMinutes)
                eff == DoseStatus.TAKEN || eff == DoseStatus.MISSED || eff == DoseStatus.SKIPPED ||
                    (offset == 0 && effectiveScheduleMillis(it) <= nowMillis)
            }
            val pct = if (countedLogs > 0) ((taken * 100.0) / countedLogs).toInt().coerceIn(0, 100) else 0
            sumTaken += taken
            sumScheduled += countedLogs
            days += AdherenceDayPoint(
                dateStr = dateStr,
                isoDayOfWeek = isoDay,
                takenCount = taken,
                scheduledCount = countedLogs,
                percent = pct
            )
        }
        val overall = if (sumScheduled > 0) ((sumTaken * 100.0) / sumScheduled).toInt().coerceIn(0, 100) else 0
        return WeeklyAdherenceSummary(overallPercent = overall, days = days)
    }

    fun estimateDailyConsumption(med: MedicationEntity): Double {
        if (med.frequencyType == MedFrequency.AS_NEEDED) return 0.0
        val slotsPerDay = parseTimesList(med.timesCsv, med.frequencyType, med.everyXHours).size
        if (slotsPerDay <= 0) return 0.0
        return when (med.frequencyType) {
            MedFrequency.EVERY_X_HOURS -> (24.0 / med.everyXHours.coerceIn(2, 24)) * med.doseAmount
            MedFrequency.SPECIFIC_DAYS -> {
                val daysPerWeek = parseSpecificDaysSet(med.specificDaysCsv).size
                (daysPerWeek / 7.0) * slotsPerDay * med.doseAmount
            }
            else -> slotsPerDay * med.doseAmount
        }
    }

    fun computeRefillInfo(med: MedicationEntity): RefillStatusInfo {
        val daily = estimateDailyConsumption(med)
        val daysLeft = if (daily > 0.001) {
            floor(med.remainingQuantity.coerceAtLeast(0.0) / daily).toInt().coerceAtLeast(0)
        } else {
            null
        }
        val isLow = if (daysLeft != null) {
            daysLeft <= med.lowStockAlertDays
        } else {
            med.remainingQuantity <= med.doseAmount * 2.0
        }
        val orderQty = if (daily > 0.001) {
            ceil(daily * 30.0).toInt().coerceAtLeast(med.packQuantity.toInt().coerceAtLeast(1))
        } else {
            med.packQuantity.toInt().coerceAtLeast(1)
        }
        return RefillStatusInfo(
            medication = med,
            dailyConsumption = daily,
            daysRemaining = daysLeft,
            isLowStock = isLow,
            recommendedOrderQuantity = orderQty
        )
    }

    fun detectAllergyConflicts(
        medicationName: String,
        activeIngredient: String,
        categoryText: String = "",
        allergiesCsv: String
    ): List<AllergyClassDefinition> {
        val userAllergies = allergiesCsv.split(",")
            .map { SearchNormalizer.normalizeForSearch(it) }
            .filter { it.isNotBlank() }
        if (userAllergies.isEmpty()) return emptyList()

        val medSearch = listOf(medicationName, activeIngredient, categoryText)
            .joinToString(" ") { SearchNormalizer.normalizeForSearch(it) }
        if (medSearch.isBlank()) return emptyList()

        val conflicts = mutableListOf<AllergyClassDefinition>()
        for (allergyToken in userAllergies) {
            val matchedDef = DRUG_ALLERGY_CLASSES.firstOrNull { def ->
                def.id == allergyToken ||
                    SearchNormalizer.normalizeForSearch(def.labelEn).contains(allergyToken) ||
                    SearchNormalizer.normalizeForSearch(def.labelAr).contains(allergyToken)
            }
            if (matchedDef != null) {
                val hits = matchedDef.keywords.any { kw ->
                    medSearch.contains(SearchNormalizer.normalizeForSearch(kw))
                }
                if (hits && conflicts.none { it.id == matchedDef.id }) {
                    conflicts += matchedDef
                }
            } else if (allergyToken.length >= 3 && medSearch.contains(allergyToken)) {
                conflicts += AllergyClassDefinition(
                    id = allergyToken,
                    labelEn = allergyToken,
                    labelAr = allergyToken,
                    keywords = listOf(allergyToken)
                )
            }
        }
        return conflicts
    }

    fun isInsideQuietHours(triggerMillis: Long, settings: HealthSettingsEntity?): Boolean {
        if (settings == null || !settings.quietHoursEnabled) return false
        val cal = Calendar.getInstance().apply { timeInMillis = triggerMillis }
        val targetMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val startMin = parseHHmmToMinutes(settings.quietStartHHmm) ?: (23 * 60)
        val endMin = parseHHmmToMinutes(settings.quietEndHHmm) ?: (7 * 60)
        return if (startMin == endMin) {
            false
        } else if (startMin < endMin) {
            targetMin in startMin until endMin
        } else {
            // Overnight window e.g. 23:00 -> 07:00
            targetMin >= startMin || targetMin < endMin
        }
    }

    private fun parseHHmmToMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return null
        val m = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: return null
        return h * 60 + m
    }

    fun doseUnitLabel(unit: String, isArabic: Boolean): String = when (unit.lowercase()) {
        "tablet" -> if (isArabic) "قرص" else "tablet"
        "capsule" -> if (isArabic) "كبسولة" else "capsule"
        "ml" -> if (isArabic) "مل" else "ml"
        "drop" -> if (isArabic) "نقطة" else "drop"
        "puff" -> if (isArabic) "بخة" else "puff"
        "unit" -> if (isArabic) "وحدة" else "unit"
        "application" -> if (isArabic) "دهان" else "application"
        else -> unit
    }

    fun dosageFormLabel(form: String, isArabic: Boolean): String = when (form.lowercase()) {
        "tablet" -> if (isArabic) "أقراص" else "Tablet"
        "capsule" -> if (isArabic) "كبسولات" else "Capsule"
        "syrup" -> if (isArabic) "شراب" else "Syrup"
        "injection" -> if (isArabic) "حقن" else "Injection"
        "drops" -> if (isArabic) "قطرة / نقط" else "Drops"
        "cream" -> if (isArabic) "كريم / مرهم" else "Cream / Ointment"
        "inhaler" -> if (isArabic) "بخاخ" else "Inhaler"
        else -> if (isArabic) "أخرى" else "Other"
    }

    fun formatDoseQuantity(amount: Double): String {
        val rounded = (amount * 10.0).toInt() / 10.0
        return if (rounded == rounded.toInt().toDouble()) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }
}
