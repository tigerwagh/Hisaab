package com.girish.hisaab.data.mapper

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import com.girish.hisaab.data.datastore.SettingsKeys
import com.girish.hisaab.domain.constants.ReminderConstants
import com.girish.hisaab.domain.model.AppSettings
import com.girish.hisaab.domain.model.NightPause
import com.girish.hisaab.domain.model.ReminderInterval
import java.time.Duration
import java.time.Instant
import java.time.LocalTime

private const val QUICK_NOTE_SEPARATOR = "\n"
private val DEFAULTS = AppSettings()

internal fun Preferences.toDomain() = AppSettings(
    onboardingDone = this[SettingsKeys.ONBOARDING_DONE] ?: DEFAULTS.onboardingDone,
    reminderInterval = reminderInterval(),
    nightPause = NightPause(
        enabled = this[SettingsKeys.NIGHT_PAUSE_ENABLED] ?: DEFAULTS.nightPause.enabled,
        start = time(SettingsKeys.NIGHT_PAUSE_START) ?: DEFAULTS.nightPause.start,
        end = time(SettingsKeys.NIGHT_PAUSE_END) ?: DEFAULTS.nightPause.end,
    ),
    quickNotes = this[SettingsKeys.QUICK_NOTES]?.split(QUICK_NOTE_SEPARATOR)?.filter { it.isNotBlank() }.orEmpty(),
    showDetailsOnLockScreen = this[SettingsKeys.LOCKSCREEN_DETAILS] ?: DEFAULTS.showDetailsOnLockScreen,
    senderAllowlist = this[SettingsKeys.SENDER_ALLOWLIST] ?: DEFAULTS.senderAllowlist,
    bankSimSubId = this[SettingsKeys.BANK_SIM_SUB_ID],
    rawRetentionDays = this[SettingsKeys.RAW_RETENTION_DAYS] ?: DEFAULTS.rawRetentionDays,
    appLockEnabled = this[SettingsKeys.APP_LOCK_ENABLED] ?: DEFAULTS.appLockEnabled,
    hideInRecents = this[SettingsKeys.HIDE_IN_RECENTS] ?: DEFAULTS.hideInRecents,
    historyImportedAt = this[SettingsKeys.HISTORY_IMPORTED_AT]?.let(Instant::ofEpochMilli),
    lastReconciledAt = this[SettingsKeys.LAST_RECONCILED_AT]?.let(Instant::ofEpochMilli),
    lastReminderAt = this[SettingsKeys.LAST_REMINDER_AT]?.let(Instant::ofEpochMilli),
)

internal fun AppSettings.writeTo(prefs: MutablePreferences) {
    prefs[SettingsKeys.ONBOARDING_DONE] = onboardingDone
    prefs[SettingsKeys.NIGHT_PAUSE_ENABLED] = nightPause.enabled
    prefs[SettingsKeys.NIGHT_PAUSE_START] = nightPause.start.toSecondOfDay()
    prefs[SettingsKeys.NIGHT_PAUSE_END] = nightPause.end.toSecondOfDay()
    prefs[SettingsKeys.QUICK_NOTES] = quickNotes.joinToString(QUICK_NOTE_SEPARATOR)
    prefs[SettingsKeys.LOCKSCREEN_DETAILS] = showDetailsOnLockScreen
    prefs[SettingsKeys.SENDER_ALLOWLIST] = senderAllowlist
    prefs[SettingsKeys.RAW_RETENTION_DAYS] = rawRetentionDays
    prefs[SettingsKeys.APP_LOCK_ENABLED] = appLockEnabled
    prefs[SettingsKeys.HIDE_IN_RECENTS] = hideInRecents
    prefs.putOrRemove(SettingsKeys.BANK_SIM_SUB_ID, bankSimSubId)
    prefs.putOrRemove(SettingsKeys.HISTORY_IMPORTED_AT, historyImportedAt?.toEpochMilli())
    prefs.putOrRemove(SettingsKeys.LAST_RECONCILED_AT, lastReconciledAt?.toEpochMilli())
    prefs.putOrRemove(SettingsKeys.LAST_REMINDER_AT, lastReminderAt?.toEpochMilli())
    prefs[SettingsKeys.REMINDER_INTERVAL] = when (val interval = reminderInterval) {
        ReminderInterval.Off -> SettingsKeys.OFF

        is ReminderInterval.Every -> interval.duration.toMinutes()

        is ReminderInterval.DailyAt -> {
            prefs[SettingsKeys.REMINDER_DAILY_TIME] = interval.time.toSecondOfDay()
            SettingsKeys.DAILY
        }
    }
}

private fun Preferences.reminderInterval(): ReminderInterval = when (val saved = this[SettingsKeys.REMINDER_INTERVAL]) {
    null -> DEFAULTS.reminderInterval

    SettingsKeys.OFF -> ReminderInterval.Off

    SettingsKeys.DAILY ->
        ReminderInterval.DailyAt(time(SettingsKeys.REMINDER_DAILY_TIME) ?: ReminderConstants.DEFAULT_DAILY_TIME)

    else -> ReminderInterval.Every(Duration.ofMinutes(saved))
}

private fun Preferences.time(key: Preferences.Key<Int>): LocalTime? =
    this[key]?.let { LocalTime.ofSecondOfDay(it.toLong()) }

private fun <T> MutablePreferences.putOrRemove(key: Preferences.Key<T>, value: T?) {
    if (value == null) remove(key) else this[key] = value
}
