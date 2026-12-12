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
import com.example.data.preferences.UserPreferences
import com.example.data.womenhealth.PregnancyAppointmentRecord
import com.example.data.womenhealth.PregnancyMath
import com.example.data.womenhealth.WomenCycleCalendarMath
import com.example.ui.theme.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * Schedules and delivers optional local reminders for Women's Health:
 * 1) 2 days before predicted next period
 * 2) Start of estimated fertile window
 * 3) Day before each upcoming pregnancy checkup appointment
 */
object WomenCycleReminderScheduler {
    const val CHANNEL_ID = "dawak_women_cycle_reminder"
    private const val PREFS_NAME = "dawak_women_cycle_reminder_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_PREDICTED_START_DATE = "predicted_start_date"
    private const val KEY_CYCLE_LENGTH = "cycle_length"

    private const val KEY_FERTILE_ENABLED = "fertile_enabled"
    private const val KEY_FERTILE_START_DATE = "fertile_start_date"
    private const val KEY_FERTILE_CYCLE_LENGTH = "fertile_cycle_length"

    private const val KEY_PREG_APPT_ACTIVE = "preg_appt_active"
    private const val KEY_PREG_APPT_JSON = "preg_appt_json"
    private const val KEY_PREG_APPT_COUNT = "preg_appt_count"
    private const val MAX_PREG_APPT_ALARMS = 30

    private const val REQUEST_CODE_CYCLE_REMINDER = 32_101
    private const val NOTIFICATION_ID_CYCLE_REMINDER = 32_201
    private const val REQUEST_CODE_FERTILE_REMINDER = 32_102
    private const val NOTIFICATION_ID_FERTILE_REMINDER = 32_202
    private const val REQUEST_CODE_PREG_APPT_BASE = 33_000
    private const val NOTIFICATION_ID_PREG_APPT_BASE = 33_500

