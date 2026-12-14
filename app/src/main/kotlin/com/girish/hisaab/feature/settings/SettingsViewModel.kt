package com.girish.hisaab.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.hisaab.BuildConfig
import com.girish.hisaab.R
import com.girish.hisaab.core.lock.AppLock
import com.girish.hisaab.core.util.DocumentWriter
import com.girish.hisaab.data.export.ExportFormat
import com.girish.hisaab.data.export.TxnExporter
import com.girish.hisaab.domain.constants.NoteConstants
import com.girish.hisaab.domain.model.AppSettings
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.usecase.ImportHistoryUseCase
import com.girish.hisaab.domain.usecase.ObserveSettingsUseCase
import com.girish.hisaab.domain.usecase.UpdateSettingsUseCase
import com.girish.hisaab.domain.util.senderCore
import com.girish.hisaab.ui.util.UiText
import com.girish.hisaab.ui.util.asUiState
import com.girish.hisaab.ui.util.toUiText
import com.girish.hisaab.work.WorkScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@Suppress("LongParameterList") // One entry per group of settings.
@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    private val importHistory: ImportHistoryUseCase,
    private val scheduler: WorkScheduler,
    private val exporter: TxnExporter,
    private val writer: DocumentWriter,
    private val appLock: AppLock,
) : ViewModel() {
    private val isBusy = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(observeSettings(), isBusy) { settings, busy ->
        SettingsUiState(settings, busy, appLock.isAvailable(), BuildConfig.VERSION_NAME)
    }.asUiState(viewModelScope, SettingsUiState())

    private val _messages = Channel<UiText>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.SetReminder -> update { it.copy(reminderInterval = action.interval) }

            is SettingsAction.SetNightPause -> update { it.copy(nightPause = action.pause) }

            is SettingsAction.SetQuickNotes -> update { it.copy(quickNotes = clean(action.notes)) }

            is SettingsAction.SetLockScreenDetails -> update { it.copy(showDetailsOnLockScreen = action.show) }

            is SettingsAction.SetAppLock -> setAppLock(action.enabled)

            is SettingsAction.SetHideInRecents -> update { it.copy(hideInRecents = action.hide) }

            is SettingsAction.SetRetention -> update { it.copy(rawRetentionDays = action.days) }

            is SettingsAction.SetSenders -> setSenders(action.text)

            SettingsAction.ImportHistory -> work { import() }

            SettingsAction.Reprocess -> work { reprocess() }

            is SettingsAction.Export -> work { export(action.format, action.uri) }

            // Opening another screen is the route's job.
            SettingsAction.GoBack, SettingsAction.OpenPhoneSetup, is SettingsAction.ChooseExportFile -> Unit
        }
    }

    private fun update(change: (AppSettings) -> AppSettings) = viewModelScope.launch {
        val result = updateSettings(change)
        if (result is Outcome.Err) _messages.send(result.error.toUiText())
    }

    private fun clean(notes: List<String>) =
        notes.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(NoteConstants.MAX_QUICK_NOTES)

    private fun setAppLock(enabled: Boolean) {
        if (enabled) appLock.markUnlocked()
        update { it.copy(appLockEnabled = enabled) }
    }

    /** An empty list would stop capture completely, so it's ignored. */
    private fun setSenders(text: String) {
        val senders = text.split(',').map(::senderCore).filter { it.isNotEmpty() }.toSet()
        if (senders.isNotEmpty()) update { it.copy(senderAllowlist = senders) }
    }

    private fun work(task: suspend () -> UiText) = viewModelScope.launch {
        if (isBusy.value) return@launch
        isBusy.value = true
        try {
            _messages.send(task())
        } finally {
            isBusy.value = false
        }
    }

    private suspend fun import(): UiText = when (val result = importHistory()) {
        is Outcome.Ok -> UiText(R.string.message_imported, result.value.imported, result.value.unreadable)
        is Outcome.Err -> result.error.toUiText()
    }

    private suspend fun reprocess(): UiText {
        val changed = scheduler.reprocess().first()
        return if (changed < 0) UiText(R.string.error_storage) else UiText(R.string.message_reprocessed, changed)
    }

    private suspend fun export(format: ExportFormat, uri: String): UiText {
        val isWritten = writer.write(uri, exporter.export(format))
        return UiText(if (isWritten) R.string.message_exported else R.string.error_storage)
    }
}
