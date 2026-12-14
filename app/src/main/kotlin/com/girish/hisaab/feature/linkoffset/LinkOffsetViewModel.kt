package com.girish.hisaab.feature.linkoffset

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.usecase.FindOffsetCandidatesUseCase
import com.girish.hisaab.domain.usecase.LinkOffsetUseCase
import com.girish.hisaab.domain.usecase.ObserveTxnDetailUseCase
import com.girish.hisaab.ui.util.toUiText
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** "Which payment is this for?" (SPEC FR-O4) */
@HiltViewModel(assistedFactory = LinkOffsetViewModel.Factory::class)
class LinkOffsetViewModel @AssistedInject constructor(
    @Assisted private val creditId: Long,
    private val observeDetail: ObserveTxnDetailUseCase,
    private val findCandidates: FindOffsetCandidatesUseCase,
    private val linkOffset: LinkOffsetUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LinkOffsetUiState())
    val uiState: StateFlow<LinkOffsetUiState> = _uiState.asStateFlow()

    private val _effects = Channel<LinkOffsetEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            val credit = observeDetail(creditId).first()?.item?.txn?.takeIf { it.isCredit }
            _uiState.value = LinkOffsetUiState(credit, credit?.let { findCandidates(it) }.orEmpty(), isLoading = false)
        }
    }

    fun onAction(action: LinkOffsetAction) {
        when (action) {
            is LinkOffsetAction.Pick -> link(action.debitId)
        }
    }

    private fun link(debitId: Long) = viewModelScope.launch {
        val effect = when (val result = linkOffset(creditId, debitId)) {
            is Outcome.Ok -> LinkOffsetEffect.Linked(needsNote = _uiState.value.credit?.needsNote == true)
            is Outcome.Err -> LinkOffsetEffect.Failed(result.error.toUiText())
        }
        _effects.send(effect)
    }

    @AssistedFactory
    interface Factory {
        fun create(creditId: Long): LinkOffsetViewModel
    }
}