    internal const val EXTRA_REMINDER_TYPE = "women_reminder_type"
    internal const val EXTRA_APPT_PLACE = "women_appt_place"
    internal const val EXTRA_APPT_TIME = "women_appt_time"
    internal const val EXTRA_APPT_NOTIF_ID = "women_appt_notif_id"
    internal const val TYPE_PERIOD = "period"
    internal const val TYPE_FERTILE = "fertile"
    internal const val TYPE_PREG_APPT = "preg_appt"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "تذكير صحة المرأة / Women's Health Reminder",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Optional reminders for cycle, fertile window, and pregnancy appointments"
            }
            manager.createNotificationChannel(channel)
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

    fun syncReminder(
        context: Context,
        enabled: Boolean,
        predictedNextStartDate: String?,
        averageCycleLength: Int
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!enabled || predictedNextStartDate.isNullOrBlank() || !WomenCycleCalendarMath.isValidIsoDate(predictedNextStartDate)) {
            prefs.edit()
                .putBoolean(KEY_ENABLED, false)
                .remove(KEY_PREDICTED_START_DATE)
                .apply()
            cancelPeriodAlarmOnly(context)
            return
        }

        prefs.edit()
            .putBoolean(KEY_ENABLED, true)
            .putString(KEY_PREDICTED_START_DATE, predictedNextStartDate)
            .putInt(KEY_CYCLE_LENGTH, averageCycleLength.coerceIn(15, 60))
            .apply()

        scheduleForPredictedDate(context, predictedNextStartDate, averageCycleLength.coerceIn(15, 60))
    }

    fun syncFertileWindowReminder(
        context: Context,
        enabled: Boolean,
        fertileWindowStartDate: String?,
        averageCycleLength: Int
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!enabled || fertileWindowStartDate.isNullOrBlank() || !WomenCycleCalendarMath.isValidIsoDate(fertileWindowStartDate)) {
            prefs.edit()
                .putBoolean(KEY_FERTILE_ENABLED, false)
                .remove(KEY_FERTILE_START_DATE)
                .apply()
            cancelFertileAlarmOnly(context)
            return
        }

        prefs.edit()
            .putBoolean(KEY_FERTILE_ENABLED, true)
            .putString(KEY_FERTILE_START_DATE, fertileWindowStartDate)
            .putInt(KEY_FERTILE_CYCLE_LENGTH, averageCycleLength.coerceIn(15, 60))
            .apply()

        scheduleForFertileStartDate(context, fertileWindowStartDate, averageCycleLength.coerceIn(15, 60))
    }

    fun syncPregnancyAppointments(
        context: Context,
        active: Boolean,
        appointments: List<PregnancyAppointmentRecord>
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        cancelAllPregnancyAppointmentAlarms(context, prefs.getInt(KEY_PREG_APPT_COUNT, 0))

        if (!active || appointments.isEmpty()) {
            prefs.edit()
                .putBoolean(KEY_PREG_APPT_ACTIVE, false)
                .remove(KEY_PREG_APPT_JSON)
                .putInt(KEY_PREG_APPT_COUNT, 0)
                .apply()
            return
        }

        val now = System.currentTimeMillis()
        val upcoming = appointments
            .mapNotNull { appt ->
                val triggerMillis = computeDayBeforeAppointmentMillis(appt.date, appt.time) ?: return@mapNotNull null
                if (triggerMillis <= now + 15_000L) return@mapNotNull null
                Triple(appt, triggerMillis, appt.time)
            }
            .sortedBy { it.second }
            .take(MAX_PREG_APPT_ALARMS)

        val arr = JSONArray()
        upcoming.forEach { (appt, triggerMillis, _) ->
            arr.put(
                JSONObject().apply {
                    put("date", appt.date)
                    put("time", appt.time)
                    put("place", appt.doctorOrPlace)
                    put("triggerMillis", triggerMillis)
                }
            )
        }

        prefs.edit()
            .putBoolean(KEY_PREG_APPT_ACTIVE, true)
            .putString(KEY_PREG_APPT_JSON, arr.toString())
            .putInt(KEY_PREG_APPT_COUNT, upcoming.size)
            .apply()

        schedulePregnancyAppointmentsArray(context, arr)
    }

    fun resyncFromSavedPrefs(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val predicted = prefs.getString(KEY_PREDICTED_START_DATE, null)
        val avgLen = prefs.getInt(KEY_CYCLE_LENGTH, 28)
        if (enabled && !predicted.isNullOrBlank()) {
            scheduleForPredictedDate(context, predicted, avgLen)
        } else {
            cancelPeriodAlarmOnly(context)
        }

        val fertileEnabled = prefs.getBoolean(KEY_FERTILE_ENABLED, false)
        val fertileStart = prefs.getString(KEY_FERTILE_START_DATE, null)
        val fertileAvgLen = prefs.getInt(KEY_FERTILE_CYCLE_LENGTH, avgLen)
        if (fertileEnabled && !fertileStart.isNullOrBlank()) {
            scheduleForFertileStartDate(context, fertileStart, fertileAvgLen)
        } else {
            cancelFertileAlarmOnly(context)
        }

        val pregActive = prefs.getBoolean(KEY_PREG_APPT_ACTIVE, false)
        val pregJson = prefs.getString(KEY_PREG_APPT_JSON, null)
        val prevCount = prefs.getInt(KEY_PREG_APPT_COUNT, 0)
        cancelAllPregnancyAppointmentAlarms(context, prevCount)
        if (pregActive && !pregJson.isNullOrBlank()) {
            runCatching { JSONArray(pregJson) }.getOrNull()?.let { arr ->
                schedulePregnancyAppointmentsArray(context, arr)
            }
        }
    }

    fun cancelReminder(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevCount = prefs.getInt(KEY_PREG_APPT_COUNT, 0)
        prefs.edit().clear().apply()
        cancelPeriodAlarmOnly(context)
        cancelFertileAlarmOnly(context)
        cancelAllPregnancyAppointmentAlarms(context, prevCount)
    }

    private fun schedulePregnancyAppointmentsArray(context: Context, arr: JSONArray) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val count = arr.length().coerceAtMost(MAX_PREG_APPT_ALARMS)
        for (idx in 0 until count) {
            val obj = arr.optJSONObject(idx) ?: continue
            val triggerMillis = obj.optLong("triggerMillis", 0L)
            if (triggerMillis <= now + 15_000L) continue
            val place = obj.optString("place", "")
            val time = obj.optString("time", "")

            val intent = Intent(context, WomenCycleReminderReceiver::class.java).apply {
                putExtra(EXTRA_REMINDER_TYPE, TYPE_PREG_APPT)
                putExtra(EXTRA_APPT_PLACE, place)
                putExtra(EXTRA_APPT_TIME, time)
                putExtra(EXTRA_APPT_NOTIF_ID, NOTIFICATION_ID_PREG_APPT_BASE + idx)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_PREG_APPT_BASE + idx,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleAlarmCompat(alarmManager, triggerMillis, pi)
        }
    }

    private fun cancelAllPregnancyAppointmentAlarms(context: Context, previousCount: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val maxToCancel = previousCount.coerceIn(0, MAX_PREG_APPT_ALARMS)
        for (idx in 0 until maxToCancel) {
            val intent = Intent(context, WomenCycleReminderReceiver::class.java).apply {
                putExtra(EXTRA_REMINDER_TYPE, TYPE_PREG_APPT)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_PREG_APPT_BASE + idx,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                runCatching { alarmManager.cancel(pi) }
                pi.cancel()
            }
        }
    }

    private fun computeDayBeforeAppointmentMillis(dateIso: String, time24: String): Long? {
        if (!WomenCycleCalendarMath.isValidIsoDate(dateIso)) return null
        val dayBeforeIso = WomenCycleCalendarMath.addDays(dateIso, -1)
        val cal = WomenCycleCalendarMath.isoDateToCalendar(dayBeforeIso) ?: return null
        val (hour, minute) = if (PregnancyMath.isValidTime24h(time24)) {
            time24.substring(0, 2).toInt() to time24.substring(3, 5).toInt()
        } else {
            9 to 0
        }
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun scheduleForPredictedDate(
        context: Context,
        predictedStartIso: String,
        averageCycleLength: Int
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val now = System.currentTimeMillis()
        var targetStart = predictedStartIso
        var triggerMillis = computeMorningMillis(WomenCycleCalendarMath.addDays(targetStart, -2)) ?: return

        var guard = 0
        while (triggerMillis <= now + 30_000L && guard < 12) {
            targetStart = WomenCycleCalendarMath.addDays(targetStart, averageCycleLength.coerceIn(15, 60))
            triggerMillis = computeMorningMillis(WomenCycleCalendarMath.addDays(targetStart, -2)) ?: return
            guard++
        }

        val intent = Intent(context, WomenCycleReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, TYPE_PERIOD)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_CYCLE_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleAlarmCompat(alarmManager, triggerMillis, pi)
    }

    private fun scheduleForFertileStartDate(
        context: Context,
        fertileStartIso: String,
        averageCycleLength: Int
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val now = System.currentTimeMillis()
        var targetStart = fertileStartIso
        var triggerMillis = computeMorningMillis(targetStart) ?: return

        var guard = 0
        while (triggerMillis <= now + 30_000L && guard < 12) {
            targetStart = WomenCycleCalendarMath.addDays(targetStart, averageCycleLength.coerceIn(15, 60))
            triggerMillis = computeMorningMillis(targetStart) ?: return
            guard++
        }

        val intent = Intent(context, WomenCycleReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, TYPE_FERTILE)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_FERTILE_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleAlarmCompat(alarmManager, triggerMillis, pi)
    }

    private fun scheduleAlarmCompat(
        alarmManager: AlarmManager,
        triggerMillis: Long,
        pi: PendingIntent
    ) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
            }
        }
    }

    private fun computeMorningMillis(targetIso: String): Long? {
        val cal = WomenCycleCalendarMath.isoDateToCalendar(targetIso) ?: return null
        cal.set(Calendar.HOUR_OF_DAY, 9)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun cancelPeriodAlarmOnly(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, WomenCycleReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, TYPE_PERIOD)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_CYCLE_REMINDER,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            runCatching { alarmManager.cancel(pi) }
            pi.cancel()
        }
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_CYCLE_REMINDER) }
    }

    private fun cancelFertileAlarmOnly(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, WomenCycleReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, TYPE_FERTILE)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_FERTILE_REMINDER,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            runCatching { alarmManager.cancel(pi) }
            pi.cancel()
        }
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_FERTILE_REMINDER) }
    }

    internal fun postReminderNotification(
        context: Context,
        isArabic: Boolean,
        reminderType: String,
        apptPlace: String = "",
        apptTime: String = "",
        customNotifId: Int? = null
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val (title, body, requestCode, notificationId) = when (reminderType) {
            TYPE_PREG_APPT -> {
                val t = if (isArabic) "تذكير موعد متابعة الحمل" else "Pregnancy Checkup Reminder"
                val detail = listOfNotNull(
                    apptTime.takeIf { it.isNotBlank() },
                    apptPlace.takeIf { it.isNotBlank() }
                ).joinToString(" — ")
                val b = if (isArabic) {
                    if (detail.isNotBlank()) "لديكِ موعد متابعة غدًا: $detail"
                    else "لديكِ موعد متابعة حمل غدًا"
                } else {
                    if (detail.isNotBlank()) "You have a pregnancy checkup tomorrow: $detail"
                    else "You have a pregnancy checkup tomorrow"
                }
                val nid = customNotifId ?: NOTIFICATION_ID_PREG_APPT_BASE
                QuadNotif(t, b, nid, nid)
            }

            TYPE_FERTILE -> QuadNotif(
                title = if (isArabic) "تذكير صحة المرأة" else "Women's Health Reminder",
                body = if (isArabic) "بدأت الفترة الخصبة المتوقعة اليوم"
                else "Your estimated fertile window starts today",
                requestCode = REQUEST_CODE_FERTILE_REMINDER + 10,
                notificationId = NOTIFICATION_ID_FERTILE_REMINDER
            )

            else -> QuadNotif(
                title = if (isArabic) "تذكير صحة المرأة" else "Women's Health Reminder",
                body = if (isArabic) "الدورة الشهرية المتوقعة خلال يومين"
                else "Your predicted period is expected in 2 days",
                requestCode = REQUEST_CODE_CYCLE_REMINDER + 10,
                notificationId = NOTIFICATION_ID_CYCLE_REMINDER
            )
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.dawak_dark_blue))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    private data class QuadNotif(
        val title: String,
        val body: String,
        val requestCode: Int,
        val notificationId: Int
    )
}

class WomenCycleReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderType = intent.getStringExtra(WomenCycleReminderScheduler.EXTRA_REMINDER_TYPE)
            ?: WomenCycleReminderScheduler.TYPE_PERIOD
        val apptPlace = intent.getStringExtra(WomenCycleReminderScheduler.EXTRA_APPT_PLACE).orEmpty()
        val apptTime = intent.getStringExtra(WomenCycleReminderScheduler.EXTRA_APPT_TIME).orEmpty()
        val apptNotifId = intent.getIntExtra(WomenCycleReminderScheduler.EXTRA_APPT_NOTIF_ID, -1)
            .takeIf { it > 0 }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val language = runCatching { UserPreferences(context).language.first() }
                    .getOrDefault(AppLanguage.AR)
                WomenCycleReminderScheduler.postReminderNotification(
                    context = context,
                    isArabic = language == AppLanguage.AR,
                    reminderType = reminderType,
                    apptPlace = apptPlace,
                    apptTime = apptTime,
                    customNotifId = apptNotifId
                )
                WomenCycleReminderScheduler.resyncFromSavedPrefs(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
