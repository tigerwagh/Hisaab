package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.constants.PaceConstants
import com.girish.hisaab.domain.model.LimitUsage
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.model.total
import com.girish.hisaab.domain.policy.PaceForecaster
import com.girish.hisaab.domain.repository.LimitRepository
import com.girish.hisaab.domain.repository.SpendRepository
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.time.days
import com.girish.hisaab.domain.util.periodOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import java.time.LocalDate
import javax.inject.Inject

/** How much of each limit is used in the current day, week and month. */
class ObserveLimitUsageUseCase @Inject constructor(
    private val limits: LimitRepository,
    private val spend: SpendRepository,
    private val clock: AppClock,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<List<LimitUsage>> = clock.days().flatMapLatest { today ->
        val totals = PeriodType.entries.map { type ->
            val period = periodOf(today, type, clock.zone())
            spend.observeCountableSpend(period.start, period.end)
        }
        combine(limits.observe(), combine(totals) { it.toList() }) { settings, spent ->
            PeriodType.entries.mapIndexed { index, type -> LimitUsage(settings[type], spent[index]) }
        }
    }
}

/** This month's forecast, or null when there's no monthly limit (SPEC FR-F1). */
class ObservePaceUseCase @Inject constructor(
    private val limits: LimitRepository,
    private val spend: SpendRepository,
    private val clock: AppClock,
) {
    operator fun invoke(today: LocalDate): Flow<PaceForecast?> {
        val zone = clock.zone()
        val firstDay = today.minusDays(PaceConstants.LOOKBACK_DAYS.toLong())
        val month = periodOf(today, PeriodType.MONTH, zone)
        val lookback = spend.observeCountableDebits(
            firstDay.atStartOfDay(zone).toInstant(),
            today.atStartOfDay(zone).toInstant(),
        )
        val monthToDate = spend.observeCountableSpend(month.start, month.end)
        return combine(limits.observe(), lookback, monthToDate) { settings, debits, spent ->
            val limit = settings.month.effective ?: return@combine null
            val byDay = debits.groupBy { it.at.atZone(zone).toLocalDate() }
            val dailyTotals = (0 until PaceConstants.LOOKBACK_DAYS).map { offset ->
                byDay[firstDay.plusDays(offset.toLong())]?.map { it.amount }?.total() ?: Money.ZERO
            }
            PaceForecaster.forecast(dailyTotals, spent, limit, today)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<PaceForecast?> = clock.days().flatMapLatest { invoke(it) }
}
