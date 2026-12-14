package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.builders.aCredit
import com.girish.hisaab.domain.builders.aDebit
import com.girish.hisaab.domain.builders.rupees
import com.girish.hisaab.domain.fakes.ist
import com.girish.hisaab.domain.model.TxnStatus
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OffsetMatcherTest {
    private val refund = aCredit(480.rupees, ist("2026-12-12T18:00"), payee = "Swiggy", rrn = "000000000009")

    @Test
    fun autoLink_exactlyOneSamePayee_matches() {
        val debit = aDebit(480.rupees, id = 1)
        val other = aDebit(480.rupees, id = 2, payee = "ZOMATO")
        assertThat(OffsetMatcher.autoLink(refund, listOf(debit, other))).isEqualTo(debit)
    }

    @Test
    fun autoLink_twoCandidates_matchesNothing() =
        assertThat(
            OffsetMatcher.autoLink(refund, listOf(aDebit(480.rupees, id = 1), aDebit(900.rupees, id = 2))),
        ).isNull()

    @Test
    fun autoLink_sameReferenceWinsOverSamePayee() {
        val exact = aDebit(480.rupees, id = 1, rrn = "000000000009", payee = null)
        assertThat(OffsetMatcher.autoLink(refund, listOf(exact, aDebit(480.rupees, id = 2)))).isEqualTo(exact)
    }

    @Test
    fun autoLink_smallerLaterOrFailedDebits_areNotCandidates() {
        val debits = listOf(
            aDebit(100.rupees, id = 1),
            aDebit(480.rupees, ist("2026-12-13T10:00"), id = 2),
            aDebit(480.rupees, id = 3, status = TxnStatus.FAILED),
        )
        assertThat(OffsetMatcher.autoLink(refund, debits)).isNull()
    }

    @Test
    fun rank_samePersonThenShareOfBillThenRecent() {
        val credit = aCredit(500.rupees, vpa = "Friend@okhdfc")
        val samePerson = aDebit(90.rupees, id = 1, vpa = "friend@okhdfc")
        val splitFourWays = aDebit(2000.rupees, ist("2026-12-01T20:00"), id = 2, payee = "DINNER")
        val unrelatedNew = aDebit(777.rupees, ist("2026-12-12T10:00"), id = 3, payee = "SHOP")
        val unrelatedOld = aDebit(777.rupees, ist("2026-12-02T10:00"), id = 4, payee = "SHOP")

        val ranked = OffsetMatcher.rank(credit, listOf(unrelatedOld, unrelatedNew, splitFourWays, samePerson))

        assertThat(ranked.map { it.id }).containsExactly(1L, 2L, 3L, 4L).inOrder()
    }
}
