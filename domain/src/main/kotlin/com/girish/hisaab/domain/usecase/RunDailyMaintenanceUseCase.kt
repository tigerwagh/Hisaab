package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.handler.PaceAlertHandler
import com.girish.hisaab.domain.repository.RawSmsRepository
import com.girish.hisaab.domain.repository.SettingsRepository
import com.girish.hisaab.domain.time.AppClock
import kotlinx.coroutines.flow.first
import java.time.Duration
import javax.inject.Inject

/** The 20:00 job: recover missed SMS, check the pace, delete old SMS text (ARCHITECTURE §11). */
class RunDailyMaintenanceUseCase @Inject constructor(
    private val reconcile: ReconcileInboxUseCase,
    private val paceAlerts: PaceAlertHandler,
    private val rawSms: RawSmsRepository,
    private val settings: SettingsRepository,
    private val clock: AppClock,
) {
    suspend operator fun invoke() {
        reconcile()
        paceAlerts.check()
        val keep = Duration.ofDays(settings.settings.first().rawRetentionDays.toLong())
        rawSms.clearBodiesBefore(clock.now().minus(keep))
    }
}
