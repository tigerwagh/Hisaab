package com.girish.hisaab.feature.linkoffset

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.girish.hisaab.ui.components.AppSheetScaffold
import com.girish.hisaab.ui.util.ObserveEffects
import com.girish.hisaab.ui.util.rememberMessenger

@Composable
fun LinkOffsetRoute(sheetKey: String, creditId: Long, onLinked: (needsNote: Boolean) -> Unit, onClose: () -> Unit) {
    val viewModel =
        hiltViewModel<LinkOffsetViewModel, LinkOffsetViewModel.Factory>(key = sheetKey) { it.create(creditId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showMessage = rememberMessenger()
    ObserveEffects(viewModel.effects) {
        when (it) {
            is LinkOffsetEffect.Linked -> onLinked(it.needsNote)
            is LinkOffsetEffect.Failed -> showMessage(it.message)
        }
    }
    AppSheetScaffold(onClose) { LinkOffsetScreen(state, viewModel::onAction) }
}
