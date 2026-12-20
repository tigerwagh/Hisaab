package com.girish.hisaab.feature.manualentry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.ui.components.AmountField
import com.girish.hisaab.ui.components.AppCard
import com.girish.hisaab.ui.components.AppTextField
import com.girish.hisaab.ui.components.CategoryChips
import com.girish.hisaab.ui.components.ChoiceChips
import com.girish.hisaab.ui.components.ChoiceOption
import com.girish.hisaab.ui.components.DateDialog
import com.girish.hisaab.ui.components.PrimaryButton
import com.girish.hisaab.ui.components.QuietButton
import com.girish.hisaab.ui.components.TimeDialog
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.ScreenPreviews
import com.girish.hisaab.ui.util.dayText
import com.girish.hisaab.ui.util.timeText

@Composable
fun ManualEntryScreen(state: ManualEntryUiState, onAction: (ManualEntryAction) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.md)) {
        Text(stringResource(state.mode.title), color = HisaabTheme.colors.textPrimary, style = HisaabTheme.type.title)
        state.smsText?.let { sms ->
            AppCard { Text(sms, color = HisaabTheme.colors.textSecondary, style = HisaabTheme.type.label) }
        }
        if (state.mode !is ManualEntryMode.Edit) {
            ChoiceChips(
                options = listOf(
                    ChoiceOption(Direction.DEBIT, stringResource(R.string.manual_debit)),
                    ChoiceOption(Direction.CREDIT, stringResource(R.string.manual_credit)),
                ),
                selected = state.direction,
                onSelect = { onAction(ManualEntryAction.ChangeDirection(it)) },
            )
        }
        AmountField(
            value = state.amount,
            onChange = { onAction(ManualEntryAction.ChangeAmount(it)) },
            label = stringResource(R.string.manual_amount),
            error = state.amountError?.resolve(context),
        )
        AppTextField(
            value = state.payee,
            onChange = { onAction(ManualEntryAction.ChangePayee(it)) },
            label = stringResource(R.string.manual_payee),
        )
        NoteAndCategory(state, onAction)
        DateAndTime(state, onAction)
        PrimaryButton(stringResource(R.string.action_save), { onAction(ManualEntryAction.Save) })
    }
}

@Composable
private fun NoteAndCategory(state: ManualEntryUiState, onAction: (ManualEntryAction) -> Unit) {
    val context = LocalContext.current
    AppTextField(
        value = state.note,
        onChange = { onAction(ManualEntryAction.ChangeNote(it)) },
        label = stringResource(R.string.note_question),
        error = state.noteError?.resolve(context),
    )
    if (state.asksCategory) {
        CategoryChips(
            selected = state.category,
            onSelect = { onAction(ManualEntryAction.PickCategory(it)) },
            error = state.categoryError?.resolve(context),
        )
    }
}

private val ManualEntryMode.title: Int
    get() = when (this) {
        is ManualEntryMode.New -> R.string.manual_title_new
        is ManualEntryMode.FromSms -> R.string.manual_title_sms
        is ManualEntryMode.Edit -> R.string.manual_title_edit
    }

@Composable
private fun DateAndTime(state: ManualEntryUiState, onAction: (ManualEntryAction) -> Unit) {
    var isPickingDate by rememberSaveable { mutableStateOf(false) }
    var isPickingTime by rememberSaveable { mutableStateOf(false) }
    Row {
        QuietButton(LocalContext.current.dayText(state.date), { isPickingDate = true })
        QuietButton(timeText(state.time), { isPickingTime = true })
    }
    if (isPickingDate) {
        DateDialog(state.date, { onAction(ManualEntryAction.ChangeDate(it)) }, { isPickingDate = false })
    }
    if (isPickingTime) {
        TimeDialog(
            stringResource(R.string.manual_time),
            state.time,
            { onAction(ManualEntryAction.ChangeTime(it)) },
            { isPickingTime = false },
        )
    }
}

@ScreenPreviews
@Composable
private fun ManualEntryScreenPreview() = HisaabTheme {
    ManualEntryScreen(
        ManualEntryUiState(amount = "120", payee = "Auto", note = "station", category = Category.TRAVEL),
        {},
    )
}
