package com.girish.hisaab.notify

import android.content.Context
import com.girish.hisaab.R
import com.girish.hisaab.core.constants.NotificationChannels
import com.girish.hisaab.core.constants.NotificationIds
import com.girish.hisaab.domain.constants.ReminderConstants
import com.girish.hisaab.domain.handler.ChangeReason
import com.girish.hisaab.domain.handler.PromptController
import com.girish.hisaab.domain.handler.TxnChangedHandler
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnSource
import com.girish.hisaab.domain.model.TxnStatus
import com.girish.hisaab.domain.policy.LimitEvaluator
import com.girish.hisaab.domain.repository.SettingsRepository
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.usecase.ObserveLimitUsageUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.Duration
import javax.inject.Inject

/** Asks "What was this for?" after every transaction. @see "SPEC FR-N, FR-R3" */
@Suppress("LongParameterList") // Gathers everything a prompt shows.
class PromptNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val factory: NotificationFactory,
    private val text: NotificationText,
    private val poster: NotificationPoster,
    private val txns: TxnRepository,
    private val settings: SettingsRepository,
    private val limitUsage: ObserveLimitUsageUseCase,
    private val clock: AppClock,
) : TxnChangedHandler,
    PromptController {
    /** After the limit check, so the prompt can show the over-limit line. */
    override val priority = 30

    override suspend fun onTxnChanged(txn: Txn, reason: ChangeReason) {
        val isShowing = poster.isShowing(NotificationIds.forTxn(txn.id))
        when {
            reason == ChangeReason.NEW && txn.source == TxnSource.MANUAL -> Unit

            !txn.needsNote && (reason == ChangeReason.NEW || (isShowing && txn.status == TxnStatus.FAILED)) -> info(txn)

            !txn.needsNote -> if (isShowing) dismiss(txn.id)

            reason == ChangeReason.NEW -> {
                val isBurst = poster.promptsSince(clock.now().minus(BURST_WINDOW)).size >= BURST_SIZE
                prompt(txn, silent = isBurst)
                if (isBurst) postBurstSummary()
            }

            isShowing -> prompt(txn, silent = true)
        }
    }

    private suspend fun prompt(txn: Txn, silent: Boolean, channel: String = NotificationChannels.PAYMENTS) {
        val current = settings.settings.first()
        val overLimit = if (txn.isDebit) LimitEvaluator.biggestOvershoot(limitUsage().first()) else null
        val extra = PromptContext(
            overLimitLine = overLimit?.let(text::overLimit),
            linkedDebit = txn.offsetsTxnId?.let { txns.get(it) },
            quickNotes = current.quickNotes,
            showOnLockScreen = current.showDetailsOnLockScreen,
            silent = silent,
            channel = channel,
        )
        poster.post(NotificationIds.forTxn(txn.id), factory.prompt(txn, extra))
    }

    private suspend fun info(txn: Txn) {
        val show = showOnLockScreen()
        val notification = if (txn.creditType == CreditType.REVERSAL) {
            factory.reversal(txn, txn.offsetsTxnId?.let { txns.get(it) }, show)
        } else {
            factory.failed(txn, show)
        }
        poster.post(NotificationIds.forTxn(txn.id), notification)
    }

    /** Many SMS at once, e.g. after the phone was off: one sound, one group (SPEC FR-N9). */
    private suspend fun postBurstSummary() = poster.post(
        NotificationIds.PROMPT_SUMMARY,
        factory.summary(
            title = text.newTransactions(poster.promptsSince().size),
            body = context.getString(R.string.notify_burst_text),
            channel = NotificationChannels.PAYMENTS,
            silent = true,
            showOnLockScreen = showOnLockScreen(),
        ),
    )

    override suspend fun remind(unanswered: List<Txn>) {
        if (unanswered.size <= ReminderConstants.MAX_INDIVIDUAL_PROMPTS) {
            unanswered.forEach { prompt(it, silent = true, channel = NotificationChannels.REMINDERS) }
        }
        val summary = factory.summary(
            title = text.needNotes(unanswered.size),
            body = context.getString(R.string.notify_burst_text),
            channel = NotificationChannels.REMINDERS,
            silent = false,
            showOnLockScreen = showOnLockScreen(),
        )
        poster.post(NotificationIds.PROMPT_SUMMARY, summary)
    }

    override fun dismiss(txnId: Long) {
        val id = NotificationIds.forTxn(txnId)
        poster.cancel(id)
        if ((poster.promptsSince() - id).isEmpty()) poster.cancel(NotificationIds.PROMPT_SUMMARY)
    }

    override fun notifyUnreadable(sms: RawSms) =
        poster.post(NotificationIds.forSms(sms.id), factory.unreadable(sms))

    /** The amount stays hidden on the lock screen: this can't wait for the settings to load. */
    override fun notifyCardPaymentReceived(smsId: Long, amount: Money) =
        poster.post(NotificationIds.forSms(smsId), factory.cardPayment(amount, showOnLockScreen = false))

    private suspend fun showOnLockScreen() = settings.settings.first().showDetailsOnLockScreen

    private companion object {
        val BURST_WINDOW: Duration = Duration.ofSeconds(60)
        const val BURST_SIZE = 3
    }
}
