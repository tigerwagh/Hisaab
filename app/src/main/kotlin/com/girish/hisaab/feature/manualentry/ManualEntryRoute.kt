package com.girish.hisaab.feature.manualentry

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.girish.hisaab.ui.components.AppSheetScaffold
import com.girish.hisaab.ui.util.ObserveEffects
import com.girish.hisaab.ui.util.rememberMessenger

@Composable
fun ManualEntryRoute(sheetKey: String, mode: ManualEntryMode, onClose: () -> Unit) {
    val viewModel =
        hiltViewModel<ManualEntryViewModel, ManualEntryViewModel.Factory>(key = sheetKey) { it.create(mode) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showMessage = rememberMessenger()
    ObserveEffects(viewModel.effects) {
        when (it) {
            ManualEntryEffect.Close -> onClose()
            is ManualEntryEffect.Failed -> showMessage(it.message)
        }
    }
    AppSheetScaffold(onClose) { ManualEntryScreen(state, viewModel::onAction) }
}
