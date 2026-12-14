package com.girish.hisaab.domain.model

import java.time.Instant

enum class SmsOrigin(val txnSource: TxnSource) {
    LIVE(TxnSource.SMS),
    HISTORY(TxnSource.HISTORY),
    RECONCILE(TxnSource.RECONCILE),
}

enum class ParseStatus { PARSED, UNREADABLE, IGNORED }

/** The HDFC message types M1–M12 of SPEC §3. M13 (noise) is never stored, so it has no entry. */
enum class MessageType(val code: String) {
    UPI_DEBIT("M1"),
    UPI_CREDIT("M2"),
    DEBIT_CARD_SPEND("M3"),
    ATM_WITHDRAWAL("M4"),
    CREDIT_CARD_SPEND("M5"),
    CARD_REFUND("M6"),
    CARD_BILL_PAID("M7"),
    CARD_PAYMENT_RECEIVED("M8"),
    PAYMENT_FAILED("M9"),
    REVERSAL("M10"),
    AUTOPAY("M11"),
    BANK_CREDIT("M12"),
}

/** An SMS as Android hands it over, before anything is stored. */
data class IncomingSms(
    val sender: String,
    val body: String,
    val smscAt: Instant,
    val receivedAt: Instant,
    val subId: Int? = null,
    val origin: SmsOrigin,
)

/** One stored HDFC SMS. [body] becomes null once the retention period ends (SPEC FR-C9). */
data class RawSms(
    val id: Long = 0,
    val identityHash: String,
    val senderRaw: String,
    val senderCore: String,
    val body: String?,
    val smscAt: Instant,
    val receivedAt: Instant,
    val subId: Int? = null,
    val origin: SmsOrigin,
    val parseStatus: ParseStatus = ParseStatus.UNREADABLE,
    val messageType: MessageType? = null,
    val parserVersion: Int = 0,
    val txnId: Long? = null,
)
