package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BookingReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val bookingId = intent.getLongExtra(EXTRA_BOOKING_ID, 0L)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Dawak Appointment" }
        val body = intent.getStringExtra(EXTRA_BODY).orEmpty().ifBlank { "Your pharmacy appointment is coming up soon." }
        NotificationHelper.showPharmacyNotification(
            context = context,
            notificationId = 5000 + bookingId.toInt(),
            title = title,
            body = body
        )
    }

    companion object {
        const val EXTRA_BOOKING_ID = "extra_booking_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
    }
}
