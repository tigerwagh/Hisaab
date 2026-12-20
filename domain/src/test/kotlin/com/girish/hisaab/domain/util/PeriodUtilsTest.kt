package com.girish.hisaab.domain.util

import com.girish.hisaab.domain.fakes.IST
import com.girish.hisaab.domain.fakes.ist
import com.girish.hisaab.domain.model.InsightsRange
import com.girish.hisaab.domain.model.PeriodType
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class PeriodUtilsTest {
    @Test
    fun periodOf_week_runsMondayToSunday() {
        val sunday = periodOf(ist("2026-12-13T23:59:59"), PeriodType.WEEK, IST)
        val monday = periodOf(ist("2026-12-14T00:00"), PeriodType.WEEK, IST)

        assertThat(sunday.firstDay).isEqualTo(LocalDate.of(2026, 12, 7))
        assertThat(sunday.end).isEqualTo(ist("2026-12-14T00:00"))
        assertThat(monday.firstDay).isEqualTo(LocalDate.of(2026, 12, 14))
    }

    @Test
    fun periodOf_dayAndMonth_followTheCalendar() {
        val day = periodOf(ist("2026-12-12T14:30"), PeriodType.DAY, IST)
        val month = periodOf(ist("2028-02-29T10:00"), PeriodType.MONTH, IST)

        assertThat(day.start).isEqualTo(ist("2026-12-12T00:00"))
        assertThat(day.end).isEqualTo(ist("2026-12-13T00:00"))
        assertThat(month.start).isEqualTo(ist("2028-02-01T00:00"))
        assertThat(month.end).isEqualTo(ist("2028-03-01T00:00"))
    }

    @Test
    fun contains_includesStartButNotEnd() {
        val day = periodOf(LocalDate.of(2026, 12, 12), PeriodType.DAY, IST)

        assertThat(day.start in day).isTrue()
        assertThat(day.end in day).isFalse()
    }

    @Test
    fun monthHelpers() {
        val day = LocalDate.of(2026, 12, 12)
        assertThat(endOfMonth(day)).isEqualTo(LocalDate.of(2026, 12, 31))
        assertThat(daysLeftInMonth(day)).isEqualTo(19)
    }

    @Test
    fun spanOf_calendar_coversTheWholeWeekOrMonth() {
        val week = spanOf(InsightsRange.Calendar(PeriodType.WEEK, LocalDate.of(2026, 12, 9)), IST)
        val february = spanOf(InsightsRange.Calendar(PeriodType.MONTH, LocalDate.of(2028, 2, 10)), IST)

        assertThat(week.firstDay).isEqualTo(LocalDate.of(2026, 12, 7))
        assertThat(week.lastDay).isEqualTo(LocalDate.of(2026, 12, 13))
        assertThat(week.end).isEqualTo(ist("2026-12-14T00:00"))
        assertThat(february.lastDay).isEqualTo(LocalDate.of(2028, 2, 29))
    }

    @Test
    fun spanOf_custom_includesBothDays_inEitherOrder() {
        val span = spanOf(InsightsRange.Custom(LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 10)), IST)

        assertThat(span.firstDay).isEqualTo(LocalDate.of(2026, 12, 10))
        assertThat(span.start).isEqualTo(ist("2026-12-10T00:00"))
        assertThat(span.end).isEqualTo(ist("2026-12-13T00:00"))
    }

    @Test
    fun shift_movesByWholePeriods() {
        val month = InsightsRange.Calendar(PeriodType.MONTH, LocalDate.of(2026, 3, 31))
        val custom = InsightsRange.Custom(LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 12))

        assertThat(spanOf(month.shift(-1), IST).firstDay).isEqualTo(LocalDate.of(2026, 2, 1))
        assertThat(
            custom.shift(-1),
        ).isEqualTo(InsightsRange.Custom(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 10)))
        assertThat(custom.shift(1).shift(-1)).isEqualTo(custom)
    }
}
