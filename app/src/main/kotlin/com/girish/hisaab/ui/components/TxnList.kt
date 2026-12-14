package com.girish.hisaab.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.TxnStatus
import com.girish.hisaab.domain.model.TxnWithLinks
import com.girish.hisaab.domain.model.total
import com.girish.hisaab.domain.util.format
import com.girish.hisaab.domain.util.formatSigned
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.dayText
import java.time.LocalDate
import java.time.ZoneId

/** One day of a list. The total leaves out failed payments, and for debits whatever came back. */
data class TxnDay(val date: LocalDate, val total: Money, val direction: Direction, val items: List<TxnWithLinks>)

/** Newest day first, keeping the order within each day. */
fun List<TxnWithLinks>.groupByDay(direction: Direction, zone: ZoneId): List<TxnDay> =
    groupBy { it.txn.occurredAt.atZone(zone).toLocalDate() }.map { (date, items) ->
        val total = if (direction == Direction.DEBIT) {
            items.map { it.countable }.total()
        } else {
            items.filter { it.txn.status == TxnStatus.SUCCESS }.map { it.txn.amount }.total()
        }
        TxnDay(date, total, direction, items)
    }

@Composable
fun TxnDayList(days: List<TxnDay>, emptyText: String, onOpen: (Long) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    LazyColumn(modifier.fillMaxSize()) {
        if (days.isEmpty()) item(key = "empty") { EmptyState(emptyText) }
        days.forEach { day ->
            item(key = "day-${day.date}", contentType = "day") {
                val total = if (day.direction == Direction.CREDIT) day.total.formatSigned() else day.total.format()
                DayHeader(context.dayText(day.date), total)
            }
            items(day.items, key = { it.txn.id }, contentType = { "txn" }) { item ->
                TxnRow(item, { onOpen(item.txn.id) })
            }
        }
    }
}

/** One line of filters that scrolls sideways. */
@Composable
fun <T> FilterRow(options: List<ChoiceOption<T>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.sm),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option.value == selected,
                onClick = { onSelect(option.value) },
                label = { Text(option.label, style = HisaabTheme.type.label) },
                shape = HisaabTheme.shapes.chip,
            )
        }
    }
}

/** Search button and add button of the two list screens. */
@Composable
fun ListActions(isSearching: Boolean, onToggleSearch: () -> Unit, addLabel: String, onAdd: () -> Unit) {
    if (isSearching) {
        AppIconButton(R.drawable.ic_close, stringResource(R.string.action_close), onToggleSearch)
    } else {
        AppIconButton(R.drawable.ic_search, stringResource(R.string.list_search), onToggleSearch)
    }
    AppIconButton(R.drawable.ic_add, addLabel, onAdd)
}
