package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.handler.ChangeReason
import com.girish.hisaab.domain.handler.OffsetLinker
import com.girish.hisaab.domain.handler.TxnChangeDispatcher
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.fail
import com.girish.hisaab.domain.model.outcomeOf
import com.girish.hisaab.domain.repository.TransactionRunner
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.time.AppClock
import javax.inject.Inject

/** Changes what a transaction is, and with that whether it counts (SPEC FR-T2, FR-T4). */
class ChangeTypeUseCase @Inject constructor(
    private val txns: TxnRepository,
    private val linker: OffsetLinker,
    private val transaction: TransactionRunner,
    private val dispatcher: TxnChangeDispatcher,
    private val clock: AppClock,
) {
    suspend operator fun invoke(txnId: Long, type: DebitType): Outcome<Unit> = outcomeOf {
        val txn = txns.get(txnId)?.takeIf { it.isDebit } ?: fail(DomainError.NOT_FOUND)
        if (txn.debitType == type) return@outcomeOf
        val retyped = txn.copy(debitType = type, updatedAt = clock.now())
        // Becoming an expense without a category asks for one; leaving expenses no longer needs it (SPEC FR-K2).
        val changed = retyped.copy(noteStatus = retyped.detailsStatus)
        txns.update(changed)
        dispatcher.dispatch(changed, ChangeReason.EDITED)
    }

    /** A type that can't be an offset drops its link. Becoming a refund links automatically when it's clear. */
    suspend operator fun invoke(txnId: Long, type: CreditType): Outcome<Unit> = outcomeOf {
        val changed: List<Txn> = transaction.inTransaction {
            val txn = txns.get(txnId)?.takeIf { it.isCredit } ?: fail(DomainError.NOT_FOUND)
            val unlinked = if (type.isOffset) null else linker.unlink(txn)
            val retyped = (unlinked?.credit ?: txn).copy(creditType = type, updatedAt = clock.now())
            txns.update(retyped)
            listOfNotNull(unlinked?.debit, linker.tryAutoLink(retyped)?.debit)
        }
        changed.forEach { dispatcher.dispatch(it, ChangeReason.EDITED) }
    }
}
