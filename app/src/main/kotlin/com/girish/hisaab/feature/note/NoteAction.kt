package com.girish.hisaab.feature.note

sealed interface NoteAction {
    data class ChangeText(val text: String) : NoteAction

    data object Save : NoteAction

    data object Skip : NoteAction
}

sealed interface NoteEffect {
    data object Saved : NoteEffect

    data object Close : NoteEffect
}
