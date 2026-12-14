package com.girish.hisaab.domain.sms.hdfc

import com.girish.hisaab.domain.sms.SmsDate
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalTime

/** Reads the date styles HDFC uses: 12/12/26, 12-12-2026, 12-DEC-26 and 2026-12-12:14:22:10. */
internal object HdfcDates {
    private const val CENTURY = 2000
    private const val DATE_PARTS = 3
    private const val TIME = """(?:[ :T]+(?:at )?(\d{1,2}):(\d{2})(?::(\d{2}))?)?"""
    private val ISO = rx("""\b(\d{4})-(\d{2})-(\d{2})$TIME""")
    private val DAY_FIRST = rx("""\b(\d{1,2})[/-](\d{1,2}|[a-z]{3})[/-](\d{4}|\d{2})\b$TIME""")
    private val MONTHS =
        listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")

    fun find(text: String): SmsDate? = try {
        ISO.find(text)?.groupValues?.drop(1)?.let { dateOf(it[0], it[1], it[2], it.drop(DATE_PARTS)) }
            ?: DAY_FIRST.find(text)?.groupValues?.drop(1)?.let { dateOf(it[2], it[1], it[0], it.drop(DATE_PARTS)) }
    } catch (@Suppress("SwallowedException") e: DateTimeException) {
        null // "99/99/26" isn't a date: fall back to the SMS time (SPEC FR-P6)
    }

    private fun dateOf(year: String, month: String, day: String, time: List<String>): SmsDate? {
        val monthNumber = month.toIntOrNull() ?: (MONTHS.indexOf(month.lowercase()) + 1)
        val fullYear = year.toInt().let { if (it < CENTURY) it + CENTURY else it }
        val date = LocalDate.of(fullYear, monthNumber, day.toInt())
        val hasTime = time[0].isNotEmpty()
        val clock = if (hasTime) {
            LocalTime.of(time[0].toInt(), time[1].toInt(), time[2].ifEmpty { "0" }.toInt())
        } else {
            LocalTime.NOON
        }
        return SmsDate(date.atTime(clock), hasTime)
    }
}
