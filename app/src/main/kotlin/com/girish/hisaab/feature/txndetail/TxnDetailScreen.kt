package com.girish.hisaab.feature.txndetail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnSource
import com.girish.hisaab.domain.model.TxnStatus
import com.girish.hisaab.domain.usecase.TxnDetail
import com.girish.hisaab.domain.util.format
import com.girish.hisaab.ui.components.AmountText
import com.girish.hisaab.ui.components.AppDialog
import com.girish.hisaab.ui.components.AppIcon
import com.girish.hisaab.ui.components.ChoiceChips
import com.girish.hisaab.ui.components.ChoiceOption
import com.girish.hisaab.ui.components.EmptyState
import com.girish.hisaab.ui.components.QuietButton
import com.girish.hisaab.ui.components.SectionHeader
import com.girish.hisaab.ui.components.SettingRow
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.PreviewData
import com.girish.hisaab.ui.util.ScreenPreviews
import com.girish.hisaab.ui.util.dateTimeText
import com.girish.hisaab.ui.util.label

@Composable
fun TxnDetailScreen(state: TxnDetailUiState, onAction: (TxnDetailAction) -> Unit, modifier: Modifier = Modifier) {
    when (state) {
        TxnDetailUiState.Loading -> Unit

        TxnDetailUiState.Missing -> EmptyState(stringResource(R.string.detail_missing), modifier)

        is TxnDetailUiState.Ready -> Column(modifier) {
            val txn = state.detail.item.txn
            Heading(txn)
            NoteRow(txn) { onAction(TxnDetailAction.EditNote) }
            TypePicker(txn, onAction)
            if (txn.isDebit) ReturnedSection(state.detail, onAction) else LinkSection(state.detail, onAction)
            FactsSection(txn)
            SmsSection(state.detail)
            Footer(txn, onAction)
        }
    }
}

@Composable
private fun Heading(txn: Txn) {
    val isVoid = txn.status == TxnStatus.FAILED || txn.status == TxnStatus.REVERSED
    AmountText(txn.amount, direction = txn.direction, style = HisaabTheme.type.hero, isVoid = isVoid)
    Text(
        txn.payeeLabel ?: stringResource(R.string.unknown_payee),
        color = HisaabTheme.colors.textPrimary,
        style = HisaabTheme.type.title,
    )
    Text(
        LocalContext.current.dateTimeText(txn.occurredAt),
        color = HisaabTheme.colors.textSecondary,
        style = HisaabTheme.type.label,
    )
    statusText(txn.status)?.let {
        Text(it, color = HisaabTheme.colors.textSecondary, style = HisaabTheme.type.label)
    }
}

@Composable
private fun statusText(status: TxnStatus): String? = when (status) {
    TxnStatus.SUCCESS -> null
    TxnStatus.PENDING -> stringResource(R.string.status_pending)
    TxnStatus.FAILED -> stringResource(R.string.status_failed)
    TxnStatus.REVERSED -> stringResource(R.string.status_reversed)
}

/** The note, and for a debit its category. Both are changed in the note sheet (SPEC FR-K5). */
@Composable
private fun NoteRow(txn: Txn, onEdit: () -> Unit) {
    val category = txn.category
    val noteLabel = stringResource(R.string.note_label)
    val hint = when {
        category != null -> stringResource(R.string.category_and_note, noteLabel, stringResource(category.label))

        txn.needsCategory -> stringResource(
            R.string.category_and_note,
            noteLabel,
            stringResource(R.string.add_category),
        )

        else -> noteLabel
    }
    SettingRow(
        title = txn.note ?: stringResource(R.string.note_question),
        hint = hint,
        onClick = onEdit,
    ) { AppIcon(R.drawable.ic_edit, stringResource(R.string.add_note), tint = HisaabTheme.colors.accent) }
    HorizontalDivider(color = HisaabTheme.colors.outline)
}

@Composable
private fun TypePicker(txn: Txn, onAction: (TxnDetailAction) -> Unit) {
    SectionHeader(stringResource(R.string.detail_type))
    if (txn.isDebit) {
        ChoiceChips(
            DebitType.entries.map { ChoiceOption(it, stringResource(it.label)) },
            txn.debitType,
            { onAction(TxnDetailAction.SetDebitType(it)) },
        )
        Text(
            stringResource(R.string.detail_type_hint_debit),
            color = HisaabTheme.colors.textSecondary,
            style = HisaabTheme.type.caption,
        )
    } else {
        ChoiceChips(
            CreditType.entries.map { ChoiceOption(it, stringResource(it.label)) },
            txn.creditType,
            { onAction(TxnDetailAction.SetCreditType(it)) },
        )
    }
}

