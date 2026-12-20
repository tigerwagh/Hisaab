package com.girish.hisaab.data.mapper

import com.girish.hisaab.data.db.entity.DatedAmountRow
import com.girish.hisaab.data.db.entity.TxnEntity
import com.girish.hisaab.data.db.entity.TxnWithLinksRow
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.LinkedDebit
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.NoteStatus
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnSource
import com.girish.hisaab.domain.model.TxnStatus
import com.girish.hisaab.domain.model.TxnWithLinks
import com.girish.hisaab.domain.repository.DatedAmount
import java.time.Instant

internal fun Txn.toEntity() = TxnEntity(
    id = id,
    direction = direction.name,
    status = status.name,
    channel = channel.name,
    debitType = debitType?.name,
    creditType = creditType?.name,
    amountPaise = amount.paise,
    occurredAt = occurredAt.toEpochMilli(),
    payeeName = payeeName,
    payeeVpa = payeeVpa,
    instrumentLast4 = instrumentLast4,
    rrn = rrn,
    note = note,
    category = category?.name,
    noteStatus = noteStatus.name,
    offsetsTxnId = offsetsTxnId,
    source = source.name,
    edited = edited,
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
)

internal fun TxnEntity.toDomain() = Txn(
    id = id,
    direction = Direction.valueOf(direction),
    status = TxnStatus.valueOf(status),
    channel = Channel.valueOf(channel),
    debitType = debitType?.let(DebitType::valueOf),
    creditType = creditType?.let(CreditType::valueOf),
    amount = Money(amountPaise),
    occurredAt = Instant.ofEpochMilli(occurredAt),
    payeeName = payeeName,
    payeeVpa = payeeVpa,
    instrumentLast4 = instrumentLast4,
    rrn = rrn,
    note = note,
    category = category?.let(Category::valueOf),
    noteStatus = NoteStatus.valueOf(noteStatus),
    offsetsTxnId = offsetsTxnId,
    source = TxnSource.valueOf(source),
    edited = edited,
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
)

internal fun TxnWithLinksRow.toDomain(): TxnWithLinks {
    val debitId = txn.offsetsTxnId
    val amount = linkedAmountPaise
    val at = linkedOccurredAt
    val linked = if (debitId != null && amount != null && at != null) {
        LinkedDebit(debitId, Money(amount), linkedPayee, Instant.ofEpochMilli(at))
    } else {
        null
    }
    return TxnWithLinks(txn.toDomain(), Money(returnedPaise), linked)
}

internal fun DatedAmountRow.toDomain() = DatedAmount(Instant.ofEpochMilli(occurredAt), Money(countablePaise))
