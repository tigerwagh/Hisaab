package com.girish.hisaab.core.health

import android.content.Context
import com.girish.hisaab.R
import com.girish.hisaab.core.oem.OemBackgroundSettings
import com.girish.hisaab.core.permission.AppPermissions
import com.girish.hisaab.core.util.isIgnoringBatteryOptimizations
import com.girish.hisaab.domain.repository.SettingsRepository
import com.girish.hisaab.domain.usecase.GetCaptureHealthUseCase
import com.girish.hisaab.ingest.SimInfoReader
import com.girish.hisaab.ui.util.UiText
import com.girish.hisaab.ui.util.dateTimeText
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject

enum class HealthCheck { SMS, NOTIFICATIONS, BATTERY, BRAND, SIM, CAPTURE }

/** [CHECK] is for settings Android doesn't let an app read, so only I can tell. */
enum class HealthStatus { OK, PROBLEM, CHECK }

data class HealthItem(val check: HealthCheck, val status: HealthStatus, val detail: UiText? = null)

/** Everything that could stop the app from capturing payments (SPEC FR-U8). */
class HealthChecker @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val sims: SimInfoReader,
    private val captureHealth: GetCaptureHealthUseCase,
) {
    suspend fun check(): List<HealthItem> = listOfNotNull(
        item(HealthCheck.SMS, AppPermissions.hasSms(context), R.string.setup_sms_problem),
        item(HealthCheck.NOTIFICATIONS, AppPermissions.canNotify(context), R.string.setup_notifications_problem),
        item(HealthCheck.BATTERY, context.isIgnoringBatteryOptimizations(), R.string.setup_battery_problem),
        OemBackgroundSettings.stepFor()?.let {
            HealthItem(HealthCheck.BRAND, HealthStatus.CHECK, UiText(it.instruction))
        },
        sim(),
        capture(),
    )

    private fun item(check: HealthCheck, isOk: Boolean, problem: Int) =
        if (isOk) HealthItem(check, HealthStatus.OK) else HealthItem(check, HealthStatus.PROBLEM, UiText(problem))

    private suspend fun sim(): HealthItem {
        val subId = settings.settings.first().bankSimSubId
        val info = subId?.let(sims::find)
        return when {
            subId == null -> HealthItem(HealthCheck.SIM, HealthStatus.OK, UiText(R.string.setup_sim_unknown))

            info != null ->
                HealthItem(HealthCheck.SIM, HealthStatus.OK, UiText(R.string.setup_sim_named, info.slot, info.carrier))

            sims.canRead() -> HealthItem(HealthCheck.SIM, HealthStatus.PROBLEM, UiText(R.string.setup_sim_missing))

            else -> HealthItem(HealthCheck.SIM, HealthStatus.CHECK, UiText(R.string.setup_sim_no_name))
        }
    }

    private suspend fun capture(): HealthItem? {
        if (!AppPermissions.hasSms(context)) return null // Already reported above.
        val health = captureHealth()
        val last = health.lastSmsAt
        return when {
            !health.isHealthy -> HealthItem(
                HealthCheck.CAPTURE,
                HealthStatus.PROBLEM,
                UiText(R.string.setup_capture_blocked, health.recoveredThisWeek),
            )

            last == null -> HealthItem(HealthCheck.CAPTURE, HealthStatus.OK, UiText(R.string.setup_capture_none))

            else -> HealthItem(
                HealthCheck.CAPTURE,
                HealthStatus.OK,
                UiText(R.string.setup_capture_at, context.dateTimeText(last)),
            )
        }
    }
}
