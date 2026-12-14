package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.model.AlertLevel
import com.girish.hisaab.domain.model.LimitUsage
import com.girish.hisaab.domain.model.Money

/**
 * Decides which alert levels a total has reached. No database, clock or notifications.
 * @see "SPEC FR-L6–L8, ARCHITECTURE §10.5"
 */
object LimitEvaluator {
    data class Reached(val level: AlertLevel, val threshold: Money)

    fun evaluate(limit: Money, total: Money): List<Reached> = AlertLevel.entries
        .map { Reached(it, limit.percentOf(it.percent)) }
        .filter { total >= it.threshold }

    /** The limit exceeded by the most, for the over-limit line in prompts (SPEC FR-N7). */
    fun biggestOvershoot(usages: List<LimitUsage>): LimitUsage? =
        usages.filter { it.overshoot != null }.maxByOrNull { it.overshoot ?: Money.ZERO }
}
