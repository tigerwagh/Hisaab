package com.girish.hisaab.feature.insights

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun InsightsRoute(onOpenTxn: (Long) -> Unit, viewModel: InsightsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    InsightsScreen(state, { action ->
        if (action is InsightsAction.OpenTxn) onOpenTxn(action.txnId) else viewModel.onAction(action)
    })
}
