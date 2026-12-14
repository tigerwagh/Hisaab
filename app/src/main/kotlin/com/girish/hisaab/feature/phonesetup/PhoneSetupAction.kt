package com.girish.hisaab.feature.phonesetup

import com.girish.hisaab.core.health.HealthCheck

sealed interface PhoneSetupAction {
    data object GoBack : PhoneSetupAction

    data object Refresh : PhoneSetupAction

    data class Fix(val check: HealthCheck) : PhoneSetupAction
}
