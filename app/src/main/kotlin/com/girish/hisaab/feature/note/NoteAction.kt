package com.girish.hisaab.feature.note

import com.girish.hisaab.domain.model.Category

sealed interface NoteAction {
    data class ChangeText(val text: String) : NoteAction

    data class PickCategory(val category: Category) : NoteAction

    data object Save : NoteAction

    data object Skip : NoteAction
}

sealed interface NoteEffect {
    data object Saved : NoteEffect

    data object Close : NoteEffect
}
