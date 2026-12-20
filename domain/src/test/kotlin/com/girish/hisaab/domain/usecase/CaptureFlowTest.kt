package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.builders.rupees
import com.girish.hisaab.domain.fakes.TestApp
import com.girish.hisaab.domain.fakes.ist
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.IncomingSms
import com.girish.hisaab.domain.model.NoteStatus
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.ParseStatus
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.SmsOrigin
import com.girish.hisaab.domain.model.TxnStatus
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Duration

/** SMS in, transactions and prompts out: SPEC flows F2, F5, F9 and the duplicate rules. */
class CaptureFlowTest {
    private val app = TestApp()

    private fun sent(amount: Int, ref: Int = 1, to: String = "SWIGGY", on: String = "12/12/26") =
        "Sent Rs.$amount.00 From HDFC Bank A/C *0000 To $to On $on Ref ${"%012d".format(ref)}"

    @Test
    fun debitSms_isSavedPromptedAndNoted() = runTest {
        assertThat(app.receive(sent(250))).isEqualTo(IngestResult.CREATED)
        assertThat(app.prompts.prompted.single().payeeName).isEqualTo("SWIGGY")
        assertThat(app.reminders.scheduledAt).isEqualTo(ist("2026-12-12T15:30"))

        app.saveDetails(app.lastTxn.id, " biryani ", Category.FOOD)

        assertThat(app.lastTxn.note).isEqualTo("biryani")
        assertThat(app.lastTxn.category).isEqualTo(Category.FOOD)
        assertThat(app.lastTxn.noteStatus).isEqualTo(NoteStatus.NOTED)
        assertThat(app.prompts.dismissed).containsExactly(app.lastTxn.id)
        assertThat(app.reminders.scheduledAt).isNull()
    }

    @Test
    fun saveDetails_emptyOrUnknown_isRefused() = runTest {
        app.receive(sent(250))
        assertThat(app.saveDetails(1, "  ", Category.FOOD)).isEqualTo(Outcome.Err(DomainError.EMPTY_NOTE))
        assertThat(app.saveDetails(99, "x", Category.FOOD)).isEqualTo(Outcome.Err(DomainError.NOT_FOUND))
        assertThat(app.lastTxn.needsNote).isTrue()
    }

    @Test
    fun otherSendersAndNoise_areNeverStored() = runTest {
        assertThat(app.receive(sent(250), sender = "JD-ICICIB-S")).isEqualTo(IngestResult.DROPPED)
        assertThat(app.receive("123456 is your OTP for Rs.500")).isEqualTo(IngestResult.DROPPED)
        assertThat(app.rawSms.rows.value).isEmpty()
    }

    @Test
    fun sameSms_twiceOrWithSlightlyDifferentTime_isOneTxn() = runTest {
        app.receive(sent(250))
        assertThat(app.receive(sent(250))).isEqualTo(IngestResult.DUPLICATE)
        val aMomentLater = app.clock.now().plusSeconds(3)
        assertThat(app.receive(sent(250), aMomentLater, SmsOrigin.RECONCILE)).isEqualTo(IngestResult.DUPLICATE)
        assertThat(app.txns.rows.value).hasSize(1)
    }

    @Test
    fun twoPaymentsSameAmountAndPayee_areTwoTxns() = runTest {
        app.receive(sent(250, ref = 1))
        app.receive(sent(250, ref = 2))
        assertThat(app.txns.rows.value).hasSize(2)
    }

    @Test
    fun pendingThenFailed_sameReference_mergesIntoOne() = runTest {
        app.receive(
            "UPI payment of Rs.300.00 debited from A/c 0000 to TEST USER is under process. UPI Ref 000000000001",
        )
        assertThat(app.lastTxn.status).isEqualTo(TxnStatus.PENDING)

        val result = app.receive("Your UPI txn of Rs.300.00 to TEST USER has failed. UPI Ref 000000000001")

        assertThat(result).isEqualTo(IngestResult.MERGED)
        assertThat(app.lastTxn.status).isEqualTo(TxnStatus.FAILED)
        assertThat(app.lastTxn.needsNote).isFalse()
        assertThat(app.reminders.scheduledAt).isNull()
    }

    @Test
    fun reversal_marksTheOriginalReversed_andUnlinkingRestoresIt() = runTest {
        app.receive(sent(300))
        app.receive("Rs.300.00 reversed to HDFC Bank A/c XX0000 for failed UPI txn. Ref 000000000001")

        val (debit, credit) = app.txns.rows.value
        assertThat(debit.status).isEqualTo(TxnStatus.REVERSED)
        assertThat(credit.creditType).isEqualTo(CreditType.REVERSAL)
        assertThat(credit.needsNote).isFalse()

        app.link(credit.id, null)
        assertThat(app.txns.get(debit.id)?.status).isEqualTo(TxnStatus.SUCCESS)
    }

    @Test
    fun refund_withOneMatchingDebit_linksItself() = runTest {
        app.receive(sent(480))
        app.receive("Rs.480.00 refunded to HDFC Bank A/c XX0000 by SWIGGY on 12-12-26")

        val (debit, refund) = app.txns.rows.value
        assertThat(refund.offsetsTxnId).isEqualTo(debit.id)
        assertThat(app.prompts.prompted.last().offsetsTxnId).isEqualTo(debit.id)
    }

