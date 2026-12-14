package com.girish.hisaab.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.hisaab.core.health.HealthChecker
import com.girish.hisaab.core.health.HealthStatus
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.time.days
import com.girish.hisaab.domain.usecase.ObserveLimitUsageUseCase
import com.girish.hisaab.domain.usecase.ObserveNeedsNoteUseCase
import com.girish.hisaab.domain.usecase.ObservePaceUseCase
import com.girish.hisaab.domain.usecase.ObserveRecentTxnsUseCase
import com.girish.hisaab.ui.util.asUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    limitUsage: ObserveLimitUsageUseCase,
    pace: ObservePaceUseCase,
    needsNote: ObserveNeedsNoteUseCase,
    recent: ObserveRecentTxnsUseCase,
    clock: AppClock,
    private val health: HealthChecker,
) : ViewModel() {
    private val isBlocked = MutableStateFlow(false)

    private val content = combine(
        clock.days(),
        limitUsage(),
        pace(),
        needsNote(),
        recent(RECENT_COUNT),
    ) { today, usage, forecast, open, latest ->
        HomeUiState(today, usage, forecast, open.count, latest, isLoading = false)
    }

    val uiState: StateFlow<HomeUiState> =
        combine(content, isBlocked) { state, blocked ->
            state.copy(isCaptureBlocked = blocked)
        }.asUiState(viewModelScope, HomeUiState())

    fun onAction(action: HomeAction) {
        if (action == HomeAction.CheckHealth) checkHealth()
    }

    private fun checkHealth() = viewModelScope.launch {
        isBlocked.value = health.check().any { it.status == HealthStatus.PROBLEM }
    }

    private companion object {
        const val RECENT_COUNT = 5
    }
}
