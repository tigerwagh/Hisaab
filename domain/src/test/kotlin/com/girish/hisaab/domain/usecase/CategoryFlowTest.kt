package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.builders.aCredit
import com.girish.hisaab.domain.builders.aDebit
import com.girish.hisaab.domain.builders.rupees
import com.girish.hisaab.domain.fakes.TestApp
import com.girish.hisaab.domain.fakes.ist
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.InsightsRange
import com.girish.hisaab.domain.model.NoteStatus
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.PeriodType
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

/** A note and a category for every expense, and Insights adding them up: SPEC FR-K, FR-I and flow F12. */
class CategoryFlowTest {
    private val app = TestApp()

    private val sent = "Sent Rs.250.00 From HDFC Bank A/C *0000 To SWIGGY On 12/12/26 Ref 000000000001"

    @Test
    fun expense_needsNoteAndCategory_beforeItIsDone() = runTest {
        app.receive(sent)
        val id = app.lastTxn.id

        assertThat(app.saveDetails(id, "biryani")).isEqualTo(Outcome.Err(DomainError.MISSING_CATEGORY))
        assertThat(app.lastTxn.note).isNull()
        assertThat(app.prompts.dismissed).isEmpty()

        app.saveDetails(id, "biryani", Category.FOOD)

        assertThat(app.lastTxn.category).isEqualTo(Category.FOOD)
        assertThat(app.lastTxn.noteStatus).isEqualTo(NoteStatus.NOTED)
        assertThat(app.prompts.dismissed).containsExactly(id)
    }

    @Test
    fun oldReplyBox_savesTheNote_andKeepsAskingForTheCategory() = runTest {
        app.receive(sent)
        val id = app.lastTxn.id

        app.saveDetails(id, "biryani", allowPartial = true)

        assertThat(app.lastTxn.note).isEqualTo("biryani")
        assertThat(app.lastTxn.needsNote).isTrue()
        assertThat(app.prompts.dismissed).isEmpty()
        assertThat(app.reminders.scheduledAt).isNotNull()

        app.saveDetails(id, "biryani", Category.FOOD) // twice is harmless
        app.saveDetails(id, "biryani", Category.FOOD)
        assertThat(app.lastTxn.needsNote).isFalse()
        assertThat(app.reminders.scheduledAt).isNull()
    }

    @Test
    fun credit_needsOnlyANote_andNeverKeepsACategory() = runTest {
        val credit = app.txns.insert(aCredit())

        app.saveDetails(credit.id, "salary", Category.FOOD)

        assertThat(app.txns.get(credit.id)?.category).isNull()
        assertThat(app.txns.get(credit.id)?.noteStatus).isEqualTo(NoteStatus.NOTED)
    }

    @Test
    fun savingAgain_keepsTheCategory_whenNoneIsGiven() = runTest {
        val debit = app.txns.insert(aDebit(note = "lunch", category = Category.FOOD))

        app.saveDetails(debit.id, "team lunch")

        assertThat(app.txns.get(debit.id)?.category).isEqualTo(Category.FOOD)
        assertThat(app.txns.get(debit.id)?.note).isEqualTo("team lunch")
    }

    @Test
    fun typeChange_asksForACategory_onlyWhenItBecomesAnExpense() = runTest {
        val transfer = app.txns.insert(aDebit(type = DebitType.SELF_TRANSFER, note = "to savings"))

        app.changeType(transfer.id, DebitType.EXPENSE)
        assertThat(app.txns.get(transfer.id)?.needsNote).isTrue()

        app.changeType(transfer.id, DebitType.INVESTMENT)
        assertThat(app.txns.get(transfer.id)?.needsNote).isFalse()
    }

    @Test
    fun typeChange_toTheSameType_leavesOldPaymentsAlone() = runTest {
        val old = app.txns.insert(aDebit(note = "from before categories"))

        app.changeType(old.id, DebitType.EXPENSE)

        assertThat(app.txns.get(old.id)?.noteStatus).isEqualTo(NoteStatus.NOTED)
    }

    @Test
    fun manualDebit_needsACategory_manualCreditDoesNot() = runTest {
        val cash = ManualTxn(Direction.DEBIT, 120.rupees, app.clock.now(), "", "auto")

        assertThat(app.addManual(cash)).isEqualTo(Outcome.Err(DomainError.MISSING_CATEGORY))
        assertThat(app.addManual(cash.copy(category = Category.TRAVEL))).isInstanceOf(Outcome.Ok::class.java)
        assertThat(app.lastTxn.category).isEqualTo(Category.TRAVEL)

        app.addManual(cash.copy(direction = Direction.CREDIT, category = Category.TRAVEL))
        assertThat(app.lastTxn.category).isNull()
    }

    @Test
    fun edit_ofACountedExpense_needsACategory() = runTest {
        val old = app.txns.insert(aDebit(note = "from before categories"))
        val fix = ManualTxn(Direction.DEBIT, 260.rupees, old.occurredAt, "SWIGGY", "dinner")

        assertThat(app.edit(old.id, fix)).isEqualTo(Outcome.Err(DomainError.MISSING_CATEGORY))

        app.edit(old.id, fix.copy(category = Category.FOOD))
        assertThat(app.txns.get(old.id)?.category).isEqualTo(Category.FOOD)
        assertThat(app.txns.get(old.id)?.noteStatus).isEqualTo(NoteStatus.NOTED)
    }

    @Test
    fun insights_matchHomeTotals_andSplitByCategory() = runTest {
        val dinner = app.txns.insert(aDebit(2000.rupees, ist("2026-12-05T20:00"), note = "d", category = Category.FOOD))
        app.txns.insert(aDebit(300.rupees, ist("2026-12-06T10:00"), note = "c", category = Category.DRINKS))
        app.txns.insert(aDebit(700.rupees, ist("2026-12-07T10:00"), note = "old")) // before categories
        app.txns.insert(aDebit(999.rupees, ist("2026-12-07T11:00"), type = DebitType.INVESTMENT, note = "sip"))
        app.txns.insert(aDebit(400.rupees, ist("2026-11-20T10:00"), note = "nov", category = Category.FOOD))
        app.txns.insert(aCredit(500.rupees, type = CreditType.MONEY_BACK, offsets = dinner.id))

        val month = app.insights(InsightsRange.Calendar(PeriodType.MONTH, LocalDate.of(2026, 12, 12))).first()

        assertThat(month.total).isEqualTo(2500.rupees) // 1500 + 300 + 700
        assertThat(month.total).isEqualTo(app.txns.countableSpend(month.span.start, month.span.end))
        assertThat(month.previousTotal).isEqualTo(400.rupees)
        assertThat(month.categories.map { it.category }).containsExactly(Category.FOOD, null, Category.DRINKS).inOrder()
        assertThat(month.categories.first().amount).isEqualTo(1500.rupees)
        assertThat(month.categories.map { it.percent }).containsExactly(60, 28, 12).inOrder()
        assertThat(month.items).hasSize(3)
    }

    @Test
    fun insights_customRange_comparesWithTheSameNumberOfDaysBefore() = runTest {
        app.txns.insert(aDebit(100.rupees, ist("2026-12-09T10:00"), note = "a", category = Category.TRAVEL))
        app.txns.insert(aDebit(200.rupees, ist("2026-12-11T10:00"), note = "b", category = Category.TRAVEL))

        val range = InsightsRange.Custom(LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 12))
        val insights = app.insights(range).first()

        assertThat(insights.total).isEqualTo(200.rupees)
        assertThat(insights.previousTotal).isEqualTo(100.rupees) // 9–10 Dec
    }
}
