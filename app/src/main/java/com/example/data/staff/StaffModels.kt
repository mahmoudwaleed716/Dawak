package com.example.data.staff

import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale

enum class StaffRole(val firestoreValue: String) {
    MANAGER("manager"),
    WORKER("worker");

    companion object {
        fun fromFirestore(raw: String?): StaffRole {
            return when (raw?.trim()?.lowercase(Locale.US)) {
                "manager" -> MANAGER
                else -> WORKER
            }
        }
    }
}

enum class StaffPermissionKey(val firestoreKey: String) {
    PRODUCTS_EDIT("products_edit"),
    PRODUCTS_DELETE("products_delete"),
    PRICES("prices"),
    AVAILABILITY("availability"),
    IMPORT("import"),
    ORDERS("orders"),
    CHAT_VIEW("chat_view"),
    CHAT_REPLY("chat_reply"),
    PRESCRIPTIONS("prescriptions"),
    SERVICES("services"),
    OFFERS("offers"),
    REPORTS("reports")
}

enum class StaffPermissionPreset {
    ALL,
    ROLE_DEFAULT,
    ORDERS_ONLY,
    MESSAGES_VIEW_ONLY
}

enum class PasswordStrength {
    TOO_SHORT,
    WEAK,
    MEDIUM,
    STRONG
}

/**
 * Granular 12-boolean permission set for pharmacy staff.
 * Managing staff is owner-only and never represented as a toggle here.
 */
