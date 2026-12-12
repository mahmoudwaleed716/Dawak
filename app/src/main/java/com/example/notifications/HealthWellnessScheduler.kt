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
import com.example.ui.theme.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Dedicated native AlarmManager scheduler for Daily Health Tips and Water Reminders.
 * Completely separate from Medication Reminders (MedAlarmScheduler) and uses its own channels and boot receiver.
 */
object HealthWellnessScheduler {
    const val DAILY_TIP_CHANNEL_ID = "dawak_daily_health_tip"
    const val WATER_CHANNEL_ID = "dawak_water_reminder"

    const val EXTRA_OPEN_HOME = "extra_open_home"
    const val EXTRA_WATER_SLOT_INDEX = "extra_water_slot_index"
    const val EXTRA_WATER_SLOT_TIME = "extra_water_slot_time"

    private const val REQUEST_CODE_DAILY_TIP = 31_001
    private const val REQUEST_CODE_WATER = 31_002
    private const val REQUEST_CODE_WATER_SLOT_BASE = 31_010
    private const val WATER_SLOT_COUNT = 3
    private const val NOTIFICATION_ID_DAILY_TIP = 31_101
    private const val NOTIFICATION_ID_WATER = 31_102

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

            val tipChannel = NotificationChannel(
                DAILY_TIP_CHANNEL_ID,
                context.getString(R.string.daily_tip_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.daily_tip_channel_desc)
            }
            manager.createNotificationChannel(tipChannel)

            val waterChannel = NotificationChannel(
                WATER_CHANNEL_ID,
                context.getString(R.string.water_reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.water_reminder_channel_desc)
            }
            manager.createNotificationChannel(waterChannel)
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

    suspend fun syncAllSchedules(context: Context) {
        ensureChannels(context)
        val settings = UserPreferences(context).wellnessNotificationSettings.first()
        if (settings.dailyTipEnabled) {
            scheduleDailyTip(context, settings.dailyTipHour, settings.dailyTipMinute)
        } else {
            cancelDailyTip(context)
        }
        if (settings.waterReminderEnabled) {
            if (settings.waterCustomTimes.size == WATER_SLOT_COUNT) {
                scheduleWaterReminderSlots(context, settings.waterCustomTimes)
            } else {
                scheduleWaterReminder(context, settings.waterStartHour, settings.waterEndHour)
            }
        } else {
            cancelWaterReminder(context)
        }
    }

    fun scheduleDailyTip(context: Context, hour: Int, minute: Int) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = HealthTipLibrary.computeNextDailyTipTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            hour = hour,
            minute = minute
        )
        val intent = Intent(context, DailyTipReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_DAILY_TIP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarmCompat(alarmManager, triggerAt, pi)
    }

    fun cancelDailyTip(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyTipReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_DAILY_TIP,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            runCatching { alarmManager.cancel(pi) }
            pi.cancel()
        }
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_DAILY_TIP) }
    }

    fun scheduleWaterReminder(context: Context, startHour: Int, endHour: Int) {
        ensureChannels(context)
        cancelWaterReminderSlotsOnly(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = HealthTipLibrary.computeNextWaterTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            startHour = startHour,
            endHour = endHour
        )
        val intent = Intent(context, WaterReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_WATER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarmCompat(alarmManager, triggerAt, pi)
    }

    /**
     * Schedules 3 independent daily local water reminder alarms (HH:mm format) via AlarmManager.
     * Fires even when the app is closed and automatically reschedules for the next day.
     */
    fun scheduleWaterReminderSlots(context: Context, times: List<String>) {
        ensureChannels(context)
        cancelLegacyWaterWindowAlarmOnly(context)
        val validTimes = times.take(WATER_SLOT_COUNT)
        for (slotIndex in 0 until WATER_SLOT_COUNT) {
            val timeStr = validTimes.getOrNull(slotIndex)
            if (timeStr != null) {
                scheduleSingleWaterSlot(context, slotIndex, timeStr)
            } else {
                cancelSingleWaterSlot(context, slotIndex)
            }
        }
    }

    internal fun scheduleSingleWaterSlot(context: Context, slotIndex: Int, timeStr: String) {
        if (slotIndex !in 0 until WATER_SLOT_COUNT) return
        val parts = timeStr.trim().split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: return
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = HealthTipLibrary.computeNextDailyTipTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            hour = hour,
            minute = minute
        )
        val intent = Intent(context, WaterReminderReceiver::class.java).apply {
            putExtra(EXTRA_WATER_SLOT_INDEX, slotIndex)
            putExtra(EXTRA_WATER_SLOT_TIME, HealthTipLibrary.formatHourMinuteWestern(hour, minute))
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_WATER_SLOT_BASE + slotIndex,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarmCompat(alarmManager, triggerAt, pi)
    }

    private fun cancelSingleWaterSlot(context: Context, slotIndex: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, WaterReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_WATER_SLOT_BASE + slotIndex,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            runCatching { alarmManager.cancel(pi) }
            pi.cancel()
        }
    }

    private fun cancelWaterReminderSlotsOnly(context: Context) {
        for (slotIndex in 0 until WATER_SLOT_COUNT) {
            cancelSingleWaterSlot(context, slotIndex)
        }
    }

    private fun cancelLegacyWaterWindowAlarmOnly(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, WaterReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_WATER,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            runCatching { alarmManager.cancel(pi) }
            pi.cancel()
        }
    }

    fun cancelWaterReminder(context: Context) {
        cancelLegacyWaterWindowAlarmOnly(context)
        cancelWaterReminderSlotsOnly(context)
        val nm = NotificationManagerCompat.from(context)
        runCatching { nm.cancel(NOTIFICATION_ID_WATER) }
        for (slotIndex in 0 until WATER_SLOT_COUNT) {
            runCatching { nm.cancel(NOTIFICATION_ID_WATER + 1 + slotIndex) }
        }
    }

    private fun scheduleAlarmCompat(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    private fun buildHomePendingIntent(context: Context, requestCode: Int): PendingIntent {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_HOME, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun postDailyTipNotification(context: Context, title: String, body: String) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return
        val contentIntent = buildHomePendingIntent(context, REQUEST_CODE_DAILY_TIP + 100)
        val notification = NotificationCompat.Builder(context, DAILY_TIP_CHANNEL_ID)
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
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_DAILY_TIP, notification)
        }
    }

    internal fun postWaterNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int = NOTIFICATION_ID_WATER
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return
        val contentIntent = buildHomePendingIntent(context, REQUEST_CODE_WATER + 100 + (notificationId - NOTIFICATION_ID_WATER))
        val notification = NotificationCompat.Builder(context, WATER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.dawak_dark_blue))
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}

class DailyTipReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferences(context)
                val settings = prefs.wellnessNotificationSettings.first()
                if (!settings.dailyTipEnabled) return@launch

                val language = prefs.language.first()
                val rotation = prefs.tipRotationState.first()
                val step = HealthTipLibrary.nextTipRotationStep(
                    currentOrder = rotation.order,
                    currentPointer = rotation.pointer,
                    totalCount = HealthTipLibrary.tips.size
                )
                prefs.saveTipRotationState(step.nextOrder, step.nextPointer)

                val tip = HealthTipLibrary.tips[step.tipIndex]
                val isArabic = language == AppLanguage.AR
                val title = if (isArabic) "نصيحة دواك الصحية اليومية" else "Dawak Daily Health Tip"
                val body = if (isArabic) tip.ar else tip.en

                HealthWellnessScheduler.postDailyTipNotification(context, title, body)
                HealthWellnessScheduler.scheduleDailyTip(context, settings.dailyTipHour, settings.dailyTipMinute)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class WaterReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val slotIndex = intent.getIntExtra(HealthWellnessScheduler.EXTRA_WATER_SLOT_INDEX, -1)
        val slotTimeExtra = intent.getStringExtra(HealthWellnessScheduler.EXTRA_WATER_SLOT_TIME)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferences(context)
                val settings = prefs.wellnessNotificationSettings.first()
                if (!settings.waterReminderEnabled) return@launch

                val language = prefs.language.first()
                val msgIndex = prefs.waterMessageIndex.first()
                val messages = HealthTipLibrary.waterMessages
                val chosen = messages[msgIndex.coerceAtLeast(0) % messages.size]
                val isArabic = language == AppLanguage.AR
                val title = if (isArabic) "تذكير شرب الماء" else "Water Reminder"
                val body = if (isArabic) chosen.ar else chosen.en

                if (slotIndex in 0..2) {
                    prefs.saveWaterMessageIndex((msgIndex + 1) % messages.size)
                    HealthWellnessScheduler.postWaterNotification(
                        context = context,
                        title = title,
                        body = body,
                        notificationId = 31_103 + slotIndex
                    )
                    val nextTime = settings.waterCustomTimes.getOrNull(slotIndex) ?: slotTimeExtra
                    if (!nextTime.isNullOrBlank()) {
                        HealthWellnessScheduler.scheduleSingleWaterSlot(context, slotIndex, nextTime)
                    }
                } else {
                    val (safeStart, safeEnd) = HealthTipLibrary.sanitizeWaterWindow(
                        settings.waterStartHour,
                        settings.waterEndHour
                    )
                    val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    if (currentHour in safeStart..safeEnd) {
                        prefs.saveWaterMessageIndex((msgIndex + 1) % messages.size)
                        HealthWellnessScheduler.postWaterNotification(context, title, body)
                    }
                    HealthWellnessScheduler.scheduleWaterReminder(context, safeStart, safeEnd)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class HealthWellnessBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                HealthWellnessScheduler.syncAllSchedules(context)
                WomenCycleReminderScheduler.resyncFromSavedPrefs(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
