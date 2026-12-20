package com.girish.hisaab.domain.builders

import com.girish.hisaab.domain.fakes.ist
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.NoteStatus
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnStatus
import java.time.Instant

val Int.rupees: Money get() = Money.ofRupees(toLong())

@Suppress("LongParameterList") // Tests name only the fields they care about.
fun aDebit(
    amount: Money = 250.rupees,
    at: Instant = ist("2026-12-12T14:00"),
    id: Long = 0,
    type: DebitType = DebitType.EXPENSE,
    status: TxnStatus = TxnStatus.SUCCESS,
    payee: String? = "SWIGGY",
    vpa: String? = null,
    rrn: String? = null,
    note: String? = null,
    category: Category? = null,
) = Txn(
    id = id,
    direction = Direction.DEBIT,
    status = status,
    channel = Channel.UPI,
    debitType = type,
    amount = amount,
    occurredAt = at,
    payeeName = payee,
    payeeVpa = vpa,
    rrn = rrn,
    note = note,
    category = category,
    noteStatus = if (note == null) NoteStatus.NEEDS_NOTE else NoteStatus.NOTED,
    createdAt = at,
)

@Suppress("LongParameterList") // Tests name only the fields they care about.
fun aCredit(
    amount: Money = 500.rupees,
    at: Instant = ist("2026-12-12T14:00"),
    id: Long = 0,
    type: CreditType = CreditType.INCOME,
    payee: String? = "TEST USER",
    vpa: String? = null,
    rrn: String? = null,
    offsets: Long? = null,
) = Txn(
    id = id,
    direction = Direction.CREDIT,
    channel = Channel.UPI,
    creditType = type,
    amount = amount,
    occurredAt = at,
    payeeName = payee,
    payeeVpa = vpa,
    rrn = rrn,
    offsetsTxnId = offsets,
    createdAt = at,
)
