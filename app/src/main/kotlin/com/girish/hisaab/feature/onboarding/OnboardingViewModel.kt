package com.girish.hisaab.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.hisaab.R
import com.girish.hisaab.core.health.HealthChecker
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.LimitSettings
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.usecase.ImportHistoryUseCase
import com.girish.hisaab.domain.usecase.LimitEdit
import com.girish.hisaab.domain.usecase.SaveLimitsUseCase
import com.girish.hisaab.domain.usecase.UpdateSettingsUseCase
import com.girish.hisaab.domain.util.parsePlainAmount
import com.girish.hisaab.ui.util.UiText
import com.girish.hisaab.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** First-run setup (SPEC FR-U9, flow F1). Every step can be skipped and finished later in Settings. */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val health: HealthChecker,
    private val importHistory: ImportHistoryUseCase,
    private val saveLimits: SaveLimitsUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    private val clock: AppClock,
    private val saved: SavedStateHandle,
) : ViewModel() {
    /** Android may close the app while I'm in its settings, so setup continues at the same step. */
    private val _uiState = MutableStateFlow(OnboardingUiState(OnboardingStep.entries[saved[STEP] ?: 0]))
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onAction(action: OnboardingAction) {
        when (action) {
            OnboardingAction.Next -> next()

            OnboardingAction.Back -> move(-1)

            OnboardingAction.Refresh -> refresh()

            OnboardingAction.Import -> import()

            is OnboardingAction.ChangeLimit -> changeLimit(action.period, action.text)

            is OnboardingAction.ChangeQuickNote -> _uiState.update { state ->
                state.copy(quickNotes = state.quickNotes.toMutableList().also { it[action.index] = action.text })
            }

            // Android's own screens are opened by the route.
            is OnboardingAction.Allow, OnboardingAction.OpenAppInfo -> Unit
        }
    }

    private fun refresh() = viewModelScope.launch {
        val items = health.check()
        _uiState.update { it.copy(health = items) }
    }

    private fun move(by: Int) = _uiState.update {
        val index = (it.step.ordinal + by).coerceIn(OnboardingStep.entries.indices)
        saved[STEP] = index
        it.copy(step = OnboardingStep.entries[index], error = null)
    }

    private fun next() {
        val state = _uiState.value
        when (state.step) {
            OnboardingStep.LIMITS ->
                if (hasInvalidLimit(state)) showError(DomainError.INVALID_AMOUNT) else move(1)

            OnboardingStep.QUICK_NOTES -> finish()

            else -> move(1)
        }
    }

    private fun hasInvalidLimit(state: OnboardingUiState) =
        state.limitTexts.values.any { it.isNotBlank() && parsePlainAmount(it)?.isPositive != true }

    private fun import() = viewModelScope.launch {
        if (_uiState.value.isImporting) return@launch
        _uiState.update { it.copy(isImporting = true, error = null) }
        val result = importHistory()
        _uiState.update { state ->
            when (result) {
                is Outcome.Ok -> state.copy(
                    isImporting = false,
                    importResult = UiText(R.string.message_imported, result.value.imported, result.value.unreadable),
                )

                is Outcome.Err -> state.copy(isImporting = false, error = result.error.toUiText())
            }
        }
        refresh()
    }

    private fun changeLimit(period: PeriodType, text: String) = _uiState.update { state ->
        val texts = state.limitTexts + (period to text)
        val derived = editsFrom(texts).fold(LimitSettings()) { settings, edit -> edit.applyTo(settings) }
        state.copy(limitTexts = texts, derivedLimits = derived, error = null)
    }

    private fun editsFrom(texts: Map<PeriodType, String>): List<LimitEdit> = texts.mapNotNull { (period, text) ->
        parsePlainAmount(text)?.takeIf { it.isPositive }?.let { LimitEdit.SetAmount(period, it) }
    }

    private fun finish() = viewModelScope.launch {
        val state = _uiState.value
        val saved = saveLimits(editsFrom(state.limitTexts), silent = true)
        if (saved is Outcome.Err) return@launch showError(saved.error)
        val result = updateSettings { settings ->
            settings.copy(
                onboardingDone = true,
                quickNotes = state.quickNotes.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                // Catching up with the inbox starts here, even when the import was skipped.
                historyImportedAt = settings.historyImportedAt ?: clock.now(),
            )
        }
        if (result is Outcome.Err) showError(result.error)
    }

    private fun showError(error: DomainError) = _uiState.update { it.copy(error = error.toUiText()) }

    private companion object {
        const val STEP = "step"
    }
}
