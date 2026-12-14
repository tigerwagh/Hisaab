package com.girish.hisaab.feature.phonesetup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.girish.hisaab.ui.components.rememberHealthFixer

@Composable
fun PhoneSetupRoute(onBack: () -> Unit, viewModel: PhoneSetupViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val fix = rememberHealthFixer { viewModel.onAction(PhoneSetupAction.Refresh) }
    LifecycleResumeEffect(viewModel) {
        viewModel.onAction(PhoneSetupAction.Refresh)
        onPauseOrDispose { }
    }
    PhoneSetupScreen(
        state = state,
        onAction = { action ->
            when (action) {
                PhoneSetupAction.GoBack -> onBack()
                PhoneSetupAction.Refresh -> viewModel.onAction(action)
                is PhoneSetupAction.Fix -> fix(action.check)
            }
        },
    )
}
