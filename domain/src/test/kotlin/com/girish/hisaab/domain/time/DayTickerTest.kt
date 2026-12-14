package com.girish.hisaab.domain.time

import app.cash.turbine.test
import com.girish.hisaab.domain.fakes.FakeClock
import com.girish.hisaab.domain.fakes.ist
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class DayTickerTest {
    @Test
    fun days_emitsAgainAfterMidnight() = runTest {
        val clock = FakeClock(ist("2026-12-12T23:59"))
        clock.days().test {
            assertThat(awaitItem()).isEqualTo(LocalDate.of(2026, 12, 12))
            clock.current = ist("2026-12-13T00:00")
            assertThat(awaitItem()).isEqualTo(LocalDate.of(2026, 12, 13))
            cancelAndIgnoreRemainingEvents()
        }
    }
}
