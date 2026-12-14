package com.girish.hisaab.feature.settings

import com.girish.hisaab.data.export.ExportFormat
import com.girish.hisaab.domain.model.NightPause
import com.girish.hisaab.domain.model.ReminderInterval

sealed interface SettingsAction {
    data object GoBack : SettingsAction

    data object OpenPhoneSetup : SettingsAction

    data class SetReminder(val interval: ReminderInterval) : SettingsAction

    data class SetNightPause(val pause: NightPause) : SettingsAction

    data class SetQuickNotes(val notes: List<String>) : SettingsAction

    data class SetLockScreenDetails(val show: Boolean) : SettingsAction

    data class SetAppLock(val enabled: Boolean) : SettingsAction

    data class SetHideInRecents(val hide: Boolean) : SettingsAction

    data class SetRetention(val days: Int) : SettingsAction

    data class SetSenders(val text: String) : SettingsAction

    data object ImportHistory : SettingsAction

    data object Reprocess : SettingsAction

    /** Asks where to save the file. */
    data class ChooseExportFile(val format: ExportFormat) : SettingsAction

    data class Export(val format: ExportFormat, val uri: String) : SettingsAction
}