data class StaffPermissions(
    val productsEdit: Boolean = false,
    val productsDelete: Boolean = false,
    val prices: Boolean = false,
    val availability: Boolean = false,
    val importCatalog: Boolean = false,
    val orders: Boolean = false,
    val chatView: Boolean = false,
    val chatReply: Boolean = false,
    val prescriptions: Boolean = false,
    val services: Boolean = false,
    val offers: Boolean = false,
    val reports: Boolean = false
) {
    val totalCount: Int get() = TOTAL_PERMISSION_COUNT

    fun countEnabled(): Int {
        var count = 0
        if (productsEdit) count++
        if (productsDelete) count++
        if (prices) count++
        if (availability) count++
        if (importCatalog) count++
        if (orders) count++
        if (chatView) count++
        if (chatReply) count++
        if (prescriptions) count++
        if (services) count++
        if (offers) count++
        if (reports) count++
        return count
    }

    fun isEnabled(key: StaffPermissionKey): Boolean = when (key) {
        StaffPermissionKey.PRODUCTS_EDIT -> productsEdit
        StaffPermissionKey.PRODUCTS_DELETE -> productsDelete
        StaffPermissionKey.PRICES -> prices
        StaffPermissionKey.AVAILABILITY -> availability
        StaffPermissionKey.IMPORT -> importCatalog
        StaffPermissionKey.ORDERS -> orders
        StaffPermissionKey.CHAT_VIEW -> chatView
        StaffPermissionKey.CHAT_REPLY -> chatReply
        StaffPermissionKey.PRESCRIPTIONS -> prescriptions
        StaffPermissionKey.SERVICES -> services
        StaffPermissionKey.OFFERS -> offers
        StaffPermissionKey.REPORTS -> reports
    }

    /**
     * Any of prices / availability / products_edit / products_delete / import
     * grants access to the Medicines management screen.
     */
    fun hasAnyMedicinesAccess(): Boolean =
        productsEdit || productsDelete || prices || availability || importCatalog

    fun hasAnyInventoryAccess(): Boolean =
        productsEdit || productsDelete || prices || availability

    /**
     * Enforces permission dependencies:
     * - Turning chat_reply ON automatically turns chat_view ON.
     * - Turning chat_view OFF automatically turns chat_reply OFF.
     */
    fun withToggle(key: StaffPermissionKey, enabled: Boolean): StaffPermissions {
        return when (key) {
            StaffPermissionKey.PRODUCTS_EDIT -> copy(productsEdit = enabled)
            StaffPermissionKey.PRODUCTS_DELETE -> copy(productsDelete = enabled)
            StaffPermissionKey.PRICES -> copy(prices = enabled)
            StaffPermissionKey.AVAILABILITY -> copy(availability = enabled)
            StaffPermissionKey.IMPORT -> copy(importCatalog = enabled)
            StaffPermissionKey.ORDERS -> copy(orders = enabled)
            StaffPermissionKey.CHAT_VIEW -> if (enabled) {
                copy(chatView = true)
            } else {
                copy(chatView = false, chatReply = false)
            }
            StaffPermissionKey.CHAT_REPLY -> if (enabled) {
                copy(chatView = true, chatReply = true)
            } else {
                copy(chatReply = false)
            }
            StaffPermissionKey.PRESCRIPTIONS -> copy(prescriptions = enabled)
            StaffPermissionKey.SERVICES -> copy(services = enabled)
            StaffPermissionKey.OFFERS -> copy(offers = enabled)
            StaffPermissionKey.REPORTS -> copy(reports = enabled)
        }.sanitized()
    }

    fun sanitized(): StaffPermissions {
        return if (chatReply && !chatView) copy(chatView = true) else this
    }

    fun toFirestoreMap(): Map<String, Boolean> {
        val clean = sanitized()
        return mapOf(
            StaffPermissionKey.PRODUCTS_EDIT.firestoreKey to clean.productsEdit,
            StaffPermissionKey.PRODUCTS_DELETE.firestoreKey to clean.productsDelete,
            StaffPermissionKey.PRICES.firestoreKey to clean.prices,
            StaffPermissionKey.AVAILABILITY.firestoreKey to clean.availability,
            StaffPermissionKey.IMPORT.firestoreKey to clean.importCatalog,
            StaffPermissionKey.ORDERS.firestoreKey to clean.orders,
            StaffPermissionKey.CHAT_VIEW.firestoreKey to clean.chatView,
            StaffPermissionKey.CHAT_REPLY.firestoreKey to clean.chatReply,
            StaffPermissionKey.PRESCRIPTIONS.firestoreKey to clean.prescriptions,
            StaffPermissionKey.SERVICES.firestoreKey to clean.services,
            StaffPermissionKey.OFFERS.firestoreKey to clean.offers,
            StaffPermissionKey.REPORTS.firestoreKey to clean.reports
        )
    }

    companion object {
        const val TOTAL_PERMISSION_COUNT = 12

        fun allEnabled(): StaffPermissions = StaffPermissions(
            productsEdit = true,
            productsDelete = true,
            prices = true,
            availability = true,
            importCatalog = true,
            orders = true,
            chatView = true,
            chatReply = true,
            prescriptions = true,
            services = true,
            offers = true,
            reports = true
        )

        /**
         * Role defaults:
         * - Manager: all 12 EXCEPT import
         * - Worker: orders only
         */
        fun roleDefault(role: StaffRole): StaffPermissions = when (role) {
            StaffRole.MANAGER -> StaffPermissions(
                productsEdit = true,
                productsDelete = true,
                prices = true,
                availability = true,
                importCatalog = false,
                orders = true,
                chatView = true,
                chatReply = true,
                prescriptions = true,
                services = true,
                offers = true,
                reports = true
            )
            StaffRole.WORKER -> StaffPermissions(
                orders = true
            )
        }

        fun forPreset(preset: StaffPermissionPreset, role: StaffRole): StaffPermissions = when (preset) {
            StaffPermissionPreset.ALL -> allEnabled()
            StaffPermissionPreset.ROLE_DEFAULT -> roleDefault(role)
            StaffPermissionPreset.ORDERS_ONLY -> StaffPermissions(orders = true)
            StaffPermissionPreset.MESSAGES_VIEW_ONLY -> StaffPermissions(chatView = true, chatReply = false)
        }

        fun fromFirestoreMap(raw: Map<*, *>?): StaffPermissions {
            if (raw == null) return StaffPermissions()
            fun flag(key: StaffPermissionKey): Boolean = raw[key.firestoreKey] as? Boolean ?: false
            return StaffPermissions(
                productsEdit = flag(StaffPermissionKey.PRODUCTS_EDIT),
                productsDelete = flag(StaffPermissionKey.PRODUCTS_DELETE),
                prices = flag(StaffPermissionKey.PRICES),
                availability = flag(StaffPermissionKey.AVAILABILITY),
                importCatalog = flag(StaffPermissionKey.IMPORT),
                orders = flag(StaffPermissionKey.ORDERS),
                chatView = flag(StaffPermissionKey.CHAT_VIEW),
                chatReply = flag(StaffPermissionKey.CHAT_REPLY),
                prescriptions = flag(StaffPermissionKey.PRESCRIPTIONS),
                services = flag(StaffPermissionKey.SERVICES),
                offers = flag(StaffPermissionKey.OFFERS),
                reports = flag(StaffPermissionKey.REPORTS)
            ).sanitized()
        }
    }
}

