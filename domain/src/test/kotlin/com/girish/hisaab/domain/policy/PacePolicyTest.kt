package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.builders.rupees
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.model.PaceForecast.WillCross
import com.girish.hisaab.domain.policy.PacePolicy.LastAlert
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.time.LocalDate

class PacePolicyTest {
    private fun dec(day: Int) = LocalDate.of(2026, 12, day)

    private data class Case(
        val name: String,
        val today: LocalDate,
        val cross: LocalDate,
        val last: LastAlert?,
        val expected: Boolean,
    )

    @Test
    fun shouldNotify_rulesOfFrF5() {
        val november = LastAlert(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 28))
        listOf(
            Case("before day 7", dec(6), dec(20), null, false),
            Case("day 7, first this month", dec(7), dec(20), null, true),
            Case("last alert was in November", dec(8), dec(20), november, true),
            Case(
                "new month but under 7 days ago",
                dec(7),
                dec(20),
                LastAlert(LocalDate.of(2026, 11, 30), dec(1)),
                true,
            ),
            Case("same forecast", dec(20), dec(28), LastAlert(dec(8), dec(28)), false),
            Case("2 days earlier", dec(20), dec(26), LastAlert(dec(8), dec(28)), false),
            Case("3 days earlier", dec(20), dec(25), LastAlert(dec(8), dec(28)), true),
            Case("3 days earlier but only 6 days later", dec(14), dec(25), LastAlert(dec(8), dec(28)), false),
        ).forEach { case ->
            val result = PacePolicy.shouldNotify(WillCross(case.cross, 320.rupees), case.today, case.last)
            assertWithMessage(case.name).that(result).isEqualTo(case.expected)
        }
    }

    @Test
    fun shouldNotify_onlyWhenItWillCross() {
        listOf(PaceForecast.AlreadyCrossed, PaceForecast.OnTrack(1.rupees)).forEach {
            assertWithMessage("$it").that(PacePolicy.shouldNotify(it, dec(15), null)).isFalse()
        }
    }
}
