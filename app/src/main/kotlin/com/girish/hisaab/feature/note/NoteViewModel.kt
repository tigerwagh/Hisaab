package com.girish.hisaab.feature.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.usecase.ObserveNeedsNoteUseCase
import com.girish.hisaab.domain.usecase.ObserveSettingsUseCase
import com.girish.hisaab.domain.usecase.ObserveTxnDetailUseCase
import com.girish.hisaab.domain.usecase.SaveDetailsUseCase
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Writes one note and category, or with [oneByOne] walks through everything that needs them (SPEC FR-U2, FR-K2). */
@HiltViewModel(assistedFactory = NoteViewModel.Factory::class)
class NoteViewModel @AssistedInject constructor(
    @Assisted private val firstTxnId: Long,
    @Assisted private val oneByOne: Boolean,
    private val observeDetail: ObserveTxnDetailUseCase,
    private val observeNeedsNote: ObserveNeedsNoteUseCase,
    private val observeSettings: ObserveSettingsUseCase,
    private val saveDetails: SaveDetailsUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(NoteUiState())
    val uiState: StateFlow<NoteUiState> = _uiState.asStateFlow()

    private val _effects = Channel<NoteEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()
    private val seen = mutableSetOf<Long>()

    init {
        viewModelScope.launch {
            val txn = observeDetail(firstTxnId).first()?.item?.txn
            if (txn == null) _effects.send(NoteEffect.Close) else show(txn)
        }
    }

    fun onAction(action: NoteAction) {
        when (action) {
            is NoteAction.ChangeText -> _uiState.update { it.copy(text = action.text, error = null) }
            is NoteAction.PickCategory -> _uiState.update { it.copy(category = action.category, categoryError = null) }
            NoteAction.Save -> save()
            NoteAction.Skip -> viewModelScope.launch { showNext() }
        }
    }

    private fun save() = viewModelScope.launch {
        val state = _uiState.value
        val txn = state.txn ?: return@launch
        when (val result = saveDetails(txn.id, state.text, state.category)) {
            is Outcome.Err -> _uiState.update {
                if (result.error == DomainError.MISSING_CATEGORY) {
                    it.copy(categoryError = result.error.toUiText())
                } else {
                    it.copy(error = result.error.toUiText())
                }
            }

            is Outcome.Ok -> {
                _effects.send(NoteEffect.Saved)
                showNext()
            }
        }
    }

    private suspend fun showNext() {
        val next = if (oneByOne) remaining().firstOrNull() else null
        if (next == null) _effects.send(NoteEffect.Close) else show(next)
    }

    private suspend fun show(txn: Txn) {
        seen += txn.id
        val quickNotes = observeSettings().first().quickNotes
        val hasNext = oneByOne && remaining().isNotEmpty()
        _uiState.value = NoteUiState(txn, txn.note.orEmpty(), txn.category, quickNotes, hasNext)
    }

    private suspend fun remaining(): List<Txn> = observeNeedsNote().first().txns.filter { it.id !in seen }

    @AssistedFactory
    interface Factory {
        fun create(firstTxnId: Long, oneByOne: Boolean): NoteViewModel
    }
}
