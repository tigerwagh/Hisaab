package com.girish.hisaab.feature.note

import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.ui.util.UiText

data class NoteUiState(
    val txn: Txn? = null,
    val text: String = "",
    val quickNotes: List<String> = emptyList(),
    val hasNext: Boolean = false,
    val error: UiText? = null,
)
