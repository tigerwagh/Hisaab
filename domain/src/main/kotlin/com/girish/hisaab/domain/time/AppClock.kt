package com.girish.hisaab.domain.time

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The only source of the current time, so tests can control it. */
interface AppClock {
    fun now(): Instant

    fun zone(): ZoneId
}

fun AppClock.today(): LocalDate = now().atZone(zone()).toLocalDate()
