package com.example.util

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.CalendarContract
import com.example.config.PharmacyConfig
import com.example.ui.theme.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class BookingValidationResult(
    val isValid: Boolean,
    val errorKey: BookingValidationError? = null
)

enum class BookingValidationError {
    INVALID_NAME,
    INVALID_PHONE,
    MISSING_DATE_TIME,
    PAST_DATE_TIME,
    PAST_ALTERNATIVE_TIME
}

object BookingDateTimeUtils {

    private val canonicalDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

    private val canonicalTime24Format: SimpleDateFormat
        get() = SimpleDateFormat("HH:mm", Locale.US).apply { isLenient = false }

    private val legacyTime12Format: SimpleDateFormat
        get() = SimpleDateFormat("hh:mm a", Locale.US).apply { isLenient = true }

    fun todayDateString(nowMillis: Long = System.currentTimeMillis()): String {
        return canonicalDateFormat.format(Date(nowMillis))
    }

    fun addDaysDateString(days: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, days)
        }
        return canonicalDateFormat.format(cal.time)
    }

    fun defaultSuggestedTimeString(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        return String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    fun toCanonicalDate(year: Int, monthZeroBased: Int, dayOfMonth: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, dayOfMonth)
    }

    fun toCanonicalTime(hour24: Int, minute: Int): String {
        return String.format(Locale.US, "%02d:%02d", hour24.coerceIn(0, 23), minute.coerceIn(0, 59))
    }

    fun parseDateParts(dateStr: String): Triple<Int, Int, Int>? {
        val parts = dateStr.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return Triple(y, m - 1, d)
    }

    fun parseTimeParts(timeStr: String): Pair<Int, Int>? {
        val trimmed = timeStr.trim()
        if (trimmed.isBlank()) return null
        // Try 24h HH:mm first
        if (Regex("^\\d{1,2}:\\d{2}$").matches(trimmed)) {
            val parts = trimmed.split(":")
            val h = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            if (h in 0..23 && m in 0..59) return h to m
        }
        // Fallback 12h "hh:mm a"
        val parsed = runCatching { legacyTime12Format.parse(trimmed) }.getOrNull() ?: return null
        val cal = Calendar.getInstance().apply { time = parsed }
        return cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
    }

    fun dateTimeToMillis(dateStr: String, timeStr: String): Long? {
        val (y, m, d) = parseDateParts(dateStr) ?: return null
        val (h, min) = parseTimeParts(timeStr) ?: return null
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m)
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, min)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /**
     * Converts a canonical local "yyyy-MM-dd" string to Material3 DatePicker UTC midnight millis.
     */
    fun dateStringToUtcPickerMillis(dateStr: String): Long? {
        val (y, m, d) = parseDateParts(dateStr) ?: return null
        return Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m)
            set(Calendar.DAY_OF_MONTH, d)
        }.timeInMillis
    }

    /**
     * Converts Material3 DatePicker UTC midnight millis back to canonical local "yyyy-MM-dd".
     */
    fun utcPickerMillisToDateString(utcMillis: Long): String {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return toCanonicalDate(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun startOfTodayUtcMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val local = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, local.get(Calendar.YEAR))
            set(Calendar.MONTH, local.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, local.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    fun isDateInPast(dateStr: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val (y, m, d) = parseDateParts(dateStr) ?: return true
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val ny = nowCal.get(Calendar.YEAR)
        val nm = nowCal.get(Calendar.MONTH)
        val nd = nowCal.get(Calendar.DAY_OF_MONTH)
        if (y != ny) return y < ny
        if (m != nm) return m < nm
        return d < nd
    }

    fun isDateTimeInPast(
        dateStr: String,
        timeStr: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val (y, m, d) = parseDateParts(dateStr) ?: return true
        val (h, min) = parseTimeParts(timeStr) ?: return true
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val ny = nowCal.get(Calendar.YEAR)
        val nm = nowCal.get(Calendar.MONTH)
        val nd = nowCal.get(Calendar.DAY_OF_MONTH)
        if (y != ny) return y < ny
        if (m != nm) return m < nm
        if (d != nd) return d < nd
        val selectedTotalMinutes = h * 60 + min
        val nowTotalMinutes = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        return selectedTotalMinutes < nowTotalMinutes
    }

    fun normalizeWesternDigits(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun isValidEgyptianPhone(phone: String): Boolean {
        val digits = normalizeWesternDigits(phone).filter { it.isDigit() }
        return Regex("^01\\d{9}$").matches(digits)
    }

    fun isValidPhoneNumber(phone: String): Boolean {
        return isValidEgyptianPhone(phone)
    }

    fun validateBookingInputs(
        name: String,
        phone: String,
        dateStr: String,
        timeStr: String,
        alternativeDate: String = "",
        alternativeTime: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): BookingValidationResult {
        if (name.trim().length < 2) {
            return BookingValidationResult(false, BookingValidationError.INVALID_NAME)
        }
        if (!isValidPhoneNumber(phone)) {
            return BookingValidationResult(false, BookingValidationError.INVALID_PHONE)
        }
        if (parseDateParts(dateStr) == null || parseTimeParts(timeStr) == null) {
            return BookingValidationResult(false, BookingValidationError.MISSING_DATE_TIME)
        }
        if (isDateTimeInPast(dateStr, timeStr, nowMillis)) {
            return BookingValidationResult(false, BookingValidationError.PAST_DATE_TIME)
        }
        if (alternativeDate.isNotBlank() && alternativeTime.isNotBlank()) {
            if (isDateTimeInPast(alternativeDate, alternativeTime, nowMillis)) {
                return BookingValidationResult(false, BookingValidationError.PAST_ALTERNATIVE_TIME)
            }
        }
        return BookingValidationResult(true, null)
    }

    fun formatDisplayDate(dateStr: String, language: AppLanguage): String {
        val (y, m, d) = parseDateParts(dateStr) ?: return dateStr
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m)
            set(Calendar.DAY_OF_MONTH, d)
        }
        val locale = if (language == AppLanguage.AR) Locale("ar", "EG") else Locale.US
        return SimpleDateFormat("EEE, dd MMM yyyy", locale).format(cal.time)
    }

    fun formatDisplayTime(timeStr: String, language: AppLanguage): String {
        val (h, min) = parseTimeParts(timeStr) ?: return timeStr
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, min)
        }
        val locale = if (language == AppLanguage.AR) Locale("ar", "EG") else Locale.US
        return SimpleDateFormat("hh:mm a", locale).format(cal.time)
    }

    fun formatCombinedDateTime(dateStr: String, timeStr: String, language: AppLanguage): String {
        if (dateStr.isBlank() || timeStr.isBlank()) return ""
        return "${formatDisplayDate(dateStr, language)} • ${formatDisplayTime(timeStr, language)}"
    }

    fun formatAlternativeDateTime(altStr: String, language: AppLanguage): String {
        val trimmed = altStr.trim()
        if (trimmed.isBlank()) return ""
        val parts = trimmed.split(" ")
        return if (parts.size >= 2 && parseDateParts(parts[0]) != null) {
            val d = parts[0]
            val t = parts.drop(1).joinToString(" ")
            formatCombinedDateTime(d, t, language)
        } else {
            trimmed
        }
    }

    fun formatTimestamp(millis: Long, language: AppLanguage): String {
        val locale = if (language == AppLanguage.AR) Locale("ar", "EG") else Locale.US
        return SimpleDateFormat("dd MMM, hh:mm a", locale).format(Date(millis))
    }

    fun toWhatsAppUrl(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        val normalized = when {
            digits.startsWith("01") && digits.length == 11 -> "2$digits"
            digits.startsWith("00") -> digits.drop(2)
            else -> digits
        }
        return "https://wa.me/$normalized"
    }

    fun createCalendarInsertIntent(
        title: String,
        description: String,
        location: String,
        dateStr: String,
        timeStr: String
    ): Intent {
        val startMillis = dateTimeToMillis(dateStr, timeStr) ?: (System.currentTimeMillis() + 3_600_000L)
        val endMillis = startMillis + 45 * 60_000L
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.Events.EVENT_LOCATION, location.ifBlank { PharmacyConfig.PHARMACY_ADDRESS_EN })
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        }
    }

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
