package com.girish.hisaab.feature.home

import com.girish.hisaab.domain.model.LimitUsage
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.model.TxnWithLinks
import java.time.LocalDate

data class HomeUiState(
    val today: LocalDate = LocalDate.MIN,
    val usage: List<LimitUsage> = emptyList(),
    val pace: PaceForecast? = null,
    val needsNote: Int = 0,
    val recent: List<TxnWithLinks> = emptyList(),
    val isCaptureBlocked: Boolean = false,
    val isLoading: Boolean = true,
) {
    /** The monthly limit, else the longest limit that is set, else this month's spending (SPEC FR-U1). */
    val hero: LimitUsage?
        get() = usage.filter { it.limit != null }.maxByOrNull { it.setting.period }
            ?: usage.find { it.setting.period == PeriodType.MONTH }

    fun usageOf(period: PeriodType): LimitUsage? = usage.find { it.setting.period == period }
}
