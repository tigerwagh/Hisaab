package com.girish.hisaab.feature.note

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.girish.hisaab.ui.components.AppSheetScaffold
import com.girish.hisaab.ui.util.ObserveEffects

@Composable
fun NoteRoute(sheetKey: String, txnId: Long, oneByOne: Boolean, onClose: () -> Unit) {
    val viewModel = hiltViewModel<NoteViewModel, NoteViewModel.Factory>(key = sheetKey) { it.create(txnId, oneByOne) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    ObserveEffects(viewModel.effects) {
        when (it) {
            NoteEffect.Saved -> haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            NoteEffect.Close -> onClose()
        }
    }
    AppSheetScaffold(onClose) { NoteScreen(state, viewModel::onAction) }
}
