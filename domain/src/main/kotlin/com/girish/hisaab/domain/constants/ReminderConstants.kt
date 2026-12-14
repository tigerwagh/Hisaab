package com.girish.hisaab.domain.constants

import java.time.Duration
import java.time.LocalTime

object ReminderConstants {
    val DEFAULT_INTERVAL: Duration = Duration.ofMinutes(60)
    val INTERVAL_CHOICES: List<Duration> =
        listOf(Duration.ofMinutes(30), Duration.ofMinutes(60), Duration.ofMinutes(120), Duration.ofHours(4))
    val DEFAULT_DAILY_TIME: LocalTime = LocalTime.of(20, 0)
    val NIGHT_START: LocalTime = LocalTime.of(22, 0)
    val NIGHT_END: LocalTime = LocalTime.of(8, 0)

    /** Above this many unanswered transactions only a summary is shown (SPEC FR-R3). */
    const val MAX_INDIVIDUAL_PROMPTS = 5
}
