package com.example.util

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure offline Persian (Jalali / Shamsi) calendar implementation.
 * Uses exact Julian Day Number conversions for accurate Gregorian <-> Jalali mapping.
 */
data class JalaliDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<JalaliDate> {

    val dayKey: String
        get() = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    val monthKey: String
        get() = String.format(Locale.US, "%04d-%02d", year, month)

    override fun compareTo(other: JalaliDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun formatShort(): String =
        PersianFormat.toPersianDigits(
            String.format(Locale.US, "%04d/%02d/%02d", year, month, day)
        )

    fun formatDayMonth(): String =
        "${PersianFormat.toPersianDigits(day.toString())} ${JalaliCalendar.monthName(month)}"

    fun formatMonthYear(): String =
        "${JalaliCalendar.monthName(month)} ${PersianFormat.toPersianDigits(year.toString())}"

    fun formatFullWithWeekday(): String {
        val weekday = JalaliCalendar.weekdayName(this)
        return "$weekday ${PersianFormat.toPersianDigits(day.toString())} ${JalaliCalendar.monthName(month)} ${PersianFormat.toPersianDigits(year.toString())}"
    }
}

object JalaliCalendar {

    private val MONTH_NAMES = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    // Indexed by Calendar.DAY_OF_WEEK (1 = Sunday .. 7 = Saturday)
    private val WEEKDAY_NAMES = mapOf(
        Calendar.SATURDAY to "شنبه",
        Calendar.SUNDAY to "یک‌شنبه",
        Calendar.MONDAY to "دوشنبه",
        Calendar.TUESDAY to "سه‌شنبه",
        Calendar.WEDNESDAY to "چهارشنبه",
        Calendar.THURSDAY to "پنج‌شنبه",
        Calendar.FRIDAY to "جمعه"
    )

    private val SHORT_WEEKDAY_NAMES = mapOf(
        Calendar.SATURDAY to "ش",
        Calendar.SUNDAY to "ی",
        Calendar.MONDAY to "د",
        Calendar.TUESDAY to "س",
        Calendar.WEDNESDAY to "چ",
        Calendar.THURSDAY to "پ",
        Calendar.FRIDAY to "ج"
    )

    fun monthName(month: Int): String =
        MONTH_NAMES.getOrElse(month - 1) { "" }

    fun isLeapJalaliYear(year: Int): Boolean {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
        )
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (year < jm) break
            jp = jm
        }
        var n = year - jp
        if (jump - n < 6) {
            n = n - jump + ((jump + 4) / 33) * 33
        }
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4
        return leap == 0
    }

    fun daysInJalaliMonth(year: Int, month: Int): Int = when {
        month in 1..6 -> 31
        month in 7..11 -> 30
        month == 12 -> if (isLeapJalaliYear(year)) 30 else 29
        else -> 30
    }

    /**
     * Converts Gregorian date (year, month 1..12, day 1..31) to Julian Day Number.
     */
    fun gregorianToJdn(gy: Int, gm: Int, gd: Int): Int {
        val d = ((gy + (gm - 8) / 6 + 100100) * 1461) / 4 +
            (153 * ((gm + 9) % 12) + 2) / 5 + gd - 34840408
        return d - ((gy + 100100 + (gm - 8) / 6) / 100) * 3 / 4 + 752
    }

    /**
     * Converts Julian Day Number to Gregorian Triple(year, month 1..12, day 1..31).
     */
    fun jdnToGregorian(jdn: Int): Triple<Int, Int, Int> {
        var j = 4 * jdn + 139361631
        j += (((4 * jdn + 183187720) / 146097) * 3) / 4 * 4 - 3908
        val i = (j % 1461) / 4 * 5 + 308
        val gd = (i % 153) / 5 + 1
        val gm = (i / 153) % 12 + 1
        val gy = j / 1461 - 100100 + (8 - gm) / 6
        return Triple(gy, gm, gd)
    }

    private fun jalCal(jy: Int): Pair<Int, Int> {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
        )
        val gy = jy + 621
        var leapJ = -14
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += (jump / 33) * 8 + (jump % 33) / 4
            jp = jm
        }
        val n = jy - jp
        leapJ += (n / 33) * 8 + ((n % 33) + 3) / 4
        if (jump % 33 == 4 && jump - n == 4) {
            leapJ += 1
        }
        val leapG = gy / 4 - ((gy / 100 + 1) * 3) / 4 - 150
        val march = 20 + leapJ - leapG
        return Pair(gy, march)
    }

    fun jalaliToJdn(jy: Int, jm: Int, jd: Int): Int {
        val (gy, march) = jalCal(jy)
        return gregorianToJdn(gy, 3, march) + (jm - 1) * 31 - (jm / 7) * (jm - 7) + jd - 1
    }

    fun jdnToJalali(jdn: Int): JalaliDate {
        val (gy, _, _) = jdnToGregorian(jdn)
        var jy = gy - 621
        val (_, march) = jalCal(jy)
        val jdn1f = gregorianToJdn(gy, 3, march)
        var k = jdn - jdn1f
        return if (k >= 0) {
            if (k <= 185) {
                val jm = 1 + k / 31
                val jd = k % 31 + 1
                JalaliDate(jy, jm, jd)
            } else {
                k -= 186
                val jm = 7 + k / 30
                val jd = k % 30 + 1
                JalaliDate(jy, jm, jd)
            }
        } else {
            jy -= 1
            k += 179
            if (isLeapJalaliYear(jy)) k += 1
            val jm = 7 + k / 30
            val jd = k % 30 + 1
            JalaliDate(jy, jm, jd)
        }
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate =
        jdnToJalali(gregorianToJdn(gy, gm, gd))

    fun jalaliToGregorian(date: JalaliDate): Triple<Int, Int, Int> =
        jdnToGregorian(jalaliToJdn(date.year, date.month, date.day))

    fun today(timeZone: TimeZone = TimeZone.getDefault()): JalaliDate =
        fromEpochMillis(System.currentTimeMillis(), timeZone)

    fun fromEpochMillis(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): JalaliDate {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun toEpochMillis(
        date: JalaliDate,
        hour: Int = 9,
        minute: Int = 0,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val (gy, gm, gd) = jalaliToGregorian(date)
        return Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, gy)
            set(Calendar.MONTH, gm - 1)
            set(Calendar.DAY_OF_MONTH, gd)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun addDays(date: JalaliDate, days: Int): JalaliDate {
        val jdn = jalaliToJdn(date.year, date.month, date.day)
        return jdnToJalali(jdn + days)
    }

    fun parseDayKey(dayKey: String): JalaliDate? {
        val parts = dayKey.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return JalaliDate(y, m, d)
    }

    fun weekdayName(date: JalaliDate): String {
        val (gy, gm, gd) = jalaliToGregorian(date)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, gy)
            set(Calendar.MONTH, gm - 1)
            set(Calendar.DAY_OF_MONTH, gd)
        }
        return WEEKDAY_NAMES[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
    }

    fun shortWeekdayName(date: JalaliDate): String {
        val (gy, gm, gd) = jalaliToGregorian(date)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, gy)
            set(Calendar.MONTH, gm - 1)
            set(Calendar.DAY_OF_MONTH, gd)
        }
        return SHORT_WEEKDAY_NAMES[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
    }

    fun formatTime(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        return PersianFormat.toPersianDigits(String.format(Locale.US, "%02d:%02d", h, m))
    }

    fun getHourMinute(millis: Long): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return Pair(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }
}
