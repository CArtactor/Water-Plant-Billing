package com.example.util

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

data class AppMonth(val year: Int, val month: Int) : Comparable<AppMonth> {
    init {
        require(month in 1..12) { "Month must be 1..12, got $month" }
    }

    fun toKey(): String = String.format(Locale.US, "%04d-%02d", year, month)

    fun daysInMonth(): Int {
        val cal = GregorianCalendar(year, month - 1, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** 0 = Sunday, 1 = Monday, ..., 6 = Saturday */
    fun firstDayOfWeekOffset(): Int {
        val cal = GregorianCalendar(year, month - 1, 1)
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    fun prev(): AppMonth = if (month == 1) AppMonth(year - 1, 12) else AppMonth(year, month - 1)

    fun next(): AppMonth = if (month == 12) AppMonth(year + 1, 1) else AppMonth(year, month + 1)

    fun monthShortUpper(): String = MONTH_SHORT_UPPER[month - 1]

    fun monthShortTitle(): String = MONTH_SHORT_TITLE[month - 1]

    fun monthFullName(): String = MONTH_FULL[month - 1]

    fun displayTitle(): String = "${monthFullName()} $year"

    fun folderTitle(): String = "${monthShortUpper()} $year"

    fun atDay(day: Int): AppDate = AppDate(year, month, day.coerceIn(1, daysInMonth()))

    override fun compareTo(other: AppMonth): Int {
        return if (year != other.year) year.compareTo(other.year) else month.compareTo(other.month)
    }

    companion object {
        private val MONTH_SHORT_UPPER = arrayOf(
            "JAN", "FEB", "MAR", "APR", "MAY", "JUN",
            "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"
        )
        private val MONTH_SHORT_TITLE = arrayOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        private val MONTH_FULL = arrayOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )

        fun current(): AppMonth = AppDate.today().toMonth()

        fun fromKey(key: String): AppMonth? {
            val parts = key.split("-")
            if (parts.size != 2) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            return if (m in 1..12) AppMonth(y, m) else null
        }
    }
}

data class AppDate(val year: Int, val month: Int, val day: Int) : Comparable<AppDate> {
    fun toKey(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun toMonth(): AppMonth = AppMonth(year, month)

    fun plusDays(delta: Int): AppDate {
        val cal = GregorianCalendar(year, month - 1, day)
        cal.add(Calendar.DAY_OF_MONTH, delta)
        return AppDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun weekdayFull(): String {
        val cal = GregorianCalendar(year, month - 1, day)
        return WEEKDAYS_FULL[cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY]
    }

    fun weekdayShort(): String {
        val cal = GregorianCalendar(year, month - 1, day)
        return WEEKDAYS_SHORT[cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY]
    }

    fun ddMmm(): String {
        val mShort = AppMonth(year, month).monthShortTitle()
        return "$day $mShort"
    }

    fun ddMmmYyyy(): String {
        val mShort = AppMonth(year, month).monthShortTitle()
        return "$day $mShort $year"
    }

    fun toEpochMillis(): Long {
        val cal = GregorianCalendar(year, month - 1, day)
        return cal.timeInMillis
    }

    override fun compareTo(other: AppDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    companion object {
        private val WEEKDAYS_FULL = arrayOf(
            "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
        )
        private val WEEKDAYS_SHORT = arrayOf(
            "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
        )

        fun today(): AppDate {
            val cal = Calendar.getInstance()
            return AppDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromKey(key: String): AppDate? {
            val parts = key.split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12) return null
            val maxDay = AppMonth(y, m).daysInMonth()
            return if (d in 1..maxDay) AppDate(y, m, d) else null
        }

        fun fromEpochMillis(millis: Long): AppDate {
            val cal = Calendar.getInstance()
            cal.timeInMillis = millis
            return AppDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}
