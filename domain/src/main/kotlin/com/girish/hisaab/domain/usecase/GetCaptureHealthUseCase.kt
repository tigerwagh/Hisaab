package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.repository.RawSmsRepository
import com.girish.hisaab.domain.time.AppClock
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

data class CaptureHealth(val lastSmsAt: Instant?, val recoveredThisWeek: Int, val inboxChecked: Boolean) {
    /** One or two late SMS are normal. More means the phone is blocking the app (SPEC edge case E17). */
    val isHealthy: Boolean get() = inboxChecked && recoveredThisWeek < TOO_MANY_RECOVERED

    private companion object {
        const val TOO_MANY_RECOVERED = 3
    }
}

/** Catches up with the SMS inbox, then reports whether live capture is working (SPEC FR-U8). */
class GetCaptureHealthUseCase @Inject constructor(
    private val reconcile: ReconcileInboxUseCase,
    private val rawSms: RawSmsRepository,
    private val clock: AppClock,
) {
    suspend operator fun invoke(): CaptureHealth {
        val result = reconcile()
        return CaptureHealth(
            lastSmsAt = rawSms.observeLatest().first()?.receivedAt,
            recoveredThisWeek = rawSms.countRecoveredSince(clock.now().minus(WEEK)),
            inboxChecked = result is Outcome.Ok,
        )
    }

    private companion object {
        val WEEK: Duration = Duration.ofDays(7)
    }
}
