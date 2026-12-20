package com.girish.hisaab.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.girish.hisaab.R
import com.girish.hisaab.core.constants.NotificationChannels
import com.girish.hisaab.domain.handler.LimitAlert
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.ui.navigation.LaunchTarget
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Extra facts a prompt shows besides the transaction itself. */
data class PromptContext(
    val overLimitLine: String? = null,
    val linkedDebit: Txn? = null,
    val quickNotes: List<String> = emptyList(),
    val showOnLockScreen: Boolean = false,
    val silent: Boolean = false,
    val channel: String = NotificationChannels.PAYMENTS,
)

/** Builds every notification, so they look the same and are all redacted on the lock screen (SPEC §8.5). */
@Singleton
class NotificationFactory @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val text: NotificationText,
    private val actions: NotificationActions,
) {
    fun createChannels() {
        val high = NotificationManager.IMPORTANCE_HIGH
        val normal = NotificationManager.IMPORTANCE_DEFAULT
        NotificationManagerCompat.from(context).createNotificationChannels(
            listOf(
                channel(
                    NotificationChannels.PAYMENTS,
                    R.string.channel_name_payments,
                    R.string.channel_desc_payments,
                    high,
                ),
                channel(NotificationChannels.INFO, R.string.channel_name_info, R.string.channel_desc_info, normal),
                channel(NotificationChannels.LIMITS, R.string.channel_name_limits, R.string.channel_desc_limits, high),
                channel(NotificationChannels.PACE, R.string.channel_name_pace, R.string.channel_desc_pace, normal),
                channel(
                    NotificationChannels.REMINDERS,
                    R.string.channel_name_reminders,
                    R.string.channel_desc_reminders,
                    normal,
                ),
            ),
        )
    }

    private fun channel(id: String, @StringRes name: Int, @StringRes about: Int, importance: Int) =
        NotificationChannel(id, context.getString(name), importance).apply { description = context.getString(about) }

    /**
     * "₹250 paid to SWIGGY · What was this for?" (SPEC FR-N2, FR-N3). An expense needs a category too, which a
     * reply box can't ask for, so its button opens the note sheet instead (SPEC FR-K3). Others keep the reply box.
     */
    fun prompt(txn: Txn, extra: PromptContext): Notification {
        val lines = listOfNotNull(
            extra.linkedDebit?.let(text::linkedTo),
            context.getString(R.string.note_question),
            extra.overLimitLine,
        )
        val builder = base(extra.channel, text.title(txn), lines.joinToString(" · "), extra.showOnLockScreen)
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
            .setContentIntent(open(LaunchTarget.Note(txn.id)))
            .setGroup(NotificationChannels.GROUP_PROMPTS)
            .setGroupAlertBehavior(
                if (extra.silent) NotificationCompat.GROUP_ALERT_SUMMARY else NotificationCompat.GROUP_ALERT_ALL,
            )
            .setWhen(txn.occurredAt.toEpochMilli())
            .setShowWhen(true)
            .setSilent(extra.silent)
            .addAction(if (txn.needsCategory) details(txn) else actions.reply(txn.id, extra.quickNotes))
        if (txn.isCredit) {
            val label = if (txn.offsetsTxnId == null) R.string.notify_money_back else R.string.notify_change_link
            builder.addAction(0, context.getString(label), open(LaunchTarget.Link(txn.id)))
        }
        return builder.addAction(actions.later(txn.id)).build()
    }

    private fun details(txn: Txn) = NotificationCompat.Action(
        R.drawable.ic_edit_note,
        context.getString(R.string.add_details),
        open(LaunchTarget.Note(txn.id)),
    )

    /** One line above several prompts, for bursts and reminders (SPEC FR-N9, FR-R3). */
    fun summary(
        title: String,
        body: String,
        channel: String,
        silent: Boolean,
        showOnLockScreen: Boolean,
    ): Notification =
        base(channel, title, body, showOnLockScreen)
            .setContentIntent(open(LaunchTarget.NeedsNote))
            .setGroup(NotificationChannels.GROUP_PROMPTS)
            .setGroupSummary(true)
            .setSilent(silent)
            .build()

    fun saved(txn: Txn): Notification =
        base(NotificationChannels.PAYMENTS, text.title(txn), context.getString(R.string.notify_saved), false)
            .setGroup(NotificationChannels.GROUP_PROMPTS)
            .setSilent(true)
            .setTimeoutAfter(SAVED_VISIBLE_MS)
            .build()

    fun failed(txn: Txn, showOnLockScreen: Boolean): Notification =
        info(
            text.title(txn),
            context.getString(R.string.notify_not_counted),
            LaunchTarget.Detail(txn.id),
            showOnLockScreen,
        )

    fun reversal(txn: Txn, original: Txn?, showOnLockScreen: Boolean): Notification =
        info(text.title(txn), text.reversalOf(original), LaunchTarget.Detail(txn.id), showOnLockScreen)

    fun cardPayment(amount: Money, showOnLockScreen: Boolean): Notification = info(
        text.cardPaymentTitle(amount),
        context.getString(R.string.notify_card_payment_text),
        LaunchTarget.Home,
        showOnLockScreen,
    )

    fun unreadable(sms: RawSms): Notification = info(
        context.getString(R.string.notify_unreadable_title),
        context.getString(R.string.notify_unreadable_text),
        LaunchTarget.Unreadable(sms.id),
        showOnLockScreen = true, // Says nothing about the payment.
    )

    private fun info(title: String, body: String, target: LaunchTarget, showOnLockScreen: Boolean) =
        base(NotificationChannels.INFO, title, body, showOnLockScreen).setContentIntent(open(target)).build()

    fun limit(alert: LimitAlert): Notification = alert(
        NotificationChannels.LIMITS,
        text.limitTitle(alert),
        text.limitBody(alert),
    )

    fun pace(forecast: PaceForecast.WillCross, limit: Money): Notification = alert(
        NotificationChannels.PACE,
        context.getString(R.string.notify_pace_title),
        text.paceBody(forecast, limit),
    )

    private fun alert(channel: String, title: String, body: String): Notification {
        val openHome = open(LaunchTarget.Home)
        return base(channel, title, body, showOnLockScreen = false)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openHome)
            .addAction(0, context.getString(R.string.action_open), openHome)
            .build()
    }

    private fun base(channel: String, title: String, body: String, showOnLockScreen: Boolean) =
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_currency_rupee)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(
                if (channel == NotificationChannels.PAYMENTS || channel == NotificationChannels.LIMITS) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                },
            )
            .setVisibility(
                if (showOnLockScreen) NotificationCompat.VISIBILITY_PUBLIC else NotificationCompat.VISIBILITY_PRIVATE,
            )
            .setPublicVersion(redacted(channel))

    /** What the lock screen shows until the phone is unlocked (SPEC FR-N8). */
    private fun redacted(channel: String): Notification {
        val isAlert = channel == NotificationChannels.LIMITS || channel == NotificationChannels.PACE
        val title = if (isAlert) R.string.app_name else R.string.notify_locked_title
        val body = if (isAlert) R.string.notify_locked_alert else R.string.notify_locked_text
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_currency_rupee)
            .setContentTitle(context.getString(title))
            .setContentText(context.getString(body))
            .build()
    }

    private fun open(target: LaunchTarget): PendingIntent = PendingIntent.getActivity(
        context,
        target.hashCode(),
        target.toIntent(context),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val SAVED_VISIBLE_MS = 2_000L
    }
}
