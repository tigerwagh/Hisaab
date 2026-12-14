package com.girish.hisaab.domain.model

import java.time.LocalDate

/** Where this month's spending is heading (SPEC FR-F3). */
sealed interface PaceForecast {
    data object AlreadyCrossed : PaceForecast

    data class WillCross(val crossDate: LocalDate, val dailyPace: Money) : PaceForecast

    data class OnTrack(val projected: Money) : PaceForecast
}
