package com.girish.hisaab.feature.onboarding

import com.girish.hisaab.core.health.HealthCheck
import com.girish.hisaab.core.health.HealthItem
import com.girish.hisaab.core.health.HealthStatus
import com.girish.hisaab.domain.constants.NoteConstants
import com.girish.hisaab.domain.model.LimitSettings
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.ui.util.UiText

/** The order of SPEC flow F1. */
enum class OnboardingStep { WELCOME, SMS, NOTIFICATIONS, BATTERY, IMPORT, SIM, LIMITS, QUICK_NOTES }

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val health: List<HealthItem> = emptyList(),
    val isImporting: Boolean = false,
    val importResult: UiText? = null,
    /** What I typed for each limit. */
    val limitTexts: Map<PeriodType, String> = emptyMap(),
    /** The typed limits with the empty ones filled in automatically. */
    val derivedLimits: LimitSettings = LimitSettings(),
    val quickNotes: List<String> = List(NoteConstants.MAX_QUICK_NOTES) { "" },
    val error: UiText? = null,
) {
    fun item(check: HealthCheck): HealthItem? = health.find { it.check == check }

    fun isDone(check: HealthCheck): Boolean = item(check)?.status == HealthStatus.OK
}
