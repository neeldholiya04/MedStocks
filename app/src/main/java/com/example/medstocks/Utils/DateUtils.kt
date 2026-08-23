package com.example.medstocks.Utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Expiry dates are stored as free-form strings (historically "dd/MM/yyyy", but older
 * rows may use single digits or dashes). Every place that needs to compare or bucket
 * an expiry goes through here so sorting and colour-coding stay consistent.
 */
object DateUtils {

    /** Day-first patterns only: the app has always written day-first dates. */
    private val PATTERNS = listOf(
        "dd/MM/yyyy",
        "d/M/yyyy",
        "dd-MM-yyyy",
        "d-M-yyyy",
        "dd.MM.yyyy",
        "d.M.yyyy",
        "yyyy-MM-dd"
    )

    const val CRITICAL_WINDOW_DAYS = 30L
    const val SOON_WINDOW_DAYS = 90L

    enum class ExpiryStatus { EXPIRED, CRITICAL, SOON, OK, UNKNOWN }

    /** Milliseconds for the end of the expiry day, or null when the string is unusable. */
    fun parseExpiry(raw: String?): Long? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null

        for (pattern in PATTERNS) {
            val format = SimpleDateFormat(pattern, Locale.getDefault())
            // Strict parsing: "32/13/2025" must fail rather than roll over into 2026.
            format.isLenient = false
            try {
                val parsed: Date = format.parse(value) ?: continue
                return endOfDay(parsed)
            } catch (_: Exception) {
                // Try the next pattern.
            }
        }
        return null
    }

    /** Sort key for "soonest expiry first"; unparseable dates sink to the bottom. */
    fun expiryKeyAscending(raw: String?): Long = parseExpiry(raw) ?: Long.MAX_VALUE

    /** Sort key for "latest expiry first"; unparseable dates sink to the bottom. */
    fun expiryKeyDescending(raw: String?): Long = parseExpiry(raw) ?: Long.MIN_VALUE

    fun daysUntilExpiry(raw: String?, now: Long = System.currentTimeMillis()): Long? {
        val expiry = parseExpiry(raw) ?: return null
        return TimeUnit.MILLISECONDS.toDays(expiry - now)
    }

    fun statusOf(raw: String?, now: Long = System.currentTimeMillis()): ExpiryStatus {
        val days = daysUntilExpiry(raw, now) ?: return ExpiryStatus.UNKNOWN
        return when {
            days < 0 -> ExpiryStatus.EXPIRED
            days <= CRITICAL_WINDOW_DAYS -> ExpiryStatus.CRITICAL
            days <= SOON_WINDOW_DAYS -> ExpiryStatus.SOON
            else -> ExpiryStatus.OK
        }
    }

    /** Short human label such as "Expired", "12 days left", "8 months left". */
    fun expiryLabel(raw: String?, now: Long = System.currentTimeMillis()): String {
        val days = daysUntilExpiry(raw, now) ?: return "No expiry date"
        return when {
            days < 0 -> {
                val ago = -days
                if (ago < 30) "Expired ${ago}d ago" else "Expired"
            }
            days == 0L -> "Expires today"
            days == 1L -> "1 day left"
            days < 60 -> "$days days left"
            days < 730 -> "${days / 30} months left"
            else -> "${days / 365} years left"
        }
    }

    /** Normalises any supported input to the canonical dd/MM/yyyy the app writes. */
    fun normalizeForDisplay(raw: String?): String {
        val millis = parseExpiry(raw) ?: return raw?.trim().orEmpty().ifEmpty { "—" }
        return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(millis))
    }

    fun formatTimestamp(millis: Long): String =
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(millis))

    fun formatDay(millis: Long): String =
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))

    private fun endOfDay(date: Date): Long {
        val calendar = Calendar.getInstance()
        calendar.time = date
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        return calendar.timeInMillis
    }
}
