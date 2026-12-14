package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.constants.PaceConstants
import com.girish.hisaab.domain.model.PaceForecast
import java.time.LocalDate
import java.time.YearMonth

/** Keeps pace notifications rare. @see "SPEC FR-F5" */
object PacePolicy {
    data class LastAlert(val firedOn: LocalDate, val forecastDate: LocalDate)

    fun shouldNotify(forecast: PaceForecast, today: LocalDate, last: LastAlert?): Boolean {
        if (forecast !is PaceForecast.WillCross || today.dayOfMonth < PaceConstants.MIN_DAY_OF_MONTH) return false
        if (last == null) return true
        val isNews = YearMonth.from(last.firedOn) != YearMonth.from(today) ||
            forecast.crossDate <= last.forecastDate.minusDays(PaceConstants.EARLIER_BY_DAYS)
        return isNews && today >= last.firedOn.plusDays(PaceConstants.MIN_DAYS_BETWEEN_ALERTS)
    }
}
