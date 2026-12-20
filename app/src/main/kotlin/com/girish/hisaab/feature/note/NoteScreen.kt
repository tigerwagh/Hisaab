package com.girish.hisaab.feature.note

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.ui.components.AmountText
import com.girish.hisaab.ui.components.AppTextField
import com.girish.hisaab.ui.components.CategoryChips
import com.girish.hisaab.ui.components.ChoiceChips
import com.girish.hisaab.ui.components.ChoiceOption
import com.girish.hisaab.ui.components.PrimaryButton
import com.girish.hisaab.ui.components.QuietButton
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.PreviewData
import com.girish.hisaab.ui.util.ScreenPreviews
import com.girish.hisaab.ui.util.dateTimeText
import com.girish.hisaab.ui.util.label

/** Dragging left by this many pixels moves on to the next transaction. */
private const val SWIPE_DISTANCE = 160f

@Composable
fun NoteScreen(state: NoteUiState, onAction: (NoteAction) -> Unit, modifier: Modifier = Modifier) {
    val txn = state.txn ?: return
    Column(
        modifier.fillMaxWidth().onSwipeLeft(state.hasNext) { onAction(NoteAction.Skip) },
        verticalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.md),
    ) {
        TxnHeading(txn)
        AppTextField(
            value = state.text,
            onChange = { onAction(NoteAction.ChangeText(it)) },
            label = stringResource(R.string.note_question),
            error = state.error?.resolve(LocalContext.current),
            onDone = { onAction(NoteAction.Save) },
        )
        if (state.quickNotes.isNotEmpty()) {
            ChoiceChips(
                options = state.quickNotes.map { ChoiceOption(it, it) },
                selected = state.text,
                onSelect = { onAction(NoteAction.ChangeText(it)) },
            )
        }
        if (state.asksCategory) {
            CategoryChips(
                selected = state.category,
                onSelect = { onAction(NoteAction.PickCategory(it)) },
                error = state.categoryError?.resolve(LocalContext.current),
            )
        }
        PrimaryButton(stringResource(R.string.note_save), { onAction(NoteAction.Save) }, enabled = state.canSave)
        if (state.hasNext) QuietButton(stringResource(R.string.note_next), { onAction(NoteAction.Skip) })
    }
}

@Composable
private fun TxnHeading(txn: Txn) {
    Column {
        AmountText(txn.amount, direction = txn.direction, style = HisaabTheme.type.hero)
        Text(
            listOfNotNull(stringResource(txn.channel.label), txn.payeeLabel).joinToString(" · "),
            color = HisaabTheme.colors.textPrimary,
            style = HisaabTheme.type.body,
        )
        Text(
            LocalContext.current.dateTimeText(txn.occurredAt),
            color = HisaabTheme.colors.textSecondary,
            style = HisaabTheme.type.label,
        )
    }
}

private fun Modifier.onSwipeLeft(enabled: Boolean, onSwipe: () -> Unit): Modifier =
    if (!enabled) {
        this
    } else {
        pointerInput(onSwipe) {
            var dragged = 0f
            detectHorizontalDragGestures(
                onDragStart = { dragged = 0f },
                onDragEnd = { if (dragged < -SWIPE_DISTANCE) onSwipe() },
            ) { _, amount -> dragged += amount }
        }
    }

@ScreenPreviews
@Composable
private fun NoteScreenPreview() = HisaabTheme {
    NoteScreen(
        NoteUiState(
            PreviewData.needsNote.txn,
            "phone case",
            Category.SHOPPING,
            listOf("Chai", "Lunch"),
            hasNext = true,
        ),
        {},
    )
}
