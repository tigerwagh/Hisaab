package com.girish.hisaab.domain.handler

import com.girish.hisaab.domain.model.AlertKind
import com.girish.hisaab.domain.model.AlertRecord
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.policy.PacePolicy
import com.girish.hisaab.domain.repository.AlertLogRepository
import com.girish.hisaab.domain.repository.LimitRepository
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.time.today
import com.girish.hisaab.domain.usecase.ObservePaceUseCase
import com.girish.hisaab.domain.util.periodOf
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Warns early when this month's pace will break the monthly limit. @see "SPEC FR-F5, FR-F6" */
class PaceAlertHandler @Inject constructor(
    private val observePace: ObservePaceUseCase,
    private val limits: LimitRepository,
    private val alertLog: AlertLogRepository,
    private val notifier: AlertNotifier,
    private val clock: AppClock,
) : TxnChangedHandler {
    override val priority = 20

    override suspend fun onTxnChanged(txn: Txn, reason: ChangeReason) {
        if (txn.isDebit && reason == ChangeReason.NEW) check()
    }

    /** Also called once a day at 20:00. */
    suspend fun check() {
        val limit = limits.get().month.effective ?: return
        val today = clock.today()
        val forecast = observePace(today).first() as? PaceForecast.WillCross ?: return
        if (!PacePolicy.shouldNotify(forecast, today, lastAlert())) return

        val monthStart = periodOf(today, PeriodType.MONTH, clock.zone()).start
        alertLog.insertIfAbsent(
            AlertRecord(AlertKind.PACE, PeriodType.MONTH, monthStart, limit, clock.now(), forecast.crossDate),
        )
        notifier.postPace(forecast, limit)
    }

    private suspend fun lastAlert(): PacePolicy.LastAlert? = alertLog.lastPaceAlert()?.let { row ->
        row.forecastDate?.let { PacePolicy.LastAlert(row.firedAt.atZone(clock.zone()).toLocalDate(), it) }
    }
}
