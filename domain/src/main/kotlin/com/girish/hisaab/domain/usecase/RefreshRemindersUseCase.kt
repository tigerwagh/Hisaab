package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.handler.ReminderScheduler
import com.girish.hisaab.domain.policy.ReminderPolicy
import com.girish.hisaab.domain.repository.SettingsRepository
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.time.AppClock
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Schedules the next reminder, or cancels it when nothing needs a note (SPEC FR-R4). Safe to call any time. */
class RefreshRemindersUseCase @Inject constructor(
    private val txns: TxnRepository,
    private val settings: SettingsRepository,
    private val scheduler: ReminderScheduler,
    private val clock: AppClock,
) {
    suspend operator fun invoke() {
        val current = settings.settings.first()
        val next = ReminderPolicy.nextFireAt(
            now = clock.now().atZone(clock.zone()),
            oldestUnansweredAt = txns.needingNote().minOfOrNull { it.createdAt },
            lastReminderAt = current.lastReminderAt,
            interval = current.reminderInterval,
            nightPause = current.nightPause,
        )
        scheduler.schedule(next)
    }
}
