package com.girish.hisaab.domain.sms

import com.girish.hisaab.domain.constants.NoteConstants
import com.girish.hisaab.domain.model.MessageType
import com.girish.hisaab.domain.model.NoteStatus
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.SmsOrigin
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnStatus
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** Turns what a parser read into a transaction, and combines it with one that already exists. */
object TxnFactory {
    private val MAX_FUTURE: Duration = Duration.ofDays(1)

    fun create(parsed: ParsedSms, raw: RawSms, zone: ZoneId, now: Instant): Txn {
        val autoNote = when (parsed.type) {
            MessageType.PAYMENT_FAILED -> NoteConstants.FAILED
            MessageType.REVERSAL -> NoteConstants.REVERSAL
            else -> null
        }
        val needsNote = autoNote == null && raw.origin != SmsOrigin.HISTORY
        return Txn(
            direction = parsed.direction,
            status = parsed.status,
            channel = parsed.channel,
            debitType = parsed.debitType,
            creditType = parsed.creditType,
            amount = parsed.amount,
            occurredAt = occurredAt(parsed, raw, zone),
            payeeName = parsed.payeeName,
            payeeVpa = parsed.payeeVpa,
            instrumentLast4 = parsed.last4,
            rrn = parsed.rrn,
            note = autoNote,
            noteStatus = if (needsNote) NoteStatus.NEEDS_NOTE else NoteStatus.NOT_REQUIRED,
            source = raw.origin.txnSource,
            createdAt = now,
        )
    }

    /** A second SMS about the same transaction: fills gaps and may settle a pending one (SPEC FR-D2). */
    fun merge(existing: Txn, parsed: ParsedSms, now: Instant): Txn {
        val status = if (existing.status == TxnStatus.PENDING) parsed.status else existing.status
        val failedNow = status == TxnStatus.FAILED && existing.status != TxnStatus.FAILED && existing.needsNote
        return fillGaps(existing, parsed).copy(
            status = status,
            note = if (failedNow) NoteConstants.FAILED else existing.note,
            noteStatus = if (failedNow) NoteStatus.NOT_REQUIRED else existing.noteStatus,
            updatedAt = now,
        )
    }

    /**
     * Applies an improved parser to a known transaction. Notes, types and links are never lost (SPEC FR-P5),
     * and a transaction I corrected by hand only gets its gaps filled.
     */
    fun reparse(existing: Txn, parsed: ParsedSms, raw: RawSms, zone: ZoneId): Txn = when {
        existing.edited -> fillGaps(existing, parsed)

        existing.direction != parsed.direction -> existing.copy(
            direction = parsed.direction,
            debitType = parsed.debitType,
            creditType = parsed.creditType,
            category = null,
            offsetsTxnId = null,
            channel = parsed.channel,
            amount = parsed.amount,
        )

        else -> existing.copy(
            channel = parsed.channel,
            amount = parsed.amount,
            occurredAt = occurredAt(parsed, raw, zone),
            payeeName = parsed.payeeName ?: existing.payeeName,
            payeeVpa = parsed.payeeVpa ?: existing.payeeVpa,
            instrumentLast4 = parsed.last4 ?: existing.instrumentLast4,
            rrn = existing.rrn ?: parsed.rrn,
        )
    }

    private fun fillGaps(existing: Txn, parsed: ParsedSms) = existing.copy(
        payeeName = existing.payeeName ?: parsed.payeeName,
        payeeVpa = existing.payeeVpa ?: parsed.payeeVpa,
        instrumentLast4 = existing.instrumentLast4 ?: parsed.last4,
        rrn = existing.rrn ?: parsed.rrn,
    )

    /** The SMS text's time, then the SMS centre's, then the phone's (SPEC FR-P6). */
    private fun occurredAt(parsed: ParsedSms, raw: RawSms, zone: ZoneId): Instant {
        val sentAt = if (raw.smscAt > Instant.EPOCH) raw.smscAt else raw.receivedAt
        val date = parsed.date ?: return sentAt
        val isSameDay = date.value.toLocalDate() == sentAt.atZone(zone).toLocalDate()
        val written = date.value.atZone(zone).toInstant()
        return if ((isSameDay && !date.hasTime) || written > sentAt + MAX_FUTURE) sentAt else written
    }
}
