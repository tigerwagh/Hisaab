package com.girish.hisaab.feature.manualentry

import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.ui.util.UiText
import java.time.LocalDate
import java.time.LocalTime

sealed interface ManualEntryAction {
    data class ChangeDirection(val direction: Direction) : ManualEntryAction

    data class ChangeAmount(val text: String) : ManualEntryAction

    data class ChangePayee(val text: String) : ManualEntryAction

    data class ChangeNote(val text: String) : ManualEntryAction

    data class PickCategory(val category: Category) : ManualEntryAction

    data class ChangeDate(val date: LocalDate) : ManualEntryAction

    data class ChangeTime(val time: LocalTime) : ManualEntryAction

    data object Save : ManualEntryAction
}

sealed interface ManualEntryEffect {
    data object Close : ManualEntryEffect

    data class Failed(val message: UiText) : ManualEntryEffect
}