    @Test
    fun unreadableSms_canBeEnteredByHand_andKeepsTheNoteWhenReprocessed() = runTest {
        assertThat(app.receive("Money paid! Your account moved, balance Rs.500.00")).isEqualTo(IngestResult.UNREADABLE)
        val raw = app.prompts.unreadable.single()
        val byHand =
            ManualTxn(
                com.girish.hisaab.domain.model.Direction.DEBIT,
                90.rupees,
                raw.smscAt,
                "Shop",
                "milk",
                Category.GROCERIES,
            )

        app.addManual(byHand, raw.id)
        app.reprocess()

        assertThat(app.rawSms.get(raw.id)?.parseStatus).isEqualTo(ParseStatus.PARSED)
        assertThat(app.lastTxn.note).isEqualTo("milk")
        assertThat(app.txns.rows.value).hasSize(1)
    }

    @Test
    fun cardPaymentReceived_isInfoOnly_linkedToTheBill() = runTest {
        app.receive("Rs.5,000.00 debited from HDFC Bank A/c XX0000 on 12-12-26 towards Credit Card payment.")
        val result = app.receive("Payment of Rs.5000.00 received towards your credit card ending with 0000")

        assertThat(result).isEqualTo(IngestResult.INFO)
        assertThat(app.txns.rows.value).hasSize(1)
        assertThat(app.rawSms.rows.value.last().txnId).isEqualTo(app.lastTxn.id)
        assertThat(app.prompts.cardPayments).containsExactly(5000.rupees)
    }

    @Test
    fun amountWithoutMovement_isStoredAsIgnored() = runTest {
        assertThat(app.receive("Your statement total is Rs.500.00")).isEqualTo(IngestResult.IGNORED)
        assertThat(app.rawSms.rows.value.single().parseStatus).isEqualTo(ParseStatus.IGNORED)
    }

    @Test
    fun importHistory_isQuiet_countsAndFindsTheSim() = runTest {
        app.saveLimits(listOf(LimitEdit.SetAmount(com.girish.hisaab.domain.model.PeriodType.DAY, 100.rupees)))
        app.inbox.messages += incoming(sent(250), "2026-12-12T10:00")
        app.inbox.messages += incoming(sent(90, ref = 2, on = "01/08/26"), "2026-08-01T10:00")

        val summary = (app.importHistory() as Outcome.Ok).value

        assertThat(summary).isEqualTo(ImportSummary(imported = 1, unreadable = 0, bankSimSubId = 1))
        assertThat(app.lastTxn.noteStatus).isEqualTo(NoteStatus.NOT_REQUIRED)
        assertThat(app.prompts.prompted).isEmpty()
        assertThat(app.alerts.limitAlerts).isEmpty()
        // The day limit was already crossed by history, so the next payment doesn't alert either.
        app.receive(sent(10, ref = 3))
        assertThat(app.alerts.limitAlerts).isEmpty()
    }

    @Test
    fun reconcile_recoversOnlyMissedSms_asNew() = runTest {
        app.importHistory()
        app.clock.advance(Duration.ofHours(3))
        app.receive(sent(100, ref = 1), ist("2026-12-12T16:00"))
        app.inbox.messages += incoming(sent(100, ref = 1), "2026-12-12T16:00:02")
        app.inbox.messages += incoming(sent(200, ref = 2), "2026-12-12T17:00")
        app.inbox.messages += incoming(sent(300, ref = 3), "2026-12-12T17:29:55") // still being delivered live
        app.inbox.messages += incoming(sent(999, ref = 4), "2026-12-11T09:00") // before setup

        assertThat(app.reconcile()).isEqualTo(Outcome.Ok(1))
        assertThat(app.prompts.prompted.map { it.amount }).containsExactly(100.rupees, 200.rupees)
        assertThat(app.reconcile()).isEqualTo(Outcome.Ok(0))
    }

    @Test
    fun reconcile_afterDaysWithoutRunning_looksBackToTheLastRun() = runTest {
        app.importHistory()
        app.clock.advance(Duration.ofDays(5))
        app.inbox.messages += incoming(sent(200, ref = 2, on = "14/12/26"), "2026-12-14T09:00")
        assertThat(app.reconcile()).isEqualTo(Outcome.Ok(1))
    }

    @Test
    fun reconcile_withoutSetupOrPermission() = runTest {
        assertThat(app.reconcile()).isEqualTo(Outcome.Ok(0))
        app.importHistory()
        app.inbox.readable = false
        assertThat(app.reconcile()).isEqualTo(Outcome.Err(DomainError.NO_PERMISSION))
        assertThat(app.importHistory()).isEqualTo(Outcome.Err(DomainError.NO_PERMISSION))
    }

    @Test
    fun smsSavedButNotParsed_isFinishedLater() = runTest {
        val at = app.clock.now()
        app.rawSms.insertIfAbsent(
            RawSms(0, "h", "JD-HDFCBK-S", "HDFCBK", sent(250), at, at, origin = SmsOrigin.LIVE),
        )
        app.reconcile()
        assertThat(app.prompts.prompted).hasSize(1)
    }

    private fun incoming(body: String, at: String) =
        IncomingSms("JD-HDFCBK-S", body, ist(at), ist(at), subId = 1, origin = SmsOrigin.HISTORY)

    /** Some phones drop the dashes when they store the SMS: JD-HDFCBK-S becomes JDHDFCBKS. */
    @Test
    fun reconcile_inboxStoresSenderWithoutDashes_addsNothingTwice() = runTest {
        val body = "Sent Rs.10.00 From HDFC Bank A/C *0000 To TEST SHOP On 12/12/26 Ref 000000000001"
        val at = app.clock.now()
        app.settings.update { it.copy(historyImportedAt = at.minusSeconds(60)) }
        app.receive(body, at)
        app.inbox.messages += IncomingSms("JDHDFCBKS", body, at, at, subId = 1, origin = SmsOrigin.LIVE)
        app.clock.advance(Duration.ofHours(1))

        val recovered = app.reconcile()

        assertThat(recovered).isEqualTo(Outcome.Ok(0))
        assertThat(app.txns.rows.value).hasSize(1)
    }
}