/** Money paid back for this debit, and what it still counts as (SPEC FR-O5, FR-O6). */
@Composable
private fun ReturnedSection(detail: TxnDetail, onAction: (TxnDetailAction) -> Unit) {
    if (detail.offsets.isEmpty()) return
    SectionHeader(stringResource(R.string.detail_returned))
    detail.offsets.forEach { credit ->
        SettingRow(
            title = credit.payeeLabel ?: stringResource(R.string.unknown_payee),
            hint = LocalContext.current.dateTimeText(credit.occurredAt),
            onClick = { onAction(TxnDetailAction.OpenOther(credit.id)) },
        ) { AmountText(credit.amount, direction = credit.direction) }
    }
    Text(
        stringResource(R.string.detail_counts, detail.item.countable.format()),
        color = HisaabTheme.colors.textPrimary,
        style = HisaabTheme.type.bodyStrong,
    )
    if (detail.item.extraReturned.isPositive) {
        Text(
            stringResource(R.string.detail_extra, detail.item.extraReturned.format()),
            color = HisaabTheme.colors.textSecondary,
            style = HisaabTheme.type.label,
        )
    }
}

@Composable
private fun LinkSection(detail: TxnDetail, onAction: (TxnDetailAction) -> Unit) {
    val linked = detail.item.linkedDebit
    if (linked == null) {
        QuietButton(stringResource(R.string.detail_link), { onAction(TxnDetailAction.ChooseLink) })
        return
    }
    SectionHeader(stringResource(R.string.detail_linked_to))
    SettingRow(
        title = linked.payee ?: stringResource(R.string.unknown_payee),
        hint = LocalContext.current.dateTimeText(linked.occurredAt),
        onClick = { onAction(TxnDetailAction.OpenOther(linked.id)) },
    ) { AmountText(linked.amount) }
    Row {
        QuietButton(stringResource(R.string.detail_change_link), { onAction(TxnDetailAction.ChooseLink) })
        QuietButton(stringResource(R.string.detail_unlink), { onAction(TxnDetailAction.Unlink) })
    }
}

@Composable
private fun FactsSection(txn: Txn) {
    val channel = stringResource(txn.channel.label)
    val paidWith = txn.instrumentLast4?.let { stringResource(R.string.detail_channel_last4, channel, it) } ?: channel
    SectionHeader(stringResource(R.string.detail_channel))
    Text(paidWith, color = HisaabTheme.colors.textPrimary, style = HisaabTheme.type.body)
    val facts = listOf(R.string.detail_upi_id to txn.payeeVpa, R.string.detail_reference to txn.rrn)
    facts.forEach { (label, value) ->
        if (value != null) {
            Text(
                "${stringResource(label)}: $value",
                color = HisaabTheme.colors.textSecondary,
                style = HisaabTheme.type.label,
            )
        }
    }
}

@Composable
private fun SmsSection(detail: TxnDetail) {
    if (detail.sms.isEmpty()) return
    var isOpen by rememberSaveable { mutableStateOf(false) }
    SettingRow(stringResource(R.string.detail_sms), onClick = { isOpen = !isOpen }) {
        AppIcon(R.drawable.ic_expand_more, null)
    }
    if (isOpen) {
        detail.sms.forEach { sms ->
            Text(
                sms.body ?: stringResource(R.string.detail_sms_deleted),
                color = HisaabTheme.colors.textSecondary,
                style = HisaabTheme.type.label,
            )
        }
    }
}

@Composable
private fun Footer(txn: Txn, onAction: (TxnDetailAction) -> Unit) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    Row {
        QuietButton(stringResource(R.string.detail_edit), { onAction(TxnDetailAction.EditFields) })
        if (txn.source == TxnSource.MANUAL) {
            QuietButton(stringResource(R.string.detail_delete), { isAsking = true }, color = HisaabTheme.colors.danger)
        }
    }
    if (isAsking) {
        AppDialog(
            title = stringResource(R.string.detail_delete_question),
            confirm = stringResource(R.string.detail_delete),
            onConfirm = {
                isAsking = false
                onAction(TxnDetailAction.Delete)
            },
            onDismiss = { isAsking = false },
        )
    }
}

@ScreenPreviews
@Composable
private fun TxnDetailScreenPreview() = HisaabTheme {
    val detail = TxnDetail(PreviewData.debit, listOf(PreviewData.credit.txn), emptyList())
    TxnDetailScreen(TxnDetailUiState.Ready(detail), {})
}
