package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.constants.OffsetConstants
import com.girish.hisaab.domain.constants.SmsConstants
import com.girish.hisaab.domain.handler.ChangeReason
import com.girish.hisaab.domain.handler.OffsetLinker
import com.girish.hisaab.domain.handler.PromptController
import com.girish.hisaab.domain.handler.TxnChangeDispatcher
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.IncomingSms
import com.girish.hisaab.domain.model.MessageType
import com.girish.hisaab.domain.model.ParseStatus
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.SmsOrigin
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.repository.RawSmsRepository
import com.girish.hisaab.domain.repository.SettingsRepository
import com.girish.hisaab.domain.repository.TransactionRunner
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.sms.NoiseFilter
import com.girish.hisaab.domain.sms.ParseResult
import com.girish.hisaab.domain.sms.ParsedSms
import com.girish.hisaab.domain.sms.ParserRegistry
import com.girish.hisaab.domain.sms.TxnFactory
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.util.isAllowlisted
import com.girish.hisaab.domain.util.senderCore
import com.girish.hisaab.domain.util.smsIdentityHash
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton

enum class IngestResult { DROPPED, DUPLICATE, UNREADABLE, IGNORED, INFO, CREATED, MERGED }

/**
 * The one way an SMS becomes a transaction, whether live, imported or recovered. Safe to run twice.
 * @see "SPEC FR-C1–C3, FR-D, ARCHITECTURE §10.2"
 */
@Singleton
@Suppress("LongParameterList") // The pipeline is where everything meets.
class IngestSmsUseCase @Inject constructor(
    private val settings: SettingsRepository,
    private val rawSms: RawSmsRepository,
    private val txns: TxnRepository,
    private val transaction: TransactionRunner,
    private val parsers: ParserRegistry,
    private val linker: OffsetLinker,
    private val dispatcher: TxnChangeDispatcher,
    private val prompts: PromptController,
    private val clock: AppClock,
) {
    private val oneAtATime = Mutex()

    suspend operator fun invoke(sms: IncomingSms): IngestResult = oneAtATime.withLock {
        val isWanted = isAllowlisted(sms.sender, settings.settings.first().senderAllowlist)
        if (!isWanted || NoiseFilter.isNoise(sms.body)) return IngestResult.DROPPED

        val raw = sms.toRaw()
        if (rawSms.hasTwin(raw, SmsConstants.DUPLICATE_WINDOW)) return IngestResult.DUPLICATE
        val stored = rawSms.insertIfAbsent(raw) ?: return IngestResult.DUPLICATE
        process(stored)
    }

    /** Finishes SMS that were saved but not parsed because the phone stopped the app in between. */
    suspend fun resumeUnprocessed() = oneAtATime.withLock {
        rawSms.unprocessed().forEach { process(it) }
    }

    private suspend fun process(raw: RawSms): IngestResult {
        val parser = parsers.parserFor(raw.senderRaw)
        val seen = raw.copy(parserVersion = parser.version)
        return when (val result = parser.parse(raw.body.orEmpty())) {
            ParseResult.NotTransaction -> {
                rawSms.update(seen.copy(parseStatus = ParseStatus.IGNORED))
                IngestResult.IGNORED
            }

            ParseResult.Unreadable -> {
                rawSms.update(seen.copy(parseStatus = ParseStatus.UNREADABLE))
                if (raw.origin != SmsOrigin.HISTORY) prompts.notifyUnreadable(seen)
                IngestResult.UNREADABLE
            }

            is ParseResult.Parsed -> save(result.sms, seen.copy(messageType = result.sms.type))
        }
    }

    private suspend fun save(parsed: ParsedSms, raw: RawSms): IngestResult {
        if (parsed.type == MessageType.CARD_PAYMENT_RECEIVED) return saveCardPayment(parsed, raw)
        val (txn, isNew) = transaction.inTransaction {
            val existing = parsed.rrn?.let { txns.findByRrn(parsed.direction, it) }
            val saved = if (existing == null) {
                txns.insert(TxnFactory.create(parsed, raw, clock.zone(), clock.now()))
            } else {
                TxnFactory.merge(existing, parsed, clock.now()).also { txns.update(it) }
            }
            rawSms.update(raw.copy(parseStatus = ParseStatus.PARSED, txnId = saved.id))
            (linker.tryAutoLink(saved)?.credit ?: saved) to (existing == null)
        }
        announce(txn, raw.origin, if (isNew) ChangeReason.NEW else ChangeReason.MERGED)
        return if (isNew) IngestResult.CREATED else IngestResult.MERGED
    }

    /** M8 only confirms a bill payment (M7) that has its own SMS, so it never becomes a transaction. */
    private suspend fun saveCardPayment(parsed: ParsedSms, raw: RawSms): IngestResult {
        val since = raw.receivedAt.minus(Duration.ofDays(OffsetConstants.CARD_BILL_LOOKBACK_DAYS))
        val bill = txns.debitsSince(since)
            .lastOrNull { it.debitType == DebitType.CARD_BILL && it.amount == parsed.amount }
        rawSms.update(raw.copy(parseStatus = ParseStatus.PARSED, txnId = bill?.id))
        if (raw.origin != SmsOrigin.HISTORY) prompts.notifyCardPaymentReceived(raw.id, parsed.amount)
        return IngestResult.INFO
    }

    private suspend fun announce(txn: Txn, origin: SmsOrigin, reason: ChangeReason) {
        if (origin != SmsOrigin.HISTORY) dispatcher.dispatch(txn, reason)
    }

    private fun IncomingSms.toRaw(): RawSms {
        val core = senderCore(sender)
        return RawSms(
            identityHash = smsIdentityHash(core, body, smscAt),
            senderRaw = sender,
            senderCore = core,
            body = body,
            smscAt = smscAt,
            receivedAt = receivedAt,
            subId = subId,
            origin = origin,
        )
    }
}
