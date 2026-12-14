package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.constants.SmsConstants
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.SmsOrigin
import com.girish.hisaab.domain.model.fail
import com.girish.hisaab.domain.model.outcomeOf
import com.girish.hisaab.domain.repository.SettingsRepository
import com.girish.hisaab.domain.repository.SmsInbox
import com.girish.hisaab.domain.time.AppClock
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Finds HDFC SMS that never reached the app and handles them as new (SPEC FR-C8). Returns how many.
 *
 * Looks back at least 24 hours, and further if it hasn't run for longer than that. It never looks past the end of
 * setup, so old messages can't suddenly turn into notifications.
 */
class ReconcileInboxUseCase @Inject constructor(
    private val inbox: SmsInbox,
    private val settings: SettingsRepository,
    private val ingest: IngestSmsUseCase,
    private val clock: AppClock,
) {
    suspend operator fun invoke(): Outcome<Int> = outcomeOf {
        ingest.resumeUnprocessed()
        val current = settings.settings.first()
        val baseline = current.historyImportedAt ?: return Outcome.Ok(0)
        if (!inbox.canRead()) fail(DomainError.NO_PERMISSION)

        val startedAt = clock.now()
        val window = startedAt.minus(SmsConstants.RECONCILE_WINDOW)
        val since = maxOf(baseline, minOf(window, current.lastReconciledAt ?: baseline))
        val recovered = inbox.read(since, current.senderAllowlist, SmsOrigin.RECONCILE)
            .filter { it.receivedAt <= startedAt.minus(SmsConstants.LIVE_GRACE) }
            .count { ingest(it) in RECOVERED }
        settings.update { it.copy(lastReconciledAt = startedAt) }
        recovered
    }

    private companion object {
        val RECOVERED = setOf(IngestResult.CREATED, IngestResult.MERGED, IngestResult.UNREADABLE, IngestResult.INFO)
    }
}
