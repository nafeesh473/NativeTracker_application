package com.example.core.date

import java.util.Calendar
import java.util.Locale

/**
 * Pure Gregorian calendar date utilities storing dates strictly as "YYYY-MM-DD".
 * Uses local calendar fields without UTC/timezone conversions to prevent date shifting
 * and works reliably on Android API 24+ without desugaring.
 */
object LocalDateUtil {

    private val DATE_REGEX = Regex("""^(\d{4})-(\d{2})-(\d{2})$""")

    private val MONTH_NAMES_SHORT = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    private val MONTH_NAMES_FULL = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    private val DAY_NAMES_FULL = arrayOf(
        "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday",
    )

    private val DAY_NAMES_SHORT = arrayOf(
        "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat",
    )

    data class CivilDate(val year: Int, val month: Int, val day: Int) : Comparable<CivilDate> {
        override fun compareTo(other: CivilDate): Int {
            if (year != other.year) return year.compareTo(other.year)
            if (month != other.month) return month.compareTo(other.month)
            return day.compareTo(other.day)
        }

        fun toIsoString(): String =
            String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun today(): String {
        val cal = Calendar.getInstance()
        return CivilDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
        ).toIsoString()
    }

    fun nowIsoTimestamp(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02dT%02d:%02d:%02d.%03d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            cal.get(Calendar.SECOND),
            cal.get(Calendar.MILLISECOND),
        )
    }

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> throw IllegalArgumentException("Invalid month: $month")
    }

    fun daysInYear(year: Int): Int = if (isLeapYear(year)) 366 else 365

    fun isValidDate(dateStr: String): Boolean = parseOrNull(dateStr) != null

    fun parseOrNull(dateStr: String): CivilDate? {
        val match = DATE_REGEX.matchEntire(dateStr.trim()) ?: return null
        val y = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        val d = match.groupValues[3].toIntOrNull() ?: return null
        if (y < 1900 || y > 2200 || m < 1 || m > 12) return null
        if (d < 1 || d > daysInMonth(y, m)) return null
        return CivilDate(y, m, d)
    }

    fun parse(dateStr: String): CivilDate =
        parseOrNull(dateStr) ?: throw IllegalArgumentException("Invalid YYYY-MM-DD date: '$dateStr'")

    /**
     * Howard Hinnant's civil-to-days algorithm. Pure integer math, zero timezone distortion.
     */
    fun toEpochDay(date: CivilDate): Long {
        val y = date.year.toLong() - if (date.month <= 2) 1L else 0L
        val era = (if (y >= 0L) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val mp = if (date.month > 2) date.month - 3 else date.month + 9
        val doy = (153L * mp + 2L) / 5L + date.day - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    fun fromEpochDay(epochDay: Long): CivilDate {
        val z = epochDay + 719468L
        val era = (if (z >= 0L) z else z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = if (mp < 10L) mp + 3L else mp - 9L
        val year = y + if (m <= 2L) 1L else 0L
        return CivilDate(year.toInt(), m.toInt(), d.toInt())
    }

    fun addDays(dateStr: String, days: Int): String =
        fromEpochDay(toEpochDay(parse(dateStr)) + days.toLong()).toIsoString()

    /**
     * Inclusive end date: startDate counts as Day 1.
     * Example: startDate = 2026-12-23, durationDays = 40 -> endDate = 2027-01-31.
     */
    fun calculateInclusiveEndDate(startDate: String, durationDays: Int): String {
        require(durationDays >= 1) { "Duration must be at least 1 day" }
        return addDays(startDate, durationDays - 1)
    }

    fun inclusiveDaysBetween(startDate: String, endDate: String): Int {
        val diff = toEpochDay(parse(endDate)) - toEpochDay(parse(startDate))
        return (diff + 1L).toInt()
    }

    /**
     * Returns 0 = Sunday, 1 = Monday, ..., 6 = Saturday.
     * 1970-01-01 (epochDay 0) was a Thursday (4).
     */
    fun dayOfWeekSundayZero(date: CivilDate): Int {
        val raw = (toEpochDay(date) + 4L) % 7L
        return if (raw < 0L) (raw + 7L).toInt() else raw.toInt()
    }

    fun dayOfWeekSundayZero(dateStr: String): Int = dayOfWeekSundayZero(parse(dateStr))

    fun monthNameFull(month: Int): String = MONTH_NAMES_FULL[(month - 1).coerceIn(0, 11)]

    fun monthNameShort(month: Int): String = MONTH_NAMES_SHORT[(month - 1).coerceIn(0, 11)]

    fun dayNameShort(sundayZeroIndex: Int): String = DAY_NAMES_SHORT[sundayZeroIndex.mod(7)]

    fun formatDisplay(dateStr: String, dateFormat: String = "DD MMM YYYY"): String {
        val date = parseOrNull(dateStr) ?: return dateStr
        return when (dateFormat) {
            "YYYY-MM-DD" -> date.toIsoString()
            "DD/MM/YYYY" -> String.format(Locale.US, "%02d/%02d/%04d", date.day, date.month, date.year)
            "MM/DD/YYYY" -> String.format(Locale.US, "%02d/%02d/%04d", date.month, date.day, date.year)
            else -> String.format(Locale.US, "%02d %s %04d", date.day, monthNameShort(date.month), date.year)
        }
    }

    fun formatFullWithWeekday(dateStr: String): String {
        val date = parseOrNull(dateStr) ?: return dateStr
        val dow = DAY_NAMES_FULL[dayOfWeekSundayZero(date)]
        return "$dow, ${date.day} ${monthNameFull(date.month)} ${date.year}"
    }

    fun formatShortMonthDay(dateStr: String): String {
        val date = parseOrNull(dateStr) ?: return dateStr
        return "${date.day} ${monthNameShort(date.month)}"
    }

    fun yearMonthKey(dateStr: String): String = dateStr.take(7)

    fun yearKey(dateStr: String): String = dateStr.take(4)

    fun greetingForHour(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String =
        when (hourOfDay) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Welcome Back"
        }

    fun fromMillisToIsoDate(millis: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return CivilDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
        ).toIsoString()
    }

    fun fromUtcMillisToIsoDate(utcMillis: Long): String {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = utcMillis
        return CivilDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
        ).toIsoString()
    }

    fun toUtcMillis(dateStr: String): Long {
        val date = parse(dateStr)
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(date.year, date.month - 1, date.day, 0, 0, 0)
        return cal.timeInMillis
    }

    fun fromPickerDate(year: Int, zeroBasedMonth: Int, dayOfMonth: Int): String =
        CivilDate(year, zeroBasedMonth + 1, dayOfMonth).toIsoString()

    fun buildMonthGrid(year: Int, month: Int, weekStartsOnMonday: Boolean): List<String?> {
        val firstDay = CivilDate(year, month, 1)
        val firstDow = dayOfWeekSundayZero(firstDay)
        val offset = if (weekStartsOnMonday) (firstDow + 6) % 7 else firstDow
        val totalDays = daysInMonth(year, month)
        val cells = ArrayList<String?>(offset + totalDays)
        repeat(offset) { cells.add(null) }
        for (d in 1..totalDays) {
            cells.add(CivilDate(year, month, d).toIsoString())
        }
        while (cells.size % 7 != 0) cells.add(null)
        return cells
    }

    fun weekdayHeaders(weekStartsOnMonday: Boolean): List<String> =
        if (weekStartsOnMonday) {
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        } else {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        }
}
