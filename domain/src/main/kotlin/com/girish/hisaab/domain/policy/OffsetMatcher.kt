package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.constants.OffsetConstants
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.util.normalisePayee
import com.girish.hisaab.domain.util.normaliseVpa
import kotlin.math.abs

/** Finds the debit a credit gives money back for. @see "SPEC FR-O3, FR-O4, ARCHITECTURE §10.8" */
object OffsetMatcher {
    /** The one debit a refund or reversal clearly belongs to, or null when there are none or several. */
    fun autoLink(credit: Txn, recentDebits: List<Txn>): Txn? {
        val candidates = recentDebits.filter { it.isDebit && it.occurredAt <= credit.occurredAt }
        val sameReference = candidates.filter { it.rrn != null && it.rrn == credit.rrn }
        val matches = sameReference.ifEmpty {
            candidates.filter { it.isCountable && it.amount >= credit.amount && isSamePayee(it, credit) }
        }
        return matches.singleOrNull()
    }

    /** Debits ordered by how likely it is that [credit] pays them back. */
    fun rank(credit: Txn, recentDebits: List<Txn>): List<Txn> = recentDebits.sortedWith(
        compareByDescending<Txn> { isSamePayee(it, credit) }
            .thenBy { distanceToShare(it, credit) }
            .thenByDescending { it.occurredAt },
    )

    fun isSamePayee(a: Txn, b: Txn): Boolean {
        val vpaA = a.payeeVpa?.let(::normaliseVpa)
        val nameA = a.payeeName?.let(::normalisePayee)?.ifEmpty { null }
        return (vpaA != null && vpaA == b.payeeVpa?.let(::normaliseVpa)) ||
            (nameA != null && nameA == b.payeeName?.let(::normalisePayee))
    }

    /** How far the debit is from being exactly 1, 2, 3 or 4 times the credit ("split 4 ways"). */
    private fun distanceToShare(debit: Txn, credit: Txn): Long =
        (1..OffsetConstants.MAX_SPLIT).minOf { abs(debit.amount.paise - credit.amount.paise * it) }
}
