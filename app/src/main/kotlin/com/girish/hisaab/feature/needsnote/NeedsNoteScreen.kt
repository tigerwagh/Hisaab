package com.girish.hisaab.feature.needsnote

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.TxnWithLinks
import com.girish.hisaab.ui.components.AppIcon
import com.girish.hisaab.ui.components.EmptyState
import com.girish.hisaab.ui.components.PrimaryButton
import com.girish.hisaab.ui.components.ScreenScaffold
import com.girish.hisaab.ui.components.SectionHeader
import com.girish.hisaab.ui.components.SettingRow
import com.girish.hisaab.ui.components.TxnRow
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.PreviewData
import com.girish.hisaab.ui.util.ScreenPreviews
import com.girish.hisaab.ui.util.dateTimeText

@Composable
fun NeedsNoteScreen(state: NeedsNoteUiState, onAction: (NeedsNoteAction) -> Unit, modifier: Modifier = Modifier) {
    ScreenScaffold(
        stringResource(R.string.needs_note_title),
        modifier,
        onBack = { onAction(NeedsNoteAction.GoBack) },
    ) {
        if (state.isEmpty) EmptyState(stringResource(R.string.needs_note_empty))
        LazyColumn(Modifier.weight(1f)) {
            items(state.txns, key = { "txn-${it.id}" }) { txn ->
                TxnRow(TxnWithLinks(txn), { onAction(NeedsNoteAction.WriteNote(txn.id)) })
            }
            if (state.unreadable.isNotEmpty()) {
                item(key = "unreadable") { SectionHeader(stringResource(R.string.needs_note_unreadable)) }
            }
            items(state.unreadable, key = { "sms-${it.id}" }) { sms ->
                UnreadableRow(sms) { onAction(NeedsNoteAction.EnterSms(sms.id)) }
            }
        }
        if (state.txns.size > 1) {
            PrimaryButton(
                stringResource(R.string.needs_note_start),
                { onAction(NeedsNoteAction.WriteNote(state.txns.first().id)) },
            )
        }
    }
}

@Composable
private fun UnreadableRow(sms: RawSms, onClick: () -> Unit) {
    SettingRow(
        title = LocalContext.current.dateTimeText(sms.receivedAt),
        hint = sms.body ?: stringResource(R.string.detail_sms_deleted),
        onClick = onClick,
    ) { AppIcon(R.drawable.ic_chevron_right, null) }
}

@ScreenPreviews
@Composable
private fun NeedsNoteScreenPreview() = HisaabTheme {
    NeedsNoteScreen(NeedsNoteUiState(listOf(PreviewData.needsNote.txn), isLoading = false), {})
}
