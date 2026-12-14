package com.girish.hisaab.domain.time

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Duration
import java.time.LocalDate

/** Emits today's date now and again just after every midnight, so open screens roll over to the new day. */
fun AppClock.days(): Flow<LocalDate> = flow {
    while (true) {
        val day = today()
        emit(day)
        val nextMidnight = day.plusDays(1).atStartOfDay(zone()).toInstant()
        delay(Duration.between(now(), nextMidnight).toMillis().coerceAtLeast(MIN_DELAY_MS))
    }
}

private const val MIN_DELAY_MS = 1_000L
