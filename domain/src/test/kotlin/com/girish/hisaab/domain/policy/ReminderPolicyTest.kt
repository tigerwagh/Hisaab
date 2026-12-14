package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.fakes.IST
import com.girish.hisaab.domain.fakes.ist
import com.girish.hisaab.domain.model.NightPause
import com.girish.hisaab.domain.model.ReminderInterval
import com.girish.hisaab.domain.model.ReminderInterval.DailyAt
import com.girish.hisaab.domain.model.ReminderInterval.Every
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.time.Duration
import java.time.LocalTime

class ReminderPolicyTest {
    private val hourly = Every(Duration.ofMinutes(60))

    private data class Case(
        val name: String,
        val now: String,
        val oldest: String?,
        val last: String?,
        val interval: ReminderInterval,
        val expected: String?,
    )

    @Test
    fun nextFireAt_table() = listOf(
        Case("nothing to answer", "12T14:30", null, null, hourly, null),
        Case("reminders off", "12T14:30", "12T14:20", null, ReminderInterval.Off, null),
        Case("first reminder counts from the oldest", "12T14:30", "12T14:20", null, hourly, "12T15:20"),
        Case("then counts from the last reminder", "12T15:21", "12T14:20", "12T15:20", hourly, "12T16:20"),
        Case("an old reminder doesn't matter", "12T14:30", "12T14:20", "11T09:00", hourly, "12T15:20"),
        Case("overdue fires now", "12T18:00", "12T14:20", null, hourly, "12T18:00"),
        Case("night pause moves it to the morning", "12T22:10", "12T21:30", null, hourly, "13T08:00"),
        Case("after midnight, same morning", "13T00:30", "13T00:10", null, hourly, "13T08:00"),
        Case("pause start counts as paused", "12T21:00", "12T21:00", null, hourly, "13T08:00"),
        Case("daily, later today", "12T14:30", "12T14:20", null, DailyAt(LocalTime.of(20, 0)), "12T20:00"),
        Case("daily, tomorrow", "12T20:00", "12T14:20", null, DailyAt(LocalTime.of(20, 0)), "13T20:00"),
    ).forEach { case ->
        val actual = ReminderPolicy.nextFireAt(
            ist("2026-12-${case.now}").atZone(IST),
            case.oldest?.let { ist("2026-12-$it") },
            case.last?.let { ist("2026-12-$it") },
            case.interval,
            NightPause(),
        )
        assertWithMessage(case.name).that(actual).isEqualTo(case.expected?.let { ist("2026-12-$it") })
    }

    @Test
    fun pushOutOf_disabledOrDaytimePause() {
        val night = ist("2026-12-12T23:10").atZone(IST)
        val siesta = NightPause(start = LocalTime.of(13, 0), end = LocalTime.of(15, 0))

        assertThat(ReminderPolicy.pushOutOf(NightPause(enabled = false), night)).isEqualTo(night)
        assertThat(ReminderPolicy.pushOutOf(siesta, night)).isEqualTo(night)
        assertThat(ReminderPolicy.pushOutOf(siesta, ist("2026-12-12T14:00").atZone(IST)).toInstant())
            .isEqualTo(ist("2026-12-12T15:00"))
    }
}
