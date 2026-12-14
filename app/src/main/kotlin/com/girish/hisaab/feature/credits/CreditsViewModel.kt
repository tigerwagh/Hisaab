package com.girish.hisaab.feature.credits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.usecase.ObserveTxnListUseCase
import com.girish.hisaab.ui.components.groupByDay
import com.girish.hisaab.ui.util.asUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CreditsViewModel @Inject constructor(observeList: ObserveTxnListUseCase, clock: AppClock) : ViewModel() {
    private val filter = MutableStateFlow(CreditsFilter.ALL)
    private val query = MutableStateFlow<String?>(null)
    private val found = query.flatMapLatest { observeList(Direction.CREDIT, it.orEmpty()) }

    val uiState: StateFlow<CreditsUiState> = combine(found, filter, query) { items, chosen, text ->
        CreditsUiState(
            days = items.filter { chosen.accepts(it.txn) }.groupByDay(Direction.CREDIT, clock.zone()),
            filter = chosen,
            query = text,
            needsNote = items.count { it.txn.needsNote },
            isLoading = false,
        )
    }.asUiState(viewModelScope, CreditsUiState())

    fun onAction(action: CreditsAction) {
        when (action) {
            is CreditsAction.SetFilter -> filter.value = action.filter

            is CreditsAction.Search -> query.value = action.query

            CreditsAction.ToggleSearch -> query.update { if (it == null) "" else null }

            // Opening another screen is the route's job.
            CreditsAction.Add, is CreditsAction.OpenTxn -> Unit
        }
    }
}
