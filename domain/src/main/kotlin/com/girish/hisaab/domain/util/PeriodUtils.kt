package com.girish.hisaab.domain.util

import com.girish.hisaab.domain.model.Period
import com.girish.hisaab.domain.model.PeriodType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** The period around a moment: Wed 9 Dec 2026 as WEEK → Mon 7 Dec 00:00 up to Mon 14 Dec 00:00 */
fun periodOf(instant: Instant, type: PeriodType, zone: ZoneId): Period =
    periodOf(instant.atZone(zone).toLocalDate(), type, zone)

/** Same as above for a date. The only code that knows weeks start on Monday (CODING-STANDARDS §8). */
fun periodOf(day: LocalDate, type: PeriodType, zone: ZoneId): Period {
    val first = when (type) {
        PeriodType.DAY -> day
        PeriodType.WEEK -> day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        PeriodType.MONTH -> day.withDayOfMonth(1)
    }
    val next = when (type) {
        PeriodType.DAY -> first.plusDays(1)
        PeriodType.WEEK -> first.plusWeeks(1)
        PeriodType.MONTH -> first.plusMonths(1)
    }
    return Period(type, first, first.atStartOfDay(zone).toInstant(), next.atStartOfDay(zone).toInstant())
}

/** 12 Dec → 31 Dec */
fun endOfMonth(day: LocalDate): LocalDate = day.with(TemporalAdjusters.lastDayOfMonth())

/** 12 Dec → 19 (today not included) */
fun daysLeftInMonth(day: LocalDate): Int = endOfMonth(day).dayOfMonth - day.dayOfMonth
