package com.girish.hisaab.domain.fakes

import com.girish.hisaab.domain.time.AppClock
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

val IST: ZoneId = ZoneId.of("Asia/Kolkata")

/** "2026-12-12T14:30" in India */
fun ist(text: String): Instant = LocalDateTime.parse(text).atZone(IST).toInstant()

class FakeClock(var current: Instant = ist("2026-12-12T14:30")) : AppClock {
    override fun now(): Instant = current

    override fun zone(): ZoneId = IST

    fun advance(duration: Duration) {
        current = current.plus(duration)
    }
}
