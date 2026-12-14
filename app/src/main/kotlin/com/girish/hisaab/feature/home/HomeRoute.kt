package com.girish.hisaab.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun HomeRoute(navigator: HomeNavigator, viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onAction(HomeAction.CheckHealth)
        onPauseOrDispose { }
    }
    HomeScreen(
        state = state,
        onAction = { action ->
            when (action) {
                HomeAction.CheckHealth -> viewModel.onAction(action)
                HomeAction.OpenSettings -> navigator.openSettings()
                HomeAction.OpenPhoneSetup -> navigator.openPhoneSetup()
                HomeAction.OpenNeedsNote -> navigator.openNeedsNote()
                HomeAction.OpenLimits -> navigator.openLimits()
                is HomeAction.OpenTxn -> navigator.openTxn(action.txnId)
            }
        },
    )
}
