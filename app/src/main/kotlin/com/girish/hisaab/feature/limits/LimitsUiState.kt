package com.girish.hisaab.feature.limits

import com.girish.hisaab.domain.model.LimitUsage
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.ui.util.UiText

data class LimitsUiState(
    val usage: List<LimitUsage> = emptyList(),
    val pace: PaceForecast? = null,
    val editor: LimitEditor? = null,
) {
    val edited: LimitUsage? get() = usage.find { it.setting.period == editor?.period }
}

/** The open edit sheet. */
data class LimitEditor(val period: PeriodType, val amount: String = "", val error: UiText? = null)
