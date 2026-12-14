package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.handler.ChangeReason
import com.girish.hisaab.domain.handler.OffsetLinker
import com.girish.hisaab.domain.handler.TxnChangeDispatcher
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.fail
import com.girish.hisaab.domain.model.outcomeOf
import com.girish.hisaab.domain.repository.TransactionRunner
import com.girish.hisaab.domain.repository.TxnRepository
import javax.inject.Inject

/** Links a credit to the debit it pays back, replacing any earlier link. Null only unlinks (SPEC FR-O4, FR-O7). */
class LinkOffsetUseCase @Inject constructor(
    private val txns: TxnRepository,
    private val linker: OffsetLinker,
    private val transaction: TransactionRunner,
    private val dispatcher: TxnChangeDispatcher,
) {
    suspend operator fun invoke(creditId: Long, debitId: Long?): Outcome<Unit> = outcomeOf {
        val changedDebits = transaction.inTransaction {
            val credit = txns.get(creditId) ?: fail(DomainError.NOT_FOUND)
            val unlinked = linker.unlink(credit)
            val linked = debitId?.let { id ->
                val debit = txns.get(id) ?: fail(DomainError.NOT_FOUND)
                linker.link(unlinked?.credit ?: credit, debit)
            }
            listOfNotNull(unlinked?.debit, linked?.debit)
        }
        changedDebits.forEach { dispatcher.dispatch(it, ChangeReason.EDITED) }
    }
}
