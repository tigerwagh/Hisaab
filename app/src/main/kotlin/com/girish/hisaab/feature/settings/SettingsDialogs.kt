package com.girish.hisaab.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.girish.hisaab.R
import com.girish.hisaab.domain.constants.NoteConstants
import com.girish.hisaab.domain.constants.ReminderConstants
import com.girish.hisaab.domain.model.AppSettings
import com.girish.hisaab.domain.model.ReminderInterval
import com.girish.hisaab.ui.components.AppDialog
import com.girish.hisaab.ui.components.AppTextField
import com.girish.hisaab.ui.components.ChoiceOption
import com.girish.hisaab.ui.components.TimeDialog
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.timeText

enum class SettingsDialog { REMINDER, NIGHT_START, NIGHT_END, QUICK_NOTES, RETENTION, SENDERS }

private val RETENTION_CHOICES = listOf(30, 90, 180, 365)
private const val MINUTES_PER_HOUR = 60L

@Composable
fun SettingsDialogs(
    dialog: SettingsDialog,
    settings: AppSettings,
    onAction: (SettingsAction) -> Unit,
    onClose: () -> Unit,
) {
    val pause = settings.nightPause
    when (dialog) {
        SettingsDialog.REMINDER ->
            ReminderDialog(settings.reminderInterval, { onAction(SettingsAction.SetReminder(it)) }, onClose)

        SettingsDialog.NIGHT_START -> TimeDialog(
            stringResource(R.string.settings_night_start),
            pause.start,
            { onAction(SettingsAction.SetNightPause(pause.copy(start = it))) },
            onClose,
        )

        SettingsDialog.NIGHT_END -> TimeDialog(
            stringResource(R.string.settings_night_end),
            pause.end,
            { onAction(SettingsAction.SetNightPause(pause.copy(end = it))) },
            onClose,
        )

        SettingsDialog.QUICK_NOTES ->
            QuickNotesDialog(settings.quickNotes, { onAction(SettingsAction.SetQuickNotes(it)) }, onClose)

        SettingsDialog.RETENTION -> ChoiceDialog(
            stringResource(R.string.settings_retention),
            RETENTION_CHOICES.map { ChoiceOption(it, retentionText(it)) },
            settings.rawRetentionDays,
            { onAction(SettingsAction.SetRetention(it)) },
            onClose,
        )

        SettingsDialog.SENDERS ->
            SendersDialog(settings.senderAllowlist, { onAction(SettingsAction.SetSenders(it)) }, onClose)
    }
}

@Composable
internal fun reminderText(interval: ReminderInterval): String = when (interval) {
    ReminderInterval.Off -> stringResource(R.string.settings_reminder_off)

    is ReminderInterval.DailyAt -> stringResource(R.string.settings_reminder_daily, timeText(interval.time))

    is ReminderInterval.Every -> {
        val minutes = interval.duration.toMinutes()
        if (minutes <= MINUTES_PER_HOUR) {
            stringResource(R.string.settings_reminder_minutes, minutes)
        } else {
            stringResource(R.string.settings_reminder_hours, minutes / MINUTES_PER_HOUR)
        }
    }
}

@Composable
private fun ReminderDialog(current: ReminderInterval, onPick: (ReminderInterval) -> Unit, onClose: () -> Unit) {
    var isPickingTime by rememberSaveable { mutableStateOf(false) }
    val daily = current as? ReminderInterval.DailyAt ?: ReminderInterval.DailyAt(ReminderConstants.DEFAULT_DAILY_TIME)
    if (isPickingTime) {
        val title = stringResource(R.string.settings_reminder)
        TimeDialog(title, daily.time, { onPick(ReminderInterval.DailyAt(it)) }, onClose)
        return
    }
    val choices = listOf(ReminderInterval.Off) + ReminderConstants.INTERVAL_CHOICES.map(ReminderInterval::Every) + daily
    ChoiceDialog(
        title = stringResource(R.string.settings_reminder),
        options = choices.map { ChoiceOption(it, reminderText(it)) },
        selected = current,
        onPick = { if (it is ReminderInterval.DailyAt) isPickingTime = true else onPick(it) },
        onClose = { if (!isPickingTime) onClose() },
    )
}

/** Saves and closes as soon as something is chosen. */
@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<ChoiceOption<T>>,
    selected: T,
    onPick: (T) -> Unit,
    onClose: () -> Unit,
) {
    AppDialog(title, stringResource(R.string.action_close), onClose, onClose) {
        Column {
            options.forEach { option ->
                val pick = {
                    onPick(option.value)
                    onClose()
                }
                Row(Modifier.fillMaxWidth().clickable(onClick = pick), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(option.value == selected, pick)
                    Text(option.label, color = HisaabTheme.colors.textPrimary, style = HisaabTheme.type.body)
                }
            }
        }
    }
}

@Composable
private fun QuickNotesDialog(current: List<String>, onSave: (List<String>) -> Unit, onClose: () -> Unit) {
    var notes by rememberSaveable {
        mutableStateOf(List(NoteConstants.MAX_QUICK_NOTES) { current.getOrElse(it) { "" } })
    }
    AppDialog(
        title = stringResource(R.string.settings_quick_notes),
        confirm = stringResource(R.string.action_save),
        onConfirm = {
            onSave(notes)
            onClose()
        },
        onDismiss = onClose,
    ) {
        Column {
            notes.forEachIndexed { index, note ->
                AppTextField(
                    note,
                    { text -> notes = notes.toMutableList().also { it[index] = text } },
                    stringResource(R.string.settings_quick_note_label, index + 1),
                )
            }
        }
    }
}

@Composable
private fun SendersDialog(current: Set<String>, onSave: (String) -> Unit, onClose: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(current.joinToString(", ")) }
    AppDialog(
        title = stringResource(R.string.settings_senders),
        confirm = stringResource(R.string.action_save),
        onConfirm = {
            onSave(text)
            onClose()
        },
        onDismiss = onClose,
    ) {
        AppTextField(
            text,
            { text = it },
            stringResource(R.string.settings_senders),
            hint = stringResource(R.string.settings_senders_hint),
        )
    }
}
