package com.girish.hisaab.feature.linkoffset

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.util.format
import com.girish.hisaab.ui.components.AmountText
import com.girish.hisaab.ui.components.EmptyState
import com.girish.hisaab.ui.components.SettingRow
import com.girish.hisaab.ui.components.nameOf
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.PreviewData
import com.girish.hisaab.ui.util.ScreenPreviews
import com.girish.hisaab.ui.util.dateTimeText

/** More than this is too long to scan; the ranking puts the right one near the top. */
private const val MAX_SHOWN = 50

@Composable
fun LinkOffsetScreen(state: LinkOffsetUiState, onAction: (LinkOffsetAction) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            stringResource(R.string.link_title),
            color = HisaabTheme.colors.textPrimary,
            style = HisaabTheme.type.title,
        )
        state.credit?.let { credit ->
            val payee = credit.payeeLabel ?: stringResource(R.string.unknown_payee)
            Text(
                stringResource(R.string.link_subtitle, credit.amount.format(), payee),
                color = HisaabTheme.colors.textSecondary,
                style = HisaabTheme.type.label,
            )
        }
        if (state.candidates.isEmpty() && !state.isLoading) EmptyState(stringResource(R.string.link_empty))
        state.candidates.take(MAX_SHOWN).forEach { debit ->
            CandidateRow(debit) { onAction(LinkOffsetAction.Pick(debit.id)) }
        }
    }
}

@Composable
private fun CandidateRow(debit: Txn, onClick: () -> Unit) {
    val details = listOfNotNull(LocalContext.current.dateTimeText(debit.occurredAt), debit.note).joinToString(" · ")
    SettingRow(
        title = nameOf(debit),
        hint = details,
        onClick = onClick,
    ) { AmountText(debit.amount) }
}

@ScreenPreviews
@Composable
private fun LinkOffsetScreenPreview() = HisaabTheme {
    LinkOffsetScreen(
        LinkOffsetUiState(PreviewData.credit.txn, listOf(PreviewData.debit.txn, PreviewData.needsNote.txn), false),
        {},
    )
}
