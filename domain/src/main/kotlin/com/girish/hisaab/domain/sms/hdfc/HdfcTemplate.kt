package com.girish.hisaab.domain.sms.hdfc

import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.MessageType
import com.girish.hisaab.domain.model.TxnStatus
import com.girish.hisaab.domain.sms.ParsedSms

/** One HDFC message type. Returns null when the SMS isn't of that type. */
internal fun interface HdfcTemplate {
    fun read(text: HdfcText): ParsedSms?
}

private const val END = """(?=\s*(?:\bon \d|\bon [a-z]{3} |\bref\b|\(|\bvia\b|\bfrom\b|\butr\b|\bumrn\b|""" +
    """\bavl\b|\bupi\b|\bhas been\b|\. |\.$|$))"""
internal val TO_PAYEE = rx("""\b(?:to|towards) (?!hdfc bank a/c|your a/c|a/c)(.+?)$END""")
internal val FROM_PAYEE = rx("""\b(?:from|by) (?!hdfc|your|a/c)(.+?)$END""")
internal val AT_PAYEE = rx("""\bat \+?(.+?)(?=\s*(?:\bon (?:\d|hdfc|your)|\bby upi\b|\bavl\b|\. |\.$|$))""")

internal fun debit(
    type: MessageType,
    text: HdfcText,
    channel: Channel,
    payee: HdfcText.Payee,
    debitType: DebitType = DebitType.EXPENSE,
    status: TxnStatus = text.status,
): ParsedSms? = text.amount?.let { amount ->
    ParsedSms(
        type = type,
        direction = Direction.DEBIT,
        channel = channel,
        amount = amount,
        status = status,
        debitType = debitType,
        payeeName = payee.name,
        payeeVpa = payee.vpa,
        last4 = text.last4,
        rrn = text.rrn,
        date = text.date,
    )
}

internal fun credit(
    type: MessageType,
    text: HdfcText,
    channel: Channel,
    payee: HdfcText.Payee,
    creditType: CreditType = CreditType.INCOME,
): ParsedSms? = text.amount?.let { amount ->
    ParsedSms(
        type = type,
        direction = Direction.CREDIT,
        channel = channel,
        amount = amount,
        creditType = creditType,
        payeeName = payee.name,
        payeeVpa = payee.vpa,
        last4 = text.last4,
        rrn = text.rrn,
        date = text.date,
    )
}
