package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.builders.rupees
import com.girish.hisaab.domain.model.AlertLevel.BREACH
import com.girish.hisaab.domain.model.AlertLevel.WARN
import com.girish.hisaab.domain.model.LimitMode
import com.girish.hisaab.domain.model.LimitSetting
import com.girish.hisaab.domain.model.LimitUsage
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PeriodType
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LimitEvaluatorTest {
    @Test
    fun evaluate_levelsAreReachedAtExactly80And100() {
        val cases = mapOf(
            1599.rupees to emptyList(),
            1600.rupees to listOf(WARN),
            1999.rupees to listOf(WARN),
            2000.rupees to listOf(WARN, BREACH),
            9000.rupees to listOf(WARN, BREACH),
        )
        cases.forEach { (total, levels) ->
            assertThat(LimitEvaluator.evaluate(2000.rupees, total).map { it.level }).isEqualTo(levels)
        }
    }

    @Test
    fun biggestOvershoot_picksTheLimitExceededMost() {
        val day = usage(PeriodType.DAY, limit = 100, spent = 150)
        val week = usage(PeriodType.WEEK, limit = 1000, spent = 1300)
        val month = usage(PeriodType.MONTH, limit = 9000, spent = 1300)

        assertThat(LimitEvaluator.biggestOvershoot(listOf(day, week, month))).isEqualTo(week)
        assertThat(LimitEvaluator.biggestOvershoot(listOf(month))).isNull()
        assertThat(LimitEvaluator.biggestOvershoot(listOf(LimitUsage(LimitSetting(PeriodType.DAY), 5.rupees)))).isNull()
    }

    @Test
    fun usage_percentAndOvershoot() {
        val usage = usage(PeriodType.WEEK, limit = 2000, spent = 2050)
        assertThat(usage.percent).isEqualTo(102)
        assertThat(usage.overshoot).isEqualTo(50.rupees)
        assertThat(Money.ZERO.asPercentOf(Money.ZERO)).isEqualTo(100)
    }

    private fun usage(type: PeriodType, limit: Int, spent: Int) =
        LimitUsage(LimitSetting(type, LimitMode.MANUAL, limit.rupees), spent.rupees)
}
