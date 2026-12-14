package com.girish.hisaab.feature.limits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.LimitMode
import com.girish.hisaab.domain.model.LimitUsage
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.util.format
import com.girish.hisaab.ui.components.AmountField
import com.girish.hisaab.ui.components.AmountText
import com.girish.hisaab.ui.components.AppCard
import com.girish.hisaab.ui.components.AppSheetScaffold
import com.girish.hisaab.ui.components.LimitProgressBar
import com.girish.hisaab.ui.components.ModeBadge
import com.girish.hisaab.ui.components.PaceLine
import com.girish.hisaab.ui.components.PrimaryButton
import com.girish.hisaab.ui.components.QuietButton
import com.girish.hisaab.ui.components.ScreenScaffold
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.PreviewData
import com.girish.hisaab.ui.util.ScreenPreviews
import com.girish.hisaab.ui.util.label

@Composable
fun LimitsScreen(state: LimitsUiState, onAction: (LimitsAction) -> Unit, modifier: Modifier = Modifier) {
    ScreenScaffold(stringResource(R.string.limits_title), modifier) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = HisaabTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.md),
        ) {
            state.usage.forEach { LimitCard(it) { onAction(LimitsAction.Edit(it.setting.period)) } }
            state.pace?.let { AppCard(Modifier.fillMaxWidth()) { PaceLine(it) } }
            Text(
                stringResource(R.string.limits_rule),
                color = HisaabTheme.colors.textSecondary,
                style = HisaabTheme.type.label,
            )
        }
    }
    val editor = state.editor
    val edited = state.edited
    if (editor != null && edited != null) {
        AppSheetScaffold({ onAction(LimitsAction.CloseEditor) }) { LimitEditorContent(editor, edited, onAction) }
    }
}

@Composable
private fun LimitCard(usage: LimitUsage, onClick: () -> Unit) {
    val limit = usage.limit
    val percent = usage.percent
    AppCard(Modifier.fillMaxWidth(), onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.sm),
        ) {
            Text(
                stringResource(usage.setting.period.label),
                Modifier.weight(1f),
                color = HisaabTheme.colors.textPrimary,
                style = HisaabTheme.type.bodyStrong,
            )
            if (limit != null) AmountText(limit)
            ModeBadge(usage.setting.mode)
        }
        if (percent != null) LimitProgressBar(percent, Modifier.padding(vertical = HisaabTheme.spacing.sm))
        Text(
            if (percent == null) {
                stringResource(R.string.limits_spent_no_limit, usage.spent.format())
            } else {
                stringResource(R.string.limits_spent, usage.spent.format(), percent)
            },
            color = HisaabTheme.colors.textSecondary,
            style = HisaabTheme.type.label,
        )
    }
}

@Composable
private fun LimitEditorContent(editor: LimitEditor, usage: LimitUsage, onAction: (LimitsAction) -> Unit) {
    val setting = usage.setting
    Column(verticalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.md)) {
        val name = stringResource(setting.period.label)
        Text(
            stringResource(R.string.limits_edit_title, name),
            color = HisaabTheme.colors.textPrimary,
            style = HisaabTheme.type.title,
        )
        AmountField(
            value = editor.amount,
            onChange = { onAction(LimitsAction.ChangeAmount(it)) },
            label = stringResource(R.string.manual_amount),
            error = editor.error?.resolve(LocalContext.current),
            hint = autoHint(setting.amount.takeIf { setting.mode == LimitMode.AUTO }),
        )
        PrimaryButton(stringResource(R.string.action_save), { onAction(LimitsAction.Save) })
        when (setting.mode) {
            LimitMode.OFF -> QuietButton(stringResource(R.string.limits_turn_on), { onAction(LimitsAction.Clear) })

            LimitMode.MANUAL -> {
                QuietButton(stringResource(R.string.limits_clear), { onAction(LimitsAction.Clear) })
                QuietButton(stringResource(R.string.limits_turn_off), { onAction(LimitsAction.TurnOff) })
            }

            LimitMode.AUTO, LimitMode.OPEN ->
                QuietButton(stringResource(R.string.limits_turn_off), { onAction(LimitsAction.TurnOff) })
        }
    }
}

@Composable
private fun autoHint(amount: Money?): String? =
    amount?.let { stringResource(R.string.onboarding_limit_auto, it.format()) }

@ScreenPreviews
@Composable
private fun LimitsScreenPreview() = HisaabTheme {
    LimitsScreen(LimitsUiState(PreviewData.usage, PaceForecast.OnTrack(Money.ofRupees(6900))), {})
}
