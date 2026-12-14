package com.girish.hisaab.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.usecase.ReconcileInboxUseCase
import com.girish.hisaab.domain.usecase.RefreshRemindersUseCase
import com.girish.hisaab.domain.usecase.ReprocessSmsUseCase
import com.girish.hisaab.domain.usecase.RunDailyMaintenanceUseCase
import com.girish.hisaab.domain.usecase.SendReminderUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Shows unanswered prompts again, then schedules its own next run (ARCHITECTURE ADR-005b). */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val sendReminder: SendReminderUseCase,
) : CoroutineWorker(context, params) {
    /** Rescheduling replaces this very job, which cancels it. NonCancellable lets it finish first. */
    override suspend fun doWork(): Result = withContext(NonCancellable) {
        sendReminder()
        Result.success()
    }
}

/** Once a day around 20:00. */
@HiltWorker
class DailyWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val maintenance: RunDailyMaintenanceUseCase,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        maintenance()
        return Result.success()
    }
}

/** After a restart or an app update. */
@HiltWorker
class CatchUpWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val reconcile: ReconcileInboxUseCase,
    private val refreshReminders: RefreshRemindersUseCase,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        reconcile()
        refreshReminders()
        return Result.success()
    }
}

/** Settings → Re-process SMS. */
@HiltWorker
class ReprocessWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val reprocess: ReprocessSmsUseCase,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = when (val outcome = reprocess()) {
        is Outcome.Ok -> Result.success(workDataOf(COUNT to outcome.value))
        is Outcome.Err -> Result.failure()
    }

    companion object {
        const val COUNT = "count"
    }
}
