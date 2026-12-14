package com.girish.hisaab.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.girish.hisaab.data.export.ExportFormat
import com.girish.hisaab.ui.util.ObserveEffects
import com.girish.hisaab.ui.util.rememberMessenger

private const val EXPORT_NAME = "hisaab"

@Composable
fun SettingsRoute(onBack: () -> Unit, onPhoneSetup: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showMessage = rememberMessenger()
    ObserveEffects(viewModel.messages, showMessage)
    val chooseCsv = rememberFilePicker(ExportFormat.CSV, viewModel::onAction)
    val chooseJson = rememberFilePicker(ExportFormat.JSON, viewModel::onAction)
    SettingsScreen(
        state = state,
        onAction = { action ->
            when (action) {
                SettingsAction.GoBack -> onBack()

                SettingsAction.OpenPhoneSetup -> onPhoneSetup()

                is SettingsAction.ChooseExportFile -> when (action.format) {
                    ExportFormat.CSV -> chooseCsv()
                    ExportFormat.JSON -> chooseJson()
                }

                else -> viewModel.onAction(action)
            }
        },
    )
}

@Composable
private fun rememberFilePicker(format: ExportFormat, onAction: (SettingsAction) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(format.mimeType)) { uri ->
        if (uri != null) onAction(SettingsAction.Export(format, uri.toString()))
    }
    return { launcher.launch("$EXPORT_NAME.${format.extension}") }
}
