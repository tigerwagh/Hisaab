package com.girish.hisaab.domain.util

import com.girish.hisaab.domain.model.DateSpan
import com.girish.hisaab.domain.model.InsightsRange
import com.girish.hisaab.domain.model.Period
import com.girish.hisaab.domain.model.PeriodType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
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
    val next = first.plusPeriods(type, 1)
    return Period(type, first, first.atStartOfDay(zone).toInstant(), next.atStartOfDay(zone).toInstant())
}

/** 12 Dec → 31 Dec */
fun endOfMonth(day: LocalDate): LocalDate = day.with(TemporalAdjusters.lastDayOfMonth())

/** 12 Dec → 19 (today not included) */
fun daysLeftInMonth(day: LocalDate): Int = endOfMonth(day).dayOfMonth - day.dayOfMonth

/** WEEK, 3 → three weeks later. Negative goes back. */
private fun LocalDate.plusPeriods(type: PeriodType, count: Long): LocalDate = when (type) {
    PeriodType.DAY -> plusDays(count)
    PeriodType.WEEK -> plusWeeks(count)
    PeriodType.MONTH -> plusMonths(count)
}

/** The days and moments a range covers. A custom range includes both its first and last day whole. */
fun spanOf(range: InsightsRange, zone: ZoneId): DateSpan = when (range) {
    is InsightsRange.Calendar -> {
        val period = periodOf(range.day, range.type, zone)
        DateSpan(period.firstDay, period.firstDay.plusPeriods(range.type, 1).minusDays(1), period.start, period.end)
    }

    is InsightsRange.Custom -> {
        val first = minOf(range.from, range.to)
        val last = maxOf(range.from, range.to)
        DateSpan(first, last, first.atStartOfDay(zone).toInstant(), last.plusDays(1).atStartOfDay(zone).toInstant())
    }
}

/** This week, -1 → last week. A custom range of 10 days moves by 10 days. */
fun InsightsRange.shift(steps: Long): InsightsRange = when (this) {
    is InsightsRange.Calendar -> copy(day = day.plusPeriods(type, steps))

    is InsightsRange.Custom -> {
        val days = (ChronoUnit.DAYS.between(minOf(from, to), maxOf(from, to)) + 1) * steps
        InsightsRange.Custom(from.plusDays(days), to.plusDays(days))
    }
}
