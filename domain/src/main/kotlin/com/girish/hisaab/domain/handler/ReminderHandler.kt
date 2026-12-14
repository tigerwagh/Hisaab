package com.girish.hisaab.domain.handler

import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.usecase.RefreshRemindersUseCase
import javax.inject.Inject

/** Starts the reminder timer when a transaction needs a note (SPEC FR-R2). */
class ReminderHandler @Inject constructor(private val refreshReminders: RefreshRemindersUseCase) :
    TxnChangedHandler {
    override val priority = 40

    override suspend fun onTxnChanged(txn: Txn, reason: ChangeReason) = refreshReminders()
}
