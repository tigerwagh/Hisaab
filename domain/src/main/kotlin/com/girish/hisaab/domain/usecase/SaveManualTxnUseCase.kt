package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.handler.ChangeReason
import com.girish.hisaab.domain.handler.TxnChangeDispatcher
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.NoteStatus
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.ParseStatus
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnSource
import com.girish.hisaab.domain.model.fail
import com.girish.hisaab.domain.model.outcomeOf
import com.girish.hisaab.domain.repository.RawSmsRepository
import com.girish.hisaab.domain.repository.TransactionRunner
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.util.cleanPayee
import java.time.Instant
import javax.inject.Inject

data class ManualTxn(
    val direction: Direction,
    val amount: Money?,
    val occurredAt: Instant,
    val payee: String,
    val note: String,
    /** Required for a new debit, which is always an expense (SPEC FR-K2). Ignored for credits. */
    val category: Category? = null,
)

/** Enters a transaction by hand: cash, something missed, or an SMS the app couldn't read (SPEC FR-C4, FR-P4). */
class AddManualTxnUseCase @Inject constructor(
    private val txns: TxnRepository,
    private val rawSms: RawSmsRepository,
    private val transaction: TransactionRunner,
    private val dispatcher: TxnChangeDispatcher,
    private val clock: AppClock,
) {
    suspend operator fun invoke(input: ManualTxn, rawSmsId: Long? = null): Outcome<Long> = outcomeOf {
        val amount = input.amount?.takeIf { it.isPositive } ?: fail(DomainError.INVALID_AMOUNT)
        val note = input.note.trim().ifEmpty { fail(DomainError.EMPTY_NOTE) }
        val isDebit = input.direction == Direction.DEBIT
        val category = if (isDebit) input.category ?: fail(DomainError.MISSING_CATEGORY) else null
        val txn = Txn(
            direction = input.direction,
            channel = Channel.OTHER,
            debitType = if (isDebit) DebitType.EXPENSE else null,
            creditType = if (isDebit) null else CreditType.INCOME,
            amount = amount,
            occurredAt = input.occurredAt,
            payeeName = cleanPayee(input.payee),
            note = note,
            category = category,
            noteStatus = NoteStatus.NOTED,
            source = TxnSource.MANUAL,
            edited = true,
            createdAt = clock.now(),
        )
        val saved = transaction.inTransaction {
            txns.insert(txn).also { new -> rawSmsId?.let { attach(it, new.id) } }
        }
        dispatcher.dispatch(saved, ChangeReason.NEW)
        saved.id
    }

    private suspend fun attach(rawSmsId: Long, txnId: Long) {
        val raw = rawSms.get(rawSmsId) ?: fail(DomainError.NOT_FOUND)
        rawSms.update(raw.copy(parseStatus = ParseStatus.PARSED, txnId = txnId))
    }
}

/** Corrects the amount, date or payee of any transaction (SPEC edge case E20). */
class EditTxnUseCase @Inject constructor(
    private val txns: TxnRepository,
    private val dispatcher: TxnChangeDispatcher,
    private val clock: AppClock,
) {
    suspend operator fun invoke(txnId: Long, input: ManualTxn): Outcome<Unit> = outcomeOf {
        val txn = txns.get(txnId) ?: fail(DomainError.NOT_FOUND)
        val note = input.note.trim()
        val category = if (txn.isDebit) input.category ?: txn.category else null
        // The form shows the categories for an expense, so an edit can't leave a counted one without (SPEC FR-K2).
        if (txn.isCountable && category == null) fail(DomainError.MISSING_CATEGORY)
        val edited = txn.copy(
            amount = input.amount?.takeIf { it.isPositive } ?: fail(DomainError.INVALID_AMOUNT),
            occurredAt = input.occurredAt,
            payeeName = cleanPayee(input.payee),
            note = note.ifEmpty { txn.note },
            category = category,
            edited = true,
            updatedAt = clock.now(),
        )
        val changed = if (note.isEmpty()) edited else edited.copy(noteStatus = edited.detailsStatus)
        txns.update(changed)
        dispatcher.dispatch(changed, ChangeReason.EDITED)
    }
}

/** Only manual entries can be deleted: anything from an SMS really happened (SPEC FR-U5). */
class DeleteManualTxnUseCase @Inject constructor(
    private val txns: TxnRepository,
    private val dispatcher: TxnChangeDispatcher,
) {
    suspend operator fun invoke(txnId: Long): Outcome<Unit> = outcomeOf {
        val txn = txns.get(txnId) ?: fail(DomainError.NOT_FOUND)
        if (txn.source != TxnSource.MANUAL) fail(DomainError.NOT_ALLOWED)
        txns.delete(txnId)
        dispatcher.dispatch(txn, ChangeReason.EDITED)
    }
}
