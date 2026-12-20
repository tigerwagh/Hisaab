package com.girish.hisaab.feature.manualentry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.usecase.AddManualTxnUseCase
import com.girish.hisaab.domain.usecase.EditTxnUseCase
import com.girish.hisaab.domain.usecase.GetRawSmsUseCase
import com.girish.hisaab.domain.usecase.ManualTxn
import com.girish.hisaab.domain.usecase.ObserveTxnDetailUseCase
import com.girish.hisaab.domain.util.parseAmount
import com.girish.hisaab.domain.util.parsePlainAmount
import com.girish.hisaab.domain.util.toPlainString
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
import java.time.Instant

/** The form for cash, unreadable SMS and corrections (SPEC FR-C4). */
@HiltViewModel(assistedFactory = ManualEntryViewModel.Factory::class)
class ManualEntryViewModel @AssistedInject constructor(
    @Assisted private val mode: ManualEntryMode,
    private val addManual: AddManualTxnUseCase,
    private val editTxn: EditTxnUseCase,
    private val getRawSms: GetRawSmsUseCase,
    private val observeDetail: ObserveTxnDetailUseCase,
    private val clock: AppClock,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ManualEntryUiState(mode).at(clock.now()))
    val uiState: StateFlow<ManualEntryUiState> = _uiState.asStateFlow()

    private val _effects = Channel<ManualEntryEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        viewModelScope.launch { prefill() }
    }

    private suspend fun prefill() {
        when (mode) {
            is ManualEntryMode.New -> _uiState.update { it.copy(direction = mode.direction) }

            is ManualEntryMode.FromSms -> getRawSms(mode.smsId)?.let { sms ->
                val body = sms.body.orEmpty()
                val amount = parseAmount(body)?.toPlainString().orEmpty()
                _uiState.update { it.copy(amount = amount, smsText = body).at(sms.receivedAt) }
            }

            is ManualEntryMode.Edit -> observeDetail(mode.txnId).first()?.item?.txn?.let { txn ->
                _uiState.update {
                    it.copy(
                        direction = txn.direction,
                        amount = txn.amount.toPlainString(),
                        payee = txn.payeeName.orEmpty(),
                        note = txn.note.orEmpty(),
                        category = txn.category,
                        editsExpense = txn.needsCategory,
                    ).at(txn.occurredAt)
                }
            }
        }
    }

    fun onAction(action: ManualEntryAction) {
        when (action) {
            is ManualEntryAction.ChangeDirection -> _uiState.update { it.copy(direction = action.direction) }
            is ManualEntryAction.ChangeAmount -> _uiState.update { it.copy(amount = action.text, error = null) }
            is ManualEntryAction.ChangePayee -> _uiState.update { it.copy(payee = action.text) }
            is ManualEntryAction.ChangeNote -> _uiState.update { it.copy(note = action.text, error = null) }
            is ManualEntryAction.PickCategory -> _uiState.update { it.copy(category = action.category, error = null) }
            is ManualEntryAction.ChangeDate -> _uiState.update { it.copy(date = action.date) }
            is ManualEntryAction.ChangeTime -> _uiState.update { it.copy(time = action.time) }
            ManualEntryAction.Save -> save()
        }
    }

    private fun save() = viewModelScope.launch {
        val state = _uiState.value
        val input = ManualTxn(
            direction = state.direction,
            amount = parsePlainAmount(state.amount),
            occurredAt = state.date.atTime(state.time).atZone(clock.zone()).toInstant(),
            payee = state.payee,
            note = state.note,
            category = state.category.takeIf { state.asksCategory },
        )
        val result = when (mode) {
            is ManualEntryMode.New -> addManual(input)
            is ManualEntryMode.FromSms -> addManual(input, mode.smsId)
            is ManualEntryMode.Edit -> editTxn(mode.txnId, input)
        }
        when (result) {
            is Outcome.Ok -> _effects.send(ManualEntryEffect.Close)
            is Outcome.Err -> showError(result.error)
        }
    }

    private suspend fun showError(error: DomainError) {
        _uiState.update { it.copy(error = error) }
        val isShownInForm = error in FORM_ERRORS
        if (!isShownInForm) _effects.send(ManualEntryEffect.Failed(error.toUiText()))
    }

    /** The form shows whole minutes; seconds are kept so an edit without a time change stays exact. */
    private fun ManualEntryUiState.at(instant: Instant): ManualEntryUiState {
        val local = instant.atZone(clock.zone())
        return copy(date = local.toLocalDate(), time = local.toLocalTime())
    }

    @AssistedFactory
    interface Factory {
        fun create(mode: ManualEntryMode): ManualEntryViewModel
    }

    private companion object {
        val FORM_ERRORS = setOf(DomainError.INVALID_AMOUNT, DomainError.EMPTY_NOTE, DomainError.MISSING_CATEGORY)
    }
}
