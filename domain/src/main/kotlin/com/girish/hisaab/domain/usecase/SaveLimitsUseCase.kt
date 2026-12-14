package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.handler.LimitAlertHandler
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.LimitMode
import com.girish.hisaab.domain.model.LimitSetting
import com.girish.hisaab.domain.model.LimitSettings
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.model.fail
import com.girish.hisaab.domain.model.outcomeOf
import com.girish.hisaab.domain.policy.LimitDeriver
import com.girish.hisaab.domain.repository.LimitRepository
import javax.inject.Inject

/** One change I make to one limit (SPEC FR-L5). */
sealed interface LimitEdit {
    val period: PeriodType

    data class SetAmount(override val period: PeriodType, val amount: Money) : LimitEdit

    /** Back to automatic, or open when there's nothing to fill it in from. Also turns a limit on again. */
    data class Clear(override val period: PeriodType) : LimitEdit

    data class TurnOff(override val period: PeriodType) : LimitEdit

    fun applyTo(settings: LimitSettings): LimitSettings = LimitDeriver.derive(
        settings.with(
            when (this) {
                is SetAmount -> LimitSetting(period, LimitMode.MANUAL, amount)
                is Clear -> LimitSetting(period, LimitMode.OPEN)
                is TurnOff -> LimitSetting(period, LimitMode.OFF)
            },
        ),
    )
}

class SaveLimitsUseCase @Inject constructor(
    private val limits: LimitRepository,
    private val limitAlerts: LimitAlertHandler,
) {
    /** @param silent true during setup, when spending that came from imported history must not alert */
    suspend operator fun invoke(edits: List<LimitEdit>, silent: Boolean = false): Outcome<Unit> = outcomeOf {
        if (edits.any { it is LimitEdit.SetAmount && !it.amount.isPositive }) fail(DomainError.INVALID_AMOUNT)
        limits.save(edits.fold(limits.get()) { settings, edit -> edit.applyTo(settings) })
        limitAlerts.onLimitsChanged(silent)
    }
}
