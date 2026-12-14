package com.girish.hisaab.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.girish.hisaab.core.util.startFirstAvailable
import com.girish.hisaab.ui.components.rememberHealthFixer

/** Finishing needs no callback: the app shows Home as soon as setup is marked as done. */
@Composable
fun OnboardingRoute(viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val allow = rememberHealthFixer { viewModel.onAction(OnboardingAction.Refresh) }
    LifecycleResumeEffect(viewModel) {
        viewModel.onAction(OnboardingAction.Refresh)
        onPauseOrDispose { }
    }
    BackHandler(enabled = state.step != OnboardingStep.WELCOME) { viewModel.onAction(OnboardingAction.Back) }
    OnboardingScreen(
        state = state,
        onAction = { action ->
            when (action) {
                is OnboardingAction.Allow -> allow(action.check)
                OnboardingAction.OpenAppInfo -> context.startFirstAvailable(emptyList())
                else -> viewModel.onAction(action)
            }
        },
    )
}