/**
 * Optional work shift schedule.
 * [days] uses [Calendar.DAY_OF_WEEK] values (1 = Sunday ... 7 = Saturday).
 * Supports both same-day shifts (e.g. 09:00 -> 17:00) and overnight shifts (e.g. 22:00 -> 06:00).
 */
data class StaffWorkShift(
    val enabled: Boolean = false,
    val days: List<Int> = DEFAULT_WORK_DAYS,
    val fromHour: Int = 9,
    val fromMinute: Int = 0,
    val toHour: Int = 17,
    val toMinute: Int = 0
) {
    fun isWithinShiftNow(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!enabled) return true
        if (days.isEmpty()) return false
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todayDow = cal.get(Calendar.DAY_OF_WEEK)
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val startMinutes = fromHour.coerceIn(0, 23) * 60 + fromMinute.coerceIn(0, 59)
        val endMinutes = toHour.coerceIn(0, 23) * 60 + toMinute.coerceIn(0, 59)

        return if (startMinutes == endMinutes) {
            // 24-hour coverage on selected days
            todayDow in days
        } else if (startMinutes < endMinutes) {
            todayDow in days && nowMinutes in startMinutes until endMinutes
        } else {
            // Overnight shift (e.g. 22:00 to 06:00):
            // Either started today (>= startMinutes) and today is a shift day,
            // OR started yesterday (< endMinutes) and yesterday was a shift day.
            val yesterdayDow = if (todayDow == Calendar.SUNDAY) Calendar.SATURDAY else todayDow - 1
            (todayDow in days && nowMinutes >= startMinutes) ||
                (yesterdayDow in days && nowMinutes < endMinutes)
        }
    }

    fun formatTimeRange(): String {
        val fromStr = String.format(Locale.US, "%02d:%02d", fromHour.coerceIn(0, 23), fromMinute.coerceIn(0, 59))
        val toStr = String.format(Locale.US, "%02d:%02d", toHour.coerceIn(0, 23), toMinute.coerceIn(0, 59))
        return "$fromStr - $toStr"
    }

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "enabled" to enabled,
        "days" to days.distinct().filter { it in Calendar.SUNDAY..Calendar.SATURDAY },
        "fromHour" to fromHour.coerceIn(0, 23),
        "fromMinute" to fromMinute.coerceIn(0, 59),
        "toHour" to toHour.coerceIn(0, 23),
        "toMinute" to toMinute.coerceIn(0, 59)
    )

    companion object {
        // Egyptian week order: Sat, Sun, Mon, Tue, Wed, Thu, Fri
        val ORDERED_WEEK_DAYS = listOf(
            Calendar.SATURDAY,
            Calendar.SUNDAY,
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY
        )

        val DEFAULT_WORK_DAYS = listOf(
            Calendar.SATURDAY,
            Calendar.SUNDAY,
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY
        )

        fun dayShortLabel(dayOfWeek: Int, isArabic: Boolean): String = if (isArabic) {
            when (dayOfWeek) {
                Calendar.SATURDAY -> "السبت"
                Calendar.SUNDAY -> "الأحد"
                Calendar.MONDAY -> "الاثنين"
                Calendar.TUESDAY -> "الثلاثاء"
                Calendar.WEDNESDAY -> "الأربعاء"
                Calendar.THURSDAY -> "الخميس"
                Calendar.FRIDAY -> "الجمعة"
                else -> ""
            }
        } else {
            when (dayOfWeek) {
                Calendar.SATURDAY -> "Sat"
                Calendar.SUNDAY -> "Sun"
                Calendar.MONDAY -> "Mon"
                Calendar.TUESDAY -> "Tue"
                Calendar.WEDNESDAY -> "Wed"
                Calendar.THURSDAY -> "Thu"
                Calendar.FRIDAY -> "Fri"
                else -> ""
            }
        }

        fun fromFirestoreMap(raw: Map<*, *>?): StaffWorkShift {
            if (raw == null) return StaffWorkShift()
            val enabled = raw["enabled"] as? Boolean ?: false
            val rawDays = (raw["days"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }
                ?.filter { it in Calendar.SUNDAY..Calendar.SATURDAY }
                ?.distinct()
                ?: DEFAULT_WORK_DAYS
            val fromHour = (raw["fromHour"] as? Number)?.toInt()?.coerceIn(0, 23) ?: 9
            val fromMinute = (raw["fromMinute"] as? Number)?.toInt()?.coerceIn(0, 59) ?: 0
            val toHour = (raw["toHour"] as? Number)?.toInt()?.coerceIn(0, 23) ?: 17
            val toMinute = (raw["toMinute"] as? Number)?.toInt()?.coerceIn(0, 59) ?: 0
            return StaffWorkShift(
                enabled = enabled,
                days = if (rawDays.isEmpty() && !enabled) DEFAULT_WORK_DAYS else rawDays,
                fromHour = fromHour,
                fromMinute = fromMinute,
                toHour = toHour,
                toMinute = toMinute
            )
        }
    }
}

