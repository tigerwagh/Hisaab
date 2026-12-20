package com.girish.hisaab.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnStatus
import com.girish.hisaab.domain.model.TxnWithLinks
import com.girish.hisaab.domain.util.format
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.icon
import com.girish.hisaab.ui.util.label
import com.girish.hisaab.ui.util.shortDate

private val ROW_HEIGHT = 64.dp
private const val BANNER_ALPHA = 0.12f

/** The payee, or what kind of payment it was when the SMS doesn't name anyone. */
@Composable
fun nameOf(txn: Txn): String = txn.payeeLabel
    ?: stringResource(if (txn.channel == Channel.OTHER) R.string.unknown_payee else txn.channel.label)

/** One transaction: icon, payee, note (or "Add note") and amount, with any link underneath. */
@Composable
fun TxnRow(item: TxnWithLinks, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val txn = item.txn
    Row(
        modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = ROW_HEIGHT)
            .padding(vertical = HisaabTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(txn.channel.icon, stringResource(txn.channel.label))
        Column(Modifier.weight(1f)) {
            Text(
                nameOf(txn),
                color = HisaabTheme.colors.textPrimary,
                style = HisaabTheme.type.bodyStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            NoteLine(txn)
            linkLine(item)?.let { SecondaryText(it) }
        }
        Column(horizontalAlignment = Alignment.End) {
            val isVoid = txn.status == TxnStatus.FAILED || txn.status == TxnStatus.REVERSED
            AmountText(txn.amount, direction = txn.direction, isVoid = isVoid)
            tagOf(txn)?.let { TypeChip(it, Modifier.padding(top = HisaabTheme.spacing.xs)) }
        }
    }
}

/** "Food · biryani", or what is still missing (SPEC FR-K5). */
@Composable
private fun NoteLine(txn: Txn) {
    val note = txn.note
    val category = txn.category
    when {
        txn.needsNote -> {
            val missing = when {
                note == null && txn.needsCategory -> R.string.add_details
                note == null -> R.string.add_note
                else -> R.string.add_category
            }
            Text(stringResource(missing), color = HisaabTheme.colors.accent, style = HisaabTheme.type.label)
        }

        note != null && category != null ->
            SecondaryText(stringResource(R.string.category_and_note, stringResource(category.label), note))

        note != null -> SecondaryText(note)
    }
}

@Composable
private fun SecondaryText(text: String) = Text(
    text,
    color = HisaabTheme.colors.textSecondary,
    style = HisaabTheme.type.label,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
)

@Composable
private fun linkLine(item: TxnWithLinks): String? {
    val linked = item.linkedDebit
    return when {
        item.returned.isPositive && item.txn.isCountable ->
            stringResource(R.string.row_returned, item.returned.format(), item.countable.format())

        linked?.payee != null -> stringResource(
            R.string.row_linked,
            linked.payee.orEmpty(),
            shortDate(linked.occurredAt),
        )

        linked != null -> stringResource(R.string.row_linked_no_payee, shortDate(linked.occurredAt))

        else -> null
    }
}

@Composable
private fun tagOf(txn: Txn): String? = when {
    txn.status == TxnStatus.FAILED || txn.status == TxnStatus.REVERSED -> stringResource(R.string.row_not_counted)
    txn.status == TxnStatus.PENDING -> stringResource(R.string.status_pending)
    txn.isCredit -> txn.creditType?.let { stringResource(it.label) }
    txn.debitType != DebitType.EXPENSE -> txn.debitType?.let { stringResource(it.label) }
    else -> null
}

/** "3 transactions need a note →" */
@Composable
fun NeedsNoteBanner(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick,
        modifier.fillMaxWidth(),
        shape = HisaabTheme.shapes.card,
        color = HisaabTheme.colors.accent.copy(alpha = BANNER_ALPHA),
    ) {
        Row(Modifier.padding(HisaabTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            Text(
                pluralStringResource(R.plurals.home_needs_note, count, count),
                Modifier.weight(1f),
                color = HisaabTheme.colors.accent,
                style = HisaabTheme.type.bodyStrong,
            )
            AppIcon(R.drawable.ic_chevron_right, null, tint = HisaabTheme.colors.accent)
        }
    }
}

/** The thin red bar shown while something on the phone may block capture (SPEC §8.6). */
@Composable
fun HealthBanner(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick, modifier.fillMaxWidth(), shape = HisaabTheme.shapes.chip, color = HisaabTheme.colors.danger) {
        Row(
            Modifier.padding(horizontal = HisaabTheme.spacing.lg, vertical = HisaabTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.home_health),
                Modifier.weight(1f),
                color = HisaabTheme.colors.background,
                style = HisaabTheme.type.label,
            )
            Text(
                stringResource(R.string.action_fix),
                color = HisaabTheme.colors.background,
                style = HisaabTheme.type.label,
            )
        }
    }
}

/** A tappable line with an optional explanation and value, used by Settings and the detail sheet. */
@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val clickable = if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
    Row(
        modifier.fillMaxWidth().then(clickable).heightIn(min = ROW_HEIGHT).padding(vertical = HisaabTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = HisaabTheme.colors.textPrimary, style = HisaabTheme.type.body)
            if (hint != null) Text(hint, color = HisaabTheme.colors.textSecondary, style = HisaabTheme.type.label)
        }
        trailing()
    }
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
) =
    SettingRow(title, modifier, hint, onClick = { onChange(!checked) }) { Switch(checked, onCheckedChange = onChange) }
