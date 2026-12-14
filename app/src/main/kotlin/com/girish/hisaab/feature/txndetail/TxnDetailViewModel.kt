package com.girish.hisaab.feature.txndetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.usecase.ChangeTypeUseCase
import com.girish.hisaab.domain.usecase.DeleteManualTxnUseCase
import com.girish.hisaab.domain.usecase.LinkOffsetUseCase
import com.girish.hisaab.domain.usecase.ObserveTxnDetailUseCase
import com.girish.hisaab.ui.util.asUiState
import com.girish.hisaab.ui.util.toUiText
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Everything about one transaction (SPEC FR-U5). */
@HiltViewModel(assistedFactory = TxnDetailViewModel.Factory::class)
class TxnDetailViewModel @AssistedInject constructor(
    @Assisted private val txnId: Long,
    observeDetail: ObserveTxnDetailUseCase,
    private val changeType: ChangeTypeUseCase,
    private val linkOffset: LinkOffsetUseCase,
    private val deleteManual: DeleteManualTxnUseCase,
) : ViewModel() {
    val uiState: StateFlow<TxnDetailUiState> = observeDetail(txnId)
        .map { if (it == null) TxnDetailUiState.Missing else TxnDetailUiState.Ready(it) }
        .asUiState(viewModelScope, TxnDetailUiState.Loading)

    private val _effects = Channel<TxnDetailEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    fun onAction(action: TxnDetailAction) {
        when (action) {
            is TxnDetailAction.SetDebitType -> run { changeType(txnId, action.type) }

            is TxnDetailAction.SetCreditType -> run { changeType(txnId, action.type) }

            TxnDetailAction.Unlink -> run { linkOffset(txnId, null) }

            TxnDetailAction.Delete -> run(closeAfter = true) { deleteManual(txnId) }

            // Opening another sheet is the route's job.
            TxnDetailAction.EditNote, TxnDetailAction.EditFields, TxnDetailAction.ChooseLink,
            is TxnDetailAction.OpenOther,
            -> Unit
        }
    }

    private fun run(closeAfter: Boolean = false, change: suspend () -> Outcome<Unit>) = viewModelScope.launch {
        when (val result = change()) {
            is Outcome.Err -> _effects.send(TxnDetailEffect.Message(result.error.toUiText()))
            is Outcome.Ok -> if (closeAfter) _effects.send(TxnDetailEffect.Close)
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(txnId: Long): TxnDetailViewModel
    }
}
