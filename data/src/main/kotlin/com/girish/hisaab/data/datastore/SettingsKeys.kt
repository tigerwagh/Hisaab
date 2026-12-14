package com.girish.hisaab.data.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey

/** The only place DataStore keys are defined. Renaming one loses the saved value. */
internal object SettingsKeys {
    val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")

    /** Minutes between reminders, 0 for off, or [DAILY] when [REMINDER_DAILY_TIME] applies. */
    val REMINDER_INTERVAL = longPreferencesKey("reminder_interval")
    val REMINDER_DAILY_TIME = intPreferencesKey("reminder_daily_time")
    val NIGHT_PAUSE_ENABLED = booleanPreferencesKey("night_pause_enabled")
    val NIGHT_PAUSE_START = intPreferencesKey("night_pause_start")
    val NIGHT_PAUSE_END = intPreferencesKey("night_pause_end")
    val QUICK_NOTES = stringPreferencesKey("quick_notes")
    val LOCKSCREEN_DETAILS = booleanPreferencesKey("lockscreen_details")
    val SENDER_ALLOWLIST = stringSetPreferencesKey("sender_allowlist")
    val BANK_SIM_SUB_ID = intPreferencesKey("bank_sim_sub_id")
    val RAW_RETENTION_DAYS = intPreferencesKey("raw_retention_days")
    val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
    val HIDE_IN_RECENTS = booleanPreferencesKey("hide_in_recents")
    val HISTORY_IMPORTED_AT = longPreferencesKey("history_imported_at")
    val LAST_RECONCILED_AT = longPreferencesKey("last_reconciled_at")
    val LAST_REMINDER_AT = longPreferencesKey("last_reminder_at")

    const val DAILY = -1L
    const val OFF = 0L
}
