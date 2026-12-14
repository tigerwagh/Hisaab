package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.model.total
import com.girish.hisaab.domain.util.daysLeftInMonth
import com.girish.hisaab.domain.util.endOfMonth
import java.time.LocalDate

/**
 * Projects when month-to-date spending will cross the monthly limit.
 * @see "SPEC FR-F2, FR-F3"
 */
object PaceForecaster {
    /**
     * @param dailyTotals countable spend of each of the last 14 finished days, zeros included
     */
    fun forecast(dailyTotals: List<Money>, monthToDate: Money, limit: Money, today: LocalDate): PaceForecast {
        if (monthToDate >= limit) return PaceForecast.AlreadyCrossed
        val pace = dailyPace(dailyTotals)
        if (!pace.isPositive) return PaceForecast.OnTrack(projected = monthToDate)

        val remaining = (limit - monthToDate).paise
        val daysToCross = (remaining + pace.paise - 1) / pace.paise
        val crossDate = today.plusDays(daysToCross)
        return if (crossDate <= endOfMonth(today)) {
            PaceForecast.WillCross(crossDate, pace)
        } else {
            PaceForecast.OnTrack(projected = monthToDate + pace * daysLeftInMonth(today))
        }
    }

    /** The average day, leaving out the single biggest one so a rent day doesn't distort it. */
    private fun dailyPace(dailyTotals: List<Money>): Money {
        val days = dailyTotals.sortedDescending().drop(1)
        return if (days.isEmpty()) Money.ZERO else Money(days.total().paise / days.size)
    }
}
