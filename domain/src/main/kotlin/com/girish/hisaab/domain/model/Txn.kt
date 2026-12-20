package com.girish.hisaab.domain.model

import java.time.Instant

/** One real money movement. Field rules mirror the database constraints (ARCHITECTURE §9). */
data class Txn(
    val id: Long = 0,
    val direction: Direction,
    val status: TxnStatus = TxnStatus.SUCCESS,
    val channel: Channel,
    val debitType: DebitType? = null,
    val creditType: CreditType? = null,
    val amount: Money,
    val occurredAt: Instant,
    val payeeName: String? = null,
    val payeeVpa: String? = null,
    val instrumentLast4: String? = null,
    val rrn: String? = null,
    val note: String? = null,
    /** Only for debits. Null for credits and for payments noted before categories existed (SPEC FR-K4). */
    val category: Category? = null,
    val noteStatus: NoteStatus = NoteStatus.NEEDS_NOTE,
    val offsetsTxnId: Long? = null,
    val source: TxnSource = TxnSource.SMS,
    val edited: Boolean = false,
    val createdAt: Instant,
    val updatedAt: Instant = createdAt,
) {
    init {
        require(amount.isPositive) { "A transaction needs a positive amount" }
        require((direction == Direction.DEBIT) == (debitType != null)) { "debitType is for debits only" }
        require((direction == Direction.CREDIT) == (creditType != null)) { "creditType is for credits only" }
        require(offsetsTxnId == null || direction == Direction.CREDIT) { "Only credits can offset a debit" }
        require(category == null || direction == Direction.DEBIT) { "Only debits have a category" }
    }

    val isDebit: Boolean get() = direction == Direction.DEBIT
    val isCredit: Boolean get() = direction == Direction.CREDIT

    /** True until every detail is in: the note, and for an expense the category too (SPEC FR-K2). */
    val needsNote: Boolean get() = noteStatus == NoteStatus.NEEDS_NOTE

    /** Expenses are what limits and Insights add up, so they need a category (SPEC FR-K2). */
    val needsCategory: Boolean get() = debitType == DebitType.EXPENSE

    /** The note status these details call for. Info-only transactions stay [NoteStatus.NOT_REQUIRED]. */
    val detailsStatus: NoteStatus
        get() = when {
            noteStatus == NoteStatus.NOT_REQUIRED -> NoteStatus.NOT_REQUIRED
            note.isNullOrBlank() || (needsCategory && category == null) -> NoteStatus.NEEDS_NOTE
            else -> NoteStatus.NOTED
        }

    /** True when this debit is included in limit totals (SPEC §6 rule 1). */
    val isCountable: Boolean
        get() = debitType == DebitType.EXPENSE && (status == TxnStatus.SUCCESS || status == TxnStatus.PENDING)

    /** "SWIGGY", or the UPI ID when HDFC gave no name. */
    val payeeLabel: String? get() = payeeName ?: payeeVpa
}

/** A transaction together with what it is linked to, as lists and the detail sheet show it. */
data class TxnWithLinks(
    val txn: Txn,
    /** For a debit: the total of all credits linked to it. */
    val returned: Money = Money.ZERO,
    /** For a linked credit: the debit it gives money back for. */
    val linkedDebit: LinkedDebit? = null,
) {
    /** What this debit adds to limits: never below zero (SPEC FR-O6). */
    val countable: Money
        get() = if (txn.isCountable) maxOf(Money.ZERO, txn.amount - returned) else Money.ZERO

    /** Money returned beyond the debit amount, shown as "₹100 extra" (SPEC FR-O6). */
    val extraReturned: Money get() = maxOf(Money.ZERO, returned - txn.amount)
}

data class LinkedDebit(val id: Long, val amount: Money, val payee: String?, val occurredAt: Instant)
