package com.girish.hisaab.feature.credits

import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.ui.components.TxnDay

data class CreditsUiState(
    val days: List<TxnDay> = emptyList(),
    val filter: CreditsFilter = CreditsFilter.ALL,
    /** Null while the search box is closed. */
    val query: String? = null,
    val needsNote: Int = 0,
    val isLoading: Boolean = true,
) {
    val isFiltered: Boolean get() = filter != CreditsFilter.ALL || !query.isNullOrBlank()
}

/** The filter chips above the list (SPEC FR-U4). */
enum class CreditsFilter(val type: CreditType? = null) {
    ALL,
    NEEDS_NOTE,
    INCOME(CreditType.INCOME),
    REFUND(CreditType.REFUND),
    MONEY_BACK(CreditType.MONEY_BACK),
    REVERSAL(CreditType.REVERSAL),
    ;

    fun accepts(txn: Txn): Boolean = when (this) {
        ALL -> true
        NEEDS_NOTE -> txn.needsNote
        else -> txn.creditType == type
    }
}
