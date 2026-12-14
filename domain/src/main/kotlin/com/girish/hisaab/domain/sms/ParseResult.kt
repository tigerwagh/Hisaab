package com.girish.hisaab.domain.sms

import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.MessageType
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.TxnStatus
import java.time.LocalDateTime

sealed interface ParseResult {
    data class Parsed(val sms: ParsedSms) : ParseResult

    /** Money moved, but no template fits: shown as "Couldn't read" (SPEC FR-P4). */
    data object Unreadable : ParseResult

    /** Mentions an amount but nothing suggests money moved. */
    data object NotTransaction : ParseResult
}

/** Everything a template could read from one SMS (SPEC FR-P1). */
data class ParsedSms(
    val type: MessageType,
    val direction: Direction,
    val channel: Channel,
    val amount: Money,
    val status: TxnStatus = TxnStatus.SUCCESS,
    val debitType: DebitType? = if (direction == Direction.DEBIT) DebitType.EXPENSE else null,
    val creditType: CreditType? = if (direction == Direction.CREDIT) CreditType.INCOME else null,
    val payeeName: String? = null,
    val payeeVpa: String? = null,
    val last4: String? = null,
    val rrn: String? = null,
    val date: SmsDate? = null,
)

/** The date written in the SMS. [hasTime] is false when only a day was given. */
data class SmsDate(val value: LocalDateTime, val hasTime: Boolean)
