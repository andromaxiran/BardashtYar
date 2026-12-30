package com.example.util

import java.util.Calendar

object ShamsiDateUtils {

    private val persianMonths = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    private val persianWeekDays = listOf(
        "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه", "شنبه"
    )

    data class ShamsiDate(val year: Int, val month: Int, val day: Int) {
        fun toIsoString(): String = "%04d/%02d/%02d".format(year, month, day)
        fun toPersianString(): String = toPersianDigits(toIsoString())
        fun toLongText(): String =
            "${toPersianDigits(day.toString())} ${monthName(month)} ${toPersianDigits(year.toString())}"
    }

    fun monthName(month: Int): String =
        persianMonths.getOrElse(month - 1) { "" }

    fun isShamsiLeapYear(year: Int): Boolean {
        val mod = ((year + 38) * 31) % 128
        return mod < 31
    }

    fun daysInShamsiMonth(year: Int, month: Int): Int = when (month) {
        in 1..6 -> 31
        in 7..11 -> 30
        12 -> if (isShamsiLeapYear(year)) 30 else 29
        else -> 30
    }

    fun gregorianToShamsi(gYear: Int, gMonth: Int, gDay: Int): ShamsiDate {
        val gDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        var gy = gYear
        var gm = gMonth
        var gd = gDay
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gDaysInMonth[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return ShamsiDate(jy, jm, jd)
    }

    fun todayShamsi(): ShamsiDate {
        val cal = Calendar.getInstance()
        return gregorianToShamsi(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun todayShamsiIso(): String = todayShamsi().toIsoString()

    fun todayShamsiFullLabel(): String {
        val cal = Calendar.getInstance()
        val weekDay = persianWeekDays[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
        val shamsi = todayShamsi()
        return "$weekDay، ${shamsi.toLongText()}"
    }

    fun nowTimeFormatted(): String {
        val cal = Calendar.getInstance()
        return "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    fun nowTimestampShamsi(): String = "${todayShamsiIso()} - ${nowTimeFormatted()}"

    fun parseShamsi(raw: String): ShamsiDate? {
        val normalized = toEnglishDigits(raw).trim().replace("-", "/")
        val parts = normalized.split("/")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y !in 1300..1500 || m !in 1..12 || d !in 1..31) return null
        return ShamsiDate(y, m, d)
    }

    fun normalizeShamsiForCompare(raw: String): String {
        val parsed = parseShamsi(raw)
        return parsed?.toIsoString() ?: toEnglishDigits(raw).trim()
    }

    fun toPersianDigits(input: String): String {
        val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> sb.append(persianDigits[ch - '0'])
                in '٠'..'٩' -> sb.append(persianDigits[ch - '٠'])
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch - '۰')).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch - '٠')).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatNumber(value: Double, usePersianDigits: Boolean = true): String {
        val formatted = if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            "%.2f".format(java.util.Locale.US, value)
        }
        return if (usePersianDigits) toPersianDigits(formatted) else formatted
    }
}
