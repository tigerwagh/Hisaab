package com.girish.hisaab.feature.limits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.LimitMode
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.usecase.LimitEdit
import com.girish.hisaab.domain.usecase.ObserveLimitUsageUseCase
import com.girish.hisaab.domain.usecase.ObservePaceUseCase
import com.girish.hisaab.domain.usecase.SaveLimitsUseCase
import com.girish.hisaab.domain.util.parsePlainAmount
import com.girish.hisaab.domain.util.toPlainString
import com.girish.hisaab.ui.util.asUiState
import com.girish.hisaab.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LimitsViewModel @Inject constructor(
    limitUsage: ObserveLimitUsageUseCase,
    pace: ObservePaceUseCase,
    private val saveLimits: SaveLimitsUseCase,
) : ViewModel() {
    private val editor = MutableStateFlow<LimitEditor?>(null)

    val uiState: StateFlow<LimitsUiState> = combine(
        limitUsage(),
        pace(),
        editor,
        ::LimitsUiState,
    ).asUiState(viewModelScope, LimitsUiState())

    fun onAction(action: LimitsAction) {
        when (action) {
            is LimitsAction.Edit -> open(action.period)
            is LimitsAction.ChangeAmount -> editor.update { it?.copy(amount = action.text, error = null) }
            LimitsAction.Save -> saveAmount()
            LimitsAction.Clear -> edit { LimitEdit.Clear(it) }
            LimitsAction.TurnOff -> edit { LimitEdit.TurnOff(it) }
            LimitsAction.CloseEditor -> editor.value = null
        }
    }

    /** Only an amount I typed myself is filled in. An automatic one is shown as a hint instead. */
    private fun open(period: PeriodType) {
        val setting = uiState.value.usage.find { it.setting.period == period }?.setting
        val typed = setting?.amount?.takeIf { setting.mode == LimitMode.MANUAL }
        editor.value = LimitEditor(period, typed?.toPlainString().orEmpty())
    }

    private fun saveAmount() {
        val amount = parsePlainAmount(editor.value?.amount.orEmpty())
        if (amount == null) showError(DomainError.INVALID_AMOUNT) else edit { LimitEdit.SetAmount(it, amount) }
    }

    private fun edit(change: (PeriodType) -> LimitEdit) = viewModelScope.launch {
        val period = editor.value?.period ?: return@launch
        when (val result = saveLimits(listOf(change(period)))) {
            is Outcome.Ok -> editor.value = null
            is Outcome.Err -> showError(result.error)
        }
    }

    private fun showError(error: DomainError) = editor.update { it?.copy(error = error.toUiText()) }
}