data class StaffMember(
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val role: StaffRole = StaffRole.WORKER,
    val active: Boolean = true,
    val replaced: Boolean = false,
    val aliasVersion: Int = 1,
    val perms: StaffPermissions = StaffPermissions(),
    val shift: StaffWorkShift = StaffWorkShift(),
    val createdBy: String = "",
    val createdAtMillis: Long = 0L,
    val updatedBy: String = "",
    val updatedAtMillis: Long = 0L
) {
    val initials: String
        get() {
            val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                parts.isEmpty() -> "?"
                parts.size == 1 -> parts[0].take(2).uppercase(Locale.getDefault())
                else -> "${parts.first().first()}${parts.last().first()}".uppercase(Locale.getDefault())
            }
        }
}

/**
 * Ephemeral in-memory credentials shown ONLY right after creating a staff account
 * or resetting a password so the owner can copy/share them. Never persisted anywhere.
 */
data class EphemeralStaffCredentials(
    val name: String,
    val phoneDisplay: String,
    val password: String,
    val role: StaffRole,
    val isPasswordReset: Boolean
)

object StaffIdentityUtils {
    private const val STAFF_EMAIL_DOMAIN = "staff.dawak.app"
    private val EGYPT_LOCAL_REGEX = Regex("^01[0125]\\d{8}$")

    /**
     * Converts Arabic-Indic and Eastern Arabic digits to Western ASCII digits
     * and strips spaces/hyphens/parentheses.
     */
    fun toWesternDigitsOnly(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                in '0'..'9' -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Normalizes an Egyptian mobile number to local 11-digit format `01XXXXXXXXX` (e.g., `01012345678`).
     * Returns null if not a valid Egyptian mobile number (`01[0125]\d{8}`).
     */
    fun normalizeEgyptianLocalPhone(raw: String): String? {
        val digits = toWesternDigitsOnly(raw)
        val local = when {
            digits.startsWith("0020") && digits.length == 14 -> "0" + digits.substring(4)
            digits.startsWith("20") && digits.length == 12 -> "0" + digits.substring(2)
            digits.length == 10 && digits.startsWith("1") -> "0$digits"
            else -> digits
        }
        return local.takeIf { EGYPT_LOCAL_REGEX.matches(it) }
    }

    /**
     * Converts a valid Egyptian mobile number to E.164 format `+201XXXXXXXXX`.
     */
    fun normalizeEgyptianE164(raw: String): String? {
        val local = normalizeEgyptianLocalPhone(raw) ?: return null
        return "+2$local"
    }

    /**
     * Hidden synthetic Firebase Auth email: `+20xxxxxxxxxx.v{version}@staff.dawak.app`
     * Note: Firebase Auth allows `+` in the local part; stripping `+` or keeping digits avoids
     * any RFC edge cases across providers, wait — the user spec explicitly states:
     * `+20xxxxxxxxxx.v1@staff.dawak.app` — let's check: `+201012345678.v1@staff.dawak.app` is a
     * valid RFC-5322 email accepted by Firebase Auth Email/Password!
     */
    fun syntheticEmail(e164Phone: String, version: Int): String {
        val safeVersion = version.coerceAtLeast(1)
        val clean = e164Phone.trim()
        return "$clean.v$safeVersion@$STAFF_EMAIL_DOMAIN"
    }

    /**
     * Deterministic SHA-256 hex hash of normalized E.164 phone for `staffLogin/{phoneHash}` doc ID.
     */
    fun phoneLookupHash(e164Phone: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(e164Phone.trim().toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun evaluatePasswordStrength(password: String): PasswordStrength {
        if (password.length < 8) return PasswordStrength.TOO_SHORT
        var score = 0
        if (password.length >= 10) score++
        if (password.any { it.isDigit() }) score++
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++
        return when {
            score >= 3 -> PasswordStrength.STRONG
            score >= 1 -> PasswordStrength.MEDIUM
            else -> PasswordStrength.WEAK
        }
    }
}
