package com.girish.hisaab.feature.needsnote

import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.Txn

data class NeedsNoteUiState(
    val txns: List<Txn> = emptyList(),
    val unreadable: List<RawSms> = emptyList(),
    val isLoading: Boolean = true,
) {
    val isEmpty: Boolean get() = !isLoading && txns.isEmpty() && unreadable.isEmpty()
}
