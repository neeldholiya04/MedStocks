package com.example.medstocks.Utils

import com.example.medstocks.R
import java.util.Calendar
import java.util.TimeZone

/** The time window the sales history is showing. */
enum class SalesPeriod(val labelRes: Int) {
    TODAY(R.string.period_today),
    WEEK(R.string.period_week),
    MONTH(R.string.period_month),
    CUSTOM(R.string.period_custom),
    ALL(R.string.period_all);

    companion object {
        val DEFAULT = ALL
    }
}

/** Inclusive millisecond window. */
data class DateRange(val start: Long, val end: Long) {

    operator fun contains(timestamp: Long): Boolean = timestamp in start..end

    companion object {
        val UNBOUNDED = DateRange(Long.MIN_VALUE, Long.MAX_VALUE)
    }
}

object SalesPeriods {

    /**
     * Calendar-based windows: TODAY is today, WEEK is the current week and MONTH is
     * the current month, rather than rolling 7/30-day spans - "this month's sales"
     * is the figure a pharmacy actually reconciles against.
     */
    fun rangeFor(
        period: SalesPeriod,
        customStart: Long? = null,
        customEnd: Long? = null,
        now: Long = System.currentTimeMillis()
    ): DateRange = when (period) {
        SalesPeriod.ALL -> DateRange.UNBOUNDED

        SalesPeriod.TODAY -> DateRange(startOfDay(now), endOfDay(now))

        SalesPeriod.WEEK -> {
            val weekStart = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            }
            DateRange(startOfDay(weekStart.timeInMillis), endOfDay(now))
        }

        SalesPeriod.MONTH -> {
            val monthStart = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.DAY_OF_MONTH, 1)
            }
            DateRange(startOfDay(monthStart.timeInMillis), endOfDay(now))
        }

        SalesPeriod.CUSTOM ->
            if (customStart == null || customEnd == null) {
                DateRange.UNBOUNDED
            } else {
                DateRange(startOfDay(customStart), endOfDay(customEnd))
            }
    }

    /** Human description of the window, e.g. "05 Aug 2026 - 23 Aug 2026". */
    fun describe(period: SalesPeriod, range: DateRange): String = when (period) {
        SalesPeriod.ALL -> "All time"
        SalesPeriod.TODAY -> DateUtils.formatDay(range.end)
        else -> "${DateUtils.formatDay(range.start)} - ${DateUtils.formatDay(range.end)}"
    }

    /**
     * MaterialDatePicker hands back UTC midnight for the day the user tapped.
     * Reading the date parts back in UTC and rebuilding them locally keeps the
     * selected calendar day intact regardless of the device's time zone.
     */
    fun localDayFromPickerSelection(utcMillis: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return Calendar.getInstance().apply {
            set(
                utc.get(Calendar.YEAR),
                utc.get(Calendar.MONTH),
                utc.get(Calendar.DAY_OF_MONTH),
                0, 0, 0
            )
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun endOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}
