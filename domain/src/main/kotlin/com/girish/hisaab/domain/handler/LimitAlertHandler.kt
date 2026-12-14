package com.girish.hisaab.domain.handler

import com.girish.hisaab.domain.model.AlertRecord
import com.girish.hisaab.domain.model.LimitSetting
import com.girish.hisaab.domain.model.Period
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.policy.LimitEvaluator
import com.girish.hisaab.domain.repository.AlertLogRepository
import com.girish.hisaab.domain.repository.LimitRepository
import com.girish.hisaab.domain.repository.SpendRepository
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.util.periodOf
import javax.inject.Inject

/**
 * Checks limits after every change and posts each alert at most once.
 * @see "SPEC FR-L6–L12, ARCHITECTURE §10.5"
 */
class LimitAlertHandler @Inject constructor(
    private val limits: LimitRepository,
    private val spend: SpendRepository,
    private val txns: TxnRepository,
    private val alertLog: AlertLogRepository,
    private val notifier: AlertNotifier,
    private val clock: AppClock,
) : TxnChangedHandler {
    override val priority = 10

    override suspend fun onTxnChanged(txn: Txn, reason: ChangeReason) {
        // An offset lowers the spend of the debit it belongs to, so that debit's periods are checked.
        val debit = if (txn.isDebit) txn else txn.offsetsTxnId?.let { txns.get(it) } ?: return
        forEachLimit { setting ->
            val period = periodOf(debit.occurredAt, setting.period, clock.zone())
            // Only new or late SMS may alert about a finished period, not my own edits (SPEC FR-L9).
            val silent = isPast(period) && reason == ChangeReason.EDITED
            check(setting, period, silent)
        }
    }

    /** Current periods only: changing a limit never alerts about the past. */
    suspend fun onLimitsChanged(silent: Boolean = false) = forEachLimit { setting ->
        check(setting, periodOf(clock.now(), setting.period, clock.zone()), silent)
    }

    private suspend fun check(setting: LimitSetting, period: Period, silent: Boolean) {
        val limit = setting.effective ?: return
        val total = spend.countableSpend(period.start, period.end)
        val firedNow = LimitEvaluator.evaluate(limit, total).filter { reached ->
            alertLog.insertIfAbsent(
                AlertRecord(
                    reached.level.kind,
                    setting.period,
                    period.start,
                    reached.threshold,
                    clock.now(),
                    silent = silent,
                ),
            )
        }
        // One payment can jump past both levels. The higher one says it all.
        val highest = firedNow.maxByOrNull { it.level.percent } ?: return
        if (!silent) notifier.postLimit(LimitAlert(period, highest.level, total, limit, isPast(period)))
    }

    private fun isPast(period: Period) = period.end <= clock.now()

    private suspend fun forEachLimit(action: suspend (LimitSetting) -> Unit) =
        limits.get().all.filter { it.effective != null }.forEach { action(it) }
}
