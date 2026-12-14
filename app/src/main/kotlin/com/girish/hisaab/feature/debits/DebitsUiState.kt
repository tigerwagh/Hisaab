package com.girish.hisaab.feature.debits

import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.ui.components.TxnDay

data class DebitsUiState(
    val days: List<TxnDay> = emptyList(),
    val filter: DebitsFilter = DebitsFilter.ALL,
    /** Null while the search box is closed. */
    val query: String? = null,
    val needsNote: Int = 0,
    val isLoading: Boolean = true,
) {
    val isFiltered: Boolean get() = filter != DebitsFilter.ALL || !query.isNullOrBlank()
}

/** The filter chips above the list (SPEC FR-U3). */
enum class DebitsFilter(val channel: Channel? = null) {
    ALL,
    NEEDS_NOTE,
    UPI(Channel.UPI),
    DEBIT_CARD(Channel.DEBIT_CARD),
    CREDIT_CARD(Channel.CREDIT_CARD),
    ATM(Channel.ATM),
    ;

    fun accepts(txn: Txn): Boolean = when (this) {
        ALL -> true
        NEEDS_NOTE -> txn.needsNote
        else -> txn.channel == channel
    }
}
