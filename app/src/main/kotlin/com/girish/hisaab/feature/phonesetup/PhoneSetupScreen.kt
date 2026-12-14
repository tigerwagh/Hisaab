package com.girish.hisaab.feature.phonesetup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.girish.hisaab.R
import com.girish.hisaab.core.health.HealthCheck
import com.girish.hisaab.core.health.HealthItem
import com.girish.hisaab.core.health.HealthStatus
import com.girish.hisaab.ui.components.AppIcon
import com.girish.hisaab.ui.components.QuietButton
import com.girish.hisaab.ui.components.ScreenScaffold
import com.girish.hisaab.ui.components.SettingRow
import com.girish.hisaab.ui.components.title
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.ScreenPreviews
import com.girish.hisaab.ui.util.UiText

@Composable
fun PhoneSetupScreen(state: PhoneSetupUiState, onAction: (PhoneSetupAction) -> Unit, modifier: Modifier = Modifier) {
    ScreenScaffold(
        stringResource(R.string.setup_title),
        modifier,
        onBack = { onAction(PhoneSetupAction.GoBack) },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            state.items.forEach { item -> HealthRow(item) { onAction(PhoneSetupAction.Fix(item.check)) } }
        }
    }
}

@Composable
private fun HealthRow(item: HealthItem, onFix: () -> Unit) {
    SettingRow(stringResource(item.check.title), hint = item.detail?.resolve(LocalContext.current)) {
        when (item.status) {
            HealthStatus.OK ->
                AppIcon(R.drawable.ic_check_circle, stringResource(R.string.setup_ok), tint = HisaabTheme.colors.credit)

            HealthStatus.PROBLEM -> {
                AppIcon(R.drawable.ic_error, stringResource(R.string.setup_problem), tint = HisaabTheme.colors.danger)
                QuietButton(stringResource(R.string.action_fix), onFix)
            }

            HealthStatus.CHECK -> {
                AppIcon(R.drawable.ic_info, stringResource(R.string.setup_check), tint = HisaabTheme.colors.warning)
                QuietButton(stringResource(R.string.action_open), onFix)
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun PhoneSetupScreenPreview() = HisaabTheme {
    val items = listOf(
        HealthItem(HealthCheck.SMS, HealthStatus.OK),
        HealthItem(HealthCheck.BATTERY, HealthStatus.PROBLEM, UiText(R.string.setup_battery_problem)),
        HealthItem(HealthCheck.BRAND, HealthStatus.CHECK, UiText(R.string.oem_samsung)),
    )
    PhoneSetupScreen(PhoneSetupUiState(items), {})
}
