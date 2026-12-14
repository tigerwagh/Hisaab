package com.girish.hisaab.domain.model

import com.girish.hisaab.domain.builders.aCredit
import com.girish.hisaab.domain.builders.aDebit
import com.girish.hisaab.domain.builders.rupees
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class TxnTest {
    @Test
    fun countable_neverBelowZero_extraIsReported() {
        val paidBackTooMuch = TxnWithLinks(aDebit(500.rupees), returned = 600.rupees)
        assertThat(paidBackTooMuch.countable).isEqualTo(Money.ZERO)
        assertThat(paidBackTooMuch.extraReturned).isEqualTo(100.rupees)
    }

    @Test
    fun countable_onlyExpensesThatWentThrough() {
        assertThat(TxnWithLinks(aDebit(status = TxnStatus.PENDING)).countable).isEqualTo(250.rupees)
        assertThat(TxnWithLinks(aDebit(status = TxnStatus.FAILED)).countable).isEqualTo(Money.ZERO)
        assertThat(TxnWithLinks(aDebit(status = TxnStatus.REVERSED)).countable).isEqualTo(Money.ZERO)
        assertThat(TxnWithLinks(aDebit(type = DebitType.INVESTMENT)).countable).isEqualTo(Money.ZERO)
        assertThat(TxnWithLinks(aCredit()).countable).isEqualTo(Money.ZERO)
    }

    @Test
    fun init_rejectsImpossibleRows() {
        assertThrows(IllegalArgumentException::class.java) { aDebit(Money.ZERO) }
        assertThrows(IllegalArgumentException::class.java) { aDebit().copy(creditType = CreditType.INCOME) }
        assertThrows(IllegalArgumentException::class.java) { aDebit().copy(offsetsTxnId = 1) }
        assertThrows(IllegalArgumentException::class.java) { aCredit().copy(creditType = null) }
    }
}
