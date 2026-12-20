package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.model.Insights
import com.girish.hisaab.domain.model.InsightsRange
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.policy.CategoryBreakdown
import com.girish.hisaab.domain.repository.SpendRepository
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.time.today
import com.girish.hisaab.domain.util.shift
import com.girish.hisaab.domain.util.spanOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/** Spend split by category for a range, with the range before it to compare (SPEC FR-I). */
class ObserveInsightsUseCase @Inject constructor(
    private val spend: SpendRepository,
    private val clock: AppClock,
) {
    /** Insights opens on the current month. */
    fun defaultRange(): InsightsRange = InsightsRange.Calendar(PeriodType.MONTH, clock.today())

    operator fun invoke(range: InsightsRange): Flow<Insights> {
        val zone = clock.zone()
        val span = spanOf(range, zone)
        val previous = spanOf(range.shift(-1), zone)
        return combine(
            spend.observeExpenses(span.start, span.end),
            spend.observeCountableSpend(previous.start, previous.end),
        ) { items, previousTotal ->
            val categories = CategoryBreakdown.of(items)
            Insights(
                range = range,
                span = span,
                total = CategoryBreakdown.totalOf(categories),
                previousTotal = previousTotal,
                categories = categories,
                items = items.filter { it.countable.isPositive },
            )
        }
    }
}
