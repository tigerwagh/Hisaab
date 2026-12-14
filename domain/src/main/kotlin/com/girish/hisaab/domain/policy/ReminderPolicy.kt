package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.model.NightPause
import com.girish.hisaab.domain.model.ReminderInterval
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Works out when the next "needs a note" reminder is due. @see "SPEC FR-R1–R5, ARCHITECTURE §10.7" */
object ReminderPolicy {
    /**
     * Counting from the later of the oldest unanswered transaction and the last reminder means this can be
     * called any number of times without pushing the reminder back.
     */
    fun nextFireAt(
        now: ZonedDateTime,
        oldestUnansweredAt: Instant?,
        lastReminderAt: Instant?,
        interval: ReminderInterval,
        nightPause: NightPause,
    ): Instant? {
        if (oldestUnansweredAt == null) return null
        val candidate = when (interval) {
            ReminderInterval.Off -> return null

            is ReminderInterval.DailyAt -> now.next(interval.time)

            is ReminderInterval.Every -> {
                val countFrom = maxOf(oldestUnansweredAt, lastReminderAt ?: oldestUnansweredAt)
                maxOf(countFrom.plus(interval.duration), now.toInstant()).atZone(now.zone)
            }
        }
        return pushOutOf(nightPause, candidate).toInstant()
    }

    /** 23:10 with a 22:00–08:00 pause → 08:00 the next morning */
    fun pushOutOf(pause: NightPause, time: ZonedDateTime): ZonedDateTime =
        if (pause.enabled && isPaused(pause, time.toLocalTime())) time.next(pause.end) else time

    private fun isPaused(pause: NightPause, time: LocalTime): Boolean = if (pause.start <= pause.end) {
        time >= pause.start && time < pause.end
    } else {
        time >= pause.start || time < pause.end
    }

    private fun ZonedDateTime.next(time: LocalTime): ZonedDateTime {
        val zone: ZoneId = zone
        val today = toLocalDate().atTime(time).atZone(zone)
        return if (today > this) today else toLocalDate().plusDays(1).atTime(time).atZone(zone)
    }
}
