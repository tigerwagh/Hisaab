package com.girish.hisaab.domain.fakes

import com.girish.hisaab.domain.handler.LimitAlertHandler
import com.girish.hisaab.domain.handler.OffsetLinker
import com.girish.hisaab.domain.handler.PaceAlertHandler
import com.girish.hisaab.domain.handler.ReminderHandler
import com.girish.hisaab.domain.handler.TxnChangeDispatcher
import com.girish.hisaab.domain.model.IncomingSms
import com.girish.hisaab.domain.model.SmsOrigin
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.sms.ParserRegistry
import com.girish.hisaab.domain.usecase.AddManualTxnUseCase
import com.girish.hisaab.domain.usecase.ChangeTypeUseCase
import com.girish.hisaab.domain.usecase.DeleteManualTxnUseCase
import com.girish.hisaab.domain.usecase.EditTxnUseCase
import com.girish.hisaab.domain.usecase.ImportHistoryUseCase
import com.girish.hisaab.domain.usecase.IngestResult
import com.girish.hisaab.domain.usecase.IngestSmsUseCase
import com.girish.hisaab.domain.usecase.LinkOffsetUseCase
import com.girish.hisaab.domain.usecase.ObserveInsightsUseCase
import com.girish.hisaab.domain.usecase.ObservePaceUseCase
import com.girish.hisaab.domain.usecase.ReconcileInboxUseCase
import com.girish.hisaab.domain.usecase.RefreshRemindersUseCase
import com.girish.hisaab.domain.usecase.ReprocessSmsUseCase
import com.girish.hisaab.domain.usecase.SaveDetailsUseCase
import com.girish.hisaab.domain.usecase.SaveLimitsUseCase
import com.girish.hisaab.domain.usecase.SendReminderUseCase
import java.time.Instant

/** The whole domain wired to fakes, for tests that follow a user flow from SMS to alert. */
class TestApp(parsers: ParserRegistry = ParserRegistry()) {
    val clock = FakeClock()
    val txns = FakeTxnRepository()
    val rawSms = FakeRawSmsRepository()
    val limits = FakeLimitRepository()
    val alertLog = FakeAlertLogRepository()
    val settings = FakeSettingsRepository()
    val inbox = FakeSmsInbox()
    val alerts = FakeAlertNotifier()
    val prompts = FakePrompts()
    val reminders = FakeReminderScheduler()

    private val runner = FakeTransactionRunner
    private val linker = OffsetLinker(txns, clock)
    val refreshReminders = RefreshRemindersUseCase(txns, settings, reminders, clock)
    val limitAlerts = LimitAlertHandler(limits, txns, txns, alertLog, alerts, clock)
    val paceAlerts = PaceAlertHandler(ObservePaceUseCase(limits, txns, clock), limits, alertLog, alerts, clock)
    private val dispatcher =
        TxnChangeDispatcher(setOf(prompts, ReminderHandler(refreshReminders), paceAlerts, limitAlerts))

    val ingest =
        IngestSmsUseCase(settings, rawSms, txns, runner, parsers, linker, dispatcher, prompts, clock)
    val reprocess = ReprocessSmsUseCase(rawSms, txns, runner, parsers, linker, dispatcher, clock)
    val reconcile = ReconcileInboxUseCase(inbox, settings, ingest, clock)
    val importHistory = ImportHistoryUseCase(inbox, settings, ingest, limitAlerts, clock)
    val saveDetails = SaveDetailsUseCase(txns, prompts, refreshReminders, clock)
    val insights = ObserveInsightsUseCase(txns, clock)
    val sendReminder = SendReminderUseCase(reconcile, txns, settings, prompts, refreshReminders, clock)
    val link = LinkOffsetUseCase(txns, linker, runner, dispatcher)
    val changeType = ChangeTypeUseCase(txns, linker, runner, dispatcher, clock)
    val addManual = AddManualTxnUseCase(txns, rawSms, runner, dispatcher, clock)
    val edit = EditTxnUseCase(txns, dispatcher, clock)
    val delete = DeleteManualTxnUseCase(txns, dispatcher)
    val saveLimits = SaveLimitsUseCase(limits, limitAlerts)

    suspend fun receive(
        body: String,
        at: Instant = clock.now(),
        origin: SmsOrigin = SmsOrigin.LIVE,
        sender: String = "JD-HDFCBK-S",
    ): IngestResult = ingest(IncomingSms(sender, body, at, at, subId = 1, origin = origin))

    val lastTxn: Txn get() = txns.rows.value.last()
}
