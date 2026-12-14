package com.girish.hisaab.feature.credits

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.ui.components.AppTextField
import com.girish.hisaab.ui.components.ChoiceOption
import com.girish.hisaab.ui.components.FilterRow
import com.girish.hisaab.ui.components.ListActions
import com.girish.hisaab.ui.components.ScreenScaffold
import com.girish.hisaab.ui.components.TxnDayList
import com.girish.hisaab.ui.components.groupByDay
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.PreviewData
import com.girish.hisaab.ui.util.ScreenPreviews
import java.time.ZoneOffset

@Composable
fun CreditsScreen(state: CreditsUiState, onAction: (CreditsAction) -> Unit, modifier: Modifier = Modifier) {
    ScreenScaffold(
        title = stringResource(R.string.tab_credits),
        modifier = modifier,
        actions = {
            ListActions(
                isSearching = state.query != null,
                onToggleSearch = { onAction(CreditsAction.ToggleSearch) },
                addLabel = stringResource(R.string.list_add_credit),
                onAdd = { onAction(CreditsAction.Add) },
            )
        },
    ) {
        state.query?.let { query ->
            AppTextField(query, { onAction(CreditsAction.Search(it)) }, stringResource(R.string.list_search))
        }
        FilterRow(
            options = CreditsFilter.entries.map { ChoiceOption(it, labelOf(it, state.needsNote)) },
            selected = state.filter,
            onSelect = { onAction(CreditsAction.SetFilter(it)) },
        )
        if (!state.isLoading) {
            val empty = if (state.isFiltered) R.string.empty_search else R.string.empty_transactions
            TxnDayList(state.days, stringResource(empty), { onAction(CreditsAction.OpenTxn(it)) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun labelOf(filter: CreditsFilter, needsNote: Int): String = when (filter) {
    CreditsFilter.ALL -> stringResource(R.string.list_filter_all)

    CreditsFilter.NEEDS_NOTE -> if (needsNote > 0) {
        stringResource(R.string.list_filter_needs_note_count, needsNote)
    } else {
        stringResource(R.string.list_filter_needs_note)
    }

    CreditsFilter.INCOME -> stringResource(R.string.credit_type_income)

    CreditsFilter.REFUND -> stringResource(R.string.credit_type_refund)

    CreditsFilter.MONEY_BACK -> stringResource(R.string.credit_type_money_back)

    CreditsFilter.REVERSAL -> stringResource(R.string.credit_type_reversal)
}

@ScreenPreviews
@Composable
private fun CreditsScreenPreview() = HisaabTheme {
    val days = listOf(PreviewData.credit).groupByDay(Direction.CREDIT, ZoneOffset.UTC)
    CreditsScreen(CreditsUiState(days, needsNote = 1, isLoading = false), {})
}
