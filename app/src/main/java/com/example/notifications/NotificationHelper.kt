package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.util.BookingDateTimeUtils

object NotificationHelper {
    private const val CHANNEL_ID = "dawak_pharmacy_updates"
    private const val SERVICE_CHANNEL_ID = "dawak_pharmacist_service"

    const val EXTRA_OPEN_TARGET = "dawak_notif_open_target"
    const val TARGET_OWNER_ORDERS = "owner_orders"
    const val TARGET_OWNER_PRESCRIPTIONS = "owner_prescriptions"
    const val TARGET_OWNER_CHATS = "owner_chats"
    const val TARGET_CUSTOMER_ORDERS = "customer_orders"
    const val TARGET_CUSTOMER_CHAT = "customer_chat"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val name = context.getString(R.string.notification_channel_name)
            val desc = context.getString(R.string.notification_channel_desc)
            val channel = NotificationChannel(
                CHANNEL_ID,
                name,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = desc
            }
            manager.createNotificationChannel(channel)

            val serviceChannel = NotificationChannel(
                SERVICE_CHANNEL_ID,
                "Dawak Background Orders",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps pharmacist order, prescription, and chat alerts active in the background."
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }
            manager.createNotificationChannel(serviceChannel)
        }
    }

    fun buildOpenAppPendingIntent(
        context: Context,
        requestCode: Int,
        openTarget: String? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!openTarget.isNullOrBlank()) {
                putExtra(EXTRA_OPEN_TARGET, openTarget)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildPharmacistServiceNotification(
        context: Context,
        title: String
    ): Notification {
        ensureChannel(context)
        val pendingIntent = buildOpenAppPendingIntent(
            context = context,
            requestCode = 9001,
            openTarget = TARGET_OWNER_ORDERS
        )
        return NotificationCompat.Builder(context, SERVICE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.dawak_dark_blue))
            .setContentTitle(title)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .build()
    }

    fun showPharmacyNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        openTarget: String? = null
    ) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val contentIntent = buildOpenAppPendingIntent(
            context = context,
            requestCode = notificationId,
            openTarget = openTarget
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.dawak_dark_blue))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    /**
     * Schedules a reminder notification 30 minutes before an accepted appointment
     * (or shortly before if less than 30 minutes remain).
     */
    fun scheduleBookingReminder(
        context: Context,
        bookingId: Long,
        title: String,
        body: String,
        dateStr: String,
        timeStr: String
    ) {
        ensureChannel(context)
        val appointmentMillis = BookingDateTimeUtils.dateTimeToMillis(dateStr, timeStr) ?: return
        val now = System.currentTimeMillis()
        if (appointmentMillis <= now) return

        val thirtyMinutesBefore = appointmentMillis - 30 * 60_000L
        val triggerAt = if (thirtyMinutesBefore > now + 5_000L) {
            thirtyMinutesBefore
        } else {
            now + 15_000L
        }

        val intent = Intent(context, BookingReminderReceiver::class.java).apply {
            putExtra(BookingReminderReceiver.EXTRA_BOOKING_ID, bookingId)
            putExtra(BookingReminderReceiver.EXTRA_TITLE, title)
            putExtra(BookingReminderReceiver.EXTRA_BODY, body)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (5000 + bookingId).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancelBookingReminder(context: Context, bookingId: Long) {
        val intent = Intent(context, BookingReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (5000 + bookingId).toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { alarmManager.cancel(pendingIntent) }
    }
}
