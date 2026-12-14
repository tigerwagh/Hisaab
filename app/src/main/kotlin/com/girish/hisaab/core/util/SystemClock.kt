package com.girish.hisaab.core.util

import com.girish.hisaab.domain.time.AppClock
import java.time.Instant
import java.time.ZoneId

/** The real clock. Everything else takes [AppClock], so this is the only code that asks the phone for the time. */
object SystemClock : AppClock {
    override fun now(): Instant = Instant.now()

    override fun zone(): ZoneId = ZoneId.systemDefault()
}
