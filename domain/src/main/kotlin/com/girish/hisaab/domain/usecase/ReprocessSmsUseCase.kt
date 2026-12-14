package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.handler.ChangeReason
import com.girish.hisaab.domain.handler.OffsetLinker
import com.girish.hisaab.domain.handler.TxnChangeDispatcher
import com.girish.hisaab.domain.model.MessageType
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.ParseStatus
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.outcomeOf
import com.girish.hisaab.domain.repository.RawSmsRepository
import com.girish.hisaab.domain.repository.TransactionRunner
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.sms.ParseResult
import com.girish.hisaab.domain.sms.ParsedSms
import com.girish.hisaab.domain.sms.ParserRegistry
import com.girish.hisaab.domain.sms.TxnFactory
import com.girish.hisaab.domain.time.AppClock
import javax.inject.Inject

/** Runs the current parser over every stored SMS again (SPEC FR-P5). Returns how many transactions changed. */
class ReprocessSmsUseCase @Inject constructor(
    private val rawSms: RawSmsRepository,
    private val txns: TxnRepository,
    private val transaction: TransactionRunner,
    private val parsers: ParserRegistry,
    private val linker: OffsetLinker,
    private val dispatcher: TxnChangeDispatcher,
    private val clock: AppClock,
) {
    suspend operator fun invoke(): Outcome<Int> = outcomeOf {
        rawSms.allWithBody().mapNotNull { raw ->
            val parser = parsers.parserFor(raw.senderRaw)
            val result = parser.parse(raw.body.orEmpty()) as? ParseResult.Parsed
            result?.let { apply(raw.copy(parserVersion = parser.version), it.sms) }
        }.onEach { dispatcher.dispatch(it, ChangeReason.EDITED) }.size
    }

    /** Returns the transaction if it's new or different, otherwise null. */
    private suspend fun apply(raw: RawSms, parsed: ParsedSms): Txn? {
        val seen = raw.copy(messageType = parsed.type, parseStatus = ParseStatus.PARSED)
        if (parsed.type == MessageType.CARD_PAYMENT_RECEIVED) {
            rawSms.update(seen)
            return null
        }
        return transaction.inTransaction {
            val sameReference = parsed.rrn?.let { txns.findByRrn(parsed.direction, it) }
            val existing = raw.txnId?.let { txns.get(it) } ?: sameReference
            val saved = if (existing == null) {
                txns.insert(TxnFactory.create(parsed, raw, clock.zone(), clock.now()))
            } else {
                val rrnIsFree = sameReference == null || sameReference.id == existing.id
                refresh(existing, if (rrnIsFree) parsed else parsed.copy(rrn = null), raw)
            }
            rawSms.update(seen.copy(txnId = saved.id))
            val linked = linker.tryAutoLink(saved)?.credit ?: saved
            linked.takeIf { it != existing }
        }
    }

    private suspend fun refresh(existing: Txn, parsed: ParsedSms, raw: RawSms): Txn {
        val fresh = TxnFactory.reparse(existing, parsed, raw, clock.zone())
        if (fresh != existing) txns.update(fresh.copy(updatedAt = clock.now()))
        return fresh
    }
}
