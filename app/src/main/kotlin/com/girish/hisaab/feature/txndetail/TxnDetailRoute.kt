package com.girish.hisaab.feature.txndetail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.girish.hisaab.ui.components.AppSheetScaffold
import com.girish.hisaab.ui.util.ObserveEffects
import com.girish.hisaab.ui.util.rememberMessenger

@Composable
fun TxnDetailRoute(sheetKey: String, txnId: Long, navigator: TxnDetailNavigator) {
    val viewModel = hiltViewModel<TxnDetailViewModel, TxnDetailViewModel.Factory>(key = sheetKey) { it.create(txnId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showMessage = rememberMessenger()
    ObserveEffects(viewModel.effects) {
        when (it) {
            TxnDetailEffect.Close -> navigator.close()
            is TxnDetailEffect.Message -> showMessage(it.text)
        }
    }
    AppSheetScaffold(navigator::close) {
        TxnDetailScreen(
            state = state,
            onAction = { action ->
                when (action) {
                    TxnDetailAction.EditNote -> navigator.editNote(txnId)
                    TxnDetailAction.EditFields -> navigator.editFields(txnId)
                    TxnDetailAction.ChooseLink -> navigator.chooseLink(txnId)
                    is TxnDetailAction.OpenOther -> navigator.openOther(action.txnId)
                    else -> viewModel.onAction(action)
                }
            },
        )
    }
}
