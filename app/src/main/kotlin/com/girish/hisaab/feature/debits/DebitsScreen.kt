package com.girish.hisaab.feature.debits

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
fun DebitsScreen(state: DebitsUiState, onAction: (DebitsAction) -> Unit, modifier: Modifier = Modifier) {
    ScreenScaffold(
        title = stringResource(R.string.tab_debits),
        modifier = modifier,
        actions = {
            ListActions(
                isSearching = state.query != null,
                onToggleSearch = { onAction(DebitsAction.ToggleSearch) },
                addLabel = stringResource(R.string.list_add_debit),
                onAdd = { onAction(DebitsAction.Add) },
            )
        },
    ) {
        state.query?.let { query ->
            AppTextField(query, { onAction(DebitsAction.Search(it)) }, stringResource(R.string.list_search))
        }
        FilterRow(
            options = DebitsFilter.entries.map { ChoiceOption(it, labelOf(it, state.needsNote)) },
            selected = state.filter,
            onSelect = { onAction(DebitsAction.SetFilter(it)) },
        )
        if (!state.isLoading) {
            val empty = if (state.isFiltered) R.string.empty_search else R.string.empty_transactions
            TxnDayList(state.days, stringResource(empty), { onAction(DebitsAction.OpenTxn(it)) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun labelOf(filter: DebitsFilter, needsNote: Int): String = when (filter) {
    DebitsFilter.ALL -> stringResource(R.string.list_filter_all)

    DebitsFilter.NEEDS_NOTE -> if (needsNote > 0) {
        stringResource(R.string.list_filter_needs_note_count, needsNote)
    } else {
        stringResource(R.string.list_filter_needs_note)
    }

    DebitsFilter.UPI -> stringResource(R.string.channel_upi)

    DebitsFilter.DEBIT_CARD -> stringResource(R.string.channel_debit_card)

    DebitsFilter.CREDIT_CARD -> stringResource(R.string.channel_credit_card)

    DebitsFilter.ATM -> stringResource(R.string.channel_atm)
}

@ScreenPreviews
@Composable
private fun DebitsScreenPreview() = HisaabTheme {
    val days = listOf(PreviewData.debit, PreviewData.needsNote).groupByDay(Direction.DEBIT, ZoneOffset.UTC)
    DebitsScreen(DebitsUiState(days, needsNote = 1, isLoading = false), {})
}
