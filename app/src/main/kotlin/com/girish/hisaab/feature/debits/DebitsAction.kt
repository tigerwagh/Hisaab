package com.girish.hisaab.feature.debits

sealed interface DebitsAction {
    data class SetFilter(val filter: DebitsFilter) : DebitsAction

    data class Search(val query: String) : DebitsAction

    data object ToggleSearch : DebitsAction

    data object Add : DebitsAction

    data class OpenTxn(val txnId: Long) : DebitsAction
}
