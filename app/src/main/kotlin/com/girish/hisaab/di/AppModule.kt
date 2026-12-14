package com.girish.hisaab.di

import android.content.Context
import androidx.work.WorkManager
import com.girish.hisaab.core.util.SystemClock
import com.girish.hisaab.domain.handler.AlertNotifier
import com.girish.hisaab.domain.handler.LimitAlertHandler
import com.girish.hisaab.domain.handler.PaceAlertHandler
import com.girish.hisaab.domain.handler.PromptController
import com.girish.hisaab.domain.handler.ReminderHandler
import com.girish.hisaab.domain.handler.ReminderScheduler
import com.girish.hisaab.domain.handler.TxnChangedHandler
import com.girish.hisaab.domain.repository.SmsInbox
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.ingest.AndroidSmsInbox
import com.girish.hisaab.notify.AndroidAlertNotifier
import com.girish.hisaab.notify.PromptNotifier
import com.girish.hisaab.work.WorkScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
annotation class ApplicationScope

@Qualifier
annotation class IoDispatcher

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    fun clock(): AppClock = SystemClock

    @Provides
    @IoDispatcher
    fun io(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    @ApplicationScope
    fun scope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    fun workManager(@ApplicationContext context: Context): WorkManager = WorkManager.getInstance(context)
}

@Module
@InstallIn(SingletonComponent::class)
interface PortModule {
    @Binds fun inbox(impl: AndroidSmsInbox): SmsInbox

    @Binds fun alerts(impl: AndroidAlertNotifier): AlertNotifier

    @Binds fun prompts(impl: PromptNotifier): PromptController

    @Binds fun reminders(impl: WorkScheduler): ReminderScheduler
}

/** Everything that reacts to a transaction change. Release 2 adds its handlers here (ARCHITECTURE §12). */
@Module
@InstallIn(SingletonComponent::class)
interface HandlerModule {
    @Binds @IntoSet
    fun limits(impl: LimitAlertHandler): TxnChangedHandler

    @Binds @IntoSet
    fun pace(impl: PaceAlertHandler): TxnChangedHandler

    @Binds @IntoSet
    fun prompt(impl: PromptNotifier): TxnChangedHandler

    @Binds @IntoSet
    fun reminder(impl: ReminderHandler): TxnChangedHandler
}
