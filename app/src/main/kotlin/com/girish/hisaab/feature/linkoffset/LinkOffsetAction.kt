package com.girish.hisaab.feature.linkoffset

import com.girish.hisaab.ui.util.UiText

sealed interface LinkOffsetAction {
    data class Pick(val debitId: Long) : LinkOffsetAction
}

sealed interface LinkOffsetEffect {
    /** [needsNote] keeps the question open: linking doesn't replace the note (SPEC F4). */
    data class Linked(val needsNote: Boolean) : LinkOffsetEffect

    data class Failed(val message: UiText) : LinkOffsetEffect
}
