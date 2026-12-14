package com.girish.hisaab.ui.components

import android.app.Activity
import android.content.Context
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import com.girish.hisaab.core.health.HealthCheck
import com.girish.hisaab.core.oem.OemBackgroundSettings
import com.girish.hisaab.core.permission.AppPermissions
import com.girish.hisaab.core.util.appDetailsIntent
import com.girish.hisaab.core.util.batteryExemptionIntent
import com.girish.hisaab.core.util.notificationSettingsIntent
import com.girish.hisaab.core.util.startFirstAvailable

/**
 * Returns what a "Fix" or "Allow" button does for each check. When Android won't show its question any more, this
 * opens the settings page instead, so there's always a way forward.
 *
 * @param onChanged runs after Android's permission question is answered
 */
@Composable
fun rememberHealthFixer(onChanged: () -> Unit): (HealthCheck) -> Unit {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answers ->
        val refused = answers.filterValues { !it }.keys
        if (refused.isNotEmpty() && refused.none { activity.canAskAgain(it) }) {
            context.openSettingsFor(refused)
        }
        onChanged()
    }
    return { check ->
        when (check) {
            HealthCheck.SMS -> launcher.launch(AppPermissions.SMS)

            HealthCheck.SIM -> launcher.launch(arrayOf(AppPermissions.PHONE))

            HealthCheck.NOTIFICATIONS -> {
                val permission = AppPermissions.notifications
                if (permission == null) {
                    context.openNotificationSettings()
                } else {
                    launcher.launch(arrayOf(permission))
                }
            }

            HealthCheck.BATTERY -> context.startFirstAvailable(listOf(context.batteryExemptionIntent()))

            HealthCheck.BRAND -> context.startFirstAvailable(OemBackgroundSettings.stepFor()?.screens.orEmpty())

            HealthCheck.CAPTURE -> context.startFirstAvailable(emptyList())
        }
    }
}

private fun Activity?.canAskAgain(permission: String): Boolean =
    this != null && ActivityCompat.shouldShowRequestPermissionRationale(this, permission)

private fun Context.openSettingsFor(permissions: Set<String>) {
    if (AppPermissions.notifications in
        permissions
    ) {
        openNotificationSettings()
    } else {
        startFirstAvailable(listOf(appDetailsIntent()))
    }
}

private fun Context.openNotificationSettings() = startFirstAvailable(listOf(notificationSettingsIntent()))
