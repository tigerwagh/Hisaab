package com.girish.hisaab

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.Configuration
import com.girish.hisaab.di.ApplicationScope
import com.girish.hisaab.domain.usecase.ReconcileInboxUseCase
import com.girish.hisaab.domain.usecase.RefreshRemindersUseCase
import com.girish.hisaab.notify.NotificationFactory
import com.girish.hisaab.work.WorkScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class HisaabApp :
    Application(),
    Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var notifications: NotificationFactory

    @Inject lateinit var scheduler: WorkScheduler

    @Inject lateinit var reconcile: ReconcileInboxUseCase

    @Inject lateinit var refreshReminders: RefreshRemindersUseCase

    @Inject @ApplicationScope
    lateinit var scope: CoroutineScope

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        notifications.createChannels()
        scheduler.scheduleDaily()
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) = catchUp()
            },
        )
    }

    /** Every time the app opens: recover missed SMS and make sure the reminder is set (SPEC FR-C8). */
    private fun catchUp() {
        scope.launch {
            reconcile()
            refreshReminders()
        }
    }
}
