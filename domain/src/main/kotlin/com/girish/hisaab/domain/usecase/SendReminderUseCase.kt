package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.handler.PromptController
import com.girish.hisaab.domain.policy.ReminderPolicy
import com.girish.hisaab.domain.repository.SettingsRepository
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.time.AppClock
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Runs when a reminder is due: recovers missed SMS, shows what still needs a note, schedules the next one. */
class SendReminderUseCase @Inject constructor(
    private val reconcile: ReconcileInboxUseCase,
    private val txns: TxnRepository,
    private val settings: SettingsRepository,
    private val prompts: PromptController,
    private val refreshReminders: RefreshRemindersUseCase,
    private val clock: AppClock,
) {
    suspend operator fun invoke() {
        reconcile()
        val unanswered = txns.needingNote()
        val now = clock.now().atZone(clock.zone())
        // Android may run the job late, so it can land inside the night pause.
        val isPaused = ReminderPolicy.pushOutOf(settings.settings.first().nightPause, now) != now
        if (unanswered.isNotEmpty() && !isPaused) {
            prompts.remind(unanswered)
            settings.update { it.copy(lastReminderAt = clock.now()) }
        }
        refreshReminders()
    }
}
