package com.girish.hisaab.feature.debits

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun DebitsRoute(onOpen: (Long) -> Unit, onAdd: () -> Unit, viewModel: DebitsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DebitsScreen(
        state = state,
        onAction = { action ->
            when (action) {
                DebitsAction.Add -> onAdd()
                is DebitsAction.OpenTxn -> onOpen(action.txnId)
                else -> viewModel.onAction(action)
            }
        },
    )
}
