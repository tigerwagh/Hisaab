package com.girish.hisaab.feature.credits

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun CreditsRoute(onOpen: (Long) -> Unit, onAdd: () -> Unit, viewModel: CreditsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CreditsScreen(
        state = state,
        onAction = { action ->
            when (action) {
                CreditsAction.Add -> onAdd()
                is CreditsAction.OpenTxn -> onOpen(action.txnId)
                else -> viewModel.onAction(action)
            }
        },
    )
}
