package com.girish.hisaab.feature.insights

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.CategorySpend
import com.girish.hisaab.domain.model.Insights
import com.girish.hisaab.domain.model.InsightsRange
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.util.format
import com.girish.hisaab.ui.components.AmountText
import com.girish.hisaab.ui.components.AppCard
import com.girish.hisaab.ui.components.AppIcon
import com.girish.hisaab.ui.components.AppIconButton
import com.girish.hisaab.ui.components.CategoryDot
import com.girish.hisaab.ui.components.ChoiceOption
import com.girish.hisaab.ui.components.DateRangeDialog
import com.girish.hisaab.ui.components.DonutChart
import com.girish.hisaab.ui.components.EmptyState
import com.girish.hisaab.ui.components.FilterRow
import com.girish.hisaab.ui.components.HeroAmount
import com.girish.hisaab.ui.components.QuietButton
import com.girish.hisaab.ui.components.ScreenScaffold
import com.girish.hisaab.ui.components.SectionHeader
import com.girish.hisaab.ui.components.ShareBar
import com.girish.hisaab.ui.components.TxnRow
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.PreviewData
import com.girish.hisaab.ui.util.ScreenPreviews
import com.girish.hisaab.ui.util.dayText
import com.girish.hisaab.ui.util.label
import com.girish.hisaab.ui.util.monthAndYear
import com.girish.hisaab.ui.util.shortDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Rows that aren't picked fade to this while one is. */
private const val UNPICKED_ALPHA = 0.45f

/** What the range filter offers: the three periods, then picked dates (null). */
private val FILTERS: List<PeriodType?> = listOf(PeriodType.DAY, PeriodType.WEEK, PeriodType.MONTH, null)

/** Spend split by category, as a donut and as bars, for the range picked at the top (SPEC FR-I, §8.4). */
@Composable
fun InsightsScreen(state: InsightsUiState, onAction: (InsightsAction) -> Unit, modifier: Modifier = Modifier) {
    var isPickingDates by rememberSaveable { mutableStateOf(false) }
    ScreenScaffold(stringResource(R.string.insights_title), modifier) {
        LazyColumn(Modifier.fillMaxSize()) {
            // Shown once the first numbers are in, so the filter never flashes a wrong choice.
            val insights = state.insights ?: return@LazyColumn
            item(key = "filters", contentType = "filters") {
                RangeFilter(state.periodType) { type ->
                    if (type == null) isPickingDates = true else onAction(InsightsAction.PickPeriod(type))
                }
            }
            item(key = "navigator", contentType = "navigator") { RangeNavigator(state, insights, onAction) }
            if (insights.categories.isEmpty()) {
                item(key = "empty", contentType = "empty") { EmptyState(stringResource(R.string.insights_empty)) }
            } else {
                chartAndBars(state, insights, onAction)
                payments(state, onAction)
            }
        }
    }
    val span = state.insights?.span
    if (isPickingDates && span != null) {
        DateRangeDialog(
            initialFrom = span.firstDay,
            initialTo = span.lastDay,
            latest = state.today,
            onPick = { from, to -> onAction(InsightsAction.PickDates(from, to)) },
            onDismiss = { isPickingDates = false },
        )
    }
}

@Composable
private fun RangeFilter(selected: PeriodType?, onSelect: (PeriodType?) -> Unit) {
    val custom = stringResource(R.string.insights_custom)
    FilterRow(
        options = FILTERS.map { type -> ChoiceOption(type, if (type == null) custom else stringResource(type.label)) },
        selected = selected,
        onSelect = onSelect,
        modifier = Modifier.padding(bottom = HisaabTheme.spacing.sm),
    )
}

/** ‹  December 2026 ▾  ›. On Monthly, the month opens a list of recent months. */
@Composable
private fun RangeNavigator(state: InsightsUiState, insights: Insights, onAction: (InsightsAction) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AppIconButton(
            R.drawable.ic_chevron_left,
            stringResource(R.string.insights_earlier),
            { onAction(InsightsAction.Earlier) },
        )
        val shown = state.shownMonth
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (shown == null || state.months.isEmpty()) {
                Text(
                    rangeText(insights),
                    color = HisaabTheme.colors.textPrimary,
                    style = HisaabTheme.type.bodyStrong,
                    textAlign = TextAlign.Center,
                )
            } else {
                MonthPicker(
                    label = rangeText(insights),
                    months = state.months,
                    shown = shown,
                    onPick = { onAction(InsightsAction.PickMonth(it)) },
                )
            }
        }
        AppIconButton(
            R.drawable.ic_chevron_right,
            stringResource(R.string.insights_later),
            { onAction(InsightsAction.Later) },
            enabled = state.canGoLater,
        )
    }
}

