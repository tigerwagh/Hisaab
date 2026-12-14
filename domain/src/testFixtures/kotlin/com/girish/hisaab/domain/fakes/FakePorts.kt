package com.girish.hisaab.domain.fakes

import com.girish.hisaab.domain.handler.AlertNotifier
import com.girish.hisaab.domain.handler.ChangeReason
import com.girish.hisaab.domain.handler.LimitAlert
import com.girish.hisaab.domain.handler.PromptController
import com.girish.hisaab.domain.handler.ReminderScheduler
import com.girish.hisaab.domain.handler.TxnChangedHandler
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.Txn
import java.time.Instant

class FakeAlertNotifier : AlertNotifier {
    val limitAlerts = mutableListOf<LimitAlert>()
    val paceAlerts = mutableListOf<PaceForecast.WillCross>()

    override fun postLimit(alert: LimitAlert) {
        limitAlerts += alert
    }

    override fun postPace(forecast: PaceForecast.WillCross, limit: Money) {
        paceAlerts += forecast
    }
}

/** Also stands in for the app's prompt handler, so tests can see which transactions prompted. */
class FakePrompts :
    PromptController,
    TxnChangedHandler {
    val prompted = mutableListOf<Txn>()
    val dismissed = mutableListOf<Long>()
    val reminders = mutableListOf<List<Txn>>()
    val unreadable = mutableListOf<RawSms>()
    val cardPayments = mutableListOf<Money>()
    override val priority = 30

    override suspend fun onTxnChanged(txn: Txn, reason: ChangeReason) {
        if (reason == ChangeReason.NEW) prompted += txn
    }

    override fun dismiss(txnId: Long) {
        dismissed += txnId
    }

    override suspend fun remind(unanswered: List<Txn>) {
        reminders += unanswered
    }

    override fun notifyUnreadable(sms: RawSms) {
        unreadable += sms
    }

    override fun notifyCardPaymentReceived(smsId: Long, amount: Money) {
        cardPayments += amount
    }
}

class FakeReminderScheduler : ReminderScheduler {
    var scheduledAt: Instant? = null

    override fun schedule(at: Instant?) {
        scheduledAt = at
    }
}
