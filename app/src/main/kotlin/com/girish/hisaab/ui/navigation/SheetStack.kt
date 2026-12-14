package com.girish.hisaab.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One opened sheet. The [id] is new each time, so opening the same transaction again starts fresh. */
@Serializable
data class OpenSheet(val id: Int, val sheet: Sheet) {
    val key: String get() = "sheet-$id"
}

@Serializable
data class SheetStackState(val lastId: Int = 0, val open: List<OpenSheet> = emptyList())

/** Only the top sheet is shown. Closing it goes back to the one underneath. */
@Stable
class SheetStack(initial: SheetStackState = SheetStackState()) {
    var state by mutableStateOf(initial)
        private set

    val top: OpenSheet? get() = state.open.lastOrNull()

    fun push(sheet: Sheet) {
        val id = state.lastId + 1
        state = SheetStackState(id, state.open + OpenSheet(id, sheet))
    }

    /** Replaces everything, for sheets opened from a notification. */
    fun show(sheet: Sheet) {
        state = state.copy(open = emptyList())
        push(sheet)
    }

    fun replaceTop(sheet: Sheet) {
        pop()
        push(sheet)
    }

    fun pop() {
        state = state.copy(open = state.open.dropLast(1))
    }

    fun clear() {
        state = state.copy(open = emptyList())
    }

    companion object {
        val Saver: Saver<SheetStack, String> = Saver(
            save = { Json.encodeToString(SheetStackState.serializer(), it.state) },
            restore = { SheetStack(Json.decodeFromString(SheetStackState.serializer(), it)) },
        )
    }
}

@Composable
fun rememberSheetStack(): SheetStack = rememberSaveable(saver = SheetStack.Saver) { SheetStack() }
