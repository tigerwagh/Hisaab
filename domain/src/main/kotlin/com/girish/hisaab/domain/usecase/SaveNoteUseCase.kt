package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.handler.PromptController
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.NoteStatus
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.fail
import com.girish.hisaab.domain.model.outcomeOf
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.time.AppClock
import javax.inject.Inject

/** Saves my answer to "What was this for?" (SPEC FR-N6). */
class SaveNoteUseCase @Inject constructor(
    private val txns: TxnRepository,
    private val prompts: PromptController,
    private val refreshReminders: RefreshRemindersUseCase,
    private val clock: AppClock,
) {
    /** @param dismissPrompt false when the notification itself shows "Saved ✓" first */
    suspend operator fun invoke(txnId: Long, note: String, dismissPrompt: Boolean = true): Outcome<Unit> = outcomeOf {
        val text = note.trim().ifEmpty { fail(DomainError.EMPTY_NOTE) }
        val txn = txns.get(txnId) ?: fail(DomainError.NOT_FOUND)
        txns.update(txn.copy(note = text, noteStatus = NoteStatus.NOTED, updatedAt = clock.now()))
        if (dismissPrompt) prompts.dismiss(txnId)
        refreshReminders()
    }
}
