package com.girish.hisaab.feature.txndetail

import com.girish.hisaab.domain.usecase.TxnDetail

sealed interface TxnDetailUiState {
    data object Loading : TxnDetailUiState

    data object Missing : TxnDetailUiState

    data class Ready(val detail: TxnDetail) : TxnDetailUiState
}
