package com.girish.hisaab.feature.insights

import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.CategorySpend
import com.girish.hisaab.domain.model.Insights
import com.girish.hisaab.domain.model.InsightsRange
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.model.TxnWithLinks
import java.time.LocalDate
import java.time.YearMonth

data class InsightsUiState(
    /** Null until the first numbers are in. */
    val insights: Insights? = null,
    /** The category picked by tapping, if any. */
    val picked: CategoryPick? = null,
    /** False for ranges that include today: there is nothing later to see. */
    val canGoLater: Boolean = false,
    /** The last day that can be picked. */
    val today: LocalDate = LocalDate.MAX,
    /** The months offered in the month list: this month first, then earlier ones (SPEC FR-I6). */
    val months: List<YearMonth> = emptyList(),
) {
    /** The month on show, when the Monthly filter is on. */
    val shownMonth: YearMonth?
        get() = insights?.takeIf { periodType == PeriodType.MONTH }?.let { YearMonth.from(it.span.firstDay) }

    /** The selected filter: a period type, or null for picked dates. */
    val periodType: PeriodType? get() = (insights?.range as? InsightsRange.Calendar)?.type

    val categories: List<CategorySpend> get() = insights?.categories.orEmpty()

    /** Where the picked category is in [categories], or null when none is picked or it has nothing this time. */
    val pickedIndex: Int?
        get() = picked?.let { pick -> categories.indexOfFirst { it.category == pick.category }.takeIf { it >= 0 } }

    val pickedSpend: CategorySpend? get() = pickedIndex?.let(categories::get)

    /** The payments of the picked category, or all of them. */
    val shownItems: List<TxnWithLinks>
        get() {
            val all = insights?.items.orEmpty()
            val spend = pickedSpend ?: return all
            return all.filter { it.txn.category == spend.category }
        }
}

/** Wraps the category so "Uncategorised" (null) can be picked too. */
data class CategoryPick(val category: Category?)
