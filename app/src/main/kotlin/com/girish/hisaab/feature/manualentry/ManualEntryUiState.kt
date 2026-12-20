package com.girish.hisaab.feature.manualentry

import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.ui.util.UiText
import com.girish.hisaab.ui.util.toUiText
import java.time.LocalDate
import java.time.LocalTime

data class ManualEntryUiState(
    val mode: ManualEntryMode = ManualEntryMode.New(Direction.DEBIT),
    val direction: Direction = Direction.DEBIT,
    val amount: String = "",
    val payee: String = "",
    val note: String = "",
    val category: Category? = null,
    /** An edited transaction that is an expense. New debits are always expenses. */
    val editsExpense: Boolean = false,
    val date: LocalDate = LocalDate.MIN,
    val time: LocalTime = LocalTime.NOON,
    val smsText: String? = null,
    val error: DomainError? = null,
) {
    val amountError: UiText? get() = error?.takeIf { it == DomainError.INVALID_AMOUNT }?.toUiText()
    val noteError: UiText? get() = error?.takeIf { it == DomainError.EMPTY_NOTE }?.toUiText()
    val categoryError: UiText? get() = error?.takeIf { it == DomainError.MISSING_CATEGORY }?.toUiText()

    /** Debits spent on something need a category (SPEC FR-K2). */
    val asksCategory: Boolean
        get() = if (mode is ManualEntryMode.Edit) editsExpense else direction == Direction.DEBIT
}

/** Why the form is open. */
sealed interface ManualEntryMode {
    data class New(val direction: Direction) : ManualEntryMode

    /** An SMS the app couldn't read (SPEC FR-P4). */
    data class FromSms(val smsId: Long) : ManualEntryMode

    data class Edit(val txnId: Long) : ManualEntryMode
}
