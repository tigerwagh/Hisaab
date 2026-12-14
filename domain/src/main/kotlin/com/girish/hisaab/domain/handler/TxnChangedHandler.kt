package com.girish.hisaab.domain.handler

import com.girish.hisaab.domain.model.Txn
import javax.inject.Inject

enum class ChangeReason {
    /** A new transaction was captured or entered. */
    NEW,

    /** A second SMS added details to a transaction, or changed its status. */
    MERGED,

    /** I changed the amount, type or date, deleted it, or linked or unlinked an offset. */
    EDITED,
}

/**
 * Reacts to a transaction change. Must be fast, safe to run twice, and independent of other handlers except
 * for their order (ARCHITECTURE §12).
 */
interface TxnChangedHandler {
    /** Lower runs first. */
    val priority: Int

    suspend fun onTxnChanged(txn: Txn, reason: ChangeReason)
}

class TxnChangeDispatcher @Inject constructor(handlers: Set<@JvmSuppressWildcards TxnChangedHandler>) {
    private val ordered = handlers.sortedBy { it.priority }

    suspend fun dispatch(txn: Txn, reason: ChangeReason) = ordered.forEach { it.onTxnChanged(txn, reason) }
}
