package com.girish.hisaab.domain.model

import com.girish.hisaab.domain.constants.ReminderConstants
import com.girish.hisaab.domain.constants.SmsConstants
import java.time.Duration
import java.time.Instant
import java.time.LocalTime

/** How often to be reminded about transactions without a note (SPEC FR-R1). */
sealed interface ReminderInterval {
    data object Off : ReminderInterval

    data class Every(val duration: Duration) : ReminderInterval

    data class DailyAt(val time: LocalTime) : ReminderInterval
}

data class NightPause(
    val enabled: Boolean = true,
    val start: LocalTime = ReminderConstants.NIGHT_START,
    val end: LocalTime = ReminderConstants.NIGHT_END,
)

data class AppSettings(
    val onboardingDone: Boolean = false,
    val reminderInterval: ReminderInterval = ReminderInterval.Every(ReminderConstants.DEFAULT_INTERVAL),
    val nightPause: NightPause = NightPause(),
    val quickNotes: List<String> = emptyList(),
    val showDetailsOnLockScreen: Boolean = false,
    val senderAllowlist: Set<String> = SmsConstants.DEFAULT_ALLOWLIST,
    val bankSimSubId: Int? = null,
    val rawRetentionDays: Int = SmsConstants.DEFAULT_RETENTION_DAYS,
    val appLockEnabled: Boolean = false,
    val hideInRecents: Boolean = false,
    val historyImportedAt: Instant? = null,
    val lastReconciledAt: Instant? = null,
    val lastReminderAt: Instant? = null,
)
