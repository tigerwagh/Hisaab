package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.constants.LimitConstants
import com.girish.hisaab.domain.model.LimitMode
import com.girish.hisaab.domain.model.LimitSetting
import com.girish.hisaab.domain.model.LimitSettings
import com.girish.hisaab.domain.model.Money

/**
 * Fills limits in from the next-shorter one, never from a longer one.
 * @see "SPEC FR-L3–L5, ARCHITECTURE ADR-004"
 */
object LimitDeriver {
    fun derive(settings: LimitSettings): LimitSettings {
        val day = if (settings.day.mode == LimitMode.AUTO) settings.day.opened() else settings.day
        val week = settings.week.filledFrom(day, LimitConstants.WEEK_FROM_DAY_MULTIPLIER)
        val month = settings.month.filledFrom(week, LimitConstants.MONTH_FROM_WEEK_MULTIPLIER)
        return LimitSettings(day, week, month)
    }

    private fun LimitSetting.filledFrom(source: LimitSetting, multiplier: Int): LimitSetting {
        if (mode == LimitMode.MANUAL || mode == LimitMode.OFF) return this
        val sourceAmount: Money = source.effective ?: return opened()
        return copy(mode = LimitMode.AUTO, amount = sourceAmount * multiplier)
    }

    private fun LimitSetting.opened() = copy(mode = LimitMode.OPEN, amount = null)
}
