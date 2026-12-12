package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.data.local.HealthSettingsEntity
import com.example.data.local.MedFrequency
import com.example.data.local.MedStatus
import com.example.data.local.MedicationEntity
import com.example.data.local.PharmacyDatabase
import com.example.data.preferences.UserPreferences
import com.example.ui.theme.AppLanguage
import com.example.util.DoseSchedulerEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object MedAlarmScheduler {
    const val CHANNEL_ID = "dawak_med_reminders"
    const val EXTRA_OPEN_MY_HEALTH = "extra_open_my_health"
    const val EXTRA_OPEN_REFILLS = "extra_open_refills"
    const val EXTRA_USER_ID = "extra_user_id"
    const val EXTRA_MED_ID = "extra_med_id"
    const val EXTRA_LOG_ID = "extra_log_id"
    const val EXTRA_IS_FOLLOW_UP = "extra_is_follow_up"
    const val ACTION_MARK_TAKEN = "com.example.action.MED_TAKEN"
    const val ACTION_SNOOZE = "com.example.action.MED_SNOOZE"

    private const val REQUEST_CODE_BASE = 20_000
    private const val MAX_SLOTS_TRACKED = 64

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = context.getString(R.string.med_notification_channel_name)
            val desc = context.getString(R.string.med_notification_channel_desc)
            val channel = NotificationChannel(
                CHANNEL_ID,
                name,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = desc
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun cancelAllScheduledReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for (i in 0 until MAX_SLOTS_TRACKED) {
            for (reqCode in listOf(REQUEST_CODE_BASE + i * 2, REQUEST_CODE_BASE + i * 2 + 1)) {
                val intent = Intent(context, MedReminderReceiver::class.java)
                val pi = PendingIntent.getBroadcast(
                    context,
                    reqCode,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) {
                    runCatching { alarmManager.cancel(pi) }
                    pi.cancel()
                }
            }
        }
    }

    suspend fun rescheduleAllForUser(context: Context, userId: Long) {
        ensureChannel(context)
        cancelAllScheduledReminders(context)

        val db = PharmacyDatabase.getInstance(context)
        val dao = db.healthDao()
        val settings = dao.getHealthSettings(userId) ?: HealthSettingsEntity(userId = userId)
        if (!settings.remindersEnabled) return

        val meds = dao.getMedicationsSnapshot(userId)
            .filter { it.status == MedStatus.ACTIVE && it.remindersEnabled && it.frequencyType != MedFrequency.AS_NEEDED }
        if (meds.isEmpty()) return

        val now = System.currentTimeMillis()
        // Ensure upcoming rolling logs exist
        val generated = DoseSchedulerEngine.generateDoseLogsForWindow(meds, nowMillis = now, daysAhead = 7)
        if (generated.isNotEmpty()) {
            dao.insertDoseLogsIgnoreConflict(generated)
        }

        val logs = dao.getDoseLogsSnapshot(userId)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        var slotCounter = 0

        for (med in meds) {
            if (slotCounter >= MAX_SLOTS_TRACKED) break
            val nextLog = logs
                .filter {
                    it.medicationId == med.id &&
                        (it.status == DoseStatus.UPCOMING || it.status == DoseStatus.SNOOZED)
                }
                .map { it to DoseSchedulerEngine.effectiveScheduleMillis(it) }
                .filter { (_, triggerAt) -> triggerAt > now - 60_000L }
                .minByOrNull { (_, triggerAt) -> triggerAt }
                ?: continue

            val (log, rawTrigger) = nextLog
            val triggerAt = rawTrigger.coerceAtLeast(now + 2_000L)
            if (!DoseSchedulerEngine.isInsideQuietHours(triggerAt, settings)) {
                scheduleSingleAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = REQUEST_CODE_BASE + slotCounter * 2,
                    userId = userId,
                    medId = med.id,
                    logId = log.id,
                    triggerAtMillis = triggerAt,
                    isFollowUp = false
                )
            }
            if (settings.followUpEnabled) {
                val followUpAt = triggerAt + 30 * 60_000L
                if (!DoseSchedulerEngine.isInsideQuietHours(followUpAt, settings)) {
                    scheduleSingleAlarm(
                        context = context,
                        alarmManager = alarmManager,
                        requestCode = REQUEST_CODE_BASE + slotCounter * 2 + 1,
                        userId = userId,
                        medId = med.id,
                        logId = log.id,
                        triggerAtMillis = followUpAt,
                        isFollowUp = true
                    )
                }
            }
            slotCounter++
        }
    }

    private fun scheduleSingleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        userId: Long,
        medId: Long,
        logId: Long,
        triggerAtMillis: Long,
        isFollowUp: Boolean
    ) {
        val intent = Intent(context, MedReminderReceiver::class.java).apply {
            putExtra(EXTRA_USER_ID, userId)
            putExtra(EXTRA_MED_ID, medId)
            putExtra(EXTRA_LOG_ID, logId)
            putExtra(EXTRA_IS_FOLLOW_UP, isFollowUp)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }

    fun showMedicationReminderNotification(
        context: Context,
        log: DoseLogEntity,
        med: MedicationEntity,
        settings: HealthSettingsEntity?,
        isArabic: Boolean,
        isFollowUp: Boolean
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val privateMode = settings?.privateNotificationMode == true
        val snoozeMins = settings?.defaultSnoozeMinutes ?: 15

        val title = when {
            privateMode && isArabic -> "تذكير دوائي من دواك"
            privateMode -> "Dawak Medication Reminder"
            isFollowUp && isArabic -> "تذكير متابعة: ${med.name}"
            isFollowUp -> "Follow-up reminder: ${med.name}"
            isArabic -> "حان موعد جرعتك: ${med.name}"
            else -> "Time for your dose: ${med.name}"
        }
        val doseStr = "${DoseSchedulerEngine.formatDoseQuantity(med.doseAmount)} ${
            DoseSchedulerEngine.doseUnitLabel(med.doseUnit, isArabic)
        }"
        val body = when {
            privateMode && isArabic -> "حان موعد جرعتك المجدولة الساعة ${log.scheduledTime}."
            privateMode -> "You have a scheduled dose at ${log.scheduledTime}."
            isArabic -> "$doseStr • الساعة ${log.scheduledTime}"
            else -> "$doseStr • Scheduled at ${log.scheduledTime}"
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_MY_HEALTH, true)
        }
        val openPending = PendingIntent.getActivity(
            context,
            (30_000 + log.id).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val takenIntent = Intent(context, MedDoseActionReceiver::class.java).apply {
            action = ACTION_MARK_TAKEN
            putExtra(EXTRA_USER_ID, log.userId)
            putExtra(EXTRA_MED_ID, med.id)
            putExtra(EXTRA_LOG_ID, log.id)
        }
        val takenPending = PendingIntent.getBroadcast(
            context,
            (40_000 + log.id).toInt(),
            takenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, MedDoseActionReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_USER_ID, log.userId)
            putExtra(EXTRA_MED_ID, med.id)
            putExtra(EXTRA_LOG_ID, log.id)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            (50_000 + log.id).toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.dawak_dark_blue))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(
                0,
                if (isArabic) "تم التناول" else "Taken",
                takenPending
            )
            .addAction(
                0,
                if (isArabic) "تأجيل ${snoozeMins} د" else "Snooze ${snoozeMins}m",
                snoozePending
            )

        if (settings?.soundEnabled == false) builder.setSilent(true)

        runCatching {
            NotificationManagerCompat.from(context).notify((REQUEST_CODE_BASE + log.id).toInt(), builder.build())
        }
    }

    fun showLowStockRefillNotification(
        context: Context,
        med: MedicationEntity,
        daysLeft: Int,
        isArabic: Boolean
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val title = if (isArabic) "تنبيه إعادة تعبئة الدواء" else "Medication Refill Alert"
        val body = if (isArabic) {
            "متبقي تقريباً $daysLeft أيام من ${med.name}. اطلب إعادة التعبئة الآن."
        } else {
            "About $daysLeft days remaining of ${med.name}. Reorder your refill soon."
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_MY_HEALTH, true)
            putExtra(EXTRA_OPEN_REFILLS, true)
        }
        val openPending = PendingIntent.getActivity(
            context,
            (60_000 + med.id).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.dawak_dark_blue))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify((60_000 + med.id).toInt(), notification)
        }
    }
}

class MedReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val userId = intent.getLongExtra(MedAlarmScheduler.EXTRA_USER_ID, -1L)
        val medId = intent.getLongExtra(MedAlarmScheduler.EXTRA_MED_ID, -1L)
        val logId = intent.getLongExtra(MedAlarmScheduler.EXTRA_LOG_ID, -1L)
        val isFollowUp = intent.getBooleanExtra(MedAlarmScheduler.EXTRA_IS_FOLLOW_UP, false)
        if (userId <= 0L || medId <= 0L || logId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val activeUserId = UserPreferences(context).currentUserId.first()
                if (activeUserId != userId) return@launch

                val db = PharmacyDatabase.getInstance(context)
                val dao = db.healthDao()
                val settings = dao.getHealthSettings(userId)
                if (settings?.remindersEnabled == false) return@launch
                if (isFollowUp && settings?.followUpEnabled == false) return@launch

                val med = dao.getMedicationById(medId, userId) ?: return@launch
                val log = dao.getDoseLogById(logId, userId) ?: return@launch
                if (med.status != MedStatus.ACTIVE || !med.remindersEnabled) return@launch
                if (log.status != DoseStatus.UPCOMING && log.status != DoseStatus.SNOOZED) return@launch

                val lang = UserPreferences(context).language.first()
                val isArabic = lang == AppLanguage.AR

                if (!DoseSchedulerEngine.isInsideQuietHours(System.currentTimeMillis(), settings)) {
                    MedAlarmScheduler.showMedicationReminderNotification(
                        context = context,
                        log = log,
                        med = med,
                        settings = settings,
                        isArabic = isArabic,
                        isFollowUp = isFollowUp
                    )
                    if (isFollowUp) {
                        dao.updateDoseLog(log.copy(followUpSent = true))
                    }
                }
                MedAlarmScheduler.rescheduleAllForUser(context, userId)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class MedDoseActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val userId = intent.getLongExtra(MedAlarmScheduler.EXTRA_USER_ID, -1L)
        val medId = intent.getLongExtra(MedAlarmScheduler.EXTRA_MED_ID, -1L)
        val logId = intent.getLongExtra(MedAlarmScheduler.EXTRA_LOG_ID, -1L)
        if (userId <= 0L || logId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val activeUserId = UserPreferences(context).currentUserId.first()
                if (activeUserId != userId) return@launch

                val db = PharmacyDatabase.getInstance(context)
                val dao = db.healthDao()
                val log = dao.getDoseLogById(logId, userId) ?: return@launch
                val med = if (medId > 0L) dao.getMedicationById(medId, userId) else null
                val settings = dao.getHealthSettings(userId)
                val lang = UserPreferences(context).language.first()
                val isArabic = lang == AppLanguage.AR
                val now = System.currentTimeMillis()

                NotificationManagerCompat.from(context).cancel((20_000 + log.id).toInt())

                if (action == MedAlarmScheduler.ACTION_MARK_TAKEN) {
                    val shouldDeduct = !log.stockDeducted && med != null
                    dao.updateDoseLog(
                        log.copy(
                            status = DoseStatus.TAKEN,
                            actedAtMillis = now,
                            stockDeducted = true
                        )
                    )
                    if (shouldDeduct && med != null) {
                        val updatedQty = (med.remainingQuantity - med.doseAmount).coerceAtLeast(0.0)
                        var updatedMed = med.copy(remainingQuantity = updatedQty, updatedAt = now)
                        val info = DoseSchedulerEngine.computeRefillInfo(updatedMed)
                        if (info.isLowStock && !updatedMed.alertTriggeredForThreshold) {
                            updatedMed = updatedMed.copy(alertTriggeredForThreshold = true)
                            MedAlarmScheduler.showLowStockRefillNotification(
                                context = context,
                                med = updatedMed,
                                daysLeft = info.daysRemaining ?: 0,
                                isArabic = isArabic
                            )
                        }
                        dao.updateMedication(updatedMed)
                    }
                } else if (action == MedAlarmScheduler.ACTION_SNOOZE) {
                    val snoozeMinutes = settings?.defaultSnoozeMinutes ?: 15
                    dao.updateDoseLog(
                        log.copy(
                            status = DoseStatus.SNOOZED,
                            snoozedUntilMillis = now + snoozeMinutes * 60_000L,
                            actedAtMillis = now
                        )
                    )
                }
                MedAlarmScheduler.rescheduleAllForUser(context, userId)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class MedBootAndTimeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val activeUserId = UserPreferences(context).currentUserId.first()
                if (activeUserId != null && activeUserId > 0L) {
                    MedAlarmScheduler.rescheduleAllForUser(context, activeUserId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
