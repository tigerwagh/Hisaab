package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.builders.rupees
import com.girish.hisaab.domain.model.LimitMode
import com.girish.hisaab.domain.model.LimitMode.AUTO
import com.girish.hisaab.domain.model.LimitMode.MANUAL
import com.girish.hisaab.domain.model.LimitMode.OFF
import com.girish.hisaab.domain.model.LimitMode.OPEN
import com.girish.hisaab.domain.model.LimitSettings
import com.girish.hisaab.domain.model.PeriodType.DAY
import com.girish.hisaab.domain.model.PeriodType.MONTH
import com.girish.hisaab.domain.model.PeriodType.WEEK
import com.girish.hisaab.domain.usecase.LimitEdit
import com.girish.hisaab.domain.usecase.LimitEdit.Clear
import com.girish.hisaab.domain.usecase.LimitEdit.SetAmount
import com.girish.hisaab.domain.usecase.LimitEdit.TurnOff
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

/** The auto-fill table of SPEC §4.8, plus the mode changes of ARCHITECTURE ADR-004. */
class LimitDeriverTest {
    private data class Case(val name: String, val edits: List<LimitEdit>, val expected: List<Pair<LimitMode, Int?>>)

    private val cases = listOf(
        Case("weekly only", listOf(SetAmount(WEEK, 2000.rupees)), listOf(OPEN to null, MANUAL to 2000, AUTO to 8000)),
        Case("monthly only", listOf(SetAmount(MONTH, 6000.rupees)), listOf(OPEN to null, OPEN to null, MANUAL to 6000)),
        Case("daily only", listOf(SetAmount(DAY, 300.rupees)), listOf(MANUAL to 300, AUTO to 2100, AUTO to 8400)),
        Case(
            "daily and weekly",
            listOf(SetAmount(DAY, 300.rupees), SetAmount(WEEK, 1500.rupees)),
            listOf(MANUAL to 300, MANUAL to 1500, AUTO to 6000),
        ),
        Case(
            "daily and monthly",
            listOf(SetAmount(DAY, 300.rupees), SetAmount(MONTH, 10_000.rupees)),
            listOf(MANUAL to 300, AUTO to 2100, MANUAL to 10_000),
        ),
        Case(
            "weekly off",
            listOf(SetAmount(DAY, 300.rupees), TurnOff(WEEK)),
            listOf(MANUAL to 300, OFF to null, OPEN to null),
        ),
        Case(
            "weekly off then on",
            listOf(SetAmount(DAY, 300.rupees), TurnOff(WEEK), Clear(WEEK)),
            listOf(MANUAL to 300, AUTO to 2100, AUTO to 8400),
        ),
        Case(
            "source cleared",
            listOf(SetAmount(DAY, 300.rupees), Clear(DAY)),
            listOf(OPEN to null, OPEN to null, OPEN to null),
        ),
        Case(
            "source changed",
            listOf(SetAmount(DAY, 300.rupees), SetAmount(DAY, 100.rupees)),
            listOf(MANUAL to 100, AUTO to 700, AUTO to 2800),
        ),
        Case(
            "override then clear",
            listOf(SetAmount(DAY, 300.rupees), SetAmount(WEEK, 1.rupees), Clear(WEEK)),
            listOf(MANUAL to 300, AUTO to 2100, AUTO to 8400),
        ),
    )

    @Test
    fun derive_specTable_fillsUpwardOnly() = cases.forEach { case ->
        val result = case.edits.fold(LimitSettings()) { settings, edit -> edit.applyTo(settings) }
        assertWithMessage(case.name).that(result.all.map { it.mode to it.effective })
            .isEqualTo(case.expected.map { (mode, amount) -> mode to amount?.rupees })
    }
}
