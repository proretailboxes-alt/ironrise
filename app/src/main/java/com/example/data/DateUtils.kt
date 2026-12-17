package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

object DateUtils {
    private val isoFormat = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    private val shortDayFormat = ThreadLocal.withInitial { SimpleDateFormat("EEE", Locale.US) }
    private val readableFormat = ThreadLocal.withInitial { SimpleDateFormat("EEE, MMM d", Locale.US) }

    private fun iso(): SimpleDateFormat = checkNotNull(isoFormat.get())

    fun todayIso(): String = iso().format(Calendar.getInstance().time)

    fun daysAgoIso(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return iso().format(cal.time)
    }

    fun shortDayLabel(isoDate: String): String {
        return try {
            val date = iso().parse(isoDate)
            if (date != null) checkNotNull(shortDayFormat.get()).format(date) else isoDate
        } catch (_: Exception) {
            isoDate
        }
    }

    fun readableToday(): String = checkNotNull(readableFormat.get()).format(Calendar.getInstance().time)

    fun isYesterday(previousIso: String, todayIso: String): Boolean {
        return daysBetween(previousIso, todayIso) == 1
    }

    fun daysBetween(previousIso: String, todayIso: String): Int {
        return try {
            val prev = iso().parse(previousIso) ?: return -1
            val curr = iso().parse(todayIso) ?: return -1
            val diffMs = curr.time - prev.time
            (diffMs / (1000L * 60L * 60L * 24L)).toInt()
        } catch (_: Exception) {
            -1
        }
    }

    fun todayWeekdayIndex(): Int {
        val calDay = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return when (calDay) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    fun weekdayShortName(index: Int): String {
        return when (index.mod(7)) {
            0 -> "Mon"
            1 -> "Tue"
            2 -> "Wed"
            3 -> "Thu"
            4 -> "Fri"
            5 -> "Sat"
            else -> "Sun"
        }
    }

    fun currentWeekKey(): String {
        val cal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
        }
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        val weekYear = if (week >= 52 && cal.get(Calendar.MONTH) == Calendar.JANUARY) {
            cal.get(Calendar.YEAR) - 1
        } else if (week == 1 && cal.get(Calendar.MONTH) == Calendar.DECEMBER) {
            cal.get(Calendar.YEAR) + 1
        } else {
            cal.get(Calendar.YEAR)
        }
        return String.format(Locale.US, "%04d-W%02d", weekYear, week)
    }

    fun currentWeekDates(): Set<String> {
        val weekdayOffset = todayWeekdayIndex()
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -weekdayOffset)
        return (0..6).map { offset ->
            val dayCal = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            iso().format(dayCal.time)
        }.toSet()
    }

    fun generateSyncId(prefix: String): String {
        return "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    }
}
