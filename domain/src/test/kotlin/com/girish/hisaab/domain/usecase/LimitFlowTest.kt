package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.builders.aCredit
import com.girish.hisaab.domain.builders.aDebit
import com.girish.hisaab.domain.builders.rupees
import com.girish.hisaab.domain.fakes.TestApp
import com.girish.hisaab.domain.fakes.ist
import com.girish.hisaab.domain.model.AlertLevel
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.model.SmsOrigin
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Instant

/** SPEC flows F4, F6, F7, F8, F10 and F11. */
class LimitFlowTest {
    private val app = TestApp()
    private var ref = 0

    private suspend fun pay(amount: Int, at: Instant = app.clock.now()) = app.receive(
        "Sent Rs.$amount.00 From HDFC Bank A/C *0000 To SHOP${++ref} Ref ${"%012d".format(ref)}",
        at,
    )

    private suspend fun setLimit(period: PeriodType, amount: Int) =
        app.saveLimits(listOf(LimitEdit.SetAmount(period, amount.rupees)))

    /** A weekly limit on its own, without the monthly one it would fill in. */
    private suspend fun weeklyOnly(amount: Int) = app.saveLimits(
        listOf(LimitEdit.TurnOff(PeriodType.MONTH), LimitEdit.SetAmount(PeriodType.WEEK, amount.rupees)),
    )

    private suspend fun weekSpend(): Money = ObserveLimitUsageUseCase(
        app.limits,
        app.txns,
        app.clock,
    )().first()[1].spent

    @Test
    fun flowF6_warnThenBreachThenSilence() = runTest {
        weeklyOnly(2000)
        pay(1500)
        assertThat(app.alerts.limitAlerts).isEmpty()

        pay(150)
        assertThat(app.alerts.limitAlerts.map { it.level }).containsExactly(AlertLevel.WARN)

        pay(400)
        pay(10)
        assertThat(app.alerts.limitAlerts.map { it.level }).containsExactly(AlertLevel.WARN, AlertLevel.BREACH)
        assertThat(app.alerts.limitAlerts.last().total).isEqualTo(2050.rupees)
    }

    @Test
    fun onePaymentPastBothLevels_alertsOnce() = runTest {
        weeklyOnly(2000)
        pay(2500)
        assertThat(app.alerts.limitAlerts.single().level).isEqualTo(AlertLevel.BREACH)
    }

    @Test
    fun changedLimit_canAlertAgain() = runTest {
        weeklyOnly(2000)
        pay(2100)
        weeklyOnly(2100)
        weeklyOnly(2100)
        assertThat(app.alerts.limitAlerts).hasSize(2)
    }

    @Test
    fun flowF10_lateSmsAlertsForLastWeek_butEditsOfThePastDoNot() = runTest {
        weeklyOnly(2000)
        pay(2300, ist("2026-12-05T20:00"))
        assertThat(app.alerts.limitAlerts.single().isPast).isTrue()

        app.txns.insert(aDebit(2500.rupees, ist("2026-11-25T20:00"), type = DebitType.INVESTMENT))
        app.changeType(app.lastTxn.id, DebitType.EXPENSE)
        assertThat(app.alerts.limitAlerts).hasSize(1)
    }

    @Test
    fun flowF4_moneyBackLowersTheOriginalWeek_withoutNotifying() = runTest {
        weeklyOnly(2000)
        pay(400)
        pay(2000)
        val dinner = app.lastTxn.id
        app.receive("Rs.500.00 credited to HDFC Bank A/c XX0000 from VPA test@okhdfc (UPI 000000009999)")
        val credit = app.lastTxn.id
        val alertsBefore = app.alerts.limitAlerts.size

        assertThat(app.link(credit, dinner)).isEqualTo(Outcome.Ok(Unit))

        assertThat(weekSpend()).isEqualTo(1900.rupees)
        assertThat(app.txns.get(credit)?.creditType).isEqualTo(CreditType.MONEY_BACK)
        assertThat(app.txns.get(credit)?.needsNote).isTrue()
        assertThat(app.alerts.limitAlerts).hasSize(alertsBefore)

        app.changeType(credit, CreditType.INCOME)
        assertThat(weekSpend()).isEqualTo(2400.rupees)
    }

    @Test
    fun severalFriendsPayBack_cappedAtTheDebit() = runTest {
        pay(2000)
        val dinner = app.lastTxn.id
        repeat(5) { app.link(app.txns.insert(aCredit(500.rupees)).id, dinner) }
        assertThat(weekSpend()).isEqualTo(Money.ZERO)
    }

