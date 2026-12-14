package com.girish.hisaab.feature.limits

import com.girish.hisaab.domain.model.PeriodType

sealed interface LimitsAction {
    data class Edit(val period: PeriodType) : LimitsAction

    data class ChangeAmount(val text: String) : LimitsAction

    data object Save : LimitsAction

    /** Back to automatic, or open. Also turns a limit on again. */
    data object Clear : LimitsAction

    data object TurnOff : LimitsAction

    data object CloseEditor : LimitsAction
}
