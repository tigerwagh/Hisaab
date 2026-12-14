package com.girish.hisaab.domain.handler

import com.girish.hisaab.domain.model.AlertLevel
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.model.Period
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.Txn
import java.time.Instant

// What the domain asks the Android side to do. Implemented in app/, faked in tests.

data class LimitAlert(
    val period: Period,
    val level: AlertLevel,
    val total: Money,
    val limit: Money,
    val isPast: Boolean,
)

interface AlertNotifier {
    fun postLimit(alert: LimitAlert)

    fun postPace(forecast: PaceForecast.WillCross, limit: Money)
}

interface PromptController {
    /** Removes a transaction's notification, e.g. after its note was written in the app. */
    fun dismiss(txnId: Long)

    /** Shows the unanswered prompts again under one summary (SPEC FR-R3). */
    suspend fun remind(unanswered: List<Txn>)

    fun notifyUnreadable(sms: RawSms)

    fun notifyCardPaymentReceived(smsId: Long, amount: Money)
}

interface ReminderScheduler {
    /** Replaces the one pending reminder, or cancels it when [at] is null. */
    fun schedule(at: Instant?)
}
