package com.girish.hisaab.feature.note

import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.ui.util.UiText

data class NoteUiState(
    val txn: Txn? = null,
    val text: String = "",
    val category: Category? = null,
    val quickNotes: List<String> = emptyList(),
    val hasNext: Boolean = false,
    val error: UiText? = null,
    val categoryError: UiText? = null,
) {
    /** Expenses also ask what they were spent on (SPEC FR-K2). */
    val asksCategory: Boolean get() = txn?.needsCategory == true

    /** Save stays off until every detail is in (SPEC FR-K2). */
    val canSave: Boolean get() = text.isNotBlank() && (!asksCategory || category != null)
}
