package com.girish.hisaab.feature.needsnote

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun NeedsNoteRoute(navigator: NeedsNoteNavigator, viewModel: NeedsNoteViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NeedsNoteScreen(
        state = state,
        onAction = { action ->
            when (action) {
                NeedsNoteAction.GoBack -> navigator.goBack()
                is NeedsNoteAction.WriteNote -> navigator.writeNote(action.txnId)
                is NeedsNoteAction.EnterSms -> navigator.enterSms(action.smsId)
            }
        },
    )
}
