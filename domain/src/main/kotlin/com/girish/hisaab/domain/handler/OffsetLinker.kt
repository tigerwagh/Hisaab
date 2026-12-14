package com.girish.hisaab.domain.handler

import com.girish.hisaab.domain.constants.OffsetConstants
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.NoteStatus
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnStatus
import com.girish.hisaab.domain.model.fail
import com.girish.hisaab.domain.policy.OffsetMatcher
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.time.AppClock
import java.time.Duration
import javax.inject.Inject

/** Links credits to the debits they give money back for. @see "SPEC FR-O, ARCHITECTURE ADR-008" */
class OffsetLinker @Inject constructor(private val txns: TxnRepository, private val clock: AppClock) {
    data class Link(val credit: Txn, val debit: Txn)

    /** Links a refund or reversal when exactly one debit fits; otherwise returns null and changes nothing. */
    suspend fun tryAutoLink(credit: Txn): Link? {
        val canAutoLink = credit.creditType == CreditType.REFUND || credit.creditType == CreditType.REVERSAL
        if (!canAutoLink || credit.offsetsTxnId != null) return null
        val since = credit.occurredAt.minus(LOOKBACK)
        val match = OffsetMatcher.autoLink(credit, txns.debitsSince(since)) ?: return null
        return link(credit, match)
    }

    suspend fun link(credit: Txn, debit: Txn): Link {
        if (!credit.isCredit || !debit.isDebit) fail(DomainError.NOT_ALLOWED)
        val type = credit.creditType?.takeIf { it.isOffset } ?: CreditType.MONEY_BACK
        val linked = credit.copy(creditType = type, offsetsTxnId = debit.id, updatedAt = clock.now())
        txns.update(linked)
        val original = if (type == CreditType.REVERSAL) markReversed(debit) else debit
        return Link(linked, original)
    }

    /** Returns the credit and the debit it used to be linked to. */
    suspend fun unlink(credit: Txn): Link? {
        val debit = credit.offsetsTxnId?.let { txns.get(it) } ?: return null
        val unlinked = credit.copy(offsetsTxnId = null, updatedAt = clock.now())
        txns.update(unlinked)
        val wasReversed = credit.creditType == CreditType.REVERSAL && debit.status == TxnStatus.REVERSED
        val restored = if (wasReversed) debit.copy(status = TxnStatus.SUCCESS, updatedAt = clock.now()) else debit
        if (wasReversed) txns.update(restored)
        return Link(unlinked, restored)
    }

    private suspend fun markReversed(debit: Txn): Txn {
        if (debit.status == TxnStatus.FAILED) return debit
        val noteStatus = if (debit.needsNote) NoteStatus.NOT_REQUIRED else debit.noteStatus
        return debit.copy(status = TxnStatus.REVERSED, noteStatus = noteStatus, updatedAt = clock.now())
            .also { txns.update(it) }
    }

    companion object {
        val LOOKBACK: Duration = Duration.ofDays(OffsetConstants.LOOKBACK_DAYS)
    }
}
