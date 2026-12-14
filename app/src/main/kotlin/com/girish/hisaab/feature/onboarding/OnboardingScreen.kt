package com.girish.hisaab.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.girish.hisaab.R
import com.girish.hisaab.core.health.HealthCheck
import com.girish.hisaab.domain.model.LimitMode
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.util.format
import com.girish.hisaab.ui.components.AmountField
import com.girish.hisaab.ui.components.AppTextField
import com.girish.hisaab.ui.components.PrimaryButton
import com.girish.hisaab.ui.components.QuietButton
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.ScreenPreviews
import com.girish.hisaab.ui.util.label

@Composable
fun OnboardingScreen(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().systemBarsPadding().imePadding().padding(HisaabTheme.spacing.screen)) {
        LinearProgressIndicator(
            progress = { (state.step.ordinal + 1f) / OnboardingStep.entries.size },
            modifier = Modifier.fillMaxWidth().padding(bottom = HisaabTheme.spacing.xxxl),
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.lg),
        ) {
            StepContent(state, onAction)
            state.error?.let {
                Text(
                    it.resolve(LocalContext.current),
                    color = HisaabTheme.colors.danger,
                    style = HisaabTheme.type.label,
                )
            }
        }
        PrimaryButton(stringResource(state.step.nextLabel), {
            onAction(OnboardingAction.Next)
        }, enabled = !state.isImporting)
        if (state.step != OnboardingStep.WELCOME) {
            QuietButton(stringResource(R.string.action_back), { onAction(OnboardingAction.Back) })
        }
    }
}

private val OnboardingStep.nextLabel: Int
    get() = when (this) {
        OnboardingStep.WELCOME -> R.string.onboarding_start
        OnboardingStep.QUICK_NOTES -> R.string.onboarding_finish
        else -> R.string.action_next
    }

@Composable
private fun ColumnScope.StepContent(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    when (state.step) {
        OnboardingStep.WELCOME ->
            StepText(R.string.onboarding_welcome_title, stringResource(R.string.onboarding_welcome_body))

        OnboardingStep.SMS -> {
            StepText(R.string.onboarding_sms_title, stringResource(R.string.onboarding_sms_body))
            AllowButton(state, HealthCheck.SMS, onAction)
            if (!state.isDone(HealthCheck.SMS)) {
                QuietButton(stringResource(R.string.onboarding_app_info), { onAction(OnboardingAction.OpenAppInfo) })
            }
        }

        OnboardingStep.NOTIFICATIONS -> {
            StepText(R.string.onboarding_notify_title, stringResource(R.string.onboarding_notify_body))
            AllowButton(state, HealthCheck.NOTIFICATIONS, onAction)
        }

        OnboardingStep.BATTERY -> BatteryStep(state, onAction)

        OnboardingStep.IMPORT -> ImportStep(state, onAction)

        OnboardingStep.SIM -> SimStep(state, onAction)

        OnboardingStep.LIMITS -> LimitsStep(state, onAction)

        OnboardingStep.QUICK_NOTES -> QuickNotesStep(state, onAction)
    }
}

@Composable
private fun StepText(title: Int, body: String) {
    Text(
        stringResource(title),
        Modifier.semantics { heading() },
        color = HisaabTheme.colors.textPrimary,
        style = HisaabTheme.type.title,
    )
    Text(body, color = HisaabTheme.colors.textSecondary, style = HisaabTheme.type.body)
}

@Composable
private fun AllowButton(state: OnboardingUiState, check: HealthCheck, onAction: (OnboardingAction) -> Unit) {
    if (state.isDone(check)) {
        Text(
            stringResource(R.string.onboarding_done_mark),
            color = HisaabTheme.colors.credit,
            style = HisaabTheme.type.bodyStrong,
        )
    } else {
        PrimaryButton(stringResource(R.string.onboarding_allow), { onAction(OnboardingAction.Allow(check)) })
    }
}

@Composable
private fun BatteryStep(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    StepText(R.string.onboarding_battery_title, stringResource(R.string.onboarding_battery_body))
    AllowButton(state, HealthCheck.BATTERY, onAction)
    state.item(HealthCheck.BRAND)?.detail?.let { instruction ->
        StepText(R.string.setup_brand, instruction.resolve(LocalContext.current))
        QuietButton(
            stringResource(R.string.onboarding_brand_open),
            { onAction(OnboardingAction.Allow(HealthCheck.BRAND)) },
        )
    }
}

@Composable
private fun ImportStep(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    StepText(R.string.onboarding_import_title, stringResource(R.string.onboarding_import_body))
    val result = state.importResult
    when {
        state.isImporting -> Text(
            stringResource(R.string.message_working),
            color = HisaabTheme.colors.textSecondary,
            style = HisaabTheme.type.body,
        )

        result != null -> Text(
            result.resolve(LocalContext.current),
            color = HisaabTheme.colors.credit,
            style = HisaabTheme.type.bodyStrong,
        )

        else -> PrimaryButton(stringResource(R.string.onboarding_import_action), { onAction(OnboardingAction.Import) })
    }
}

@Composable
private fun SimStep(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    val detail = state.item(HealthCheck.SIM)?.detail?.resolve(LocalContext.current)
    StepText(R.string.onboarding_sim_title, detail.orEmpty())
    if (!state.isDone(HealthCheck.SIM)) {
        QuietButton(
            stringResource(R.string.onboarding_sim_allow),
            { onAction(OnboardingAction.Allow(HealthCheck.SIM)) },
        )
    }
}

@Composable
private fun LimitsStep(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    StepText(R.string.onboarding_limits_title, stringResource(R.string.onboarding_limits_body))
    PeriodType.entries.forEach { period ->
        val auto = state.derivedLimits[period].takeIf { it.mode == LimitMode.AUTO }?.amount
        AmountField(
            value = state.limitTexts[period].orEmpty(),
            onChange = { onAction(OnboardingAction.ChangeLimit(period, it)) },
            label = stringResource(period.label),
            hint = auto?.let { stringResource(R.string.onboarding_limit_auto, it.format()) },
        )
    }
}

@Composable
private fun QuickNotesStep(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    StepText(R.string.onboarding_quick_title, stringResource(R.string.onboarding_quick_body))
    state.quickNotes.forEachIndexed { index, note ->
        AppTextField(
            value = note,
            onChange = { onAction(OnboardingAction.ChangeQuickNote(index, it)) },
            label = stringResource(R.string.settings_quick_note_label, index + 1),
        )
    }
}

@ScreenPreviews
@Composable
private fun OnboardingScreenPreview() = HisaabTheme { OnboardingScreen(OnboardingUiState(OnboardingStep.SMS), {}) }
