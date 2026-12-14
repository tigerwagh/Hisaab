package com.girish.hisaab.work

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.girish.hisaab.core.constants.WorkNames
import com.girish.hisaab.domain.handler.ReminderScheduler
import com.girish.hisaab.domain.time.AppClock
import dagger.Lazy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import javax.inject.Inject

/** The only class that talks to WorkManager. */
class WorkScheduler @Inject constructor(private val workManager: Lazy<WorkManager>, private val clock: AppClock) :
    ReminderScheduler {
    override fun schedule(at: Instant?) {
        if (at == null) {
            workManager.get().cancelUniqueWork(WorkNames.REMINDER)
            return
        }
        val delay = Duration.between(clock.now(), at).coerceAtLeast(Duration.ZERO)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>().setInitialDelay(delay).build()
        workManager.get().enqueueUniqueWork(WorkNames.REMINDER, ExistingWorkPolicy.REPLACE, request)
    }

    fun scheduleDaily() {
        val now = clock.now().atZone(clock.zone())
        val today = now.with(DAILY_TIME)
        val next = if (today > now) today else today.plusDays(1)
        val request = PeriodicWorkRequestBuilder<DailyWorker>(Duration.ofDays(1))
            .setInitialDelay(Duration.between(now, next))
            .build()
        workManager.get().enqueueUniquePeriodicWork(WorkNames.DAILY, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun catchUp() {
        val request = OneTimeWorkRequestBuilder<CatchUpWorker>().build()
        workManager.get().enqueueUniqueWork(WorkNames.CATCH_UP, ExistingWorkPolicy.KEEP, request)
    }

    /** Emits the number of changed transactions once it's done, or -1 if it failed. */
    fun reprocess(): Flow<Int> {
        val request = OneTimeWorkRequestBuilder<ReprocessWorker>().build()
        workManager.get().enqueueUniqueWork(WorkNames.REPROCESS, ExistingWorkPolicy.REPLACE, request)
        return workManager.get().getWorkInfoByIdFlow(request.id)
            .mapNotNull { info -> info?.takeIf { it.state.isFinished }?.outputData?.getInt(ReprocessWorker.COUNT, -1) }
    }

    private companion object {
        val DAILY_TIME: LocalTime = LocalTime.of(20, 0)
    }
}
