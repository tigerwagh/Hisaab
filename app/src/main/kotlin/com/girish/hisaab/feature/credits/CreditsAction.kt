package com.girish.hisaab.feature.credits

sealed interface CreditsAction {
    data class SetFilter(val filter: CreditsFilter) : CreditsAction

    data class Search(val query: String) : CreditsAction

    data object ToggleSearch : CreditsAction

    data object Add : CreditsAction

    data class OpenTxn(val txnId: Long) : CreditsAction
}