private fun LazyListScope.chartAndBars(
    state: InsightsUiState,
    insights: Insights,
    onAction: (InsightsAction) -> Unit,
) {
    item(key = "total", contentType = "total") { TotalCard(insights) }
    item(key = "donut", contentType = "donut") {
        Box(Modifier.fillMaxWidth().padding(top = HisaabTheme.spacing.xl), contentAlignment = Alignment.Center) {
            DonutChart(
                shares = insights.categories,
                picked = state.pickedIndex,
                onPick = { onAction(InsightsAction.PickCategory(it)) },
                description = chartDescription(insights.categories),
            ) { DonutMiddle(state.pickedSpend, insights.total) }
        }
    }
    item(key = "by-category", contentType = "header") { SectionHeader(stringResource(R.string.insights_by_category)) }
    val biggest = insights.categories.firstOrNull()?.amount ?: Money.ZERO
    itemsIndexed(
        insights.categories,
        key = { _, spend -> "category-${spend.category}" },
        contentType = { _, _ -> "category" },
    ) { index, spend ->
        CategoryRow(spend, biggest, state.pickedIndex, index) { onAction(InsightsAction.PickCategory(index)) }
    }
}

/** The total, or the picked category's amount and share. */
@Composable
private fun DonutMiddle(picked: CategorySpend?, total: Money) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (picked == null) stringResource(R.string.insights_spent) else stringResource(picked.category.label),
            color = HisaabTheme.colors.textSecondary,
            style = HisaabTheme.type.label,
        )
        AmountText(picked?.amount ?: total, style = HisaabTheme.type.title)
        if (picked != null) {
            Text(
                stringResource(R.string.insights_share, picked.percent),
                color = HisaabTheme.colors.textSecondary,
                style = HisaabTheme.type.caption,
            )
        }
    }
}

/** "December 2026 ▾": a list of the recent months, the one on show ticked (SPEC FR-I6). */
@Composable
private fun MonthPicker(label: String, months: List<YearMonth>, shown: YearMonth, onPick: (YearMonth) -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val pickMonth = stringResource(R.string.insights_pick_month)
    Box {
        Row(
            Modifier
                .clickable(role = Role.DropdownList, onClickLabel = pickMonth) { isOpen = true }
                .padding(horizontal = HisaabTheme.spacing.sm, vertical = HisaabTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.xs),
        ) {
            Text(label, color = HisaabTheme.colors.textPrimary, style = HisaabTheme.type.bodyStrong)
            AppIcon(R.drawable.ic_expand_more, null)
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            months.forEach { month ->
                val isShown = month == shown
                DropdownMenuItem(
                    text = {
                        Text(
                            monthAndYear(month.atDay(1)),
                            color = if (isShown) HisaabTheme.colors.accent else HisaabTheme.colors.textPrimary,
                            style = if (isShown) HisaabTheme.type.bodyStrong else HisaabTheme.type.body,
                        )
                    },
                    onClick = {
                        isOpen = false
                        onPick(month)
                    },
                    modifier = Modifier.semantics { selected = isShown },
                )
            }
        }
    }
}

/** "Spent ₹8,450 · ↑ ₹1,200 more than the month before" */
@Composable
private fun TotalCard(insights: Insights) {
    AppCard(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.insights_spent),
            color = HisaabTheme.colors.textSecondary,
            style = HisaabTheme.type.label,
        )
        HeroAmount(insights.total)
        Text(changeText(insights), color = HisaabTheme.colors.textSecondary, style = HisaabTheme.type.label)
    }
}

@Composable
private fun CategoryRow(spend: CategorySpend, biggest: Money, pickedIndex: Int?, index: Int, onClick: () -> Unit) {
    val isPicked = pickedIndex == index
    val name = stringResource(spend.category.label)
    Column(
        Modifier.fillMaxWidth()
            .alpha(if (pickedIndex == null || isPicked) 1f else UNPICKED_ALPHA)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = isPicked }
            .padding(vertical = HisaabTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.xs),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.sm),
        ) {
            CategoryDot(spend.category)
            Column(Modifier.weight(1f)) {
                Text(name, color = HisaabTheme.colors.textPrimary, style = HisaabTheme.type.bodyStrong)
                Text(
                    pluralStringResource(R.plurals.insights_count, spend.count, spend.count),
                    color = HisaabTheme.colors.textSecondary,
                    style = HisaabTheme.type.caption,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                AmountText(spend.amount)
                Text(
                    stringResource(R.string.insights_share, spend.percent),
                    color = HisaabTheme.colors.textSecondary,
                    style = HisaabTheme.type.caption,
                )
            }
        }
        val fraction = if (biggest.isPositive) spend.amount.paise.toFloat() / biggest.paise else 0f
        ShareBar(fraction, HisaabTheme.colors.of(spend.category))
    }
}

