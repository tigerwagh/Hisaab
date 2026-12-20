package com.girish.hisaab.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.hisaab.domain.model.InsightsRange
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.time.today
import com.girish.hisaab.domain.usecase.ObserveInsightsUseCase
import com.girish.hisaab.domain.util.shift
import com.girish.hisaab.ui.util.asUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import java.time.YearMonth
import javax.inject.Inject

/** How many months the month list offers, this one included (SPEC FR-I6). */
private const val MONTHS_TO_PICK = 6L

/** Spend by category for a day, week, month or picked dates (SPEC FR-I). Reads only; it changes nothing. */
@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val observeInsights: ObserveInsightsUseCase,
    private val clock: AppClock,
) : ViewModel() {
    private val range = MutableStateFlow(observeInsights.defaultRange())
    private val picked = MutableStateFlow<CategoryPick?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<InsightsUiState> = combine(
        range.flatMapLatest {
            observeInsights(it)
        },
        picked,
    ) { insights, pick ->
        val today = clock.today()
        val thisMonth = YearMonth.from(today)
        InsightsUiState(
            insights,
            pick,
            canGoLater = insights.span.lastDay < today,
            today = today,
            months = (0 until MONTHS_TO_PICK).map(thisMonth::minusMonths),
        )
    }.asUiState(viewModelScope, InsightsUiState())

    fun onAction(action: InsightsAction) {
        when (action) {
            is InsightsAction.PickPeriod -> show(InsightsRange.Calendar(action.type, clock.today()))
            is InsightsAction.PickMonth -> show(InsightsRange.Calendar(PeriodType.MONTH, action.month.atDay(1)))
            is InsightsAction.PickDates -> show(InsightsRange.Custom(action.from, action.to))
            InsightsAction.Earlier -> range.update { it.shift(-1) }
            InsightsAction.Later -> if (uiState.value.canGoLater) range.update { it.shift(1) }
            is InsightsAction.PickCategory -> pick(action.index)
            InsightsAction.ShowAll -> picked.value = null
            is InsightsAction.OpenTxn -> Unit // The route opens it.
        }
    }

    /** A new kind of range starts without a pick. Stepping earlier or later keeps it, to compare. */
    private fun show(newRange: InsightsRange) {
        picked.value = null
        range.value = newRange
    }

    private fun pick(index: Int) {
        val state = uiState.value
        val category = state.categories.getOrNull(index)?.category
        picked.value =
            if (index == state.pickedIndex || index !in state.categories.indices) null else CategoryPick(category)
    }
}
