package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.builders.aDebit
import com.girish.hisaab.domain.fakes.TestApp
import com.girish.hisaab.domain.fakes.ist
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.ReminderInterval
import com.girish.hisaab.domain.model.SmsOrigin
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Duration

/** SPEC flow F3, the daily job and the health check. */
class ReminderFlowTest {
    private val app = TestApp()

    private suspend fun pay(ref: Int) =
        app.receive("Sent Rs.10.00 From HDFC Bank A/C *0000 To SHOP Ref ${"%012d".format(ref)}")

    @Test
    fun flowF3_remindsEveryHourUntilNothingIsLeft() = runTest {
        pay(1)
        app.clock.advance(Duration.ofMinutes(50))
        pay(2)
        assertThat(app.reminders.scheduledAt).isEqualTo(ist("2026-12-12T15:30")) // a second payment doesn't delay it

        app.clock.current = ist("2026-12-12T15:30")
        app.sendReminder()
        assertThat(app.prompts.reminders.single()).hasSize(2)
        assertThat(app.reminders.scheduledAt).isEqualTo(ist("2026-12-12T16:30"))

        app.saveDetails(1, "a", Category.FOOD)
        app.saveDetails(2, "b", Category.DRINKS)
        assertThat(app.reminders.scheduledAt).isNull()
        app.sendReminder()
        assertThat(app.prompts.reminders).hasSize(1)
    }

    @Test
    fun lateJobDuringTheNight_waitsForMorning() = runTest {
        pay(1)
        app.clock.current = ist("2026-12-12T22:05")
        app.sendReminder()
        assertThat(app.prompts.reminders).isEmpty()
        assertThat(app.reminders.scheduledAt).isEqualTo(ist("2026-12-13T08:00"))
    }

    @Test
    fun updateSettings_reschedules() = runTest {
        pay(1)
        UpdateSettingsUseCase(app.settings, app.refreshReminders)
            .invoke { it.copy(reminderInterval = ReminderInterval.Off) }
        assertThat(app.reminders.scheduledAt).isNull()
        assertThat(ObserveSettingsUseCase(app.settings)().first().reminderInterval).isEqualTo(ReminderInterval.Off)
    }

    @Test
    fun dailyMaintenance_clearsOldSmsText() = runTest {
        pay(1)
        app.clock.advance(Duration.ofDays(181))
        RunDailyMaintenanceUseCase(app.reconcile, app.paceAlerts, app.rawSms, app.settings, app.clock)()
        assertThat(app.rawSms.rows.value.single().body).isNull()
        assertThat(app.txns.rows.value).hasSize(1)
    }

    @Test
    fun captureHealth_turnsBadWhenSmsKeepNeedingRecovery() = runTest {
        val health = GetCaptureHealthUseCase(app.reconcile, app.rawSms, app.clock)
        assertThat(health().isHealthy).isTrue()
        repeat(3) {
            app.receive("Sent Rs.10.00 To X Ref ${"%012d".format(it)}", origin = SmsOrigin.RECONCILE)
        }
        assertThat(health()).isEqualTo(CaptureHealth(app.clock.now(), recoveredThisWeek = 3, inboxChecked = true))
        assertThat(health().isHealthy).isFalse()
    }

    @Test
    fun observers_combineWhatScreensNeed() = runTest {
        pay(1)
        app.receive("Money paid! Balance Rs.500.00")
        val needsNote = ObserveNeedsNoteUseCase(app.txns, app.rawSms)().first()
        assertThat(needsNote.count).isEqualTo(2)
        assertThat(GetRawSmsUseCase(app.rawSms)(2)?.id).isEqualTo(2)

        val detail = ObserveTxnDetailUseCase(app.txns, app.rawSms)(1).first()
        assertThat(detail?.sms).hasSize(1)
        assertThat(ObserveTxnDetailUseCase(app.txns, app.rawSms)(99).first()).isNull()

        val list = ObserveTxnListUseCase(app.txns)(aDebit().direction, " sho ").first()
        assertThat(list).hasSize(1)
        assertThat(ObserveRecentTxnsUseCase(app.txns)(5).first()).hasSize(1)
        val credit = com.girish.hisaab.domain.builders.aCredit(at = app.clock.now())
        assertThat(FindOffsetCandidatesUseCase(app.txns)(credit)).hasSize(1)
        assertThat(app.reprocess()).isEqualTo(Outcome.Ok(0))
    }
}
