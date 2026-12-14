package com.girish.hisaab.feature.needsnote

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.hisaab.domain.usecase.ObserveNeedsNoteUseCase
import com.girish.hisaab.ui.util.asUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

@HiltViewModel
class NeedsNoteViewModel @Inject constructor(needsNote: ObserveNeedsNoteUseCase) : ViewModel() {
    val uiState: StateFlow<NeedsNoteUiState> = needsNote()
        .map { NeedsNoteUiState(it.txns, it.unreadable, isLoading = false) }
        .asUiState(viewModelScope, NeedsNoteUiState())
}
