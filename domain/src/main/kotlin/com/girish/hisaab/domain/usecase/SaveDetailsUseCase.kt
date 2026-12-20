package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.handler.PromptController
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.NoteStatus
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.fail
import com.girish.hisaab.domain.model.outcomeOf
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.time.AppClock
import javax.inject.Inject

/** Saves my answer to "What was this for?": the note, and for an expense its category (SPEC FR-N6, FR-K2). */
class SaveDetailsUseCase @Inject constructor(
    private val txns: TxnRepository,
    private val prompts: PromptController,
    private val refreshReminders: RefreshRemindersUseCase,
    private val clock: AppClock,
) {
    /**
     * Safe to run twice: it only writes the values given.
     *
     * @param category null keeps the one already saved. Ignored for credits, which have none.
     * @param allowPartial true saves a note without a category and keeps the question open. Only the reply box
     *   of a notification posted before categories existed does this; every screen asks for both.
     * @param dismissPrompt false when the notification itself shows "Saved ✓" first
     */
    suspend operator fun invoke(
        txnId: Long,
        note: String,
        category: Category? = null,
        allowPartial: Boolean = false,
        dismissPrompt: Boolean = true,
    ): Outcome<Unit> = outcomeOf {
        val text = note.trim().ifEmpty { fail(DomainError.EMPTY_NOTE) }
        val txn = txns.get(txnId) ?: fail(DomainError.NOT_FOUND)
        val chosen = if (txn.isDebit) category ?: txn.category else null
        if (txn.needsCategory && chosen == null && !allowPartial) fail(DomainError.MISSING_CATEGORY)
        // Answering also covers transactions that never asked, such as imported ones, as it always has.
        val filled = txn.copy(
            note = text,
            category = chosen,
            noteStatus = NoteStatus.NEEDS_NOTE,
            updatedAt = clock.now(),
        )
        val saved = filled.copy(noteStatus = filled.detailsStatus)
        txns.update(saved)
        if (dismissPrompt && !saved.needsNote) prompts.dismiss(txnId)
        refreshReminders()
    }
}
