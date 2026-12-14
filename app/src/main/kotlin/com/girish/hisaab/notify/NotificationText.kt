package com.girish.hisaab.notify

import android.content.Context
import com.girish.hisaab.R
import com.girish.hisaab.domain.handler.LimitAlert
import com.girish.hisaab.domain.model.AlertLevel
import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.LimitUsage
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnStatus
import com.girish.hisaab.domain.util.format
import com.girish.hisaab.ui.util.dayText
import com.girish.hisaab.ui.util.label
import com.girish.hisaab.ui.util.monthName
import com.girish.hisaab.ui.util.shortDate
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** The words in notifications (SPEC §8.5). */
class NotificationText @Inject constructor(@param:ApplicationContext private val context: Context) {
    fun title(txn: Txn): String {
        val amount = txn.amount.format()
        val payee = txn.payeeLabel
        return when {
            txn.status == TxnStatus.FAILED ->
                withPayee(R.string.notify_failed_title_payee, R.string.notify_failed_title, amount, payee)

            txn.creditType == CreditType.REVERSAL -> context.getString(R.string.notify_reversal_title, amount)

            txn.channel == Channel.ATM && txn.isDebit -> context.getString(R.string.notify_atm_title, amount)

            txn.isDebit -> withPayee(R.string.notify_debit_title, R.string.notify_debit_title_no_payee, amount, payee)

            txn.creditType == CreditType.REFUND ->
                withPayee(R.string.notify_refund_title, R.string.notify_refund_title_no_payee, amount, payee)

            else -> withPayee(R.string.notify_credit_title, R.string.notify_credit_title_no_payee, amount, payee)
        }
    }

    private fun withPayee(withName: Int, without: Int, amount: String, payee: String?): String =
        if (payee == null) context.getString(without, amount) else context.getString(withName, amount, payee)

    fun linkedTo(debit: Txn): String =
        context.getString(R.string.notify_refund_linked, debit.amount.format(), shortDate(debit.occurredAt))

    fun reversalOf(original: Txn?): String = if (original == null) {
        context.getString(R.string.notify_reversal_text)
    } else {
        val payee = original.payeeLabel ?: context.getString(R.string.unknown_payee)
        context.getString(R.string.notify_reversal_text_linked, payee, shortDate(original.occurredAt))
    }

    fun cardPaymentTitle(amount: Money): String =
        context.getString(R.string.notify_card_payment_title, amount.format())

    /** "⚠ ₹350 over weekly limit" (SPEC FR-N7) */
    fun overLimit(usage: LimitUsage): String {
        val overshoot = usage.overshoot ?: Money.ZERO
        val name = context.getString(usage.setting.period.label)
        return if (overshoot.isPositive) {
            context.getString(R.string.notify_over_limit, overshoot.format(), name.lowercase())
        } else {
            context.getString(R.string.notify_at_limit, name)
        }
    }

    fun limitTitle(alert: LimitAlert): String {
        val name = context.getString(alert.period.type.label)
        val isBreach = alert.level == AlertLevel.BREACH
        return when {
            alert.isPast && isBreach -> context.getString(R.string.notify_limit_past, pastName(alert))
            alert.isPast -> context.getString(R.string.notify_limit_past_warning, pastName(alert))
            isBreach -> context.getString(R.string.notify_limit_crossed, name)
            else -> context.getString(R.string.notify_limit_warning, name.lowercase())
        }
    }

    fun limitBody(alert: LimitAlert): String {
        val total = alert.total.format()
        val limit = alert.limit.format()
        return when {
            alert.isPast -> context.getString(R.string.notify_limit_past_text, total, limit)

            alert.level == AlertLevel.BREACH ->
                context.getString(
                    R.string.notify_limit_crossed_text,
                    total,
                    limit,
                    (alert.total - alert.limit).format(),
                )

            else -> context.getString(
                R.string.notify_limit_warning_text,
                total,
                limit,
                (alert.limit - alert.total).format(),
            )
        }
    }

    private fun pastName(alert: LimitAlert): String {
        val first = alert.period.firstDay
        return when (alert.period.type) {
            PeriodType.DAY -> context.dayText(first)
            PeriodType.WEEK -> "${shortDate(first)} – ${shortDate(first.plusDays(DAYS_TO_SUNDAY))}"
            PeriodType.MONTH -> monthName(first)
        }
    }

    fun paceBody(forecast: PaceForecast.WillCross, limit: Money): String = context.getString(
        R.string.notify_pace_text,
        forecast.dailyPace.format(),
        limit.format(),
        shortDate(forecast.crossDate),
    )

    fun newTransactions(count: Int): String =
        context.resources.getQuantityString(R.plurals.notify_burst_title, count, count)

    fun needNotes(count: Int): String =
        context.resources.getQuantityString(R.plurals.notify_reminder_title, count, count)

    private companion object {
        const val DAYS_TO_SUNDAY = 6L
    }
}
