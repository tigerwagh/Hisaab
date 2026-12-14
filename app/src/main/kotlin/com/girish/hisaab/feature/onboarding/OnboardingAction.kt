package com.girish.hisaab.feature.onboarding

import com.girish.hisaab.core.health.HealthCheck
import com.girish.hisaab.domain.model.PeriodType

sealed interface OnboardingAction {
    data object Next : OnboardingAction

    data object Back : OnboardingAction

    data object Refresh : OnboardingAction

    data class Allow(val check: HealthCheck) : OnboardingAction

    data object OpenAppInfo : OnboardingAction

    data object Import : OnboardingAction

    data class ChangeLimit(val period: PeriodType, val text: String) : OnboardingAction

    data class ChangeQuickNote(val index: Int, val text: String) : OnboardingAction
}
