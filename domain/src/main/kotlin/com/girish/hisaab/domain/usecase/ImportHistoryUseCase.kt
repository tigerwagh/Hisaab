package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.constants.SmsConstants
import com.girish.hisaab.domain.handler.LimitAlertHandler
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.SmsOrigin
import com.girish.hisaab.domain.model.fail
import com.girish.hisaab.domain.model.outcomeOf
import com.girish.hisaab.domain.policy.BankSimDetector
import com.girish.hisaab.domain.repository.SettingsRepository
import com.girish.hisaab.domain.repository.SmsInbox
import com.girish.hisaab.domain.time.AppClock
import kotlinx.coroutines.flow.first
import java.time.Duration
import javax.inject.Inject

data class ImportSummary(val imported: Int, val unreadable: Int, val bankSimSubId: Int?)

/** Reads the last 3 months of HDFC SMS quietly: no prompts, alerts or required notes (SPEC FR-C5, FR-C7). */
class ImportHistoryUseCase @Inject constructor(
    private val inbox: SmsInbox,
    private val settings: SettingsRepository,
    private val ingest: IngestSmsUseCase,
    private val limitAlerts: LimitAlertHandler,
    private val clock: AppClock,
) {
    suspend operator fun invoke(): Outcome<ImportSummary> = outcomeOf {
        if (!inbox.canRead()) fail(DomainError.NO_PERMISSION)
        val startedAt = clock.now()
        val since = startedAt.minus(Duration.ofDays(SmsConstants.HISTORY_DAYS))
        val messages = inbox.read(since, settings.settings.first().senderAllowlist, SmsOrigin.HISTORY)
        val results = messages.map { ingest(it) }
        val bankSim = BankSimDetector.detect(messages.map { it.subId })
        settings.update {
            it.copy(
                historyImportedAt = it.historyImportedAt ?: startedAt,
                bankSimSubId = bankSim ?: it.bankSimSubId,
            )
        }
        // Remember levels that history already crossed, so they never alert (SPEC FR-L12).
        limitAlerts.onLimitsChanged(silent = true)
        ImportSummary(
            imported = results.count { it == IngestResult.CREATED },
            unreadable = results.count { it == IngestResult.UNREADABLE },
            bankSimSubId = bankSim,
        )
    }
}
