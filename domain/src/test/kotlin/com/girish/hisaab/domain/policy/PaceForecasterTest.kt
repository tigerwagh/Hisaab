package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.builders.rupees
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PaceForecast.AlreadyCrossed
import com.girish.hisaab.domain.model.PaceForecast.OnTrack
import com.girish.hisaab.domain.model.PaceForecast.WillCross
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class PaceForecasterTest {
    private val today = LocalDate.of(2026, 12, 12)

    private fun days(vararg rupees: Int) = rupees.map { it.rupees } + List(14 - rupees.size) { Money.ZERO }

    @Test
    fun forecast_specExampleF7_crossesOn22Dec() {
        val steady = List(14) { 320.rupees }
        assertThat(PaceForecaster.forecast(steady, 4800.rupees, 8000.rupees, today))
            .isEqualTo(WillCross(LocalDate.of(2026, 12, 22), 320.rupees))
    }

    @Test
    fun forecast_biggestDayIsLeftOut() {
        // ₹15,000 of rent on one day, ₹130 spread over the others → ₹10 a day
        val result = PaceForecaster.forecast(days(15_000, 130), 100.rupees, 8000.rupees, today)
        assertThat(result).isEqualTo(OnTrack(290.rupees))
    }

    @Test
    fun forecast_alreadyAtLimit() = assertThat(PaceForecaster.forecast(days(), 8000.rupees, 8000.rupees, today))
        .isEqualTo(AlreadyCrossed)

    @Test
    fun forecast_noSpending_isOnTrack() {
        assertThat(PaceForecaster.forecast(days(), 50.rupees, 8000.rupees, today)).isEqualTo(OnTrack(50.rupees))
        assertThat(PaceForecaster.forecast(emptyList(), 50.rupees, 8000.rupees, today)).isEqualTo(OnTrack(50.rupees))
    }

    @Test
    fun forecast_crossingOnTheLastDayCounts_theDayAfterDoesNot() {
        val steady = List(14) { 100.rupees }
        assertThat(PaceForecaster.forecast(steady, 100.rupees, 2000.rupees, today))
            .isEqualTo(WillCross(LocalDate.of(2026, 12, 31), 100.rupees))
        assertThat(PaceForecaster.forecast(steady, 100.rupees, 2001.rupees, today)).isEqualTo(OnTrack(2000.rupees))
    }
}
