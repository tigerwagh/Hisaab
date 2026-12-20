package com.girish.hisaab.feature.insights

import com.girish.hisaab.domain.model.PeriodType
import java.time.LocalDate
import java.time.YearMonth

sealed interface InsightsAction {
    /** Day, week or month, starting from today. */
    data class PickPeriod(val type: PeriodType) : InsightsAction

    /** A month chosen from the month list (SPEC FR-I6). */
    data class PickMonth(val month: YearMonth) : InsightsAction

    data class PickDates(val from: LocalDate, val to: LocalDate) : InsightsAction

    data object Earlier : InsightsAction

    data object Later : InsightsAction

    /** A slice or a row was tapped: shows only that category, or everything again when tapped twice. */
    data class PickCategory(val index: Int) : InsightsAction

    data object ShowAll : InsightsAction

    data class OpenTxn(val txnId: Long) : InsightsAction
}
