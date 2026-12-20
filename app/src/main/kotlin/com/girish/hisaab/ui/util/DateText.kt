package com.girish.hisaab.ui.util

import android.content.Context
import com.girish.hisaab.R
import com.girish.hisaab.core.util.SystemClock
import com.girish.hisaab.domain.time.today
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private fun formatter(pattern: String) = DateTimeFormatter.ofPattern(pattern, Locale.getDefault())

/** 22 Dec */
fun shortDate(date: LocalDate): String = date.format(formatter("d MMM"))

fun shortDate(instant: Instant): String = shortDate(instant.atZone(SystemClock.zone()).toLocalDate())

/** 12 Dec 2026 */
fun fullDate(date: LocalDate): String = date.format(formatter("d MMM yyyy"))

/** December */
fun monthName(date: LocalDate): String = date.format(formatter("LLLL"))

/** December 2026 */
fun monthAndYear(date: LocalDate): String = date.format(formatter("LLLL yyyy"))

/** 14:22 or 2:22 pm, following the phone's language */
fun timeText(time: LocalTime): String = time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

/** Today · Yesterday · Tue, 8 Dec */
fun Context.dayText(date: LocalDate, today: LocalDate = SystemClock.today()): String = when (date) {
    today -> getString(R.string.today)
    today.minusDays(1) -> getString(R.string.yesterday)
    else -> date.format(formatter(if (date.year == today.year) "EEE, d MMM" else "EEE, d MMM yyyy"))
}

/** Today 14:22 */
fun Context.dateTimeText(instant: Instant): String {
    val local = instant.atZone(SystemClock.zone())
    return "${dayText(local.toLocalDate())} ${timeText(local.toLocalTime())}"
}
