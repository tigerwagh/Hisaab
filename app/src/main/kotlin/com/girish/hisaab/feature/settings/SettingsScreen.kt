package com.girish.hisaab.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.girish.hisaab.R
import com.girish.hisaab.data.export.ExportFormat
import com.girish.hisaab.domain.model.AppSettings
import com.girish.hisaab.ui.components.AppIcon
import com.girish.hisaab.ui.components.ScreenScaffold
import com.girish.hisaab.ui.components.SectionHeader
import com.girish.hisaab.ui.components.SettingRow
import com.girish.hisaab.ui.components.SwitchRow
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.ScreenPreviews
import com.girish.hisaab.ui.util.timeText

@Composable
fun SettingsScreen(state: SettingsUiState, onAction: (SettingsAction) -> Unit, modifier: Modifier = Modifier) {
    var dialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    ScreenScaffold(
        stringResource(R.string.settings_title),
        modifier,
        onBack = { onAction(SettingsAction.GoBack) },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = HisaabTheme.spacing.xl)) {
            ReminderSection(state.settings, onAction) { dialog = it }
            PrivacySection(state, onAction) { dialog = it }
            SmsSection(state, onAction) { dialog = it }
            DataSection(state, onAction)
        }
    }
    dialog?.let { SettingsDialogs(it, state.settings, onAction) { dialog = null } }
}

@Composable
private fun ReminderSection(
    settings: AppSettings,
    onAction: (SettingsAction) -> Unit,
    onOpen: (SettingsDialog) -> Unit,
) {
    val pause = settings.nightPause
    SectionHeader(stringResource(R.string.settings_section_reminders))
    SettingRow(
        stringResource(R.string.settings_reminder),
        hint = reminderText(settings.reminderInterval),
        onClick = { onOpen(SettingsDialog.REMINDER) },
    )
    SwitchRow(
        stringResource(R.string.settings_night_pause),
        pause.enabled,
        { onAction(SettingsAction.SetNightPause(pause.copy(enabled = it))) },
        hint = stringResource(R.string.settings_night_pause_range, timeText(pause.start), timeText(pause.end)),
    )
    if (pause.enabled) {
        SettingRow(
            stringResource(R.string.settings_night_start),
            hint = timeText(pause.start),
            onClick = { onOpen(SettingsDialog.NIGHT_START) },
        )
        SettingRow(
            stringResource(R.string.settings_night_end),
            hint = timeText(pause.end),
            onClick = { onOpen(SettingsDialog.NIGHT_END) },
        )
    }
    SettingRow(
        stringResource(R.string.settings_quick_notes),
        hint = settings.quickNotes.joinToString(" · ").ifEmpty { stringResource(R.string.settings_quick_notes_empty) },
        onClick = { onOpen(SettingsDialog.QUICK_NOTES) },
    )
}

@Composable
private fun PrivacySection(
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    onOpen: (SettingsDialog) -> Unit,
) {
    val settings = state.settings
    SectionHeader(stringResource(R.string.settings_section_privacy))
    SwitchRow(
        stringResource(R.string.settings_lock_screen),
        settings.showDetailsOnLockScreen,
        { onAction(SettingsAction.SetLockScreenDetails(it)) },
    )
    val canToggleLock = state.canLock || settings.appLockEnabled
    SwitchRow(
        stringResource(R.string.settings_app_lock),
        settings.appLockEnabled,
        { if (canToggleLock) onAction(SettingsAction.SetAppLock(it)) },
        hint = stringResource(
            if (state.canLock) R.string.settings_app_lock_hint else R.string.settings_app_lock_unavailable,
        ),
    )
    SwitchRow(
        stringResource(R.string.settings_hide_recents),
        settings.hideInRecents,
        { onAction(SettingsAction.SetHideInRecents(it)) },
    )
    SettingRow(
        stringResource(R.string.settings_retention),
        hint = retentionText(settings.rawRetentionDays),
        onClick = { onOpen(SettingsDialog.RETENTION) },
    )
}

@Composable
internal fun retentionText(days: Int): String = pluralStringResource(R.plurals.settings_retention_days, days, days)

@Composable
private fun SmsSection(state: SettingsUiState, onAction: (SettingsAction) -> Unit, onOpen: (SettingsDialog) -> Unit) {
    val working = if (state.isBusy) stringResource(R.string.message_working) else null
    SectionHeader(stringResource(R.string.settings_section_sms))
    SettingRow(
        stringResource(R.string.settings_phone_setup),
        hint = stringResource(R.string.settings_phone_setup_hint),
        onClick = { onAction(SettingsAction.OpenPhoneSetup) },
    ) { AppIcon(R.drawable.ic_chevron_right, null) }
    SettingRow(
        stringResource(R.string.settings_senders),
        hint = state.settings.senderAllowlist.joinToString(", "),
        onClick = { onOpen(SettingsDialog.SENDERS) },
    )
    SettingRow(
        stringResource(R.string.settings_import),
        hint = working ?: stringResource(R.string.settings_import_hint),
        onClick = { onAction(SettingsAction.ImportHistory) },
    )
    SettingRow(
        stringResource(R.string.settings_reprocess),
        hint = working ?: stringResource(R.string.settings_reprocess_hint),
        onClick = { onAction(SettingsAction.Reprocess) },
    )
}

@Composable
private fun DataSection(state: SettingsUiState, onAction: (SettingsAction) -> Unit) {
    SectionHeader(stringResource(R.string.settings_section_data))
    SettingRow(
        stringResource(R.string.settings_export_csv),
        onClick = { onAction(SettingsAction.ChooseExportFile(ExportFormat.CSV)) },
    ) { AppIcon(R.drawable.ic_upload_file, null) }
    SettingRow(
        stringResource(R.string.settings_export_json),
        onClick = { onAction(SettingsAction.ChooseExportFile(ExportFormat.JSON)) },
    ) { AppIcon(R.drawable.ic_upload_file, null) }
    Text(
        stringResource(R.string.settings_about, state.version),
        Modifier.padding(top = HisaabTheme.spacing.lg),
        color = HisaabTheme.colors.textSecondary,
        style = HisaabTheme.type.caption,
    )
}

@ScreenPreviews
@Composable
private fun SettingsScreenPreview() = HisaabTheme {
    SettingsScreen(SettingsUiState(AppSettings(quickNotes = listOf("Chai", "Lunch")), version = "0.1.0"), {})
}
