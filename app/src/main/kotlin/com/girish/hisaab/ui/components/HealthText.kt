package com.girish.hisaab.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.girish.hisaab.R
import com.girish.hisaab.core.health.HealthCheck

@get:StringRes
val HealthCheck.title: Int
    get() = when (this) {
        HealthCheck.SMS -> R.string.setup_sms
        HealthCheck.NOTIFICATIONS -> R.string.setup_notifications
        HealthCheck.BATTERY -> R.string.setup_battery
        HealthCheck.BRAND -> R.string.setup_brand
        HealthCheck.SIM -> R.string.setup_sim
        HealthCheck.CAPTURE -> R.string.setup_capture
    }

@get:DrawableRes
val HealthCheck.icon: Int
    get() = when (this) {
        HealthCheck.SMS -> R.drawable.ic_sms
        HealthCheck.NOTIFICATIONS -> R.drawable.ic_notifications
        HealthCheck.BATTERY -> R.drawable.ic_battery_full
        HealthCheck.BRAND -> R.drawable.ic_settings
        HealthCheck.SIM -> R.drawable.ic_sim_card
        HealthCheck.CAPTURE -> R.drawable.ic_history
    }
