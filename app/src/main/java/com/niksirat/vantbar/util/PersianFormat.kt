package com.niksirat.vantbar.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object PersianFormat {
    private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> sb.append(PERSIAN_DIGITS[ch - '0'])
                in '\u0660'..'\u0669' -> sb.append(PERSIAN_DIGITS[ch - '\u0660'])
                ',' -> sb.append('٬')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toLatinDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch - '۰')).toChar())
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch - '\u0660')).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parseLongDigits(input: String): Long {
        val cleaned = toLatinDigits(input).filter { it.isDigit() }
        return cleaned.toLongOrNull() ?: 0L
    }

    fun normalizePhone(phone: String): String {
        val cleaned = toLatinDigits(phone).filter { it.isDigit() || it == '+' }
        return when {
            cleaned.startsWith("+98") -> "0" + cleaned.removePrefix("+98")
            cleaned.startsWith("0098") -> "0" + cleaned.removePrefix("0098")
            cleaned.startsWith("98") && cleaned.length == 12 -> "0" + cleaned.removePrefix("98")
            else -> cleaned
        }
    }

    fun formatNumber(value: Long): String {
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = '٬'
        }
        val df = DecimalFormat("#,###", symbols)
        val formatted = df.format(value)
        return toPersianDigits(formatted)
    }

    fun formatToman(amount: Long): String {
        return if (amount < 0) {
            "−${formatNumber(-amount)} تومان"
        } else {
            "${formatNumber(amount)} تومان"
        }
    }

    fun formatCompactToman(amount: Long): String {
        val abs = kotlin.math.abs(amount)
        val prefix = if (amount < 0) "−" else ""
        return when {
            abs >= 1_000_000_000L -> {
                val v = abs / 1_000_000_000.0
                "$prefix${toPersianDigits(String.format(Locale.US, "%.1f", v))} م‌ت"
            }
            abs >= 1_000_000L -> {
                val v = abs / 1_000_000.0
                val str = if (abs % 1_000_000L == 0L) (abs / 1_000_000L).toString()
                else String.format(Locale.US, "%.1f", v)
                "$prefix${toPersianDigits(str)} م"
            }
            abs >= 1_000L -> {
                val v = abs / 1_000L
                "$prefix${toPersianDigits(v.toString())} ه"
            }
            else -> "$prefix${toPersianDigits(abs.toString())}"
        }
    }
}