    @Test
    fun link_wrongDirectionOrMissing_isRefused() = runTest {
        pay(100)
        pay(200)
        assertThat(app.link(1, 2)).isEqualTo(Outcome.Err(DomainError.NOT_ALLOWED))
        assertThat(app.link(1, 99)).isEqualTo(Outcome.Err(DomainError.NOT_FOUND))
        assertThat(app.changeType(1, CreditType.REFUND)).isEqualTo(Outcome.Err(DomainError.NOT_FOUND))
    }

    @Test
    fun changeTypeToRefund_linksWhenClear() = runTest {
        pay(480)
        val credit = app.txns.insert(aCredit(480.rupees, app.clock.now(), payee = "SHOP1")).id
        app.changeType(credit, CreditType.REFUND)
        assertThat(app.txns.get(credit)?.offsetsTxnId).isEqualTo(1)
    }

    @Test
    fun flowF8_selfTransferStopsCounting() = runTest {
        pay(10_000)
        app.changeType(1, DebitType.SELF_TRANSFER)
        assertThat(weekSpend()).isEqualTo(Money.ZERO)
    }

    @Test
    fun flowF7_paceAlert_onceUntilItMovesEarlier() = runTest {
        setLimit(PeriodType.MONTH, 8000)
        for (day in 1..11) app.txns.insert(aDebit(436.rupees, ist("2026-12-%02dT12:00".format(day))))
        pay(4)
        pay(4)
        assertThat(app.alerts.paceAlerts).hasSize(1)

        app.paceAlerts.check()
        assertThat(app.alerts.paceAlerts).hasSize(1)
    }

    @Test
    fun paceAlert_needsAMonthlyLimit() = runTest {
        for (day in 1..11) app.txns.insert(aDebit(900.rupees, ist("2026-12-%02dT12:00".format(day))))
        pay(4)
        assertThat(app.alerts.paceAlerts).isEmpty()
        assertThat(ObservePaceUseCase(app.limits, app.txns, app.clock)().first()).isNull()
    }

    @Test
    fun flowF11_manualEntryCountsAndAlerts() = runTest {
        setLimit(PeriodType.DAY, 100)
        val cash = ManualTxn(Direction.DEBIT, 120.rupees, app.clock.now(), "", "auto", Category.TRAVEL)

        assertThat(app.addManual(cash)).isInstanceOf(Outcome.Ok::class.java)
        assertThat(app.alerts.limitAlerts.single().period.type).isEqualTo(PeriodType.DAY)

        assertThat(app.addManual(cash.copy(note = " "))).isEqualTo(Outcome.Err(DomainError.EMPTY_NOTE))
        assertThat(app.addManual(cash.copy(amount = null))).isEqualTo(Outcome.Err(DomainError.INVALID_AMOUNT))
    }

    @Test
    fun editAndDelete_recalculate_onlyManualCanBeDeleted() = runTest {
        pay(500)
        val fixed = ManualTxn(Direction.DEBIT, 50.rupees, app.clock.now(), "Shop", "", Category.SHOPPING)
        app.edit(1, fixed)
        assertThat(weekSpend()).isEqualTo(50.rupees)
        assertThat(app.lastTxn.needsNote).isTrue()
        assertThat(app.delete(1)).isEqualTo(Outcome.Err(DomainError.NOT_ALLOWED))

        val manual = app.addManual(fixed.copy(note = "milk")) as Outcome.Ok
        app.delete(manual.value)
        assertThat(weekSpend()).isEqualTo(50.rupees)
    }

    @Test
    fun setupLimits_areSilent_andInvalidAmountsRefused() = runTest {
        pay(500, ist("2026-12-12T09:00"))
        app.saveLimits(listOf(LimitEdit.SetAmount(PeriodType.DAY, 100.rupees)), silent = true)
        assertThat(app.alerts.limitAlerts).isEmpty()
        assertThat(setLimit(PeriodType.DAY, 0)).isEqualTo(Outcome.Err(DomainError.INVALID_AMOUNT))
    }

    @Test
    fun recoveredSms_alertsLikeANewOne() = runTest {
        weeklyOnly(100)
        app.receive("Sent Rs.200.00 From HDFC Bank A/C *0000 To X Ref 000000000077", origin = SmsOrigin.RECONCILE)
        assertThat(app.alerts.limitAlerts).hasSize(1)
    }
}