private fun LazyListScope.payments(state: InsightsUiState, onAction: (InsightsAction) -> Unit) {
    val picked = state.pickedSpend
    item(key = "payments-header", contentType = "header") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val title = if (picked == null) {
                stringResource(R.string.insights_payments)
            } else {
                stringResource(R.string.insights_payments_in, stringResource(picked.category.label))
            }
            SectionHeader(title, Modifier.weight(1f))
            if (picked !=
                null
            ) {
                QuietButton(stringResource(R.string.insights_show_all), { onAction(InsightsAction.ShowAll) })
            }
        }
        if (picked != null && picked.category == null) {
            Text(
                stringResource(R.string.insights_uncategorised_hint),
                color = HisaabTheme.colors.textSecondary,
                style = HisaabTheme.type.caption,
            )
        }
    }
    items(state.shownItems, key = { "txn-${it.txn.id}" }, contentType = { "txn" }) { item ->
        TxnRow(item, { onAction(InsightsAction.OpenTxn(item.txn.id)) })
    }
}

@Composable
private fun rangeText(insights: Insights): String {
    val span = insights.span
    return when (val range = insights.range) {
        is InsightsRange.Calendar -> when (range.type) {
            PeriodType.DAY -> LocalContext.current.dayText(span.firstDay)

            PeriodType.WEEK -> stringResource(
                R.string.insights_range_days,
                shortDate(span.firstDay),
                shortDate(span.lastDay),
            )

            PeriodType.MONTH -> monthAndYear(span.firstDay)
        }

        is InsightsRange.Custom -> if (span.firstDay == span.lastDay) {
            LocalContext.current.dayText(span.firstDay)
        } else {
            stringResource(R.string.insights_range_days, shortDate(span.firstDay), shortDate(span.lastDay))
        }
    }
}

/** "↑ ₹1,200 more than the week before" */
@Composable
private fun changeText(insights: Insights): String {
    val before = when (val range = insights.range) {
        is InsightsRange.Calendar -> when (range.type) {
            PeriodType.DAY -> stringResource(R.string.insights_previous_day)
            PeriodType.WEEK -> stringResource(R.string.insights_previous_week)
            PeriodType.MONTH -> stringResource(R.string.insights_previous_month)
        }

        is InsightsRange.Custom -> {
            val days = ChronoUnit.DAYS.between(insights.span.firstDay, insights.span.lastDay).toInt() + 1
            stringResource(R.string.insights_previous_days, days)
        }
    }
    val change = insights.total - insights.previousTotal
    return when {
        change.isPositive -> stringResource(R.string.insights_change_up, change.format(), before)
        change == Money.ZERO -> stringResource(R.string.insights_change_same, before)
        else -> stringResource(R.string.insights_change_down, (Money.ZERO - change).format(), before)
    }
}

/** "Spending by category. Food, ₹1,500, 60 percent. …" for TalkBack. */
@Composable
private fun chartDescription(categories: List<CategorySpend>): String {
    val slices = categories.map { spend ->
        stringResource(
            R.string.insights_slice,
            stringResource(spend.category.label),
            spend.amount.format(),
            spend.percent,
        )
    }
    return (listOf(stringResource(R.string.insights_chart)) + slices).joinToString(". ")
}

@ScreenPreviews
@Composable
private fun InsightsScreenPreview() = HisaabTheme {
    val month = YearMonth.from(PreviewData.insights.span.firstDay)
    InsightsScreen(InsightsUiState(PreviewData.insights, months = listOf(month, month.minusMonths(1))), {})
}

@ScreenPreviews
@Composable
private fun InsightsScreenPickedPreview() = HisaabTheme {
    InsightsScreen(
        InsightsUiState(
            PreviewData.insights,
            CategoryPick(PreviewData.insights.categories.first().category),
        ),
        {
        },
    )
}
